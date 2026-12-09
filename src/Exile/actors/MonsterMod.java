package Exile.actors;

import java.util.Map;
import java.util.Set;

// One monster modifier as in PoE 1's Mods table ("Fecund", "of Flames"): a prefix or a
// suffix, how often it rolls (weight), the monster tags it never rolls on, and its stats
// (game stat id -> value). Read from resources/monster_mods.txt by MonsterModifiers.
public record MonsterMod(String id, boolean prefix, int weight, Set<String> neverOn, String name,
                         Map<String, Double> stats) {

    // The value of one of its stats, or 0 if it doesn't have it.
    public double get(String stat) {
        return stats.getOrDefault(stat, 0.0);
    }
}
