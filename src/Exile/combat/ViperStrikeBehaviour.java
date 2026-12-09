package Exile.combat;

import Exile.actors.Monster;

// Viper Strike: the game's poison strike at the struck monster's feet, and its orb while the poison
// this hit put on it ticks (ViperStrikeArt, spec 105).
final class ViperStrikeBehaviour extends StrikeBehaviour {

    @Override
    void showHit(PlayerCombat combat, Monster target, double blow, boolean bledBefore) {
        combat.zone.effects.getStrikeHits().addViperHit(target.getFeetX(), target.getFeetY(), blow);
        if (combat.log.lastHitPoisoned) {
            combat.zone.effects.getStrikeHits().addViperOrb(target, blow);
        }
    }
}
