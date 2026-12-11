package Exile.actors;

// Makes a pack's monster from its kind line of monster_stats.txt (the key AreaPacks lists): each kind
// is built as its own class, so a crab gets its sheets, numbers and attack.
public final class PackMonsters {

    private PackMonsters() {
    }

    // level: the area's level.
    public static Monster make(String kind, double feetX, double feetY, long seed, int level) {
        if (kind.equals(Monster.KIND) || kind.equals(Monster.COAST_KIND)) {
            return new Monster(feetX, feetY, seed, level, kind);
        }
        if (kind.equals(SandSpitter.KIND)) {
            return new SandSpitter(feetX, feetY, seed, level);
        }
        if (kind.equals(GravelEater.KIND)) {
            return new GravelEater(feetX, feetY, seed, level);
        }
        for (SavageCrab.Size size : SavageCrab.Size.values()) {
            if (size.kind().equals(kind)) {
                return new SavageCrab(feetX, feetY, seed, level, size);
            }
        }
        for (CoastCrab.Crab crab : CoastCrab.Crab.values()) {
            if (crab.kind().equals(kind)) {
                return new CoastCrab(feetX, feetY, seed, level, crab);
            }
        }
        throw new IllegalArgumentException("No pack monster of kind " + kind);
    }
}
