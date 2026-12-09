package Exile.combat;

import java.util.Set;

// Picks the behaviour of a skill at its release. A strike is tested before the projectile and area
// tags: Molten Strike's Projectile and Area tags are for its balls, thrown from the monster its
// strike hit (none on a miss).
final class SkillBehaviours {

    private static final SkillBehaviour SHIELD_CRUSH = new ShieldCrushBehaviour();
    private static final SkillBehaviour STRIKE = new StrikeBehaviour();
    private static final SkillBehaviour DOUBLE_STRIKE = new DoubleStrikeBehaviour();
    private static final SkillBehaviour VIPER_STRIKE = new ViperStrikeBehaviour();
    private static final SkillBehaviour HOLY_STRIKE = new HolyStrikeBehaviour();
    private static final SkillBehaviour HEAVY_STRIKE = new HeavyStrikeBehaviour();
    private static final SkillBehaviour MOLTEN_STRIKE = new MoltenStrikeBehaviour();
    private static final SkillBehaviour ARROW = new ArrowBehaviour();
    private static final SkillBehaviour THROWN_WEAPON = new ThrownWeaponBehaviour();
    private static final SkillBehaviour PROJECTILE = new ProjectileBehaviour();
    private static final SkillBehaviour AREA = new AreaBehaviour();
    private static final SkillBehaviour GROUND_SLAM = new GroundSlamBehaviour();
    private static final SkillBehaviour PLAIN_HIT = new PlainHitBehaviour();

    private SkillBehaviours() {
    }

    static SkillBehaviour of(Skill skill, SkillStats stats) {
        Set<SkillTag> tags = skill.getTags();
        GemType type = skill.getType();
        if (stats.shieldWaves) {
            return SHIELD_CRUSH;
        }
        if (tags.contains(SkillTag.STRIKE)) {
            return strike(type);
        }
        if (type.firesArrows()) {
            return ARROW;
        }
        if (stats.thrownWeapon) {
            return THROWN_WEAPON;
        }
        if (tags.contains(SkillTag.PROJECTILE)) {
            return PROJECTILE;
        }
        if (tags.contains(SkillTag.AREA)) {
            return type == GemType.GROUND_SLAM ? GROUND_SLAM : AREA;
        }
        return PLAIN_HIT;
    }

    private static SkillBehaviour strike(GemType type) {
        switch (type) {
            case DOUBLE_STRIKE:
                return DOUBLE_STRIKE;
            case VIPER_STRIKE:
                return VIPER_STRIKE;
            case HOLY_STRIKE:
                return HOLY_STRIKE;
            case HEAVY_STRIKE:
                return HEAVY_STRIKE;
            case MOLTEN_STRIKE:
                return MOLTEN_STRIKE;
            default:
                return STRIKE;
        }
    }
}
