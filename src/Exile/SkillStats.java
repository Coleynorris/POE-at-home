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
    // Percent of the physical damage dealt as fire instead (Molten Strike: 60).
    public double physicalToFire;
    // Balls of magma a strike throws from the monster it hits (Molten Strike: 4).
    public int strikeBalls;
    // This use is a Ruthless Support blow (its damage already raised).
    public boolean ruthlessBlow;
    // Shield Crush: the use sends three waves in front of the player, each reaching this many
    // units further (active_skill_base_radius_+).
    public boolean shieldWaves;
    public int extraRadiusUnits;
    // Chance (percent) that a hit causes bleeding (Chance to Bleed: 25), and what the bleed's
    // damage is multiplied by (Chance to Bleed's more bleeding damage, a Ruthless blow's more
    // damage with ailments).
    public double bleedChance;
    public double bleedMultiplier = 1;
    // Ancestral Call: other monsters the strike also hits at once.
    public int spiritStrikes;
    // Ancestral Call's damage change (percent, negative: less), for the tooltip.
    public double spiritStrikeDamage;
    // Momentum: the stacks the player held when this use's speed was worked out, and the
    // increased attack speed per stack (0: no Momentum).
    public int momentumStacks;
    public double momentumSpeedPerStack;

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

    // One damage roll of a hit, by type (so monster resistances apply to its fire part). The
    // share of the physical roll the skill converts becomes fire here, after the supports: as
    // in PoE, "gain as extra fire" (Added Fire Damage) counts the physical damage before it
    // is converted.
    public Damage rollHit(java.util.Random random) {
        double physical = minPhysical + random.nextDouble() * (maxPhysical - minPhysical);
        double converted = physical * physicalToFire / 100;
        return new Damage(physical - converted, minFire + random.nextDouble() * (maxFire - minFire) + converted, 0, 0);
    }

    // A copy whose damage is multiplied by `factor` (Molten Strike's balls hit softer than its strike).
    public SkillStats withDamageTimes(double factor) {
        SkillStats copy = new SkillStats();
        copy.manaCost = manaCost;
        copy.minPhysical = minPhysical * factor;
        copy.maxPhysical = maxPhysical * factor;
        copy.minFire = minFire * factor;
        copy.maxFire = maxFire * factor;
        copy.usesPerSecond = usesPerSecond;
        copy.projectiles = projectiles;
        copy.areaMultiplier = areaMultiplier;
        copy.physicalToFire = physicalToFire;
        copy.strikeBalls = strikeBalls;
        copy.ruthlessBlow = ruthlessBlow;
        copy.shieldWaves = shieldWaves;
        copy.extraRadiusUnits = extraRadiusUnits;
        copy.bleedChance = bleedChance;
        copy.bleedMultiplier = bleedMultiplier;
        copy.spiritStrikes = spiritStrikes;
        copy.spiritStrikeDamage = spiritStrikeDamage;
        copy.momentumStacks = momentumStacks;
        copy.momentumSpeedPerStack = momentumSpeedPerStack;
        return copy;
    }

    // Average damage of a hit, for display.
    public double averageDamage() {
        return (minPhysical + maxPhysical + minFire + maxFire) / 2;
    }
}
