package Exile;

import java.util.ArrayList;
import java.util.List;

// The player's bag: a grid of cells (12 x 5, as in PoE). Each item covers a rectangle of
// cells given by its size, and no two items overlap.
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

    // True if the item fits there: inside the grid and on free cells (ignore: an item
    // that doesn't count, e.g. one about to be swapped out).
    public boolean fits(Item item, int column, int row, Item ignore) {
        if (column < 0 || row < 0 || column + item.getWidth() > COLUMNS || row + item.getHeight() > ROWS) {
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
    // column by column). False if the bag is full.
    public boolean add(Item item) {
        for (int column = 0; column < COLUMNS; column++) {
            for (int row = 0; row < ROWS; row++) {
                if (place(item, column, row)) {
                    return true;
                }
            }
        }
        return false;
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
