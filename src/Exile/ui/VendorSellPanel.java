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
// the right. "Sell" on the VendorHeaderGeneric plaque sits over its top bar, as in the real
// window (YouTube CmH2xLSFf9w at 0:30, spec 117: no tabs, no vendor's name). As in the real
// window (same video at 1:10, spec 118) both fields are 12 x 5 grids of bag-sized cells: the
// upper one, "<Vendor>'s Offer", shows what the vendor gives, one stack per cell, recomputed on
// every change; the lower one, "Your Offer", is where the player puts the items to sell (a hint
// says so while it is empty). "Accept" makes the trade, "Cancel" gives the items back.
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
    // Places on the picture (atlas pixels, read on 4x crops of VendorSell and checked by a scan
    // of it, spec 117): the near-black upper field runs from column 50 to 998 and row 139 to
    // 535, the lower one from row 594 to 991 (a thin grey line rings each, 2 to 3 columns out);
    // the top bar from row 12 to 75; the plaque slot over each field, out to its gold rim, from
    // column 355 to 692 (rows 83 to 133 and 540 to 590); the near-black left plate under the
    // frame from column 81 to 310, row 1003 to 1058.
    private static final int FIELD_LEFT = 50;
    private static final int FIELD_RIGHT = 998;
    private static final int UPPER_TOP = 139;
    private static final int UPPER_BOTTOM = 535;
    private static final int LOWER_TOP = 594;
    private static final int LOWER_BOTTOM = 991;
    private static final int BAR_TOP = 12;
    private static final int BAR_BOTTOM = 75;
    private static final int PLAQUE_LEFT = 355;
    private static final int PLAQUE_RIGHT = 692;
    private static final int UPPER_PLAQUE_TOP = 83;
    private static final int UPPER_PLAQUE_BOTTOM = 133;
    private static final int LOWER_PLAQUE_TOP = 540;
    private static final int LOWER_PLAQUE_BOTTOM = 590;
    private static final int PLATE_LEFT = 81;
    private static final int PLATE_RIGHT = 310;
    private static final int PLATE_TOP = 1003;
    private static final int PLATE_BOTTOM = 1058;
    // The visible frame's columns (the rest is the picture's soft shadow): the header is
    // centred on them.
    private static final int FRAME_LEFT = 12;
    private static final int FRAME_RIGHT = 1034;
    // The right plate (Cancel's) is the left one's mirror across the frame (a scan of
    // VendorSell.png finds it within 2 atlas px, spec 118 AC6).
    private static final int RIGHT_PLATE_LEFT = FRAME_LEFT + FRAME_RIGHT - PLATE_RIGHT;
    private static final int RIGHT_PLATE_RIGHT = FRAME_LEFT + FRAME_RIGHT - PLATE_LEFT;
    // The close button's middle on the bar's right ornament (column 1008, row 44), where the
    // real Purchase window, whose bar is the same, has it (tarkleigh_shop.png, spec 116).
    private static final int CLOSE_X = 1008;
    private static final int CLOSE_Y = 44;
    public static final int COLUMNS = Inventory.COLUMNS;
    public static final int ROWS = Inventory.ROWS;
    private static final int OFFER_PAD = 12;
    // Text sizes in bold Dialog (Fontin's stand-in) whose capitals are about as high as the real
    // window's (YouTube CmH2xLSFf9w at 1:10, still f008.png, spec 118: plaque and button
    // capitals 10 to 11 px, the hint's 13 px; qa_vendor_sell_offers logs the heights and widths).
    private static final int PLAQUE_TEXT_SIZE = 15;
    private static final int BUTTON_TEXT_SIZE = 15;
    private static final int HINT_SIZE = 18;
    private static final int COUNT_SIZE = 22;
    // The header's word on the real window (YouTube CmH2xLSFf9w at 0:30, and tlYXcrKsvSQ at 0:28).
    public static final String TITLE = "Sell";
    // The empty lower grid's line on the real window (same video at 1:10).
    public static final String HINT = "Place your items here to offer them to the vendor";
    public static final String YOUR_OFFER = "Your Offer";

    // Letter colours read on the real window (still f008.png, the mean of the brightest 5 % of
    // each word's letter pixels, logged by qa_vendor_sell_offers): "Nessa's Offer", "Your Offer"
    // (a dim gold, nearly equal), the hint, "ACCEPT" while it can't be used, "CANCEL" (used for
    // Accept too when it can be used: no real frame shows an enabled Accept).
    private static final Color VENDOR_PLAQUE_TEXT = new Color(115, 90, 59);
    private static final Color PLAYER_PLAQUE_TEXT = new Color(119, 90, 57);
    private static final Color HINT_TEXT = new Color(255, 255, 255);
    private static final Color BUTTON_DISABLED_TEXT = new Color(217, 209, 207);
    private static final Color BUTTON_TEXT = new Color(242, 195, 159);
    private static final Color NO_ROOM = new Color(230, 60, 50);
    private static final Color CAN_PLACE = new Color(60, 200, 80, 70);
    private static final Color CANNOT_PLACE = new Color(220, 50, 40, 80);
    private static final Color HOVER = new Color(255, 255, 255, 30);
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
    private final UiButton cancelButton;
    private final CloseCross closeCross;
    private Npc vendor;
    private String vendorName = "";
    // The upper plaque's words ("Nessa's Offer"), set when the window opens.
    private String vendorPlaque = "";
    // The offer for the items on the grid now (only the payments above 0), kept up to date,
    // and the same as the stacks the upper grid shows, one per cell.
    private Map<ItemBase, Integer> offer = new LinkedHashMap<>();
    private List<Item> offerStacks = new ArrayList<>();
    // The hint's width, measured once.
    private int hintWidth = -1;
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
        UiButton.Letters letters = new UiButton.Letters(BUTTON_TEXT_SIZE, BUTTON_TEXT, BUTTON_DISABLED_TEXT);
        acceptButton = add(new UiButton(this, scaled(PLATE_LEFT), buttonTop, plateWidth, "Accept", this::accept,
                letters));
        acceptButton.setEnabled(false);
        cancelButton = add(new UiButton(this, scaled(RIGHT_PLATE_LEFT), buttonTop,
                scaled(RIGHT_PLATE_RIGHT) - scaled(RIGHT_PLATE_LEFT), "Cancel", this::cancel, letters));
        cancelButton.setEnabled(false);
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
        vendorPlaque = plaqueFor(vendorName);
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
        int returned = giveBack();
        refreshOffer();
        noRoom = false;
        super.close();
        inventoryPanel.close();
        System.out.println("Vendor " + vendorName + ": sell window closed, " + returned + " offered items back in the bag");
        vendor = null;
    }

    // Every offered item back to the bag (or to overflow when the bag is full); how many.
    private int giveBack() {
        int returned = 0;
        for (Inventory.Placed placed : new ArrayList<>(offered.getItems())) {
            offered.remove(placed.item());
            if (!bag.add(placed.item())) {
                overflow.accept(placed.item());
            }
            returned++;
        }
        return returned;
    }

    // "Cancel": the offered items go back to the bag, the window stays open (whether the real
    // one also closes is unverified, spec 118). True if there was anything to give back.
    public boolean cancel() {
        if (offered.getItems().isEmpty()) {
            return false;
        }
        int returned = giveBack();
        changed("cancelled, " + returned + " offered items back in the bag");
        return true;
    }

    // The upper plaque's words for a vendor: "Nessa's Offer" ("Vendor's Offer" without a name).
    public static String plaqueFor(String name) {
        return (name == null || name.isEmpty() ? "Vendor" : name) + "'s Offer";
    }

    public String getVendorPlaque() {
        return vendorPlaque;
    }

    public UiButton getCancelButton() {
        return cancelButton;
    }

    // The hint shows while the window is open and nothing is offered.
    public boolean isHintShown() {
        return isOpen() && offered.getItems().isEmpty();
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
        offerStacks = payments(offer);
        acceptButton.setEnabled(!offer.isEmpty());
        cancelButton.setEnabled(!offered.getItems().isEmpty());
    }

    // The stacks the upper grid shows, in order from its cell (0,0) (one per cell).
    public List<Item> getOfferStacks() {
        return offerStacks;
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

    // The player's grid on the screen (in the lower field).
    public Rectangle gridBounds() {
        return new Rectangle(cellX(0), cellY(0), cellX(COLUMNS) - cellX(0), cellY(ROWS) - cellY(0));
    }

    // The vendor's grid on the screen (in the upper field).
    public Rectangle vendorGridBounds() {
        return new Rectangle(cellX(0), vendorCellY(0), cellX(COLUMNS) - cellX(0), vendorCellY(ROWS) - vendorCellY(0));
    }

    // One cell of the vendor's grid on the screen, counted from (0,0) along the rows: where the
    // offer's stack of that index lies.
    public Rectangle offerCellBounds(int index) {
        int column = index % COLUMNS;
        int row = index / COLUMNS;
        return new Rectangle(cellX(column), vendorCellY(row), cellX(column + 1) - cellX(column),
                vendorCellY(row + 1) - vendorCellY(row));
    }

    // The offer's area on the screen (the upper field).
    public Rectangle offerBounds() {
        return fieldBounds(true);
    }

    // The upper or the lower near-black field on the screen.
    public Rectangle fieldBounds(boolean upper) {
        int fieldTop = upper ? UPPER_TOP : LOWER_TOP;
        int fieldBottom = upper ? UPPER_BOTTOM : LOWER_BOTTOM;
        return new Rectangle(left + scaled(FIELD_LEFT), top + scaled(fieldTop), scaled(FIELD_RIGHT) - scaled(FIELD_LEFT),
                scaled(fieldBottom) - scaled(fieldTop));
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
        return new Rectangle(left + scaled(FRAME_LEFT), top + scaled(12), scaled(FRAME_RIGHT) - scaled(FRAME_LEFT),
                scaled(1070) - scaled(12));
    }

    // The header's plaque ("Sell") on the screen, its laurels left out.
    public Rectangle headerBounds() {
        return VendorHeader.plaque(frameMiddle(), left, top);
    }

    // The top bar on the screen (VendorSell's rows 12 to 75, the frame's width).
    public Rectangle barBounds() {
        return new Rectangle(left + scaled(FRAME_LEFT), top + scaled(BAR_TOP), scaled(FRAME_RIGHT) - scaled(FRAME_LEFT),
                scaled(BAR_BOTTOM) - scaled(BAR_TOP));
    }

    private static int frameMiddle() {
        return (scaled(FRAME_LEFT) + scaled(FRAME_RIGHT)) / 2;
    }

    // The plaque slot over the upper ("<Vendor>'s Offer") or the lower ("Your Offer") field.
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

    // The plaques' words, the hint on an empty grid and the red line of a refused trade (the
    // header is in the picture).
    private void drawTexts(Canvas canvas) {
        drawOnPlaque(canvas, vendorPlaque, UPPER_PLAQUE_TOP, UPPER_PLAQUE_BOTTOM, VENDOR_PLAQUE_TEXT);
        drawOnPlaque(canvas, YOUR_OFFER, LOWER_PLAQUE_TOP, LOWER_PLAQUE_BOTTOM, PLAYER_PLAQUE_TEXT);
        if (offered.getItems().isEmpty()) {
            drawHint(canvas);
        }
        if (noRoom) {
            canvas.setFontSize(UiText.TEXT_SIZE);
            Rectangle area = offerBounds();
            int width = canvas.getTextWidth(NO_ROOM_TEXT);
            UiText.drawShadowed(canvas, NO_ROOM_TEXT, area.x + (area.width - width) / 2, area.y + area.height - OFFER_PAD,
                    NO_ROOM);
        }
    }

    // A plaque's words in small capitals, centred on its slot: the capitals' middle on the
    // slot's middle.
    private void drawOnPlaque(Canvas canvas, String text, int plaqueTop, int plaqueBottom, Color colour) {
        int width = GameFont.smallCapsWidth(canvas, text, PLAQUE_TEXT_SIZE, true);
        int middle = left + (scaled(PLAQUE_LEFT) + scaled(PLAQUE_RIGHT)) / 2;
        int baseline = top + (scaled(plaqueTop) + scaled(plaqueBottom)) / 2 + capitalHeight(PLAQUE_TEXT_SIZE) / 2;
        GameFont.drawSmallCaps(canvas, middle - width / 2, baseline, text, PLAQUE_TEXT_SIZE, true, colour,
                UiText.SHADOW);
    }

    // "Place your items here to offer them to the vendor" in small capitals, centred on the
    // lower field (the real one: centre x 627, y 704 for a window centred on x 626 and a lower
    // field from y 572 to 838, spec 118).
    private void drawHint(Canvas canvas) {
        if (hintWidth < 0) {
            hintWidth = GameFont.smallCapsWidth(canvas, HINT, HINT_SIZE, true);
        }
        int middleX = (cellX(0) + cellX(COLUMNS)) / 2;
        int baseline = (cellY(0) + cellY(ROWS)) / 2 + capitalHeight(HINT_SIZE) / 2;
        GameFont.drawSmallCaps(canvas, middleX - hintWidth / 2, baseline, HINT, HINT_SIZE, true, HINT_TEXT,
                UiText.SHADOW);
    }

    // A cell of both grids: the near-black field's width over 12 columns (637 px / 12 = 53.08,
    // the real window's pitch on f008.png, spec 118), so the 12 cells fill the field as in the
    // real window (the bag's 53.29 px cell made the grid 3 px wider than the field).
    public static double cellSize() {
        return (scaled(FIELD_RIGHT) - scaled(FIELD_LEFT)) / (double) COLUMNS;
    }

    // A capital's height in the stand-in font: Dialog's capitals are 0.72 of its size.
    private static int capitalHeight(int size) {
        return (int) Math.round(size * 0.72);
    }

    // The offer in the upper grid: one stack per cell from (0,0) along the rows, its icon and
    // its count at the cell's top left (as a stack in the bag).
    private void drawOffer(Canvas canvas) {
        for (int i = 0; i < offerStacks.size() && i < COLUMNS * ROWS; i++) {
            Item stack = offerStacks.get(i);
            int column = i % COLUMNS;
            int row = i / COLUMNS;
            int x = cellX(column);
            int y = vendorCellY(row);
            int width = cellX(column + 1) - x;
            int height = vendorCellY(row + 1) - y;
            canvas.drawRectangle(x + 1, y + 1, width - 2, height - 2, OFFER_BACK);
            BufferedImage picture = ItemArt.of(stack.getBase());
            canvas.drawImage(picture, x + (width - picture.getWidth()) / 2, y + (height - picture.getHeight()) / 2);
            drawCount(canvas, String.valueOf(stack.getStackSize()), x + 4, y + COUNT_SIZE - 1);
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

    // The grids' place (from the window's corner): each centred in its field, the player's in
    // the lower one, the vendor's in the upper one.
    private static int gridOffsetX() {
        int field = scaled(FIELD_RIGHT) - scaled(FIELD_LEFT);
        return scaled(FIELD_LEFT) + (int) Math.round((field - COLUMNS * cellSize()) / 2);
    }

    private static int gridOffsetY(boolean upper) {
        int fieldTop = upper ? UPPER_TOP : LOWER_TOP;
        int field = scaled(upper ? UPPER_BOTTOM : LOWER_BOTTOM) - scaled(fieldTop);
        return scaled(fieldTop) + (int) Math.round((field - ROWS * cellSize()) / 2);
    }

    private int gridLeft() {
        return left + gridOffsetX();
    }

    private int gridTop() {
        return top + gridOffsetY(false);
    }

    private int vendorCellY(int row) {
        return top + gridOffsetY(true) + (int) Math.round(row * cellSize());
    }

    private int cellX(int column) {
        return gridLeft() + (int) Math.round(column * cellSize());
    }

    private int cellY(int row) {
        return gridTop() + (int) Math.round(row * cellSize());
    }

    private boolean isOverGrid(int x, int y) {
        return isOpen() && x >= cellX(0) && x < cellX(COLUMNS) && y >= cellY(0) && y < cellY(ROWS);
    }

    private int columnAt(int x) {
        return Math.max(0, Math.min(COLUMNS - 1, (int) ((x - gridLeft()) / cellSize())));
    }

    private int rowAt(int y) {
        return Math.max(0, Math.min(ROWS - 1, (int) ((y - gridTop()) / cellSize())));
    }

    // Top-left cell for an item held centred on the cursor, kept inside the grid (as the bag).
    private Point targetCell(Item item, int mouseX, int mouseY) {
        double column = (mouseX - gridLeft()) / cellSize() - item.getWidth() / 2.0;
        double row = (mouseY - gridTop()) / cellSize() - item.getHeight() / 2.0;
        int c = (int) Math.round(column);
        int r = (int) Math.round(row);
        return new Point(Math.max(0, Math.min(COLUMNS - item.getWidth(), c)), Math.max(0, Math.min(ROWS - item.getHeight(), r)));
    }

    // A tab of the buy window ("-1-", "-2-", "-3-"): the game's tab pieces (left end, middle,
    // right end) with its word. A click on it is the window's and does nothing.
    public static class Tab extends UiControl {
        private final String label;
        private final BufferedImage look;
        private int presses;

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

    // The close cross's pictures (normal, under the mouse).
    static BufferedImage[] closeCrossLooks() {
        return new BufferedImage[]{ImageLoader.load("poe/ui/common/ButtonCloseNormal.png"),
                ImageLoader.load("poe/ui/common/ButtonCloseHover.png")};
    }

    private static int scaled(double pictureLength) {
        return (int) Math.round(pictureLength * PICTURE_SCALE);
    }

    // The window's picture at PICTURE_SCALE with the header plaque and its word, and the grid's
    // cells (the bag's InventorySquare) laid in both fields, made once for every vendor.
    private static synchronized BufferedImage picture() {
        if (frame == null) {
            BufferedImage art = ImageLoader.load(ART + "VendorSell.png");
            UiPanel.countPicture();
            BufferedImage picture = ImageLoader.createCompatibleImage(scaled(art.getWidth()), scaled(art.getHeight()),
                    Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(picture);
            graphics.drawImage(ImageLoader.scaled(art, picture.getWidth(), picture.getHeight()), 0, 0, null);
            VendorHeader.draw(graphics, new Canvas(graphics), frameMiddle(), TITLE);
            BufferedImage square = InventoryPanel.load("InventorySquare");
            double cell = cellSize();
            for (boolean upper : new boolean[]{true, false}) {
                int gridY = gridOffsetY(upper);
                for (int row = 0; row < ROWS; row++) {
                    for (int column = 0; column < COLUMNS; column++) {
                        int x = gridOffsetX() + (int) Math.round(column * cell);
                        int y = gridY + (int) Math.round(row * cell);
                        int nextX = gridOffsetX() + (int) Math.round((column + 1) * cell);
                        int nextY = gridY + (int) Math.round((row + 1) * cell);
                        graphics.drawImage(square, x, y, nextX - x, nextY - y, null);
                    }
                }
            }
            graphics.dispose();
            frame = picture;
        }
        return frame;
    }
}
