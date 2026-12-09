package Exile.combat;

import Exile.world.ZoneScene;

// A projectile spell (Fireball): its projectiles fanned around the aim.
public final class ProjectileBehaviour implements SkillBehaviour {

    // The angle between two projectiles of one use, in degrees (Fireball's, arrows, thrown weapons).
    public static final double PROJECTILE_SPREAD_DEGREES = 12;

    @Override
    public void release(PlayerCombat combat, Skill skill, SkillStats stats, double angle) {
        ZoneScene zone = combat.zone;
        double spread = Math.toRadians(PROJECTILE_SPREAD_DEGREES);
        for (int i = 0; i < stats.projectiles; i++) {
            double offset = (i - (stats.projectiles - 1) / 2.0) * spread;
            // Fired before the projectiles move (no loop over them is running), so it
            // joins at once and flies in this same update, as it always did.
            zone.effects.addProjectileNow(zone.player.getFeetX(), zone.player.getFeetY(), angle + offset, stats);
        }
    }
}
