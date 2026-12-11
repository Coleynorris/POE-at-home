package Exile.actors;

import Exile.GameFiles;
import Exile.items.Rarity;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

// A monster's numbers as PoE 1 works them out from its tables (resources/monster_stats.txt):
//   life       = MonsterLife[level] x LifeMultiplier % x rarity life bonus
//   hit        = Damage[level] x DamageMultiplier % x rarity damage bonus, rolled within
//                +/- DamageSpread % of that mean
//   experience = Experience[level] x ExperienceMultiplier % x rarity experience bonus
//   attack     = AttackSpeed ms from the start of one attack to the next
// The magic and rare bonuses are those of MonsterModifiers (Mods MonsterMagic* / MonsterRare*).
public final class MonsterStats {

    // One row of the level table (DefaultMonsterStats).
    public record Level(int level, double damage, double life, double experience,
                        double evasion, double accuracy, double armour) {
    }

    // One kind of monster (MonsterVarieties and its MonsterTypes row). name: the key of its line;
    // shownName: its MonsterVarieties Name (the key, unless the line gives another, as the Drowned
    // of the Coast, whom the game calls "Drowned" as the Strand's).
    public record Kind(String name, String variety, double lifePercent, double damagePercent,
                       double experiencePercent, int attackTime, double movementSpeed, double attackDistance,
                       String type, double damageSpread, double accuracy, double armour, double evasion,
                       String shownName) {
    }

    // The bonuses of a unique monster (Hillock): more life and damage (final) and experience.
    public record UniqueBonus(double lifeFinal, double experience, double damageFinal) {
    }

    private static final String FILE = "monster_stats.txt";
    private static final double UPDATES_PER_SECOND = 60;
    private static final Map<Integer, Level> LEVELS = new TreeMap<>();
    private static final Map<String, Kind> KINDS = new HashMap<>();
    private static UniqueBonus uniqueBonus;
    private static boolean loaded;

    private final Kind kind;
    private final Level level;
    private final Rarity rarity;
    private final boolean unique;

    private MonsterStats(Kind kind, Level level, Rarity rarity, boolean unique) {
        this.kind = kind;
        this.level = level;
        this.rarity = rarity;
        this.unique = unique;
    }

    // The numbers of a kind of monster (its MonsterVarieties Name) of a level and rarity.
    public static MonsterStats of(String kind, int level, Rarity rarity) {
        return new MonsterStats(kind(kind), level(level), rarity, false);
    }

    // The numbers of a unique monster (a boss) of a level: its kind's, with the unique bonus.
    public static MonsterStats unique(String kind, int level) {
        return new MonsterStats(kind(kind), level(level), Rarity.NORMAL, true);
    }

    private static Kind kind(String kind) {
        load();
        Kind found = KINDS.get(kind);
        if (found == null) {
            throw new IllegalArgumentException("No monster kind " + kind + " in " + FILE);
        }
        return found;
    }

    public static Level level(int level) {
        load();
        Level found = LEVELS.get(level);
        if (found == null) {
            throw new IllegalArgumentException("No monster level " + level + " in " + FILE);
        }
        return found;
    }

    // Every row of the level table, by level.
    public static Map<Integer, Level> levels() {
        load();
        return java.util.Collections.unmodifiableMap(LEVELS);
    }

    public static UniqueBonus uniqueBonus() {
        load();
        return uniqueBonus;
    }

    public Kind kind() {
        return kind;
    }

    public int levelNumber() {
        return level.level();
    }

    // Life before the rarity bonus and any modifier, not rounded.
    public double baseLife() {
        return level.life() * kind.lifePercent() / 100;
    }

    // Maximum life (a whole number, as the game shows it) with this much increased life from
    // modifiers (percent), and the rarity bonus.
    public double maximumLife(double increasedLife) {
        return Math.round(baseLife() * (1 + increasedLife / 100) * lifeFactor());
    }

    public double maximumLife() {
        return maximumLife(0);
    }

    public double lifeFactor() {
        return 1 + rarityRules().lifeFinal() / 100;
    }

    // Mean physical damage of one hit before the rarity bonus.
    public double baseHit() {
        return level.damage() * kind.damagePercent() / 100;
    }

    // What the rarity does to each hit: its damage bonus, less the damage its faster
    // attacks cost ("attack speed +X% and damage -X% final").
    public double damageFactor() {
        MonsterModifiers.RarityRules rules = rarityRules();
        return (1 + rules.damageFinal() / 100) * (1 - rules.attackSpeed() / 100);
    }

    // The range a hit is rolled in, before the rarity: baseHit +/- DamageSpread %.
    // The rarity's damageFactor is applied once, to the rolled hit (Monster.rollHit).
    public double minHit() {
        return baseHit() * (1 - kind.damageSpread() / 100);
    }

    public double maxHit() {
        return baseHit() * (1 + kind.damageSpread() / 100);
    }

    // The same range and its middle after the rarity's damage factor: what its hits really do.
    public double meanHitAfterRarity() {
        return baseHit() * damageFactor();
    }

    public double minHitAfterRarity() {
        return minHit() * damageFactor();
    }

    public double maxHitAfterRarity() {
        return maxHit() * damageFactor();
    }

    // A rolled hit kept to a tenth, the precision the hit range is given in (a level 1 Drowned:
    // 3.1 to 5.8): a roll never goes past the range's rounded ends, and stays within 0.05 of
    // the exact table value (3.144 to 5.838).
    public static double roundHit(double hit) {
        return Math.round(hit * 10) / 10.0;
    }

    // Accuracy and armour: the level's value (DefaultMonsterStats) times the type's percent
    // (MonsterTypes Accuracy / Armour). A level 1 Drowned (ZombieStrand: 100, 0): 14 and 0.
    public double accuracy() {
        return level.accuracy() * kind.accuracy() / 100;
    }

    public double armour() {
        return level.armour() * kind.armour() / 100;
    }

    // Evasion the same way (MonsterTypes Evasion). Used by the Hungry Corpse (ZombieTutorial:
    // 0, so 0); the Drowned keeps its own value (Monster.evasion).
    public double evasion() {
        return level.evasion() * kind.evasion() / 100;
    }

    // How much faster than a normal monster it attacks (1 = as fast).
    public double attackSpeed() {
        return 1 + rarityRules().attackSpeed() / 100;
    }

    // Milliseconds from the start of one attack to the next.
    public double attackTimeMillis() {
        return kind.attackTime() / attackSpeed();
    }

    // The same, in updates (60 a second).
    public int attackTimeUpdates() {
        return (int) Math.round(attackTimeMillis() / 1000 * UPDATES_PER_SECOND);
    }

    // Experience a kill gives, before the penalty for a level far from the player's.
    public double experience() {
        return experience(level.level(), kind.experiencePercent() * experienceFactor());
    }

    public double experienceFactor() {
        return 1 + rarityRules().experience() / 100;
    }

    // Experience of a monster of a level worth this percent of a normal one of that level,
    // a whole number as the game's amounts are (DefaultMonsterStats Experience: 20, 51, ...).
    public static double experience(int level, double percent) {
        return Math.round(level(level).experience() * percent / 100);
    }

    public boolean isUnique() {
        return unique;
    }

    // The bonuses as one rarity's rules (a unique monster has no faster attacks or movement).
    private MonsterModifiers.RarityRules rarityRules() {
        if (unique) {
            UniqueBonus bonus = uniqueBonus();
            return new MonsterModifiers.RarityRules(0, 0, 0, 0, bonus.lifeFinal(), bonus.experience(),
                    bonus.damageFinal(), 0, 0);
        }
        if (rarity == Rarity.NORMAL) {
            return new MonsterModifiers.RarityRules(0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
        return MonsterModifiers.rules(rarity);
    }

    private static synchronized void load() {
        if (loaded) {
            return;
        }
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\t");
            switch (parts[0]) {
                case "level" -> {
                    Level row = new Level(Integer.parseInt(parts[1]), Double.parseDouble(parts[2]),
                            Double.parseDouble(parts[3]), Double.parseDouble(parts[4]), Double.parseDouble(parts[5]),
                            Double.parseDouble(parts[6]), Double.parseDouble(parts[7]));
                    LEVELS.put(row.level(), row);
                }
                case "kind" -> KINDS.put(parts[1], new Kind(parts[1], parts[2], Double.parseDouble(parts[3]),
                        Double.parseDouble(parts[4]), Double.parseDouble(parts[5]), Integer.parseInt(parts[6]),
                        Double.parseDouble(parts[7]), Double.parseDouble(parts[8]), parts[9],
                        Double.parseDouble(parts[10]), Double.parseDouble(parts[11]), Double.parseDouble(parts[12]),
                        Double.parseDouble(parts[13]), parts.length > 14 ? parts[14] : parts[1]));
                case "unique" -> uniqueBonus = new UniqueBonus(Double.parseDouble(parts[1]), Double.parseDouble(parts[2]),
                        Double.parseDouble(parts[3]));
                default -> throw new IllegalArgumentException("Unknown line in " + FILE + ": " + line);
            }
        }
        loaded = true;
    }
}
