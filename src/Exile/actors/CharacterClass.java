package Exile.actors;

import Exile.GameFiles;
import java.util.HashMap;
import java.util.Map;

// The seven PoE classes. Their starting life, mana, attributes and bare-hands attack come
// from the game's Characters table (resources/character_classes.txt).
// A class can be played once its sprite sheets are in resources/poe/<class>/ (hasSprites).
public enum CharacterClass {
    // The third name is the class's model folder in the game (art/models/characters/<folder>/<folder>.sm,
    // with master<attributes>.sm beside it): it is not the class name for most classes, so the sheets
    // are named by the class (poe/ranger/ranger_*) and the folder is only kept to say where they came from.
    MARAUDER("Marauder", "Metadata/Characters/Str/Str", "warrior"),
    RANGER("Ranger", "Metadata/Characters/Dex/Dex", "hunter"),
    WITCH("Witch", "Metadata/Characters/Int/Int", "witch"),
    DUELIST("Duelist", "Metadata/Characters/StrDex/StrDex", "swordsman"),
    TEMPLAR("Templar", "Metadata/Characters/StrInt/StrInt", "templar"),
    SHADOW("Shadow", "Metadata/Characters/DexInt/DexInt", "trickster"),
    SCION("Scion", "Metadata/Characters/StrDexInt/StrDexInt", "adventurer");

    // One row of the Characters table.
    public record Row(int life, int mana, int strength, int dexterity, int intelligence,
                      int minDamage, int maxDamage, int attackTimeMillis, int reach) {
    }

    private static final String FILE = "character_classes.txt";
    // The animations of each Creature.State, in State order: resources/poe/<class>/<class>_<animation>
    // (rendered from the class's model in art/models/characters/, as the Marauder's).
    private static final String[] ANIMATIONS = {"idle_unarmed", "run_unarmed", "attack1_unarmed",
            "flinch_unarmed", "death"};

    private final String displayName;
    // T:characters Id (r0-6): the class a text of T:npctextaudio is for (its Characters).
    private final String charactersId;
    private final String modelFolder;

    CharacterClass(String displayName, String charactersId, String modelFolder) {
        this.displayName = displayName;
        this.charactersId = charactersId;
        this.modelFolder = modelFolder;
    }

    // The game's model folder the sheets are rendered from (art/models/characters/<folder>).
    public String getModelFolder() {
        return modelFolder;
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

    // Sprite sheets of each Creature.State, in State order, e.g. poe/witch/witch_idle_unarmed.
    // Built once per class; a copy is handed out so no caller can change the kept names.
    public String[] getSheets() {
        return SHEETS.computeIfAbsent(this, CharacterClass::sheetNames).clone();
    }

    private static String[] sheetNames(CharacterClass characterClass) {
        String folder = characterClass.displayName.toLowerCase(java.util.Locale.ROOT);
        String[] sheets = new String[ANIMATIONS.length];
        for (int i = 0; i < ANIMATIONS.length; i++) {
            sheets[i] = "poe/" + folder + "/" + folder + "_" + ANIMATIONS[i];
        }
        return sheets;
    }

    // The bow shot's sheet (poe/<class>/<class>_attack_bow, rendered from the model's attack1_bow animation), or
    // null when the class has none in the resources (only the Ranger's is rendered). Looked up once per class.
    public String getBowShotSheet() {
        return BOW_SHEETS.computeIfAbsent(this, each -> {
            String folder = each.displayName.toLowerCase(java.util.Locale.ROOT);
            String sheet = "poe/" + folder + "/" + folder + "_" + BOW_SHOT_ANIMATION;
            return GameFiles.exists(sheet + ".png") && GameFiles.exists(sheet + ".properties") ? sheet : "";
        }).transform(sheet -> sheet.isEmpty() ? null : sheet);
    }

    // The bow shot's sheet name after the class (the game's animation is attack1_bow; spec 100 names it so).
    private static final String BOW_SHOT_ANIMATION = "attack_bow";
    private static final Map<CharacterClass, String> BOW_SHEETS = new java.util.concurrent.ConcurrentHashMap<>();

    // The weapon throw's sheet (poe/<class>/<class>_attack_throw, rendered from a throwing animation of the model:
    // the Scion's throwfast_sword), or null when the class has none in the resources (only the Scion's is rendered).
    // Spectral Throw plays it. Looked up once per class.
    public String getThrowSheet() {
        return THROW_SHEETS.computeIfAbsent(this, each -> {
            String folder = each.displayName.toLowerCase(java.util.Locale.ROOT);
            String sheet = "poe/" + folder + "/" + folder + "_" + THROW_ANIMATION;
            return GameFiles.exists(sheet + ".png") && GameFiles.exists(sheet + ".properties") ? sheet : "";
        }).transform(sheet -> sheet.isEmpty() ? null : sheet);
    }

    private static final String THROW_ANIMATION = "attack_throw";
    private static final Map<CharacterClass, String> THROW_SHEETS = new java.util.concurrent.ConcurrentHashMap<>();

    // The idle sheet (title and creation screens, the NPC placeholder).
    public String getIdleSheet() {
        return SHEETS.computeIfAbsent(this, CharacterClass::sheetNames)[0];
    }

    // True when every sheet of the class is in the resources (picture and settings). Looked up
    // once per class (the creation screen asks on every frame).
    public boolean hasSprites() {
        return SPRITES_FOUND.computeIfAbsent(this, each -> each.missingSheets().isEmpty());
    }

    // The sheet files (.png and .properties) of the class that are not in the resources.
    public java.util.List<String> missingSheets() {
        java.util.List<String> missing = new java.util.ArrayList<>();
        for (String sheet : getSheets()) {
            for (String file : new String[]{sheet + ".png", sheet + ".properties"}) {
                if (!GameFiles.exists(file)) {
                    missing.add(file);
                }
            }
        }
        return missing;
    }

    private static final Map<CharacterClass, Boolean> SPRITES_FOUND = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<CharacterClass, String[]> SHEETS = new java.util.concurrent.ConcurrentHashMap<>();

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
