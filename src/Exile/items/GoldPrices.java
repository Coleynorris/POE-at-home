package Exile.items;

import Exile.GameFiles;
import java.util.Map;
import java.util.TreeMap;

// What a vendor asks in gold for an item (spec 045): the value of resources/gold_prices.txt
// (the game's GoldPriceFromItemLevel table, column unknown_0) at the base's DropLevel. The
// project's rule: the real price adds the modifiers' value (GoldModPrices), which could not be
// read; stock is all normal, so the base's level is the whole price here.
public final class GoldPrices {
    public static final String FILE = "gold_prices.txt";
    private static final TreeMap<Integer, Integer> BY_LEVEL = new TreeMap<>();
    private static final Map<Integer, String> ROWS = new TreeMap<>();

    static {
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] fields = line.trim().split("\t");
            int level = Integer.parseInt(fields[0]);
            BY_LEVEL.put(level, Integer.parseInt(fields[1]));
            ROWS.put(level, fields[2]);
        }
    }

    private GoldPrices() {
    }

    // The gold for an item level, kept inside the file's levels (1 to 13, Act 1's bases).
    public static int forLevel(int itemLevel) {
        return BY_LEVEL.get(clamp(itemLevel));
    }

    // The table row the price comes from ("r0" for item level 1), for the notes.
    public static String rowFor(int itemLevel) {
        return ROWS.get(clamp(itemLevel));
    }

    // What a vendor asks for an item: its base's DropLevel's price.
    public static int priceOf(Item item) {
        BaseData data = item.getBase().getData();
        return forLevel(data == null ? 1 : data.dropLevel());
    }

    private static int clamp(int itemLevel) {
        return Math.max(BY_LEVEL.firstKey(), Math.min(BY_LEVEL.lastKey(), itemLevel));
    }
}
