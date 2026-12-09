package Exile.items;

import java.util.ArrayList;
import java.util.List;

// The player's bag: a grid of cells (12 x 5, as in PoE). Each item covers a rectangle of
// cells given by its size, and no two items overlap. Other grids with the same rules (the
// stash, the vendor's grid) are made with their own size.
public class Inventory {
    public static final int COLUMNS = 12;
    public static final int ROWS = 5;

    // An item and the cell of its top-left corner.
    public record Placed(Item item, int column, int row) {
        public boolean covers(int c, int r) {
            return c >= column && c < column + item.getWidth() && r >= row && r < row + item.getHeight();
        }
    }

    private final List<Placed> items = new ArrayList<>();
    private final int columns;
    private final int rows;

    // A grid of the bag's size.
    public Inventory() {
        this(COLUMNS, ROWS);
    }

    public Inventory(int columns, int rows) {
        this.columns = columns;
        this.rows = rows;
    }

    public int getColumns() {
        return columns;
    }

    public int getRows() {
        return rows;
    }

    // True if the item fits there: inside the grid and on free cells (ignore: an item
    // that doesn't count, e.g. one about to be swapped out).
    public boolean fits(Item item, int column, int row, Item ignore) {
        if (column < 0 || row < 0 || column + item.getWidth() > columns || row + item.getHeight() > rows) {
            return false;
        }
        for (Placed placed : items) {
            if (placed.item() != ignore && overlaps(placed, item, column, row)) {
                return false;
            }
        }
        return true;
    }

    // Puts the item there if it fits.
    public boolean place(Item item, int column, int row) {
        if (!fits(item, column, row, null)) {
            return false;
        }
        items.add(new Placed(item, column, row));
        return true;
    }

    // Puts the item in the first free spot (top to bottom, left to right as in PoE:
    // column by column). Currency first fills the stacks of its kind that are not full,
    // then starts a new stack. False if the bag is full (a stack that only partly fitted
    // keeps the rest).
    public boolean add(Item item) {
        if (item.getBase().isCurrency()) {
            for (Placed placed : new ArrayList<>(items)) {
                if (placed.item().stacksWith(item) && !placed.item().isFullStack()) {
                    placed.item().takeFrom(item);
                    joinFullStack(placed);
                    if (item.getStackSize() == 0) {
                        return true;
                    }
                }
            }
        }
        for (int column = 0; column < columns; column++) {
            for (int row = 0; row < rows; row++) {
                if (place(item, column, row)) {
                    joinFullStack(new Placed(item, column, row));
                    return true;
                }
            }
        }
        return false;
    }

    // Moves as many as fit from a stack (e.g. on the cursor) onto the stack in the bag;
    // shards that make a full stack join into their item. Returns how many moved.
    public int merge(Placed into, Item from) {
        int moved = into.item().takeFrom(from);
        joinFullStack(into);
        return moved;
    }

    // A full stack of shards or fragments (CurrencyItems FullStack_BaseItemTypesKey) becomes
    // one of its currency: added to a stack of it that is not full, else in the same cell.
    public void joinFullStack(Placed placed) {
        Item shards = placed.item();
        ItemBase full = shards.getBase().getFullStackBase();
        if (full == null || !shards.isFullStack() || !items.contains(placed)) {
            return;
        }
        shards.setStackSize(0);
        remove(shards);
        Item made = new Item(full);
        for (Placed other : items) {
            if (other.item().stacksWith(made) && !other.item().isFullStack()) {
                other.item().takeFrom(made);
                return;
            }
        }
        if (!place(made, placed.column(), placed.row())) {
            add(made);
        }
    }

    // How many of a currency the bag holds, over all its stacks.
    public int count(ItemBase base) {
        int total = 0;
        for (Placed placed : items) {
            if (placed.item().getBase() == base) {
                total += placed.item().getStackSize();
            }
        }
        return total;
    }

    // The sizes of the stacks of a currency, in the bag's order.
    public List<Integer> stackSizes(ItemBase base) {
        List<Integer> sizes = new ArrayList<>();
        for (Placed placed : items) {
            if (placed.item().getBase() == base) {
                sizes.add(placed.item().getStackSize());
            }
        }
        return sizes;
    }

    public void remove(Item item) {
        items.removeIf(placed -> placed.item() == item);
    }

    // The item covering a cell, or null.
    public Placed at(int column, int row) {
        for (Placed placed : items) {
            if (placed.covers(column, row)) {
                return placed;
            }
        }
        return null;
    }

    // The items an item placed there would overlap.
    public List<Placed> overlapping(Item item, int column, int row) {
        List<Placed> found = new ArrayList<>();
        for (Placed placed : items) {
            if (overlaps(placed, item, column, row)) {
                found.add(placed);
            }
        }
        return found;
    }

    public List<Placed> getItems() {
        return items;
    }

    private static boolean overlaps(Placed placed, Item item, int column, int row) {
        return column < placed.column() + placed.item().getWidth() && placed.column() < column + item.getWidth()
                && row < placed.row() + placed.item().getHeight() && placed.row() < row + item.getHeight();
    }
}
