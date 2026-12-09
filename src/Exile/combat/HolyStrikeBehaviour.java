package Exile.combat;

import Exile.actors.Monster;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;

// Holy Strike: the game's strike (HolyStrikeArt, spec 106): its trails swept along the swing that
// just ended, from her feet to the struck monster's, over the attack's updates so far. Only with a
// weapon the gem allows.
final class HolyStrikeBehaviour extends StrikeBehaviour {

    @Override
    void showHit(PlayerCombat combat, Monster target, double blow, boolean bledBefore) {
        Player player = combat.zone.player;
        if (!GemType.HOLY_STRIKE.allowsWeaponClass(player.getWeaponClass())) {
            return;
        }
        combat.zone.effects.getHolyStrike().addHolyStrikeHit(player.getFeetX(), player.getFeetY(), target.getFeetX(), target.getFeetY(),
                blow, player.getStateUpdates() * ParticlePlayer.SECONDS_PER_UPDATE);
    }
}
