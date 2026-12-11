package Exile.combat;

import Exile.actors.Monster;
import Exile.world.ZoneScene;

// Molten Strike: the hit on the monster it struck (the game's heavy_molten_strike_hit effect at its
// feet, facing along the swing), then its balls thrown from that monster. Multiple Projectiles'
// extra projectiles are extra balls, as in the game.
final class MoltenStrikeBehaviour extends StrikeBehaviour {

    @Override
    void afterSupports(PlayerCombat combat, Monster target, SkillStats stats, double blow) {
        ZoneScene zone = combat.zone;
        zone.effects.getMolten().addMoltenHit(target.getFeetX(), target.getFeetY(), blow);
        combat.log.lastMagmaBalls = zone.effects.getMolten().throwBalls(target.getFeetX(), target.getFeetY(),
                stats.strikeBalls + stats.projectiles - 1, stats,
                1 - GemType.MOLTEN_STRIKE_BALL_LESS_DAMAGE / 100.0, zone.map);
    }
}
