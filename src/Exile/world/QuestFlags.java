package Exile.world;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// The quest flags of a character (ids of T:questflags, such as "a1q1-SeenHillock"): what the
// player has seen, killed or been given. The journal (QuestLog) shows for each quest the
// text of the first state whose flags fit. Kept with the area instances of the game session
// (InstanceCache), so it lasts from zone to zone, and kept in the save file (CharacterSave).
public class QuestFlags {
    // Tutorial flags taken as set in this build: the tutorials are not in the plan, so the
    // table's tutorial states (T:queststates r2, the passive point one) never show.
    public static final List<String> TREATED_AS_SET = List.of("CompletedPassivePointTutorial", "CompletedAllTutorials");

    private final Set<String> flags = new LinkedHashSet<>();
    // Grows on every change, so other code (the journal, later the tracker) sees one happened.
    private int changes;

    // Sets a flag; a flag set once stays set (only clear, for tests, takes it away).
    public void set(String flag) {
        if (flags.add(flag)) {
            changes++;
        }
    }

    public boolean has(String flag) {
        return flags.contains(flag) || TREATED_AS_SET.contains(flag);
    }

    // Test hook: takes a flag away.
    public void clear(String flag) {
        if (flags.remove(flag)) {
            changes++;
        }
    }

    // Test hook: takes every flag away.
    public void clearAll() {
        if (!flags.isEmpty()) {
            flags.clear();
            changes++;
        }
    }

    public int getChanges() {
        return changes;
    }

    // The flags set (without the ones treated as set).
    public Set<String> getFlags() {
        return Collections.unmodifiableSet(flags);
    }

    // The player entered an area (WorldAreas id): sets its "Visited-" flag.
    public void visited(String worldAreaId) {
        set(visitedFlag(worldAreaId));
    }

    // The "Visited-" flag of an area. The flags use a short id (T:questflags r123-147:
    // Visited-1_town, Visited-1_2a, Visited-1_4_0, Visited-1_7, Visited-2_1): the WorldAreas
    // id without its leading "1_", and an area split in parts (1_1_7_1 and 1_1_7_2, the
    // prisons) shares the flag of its first part's number (Visited-1_7). The part "0" is kept
    // (1_1_4_0, the Flooded Depths, has Visited-1_4_0). Inferred from the table: the game
    // does not list the mapping itself.
    public static String visitedFlag(String worldAreaId) {
        String id = worldAreaId.startsWith("1_") ? worldAreaId.substring(2) : worldAreaId;
        String[] parts = id.split("_");
        if (parts.length == 3 && !parts[2].equals("0") && !parts[2].equals("town")) {
            id = parts[0] + "_" + parts[1];
        }
        return "Visited-" + id;
    }
}
