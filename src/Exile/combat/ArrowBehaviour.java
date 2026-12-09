package Exile.combat;

import Exile.actors.Player;
import Exile.world.ZoneScene;

// A bow skill (Burning Arrow): one arrow (more with Multiple Projectiles, fanned as the Fireball's)
// from her feet toward the aim, drawn at the bow's height, and the muzzle flash at the bow. Its hits
// are attack hits (PlayerCombat.hitByArrow: they roll against the monster's evasion, and may ignite).
final class ArrowBehaviour implements SkillBehaviour {

    @Override
    public void release(PlayerCombat combat, Skill skill, SkillStats stats, double angle) {
        ZoneScene zone = combat.zone;
        double spread = Math.toRadians(ProjectileBehaviour.PROJECTILE_SPREAD_DEGREES);
        double lift = zone.player.getBowReleaseLift();
        zone.effects.addMuzzleFlash(zone.player.getFeetX() + Math.cos(angle) * Player.bowReleaseForward(),
                zone.player.getFeetY() + Math.sin(angle) * Player.bowReleaseForward(), lift, angle);
        for (int i = 0; i < stats.projectiles; i++) {
            double offset = (i - (stats.projectiles - 1) / 2.0) * spread;
            zone.effects.addArrowNow(zone.player.getFeetX(), zone.player.getFeetY(), angle + offset, stats, lift);
            combat.log.arrowsLaunched++;
        }
    }
}
