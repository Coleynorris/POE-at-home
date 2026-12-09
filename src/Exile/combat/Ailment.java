package Exile.combat;

import Exile.actors.Monster;

// A damage-over-time ailment on a monster (bleeding, ignite, poison). The ailment keeps its own
// strength and time, and gathers its damage for the floating number; the monster that carries it
// loses the life (Monster.sufferFrom) and knows what changes the damage (moving, fire resistance).
// A new ailment is a new subclass and one field in Monster.
public abstract class Ailment {

    // The floating number of the damage: summed, shown at most once a second.
    static final int NUMBER_UPDATES = 60;

    private double toShow;
    private int showIn;
    // How many times it took so far: the ailment's look sees one replaced or added by this.
    private int taken;

    // Whether any of it is still running (a dead monster's ailment is not: the monster checks that).
    abstract boolean isRunning();

    // Its damage per second as inflicted, before what the monster changes.
    abstract double perSecond();

    // Its damage per second on this monster now.
    public abstract double damagePerSecondOn(Monster monster);

    // One update of its time.
    abstract void runDown();

    // Ends it at once.
    public abstract void end();

    public final int getTaken() {
        return taken;
    }

    final void noteTaken() {
        taken++;
    }

    // One update in which it dealt `amount`: gathered for the number, and its time runs down.
    public final void tick(double amount) {
        toShow += amount;
        runDown();
    }

    // The damage gathered for the floating number, once a second (or when the ailment ends); 0 while
    // it is still gathering. `running`: whether the monster still suffers from it.
    public final double takeNumber(boolean running) {
        if (toShow <= 0) {
            return 0;
        }
        if (++showIn < NUMBER_UPDATES && running) {
            return 0;
        }
        double shown = toShow;
        toShow = 0;
        showIn = 0;
        return shown;
    }
}
