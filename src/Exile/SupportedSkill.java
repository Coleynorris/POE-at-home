package Exile;

import java.util.Set;

// A skill with one support gem applied (Decorator pattern): it wraps another skill (the
// active skill, or one already supported), takes its numbers and changes them. Every
// support multiplies the mana cost; each kind changes something else (see subclasses).
public abstract class SupportedSkill implements Skill {
    private final Skill inner;
    private final GemType support;
    // The support gem item: its level picks the support's numbers.
    private final Item supportGem;

    protected SupportedSkill(Skill inner, Item supportGem) {
        this.inner = inner;
        this.supportGem = supportGem;
        this.support = supportGem.getBase().getGem();
    }

    // Wraps a skill with the decorator for this support gem.
    public static Skill wrap(Skill skill, Item supportGem) {
        return switch (supportGem.getBase().getGem()) {
            case ADDED_FIRE_DAMAGE -> new AddedFireDamage(skill, supportGem);
            case FASTER_ATTACKS -> new FasterAttacks(skill, supportGem);
            case MULTIPLE_PROJECTILES -> new MultipleProjectiles(skill, supportGem);
            case INCREASED_AREA_OF_EFFECT -> new IncreasedAreaOfEffect(skill, supportGem);
            case RUTHLESS -> new Ruthless(skill, supportGem);
            default -> throw new IllegalArgumentException(supportGem.getName() + " is not a support gem");
        };
    }

    @Override
    public boolean hasSupport(GemType type) {
        return support == type || inner.hasSupport(type);
    }

    @Override
    public final void use(Player player, SkillStats stats) {
        inner.use(player, stats);
        used(player, stats);
    }

    // What this support does when the skill is used (most do nothing then).
    protected void used(Player player, SkillStats stats) {
    }

    @Override
    public final SkillStats computeStats(Player player) {
        SkillStats stats = inner.computeStats(player);
        stats.manaCost = stats.manaCost * support.getCostMultiplier() / 100;
        change(stats);
        return stats;
    }

    // What this support does to the numbers.
    protected abstract void change(SkillStats stats);

    // The support's value at its gem's level.
    protected double value() {
        return support.getValue(supportGem.getGemLevel());
    }

    protected int level() {
        return supportGem.getGemLevel();
    }

    @Override
    public Item getGem() {
        return inner.getGem();
    }

    @Override
    public GemType getType() {
        return inner.getType();
    }

    @Override
    public Set<SkillTag> getTags() {
        return inner.getTags();
    }

    @Override
    public String describeSupports() {
        String rest = inner.describeSupports();
        String name = support.getDisplayName().replace(" Support", "");
        return rest.isEmpty() ? name : name + ", " + rest;
    }

    // Gain a share of physical damage as extra fire damage.
    private static class AddedFireDamage extends SupportedSkill {
        AddedFireDamage(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.minFire += stats.minPhysical * value() / 100;
            stats.maxFire += stats.maxPhysical * value() / 100;
        }
    }

    // More attack speed.
    private static class FasterAttacks extends SupportedSkill {
        FasterAttacks(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.usesPerSecond *= 1 + value() / 100;
        }
    }

    // More projectiles, each one weaker.
    private static class MultipleProjectiles extends SupportedSkill {
        private static final double LESS_DAMAGE = 0.85;

        MultipleProjectiles(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.projectiles += (int) value();
            stats.minPhysical *= LESS_DAMAGE;
            stats.maxPhysical *= LESS_DAMAGE;
            stats.minFire *= LESS_DAMAGE;
            stats.maxFire *= LESS_DAMAGE;
        }
    }

    // Every third use is a ruthless blow: more damage (the player counts the uses, since the
    // skills are built again from the gems every update).
    private static class Ruthless extends SupportedSkill {
        Ruthless(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
        }

        @Override
        protected void used(Player player, SkillStats stats) {
            if (!player.countRuthlessUse(getGem())) {
                return;
            }
            double more = 1 + value() / 100;
            stats.ruthlessBlow = true;
            stats.minPhysical *= more;
            stats.maxPhysical *= more;
            stats.minFire *= more;
            stats.maxFire *= more;
            System.out.println("Ruthless: blow on use " + player.getRuthlessUses() + " of " + getType().getDisplayName()
                    + " (" + (int) value() + "% more damage, " + GemType.RUTHLESS.ruthlessAilmentDamage(level())
                    + "% more ailment damage, stun " + GemType.RUTHLESS_STUN_MILLIS + " ms; no bleeding yet)");
        }
    }

    // A bigger area.
    private static class IncreasedAreaOfEffect extends SupportedSkill {
        IncreasedAreaOfEffect(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.areaMultiplier *= 1 + value() / 100;
        }
    }
}
