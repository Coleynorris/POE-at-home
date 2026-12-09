package Exile;

// Bleeding: physical damage over time that ignores armour and resistances, tripled while the
// monster moves.
final class Bleed extends StrongestAilment {

    @Override
    double damagePerSecondOn(Monster monster) {
        return perSecond() * (monster.isMovingNow() ? Monster.BLEED_MOVING_MULTIPLIER : 1);
    }
}
