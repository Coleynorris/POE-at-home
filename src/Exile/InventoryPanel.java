package Exile;

import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;

// The inventory screen (I), built from the game's own panel pictures: title bar,
// equipment slots, the 12 x 5 bag grid and the panel's bottom. As in the game it takes
// the right side of the screen from top to bottom, stays there, and closes with the
// golden X at the top right. The static picture is put together once.
// Mouse, as in PoE: a click picks an item up onto the cursor; a click puts it down in the
// bag or in an equipment slot that takes it (swapping with the one item in the way).
// A double click equips an item from the bag in the right slot, or sends an equipped
// item back to the bag.
public class InventoryPanel extends Window {
    private static final String ART = "poe/ui/inventory/";
    // Layout in picture pixels (the panel is 969 wide).
    private static final int WIDTH = 969;
    private static final int TITLE_HEIGHT = 123;
    private static final int UPPER_TOP = TITLE_HEIGHT;
    private static final int GRID_BLOCK_TOP = UPPER_TOP + 723;
    private static final int GRID_LEFT = 17;
    private static final int GRID_TOP = GRID_BLOCK_TOP + 14;
    private static final double CELL = 935.0 / Inventory.COLUMNS;
    private static final int GRID_BLOCK_BOTTOM = GRID_TOP + (int) Math.ceil(CELL * Inventory.ROWS) + 14;
    private static final int HEIGHT = GRID_BLOCK_BOTTOM + 315;
    // The whole panel fills the screen height, as in the game (about 0.68).
    public static final double INVENTORY_SCALE = (double) Config.GAME_HEIGHT / HEIGHT;
    // Centre of the gold plaque in the title bar (text baseline).
    private static final int TITLE_X = 484;
    private static final int TITLE_Y = 113;
    // Two clicks this close in time and place make a double click.
    private static final long DOUBLE_CLICK_MILLIS = 400;
    private static final int DOUBLE_CLICK_DISTANCE = 12;

    private static final Color GRID_BACK = new Color(12, 12, 14);
    private static final Color TITLE = new Color(60, 40, 20);
    private static final Color CAN_PLACE = new Color(60, 200, 80, 70);
    private static final Color CANNOT_PLACE = new Color(220, 50, 40, 80);
    private static final Color HOVER = new Color(255, 255, 255, 30);
    // Solid colours (cheaper to draw than see-through ones) close to the game's.
    private static final Color NORMAL_BACK = new Color(26, 26, 32);
    private static final Color MAGIC_BACK = new Color(26, 26, 64);
    private static final Color RARE_BACK = new Color(58, 52, 20);
    private static final int TEXT_SIZE = 28;

    private final Inventory inventory;
    private final Equipment equipment;
    // The title bar has see-through parts; the rest is solid, which draws much faster.
    private final BufferedImage title = buildTitle();
    private final BufferedImage body = buildBody();
    private Item held;
    // The last click, to recognise a double click, and where the held item came from.
    private long lastClickTime = -1;
    private int lastClickX;
    private int lastClickY;
    private Item lastPicked;
    private int pickedColumn = -1;
    private int pickedRow = -1;
    private EquipmentSlot pickedSlot;

    public InventoryPanel(Inventory inventory, Equipment equipment) {
        super((int) Math.round(WIDTH * INVENTORY_SCALE), Config.GAME_HEIGHT, (int) Math.round(TITLE_HEIGHT * INVENTORY_SCALE),
                Config.GAME_WIDTH - (int) Math.round(WIDTH * INVENTORY_SCALE), 0, INVENTORY_SCALE, false, true);
        this.inventory = inventory;
        this.equipment = equipment;
    }

    // The item on the cursor, or null.
    public Item getHeld() {
        return held;
    }

    // Takes the item off the cursor (e.g. to drop it on the ground).
    public Item takeHeld() {
        Item item = held;
        held = null;
        return item;
    }

    @Override
    protected boolean clickInside(int x, int y, long time) {
        boolean isDouble = time - lastClickTime <= DOUBLE_CLICK_MILLIS
                && Math.abs(x - lastClickX) <= DOUBLE_CLICK_DISTANCE && Math.abs(y - lastClickY) <= DOUBLE_CLICK_DISTANCE;
        lastClickTime = time;
        lastClickX = x;
        lastClickY = y;
        if (isDouble && held != null && held == lastPicked) {
            lastClickTime = -1;
            if (pickedSlot != null) {
                sendToBag();
            } else {
                autoEquip();
            }
            return true;
        }
        EquipmentSlot slot = slotAt(x, y);
        if (slot != null) {
            clickSlot(slot);
            return true;
        }
        if (isOverGrid(x, y)) {
            clickGrid(x, y);
            return true;
        }
        return contains(x, y);
    }

    private void clickSlot(EquipmentSlot slot) {
        if (held == null) {
            held = equipment.unequip(slot);
            remember(held, -1, -1, slot);
        } else if (equipment.canEquip(slot, held)) {
            held = equipment.equip(slot, held);
            remember(null, -1, -1, null);
        }
    }

    private void clickGrid(int x, int y) {
        if (held == null) {
            Inventory.Placed placed = inventory.at(columnAt(x), rowAt(y));
            if (placed != null) {
                inventory.remove(placed.item());
                held = placed.item();
                remember(held, placed.column(), placed.row(), null);
            }
            return;
        }
        Point cell = targetCell(held, x, y);
        List<Inventory.Placed> inTheWay = inventory.overlapping(held, cell.x, cell.y);
        if (!inventory.fits(held, cell.x, cell.y, inTheWay.size() == 1 ? inTheWay.get(0).item() : null)) {
            return;
        }
        Item swapped = inTheWay.isEmpty() ? null : inTheWay.get(0).item();
        if (swapped != null) {
            inventory.remove(swapped);
        }
        inventory.place(held, cell.x, cell.y);
        held = swapped;
        remember(null, -1, -1, null);
    }

    // Double click on an item in the bag: it goes to the slot that takes it, and what
    // was there goes back to the bag (where the item was, or anywhere it fits).
    private void autoEquip() {
        EquipmentSlot slot = equipment.bestSlotFor(held);
        if (slot == null) {
            putBackInBag(held);
            return;
        }
        Item old = equipment.equip(slot, held);
        held = null;
        if (old != null) {
            putBackInBag(old);
        }
        remember(null, -1, -1, null);
    }

    // Double click on an equipped item: back to the bag if there is room.
    private void sendToBag() {
        if (inventory.add(held)) {
            held = null;
        } else if (equipment.canEquip(pickedSlot, held)) {
            equipment.equip(pickedSlot, held);
            held = null;
        }
        remember(null, -1, -1, null);
    }

    // Puts an item in the bag where the held item came from, else anywhere; if the bag
    // is full it stays on the cursor.
    private void putBackInBag(Item item) {
        if ((pickedColumn >= 0 && inventory.place(item, pickedColumn, pickedRow)) || inventory.add(item)) {
            if (item == held) {
                held = null;
            }
        } else {
            held = item;
        }
    }

    private void remember(Item picked, int column, int row, EquipmentSlot slot) {
        lastPicked = picked;
        pickedColumn = column;
        pickedRow = row;
        pickedSlot = slot;
    }

    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!isOpen()) {
            return;
        }
        canvas.drawImage(title, left, top);
        canvas.drawImage(body, left, y(TITLE_HEIGHT));
        canvas.setFontSize(TEXT_SIZE);
        String name = "Inventory";
        canvas.drawString(x(TITLE_X) - canvas.getTextWidth(name) / 2, y(TITLE_Y), name, TITLE);
        drawCloseButton(canvas, mouseX, mouseY);

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = equipment.get(slot);
            if (item != null) {
                Rectangle frame = screenFrame(slot);
                drawItem(canvas, item, frame.x, frame.y, frame.width, frame.height);
            }
        }
        for (Inventory.Placed placed : inventory.getItems()) {
            drawItem(canvas, placed.item(), cellX(placed.column()), cellY(placed.row()),
                    cellX(placed.column() + placed.item().getWidth()) - cellX(placed.column()),
                    cellY(placed.row() + placed.item().getHeight()) - cellY(placed.row()));
        }
        drawPlacement(canvas, mouseX, mouseY);
    }

    // The item on the cursor; drawn last, above everything else on the screen.
    public void drawHeld(Canvas canvas, int mouseX, int mouseY) {
        if (held != null) {
            BufferedImage picture = ItemArt.of(held.getBase());
            canvas.drawImage(picture, mouseX - picture.getWidth() / 2, mouseY - picture.getHeight() / 2);
        }
    }

    // The item under the cursor (for its tooltip), or null.
    public Item itemAt(int mouseX, int mouseY) {
        if (!isOpen() || held != null) {
            return null;
        }
        EquipmentSlot slot = slotAt(mouseX, mouseY);
        if (slot != null) {
            return equipment.get(slot);
        }
        if (isOverGrid(mouseX, mouseY)) {
            Inventory.Placed placed = inventory.at(columnAt(mouseX), rowAt(mouseY));
            return placed == null ? null : placed.item();
        }
        return null;
    }

    // Where the held item would go (green: it can, red: it can't), or the cell under the cursor.
    private void drawPlacement(Canvas canvas, int mouseX, int mouseY) {
        EquipmentSlot slot = slotAt(mouseX, mouseY);
        if (slot != null) {
            if (held != null) {
                canvas.drawRectangle(screenFrame(slot), equipment.canEquip(slot, held) ? CAN_PLACE : CANNOT_PLACE);
            } else if (equipment.get(slot) == null) {
                canvas.drawRectangle(screenFrame(slot), HOVER);
            }
            return;
        }
        if (!isOverGrid(mouseX, mouseY)) {
            return;
        }
        if (held != null) {
            Point cell = targetCell(held, mouseX, mouseY);
            List<Inventory.Placed> inTheWay = inventory.overlapping(held, cell.x, cell.y);
            boolean ok = inventory.fits(held, cell.x, cell.y, inTheWay.size() == 1 ? inTheWay.get(0).item() : null);
            canvas.drawRectangle(cellX(cell.x), cellY(cell.y), cellX(cell.x + held.getWidth()) - cellX(cell.x),
                    cellY(cell.y + held.getHeight()) - cellY(cell.y), ok ? CAN_PLACE : CANNOT_PLACE);
        } else if (inventory.at(columnAt(mouseX), rowAt(mouseY)) == null) {
            int column = columnAt(mouseX);
            int row = rowAt(mouseY);
            canvas.drawRectangle(cellX(column), cellY(row), cellX(column + 1) - cellX(column),
                    cellY(row + 1) - cellY(row), HOVER);
        }
    }

    // An item in a cell area or slot frame: a background tinted by rarity, and its picture centred.
    private void drawItem(Canvas canvas, Item item, int x, int y, int width, int height) {
        Color back = switch (item.getRarity()) {
            case MAGIC -> MAGIC_BACK;
            case RARE -> RARE_BACK;
            default -> NORMAL_BACK;
        };
        canvas.drawRectangle(x + 1, y + 1, width - 2, height - 2, back);
        BufferedImage picture = ItemArt.of(item.getBase());
        canvas.drawImage(picture, x + (width - picture.getWidth()) / 2, y + (height - picture.getHeight()) / 2);
    }

    // Top-left cell for an item held centred on the cursor, kept inside the grid.
    private Point targetCell(Item item, int mouseX, int mouseY) {
        double column = (mouseX - x(GRID_LEFT)) / (CELL * INVENTORY_SCALE) - item.getWidth() / 2.0;
        double row = (mouseY - y(GRID_TOP)) / (CELL * INVENTORY_SCALE) - item.getHeight() / 2.0;
        int c = (int) Math.round(column);
        int r = (int) Math.round(row);
        return new Point(Math.max(0, Math.min(Inventory.COLUMNS - item.getWidth(), c)),
                Math.max(0, Math.min(Inventory.ROWS - item.getHeight(), r)));
    }

    private boolean isOverGrid(int x, int y) {
        return isOpen() && x >= cellX(0) && x < cellX(Inventory.COLUMNS) && y >= cellY(0) && y < cellY(Inventory.ROWS);
    }

    private EquipmentSlot slotAt(int x, int y) {
        if (!isOpen()) {
            return null;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (screenFrame(slot).contains(x, y)) {
                return slot;
            }
        }
        return null;
    }

    private Rectangle screenFrame(EquipmentSlot slot) {
        Rectangle frame = slot.getFrame();
        int fx = x(frame.x);
        int fy = y(UPPER_TOP + frame.y);
        return new Rectangle(fx, fy, x(frame.x + frame.width) - fx, y(UPPER_TOP + frame.y + frame.height) - fy);
    }

    private int columnAt(int x) {
        return Math.max(0, Math.min(Inventory.COLUMNS - 1, (int) ((x - x(GRID_LEFT)) / (CELL * INVENTORY_SCALE))));
    }

    private int rowAt(int y) {
        return Math.max(0, Math.min(Inventory.ROWS - 1, (int) ((y - y(GRID_TOP)) / (CELL * INVENTORY_SCALE))));
    }

    private int cellX(int column) {
        return x(GRID_LEFT + column * CELL);
    }

    private int cellY(int row) {
        return y(GRID_TOP + row * CELL);
    }

    private static BufferedImage buildTitle() {
        BufferedImage bar = load("PanelTitleBar");
        return ImageLoader.scaled(bar, (int) Math.round(WIDTH * INVENTORY_SCALE), (int) Math.round(TITLE_HEIGHT * INVENTORY_SCALE));
    }

    // Puts the rest of the panel together once, at full size, then scales it to 1080p.
    // Everything below the title bar is solid, so it becomes an opaque picture.
    private static BufferedImage buildBody() {
        int height = HEIGHT - TITLE_HEIGHT;
        BufferedImage full = ImageLoader.createCompatibleImage(WIDTH, height, Transparency.OPAQUE);
        Graphics2D g = full.createGraphics();
        g.translate(0, -TITLE_HEIGHT);
        g.setColor(GRID_BACK);
        g.fillRect(0, TITLE_HEIGHT, WIDTH, HEIGHT);
        g.drawImage(load("InventoryPanelUpperBackground"), 0, UPPER_TOP, null);
        BufferedImage square = load("InventorySquare");
        for (int row = 0; row < Inventory.ROWS; row++) {
            for (int column = 0; column < Inventory.COLUMNS; column++) {
                int cx = (int) Math.round(GRID_LEFT + column * CELL);
                int cy = (int) Math.round(GRID_TOP + row * CELL);
                int next = (int) Math.round(GRID_LEFT + (column + 1) * CELL);
                g.drawImage(square, cx, cy, next - cx, (int) Math.round(GRID_TOP + (row + 1) * CELL) - cy, null);
            }
        }
        g.drawImage(load("12x5_InventoryBorderTop"), GRID_LEFT, GRID_BLOCK_TOP, null);
        g.drawImage(load("12x5_InventoryBorderBottom"), GRID_LEFT, GRID_BLOCK_BOTTOM - 14, null);
        g.drawImage(load("12x5_InventoryBorderLeft"), GRID_LEFT - 16, GRID_BLOCK_TOP, null);
        g.drawImage(load("12x5_InventoryBorderRight"), GRID_LEFT + 935, GRID_BLOCK_TOP, null);
        g.drawImage(load("PanelBottom"), 0, GRID_BLOCK_BOTTOM, null);
        g.dispose();
        BufferedImage scaled = ImageLoader.createCompatibleImage((int) Math.round(WIDTH * INVENTORY_SCALE),
                (int) Math.round(height * INVENTORY_SCALE), Transparency.OPAQUE);
        Graphics2D sg = scaled.createGraphics();
        sg.drawImage(ImageLoader.scaled(full, scaled.getWidth(), scaled.getHeight()), 0, 0, null);
        sg.dispose();
        return scaled;
    }

    static BufferedImage load(String name) {
        return ImageLoader.load(ART + name + ".png");
    }
}
