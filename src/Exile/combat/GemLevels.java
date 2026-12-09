package Exile.combat;

import Exile.GameFiles;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The numbers of each gem level, from PoE 1's tables (resources/gem_levels.txt): the total
// experience a gem needs for each level, the player level a gem level needs, and the skill's
// numbers at that level (with its cooldown, for the skills that have one). A gem without rows
// in the file stays at level 1.
public final class GemLevels {
    private static final String FILE = "gem_levels.txt";

    // One level of a gem. Fields a gem doesn't use are 0 (effectiveness: attacks only,
    // damage: spells and Shield Crush, value: supports only, the shield's added damage per 15
    // armour: Shield Crush only; the extra radius: Shield Crush and Ground Slam; a second and
    // third value: supports with more than one number per level, Momentum; the more damage to
    // close targets: Ground Slam only).
    public record Row(int level, int playerLevel, int manaCost, double attackSpeedChange, double effectiveness,
                      int minDamage, int maxDamage, double value, int minPerArmour, int maxPerArmour,
                      int extraRadius, double secondValue, double thirdValue, int closeTargetBonus) {
    }

    // A skill's cooldown at one gem level (T:grantedeffectsperlevel Cooldown, CooldownGroup,
    // StoredUses). Skills without one have no row.
    public record CooldownRow(int level, int millis, int group, int storedUses) {
    }

    private static final Map<String, List<Long>> EXPERIENCE = new HashMap<>();
    private static final EnumMap<GemType, String> EXPERIENCE_TYPE = new EnumMap<>(GemType.class);
    private static final EnumMap<GemType, List<Row>> ROWS = new EnumMap<>(GemType.class);
    private static final EnumMap<GemType, List<CooldownRow>> COOLDOWNS = new EnumMap<>(GemType.class);
    // A guard skill's damage limit per gem level (Steelskin: quick_guard_damage_absorb_limit).
    private static final EnumMap<GemType, List<Integer>> GUARD_LIMITS = new EnumMap<>(GemType.class);
    // A totem skill's more totem life per gem level, percent (Decoy Totem: totem_life_+%).
    private static final EnumMap<GemType, List<Integer>> TOTEM_LIFE = new EnumMap<>(GemType.class);
    // A movement skill's more movement speed per gem level, percent (Shield Charge: base_movement_velocity_+%).
    private static final EnumMap<GemType, List<Integer>> MOVEMENT_SPEED = new EnumMap<>(GemType.class);
    // A skill's increased stun duration against enemies on full life per gem level, percent (Leap Slam:
    // stun_duration_+%_vs_enemies_that_are_on_full_life).
    private static final EnumMap<GemType, List<Integer>> FULL_LIFE_STUN = new EnumMap<>(GemType.class);
    // An aura's numbers per gem level: the flat mana it reserves while on, the life it regenerates
    // per minute, and its radius bonus in units (Vitality).
    public record ReserveRow(int level, int manaReserved, int lifePerMinute, int radiusBonus) {
    }

    private static final EnumMap<GemType, List<ReserveRow>> RESERVES = new EnumMap<>(GemType.class);
    // A warcry's numbers per gem level: its faster cast (warcry_speed_+%) and its buff's duration in ms
    // (base_skill_effect_duration).
    public record WarcryRow(int level, int speedPercent, int durationMillis) {
    }

    private static final EnumMap<GemType, List<WarcryRow>> WARCRIES = new EnumMap<>(GemType.class);
    // A minion skill's numbers per gem level: the minions' extra melee range in units (minion_melee_range_+), the
    // most of them at once, and their more or less damage in percent (active_skill_minion_damage_+%_final).
    public record MinionRow(int level, int meleeRangeUnits, int maximum, int damagePercent) {
    }

    private static final EnumMap<GemType, List<MinionRow>> MINIONS = new EnumMap<>(GemType.class);
    // The spell a support triggers, per support gem level (Prismatic Burst): its cooldown (ms) and stored uses, its
    // base cold, fire and lightning damage ranges, and its extra radius in units (active_skill_base_radius_+).
    public record BurstRow(int level, int cooldownMillis, int storedUses, int minCold, int maxCold, int minFire,
                           int maxFire, int minLightning, int maxLightning, int extraRadiusUnits) {
    }

    private static final EnumMap<GemType, List<BurstRow>> BURSTS = new EnumMap<>(GemType.class);
    // Gems whose table effectiveness is the whole percentage x 100 (19020 = 190.2%), not the part
    // above 100% (a "whole" line before their rows; spec 054's reading for Vigilant Strike).
    private static final java.util.Set<GemType> WHOLE_EFFECTIVENESS = java.util.EnumSet.noneOf(GemType.class);

    static {
        load();
    }

    private GemLevels() {
    }

    // The gem's row for that level, or null when the file has none.
    public static Row row(GemType type, int level) {
        List<Row> rows = ROWS.get(type);
        return rows == null || level < 1 || level > rows.size() ? null : rows.get(level - 1);
    }

    // The skill's cooldown row for that level, or null when it has no cooldown.
    public static CooldownRow cooldown(GemType type, int level) {
        List<CooldownRow> rows = COOLDOWNS.get(type);
        return rows == null || level < 1 || level > rows.size() ? null : rows.get(level - 1);
    }

    // A guard skill's damage limit at that level (0 for any other skill).
    public static int guardLimit(GemType type, int level) {
        List<Integer> limits = GUARD_LIMITS.get(type);
        return limits == null || level < 1 || level > limits.size() ? 0 : limits.get(level - 1);
    }

    // A totem skill's totem life bonus at that level, percent (0 for any other skill).
    public static int totemLifeBonus(GemType type, int level) {
        List<Integer> bonuses = TOTEM_LIFE.get(type);
        return bonuses == null || level < 1 || level > bonuses.size() ? 0 : bonuses.get(level - 1);
    }

    // A movement skill's movement speed bonus at that level, percent (0 for any other skill).
    public static int movementSpeedBonus(GemType type, int level) {
        List<Integer> bonuses = MOVEMENT_SPEED.get(type);
        return bonuses == null || level < 1 || level > bonuses.size() ? 0 : bonuses.get(level - 1);
    }

    // A skill's longer stun against enemies on full life at that level, percent (0 for any other skill).
    public static int fullLifeStunBonus(GemType type, int level) {
        List<Integer> bonuses = FULL_LIFE_STUN.get(type);
        return bonuses == null || level < 1 || level > bonuses.size() ? 0 : bonuses.get(level - 1);
    }

    // An aura's reservation row at that level, or null (not an aura, or no row for the level).
    public static ReserveRow reserve(GemType type, int level) {
        List<ReserveRow> rows = RESERVES.get(type);
        return rows == null || level < 1 || level > rows.size() ? null : rows.get(level - 1);
    }

    // A warcry's row at that level, or null (not a warcry, or no row for the level).
    public static WarcryRow warcry(GemType type, int level) {
        List<WarcryRow> rows = WARCRIES.get(type);
        return rows == null || level < 1 || level > rows.size() ? null : rows.get(level - 1);
    }

    // A minion skill's row at that level, or null (not a minion skill, or no row for the level).
    public static MinionRow minion(GemType type, int level) {
        List<MinionRow> rows = MINIONS.get(type);
        return rows == null || level < 1 || level > rows.size() ? null : rows.get(level - 1);
    }

    // A triggered spell's row at the support's level, or null (no such spell, or no row for the level).
    public static BurstRow burst(GemType type, int level) {
        List<BurstRow> rows = BURSTS.get(type);
        return rows == null || level < 1 || level > rows.size() ? null : rows.get(level - 1);
    }

    // The highest level the gem can reach here (1 for a gem without rows).
    public static int lastLevel(GemType type) {
        List<Row> rows = ROWS.get(type);
        List<Long> totals = experienceTable(type);
        return rows == null || totals.isEmpty() ? 1 : Math.min(rows.size(), totals.size());
    }

    // The total experience a gem of this type needs to be at that level.
    public static long experienceFor(GemType type, int level) {
        return experienceTable(type).get(level - 1);
    }

    // The gem's experience type (T:skillgems ItemExperienceType), or null.
    public static String experienceType(GemType type) {
        return EXPERIENCE_TYPE.get(type);
    }

    // Total experience per level of an experience type, level 1 first (empty if unknown).
    public static List<Long> experienceTable(String experienceType) {
        return EXPERIENCE.getOrDefault(experienceType, List.of());
    }

    public static List<Long> experienceTable(GemType type) {
        return experienceTable(EXPERIENCE_TYPE.get(type));
    }

    private static void load() {
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\t");
            switch (f[0]) {
                case "experience" -> {
                    List<Long> totals = EXPERIENCE.computeIfAbsent(f[1], k -> new ArrayList<>());
                    check(totals.size() + 1 == Integer.parseInt(f[2]), line);
                    totals.add(Long.parseLong(f[3]));
                }
                case "gem" -> EXPERIENCE_TYPE.put(GemType.valueOf(f[1]), f[2]);
                case "whole" -> WHOLE_EFFECTIVENESS.add(GemType.valueOf(f[1]));
                case "active" -> {
                    // 9 fields, 11 with the extra radius and the close-target bonus (Ground
                    // Slam), or 12 with the shield's three (Shield Crush).
                    check(f.length == 9 || f.length == 11 || f.length == 12, line);
                    // The table's effectiveness is how far above the base damage the skill goes
                    // (Ground Slam's 3230 is the 132.3% it deals): 100% plus the value / 100.
                    // A "whole" gem's value is the percentage itself: the value / 100.
                    boolean whole = WHOLE_EFFECTIVENESS.contains(GemType.valueOf(f[1]));
                    double effectiveness = f[6].equals("-") ? 0
                            : (whole ? 0 : 100) + Integer.parseInt(f[6]) / 100.0;
                    boolean shield = f.length == 12;
                    boolean slam = f.length == 11;
                    int extraRadius = shield ? number(f[11]) : slam ? number(f[9]) : 0;
                    add(line, new Row(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                            Double.parseDouble(f[5]), effectiveness, number(f[7]), number(f[8]), 0,
                            shield ? number(f[9]) : 0, shield ? number(f[10]) : 0, extraRadius, 0, 0,
                            slam ? number(f[10]) : 0), f[1]);
                }
                case "support" -> {
                    // 5 fields, 6 with a second value (Lifetap), or 7 with a second and third
                    // value (Momentum).
                    check(f.length >= 5 && f.length <= 7, line);
                    add(line, new Row(Integer.parseInt(f[2]), Integer.parseInt(f[3]), 0, 0, 0, 0, 0,
                            Double.parseDouble(f[4]), 0, 0, 0, f.length > 5 ? Double.parseDouble(f[5]) : 0,
                            f.length > 6 ? Double.parseDouble(f[6]) : 0, 0), f[1]);
                }
                case "cooldown" -> {
                    check(f.length == 6, line);
                    List<CooldownRow> rows = COOLDOWNS.computeIfAbsent(GemType.valueOf(f[1]), k -> new ArrayList<>());
                    check(rows.size() + 1 == Integer.parseInt(f[2]), line);
                    rows.add(new CooldownRow(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                            Integer.parseInt(f[5])));
                }
                case "guard" -> {
                    check(f.length == 4, line);
                    List<Integer> limits = GUARD_LIMITS.computeIfAbsent(GemType.valueOf(f[1]), k -> new ArrayList<>());
                    check(limits.size() + 1 == Integer.parseInt(f[2]), line);
                    limits.add(Integer.parseInt(f[3]));
                }
                case "totem" -> {
                    check(f.length == 4, line);
                    List<Integer> bonuses = TOTEM_LIFE.computeIfAbsent(GemType.valueOf(f[1]), k -> new ArrayList<>());
                    check(bonuses.size() + 1 == Integer.parseInt(f[2]), line);
                    bonuses.add(Integer.parseInt(f[3]));
                }
                case "movement" -> {
                    check(f.length == 4, line);
                    List<Integer> bonuses = MOVEMENT_SPEED.computeIfAbsent(GemType.valueOf(f[1]), k -> new ArrayList<>());
                    check(bonuses.size() + 1 == Integer.parseInt(f[2]), line);
                    bonuses.add(Integer.parseInt(f[3]));
                }
                case "stun" -> {
                    check(f.length == 4, line);
                    List<Integer> bonuses = FULL_LIFE_STUN.computeIfAbsent(GemType.valueOf(f[1]), k -> new ArrayList<>());
                    check(bonuses.size() + 1 == Integer.parseInt(f[2]), line);
                    bonuses.add(Integer.parseInt(f[3]));
                }
                case "reserve" -> {
                    check(f.length == 6, line);
                    List<ReserveRow> rows = RESERVES.computeIfAbsent(GemType.valueOf(f[1]), k -> new ArrayList<>());
                    check(rows.size() + 1 == Integer.parseInt(f[2]), line);
                    rows.add(new ReserveRow(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                            Integer.parseInt(f[5])));
                }
                case "warcry" -> {
                    check(f.length == 5, line);
                    List<WarcryRow> rows = WARCRIES.computeIfAbsent(GemType.valueOf(f[1]), k -> new ArrayList<>());
                    check(rows.size() + 1 == Integer.parseInt(f[2]), line);
                    rows.add(new WarcryRow(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4])));
                }
                case "minion" -> {
                    check(f.length == 6, line);
                    List<MinionRow> rows = MINIONS.computeIfAbsent(GemType.valueOf(f[1]), k -> new ArrayList<>());
                    check(rows.size() + 1 == Integer.parseInt(f[2]), line);
                    rows.add(new MinionRow(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                            Integer.parseInt(f[5])));
                }
                case "burst" -> {
                    check(f.length == 12, line);
                    List<BurstRow> rows = BURSTS.computeIfAbsent(GemType.valueOf(f[1]), k -> new ArrayList<>());
                    check(rows.size() + 1 == Integer.parseInt(f[2]), line);
                    rows.add(new BurstRow(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                            Integer.parseInt(f[5]), Integer.parseInt(f[6]), Integer.parseInt(f[7]), Integer.parseInt(f[8]),
                            Integer.parseInt(f[9]), Integer.parseInt(f[10]), Integer.parseInt(f[11])));
                }
                default -> check(false, line);
            }
        }
    }

    private static void add(String line, Row row, String gem) {
        List<Row> rows = ROWS.computeIfAbsent(GemType.valueOf(gem), k -> new ArrayList<>());
        check(rows.size() + 1 == row.level(), line);
        rows.add(row);
    }

    private static int number(String field) {
        return field.equals("-") ? 0 : Integer.parseInt(field);
    }

    private static void check(boolean good, String line) {
        if (!good) {
            throw new IllegalStateException("Bad line in " + FILE + ": " + line);
        }
    }
}
