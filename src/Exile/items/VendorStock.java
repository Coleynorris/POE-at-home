package Exile.items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;

// Tarkleigh's stock (spec 045, the shop A1_Weapons: weapons and armour): a 12 x 11 grid of
// normal items, made once per character and kept while the game runs. The project's rule (the
// real shop's rolls are not in the tables, unverified): every weapon, shield and armour base of
// item_bases.txt (BaseData) with DropLevel at most the character's level + 2, not marked
// not_for_sale and not a Royale copy, shuffled with a seed taken from the character, cut at 24,
// placed top to bottom and left to right in their own sizes. A base the game can't build yet
// (no picture: data only) is left out and named in the log.
// A vendor never runs out: an item bought leaves a new one of its base in its place.
public class VendorStock {
    // The real window's grid: 12 columns, 11 rows (tarkleigh_shop.png, spec 116).
    public static final int COLUMNS = 12;
    public static final int ROWS = 11;
    public static final int SIZE = 24;
    // How far above the character's level the stock reaches (unverified, see the top).
    public static final int LEVELS_ABOVE = 2;
    // T:baseitemtypes ItemClassesKey of what Tarkleigh sells (no jewellery, quivers, flasks or
    // gems: those are Nessa's).
    public static final Set<String> CLASSES = Set.of("One Hand Sword", "Thrusting One Hand Sword", "One Hand Axe",
            "One Hand Mace", "Dagger", "Rune Dagger", "Claw", "Sceptre", "Wand", "Bow", "Staff", "Warstaff",
            "Two Hand Sword", "Two Hand Axe", "Two Hand Mace", "Shield", "Body Armour", "Helmet", "Gloves", "Boots");

    private final Inventory grid = new Inventory(COLUMNS, ROWS);
    private final ItemGenerator generator;
    private final int highestLevel;
    private final List<String> leftOut = new ArrayList<>();

    // The stock for a character of this level; seed: taken from the character.
    public VendorStock(int characterLevel, long seed) {
        Random random = new Random(seed);
        generator = new ItemGenerator(random);
        highestLevel = characterLevel + LEVELS_ABOVE;
        List<ItemBase> bases = new ArrayList<>();
        for (BaseData data : BaseData.all()) {
            if (!CLASSES.contains(data.itemClass()) || data.dropLevel() > highestLevel
                    || data.tags().contains("not_for_sale") || data.id().contains("Royale")) {
                continue;
            }
            ItemBase base = ItemBase.ofBaseId(data.id());
            if (base == null) {
                leftOut.add(data.name());
            } else {
                bases.add(base);
            }
        }
        Collections.shuffle(bases, random);
        for (ItemBase base : bases.subList(0, Math.min(SIZE, bases.size()))) {
            Item item = generator.make(base, Rarity.NORMAL);
            if (!placeFirstFree(item)) {
                leftOut.add(base.getDisplayName() + " (no room)");
            }
        }
        System.out.println("Vendor stock: " + grid.getItems().size() + " items up to DropLevel " + highestLevel
                + (leftOut.isEmpty() ? "" : ", left out (not built yet): " + leftOut));
    }

    // Top to bottom, then left to right, as the real window stacks its items in columns
    // (tarkleigh_shop.png): the first cell where the item fits. Filling rows first left a hole
    // too small for the last item in 12 x 11 for some characters (spec 116 unit test).
    private boolean placeFirstFree(Item item) {
        for (int column = 0; column + item.getWidth() <= COLUMNS; column++) {
            for (int row = 0; row + item.getHeight() <= ROWS; row++) {
                if (grid.fits(item, column, row, null)) {
                    return grid.place(item, column, row);
                }
            }
        }
        return false;
    }

    public Inventory getGrid() {
        return grid;
    }

    public List<Inventory.Placed> getItems() {
        return grid.getItems();
    }

    // The highest DropLevel the stock may hold (the character's level when it was made + 2).
    public int getHighestLevel() {
        return highestLevel;
    }

    // Bases the rule takes that the game can't build yet.
    public List<String> getLeftOut() {
        return leftOut;
    }

    // An item was bought: a new one of its base (normal, its own sockets) takes its cell.
    public void restock(Inventory.Placed sold) {
        grid.remove(sold.item());
        grid.place(generator.make(sold.item().getBase(), Rarity.NORMAL), sold.column(), sold.row());
    }
}
