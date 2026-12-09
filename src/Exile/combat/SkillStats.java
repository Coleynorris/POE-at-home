package Exile.combat;

// The numbers of one use of a skill, worked out from the gem, the player's weapon and
// stats, then changed by each support gem linked to it.
public class SkillStats {
    public double manaCost;
    public double minPhysical;
    public double maxPhysical;
    public double minFire;
    public double maxFire;
    // Chaos damage added to each hit (Chance to Poison Support's added chaos damage), not converted.
    public double minChaos;
    public double maxChaos;
    // Uses per second (attack speed or cast speed).
    public double usesPerSecond;
    public int projectiles = 1;
    // Multiplier of the area's size (1 = normal); radius grows with its square root.
    public double areaMultiplier = 1;
    // Percent of the physical damage dealt as fire instead (Molten Strike: 60).
    public double physicalToFire;
    // Percent of the physical damage dealt as chaos instead (Viper Strike: 60).
    public double physicalToChaos;
    // Percent of the physical damage dealt as lightning instead (Holy Strike: 50).
    public double physicalToLightning;
    // An attack's numbers (its hits are attack hits: they roll to hit, and use up a monster's Hallowing Flame); false
    // for a spell's.
    public boolean attack;
    // Hallow Support: each melee hit of the player's use inflicts Hallowing Flame on the monster for this long (ms;
    // 0: none). Never set on a Holy Armament's numbers (the support does not modify minions' skills).
    public int hallowingFlameMillis;
    // Holy Strike: a hit summons a Holy Armament, up to this many at once (0: the skill summons none); each armament's
    // damage changed by armamentDamagePercent (-60: 60% less) and its reach grown by armamentReachUnits.
    public int armamentLimit;
    public double armamentDamagePercent;
    public int armamentReachUnits;
    // Prismatic Burst Support: the level of the linked gem (0: none). Each hit of the player's use triggers the
    // Prismatic Burst spell at the monster hit, when its cooldown allows (ZoneScene.triggerPrismaticBurst). Never set
    // on a Holy Armament's numbers (the support cannot modify minions' skills).
    public int prismaticBurstLevel;
    // Spectral Throw: the use throws a spectral copy of the weapon that flies out and returns (SpectralThrow).
    public boolean thrownWeapon;
    // Chance (percent) that a hit poisons (Viper Strike's 60, Chance to Poison's 40, added up), and how long
    // each poison lasts (seconds: the skill's duration, else Monster.POISON_BASE_SECONDS).
    public double poisonChance;
    public double poisonSeconds;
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
    // Double Strike: the strike lands this many more times per use (base_skill_number_of_additional_hits),
    // each a hit of its own (ZoneScene.release).
    public int additionalHits;
    // Chance (percent) that a hit with fire damage ignites (Burning Arrow: 25).
    public double igniteChance;
    // Ancestral Call: other monsters the strike also hits at once.
    public int spiritStrikes;
    // Ancestral Call's damage change (percent, negative: less), for the tooltip.
    public double spiritStrikeDamage;
    // Momentum: the stacks the player held when this use's speed was worked out, and the
    // increased attack speed per stack (0: no Momentum).
    public int momentumStacks;
    public double momentumSpeedPerStack;
    // Ground Slam: more damage (percent) to a monster at the player's feet, falling to none at
    // the wedge's edge (groundslam_damage_to_close_targets_+%_final), and how much lower the
    // target's stun threshold is for its hits (base_stun_threshold_reduction_+%).
    public double closeTargetBonus;
    public double stunThresholdReduction;
    // Vigilant Strike: how long (ms) the player is Fortified when the use hits a monster (0: no Fortify).
    public int fortifyMillis;
    // Shield Charge: the use is a charge (Dash) toward the aim, at the player's movement speed raised
    // by this much (percent; base_movement_velocity_+%).
    public boolean charge;
    public double chargeSpeedBonus;
    // Leap Slam: the use is a jump (Dash over what is in the way) toward the aim, ending in a slam
    // that always stuns a monster on full life, for this much longer (percent;
    // stun_duration_+%_vs_enemies_that_are_on_full_life).
    public boolean leap;
    public double fullLifeStunBonus;
    // Melee Splash: the strike also hits the other monsters within this radius (px) of each monster
    // it hits (0: no splash), for its damage changed by splashDamage percent (-40: 40% less).
    public double splashRadius;
    public double splashDamage;
    // Lifetap: the use is paid with life, not mana (the cost is still manaCost); the life spent adds
    // up to lifetapThreshold for the Lifetap buff, which gives lifetapDamage percent more damage.
    // lifetapApplied: the buff's more damage is already in these numbers.
    public boolean costsLife;
    public int lifetapThreshold;
    public double lifetapDamage;
    public boolean lifetapApplied;
    // Flamewood: the level of the linked Flamewood gem (0: none). The totem this cast puts down
    // launches Avenging Flame at the enemies that hit it (Totem.struckBy).
    public int flamewoodLevel;
    // Arcane Surge: the mana paid for the use adds up to arcaneSurgeThreshold (0: no Arcane Surge
    // linked) for the Arcane Surge buff, which gives the supported spell arcaneSurgeDamage percent more
    // damage. arcaneSurgeApplied: the buff's more damage is already in these numbers.
    public int arcaneSurgeThreshold;
    public double arcaneSurgeDamage;
    public boolean arcaneSurgeApplied;

    // The mana a use costs and the tooltip shows: the exact cost rounded to the nearest whole
    // number (8.4 -> 8). The game's rounding rule isn't in its tables (unverified).
    public int shownManaCost() {
        return (int) Math.round(manaCost);
    }

    // The cost line as the tooltip writes it: "21 Life" with Lifetap, else "7 Mana".
    public String costText() {
        return shownManaCost() + (costsLife ? " Life" : " Mana");
    }

    // Every damage part multiplied by `factor` (a "more" or "less" of a support).
    public void multiplyDamage(double factor) {
        minPhysical *= factor;
        maxPhysical *= factor;
        minFire *= factor;
        maxFire *= factor;
        minChaos *= factor;
        maxChaos *= factor;
    }

    // One damage roll of a hit.
    public double rollDamage(java.util.Random random) {
        return minPhysical + random.nextDouble() * (maxPhysical - minPhysical)
                + minFire + random.nextDouble() * (maxFire - minFire) + rollChaos(random);
    }

    // The added chaos part of a roll: no random number is drawn without one, so the other skills' rolls stay
    // the same as before chaos damage existed.
    private double rollChaos(java.util.Random random) {
        return maxChaos <= 0 ? 0 : minChaos + random.nextDouble() * (maxChaos - minChaos);
    }

    // One damage roll of a hit, by type (so monster resistances apply to its fire part). The
    // share of the physical roll the skill converts becomes fire here, after the supports: as
    // in PoE, "gain as extra fire" (Added Fire Damage) counts the physical damage before it
    // is converted.
    public Damage rollHit(java.util.Random random) {
        double physical = minPhysical + random.nextDouble() * (maxPhysical - minPhysical);
        // All of it at 100 % (Burning Arrow), so no rounding leaves a sliver of physical damage.
        double converted = physicalToFire >= 100 ? physical : physical * physicalToFire / 100;
        double fire = minFire + random.nextDouble() * (maxFire - minFire) + converted;
        // Holy Strike: its share of the physical roll becomes lightning (no random number drawn for it, so the other
        // skills' rolls are unchanged).
        double toLightning = physical * physicalToLightning / 100;
        if (physicalToChaos <= 0 && maxChaos <= 0) {
            return new Damage(physical - converted - toLightning, fire, 0, toLightning);
        }
        // Viper Strike: its share of the physical roll becomes chaos; added chaos (Chance to Poison) is chaos
        // already, so the conversion doesn't touch it.
        double toChaos = physical * physicalToChaos / 100;
        return new Damage(physical - converted - toChaos - toLightning, fire, 0, toLightning,
                toChaos + rollChaos(random));
    }

    // A copy whose damage is multiplied by `factor` (Molten Strike's balls hit softer than its strike).
    public SkillStats withDamageTimes(double factor) {
        SkillStats copy = new SkillStats();
        copy.manaCost = manaCost;
        copy.minPhysical = minPhysical * factor;
        copy.maxPhysical = maxPhysical * factor;
        copy.minFire = minFire * factor;
        copy.maxFire = maxFire * factor;
        copy.minChaos = minChaos * factor;
        copy.maxChaos = maxChaos * factor;
        copy.physicalToChaos = physicalToChaos;
        copy.physicalToLightning = physicalToLightning;
        copy.attack = attack;
        copy.hallowingFlameMillis = hallowingFlameMillis;
        copy.armamentLimit = armamentLimit;
        copy.armamentDamagePercent = armamentDamagePercent;
        copy.armamentReachUnits = armamentReachUnits;
        copy.prismaticBurstLevel = prismaticBurstLevel;
        copy.thrownWeapon = thrownWeapon;
        copy.poisonChance = poisonChance;
        copy.poisonSeconds = poisonSeconds;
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
        copy.additionalHits = additionalHits;
        copy.igniteChance = igniteChance;
        copy.spiritStrikes = spiritStrikes;
        copy.spiritStrikeDamage = spiritStrikeDamage;
        copy.momentumStacks = momentumStacks;
        copy.momentumSpeedPerStack = momentumSpeedPerStack;
        copy.closeTargetBonus = closeTargetBonus;
        copy.stunThresholdReduction = stunThresholdReduction;
        copy.fortifyMillis = fortifyMillis;
        copy.charge = charge;
        copy.chargeSpeedBonus = chargeSpeedBonus;
        copy.leap = leap;
        copy.fullLifeStunBonus = fullLifeStunBonus;
        copy.splashRadius = splashRadius;
        copy.splashDamage = splashDamage;
        copy.costsLife = costsLife;
        copy.lifetapThreshold = lifetapThreshold;
        copy.lifetapDamage = lifetapDamage;
        copy.lifetapApplied = lifetapApplied;
        copy.flamewoodLevel = flamewoodLevel;
        copy.arcaneSurgeThreshold = arcaneSurgeThreshold;
        copy.arcaneSurgeDamage = arcaneSurgeDamage;
        copy.arcaneSurgeApplied = arcaneSurgeApplied;
        return copy;
    }

    // Ground Slam's multiplier for a monster this far from the player in a wedge of this
    // radius: 1 + bonus / 100 at the feet, 1 at the edge, in a straight line between (the
    // fall-off is the spec's reading, unverified in the game's files). 1 for other skills.
    public double closeTargetMultiplier(double distance, double radius) {
        if (closeTargetBonus == 0 || radius <= 0) {
            return 1;
        }
        double share = Math.max(0, Math.min(1, distance / radius));
        return 1 + closeTargetBonus / 100 * (1 - share);
    }

    // Average damage of a hit, for display.
    public double averageDamage() {
        return (minPhysical + maxPhysical + minFire + maxFire + minChaos + maxChaos) / 2;
    }
}
