package Exile;

// Ignite: fire damage over time, lowered by the monster's fire resistance.
final class Ignite extends StrongestAilment {

    @Override
    double damagePerSecondOn(Monster monster) {
        return perSecond() * (1 - monster.getFireResistance() / 100);
    }
}
