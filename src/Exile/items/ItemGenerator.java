package Exile.items;

import Exile.combat.GemType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

// Makes random items: a base, a rarity, and for magic/rare items modifiers rolled from the game's
// own prefixes and suffixes (resources/item_mods.txt, from T:mods): only those whose Level is at
// most the item level and whose spawn weight on the base is above 0, picked by weight, one family
// at most once, within the rarity's prefix and suffix limits (T:rarity MaxPrefix, MaxSuffix).
// Rare names are two words of T:words picked by weight (resources/item_words.txt).
public class ItemGenerator {
    // At most 1 prefix and 1 suffix on a magic item, 3 and 3 on a rare (T:rarity r1, r2
    // MaxPrefix, MaxSuffix).
    private static final int MAGIC_AFFIXES_OF_A_KIND = 1;
    private static final int RARE_AFFIXES_OF_A_KIND = 3;

    private final Random random;
    // The item level of what random() makes (chests, barrels): the level of the area. Monster
    // drops have their own item level (MonsterDrops).
    private int areaLevel = 1;
    // Items that got fewer modifiers than their roll asked for (nothing left to pick).
    private int shortItems;
    // The modifiers that can roll on a base at an item level (cached: the same few are asked often).
    private final Map<String, List<ItemMod>> pools = new HashMap<>();

    public ItemGenerator(Random random) {
        this.random = random;
    }

    // The area's monster level (T:worldareas AreaLevel; The Twilight Strand and the town are 1).
    public void setAreaLevel(int level) {
        areaLevel = Math.max(1, level);
    }

    public int getAreaLevel() {
        return areaLevel;
    }

    // How many items so far got fewer modifiers than their count (none left that could roll).
    public int getShortItems() {
        return shortItems;
    }

    // Chance that a random item is a gem.
    private static final double GEM_CHANCE = 0.25;
    // Socket colours of Strength gear (all bases so far): mostly red.
    private static final double RED_SOCKET = 0.7;
    private static final double GREEN_SOCKET = 0.15;
    private static final double LINK_CHANCE = 0.4;

    // The bases a random item of a chest or barrel is picked from: all but the currencies other
    // than the Scroll of Wisdom (the list stays as it was; monsters drop by MonsterDrops).
    private static final List<ItemBase> DROP_BASES = dropBases();

    // A random item: sometimes a gem; else any base, 60% normal, 30% magic, 10% rare. This is
    // the drop path of chests and barrels, so a magic or rare one comes unidentified.
    public Item random() {
        Item item = randomIdentified();
        item.makeUnidentified();
        return item;
    }

    private Item randomIdentified() {
        if (random.nextDouble() < GEM_CHANCE) {
            GemType[] gems = GemType.values();
            return gem(gems[random.nextInt(gems.length)]);
        }
        ItemBase base;
        do {
            base = DROP_BASES.get(random.nextInt(DROP_BASES.size()));
        } while (base.getGem() != null);
        double roll = random.nextDouble();
        Rarity rarity = !base.canHaveModifiers() ? Rarity.NORMAL
                : roll < 0.6 ? Rarity.NORMAL : roll < 0.9 ? Rarity.MAGIC : Rarity.RARE;
        return make(base, rarity, areaLevel);
    }

    public static Item gem(GemType type) {
        for (ItemBase base : ItemBase.values()) {
            if (base.getGem() == type) {
                return new Item(base);
            }
        }
        throw new IllegalArgumentException("No base for " + type);
    }

    // An item of item level 1 (vendors, the starting kit, older callers).
    public Item make(ItemBase base, Rarity rarity) {
        return make(base, rarity, 1);
    }

    public Item make(ItemBase base, Rarity rarity, int itemLevel) {
        Item item = makeWithoutSockets(base, rarity, itemLevel);
        addSockets(item);
        return item;
    }

    // Sockets for gear: mostly 1 to 3 (more are rare at low level, as in the game), up to
    // what the base can hold; colours lean to the base's attribute; random links.
    public void addSockets(Item item) {
        int most = item.getBase().getMaxSockets();
        if (most == 0) {
            return;
        }
        double roll = random.nextDouble();
        int count = roll < 0.35 ? 1 : roll < 0.7 ? 2 : roll < 0.9 ? 3 : roll < 0.98 ? 4 : 5;
        count = Math.min(count, most);
        List<SocketColour> colours = new ArrayList<>();
        boolean[] links = new boolean[count];
        for (int i = 0; i < count; i++) {
            double colour = random.nextDouble();
            colours.add(colour < RED_SOCKET ? SocketColour.RED
                    : colour < RED_SOCKET + GREEN_SOCKET ? SocketColour.GREEN : SocketColour.BLUE);
            links[i] = i < count - 1 && random.nextDouble() < LINK_CHANCE;
        }
        item.setSockets(colours, links);
    }

    private Item makeWithoutSockets(ItemBase base, Rarity rarity, int itemLevel) {
        if (base.getGem() != null || rarity == Rarity.NORMAL || !base.canHaveModifiers()) {
            Item item = new Item(base);
            item.setItemLevel(itemLevel);
            return item;
        }
        int count = rarity.getMinModifiers() + random.nextInt(rarity.getMaxModifiers() - rarity.getMinModifiers() + 1);
        int ofAKind = rarity == Rarity.MAGIC ? MAGIC_AFFIXES_OF_A_KIND : RARE_AFFIXES_OF_A_KIND;
        List<Item.Affix> affixes = new ArrayList<>();
        while (affixes.size() < count) {
            ItemMod mod = pick(base, itemLevel, affixes, ofAKind, ofAKind);
            if (mod == null) {
                shortItems++;
                break;
            }
            affixes.add(roll(mod));
        }
        sortPrefixesFirst(affixes);
        String name = rarity == Rarity.RARE ? rareName(base) : magicName(base, affixes);
        Item item = new Item(base, rarity, name, affixes);
        item.setItemLevel(itemLevel);
        return item;
    }

    // Prefixes are listed first in the tooltip (the game's order is unverified; the code keeps
    // prefixes first, as before). The sort is stable: the order picked stays within a kind.
    private static void sortPrefixesFirst(List<Item.Affix> affixes) {
        affixes.sort((a, b) -> Boolean.compare(b.prefix(), a.prefix()));
    }

    // The modifiers that can roll on a base at an item level: Level <= item level and a spawn
    // weight above 0 on the base's tags.
    private List<ItemMod> poolFor(ItemBase base, int itemLevel) {
        String key = base.name() + "@" + itemLevel;
        List<ItemMod> pool = pools.get(key);
        if (pool == null) {
            pool = new ArrayList<>();
            List<String> tags = tagsOf(base);
            for (ItemMod mod : ItemMod.all()) {
                if (mod.level() <= itemLevel && mod.weightOn(tags) > 0) {
                    pool.add(mod);
                }
            }
            pools.put(key, pool);
        }
        return pool;
    }

    // A base's full tags (its own and its item class's, from item_mods.txt).
    public static List<String> tagsOf(ItemBase base) {
        BaseData data = base.getData();
        return data == null ? List.of() : ItemMod.tagsOf(data.id());
    }

    // One modifier picked by weight among those that can still go on the item: no family it
    // already has, and only a kind (prefix or suffix) it has room for. Null when none is left.
    private ItemMod pick(ItemBase base, int itemLevel, List<Item.Affix> have, int prefixRoom, int suffixRoom) {
        int prefixes = 0;
        List<ItemMod> taken = new ArrayList<>();
        for (Item.Affix affix : have) {
            prefixes += affix.prefix() ? 1 : 0;
            taken.add(affix.mod());
        }
        int suffixes = have.size() - prefixes;
        List<String> tags = tagsOf(base);
        List<ItemMod> open = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        long total = 0;
        for (ItemMod mod : poolFor(base, itemLevel)) {
            if (mod.prefix() ? prefixes >= prefixRoom : suffixes >= suffixRoom) {
                continue;
            }
            boolean clash = false;
            for (ItemMod other : taken) {
                clash |= mod.sharesFamilyWith(other);
            }
            if (clash) {
                continue;
            }
            int weight = mod.weightOn(tags);
            open.add(mod);
            weights.add(weight);
            total += weight;
        }
        if (total == 0) {
            return null;
        }
        long roll = (long) (random.nextDouble() * total);
        for (int i = 0; i < open.size(); i++) {
            roll -= weights.get(i);
            if (roll < 0) {
                return open.get(i);
            }
        }
        return open.get(open.size() - 1);
    }

    // Test hook: the first modifier a magic or rare item of this base and level would get (the
    // pick from the whole pool, before any limit), to compare its shares with the weights.
    public ItemMod pickFirst(ItemBase base, int itemLevel) {
        return pick(base, itemLevel, List.of(), 1, 1);
    }

    // Test hook: the modifiers that can roll on a base at an item level, with their weights.
    public Map<ItemMod, Integer> weightsOf(ItemBase base, int itemLevel) {
        Map<ItemMod, Integer> weights = new java.util.LinkedHashMap<>();
        for (ItemMod mod : poolFor(base, itemLevel)) {
            weights.put(mod, mod.weightOn(tagsOf(base)));
        }
        return weights;
    }

    // Test hook: count items of a base, rarity and item level from a seeded generator.
    public static List<Item> rolls(ItemBase base, Rarity rarity, int itemLevel, int count, long seed) {
        ItemGenerator generator = new ItemGenerator(new Random(seed));
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            items.add(generator.makeWithoutSockets(base, rarity, itemLevel));
        }
        return items;
    }

    // Test hook: an item's modifiers, one per line: P/S, Id, name, Level, families, values.
    public static List<String> describeModifiers(Item item) {
        List<String> lines = new ArrayList<>();
        for (Item.Affix affix : item.getAffixes()) {
            ItemMod mod = affix.mod();
            lines.add((mod.prefix() ? "prefix " : "suffix ") + mod.id() + " \"" + mod.name() + "\" level " + mod.level()
                    + " family " + String.join("+", mod.families()) + " values "
                    + java.util.Arrays.toString(affix.values()));
        }
        return lines;
    }

    // Test hook: one roll of a modifier's values.
    public Item.Affix rollOf(ItemMod mod) {
        return roll(mod);
    }

    // Each stat's value uniform between its Stat<N>Min and Stat<N>Max (whole numbers, as the game).
    private Item.Affix roll(ItemMod mod) {
        int[] values = new int[mod.stats().size()];
        for (int i = 0; i < values.length; i++) {
            ItemMod.StatRange range = mod.stats().get(i);
            int low = Math.min(range.min(), range.max());
            int high = Math.max(range.min(), range.max());
            values[i] = low + random.nextInt(high - low + 1);
        }
        return new Item.Affix(mod, values);
    }

    // "Hale Iron Hat of the Brute": the prefix's word, the base name, the suffix's word.
    private static String magicName(ItemBase base, List<Item.Affix> affixes) {
        String prefix = "";
        String suffix = "";
        for (Item.Affix affix : affixes) {
            if (affix.prefix()) {
                prefix = affix.name() + " ";
            } else {
                suffix = " " + affix.name();
            }
        }
        return prefix + base.getDisplayName() + suffix;
    }

    // Uses a currency orb on an item (CurrencyItems Description, Rarity table counts):
    // Transmutation: normal -> magic; Augmentation: a magic item with one modifier gets one of
    // the other kind; Alteration: a magic item's modifiers are rolled again; Alchemy: normal ->
    // rare; Scouring: magic or rare -> normal. The item is changed in place, so it keeps its
    // sockets, links and gems. Returns false (nothing changed) if the orb can't go on it.
    public boolean applyOrb(ItemBase orb, Item item) {
        if (!canApply(orb, item)) {
            return false;
        }
        ItemBase base = item.getBase();
        switch (orb) {
            case SCROLL_OF_WISDOM -> item.identify();
            case ORB_OF_TRANSMUTATION, ORB_OF_ALTERATION -> reroll(item, Rarity.MAGIC);
            case ORB_OF_ALCHEMY -> reroll(item, Rarity.RARE);
            case ORB_OF_SCOURING -> item.change(Rarity.NORMAL, base.getDisplayName(), List.of());
            case ORB_OF_AUGMENTATION -> {
                // One more modifier, of the kind the item lacks, rolled at the item's level.
                List<Item.Affix> affixes = new ArrayList<>(item.getAffixes());
                ItemMod mod = pick(base, item.getItemLevel(), affixes, MAGIC_AFFIXES_OF_A_KIND, MAGIC_AFFIXES_OF_A_KIND);
                if (mod == null) {
                    return false;
                }
                affixes.add(roll(mod));
                sortPrefixesFirst(affixes);
                item.change(Rarity.MAGIC, magicName(base, affixes), affixes);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // True if the orb would change the item (the "left click a normal / magic item" of its directions).
    public static boolean canApply(ItemBase orb, Item item) {
        // The Scroll of Wisdom: "left click an unidentified item" (CurrencyItems Directions).
        if (orb == ItemBase.SCROLL_OF_WISDOM) {
            return !item.isIdentified();
        }
        if (!item.getBase().canHaveModifiers()) {
            return false;
        }
        Rarity rarity = item.getRarity();
        return switch (orb) {
            case ORB_OF_TRANSMUTATION, ORB_OF_ALCHEMY -> rarity == Rarity.NORMAL;
            case ORB_OF_ALTERATION -> rarity == Rarity.MAGIC;
            case ORB_OF_AUGMENTATION -> rarity == Rarity.MAGIC && item.getAffixes().size() == 1
                    && hasOtherKind(item);
            case ORB_OF_SCOURING -> rarity == Rarity.MAGIC || rarity == Rarity.RARE;
            default -> false;
        };
    }

    // True for the currencies that are used on an item (right click, then left click the item):
    // the orbs and the Scroll of Wisdom.
    public static boolean isOrb(ItemBase base) {
        return switch (base) {
            case ORB_OF_TRANSMUTATION, ORB_OF_AUGMENTATION, ORB_OF_ALTERATION, ORB_OF_ALCHEMY, ORB_OF_SCOURING,
                 SCROLL_OF_WISDOM -> true;
            default -> false;
        };
    }

    // An Augmentation needs a modifier of the kind the item lacks that can roll on its base.
    private static boolean hasOtherKind(Item item) {
        ItemMod have = item.getAffixes().get(0).mod();
        List<String> tags = tagsOf(item.getBase());
        for (ItemMod mod : ItemMod.all()) {
            if (mod.prefix() != have.prefix() && mod.level() <= item.getItemLevel() && mod.weightOn(tags) > 0
                    && !mod.sharesFamilyWith(have)) {
                return true;
            }
        }
        return false;
    }

    // New modifiers and name for the rarity, through the same path as a random item, at the
    // item's own level (1 for an item made before item levels, or by a vendor).
    private void reroll(Item item, Rarity rarity) {
        Item fresh = makeWithoutSockets(item.getBase(), rarity, item.getItemLevel());
        item.change(rarity, fresh.getName(), fresh.getAffixes());
    }

    private static List<ItemBase> dropBases() {
        List<ItemBase> bases = new ArrayList<>();
        for (ItemBase base : ItemBase.values()) {
            if (base.drops() && (!base.isCurrency() || base == ItemBase.SCROLL_OF_WISDOM)) {
                bases.add(base);
            }
        }
        return bases;
    }

    // "Dire Bind": a word of T:words ITEM_PREFIX, then one of ITEM_SUFFIX, each picked by its
    // weight on the base's tags. The area tags of the lists (beach, cave...) never match a base.
    private String rareName(ItemBase base) {
        List<String> tags = tagsOf(base);
        return word(ItemWord.FIRST, tags) + " " + word(ItemWord.SECOND, tags);
    }

    private String word(String list, List<String> tags) {
        List<ItemWord> words = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        long total = 0;
        for (ItemWord word : ItemWord.all()) {
            int weight = word.list().equals(list) ? word.weightOn(tags) : 0;
            if (weight > 0) {
                words.add(word);
                weights.add(weight);
                total += weight;
            }
        }
        if (total == 0) {
            throw new IllegalStateException("No " + list + " word for tags " + tags);
        }
        long roll = (long) (random.nextDouble() * total);
        for (int i = 0; i < words.size(); i++) {
            roll -= weights.get(i);
            if (roll < 0) {
                return words.get(i).text();
            }
        }
        return words.get(words.size() - 1).text();
    }
}
