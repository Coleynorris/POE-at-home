package Exile.combat;

import Exile.effects.HeavyStrikeArt;
import Exile.actors.Monster;

// Heavy Strike: the game's hit on the body (HeavyStrikeArt, spec 082), the blow going from the player.
final class HeavyStrikeBehaviour extends StrikeBehaviour {

    @Override
    void showHit(PlayerCombat combat, Monster target, double blow, boolean bledBefore) {
        combat.zone.effects.addStrikeImpact(target.getFeetX(),
                target.getFeetY() - HeavyStrikeArt.BODY_SHARE * target.getHeadHeight(), blow);
    }
}
