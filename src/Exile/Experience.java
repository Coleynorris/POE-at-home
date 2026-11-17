package Exile;

// PoE 1's experience rules, with the game's own tables (resources/tree):
//   experience.txt          total experience needed to reach each level (1 to 100)
//   monster_experience.txt  base experience of a monster of each level
// A kill gives base(monster level) x the monster type's multiplier (Drowned: 90%), reduced
// when the monster's level is far from the player's:
//   safe range = 3 + player level / 16
//   past it:   x ((player level + 5) / (player level + 5 + extra levels ^ 2.5)) ^ 1.5
public final class Experience {
    public static final int MAXIMUM_LEVEL = 100;
    private static long[] levels;
    private static double[] monster;

    private Experience() {
    }

    // Total experience needed to reach a level (level 1 = 0).
    public static long forLevel(int level) {
        load();
        return levels[Math.max(1, Math.min(MAXIMUM_LEVEL, level))];
    }

    // Experience for killing a monster of this level with this multiplier (percent).
    public static double forKill(int monsterLevel, int playerLevel, double multiplierPercent) {
        load();
        double base = monster[Math.max(1, Math.min(monster.length - 1, monsterLevel))];
        double safe = 3 + Math.floor(playerLevel / 16.0);
        double extra = Math.max(0, Math.abs(playerLevel - monsterLevel) - safe);
        double penalty = Math.pow((playerLevel + 5) / (playerLevel + 5 + Math.pow(extra, 2.5)), 1.5);
        return base * multiplierPercent / 100 * penalty;
    }

    private static synchronized void load() {
        if (levels != null) {
            return;
        }
        long[] readLevels = new long[MAXIMUM_LEVEL + 1];
        for (String line : GameFiles.readLines("tree/experience.txt")) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length == 2 && !line.startsWith("#")) {
                readLevels[Integer.parseInt(parts[0])] = Long.parseLong(parts[1]);
            }
        }
        java.util.List<String> lines = GameFiles.readLines("tree/monster_experience.txt");
        double[] readMonster = new double[lines.size() + 1];
        int highest = 0;
        for (String line : lines) {
            String[] parts = line.trim().split("\\s+");
            if (parts.length == 2 && !line.startsWith("#")) {
                int level = Integer.parseInt(parts[0]);
                readMonster[level] = Double.parseDouble(parts[1]);
                highest = Math.max(highest, level);
            }
        }
        monster = java.util.Arrays.copyOf(readMonster, highest + 1);
        levels = readLevels;
    }
}
