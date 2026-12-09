package Exile.items;

import Exile.actors.CharacterClass;
import Exile.GameFiles;
import Exile.combat.GemType;
import java.util.HashMap;
import java.util.Map;

// Each class's start weapon, skill gem and support gem (T:characters StartWeapons, StartSkillGem,
// StartSupportGem), read once from resources/class_start_items.txt with the items those table rows
// are in this game. A class whose item is not built yet gets null for it (no such class can be
// picked: their sheets are not rendered yet).
public final class ClassStartItems {
    private static final String FILE = "class_start_items.txt";

    // One class line: the three table rows.
    public record Rows(int weaponRow, int skillGemRow, int supportGemRow) {
    }

    private static final Map<String, Rows> CLASSES = new HashMap<>();
    private static final Map<Integer, ItemBase> WEAPONS = new HashMap<>();
    private static final Map<Integer, GemType> GEMS = new HashMap<>();

    static {
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\t");
            try {
                switch (parts[0]) {
                    case "class" -> {
                        check(parts.length == 5, line);
                        CLASSES.put(parts[1], new Rows(Integer.parseInt(parts[2]), Integer.parseInt(parts[3]),
                                Integer.parseInt(parts[4])));
                    }
                    case "weapon" -> {
                        check(parts.length == 3, line);
                        WEAPONS.put(Integer.parseInt(parts[1]), ItemBase.valueOf(parts[2]));
                    }
                    case "gem" -> {
                        check(parts.length == 3, line);
                        GEMS.put(Integer.parseInt(parts[1]), GemType.valueOf(parts[2]));
                    }
                    default -> check(false, line);
                }
            } catch (IllegalArgumentException wrong) {
                // A number that isn't one, or an item or gem name the game doesn't have: say which line.
                throw new IllegalArgumentException(FILE + ": can't read the line \"" + line + "\": "
                        + wrong.getMessage(), wrong);
            }
        }
    }

    private ClassStartItems() {
    }

    private static void check(boolean good, String line) {
        if (!good) {
            throw new IllegalArgumentException("Unknown line in " + FILE + ": " + line);
        }
    }

    public static Rows rowsOf(CharacterClass characterClass) {
        Rows rows = CLASSES.get(characterClass.getDisplayName());
        if (rows == null) {
            throw new IllegalStateException("No class " + characterClass.getDisplayName() + " in " + FILE);
        }
        return rows;
    }

    // The weapon lying on the beach for that class (null if its base is not built).
    public static ItemBase weapon(CharacterClass characterClass) {
        return WEAPONS.get(rowsOf(characterClass).weaponRow());
    }

    // The gem the Hungry Corpse drops for that class (null if not built).
    public static GemType skillGem(CharacterClass characterClass) {
        return GEMS.get(rowsOf(characterClass).skillGemRow());
    }

    // The gem in the Large Chest for that class (null if not built).
    public static GemType supportGem(CharacterClass characterClass) {
        return GEMS.get(rowsOf(characterClass).supportGemRow());
    }
}
