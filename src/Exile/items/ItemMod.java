package Exile.items;

import Exile.GameFiles;
import Exile.combat.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// One item prefix or suffix of PoE 1 that an item of level 13 or less can roll, as
// resources/item_mods.txt has it (written by tools/export_item_mods.py from the game's Mods table):
// its Id ("IncreasedLife1"), the word it puts in a magic name ("Healthy"), the lowest item level it
// rolls on, its families (two modifiers of one family never share an item), its stats with their
// ranges, its tooltip lines and its spawn weights. The file also gives every base's full tags
// (its own TagsKeys and those of the Metadata/Items files it inherits from).
public record ItemMod(String id, String name, int level, boolean prefix, List<String> families,
                      List<StatRange> stats, List<String> lines, List<String> spawnTags, List<Integer> spawnWeights,
                      String row) {
    public static final String FILE = "item_mods.txt";

    // One stat of a modifier and the range its value rolls in (Stat1Min..Stat1Max).
    public record StatRange(String stat, int min, int max) {
    }

    // In the order of the file (the table's order).
    private static final Map<String, ItemMod> BY_ID = new LinkedHashMap<>();
    // BaseItemTypes Id -> tags.
    private static final Map<String, List<String>> BASE_TAGS = new HashMap<>();
    // Testing: modifiers whose level was changed (the ones from the file, to put back).
    private static final Map<String, ItemMod> REPLACED = new HashMap<>();
    private static double loadMillis = -1;

    static {
        long start = System.nanoTime();
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\t");
            if (f[0].equals("mod") && f.length == 11) {
                ItemMod mod = parse(f);
                BY_ID.put(mod.id, mod);
            } else if (f[0].equals("tags") && f.length == 5) {
                BASE_TAGS.put(f[1], list(f[2]));
            } else {
                throw new IllegalStateException("Bad line in " + FILE + ": " + line);
            }
        }
        loadMillis = (System.nanoTime() - start) / 1e6;
    }

    public static List<ItemMod> all() {
        return Collections.unmodifiableList(new ArrayList<>(BY_ID.values()));
    }

    // The modifier with this Mods Id, or null.
    public static ItemMod get(String id) {
        return BY_ID.get(id);
    }

    // The full tags of a base (BaseItemTypes Id); none for a base the file doesn't list.
    public static List<String> tagsOf(String baseId) {
        return BASE_TAGS.getOrDefault(baseId, List.of());
    }

    // How long reading the file took, in milliseconds.
    public static double loadMillis() {
        return loadMillis;
    }

    // Testing: gives a modifier another level until restore() (shows the rolls read the file).
    public static void replaceLevel(String id, int level) {
        ItemMod mod = BY_ID.get(id);
        REPLACED.putIfAbsent(id, mod);
        BY_ID.put(id, new ItemMod(mod.id, mod.name, level, mod.prefix, mod.families, mod.stats, mod.lines,
                mod.spawnTags, mod.spawnWeights, mod.row));
    }

    public static void restore() {
        BY_ID.putAll(REPLACED);
        REPLACED.clear();
    }

    // The spawn weight on an item with these tags: the first tag of the modifier's list that the
    // item has gives it (the list ends with "default"); 0 when none matches (it cannot roll).
    public int weightOn(List<String> tags) {
        for (int i = 0; i < spawnTags.size(); i++) {
            if (tags.contains(spawnTags.get(i))) {
                return spawnWeights.get(i);
            }
        }
        return 0;
    }

    public boolean sharesFamilyWith(ItemMod other) {
        for (String family : families) {
            if (other.families.contains(family)) {
                return true;
            }
        }
        return false;
    }

    // The tooltip lines with these rolled values: {i} is value i, {i/n} value i divided by n
    // (a regeneration per minute shown per second, a permyriad leech shown in percent). A negative
    // value is shown as the game does: "10% increased" becomes "10% reduced", "+-5" becomes "-5".
    public List<String> textWith(int[] values) {
        List<String> texts = new ArrayList<>();
        for (String template : lines) {
            StringBuilder text = new StringBuilder();
            int at = 0;
            while (at < template.length()) {
                char c = template.charAt(at);
                int end = c == '{' ? template.indexOf('}', at) : -1;
                if (end < 0) {
                    text.append(c);
                    at++;
                    continue;
                }
                String inside = template.substring(at + 1, end);
                int slash = inside.indexOf('/');
                int index = Integer.parseInt(slash < 0 ? inside : inside.substring(0, slash));
                int divisor = slash < 0 ? 1 : Integer.parseInt(inside.substring(slash + 1));
                int value = values[index];
                String rest = template.substring(end + 1);
                if (value < 0 && rest.startsWith("% increased ")) {
                    text.append(shown(-value, divisor)).append("% reduced ");
                    at = end + 1 + "% increased ".length();
                    continue;
                }
                if (value < 0 && text.length() > 0 && text.charAt(text.length() - 1) == '+') {
                    text.setLength(text.length() - 1);
                }
                text.append(shown(value, divisor));
                at = end + 1;
            }
            texts.add(text.toString());
        }
        return texts;
    }

    // A whole number as it is, a divided one with its decimals: one for a per minute value shown
    // per second (the game's per_minute_to_per_second: "1.8"), else up to two ("0.25").
    private static String shown(int value, int divisor) {
        if (value % divisor == 0) {
            return String.valueOf(value / divisor);
        }
        String format = divisor == 60 ? "%.1f" : "%.2f";
        String text = String.format(java.util.Locale.ROOT, format, value / (double) divisor);
        return text.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    // The changes to the player's stats a roll of this modifier gives: the stats ItemStats maps
    // to a Stat; the others are text only.
    public List<Modifier> effectsWith(int[] values, String source) {
        List<Modifier> effects = new ArrayList<>();
        for (int i = 0; i < stats.size(); i++) {
            effects.addAll(ItemStats.effects(stats.get(i).stat(), values[i], source));
        }
        return effects;
    }

    private static ItemMod parse(String[] f) {
        List<StatRange> stats = new ArrayList<>();
        for (String stat : list(f[6])) {
            // The stat id may hold ':' only as the separator (ids are letters, digits, _ + %).
            String[] parts = stat.split(":");
            stats.add(new StatRange(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
        }
        List<Integer> weights = new ArrayList<>();
        for (String weight : list(f[9])) {
            weights.add(Integer.parseInt(weight));
        }
        return new ItemMod(f[1], f[2], Integer.parseInt(f[3]), f[4].equals("prefix"), list(f[5]), List.copyOf(stats),
                List.of(f[7].split("\\|")), list(f[8]), List.copyOf(weights), f[10]);
    }

    private static List<String> list(String field) {
        return field.equals("-") ? List.of() : List.of(field.split(","));
    }
}
