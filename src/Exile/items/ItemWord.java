package Exile.items;

import Exile.GameFiles;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// One word of a rare item's name, as resources/item_words.txt has it (written by
// tools/export_item_mods.py from the game's Words table): the word list it is in (ITEM_PREFIX for
// the first word, ITEM_SUFFIX for the second), its text, and its spawn weights against the base's
// tags (read the same way as a modifier's: the first tag the base has gives the weight).
public record ItemWord(String list, String text, List<String> spawnTags, List<Integer> spawnWeights, String row) {
    public static final String FILE = "item_words.txt";
    public static final String FIRST = "ITEM_PREFIX";
    public static final String SECOND = "ITEM_SUFFIX";

    private static final List<ItemWord> ALL = new ArrayList<>();
    private static double loadMillis = -1;

    static {
        long start = System.nanoTime();
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\t");
            if (f.length != 6 || !f[0].equals("word")) {
                throw new IllegalStateException("Bad line in " + FILE + ": " + line);
            }
            List<Integer> weights = new ArrayList<>();
            for (String weight : list(f[4])) {
                weights.add(Integer.parseInt(weight));
            }
            ALL.add(new ItemWord(f[1], f[2], list(f[3]), List.copyOf(weights), f[5]));
        }
        loadMillis = (System.nanoTime() - start) / 1e6;
    }

    public static List<ItemWord> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static double loadMillis() {
        return loadMillis;
    }

    // The weight on an item with these tags: the first listed tag it has; 0 when none matches.
    public int weightOn(List<String> tags) {
        for (int i = 0; i < spawnTags.size(); i++) {
            if (tags.contains(spawnTags.get(i))) {
                return spawnWeights.get(i);
            }
        }
        return 0;
    }

    private static List<String> list(String field) {
        return field.equals("-") ? List.of() : List.of(field.split(","));
    }
}
