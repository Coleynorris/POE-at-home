package Exile.combat;

import Exile.actors.Monster;
import Exile.world.ZoneScene;
import java.util.List;
import java.util.Set;

// An area attack: every monster in the wedge in front rolls its own hit, raised the more the closer
// it stands (SkillStats.closeTargetMultiplier). A skill with its own look overrides showArea.
class AreaBehaviour implements SkillBehaviour {

    @Override
    public final void release(PlayerCombat combat, Skill skill, SkillStats stats, double angle) {
        ZoneScene zone = combat.zone;
        Set<SkillTag> tags = skill.getTags();
        double radius = PlayerCombat.slamRadius(stats);
        double half = Math.toRadians(PlayerCombat.SLAM_HALF_ANGLE_DEGREES);
        showArea(zone, radius, angle, half);
        List<PlayerCombat.Slammed> slammed = new java.util.ArrayList<>();
        for (Monster monster : zone.instance.getMonsters()) {
            double dx = monster.getFeetX() - zone.player.getFeetX();
            double dy = monster.getFeetY() - zone.player.getFeetY();
            double distance = Math.hypot(dx, dy);
            double off = Math.abs(Math.atan2(Math.sin(Math.atan2(dy, dx) - angle), Math.cos(Math.atan2(dy, dx) - angle)));
            if (distance > radius || off > half || monster.isDead()) {
                continue;
            }
            if (combat.hits(monster, tags)) {
                Damage rolled = stats.rollHit(zone.damageRandom);
                Damage hit = rolled.times(stats.closeTargetMultiplier(distance, radius));
                combat.hitMonster(monster, hit, stats);
                slammed.add(new PlayerCombat.Slammed(monster, distance, rolled, hit));
            } else {
                slammed.add(new PlayerCombat.Slammed(monster, distance, null, null));
            }
        }
        combat.log.lastSlammed = slammed;
        zone.hitBarrelsInFront(radius, zone.aimX, zone.aimY, stats.rollHit(zone.damageRandom), false);
    }

    // The look of the wedge on the ground: a plain flash unless the skill has its own.
    void showArea(ZoneScene zone, double radius, double angle, double half) {
        zone.effects.addFlash(zone.player.getFeetX(), zone.player.getFeetY(), radius, angle, half);
    }
}
