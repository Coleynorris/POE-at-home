package Exile.combat;

// The damage of one hit, by type, so each type can meet its own defence
// (physical damage reduction, fire / cold / lightning / chaos resistance).
public record Damage(double physical, double fire, double cold, double lightning, double chaos) {

    // A hit with no chaos part (every hit but Viper Strike's and Chance to Poison's).
    public Damage(double physical, double fire, double cold, double lightning) {
        this(physical, fire, cold, lightning, 0);
    }

    public static Damage physical(double amount) {
        return new Damage(amount, 0, 0, 0);
    }

    public double total() {
        return physical + fire + cold + lightning + chaos;
    }

    // The same hit with every type multiplied by `factor` (a "more" damage multiplier).
    public Damage times(double factor) {
        return new Damage(physical * factor, fire * factor, cold * factor, lightning * factor, chaos * factor);
    }
}
