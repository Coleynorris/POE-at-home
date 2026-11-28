package Exile;

// The damage of one hit, by type, so each type can meet its own defence
// (physical damage reduction, fire / cold / lightning resistance).
public record Damage(double physical, double fire, double cold, double lightning) {

    public static Damage physical(double amount) {
        return new Damage(amount, 0, 0, 0);
    }

    public double total() {
        return physical + fire + cold + lightning;
    }

    // The same hit with every type multiplied by `factor` (a "more" damage multiplier).
    public Damage times(double factor) {
        return new Damage(physical * factor, fire * factor, cold * factor, lightning * factor);
    }
}
