package Engine;

// A timer counted in updates (60 per second, like every game timer), not in milliseconds:
// start it, tick it once per update, and it is ready when it reaches 0.
// It can also hold stored uses as PoE 1 skills do: each use starts the recharge (if it
// isn't already running), and each time the recharge finishes one use comes back.
public class Cooldown {
    private static final int UPDATES_PER_SECOND = 60;

    private final int maxUses;
    private int uses;
    private int remaining;
    // Length of the last start, for fraction() and to recharge the next stored use.
    private int length;

    // One use: a plain timer.
    public Cooldown() {
        this(1);
    }

    public Cooldown(int maxUses) {
        this.maxUses = Math.max(1, maxUses);
        uses = this.maxUses;
    }

    // Seconds to updates, rounded (1.65 s = 99 updates).
    public static int seconds(double seconds) {
        return (int) Math.round(seconds * UPDATES_PER_SECOND);
    }

    public void start(int updates) {
        remaining = Math.max(0, updates);
        length = remaining;
    }

    // One update. When the timer finishes, a spent use comes back, and the recharge of
    // the next one starts if more are missing.
    public void tick() {
        if (remaining == 0) {
            return;
        }
        remaining--;
        if (remaining == 0 && uses < maxUses) {
            uses++;
            if (uses < maxUses) {
                remaining = length;
            }
        }
    }

    // Spends one use and starts the recharge; false (nothing spent) when no use is left.
    public boolean tryUse(int updates) {
        if (uses == 0) {
            return false;
        }
        if (updates <= 0) {
            // No recharge at all: the use comes back at once.
            return true;
        }
        uses--;
        if (remaining == 0) {
            start(updates);
        }
        return true;
    }

    public boolean isReady() {
        return remaining == 0;
    }

    public int remaining() {
        return remaining;
    }

    public int uses() {
        return uses;
    }

    // Stops the timer and gives back every use.
    public void reset() {
        remaining = 0;
        uses = maxUses;
    }

    // Share of the last started length still to wait (1 just started, 0 when ready).
    public double fraction() {
        return length == 0 ? 0 : (double) remaining / length;
    }
}
