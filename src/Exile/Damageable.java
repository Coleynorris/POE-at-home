package Exile;

import java.util.Random;

// Something a hit can land on: the player or a monster. Both go through the same rules
// (Defences): an attack first rolls to hit against its evasion, armour lowers the physical
// part, and what is left may stun it by its share of the maximum life.
public interface Damageable {
    double getLife();

    // Maximum life, as a number for the share of it a hit takes.
    double getFullLife();

    double getEvasion();

    double getArmour();

    // Takes a hit that has already landed: its defences lower it, then the rest is lost
    // (a big enough hit may stun, rolled with this random source).
    void takeHit(Damage damage, Random random);
}
