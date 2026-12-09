package Exile.items;

import Exile.GameFiles;
import Exile.actors.Monster;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// What a killed monster drops (spec 049), from the numbers of resources/monster_drops.txt:
// - how many: a normal monster drops one item 16 % of the time; its rarity's item quantity bonus
//   multiplies that (magic x7, rare x18, unique x29.5): whole drops, plus a chance for the rest;
// - the item level: the monster's level (the area's) plus its rarity's "higher level gear";
// - each drop is currency one time in five (by weight among those whose DropLevel is at most the
//   item level), else a gear base or flask whose DropLevel is at most the item level, normal,
//   magic or rare by weights the item rarity bonus pushes up;
// - an act boss always drops at least one rare (unique_monster_guarantee_one_rare).
// No gems: they come from quests and vendors. Chests and barrels keep ItemGenerator.random().
public class MonsterDrops {
    public static final String FILE = "monster_drops.txt";

    // The rarity rows of the file: normal, magic, rare, unique (a boss).
    public enum Kind { NORMAL, MAGIC, RARE, UNIQUE }

    // One rarity row: item quantity and rarity bonuses (%), the item level bonus, and what the
    // magic and rare weights of a gear drop are multiplied by.
    public record Bonus(double quantity, double rarity, int higherLevel, double magicFactor, double rareFactor) {
    }

    // A currency that can drop: its weight and DropLevel.
    public record CurrencyDrop(ItemBase base, int weight, int dropLevel) {
    }

    private static final Map<Kind, Bonus> BONUSES = new EnumMap<>(Kind.class);
    private static final List<CurrencyDrop> CURRENCIES = new ArrayList<>();
    private static final Map<ItemBase, Integer> FLASK_LEVELS = new LinkedHashMap<>();
    private static double chance;
    private static double currencyShare;
    private static double normalWeight;
    private static double magicWeight;
    private static double rareWeight;

    static {
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.trim().split("\t");
            switch (f[0]) {
                case "chance" -> chance = Double.parseDouble(f[1]);
                case "currency_share" -> currencyShare = Double.parseDouble(f[1]);
                case "rarity" -> BONUSES.put(Kind.valueOf(f[1].toUpperCase()), new Bonus(Double.parseDouble(f[2]),
                        Double.parseDouble(f[3]), Integer.parseInt(f[4]), Double.parseDouble(f[5]),
                        Double.parseDouble(f[6])));
                case "gear" -> {
                    normalWeight = Double.parseDouble(f[1]);
                    magicWeight = Double.parseDouble(f[2]);
                    rareWeight = Double.parseDouble(f[3]);
                }
                case "currency" -> CURRENCIES.add(new CurrencyDrop(ItemBase.valueOf(f[1]), Integer.parseInt(f[2]),
                        Integer.parseInt(f[3])));
                case "flask" -> FLASK_LEVELS.put(ItemBase.valueOf(f[1]), Integer.parseInt(f[2]));
                default -> throw new IllegalStateException(FILE + ": unknown line " + line);
            }
        }
        if (BONUSES.size() != Kind.values().length) {
            throw new IllegalStateException(FILE + ": a rarity row is missing");
        }
    }

    // Every base a non-currency drop can be: the dropping gear bases and flasks (no gems, no
    // currency, no quest books, none only vendors sell).
    private static final List<ItemBase> GEAR_BASES = gearBases();

    private final Random random;
    private final ItemGenerator generator;
    // The gear bases and flasks allowed at an item level (cached: the same few levels come back).
    private final Map<Integer, List<ItemBase>> basesByLevel = new HashMap<>();

    public MonsterDrops(Random random) {
        this.random = random;
        this.generator = new ItemGenerator(random);
    }

    public static Kind kindOf(Rarity rarity, boolean boss) {
        if (boss) {
            return Kind.UNIQUE;
        }
        return switch (rarity) {
            case MAGIC -> Kind.MAGIC;
            case RARE -> Kind.RARE;
            default -> Kind.NORMAL;
        };
    }

    public static Bonus bonusOf(Kind kind) {
        return BONUSES.get(kind);
    }

    // Items per kill on average: the base chance times (1 + item quantity / 100).
    public static double expectedDrops(Kind kind) {
        return chance * (1 + BONUSES.get(kind).quantity() / 100);
    }

    // The item level of what a monster of this level drops.
    public static int itemLevel(Kind kind, int monsterLevel) {
        return Math.max(1, monsterLevel) + BONUSES.get(kind).higherLevel();
    }

    // The gear split (normal, magic, rare weights) of a monster's drops, before renormalising.
    public static double[] gearWeights(Kind kind) {
        Bonus bonus = BONUSES.get(kind);
        return new double[]{normalWeight, magicWeight * bonus.magicFactor(), rareWeight * bonus.rareFactor()};
    }

    public static double currencyShare() {
        return currencyShare;
    }

    public static List<CurrencyDrop> currencies() {
        return CURRENCIES;
    }

    // A base's DropLevel: gear from item_bases.txt, flasks from this file, currency from its row.
    public static int dropLevelOf(ItemBase base) {
        BaseData data = base.getData();
        if (data != null) {
            return data.dropLevel();
        }
        Integer flask = FLASK_LEVELS.get(base);
        if (flask != null) {
            return flask;
        }
        for (CurrencyDrop currency : CURRENCIES) {
            if (currency.base() == base) {
                return currency.dropLevel();
            }
        }
        throw new IllegalStateException(base + " has no DropLevel in " + FILE + " or item_bases.txt");
    }

    public static List<ItemBase> gearBaseList() {
        return GEAR_BASES;
    }

    // What this monster drops when killed: nothing for a "drops nothing" monster (the Hungry
    // Corpse). forcedRoll (tests): replaces the chance roll of the last, partial drop.
    public List<Item> rollFor(Monster monster, Double forcedRoll) {
        if (monster.dropsNothing()) {
            return List.of();
        }
        return roll(monster.getRarity(), monster.getLevel(), monster.isUnique(), forcedRoll);
    }

    public List<Item> roll(Rarity rarity, int areaLevel, boolean boss) {
        return roll(rarity, areaLevel, boss, null);
    }

    public List<Item> roll(Rarity rarity, int areaLevel, boolean boss, Double forcedRoll) {
        Kind kind = kindOf(rarity, boss);
        int itemLevel = itemLevel(kind, areaLevel);
        double expected = expectedDrops(kind);
        int count = (int) Math.floor(expected);
        double rest = expected - count;
        double roll = forcedRoll != null ? forcedRoll : random.nextDouble();
        if (roll < rest) {
            count++;
        }
        List<Item> drops = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            drops.add(random.nextDouble() < currencyShare ? currency(itemLevel) : gear(kind, itemLevel, null));
        }
        if (kind == Kind.UNIQUE) {
            guaranteeRare(drops, kind, itemLevel);
        }
        for (Item item : drops) {
            item.makeUnidentified();
        }
        return drops;
    }

    // The boss's guaranteed rare: if no drop came out rare, its first gear drop is made again as
    // a rare of the same base; with no gear drop at all, a rare is added.
    private void guaranteeRare(List<Item> drops, Kind kind, int itemLevel) {
        for (Item item : drops) {
            if (item.getRarity() == Rarity.RARE) {
                return;
            }
        }
        for (int i = 0; i < drops.size(); i++) {
            ItemBase base = drops.get(i).getBase();
            if (base.canHaveModifiers()) {
                drops.set(i, generator.make(base, Rarity.RARE, itemLevel));
                return;
            }
        }
        drops.add(gear(kind, itemLevel, Rarity.RARE));
    }

    // A stack of 1 of a currency whose DropLevel is at most the item level, picked by weight.
    private Item currency(int itemLevel) {
        int total = 0;
        for (CurrencyDrop currency : CURRENCIES) {
            total += currency.dropLevel() <= itemLevel ? currency.weight() : 0;
        }
        int roll = random.nextInt(total);
        for (CurrencyDrop currency : CURRENCIES) {
            if (currency.dropLevel() > itemLevel) {
                continue;
            }
            roll -= currency.weight();
            if (roll < 0) {
                Item item = new Item(currency.base(), 1);
                item.setItemLevel(itemLevel);
                return item;
            }
        }
        throw new IllegalStateException("No currency at item level " + itemLevel);
    }

    // A gear base or flask allowed at the item level, all as likely; gear gets a rarity by the
    // monster's weights (forced: the boss's rare), a flask stays normal.
    private Item gear(Kind kind, int itemLevel, Rarity forced) {
        List<ItemBase> bases = basesByLevel.computeIfAbsent(itemLevel, MonsterDrops::basesAt);
        if (forced != null) {
            bases = bases.stream().filter(ItemBase::canHaveModifiers).toList();
        }
        ItemBase base = bases.get(random.nextInt(bases.size()));
        Rarity rarity = forced != null ? forced : base.canHaveModifiers() ? rollRarity(kind) : Rarity.NORMAL;
        return generator.make(base, rarity, itemLevel);
    }

    private Rarity rollRarity(Kind kind) {
        double[] weights = gearWeights(kind);
        double roll = random.nextDouble() * (weights[0] + weights[1] + weights[2]);
        return roll < weights[0] ? Rarity.NORMAL : roll < weights[0] + weights[1] ? Rarity.MAGIC : Rarity.RARE;
    }

    private static List<ItemBase> basesAt(int itemLevel) {
        List<ItemBase> bases = new ArrayList<>();
        for (ItemBase base : GEAR_BASES) {
            if (dropLevelOf(base) <= itemLevel) {
                bases.add(base);
            }
        }
        return bases;
    }

    private static List<ItemBase> gearBases() {
        List<ItemBase> bases = new ArrayList<>();
        for (ItemBase base : ItemBase.values()) {
            if (base.drops() && !base.isCurrency() && base.getGem() == null && !base.isQuestBook()) {
                dropLevelOf(base);
                bases.add(base);
            }
        }
        return bases;
    }
}
