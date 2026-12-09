package Exile.ui;

import Exile.items.BaseData;
import Exile.items.GoldPrices;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.actors.Npc;
import Exile.actors.Player;
import Exile.items.VendorStock;
import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;

// A vendor's purchase window (TODO D11, spec 045), opened by the "Purchase Items" row of
// Tarkleigh's list: the game's VendorBuy picture docked to the left edge, the inventory open on
// the right (as the sell window). The vendor's name sits on the VendorHeaderGeneric plaque over
// the top bar, the close cross at its right; under it "Select Items To Buy" and one "-1-" tab
// (the game has three; the others come later); then the stock, a 12 x 12 grid of the bag's cells
// (VendorStock); at the bottom the "Highlight Items" label and the search box (drawn only: the
// search comes later).
// A stocked item sits on blue cells when the character meets its level, on red ones when not
// (attributes come with E05); it can be bought either way. Its tooltip ends with its price
// ("Cost: 36 Gold", GoldPrices).
// Buying: a click on an item with enough gold takes the price and puts the item on the cursor
// (the player places it, as an item picked from the bag); Ctrl + click buys it straight into
// the bag's first free place. Short of gold, or (Ctrl) short of room, nothing changes and a red
// line says why for two seconds. The stock never runs out (VendorStock.restock).
// Closing (Escape, the X, walking away, closing the inventory) closes the inventory with it.
// A frameless panel of the UI kit: a click anywhere on it is its own (it never walks the player).
public class VendorBuyPanel extends UiPanel {
    public static final double PICTURE_SCALE = VendorSellPanel.PICTURE_SCALE;
    private static final String ART = "poe/ui/npc/";
    // Places on VendorBuy (1055 x 1098 atlas pixels, measured on 4x crops): the top bar from
    // row 12 to 75, the carved band under it from row 78 to 121, the dark field from column 50
    // to 1005 and row 122 to 1002, the plate under the frame from column 175 to 880, row 1010 to
    // 1080. The field is plain black, so the picture is drawn in three slices and only the
    // field's slice is stretched, to the height of 12 rows of the bag's cells (at 68 % the field
    // holds only 11: the real window shows 11 rows of slightly larger cells).
    private static final int BAR_TOP = 12;
    private static final int BAR_BOTTOM = 75;
    private static final int BAND_TOP = 78;
    private static final int FIELD_LEFT = 50;
    private static final int FIELD_RIGHT = 1005;
    private static final int FIELD_TOP = 122;
    private static final int FIELD_BOTTOM = 1002;
    private static final int PLATE_LEFT = 175;
    private static final int PLATE_RIGHT = 880;
    private static final int PLATE_TOP = 1010;
    private static final int PLATE_BOTTOM = 1080;
    private static final int CLOSE_RIGHT = 925;
    // The header plaque at this share of its atlas size (602 x 124): it covers the top bar's
    // middle and ends above the band, as the game's "Purchase" header sits on the bar.
    private static final double HEADER_SCALE = 0.45;
    // The plaque's dark middle on the header (atlas rows 30 to 100).
    private static final int HEADER_TEXT_TOP = 30;
    private static final int HEADER_TEXT_BOTTOM = 100;
    public static final int COLUMNS = VendorStock.COLUMNS;
    public static final int ROWS = VendorStock.ROWS;
    private static final int GRID_PAD = 4;
    private static final int LINE_LEFT = 8;
    private static final int TAB_HEIGHT = 28;
    private static final int TAB_GAP = 12;
    private static final int TAB_TEXT_SIZE = 18;
    private static final int SMALL_TEXT_SIZE = 20;
    private static final int SEARCH_WIDTH = 290;
    private static final int SEARCH_HEIGHT = 28;
    private static final int MESSAGE_MILLIS = 2000;
    private static final int MESSAGE_HEIGHT = 34;

    // The game's line colours: the band's words in the plaques' tan; the cells' blue and red
    // as in the user's screenshot (pale, so the item reads over them).
    private static final Color LINE_TEXT = new Color(176, 150, 104);
    private static final Color TAB_TEXT = new Color(240, 226, 196);
    private static final Color CAN_USE = new Color(18, 24, 66);
    private static final Color CANNOT_USE = new Color(84, 16, 16);
    private static final Color HOVER = new Color(255, 255, 255, 30);
    private static final Color SEARCH_FILL = new Color(8, 8, 8);
    private static final Color SEARCH_RIM = new Color(132, 98, 52);
    private static final Color REFUSED = new Color(230, 60, 50);
    private static final Color MESSAGE_BACK = new Color(0, 0, 0, 200);
    public static final String SELECT_TEXT = "Select Items To Buy";
    public static final String HIGHLIGHT_TEXT = "Highlight Items";
    public static final String TAB_LABEL = "-1-";
    public static final String NOT_ENOUGH_GOLD = "Not enough gold";
    public static final String NO_ROOM_TEXT = VendorSellPanel.NO_ROOM_TEXT;
    // The vendors with a purchase window: Tarkleigh (T:npcs Id; his shop is T:npcshopsets r0
    // A1_Weapons). Nessa's and Bestel's come later.
    public static final String TARKLEIGH = "Metadata/NPC/Act1/Tarkleigh";

    public static boolean hasShop(Npc npc) {
        return npc != null && TARKLEIGH.equals(npc.getId());
    }

    private static BufferedImage frame;

    private final Player player;
    private final Inventory bag;
    private final InventoryPanel inventoryPanel;
    private final VendorSellPanel.Tab tab;
    private final VendorSellPanel.CloseCross closeCross;
    private Npc vendor;
    private String vendorName = "";
    private VendorStock stock;
    // Ctrl held: a click buys straight into the bag.
    private boolean moveKeyHeld;
    // The red line of the last refused purchase and until when it shows (milliseconds).
    private String message = "";
    private long messageUntil;
    // What the last purchase did (the scenarios read it).
    private boolean lastRefused;
    private String lastRefusal = "";
    private Item lastBought;

    public VendorBuyPanel(Player player, InventoryPanel inventoryPanel) {
        super(picture().getWidth(), picture().getHeight(), 0, 0);
        this.player = player;
        this.bag = player.getInventory();
        this.inventoryPanel = inventoryPanel;
        BufferedImage[] pieces = VendorSellPanel.tabPieces(true, TAB_HEIGHT);
        int tabWidth = pieces[0].getWidth() + pieces[2].getWidth();
        tab = add(new VendorSellPanel.Tab(this, tabLeft(), gridOffsetY() - TAB_HEIGHT - 1, tabWidth, TAB_LABEL, pieces,
                TAB_TEXT, TAB_TEXT_SIZE));
        BufferedImage[] cross = VendorSellPanel.closeCrossLooks();
        int crossSize = scaled(cross[0].getWidth());
        closeCross = add(new VendorSellPanel.CloseCross(this, scaled(CLOSE_RIGHT) - crossSize,
                (scaled(BAR_TOP) + scaled(BAR_BOTTOM) - crossSize) / 2, crossSize, cross, this::close));
    }

    @Override
    public String describe() {
        return "vendor buy window";
    }

    // Opens the window on a vendor's stock (the inventory beside it is the zone's to open).
    public void open(Npc talker, VendorStock items) {
        vendor = talker;
        vendorName = talker == null ? "" : talker.getName();
        stock = items;
        message = "";
        if (!isOpen()) {
            toggle();
        }
        System.out.println("Vendor " + vendorName + ": purchase window opened, " + items.getItems().size()
                + " items in stock");
    }

    // Closes the window and the inventory beside it.
    @Override
    public void close() {
        if (!isOpen()) {
            return;
        }
        super.close();
        inventoryPanel.close();
        message = "";
        System.out.println("Vendor " + vendorName + ": purchase window closed");
        vendor = null;
    }

    public Npc getVendor() {
        return vendor;
    }

    public String getVendorName() {
        return vendorName;
    }

    public VendorStock getStock() {
        return stock;
    }

    public VendorSellPanel.Tab getTab() {
        return tab;
    }

    public void setMoveKeyHeld(boolean held) {
        moveKeyHeld = held;
    }

    public boolean wasLastRefused() {
        return lastRefused;
    }

    public String getLastRefusal() {
        return lastRefusal;
    }

    public Item getLastBought() {
        return lastBought;
    }

    // The red line showing now, or "".
    public String getMessage() {
        return isOpen() && System.currentTimeMillis() < messageUntil ? message : "";
    }

    // True when the character's level is below the item's (its cells are red).
    public boolean isRed(Item item) {
        BaseData data = item.getBase().getData();
        return data != null && player.getLevel() < data.dropLevel();
    }

    // A new left press: on the grid, a purchase; elsewhere on the window, its controls. True
    // if the window took it (anywhere on it).
    @Override
    public boolean press(int x, int y, long time) {
        if (!isOpen()) {
            return false;
        }
        if (isOverGrid(x, y)) {
            Inventory.Placed under = stock.getGrid().at(columnAt(x), rowAt(y));
            // With an item already on the cursor a click buys nothing (it stays held).
            if (under != null && inventoryPanel.getHeld() == null) {
                buy(under, moveKeyHeld);
            }
            return true;
        }
        return super.press(x, y, time);
    }

    // Buys a stocked item: onto the cursor, or (toBag) into the bag's first free place. False,
    // changing nothing, when the gold is short or (toBag) the bag is full.
    public boolean buy(Inventory.Placed placed, boolean toBag) {
        Item item = placed.item();
        int price = GoldPrices.priceOf(item);
        if (player.getGold() < price) {
            System.out.println("Vendor " + vendorName + ": " + player.getGold() + " gold, " + item.getShownName() + " costs "
                    + price);
            return refuse(item, NOT_ENOUGH_GOLD, "not enough gold");
        }
        if (toBag && !bag.add(item)) {
            return refuse(item, NO_ROOM_TEXT, "no room");
        }
        player.spendGold(price);
        if (!toBag) {
            inventoryPanel.hold(item);
        }
        stock.restock(placed);
        lastRefused = false;
        lastRefusal = "";
        lastBought = item;
        message = "";
        System.out.println("Vendor " + vendorName + ": bought " + item.getShownName() + " for " + price + " gold"
                + (toBag ? " into the bag" : " onto the cursor") + ", gold left " + player.getGold());
        return true;
    }

    private boolean refuse(Item item, String line, String why) {
        lastRefused = true;
        lastRefusal = why;
        message = line;
        messageUntil = System.currentTimeMillis() + MESSAGE_MILLIS;
        System.out.println("Vendor " + vendorName + ": purchase of " + item.getShownName() + " refused: " + why);
        return false;
    }

    // The stocked item under a screen point (for its tooltip), or null.
    public Item itemAt(int x, int y) {
        Inventory.Placed placed = placedAt(x, y);
        return placed == null ? null : placed.item();
    }

    public Inventory.Placed placedAt(int x, int y) {
        if (!isOpen() || stock == null || inventoryPanel.getHeld() != null || !isOverGrid(x, y)) {
            return null;
        }
        return stock.getGrid().at(columnAt(x), rowAt(y));
    }

    // Where a stocked item's tooltip ends: above the item's cells, so it doesn't hide it.
    public int tooltipBottom(int mouseX, int mouseY) {
        Inventory.Placed placed = placedAt(mouseX, mouseY);
        return placed == null ? mouseY : Math.min(mouseY, cellY(placed.row()));
    }

    // The middle of a stocked item on the screen (for scripted clicks).
    public Point itemCentre(Inventory.Placed placed) {
        Item item = placed.item();
        return new Point((cellX(placed.column()) + cellX(placed.column() + item.getWidth())) / 2,
                (cellY(placed.row()) + cellY(placed.row() + item.getHeight())) / 2);
    }

    public Rectangle gridBounds() {
        return new Rectangle(cellX(0), cellY(0), cellX(COLUMNS) - cellX(0), cellY(ROWS) - cellY(0));
    }

    public Point closeCrossCentre() {
        Rectangle bounds = closeCross.bounds();
        return new Point(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2);
    }

    public Point tabCentre() {
        Rectangle bounds = tab.bounds();
        return new Point(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2);
    }

    @Override
    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!isOpen()) {
            return;
        }
        canvas.drawImage(frame, left, top);
        super.draw(canvas, mouseX, mouseY);
        drawName(canvas);
        Inventory.Placed hovered = placedAt(mouseX, mouseY);
        for (Inventory.Placed placed : stock.getItems()) {
            Item item = placed.item();
            int x = cellX(placed.column());
            int y = cellY(placed.row());
            int width = cellX(placed.column() + item.getWidth()) - x;
            int height = cellY(placed.row() + item.getHeight()) - y;
            inventoryPanel.drawItem(canvas, item, x, y, width, height, isRed(item) ? CANNOT_USE : CAN_USE);
            if (placed == hovered) {
                canvas.drawRectangle(x, y, width, height, HOVER);
            }
        }
        drawMessage(canvas);
    }

    // The vendor's name on the header's plaque.
    private void drawName(Canvas canvas) {
        canvas.setFontSize(UiText.TEXT_SIZE);
        int width = canvas.getTextWidth(vendorName);
        int middle = (int) Math.round((HEADER_TEXT_TOP + HEADER_TEXT_BOTTOM) / 2.0 * HEADER_SCALE);
        UiText.drawShadowed(canvas, vendorName, left + (getWidth() - width) / 2,
                top + middle + UiText.TEXT_SIZE / 2 - 4, UiText.GOLD);
    }

    // The red line of a refused purchase: across the grid's bottom, on a dark strip.
    private void drawMessage(Canvas canvas) {
        String line = getMessage();
        if (line.isEmpty()) {
            return;
        }
        Rectangle grid = gridBounds();
        int stripTop = grid.y + grid.height - MESSAGE_HEIGHT - GRID_PAD;
        canvas.drawRectangle(grid.x, stripTop, grid.width, MESSAGE_HEIGHT, MESSAGE_BACK);
        canvas.setFontSize(UiText.TEXT_SIZE);
        int width = canvas.getTextWidth(line);
        UiText.drawShadowed(canvas, line, grid.x + (grid.width - width) / 2,
                stripTop + MESSAGE_HEIGHT / 2 + UiText.TEXT_SIZE / 2 - 4, REFUSED);
    }

    // The tab sits right of the "Select Items To Buy" line.
    private static int tabLeft() {
        return gridOffsetX() + LINE_LEFT + UiText.width(SELECT_TEXT) * SMALL_TEXT_SIZE / UiText.TEXT_SIZE + TAB_GAP;
    }

    private static int topSliceHeight() {
        return scaled(FIELD_TOP);
    }

    private static int fieldHeight() {
        return (int) Math.round(ROWS * InventoryPanel.cellSize()) + 2 * GRID_PAD;
    }

    private static int gridOffsetX() {
        int field = scaled(FIELD_RIGHT) - scaled(FIELD_LEFT);
        return scaled(FIELD_LEFT) + (int) Math.round((field - COLUMNS * InventoryPanel.cellSize()) / 2);
    }

    private static int gridOffsetY() {
        return topSliceHeight() + GRID_PAD;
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

    private static int scaled(double pictureLength) {
        return (int) Math.round(pictureLength * PICTURE_SCALE);
    }

    // The window's picture, made once for every vendor: VendorBuy at PICTURE_SCALE in three
    // slices (the field's stretched to the grid's height), the header plaque, the grid's cells
    // (the bag's InventorySquare), the band's line, and the bottom plate's label and search box.
    private static synchronized BufferedImage picture() {
        if (frame != null) {
            return frame;
        }
        BufferedImage art = ImageLoader.load(ART + "VendorBuy.png");
        UiPanel.countPicture();
        int width = scaled(art.getWidth());
        int topHeight = topSliceHeight();
        int fieldBottom = topHeight + fieldHeight();
        int bottomHeight = scaled(art.getHeight() - FIELD_BOTTOM);
        BufferedImage picture = ImageLoader.createCompatibleImage(width, fieldBottom + bottomHeight, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        graphics.drawImage(art, 0, 0, width, topHeight, 0, 0, art.getWidth(), FIELD_TOP, null);
        graphics.drawImage(art, 0, topHeight, width, fieldBottom, 0, FIELD_TOP, art.getWidth(), FIELD_BOTTOM, null);
        graphics.drawImage(art, 0, fieldBottom, width, fieldBottom + bottomHeight, 0, FIELD_BOTTOM, art.getWidth(),
                art.getHeight(), null);
        BufferedImage header = ImageLoader.load(ART + "VendorHeaderGeneric.png");
        UiPanel.countPicture();
        int headerWidth = (int) Math.round(header.getWidth() * HEADER_SCALE);
        int headerHeight = (int) Math.round(header.getHeight() * HEADER_SCALE);
        graphics.drawImage(header, (width - headerWidth) / 2, 0, headerWidth, headerHeight, null);
        BufferedImage square = InventoryPanel.load("InventorySquare");
        double cell = InventoryPanel.cellSize();
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                int x = gridOffsetX() + (int) Math.round(column * cell);
                int y = gridOffsetY() + (int) Math.round(row * cell);
                int nextX = gridOffsetX() + (int) Math.round((column + 1) * cell);
                int nextY = gridOffsetY() + (int) Math.round((row + 1) * cell);
                graphics.drawImage(square, x, y, nextX - x, nextY - y, null);
            }
        }
        Canvas canvas = new Canvas(graphics);
        canvas.setFontSize(SMALL_TEXT_SIZE);
        int bandMiddle = (scaled(BAND_TOP) + topHeight) / 2;
        UiText.drawShadowed(canvas, SELECT_TEXT, gridOffsetX() + LINE_LEFT, bandMiddle + SMALL_TEXT_SIZE / 2 - 2, LINE_TEXT);
        int plateTop = fieldBottom + scaled(PLATE_TOP - FIELD_BOTTOM);
        int plateBottom = fieldBottom + scaled(PLATE_BOTTOM - FIELD_BOTTOM);
        int plateMiddle = (plateTop + plateBottom) / 2;
        int labelWidth = canvas.getTextWidth(HIGHLIGHT_TEXT);
        int searchRight = scaled(PLATE_RIGHT) - 16;
        int searchLeft = searchRight - SEARCH_WIDTH;
        int labelLeft = (scaled(PLATE_LEFT) + searchLeft - labelWidth) / 2;
        UiText.drawShadowed(canvas, HIGHLIGHT_TEXT, labelLeft, plateMiddle + SMALL_TEXT_SIZE / 2 - 2, LINE_TEXT);
        canvas.drawRectangle(searchLeft, plateMiddle - SEARCH_HEIGHT / 2, SEARCH_WIDTH, SEARCH_HEIGHT, SEARCH_FILL);
        canvas.drawRectangleOutline(searchLeft, plateMiddle - SEARCH_HEIGHT / 2, SEARCH_WIDTH, SEARCH_HEIGHT, 1, SEARCH_RIM);
        graphics.dispose();
        frame = picture;
        return frame;
    }

    // Where the search box is on the screen (the notes; it takes no typing yet).
    public Rectangle searchBounds() {
        int fieldBottom = topSliceHeight() + fieldHeight();
        int plateMiddle = fieldBottom + (scaled(PLATE_TOP - FIELD_BOTTOM) + scaled(PLATE_BOTTOM - FIELD_BOTTOM)) / 2;
        int searchRight = scaled(PLATE_RIGHT) - 16;
        return new Rectangle(left + searchRight - SEARCH_WIDTH, top + plateMiddle - SEARCH_HEIGHT / 2, SEARCH_WIDTH,
                SEARCH_HEIGHT);
    }
}
