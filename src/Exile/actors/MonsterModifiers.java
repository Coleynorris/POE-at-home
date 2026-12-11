package Exile.actors;

import Exile.GameFiles;
import Exile.items.Rarity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

// Makes magic and rare monsters as PoE 1 does, with the game's own numbers
// (resources/monster_mods.txt and resources/monster_names.txt, taken from its tables):
//   magic: 1-2 modifiers (at most 1 prefix and 1 suffix),
//   rare:  4-6 modifiers (at most 3 prefixes and 3 suffixes) and a name made of two words,
// each modifier picked by weight among those that can roll on the monster's tags, never
// the same one twice. Both rarities also get the bonuses every magic / rare monster has
// (more life, damage, speed and experience).
public final class MonsterModifiers {

    // The bonuses and modifier counts of one rarity.
    public record RarityRules(int minMods, int maxMods, int maxPrefixes, int maxSuffixes,
                              double lifeFinal, double experience, double damageFinal,
                              double movement, double attackSpeed) {
    }

    private record Word(String tag, int weight, String text) {
    }

    // The Mods Level of every modifier of monster_mods.txt: only the ones that roll at area level 1
    // are in the file (its header), so the file has no level column.
    public static final int MOD_LEVEL = 1;
    private static final String MODS_FILE = "monster_mods.txt";
    private static final String NAMES_FILE = "monster_names.txt";
    private static final Map<Rarity, RarityRules> RULES = new EnumMap<>(Rarity.class);
    private static final Map<String, Set<String>> TAGS = new HashMap<>();
    private static final List<MonsterMod> MODS = new ArrayList<>();
    private static final List<Word> PREFIXES = new ArrayList<>();
    private static final List<Word> SUFFIXES = new ArrayList<>();
    private static boolean loaded;

    private MonsterModifiers() {
    }

    // Turns a monster into a magic or rare one (rolls its modifiers, and its name if rare).
    public static void give(Monster monster, Rarity rarity, Random random) {
        if (rarity == Rarity.NORMAL) {
            return;
        }
        Set<String> tags = tagsFor(monster);
        List<MonsterMod> mods = roll(rarity, tags, random);
        String name = rarity == Rarity.RARE ? rareName(tags, random) : null;
        monster.becomeRarity(rarity, rules(rarity), mods, name);
    }

    // The tags a monster's modifiers and rare name roll on: those of its kind line (the three Savage Crab
    // sizes share one shown name but not their tags) when monster_mods.txt has a line for it, else those
    // of its shown name (both Drowned kinds use the "Drowned" line).
    public static Set<String> tagsFor(Monster monster) {
        load();
        Set<String> own = TAGS.get(monster.getKind().name());
        return own != null ? own : tagsOf(monster.getTypeName());
    }

    public static RarityRules rules(Rarity rarity) {
        load();
        return RULES.get(rarity);
    }

    // The tags of a kind of monster (MonsterVarieties.TagsKeys), or none.
    public static Set<String> tagsOf(String typeName) {
        load();
        return TAGS.getOrDefault(typeName, Set.of());
    }

    // Every modifier that can roll at area level 1.
    public static List<MonsterMod> all() {
        load();
        return List.copyOf(MODS);
    }

    public static MonsterMod byName(String name) {
        for (MonsterMod mod : all()) {
            if (mod.name().equals(name)) {
                return mod;
            }
        }
        throw new IllegalArgumentException("Unknown monster modifier: " + name);
    }

    // Picks the modifiers of a magic or rare monster.
    public static List<MonsterMod> roll(Rarity rarity, Set<String> tags, Random random) {
        RarityRules rules = rules(rarity);
        int wanted = rules.minMods() + random.nextInt(rules.maxMods() - rules.minMods() + 1);
        List<MonsterMod> chosen = new ArrayList<>();
        int prefixes = 0;
        int suffixes = 0;
        while (chosen.size() < wanted) {
            List<MonsterMod> pool = new ArrayList<>();
            int total = 0;
            for (MonsterMod mod : MODS) {
                boolean roomLeft = mod.prefix() ? prefixes < rules.maxPrefixes() : suffixes < rules.maxSuffixes();
                if (roomLeft && !chosen.contains(mod) && canRollOn(mod, tags)) {
                    pool.add(mod);
                    total += mod.weight();
                }
            }
            if (total == 0) {
                break;
            }
            int pick = random.nextInt(total);
            for (MonsterMod mod : pool) {
                pick -= mod.weight();
                if (pick < 0) {
                    chosen.add(mod);
                    if (mod.prefix()) {
                        prefixes++;
                    } else {
                        suffixes++;
                    }
                    break;
                }
            }
        }
        return chosen;
    }

    // A rare name: a prefix word joined to a suffix word, both for the monster's tags.
    public static String rareName(Set<String> tags, Random random) {
        load();
        return pickWord(PREFIXES, tags, random) + pickWord(SUFFIXES, tags, random);
    }

    private static boolean canRollOn(MonsterMod mod, Set<String> tags) {
        for (String tag : mod.neverOn()) {
            if (tags.contains(tag)) {
                return false;
            }
        }
        return mod.weight() > 0;
    }

    private static String pickWord(List<Word> words, Set<String> tags, Random random) {
        int total = 0;
        for (Word word : words) {
            if (tags.contains(word.tag())) {
                total += word.weight();
            }
        }
        if (total == 0) {
            return "";
        }
        int pick = random.nextInt(total);
        for (Word word : words) {
            if (tags.contains(word.tag())) {
                pick -= word.weight();
                if (pick < 0) {
                    return word.text();
                }
            }
        }
        return "";
    }

    private static synchronized void load() {
        if (loaded) {
            return;
        }
        for (String line : GameFiles.readLines(MODS_FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\t");
            switch (parts[0]) {
                case "rarity" -> RULES.put(Rarity.valueOf(parts[1]), new RarityRules(
                        Integer.parseInt(parts[2]), Integer.parseInt(parts[3]),
                        Integer.parseInt(parts[4]), Integer.parseInt(parts[5]),
                        Double.parseDouble(parts[6]), Double.parseDouble(parts[7]),
                        Double.parseDouble(parts[8]), Double.parseDouble(parts[9]),
                        Double.parseDouble(parts[10])));
                case "monster" -> TAGS.put(parts[1], Set.of(parts[2].split(",")));
                case "mod" -> {
                    Map<String, Double> stats = new LinkedHashMap<>();
                    for (int i = 6; i < parts.length; i++) {
                        String[] stat = parts[i].split("=");
                        stats.put(stat[0], Double.parseDouble(stat[1]));
                    }
                    Set<String> never = parts[4].equals("-") ? Set.of() : Set.of(parts[4].split(","));
                    MODS.add(new MonsterMod(parts[1], parts[2].equals("PREFIX"), Integer.parseInt(parts[3]),
                            never, parts[5], stats));
                }
                default -> throw new IllegalArgumentException("Unknown line in " + MODS_FILE + ": " + line);
            }
        }
        for (String line : GameFiles.readLines(NAMES_FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\t");
            Word word = new Word(parts[1], Integer.parseInt(parts[2]), parts[3]);
            (parts[0].equals("prefix") ? PREFIXES : SUFFIXES).add(word);
        }
        loaded = true;
    }
}
