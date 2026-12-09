package scenarios;

import Exile.items.BaseData;
import Exile.items.Equipment;
import Exile.items.EquipmentSlot;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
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

// The capture scenarios of spec 029-item-bases-data-file:
// Item bases of Act 1 are read from a data file made from the game's tables, with real damage, armour and requirements.
public final class Spec029ItemBasesDataFile {
    private Spec029ItemBasesDataFile() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("item_bases_numbers", ItemBasesNumbers::new);
        registry.register("item_bases_tooltips", ItemBasesTooltips::new);
        registry.register("item_bases_frame_time", ItemBasesFrameTime::new);
    }

    // Test only: resources/item_bases.txt as tools/export_item_bases.py writes it, rebuilt here
    // from the same tables (same classes, drop levels, columns and header), to compare with the
    // file the game reads, line by line.
    static final class ItemBaseTables {
        static final java.util.List<String> WEAPON_CLASSES = java.util.List.of("One Hand Sword",
                "Thrusting One Hand Sword", "One Hand Axe", "One Hand Mace", "Dagger", "Rune Dagger", "Claw", "Sceptre",
                "Wand", "Bow", "Staff", "Warstaff", "Two Hand Sword", "Two Hand Axe", "Two Hand Mace");
        static final java.util.List<String> OTHER_CLASSES = java.util.List.of("Body Armour", "Helmet", "Gloves", "Boots",
                "Shield", "Belt", "Ring", "Amulet", "Quiver");
        final java.util.List<Map<String, Object>> bases = GameTable.read("baseitemtypes");
        final java.util.List<Map<String, Object>> weaponRows = GameTable.read("weapontypes");
        final java.util.List<Map<String, Object>> armourRows = GameTable.read("armourtypes");
        final java.util.List<Map<String, Object>> shieldRows = GameTable.read("shieldtypes");
        final java.util.List<Map<String, Object>> requirementRows = GameTable.read("componentattributerequirements");
        // BaseItemTypes Id -> row number in each table.
        final Map<String, Integer> weapons = byBase(weaponRows);
        final Map<String, Integer> armours = byBase(armourRows);
        final Map<String, Integer> shields = byBase(shieldRows);
        final Map<String, Integer> requirements = byBase(requirementRows);
        // Id -> line, in the order of the file; class -> count.
        final Map<String, String> lines = new java.util.LinkedHashMap<>();
        final Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        // Bases left out of the amulets for being talismans.
        int talismans;

        ItemBaseTables() {
            java.util.List<String> classes = new java.util.ArrayList<>(WEAPON_CLASSES);
            classes.addAll(OTHER_CLASSES);
            for (String itemClass : classes) {
                int count = 0;
                for (int number = 0; number < bases.size(); number++) {
                    Map<String, Object> row = bases.get(number);
                    if (!itemClass.equals(GameTable.refId(row.get("ItemClassesKey")))) {
                        continue;
                    }
                    int dropLevel = GameTable.number(row, "DropLevel");
                    if (dropLevel < 1 || dropLevel > 13) {
                        continue;
                    }
                    if (itemClass.equals("Amulet") && ((String) row.get("Id")).contains("Talisman")) {
                        talismans++;
                        continue;
                    }
                    count++;
                    lines.put((String) row.get("Id"), line(number, row, itemClass));
                }
                counts.put(itemClass, count);
            }
        }

        private String line(int number, Map<String, Object> row, String itemClass) {
            String id = (String) row.get("Id");
            Map<String, Object> w = rowOf(weaponRows, weapons.get(id));
            Map<String, Object> a = rowOf(armourRows, armours.get(id));
            Map<String, Object> s = rowOf(shieldRows, shields.get(id));
            Map<String, Object> r = rowOf(requirementRows, requirements.get(id));
            String visual = GameTable.refId(row.get("ItemVisualIdentity"));
            java.util.List<Object> fields = java.util.List.of("base", id, row.get("Name"), itemClass,
                    GameTable.number(row, "Width"), GameTable.number(row, "Height"), GameTable.number(row, "DropLevel"),
                    listed(GameTable.refIds(row.get("Implicit_ModsKeys"))), listed(GameTable.refIds(row.get("TagsKeys"))),
                    visual == null ? "-" : visual,
                    GameTable.number(w, "DamageMin"), GameTable.number(w, "DamageMax"), GameTable.number(w, "Speed"),
                    GameTable.number(w, "Critical"), GameTable.number(w, "RangeMax"),
                    GameTable.number(a, "ArmourMin"), GameTable.number(a, "ArmourMax"), GameTable.number(a, "EvasionMin"),
                    GameTable.number(a, "EvasionMax"), GameTable.number(a, "EnergyShieldMin"),
                    GameTable.number(a, "EnergyShieldMax"), GameTable.number(a, "IncreasedMovementSpeed"),
                    GameTable.number(s, "Block"), GameTable.number(r, "ReqStr"), GameTable.number(r, "ReqDex"),
                    GameTable.number(r, "ReqInt"),
                    "r" + number + "," + rowName(weapons.get(id)) + "," + rowName(armours.get(id)) + ","
                            + rowName(shields.get(id)) + "," + rowName(requirements.get(id)));
            StringBuilder text = new StringBuilder();
            for (Object field : fields) {
                text.append(text.length() == 0 ? "" : "\t").append(field);
            }
            return text.toString();
        }

        // The whole file, header included, as the export script writes it.
        String fileText() {
            java.util.List<String> header = new java.util.ArrayList<>(java.util.List.of(
                    "# Act 1 gear bases of PoE 1: every base of the item classes below with DropLevel 1 to 13",
                    "# (talismans left out of the amulets). Written by tools/export_item_bases.py from the tables dumped",
                    "# by poe_data_tools; do not edit by hand. Fields are separated by tabs; \"-\" is an empty list.",
                    "#",
                    "# base <Id> <Name> <class> <Width> <Height> <DropLevel> <implicit mods> <tags> <visual identity>",
                    "#      <DamageMin> <DamageMax> <Speed ms> <Critical /100 %> <RangeMax>",
                    "#      <ArmourMin> <ArmourMax> <EvasionMin> <EvasionMax> <EnergyShieldMin> <EnergyShieldMax>",
                    "#      <IncreasedMovementSpeed> <Block> <ReqStr> <ReqDex> <ReqInt> <source rows>",
                    "#   Id, Name, class (ItemClassesKey), Width, Height, DropLevel, implicit mods (Implicit_ModsKeys, T:mods Ids),",
                    "#     tags (TagsKeys, T:tags Ids), visual identity (ItemVisualIdentity): T:baseitemtypes",
                    "#   DamageMin, DamageMax, Speed, Critical, RangeMax: T:weapontypes (0 for anything not a weapon)",
                    "#   ArmourMin .. IncreasedMovementSpeed: T:armourtypes (0 when the base has no row)",
                    "#   Block: T:shieldtypes",
                    "#   ReqStr, ReqDex, ReqInt: T:componentattributerequirements",
                    "#   source rows: baseitemtypes row, then the weapontypes, armourtypes, shieldtypes and",
                    "#     componentattributerequirements rows (\"-\" when the base has none)",
                    "#"));
            java.util.List<String> perClass = new java.util.ArrayList<>();
            int total = 0;
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                perClass.add(entry.getKey() + " " + entry.getValue());
                total += entry.getValue();
            }
            header.add("# Bases per class: " + String.join(", ", perClass));
            header.add("# Total: " + total);
            header.addAll(lines.values());
            return String.join("\n", header) + "\n";
        }

        private static Map<String, Integer> byBase(java.util.List<Map<String, Object>> rows) {
            Map<String, Integer> found = new java.util.HashMap<>();
            for (int i = 0; i < rows.size(); i++) {
                found.put(GameTable.refId(rows.get(i).get("BaseItemTypesKey")), i);
            }
            return found;
        }

        private static Map<String, Object> rowOf(java.util.List<Map<String, Object>> rows, Integer number) {
            return number == null ? null : rows.get(number);
        }

        private static String rowName(Integer number) {
            return number == null ? "-" : "r" + number;
        }

        private static String listed(java.util.List<String> values) {
            return values.isEmpty() ? "-" : String.join(",", values);
        }
    }

    // AC1-AC4, AC6, AC8: the data file against the game's tables, the enum bases against the
    // file, rolled armour, and the tooltip following the loaded numbers.
    static class ItemBasesNumbers extends ItemBaseScript {
        @Override
        protected String name() {
            return "item_bases_numbers";
        }

        @Override
        protected void script() {
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "file %s read once at start in %.2f ms (under 200 = %b), %d bases",
                        BaseData.FILE, BaseData.loadMillis(), BaseData.loadMillis() < 200, BaseData.all().size()));
                long start = System.nanoTime();
                ItemBaseTables tables = new ItemBaseTables();
                note(String.format(java.util.Locale.ROOT, "tables read from %s in %.0f ms (test only): baseitemtypes %d "
                                + "rows, weapontypes %d, armourtypes %d, shieldtypes %d, componentattributerequirements %d",
                        GameTable.FOLDER, (System.nanoTime() - start) / 1e6, tables.bases.size(), tables.weaponRows.size(),
                        tables.armourRows.size(), tables.shieldRows.size(), tables.requirementRows.size()));
                writeRebuilt(tables);
                countsByClass(tables);
                everyLine(tables);
                samples(tables);
                enumBases();
                rolledArmour();
                dataDriven();
                attacks();
            });
            then(2, () -> FrameCapture.request("item_bases_numbers"));
        }

        // The file as the export script writes it, rebuilt from the tables, next to the notes.
        private void writeRebuilt(ItemBaseTables tables) {
            String folder = System.getProperty("capture.dir");
            if (folder == null) {
                return;
            }
            try {
                java.nio.file.Files.writeString(java.nio.file.Path.of(folder, "item_bases_from_tables.txt"),
                        tables.fileText());
            } catch (java.io.IOException e) {
                note("could not write item_bases_from_tables.txt: " + e.getMessage());
            }
        }

        // AC1.
        private void countsByClass(ItemBaseTables tables) {
            Map<String, Integer> inFile = new java.util.LinkedHashMap<>();
            for (BaseData base : BaseData.all()) {
                inFile.merge(base.itemClass(), 1, Integer::sum);
            }
            int fileTotal = 0;
            int tableTotal = 0;
            int fileWeapons = 0;
            int weaponClasses = 0;
            boolean allEqual = true;
            for (Map.Entry<String, Integer> entry : tables.counts.entrySet()) {
                int file = inFile.getOrDefault(entry.getKey(), 0);
                boolean equal = file == entry.getValue();
                allEqual &= equal;
                fileTotal += file;
                tableTotal += entry.getValue();
                if (ItemBaseTables.WEAPON_CLASSES.contains(entry.getKey())) {
                    fileWeapons += file;
                    weaponClasses += file > 0 ? 1 : 0;
                }
                note("AC1 class " + entry.getKey() + ": file " + file + ", T:baseitemtypes DropLevel 1-13 " + entry.getValue()
                        + (entry.getKey().equals("Amulet") ? " (" + tables.talismans + " talismans removed)" : "")
                        + ": equal = " + equal);
            }
            note("AC1 total: file " + fileTotal + ", table " + tableTotal + ": equal = " + (fileTotal == tableTotal)
                    + "; every class equal = " + allEqual + "; classes in the file that are not kept: "
                    + notKept(inFile.keySet()));
            Object[][] todo = {{"Helmet", 14}, {"Body Armour", 13}, {"Gloves", 13}, {"Boots", 13}, {"Shield", 13},
                    {"Belt", 8}, {"Ring", 12}, {"Quiver", 10}};
            for (Object[] row : todo) {
                int file = inFile.getOrDefault((String) row[0], 0);
                note("AC1 TODO count " + row[0] + ": TODO " + row[1] + ", file " + file + ", difference "
                        + (file - (int) row[1]));
            }
            note("AC1 TODO count weapons: TODO 47 of 15 classes, file " + fileWeapons + " of " + weaponClasses
                    + " classes with a base, difference " + (fileWeapons - 47) + "; per weapon class: "
                    + perClass(inFile, ItemBaseTables.WEAPON_CLASSES));
            int fishingRods = 0;
            for (Map<String, Object> row : tables.bases) {
                int level = GameTable.number(row, "DropLevel");
                if ("FishingRod".equals(GameTable.refId(row.get("ItemClassesKey"))) && level >= 1 && level <= 13) {
                    fishingRods++;
                }
            }
            note("AC1 the 15th weapon class: Rune Dagger has " + inFile.getOrDefault("Rune Dagger", 0)
                    + " base(s) of DropLevel 1-13, FishingRod " + fishingRods + " (not kept)");
            StringBuilder special = new StringBuilder();
            int count = 0;
            for (BaseData base : BaseData.all()) {
                if (base.tags().contains("not_for_sale") || base.id().contains("Royale")) {
                    count++;
                    special.append(special.length() == 0 ? "" : "; ").append(base.name()).append(" (")
                            .append(base.itemClass()).append(", ").append(base.id()).append(", tags ")
                            .append(base.tags()).append(')');
                }
            }
            note("AC1 bases of the file tagged not_for_sale or from the Royale mode (kept: the spec keeps every "
                    + "DropLevel 1-13 base; they explain the weapon difference): " + count + ": " + special);
        }

        private static String notKept(java.util.Set<String> classes) {
            java.util.List<String> other = new java.util.ArrayList<>(classes);
            other.removeAll(ItemBaseTables.WEAPON_CLASSES);
            other.removeAll(ItemBaseTables.OTHER_CLASSES);
            return other.isEmpty() ? "none" : other.toString();
        }

        private static String perClass(Map<String, Integer> counts, java.util.List<String> classes) {
            StringBuilder text = new StringBuilder();
            for (String itemClass : classes) {
                text.append(text.length() == 0 ? "" : ", ").append(itemClass).append(' ')
                        .append(counts.getOrDefault(itemClass, 0));
            }
            return text.toString();
        }

        // Every line of the file against the line rebuilt from the tables.
        private void everyLine(ItemBaseTables tables) {
            int mismatches = 0;
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (BaseData base : BaseData.all()) {
                seen.add(base.id());
                String expected = tables.lines.get(base.id());
                if (!base.toLine().equals(expected)) {
                    mismatches++;
                    if (mismatches <= 5) {
                        note("line differs: file \"" + base.toLine() + "\" tables \"" + expected + "\"");
                    }
                }
            }
            int missing = 0;
            for (String id : tables.lines.keySet()) {
                missing += seen.contains(id) ? 0 : 1;
            }
            note("AC1/AC2 every line of " + BaseData.FILE + " rebuilt from the tables: " + BaseData.all().size()
                    + " lines checked, mismatches = " + mismatches + ", bases of the tables missing from the file = "
                    + missing + ": equal = " + (mismatches == 0 && missing == 0));
        }

        // AC2: five bases with every column.
        private void samples(ItemBaseTables tables) {
            // The pure evasion and pure energy shield bodies of the lowest DropLevel (the tables
            // have none of DropLevel 1: Shabby Jerkin is 2, Simple Robe 3).
            BaseData evasion = null;
            BaseData energyShield = null;
            int dropLevelOne = 0;
            for (BaseData base : BaseData.all()) {
                if (!base.itemClass().equals("Body Armour")) {
                    continue;
                }
                boolean pureEvasion = base.evasionMin() > 0 && base.armourMin() == 0 && base.energyShieldMin() == 0;
                boolean pureEnergyShield = base.energyShieldMin() > 0 && base.armourMin() == 0 && base.evasionMin() == 0;
                if ((pureEvasion || pureEnergyShield) && base.dropLevel() == 1) {
                    dropLevelOne++;
                }
                if (pureEvasion && (evasion == null || base.dropLevel() < evasion.dropLevel())) {
                    evasion = base;
                }
                if (pureEnergyShield && (energyShield == null || base.dropLevel() < energyShield.dropLevel())) {
                    energyShield = base;
                }
            }
            note("AC2 evasion or energy shield body armours of DropLevel 1 in the file: " + dropLevelOne
                    + "; samples are the lowest: " + (evasion == null ? "none" : evasion.name() + " (DropLevel "
                    + evasion.dropLevel() + ")") + " and " + (energyShield == null ? "none" : energyShield.name()
                    + " (DropLevel " + energyShield.dropLevel() + ")"));
            java.util.List<BaseData> five = new java.util.ArrayList<>(java.util.List.of(BaseData.byName("Driftwood Club"),
                    BaseData.byName("Plate Vest"), BaseData.byName("Splintered Tower Shield")));
            five.add(evasion);
            five.add(energyShield);
            String[] columns = {"Id", "Name", "class", "Width", "Height", "DropLevel", "Implicit_ModsKeys", "TagsKeys",
                    "ItemVisualIdentity", "DamageMin", "DamageMax", "Speed", "Critical", "RangeMax", "ArmourMin",
                    "ArmourMax", "EvasionMin", "EvasionMax", "EnergyShieldMin", "EnergyShieldMax",
                    "IncreasedMovementSpeed", "Block", "ReqStr", "ReqDex", "ReqInt", "rows"};
            for (BaseData base : five) {
                if (base == null) {
                    note("AC2 sample missing  <-- WRONG");
                    continue;
                }
                String[] file = base.toLine().split("\t");
                String[] table = tables.lines.getOrDefault(base.id(), "").split("\t");
                StringBuilder text = new StringBuilder();
                boolean equal = file.length == table.length;
                for (int i = 1; i < file.length; i++) {
                    String fromTable = i < table.length ? table[i] : "?";
                    equal &= file[i].equals(fromTable);
                    text.append(i == 1 ? "" : "; ").append(columns[i - 1]).append(' ').append(file[i])
                            .append(file[i].equals(fromTable) ? "" : " (table " + fromTable + ")");
                }
                note(String.format(java.util.Locale.ROOT, "AC2 %s: %s; critical %.2f %%, %.2f attacks/s: equal = %b",
                        base.name(), text, base.critical() / 100.0, base.speed() > 0 ? 1000.0 / base.speed() : 0, equal));
            }
        }

        // AC3: the 11 gear bases of the enum against the file and the numbers typed before.
        private void enumBases() {
            int mismatches = 0;
            for (Object[] typed : TYPED_BEFORE) {
                ItemBase base = (ItemBase) typed[0];
                BaseData data = base.getData();
                int[] mine = {base.getMinDamage(), base.getMaxDamage(), base.getAttackTimeMillis(),
                        (int) Math.round(base.getCriticalChance() * 100), base.getReach(), base.getWidth(), base.getHeight()};
                int[] file = {data.damageMin(), data.damageMax(), data.speed(), data.critical(), data.rangeMax(),
                        data.width(), data.height()};
                boolean sameAsFile = java.util.Arrays.equals(mine, file) && base.getDisplayName().equals(data.name());
                boolean sameAsTyped = true;
                for (int i = 0; i < 7; i++) {
                    sameAsTyped &= mine[i] == (int) typed[i + 1];
                }
                mismatches += (sameAsFile ? 0 : 1) + (sameAsTyped ? 0 : 1);
                note("AC3 " + base + " \"" + base.getDisplayName() + "\" (" + data.id() + "): damage " + mine[0] + "-"
                        + mine[1] + ", speed " + mine[2] + " ms, critical " + mine[3] + ", reach " + mine[4] + ", size "
                        + mine[5] + "x" + mine[6] + "; file " + file[0] + "-" + file[1] + ", " + file[2] + ", " + file[3]
                        + ", " + file[4] + ", " + file[5] + "x" + file[6] + ": equal = " + sameAsFile
                        + "; same as the numbers typed before = " + sameAsTyped + "; armour " + data.armourMin() + "-"
                        + data.armourMax() + ", block " + data.block() + ", requires level " + data.dropLevel() + ", "
                        + data.reqStr() + " Str, " + data.reqDex() + " Dex, " + data.reqInt() + " Int");
            }
            note("AC3 enum gear bases against the file: mismatches = " + mismatches);
        }

        // AC4: 1000 Plate Vests, then one of armour 25 worn.
        private void rolledArmour() {
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            long total = 0;
            int outside = 0;
            int[] seen = new int[28];
            for (int i = 0; i < 1000; i++) {
                int armour = new Item(ItemBase.PLATE_VEST).getArmour();
                min = Math.min(min, armour);
                max = Math.max(max, armour);
                total += armour;
                if (armour < 19 || armour > 27) {
                    outside++;
                } else {
                    seen[armour]++;
                }
            }
            double mean = total / 1000.0;
            note(String.format(java.util.Locale.ROOT, "AC4 1000 Plate Vests (ArmourMin 19, ArmourMax 27, rolled when "
                            + "made: Item.armour): min %d (19 or 20 = %b), max %d (26 or 27 = %b), mean %.3f (within 1 of 23 "
                            + "= %b), outside 19-27: %d; count of each value 19..27: %s",
                    min, min == 19 || min == 20, max, max == 26 || max == 27, mean, Math.abs(mean - 23) <= 1, outside,
                    java.util.Arrays.toString(java.util.Arrays.copyOfRange(seen, 19, 28))));
            Item vest = new Item(ItemBase.PLATE_VEST);
            int tries = 1;
            while (vest.getArmour() != 25) {
                vest = new Item(ItemBase.PLATE_VEST);
                tries++;
            }
            Equipment equipment = player.getEquipment();
            Item wornBefore = equipment.unequip(EquipmentSlot.BODY_ARMOUR);
            double before = player.getArmour();
            StringBuilder sources = new StringBuilder();
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                double flat = player.getStats().flatFrom(Stat.ARMOUR, "item:" + slot.name());
                if (flat != 0) {
                    sources.append(slot).append(' ').append(flat).append("; ");
                }
            }
            equipment.equip(EquipmentSlot.BODY_ARMOUR, vest);
            double after = player.getArmour();
            note(String.format(java.util.Locale.ROOT, "AC4 level %d %s: armour before %.1f (body slot emptied, was %s; "
                            + "other item sources: %s; no armour from the class or passives), vest of rolled armour %d "
                            + "(made after %d tries) worn: after %.1f, raised by %.1f (25 = %b); tooltip line \"%s\"",
                    player.getLevel(), player.getCharacterClass().getDisplayName(), before,
                    wornBefore == null ? "empty" : wornBefore.getName(), sources.length() == 0 ? "none" : sources,
                    vest.getArmour(), tries, after, after - before, Math.abs(after - before - 25) < 1e-9,
                    lineStarting(tooltip(vest), "Armour")));
            equipment.unequip(EquipmentSlot.BODY_ARMOUR);
            if (wornBefore != null) {
                equipment.equip(EquipmentSlot.BODY_ARMOUR, wornBefore);
            }
        }

        // AC6: the club's damage changed in the loaded data shows in the tooltip, then put back.
        private void dataDriven() {
            BaseData original = BaseData.get(ItemBase.DRIFTWOOD_CLUB.getData().id());
            String before = lineStarting(tooltip(club), "Physical Damage");
            BaseData.replace(original.withDamage(20, 30));
            String changed = lineStarting(tooltip(club), "Physical Damage");
            int changedMin = player.getAttackMinDamage();
            int changedMax = player.getAttackMaxDamage();
            BaseData.restore();
            String after = lineStarting(tooltip(club), "Physical Damage");
            note("AC6 club tooltip line before \"" + before + "\"; after BaseData.replace(club damage 20-30) \"" + changed
                    + "\" (reads \"Physical Damage: 20-30\" = " + changed.equals("Physical Damage: 20-30")
                    + "; the player's attack then rolls " + changedMin + "-" + changedMax + "); after BaseData.restore() \""
                    + after + "\" (6-8 again = " + after.equals("Physical Damage: 6-8") + ")");
        }

        // AC8: the club in the hand still attacks for 6-8 every 690 ms.
        private void attacks() {
            note("AC8 " + club.getName() + " in the main hand: attack damage " + player.getAttackMinDamage() + "-"
                    + player.getAttackMaxDamage() + ", attack time " + player.getAttackTimeMillis() + " ms, reach "
                    + player.getReachUnits() + " units: 6-8 at 690 ms = " + (player.getAttackMinDamage() == 6
                    && player.getAttackMaxDamage() == 8 && player.getAttackTimeMillis() == 690));
        }
    }

    // AC5: the tooltips of a club, a Plate Vest and a Splintered Tower Shield in the bag.
    static class ItemBasesTooltips extends ItemBaseScript {
        @Override
        protected String name() {
            return "item_bases_tooltips";
        }

        @Override
        protected void script() {
            Item clubInBag = new Item(ItemBase.DRIFTWOOD_CLUB);
            Item vest = new Item(ItemBase.PLATE_VEST);
            Item shield = new Item(ItemBase.SPLINTERED_TOWER_SHIELD);
            then(1, () -> {
                put(clubInBag, 0, 0);
                put(vest, 2, 0);
                put(shield, 5, 0);
                if (!panel.isOpen()) {
                    panel.toggle();
                }
            });
            Object[][] shots = {{clubInBag, 0, 0, "item_bases_tooltips"}, {vest, 2, 0, "item_bases_tooltips_b"},
                    {shield, 5, 0, "item_bases_tooltips_c"}};
            for (Object[] shot : shots) {
                Item item = (Item) shot[0];
                then(2, () -> placeMouse(panel.cellCentre((int) shot[1], (int) shot[2])));
                then(3, () -> {
                    FrameCapture.request((String) shot[3]);
                    note("AC5 " + shot[3] + ": inventory open = " + panel.isOpen() + ", mouse on the "
                            + item.getName() + " = " + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == item)
                            + " (rolled armour " + item.getArmour() + "); tooltip lines: " + tooltip(item));
                });
            }
        }
    }

    // AC7: 40 gear items of the enum bases in the open bag, the mouse moved over each in turn.
    static class ItemBasesFrameTime extends ItemBaseScript {
        private final java.util.List<java.awt.Point> spots = new java.util.ArrayList<>();
        private java.util.List<Double> frames;
        private int updates;

        @Override
        protected String name() {
            return "item_bases_frame_time";
        }

        @Override
        protected void everyUpdate() {
            if (frames == null) {
                return;
            }
            if (updates > 0) {
                frames.add(game.getLastFrameMillis());
            }
            // A new item every 7 updates: all 42 are visited in the 300 updates.
            placeMouse(spots.get(updates / 7 % spots.size()));
            updates++;
        }

        @Override
        protected void script() {
            then(1, () -> {
                java.util.List<ItemBase> bases = new java.util.ArrayList<>(java.util.List.of(ItemBase.DRIFTWOOD_CLUB,
                        ItemBase.RUSTED_SWORD, ItemBase.IRON_HAT, ItemBase.IRON_GAUNTLETS, ItemBase.IRON_GREAVES,
                        ItemBase.RUSTIC_SASH, ItemBase.RUSTIC_SASH));
                for (int i = 0; i < 33; i++) {
                    bases.add(i % 2 == 0 ? ItemBase.IRON_RING : ItemBase.CORAL_AMULET);
                }
                int placed = 0;
                for (ItemBase base : bases) {
                    placed += bag.add(new Item(base)) ? 1 : 0;
                }
                for (Inventory.Placed item : bag.getItems()) {
                    spots.add(panel.cellCentre(item.column(), item.row()));
                }
                // The three bases too big for a full bag are worn and pointed at too.
                player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, new Item(ItemBase.PLATE_VEST));
                player.getEquipment().equip(EquipmentSlot.OFF_HAND, new Item(ItemBase.SPLINTERED_TOWER_SHIELD));
                spots.add(panel.slotCentre(EquipmentSlot.BODY_ARMOUR));
                spots.add(panel.slotCentre(EquipmentSlot.OFF_HAND));
                if (!panel.isOpen()) {
                    panel.toggle();
                }
                note(String.format(java.util.Locale.ROOT, "setup: %d of %d gear items placed in the bag (%d in it), Plate "
                                + "Vest and Splintered Tower Shield worn (the Driftwood Maul's 2x4 does not fit beside them); "
                                + "%d spots pointed at in turn; %s read in %.2f ms at start (under 200 = %b)",
                        placed, bases.size(), bag.getItems().size(), spots.size(), BaseData.FILE, BaseData.loadMillis(),
                        BaseData.loadMillis() < 200));
            });
            then(5, () -> {
                frames = new java.util.ArrayList<>();
                updates = 0;
            });
            then(150, () -> FrameCapture.request("item_bases_frame_time"));
            then(SAMPLE - 150 + 1, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC7 inventory open, 40 gear items, mouse over a new one every 7 updates", measured));
                note(frameLimits("AC7", measured));
            });
        }
    }
}
