package Exile;

import java.util.Set;

// The skill of an active gem on its own, before supports.
// Attacks use the main hand weapon (or the class's bare hands): its damage times the gem's damage
// effectiveness, its attack speed changed by the gem, and the player's physical damage
// and attack speed modifiers. Spells use the gem's own damage and cast time with the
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
        if (type.getTags().contains(SkillTag.ATTACK)) {
            // The weapon's attack, or the class's bare hands (Characters table).
            double min = player.getAttackMinDamage();
            double max = player.getAttackMaxDamage();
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
        } else {
            double multiplier = stats.multiplier(Stat.SPELL_DAMAGE, Stat.FIRE_DAMAGE, Stat.ELEMENTAL_DAMAGE);
            result.minFire = type.getMinDamage(level) * multiplier;
            result.maxFire = type.getMaxDamage(level) * multiplier;
            result.usesPerSecond = 1 / type.getCastTime() * stats.get(Stat.CAST_SPEED) / 100;
        }
        return result;
    }

    @Override
    public String describeSupports() {
        return "";
    }
}
