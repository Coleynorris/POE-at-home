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

// The capture scenarios of spec 048-local-modifiers-and-quality:
// Local modifiers and quality change a weapon's or armour piece's own numbers and show in blue.
public final class Spec048LocalModifiersAndQuality {
    private Spec048LocalModifiersAndQuality() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("local_mods_values", LocalModsValues::new);
        registry.register("local_mods_tooltips", LocalModsTooltips::new);
        registry.register("local_mods_frame_time", LocalModsFrameTime::new);
    }

    // Shared by the local modifier scenarios: items built from chosen modifiers and values.
    abstract static class LocalModsScript extends ModTiersScript {
        protected static final double TOLERANCE = 0.01;

        // An identified rare of the base with these modifiers (Mods Id, then its values).
        protected static Item build(ItemBase base, int quality, Object... modsAndValues) {
            java.util.List<Item.Affix> affixes = new java.util.ArrayList<>();
            for (int i = 0; i < modsAndValues.length; i += 2) {
                ItemMod mod = ItemMod.get((String) modsAndValues[i]);
                if (mod == null) {
                    throw new IllegalStateException("No modifier " + modsAndValues[i] + " in " + ItemMod.FILE);
                }
                affixes.add(new Item.Affix(mod, (int[]) modsAndValues[i + 1]));
            }
            Rarity rarity = affixes.isEmpty() ? Rarity.NORMAL : Rarity.RARE;
            Item item = new Item(base, rarity, affixes.isEmpty() ? base.getDisplayName() : "Test " + base.getDisplayName(),
                    affixes);
            item.setQuality(quality);
            return item;
        }

        protected static int[] values(int... values) {
            return values;
        }

        // "label = actual (expected expected, equal = true)".
        protected static String check(String label, double actual, double expected) {
            return String.format(java.util.Locale.ROOT, "%s = %.4f (expected %.4f, equal = %b)", label, actual, expected,
                    Math.abs(actual - expected) <= TOLERANCE);
        }

        // Whether each value is inside its modifier's range in the table (the hooks may go outside).
        protected static String ranges(Item item) {
            java.util.List<String> parts = new java.util.ArrayList<>();
            for (Item.Affix affix : item.getAffixes()) {
                java.util.List<ItemMod.StatRange> stats = affix.mod().stats();
                for (int i = 0; i < stats.size(); i++) {
                    ItemMod.StatRange range = stats.get(i);
                    int value = affix.values()[i];
                    boolean inside = value >= range.min() && value <= range.max();
                    parts.add(affix.modId() + " " + range.stat() + " = " + value + " (table " + affix.mod().row() + " range "
                            + range.min() + "-" + range.max() + (inside ? ", inside" : ", OUTSIDE the table's range: set "
                            + "through the test hook") + ")");
                }
            }
            return parts.isEmpty() ? "no modifiers" : String.join("; ", parts);
        }

        protected static String damage(Item item) {
            return String.format(java.util.Locale.ROOT, "%.2f-%.2f (shown %d-%d)", item.getPhysicalDamageMin(),
                    item.getPhysicalDamageMax(), Math.round(item.getPhysicalDamageMin()),
                    Math.round(item.getPhysicalDamageMax()));
        }

        // The tooltip lines with their colour flags.
        protected String coloured(Item item) {
            java.util.List<String> parts = new java.util.ArrayList<>();
            for (ItemTooltip.ShownLine line : ItemTooltip.shownLinesOf(item, player)) {
                parts.add("\"" + line.text() + "\" blue = " + line.blue());
            }
            return String.join(" | ", parts);
        }

        protected static boolean blueOf(java.util.List<ItemTooltip.ShownLine> lines, String start) {
            for (ItemTooltip.ShownLine line : lines) {
                if (line.text().startsWith(start)) {
                    return line.blue();
                }
            }
            return false;
        }
    }

    // AC1-AC8: the item maths, the player's stats and hits, through the test hooks; no picture
    // needed (one is shot for the capture tool).
    static class LocalModsValues extends LocalModsScript {
        @Override
        protected String name() {
            return "local_mods_values";
        }

        @Override
        protected void script() {
            then(1, () -> {
                localStats();
                weaponDamage();
                speedAndCritical();
                armour();
                notGivenTwice();
                hits();
                unidentified();
                qualityAlone();
                elemental();
            });
            then(2, () -> FrameCapture.request("local_mods_values"));
        }

        // Scope 1: every local_ stat of the kept modifiers against T:stats IsLocal, and what each does.
        private void localStats() {
            java.util.Set<String> used = new java.util.TreeSet<>();
            for (ItemMod mod : ItemMod.all()) {
                for (ItemMod.StatRange range : mod.stats()) {
                    if (range.stat().startsWith("local_")) {
                        used.add(range.stat());
                    }
                }
            }
            Map<String, Object> isLocal = new java.util.HashMap<>();
            Map<String, Integer> rows = new java.util.HashMap<>();
            java.util.List<Map<String, Object>> stats = GameTable.read("stats");
            for (int i = 0; i < stats.size(); i++) {
                Object id = stats.get(i).get("Id");
                if (id instanceof String text && used.contains(text)) {
                    isLocal.put(text, stats.get(i).get("IsLocal"));
                    rows.put(text, i);
                }
            }
            java.util.List<String> notLocal = new java.util.ArrayList<>();
            java.util.List<String> item = new java.util.ArrayList<>();
            java.util.List<String> global = new java.util.ArrayList<>();
            java.util.List<String> textOnly = new java.util.ArrayList<>();
            for (String id : used) {
                if (!Boolean.TRUE.equals(isLocal.get(id))) {
                    notLocal.add(id + " (IsLocal " + isLocal.get(id) + ")");
                }
                String described = id + " (T:stats r" + rows.get(id) + ")";
                if (ItemStats.isItemLocal(id)) {
                    item.add(described + " -> " + ItemStats.localEffects(id));
                } else if (!ItemStats.effects(id, 1, "test").isEmpty()) {
                    global.add(described);
                } else {
                    textOnly.add(described);
                }
            }
            note("scope 1: " + used.size() + " local_ stats used by the " + ItemMod.all().size() + " kept modifiers; "
                    + "not IsLocal in T:stats: " + notLocal.size() + " " + notLocal);
            note("scope 1 item maths (" + item.size() + "): " + item);
            note("scope 1 kept as a global effect (" + global.size() + "): " + global);
            note("scope 1 text only (" + textOnly.size() + "): " + textOnly);
            note("scope 1 covered local stats no longer given to the player: every one of ItemStats.localCovered() "
                    + "has no player modifier = " + ItemStats.localCovered().stream()
                    .allMatch(id -> ItemStats.effects(id, 1, "test").isEmpty()));
        }

        private Item ac1Club(int quality) {
            return build(ItemBase.DRIFTWOOD_CLUB, quality, "LocalAddedPhysicalDamage1", values(2, 4),
                    "LocalIncreasedPhysicalDamagePercent1", values(20));
        }

        // AC1.
        private void weaponDamage() {
            BaseData data = ItemBase.DRIFTWOOD_CLUB.getData();
            note("AC1 Driftwood Club base " + data.damageMin() + "-" + data.damageMax() + ", " + data.speed() + " ms, critical "
                    + data.critical() + ", range " + data.rangeMax() + " (item_bases.txt rows " + data.sourceRows() + ")");
            Item club = ac1Club(0);
            note("AC1 modifiers: " + ranges(club) + "; lines " + ItemTooltip.modLinesOf(club, player));
            note("AC1 " + check("physical damage min, quality 0", club.getPhysicalDamageMin(), (6 + 2) * 1.2) + "; "
                    + check("max", club.getPhysicalDamageMax(), (8 + 4) * 1.2));
            note("AC1 physical damage = " + damage(club) + " for quality 0 (expected (6+2)-(8+4) x 1.2 = 9.6-14.4, shown 10-14)");
            Item quality = ac1Club(20);
            note("AC1 " + check("physical damage min, quality 20", quality.getPhysicalDamageMin(), 8 * 1.4) + "; "
                    + check("max", quality.getPhysicalDamageMax(), 12 * 1.4));
            note("AC1 quality 20: (8-12) x 1.4 = " + damage(quality) + " (expected 11.2-16.8, shown 11-17)");
            // The nearest values the table's Glinting roll can give (min 1, max 2-3).
            Item legal = build(ItemBase.DRIFTWOOD_CLUB, 0, "LocalAddedPhysicalDamage1", values(1, 3),
                    "LocalIncreasedPhysicalDamagePercent1", values(20));
            note("AC1 with the nearest legal Glinting values 1 and 3: " + ranges(legal) + "; " + check("min",
                    legal.getPhysicalDamageMin(), 7 * 1.2) + "; " + check("max", legal.getPhysicalDamageMax(), 11 * 1.2)
                    + "; the checks above and below use the spec's 2 and 4 through the hook");
        }

        // AC2.
        private void speedAndCritical() {
            Item plain = build(ItemBase.DRIFTWOOD_CLUB, 0);
            Item club = build(ItemBase.DRIFTWOOD_CLUB, 0, "LocalIncreasedAttackSpeed2", values(10),
                    "LocalCriticalStrikeChance1", values(20));
            note("AC2 modifiers: " + ranges(club));
            note(String.format(java.util.Locale.ROOT, "AC2 attacks per second %.2f -> %.2f; %s; %s; attack time %.2f ms",
                    plain.getAttacksPerSecond(), club.getAttacksPerSecond(),
                    check("base", plain.getAttacksPerSecond(), 1000.0 / 690),
                    check("with 10% local attack speed", club.getAttacksPerSecond(), 1000.0 / 690 * 1.1),
                    club.getAttackTimeMillis()));
            note(String.format(java.util.Locale.ROOT, "AC2 critical strike chance %.2f %% -> %.2f %%; %s",
                    plain.getCriticalChance(), club.getCriticalChance(),
                    check("with 20% local critical", club.getCriticalChance(), 5.00 * 1.2)));
        }

        private Item ac3Vest(int quality) {
            Item vest = build(ItemBase.PLATE_VEST, quality, "LocalIncreasedPhysicalDamageReductionRating1", values(10),
                    "LocalIncreasedPhysicalDamageReductionRatingPercent1", values(20));
            vest.setArmour(23);
            return vest;
        }

        // AC3.
        private void armour() {
            BaseData data = ItemBase.PLATE_VEST.getData();
            note("AC3 Plate Vest armour " + data.armourMin() + "-" + data.armourMax() + " (item_bases.txt rows " + data.sourceRows()
                    + "), rolled base set to 23 by the hook");
            Item vest = ac3Vest(0);
            note("AC3 modifiers: " + ranges(vest));
            note("AC3 " + check("armour (23+10) x 1.2", vest.getFinalArmour(), 39.6) + " (shown " + vest.getShownArmour()
                    + ", expected 40)");
            Item quality = ac3Vest(20);
            note("AC3 " + check("armour with quality 20: 33 x 1.4", quality.getFinalArmour(), 46.2) + " (shown "
                    + quality.getShownArmour() + ", expected 46)");
            Item combined = build(ItemBase.PLATE_VEST, 0, "LocalIncreasedArmourAndEnergyShield1", values(20));
            combined.setArmour(23);
            combined.setEnergyShield(0);
            note("AC3 combined: " + ranges(combined) + "; " + check("armour 23 x 1.2", combined.getFinalArmour(), 27.6)
                    + " (shown " + combined.getShownArmour() + ", expected 28); " + check("energy shield 0 x 1.2",
                    combined.getFinalEnergyShield(), 0) + " (an increase on zero stays zero)");
        }

        // AC4.
        private void notGivenTwice() {
            Equipment equipment = player.getEquipment();
            Item oldBody = equipment.unequip(EquipmentSlot.BODY_ARMOUR);
            Item oldHelmet = equipment.unequip(EquipmentSlot.HELMET);
            Item oldGloves = equipment.unequip(EquipmentSlot.GLOVES);
            Item oldBoots = equipment.unequip(EquipmentSlot.BOOTS);
            Item oldShield = equipment.unequip(EquipmentSlot.OFF_HAND);
            double bare = player.getStats().get(Stat.ARMOUR);
            Item vest = ac3Vest(0);
            equipment.equip(EquipmentSlot.BODY_ARMOUR, vest);
            double worn = player.getStats().get(Stat.ARMOUR);
            equipment.unequip(EquipmentSlot.BODY_ARMOUR);
            note(String.format(java.util.Locale.ROOT, "AC4 armour stat with no armour worn %.2f; with the AC3 vest "
                            + "(identified = %b): armour stat = %.0f, final item armour = %d, double counted = %b",
                    bare, vest.isIdentified(), worn - bare, vest.getShownArmour(), Math.abs(worn - bare - 40) > TOLERANCE));

            Item kitClub = equipment.unequip(EquipmentSlot.MAIN_HAND);
            double without = player.getStats().get(Stat.PHYSICAL_DAMAGE);
            double attackSpeed = player.getStats().get(Stat.ATTACK_SPEED);
            double critical = player.getStats().get(Stat.CRITICAL_STRIKE_CHANCE);
            Item club = build(ItemBase.DRIFTWOOD_CLUB, 0, "LocalAddedPhysicalDamage1", values(2, 4),
                    "LocalIncreasedPhysicalDamagePercent1", values(20), "LocalIncreasedAttackSpeed2", values(10),
                    "LocalCriticalStrikeChance1", values(20));
            equipment.equip(EquipmentSlot.MAIN_HAND, club);
            double with = player.getStats().get(Stat.PHYSICAL_DAMAGE);
            note(String.format(java.util.Locale.ROOT, "AC4 Stat.PHYSICAL_DAMAGE without the club %.2f, with the AC1 club "
                            + "(and AC2's speed and critical) %.2f: global physical damage change = %.2f; attack speed stat "
                            + "change %.2f, critical stat change %.2f",
                    without, with, with - without, player.getStats().get(Stat.ATTACK_SPEED) - attackSpeed,
                    player.getStats().get(Stat.CRITICAL_STRIKE_CHANCE) - critical));
            equipment.unequip(EquipmentSlot.MAIN_HAND);
            equipment.equip(EquipmentSlot.MAIN_HAND, kitClub);
            for (Object[] back : new Object[][]{{EquipmentSlot.BODY_ARMOUR, oldBody}, {EquipmentSlot.HELMET, oldHelmet},
                    {EquipmentSlot.GLOVES, oldGloves}, {EquipmentSlot.BOOTS, oldBoots}, {EquipmentSlot.OFF_HAND, oldShield}}) {
                if (back[1] != null) {
                    equipment.equip((EquipmentSlot) back[0], (Item) back[1]);
                }
            }
        }

        // AC5: 1000 seeded hits of the basic attack (Player.rollMeleeDamage, the one ZoneScene's
        // swing deals) with the club worn; the target has no armour and no evasion, so each hit
        // is the whole roll.
        private void hits() {
            Equipment equipment = player.getEquipment();
            Item kitClub = equipment.unequip(EquipmentSlot.MAIN_HAND);
            double multiplier = player.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
            double[] local = hitRange(ac1Club(0));
            double[] plain = hitRange(build(ItemBase.DRIFTWOOD_CLUB, 0));
            equipment.equip(EquipmentSlot.MAIN_HAND, kitClub);
            note(String.format(java.util.Locale.ROOT, "AC5 player's global physical multiplier %.4f: no item or passive "
                            + "modifier (Stat.PHYSICAL_DAMAGE %.2f, Stat.MELEE_PHYSICAL_DAMAGE %.2f), only the Marauder's "
                            + "Strength %.0f (Stats.multiplier: 1%% melee physical per 5), so the dealt hits below are the "
                            + "roll x %.4f; the roll before it is what the club decides",
                    multiplier, player.getStats().get(Stat.PHYSICAL_DAMAGE), player.getStats().get(Stat.MELEE_PHYSICAL_DAMAGE),
                    player.getStats().get(Stat.STRENGTH), multiplier));
            note(String.format(java.util.Locale.ROOT, "AC5 1000 seeded hits with the AC1 club worn: before global "
                            + "modifiers min %.3f max %.3f (between 9 and 15 = %b; min >= 9.6 x 0.99 = %b, max <= 14.4 x 1.01 "
                            + "= %b); dealt with the Strength bonus min %.3f max %.3f (= 9.6-14.4 x %.2f: %b)", local[0],
                    local[1], local[0] >= 9 && local[1] <= 15, local[0] >= 9.6 * 0.99, local[1] <= 14.4 * 1.01, local[2],
                    local[3], multiplier, local[2] >= 9.6 * multiplier * 0.99 && local[3] <= 14.4 * multiplier * 1.01));
            note(String.format(java.util.Locale.ROOT, "AC5 1000 seeded hits with a plain club: before global modifiers "
                            + "%.3f-%.3f, dealt %.3f-%.3f; plain club unchanged = %b", plain[0], plain[1], plain[2], plain[3],
                    plain[0] >= 6 && plain[1] <= 8 && plain[0] < 6.1 && plain[1] > 7.9));
        }

        // Min and max of the roll before the player's modifiers, then of the hit dealt.
        private double[] hitRange(Item club) {
            Equipment equipment = player.getEquipment();
            equipment.equip(EquipmentSlot.MAIN_HAND, club);
            java.util.Random before = new java.util.Random(SEED);
            java.util.Random dealt = new java.util.Random(SEED);
            double[] range = {Double.MAX_VALUE, 0, Double.MAX_VALUE, 0};
            for (int i = 0; i < 1000; i++) {
                double roll = player.rollBaseAttackDamage(before);
                double hit = player.rollMeleeDamage(dealt);
                range[0] = Math.min(range[0], roll);
                range[1] = Math.max(range[1], roll);
                range[2] = Math.min(range[2], hit);
                range[3] = Math.max(range[3], hit);
            }
            equipment.unequip(EquipmentSlot.MAIN_HAND);
            return range;
        }

        // AC6.
        private void unidentified() {
            Item club = ac1Club(0);
            club.makeUnidentified();
            java.util.List<String> hidden = tooltip(club);
            String hiddenLine = lineStarting(hidden, "Physical Damage");
            club.identify();
            java.util.List<String> shown = tooltip(club);
            String shownLine = lineStarting(shown, "Physical Damage");
            note("AC6 unidentified copy of the AC1 club: \"" + hiddenLine + "\" (all lines " + hidden + "); identified: \""
                    + shownLine + "\"; unidentified shows base = " + hiddenLine.equals("Physical Damage: 6-8")
                    + ", identified shows 10-14 = " + shownLine.equals("Physical Damage: 10-14"));
        }

        // AC7.
        private void qualityAlone() {
            double[][] expected = {{6, 8}, {6.6, 8.8}, {7.2, 9.6}};
            int[] qualities = {0, 10, 20};
            for (int i = 0; i < qualities.length; i++) {
                Item club = build(ItemBase.DRIFTWOOD_CLUB, qualities[i]);
                note("AC7 Driftwood Club quality " + qualities[i] + ": " + damage(club) + "; "
                        + check("min", club.getPhysicalDamageMin(), expected[i][0]) + "; "
                        + check("max", club.getPhysicalDamageMax(), expected[i][1]) + "; tooltip \""
                        + lineStarting(tooltip(club), "Physical Damage") + "\"");
            }
            Item club = build(ItemBase.DRIFTWOOD_CLUB, 0, "IncreasedLife0", values(9));
            Item vest = build(ItemBase.PLATE_VEST, 0, "IncreasedLife0", values(9));
            vest.setArmour(23);
            boolean same = Math.abs(club.getPhysicalDamageMin() - 6) < 1e-9 && Math.abs(club.getPhysicalDamageMax() - 8) < 1e-9
                    && Math.abs(club.getAttacksPerSecond() - 1000.0 / 690) < 1e-9 && Math.abs(club.getCriticalChance() - 5) < 1e-9
                    && Math.abs(vest.getFinalArmour() - 23) < 1e-9 && vest.getFinalEvasion() == 0
                    && vest.getFinalEnergyShield() == 0;
            note("AC7 an unrelated modifier (" + ranges(club) + "): club " + damage(club) + String.format(
                    java.util.Locale.ROOT, ", %.4f per second, critical %.2f %%", club.getAttacksPerSecond(),
                    club.getCriticalChance()) + "; vest armour " + vest.getFinalArmour() + "; item numbers unchanged = " + same);
        }

        // AC8.
        private void elemental() {
            Item club = build(ItemBase.DRIFTWOOD_CLUB, 0, "LocalAddedFireDamage1", values(3, 7));
            Item increased = build(ItemBase.DRIFTWOOD_CLUB, 0, "LocalAddedFireDamage1", values(3, 7),
                    "LocalIncreasedPhysicalDamagePercent1", values(20));
            java.util.List<String> lines = tooltip(club);
            note("AC8 modifiers: " + ranges(club));
            note("AC8 elemental damage = " + Math.round(club.getAddedFireDamage()[0]) + "-"
                    + Math.round(club.getAddedFireDamage()[1]) + " (tooltip \"" + lineStarting(lines, "Elemental Damage")
                    + "\"); physical damage " + damage(club) + " unchanged at 6-8 = "
                    + lineStarting(lines, "Physical Damage").equals("Physical Damage: 6-8"));
            note("AC8 with 20% increased Physical Damage too: physical " + damage(increased) + ", elemental "
                    + check("min", increased.getAddedFireDamage()[0], 3) + "; " + check("max", increased.getAddedFireDamage()[1], 7)
                    + "; tooltip \"" + lineStarting(tooltip(increased), "Elemental Damage") + "\"");
        }
    }

    // AC9: the AC1 club (quality 20, with AC2's speed and critical), the AC3 vest and a plain club
    // in the open bag, each hovered and shot.
    static class LocalModsTooltips extends LocalModsScript {
        @Override
        protected String name() {
            return "local_mods_tooltips";
        }

        @Override
        protected void script() {
            Item club = build(ItemBase.DRIFTWOOD_CLUB, 20, "LocalAddedPhysicalDamage1", values(2, 4),
                    "LocalIncreasedPhysicalDamagePercent1", values(20), "LocalIncreasedAttackSpeed2", values(10),
                    "LocalCriticalStrikeChance1", values(20));
            Item vest = build(ItemBase.PLATE_VEST, 0, "LocalIncreasedPhysicalDamageReductionRating1", values(10),
                    "LocalIncreasedPhysicalDamageReductionRatingPercent1", values(20));
            vest.setArmour(23);
            Item plain = build(ItemBase.DRIFTWOOD_CLUB, 0);
            then(1, () -> {
                put(club, 0, 0);
                put(vest, 2, 0);
                put(plain, 5, 0);
                if (!panel.isOpen()) {
                    panel.toggle();
                }
            });
            Object[][] shots = {{club, 0, "local_mods_tooltips_weapon"}, {vest, 2, "local_mods_tooltips_armour"},
                    {plain, 5, "local_mods_tooltips_plain"}};
            for (Object[] shot : shots) {
                Item item = (Item) shot[0];
                then(2, () -> placeMouse(panel.cellCentre((int) shot[1], 1)));
                then(3, () -> {
                    FrameCapture.request((String) shot[2]);
                    java.util.List<ItemTooltip.ShownLine> lines = ItemTooltip.shownLinesOf(item, player);
                    note("AC9 " + shot[2] + ": mouse on the " + item.getName() + " = "
                            + (panel.itemAt(game.getMouse().getX(), game.getMouse().getY()) == item) + ", quality "
                            + item.getQuality() + ", identified = " + item.isIdentified() + "; modifiers: " + ranges(item));
                    note("AC9 " + shot[2] + " tooltip lines: " + coloured(item));
                    if (item == plain) {
                        boolean anyBlue = false;
                        for (ItemTooltip.ShownLine line : lines) {
                            anyBlue |= line.blue() && line.text().matches(".*\\d.*") && line.text().contains(": ");
                        }
                        note("AC9 plain club, no modifiers, quality 0: blue = false on every number line = " + !anyBlue);
                    } else if (item == club) {
                        note("AC9 weapon: quality blue = " + blueOf(lines, "Quality") + ", physical blue = "
                                + blueOf(lines, "Physical Damage") + ", attacks per second blue = "
                                + blueOf(lines, "Attacks per Second") + ", critical blue = "
                                + blueOf(lines, "Critical Strike Chance") + ", weapon range blue = "
                                + blueOf(lines, "Weapon Range"));
                    } else {
                        note("AC9 armour: armour blue = " + blueOf(lines, "Armour") + ", evasion line shown = "
                                + !lineStarting(tooltip(item), "Evasion Rating").equals("(none)")
                                + ", energy shield line shown = "
                                + !lineStarting(tooltip(item), "Energy Shield").equals("(none)"));
                    }
                });
            }
        }
    }

    // AC10: the final numbers of 5000 rolled items in one update, then 40 items hovered in the bag.
    static class LocalModsFrameTime extends LocalModsScript {
        private static final ItemBase[] GEAR = {ItemBase.DRIFTWOOD_CLUB, ItemBase.RUSTED_SWORD, ItemBase.DRIFTWOOD_MAUL,
                ItemBase.SPLINTERED_TOWER_SHIELD, ItemBase.IRON_HAT, ItemBase.PLATE_VEST, ItemBase.IRON_GAUNTLETS,
                ItemBase.IRON_GREAVES, ItemBase.SHABBY_JERKIN, ItemBase.SIMPLE_ROBE, ItemBase.GOATHIDE_BUCKLER,
                ItemBase.TWIG_SPIRIT_SHIELD};
        private final java.util.List<java.awt.Point> spots = new java.util.ArrayList<>();
        private final java.util.List<Item> rolled = new java.util.ArrayList<>();
        private java.util.List<Double> frames;
        private int updates;

        @Override
        protected String name() {
            return "local_mods_frame_time";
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
                ItemGenerator generator = new ItemGenerator(new java.util.Random(SEED));
                long start = System.nanoTime();
                for (int i = 0; i < 5000; i++) {
                    rolled.add(generator.make(GEAR[i % GEAR.length], i % 2 == 0 ? Rarity.RARE : Rarity.MAGIC, 13));
                }
                note(String.format(java.util.Locale.ROOT, "AC10 setup: 5000 magic and rare weapons and armour of item "
                        + "level 13 rolled (E02's roller) in %.0f ms, in an update of their own", (System.nanoTime() - start) / 1e6));
            });
            then(1, () -> {
                long start = System.nanoTime();
                double sum = 0;
                int local = 0;
                for (Item item : rolled) {
                    sum += item.getPhysicalDamageMin() + item.getPhysicalDamageMax() + item.getAttacksPerSecond()
                            + item.getCriticalChance() + item.getFinalArmour() + item.getFinalEvasion()
                            + item.getFinalEnergyShield() + item.getAddedFireDamage()[1] + item.getAddedColdDamage()[1]
                            + item.getAddedLightningDamage()[1];
                    for (Item.Affix affix : item.getAffixes()) {
                        for (ItemMod.StatRange range : affix.mod().stats()) {
                            local += ItemStats.isItemLocal(range.stat()) ? 1 : 0;
                        }
                    }
                }
                double millis = (System.nanoTime() - start) / 1e6;
                note(String.format(java.util.Locale.ROOT, "AC10 final numbers of 5000 items (damage, elemental, speed, "
                        + "critical, armour, evasion, energy shield) inside one update in %.2f ms (under 150 = %b); "
                        + "%d local stats among their modifiers, checksum %.1f", millis, millis < 150, local, sum));
            });
            then(1, () -> {
                ItemGenerator generator = new ItemGenerator(new java.util.Random(SEED + 1));
                // The bag holds 60 cells: 12 one-hand weapons (1 x 3) fill rows 0-2, rings and
                // amulets rows 3-4; four armour pieces are worn and hovered in their slots.
                ItemBase[] weapons = {ItemBase.DRIFTWOOD_CLUB, ItemBase.RUSTED_SWORD, ItemBase.GLASS_SHANK,
                        ItemBase.RUSTED_HATCHET};
                int placed = 0;
                for (int column = 0; column < 12; column++) {
                    Item weapon = generator.make(weapons[column % weapons.length], column % 2 == 0 ? Rarity.RARE
                            : Rarity.MAGIC, 13);
                    weapon.setQuality(column * 2);
                    placed += bag.place(weapon, column, 0) ? 1 : 0;
                }
                for (int row = 3; row < 5; row++) {
                    for (int column = 0; column < 12; column++) {
                        Item jewel = generator.make(column % 2 == 0 ? ItemBase.IRON_RING : ItemBase.CORAL_AMULET,
                                column % 2 == 0 ? Rarity.RARE : Rarity.MAGIC, 13);
                        placed += bag.place(jewel, column, row) ? 1 : 0;
                    }
                }
                for (Inventory.Placed item : bag.getItems()) {
                    spots.add(panel.cellCentre(item.column(), item.row()));
                }
                Equipment equipment = player.getEquipment();
                Object[][] worn = {{EquipmentSlot.HELMET, ItemBase.IRON_HAT}, {EquipmentSlot.BODY_ARMOUR, ItemBase.PLATE_VEST},
                        {EquipmentSlot.GLOVES, ItemBase.IRON_GAUNTLETS}, {EquipmentSlot.BOOTS, ItemBase.IRON_GREAVES}};
                for (Object[] slot : worn) {
                    Item piece = generator.make((ItemBase) slot[1], Rarity.RARE, 13);
                    piece.setQuality(20);
                    equipment.equip((EquipmentSlot) slot[0], piece);
                    spots.add(panel.slotCentre((EquipmentSlot) slot[0]));
                    placed++;
                }
                if (!panel.isOpen()) {
                    panel.toggle();
                }
                note("AC10 setup: " + placed + " magic/rare items of item level 13 (12 weapons and 24 rings/amulets in the "
                        + "bag, 4 armour pieces worn), " + spots.size() + " spots pointed at in turn");
            });
            then(5, () -> {
                frames = new java.util.ArrayList<>();
                updates = 0;
            });
            then(150, () -> FrameCapture.request("local_mods_frame_time"));
            then(SAMPLE - 150 + 1, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC10 inventory open, 40 magic/rare items, mouse over a new one every 7 updates",
                        measured));
                note(frameLimits("AC10", measured));
            });
        }
    }
}
