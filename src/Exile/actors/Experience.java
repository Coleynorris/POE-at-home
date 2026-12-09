package Exile.actors;

import Exile.GameFiles;

// PoE 1's experience rules, with the game's own table (resources/tree/experience.txt: total
// experience needed to reach each level, 1 to 100). What a monster is worth comes from
// MonsterStats (Experience of its level x its kind's multiplier x its rarity bonus); a kill
// gives that, reduced when the monster's level is far from the player's:
//   safe range = 3 + player level / 16
//   past it:   x ((player level + 5) / (player level + 5 + extra levels ^ 2.5)) ^ 1.5
public final class Experience {
    public static final int MAXIMUM_LEVEL = 100;
    private static long[] levels;

    private Experience() {
    }

    // Total experience needed to reach a level (level 1 = 0).
    public static long forLevel(int level) {
        load();
        return levels[Math.max(1, Math.min(MAXIMUM_LEVEL, level))];
    }

    // Experience for killing a monster worth this much (Monster.getExperience) of this level.
    public static double forKill(double monsterExperience, int monsterLevel, int playerLevel) {
        double safe = 3 + Math.floor(playerLevel / 16.0);
        double extra = Math.max(0, Math.abs(playerLevel - monsterLevel) - safe);
        double penalty = Math.pow((playerLevel + 5) / (playerLevel + 5 + Math.pow(extra, 2.5)), 1.5);
        return monsterExperience * penalty;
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
        levels = readLevels;
    }
}
