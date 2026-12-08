package Exile;

import java.util.Random;

// Where the game's random generators come from. In normal play each one is seeded by the
// clock, as "new Random()" is. Started with -Dexile.seed=<number>, every generator gets a
// fixed seed made from that number and its own name, so two runs of the same scripted
// scenario roll the same dice and can be compared line for line (tools/agent-loop/smoke.ps1).
public final class GameRandom {
    private static final Long SEED = Long.getLong("exile.seed");

    private GameRandom() {
    }

    // A generator for one use of the game, named after it ("drops", "damage"...).
    public static Random create(String name) {
        return SEED == null ? new Random() : new Random(seedFor(name));
    }

    // A seed for one use of the game: the clock's in normal play.
    public static long seedFor(String name) {
        return SEED == null ? System.nanoTime() : SEED * 1_000_003L + name.hashCode();
    }
}
