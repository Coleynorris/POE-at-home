package Exile;

import java.util.Set;

// The skill of an active gem on its own, before supports.
// Attacks use the main hand weapon (or bare hands): its damage times the gem's damage
// effectiveness, its attack speed changed by the gem, and the player's physical damage
// and attack speed modifiers. Spells use the gem's own damage and cast time with the
// player's spell, fire and elemental damage and cast speed modifiers.
public class ActiveSkill implements Skill {
    // Bare hands in PoE 1: 2 to 6 physical damage, 1.2 attacks per second.
    private static final double UNARMED_MIN = 2;
    private static final double UNARMED_MAX = 6;
    private static final double UNARMED_SPEED = 1.2;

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
        Stats stats = player.getStats();
        SkillStats result = new SkillStats();
        result.manaCost = type.getManaCost();
        if (type.getTags().contains(SkillTag.ATTACK)) {
            Item weapon = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
            boolean armed = weapon != null && weapon.getBase().getAttacksPerSecond() > 0;
            double min = armed ? weapon.getBase().getMinDamage() : UNARMED_MIN;
            double max = armed ? weapon.getBase().getMaxDamage() : UNARMED_MAX;
            double speed = armed ? weapon.getBase().getAttacksPerSecond() : UNARMED_SPEED;
            double multiplier = type.getEffectiveness() / 100 * (type.getTags().contains(SkillTag.MELEE)
                    ? stats.multiplier(Stat.PHYSICAL_DAMAGE, Stat.MELEE_PHYSICAL_DAMAGE)
                    : stats.multiplier(Stat.PHYSICAL_DAMAGE));
            result.minPhysical = min * multiplier;
            result.maxPhysical = max * multiplier;
            result.usesPerSecond = speed * (1 + type.getAttackSpeedChange() / 100) * stats.get(Stat.ATTACK_SPEED) / 100;
        } else {
            double multiplier = stats.multiplier(Stat.SPELL_DAMAGE, Stat.FIRE_DAMAGE, Stat.ELEMENTAL_DAMAGE);
            result.minFire = type.getMinDamage() * multiplier;
            result.maxFire = type.getMaxDamage() * multiplier;
            result.usesPerSecond = 1 / type.getCastTime() * stats.get(Stat.CAST_SPEED) / 100;
        }
        return result;
    }

    @Override
    public String describeSupports() {
        return "";
    }
}
