package Exile.actors;

import Exile.GameFiles;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// What the character creation screen shows for each class: its trait line, its start values and
// the judge's farewell, from resources/character_select.txt (T:characters rows 0-6).
public final class ClassTexts {
    private static final String FILE = "character_select.txt";
    // The table separates its paragraphs with a line holding one space.
    public static final String PARAGRAPH_BREAK = "\n \n";

    public record Text(CharacterClass characterClass, int tableRow, String traits, int life, int mana, int strength,
                       int dexterity, int intelligence, String description) {
        // The description's paragraphs, in order (the table's own lines, the blank ones left out).
        public List<String> paragraphs() {
            List<String> paragraphs = new ArrayList<>();
            for (String line : description.split("\n")) {
                if (!line.isBlank()) {
                    paragraphs.add(line);
                }
            }
            return paragraphs;
        }

        public String attributes() {
            return "Strength " + strength + ", Dexterity " + dexterity + ", Intelligence " + intelligence;
        }
    }

    private static Map<CharacterClass, Text> texts;

    private ClassTexts() {
    }

    public static Text of(CharacterClass characterClass) {
        Text text = load().get(characterClass);
        if (text == null) {
            throw new IllegalStateException("No class " + characterClass.getDisplayName() + " in " + FILE);
        }
        return text;
    }

    // Test hook: true when the file's start values are CharacterClass's own (character_classes.txt).
    public static boolean matchesCharacterClass(CharacterClass characterClass) {
        Text text = of(characterClass);
        return text.life() == characterClass.getBaseLife() && text.mana() == characterClass.getBaseMana()
                && text.strength() == characterClass.getStrength() && text.dexterity() == characterClass.getDexterity()
                && text.intelligence() == characterClass.getIntelligence();
    }

    private static synchronized Map<CharacterClass, Text> load() {
        if (texts != null) {
            return texts;
        }
        Map<CharacterClass, Text> read = new EnumMap<>(CharacterClass.class);
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\t");
            if (!parts[0].equals("class") || parts.length != 10) {
                throw new IllegalArgumentException("Unknown line in " + FILE + ": " + line);
            }
            CharacterClass characterClass = byName(parts[1]);
            read.put(characterClass, new Text(characterClass, Integer.parseInt(parts[2]), parts[3],
                    Integer.parseInt(parts[4]), Integer.parseInt(parts[5]), Integer.parseInt(parts[6]),
                    Integer.parseInt(parts[7]), Integer.parseInt(parts[8]), parts[9].replace("\\n", "\n")));
        }
        texts = read;
        return texts;
    }

    // The class of that display name ("Marauder").
    public static CharacterClass byName(String name) {
        for (CharacterClass characterClass : CharacterClass.values()) {
            if (characterClass.getDisplayName().equals(name)) {
                return characterClass;
            }
        }
        throw new IllegalArgumentException("No class named " + name);
    }
}
