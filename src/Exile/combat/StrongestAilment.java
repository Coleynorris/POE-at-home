package Exile.combat;

// An ailment that does not stack (bleeding, ignite): only the strongest counts. A weaker one is
// ignored, a stronger one replaces the running one and its time starts again.
abstract class StrongestAilment extends Ailment {

    private double perSecond;
    private int updatesLeft;

    // Starts it at this much damage per second for this many updates, unless one at least as strong
    // is running. True if it took.
    public final boolean inflict(double perSecond, int updates) {
        if (perSecond <= 0 || (isRunning() && perSecond <= this.perSecond)) {
            return false;
        }
        this.perSecond = perSecond;
        updatesLeft = updates;
        noteTaken();
        return true;
    }

    @Override
    public final boolean isRunning() {
        return updatesLeft > 0;
    }

    @Override
    public final double perSecond() {
        return perSecond;
    }

    public final int getUpdatesLeft() {
        return updatesLeft;
    }

    @Override
    final void runDown() {
        updatesLeft--;
    }

    @Override
    public final void end() {
        updatesLeft = 0;
    }
}
