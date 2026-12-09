package Exile.items;

import Exile.GameFiles;
import java.util.HashMap;
import java.util.Map;

// One stackable currency, as the game's CurrencyItems table has it (resources/currency.txt):
// its name, how many fit in one cell, the tooltip texts, its picture and, for shards and
// fragments, the currency a full stack turns into (null for the others).
public record Currency(String id, String name, int stackSize, String picture, String becomes,
                       String description, String directions) {
    private static final String FILE = "currency.txt";
    private static final Map<String, Currency> ALL = load();

    // The row with this BaseItemTypes id (e.g. "CurrencyUpgradeToMagic").
    public static Currency get(String id) {
        Currency currency = ALL.get(id);
        if (currency == null) {
            throw new IllegalStateException("No currency " + id + " in " + FILE);
        }
        return currency;
    }

    private static Map<String, Currency> load() {
        Map<String, Currency> all = new HashMap<>();
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\t");
            if (!f[0].equals("currency") || f.length != 8) {
                throw new IllegalStateException("Bad line in " + FILE + ": " + line);
            }
            all.put(f[1], new Currency(f[1], f[2], Integer.parseInt(f[3]), f[4], empty(f[5]), orBlank(f[6]), orBlank(f[7])));
        }
        return all;
    }

    private static String empty(String field) {
        return field.equals("-") ? null : field;
    }

    private static String orBlank(String field) {
        return field.equals("-") ? "" : field;
    }
}
