package Exile.combat;

import java.util.Random;

// Something a hit can land on: the player, a monster or the player's totem. They go through the
// same rules (Defences): an attack first rolls to hit against its evasion, armour lowers the
// physical part, and what is left may stun it by its share of the maximum life. A monster
// attacks the player, or a totem that taunted it (Monster.think).
public interface Damageable {
    double getFeetX();

    double getFeetY();

    boolean isDead();

    // False for what an attack always hits, never rolling against its evasion (a totem:
    // totems_cannot_evade).
    default boolean canEvade() {
        return true;
    }

    double getLife();

    // Maximum life, as a number for the share of it a hit takes.
    double getFullLife();

    double getEvasion();

    double getArmour();

    // Takes a hit that has already landed: its defences lower it, then the rest is lost
    // (a big enough hit may stun, rolled with this random source).
    void takeHit(Damage damage, Random random);
}
