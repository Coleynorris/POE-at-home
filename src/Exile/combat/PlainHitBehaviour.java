package Exile.combat;

import Exile.actors.Monster;
import Exile.world.ZoneScene;
import java.util.Set;

// A skill with no strike, projectile or area tag: one hit roll on the nearest monster in front.
final class PlainHitBehaviour implements SkillBehaviour {

    @Override
    public void release(PlayerCombat combat, Skill skill, SkillStats stats, double angle) {
        ZoneScene zone = combat.zone;
        Set<SkillTag> tags = skill.getTags();
        Monster target = combat.strikeTarget();
        if (target != null && combat.hits(target, tags)) {
            combat.hitMonster(target, stats.rollHit(zone.damageRandom), stats);
            combat.afterStrikeHit(target, stats);
        } else if (target == null) {
            zone.hitBarrelsInFront(PlayerCombat.ATTACK_REACH, zone.aimX, zone.aimY, stats.rollHit(zone.damageRandom), true);
        }
    }
}
