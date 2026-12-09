package Exile.combat;

import Exile.items.Item;
import Exile.actors.Monster;
import Exile.actors.Player;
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
            case CHANCE_TO_BLEED -> new ChanceToBleed(skill, supportGem);
            case CHANCE_TO_POISON -> new ChanceToPoison(skill, supportGem);
            case MOMENTUM -> new Momentum(skill, supportGem);
            case ANCESTRAL_CALL -> new AncestralCall(skill, supportGem);
            case MELEE_SPLASH -> new MeleeSplash(skill, supportGem);
            case LIFETAP -> new Lifetap(skill, supportGem);
            case FLAMEWOOD -> new Flamewood(skill, supportGem);
            case ARCANE_SURGE -> new ArcaneSurge(skill, supportGem);
            case HALLOW -> new Hallow(skill, supportGem);
            case PRISMATIC_BURST -> new PrismaticBurst(skill, supportGem);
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
        change(stats, player);
        return stats;
    }

    // What this support does to the numbers.
    protected abstract void change(SkillStats stats);

    // The same, for a support whose change depends on the player's state (Momentum's stacks).
    protected void change(SkillStats stats, Player player) {
        change(stats);
    }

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

    @Override
    public String describeSupportGems() {
        String rest = inner.describeSupportGems();
        return rest.isEmpty() ? support.getDisplayName() : support.getDisplayName() + ", " + rest;
    }

    // Hallow: the skill's melee hits inflict Hallowing Flame for the level's duration (hallowing_flame_duration_ms,
    // 6000); the flame itself is the monster's (Monster.inflictHallowingFlame, ZoneScene.hitMonster). Only the player's
    // own hits: a Holy Armament's numbers drop it (ZoneScene.armamentStats).
    private static class Hallow extends SupportedSkill {
        Hallow(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.hallowingFlameMillis = (int) value();
        }
    }

    // Prismatic Burst: each hit of the supported attack triggers the Prismatic Burst spell (its chance,
    // trigger_prismatic_burst_on_hit_%_chance, is 100 at every level); the spell's numbers are the gem level's
    // (ZoneScene.triggerPrismaticBurst). Only the cost multiplier (130) changes the attack itself.
    private static class PrismaticBurst extends SupportedSkill {
        PrismaticBurst(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.prismaticBurstLevel = level();
        }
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

    // Arcane Surge: the mana paid for the spell counts toward the level's threshold (Player.useSkill
    // pays it and keeps the count); reaching it gives the Arcane Surge buff (cast speed and mana
    // regeneration for the player). While the buff is on, the spell deals the level's more damage. It
    // is put in at the use only, after the payment (so the use that gives the buff is buffed too), and
    // not in the numbers: the tooltip's damage line stays the unbuffed one.
    private static class ArcaneSurge extends SupportedSkill {
        ArcaneSurge(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.arcaneSurgeThreshold = GemType.ARCANE_SURGE.arcaneSurgeThreshold(level());
            stats.arcaneSurgeDamage = value();
        }

        @Override
        protected void used(Player player, SkillStats stats) {
            if (player.hasArcaneSurge() && !stats.arcaneSurgeApplied) {
                stats.multiplyDamage(1 + stats.arcaneSurgeDamage / 100);
                stats.arcaneSurgeApplied = true;
            }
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
            // Its more damage with ailments: the bleeding a blow causes (Chance to Bleed).
            stats.bleedMultiplier *= 1 + GemType.RUTHLESS.ruthlessAilmentDamage(level()) / 100.0;
            System.out.println("Ruthless: blow on use " + player.getRuthlessUses() + " of " + getType().getDisplayName()
                    + " (" + (int) value() + "% more damage, " + GemType.RUTHLESS.ruthlessAilmentDamage(level())
                    + "% more bleeding damage, stun " + GemType.RUTHLESS_STUN_MILLIS + " ms)");
        }
    }

    // Hits may cause bleeding (25%), and the bleeding deals more damage.
    private static class ChanceToBleed extends SupportedSkill {
        ChanceToBleed(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.bleedChance += GemType.BLEED_CHANCE;
            stats.bleedMultiplier *= 1 + value() / 100;
        }
    }

    // Hits may poison (40 %, added to the skill's own chance), and each hit gets the level's added chaos damage.
    // A skill with no duration of its own poisons for Monster.POISON_BASE_SECONDS (the support has no duration
    // stat: the game's base, unverified).
    private static class ChanceToPoison extends SupportedSkill {
        ChanceToPoison(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.poisonChance += value();
            stats.minChaos += GemType.CHANCE_TO_POISON.getSecondValue(level());
            stats.maxChaos += GemType.CHANCE_TO_POISON.getThirdValue(level());
            if (stats.poisonSeconds <= 0) {
                stats.poisonSeconds = Monster.POISON_BASE_SECONDS;
            }
        }
    }

    // Each use gives the player a Momentum stack; the stacks held raise this skill's attack
    // speed ("increased": added to the player's attack speed modifiers, then the gem's less
    // attack speed applies on top). The player keeps the stacks (the skills are built again
    // from the gems every update).
    private static class Momentum extends SupportedSkill {
        Momentum(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
        }

        @Override
        protected void change(SkillStats stats, Player player) {
            int stacks = player.getMomentumStacks();
            // 1 + the player's increased attack speed / 100 (no "more" attack speed stat here).
            double increased = player.getStats().multiplier(Stat.ATTACK_SPEED);
            stats.usesPerSecond *= (increased + value() * stacks / 100) / increased;
            stats.momentumStacks = stacks;
            stats.momentumSpeedPerStack = value();
        }

        @Override
        protected void used(Player player, SkillStats stats) {
            player.gainMomentumStack(GemType.MOMENTUM.momentumMaxStacks(level()),
                    GemType.MOMENTUM_DURATION_MILLIS * Player.getUpdatesPerSecond() / 1000);
        }
    }

    // The strike also hits other monsters at once (ZoneScene picks them); every hit of the
    // skill deals less damage.
    private static class AncestralCall extends SupportedSkill {
        AncestralCall(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            double less = 1 + value() / 100;
            stats.minPhysical *= less;
            stats.maxPhysical *= less;
            stats.minFire *= less;
            stats.maxFire *= less;
            stats.spiritStrikes += GemType.SPIRIT_STRIKES;
            stats.spiritStrikeDamage = value();
        }
    }

    // Each monster the strike hits splashes: the other monsters around it are hit too, for less
    // damage (ZoneScene.splash). The radius grows with the level's more area of effect.
    private static class MeleeSplash extends SupportedSkill {
        MeleeSplash(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.splashRadius = Math.max(stats.splashRadius, GemType.meleeSplashRadius(level()));
            stats.splashDamage = GemType.MELEE_SPLASH_DAMAGE;
        }
    }

    // The skill is paid with life (its cost already multiplied by 3 above); Player.useSkill pays it
    // and keeps the life spent toward the Lifetap buff. While the buff is on, the skill deals more
    // damage: in the numbers at once when the buff was already on, or for this use's hit when the
    // use's own payment gave the buff (it comes before the damage is rolled).
    private static class Lifetap extends SupportedSkill {
        Lifetap(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
        }

        @Override
        protected void change(SkillStats stats, Player player) {
            stats.costsLife = true;
            stats.lifetapThreshold = GemType.LIFETAP.lifetapThreshold(level());
            stats.lifetapDamage = value();
            if (player.hasLifetap()) {
                applyMoreDamage(stats);
            }
        }

        @Override
        protected void used(Player player, SkillStats stats) {
            if (player.hasLifetap()) {
                applyMoreDamage(stats);
            }
        }

        private void applyMoreDamage(SkillStats stats) {
            if (!stats.lifetapApplied) {
                stats.multiplyDamage(1 + value() / 100);
                stats.lifetapApplied = true;
            }
        }
    }

    // The totem this cast puts down becomes a flamewood totem of this gem's level: the numbers only
    // carry the level, ZoneScene.finishCast gives it to the totem (the gem is read when the cast starts).
    private static class Flamewood extends SupportedSkill {
        Flamewood(Skill inner, Item gem) {
            super(inner, gem);
        }

        @Override
        protected void change(SkillStats stats) {
            stats.flamewoodLevel = level();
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
