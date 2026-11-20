package Exile;

// The numbers of one use of a skill, worked out from the gem, the player's weapon and
// stats, then changed by each support gem linked to it.
public class SkillStats {
    public double manaCost;
    public double minPhysical;
    public double maxPhysical;
    public double minFire;
    public double maxFire;
    // Uses per second (attack speed or cast speed).
    public double usesPerSecond;
    public int projectiles = 1;
    // Multiplier of the area's size (1 = normal); radius grows with its square root.
    public double areaMultiplier = 1;
    // This use is a Ruthless Support blow (its damage already raised).
    public boolean ruthlessBlow;

    // The mana a use costs and the tooltip shows: the exact cost rounded to the nearest whole
    // number (8.4 -> 8). The game's rounding rule isn't in its tables (unverified).
    public int shownManaCost() {
        return (int) Math.round(manaCost);
    }

    // One damage roll of a hit.
    public double rollDamage(java.util.Random random) {
        return minPhysical + random.nextDouble() * (maxPhysical - minPhysical)
                + minFire + random.nextDouble() * (maxFire - minFire);
    }

    // One damage roll of a hit, by type (so monster resistances apply to its fire part).
    public Damage rollHit(java.util.Random random) {
        return new Damage(minPhysical + random.nextDouble() * (maxPhysical - minPhysical),
                minFire + random.nextDouble() * (maxFire - minFire), 0, 0);
    }

    // Average damage of a hit, for display.
    public double averageDamage() {
        return (minPhysical + maxPhysical + minFire + maxFire) / 2;
    }
}
