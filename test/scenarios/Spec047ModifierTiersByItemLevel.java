package scenarios;

import Exile.items.BaseData;
import Exile.items.Equipment;
import Exile.items.EquipmentSlot;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.items.ItemMod;
import Exile.items.ItemStats;
import Exile.ui.ItemTooltip;
import Exile.items.ItemWord;
import Exile.items.Rarity;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 047-modifier-tiers-by-item-level:
// Magic and rare items roll modifiers from the game's mod table, limited by item level and base tags.
public final class Spec047ModifierTiersByItemLevel {
    private Spec047ModifierTiersByItemLevel() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("mod_tiers_rolls", ModTiersRolls::new);
        registry.register("mod_tiers_tooltips", ModTiersTooltips::new);
        registry.register("mod_tiers_frame_time", ModTiersFrameTime::new);
    }

    // Test only: resources/item_mods.txt and item_words.txt as tools/export_item_mods.py writes
    // them, rebuilt here from the same tables (T:mods, T:baseitemtypes, T:words), the same
    // Metadata/Items .it files and the script's own TEMPLATES table (read from the script), to
    // compare with the files the game reads, line by line.
    static final class ItemModTables {
        static final String SCRIPT = "tools/export_item_mods.py";
        static final String METADATA = "C:/Projects/poe-extract/out/raw/";
        static final int HIGHEST_LEVEL = 13;
        final java.util.List<Map<String, Object>> mods = GameTable.read("mods");
        final java.util.List<Map<String, Object>> bases = GameTable.read("baseitemtypes");
        final java.util.List<Map<String, Object>> words = GameTable.read("words");
        // Stat ids of a template -> its text, in the order of the script.
        final Map<java.util.List<String>, String> templates = new java.util.LinkedHashMap<>();
        final Map<String, Integer> missing = new java.util.TreeMap<>();
        final java.util.List<String> modLines = new java.util.ArrayList<>();
        final java.util.List<String> baseLines = new java.util.ArrayList<>();
        final java.util.List<String> wordLines = new java.util.ArrayList<>();
        // Level -> count, for prefixes and suffixes.
        final Map<Integer, Integer> prefixes = new java.util.TreeMap<>();
        final Map<Integer, Integer> suffixes = new java.util.TreeMap<>();
        final Map<String, Integer> wordCounts = new java.util.LinkedHashMap<>();
        // The same filter with the essence-only rows kept, and with every level (for the notes).
        int withEssence;
        int essenceOnly;
        private final Map<String, java.util.List<String>> itTags = new java.util.HashMap<>();

        ItemModTables() {
            readTemplates();
            Map<String, Integer> baseRow = new java.util.HashMap<>();
            for (int i = 0; i < bases.size(); i++) {
                baseRow.put((String) bases.get(i).get("Id"), i);
            }
            for (BaseData base : BaseData.all()) {
                int number = baseRow.get(base.id());
                Map<String, Object> row = bases.get(number);
                java.util.List<String> tags = new java.util.ArrayList<>(GameTable.refIds(row.get("TagsKeys")));
                String parent = (String) row.get("InheritsFrom");
                for (String tag : inherited(parent)) {
                    if (!tags.contains(tag)) {
                        tags.add(tag);
                    }
                }
                baseLines.add(String.join("\t", "tags", base.id(), listed(tags), parent, "r" + number));
            }
            for (int number = 0; number < mods.size(); number++) {
                Map<String, Object> row = mods.get(number);
                String kind = GameTable.refId(row.get("GenerationType"));
                boolean itemAffix = "ITEM".equals(GameTable.refId(row.get("Domain")))
                        && ("PREFIX".equals(kind) || "SUFFIX".equals(kind)) && GameTable.number(row, "Level") <= HIGHEST_LEVEL;
                if (!itemAffix) {
                    continue;
                }
                withEssence++;
                if (Boolean.TRUE.equals(row.get("IsEssenceOnlyModifier"))) {
                    essenceOnly++;
                    continue;
                }
                int level = GameTable.number(row, "Level");
                ("PREFIX".equals(kind) ? prefixes : suffixes).merge(level, 1, Integer::sum);
                java.util.List<String> statIds = new java.util.ArrayList<>();
                java.util.List<String> stats = new java.util.ArrayList<>();
                for (int n = 1; n <= 8; n++) {
                    String stat = GameTable.refId(row.get("StatsKey" + n));
                    if (stat != null) {
                        statIds.add(stat);
                        stats.add(stat + ":" + GameTable.number(row, "Stat" + n + "Min") + ":"
                                + GameTable.number(row, "Stat" + n + "Max"));
                    }
                }
                java.util.List<String> weights = new java.util.ArrayList<>();
                for (Object weight : (java.util.List<?>) row.get("SpawnWeight_Values")) {
                    weights.add(String.valueOf(weight));
                }
                modLines.add(String.join("\t", "mod", (String) row.get("Id"), (String) row.get("Name"), "" + level,
                        kind.toLowerCase(java.util.Locale.ROOT), listed(GameTable.refIds(row.get("Families"))),
                        listed(stats), String.join("|", linesOf(statIds)),
                        listed(GameTable.refIds(row.get("SpawnWeight_TagsKeys"))), listed(weights), "r" + number));
            }
            for (int number = 0; number < words.size(); number++) {
                Map<String, Object> row = words.get(number);
                String list = GameTable.refId(row.get("Wordlist"));
                if (!ItemWord.FIRST.equals(list) && !ItemWord.SECOND.equals(list)) {
                    continue;
                }
                wordCounts.merge(list, 1, Integer::sum);
                java.util.List<String> weights = new java.util.ArrayList<>();
                for (Object weight : (java.util.List<?>) row.get("SpawnWeight_Values")) {
                    weights.add(String.valueOf(weight));
                }
                wordLines.add(String.join("\t", "word", list, ((String) row.get("Text")).strip(),
                        listed(GameTable.refIds(row.get("SpawnWeight_Tags"))), listed(weights), "r" + number));
            }
        }

        int prefixCount() {
            return sum(prefixes);
        }

        int suffixCount() {
            return sum(suffixes);
        }

        private static int sum(Map<Integer, Integer> counts) {
            int total = 0;
            for (int count : counts.values()) {
                total += count;
            }
            return total;
        }

        // The TEMPLATES table of the export script: ('stat', ...): 'line', one entry at a time.
        private void readTemplates() {
            String text;
            try {
                // Windows line ends when git checks the script out with them.
                text = java.nio.file.Files.readString(java.nio.file.Path.of(SCRIPT)).replace("\r\n", "\n");
            } catch (java.io.IOException e) {
                throw new RuntimeException("Unable to read " + SCRIPT, e);
            }
            int start = text.indexOf("TEMPLATES = {");
            String block = text.substring(start, text.indexOf("\n}\n", start));
            java.util.regex.Matcher entry = java.util.regex.Pattern.compile(
                    "\\(\\s*('[^']*'(?:\\s*,\\s*'[^']*')*)\\s*,?\\s*\\)\\s*:\\s*'([^']*)'").matcher(block);
            while (entry.find()) {
                java.util.List<String> key = new java.util.ArrayList<>();
                java.util.regex.Matcher id = java.util.regex.Pattern.compile("'([^']*)'").matcher(entry.group(1));
                while (id.find()) {
                    key.add(id.group(1));
                }
                templates.put(key, entry.group(2));
            }
        }

        // As the script's lines_of: the longest template whose stats the mod has (one of a single
        // stat only for the first stat left), then the next; a stat with no template keeps its id.
        private java.util.List<String> linesOf(java.util.List<String> ids) {
            java.util.List<java.util.List<String>> keys = new java.util.ArrayList<>(templates.keySet());
            keys.sort((a, b) -> b.size() - a.size());
            java.util.List<Integer> left = new java.util.ArrayList<>();
            for (int i = 0; i < ids.size(); i++) {
                left.add(i);
            }
            java.util.List<String> lines = new java.util.ArrayList<>();
            while (!left.isEmpty()) {
                boolean found = false;
                for (java.util.List<String> key : keys) {
                    java.util.List<String> leftIds = new java.util.ArrayList<>();
                    for (int i : left) {
                        leftIds.add(ids.get(i));
                    }
                    if (!leftIds.containsAll(key)) {
                        continue;
                    }
                    java.util.List<Integer> places = new java.util.ArrayList<>();
                    for (String k : key) {
                        for (int i : left) {
                            if (ids.get(i).equals(k)) {
                                places.add(i);
                                break;
                            }
                        }
                    }
                    if (!places.get(0).equals(left.get(0)) && key.size() == 1) {
                        continue;
                    }
                    String text = templates.get(key);
                    for (int number = 0; number < places.size(); number++) {
                        text = text.replace("{" + number, "{@" + places.get(number));
                    }
                    lines.addAll(java.util.List.of(text.replace("{@", "{").split("\\|")));
                    left.removeAll(places);
                    found = true;
                    break;
                }
                if (!found) {
                    int first = left.remove(0);
                    missing.merge(ids.get(first), 1, Integer::sum);
                    lines.add(ids.get(first) + " {" + first + "}");
                }
            }
            return lines;
        }

        // The "tag =" lines of a Metadata/Items .it file after its parent's ("remove_tag =" takes one away).
        private java.util.List<String> inherited(String path) {
            java.util.List<String> known = itTags.get(path);
            if (known != null) {
                return known;
            }
            String text;
            try {
                // The files are UTF-16 with a byte order mark.
                text = new String(java.nio.file.Files.readAllBytes(java.nio.file.Path.of(METADATA
                        + path.toLowerCase(java.util.Locale.ROOT) + ".it")), java.nio.charset.StandardCharsets.UTF_16);
            } catch (java.io.IOException e) {
                throw new RuntimeException("Unable to read " + path + ".it (extract it first, see " + SCRIPT + ")", e);
            }
            java.util.List<String> tags = new java.util.ArrayList<>();
            java.util.List<String> removed = new java.util.ArrayList<>();
            for (String raw : text.split("\\R")) {
                String line = raw.strip();
                if (line.startsWith("extends ")) {
                    String parent = line.split("\"")[1];
                    if (!parent.equals("nothing")) {
                        tags = new java.util.ArrayList<>(inherited(parent));
                    }
                } else if (line.startsWith("tag = ")) {
                    tags.add(line.split("\"")[1]);
                } else if (line.startsWith("remove_tag = ")) {
                    removed.add(line.split("\"")[1]);
                }
            }
            tags.removeAll(removed);
            itTags.put(path, tags);
            return tags;
        }

        // The whole of item_mods.txt, header included, as the export script writes it.
        String modsFileText() {
            java.util.List<String> byLevel = new java.util.ArrayList<>();
            for (int level = 1; level <= HIGHEST_LEVEL; level++) {
                byLevel.add("level " + level + ": " + prefixes.getOrDefault(level, 0) + " prefixes, "
                        + suffixes.getOrDefault(level, 0) + " suffixes");
            }
            java.util.List<String> all = new java.util.ArrayList<>(java.util.List.of(
                    "# The item prefixes and suffixes of PoE 1 with Level 1 to 13: every T:mods row with Domain ITEM,",
                    "# GenerationType PREFIX or SUFFIX, Level <= 13 and IsEssenceOnlyModifier false, in the table's order;",
                    "# then the full tags of each base of item_bases.txt. Written by tools/export_item_mods.py from the",
                    "# tables dumped by poe_data_tools (T:mods, T:baseitemtypes) and the Metadata/Items .it files; do not",
                    "# edit by hand. Fields are separated by tabs; \"-\" is an empty list.",
                    "#",
                    "# mod <Id> <Name> <Level> <prefix|suffix> <Families> <stats> <lines> <spawn tags> <spawn weights> <row>",
                    "#   Id, Name, Level, GenerationType, Families (T:modfamily Ids): T:mods",
                    "#   stats: StatsKey1.. with Stat1Min..Stat1Max as <stat id>:<min>:<max>, the used ones only",
                    "#   lines: the tooltip line templates joined by \"|\"; {i} is the rolled value of stat i, {i/60} that",
                    "#     value divided by 60 (from the TEMPLATES table of the script; a stat with no template is",
                    "#     written as its id followed by its value)",
                    "#   spawn tags, spawn weights: SpawnWeight_TagsKeys (T:tags Ids) and SpawnWeight_Values, in the",
                    "#     table's order: the first tag the base has gives the weight",
                    "#   row: the T:mods row",
                    "# tags <base Id> <tags> <InheritsFrom> <row>",
                    "#   tags: T:baseitemtypes TagsKeys, then the \"tag =\" lines of the InheritsFrom file and its parents",
                    "#",
                    "# Count: " + prefixCount() + " prefixes, " + suffixCount() + " suffixes, "
                            + (prefixCount() + suffixCount()) + " in all",
                    "# By level: " + String.join("; ", byLevel)));
            all.addAll(modLines);
            all.addAll(baseLines);
            return String.join("\n", all) + "\n";
        }

        // The whole of item_words.txt.
        String wordsFileText() {
            java.util.List<String> all = new java.util.ArrayList<>(java.util.List.of(
                    "# The words of rare item names in PoE 1: every T:words row of the word lists ITEM_PREFIX and ITEM_SUFFIX,",
                    "# in the table's order. Written by tools/export_item_mods.py; do not edit by hand. Tab-separated.",
                    "#",
                    "# word <Wordlist> <Text> <spawn tags> <spawn weights> <row>",
                    "#   Text without its leading space; SpawnWeight_Tags (T:tags Ids) and SpawnWeight_Values in order:",
                    "#   the first tag the base has gives the weight",
                    "#",
                    "# Count: ITEM_PREFIX " + wordCounts.getOrDefault(ItemWord.FIRST, 0) + ", ITEM_SUFFIX "
                            + wordCounts.getOrDefault(ItemWord.SECOND, 0)));
            all.addAll(wordLines);
            return String.join("\n", all) + "\n";
        }

        private static String listed(java.util.List<String> values) {
            return values.isEmpty() ? "-" : String.join(",", values);
        }
    }

    // AC1-AC8, AC10: the data file against T:mods, and the rolls of the new roller (fixed seeds).
    static class ModTiersRolls extends ModTiersScript {
        @Override
        protected String name() {
            return "mod_tiers_rolls";
        }

        @Override
        protected void script() {
            then(1, () -> {
                fileAgainstTables();
                limits();
                spread();
                tiers();
                weighting();
                ranges();
                names();
                worn();
                dataDriven();
            });
            // The capture tool needs one picture; the checks above are all in the notes.
            then(2, () -> FrameCapture.request("mod_tiers_rolls"));
        }

        // AC1: the file's counts against T:mods, the file against the rebuilt one, the stats.
        private void fileAgainstTables() {
            long start = System.nanoTime();
            ItemModTables tables = new ItemModTables();
            note(String.format(java.util.Locale.ROOT, "tables read in %.0f ms (test only): mods %d rows, baseitemtypes %d, "
                    + "words %d", (System.nanoTime() - start) / 1e6, tables.mods.size(), tables.bases.size(),
                    tables.words.size()));
            writeRebuilt(tables);
            int filePrefixes = 0;
            int fileSuffixes = 0;
            for (ItemMod mod : ItemMod.all()) {
                if (mod.prefix()) {
                    filePrefixes++;
                } else {
                    fileSuffixes++;
                }
            }
            note("AC1 prefixes: file " + filePrefixes + ", T:mods (Domain ITEM, GenerationType PREFIX, Level <= 13, not "
                    + "IsEssenceOnlyModifier) " + tables.prefixCount() + ": equal = " + (filePrefixes == tables.prefixCount()));
            note("AC1 suffixes: file " + fileSuffixes + ", T:mods (same, SUFFIX) " + tables.suffixCount() + ": equal = "
                    + (fileSuffixes == tables.suffixCount()));
            int total = filePrefixes + fileSuffixes;
            note("AC1 total: file " + total + ", table " + (tables.prefixCount() + tables.suffixCount()) + ": equal = "
                    + (total == tables.prefixCount() + tables.suffixCount()) + "; the TODO's count 443 (difference "
                    + (total - 443) + "); T:mods rows of the same filter with the essence-only ones kept: "
                    + tables.withEssence + " (" + tables.essenceOnly + " essence-only rows removed; difference from 443: "
                    + (tables.withEssence - 443) + ")");
            java.util.List<String> byLevel = new java.util.ArrayList<>();
            for (int level = 1; level <= 13; level++) {
                int p = 0;
                int s = 0;
                for (ItemMod mod : ItemMod.all()) {
                    if (mod.level() == level) {
                        p += mod.prefix() ? 1 : 0;
                        s += mod.prefix() ? 0 : 1;
                    }
                }
                byLevel.add("level " + level + " " + p + "P/" + s + "S");
            }
            note("AC1 file by level (test hook): " + String.join(", ", byLevel));
            compare("item_mods.txt", tables.modsFileText(), ItemMod.FILE);
            compare("item_words.txt", tables.wordsFileText(), ItemWord.FILE);
            note("line templates read from " + ItemModTables.SCRIPT + ": " + tables.templates.size()
                    + "; stat ids with no line template: " + tables.missing.size() + " " + tables.missing);
            // The modifiers that can roll on at least one base of item_bases.txt, and their stats.
            java.util.Set<String> rollable = new java.util.TreeSet<>();
            int rollableMods = 0;
            for (ItemMod mod : ItemMod.all()) {
                boolean any = false;
                for (BaseData base : BaseData.all()) {
                    any |= mod.weightOn(ItemMod.tagsOf(base.id())) > 0;
                }
                if (any) {
                    rollableMods++;
                    for (ItemMod.StatRange range : mod.stats()) {
                        rollable.add(range.stat());
                    }
                }
            }
            java.util.Set<String> missingRollable = new java.util.TreeSet<>(tables.missing.keySet());
            missingRollable.retainAll(rollable);
            note("modifiers that can roll on at least one base of item_bases.txt: " + rollableMods + " of "
                    + ItemMod.all().size() + " (the others need tags no base has: fishing rods, jewels, special drops); "
                    + "their stats with no line template: " + missingRollable.size() + " " + missingRollable);
            // Stats used by the kept modifiers, with or without an effect.
            Map<String, Integer> used = new java.util.TreeMap<>();
            for (ItemMod mod : ItemMod.all()) {
                for (ItemMod.StatRange range : mod.stats()) {
                    used.merge(range.stat(), 1, Integer::sum);
                }
            }
            Map<String, Integer> effect = new java.util.TreeMap<>();
            Map<String, Integer> textOnly = new java.util.TreeMap<>();
            for (Map.Entry<String, Integer> entry : used.entrySet()) {
                (ItemStats.hasEffect(entry.getKey()) ? effect : textOnly).put(entry.getKey(), entry.getValue());
            }
            note("stats with an effect (stat id = number of modifiers): " + effect.size() + " " + effect);
            note("stats text-only (stat id = number of modifiers): " + textOnly.size() + " " + textOnly);
            note("base tags (item_mods.txt tags lines): Plate Vest " + ItemGenerator.tagsOf(ItemBase.PLATE_VEST)
                    + ", Iron Hat " + ItemGenerator.tagsOf(ItemBase.IRON_HAT) + ", Driftwood Club "
                    + ItemGenerator.tagsOf(ItemBase.DRIFTWOOD_CLUB) + ", Iron Ring " + ItemGenerator.tagsOf(ItemBase.IRON_RING));
        }

        private void writeRebuilt(ItemModTables tables) {
            try {
                java.nio.file.Path mods = captureFile("item_mods_from_tables.txt");
                if (mods != null) {
                    java.nio.file.Files.writeString(mods, tables.modsFileText());
                    java.nio.file.Files.writeString(captureFile("item_words_from_tables.txt"), tables.wordsFileText());
                }
            } catch (java.io.IOException e) {
                note("could not write the rebuilt files: " + e.getMessage());
            }
        }

        // The committed file against the rebuilt text, line by line.
        private void compare(String label, String rebuilt, String file) {
            java.util.List<String> want = java.util.List.of(rebuilt.split("\n"));
            java.util.List<String> have = GameFiles.readLines(file);
            int differ = 0;
            String first = "none";
            for (int i = 0; i < Math.max(want.size(), have.size()); i++) {
                String a = i < want.size() ? want.get(i) : "(missing)";
                String b = i < have.size() ? have.get(i) : "(missing)";
                if (!a.equals(b)) {
                    if (differ == 0) {
                        first = "line " + (i + 1) + ": file \"" + b + "\", tables \"" + a + "\"";
                    }
                    differ++;
                }
            }
            note("AC1 " + label + " against the file rebuilt from the tables: " + have.size() + " lines in the file, "
                    + want.size() + " rebuilt, lines that differ " + differ + " (same = " + (differ == 0) + "); first "
                    + "difference: " + first);
        }

        // AC2: item level, spawn weight and family rules over 2 000 rolls of each kind.
        private void limits() {
            java.util.List<String> tags = ItemGenerator.tagsOf(ItemBase.PLATE_VEST);
            for (Rarity rarity : java.util.List.of(Rarity.MAGIC, Rarity.RARE)) {
                for (int level : new int[]{1, 13}) {
                    int highest = 0;
                    int weightZero = 0;
                    int sameFamily = 0;
                    for (Item item : ItemGenerator.rolls(ItemBase.PLATE_VEST, rarity, level, ROLLS, SEED + level)) {
                        java.util.List<Item.Affix> affixes = item.getAffixes();
                        for (int i = 0; i < affixes.size(); i++) {
                            ItemMod mod = affixes.get(i).mod();
                            highest = Math.max(highest, mod.level());
                            weightZero += mod.weightOn(tags) == 0 ? 1 : 0;
                            for (int j = i + 1; j < affixes.size(); j++) {
                                sameFamily += mod.sharesFamilyWith(affixes.get(j).mod()) ? 1 : 0;
                            }
                        }
                    }
                    note("AC2 " + ROLLS + " " + rarity + " Plate Vests at item level " + level + ": max level seen = "
                            + highest + " <= item level = " + (highest <= level) + "; weight-0 seen = " + weightZero
                            + "; pairs sharing a family = " + sameFamily);
                }
            }
        }

        // AC3: how many modifiers, and of which kind, at item levels 13 and 1.
        private void spread() {
            for (int level : new int[]{13, 1}) {
                ItemGenerator generator = new ItemGenerator(new java.util.Random(SEED));
                int[] magic = new int[7];
                int tooManyMagic = 0;
                for (int i = 0; i < ROLLS; i++) {
                    Item item = generator.make(ItemBase.PLATE_VEST, Rarity.MAGIC, level);
                    magic[item.getAffixes().size()]++;
                    tooManyMagic += count(item, true) > 1 || count(item, false) > 1 ? 1 : 0;
                }
                int shortMagic = generator.getShortItems();
                int[] rare = new int[7];
                int tooManyRare = 0;
                for (int i = 0; i < ROLLS; i++) {
                    Item item = generator.make(ItemBase.PLATE_VEST, Rarity.RARE, level);
                    rare[item.getAffixes().size()]++;
                    tooManyRare += count(item, true) > 3 || count(item, false) > 3 ? 1 : 0;
                }
                int shortRare = generator.getShortItems() - shortMagic;
                note("AC3 item level " + level + " magic Plate Vests (" + ROLLS + "): 1 modifier " + magic[1] + " ("
                        + share(magic[1], ROLLS) + "), 2 modifiers " + magic[2] + " (" + share(magic[2], ROLLS)
                        + "), 0 modifiers " + magic[0] + "; each 40-60 % = " + (between(magic[1], ROLLS, 40, 60)
                        && between(magic[2], ROLLS, 40, 60)) + "; items with more than 1 prefix or 1 suffix = "
                        + tooManyMagic + "; items with fewer modifiers than asked (nothing left) = " + shortMagic);
                note("AC3 item level " + level + " rare Plate Vests (" + ROLLS + "): 4 modifiers " + rare[4] + " ("
                        + share(rare[4], ROLLS) + "), 5 " + rare[5] + " (" + share(rare[5], ROLLS) + "), 6 " + rare[6]
                        + " (" + share(rare[6], ROLLS) + "), fewer than 4: " + (rare[0] + rare[1] + rare[2] + rare[3])
                        + "; each 25-42 % = " + (between(rare[4], ROLLS, 25, 42) && between(rare[5], ROLLS, 25, 42)
                        && between(rare[6], ROLLS, 25, 42)) + "; items with more than 3 prefixes or 3 suffixes = "
                        + tooManyRare + "; items with fewer modifiers than asked (nothing left) = " + shortRare);
            }
        }

        // AC4: higher tiers only at a higher item level.
        private void tiers() {
            java.util.Set<String> atOne = seen(1);
            java.util.Set<String> atThirteen = seen(13);
            note("AC4 distinct modifiers seen on " + ROLLS + " magic + " + ROLLS + " rare Plate Vests: item level 1 "
                    + atOne.size() + " " + atOne + "; item level 13 " + atThirteen.size() + " (larger = "
                    + (atThirteen.size() > atOne.size()) + ")");
            ItemMod one = ItemMod.get("IncreasedLife1");
            ItemMod two = ItemMod.get("IncreasedLife2");
            ItemMod zero = ItemMod.get("IncreasedLife0");
            note("AC4 the life tiers (T:mods): " + zero.id() + " \"" + zero.name() + "\" level " + zero.level() + " "
                    + zero.stats() + " " + zero.row() + "; " + one.id() + " \"" + one.name() + "\" level " + one.level()
                    + " " + one.stats() + " " + one.row() + "; the first tier above it: " + two.id() + " \"" + two.name()
                    + "\" level " + two.level() + " " + two.stats() + " " + two.row());
            StringBuilder counts = new StringBuilder();
            boolean right = true;
            for (int level : new int[]{1, one.level() - 1, one.level(), two.level() - 1, two.level(), 13}) {
                int ones = 0;
                int twos = 0;
                for (Item item : ItemGenerator.rolls(ItemBase.PLATE_VEST, Rarity.MAGIC, level, ROLLS, SEED + 100 + level)) {
                    for (Item.Affix affix : item.getAffixes()) {
                        ones += affix.mod() == one ? 1 : 0;
                        twos += affix.mod() == two ? 1 : 0;
                    }
                }
                right &= (level < one.level()) == (ones == 0) && (level < two.level()) == (twos == 0);
                counts.append(" item level ").append(level).append(": ").append(one.id()).append(' ').append(ones)
                        .append(", ").append(two.id()).append(' ').append(twos).append(';');
            }
            note("AC4 " + ROLLS + " magic Plate Vests at each level:" + counts + " (0 below each Level and above 0 from it = "
                    + right + ")");
        }

        private static java.util.Set<String> seen(int level) {
            java.util.Set<String> ids = new java.util.TreeSet<>();
            for (Rarity rarity : java.util.List.of(Rarity.MAGIC, Rarity.RARE)) {
                for (Item item : ItemGenerator.rolls(ItemBase.PLATE_VEST, rarity, level, ROLLS, SEED + 7)) {
                    for (Item.Affix affix : item.getAffixes()) {
                        ids.add(affix.modId());
                    }
                }
            }
            return ids;
        }

        // AC5: the first modifier of an item level 13 magic helmet, 5 000 times, against the weights.
        private void weighting() {
            ItemGenerator generator = new ItemGenerator(new java.util.Random(SEED));
            Map<ItemMod, Integer> weights = generator.weightsOf(ItemBase.IRON_HAT, 13);
            long total = 0;
            for (int weight : weights.values()) {
                total += weight;
            }
            int picks = 5000;
            Map<ItemMod, Integer> seen = new java.util.HashMap<>();
            for (int i = 0; i < picks; i++) {
                seen.merge(generator.pickFirst(ItemBase.IRON_HAT, 13), 1, Integer::sum);
            }
            // The pair: the life tier IncreasedLife1, and the modifier with the most different weight.
            ItemMod life = ItemMod.get("IncreasedLife1");
            ItemMod other = null;
            for (ItemMod mod : weights.keySet()) {
                if (other == null || Math.abs(weights.get(mod) - weights.get(life))
                        > Math.abs(weights.get(other) - weights.get(life))) {
                    other = mod;
                }
            }
            double worst = 0;
            for (ItemMod mod : weights.keySet()) {
                double expected = 100.0 * weights.get(mod) / total;
                double measured = 100.0 * seen.getOrDefault(mod, 0) / picks;
                worst = Math.max(worst, Math.abs(expected - measured));
            }
            StringBuilder pair = new StringBuilder();
            boolean within = true;
            for (ItemMod mod : java.util.List.of(life, other)) {
                double expected = 100.0 * weights.get(mod) / total;
                double measured = 100.0 * seen.getOrDefault(mod, 0) / picks;
                within &= Math.abs(expected - measured) <= 3;
                pair.append(String.format(java.util.Locale.ROOT, " %s \"%s\" weight %d: expected %.2f %%, measured %.2f %%;",
                        mod.id(), mod.name(), weights.get(mod), expected, measured));
            }
            note(String.format(java.util.Locale.ROOT, "AC5 %d first modifiers of item level 13 magic Iron Hats (tags %s): "
                            + "%d modifiers can roll, total weight %d;%s within 3 points = %b; largest gap over all %d "
                            + "modifiers %.2f points", picks, ItemGenerator.tagsOf(ItemBase.IRON_HAT), weights.size(), total,
                    pair, within, weights.size(), worst));
        }

        // AC6: every rolled value inside its table range; one modifier's ends reached.
        private void ranges() {
            int outside = 0;
            int values = 0;
            for (Rarity rarity : java.util.List.of(Rarity.MAGIC, Rarity.RARE)) {
                for (Item item : ItemGenerator.rolls(ItemBase.PLATE_VEST, rarity, 13, ROLLS / 2, SEED + 9)) {
                    for (Item.Affix affix : item.getAffixes()) {
                        for (int i = 0; i < affix.values().length; i++) {
                            ItemMod.StatRange range = affix.mod().stats().get(i);
                            int low = Math.min(range.min(), range.max());
                            int high = Math.max(range.min(), range.max());
                            outside += affix.values()[i] < low || affix.values()[i] > high ? 1 : 0;
                            values++;
                        }
                    }
                }
            }
            note("AC6 " + ROLLS + " Plate Vests at item level 13 (" + ROLLS / 2 + " magic, " + ROLLS / 2 + " rare): "
                    + values + " rolled values, out of range = " + outside);
            ItemMod life = ItemMod.get("IncreasedLife1");
            ItemGenerator generator = new ItemGenerator(new java.util.Random(SEED));
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            int[] seen = new int[200];
            for (int i = 0; i < 5000; i++) {
                int value = generator.rollOf(life).values()[0];
                low = Math.min(low, value);
                high = Math.max(high, value);
                seen[value]++;
            }
            ItemMod.StatRange range = life.stats().get(0);
            note("AC6 5000 rolls of " + life.id() + " (" + range.stat() + " " + range.min() + " to " + range.max()
                    + "): lowest " + low + ", highest " + high + ", equal to the table's ends = " + (low == range.min()
                    && high == range.max()) + "; count of each value " + range.min() + ".." + range.max() + ": "
                    + java.util.Arrays.toString(java.util.Arrays.copyOfRange(seen, range.min(), range.max() + 1)));
        }

        // AC7: five magic and five rare names.
        private void names() {
            ItemGenerator generator = new ItemGenerator(new java.util.Random(SEED + 3));
            java.util.Set<String> first = new java.util.HashSet<>();
            java.util.Set<String> second = new java.util.HashSet<>();
            for (ItemWord word : ItemWord.all()) {
                (word.list().equals(ItemWord.FIRST) ? first : second).add(word.text());
            }
            ItemBase[] bases = {ItemBase.PLATE_VEST, ItemBase.IRON_HAT, ItemBase.RUSTED_SWORD, ItemBase.IRON_RING,
                    ItemBase.RUSTIC_SASH};
            for (Rarity rarity : java.util.List.of(Rarity.MAGIC, Rarity.RARE)) {
                for (ItemBase base : bases) {
                    Item item = generator.make(base, rarity, 13);
                    StringBuilder mods = new StringBuilder();
                    String prefix = "";
                    String suffix = "";
                    for (Item.Affix affix : item.getAffixes()) {
                        mods.append(mods.length() == 0 ? "" : ", ").append(affix.prefix() ? "P " : "S ")
                                .append(affix.modId()).append(" \"").append(affix.name()).append('"');
                        if (affix.prefix()) {
                            prefix = affix.name() + " ";
                        } else {
                            suffix = " " + affix.name();
                        }
                    }
                    String check;
                    if (rarity == Rarity.MAGIC) {
                        check = "prefix + base + suffix = " + item.getName().equals(prefix + base.getDisplayName() + suffix);
                    } else {
                        String[] words = item.getName().split(" ");
                        check = "two words = " + (words.length == 2) + ", no hyphen = " + !item.getName().contains("-")
                                + ", first in T:words ITEM_PREFIX = " + first.contains(words[0])
                                + ", second in ITEM_SUFFIX = " + (words.length == 2 && second.contains(words[1]));
                    }
                    note("AC7 " + rarity + " " + base.getDisplayName() + " item level " + item.getItemLevel() + ": \""
                            + item.getName() + "\" (" + check + "); modifiers: " + mods);
                }
            }
            note("AC7 rare words come from item_words.txt (" + first.size() + " distinct ITEM_PREFIX, " + second.size()
                    + " distinct ITEM_SUFFIX words); the hand-typed RARE_FIRST list is removed from ItemGenerator");
        }

        // AC8: a worn helmet's life modifier raises maximum life by its value; a text-only one changes nothing.
        private void worn() {
            ItemGenerator generator = new ItemGenerator(new java.util.Random(SEED + 5));
            Item hat;
            do {
                hat = generator.make(ItemBase.IRON_HAT, Rarity.MAGIC, 13);
            } while (hat.getAffixes().size() != 1 || ItemLife.lifeOf(hat) == 0);
            Equipment equipment = player.getEquipment();
            Item wornBefore = equipment.unequip(EquipmentSlot.HELMET);
            int before = player.getMaximumLife();
            equipment.equip(EquipmentSlot.HELMET, hat);
            int after = player.getMaximumLife();
            int value = ItemLife.lifeOf(hat);
            note("AC8 magic Iron Hat \"" + hat.getName() + "\" (" + String.join("; ", ItemGenerator.describeModifiers(hat))
                    + ", tooltip " + ItemTooltip.modLinesOf(hat, player) + ") worn: life before = " + before + ", after = "
                    + after + " (" + before + " + " + value + "; equal = " + (after == before + value) + ")");
            equipment.unequip(EquipmentSlot.HELMET);

            Item textOnly;
            do {
                textOnly = generator.make(ItemBase.IRON_HAT, Rarity.MAGIC, 13);
            } while (textOnly.getAffixes().size() != 1 || !textOnly.getAffixes().get(0).modifiers().isEmpty()
                    || textOnly.getAffixes().get(0).mod().stats().stream().anyMatch(s -> ItemStats.isItemLocal(s.stat())));
            equipment.equip(EquipmentSlot.HELMET, textOnly);
            Map<Stat, Double> with = snapshot();
            equipment.unequip(EquipmentSlot.HELMET);
            String line = textOnly.getAffixes().get(0).text();
            String modifiers = String.join("; ", ItemGenerator.describeModifiers(textOnly));
            // The same hat (same rolled armour) without its modifier.
            textOnly.change(Rarity.NORMAL, ItemBase.IRON_HAT.getDisplayName(), java.util.List.of());
            equipment.equip(EquipmentSlot.HELMET, textOnly);
            Map<Stat, Double> without = snapshot();
            equipment.unequip(EquipmentSlot.HELMET);
            java.util.List<Stat> changed = new java.util.ArrayList<>();
            for (Stat stat : Stat.values()) {
                if (Math.abs(with.get(stat) - without.get(stat)) > 1e-9) {
                    changed.add(stat);
                }
            }
            note("AC8 magic Iron Hat with a text-only modifier (" + modifiers + ", line \"" + line + "\"): stats that "
                    + "differ from the same hat without it: " + changed.size() + " " + changed + " (changes no stat = "
                    + changed.isEmpty() + ")");
            if (wornBefore != null) {
                equipment.equip(EquipmentSlot.HELMET, wornBefore);
            }
        }

        private Map<Stat, Double> snapshot() {
            Map<Stat, Double> values = new java.util.EnumMap<>(Stat.class);
            for (Stat stat : Stat.values()) {
                values.put(stat, player.getStats().get(stat));
            }
            values.put(Stat.MAXIMUM_LIFE, (double) player.getMaximumLife());
            return values;
        }

        // AC10: a modifier given level 99 in the loaded data never rolls at item level 13.
        private void dataDriven() {
            String id = "IncreasedLife1";
            int before = countOf(id);
            ItemMod.replaceLevel(id, 99);
            int changed = countOf(id);
            ItemMod.restore();
            int after = countOf(id);
            note("AC10 " + ROLLS + " magic Plate Vests at item level 13 with " + id + ": from the file " + before
                    + "; after ItemMod.replaceLevel(" + id + ", 99) " + changed + "; after ItemMod.restore() " + after
                    + " (level back to " + ItemMod.get(id).level() + "): data driven = " + (before > 0 && changed == 0
                    && after == before));
        }

        private static int countOf(String id) {
            int found = 0;
            for (Item item : ItemGenerator.rolls(ItemBase.PLATE_VEST, Rarity.MAGIC, 13, ROLLS, SEED + 11)) {
                for (Item.Affix affix : item.getAffixes()) {
                    found += affix.modId().equals(id) ? 1 : 0;
                }
            }
            return found;
        }
    }

    // AC9: a magic and a rare Plate Vest of item level 13 in the bag, each hovered and shot.
    static class ModTiersTooltips extends ModTiersScript {
        @Override
        protected String name() {
            return "mod_tiers_tooltips";
        }

        @Override
        protected void script() {
            ItemGenerator generator = new ItemGenerator(new java.util.Random(SEED));
            Item magic;
            do {
                magic = generator.make(ItemBase.PLATE_VEST, Rarity.MAGIC, 13);
            } while (magic.getAffixes().size() != 2);
            Item rare;
            int lines;
            do {
                rare = generator.make(ItemBase.PLATE_VEST, Rarity.RARE, 13);
                lines = ItemTooltip.modLinesOf(rare, player).size();
            } while (lines < 4 || lines > 6 || rare.getAffixes().size() < 5);
            Item magicVest = magic;
            Item rareVest = rare;
            then(1, () -> {
                put(magicVest, 0, 0);
                put(rareVest, 3, 0);
                if (!panel.isOpen()) {
                    panel.toggle();
                }
            });
            Object[][] shots = {{magicVest, 0, "mod_tiers_tooltips_magic"}, {rareVest, 3, "mod_tiers_tooltips_rare"}};
            for (Object[] shot : shots) {
                Item item = (Item) shot[0];
                then(2, () -> placeMouse(panel.cellCentre((int) shot[1], 0)));
                then(3, () -> {
                    FrameCapture.request((String) shot[2]);
                    note("AC9 " + shot[2] + ": mouse on the " + item.getName() + " = "
                            + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == item) + ", identified = "
                            + item.isIdentified() + ", item level " + item.getItemLevel() + "; modifiers: "
                            + String.join("; ", ItemGenerator.describeModifiers(item)));
                    note("AC9 " + shot[2] + " tooltip lines: " + tooltip(item));
                });
            }
        }
    }

    // AC11: 200 rare items rolled in one update, then 40 magic and rare items hovered in the open bag.
    static class ModTiersFrameTime extends ModTiersScript {
        private final java.util.List<java.awt.Point> spots = new java.util.ArrayList<>();
        private java.util.List<Double> frames;
        private int updates;

        @Override
        protected String name() {
            return "mod_tiers_frame_time";
        }

        @Override
        protected void everyUpdate() {
            if (frames == null) {
                return;
            }
            if (updates > 0) {
                frames.add(game.getLastFrameMillis());
            }
            // A new item every 7 updates: all 40 are visited in the 300 updates.
            placeMouse(spots.get(updates / 7 % spots.size()));
            updates++;
        }

        @Override
        protected void script() {
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "AC11 %s read in %.2f ms and %s in %.2f ms (each under 300 = %b)",
                        ItemMod.FILE, ItemMod.loadMillis(), ItemWord.FILE, ItemWord.loadMillis(),
                        ItemMod.loadMillis() < 300 && ItemWord.loadMillis() < 300));
                ItemGenerator generator = new ItemGenerator(new java.util.Random(SEED));
                long start = System.nanoTime();
                int modifiers = 0;
                for (int i = 0; i < 200; i++) {
                    modifiers += generator.make(ItemBase.PLATE_VEST, Rarity.RARE, 13).getAffixes().size();
                }
                double millis = (System.nanoTime() - start) / 1e6;
                note(String.format(java.util.Locale.ROOT, "AC11 200 rare Plate Vests at item level 13 rolled inside one "
                        + "update in %.2f ms (under 100 = %b), %d modifiers", millis, millis < 100, modifiers));
            });
            then(1, () -> {
                ItemGenerator generator = new ItemGenerator(new java.util.Random(SEED + 1));
                java.util.List<ItemBase> bases = new java.util.ArrayList<>(java.util.List.of(ItemBase.DRIFTWOOD_CLUB,
                        ItemBase.RUSTED_SWORD, ItemBase.IRON_HAT, ItemBase.IRON_GAUNTLETS, ItemBase.IRON_GREAVES,
                        ItemBase.RUSTIC_SASH, ItemBase.RUSTIC_SASH));
                for (int i = 0; i < 33; i++) {
                    bases.add(i % 2 == 0 ? ItemBase.IRON_RING : ItemBase.CORAL_AMULET);
                }
                int placed = 0;
                int rares = 0;
                for (int i = 0; i < bases.size(); i++) {
                    Rarity rarity = i % 2 == 0 ? Rarity.RARE : Rarity.MAGIC;
                    rares += rarity == Rarity.RARE ? 1 : 0;
                    placed += bag.add(generator.make(bases.get(i), rarity, 13)) ? 1 : 0;
                }
                for (Inventory.Placed item : bag.getItems()) {
                    spots.add(panel.cellCentre(item.column(), item.row()));
                }
                if (!panel.isOpen()) {
                    panel.toggle();
                }
                note("AC11 setup: " + placed + " of " + bases.size() + " magic/rare items of item level 13 placed in the "
                        + "bag (" + rares + " rare), " + spots.size() + " spots pointed at in turn");
            });
            then(5, () -> {
                frames = new java.util.ArrayList<>();
                updates = 0;
            });
            then(150, () -> FrameCapture.request("mod_tiers_frame_time"));
            then(SAMPLE - 150 + 1, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC11 inventory open, 40 magic/rare items, mouse over a new one every 7 updates",
                        measured));
                note(frameLimits("AC11", measured));
            });
        }
    }
}
