package Exile;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

// Makes random items: a base, a rarity, and for magic/rare items modifiers picked from
// PoE's lowest-tier affixes (their real names and value ranges, simplified: local weapon
// and armour modifiers count as global ones for now).
public class ItemGenerator {
    private static final Set<Item.Kind> WEAPONS = EnumSet.of(Item.Kind.ONE_HAND_WEAPON, Item.Kind.TWO_HAND_WEAPON);
    private static final Set<Item.Kind> JEWELLERY = EnumSet.of(Item.Kind.AMULET, Item.Kind.RING, Item.Kind.BELT);
    private static final Set<Item.Kind> ARMOUR = EnumSet.of(Item.Kind.HELMET, Item.Kind.BODY_ARMOUR,
            Item.Kind.GLOVES, Item.Kind.BOOTS, Item.Kind.SHIELD);

    private record AffixType(boolean prefix, String name, Stat stat, Modifier.Type type, int min, int max,
                             String text, Set<Item.Kind> kinds) {
    }

    private static final List<AffixType> AFFIXES = List.of(
            new AffixType(true, "Hale", Stat.MAXIMUM_LIFE, Modifier.Type.FLAT, 10, 19, "+%d to maximum Life", union(ARMOUR, JEWELLERY)),
            new AffixType(true, "Beryl", Stat.MAXIMUM_MANA, Modifier.Type.FLAT, 15, 19, "+%d to maximum Mana",
                    union(JEWELLERY, EnumSet.of(Item.Kind.HELMET, Item.Kind.GLOVES, Item.Kind.BOOTS))),
            new AffixType(true, "Heavy", Stat.PHYSICAL_DAMAGE, Modifier.Type.INCREASED, 15, 19, "%d%% increased Physical Damage", WEAPONS),
            new AffixType(true, "Runner's", Stat.MOVEMENT_SPEED, Modifier.Type.INCREASED, 10, 10, "%d%% increased Movement Speed",
                    EnumSet.of(Item.Kind.BOOTS)),
            new AffixType(false, "of the Brute", Stat.STRENGTH, Modifier.Type.FLAT, 8, 12, "+%d to Strength", null),
            new AffixType(false, "of the Mongoose", Stat.DEXTERITY, Modifier.Type.FLAT, 8, 12, "+%d to Dexterity", null),
            new AffixType(false, "of the Pupil", Stat.INTELLIGENCE, Modifier.Type.FLAT, 8, 12, "+%d to Intelligence", null),
            new AffixType(false, "of the Whelpling", Stat.FIRE_RESISTANCE, Modifier.Type.FLAT, 6, 11, "+%d%% to Fire Resistance", union(ARMOUR, JEWELLERY)),
            new AffixType(false, "of the Inuit", Stat.COLD_RESISTANCE, Modifier.Type.FLAT, 6, 11, "+%d%% to Cold Resistance", union(ARMOUR, JEWELLERY)),
            new AffixType(false, "of the Cloud", Stat.LIGHTNING_RESISTANCE, Modifier.Type.FLAT, 6, 11, "+%d%% to Lightning Resistance", union(ARMOUR, JEWELLERY)),
            new AffixType(false, "of Skill", Stat.ATTACK_SPEED, Modifier.Type.INCREASED, 5, 7, "%d%% increased Attack Speed",
                    union(WEAPONS, EnumSet.of(Item.Kind.GLOVES))),
            new AffixType(false, "of Calm", Stat.ACCURACY, Modifier.Type.FLAT, 5, 15, "+%d to Accuracy Rating",
                    union(WEAPONS, EnumSet.of(Item.Kind.GLOVES, Item.Kind.HELMET, Item.Kind.RING, Item.Kind.AMULET))));

    private static final String[] RARE_FIRST = {"Grim", "Dread", "Storm", "Blood", "Corpse", "Doom", "Gale", "Kraken", "Rune", "Sol"};

    private final Random random;

    public ItemGenerator(Random random) {
        this.random = random;
    }

    // Chance that a random item is a gem.
    private static final double GEM_CHANCE = 0.25;
    // Socket colours of Strength gear (all bases so far): mostly red.
    private static final double RED_SOCKET = 0.7;
    private static final double GREEN_SOCKET = 0.15;
    private static final double LINK_CHANCE = 0.4;

    // The bases a random item is picked from: all but the currencies other than the Scroll of
    // Wisdom (currency drops come later; the list stays as it was before they were added).
    private static final List<ItemBase> DROP_BASES = dropBases();

    // A random item: sometimes a gem; else any base, 60% normal, 30% magic, 10% rare. This is
    // the drop path (chests, ground drops), so a magic or rare one comes unidentified.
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
        return make(base, rarity);
    }

    public static Item gem(GemType type) {
        for (ItemBase base : ItemBase.values()) {
            if (base.getGem() == type) {
                return new Item(base);
            }
        }
        throw new IllegalArgumentException("No base for " + type);
    }

    public Item make(ItemBase base, Rarity rarity) {
        Item item = makeWithoutSockets(base, rarity);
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

    private Item makeWithoutSockets(ItemBase base, Rarity rarity) {
        if (base.getGem() != null) {
            return new Item(base);
        }
        if (rarity == Rarity.NORMAL || !base.canHaveModifiers()) {
            return new Item(base);
        }
        int count = rarity.getMinModifiers() + random.nextInt(rarity.getMaxModifiers() - rarity.getMinModifiers() + 1);
        // At most 1 prefix and 1 suffix on a magic item, 3 and 3 on a rare (Rarity table
        // MaxPrefix, MaxSuffix).
        int prefixesLeft = rarity == Rarity.MAGIC ? 1 : 3;
        int suffixesLeft = prefixesLeft;
        List<AffixType> pool = poolFor(base);
        List<Item.Affix> affixes = new ArrayList<>();
        while (affixes.size() < count && !pool.isEmpty()) {
            AffixType type = pool.remove(random.nextInt(pool.size()));
            if (type.prefix() ? prefixesLeft == 0 : suffixesLeft == 0) {
                continue;
            }
            affixes.add(roll(type));
            if (type.prefix()) {
                prefixesLeft--;
            } else {
                suffixesLeft--;
            }
        }
        // Prefixes are listed first in the tooltip, as in the game.
        affixes.sort((a, b) -> Boolean.compare(b.prefix(), a.prefix()));
        String name = rarity == Rarity.RARE ? rareName(base) : magicName(base, affixes);
        return new Item(base, rarity, name, affixes);
    }

    // The modifiers that can roll on a base.
    private static List<AffixType> poolFor(ItemBase base) {
        List<AffixType> pool = new ArrayList<>();
        for (AffixType type : AFFIXES) {
            if (type.kinds() == null || type.kinds().contains(base.getKind())) {
                pool.add(type);
            }
        }
        return pool;
    }

    private Item.Affix roll(AffixType type) {
        int value = type.min() + random.nextInt(type.max() - type.min() + 1);
        return new Item.Affix(new Modifier(type.stat(), type.type(), value, "item"),
                String.format(type.text(), value), type.prefix(), type.name());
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
                boolean hasPrefix = item.getAffixes().get(0).prefix();
                List<AffixType> pool = new ArrayList<>();
                for (AffixType type : poolFor(base)) {
                    if (type.prefix() != hasPrefix) {
                        pool.add(type);
                    }
                }
                List<Item.Affix> affixes = new ArrayList<>(item.getAffixes());
                affixes.add(roll(pool.get(random.nextInt(pool.size()))));
                affixes.sort((a, b) -> Boolean.compare(b.prefix(), a.prefix()));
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
        boolean hasPrefix = item.getAffixes().get(0).prefix();
        for (AffixType type : poolFor(item.getBase())) {
            if (type.prefix() != hasPrefix) {
                return true;
            }
        }
        return false;
    }

    // New modifiers and name for the rarity, through the same path as a random item.
    private void reroll(Item item, Rarity rarity) {
        Item fresh = makeWithoutSockets(item.getBase(), rarity);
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

    private String rareName(ItemBase base) {
        String[] second = switch (base.getKind()) {
            case HELMET -> new String[]{"Crown", "Visor", "Brow"};
            case BODY_ARMOUR -> new String[]{"Shell", "Carapace", "Hide"};
            case GLOVES -> new String[]{"Grip", "Fist", "Clutch"};
            case BOOTS -> new String[]{"Track", "Stride", "Spur"};
            case BELT -> new String[]{"Cord", "Lash", "Bind"};
            case AMULET -> new String[]{"Charm", "Talisman", "Locket"};
            case RING -> new String[]{"Loop", "Band", "Circle"};
            case SHIELD -> new String[]{"Bulwark", "Ward", "Guard"};
            default -> new String[]{"Bane", "Crack", "Mangler"};
        };
        return RARE_FIRST[random.nextInt(RARE_FIRST.length)] + " " + second[random.nextInt(second.length)];
    }

    @SafeVarargs
    private static Set<Item.Kind> union(Set<Item.Kind>... sets) {
        Set<Item.Kind> all = EnumSet.noneOf(Item.Kind.class);
        for (Set<Item.Kind> set : sets) {
            all.addAll(set);
        }
        return all;
    }
}
