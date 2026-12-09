package Exile.ui;

import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemArt;
import Exile.items.ItemBase;
import Exile.actors.Npc;
import Exile.items.Rarity;
import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

// A vendor's sell window (TODO D07), opened by the "Sell Items" row of Nessa's, Tarkleigh's or
// Bestel's list: the game's VendorSell picture docked to the left edge, the inventory open on
// the right. The vendor's name and the Buy / Sell tabs sit on its top bar; the upper part is a
// 12 x 5 grid of bag-sized cells where the player puts the items to sell; the lower part shows
// what the vendor gives for them, recomputed on every change; "Accept" makes the trade.
// Items move as in the bag: a click puts the item on the cursor down on the grid (it keeps its
// size; one item in the way is swapped onto the cursor), a click on an offered item picks it up,
// Ctrl + click sends an item from the bag to the grid or back. Only weapons, armour and
// jewellery are taken: anything else, or an item taken off an equipment slot, goes back where
// it came from. Closing (Escape, the X, walking away, closing the inventory) gives every
// offered item back to the bag.
// The project's barter rule (not the real game's table, see spec 041): a normal item gives 1
// Scroll Fragment, a magic one 1 Transmutation Shard, a rare one 1 Alteration Shard; an
// unidentified magic or rare item gives twice as many.
// A frameless panel of the UI kit: a click anywhere on it is its own (it never walks the player).
public class VendorSellPanel extends UiPanel {
    // The vendor windows' pictures at 67.2 % of their atlas size (this one 1048 x 1084): the
    // real Purchase window (tarkleigh_shop.png, spec 116) shows VendorBuy's visible frame, 1029
    // atlas pixels wide, 922 px wide at 2560 x 1440: 0.896 at 1440p = 0.672 at 1080p.
    public static final double PICTURE_SCALE = 0.672;
    private static final String ART = "poe/ui/npc/";
    // Places on the picture (atlas pixels, measured on 4x crops of VendorSell): the dark upper
    // field runs from column 45 to 1001 and row 139 to 535, the lower one from row 594 to 991;
    // the top bar from row 12 to 75; the plaque over each field from column 355 to 690 (rows 83
    // to 133 and 540 to 590); the left plate under the frame from column 75 to 310, row 1000 to
    // 1062.
    private static final int FIELD_LEFT = 45;
    private static final int FIELD_RIGHT = 1001;
    private static final int UPPER_TOP = 139;
    private static final int UPPER_BOTTOM = 535;
    private static final int LOWER_TOP = 594;
    private static final int LOWER_BOTTOM = 991;
    private static final int BAR_TOP = 12;
    private static final int BAR_BOTTOM = 75;
    private static final int PLAQUE_LEFT = 355;
    private static final int PLAQUE_RIGHT = 690;
    private static final int UPPER_PLAQUE_TOP = 83;
    private static final int UPPER_PLAQUE_BOTTOM = 133;
    private static final int LOWER_PLAQUE_TOP = 540;
    private static final int LOWER_PLAQUE_BOTTOM = 590;
    private static final int PLATE_LEFT = 75;
    private static final int PLATE_RIGHT = 310;
    private static final int PLATE_TOP = 1000;
    private static final int PLATE_BOTTOM = 1062;
    // The tabs start right of the bar's left ornament (atlas column 100); the close button's
    // middle on the bar's right ornament (column 1008, row 44), where the real Purchase window,
    // whose bar is the same, has it (tarkleigh_shop.png, spec 116).
    private static final int TABS_LEFT = 100;
    private static final int CLOSE_X = 1008;
    private static final int CLOSE_Y = 44;
    public static final int COLUMNS = Inventory.COLUMNS;
    public static final int ROWS = Inventory.ROWS;
    private static final int OFFER_PAD = 12;
    private static final int TAB_TEXT_SIZE = 24;
    private static final int PLAQUE_TEXT_SIZE = 22;
    private static final int COUNT_SIZE = 22;

    private static final Color TAB_ACTIVE_TEXT = new Color(240, 226, 196);
    private static final Color TAB_INACTIVE_TEXT = new Color(118, 120, 116);
    private static final Color PLAQUE_TEXT = new Color(176, 150, 104);
    private static final Color NO_ROOM = new Color(230, 60, 50);
    private static final Color CAN_PLACE = new Color(60, 200, 80, 70);
    private static final Color CANNOT_PLACE = new Color(220, 50, 40, 80);
    private static final Color HOVER = new Color(255, 255, 255, 30);
    private static final Color CELL_LINE = new Color(40, 36, 30);
    // The bag's backing of a normal item (InventoryPanel NORMAL_BACK).
    private static final Color OFFER_BACK = new Color(26, 26, 32);
    private static final Color COUNT_SHADOW = new Color(0, 0, 0, 220);
    public static final String NO_ROOM_TEXT = "No room in your inventory";

    // What the vendor gives, in the order the offer lists it.
    private static final ItemBase[] PAYMENT = {ItemBase.SCROLL_FRAGMENT, ItemBase.TRANSMUTATION_SHARD,
            ItemBase.ALTERATION_SHARD};

    private static BufferedImage frame;

    private final Inventory bag;
    private final InventoryPanel inventoryPanel;
    // Where an offered item goes when the bag has no room for it as the window closes.
    private final Consumer<Item> overflow;
    // The items put up for sale (a grid of the bag's size and rules).
    private final Inventory offered = new Inventory();
    private final UiButton acceptButton;
    private final Tab sellTab;
    private final Tab buyTab;
    private final CloseCross closeCross;
    private Npc vendor;
    private String vendorName = "";
    // The offer for the items on the grid now (only the payments above 0), kept up to date.
    private Map<ItemBase, Integer> offer = new LinkedHashMap<>();
    // The last Accept was refused for want of room: the red line shows until the grid changes.
    private boolean noRoom;
    // Ctrl held: a click moves an item straight between the bag and the grid.
    private boolean moveKeyHeld;
    // What the last drop or move on the grid did (the scenarios read it).
    private boolean lastRefused;
    private String lastRefusal = "";

    public VendorSellPanel(Inventory bag, InventoryPanel inventoryPanel, Consumer<Item> overflow) {
        super(picture().getWidth(), picture().getHeight(), 0, 0);
        this.bag = bag;
        this.inventoryPanel = inventoryPanel;
        this.overflow = overflow;
        int plateWidth = scaled(PLATE_RIGHT) - scaled(PLATE_LEFT);
        int buttonTop = (scaled(PLATE_TOP) + scaled(PLATE_BOTTOM) - UiButton.buttonHeight()) / 2;
        acceptButton = add(new UiButton(this, scaled(PLATE_LEFT), buttonTop, plateWidth, "Accept", this::accept));
        acceptButton.setEnabled(false);
        BufferedImage[] active = {tabPiece("BuySellTabActiveLeft"), tabPiece("BuySellTabActiveMiddle"),
                tabPiece("BuySellTabActiveRight")};
        BufferedImage[] inactive = {tabPiece("BuySellTabInactiveLeft"), tabPiece("BuySellTabInactiveMiddle"),
                tabPiece("BuySellTabInactiveRight")};
        int tabWidth = active[0].getWidth() + active[2].getWidth();
        int tabTop = scaled(BAR_BOTTOM) - active[0].getHeight();
        // Buy (inert until D11) then Sell, the open one.
        buyTab = add(new Tab(this, scaled(TABS_LEFT), tabTop, tabWidth, "Buy", inactive, TAB_INACTIVE_TEXT));
        sellTab = add(new Tab(this, scaled(TABS_LEFT) + tabWidth, tabTop, tabWidth, "Sell", active, TAB_ACTIVE_TEXT));
        BufferedImage[] cross = closeCrossLooks();
        int crossSize = scaled(cross[0].getWidth());
        closeCross = add(new CloseCross(this, scaled(CLOSE_X) - crossSize / 2, scaled(CLOSE_Y) - crossSize / 2,
                crossSize, cross, this::close));
    }

    @Override
    public String describe() {
        return "vendor sell window";
    }

    // Opens the window for a vendor, empty (the inventory beside it is the zone's to open).
    public void open(Npc talker) {
        vendor = talker;
        vendorName = talker == null ? "" : talker.getName();
        noRoom = false;
        refreshOffer();
        if (!isOpen()) {
            toggle();
        }
        System.out.println("Vendor " + vendorName + ": sell window opened");
    }

    // Closes the window and the inventory beside it; every offered item goes back to the bag.
    @Override
    public void close() {
        if (!isOpen()) {
            return;
        }
        int returned = 0;
        for (Inventory.Placed placed : new ArrayList<>(offered.getItems())) {
            offered.remove(placed.item());
            if (!bag.add(placed.item())) {
                overflow.accept(placed.item());
            }
            returned++;
        }
        refreshOffer();
        noRoom = false;
        super.close();
        inventoryPanel.close();
        System.out.println("Vendor " + vendorName + ": sell window closed, " + returned + " offered items back in the bag");
        vendor = null;
    }

    public Npc getVendor() {
        return vendor;
    }

    public String getVendorName() {
        return vendorName;
    }

    public void setMoveKeyHeld(boolean held) {
        moveKeyHeld = held;
    }

    public Inventory getOffered() {
        return offered;
    }

    public UiButton getAcceptButton() {
        return acceptButton;
    }

    public Tab getBuyTab() {
        return buyTab;
    }

    public Tab getSellTab() {
        return sellTab;
    }

    public boolean isNoRoomShown() {
        return isOpen() && noRoom;
    }

    public boolean wasLastRefused() {
        return lastRefused;
    }

    public String getLastRefusal() {
        return lastRefusal;
    }

    // The offer now: each payment above 0 with its count.
    public Map<ItemBase, Integer> getOffer() {
        return offer;
    }

    // "{Scroll Fragment: a, Transmutation Shard: b, Alteration Shard: c}", or "{}" when empty.
    public String describeOffer() {
        return describe(offer);
    }

    public static String describe(Map<ItemBase, Integer> offer) {
        if (offer.isEmpty()) {
            return "{}";
        }
        StringBuilder text = new StringBuilder("{");
        for (ItemBase payment : PAYMENT) {
            text.append(text.length() == 1 ? "" : ", ").append(payment.getDisplayName()).append(": ")
                    .append(offer.getOrDefault(payment, 0));
        }
        return text.append('}').toString();
    }

    // True for what a vendor takes here: weapons, shields, armour and jewellery.
    public static boolean isSellable(Item item) {
        return switch (item.getKind()) {
            case ONE_HAND_WEAPON, TWO_HAND_WEAPON, SHIELD, HELMET, BODY_ARMOUR, GLOVES, BOOTS, BELT, AMULET, RING -> true;
            default -> false;
        };
    }

    // What a list of items sells for (the project's rule, see the top).
    public static Map<ItemBase, Integer> offerFor(List<Item> items) {
        Map<ItemBase, Integer> counts = new LinkedHashMap<>();
        for (ItemBase payment : PAYMENT) {
            counts.put(payment, 0);
        }
        for (Item item : items) {
            ItemBase payment = switch (item.getRarity()) {
                case NORMAL -> ItemBase.SCROLL_FRAGMENT;
                case MAGIC -> ItemBase.TRANSMUTATION_SHARD;
                // No unique item drops in this project, so none is ever sold; it pays as a rare.
                case RARE, UNIQUE -> ItemBase.ALTERATION_SHARD;
            };
            int amount = item.getRarity() != Rarity.NORMAL && !item.isIdentified() ? 2 : 1;
            counts.merge(payment, amount, Integer::sum);
        }
        counts.values().removeIf(count -> count == 0);
        return counts;
    }

    private void refreshOffer() {
        List<Item> items = new ArrayList<>();
        for (Inventory.Placed placed : offered.getItems()) {
            items.add(placed.item());
        }
        offer = offerFor(items);
        acceptButton.setEnabled(!offer.isEmpty());
    }

    // A new left press. Ctrl + click on a bag item (the inventory beside) sends it to the grid;
    // on the window itself: Ctrl + click on an offered item sends it back, a plain click on the
    // grid picks up or puts down, the rest goes to the controls. True if the window took it.
    @Override
    public boolean press(int x, int y, long time) {
        if (!isOpen()) {
            return false;
        }
        if (moveKeyHeld && inventoryPanel.getHeld() == null) {
            Inventory.Placed inBag = inventoryPanel.placedAt(x, y);
            if (inBag != null) {
                offerFromBag(inBag.item());
                return true;
            }
        }
        if (isOverGrid(x, y)) {
            clickGrid(x, y);
            return true;
        }
        return super.press(x, y, time);
    }

    // Ctrl + click on a bag item: onto the first free place of the grid, if it is sellable.
    public boolean offerFromBag(Item item) {
        if (!isSellable(item)) {
            return refuse(item, "not sold to vendors (currency, gems, flasks and quest items stay)");
        }
        Inventory.Placed from = placedIn(bag, item);
        if (from == null) {
            return refuse(item, "not in the bag");
        }
        bag.remove(item);
        if (!offered.add(item)) {
            bag.place(item, from.column(), from.row());
            return refuse(item, "no room on the grid");
        }
        changed("offered " + item.getShownName() + " (Ctrl + click)");
        return true;
    }

    // Ctrl + click on an offered item: back into the bag, if it has room.
    public boolean returnToBag(Item item) {
        if (placedIn(offered, item) == null) {
            return false;
        }
        offered.remove(item);
        if (!bag.add(item)) {
            offered.add(item);
            return refuse(item, "no room in the bag");
        }
        changed("took back " + item.getShownName() + " (Ctrl + click)");
        return true;
    }

    // A click on the grid: Ctrl sends the item under it back; with an empty cursor the item
    // under it comes onto the cursor; with an item on the cursor it is put down there (swapping
    // with one item in the way) or refused (back where it came from).
    private void clickGrid(int x, int y) {
        Item held = inventoryPanel.getHeld();
        Inventory.Placed under = offered.at(columnAt(x), rowAt(y));
        if (held == null) {
            if (under == null) {
                return;
            }
            if (moveKeyHeld) {
                returnToBag(under.item());
                return;
            }
            offered.remove(under.item());
            inventoryPanel.hold(under.item());
            changed("picked up " + under.item().getShownName() + " from the grid");
            return;
        }
        if (inventoryPanel.isHeldFromEquipment()) {
            refuse(held, "equipped items can't be sold");
            inventoryPanel.returnHeld();
            return;
        }
        if (!isSellable(held)) {
            refuse(held, "not sold to vendors (currency, gems, flasks and quest items stay)");
            inventoryPanel.returnHeld();
            return;
        }
        Point cell = targetCell(held, x, y);
        List<Inventory.Placed> inTheWay = offered.overlapping(held, cell.x, cell.y);
        Item swapped = inTheWay.size() == 1 ? inTheWay.get(0).item() : null;
        if (!offered.fits(held, cell.x, cell.y, swapped)) {
            // Two items in the way: nothing happens, the item stays on the cursor.
            return;
        }
        if (swapped != null) {
            offered.remove(swapped);
        }
        inventoryPanel.takeHeld();
        offered.place(held, cell.x, cell.y);
        if (swapped != null) {
            inventoryPanel.hold(swapped);
        }
        changed("offered " + held.getShownName() + " at " + cell.x + "," + cell.y);
    }

    private boolean refuse(Item item, String why) {
        lastRefused = true;
        lastRefusal = why;
        System.out.println("Vendor " + vendorName + ": refused " + item.getShownName() + ": " + why);
        return false;
    }

    private void changed(String what) {
        lastRefused = false;
        lastRefusal = "";
        noRoom = false;
        refreshOffer();
        System.out.println("Vendor " + vendorName + ": " + what + "; offer = " + describeOffer());
    }

    // "Accept": the offered items go, the offer goes into the bag (onto the stacks there; a full
    // stack of fragments or shards turns into its scroll or orb). Refused, changing nothing, when
    // the bag has no room for the offer.
    public boolean accept() {
        if (offer.isEmpty()) {
            return false;
        }
        if (!roomFor(offer)) {
            noRoom = true;
            System.out.println("Vendor " + vendorName + ": accept refused: no room in the inventory for " + describeOffer());
            return false;
        }
        int sold = offered.getItems().size();
        for (Inventory.Placed placed : new ArrayList<>(offered.getItems())) {
            offered.remove(placed.item());
        }
        for (Item payment : payments(offer)) {
            bag.add(payment);
        }
        System.out.println("Vendor " + vendorName + ": sold " + sold + " items for " + describeOffer());
        changed("grid cleared");
        return true;
    }

    // True if the whole offer fits in the bag: tried on a copy of the bag (its stacks copied, so
    // the real ones don't change).
    private boolean roomFor(Map<ItemBase, Integer> payment) {
        Inventory copy = new Inventory();
        for (Inventory.Placed placed : bag.getItems()) {
            Item item = placed.item();
            copy.place(item.getBase().isCurrency() ? new Item(item.getBase(), item.getStackSize()) : item,
                    placed.column(), placed.row());
        }
        for (Item item : payments(payment)) {
            if (!copy.add(item)) {
                return false;
            }
        }
        return true;
    }

    // The offer as stacks (none bigger than its currency's stack size).
    private static List<Item> payments(Map<ItemBase, Integer> offer) {
        List<Item> stacks = new ArrayList<>();
        for (Map.Entry<ItemBase, Integer> entry : offer.entrySet()) {
            int left = entry.getValue();
            while (left > 0) {
                int size = Math.min(left, entry.getKey().getMaxStack());
                stacks.add(new Item(entry.getKey(), size));
                left -= size;
            }
        }
        return stacks;
    }

    private static Inventory.Placed placedIn(Inventory grid, Item item) {
        for (Inventory.Placed placed : grid.getItems()) {
            if (placed.item() == item) {
                return placed;
            }
        }
        return null;
    }

    // The offered item under a screen point (for its tooltip), or null.
    public Item itemAt(int x, int y) {
        if (!isOpen() || inventoryPanel.getHeld() != null || !isOverGrid(x, y)) {
            return null;
        }
        Inventory.Placed placed = offered.at(columnAt(x), rowAt(y));
        return placed == null ? null : placed.item();
    }

    // The middle of a grid cell on the screen (for scripted clicks).
    public Point cellCentre(int column, int row) {
        return new Point((cellX(column) + cellX(column + 1)) / 2, (cellY(row) + cellY(row + 1)) / 2);
    }

    // The grid on the screen.
    public Rectangle gridBounds() {
        return new Rectangle(cellX(0), cellY(0), cellX(COLUMNS) - cellX(0), cellY(ROWS) - cellY(0));
    }

    // The offer's area on the screen (the lower field).
    public Rectangle offerBounds() {
        return new Rectangle(left + scaled(FIELD_LEFT), top + scaled(LOWER_TOP), scaled(FIELD_RIGHT) - scaled(FIELD_LEFT),
                scaled(LOWER_BOTTOM) - scaled(LOWER_TOP));
    }

    public Point closeCrossCentre() {
        return new Point(closeCross.bounds().x + closeCross.bounds().width / 2,
                closeCross.bounds().y + closeCross.bounds().height / 2);
    }

    public Rectangle closeBounds() {
        return closeCross.bounds();
    }

    // The visible frame on the screen (VendorSell's columns 12 to 1034, rows 12 to 1070 with the
    // plate under it; the rest is its soft shadow).
    public Rectangle frameBounds() {
        return new Rectangle(left + scaled(12), top + scaled(12), scaled(1034) - scaled(12), scaled(1070) - scaled(12));
    }

    // The plaque over the upper ("Items to Sell") or the lower ("Vendor's Offer") field.
    public Rectangle plaqueBounds(boolean upper) {
        int plaqueTop = upper ? UPPER_PLAQUE_TOP : LOWER_PLAQUE_TOP;
        int plaqueBottom = upper ? UPPER_PLAQUE_BOTTOM : LOWER_PLAQUE_BOTTOM;
        return new Rectangle(left + scaled(PLAQUE_LEFT), top + scaled(plaqueTop), scaled(PLAQUE_RIGHT) - scaled(PLAQUE_LEFT),
                scaled(plaqueBottom) - scaled(plaqueTop));
    }

    @Override
    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!isOpen()) {
            return;
        }
        canvas.drawImage(frame, left, top);
        super.draw(canvas, mouseX, mouseY);
        drawTexts(canvas);
        for (Inventory.Placed placed : offered.getItems()) {
            Item item = placed.item();
            inventoryPanel.drawItem(canvas, item, cellX(placed.column()), cellY(placed.row()),
                    cellX(placed.column() + item.getWidth()) - cellX(placed.column()),
                    cellY(placed.row() + item.getHeight()) - cellY(placed.row()));
        }
        drawPlacement(canvas, mouseX, mouseY);
        drawOffer(canvas);
    }

    // The vendor's name on the top bar, the plaques' words, and the red line of a refused trade.
    private void drawTexts(Canvas canvas) {
        canvas.setFontSize(UiText.TEXT_SIZE);
        int barTop = top + scaled(BAR_TOP);
        int barHeight = scaled(BAR_BOTTOM) - scaled(BAR_TOP);
        int nameWidth = canvas.getTextWidth(vendorName);
        int tabsRight = sellTab.bounds().x + sellTab.bounds().width;
        int nameX = Math.max(left + getWidth() / 2 - nameWidth / 2, tabsRight + 16);
        UiText.drawShadowed(canvas, vendorName, nameX, barTop + barHeight / 2 + UiText.TEXT_SIZE / 2 - 4, UiText.GOLD);
        canvas.setFontSize(PLAQUE_TEXT_SIZE);
        drawOnPlaque(canvas, "Items to Sell", UPPER_PLAQUE_TOP, UPPER_PLAQUE_BOTTOM);
        drawOnPlaque(canvas, "Vendor's Offer", LOWER_PLAQUE_TOP, LOWER_PLAQUE_BOTTOM);
        if (noRoom) {
            canvas.setFontSize(UiText.TEXT_SIZE);
            Rectangle area = offerBounds();
            int width = canvas.getTextWidth(NO_ROOM_TEXT);
            UiText.drawShadowed(canvas, NO_ROOM_TEXT, area.x + (area.width - width) / 2, area.y + area.height - OFFER_PAD,
                    NO_ROOM);
        }
    }

    private void drawOnPlaque(Canvas canvas, String text, int plaqueTop, int plaqueBottom) {
        int width = canvas.getTextWidth(text);
        int middle = left + (scaled(PLAQUE_LEFT) + scaled(PLAQUE_RIGHT)) / 2;
        int baseline = top + (scaled(plaqueTop) + scaled(plaqueBottom)) / 2 + PLAQUE_TEXT_SIZE / 2 - 3;
        UiText.drawShadowed(canvas, text, middle - width / 2, baseline, PLAQUE_TEXT);
    }

    // The offer: one bag-sized cell per payment, in a row at the top left of the lower field,
    // its icon and its count at the cell's top left (as a stack in the bag).
    private void drawOffer(Canvas canvas) {
        Rectangle area = offerBounds();
        int size = (int) Math.round(InventoryPanel.cellSize());
        int x = area.x + OFFER_PAD;
        int y = area.y + OFFER_PAD;
        for (Map.Entry<ItemBase, Integer> entry : offer.entrySet()) {
            canvas.drawRectangle(x, y, size, size, OFFER_BACK);
            canvas.drawRectangleOutline(x, y, size, size, 1, CELL_LINE);
            BufferedImage picture = ItemArt.of(entry.getKey());
            canvas.drawImage(picture, x + (size - picture.getWidth()) / 2, y + (size - picture.getHeight()) / 2);
            drawCount(canvas, String.valueOf(entry.getValue()), x + 4, y + COUNT_SIZE - 1);
            x += size + OFFER_PAD;
        }
    }

    private static void drawCount(Canvas canvas, String count, int x, int y) {
        canvas.setFontSize(COUNT_SIZE);
        canvas.drawString(x + 1, y + 1, count, COUNT_SHADOW);
        canvas.drawString(x - 1, y + 1, count, COUNT_SHADOW);
        canvas.drawString(x + 1, y - 1, count, COUNT_SHADOW);
        canvas.drawString(x - 1, y - 1, count, COUNT_SHADOW);
        canvas.drawString(x, y, count, Color.WHITE);
    }

    // Where the held item would go on the grid (green: it can, red: it can't), or the free cell
    // under the cursor.
    private void drawPlacement(Canvas canvas, int mouseX, int mouseY) {
        if (!isOverGrid(mouseX, mouseY)) {
            return;
        }
        Item held = inventoryPanel.getHeld();
        if (held != null) {
            Point cell = targetCell(held, mouseX, mouseY);
            List<Inventory.Placed> inTheWay = offered.overlapping(held, cell.x, cell.y);
            boolean ok = isSellable(held) && !inventoryPanel.isHeldFromEquipment()
                    && offered.fits(held, cell.x, cell.y, inTheWay.size() == 1 ? inTheWay.get(0).item() : null);
            canvas.drawRectangle(cellX(cell.x), cellY(cell.y), cellX(cell.x + held.getWidth()) - cellX(cell.x),
                    cellY(cell.y + held.getHeight()) - cellY(cell.y), ok ? CAN_PLACE : CANNOT_PLACE);
        } else if (offered.at(columnAt(mouseX), rowAt(mouseY)) == null) {
            int column = columnAt(mouseX);
            int row = rowAt(mouseY);
            canvas.drawRectangle(cellX(column), cellY(row), cellX(column + 1) - cellX(column), cellY(row + 1) - cellY(row),
                    HOVER);
        }
    }

    // The grid's place: centred in the upper field (from the window's corner).
    private static int gridOffsetX() {
        int field = scaled(FIELD_RIGHT) - scaled(FIELD_LEFT);
        return scaled(FIELD_LEFT) + (int) Math.round((field - COLUMNS * InventoryPanel.cellSize()) / 2);
    }

    private static int gridOffsetY() {
        int field = scaled(UPPER_BOTTOM) - scaled(UPPER_TOP);
        return scaled(UPPER_TOP) + (int) Math.round((field - ROWS * InventoryPanel.cellSize()) / 2);
    }

    private int gridLeft() {
        return left + gridOffsetX();
    }

    private int gridTop() {
        return top + gridOffsetY();
    }

    private int cellX(int column) {
        return gridLeft() + (int) Math.round(column * InventoryPanel.cellSize());
    }

    private int cellY(int row) {
        return gridTop() + (int) Math.round(row * InventoryPanel.cellSize());
    }

    private boolean isOverGrid(int x, int y) {
        return isOpen() && x >= cellX(0) && x < cellX(COLUMNS) && y >= cellY(0) && y < cellY(ROWS);
    }

    private int columnAt(int x) {
        return Math.max(0, Math.min(COLUMNS - 1, (int) ((x - gridLeft()) / InventoryPanel.cellSize())));
    }

    private int rowAt(int y) {
        return Math.max(0, Math.min(ROWS - 1, (int) ((y - gridTop()) / InventoryPanel.cellSize())));
    }

    // Top-left cell for an item held centred on the cursor, kept inside the grid (as the bag).
    private Point targetCell(Item item, int mouseX, int mouseY) {
        double column = (mouseX - gridLeft()) / InventoryPanel.cellSize() - item.getWidth() / 2.0;
        double row = (mouseY - gridTop()) / InventoryPanel.cellSize() - item.getHeight() / 2.0;
        int c = (int) Math.round(column);
        int r = (int) Math.round(row);
        return new Point(Math.max(0, Math.min(COLUMNS - item.getWidth(), c)), Math.max(0, Math.min(ROWS - item.getHeight(), r)));
    }

    // A tab of the top bar: the game's tab pieces (left end, middle, right end) with its word.
    // Buy is inert until buying exists (D11): a click on it is the window's and does nothing.
    public static class Tab extends UiControl {
        private final String label;
        private final BufferedImage look;
        private int presses;

        private Tab(UiPanel panel, int x, int y, int width, String label, BufferedImage[] pieces, Color colour) {
            this(panel, x, y, width, label, pieces, colour, TAB_TEXT_SIZE);
        }

        // Also the buy window's "-1-" tab (smaller pieces, smaller word).
        Tab(UiPanel panel, int x, int y, int width, String label, BufferedImage[] pieces, Color colour, int textSize) {
            super(panel, x, y, width, pieces[0].getHeight());
            this.label = label;
            BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(picture);
            Canvas canvas = new Canvas(graphics);
            UiPanel.drawRow(canvas, pieces, 0, 0, width);
            canvas.setFontSize(textSize);
            FontMetrics font = graphics.getFontMetrics();
            int baseline = (height - font.getAscent() - font.getDescent()) / 2 + font.getAscent() + 2;
            UiText.drawShadowed(canvas, label, (width - canvas.getTextWidth(label)) / 2, baseline, colour);
            graphics.dispose();
            UiPanel.countPicture();
            look = picture;
        }

        public String getLabel() {
            return label;
        }

        public int getPresses() {
            return presses;
        }

        @Override
        public String describe() {
            return "tab " + label;
        }

        @Override
        protected void press(int pointX, int pointY) {
            presses++;
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY) {
            canvas.drawImage(look, screenX(), screenY());
        }
    }

    // The golden X on the top bar: closes the window (and the inventory beside it). The buy
    // window uses it too.
    static class CloseCross extends UiControl {
        private final BufferedImage normal;
        private final BufferedImage hover;
        private final Runnable onClick;
        private boolean armed;

        CloseCross(UiPanel panel, int x, int y, int size, BufferedImage[] looks, Runnable onClick) {
            super(panel, x, y, size, size);
            this.onClick = onClick;
            normal = ImageLoader.scaled(looks[0], size, size);
            hover = ImageLoader.scaled(looks[1], size, size);
        }

        @Override
        public String describe() {
            return "close button";
        }

        @Override
        protected void press(int pointX, int pointY) {
            armed = true;
        }

        @Override
        protected void update(int mouseX, int mouseY, boolean held) {
            if (armed && !held) {
                armed = false;
                if (contains(mouseX, mouseY)) {
                    onClick.run();
                }
            }
        }

        @Override
        protected void reset() {
            armed = false;
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY) {
            canvas.drawImage(contains(mouseX, mouseY) ? hover : normal, screenX(), screenY());
        }
    }

    private static BufferedImage tabPiece(String name) {
        BufferedImage image = ImageLoader.load(ART + name + ".png");
        UiPanel.countPicture();
        return ImageLoader.scaled(image, scaled(image.getWidth()), scaled(image.getHeight()));
    }

    // The tab pieces (left end, middle, right end; active or not) scaled to a height, keeping
    // their shape (the buy window's smaller tab).
    static BufferedImage[] tabPieces(boolean active, int height) {
        String look = active ? "BuySellTabActive" : "BuySellTabInactive";
        BufferedImage[] pieces = new BufferedImage[3];
        String[] ends = {"Left", "Middle", "Right"};
        for (int i = 0; i < 3; i++) {
            BufferedImage image = ImageLoader.load(ART + look + ends[i] + ".png");
            UiPanel.countPicture();
            int width = (int) Math.round(image.getWidth() * (double) height / image.getHeight());
            pieces[i] = ImageLoader.scaled(image, width, height);
        }
        return pieces;
    }

    // The close cross's pictures (normal, under the mouse).
    static BufferedImage[] closeCrossLooks() {
        return new BufferedImage[]{ImageLoader.load("poe/ui/common/ButtonCloseNormal.png"),
                ImageLoader.load("poe/ui/common/ButtonCloseHover.png")};
    }

    private static int scaled(double pictureLength) {
        return (int) Math.round(pictureLength * PICTURE_SCALE);
    }

    // The window's picture at PICTURE_SCALE with the grid's cells (the bag's InventorySquare)
    // laid in its upper field, made once for every vendor.
    private static synchronized BufferedImage picture() {
        if (frame == null) {
            BufferedImage art = ImageLoader.load(ART + "VendorSell.png");
            UiPanel.countPicture();
            BufferedImage picture = ImageLoader.createCompatibleImage(scaled(art.getWidth()), scaled(art.getHeight()),
                    Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(picture);
            graphics.drawImage(ImageLoader.scaled(art, picture.getWidth(), picture.getHeight()), 0, 0, null);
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
            graphics.dispose();
            frame = picture;
        }
        return frame;
    }
}
