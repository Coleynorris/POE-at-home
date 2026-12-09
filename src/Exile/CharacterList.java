package Exile;

import Exile.actors.CharacterClass;
import Exile.actors.ClassTexts;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// The characters the title screen lists: one small JSON file per character (OD8) in
// <user home>/.exile/characters, or in the folder the system property exile.characters.dir
// names (capture runs never write in the real home folder). The list reads the first three keys
// of each file, the character's name, class and level; the rest of the file is the saved
// character (CharacterSave), written over the same file.
public class CharacterList {
    public static final String FOLDER_PROPERTY = "exile.characters.dir";
    // The game's rule (reference F6): 3 to 23 characters.
    public static final int SHORTEST_NAME = 3;
    public static final int LONGEST_NAME = 23;
    private static final Pattern STRING_FIELD = Pattern.compile("\"(\\w+)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern NUMBER_FIELD = Pattern.compile("\"(\\w+)\"\\s*:\\s*(-?\\d+)");

    public record Entry(String name, CharacterClass characterClass, int level) {
        // "Level 12 Marauder", as the list's rows show it.
        public String describe() {
            return "Level " + level + " " + characterClass.getDisplayName();
        }
    }

    private final Path folder;
    private final List<Entry> entries = new ArrayList<>();

    public CharacterList() {
        this(defaultFolder());
    }

    public CharacterList(Path folder) {
        this.folder = folder;
        read();
    }

    public static Path defaultFolder() {
        String chosen = System.getProperty(FOLDER_PROPERTY);
        if (chosen != null && !chosen.isBlank()) {
            return Path.of(chosen);
        }
        return homeFolder();
    }

    // Where the characters go outside capture runs.
    public static Path homeFolder() {
        return Path.of(System.getProperty("user.home"), ".exile", "characters");
    }

    public Path getFolder() {
        return folder;
    }

    // Sorted by name (letter case ignored).
    public List<Entry> getEntries() {
        return List.copyOf(entries);
    }

    public int size() {
        return entries.size();
    }

    public Entry find(String name) {
        for (Entry entry : entries) {
            if (entry.name().equalsIgnoreCase(name)) {
                return entry;
            }
        }
        return null;
    }

    public boolean isUsed(String name) {
        return find(name) != null;
    }

    // Adds a character (or replaces the one of the same name) and writes its file.
    public void add(Entry entry) {
        Entry old = find(entry.name());
        if (old != null) {
            entries.remove(old);
        }
        entries.add(entry);
        sort();
        write(entry);
    }

    // The character's level as it is now (back from a game, whatever it is): the list row shows
    // it. Only the list changes: the file is the save, written by CharacterSave.
    public void setLevel(String name, int level) {
        Entry entry = find(name);
        if (entry != null) {
            update(new Entry(entry.name(), entry.characterClass(), level));
        }
    }

    // A character just saved (CharacterSave wrote its file): its row, added or replaced, without
    // writing anything.
    public void update(Entry entry) {
        Entry old = find(entry.name());
        if (old != null) {
            entries.remove(old);
        }
        entries.add(entry);
        sort();
    }

    public void remove(String name) {
        Entry entry = find(name);
        if (entry == null) {
            return;
        }
        entries.remove(entry);
        try {
            Files.deleteIfExists(fileOf(entry.name()));
        } catch (IOException e) {
            System.err.println("Unable to delete the character " + name + ": " + e.getMessage());
        }
    }

    // The file of a character (its name in lower case: two names differing only in case are the same).
    public Path fileOf(String name) {
        return folder.resolve(name.toLowerCase(Locale.ROOT) + ".json");
    }

    // The keys of a JSON file of the list, in order (test hook).
    public static List<String> keysOf(String json) {
        List<String> keys = new ArrayList<>();
        Matcher matcher = Pattern.compile("\"(\\w+)\"\\s*:").matcher(json);
        while (matcher.find()) {
            keys.add(matcher.group(1));
        }
        return keys;
    }

    private void read() {
        entries.clear();
        if (!Files.isDirectory(folder)) {
            return;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.json")) {
            for (Path file : files) {
                Entry entry = parse(Files.readString(file, StandardCharsets.UTF_8));
                if (entry == null) {
                    System.err.println("Character file not understood, left out: " + file);
                } else {
                    entries.add(entry);
                }
            }
        } catch (IOException e) {
            System.err.println("Unable to read the characters in " + folder + ": " + e.getMessage());
        }
        sort();
    }

    private void sort() {
        entries.sort(Comparator.comparing((Entry entry) -> entry.name().toLowerCase(Locale.ROOT)));
    }

    // name, class and level of a file (the first of each: the saved items further down have names
    // of their own); null if one is missing.
    private static Entry parse(String json) {
        String name = null;
        String className = null;
        Integer level = null;
        Matcher strings = STRING_FIELD.matcher(json);
        while (strings.find()) {
            String value = strings.group(2).replace("\\\"", "\"").replace("\\\\", "\\");
            if (strings.group(1).equals("name") && name == null) {
                name = value;
            } else if (strings.group(1).equals("class") && className == null) {
                className = value;
            }
        }
        Matcher numbers = NUMBER_FIELD.matcher(json);
        while (numbers.find() && level == null) {
            if (numbers.group(1).equals("level")) {
                level = Integer.parseInt(numbers.group(2));
            }
        }
        if (name == null || className == null || level == null) {
            return null;
        }
        try {
            return new Entry(name, ClassTexts.byName(className), level);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void write(Entry entry) {
        String json = "{\n  \"name\": \"" + escape(entry.name()) + "\",\n  \"class\": \""
                + entry.characterClass().getDisplayName() + "\",\n  \"level\": " + entry.level() + "\n}\n";
        try {
            Files.createDirectories(folder);
            Files.writeString(fileOf(entry.name()), json, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Unable to save the character " + entry.name() + ": " + e.getMessage());
        }
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
