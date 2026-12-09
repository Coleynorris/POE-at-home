package Exile.combat;

import Exile.actors.Monster;

// Poison, the ailment that stacks: each one inflicted runs on its own timer and the damage per
// second is the sum of the running ones, with no limit on their number. A stack's share was taken
// from the hit as dealt, so no resistance lowers it again.
public final class Poison extends Ailment {

    // The stacks: their damage per second and updates left, the first `stacks` of the arrays in use,
    // the oldest first.
    private double[] stackPerSecond = new double[8];
    private int[] stackUpdatesLeft = new int[8];
    private int stacks;

    // Adds one stack; the stacks already running go on unchanged. False when there is nothing to add.
    public boolean inflict(double perSecond, int updates) {
        if (perSecond <= 0) {
            return false;
        }
        if (stacks == stackPerSecond.length) {
            stackPerSecond = java.util.Arrays.copyOf(stackPerSecond, stacks * 2);
            stackUpdatesLeft = java.util.Arrays.copyOf(stackUpdatesLeft, stacks * 2);
        }
        stackPerSecond[stacks] = perSecond;
        stackUpdatesLeft[stacks] = updates;
        stacks++;
        noteTaken();
        return true;
    }

    @Override
    public boolean isRunning() {
        return stacks > 0;
    }

    @Override
    double perSecond() {
        double sum = 0;
        for (int i = 0; i < stacks; i++) {
            sum += stackPerSecond[i];
        }
        return sum;
    }

    @Override
    public double damagePerSecondOn(Monster monster) {
        return perSecond();
    }

    public int getStacks() {
        return stacks;
    }

    public double getStackPerSecond(int stack) {
        return stackPerSecond[stack];
    }

    public int getStackUpdatesLeft(int stack) {
        return stackUpdatesLeft[stack];
    }

    // Each stack's time runs down and the ended ones are dropped.
    @Override
    void runDown() {
        int kept = 0;
        for (int i = 0; i < stacks; i++) {
            if (--stackUpdatesLeft[i] > 0) {
                stackPerSecond[kept] = stackPerSecond[i];
                stackUpdatesLeft[kept] = stackUpdatesLeft[i];
                kept++;
            }
        }
        stacks = kept;
    }

    @Override
    public void end() {
        stacks = 0;
    }
}
