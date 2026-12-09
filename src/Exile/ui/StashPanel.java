package Exile.ui;

import Exile.world.Container;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.Stash;
import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;

// The stash window (TODO D10), opened by a click on the stash chest in town: a window of the UI
// kit with the stash's plain backing (StashTabBackingPieceTop / Middle / Bottom), "Stash" on its
// title plate and the close button, docked to the left edge from the top, the inventory open on
// the right. One tab (its tab "1" under the title) holding a 12 x 12 grid of the bag's cells
// (InventoryPanel.cellSize, the bag's InventorySquare look), framed by a thin bronze line. The
// window is only as tall as its title, tab and grid, so the life globe and the flasks under it
// stay in view (as beside the vendor window).
// Items move by the bag's rules: a click picks an item up onto the cursor; a click with an item
// on the cursor puts it down (one item in the way is swapped onto the cursor, two refuse, a
// stack on a stack of its kind fills it); Shift + click takes one off a stack; Ctrl + click sends
// an item between the bag and the stash's first free spot (nothing moves when there is no room).
// Items taken off an equipment slot may be put in too. Closing (Escape, the X, walking away,
// closing the inventory) closes the inventory with it; the items stay in the stash (Stash), and
// an item left on the cursor goes back to the bag (else the stash, else it falls at the feet).
// Another window opening on the left (character, world) closes only the stash window.
// A click anywhere on the open window is its own: it never walks the player.
public class StashPanel extends UiPanel {
    // The project's side-panel scale (the NPC and vendor windows, 0.68) on the backing's
    // width: StashTabBackingPiece* are 997 atlas pixels wide (UI atlas InGame/13.dds).
    public static final double PANEL_SCALE = 0.68;
    private static final int BACKING_WIDTH = 997;
    public static final int WIDTH = (int) Math.round(BACKING_WIDTH * PANEL_SCALE);
    public static final int COLUMNS = Stash.COLUMNS;
    public static final int ROWS = Stash.ROWS;
    // The tab under the title: the vendor window's tab pieces (BuySellTabActive Left / Middle /
    // Right, 83 x 61 atlas pixels each, InGame/15-16.dds; the atlas has no plain stash tab piece)
    // at the panel's scale, with the tab's name. "1" is a placeholder: tab names are out of scope
    // and the game's default name is unverified.
    private static final String TAB_ART = "poe/ui/npc/BuySellTabActive";
    private static final String TAB_NAME = "1";
    private static final int TAB_TEXT_SIZE = 24;
    private static final Color TAB_TEXT = new Color(240, 226, 196);
    private static final int TAB_HEIGHT = (int) Math.round(61 * PANEL_SCALE);
    // Gaps under the title bar, between the tab and the grid, and under the grid.
    private static final int TAB_GAP = 4;
    private static final int GRID_GAP = 6;
    private static final int BOTTOM_GAP = 26;
    private static final int GRID_SIDE = (int) Math.round(ROWS * InventoryPanel.cellSize());
    // Title bar, tab, grid (with its 2 px rim each side) and the backing's bottom edge: about
    // 800 px, ending above the life globe (its text starts near y 840).
    public static final int HEIGHT = titleBarHeight(WIDTH) + TAB_GAP + TAB_HEIGHT + GRID_GAP + GRID_SIDE + 4
            + BOTTOM_GAP;

    private static final Color CAN_PLACE = new Color(60, 200, 80, 70);
    private static final Color CANNOT_PLACE = new Color(220, 50, 40, 80);
    private static final Color HOVER = new Color(255, 255, 255, 30);
    // The thin line around the grid (the bronze of the kit's insets) and the dark under it.
    private static final Color GRID_RIM = new Color(132, 98, 52);
    private static final Color GRID_BACK = new Color(12, 12, 14);
    public static final String NO_ROOM_IN_STASH = "no room in the stash";
    public static final String NO_ROOM_IN_BAG = "no room in the inventory";

    private static BufferedImage grid;
    private static BufferedImage tab;

    private final Stash stash;
    private final Inventory bag;
    private final InventoryPanel inventoryPanel;
    // Where an item left on the cursor goes when the bag and the stash have no room for it.
    private final java.util.function.Consumer<Item> overflow;
    // The chest it was opened from (walking too far from it closes the window), or null.
    private Container chest;
    // Ctrl held: a click moves an item straight between the bag and the stash.
    private boolean moveKeyHeld;
    // Shift held: a click on a stack takes one off it.
    private boolean splitKeyHeld;
    // What the last move did (the scenarios read it).
    private boolean lastRefused;
    private String lastRefusal = "";
    private String lastMove = "";

    public StashPanel(Stash stash, Inventory bag, InventoryPanel inventoryPanel, java.util.function.Consumer<Item> overflow) {
        super("Stash", WIDTH, HEIGHT, 0, 0, true, false);
        this.stash = stash;
        this.bag = bag;
        this.inventoryPanel = inventoryPanel;
        this.overflow = overflow;
        gridPicture();
        tabPicture();
    }

    @Override
    public String describe() {
        return "stash window";
    }

    // Opens the window (the inventory beside it is the zone's to open).
    public void open(Container from) {
        chest = from;
        if (!isOpen()) {
            toggle();
        }
    }

    // Closes the window and the inventory beside it; an item on the cursor is put away first.
    @Override
    public void close() {
        if (!isOpen()) {
            return;
        }
        closeAlone();
        putAwayHeld();
        inventoryPanel.close();
    }

    // Closes only the stash window (another window takes the left side): the inventory stays.
    public void closeAlone() {
        if (!isOpen()) {
            return;
        }
        super.close();
        chest = null;
    }

    // The item on the cursor back to the bag (where it came from, or anywhere), else into the
    // stash, else at the player's feet: nothing is left held behind a closed inventory.
    private void putAwayHeld() {
        if (inventoryPanel.getHeld() == null) {
            return;
        }
        inventoryPanel.returnHeld();
        Item held = inventoryPanel.getHeld();
        if (held == null) {
            return;
        }
        inventoryPanel.takeHeld();
        if (!stash.add(held)) {
            overflow.accept(held);
        }
    }

    public Container getChest() {
        return chest;
    }

    public Stash getStash() {
        return stash;
    }

    public void setMoveKeyHeld(boolean held) {
        moveKeyHeld = held;
    }

    public void setSplitKeyHeld(boolean held) {
        splitKeyHeld = held;
    }

    public boolean wasLastRefused() {
        return lastRefused;
    }

    public String getLastRefusal() {
        return lastRefusal;
    }

    // A new left press. Ctrl + click on a bag item (the inventory beside) sends it to the stash;
    // on the grid: Ctrl + click sends the item back to the bag, a plain click picks up or puts
    // down; the rest goes to the title bar and the close button. True if the window took it.
    @Override
    public boolean press(int x, int y, long time) {
        if (!isOpen()) {
            return false;
        }
        if (moveKeyHeld && inventoryPanel.getHeld() == null) {
            Inventory.Placed inBag = inventoryPanel.placedAt(x, y);
            if (inBag != null) {
                storeFromBag(inBag.item());
                return true;
            }
        }
        if (isOverGrid(x, y)) {
            clickGrid(x, y);
            return true;
        }
        return super.press(x, y, time);
    }

    // Ctrl + click on a bag item: into the stash's first free spot (a stack first fills the
    // stacks of its kind there). With no room it stays where it was.
    public boolean storeFromBag(Item item) {
        return move(item, bag, stash, NO_ROOM_IN_STASH, "stored");
    }

    // Ctrl + click on a stash item: into the bag's first free spot, if it has room.
    public boolean takeToBag(Item item) {
        return move(item, stash, bag, NO_ROOM_IN_BAG, "taken to the bag");
    }

    private boolean move(Item item, Inventory from, Inventory to, String noRoom, String what) {
        Inventory.Placed placed = placedIn(from, item);
        if (placed == null) {
            return false;
        }
        int stackBefore = item.getStackSize();
        from.remove(item);
        if (!to.add(item)) {
            // A stack that partly fitted on the stacks there keeps the rest, in its cell.
            from.place(item, placed.column(), placed.row());
            return refuse(item, noRoom + (item.getStackSize() < stackBefore ? " (part of the stack moved)" : ""));
        }
        changed(item.getShownName() + " " + what + " (Ctrl + click)");
        return true;
    }

    // A click on the grid: with an empty cursor the item under it comes onto the cursor (Ctrl:
    // it goes to the bag; Shift: one comes off a stack); with an item on the cursor it is put
    // down there (filling a stack of its kind, or swapping with the one item in the way), or
    // refused and kept on the cursor.
    private void clickGrid(int x, int y) {
        Item held = inventoryPanel.getHeld();
        Inventory.Placed under = stash.at(columnAt(x), rowAt(y));
        if (held == null) {
            if (under == null) {
                return;
            }
            if (moveKeyHeld) {
                takeToBag(under.item());
                return;
            }
            if (splitKeyHeld && under.item().getStackSize() >= 2) {
                under.item().setStackSize(under.item().getStackSize() - 1);
                inventoryPanel.hold(new Item(under.item().getBase()));
                changed("took one " + under.item().getShownName() + " off its stack");
                return;
            }
            stash.remove(under.item());
            inventoryPanel.hold(under.item());
            changed("picked up " + under.item().getShownName() + " from (" + under.column() + "," + under.row() + ")");
            return;
        }
        Point cell = targetCell(held, x, y);
        List<Inventory.Placed> inTheWay = stash.overlapping(held, cell.x, cell.y);
        // A stack dropped on a stack of the same kind fills it; what doesn't fit stays held.
        if (inTheWay.size() == 1 && inTheWay.get(0).item().stacksWith(held)) {
            if (inTheWay.get(0).item().isFullStack()) {
                refuse(held, "the stack there is full");
                return;
            }
            stash.merge(inTheWay.get(0), held);
            if (held.getStackSize() == 0) {
                inventoryPanel.takeHeld();
            }
            changed("stacked " + held.getShownName());
            return;
        }
        Item swapped = inTheWay.size() == 1 ? inTheWay.get(0).item() : null;
        if (!stash.fits(held, cell.x, cell.y, swapped)) {
            refuse(held, inTheWay.size() > 1 ? inTheWay.size() + " items in the way" : "does not fit there");
            return;
        }
        if (swapped != null) {
            stash.remove(swapped);
        }
        inventoryPanel.takeHeld();
        stash.place(held, cell.x, cell.y);
        stash.joinFullStack(new Inventory.Placed(held, cell.x, cell.y));
        if (swapped != null) {
            inventoryPanel.hold(swapped);
        }
        changed("put " + held.getShownName() + " at (" + cell.x + "," + cell.y + ")"
                + (swapped == null ? "" : ", " + swapped.getShownName() + " swapped onto the cursor"));
    }

    // One console line per refused move; the item stays where it was (or on the cursor).
    private boolean refuse(Item item, String why) {
        lastRefused = true;
        lastRefusal = why;
        System.out.println("Stash: " + item.getShownName() + " not moved: " + why);
        return false;
    }

    // A move that worked: the last refusal is forgotten (what it did is kept for the scenarios).
    private void changed(String what) {
        lastRefused = false;
        lastRefusal = "";
        lastMove = what;
    }

    public String getLastMove() {
        return lastMove;
    }

    private static Inventory.Placed placedIn(Inventory grid, Item item) {
        for (Inventory.Placed placed : grid.getItems()) {
            if (placed.item() == item) {
                return placed;
            }
        }
        return null;
    }

    // The stash item under a screen point (for its tooltip), or null.
    public Item itemAt(int x, int y) {
        if (!isOpen() || inventoryPanel.getHeld() != null || !isOverGrid(x, y)) {
            return null;
        }
        Inventory.Placed placed = stash.at(columnAt(x), rowAt(y));
        return placed == null ? null : placed.item();
    }

    // Where the bottom of the tooltip of the stash item under the cursor goes: above its cells.
    public int tooltipBottom(int mouseX, int mouseY) {
        if (isOverGrid(mouseX, mouseY)) {
            Inventory.Placed placed = stash.at(columnAt(mouseX), rowAt(mouseY));
            if (placed != null) {
                return Math.min(mouseY, cellY(placed.row()));
            }
        }
        return mouseY;
    }

    // The middle of a grid cell on the screen (for scripted clicks).
    public Point cellCentre(int column, int row) {
        return new Point((cellX(column) + cellX(column + 1)) / 2, (cellY(row) + cellY(row + 1)) / 2);
    }

    // The middle of the cells an item of that size covers with its top left cell there.
    public Point placeCentre(Item item, int column, int row) {
        return new Point((cellX(column) + cellX(column + item.getWidth())) / 2,
                (cellY(row) + cellY(row + item.getHeight())) / 2);
    }

    // The grid on the screen.
    public Rectangle gridBounds() {
        return new Rectangle(cellX(0), cellY(0), cellX(COLUMNS) - cellX(0), cellY(ROWS) - cellY(0));
    }

    public Rectangle bounds() {
        return new Rectangle(left, top, getWidth(), getHeight());
    }

    // The grid's cells and items over the backing; the placement or hover highlight on top.
    @Override
    protected void drawUnderControls(Canvas canvas, int mouseX, int mouseY) {
        canvas.drawImage(tab, left + gridOffsetX() - 2, top + tabTop());
        canvas.drawImage(grid, left + gridOffsetX() - 2, top + gridOffsetY() - 2);
        for (Inventory.Placed placed : stash.getItems()) {
            Item item = placed.item();
            inventoryPanel.drawItem(canvas, item, cellX(placed.column()), cellY(placed.row()),
                    cellX(placed.column() + item.getWidth()) - cellX(placed.column()),
                    cellY(placed.row() + item.getHeight()) - cellY(placed.row()));
        }
        drawPlacement(canvas, mouseX, mouseY);
    }

    // Where the held item would go (green: it can, red: it can't); with an empty cursor the
    // cells under the mouse: the hovered item's, or the free cell (as the bag shows them).
    private void drawPlacement(Canvas canvas, int mouseX, int mouseY) {
        if (!isOverGrid(mouseX, mouseY)) {
            return;
        }
        Item held = inventoryPanel.getHeld();
        if (held != null) {
            Point cell = targetCell(held, mouseX, mouseY);
            List<Inventory.Placed> inTheWay = stash.overlapping(held, cell.x, cell.y);
            boolean ok = stash.fits(held, cell.x, cell.y, inTheWay.size() == 1 ? inTheWay.get(0).item() : null)
                    && !(inTheWay.size() == 1 && inTheWay.get(0).item().stacksWith(held)
                    && inTheWay.get(0).item().isFullStack());
            fillCells(canvas, cell.x, cell.y, held.getWidth(), held.getHeight(), ok ? CAN_PLACE : CANNOT_PLACE);
            return;
        }
        Inventory.Placed under = stash.at(columnAt(mouseX), rowAt(mouseY));
        if (under != null) {
            fillCells(canvas, under.column(), under.row(), under.item().getWidth(), under.item().getHeight(), HOVER);
        } else {
            fillCells(canvas, columnAt(mouseX), rowAt(mouseY), 1, 1, HOVER);
        }
    }

    private void fillCells(Canvas canvas, int column, int row, int width, int height, Color colour) {
        canvas.drawRectangle(cellX(column), cellY(row), cellX(column + width) - cellX(column),
                cellY(row + height) - cellY(row), colour);
    }

    // The grid's place on the window: centred across, under the title bar and the tab room.
    private static int gridOffsetX() {
        return (int) Math.round((WIDTH - COLUMNS * InventoryPanel.cellSize()) / 2);
    }

    // Under the title bar and the tab (plus the grid's 2 px rim).
    private static int gridOffsetY() {
        return tabTop() + TAB_HEIGHT + GRID_GAP + 2;
    }

    private static int tabTop() {
        return titleBarHeight(WIDTH) + TAB_GAP;
    }

    // The tab on the screen (left-aligned with the grid's rim).
    public Rectangle tabBounds() {
        return new Rectangle(left + gridOffsetX() - 2, top + tabTop(), tab.getWidth(), tab.getHeight());
    }

    private int cellX(int column) {
        return left + gridOffsetX() + (int) Math.round(column * InventoryPanel.cellSize());
    }

    private int cellY(int row) {
        return top + gridOffsetY() + (int) Math.round(row * InventoryPanel.cellSize());
    }

    private boolean isOverGrid(int x, int y) {
        return isOpen() && x >= cellX(0) && x < cellX(COLUMNS) && y >= cellY(0) && y < cellY(ROWS);
    }

    private int columnAt(int x) {
        return Math.max(0, Math.min(COLUMNS - 1, (int) ((x - cellX(0)) / InventoryPanel.cellSize())));
    }

    private int rowAt(int y) {
        return Math.max(0, Math.min(ROWS - 1, (int) ((y - cellY(0)) / InventoryPanel.cellSize())));
    }

    // Top-left cell for an item held centred on the cursor, kept inside the grid (as the bag).
    private Point targetCell(Item item, int mouseX, int mouseY) {
        double column = (mouseX - cellX(0)) / InventoryPanel.cellSize() - item.getWidth() / 2.0;
        double row = (mouseY - cellY(0)) / InventoryPanel.cellSize() - item.getHeight() / 2.0;
        int c = (int) Math.round(column);
        int r = (int) Math.round(row);
        return new Point(Math.max(0, Math.min(COLUMNS - item.getWidth(), c)),
                Math.max(0, Math.min(ROWS - item.getHeight(), r)));
    }

    // The open tab: left end, middle, right end (scaled once), its name centred, made once.
    private static synchronized void tabPicture() {
        if (tab != null) {
            return;
        }
        BufferedImage[] pieces = new BufferedImage[3];
        String[] parts = {"Left", "Middle", "Right"};
        for (int i = 0; i < 3; i++) {
            BufferedImage image = ImageLoader.load(TAB_ART + parts[i] + ".png");
            pieces[i] = ImageLoader.scaled(image, (int) Math.round(image.getWidth() * PANEL_SCALE), TAB_HEIGHT);
        }
        UiPanel.countPicture();
        int width = pieces[0].getWidth() + pieces[2].getWidth();
        BufferedImage picture = ImageLoader.createCompatibleImage(width, TAB_HEIGHT, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        UiPanel.drawRow(canvas, pieces, 0, 0, width);
        canvas.setFontSize(TAB_TEXT_SIZE);
        FontMetrics font = graphics.getFontMetrics();
        int baseline = (TAB_HEIGHT - font.getAscent() - font.getDescent()) / 2 + font.getAscent() + 2;
        UiText.drawShadowed(canvas, TAB_NAME, (width - canvas.getTextWidth(TAB_NAME)) / 2, baseline, TAB_TEXT);
        graphics.dispose();
        tab = picture;
    }

    // The 12 x 12 cells (the bag's InventorySquare) in their thin rim, made once.
    private static synchronized void gridPicture() {
        if (grid != null) {
            return;
        }
        double cell = InventoryPanel.cellSize();
        int side = (int) Math.round(COLUMNS * cell);
        int height = (int) Math.round(ROWS * cell);
        BufferedImage picture = ImageLoader.createCompatibleImage(side + 4, height + 4, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        graphics.setColor(GRID_BACK);
        graphics.fillRect(2, 2, side, height);
        BufferedImage square = InventoryPanel.load("InventorySquare");
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                int x = 2 + (int) Math.round(column * cell);
                int y = 2 + (int) Math.round(row * cell);
                int nextX = 2 + (int) Math.round((column + 1) * cell);
                int nextY = 2 + (int) Math.round((row + 1) * cell);
                graphics.drawImage(square, x, y, nextX - x, nextY - y, null);
            }
        }
        graphics.setColor(GRID_RIM);
        graphics.drawRect(0, 0, side + 3, height + 3);
        graphics.dispose();
        UiPanel.countPicture();
        grid = picture;
    }
}
