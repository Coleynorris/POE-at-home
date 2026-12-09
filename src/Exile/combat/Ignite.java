package Exile.combat;

import Exile.actors.Monster;

// Ignite: fire damage over time, lowered by the monster's fire resistance.
public final class Ignite extends StrongestAilment {

    @Override
    public double damagePerSecondOn(Monster monster) {
        return perSecond() * (1 - monster.getFireResistance() / 100);
    }
}
