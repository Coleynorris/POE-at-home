package Exile;

import java.util.HashMap;
import java.util.Map;

// The seven PoE classes. Their starting life, mana, attributes and bare-hands attack come
// from the game's Characters table (resources/character_classes.txt).
// Only the Marauder has sprites so far; the others borrow them until theirs are rendered.
public enum CharacterClass {
    MARAUDER("Marauder", "Metadata/Characters/Str/Str"),
    RANGER("Ranger", "Metadata/Characters/Dex/Dex"),
    WITCH("Witch", "Metadata/Characters/Int/Int"),
    DUELIST("Duelist", "Metadata/Characters/StrDex/StrDex"),
    TEMPLAR("Templar", "Metadata/Characters/StrInt/StrInt"),
    SHADOW("Shadow", "Metadata/Characters/DexInt/DexInt"),
    SCION("Scion", "Metadata/Characters/StrDexInt/StrDexInt");

    // One row of the Characters table.
    public record Row(int life, int mana, int strength, int dexterity, int intelligence,
                      int minDamage, int maxDamage, int attackTimeMillis, int reach) {
    }

    private static final String FILE = "character_classes.txt";
    private static final String[] MARAUDER_SHEETS = {"poe/marauder/marauder_idle_unarmed",
            "poe/marauder/marauder_run_unarmed", "poe/marauder/marauder_attack1_unarmed",
            "poe/marauder/marauder_flinch_unarmed", "poe/marauder/marauder_death"};

    private final String displayName;
    // T:characters Id (r0-6): the class a text of T:npctextaudio is for (its Characters).
    private final String charactersId;

    CharacterClass(String displayName, String charactersId) {
        this.displayName = displayName;
        this.charactersId = charactersId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCharactersId() {
        return charactersId;
    }

    // This class's row of the table.
    public Row getRow() {
        Row row = Table.ROWS.get(displayName);
        if (row == null) {
            throw new IllegalStateException("No class " + displayName + " in " + FILE);
        }
        return row;
    }

    public int getBaseLife() {
        return getRow().life();
    }

    public int getBaseMana() {
        return getRow().mana();
    }

    public int getStrength() {
        return getRow().strength();
    }

    public int getDexterity() {
        return getRow().dexterity();
    }

    public int getIntelligence() {
        return getRow().intelligence();
    }

    // The bare-hands attack: physical damage and milliseconds per attack.
    public int getUnarmedMinDamage() {
        return getRow().minDamage();
    }

    public int getUnarmedMaxDamage() {
        return getRow().maxDamage();
    }

    public int getUnarmedAttackTimeMillis() {
        return getRow().attackTimeMillis();
    }

    public double getUnarmedAttacksPerSecond() {
        return 1000.0 / getUnarmedAttackTimeMillis();
    }

    public int getReach() {
        return getRow().reach();
    }

    // Sprite sheets of each Creature.State, in State order.
    public String[] getSheets() {
        return MARAUDER_SHEETS;
    }

    // Read once, the first time a class's numbers are asked for (an enum's own static
    // fields are not ready yet while its constants are built).
    private static final class Table {
        private static final Map<String, Row> ROWS = load();

        private static Map<String, Row> load() {
            Map<String, Row> rows = new HashMap<>();
            for (String line : GameFiles.readLines(FILE)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\t");
                if (!parts[0].equals("class") || parts.length != 11) {
                    throw new IllegalArgumentException("Unknown line in " + FILE + ": " + line);
                }
                int[] values = new int[9];
                for (int i = 0; i < values.length; i++) {
                    values[i] = Integer.parseInt(parts[i + 2]);
                }
                rows.put(parts[1], new Row(values[0], values[1], values[2], values[3], values[4],
                        values[5], values[6], values[7], values[8]));
            }
            return rows;
        }
    }
}
