package Exile.combat;

import Exile.items.Item;
import Exile.actors.Player;
import java.util.Set;

// The skill of an active gem on its own, before supports.
// Attacks use the main hand weapon (or the class's bare hands): its damage times the gem's damage
// effectiveness, its attack speed changed by the gem, and the player's physical damage
// and attack speed modifiers (Shield Crush: the gem's and the shield's damage instead of the
// weapon's). Spells use the gem's own damage and cast time with the
// player's spell, fire and elemental damage and cast speed modifiers.
public class ActiveSkill implements Skill {
    private final Item gem;

    public ActiveSkill(Item gem) {
        this.gem = gem;
    }

    @Override
    public Item getGem() {
        return gem;
    }

    @Override
    public GemType getType() {
        return gem.getBase().getGem();
    }

    @Override
    public Set<SkillTag> getTags() {
        return getType().getTags();
    }

    @Override
    public SkillStats computeStats(Player player) {
        GemType type = getType();
        // The numbers of the gem's level (gem_levels.txt).
        int level = gem.getGemLevel();
        Stats stats = player.getStats();
        SkillStats result = new SkillStats();
        result.manaCost = type.getManaCost(level);
        if (type.getTags().contains(SkillTag.GUARD)) {
            // Steelskin: no damage and no cast time (instant); only its cost counts here, the
            // guard comes from Player.useGuard.
            return result;
        }
        if (type.isAura()) {
            // Vitality: no damage, no cast time and no cost (its mana is reserved instead); switching it
            // on and off is Player.useAura.
            return result;
        }
        if (type.isWarcry()) {
            // A warcry: no damage, a cast of 800 ms shortened by its own warcry speed (not by the cast
            // speed: warcries are not spells); the taunt and the buff come at its end (ZoneScene.finishCast).
            result.usesPerSecond = 1000 / type.getWarcryCastMillis(level);
            return result;
        }
        if (type.summonsTotem()) {
            // Decoy Totem: a cast (1000 ms, with the player's cast speed) and no damage; the totem
            // comes at the end of the cast (ZoneScene.placeTotem).
            result.usesPerSecond = 1 / type.getCastTime() * stats.get(Stat.CAST_SPEED) / 100;
            return result;
        }
        if (type.requiresShield()) {
            // Shield Crush and Shield Charge: the gem's own damage plus its per-15 damage for each full 15 of the
            // shield's armour and evasion; the main hand's weapon damage is not used. Its speed
            // is the main hand's (or bare hands') attack time, as any attack.
            result.attack = true;
            int[] range = shieldCrushRange(type, level, shieldDefence(player));
            double multiplier = stats.multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE);
            result.minPhysical = range[0] * multiplier;
            result.maxPhysical = range[1] * multiplier;
            result.usesPerSecond = player.getAttacksPerSecond() * (1 + type.getAttackSpeedChange(level) / 100)
                    * stats.get(Stat.ATTACK_SPEED) / 100;
            if (type.isMovement()) {
                // Shield Charge: the same shield damage, used by a charge. Its attack time (500 ms) is
                // only shown: the charge lasts as long as its run (ZoneScene.updateCharge).
                result.charge = true;
                result.chargeSpeedBonus = type.getMovementSpeedBonus(level);
                result.usesPerSecond = 1000.0 / GemType.CHARGE_ATTACK_TIME_MILLIS * stats.get(Stat.ATTACK_SPEED) / 100;
            } else {
                result.shieldWaves = true;
                result.extraRadiusUnits = type.getExtraRadius(level);
            }
        } else if (type.getTags().contains(SkillTag.ATTACK)) {
            // The weapon's attack, or the class's bare hands (Characters table).
            result.attack = true;
            double min = player.getExactAttackMinDamage();
            double max = player.getExactAttackMaxDamage();
            double speed = player.getAttacksPerSecond();
            double multiplier = type.getEffectiveness(level) / 100 * (type.getTags().contains(SkillTag.MELEE)
                    ? stats.multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE)
                    : stats.multiplier(Stat.PHYSICAL_DAMAGE));
            result.minPhysical = min * multiplier;
            result.maxPhysical = max * multiplier;
            result.usesPerSecond = speed * (1 + type.getAttackSpeedChange(level) / 100) * stats.get(Stat.ATTACK_SPEED) / 100;
            if (type == GemType.MOLTEN_STRIKE) {
                result.physicalToFire = GemType.MOLTEN_STRIKE_FIRE_CONVERSION;
                result.strikeBalls = GemType.MOLTEN_STRIKE_BALLS;
            }
            if (type == GemType.BURNING_ARROW) {
                // All its physical damage becomes fire, and each hit may ignite (T:grantedeffectstatsets r2065).
                result.physicalToFire = GemType.BURNING_ARROW_FIRE_CONVERSION;
                result.igniteChance = GemType.BURNING_ARROW_IGNITE_CHANCE;
            }
            if (type == GemType.DOUBLE_STRIKE) {
                // Each use strikes twice (ZoneScene.release, the second hit GemType.DOUBLE_STRIKE_GAP_MILLIS
                // later), and each hit may cause bleeding (T:grantedeffectstatsets r280). Chance to Bleed's
                // own 25 % is added to this one (SupportedSkill.ChanceToBleed: the stat adds up, unverified).
                result.additionalHits = GemType.DOUBLE_STRIKE_ADDITIONAL_HITS;
                result.bleedChance = GemType.DOUBLE_STRIKE_BLEED_CHANCE;
            }
            if (type == GemType.VIPER_STRIKE) {
                // 60 % of its physical damage becomes chaos, and each hit may poison for the skill's duration
                // (T:grantedeffectstatsets r1103; poison_duration_is_skill_duration). Chance to Poison's 40 % is
                // added to this one (SupportedSkill.ChanceToPoison: the stat adds up, unverified).
                result.physicalToChaos = GemType.VIPER_STRIKE_CHAOS_CONVERSION;
                result.poisonChance = GemType.VIPER_STRIKE_POISON_CHANCE;
                result.poisonSeconds = GemType.VIPER_STRIKE_DURATION_MILLIS / 1000.0;
            }
            if (type == GemType.HOLY_STRIKE) {
                // Half its physical damage becomes lightning (T:grantedeffectstatsets r11402), and each hit summons a
                // Holy Armament, up to the level's number at once, dealing the level's less damage and reaching the
                // level's extra range (T:grantedeffectstatsetsperlevel r76322; ZoneScene.summonArmament).
                result.physicalToLightning = GemType.HOLY_STRIKE_LIGHTNING_CONVERSION;
                result.armamentLimit = type.getMinionMaximum(level);
                result.armamentDamagePercent = type.getMinionDamagePercent(level);
                result.armamentReachUnits = type.getMinionMeleeRangeUnits(level);
            }
            if (type == GemType.SPECTRAL_THROW) {
                // Not a melee skill: the weapon's damage times the level's effectiveness and the player's physical
                // damage modifiers (no melee ones), thrown as a spectral copy that flies out and back (ZoneScene).
                result.thrownWeapon = true;
            }
            if (type == GemType.VIGILANT_STRIKE) {
                // Its hit Fortifies the player (ZoneScene.release, Player.fortify).
                result.fortifyMillis = GemType.VIGILANT_STRIKE_FORTIFY_MILLIS;
            }
            if (type == GemType.GROUND_SLAM) {
                // Its wedge grows with the level; closer monsters take more, and its hits stun
                // more easily (ZoneScene.release, Monster.takeHit).
                result.extraRadiusUnits = type.getExtraRadius(level);
                result.closeTargetBonus = type.getCloseTargetBonus(level);
                result.stunThresholdReduction = GemType.GROUND_SLAM_STUN_THRESHOLD_REDUCTION;
            }
            if (type.isJump()) {
                // Leap Slam: the weapon's damage times the level's effectiveness, used by a jump that
                // ends in a slam (ZoneScene.startLeap, landLeap). Its attack speed is not used: the
                // jump lasts GemType.LEAP_MILLIS.
                result.leap = true;
                result.fullLifeStunBonus = type.getFullLifeStunBonus(level);
            }
        } else {
            double multiplier = stats.multiplier(Stat.SPELL_DAMAGE, Stat.FIRE_DAMAGE, Stat.ELEMENTAL_DAMAGE);
            result.minFire = type.getMinDamage(level) * multiplier;
            result.maxFire = type.getMaxDamage(level) * multiplier;
            result.usesPerSecond = 1 / type.getCastTime() * stats.get(Stat.CAST_SPEED) / 100;
        }
        return result;
    }

    // A Shield Crush (or Shield Charge) hit's damage before any modifier (min, max) for a shield with this much
    // armour and evasion: the level's base damage plus floor(defence / 15) times its per-15 damage.
    public static int[] shieldCrushRange(GemType type, int level, double shieldDefence) {
        int steps = (int) Math.floor(shieldDefence / GemType.SHIELD_CRUSH_ARMOUR_STEP);
        return new int[]{type.getMinDamage(level) + steps * type.getMinPerArmour(level),
                type.getMaxDamage(level) + steps * type.getMaxPerArmour(level)};
    }

    // The worn shield's armour and evasion after its own modifiers (0 without a shield).
    public static double shieldDefence(Player player) {
        Item shield = player.getShield();
        return shield == null ? 0 : shield.getLocalArmourAndEvasion();
    }

    @Override
    public String describeSupports() {
        return "";
    }
}
