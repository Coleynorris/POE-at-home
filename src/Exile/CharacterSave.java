package Exile;

import Exile.actors.CharacterClass;
import Exile.actors.ClassTexts;
import Exile.items.EquipmentSlot;
import Exile.actors.Experience;
import Exile.world.InstanceCache;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemMod;
import Exile.actors.PassiveAllocation;
import Exile.actors.PassiveTree;
import Exile.actors.Player;
import Exile.world.QuestFlags;
import Exile.items.Rarity;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.items.SocketColour;
import Exile.items.Stash;
import Exile.world.WaypointState;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.CRC32;

// The character's save file (TODO S01, OD8): one basic JSON file per character, the one the
// character list (CharacterList) reads. The keys name, class and level come first and keep the
// meaning G05 gave them; version and the rest of the character follow: experience, gold, life and
// mana, the passive tree, every item with its place (inventory cells, equipment and flask slots,
// gems in their sockets), the skill bar, the stash, the quest flags (the quest rewards taken are
// flags too), the waypoints and the seed of Tarkleigh's stock. Zone instances, monsters, ground
// items, buffs and the area the player stood in are not saved: a loaded character starts in a new
// instance. Plain StringBuilder JSON and a small hand-written reader: the project has no library.
public final class CharacterSave {
    public static final int VERSION = 1;
    public static final String TOWN = "1_1_town";
    // Keys left out of the checksum because they change without the character changing (none yet).
    public static final List<String> VOLATILE_KEYS = List.of();
    // A file of the G05 format holds only these.
    public static final List<String> FIRST_KEYS = List.of("name", "class", "level");

    private CharacterSave() {
    }

    // A file that can't be loaded (broken JSON, a newer version, a missing key): the title screen
    // says so and the file is left alone.
    public static class BadFile extends Exception {
        public BadFile(String reason) {
            super(reason);
        }
    }

    // A character read from a file, not yet in a game. legacy: the file held only name, class and
    // level (G05): the game gives the starting kit. dropped: what the file held that the game
    // doesn't know (an unknown item or passive node), left out.
    public record Loaded(Player player, Stash stash, InstanceCache instances, boolean legacy, List<String> dropped,
                         List<String> notes) {
        public QuestFlags flags() {
            return instances.getQuestFlags();
        }

        public WaypointState waypoints() {
            return instances.getWaypoints();
        }
    }

    // One write: the file, the temporary file it went through, and how long it took.
    public record Written(Path file, Path temporary, double millis, String text) { }

    // ---- writing ----

    public static String write(ExileGame game) {
        return write(game.getPlayer(), game.getStash(), game.getQuestFlags(), game.getWaypoints());
    }

    public static String write(Player player, Stash stash, QuestFlags flags, WaypointState waypoints) {
        StringBuilder json = new StringBuilder(4096);
        json.append("{\n");
        field(json, "name", quote(player.getName()));
        field(json, "class", quote(player.getCharacterClass().getDisplayName()));
        field(json, "level", String.valueOf(player.getLevel()));
        field(json, "version", String.valueOf(VERSION));
        field(json, "experience", String.valueOf(player.getExperience()));
        field(json, "gold", String.valueOf(player.getGold()));
        field(json, "life", number(player.getLife()));
        field(json, "mana", number(player.getMana()));
        PassiveAllocation passives = player.getPassives();
        field(json, "passivePoints", String.valueOf(passives.getUnspentPoints()));
        field(json, "refundPoints", String.valueOf(passives.getRefundPoints()));
        List<String> nodes = new ArrayList<>();
        for (int id : passives.getTakenIds()) {
            nodes.add(String.valueOf(id));
        }
        field(json, "passives", "[" + String.join(", ", nodes) + "]");
        List<String> equipped = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = player.getEquipment().get(slot);
            if (item != null) {
                equipped.add("{\"slot\": " + quote(slot.name()) + ", \"item\": " + item(item) + "}");
            }
        }
        field(json, "equipment", lines(equipped));
        field(json, "inventory", lines(cells(player.getInventory())));
        List<String> bar = new ArrayList<>();
        SkillBar skillBar = player.getSkillBar();
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            Skill skill = skillBar.skillIn(slot, player.getSkills());
            bar.add("{\"slot\": " + slot + ", \"key\": " + skillBar.getKey(slot) + ", \"gem\": "
                    + (skill == null ? "null" : gemPlace(player, skill.getGem())) + "}");
        }
        field(json, "skillBar", lines(bar));
        field(json, "stash", lines(cells(stash)));
        field(json, "questFlags", strings(flags.getFlags()));
        field(json, "waypointsActivated", strings(waypoints.getActivated()));
        field(json, "areasEntered", strings(waypoints.getEntered()));
        // Tarkleigh's stock is rebuilt from a seed taken from the character and the level it was
        // made at: the level is enough to make the same stock again (null: not made yet).
        field(json, "weaponStockLevel", player.hasWeaponStock() ? String.valueOf(player.getWeaponStockLevel()) : "null");
        json.setLength(json.length() - 2);
        json.append("\n}\n");
        return json.toString();
    }

    private static void field(StringBuilder json, String key, String value) {
        json.append("  ").append(quote(key)).append(": ").append(value).append(",\n");
    }

    private static String lines(List<String> values) {
        if (values.isEmpty()) {
            return "[]";
        }
        return "[\n    " + String.join(",\n    ", values) + "\n  ]";
    }

    private static String strings(Iterable<String> values) {
        List<String> quoted = new ArrayList<>();
        for (String value : values) {
            quoted.add(quote(value));
        }
        return "[" + String.join(", ", quoted) + "]";
    }

    private static List<String> cells(Inventory grid) {
        List<String> cells = new ArrayList<>();
        for (Inventory.Placed placed : grid.getItems()) {
            cells.add("{\"column\": " + placed.column() + ", \"row\": " + placed.row() + ", \"item\": "
                    + item(placed.item()) + "}");
        }
        return cells;
    }

    // Where a skill bar gem is: the equipment slot and the socket (skills only come from gems
    // socketed in worn gear).
    private static String gemPlace(Player player, Item gem) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = player.getEquipment().get(slot);
            if (item == null) {
                continue;
            }
            for (int i = 0; i < item.getSockets().size(); i++) {
                if (item.getSockets().get(i).getGem() == gem) {
                    return "{\"slot\": " + quote(slot.name()) + ", \"socket\": " + i + "}";
                }
            }
        }
        return "null";
    }

    // One item on one line; its gems inside its sockets.
    private static String item(Item item) {
        StringBuilder json = new StringBuilder(256);
        json.append("{\"base\": ").append(quote(item.getBase().name()))
                .append(", \"rarity\": ").append(quote(item.getRarity().name()))
                .append(", \"name\": ").append(quote(item.getName()))
                .append(", \"identified\": ").append(item.isIdentified())
                .append(", \"itemLevel\": ").append(item.getItemLevel())
                .append(", \"stack\": ").append(item.getStackSize())
                .append(", \"charges\": ").append(number(item.getExactCharges()))
                .append(", \"quality\": ").append(item.getQuality())
                .append(", \"armour\": ").append(item.getArmour())
                .append(", \"evasion\": ").append(item.getEvasion())
                .append(", \"energyShield\": ").append(item.getEnergyShield())
                .append(", \"gemLevel\": ").append(item.getGemLevel())
                .append(", \"gemExperience\": ").append(number(item.getGemExperience()))
                .append(", \"requirementsIgnored\": ").append(item.areRequirementsIgnored());
        json.append(", \"affixes\": [");
        for (int i = 0; i < item.getAffixes().size(); i++) {
            Item.Affix affix = item.getAffixes().get(i);
            List<String> values = new ArrayList<>();
            for (int value : affix.values()) {
                values.add(String.valueOf(value));
            }
            json.append(i == 0 ? "" : ", ").append("{\"mod\": ").append(quote(affix.modId())).append(", \"values\": [")
                    .append(String.join(", ", values)).append("]}");
        }
        json.append("], \"sockets\": [");
        for (int i = 0; i < item.getSockets().size(); i++) {
            Item.Socket socket = item.getSockets().get(i);
            json.append(i == 0 ? "" : ", ").append("{\"colour\": ").append(quote(socket.getColour().name()))
                    .append(", \"linked\": ").append(item.isLinkedToNext(i))
                    .append(", \"gem\": ").append(socket.getGem() == null ? "null" : item(socket.getGem())).append('}');
        }
        return json.append("]}").toString();
    }

    // Exact: Double.toString reads back to the same number.
    private static String number(double value) {
        return Double.toString(value);
    }

    static String quote(String text) {
        StringBuilder quoted = new StringBuilder(text.length() + 2).append('"');
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> quoted.append("\\\"");
                case '\\' -> quoted.append("\\\\");
                case '\n' -> quoted.append("\\n");
                case '\r' -> quoted.append("\\r");
                case '\t' -> quoted.append("\\t");
                default -> {
                    if (c < 0x20) {
                        quoted.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        quoted.append(c);
                    }
                }
            }
        }
        return quoted.append('"').toString();
    }

    // Writes the text to a temporary file beside the target, then moves it over the target in one
    // step: a crash during the write leaves the old file whole (reference F11).
    public static Written save(String text, Path file) throws IOException {
        long start = System.nanoTime();
        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.writeString(temporary, text, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                // The file system can't swap in one step: a plain replace (the project's fallback).
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        return new Written(file, temporary, (System.nanoTime() - start) / 1e6, text);
    }

    // ---- checksum and dump ----

    // The CRC32 of the file the game would write now, the volatile keys left out.
    public static long checksum(ExileGame game) {
        return checksumOf(write(game));
    }

    public static long checksum(Loaded loaded) {
        return checksumOf(write(loaded.player(), loaded.stash(), loaded.flags(), loaded.waypoints()));
    }

    public static long checksumOf(String text) {
        StringBuilder kept = new StringBuilder(text.length());
        for (String line : text.split("\n", -1)) {
            boolean left = false;
            for (String key : VOLATILE_KEYS) {
                left |= line.startsWith("  " + quote(key) + ":");
            }
            if (!left) {
                kept.append(line).append('\n');
            }
        }
        CRC32 crc = new CRC32();
        crc.update(kept.toString().getBytes(StandardCharsets.UTF_8));
        return crc.getValue();
    }

    // A readable dump, one fact per line (for the logs and field-by-field comparisons).
    public static List<String> describe(ExileGame game) {
        return describe(game.getPlayer(), game.getStash(), game.getQuestFlags(), game.getWaypoints());
    }

    public static List<String> describe(Loaded loaded) {
        return describe(loaded.player(), loaded.stash(), loaded.flags(), loaded.waypoints());
    }

    public static List<String> describe(Player player, Stash stash, QuestFlags flags, WaypointState waypoints) {
        List<String> lines = new ArrayList<>();
        lines.add("name " + player.getName());
        lines.add("class " + player.getCharacterClass().getDisplayName());
        lines.add("level " + player.getLevel());
        lines.add("experience " + player.getExperience());
        lines.add("gold " + player.getGold());
        lines.add(String.format(Locale.ROOT, "life %.1f of %d", player.getLife(), player.getMaximumLife()));
        lines.add(String.format(Locale.ROOT, "mana %.1f of %d", player.getMana(), player.getMaximumMana()));
        PassiveAllocation passives = player.getPassives();
        lines.add("passive points " + passives.getUnspentPoints() + ", refund points " + passives.getRefundPoints());
        lines.add("passive nodes taken " + passives.getTakenIds());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = player.getEquipment().get(slot);
            if (item != null) {
                lines.add("equipment " + slot + ": " + itemText(item));
            }
        }
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            lines.add("inventory (" + placed.column() + "," + placed.row() + "): " + itemText(placed.item()));
        }
        SkillBar bar = player.getSkillBar();
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            Skill skill = bar.skillIn(slot, player.getSkills());
            lines.add("skill bar " + (slot + 1) + " key " + bar.getKeyName(slot) + ": "
                    + (skill == null ? "empty" : skill.getGem().getName()));
        }
        for (Inventory.Placed placed : stash.getItems()) {
            lines.add("stash (" + placed.column() + "," + placed.row() + "): " + itemText(placed.item()));
        }
        lines.add("quest flags " + flags.getFlags());
        lines.add("waypoints activated " + waypoints.getActivated());
        lines.add("areas entered " + waypoints.getEntered());
        lines.add("weapon stock " + (player.hasWeaponStock() ? "made at level " + player.getWeaponStockLevel() : "not made"));
        return lines;
    }

    private static String itemText(Item item) {
        StringBuilder text = new StringBuilder(item.getName()).append(" [").append(item.getBase().name()).append(", ")
                .append(item.getRarity()).append(item.isIdentified() ? "" : ", unidentified").append(", ilvl ")
                .append(item.getItemLevel());
        if (item.getMaxStackSize() > 1) {
            text.append(", stack ").append(item.getStackSize());
        }
        if (item.getKind() == Item.Kind.FLASK) {
            text.append(", charges ").append(item.getExactCharges());
        }
        if (item.getKind() == Item.Kind.GEM) {
            text.append(", gem level ").append(item.getGemLevel()).append(" xp ").append(item.getGemExperience());
        }
        if (item.getQuality() > 0) {
            text.append(", quality ").append(item.getQuality());
        }
        if (item.getArmour() + item.getEvasion() + item.getEnergyShield() > 0) {
            text.append(", rolled ar/ev/es ").append(item.getArmour()).append('/').append(item.getEvasion()).append('/')
                    .append(item.getEnergyShield());
        }
        for (Item.Affix affix : item.getAffixes()) {
            text.append(", ").append(affix.modId()).append(java.util.Arrays.toString(affix.values()));
        }
        if (!item.getSockets().isEmpty()) {
            text.append(", sockets ");
            for (int i = 0; i < item.getSockets().size(); i++) {
                Item.Socket socket = item.getSockets().get(i);
                text.append(socket.getColour().name().charAt(0));
                if (socket.getGem() != null) {
                    text.append("(").append(socket.getGem().getName()).append(" lv").append(socket.getGem().getGemLevel())
                            .append(" xp").append(socket.getGem().getGemExperience()).append(")");
                }
                if (i + 1 < item.getSockets().size()) {
                    text.append(item.isLinkedToNext(i) ? "-" : " ");
                }
            }
        }
        return text.append(']').toString();
    }

    // ---- reading ----

    public static Loaded read(String text) throws BadFile {
        Object parsed = new Parser(text).parseDocument();
        if (!(parsed instanceof Map<?, ?> root)) {
            throw new BadFile("the file is not a JSON object");
        }
        List<String> dropped = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        String name = string(root, "name");
        CharacterClass characterClass;
        try {
            characterClass = ClassTexts.byName(string(root, "class"));
        } catch (IllegalArgumentException e) {
            throw new BadFile("unknown class " + root.get("class"));
        }
        int level = (int) whole(root, "level");
        if (level < 1 || level > Experience.MAXIMUM_LEVEL) {
            throw new BadFile("level " + level + " is not 1 to " + Experience.MAXIMUM_LEVEL);
        }
        Player player = new Player(characterClass, 0, 0);
        player.setName(name);
        if (root.keySet().equals(new java.util.HashSet<>(FIRST_KEYS))) {
            // The G05 file: a fresh character of that level (its passive points unspent).
            player.restoreProgress(level, Experience.forLevel(level));
            player.getPassives().addPoints(level - 1);
            notes.add("a file of the G05 format (name, class, level only): a fresh level " + level + " "
                    + characterClass.getDisplayName() + " with the starting kit, " + (level - 1) + " passive points");
            return new Loaded(player, new Stash(), new InstanceCache(), true, dropped, notes);
        }
        if (!root.containsKey("version")) {
            throw new BadFile("no version key");
        }
        long version = whole(root, "version");
        if (version != VERSION) {
            throw new BadFile("version " + version + " (this game reads version " + VERSION + ")");
        }
        long experience = whole(root, "experience");
        // The experience decides the level (reference F5): a level that doesn't fit is corrected.
        int fromExperience = 1;
        while (fromExperience < Experience.MAXIMUM_LEVEL && experience >= Experience.forLevel(fromExperience + 1)) {
            fromExperience++;
        }
        if (fromExperience != level) {
            notes.add("level " + level + " does not fit the experience " + experience + ": level " + fromExperience
                    + " kept");
        }
        player.restoreProgress(fromExperience, experience);
        PassiveAllocation passives = player.getPassives();
        PassiveTree tree = PassiveTree.get();
        for (Object id : list(root, "passives")) {
            PassiveTree.Node node = id instanceof Number number ? tree.getNode(number.intValue()) : null;
            if (node == null || node == passives.getStart() || node.getKind() == PassiveTree.Kind.START) {
                dropped.add("passive node " + id);
            } else {
                passives.take(node);
            }
        }
        passives.addPoints((int) whole(root, "passivePoints") - passives.getUnspentPoints());
        passives.addRefundPoints((int) whole(root, "refundPoints") - passives.getRefundPoints());
        for (Object entry : list(root, "equipment")) {
            Map<?, ?> place = object(entry, "an equipment entry");
            EquipmentSlot slot;
            try {
                slot = EquipmentSlot.valueOf(string(place, "slot"));
            } catch (IllegalArgumentException e) {
                dropped.add("equipment slot " + place.get("slot"));
                continue;
            }
            Item item = item(place.get("item"), dropped);
            if (item == null) {
                continue;
            }
            try {
                player.getEquipment().equipUnchecked(slot, item);
            } catch (IllegalArgumentException e) {
                dropped.add(item.getName() + " (does not go in " + slot + ")");
            }
        }
        placeAll(list(root, "inventory"), player.getInventory(), "inventory", dropped);
        Stash stash = new Stash();
        placeAll(list(root, "stash"), stash, "stash", dropped);
        player.refreshSkills();
        SkillBar bar = player.getSkillBar();
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            bar.clear(slot);
        }
        for (Object entry : list(root, "skillBar")) {
            Map<?, ?> slotEntry = object(entry, "a skill bar entry");
            int slot = (int) whole(slotEntry, "slot");
            if (slot < 0 || slot >= SkillBar.SLOTS) {
                dropped.add("skill bar slot " + slot);
                continue;
            }
            bar.setKey(slot, (int) whole(slotEntry, "key"));
            Object gem = slotEntry.get("gem");
            if (gem instanceof Map<?, ?> place) {
                Item found = socketed(player, place);
                if (found == null) {
                    dropped.add("skill bar slot " + (slot + 1) + " gem " + place);
                } else {
                    bar.assign(slot, found);
                }
            }
        }
        // A skill the file had in no slot takes a free one, as a newly socketed gem would.
        bar.refresh(player.getSkills());
        player.setGold((int) whole(root, "gold"));
        player.restoreLifeAndMana(decimal(root, "life"), decimal(root, "mana"));
        Object stockLevel = root.get("weaponStockLevel");
        if (stockLevel instanceof Number number) {
            player.restoreWeaponStock(number.intValue());
        }
        InstanceCache instances = new InstanceCache();
        for (Object flag : list(root, "questFlags")) {
            instances.getQuestFlags().set(String.valueOf(flag));
        }
        for (Object area : list(root, "waypointsActivated")) {
            instances.getWaypoints().activate(String.valueOf(area));
        }
        for (Object area : list(root, "areasEntered")) {
            instances.getWaypoints().restoreEntered(String.valueOf(area));
        }
        return new Loaded(player, stash, instances, false, dropped, notes);
    }

    private static void placeAll(List<?> cells, Inventory grid, String where, List<String> dropped) throws BadFile {
        for (Object entry : cells) {
            Map<?, ?> cell = object(entry, "a cell of the " + where);
            Item item = item(cell.get("item"), dropped);
            if (item == null) {
                continue;
            }
            int column = (int) whole(cell, "column");
            int row = (int) whole(cell, "row");
            if (!grid.place(item, column, row)) {
                dropped.add(item.getName() + " (does not fit the " + where + " at " + column + "," + row + ")");
            }
        }
    }

    // The gem in that socket of a worn item, or null.
    private static Item socketed(Player player, Map<?, ?> place) throws BadFile {
        EquipmentSlot slot;
        try {
            slot = EquipmentSlot.valueOf(string(place, "slot"));
        } catch (IllegalArgumentException e) {
            return null;
        }
        Item item = player.getEquipment().get(slot);
        int socket = (int) whole(place, "socket");
        if (item == null || socket < 0 || socket >= item.getSockets().size()) {
            return null;
        }
        return item.getSockets().get(socket).getGem();
    }

    // One item, or null when the game doesn't know its base or a modifier (named in dropped).
    private static Item item(Object value, List<String> dropped) throws BadFile {
        Map<?, ?> json = object(value, "an item");
        String baseName = string(json, "base");
        ItemBase base;
        try {
            base = ItemBase.valueOf(baseName);
        } catch (IllegalArgumentException e) {
            dropped.add("item " + json.get("name") + " (unknown base " + baseName + ")");
            return null;
        }
        Rarity rarity;
        try {
            rarity = Rarity.valueOf(string(json, "rarity"));
        } catch (IllegalArgumentException e) {
            dropped.add("item " + json.get("name") + " (unknown rarity " + json.get("rarity") + ")");
            return null;
        }
        List<Item.Affix> affixes = new ArrayList<>();
        for (Object entry : list(json, "affixes")) {
            Map<?, ?> affix = object(entry, "an affix");
            ItemMod mod = ItemMod.get(string(affix, "mod"));
            List<?> numbers = list(affix, "values");
            if (mod == null || numbers.size() != mod.stats().size()) {
                dropped.add("item " + json.get("name") + " (unknown modifier " + affix.get("mod") + ")");
                return null;
            }
            int[] values = new int[numbers.size()];
            for (int i = 0; i < values.length; i++) {
                values[i] = numbers.get(i) instanceof Number number ? number.intValue() : 0;
            }
            affixes.add(new Item.Affix(mod, values));
        }
        Item item = new Item(base, rarity, string(json, "name"), affixes);
        if (!bool(json, "identified")) {
            item.makeUnidentified();
        }
        item.setItemLevel((int) whole(json, "itemLevel"));
        int stack = (int) whole(json, "stack");
        item.setStackSize(Math.max(1, Math.min(item.getMaxStackSize(), stack)));
        item.setCharges(decimal(json, "charges"));
        item.setQuality((int) whole(json, "quality"));
        item.setArmour((int) whole(json, "armour"));
        item.setEvasion((int) whole(json, "evasion"));
        item.setEnergyShield((int) whole(json, "energyShield"));
        item.setGemLevelAndExperience((int) whole(json, "gemLevel"), decimal(json, "gemExperience"));
        if (bool(json, "requirementsIgnored")) {
            item.ignoreRequirements();
        }
        List<?> sockets = list(json, "sockets");
        List<SocketColour> colours = new ArrayList<>();
        boolean[] links = new boolean[sockets.size()];
        for (int i = 0; i < sockets.size(); i++) {
            Map<?, ?> socket = object(sockets.get(i), "a socket");
            try {
                colours.add(SocketColour.valueOf(string(socket, "colour")));
            } catch (IllegalArgumentException e) {
                throw new BadFile("unknown socket colour " + socket.get("colour"));
            }
            links[i] = bool(socket, "linked");
        }
        item.setSockets(colours, links);
        for (int i = 0; i < sockets.size(); i++) {
            Object gem = ((Map<?, ?>) sockets.get(i)).get("gem");
            if (gem == null) {
                continue;
            }
            Item socketed = item(gem, dropped);
            if (socketed == null) {
                continue;
            }
            try {
                item.getSockets().get(i).setGem(socketed);
            } catch (RuntimeException e) {
                dropped.add(socketed.getName() + " (does not fit socket " + (i + 1) + " of " + item.getName() + ")");
            }
        }
        return item;
    }

    private static Map<?, ?> object(Object value, String what) throws BadFile {
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        throw new BadFile(what + " is not an object");
    }

    private static List<?> list(Map<?, ?> json, String key) throws BadFile {
        Object value = json.get(key);
        if (value instanceof List<?> values) {
            return values;
        }
        throw new BadFile("the key " + key + " is missing or not a list");
    }

    private static String string(Map<?, ?> json, String key) throws BadFile {
        Object value = json.get(key);
        if (value instanceof String text) {
            return text;
        }
        throw new BadFile("the key " + key + " is missing or not a string");
    }

    private static long whole(Map<?, ?> json, String key) throws BadFile {
        Object value = json.get(key);
        if (value instanceof Long number) {
            return number;
        }
        throw new BadFile("the key " + key + " is missing or not a whole number");
    }

    private static double decimal(Map<?, ?> json, String key) throws BadFile {
        Object value = json.get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        throw new BadFile("the key " + key + " is missing or not a number");
    }

    private static boolean bool(Map<?, ?> json, String key) throws BadFile {
        Object value = json.get(key);
        if (value instanceof Boolean flag) {
            return flag;
        }
        throw new BadFile("the key " + key + " is missing or not true / false");
    }

    // A small JSON reader: objects (kept in order), lists, strings, whole numbers (Long), other
    // numbers (Double), true, false and null. Anything else is a BadFile.
    private static final class Parser {
        private final String text;
        private int at;

        Parser(String text) {
            this.text = text;
        }

        Object parseDocument() throws BadFile {
            Object value = value();
            skipSpace();
            if (at < text.length()) {
                throw error("text after the end");
            }
            return value;
        }

        private Object value() throws BadFile {
            skipSpace();
            if (at >= text.length()) {
                throw error("the file ends too early");
            }
            char c = text.charAt(at);
            switch (c) {
                case '{' -> {
                    return object();
                }
                case '[' -> {
                    return array();
                }
                case '"' -> {
                    return string();
                }
                case 't' -> {
                    return word("true", Boolean.TRUE);
                }
                case 'f' -> {
                    return word("false", Boolean.FALSE);
                }
                case 'n' -> {
                    return word("null", null);
                }
                default -> {
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        return number();
                    }
                    throw error("unexpected '" + c + "'");
                }
            }
        }

        private Map<String, Object> object() throws BadFile {
            Map<String, Object> map = new LinkedHashMap<>();
            at++;
            skipSpace();
            if (peek() == '}') {
                at++;
                return map;
            }
            while (true) {
                skipSpace();
                if (peek() != '"') {
                    throw error("a key was expected");
                }
                String key = string();
                skipSpace();
                expect(':');
                map.put(key, value());
                skipSpace();
                if (peek() == ',') {
                    at++;
                } else if (peek() == '}') {
                    at++;
                    return map;
                } else {
                    throw error("',' or '}' was expected");
                }
            }
        }

        private List<Object> array() throws BadFile {
            List<Object> list = new ArrayList<>();
            at++;
            skipSpace();
            if (peek() == ']') {
                at++;
                return list;
            }
            while (true) {
                list.add(value());
                skipSpace();
                if (peek() == ',') {
                    at++;
                } else if (peek() == ']') {
                    at++;
                    return list;
                } else {
                    throw error("',' or ']' was expected");
                }
            }
        }

        private String string() throws BadFile {
            StringBuilder out = new StringBuilder();
            at++;
            while (at < text.length()) {
                char c = text.charAt(at++);
                if (c == '"') {
                    return out.toString();
                }
                if (c != '\\') {
                    out.append(c);
                    continue;
                }
                if (at >= text.length()) {
                    break;
                }
                char escaped = text.charAt(at++);
                switch (escaped) {
                    case '"', '\\', '/' -> out.append(escaped);
                    case 'n' -> out.append('\n');
                    case 'r' -> out.append('\r');
                    case 't' -> out.append('\t');
                    case 'b' -> out.append('\b');
                    case 'f' -> out.append('\f');
                    case 'u' -> {
                        if (at + 4 > text.length()) {
                            throw error("a broken \\u escape");
                        }
                        try {
                            out.append((char) Integer.parseInt(text.substring(at, at + 4), 16));
                        } catch (NumberFormatException e) {
                            throw error("a broken \\u escape");
                        }
                        at += 4;
                    }
                    default -> throw error("an unknown escape \\" + escaped);
                }
            }
            throw error("a string is not closed");
        }

        private Object number() throws BadFile {
            int start = at;
            boolean whole = true;
            while (at < text.length()) {
                char c = text.charAt(at);
                if (c == '.' || c == 'e' || c == 'E') {
                    whole = false;
                } else if (!(c == '-' || c == '+' || (c >= '0' && c <= '9'))) {
                    break;
                }
                at++;
            }
            String digits = text.substring(start, at);
            try {
                return whole ? (Object) Long.parseLong(digits) : (Object) Double.parseDouble(digits);
            } catch (NumberFormatException e) {
                throw error("a broken number " + digits);
            }
        }

        private Object word(String word, Object value) throws BadFile {
            if (!text.startsWith(word, at)) {
                throw error("unexpected text");
            }
            at += word.length();
            return value;
        }

        private void expect(char c) throws BadFile {
            if (peek() != c) {
                throw error("'" + c + "' was expected");
            }
            at++;
        }

        private char peek() {
            return at < text.length() ? text.charAt(at) : '\0';
        }

        private void skipSpace() {
            while (at < text.length() && Character.isWhitespace(text.charAt(at))) {
                at++;
            }
        }

        private BadFile error(String what) {
            return new BadFile("broken JSON at character " + at + ": " + what);
        }
    }
}
