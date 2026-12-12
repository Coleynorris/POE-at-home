package Exile.tools;

import Exile.GameFiles;
import Exile.GameTable;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Test only (the game never loads it): writes the table audit's snapshot, the same lines as
// tools/export_table_snapshot.py, from the tables dumped by poe_data_tools. The script is the way to
// refresh resources/test/table_snapshot.txt; this copy of it lets a capture scenario (table_snapshot_export)
// write the file where Python can't be run, and shows the two agree. Every group, field and rule here
// follows the script's function of the same name: change both together.
public final class TableSnapshotExport {
    public static final String TABLES = "C:/Projects/poe-extract/out/tables/data/";
    static final String RAW = "C:/Projects/poe-extract/out/raw/";
    private static final int PASSIVE_SEED = 72;
    private static final int PASSIVE_SAMPLE = 20;

    private final Map<String, List<Map<String, Object>>> tables = new HashMap<>();
    private final List<String> lines = new ArrayList<>();
    private final Map<String, Integer> counts = new LinkedHashMap<>();

    private TableSnapshotExport() {
    }

    // The snapshot's lines (without the two header comments), and how many each group wrote.
    public static List<String> build(Map<String, Integer> counts) {
        TableSnapshotExport export = new TableSnapshotExport();
        export.run("monster_level", export::monsterLevel);
        export.run("monster_kind", export::monsterKind);
        export.run("rarity", export::rarity);
        export.run("monster_mod", export::monsterMod);
        export.run("player_class", export::playerClass);
        export.run("experience", export::experience);
        export.run("flask", export::flask);
        export.run("item_base", export::itemBase);
        export.run("item_mod", export::itemMod);
        export.run("currency", export::currency);
        export.run("gem", export::gem);
        export.run("quest", export::quest);
        export.run("npc_talk", export::npcTalk);
        export.run("vendor", export::vendor);
        export.run("drops", export::drops);
        export.run("music_sfx", export::musicSfx);
        export.run("area", export::area);
        export.run("passive", export::passive);
        counts.putAll(export.counts);
        return export.lines;
    }

    public static List<String> header() {
        // Names this writer: the Java port, not the script (the script writes its own name; the value
        // lines of the two are the same format, and table_snapshot_export compares only those).
        return List.of("# PoE 1 table values for the table audit (spec 072). Written by TableSnapshotExport, the Java port",
                "# of tools/export_table_snapshot.py, from the tables dumped by poe_data_tools; do not edit by hand.",
                "# group;key;field;value;table;row");
    }

    private void run(String group, Runnable writer) {
        int before = lines.size();
        writer.run();
        counts.put(group, lines.size() - before);
        // The big tables are not needed by the next group: let them go.
        tables.keySet().removeIf(name -> name.equals("mods") || name.equals("grantedeffectstatsetsperlevel")
                || name.equals("monstervarieties"));
    }

    // ------------------------------------------------------------ reading

    private List<Map<String, Object>> table(String name) {
        return tables.computeIfAbsent(name, key -> Files.exists(Path.of(TABLES + key + ".datc64.json"))
                ? GameTable.read(key) : readCsv(TABLES + key + ".csv"));
    }

    private static String refId(Object value) {
        return GameTable.refId(value);
    }

    private static List<String> refIds(Object value) {
        return GameTable.refIds(value);
    }

    // {row number, row} of the first row whose column (or the Id it refers to) is the value.
    private Object[] find(String name, String column, String value) {
        List<Map<String, Object>> rows = table(name);
        for (int i = 0; i < rows.size(); i++) {
            Object cell = rows.get(i).get(column);
            if (value.equals(cell instanceof String text ? text : refId(cell))) {
                return new Object[]{i, rows.get(i)};
            }
        }
        throw new IllegalStateException("No row of " + name + " with " + column + " = " + value);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> rowOf(Object[] found) {
        return (Map<String, Object>) found[1];
    }

    private static List<String> resourceLines(String path) {
        return GameFiles.readLines(path);
    }

    // A CSV file as rows of text by column name (quotes and doubled quotes as Python's csv module reads them).
    static List<Map<String, Object>> readCsv(String path) {
        String text;
        try {
            text = Files.readString(Path.of(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Unable to read " + path, e);
        }
        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                record.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                record.add(field.toString());
                field.setLength(0);
                records.add(record);
                record = new ArrayList<>();
            } else {
                field.append(c);
            }
        }
        if (field.length() > 0 || !record.isEmpty()) {
            record.add(field.toString());
            records.add(record);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        List<String> names = records.get(0);
        for (List<String> values : records.subList(1, records.size())) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 0; i < names.size(); i++) {
                row.put(names.get(i), i < values.size() ? values.get(i) : "");
            }
            rows.add(row);
        }
        return rows;
    }

    // ------------------------------------------------------------ writing

    // As the script's fmt: whole numbers without a point, others to at most 6 decimals, line breaks as \n.
    static String fmt(Object value) {
        if (value instanceof Boolean flag) {
            return flag ? "true" : "false";
        }
        if (value instanceof Double number) {
            if (number == Math.rint(number)) {
                return String.valueOf(number.longValue());
            }
            String text = String.format(Locale.ROOT, "%.6f", number);
            return text.replaceAll("0+$", "");
        }
        return String.valueOf(value).replace("\r", "").replace("\n", "\\n");
    }

    private void add(String group, String key, String field, Object value, String table, Object row) {
        if (value instanceof List<?> list) {
            List<String> parts = new ArrayList<>();
            for (Object item : list) {
                parts.add(fmt(item));
            }
            value = parts.isEmpty() ? "-" : String.join(",", parts);
        }
        lines.add(group + ";" + key + ";" + field + ";" + fmt(value) + ";" + table + ";r" + row);
    }

    // The script's number(): text with a point is a float, else an int.
    private static Object number(Object text) {
        String value = String.valueOf(text);
        return value.contains(".") ? (Object) Double.parseDouble(value) : (Object) Long.parseLong(value);
    }

    private static long integer(Object value) {
        return value instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(value));
    }

    // ------------------------------------------------------------ monsters

    private void monsterLevel() {
        List<Map<String, Object>> rows = table("defaultmonsterstats");
        for (int i = 0; i < 13; i++) {
            Map<String, Object> row = rows.get(i);
            for (String field : new String[]{"Damage", "MonsterLife", "Experience", "Evasion", "Accuracy", "Armour"}) {
                add("monster_level", fmt(row.get("DisplayLevel")), field, number(row.get(field)), "defaultmonsterstats", i);
            }
        }
    }

    private static List<String[]> monsterKinds() {
        List<String[]> kinds = new ArrayList<>();
        for (String line : resourceLines("monster_stats.txt")) {
            String[] parts = line.split("\t");
            if (parts[0].equals("kind")) {
                kinds.add(new String[]{parts[1], parts[2], parts[9]});
            }
        }
        return kinds;
    }

    private int varietyRow(String variety) {
        List<Map<String, Object>> varieties = table("monstervarieties");
        for (int i = 0; i < varieties.size(); i++) {
            String id = (String) varieties.get(i).get("Id");
            if (id.substring(id.lastIndexOf('/') + 1).equals(variety)) {
                return i;
            }
        }
        throw new IllegalStateException("No monster variety " + variety);
    }

    private void monsterKind() {
        List<Map<String, Object>> varieties = table("monstervarieties");
        for (String[] kind : monsterKinds()) {
            String name = kind[0];
            int number = varietyRow(kind[1]);
            Map<String, Object> row = varieties.get(number);
            add("monster_kind", name, "Name", row.get("Name"), "monstervarieties", number);
            add("monster_kind", name, "Variety", kind[1], "monstervarieties", number);
            for (String field : new String[]{"LifeMultiplier", "DamageMultiplier", "ExperienceMultiplier", "AttackSpeed",
                    "MovementSpeed", "MaximumAttackDistance"}) {
                add("monster_kind", name, field, row.get(field), "monstervarieties", number);
            }
            add("monster_kind", name, "MonsterTypesKey", refId(row.get("MonsterTypesKey")), "monstervarieties", number);
            Object[] type = find("monstertypes", "Id", refId(row.get("MonsterTypesKey")));
            for (String field : new String[]{"DamageSpread", "Accuracy", "Armour", "Evasion"}) {
                add("monster_kind", name, field, rowOf(type).get(field), "monstertypes", type[0]);
            }
            // The kinds with a "monster" line of tags in monster_mods.txt.
            if (List.of("Drowned", "Sand Spitter", "Gravel Eater", "Kelp Crab", "Shore Crab", "Coconut Crab", "Spider Crab",
                    "Savage Crab (small)", "Savage Crab (medium)", "Savage Crab (large)", "Cannibal (male)",
                    "Cannibal (female)", "Cannibal Fire-eater", "Cannibal fire-thrower (male)",
                    "Cannibal fire-thrower (female)").contains(name)) {
                add("monster_kind", name, "TagsKeys", new ArrayList<>(new TreeSet<>(refIds(row.get("TagsKeys")))),
                        "monstervarieties", number);
            }
        }
        // The Sand Spitter's and the Gravel Eater's minimum distance, kept in SandSpitter.
        String[][] minimums = {{"Sand Spitter", "SandSpitter12"}, {"Gravel Eater", "SandSpitterEmergeStandard"}};
        for (String[] spitter : minimums) {
            int number = varietyRow(spitter[1]);
            add("monster_kind", spitter[0], "MinimumAttackDistance", varieties.get(number).get("MinimumAttackDistance"),
                    "monstervarieties", number);
        }
    }

    // {value, row number} of a stat of a Mods row.
    private Object[] modStat(String modId, String stat) {
        Object[] found = find("mods", "Id", modId);
        Map<String, Object> row = rowOf(found);
        for (int n = 1; n <= 6; n++) {
            if (stat.equals(refId(row.get("StatsKey" + n)))) {
                return new Object[]{row.get("Stat" + n + "Min"), found[0]};
            }
        }
        throw new IllegalStateException(modId + " has no stat " + stat);
    }

    private void rarity() {
        String[][] stats = {{"life", "2", "monster_life_+%_final_from_rarity"},
                {"experience", "1", "monster_slain_experience_+%"}, {"damage", "5", "monster_rarity_damage_+%_final"},
                {"movement", "8", "base_movement_velocity_+%"},
                {"attack_speed", "9", "monster_rarity_attack_cast_speed_+%_and_damage_-%_final"}};
        String[][] rules = {{"MAGIC", "MonsterMagic"}, {"RARE", "MonsterRare"}};
        for (String[] rule : rules) {
            for (String[] stat : stats) {
                Object[] value = modStat(rule[1] + stat[1], stat[2]);
                add("rarity", rule[0], stat[0], value[0], "mods", value[1]);
            }
        }
        for (int i = 0; i < 3; i++) {
            Object[] value = modStat("MonsterUnique" + stats[i][1], stats[i][2]);
            add("rarity", "UNIQUE", stats[i][0], value[0], "mods", value[1]);
        }
        List<Map<String, Object>> rows = table("rarity");
        for (int i = 0; i < 3; i++) {
            Map<String, Object> row = rows.get(i);
            String key = ((String) row.get("Id")).toUpperCase(Locale.ROOT);
            for (String field : new String[]{"MinMods", "MaxMods", "MaxPrefix", "MaxSuffix"}) {
                if (!key.equals("NORMAL")) {
                    add("rarity", key, field, row.get(field), "rarity", i);
                }
                if (field.equals("MinMods") || field.equals("MaxMods")) {
                    add("rarity", "item_" + key, field, row.get(field), "rarity", i);
                }
            }
        }
    }

    private void monsterMod() {
        List<Map<String, Object>> mods = table("mods");
        for (int i = 0; i < mods.size(); i++) {
            Map<String, Object> row = mods.get(i);
            if (!"MONSTER".equals(refId(row.get("Domain"))) || integer(row.get("Level")) != 1) {
                continue;
            }
            String kind = refId(row.get("GenerationType"));
            if (!"PREFIX".equals(kind) && !"SUFFIX".equals(kind)) {
                continue;
            }
            List<String> tags = refIds(row.get("SpawnWeight_TagsKeys"));
            List<?> weights = (List<?>) row.get("SpawnWeight_Values");
            int place = tags.indexOf("default");
            if (place < 0 || integer(weights.get(place)) <= 0) {
                continue;
            }
            String key = (String) row.get("Id");
            add("monster_mod", key, "Name", row.get("Name"), "mods", i);
            add("monster_mod", key, "GenerationType", kind, "mods", i);
            add("monster_mod", key, "Level", row.get("Level"), "mods", i);
            add("monster_mod", key, "Weight", weights.get(place), "mods", i);
            TreeSet<String> never = new TreeSet<>();
            for (int t = 0; t < tags.size(); t++) {
                if (integer(weights.get(t)) == 0) {
                    never.add(tags.get(t));
                }
            }
            add("monster_mod", key, "NeverOn", new ArrayList<>(never), "mods", i);
            for (int n = 1; n <= 6; n++) {
                String stat = refId(row.get("StatsKey" + n));
                if (stat != null) {
                    add("monster_mod", key, "stat:" + stat, row.get("Stat" + n + "Min"), "mods", i);
                }
            }
        }
    }

    // ------------------------------------------------------------ player

    private void playerClass() {
        List<Map<String, Object>> rows = table("characters");
        for (int i = 0; i < 7; i++) {
            Map<String, Object> row = rows.get(i);
            String key = (String) row.get("Name");
            add("player_class", key, "Id", row.get("Id"), "characters", i);
            for (String field : new String[]{"BaseMaxLife", "BaseMaxMana", "BaseStrength", "BaseDexterity",
                    "BaseIntelligence", "MinDamage", "MaxDamage", "WeaponSpeed", "MaxAttackDistance"}) {
                add("player_class", key, field, number(row.get(field)), "characters", i);
            }
        }
    }

    private void experience() {
        List<Map<String, Object>> levels = table("experiencelevels");
        for (int i = 0; i < levels.size(); i++) {
            add("experience", "player_level_" + levels.get(i).get("Level"), "Experience",
                    number(levels.get(i).get("Experience")), "experiencelevels", i);
        }
        List<String> types = new ArrayList<>();
        for (String line : resourceLines("gem_levels.txt")) {
            String[] parts = line.split("\t");
            if (parts[0].equals("experience") && !types.contains(parts[1])) {
                types.add(parts[1]);
            }
        }
        List<Map<String, Object>> rows = table("itemexperienceperlevel");
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            String kind = refId(row.get("ItemExperienceType"));
            if (types.contains(kind) && integer(row.get("ItemCurrentLevel")) <= 6) {
                add("experience", kind + "_" + row.get("ItemCurrentLevel"), "Experience", row.get("Experience"),
                        "itemexperienceperlevel", i);
            }
        }
    }

    // ------------------------------------------------------------ items

    private static final String[] FLASKS = {"Metadata/Items/Flasks/FlaskLife1", "Metadata/Items/Flasks/FlaskLife2",
            "Metadata/Items/Flasks/FlaskLife3", "Metadata/Items/Flasks/FlaskMana1", "Metadata/Items/Flasks/FlaskMana2",
            "Metadata/Items/Flasks/FlaskMana3", "Metadata/Items/Flasks/FlaskUtility6"};

    private void flask() {
        for (String baseId : FLASKS) {
            Object[] found = find("flasks", "BaseItemTypesKey", baseId);
            Map<String, Object> row = rowOf(found);
            String key = (String) row.get("Name");
            add("flask", key, "LifePerUse", row.get("LifePerUse"), "flasks", found[0]);
            add("flask", key, "ManaPerUse", row.get("ManaPerUse"), "flasks", found[0]);
            add("flask", key, "RecoverySeconds", integer(row.get("RecoveryTime")) / 10.0, "flasks", found[0]);
            List<?> buff = (List<?>) row.get("BuffStatValues");
            if (!buff.isEmpty()) {
                add("flask", key, "BuffStatValue", buff.get(0), "flasks", found[0]);
            }
            Object[] charges = find("componentcharges", "BaseItemTypesKey", baseId);
            add("flask", key, "MaxCharges", rowOf(charges).get("MaxCharges"), "componentcharges", charges[0]);
            add("flask", key, "PerCharge", rowOf(charges).get("PerCharge"), "componentcharges", charges[0]);
            Object[] base = find("baseitemtypes", "Id", baseId);
            add("flask", key, "Width", rowOf(base).get("Width"), "baseitemtypes", base[0]);
            add("flask", key, "Height", rowOf(base).get("Height"), "baseitemtypes", base[0]);
            add("drops", key, "DropLevel", rowOf(base).get("DropLevel"), "baseitemtypes", base[0]);
        }
    }

    // tools/export_item_bases.py's classes and kept().
    private static final List<String> ITEM_CLASSES = List.of("One Hand Sword", "Thrusting One Hand Sword",
            "One Hand Axe", "One Hand Mace", "Dagger", "Rune Dagger", "Claw", "Sceptre", "Wand", "Bow", "Staff",
            "Warstaff", "Two Hand Sword", "Two Hand Axe", "Two Hand Mace", "Body Armour", "Helmet", "Gloves", "Boots",
            "Shield", "Belt", "Ring", "Amulet", "Quiver");

    // export_item_bases.by_base: BaseItemTypes Id -> {row number, row}, the last row of a base winning.
    private Map<String, Object[]> byBase(String name) {
        Map<String, Object[]> found = new HashMap<>();
        List<Map<String, Object>> rows = table(name);
        for (int i = 0; i < rows.size(); i++) {
            found.put(refId(rows.get(i).get("BaseItemTypesKey")), new Object[]{i, rows.get(i)});
        }
        return found;
    }

    private static boolean keptBase(Map<String, Object> row) {
        String itemClass = refId(row.get("ItemClassesKey"));
        if (!ITEM_CLASSES.contains(itemClass)) {
            return false;
        }
        long dropLevel = integer(row.get("DropLevel"));
        if (dropLevel < 1 || dropLevel > 13) {
            return false;
        }
        return !(itemClass.equals("Amulet") && ((String) row.get("Id")).contains("Talisman"));
    }

    private void itemBase() {
        List<Map<String, Object>> bases = table("baseitemtypes");
        Object[][] parts = {{"weapontypes", byBase("weapontypes"), new String[]{"DamageMin", "DamageMax", "Speed",
                "Critical", "RangeMax"}},
                {"armourtypes", byBase("armourtypes"), new String[]{"ArmourMin", "ArmourMax", "EvasionMin",
                        "EvasionMax", "EnergyShieldMin", "EnergyShieldMax", "IncreasedMovementSpeed"}},
                {"shieldtypes", byBase("shieldtypes"), new String[]{"Block"}},
                {"componentattributerequirements", byBase("componentattributerequirements"),
                        new String[]{"ReqStr", "ReqDex", "ReqInt"}}};
        for (String itemClass : ITEM_CLASSES) {
            for (int i = 0; i < bases.size(); i++) {
                Map<String, Object> row = bases.get(i);
                if (!itemClass.equals(refId(row.get("ItemClassesKey"))) || !keptBase(row)) {
                    continue;
                }
                String key = (String) row.get("Id");
                add("item_base", key, "Name", row.get("Name"), "baseitemtypes", i);
                add("item_base", key, "ItemClass", itemClass, "baseitemtypes", i);
                add("item_base", key, "Width", row.get("Width"), "baseitemtypes", i);
                add("item_base", key, "Height", row.get("Height"), "baseitemtypes", i);
                add("item_base", key, "DropLevel", row.get("DropLevel"), "baseitemtypes", i);
                add("item_base", key, "Implicit_ModsKeys", refIds(row.get("Implicit_ModsKeys")), "baseitemtypes", i);
                add("item_base", key, "TagsKeys", refIds(row.get("TagsKeys")), "baseitemtypes", i);
                String visual = refId(row.get("ItemVisualIdentity"));
                add("item_base", key, "ItemVisualIdentity", visual == null ? "-" : visual, "baseitemtypes", i);
                for (Object[] part : parts) {
                    @SuppressWarnings("unchecked")
                    Object[] found = ((Map<String, Object[]>) part[1]).get(key);
                    for (String field : (String[]) part[2]) {
                        Object value = found == null ? 0L : rowOf(found).getOrDefault(field, 0L);
                        add("item_base", key, field, value, (String) part[0], found == null ? "-" : found[0]);
                    }
                }
            }
        }
    }

    private void itemMod() {
        List<Map<String, Object>> mods = table("mods");
        for (int i = 0; i < mods.size(); i++) {
            Map<String, Object> row = mods.get(i);
            String kind = refId(row.get("GenerationType"));
            if (!"ITEM".equals(refId(row.get("Domain"))) || !("PREFIX".equals(kind) || "SUFFIX".equals(kind))
                    || integer(row.get("Level")) > 13 || Boolean.TRUE.equals(row.get("IsEssenceOnlyModifier"))) {
                continue;
            }
            String key = (String) row.get("Id");
            add("item_mod", key, "Name", row.get("Name"), "mods", i);
            add("item_mod", key, "Level", row.get("Level"), "mods", i);
            add("item_mod", key, "GenerationType", kind.toLowerCase(Locale.ROOT), "mods", i);
            add("item_mod", key, "Families", refIds(row.get("Families")), "mods", i);
            for (int n = 1; n <= 8; n++) {
                String stat = refId(row.get("StatsKey" + n));
                if (stat != null) {
                    add("item_mod", key, "stat:" + stat, row.get("Stat" + n + "Min") + ":" + row.get("Stat" + n + "Max"),
                            "mods", i);
                }
            }
            add("item_mod", key, "SpawnWeight_TagsKeys", refIds(row.get("SpawnWeight_TagsKeys")), "mods", i);
            add("item_mod", key, "SpawnWeight_Values", row.get("SpawnWeight_Values"), "mods", i);
        }
    }

    private void currency() {
        for (String line : resourceLines("currency.txt")) {
            String[] parts = line.split("\t");
            if (!parts[0].equals("currency")) {
                continue;
            }
            String key = parts[1];
            String baseId = "Metadata/Items/Currency/" + key;
            Object[] found = find("currencyitems", "BaseItemTypesKey", baseId);
            Map<String, Object> row = rowOf(found);
            add("currency", key, "StackSize", row.get("StackSize"), "currencyitems", found[0]);
            add("currency", key, "Description", row.get("Description"), "currencyitems", found[0]);
            add("currency", key, "Directions", row.get("Directions"), "currencyitems", found[0]);
            String full = refId(row.get("FullStack_BaseItemTypesKey"));
            add("currency", key, "FullStack_BaseItemTypesKey", full == null ? "-" : full.substring(full.lastIndexOf('/') + 1),
                    "currencyitems", found[0]);
            Object[] base = find("baseitemtypes", "Id", baseId);
            add("currency", key, "Name", rowOf(base).get("Name"), "baseitemtypes", base[0]);
            if (full == null) {
                // Shards and fragments (they have a full-stack base) never drop on their own here.
                add("drops", baseId, "DropLevel", rowOf(base).get("DropLevel"), "baseitemtypes", base[0]);
            }
        }
    }

    // ------------------------------------------------------------ gems (the script's GEM_STATS and lists)

    private static final Map<String, String[][]> GEM_STATS = new HashMap<>();
    private static final String SHIELD_MIN = "off_hand_minimum_added_physical_damage_per_15_shield_armour_and_evasion_rating";
    private static final String SHIELD_MAX = "off_hand_maximum_added_physical_damage_per_15_shield_armour_and_evasion_rating";

    static {
        GEM_STATS.put("GROUND_SLAM", new String[][]{{"extra_radius", "active_skill_base_radius_+"},
                {"close_target_bonus", "groundslam_damage_to_close_targets_+%_final"}});
        GEM_STATS.put("FIREBALL", new String[][]{{"min_damage", "spell_minimum_base_fire_damage"},
                {"max_damage", "spell_maximum_base_fire_damage"}});
        GEM_STATS.put("SHIELD_CRUSH", new String[][]{{"min_damage", "off_hand_local_minimum_added_physical_damage"},
                {"max_damage", "off_hand_local_maximum_added_physical_damage"}, {"min_per_armour", SHIELD_MIN},
                {"max_per_armour", SHIELD_MAX}, {"extra_radius", "active_skill_base_radius_+"}});
        GEM_STATS.put("SHIELD_CHARGE", new String[][]{{"min_damage", "off_hand_local_minimum_added_physical_damage"},
                {"max_damage", "off_hand_local_maximum_added_physical_damage"}, {"min_per_armour", SHIELD_MIN},
                {"max_per_armour", SHIELD_MAX}, {"movement_speed", "base_movement_velocity_+%"}});
        GEM_STATS.put("LEAP_SLAM", new String[][]{{"full_life_stun", "stun_duration_+%_vs_enemies_that_are_on_full_life"}});
        GEM_STATS.put("STEELSKIN", new String[][]{{"guard_limit", "quick_guard_damage_absorb_limit"}});
        GEM_STATS.put("DECOY_TOTEM", new String[][]{{"totem_life", "totem_life_+%"}});
        GEM_STATS.put("VITALITY", new String[][]{{"life_regeneration", "base_life_regeneration_rate_per_minute"},
                {"radius_bonus", "active_skill_base_radius_+"}});
        String[][] warcry = {{"warcry_speed", "warcry_speed_+%"}, {"duration", "base_skill_effect_duration"}};
        GEM_STATS.put("ENDURING_CRY", warcry);
        GEM_STATS.put("INTIMIDATING_CRY", warcry);
        GEM_STATS.put("RUTHLESS", new String[][]{{"value", "support_ruthless_big_hit_damage_+%_final"}});
        GEM_STATS.put("ADDED_FIRE_DAMAGE", new String[][]{{"value", "physical_damage_%_to_add_as_fire"}});
        GEM_STATS.put("CHANCE_TO_BLEED", new String[][]{{"value", "support_chance_to_bleed_bleeding_damage_+%_final"}});
        GEM_STATS.put("MOMENTUM", new String[][]{{"value", "support_momentum_attack_speed_+%_per_stack"},
                {"second_value", "support_momentum_max_stacks"},
                {"third_value", "support_momentum_stack_while_channelling_base_ms"}});
        GEM_STATS.put("ANCESTRAL_CALL", new String[][]{{"value", "support_spirit_strike_damage_+%_final"}});
        GEM_STATS.put("MELEE_SPLASH", new String[][]{{"value", "melee_splash_area_of_effect_+%_final"}});
        GEM_STATS.put("LIFETAP", new String[][]{{"value", "support_lifetap_damage_+%_final_while_buffed"},
                {"second_value", "support_lifetap_spent_life_threshold"}});
        GEM_STATS.put("FLAMEWOOD", new String[][]{{"value", "infernal_bolt_base_fire_damage_%_maximum_life"},
                {"second_value", "active_skill_base_area_of_effect_radius"}});
    }

    private static final Map<String, String> GEM_STAT_SET = Map.of("FLAMEWOOD", "AvengingFlame");
    private static final List<String> EFFECTIVENESS_GEMS = List.of("HEAVY_STRIKE", "GROUND_SLAM", "MOLTEN_STRIKE",
            "LEAP_SLAM", "VIGILANT_STRIKE");
    private static final List<String> CAST_TIME_GEMS = List.of("FIREBALL", "DECOY_TOTEM", "ENDURING_CRY",
            "INTIMIDATING_CRY", "LEAP_SLAM");

    private static Object statValue(Map<String, Object> statRow, String stat) {
        String[][] columns = {{"FloatStats", "BaseResolvedValues"}, {"AdditionalStats", "AdditionalStatsValues"}};
        for (String[] column : columns) {
            List<String> ids = refIds(statRow.get(column[0]));
            if (ids.contains(stat)) {
                return ((List<?>) statRow.get(column[1])).get(ids.indexOf(stat));
            }
        }
        return null;
    }

    // Level -> {row number, row} of a per-level table for one granted effect or stat set (first row of a level).
    private Map<Long, Object[]> perLevelRows(String name, String column, String effect) {
        Map<Long, Object[]> rows = new HashMap<>();
        List<Map<String, Object>> all = table(name);
        for (int i = 0; i < all.size(); i++) {
            Map<String, Object> row = all.get(i);
            if (effect.equals(refId(row.get(column)))) {
                Object level = row.containsKey("Level") ? row.get("Level") : row.get("GemLevel");
                rows.putIfAbsent(integer(level), new Object[]{i, row});
            }
        }
        return rows;
    }

    private void gem() {
        Map<String, String> gemIds = new HashMap<>();
        for (String line : resourceLines("gem_requirements.txt")) {
            String[] parts = line.split("\t");
            if (parts[0].equals("gem")) {
                gemIds.put(parts[1], "Metadata/Items/Gems/" + parts[5].split(" ")[1]);
            }
        }
        List<String> gems = new ArrayList<>();
        for (String line : resourceLines("gem_levels.txt")) {
            if (line.startsWith("gem\t")) {
                gems.add(line.split("\t")[1]);
            }
        }
        Map<String, String> tagNames = new HashMap<>();
        for (Map<String, Object> row : table("gemtags")) {
            tagNames.put((String) row.get("Id"), (String) row.get("Tag"));
        }
        for (String key : gems) {
            String baseId = gemIds.get(key);
            Object[] gemFound = find("skillgems", "BaseItemTypesKey", baseId);
            Map<String, Object> gemRow = rowOf(gemFound);
            Object[] base = find("baseitemtypes", "Id", baseId);
            add("gem", key, "Name", rowOf(base).get("Name"), "baseitemtypes", base[0]);
            add("gem", key, "ItemExperienceType", refId(gemRow.get("ItemExperienceType")), "skillgems", gemFound[0]);
            for (String field : new String[]{"StrengthRequirementPercent", "DexterityRequirementPercent",
                    "IntelligenceRequirementPercent"}) {
                add("gem", key, field, gemRow.get(field), "skillgems", gemFound[0]);
            }
            Object[] effectFound = find("gemeffects", "Id", refIds(gemRow.get("GemVariants")).get(0));
            TreeSet<String> tags = new TreeSet<>();
            for (String tag : refIds(rowOf(effectFound).get("GemTags"))) {
                if (!tagNames.get(tag).isEmpty()) {
                    tags.add(tagNames.get(tag));
                }
            }
            add("gem", key, "GemTags", new ArrayList<>(tags), "gemeffects", effectFound[0]);
            String effect = refId(rowOf(effectFound).get("GrantedEffect"));
            Object[] granted = find("grantedeffects", "Id", effect);
            boolean support = Boolean.TRUE.equals(rowOf(granted).get("IsSupport"));
            if (CAST_TIME_GEMS.contains(key)) {
                add("gem", key, "CastTime", rowOf(granted).get("CastTime"), "grantedeffects", granted[0]);
            }
            Map<Long, Object[]> levels = perLevelRows("grantedeffectsperlevel", "GrantedEffect", effect);
            String statSet = GEM_STAT_SET.getOrDefault(key, refId(rowOf(granted).get("StatSet1")));
            Map<Long, Object[]> statLevels = perLevelRows("grantedeffectstatsetsperlevel", "StatSet", statSet);
            for (long level = 1; level <= 6; level++) {
                Object[] levelFound = levels.get(level);
                Map<String, Object> row = rowOf(levelFound);
                Object[] statFound = statLevels.get(level);
                Map<String, Object> statRow = rowOf(statFound);
                String suffix = "_" + level;
                if (((Number) row.get("PlayerLevelReq")).doubleValue() > 0) {
                    add("gem", key, "PlayerLevelReq" + suffix, row.get("PlayerLevelReq"), "grantedeffectsperlevel",
                            levelFound[0]);
                } else {
                    add("gem", key, "PlayerLevelReq" + suffix, statRow.get("PlayerLevelReq"),
                            "grantedeffectstatsetsperlevel", statFound[0]);
                }
                if (support) {
                    if (level == 1) {
                        add("gem", key, "CostMultiplier", row.get("CostMultiplier"), "grantedeffectsperlevel",
                                levelFound[0]);
                    }
                } else {
                    List<String> costTypes = refIds(row.get("CostTypes"));
                    List<?> costAmounts = (List<?>) row.get("CostAmounts");
                    Object mana = costTypes.contains("Mana") ? costAmounts.get(costTypes.indexOf("Mana")) : 0L;
                    add("gem", key, "Mana" + suffix, mana, "grantedeffectsperlevel", levelFound[0]);
                    add("gem", key, "AttackSpeedMultiplier" + suffix, row.get("AttackSpeedMultiplier"),
                            "grantedeffectsperlevel", levelFound[0]);
                    add("gem", key, "Cooldown" + suffix, row.get("Cooldown"), "grantedeffectsperlevel", levelFound[0]);
                    if (integer(row.get("Cooldown")) > 0) {
                        add("gem", key, "CooldownGroup" + suffix, row.get("CooldownGroup"), "grantedeffectsperlevel",
                                levelFound[0]);
                        add("gem", key, "StoredUses" + suffix, row.get("StoredUses"), "grantedeffectsperlevel",
                                levelFound[0]);
                    }
                    if (key.equals("VITALITY")) {
                        add("gem", key, "ManaReservationFlat" + suffix, row.get("ManaReservationFlat"),
                                "grantedeffectsperlevel", levelFound[0]);
                    }
                }
                if (EFFECTIVENESS_GEMS.contains(key)) {
                    add("gem", key, "DamageEffectiveness" + suffix, statRow.get("DamageEffectiveness"),
                            "grantedeffectstatsetsperlevel", statFound[0]);
                }
                for (String[] stat : GEM_STATS.getOrDefault(key, new String[0][])) {
                    Object value = statValue(statRow, stat[1]);
                    add("gem", key, stat[0] + suffix, value == null ? "missing" : value, "grantedeffectstatsetsperlevel",
                            statFound[0]);
                }
            }
        }
    }

    // ------------------------------------------------------------ quests and talk

    private static String[] splitFields(String line) {
        int comment = line.indexOf(" # ");
        String content = (comment >= 0 ? line.substring(0, comment) : line).trim();
        return content.isEmpty() || content.startsWith("#") ? null : content.split(" \\| ");
    }

    private static String orDash(String value) {
        return value == null || value.isEmpty() ? "-" : value;
    }

    private void quest() {
        List<Map<String, Object>> quests = table("quest");
        for (int i = 0; i < 9; i++) {
            Map<String, Object> row = quests.get(i);
            String id = (String) row.get("Id");
            add("quest", id, "Name", row.get("Name"), "quest", i);
            add("quest", id, "Type", refId(row.get("Type")), "quest", i);
            add("quest", id, "Row", (long) i, "quest", i);
        }
        List<Map<String, Object>> states = table("queststates");
        for (int i = 0; i < 73; i++) {
            Map<String, Object> row = states.get(i);
            String key = "state_r" + i;
            add("quest", key, "Quest", refId(row.get("Quest")), "queststates", i);
            add("quest", key, "Order", row.get("Order"), "queststates", i);
            add("quest", key, "FlagsPresent", refIds(row.get("FlagsPresent")), "queststates", i);
            add("quest", key, "FlagsMissing", refIds(row.get("FlagsMissing")), "queststates", i);
            add("quest", key, "Text", row.get("Text"), "queststates", i);
            add("quest", key, "Message", orDash((String) row.get("Message")), "queststates", i);
        }
        List<Map<String, Object>> rewards = table("questrewards");
        for (String line : resourceLines("quest_rewards.txt")) {
            String[] fields = splitFields(line);
            if (fields == null) {
                continue;
            }
            switch (fields[0]) {
                case "offer" -> {
                    Object[] found = find("questrewardoffers", "Id", fields[1]);
                    String key = "offer_" + fields[1];
                    add("quest", key, "QuestFlag", orDash(refId(rowOf(found).get("QuestFlag"))), "questrewardoffers",
                            found[0]);
                    add("quest", key, "QuestKey", refId(rowOf(found).get("QuestKey")), "questrewardoffers", found[0]);
                }
                case "reward" -> {
                    int number = Integer.parseInt(fields[1]);
                    Map<String, Object> row = rewards.get(number);
                    String key = "reward_r" + number;
                    add("quest", key, "RewardOffer", refId(row.get("RewardOffer")), "questrewards", number);
                    add("quest", key, "Characters", refIds(row.get("Characters")), "questrewards", number);
                    add("quest", key, "Reward", refId(row.get("Reward")), "questrewards", number);
                    add("quest", key, "RewardLevel", row.get("RewardLevel"), "questrewards", number);
                    add("quest", key, "RewardStack", row.get("RewardStack"), "questrewards", number);
                }
                case "name" -> {
                    String baseId = "Metadata/Items/" + fields[1];
                    Object[] found = find("baseitemtypes", "Id", baseId);
                    add("quest", "name_" + baseId, "Name", rowOf(found).get("Name"), "baseitemtypes", found[0]);
                }
                default -> {
                }
            }
        }
    }

    private void npcTalk() {
        List<Map<String, Object>> talk = table("npctalk");
        Map<String, Integer> texts = new HashMap<>();
        List<Map<String, Object>> audio = table("npctextaudio");
        for (int i = 0; i < audio.size(); i++) {
            texts.putIfAbsent((String) audio.get(i).get("Id"), i);
        }
        for (String line : resourceLines("npc_talk.txt")) {
            String[] fields = splitFields(line);
            if (fields == null) {
                continue;
            }
            switch (fields[0]) {
                case "npc" -> {
                    Object[] found = find("npcs", "Id", fields[1]);
                    add("npc_talk", "npc_" + fields[1], "Name", rowOf(found).get("Name"), "npcs", found[0]);
                }
                case "option" -> {
                    int number = Integer.parseInt(fields[1]);
                    Map<String, Object> row = talk.get(number);
                    String key = "option_r" + number;
                    add("npc_talk", key, "NPCKey", refId(row.get("NPCKey")), "npctalk", number);
                    add("npc_talk", key, "DialogueOption", row.get("DialogueOption"), "npctalk", number);
                    for (int n = 1; n <= 3; n++) {
                        add("npc_talk", key, "QuestFlag" + n, refIds(row.get("QuestFlag" + n)), "npctalk", number);
                    }
                    for (int n = 4; n <= 5; n++) {
                        add("npc_talk", key, "QuestFlag" + n, orDash(refId(row.get("QuestFlag" + n))), "npctalk", number);
                    }
                    add("npc_talk", key, "Category", refId(row.get("Category")), "npctalk", number);
                    add("npc_talk", key, "NPCTextAudioKeys", refIds(row.get("NPCTextAudioKeys")), "npctalk", number);
                    add("npc_talk", key, "QuestRewardOffersKey", orDash(refId(row.get("QuestRewardOffersKey"))),
                            "npctalk", number);
                }
                case "text" -> {
                    int number = texts.get(fields[1]);
                    Map<String, Object> row = audio.get(number);
                    Object characters = row.get("Characters");
                    List<String> classes = characters instanceof Map<?, ?> || characters instanceof List<?>
                            ? refIds(characters) : List.of(String.valueOf(characters));
                    add("npc_talk", "text_" + fields[1], "Characters", classes, "npctextaudio", number);
                    add("npc_talk", "text_" + fields[1], "Text", row.get("Text"), "npctextaudio", number);
                }
                default -> {
                }
            }
        }
    }

    // ------------------------------------------------------------ vendor, drops, sound, areas

    private void vendor() {
        List<Map<String, Object>> rows = table("goldpricefromitemlevel");
        for (int i = 0; i < 13; i++) {
            add("vendor", fmt(rows.get(i).get("ItemLevel")), "unknown_0", rows.get(i).get("unknown_0"),
                    "goldpricefromitemlevel", i);
        }
    }

    private void drops() {
        String[][] named = {{"magic", "MonsterMagic3", "MonsterMagic4", "MonsterMagic10"},
                {"rare", "MonsterRare3", "MonsterRare4", "MonsterRare11"},
                {"unique", "MonsterUnique3", "MonsterUnique4", "MonsterUnique9"}};
        String[] stats = {"monster_dropped_item_quantity_+%", "monster_dropped_item_rarity_+%",
                "monster_drop_higher_level_gear"};
        String[] fields = {"quantity", "rarity", "higher_level"};
        for (String[] rarity : named) {
            for (int i = 0; i < 3; i++) {
                Object[] value = modStat(rarity[i + 1], stats[i]);
                add("drops", rarity[0], fields[i], value[0], "mods", value[1]);
            }
        }
    }

    private static String baseName(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    private void musicSfx() {
        for (String line : resourceLines("music.txt")) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split(";");
            Object[] found = find("music", "Id", parts[1]);
            add("music_sfx", "music_" + parts[0], "Id", rowOf(found).get("Id"), "music", found[0]);
            add("music_sfx", "music_" + parts[0], "SoundFile", baseName((String) rowOf(found).get("SoundFile")),
                    "music", found[0]);
        }
        for (String line : resourceLines("sfx.txt")) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split(";");
            if (parts[1].equals("-")) {
                continue;
            }
            int number = Integer.parseInt(parts[2].split(" ")[0].substring(1));
            Map<String, Object> row = table(parts[1]).get(number);
            String key = "sfx_" + parts[0];
            add("music_sfx", key, "Id", row.get("Id"), parts[1], number);
            if (parts[1].equals("soundeffects")) {
                String sound = (String) row.get("SoundFile");
                if (sound.isEmpty()) {
                    sound = (String) row.get("SoundFile_2D");
                }
                add("music_sfx", key, "SoundFile", baseName(sound).toLowerCase(Locale.ROOT), parts[1], number);
            }
        }
    }

    private void area() {
        for (String areaId : new String[]{"1_1_1", "1_1_town"}) {
            Object[] found = find("worldareas", "Id", areaId);
            Map<String, Object> row = rowOf(found);
            add("area", areaId, "Name", row.get("Name"), "worldareas", found[0]);
            add("area", areaId, "AreaLevel", row.get("AreaLevel"), "worldareas", found[0]);
            add("area", areaId, "IsTown", row.get("IsTown"), "worldareas", found[0]);
            add("area", areaId, "HasWaypoint", row.get("HasWaypoint"), "worldareas", found[0]);
            add("area", areaId, "Connections_WorldAreasKeys",
                    new ArrayList<>(new TreeSet<>(refIds(row.get("Connections_WorldAreasKeys")))), "worldareas", found[0]);
            add("area", areaId, "ParentTown_WorldAreasKey", orDash(refId(row.get("ParentTown_WorldAreasKey"))),
                    "worldareas", found[0]);
        }
    }

    // ------------------------------------------------------------ passive tree

    static List<Integer> pick(List<Integer> ids, int count, long seed) {
        List<Integer> left = new ArrayList<>(ids);
        List<Integer> picked = new ArrayList<>();
        long x = seed;
        for (int i = 0; i < count; i++) {
            x = (x * 1103515245L + 12345L) % 2147483648L;
            picked.add(left.remove((int) (x % left.size())));
        }
        return picked;
    }

    private static List<Long> numbers(Object text) {
        List<Long> found = new ArrayList<>();
        Matcher matcher = Pattern.compile("-?\\d+").matcher(String.valueOf(text));
        while (matcher.find()) {
            found.add(Long.parseLong(matcher.group()));
        }
        return found;
    }

    // export_passive_tree.read_graph: groups of {x, y, nodes}, a node {id, orbit, index, links...}.
    private static List<List<long[]>> readGraph() {
        ByteBuffer data;
        try {
            data = ByteBuffer.wrap(Files.readAllBytes(Path.of(RAW + "passiveskillgraph.psg"))).order(ByteOrder.LITTLE_ENDIAN);
        } catch (IOException e) {
            throw new RuntimeException("Unable to read the passive tree graph", e);
        }
        data.get();
        data.get();
        int orbits = data.get() & 0xff;
        for (int i = 0; i < orbits; i++) {
            data.get();
        }
        long roots = data.getInt() & 0xffffffffL;
        for (long i = 0; i < roots; i++) {
            data.getInt();
            data.getInt();
        }
        List<List<long[]>> groups = new ArrayList<>();
        long groupCount = data.getInt() & 0xffffffffL;
        for (long g = 0; g < groupCount; g++) {
            data.getFloat();
            data.getFloat();
            data.getInt();
            data.getInt();
            data.get();
            List<long[]> nodes = new ArrayList<>();
            long nodeCount = data.getInt() & 0xffffffffL;
            for (long n = 0; n < nodeCount; n++) {
                long id = data.getInt() & 0xffffffffL;
                long orbit = data.getInt() & 0xffffffffL;
                long index = data.getInt() & 0xffffffffL;
                int linkCount = data.getInt();
                long[] node = new long[3 + linkCount];
                node[0] = id;
                node[1] = orbit;
                node[2] = index;
                for (int l = 0; l < linkCount; l++) {
                    node[3 + l] = data.getInt() & 0xffffffffL;
                    data.getInt();
                }
                nodes.add(node);
            }
            groups.add(nodes);
        }
        if (data.hasRemaining()) {
            throw new IllegalStateException("passiveskillgraph.psg: " + data.remaining() + " bytes left over");
        }
        return groups;
    }

    private void passive() {
        List<Map<String, Object>> passives = table("passiveskills");
        Map<Long, Map<String, Object>> rows = new HashMap<>();
        Map<Long, Integer> rowNumbers = new HashMap<>();
        for (int i = 0; i < passives.size(); i++) {
            long node = Long.parseLong((String) passives.get(i).get("PassiveSkillGraphId"));
            if (!rows.containsKey(node)) {
                rows.put(node, passives.get(i));
                rowNumbers.put(node, i);
            }
        }
        List<String> statIds = new ArrayList<>();
        for (Map<String, Object> row : table("stats")) {
            statIds.add((String) row.get("Id"));
        }
        List<String> classes = new ArrayList<>();
        for (Map<String, Object> row : table("characters")) {
            classes.add(((String) row.get("Name")).toUpperCase(Locale.ROOT));
        }
        StatDescriptions descriptions = new StatDescriptions(List.of(RAW + "passive_desc.txt", RAW + "stat_desc.txt"));
        Map<Long, String> kinds = new LinkedHashMap<>();
        Map<Long, long[]> graph = new HashMap<>();
        for (List<long[]> nodes : readGraph()) {
            for (long[] node : nodes) {
                Map<String, Object> row = rows.get(node[0]);
                if (row == null || !String.valueOf(row.get("AscendancyKey")).isEmpty()
                        || "true".equals(row.get("IsProxyPassive")) || "true".equals(row.get("IsJustIcon"))
                        || "true".equals(row.get("IsMultipleChoiceOption")) || "true".equals(row.get("IsExpansion"))) {
                    continue;
                }
                String kind;
                if (!numbers(row.get("Characters")).isEmpty()) {
                    kind = "START";
                } else if ("true".equals(row.get("IsKeystone"))) {
                    kind = "KEYSTONE";
                } else if ("true".equals(row.get("IsJewelSocket"))) {
                    kind = "JEWEL";
                } else if (!String.valueOf(row.get("MasteryGroup")).isEmpty()) {
                    kind = "MASTERY";
                } else if ("true".equals(row.get("IsNotable"))) {
                    kind = "NOTABLE";
                } else {
                    kind = "NORMAL";
                }
                kinds.put(node[0], kind);
                graph.put(node[0], node);
            }
        }
        Set<List<Long>> links = new LinkedHashSet<>();
        for (Map.Entry<Long, String> entry : kinds.entrySet()) {
            long[] node = graph.get(entry.getKey());
            for (int l = 3; l < node.length; l++) {
                long other = node[l];
                if (kinds.containsKey(other) && other != node[0] && !kinds.get(other).equals("MASTERY")
                        && !entry.getValue().equals("MASTERY")) {
                    links.add(List.of(Math.min(node[0], other), Math.max(node[0], other)));
                }
            }
        }
        Map<Long, List<Long>> neighbours = new HashMap<>();
        for (List<Long> link : links) {
            neighbours.computeIfAbsent(link.get(0), k -> new ArrayList<>()).add(link.get(1));
            neighbours.computeIfAbsent(link.get(1), k -> new ArrayList<>()).add(link.get(0));
        }
        Set<Long> reached = new java.util.HashSet<>();
        List<Long> todo = new ArrayList<>();
        for (Map.Entry<Long, String> entry : kinds.entrySet()) {
            if (entry.getValue().equals("START")) {
                reached.add(entry.getKey());
                todo.add(entry.getKey());
            }
        }
        while (!todo.isEmpty()) {
            for (long other : neighbours.getOrDefault(todo.remove(todo.size() - 1), List.of())) {
                if (reached.add(other)) {
                    todo.add(other);
                }
            }
        }
        int linkCount = 0;
        for (List<Long> link : links) {
            linkCount += reached.contains(link.get(0)) && reached.contains(link.get(1)) ? 1 : 0;
        }
        String allRows = "0-" + (passives.size() - 1);
        add("passive", "tree", "Nodes", (long) reached.size(), "passiveskills", allRows);
        add("passive", "tree", "Links", (long) linkCount, "passiveskills", allRows);
        List<Integer> sorted = new ArrayList<>();
        for (long id : new TreeSet<>(reached)) {
            sorted.add((int) id);
        }
        for (int id : pick(sorted, PASSIVE_SAMPLE, PASSIVE_SEED)) {
            Map<String, Object> row = rows.get((long) id);
            int number = rowNumbers.get((long) id);
            String kind = kinds.get((long) id);
            Map<String, Long> values = new LinkedHashMap<>();
            List<Long> stats = numbers(row.get("Stats"));
            for (int k = 0; k < stats.size(); k++) {
                values.put(statIds.get(stats.get(k).intValue()),
                        k < 5 ? Long.parseLong((String) row.get("Stat" + (k + 1) + "Value")) : 0L);
            }
            String name = kind.equals("START") ? classes.get(numbers(row.get("Characters")).get(0).intValue())
                    : (String) row.get("Name");
            String key = String.valueOf(id);
            add("passive", key, "Name", name, "passiveskills", number);
            add("passive", key, "Kind", kind, "passiveskills", number);
            List<String> described = descriptions.describe(values);
            add("passive", key, "Lines", described.isEmpty() ? "-" : String.join("|", described), "passiveskills", number);
        }
    }

    // export_passive_tree.Descriptions: the English stat description blocks, stat ids -> lines.
    private static final class StatDescriptions {
        private record Variant(List<String> conditions, String text, List<String> handlers) {
        }

        private record Block(List<String> ids, List<Variant> variants) {
        }

        private static final Pattern VARIANT = Pattern.compile("\\s*(.*?)\\s*\"(.*)\"\\s*(.*)$");
        private static final Pattern NUMBERED = Pattern.compile("\\{(\\d+)(:\\+?d)?\\}");
        private final Map<String, Block> byStat = new HashMap<>();

        StatDescriptions(List<String> paths) {
            for (String path : paths) {
                read(path);
            }
        }

        private void read(String path) {
            List<String> lines = new ArrayList<>();
            try {
                for (String line : Files.readString(Path.of(path), StandardCharsets.UTF_8).split("\r\n|\n|\r")) {
                    if (!line.trim().isEmpty()) {
                        lines.add(line);
                    }
                }
            } catch (IOException e) {
                throw new RuntimeException("Unable to read " + path, e);
            }
            int i = 0;
            while (i < lines.size()) {
                if (lines.get(i).trim().startsWith("description")) {
                    String[] idParts = lines.get(i + 1).trim().split("\\s+");
                    List<String> ids = List.of(idParts).subList(1, idParts.length);
                    int count = Integer.parseInt(lines.get(i + 2).trim());
                    List<Variant> variants = new ArrayList<>();
                    for (int k = 0; k < count; k++) {
                        variants.add(variant(lines.get(i + 3 + k), ids.size()));
                    }
                    Block block = new Block(ids, variants);
                    for (String stat : ids) {
                        byStat.putIfAbsent(stat, block);
                    }
                    i += 3 + count;
                } else {
                    i++;
                }
            }
        }

        private static Variant variant(String line, int n) {
            Matcher matcher = VARIANT.matcher(line);
            if (!matcher.matches()) {
                throw new IllegalStateException("Bad description line: " + line);
            }
            List<String> conditions = words(matcher.group(1));
            return new Variant(conditions.subList(0, Math.min(n, conditions.size())), matcher.group(2),
                    words(matcher.group(3)));
        }

        private static List<String> words(String text) {
            String trimmed = text.trim();
            return trimmed.isEmpty() ? List.of() : List.of(trimmed.split("\\s+"));
        }

        private static boolean matches(String condition, long value) {
            if (condition.equals("#")) {
                return true;
            }
            if (condition.startsWith("!")) {
                return value != Long.parseLong(condition.substring(1));
            }
            if (condition.contains("|")) {
                String[] range = condition.split("\\|", -1);
                return (range[0].equals("#") || value >= Long.parseLong(range[0]))
                        && (range[1].equals("#") || value <= Long.parseLong(range[1]));
            }
            return value == Long.parseLong(condition);
        }

        List<String> describe(Map<String, Long> values) {
            List<String> lines = new ArrayList<>();
            Set<String> done = new java.util.HashSet<>();
            for (String stat : values.keySet()) {
                if (done.contains(stat) || !byStat.containsKey(stat)) {
                    continue;
                }
                Block block = byStat.get(stat);
                List<Long> vals = new ArrayList<>();
                for (String id : block.ids()) {
                    vals.add(values.getOrDefault(id, 0L));
                }
                done.addAll(block.ids());
                for (Variant variant : block.variants()) {
                    boolean all = true;
                    for (int c = 0; c < Math.min(variant.conditions().size(), vals.size()); c++) {
                        all &= matches(variant.conditions().get(c), vals.get(c));
                    }
                    if (all) {
                        lines.addAll(List.of(format(variant.text(), vals, variant.handlers()).split("\\\\n", -1)));
                        break;
                    }
                }
            }
            return lines;
        }

        private static String format(String text, List<Long> vals, List<String> handlers) {
            double[] shown = new double[vals.size()];
            for (int i = 0; i < shown.length; i++) {
                shown[i] = vals.get(i);
            }
            int k = 0;
            while (k < handlers.size()) {
                String name = handlers.get(k);
                int idx;
                if (k + 1 < handlers.size() && handlers.get(k + 1).matches("\\d+")) {
                    idx = Integer.parseInt(handlers.get(k + 1)) - 1;
                    k += 2;
                } else {
                    k += 1;
                    continue;
                }
                if (idx >= shown.length) {
                    continue;
                }
                shown[idx] = handled(name, shown[idx]);
            }
            Matcher numbered = NUMBERED.matcher(text);
            StringBuilder out = new StringBuilder();
            while (numbered.find()) {
                int idx = Integer.parseInt(numbered.group(1));
                boolean plus = ":+d".equals(numbered.group(2));
                numbered.appendReplacement(out, Matcher.quoteReplacement(idx < shown.length
                        ? shownNumber(shown[idx], plus) : numbered.group()));
            }
            numbered.appendTail(out);
            String result = out.toString();
            StringBuilder empty = new StringBuilder();
            int counter = 0;
            int at = 0;
            while (true) {
                int found = result.indexOf("{}", at);
                if (found < 0) {
                    empty.append(result.substring(at));
                    break;
                }
                empty.append(result, at, found).append(counter < shown.length ? shownNumber(shown[counter], false) : "");
                counter++;
                at = found + 2;
            }
            return empty.toString().replace("%%", "%");
        }

        private static double handled(String name, double v) {
            return switch (name) {
                case "negate" -> -v;
                case "negate_and_double" -> -2 * v;
                case "double" -> 2 * v;
                case "divide_by_one_hundred", "divide_by_one_hundred_2dp", "divide_by_one_hundred_2dp_if_required" -> v / 100;
                case "divide_by_ten_0dp", "divide_by_ten_1dp", "divide_by_ten_1dp_if_required" -> v / 10;
                case "per_minute_to_per_second", "per_minute_to_per_second_0dp", "per_minute_to_per_second_1dp",
                        "per_minute_to_per_second_2dp", "per_minute_to_per_second_2dp_if_required" -> v / 60;
                case "milliseconds_to_seconds", "milliseconds_to_seconds_0dp", "milliseconds_to_seconds_1dp",
                        "milliseconds_to_seconds_2dp", "milliseconds_to_seconds_2dp_if_required" -> v / 1000;
                case "deciseconds_to_seconds" -> v / 10;
                case "multiplicative_damage_modifier" -> v + 100;
                case "times_twenty" -> v * 20;
                case "30%_of_value" -> v * 0.3;
                case "60%_of_value" -> v * 0.6;
                default -> v;
            };
        }

        private static String shownNumber(double v, boolean plus) {
            String text;
            if (Math.abs(v - Math.rint(v)) < 1e-6) {
                text = String.valueOf((long) Math.rint(v));
            } else {
                text = String.format(Locale.ROOT, "%.2f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
            }
            return plus && v >= 0 ? "+" + text : text;
        }
    }
}
