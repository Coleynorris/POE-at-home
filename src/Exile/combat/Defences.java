package Exile.combat;

// PoE 1's rules for one hit, the same for the player and for monsters: does the attack
// hit (accuracy against evasion), how much physical damage armour takes off, and how
// likely the hit is to stun (by its share of the target's maximum life).
public final class Defences {
    private static final double MINIMUM_CHANCE_TO_HIT = 0.05;
    // A hit whose stun chance is this or less never stuns (TODO rule R2, poewiki "Stun").
    private static final double LOWEST_STUN_CHANCE = 0.2;

    private Defences() {
    }

    // Chance (0 to 1) that an attack hits (poewiki "Accuracy"):
    // 1.25 x accuracy / (accuracy + (evasion / 5) ^ 0.9), at least 5%, at most 100%.
    public static double chanceToHit(double accuracy, double evasion) {
        double chance = 1.25 * accuracy / (accuracy + Math.pow(Math.max(0, evasion) / 5, 0.9));
        return Math.max(MINIMUM_CHANCE_TO_HIT, Math.min(1, chance));
    }

    // Share (0 to 1) of a physical hit that armour takes off (poewiki "Armour"):
    // armour / (armour + 5 x raw damage). No cap.
    public static double armourReduction(double armour, double rawPhysicalDamage) {
        if (armour <= 0 || rawPhysicalDamage <= 0) {
            return 0;
        }
        return armour / (armour + 5 * rawPhysicalDamage);
    }

    // Chance (0 to 1) that a hit stuns (poewiki "Stun"): 200 x damage / maximum life, the
    // damage taken after armour and resistances. At 20% or less it never stuns; from half
    // the maximum life up it always does.
    public static double stunChance(double damage, double maximumLife) {
        if (damage <= 0 || maximumLife <= 0) {
            return 0;
        }
        double chance = 2 * damage / maximumLife;
        return chance <= LOWEST_STUN_CHANCE ? 0 : Math.min(1, chance);
    }

    // The same with the target's stun threshold reduced by this percent (Ground Slam's
    // base_stun_threshold_reduction_+% = 25): the life the damage is compared with shrinks to
    // (1 - reduction / 100) of the maximum, as poewiki "Stun" reads a lower threshold
    // (unverified in the game's files).
    public static double stunChance(double damage, double maximumLife, double thresholdReductionPercent) {
        return stunChance(damage, maximumLife * (1 - thresholdReductionPercent / 100));
    }

    // A roll against a chance: true with that probability.
    public static boolean rolls(double chance, java.util.Random random) {
        return chance >= 1 || (chance > 0 && random.nextDouble() < chance);
    }
}
