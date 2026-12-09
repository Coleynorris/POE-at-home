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
// the right (as the sell window). Laid out as the real window (tarkleigh_shop.png, spec 116):
// "Purchase" on the VendorHeaderGeneric plaque over the top bar, the close button at the bar's
// right end; under it "Select Items To Buy" and the three tabs "-1-" "-2-" "-3-" (the first
// lit; the others are drawn, not filled); then the stock, a 12 x 11 grid of the bag's cells
// (VendorStock); at the bottom the SearchLine plate with the Info icon, "Highlight Items" and
// the search box with its clear button (drawn only: the search comes later).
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
    // Every place below is in VendorBuy's own pixels (1055 x 1098 atlas pixels), read on the
    // real window (tarkleigh_shop.png at 2560 x 1440, 4x crops): the game draws the piece whole,
    // not stretched, its visible frame (columns 13 to 1042, rows 12 to 1073; the rest is its
    // soft shadow) 922 px wide there, i.e. 0.897 of the piece at 1440p = PICTURE_SCALE at 1080p.
    // A place read at 2560 is (x - 375) / 0.897 + 13, (y - 237) / 0.897 + 12.
    public static final int FRAME_LEFT = 13;
    public static final int FRAME_TOP = 12;
    public static final int FRAME_RIGHT = 1042;
    public static final int FRAME_BOTTOM = 1073;
    // The grid: its cells' outer edges from column 53 to 1001 and row 134 (x 411-1261, y 346-1124
    // at 2560): 12 columns and 11 rows of 70.8 px there (52.9 px at 1080p, the bag's cell).
    private static final int GRID_LEFT = 53;
    private static final int GRID_RIGHT = 1001;
    private static final int GRID_TOP = 134;
    // The header piece (VendorHeaderGeneric, 602 x 124) at the window's scale, centred: its
    // plaque's top edge (its row 27) 10.6 rows above the frame's top (y 227.5 at 2560), so the
    // piece's own top is at row -26; the title's baseline on its row 76 (y 271.5 at 2560).
    private static final int HEADER_WIDTH = 602;
    private static final int HEADER_HEIGHT = 124;
    private static final int HEADER_TOP = -26;
    private static final int HEADER_BASELINE = 76;
    // The close button's middle (x 1268, y 266 at 2560), its ring 27 px across at 1080p.
    private static final int CLOSE_X = 1008;
    private static final int CLOSE_Y = 44;
    // "Select Items To Buy": from the grid's left edge, baseline on row 124 (y 337.5 at 2560).
    private static final int LINE_BASELINE = 124;
    // The three tabs: the first from column 404, 71 x 39, one every 89 columns (x 726, 806 and
    // 886 at 2560), their tops on row 93.
    private static final int TAB_LEFT = 404;
    private static final int TAB_TOP = 93;
    private static final int TAB_WIDTH = 71;
    private static final int TAB_HEIGHT = 39;
    private static final int TAB_PITCH = 89;
    // The bottom plate (SearchLine, 694 x 53, at the window's scale) from column 177, row 1020
    // (x 522-1145, y 1140-1190 at 2560); the Info icon (64 x 64, its ring 54 of them) from
    // column 256, row 1017, its ring 50 across; "Highlight Items" from column 318, baseline on
    // row 1057; the search box from column 523 to 866, row 1027 to 1067; its hint text from
    // column 531; its clear button (ButtonClearText, 27 x 27) from column 834, row 1033.
    private static final int SEARCH_LINE_LEFT = 177;
    private static final int SEARCH_LINE_TOP = 1020;
    private static final int INFO_LEFT = 256;
    private static final int INFO_TOP = 1017;
    private static final int INFO_SIZE = 59;
    private static final int HIGHLIGHT_LEFT = 318;
    private static final int PLATE_BASELINE = 1057;
    private static final int SEARCH_LEFT = 523;
    private static final int SEARCH_RIGHT = 866;
    private static final int SEARCH_TOP = 1027;
    private static final int SEARCH_BOTTOM = 1067;
    private static final int HINT_LEFT = 531;
    private static final int CLEAR_LEFT = 834;
    private static final int CLEAR_TOP = 1033;
    public static final int COLUMNS = VendorStock.COLUMNS;
    public static final int ROWS = VendorStock.ROWS;
    // Text sizes (screen pixels) for the real capitals' heights at 1080p: "Purchase" 15 px in
    // small capitals, "Select Items To Buy" 13 px, the tabs' digits 10 px, "Highlight Items"
    // 13 px, the hint 11 px (Dialog's capitals are 0.72 of its size).
    public static final int TITLE_SIZE = 21;
    public static final int LINE_SIZE = 18;
    public static final int TAB_TEXT_SIZE = 14;
    public static final int HIGHLIGHT_SIZE = 18;
    public static final int HINT_SIZE = 16;
    private static final int MESSAGE_MILLIS = 2000;
    private static final int MESSAGE_HEIGHT = 34;

    // Colours sampled on the real picture (the brightest pixel of each text, the mean of a cell
    // clear of the item pictures; spec 116 notes).
    public static final Color TITLE_TEXT = new Color(240, 227, 175);
    public static final Color LINE_TEXT = new Color(147, 92, 23);
    public static final Color TAB_TEXT = new Color(233, 211, 156);
    public static final Color TAB_OFF_TEXT = new Color(185, 170, 140);
    public static final Color HINT_TEXT = new Color(141, 128, 108);
    // The tab pieces are grey, tinted by the game: the lit tab's olive brown, the others darker.
    private static final Color TAB_TINT = new Color(97, 80, 49);
    private static final Color TAB_OFF_TINT = new Color(64, 49, 28);
    // The same dark blue and dark red as the bag's item backings (spec 081).
    public static final Color CAN_USE = new Color(4, 4, 29);
    public static final Color CANNOT_USE = new Color(43, 4, 4);
    // The thin lines between the cells.
    public static final Color GRID_LINE = new Color(54, 44, 30);
    private static final Color HOVER = new Color(255, 255, 255, 30);
    public static final Color SEARCH_FILL = new Color(6, 6, 6);
    public static final Color SEARCH_RIM = new Color(120, 98, 62);
    private static final Color SHADOW = new Color(0, 0, 0, 200);
    private static final Color REFUSED = new Color(230, 60, 50);
    private static final Color MESSAGE_BACK = new Color(0, 0, 0, 200);
    public static final String TITLE = "Purchase";
    public static final String SELECT_TEXT = "Select Items To Buy";
    public static final String HIGHLIGHT_TEXT = "Highlight Items";
    public static final String HINT = "Type keywords here...";
    public static final String TAB_LABEL = "-1-";
    private static final String[] TAB_LABELS = {TAB_LABEL, "-2-", "-3-"};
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
    // "-1-" (lit), "-2-", "-3-".
    private final VendorSellPanel.Tab[] tabs = new VendorSellPanel.Tab[TAB_LABELS.length];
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
        BufferedImage[] lit = tabPieces(TAB_TINT);
        BufferedImage[] off = tabPieces(TAB_OFF_TINT);
        for (int i = 0; i < tabs.length; i++) {
            tabs[i] = add(new VendorSellPanel.Tab(this, scaled(TAB_LEFT + i * TAB_PITCH), scaled(TAB_TOP),
                    scaled(TAB_WIDTH), TAB_LABELS[i], i == 0 ? lit : off, i == 0 ? TAB_TEXT : TAB_OFF_TEXT,
                    TAB_TEXT_SIZE));
        }
        BufferedImage[] cross = VendorSellPanel.closeCrossLooks();
        int crossSize = scaled(cross[0].getWidth());
        closeCross = add(new VendorSellPanel.CloseCross(this, scaled(CLOSE_X) - crossSize / 2,
                scaled(CLOSE_Y) - crossSize / 2, crossSize, cross, this::close));
    }

    // The game's tab pieces (TabLabelLeft, Middle, Right: grey, tinted by the game) tinted and
    // scaled to the tab's height, made once per window.
    private static BufferedImage[] tabPieces(Color tint) {
        String[] ends = {"Left", "Middle", "Right"};
        BufferedImage[] pieces = new BufferedImage[3];
        int height = scaled(TAB_HEIGHT);
        for (int i = 0; i < 3; i++) {
            BufferedImage image = ImageLoader.load(ART + "TabLabel" + ends[i] + ".png");
            UiPanel.countPicture();
            int width = (int) Math.round(image.getWidth() * (double) height / image.getHeight());
            pieces[i] = tinted(ImageLoader.scaled(image, width, height), tint);
        }
        return pieces;
    }

    // A copy of a picture with each colour multiplied by a tint (its see-through kept).
    private static BufferedImage tinted(BufferedImage image, Color tint) {
        BufferedImage out = ImageLoader.createCompatibleImage(image.getWidth(), image.getHeight(), Transparency.TRANSLUCENT);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                int r = (argb >> 16 & 255) * tint.getRed() / 255;
                int g = (argb >> 8 & 255) * tint.getGreen() / 255;
                int b = (argb & 255) * tint.getBlue() / 255;
                out.setRGB(x, y, argb & 0xff000000 | r << 16 | g << 8 | b);
            }
        }
        return out;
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
        return tabs[0];
    }

    public VendorSellPanel.Tab[] getTabs() {
        return tabs;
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
        Rectangle bounds = tabs[0].bounds();
        return new Point(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2);
    }

    @Override
    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!isOpen()) {
            return;
        }
        canvas.drawImage(frame, left, top);
        super.draw(canvas, mouseX, mouseY);
        Inventory.Placed hovered = placedAt(mouseX, mouseY);
        for (Inventory.Placed placed : stock.getItems()) {
            Item item = placed.item();
            int x = cellX(placed.column());
            int y = cellY(placed.row());
            int width = cellX(placed.column() + item.getWidth()) - x;
            int height = cellY(placed.row() + item.getHeight()) - y;
            // Cell by cell, so the grid's lines cross the item as in the game.
            Color back = isRed(item) ? CANNOT_USE : CAN_USE;
            for (int column = placed.column(); column < placed.column() + item.getWidth(); column++) {
                for (int row = placed.row(); row < placed.row() + item.getHeight(); row++) {
                    canvas.drawRectangle(cellX(column) + 1, cellY(row) + 1, cellX(column + 1) - cellX(column) - 1,
                            cellY(row + 1) - cellY(row) - 1, back);
                }
            }
            inventoryPanel.drawItem(canvas, item, x, y, width, height, null);
            if (placed == hovered) {
                canvas.drawRectangle(x, y, width, height, HOVER);
            }
        }
        drawMessage(canvas);
    }

    // The red line of a refused purchase: across the grid's bottom, on a dark strip.
    private void drawMessage(Canvas canvas) {
        String line = getMessage();
        if (line.isEmpty()) {
            return;
        }
        Rectangle grid = gridBounds();
        int stripTop = grid.y + grid.height - MESSAGE_HEIGHT - 4;
        canvas.drawRectangle(grid.x, stripTop, grid.width, MESSAGE_HEIGHT, MESSAGE_BACK);
        canvas.setFontSize(UiText.TEXT_SIZE);
        int width = canvas.getTextWidth(line);
        UiText.drawShadowed(canvas, line, grid.x + (grid.width - width) / 2,
                stripTop + MESSAGE_HEIGHT / 2 + UiText.TEXT_SIZE / 2 - 4, REFUSED);
    }

    // The grid's place in the window: centred between the real grid's edges (the bag's cell is
    // 0.4 px smaller than the real one), its top on the real grid's.
    private static int gridOffsetX() {
        int field = scaled(GRID_RIGHT) - scaled(GRID_LEFT);
        return scaled(GRID_LEFT) + (int) Math.round((field - COLUMNS * InventoryPanel.cellSize()) / 2);
    }

    private static int gridOffsetY() {
        return scaled(GRID_TOP);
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

    // The window's picture, made once for every vendor: VendorBuy whole at PICTURE_SCALE, the
    // header plaque and its title, the grid's cells, the band's line and the bottom plate.
    private static synchronized BufferedImage picture() {
        if (frame != null) {
            return frame;
        }
        BufferedImage art = ImageLoader.load(ART + "VendorBuy.png");
        UiPanel.countPicture();
        int width = scaled(art.getWidth());
        BufferedImage picture = ImageLoader.createCompatibleImage(width, scaled(art.getHeight()), Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        graphics.drawImage(art, 0, 0, width, picture.getHeight(), null);
        Canvas canvas = new Canvas(graphics);
        drawHeader(graphics, canvas);
        drawCells(graphics);
        canvas.setFontSize(LINE_SIZE);
        UiText.drawShadowed(canvas, SELECT_TEXT, scaled(GRID_LEFT), scaled(LINE_BASELINE), LINE_TEXT);
        drawBottomPlate(graphics, canvas);
        graphics.dispose();
        frame = picture;
        return frame;
    }

    // VendorHeaderGeneric at the window's scale, centred on the frame, "Purchase" on its plaque in
    // small capitals.
    private static void drawHeader(Graphics2D graphics, Canvas canvas) {
        BufferedImage header = ImageLoader.load(ART + "VendorHeaderGeneric.png");
        UiPanel.countPicture();
        Rectangle box = headerBox();
        graphics.drawImage(header, box.x, box.y, box.width, box.height, null);
        int titleWidth = GameFont.smallCapsWidth(canvas, TITLE, TITLE_SIZE);
        int middle = (scaled(FRAME_LEFT) + scaled(FRAME_RIGHT)) / 2;
        GameFont.drawSmallCaps(canvas, middle - titleWidth / 2, box.y + scaled(HEADER_BASELINE), TITLE, TITLE_SIZE,
                TITLE_TEXT, SHADOW);
    }

    // Where the header piece (HEADER_WIDTH x HEADER_HEIGHT) goes in the window.
    private static Rectangle headerBox() {
        int width = scaled(HEADER_WIDTH);
        int middle = (scaled(FRAME_LEFT) + scaled(FRAME_RIGHT)) / 2;
        return new Rectangle(middle - width / 2, scaled(HEADER_TOP), width, scaled(HEADER_HEIGHT));
    }

    // The grid's cells (the bag's InventorySquare) 1 px apart on the lines' colour, as the bag.
    private static void drawCells(Graphics2D graphics) {
        BufferedImage square = InventoryPanel.load("InventorySquare");
        double cell = InventoryPanel.cellSize();
        int gridWidth = (int) Math.round(COLUMNS * cell);
        int gridHeight = (int) Math.round(ROWS * cell);
        graphics.setColor(GRID_LINE);
        graphics.fillRect(gridOffsetX(), gridOffsetY(), gridWidth + 1, gridHeight + 1);
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                int x = gridOffsetX() + (int) Math.round(column * cell);
                int y = gridOffsetY() + (int) Math.round(row * cell);
                int nextX = gridOffsetX() + (int) Math.round((column + 1) * cell);
                int nextY = gridOffsetY() + (int) Math.round((row + 1) * cell);
                graphics.drawImage(square, x + 1, y + 1, nextX - x - 1, nextY - y - 1, null);
            }
        }
    }

    // The SearchLine plate, the Info icon, "Highlight Items", the search box (a black field with a
    // thin rim: no atlas piece holds it) with its hint and the clear button.
    private static void drawBottomPlate(Graphics2D graphics, Canvas canvas) {
        BufferedImage line = ImageLoader.load(ART + "SearchLine.png");
        BufferedImage info = ImageLoader.load(ART + "Info.png");
        BufferedImage clear = ImageLoader.load(ART + "ButtonClearText.png");
        UiPanel.countPicture();
        UiPanel.countPicture();
        UiPanel.countPicture();
        graphics.drawImage(line, scaled(SEARCH_LINE_LEFT), scaled(SEARCH_LINE_TOP), scaled(line.getWidth()),
                scaled(line.getHeight()), null);
        graphics.drawImage(info, scaled(INFO_LEFT), scaled(INFO_TOP), scaled(INFO_SIZE), scaled(INFO_SIZE), null);
        canvas.setFontSize(HIGHLIGHT_SIZE);
        UiText.drawShadowed(canvas, HIGHLIGHT_TEXT, scaled(HIGHLIGHT_LEFT), scaled(PLATE_BASELINE), LINE_TEXT);
        Rectangle search = searchBox();
        canvas.drawRectangle(search.x, search.y, search.width, search.height, SEARCH_FILL);
        canvas.drawRectangleOutline(search.x, search.y, search.width, search.height, 1, SEARCH_RIM);
        Font old = canvas.getFont();
        canvas.setFont(new Font(Font.DIALOG, Font.ITALIC, HINT_SIZE));
        canvas.drawString(scaled(HINT_LEFT), scaled(PLATE_BASELINE), HINT, HINT_TEXT);
        canvas.setFont(old);
        graphics.drawImage(clear, scaled(CLEAR_LEFT), scaled(CLEAR_TOP), scaled(clear.getWidth()),
                scaled(clear.getHeight()), null);
    }

    private static Rectangle searchBox() {
        return new Rectangle(scaled(SEARCH_LEFT), scaled(SEARCH_TOP), scaled(SEARCH_RIGHT) - scaled(SEARCH_LEFT),
                scaled(SEARCH_BOTTOM) - scaled(SEARCH_TOP));
    }

    // Boxes on the screen of the window's parts (for the notes): a box of VendorBuy's pixels.
    private Rectangle onScreen(int x1, int y1, int x2, int y2) {
        return new Rectangle(left + scaled(x1), top + scaled(y1), scaled(x2) - scaled(x1), scaled(y2) - scaled(y1));
    }

    // The visible frame (the picture's soft shadow left out).
    public Rectangle frameBounds() {
        return onScreen(FRAME_LEFT, FRAME_TOP, FRAME_RIGHT, FRAME_BOTTOM);
    }

    // The header's plaque: the piece's columns 117 to 483 and rows 27 to 97 (its laurels left out).
    public Rectangle plaqueBounds() {
        Rectangle header = headerBox();
        return new Rectangle(left + header.x + scaled(117), top + header.y + scaled(27), scaled(483) - scaled(117),
                scaled(97) - scaled(27));
    }

    public Rectangle bottomPlateBounds() {
        return onScreen(SEARCH_LINE_LEFT, SEARCH_LINE_TOP, SEARCH_LINE_LEFT + 694, SEARCH_LINE_TOP + 53);
    }

    // Where the search box is on the screen (it takes no typing yet).
    public Rectangle searchBounds() {
        Rectangle box = searchBox();
        return new Rectangle(left + box.x, top + box.y, box.width, box.height);
    }

    public Rectangle closeBounds() {
        return closeCross.bounds();
    }

    // The three tabs together.
    public Rectangle tabsBounds() {
        Rectangle first = tabs[0].bounds();
        Rectangle last = tabs[tabs.length - 1].bounds();
        return new Rectangle(first.x, first.y, last.x + last.width - first.x, first.height);
    }

    // A cell on the screen.
    public Rectangle cellBounds(int column, int row) {
        return new Rectangle(cellX(column), cellY(row), cellX(column + 1) - cellX(column), cellY(row + 1) - cellY(row));
    }

    // A stocked item's cells on the screen.
    public Rectangle itemBounds(Inventory.Placed placed) {
        Item item = placed.item();
        return new Rectangle(cellX(placed.column()), cellY(placed.row()),
                cellX(placed.column() + item.getWidth()) - cellX(placed.column()),
                cellY(placed.row() + item.getHeight()) - cellY(placed.row()));
    }
}
