package Exile.combat;

import Exile.world.ZoneScene;

// Shield Crush: the swipe sends its three waves toward the aim; each hits when it goes out
// (SkillEffects.updateWaves, later in this update for the first).
final class ShieldCrushBehaviour implements SkillBehaviour {

    @Override
    public void release(PlayerCombat combat, Skill skill, SkillStats stats, double angle) {
        ZoneScene zone = combat.zone;
        combat.log.lastWaves = zone.effects.getCrush().sendWaves(zone.player.getFeetX(), zone.player.getFeetY(), angle, stats);
        zone.hitBarrelsInFront(combat.log.lastWaves.get(combat.log.lastWaves.size() - 1).getReach(), zone.aimX, zone.aimY,
                stats.rollHit(zone.damageRandom), false);
    }
}
