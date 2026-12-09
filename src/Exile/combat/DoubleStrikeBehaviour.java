package Exile.combat;

import Exile.actors.Monster;

// Double Strike: the game's slash at the struck monster's feet (DoubleStrikeArt, spec 105): the first
// strike's file, or the second's (its place in this use's strikes).
final class DoubleStrikeBehaviour extends StrikeBehaviour {

    @Override
    void showHit(PlayerCombat combat, Monster target, double blow, boolean bledBefore) {
        combat.zone.effects.getStrikeHits().addDoubleStrikeHit(target.getFeetX(), target.getFeetY(), blow,
                combat.log.lastUseStrikeUpdates.size() - 1, bledBefore);
    }
}
