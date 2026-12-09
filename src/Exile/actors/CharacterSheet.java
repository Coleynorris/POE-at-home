package Exile.actors;

import Exile.combat.Defences;
import Exile.items.EquipmentSlot;
import Exile.GameFiles;
import Exile.items.Item;
import Exile.items.Rarity;
import Exile.combat.Skill;
import Exile.combat.SkillStats;
import Exile.combat.SkillTag;
import Exile.combat.Stat;
import Exile.combat.Stats;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// The numbers of the character panel's Offence and Defence tabs, worked out from the player's
// Stats with the rules the game already uses (no new rule): the main attack's damage and speed,
// its chance to hit a monster of the area level, the armour and evasion estimates against that
// monster, the resistances. The tabs and lines (their table Id, label and format) come from
// resources/character_panel.txt, copied from the game's CharacterPanelTabs and CharacterPanelStats.
public final class CharacterSheet {
    private static final String FILE = "character_panel.txt";
    // The kind of monster the estimates are made against: the area's normal Drowned (the
    // game's own choice of hit is unverified, spec 051).
    private static final String ESTIMATE_MONSTER = "Drowned";
    // The panel's estimate of the physical reduction stops here (poewiki "Armour").
    private static final double MAXIMUM_ARMOUR_REDUCTION = 0.9;
    // Resistances whose maximum is this are shown without it.
    private static final double USUAL_MAXIMUM_RESISTANCE = 75;

    // One tab: its table Id and the name shown.
    public record Tab(String id, String text, String tableRow) {
    }

    // One line: its tab, its CharacterPanelStats Id, label (Text), mode, this game's format, row.
    public record Row(String tab, String id, String label, String mode, String format, String tableRow) {
    }

    // How a resistance value is shown: normal, below 0 (red) or above its maximum (blue).
    public enum Shade { NORMAL, NEGATIVE, ABOVE_MAXIMUM }

    private static final List<Tab> TABS = new ArrayList<>();
    private static final List<Row> ROWS = new ArrayList<>();

    private CharacterSheet() {
    }

    public static List<Tab> tabs() {
        load();
        return TABS;
    }

    // The lines of a tab, in the order shown.
    public static List<Row> rows(String tab) {
        load();
        List<Row> rows = new ArrayList<>();
        for (Row row : ROWS) {
            if (row.tab().equals(tab)) {
                rows.add(row);
            }
        }
        return rows;
    }

    private static synchronized void load() {
        if (!TABS.isEmpty()) {
            return;
        }
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\t");
            if (parts[0].equals("tab")) {
                TABS.add(new Tab(parts[1], parts[2], parts[3]));
            } else if (parts[0].equals("line")) {
                ROWS.add(new Row(parts[1], parts[2], parts[3], parts[4], parts[5], parts[6]));
            }
        }
    }

    // ---- Offence ----

    // The main skill: the skill on the first skill bar slot when it is an attack the player can
    // use, or null for the basic attack.
    public static Skill mainSkill(Player player) {
        Skill skill = player.getSkillBar().skillIn(0, player.getSkills());
        if (skill == null || !skill.getTags().contains(SkillTag.ATTACK) || !player.isGemEnabled(skill.getGem())) {
            return null;
        }
        return skill;
    }

    // One use of the main attack: the skill's numbers (its gem and supports), or the basic
    // attack's (the weapon or bare hands with the physical and melee physical damage
    // modifiers, at the weapon's speed: Player.rollMeleeDamage and the zone's swing time).
    public static SkillStats mainAttack(Player player) {
        Skill skill = mainSkill(player);
        if (skill != null) {
            return skill.computeStats(player);
        }
        SkillStats basic = new SkillStats();
        double multiplier = player.getStats().multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
        basic.minPhysical = player.getExactAttackMinDamage() * multiplier;
        basic.maxPhysical = player.getExactAttackMaxDamage() * multiplier;
        basic.usesPerSecond = player.getAttacksPerSecond();
        return basic;
    }

    // Critical strike chance in percent: the main hand weapon's (Item.getCriticalChance, its
    // local modifiers in it) times the player's increased critical strike chance. Bare hands
    // have none (poewiki "Unarmed": 0 %, the Characters table has no column for it).
    public static double criticalChance(Player player) {
        Item weapon = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
        double base = weapon != null && weapon.getBase().getAttackTimeMillis() > 0 ? weapon.getCriticalChance() : 0;
        return base * player.getStats().multiplier(Stat.CRITICAL_STRIKE_CHANCE);
    }

    // Critical strike multiplier in percent (150 at the start, Player's base).
    public static double criticalMultiplier(Player player) {
        return player.getStats().get(Stat.CRITICAL_STRIKE_MULTIPLIER);
    }

    // 1 + chance x (multiplier - 1): what critical strikes add to an average hit.
    public static double criticalFactor(double chancePercent, double multiplierPercent) {
        return 1 + chancePercent / 100 * (multiplierPercent / 100 - 1);
    }

    // The average hit times the critical factor.
    public static double damagePerUse(Player player, SkillStats attack) {
        return attack.averageDamage() * criticalFactor(criticalChance(player), criticalMultiplier(player));
    }

    // Chance (0 to 1) that the main attack hits a monster of this level (DefaultMonsterStats evasion).
    public static double chanceToHit(Player player, int monsterLevel) {
        return Defences.chanceToHit(player.getStats().get(Stat.ACCURACY), MonsterStats.level(level(monsterLevel)).evasion());
    }

    // ---- Defence ----

    // The average physical hit of a normal monster of this level the estimates use.
    public static double estimateHit(int monsterLevel) {
        return MonsterStats.of(ESTIMATE_MONSTER, level(monsterLevel), Rarity.NORMAL).baseHit();
    }

    // Share (0 to 0.9) of that hit the player's armour takes off.
    public static double armourReduction(Player player, int monsterLevel) {
        return Math.min(MAXIMUM_ARMOUR_REDUCTION, Defences.armourReduction(player.getArmour(), estimateHit(monsterLevel)));
    }

    // Accuracy of a monster of this level (DefaultMonsterStats).
    public static double monsterAccuracy(int monsterLevel) {
        return MonsterStats.level(level(monsterLevel)).accuracy();
    }

    // Chance (0 to 0.95) to evade such a monster's attack: what its chance to hit leaves.
    public static double evadeChance(Player player, int monsterLevel) {
        return 1 - Defences.chanceToHit(monsterAccuracy(monsterLevel), player.getEvasion());
    }

    // A level the monster table has (its first or last row outside it).
    private static int level(int monsterLevel) {
        java.util.Map<Integer, MonsterStats.Level> levels = MonsterStats.levels();
        if (levels.containsKey(monsterLevel)) {
            return monsterLevel;
        }
        // The table's levels come in order (a TreeMap): the nearest end.
        int first = -1;
        int last = -1;
        for (int level : levels.keySet()) {
            first = first < 0 ? level : first;
            last = level;
        }
        return monsterLevel < first ? first : last;
    }

    // ---- The lines ----

    // Fills texts[i] (and shades[i]) with the shown value of each row of a tab, now.
    public static void fill(List<Row> rows, Player player, int areaLevel, String[] texts, Shade[] shades) {
        SkillStats attack = null;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            shades[i] = Shade.NORMAL;
            if (row.tab().equals("Offence") && attack == null) {
                attack = mainAttack(player);
            }
            texts[i] = text(row, player, areaLevel, attack, shades, i);
        }
    }

    private static String text(Row row, Player player, int areaLevel, SkillStats attack, Shade[] shades, int index) {
        Stats stats = player.getStats();
        switch (row.id()) {
            case "DPS":
                return format(row, damagePerUse(player, attack) * attack.usesPerSecond);
            case "DamagePerUse":
                return format(row, damagePerUse(player, attack));
            case "MH_HitChance":
                return format(row, chanceToHit(player, areaLevel) * 100);
            case "APS":
                return format(row, attack.usesPerSecond);
            case "MH_PhysicalDamage":
                return Math.round(attack.minPhysical) + "-" + Math.round(attack.maxPhysical);
            case "MH_Accuracy":
                return format(row, stats.get(Stat.ACCURACY));
            case "MH_CritChance":
                return format(row, criticalChance(player));
            case "MH_CritMulti":
                return format(row, criticalMultiplier(player));
            case "Life":
                return format(row, player.getMaximumLife());
            case "Mana":
                return format(row, player.getMaximumMana());
            case "Armour":
                return format(row, player.getArmour());
            case "ArmourEstimateReduction":
                return format(row, armourReduction(player, areaLevel) * 100);
            case "Evasion":
                return format(row, player.getEvasion());
            case "EvadeChance":
                return format(row, evadeChance(player, areaLevel) * 100);
            case "FireResist":
                return resistance(stats, Stat.FIRE_RESISTANCE, Stat.MAXIMUM_FIRE_RESISTANCE, shades, index);
            case "ColdResist":
                return resistance(stats, Stat.COLD_RESISTANCE, Stat.MAXIMUM_COLD_RESISTANCE, shades, index);
            case "LightningResist":
                return resistance(stats, Stat.LIGHTNING_RESISTANCE, Stat.MAXIMUM_LIGHTNING_RESISTANCE, shades, index);
            case "ChaosResist":
                return resistance(stats, Stat.CHAOS_RESISTANCE, Stat.MAXIMUM_CHAOS_RESISTANCE, shades, index);
            default:
                return "?";
        }
    }

    // A number written the row's way.
    public static String format(Row row, double value) {
        switch (row.format()) {
            case "decimal1":
                return String.format(Locale.ROOT, "%.1f", value);
            case "decimal2":
                return String.format(Locale.ROOT, "%.2f", value);
            case "percent":
                return Math.round(value) + "%";
            case "percent2":
                return String.format(Locale.ROOT, "%.2f%%", value);
            case "plusPercent":
                return "+" + Math.round(value) + "%";
            default:
                // Whole numbers are rounded down, as Stats.getInt and the rest of the UI show them.
                return String.valueOf((int) Math.floor(value + 1e-9));
        }
    }

    // A resistance: its value up to its maximum; above the maximum the maximum with the full
    // value in brackets ("75% (80%)", blue); a maximum other than 75 % is written after a value
    // under it ("30% (max 76%)"); below 0 in red.
    private static String resistance(Stats stats, Stat resistance, Stat maximum, Shade[] shades, int index) {
        int value = (int) Math.floor(stats.get(resistance) + 1e-9);
        int max = (int) Math.floor(stats.get(maximum) + 1e-9);
        if (value > max) {
            shades[index] = Shade.ABOVE_MAXIMUM;
            return max + "% (" + value + "%)";
        }
        if (value < 0) {
            shades[index] = Shade.NEGATIVE;
        }
        return max != USUAL_MAXIMUM_RESISTANCE ? value + "% (max " + max + "%)" : value + "%";
    }
}
