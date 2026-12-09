package Exile.combat;

import Exile.actors.Monster;

// Bleeding: physical damage over time that ignores armour and resistances, tripled while the
// monster moves.
public final class Bleed extends StrongestAilment {

    @Override
    public double damagePerSecondOn(Monster monster) {
        return perSecond() * (monster.isMovingNow() ? Monster.BLEED_MOVING_MULTIPLIER : 1);
    }
}
