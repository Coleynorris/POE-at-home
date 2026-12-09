package Exile.combat;

// One change to one stat, as written on a skill tree node or an item:
//   FLAT       "+20 to maximum Life"           adds 20
//   INCREASED  "10% increased maximum Life"    all increased/reduced of a stat add up first
//   MORE       "20% more Attack Speed"         each one multiplies on its own
// A reduced/less modifier is the same with a negative value.
// source says where it comes from ("class", "level", "tree:12345", "item:helmet"...),
// so everything from one source can be removed at once.
public record Modifier(Stat stat, Type type, double value, String source) {

    public enum Type { FLAT, INCREASED, MORE }

    public static Modifier flat(Stat stat, double value, String source) {
        return new Modifier(stat, Type.FLAT, value, source);
    }

    public static Modifier increased(Stat stat, double percent, String source) {
        return new Modifier(stat, Type.INCREASED, percent, source);
    }

    public static Modifier more(Stat stat, double percent, String source) {
        return new Modifier(stat, Type.MORE, percent, source);
    }
}
