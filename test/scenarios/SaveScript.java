package scenarios;

import Exile.items.EquipmentSlot;
import Exile.ui.EscapeMenu;
import Exile.actors.Experience;
import Exile.combat.GemLevels;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.ui.InventoryPanel;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.PassiveAllocation;
import Exile.actors.PassiveTree;
import Exile.actors.Player;
import Exile.world.QuestFlags;
import Exile.items.QuestRewards;
import Exile.items.Rarity;
import Exile.combat.Skill;
import Exile.combat.SkillStats;
import Exile.items.SocketColour;
import Exile.items.Stash;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Exile.world.WaypointState;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describe;

// S01: the save file. Each scenario has its own temporary characters folder (TitleScript) and
// the game's save triggers on (savesCharacter).
public abstract class SaveScript extends TitleScript {
    protected static final String TOWN = CharacterSave.TOWN;
    // Where the mouse rests for the inventory shots: over the world, clear of every item.
    protected static final java.awt.Point INVENTORY_MOUSE = new java.awt.Point(700, 300);
    private final boolean onTitle;
    protected int exceptions;

    protected SaveScript(boolean onTitle, CharacterList.Entry... entries) {
        super(entries);
        this.onTitle = onTitle;
    }

    @Override
    public boolean startsOnTitleScreen() {
        return onTitle;
    }

    @Override
    public boolean savesCharacter() {
        return true;
    }

    protected ZoneScene zone() {
        return game.getCurrentZone();
    }

    protected Player player() {
        return game.getPlayer();
    }

    protected boolean inZone(int updatesAfter) {
        return game.getCurrentZone() != null && updatesInZone >= updatesAfter;
    }

    protected boolean inArea(String areaId, int updatesAfter) {
        return inZone(updatesAfter) && areaId.equals(game.getCurrentAreaId());
    }

    protected String read(java.nio.file.Path file) {
        try {
            return java.nio.file.Files.readString(file);
        } catch (java.io.IOException e) {
            return "unreadable: " + e.getMessage();
        }
    }

    protected void writeFile(java.nio.file.Path file, String text) {
        try {
            java.nio.file.Files.writeString(file, text);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    protected long modified(java.nio.file.Path file) {
        try {
            return java.nio.file.Files.exists(file) ? java.nio.file.Files.getLastModifiedTime(file).toMillis() : -1;
        } catch (java.io.IOException e) {
            return -1;
        }
    }

    // The .tmp files left in the characters folder.
    protected int strayTemporaryFiles() {
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.list(folder)) {
            return (int) files.filter(file -> file.getFileName().toString().endsWith(".tmp")).count();
        } catch (java.io.IOException e) {
            return -1;
        }
    }

    // The numbers AC2 compares: they come from the passives, the gear, the links and the gem levels.
    protected static String stats(Player player) {
        Stats stats = player.getStats();
        String heavyStrike = "no Heavy Strike skill";
        for (Skill skill : player.getSkills()) {
            if (skill.getType() == GemType.HEAVY_STRIKE) {
                SkillStats numbers = skill.computeStats(player);
                heavyStrike = String.format(java.util.Locale.ROOT, "Heavy Strike (%s) damage %.2f-%.2f physical + %.2f-%.2f"
                                + " fire, total %.2f, mana cost %.2f (shown %d), enabled %b", skill.describeSupports(),
                        numbers.minPhysical, numbers.maxPhysical, numbers.minFire, numbers.maxFire,
                        numbers.minPhysical + numbers.maxPhysical + numbers.minFire + numbers.maxFire, numbers.manaCost,
                        numbers.shownManaCost(), player.isGemEnabled(skill.getGem()));
            }
        }
        return String.format(java.util.Locale.ROOT, "maximum life %d, maximum mana %d, Strength %d, Dexterity %d,"
                        + " Intelligence %d, armour %.1f, %s", player.getMaximumLife(), player.getMaximumMana(),
                stats.getInt(Stat.STRENGTH), stats.getInt(Stat.DEXTERITY), stats.getInt(Stat.INTELLIGENCE),
                player.getArmour(), heavyStrike);
    }

    // AC1's character, built with the game's own methods on the given player, stash, flags and
    // waypoints (the player comes with the real starting kit). reachedTown false: no
    // Visited-1_town flag and the town not among the areas entered.
    protected static String build(Player player, Stash stash, QuestFlags flags, WaypointState waypoints,
                                  boolean reachedTown) {
        Inventory bag = player.getInventory();
        for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
            bag.remove(placed.item());
        }
        player.gainExperience(Experience.forLevel(7) + 250 - player.getExperience());
        PassiveAllocation passives = player.getPassives();
        java.util.List<PassiveTree.Node> nodes = new java.util.ArrayList<>(PassiveTree.get().getNodes());
        nodes.sort(java.util.Comparator.comparingInt(PassiveTree.Node::getId));
        for (int taken = 0; taken < 3; taken++) {
            for (PassiveTree.Node node : nodes) {
                if (passives.isReachable(node) && passives.allocate(node)) {
                    break;
                }
            }
        }
        passives.addPoints(2 - passives.getUnspentPoints());
        passives.addRefundPoints(1 - passives.getRefundPoints());
        player.setGold(321);
        ItemGenerator generator = new ItemGenerator(new java.util.Random(69));
        Item armour = null;
        for (int roll = 0; roll < 500 && (armour == null || armour.getAffixes().size() != 4); roll++) {
            armour = generator.make(ItemBase.PLATE_VEST, Rarity.RARE, 10);
        }
        armour.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED, SocketColour.BLUE, SocketColour.GREEN),
                new boolean[]{true, false, false, false});
        Item slam = ItemGenerator.gem(GemType.GROUND_SLAM);
        slam.setGemLevelAndExperience(3, GemLevels.experienceFor(GemType.GROUND_SLAM, 3) + 1234.5);
        Item ruthless = ItemGenerator.gem(GemType.RUTHLESS);
        ruthless.setGemLevelAndExperience(5, GemLevels.experienceFor(GemType.RUTHLESS, 5) + 777.25);
        Item fireball = ItemGenerator.gem(GemType.FIREBALL);
        armour.getSockets().get(0).setGem(slam);
        armour.getSockets().get(1).setGem(ruthless);
        armour.getSockets().get(2).setGem(fireball);
        bag.place(armour, 0, 0);
        bag.place(new Item(ItemBase.SCROLL_OF_WISDOM, 17), 2, 0);
        Item belt = generator.make(ItemBase.RUSTIC_SASH, Rarity.MAGIC, 5);
        belt.makeUnidentified();
        bag.place(belt, 3, 0);
        Item sword = new Item(ItemBase.RUSTED_SWORD);
        sword.setQuality(20);
        bag.place(sword, 5, 0);
        Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
        club.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true, false});
        Item heavyStrike = ItemGenerator.gem(GemType.HEAVY_STRIKE);
        heavyStrike.setGemLevelAndExperience(2, GemLevels.experienceFor(GemType.HEAVY_STRIKE, 2) + 40.5);
        club.getSockets().get(0).setGem(heavyStrike);
        club.getSockets().get(1).setGem(ItemGenerator.gem(GemType.CHANCE_TO_BLEED));
        player.getEquipment().equipUnchecked(EquipmentSlot.MAIN_HAND, club);
        player.getEquipment().get(EquipmentSlot.FLASK_1).setCharges(11.5);
        player.refreshSkills();
        player.getSkillBar().assign(0, heavyStrike);
        player.getSkillBar().setKey(0, java.awt.event.KeyEvent.VK_A);
        stash.place(new Item(ItemBase.IRON_RING), 0, 0);
        stash.place(new Item(ItemBase.IRON_HAT), 3, 2);
        flags.set("a1q1-SeenHillock");
        flags.set("a1q1-KilledHillock");
        // The reward taken is Mercy Mission's (T:questrewardoffers r7): taking Enemy at the Gate's
        // own reward ends that quest, and it would leave the tracker AC4 compares.
        String reward = QuestRewards.get().offer("a1q2").takenFlag();
        flags.set(reward);
        waypoints.restoreEntered("1_1_1");
        if (reachedTown) {
            flags.set(QuestFlags.visitedFlag(TOWN));
            waypoints.restoreEntered(TOWN);
            waypoints.activate(TOWN);
        }
        waypoints.activate("1_1_2");
        player.getWeaponStock();
        return "level " + player.getLevel() + " (experience " + player.getExperience() + ", level 7 needs "
                + Experience.forLevel(7) + "), gold " + player.getGold() + ", passive nodes " + passives.getTakenIds()
                + ", " + passives.getUnspentPoints() + " points and " + passives.getRefundPoints() + " refund point; rare "
                + armour.getName() + " with " + armour.getAffixes().size() + " affixes, sockets R-R B G holding Ground Slam"
                + " lv3 (xp " + slam.getGemExperience() + "), Ruthless lv5 (xp " + ruthless.getGemExperience()
                + "), Fireball lv1; 17 Scrolls of Wisdom; unidentified magic " + belt.getName() + "; Rusted Sword at"
                + " 20% quality; Driftwood Club with Heavy Strike lv2 and Chance to Bleed; Small Life Flask at "
                + player.getEquipment().get(EquipmentSlot.FLASK_1).getExactCharges() + " charges in flask slot 1; Heavy"
                + " Strike on skill bar slot 1, key " + player.getSkillBar().getKeyName(0) + "; stash "
                + stash.describe() + "; flags " + flags.getFlags() + " (quest reward taken: " + reward
                + "); waypoints " + waypoints.getActivated() + "; Tarkleigh's stock made at level "
                + player.getWeaponStockLevel();
    }

    // The lines of two dumps that differ.
    protected static java.util.List<String> differences(java.util.List<String> before, java.util.List<String> after) {
        java.util.List<String> different = new java.util.ArrayList<>();
        for (int i = 0; i < Math.max(before.size(), after.size()); i++) {
            String a = i < before.size() ? before.get(i) : "(none)";
            String b = i < after.size() ? after.get(i) : "(none)";
            if (!a.equals(b)) {
                different.add(a + " | " + b);
            }
        }
        return different;
    }

    protected void openInventory() {
        then(1, () -> {
            InventoryPanel panel = zone().getInventoryPanel();
            if (!panel.isOpen()) {
                panel.toggle();
            }
            game.getMouse().placeAt(INVENTORY_MOUSE.x, INVENTORY_MOUSE.y);
        });
    }

    protected void closeInventory() {
        then(2, () -> {
            InventoryPanel panel = zone().getInventoryPanel();
            if (panel.isOpen()) {
                panel.toggle();
            }
        });
    }

    // Steps: Escape, then the menu's Exit to Character Selection, then the title screen.
    protected void exitToList() {
        tap(java.awt.event.KeyEvent.VK_ESCAPE);
        clickButton(() -> zone().getEscapeMenu().button(EscapeMenu.CHARACTER_SELECTION));
        thenWhen(() -> game.getTitleScreen() != null, 3, () -> {
        });
    }
}
