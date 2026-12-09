package Exile.ui;

import Exile.items.Equipment;
import Exile.items.EquipmentSlot;
import Exile.GameRandom;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemArt;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.actors.PassiveAllocation;
import Exile.combat.Requirements;
import Exile.items.SocketColour;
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
// item back to the bag. Gems: click a socket of matching colour (or white) with a gem on
// the cursor to put it in (swapping with the gem there); right click a socketed gem to
// take it out.
// Currency: a stack sits in one cell with its count at the top left. A stack dropped on a
// stack of the same kind fills it (the rest stays on the cursor); Shift + click takes one
// off a stack. Right click on an orb (or a Scroll of Wisdom) starts using it: the cursor shows
// it, a left click on an item it can change applies it (the stack loses one; the scroll
// identifies an unidentified item), a second right click or Escape stops. Right click on a
// Portal Scroll casts Portal (the zone's cast, see ZoneScene.startPortalCast). Right click on a
// quest book (Book of Skill, Book of Regrets) uses it at once: it is gone and its points are given.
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
    // An item the character can't wear is refused with this line under the cursor for 2 s
    // (the project's words: the game only refuses the click).
    private static final String REFUSAL = "You do not meet the requirements for this item";
    private static final int REFUSAL_UPDATES = 120;
    private static final int REFUSAL_SIZE = 22;
    private static final Color REFUSAL_TEXT = new Color(230, 80, 70);
    private static final Color REFUSAL_BACK = new Color(0, 0, 0, 200);

    private static final Color GRID_BACK = new Color(12, 12, 14);
    // The thin lines between the bag's cells, as measured on the real picture (inventory.png).
    private static final Color GRID_LINE = new Color(64, 52, 37);
    private static final Color TITLE = new Color(60, 40, 20);
    private static final Color CAN_PLACE = new Color(60, 200, 80, 70);
    private static final Color CANNOT_PLACE = new Color(220, 50, 40, 80);
    private static final Color HOVER = new Color(255, 255, 255, 30);
    // Solid colours (cheaper to draw than see-through ones) measured on the real picture
    // (inventory.png, spec 081): every item in the bag lies on the same dark blue, whatever its
    // rarity, or on dark red when the character can't use it; an equipped item on a near black
    // that hides the slot's silhouette.
    private static final Color ITEM_BACK = new Color(4, 4, 29);
    private static final Color UNUSABLE_BACK = new Color(43, 4, 4);
    private static final Color EQUIPPED_BACK = new Color(8, 8, 10);
    // The title: the game's small capitals on the gold plaque (capitals 18 px high).
    private static final int TEXT_SIZE = 26;
    // Stack counts: white with a dark shadow at the cell's top left, as in the game (its serif,
    // digits 12 px high).
    private static final int COUNT_SIZE = 18;
    private static final int COUNT_LEFT = 4;
    private static final Color COUNT_SHADOW = new Color(0, 0, 0, 220);

    // The gold count under the equipment, at the bottom left of the upper part (picture pixels):
    // a coin pile and the number right-aligned on a dark strip just above the bag, placed and
    // coloured as in the real picture (inventory.png). The coin: the Gold item's own picture
    // (ItemVisualIdentity CurrencyGoldCoin, Art/2DItems/Currency/Ruthless/CoinPileTier2.dds).
    private static final int GOLD_LEFT = 9;
    private static final int GOLD_RIGHT = 192;
    private static final int GOLD_TOP = 804;
    private static final int GOLD_BOTTOM = 838;
    private static final int GOLD_TEXT_SIZE = 18;
    private static final Color GOLD_STRIP = new Color(0, 0, 0, 150);
    // The strip's 1 px edge, read on inventory.png (the brightest row of its top edge).
    public static final Color GOLD_FRAME = new Color(74, 64, 45);
    private static final int COIN_INSET = 6;
    private static final int COIN_SIZE = 22;
    private static final Color GOLD_TEXT = new Color(205, 176, 88);
    // The close button as in the real picture: 30 px, 21 px from the right edge, 52 px from the top.
    private static final double CLOSE_SCALE = 0.75;
    private static final int CLOSE_RIGHT = 31;
    private static final int CLOSE_TOP = 76;

    private static final String SOCKETS = "poe/ui/sockets/ItemsSocket";
    // Socket pictures by colour, and the link pictures (across and up/down).
    private final java.util.EnumMap<SocketColour, BufferedImage> socketPictures = new java.util.EnumMap<>(SocketColour.class);
    private final BufferedImage linkAcross;
    private final BufferedImage linkDown;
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
    // Updates the refusal line still shows (0: hidden).
    private int refusalLeft;
    private Rectangle lastRefusalBox;
    private int pickedColumn = -1;
    private int pickedRow = -1;
    private EquipmentSlot pickedSlot;
    // Rolls the modifiers when an orb is used.
    private final ItemGenerator orbs;
    // The stack of the orb being used (it stays in the bag until applied), or null.
    private Item using;
    // Shift: a click on a stack takes one off it.
    private boolean splitKeyHeld;
    // A right click on a Portal Scroll (set by the zone), or null.
    private java.util.function.Consumer<Item> portalUse;
    // The character's passive tree (set by the zone), for quest books; or null.
    private PassiveAllocation passives;
    // The character's gold (set by the zone), or null: then no count is drawn.
    private java.util.function.IntSupplier gold;
    private final BufferedImage coin = ImageLoader.scaled(ImageLoader.load("poe/ui/hud/CoinPileTier2.png"), COIN_SIZE,
            COIN_SIZE);
    // The coins' own pixels inside that picture (its edges are see-through), for measuring.
    private final Rectangle coinVisible = visibleBounds(coin);
    // The item under the mouse: only its sockets are drawn, as in the game.
    private Item hovered;
    // The count as last drawn, its box and the title's box (the scenarios read them).
    private String lastGoldText = "";
    private Rectangle lastGoldTextBox;
    private Rectangle lastTitleBox;

    public InventoryPanel(Inventory inventory, Equipment equipment) {
        this(inventory, equipment, new ItemGenerator(GameRandom.create("inventory items")));
    }

    public InventoryPanel(Inventory inventory, Equipment equipment, ItemGenerator orbs) {
        super((int) Math.round(WIDTH * INVENTORY_SCALE), Config.GAME_HEIGHT, (int) Math.round(TITLE_HEIGHT * INVENTORY_SCALE),
                Config.GAME_WIDTH - (int) Math.round(WIDTH * INVENTORY_SCALE), 0, INVENTORY_SCALE, false, true);
        this.inventory = inventory;
        this.equipment = equipment;
        this.orbs = orbs;
        for (SocketColour colour : SocketColour.values()) {
            socketPictures.put(colour, scaledPicture(ImageLoader.load(SOCKETS + colour.getArt() + ".png")));
        }
        linkAcross = scaledPicture(ImageLoader.load(SOCKETS + "Connection.png"));
        linkDown = turned(linkAcross);
    }

    // A right click: stops using an orb; takes the gem out of the socket under the cursor
    // (onto the cursor); or starts using the orb under the cursor.
    public boolean rightPress(int x, int y) {
        if (!isOpen()) {
            return false;
        }
        if (using != null) {
            stopUsing();
            return true;
        }
        Item.Socket socket = socketAt(x, y);
        if (socket != null && socket.getGem() != null && held == null) {
            held = socket.setGem(null);
            remember(null, -1, -1, null);
            return true;
        }
        if (held == null && isOverGrid(x, y)) {
            Inventory.Placed placed = inventory.at(columnAt(x), rowAt(y));
            if (placed != null && placed.item().getBase().isCurrency()) {
                ItemBase base = placed.item().getBase();
                if (ItemGenerator.isOrb(base)) {
                    using = placed.item();
                } else if (base == ItemBase.PORTAL_SCROLL && portalUse != null) {
                    // The zone starts the Portal cast (or refuses it); the scroll is spent
                    // when the portal opens, not now.
                    portalUse.accept(placed.item());
                }
                return true;
            }
            if (placed != null && placed.item().getBase().isQuestBook()) {
                useBook(placed.item());
                return true;
            }
        }
        return contains(x, y);
    }

    // A quest book right-clicked in the bag: it leaves the bag for good and gives its points
    // (Book of Skill: 1 passive skill point; Book of Regrets: 2 refund points). False if it
    // isn't in the bag or no character's tree is set.
    public boolean useBook(Item book) {
        if (passives == null || !book.getBase().isQuestBook() || placedOf(book) == null) {
            return false;
        }
        inventory.remove(book);
        passives.addPoints(book.getBase().getPassivePoints());
        passives.addRefundPoints(book.getBase().getRefundPoints());
        System.out.println(book.getName() + " used: " + passives.getUnspentPoints() + " passive points, "
                + passives.getRefundPoints() + " refund points");
        return true;
    }

    // The character's passive tree, which quest books add points to.
    public void setPassives(PassiveAllocation passives) {
        this.passives = passives;
    }

    // What a right click on a Portal Scroll does (the zone's cast), given the stack clicked.
    public void setPortalUse(java.util.function.Consumer<Item> use) {
        portalUse = use;
    }

    // Where the gold count shown comes from (the character's).
    public void setGold(java.util.function.IntSupplier source) {
        gold = source;
    }

    // A gold amount as the game writes it: thousands separated from 1 000 up ("1,250").
    public static String goldText(int amount) {
        return String.format(java.util.Locale.ROOT, "%,d", amount);
    }

    // The gold count as it was last drawn, or "" before.
    public String getLastGoldText() {
        return lastGoldText;
    }

    // The orb stack being used (the cursor shows it), or null.
    public Item getUsing() {
        return using;
    }

    public boolean isUsing() {
        return using != null;
    }

    // Stops using the orb: nothing is spent.
    public void stopUsing() {
        using = null;
    }

    // Shift held: a click on a stack takes one item off it.
    public void setSplitKeyHeld(boolean held) {
        splitKeyHeld = held;
    }

    @Override
    public void toggle() {
        super.toggle();
        stopUsing();
    }

    @Override
    public void close() {
        super.close();
        stopUsing();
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

    // Puts an item on the empty cursor (picked up from another window: the vendor's grid).
    public void hold(Item item) {
        held = item;
        remember(null, -1, -1, null);
    }

    // True while the item on the cursor was taken off an equipment slot (and not swapped since).
    public boolean isHeldFromEquipment() {
        return held != null && pickedSlot != null && held == lastPicked;
    }

    // A drop somewhere refused it: the item on the cursor goes back where it came from (its
    // equipment slot, its bag cell, or anywhere in the bag); with no room it stays held.
    public void returnHeld() {
        if (held == null) {
            return;
        }
        if (isHeldFromEquipment() && equipment.get(pickedSlot) == null && equipment.canEquip(pickedSlot, held)) {
            equipment.equip(pickedSlot, held);
            held = null;
            remember(null, -1, -1, null);
            return;
        }
        putBackInBag(held);
        remember(null, -1, -1, null);
    }

    // The bag entry under a screen point, or null (not over the grid, or an empty cell).
    public Inventory.Placed placedAt(int x, int y) {
        return isOverGrid(x, y) ? inventory.at(columnAt(x), rowAt(y)) : null;
    }

    // A bag cell's side on the screen (game pixels): other grids of the same cells use it.
    public static double cellSize() {
        return CELL * INVENTORY_SCALE;
    }

    @Override
    protected boolean clickInside(int x, int y, long time) {
        boolean isDouble = time - lastClickTime <= DOUBLE_CLICK_MILLIS
                && Math.abs(x - lastClickX) <= DOUBLE_CLICK_DISTANCE && Math.abs(y - lastClickY) <= DOUBLE_CLICK_DISTANCE;
        lastClickTime = time;
        lastClickX = x;
        lastClickY = y;
        // The refusal line belongs to the click that was refused: the next one ends it.
        refusalLeft = 0;
        if (using != null) {
            useOn(itemUnder(x, y));
            return contains(x, y);
        }
        if (held != null && held.getKind() == Item.Kind.GEM) {
            Item.Socket socket = socketAt(x, y);
            if (socket != null) {
                if (socket.getColour().accepts(held.getBase().getGem().getColour())) {
                    held = socket.setGem(held);
                    remember(null, -1, -1, null);
                }
                return true;
            }
        }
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
        } else if (equipment.fitsSlot(slot, held) && !equipment.meetsRequirements(held)) {
            // The slot would take it but the character is too weak or too low: it stays held.
            refuse(held);
        }
    }

    // An item the character can't wear: the short line under the cursor says why.
    private void refuse(Item item) {
        refusalLeft = REFUSAL_UPDATES;
        System.out.println("Inventory: " + item.getName() + " refused (" + Requirements.of(item) + " not met)");
    }

    // Called every update: the refusal line's time runs out.
    public void update() {
        if (refusalLeft > 0) {
            refusalLeft--;
        }
    }

    // True while the refusal line shows.
    public boolean isShowingRefusal() {
        return refusalLeft > 0;
    }

    public static String refusalText() {
        return REFUSAL;
    }

    // The orb in use on the item clicked: applied if it can change it (the stack loses one
    // and the orb is put away), else nothing happens and the orb stays on the cursor.
    private void useOn(Item target) {
        if (placedOf(using) == null) {
            stopUsing();
            return;
        }
        if (target == null || target == using || !orbs.applyOrb(using.getBase(), target)) {
            return;
        }
        equipment.refresh(target);
        using.setStackSize(using.getStackSize() - 1);
        if (using.getStackSize() == 0) {
            inventory.remove(using);
        }
        stopUsing();
    }

    // The bag's entry of an item, or null.
    private Inventory.Placed placedOf(Item item) {
        for (Inventory.Placed placed : inventory.getItems()) {
            if (placed.item() == item) {
                return placed;
            }
        }
        return null;
    }

    // The equipped or bag item at a point (not a gem in a socket), or null.
    private Item itemUnder(int x, int y) {
        EquipmentSlot slot = slotAt(x, y);
        if (slot != null) {
            return equipment.get(slot);
        }
        if (isOverGrid(x, y)) {
            Inventory.Placed placed = inventory.at(columnAt(x), rowAt(y));
            return placed == null ? null : placed.item();
        }
        return null;
    }

    private void clickGrid(int x, int y) {
        if (held == null) {
            Inventory.Placed placed = inventory.at(columnAt(x), rowAt(y));
            if (placed == null) {
                return;
            }
            if (splitKeyHeld && placed.item().getStackSize() >= 2) {
                // Shift + click: one comes off the stack (the game asks how many; one here).
                placed.item().setStackSize(placed.item().getStackSize() - 1);
                held = new Item(placed.item().getBase());
                remember(held, -1, -1, null);
                return;
            }
            inventory.remove(placed.item());
            held = placed.item();
            remember(held, placed.column(), placed.row(), null);
            return;
        }
        Point cell = targetCell(held, x, y);
        List<Inventory.Placed> inTheWay = inventory.overlapping(held, cell.x, cell.y);
        // A stack dropped on a stack of the same kind fills it; what doesn't fit stays held.
        // On a full stack nothing changes (no swap).
        if (inTheWay.size() == 1 && inTheWay.get(0).item().stacksWith(held)) {
            if (inTheWay.get(0).item().isFullStack()) {
                return;
            }
            inventory.merge(inTheWay.get(0), held);
            if (held.getStackSize() == 0) {
                held = null;
            }
            remember(null, -1, -1, null);
            return;
        }
        if (!inventory.fits(held, cell.x, cell.y, inTheWay.size() == 1 ? inTheWay.get(0).item() : null)) {
            return;
        }
        Item swapped = inTheWay.isEmpty() ? null : inTheWay.get(0).item();
        if (swapped != null) {
            inventory.remove(swapped);
        }
        inventory.place(held, cell.x, cell.y);
        inventory.joinFullStack(new Inventory.Placed(held, cell.x, cell.y));
        held = swapped;
        remember(null, -1, -1, null);
    }

    // Double click on an item in the bag: it goes to the slot that takes it, and what
    // was there goes back to the bag (where the item was, or anywhere it fits).
    private void autoEquip() {
        EquipmentSlot slot = equipment.bestSlotFor(held);
        if (slot == null) {
            if (equipment.refusedForRequirements(held)) {
                refuse(held);
            }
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
        String name = "Inventory";
        int titleWidth = GameFont.smallCapsWidth(canvas, name, TEXT_SIZE);
        GameFont.drawSmallCaps(canvas, x(TITLE_X) - titleWidth / 2, y(TITLE_Y), name, TEXT_SIZE, TITLE, null);
        int capitals = (int) Math.round(TEXT_SIZE * 0.66);
        lastTitleBox = new Rectangle(x(TITLE_X) - titleWidth / 2, y(TITLE_Y) - capitals, titleWidth, capitals);
        drawCloseButton(canvas, mouseX, mouseY);
        drawGold(canvas);

        // Sockets always show (user, 2026-11-30; the game shows them only on hover or with Alt).
        hovered = held == null ? itemUnder(mouseX, mouseY) : null;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = equipment.get(slot);
            if (item != null) {
                Rectangle frame = screenFrame(slot);
                drawItem(canvas, item, frame.x, frame.y, frame.width, frame.height, EQUIPPED_BACK, true);
            }
        }
        for (Inventory.Placed placed : inventory.getItems()) {
            Item item = placed.item();
            // The backing cell by cell, so the grid's lines run across the item as in the game.
            Color back = backOf(item);
            for (int column = placed.column(); column < placed.column() + item.getWidth(); column++) {
                for (int row = placed.row(); row < placed.row() + item.getHeight(); row++) {
                    canvas.drawRectangle(cellX(column) + 1, cellY(row) + 1, cellX(column + 1) - cellX(column) - 1,
                            cellY(row + 1) - cellY(row) - 1, back);
                }
            }
            drawItem(canvas, item, cellX(placed.column()), cellY(placed.row()),
                    cellX(placed.column() + item.getWidth()) - cellX(placed.column()),
                    cellY(placed.row() + item.getHeight()) - cellY(placed.row()), null, true);
        }
        drawPlacement(canvas, mouseX, mouseY);
    }

    // The bag's backing of an item: dark blue, or dark red when the character can't use it.
    private Color backOf(Item item) {
        return equipment.meetsRequirements(item) ? ITEM_BACK : UNUSABLE_BACK;
    }

    @Override
    protected int closeOffsetX() {
        return CLOSE_RIGHT;
    }

    @Override
    protected int closeOffsetY() {
        return CLOSE_TOP;
    }

    @Override
    protected double closeScale() {
        return CLOSE_SCALE;
    }

    // The gold count: the coin at the strip's left, the number at its right.
    private void drawGold(Canvas canvas) {
        if (gold == null) {
            return;
        }
        int stripLeft = x(GOLD_LEFT);
        int stripTop = y(GOLD_TOP);
        int stripWidth = x(GOLD_RIGHT) - stripLeft;
        int stripHeight = y(GOLD_BOTTOM) - stripTop;
        canvas.drawRectangle(stripLeft, stripTop, stripWidth, stripHeight, GOLD_STRIP);
        // Its thin dull-gold edge, as on the real strip (no atlas piece holds it).
        canvas.drawRectangle(stripLeft, stripTop, stripWidth, 1, GOLD_FRAME);
        canvas.drawRectangle(stripLeft, stripTop + stripHeight - 1, stripWidth, 1, GOLD_FRAME);
        canvas.drawRectangle(stripLeft, stripTop + 1, 1, stripHeight - 2, GOLD_FRAME);
        canvas.drawRectangle(stripLeft + stripWidth - 1, stripTop + 1, 1, stripHeight - 2, GOLD_FRAME);
        canvas.drawImage(coin, stripLeft + COIN_INSET, stripTop + (stripHeight - coin.getHeight()) / 2);
        lastGoldText = goldText(gold.getAsInt());
        int textWidth = GameFont.width(canvas, lastGoldText, GOLD_TEXT_SIZE, false);
        int textX = stripLeft + stripWidth - 6 - textWidth;
        int digitHeight = (int) Math.round(GOLD_TEXT_SIZE * 0.66);
        int baseline = stripTop + (stripHeight + digitHeight) / 2;
        GameFont.draw(canvas, textX, baseline, lastGoldText, GOLD_TEXT_SIZE, false, GOLD_TEXT, null);
        lastGoldTextBox = new Rectangle(textX, baseline - digitHeight, textWidth, digitHeight);
    }

    // The item on the cursor; drawn last, above everything else on the screen.
    // An orb in use is drawn the same way, centred on the cursor (it stays in the bag until used).
    public void drawHeld(Canvas canvas, int mouseX, int mouseY) {
        int below = mouseY + 24;
        if (held != null) {
            BufferedImage picture = ItemArt.of(held.getBase());
            int x = mouseX - picture.getWidth() / 2;
            int y = mouseY - picture.getHeight() / 2;
            canvas.drawImage(picture, x, y);
            drawSockets(canvas, held, new Rectangle(x, y, picture.getWidth(), picture.getHeight()));
            drawCount(canvas, held, x, y);
            below = y + picture.getHeight() + 6;
        } else if (using != null && isOpen()) {
            BufferedImage orb = ItemArt.of(using.getBase());
            canvas.drawImage(orb, mouseX - orb.getWidth() / 2, mouseY - orb.getHeight() / 2);
        }
        if (isShowingRefusal() && isOpen()) {
            drawRefusal(canvas, mouseX, below);
        }
    }

    // The refusal line on a dark strip, centred under the cursor (and the item it holds),
    // kept inside the screen.
    private void drawRefusal(Canvas canvas, int centreX, int top) {
        canvas.setFontSize(REFUSAL_SIZE);
        int width = canvas.getTextWidth(REFUSAL) + 20;
        int height = REFUSAL_SIZE + 12;
        int x = Math.max(4, Math.min(centreX - width / 2, Config.GAME_WIDTH - width - 4));
        int y = Math.max(4, Math.min(top, Config.GAME_HEIGHT - height - 4));
        lastRefusalBox = new Rectangle(x, y, width, height);
        canvas.drawRectangle(x, y, width, height, REFUSAL_BACK);
        canvas.drawString(x + 10, y + height - 9, REFUSAL, REFUSAL_TEXT);
    }

    // Where the refusal line was last drawn (the scenarios log it), or null.
    public Rectangle getLastRefusalBox() {
        return isShowingRefusal() ? lastRefusalBox : null;
    }

    // The item under the cursor (for its tooltip), or null. While an orb is in use the
    // tooltips stay, to see what it would change.
    public Item itemAt(int mouseX, int mouseY) {
        if (!isOpen() || held != null) {
            return null;
        }
        Item.Socket socket = socketAt(mouseX, mouseY);
        if (socket != null && socket.getGem() != null) {
            return socket.getGem();
        }
        return itemUnder(mouseX, mouseY);
    }

    // Where the held item would go (green: it can, red: it can't), or the cell under the cursor.
    // A gem held over a socket shows whether it fits that socket.
    private void drawPlacement(Canvas canvas, int mouseX, int mouseY) {
        if (held != null && held.getKind() == Item.Kind.GEM) {
            Object[] target = socketTargetAt(mouseX, mouseY);
            if (target != null) {
                boolean fits = ((Item.Socket) target[0]).getColour().accepts(held.getBase().getGem().getColour());
                canvas.drawRectangle((Rectangle) target[1], fits ? CAN_PLACE : CANNOT_PLACE);
                return;
            }
        }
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
            boolean ok = inventory.fits(held, cell.x, cell.y, inTheWay.size() == 1 ? inTheWay.get(0).item() : null)
                    && !(inTheWay.size() == 1 && inTheWay.get(0).item().stacksWith(held) && inTheWay.get(0).item().isFullStack());
            canvas.drawRectangle(cellX(cell.x), cellY(cell.y), cellX(cell.x + held.getWidth()) - cellX(cell.x),
                    cellY(cell.y + held.getHeight()) - cellY(cell.y), ok ? CAN_PLACE : CANNOT_PLACE);
        } else {
            // The free cell under the cursor, or every cell of the item there (the stash
            // window shows its cells the same way).
            Inventory.Placed under = inventory.at(columnAt(mouseX), rowAt(mouseY));
            int column = under == null ? columnAt(mouseX) : under.column();
            int row = under == null ? rowAt(mouseY) : under.row();
            int width = under == null ? 1 : under.item().getWidth();
            int height = under == null ? 1 : under.item().getHeight();
            canvas.drawRectangle(cellX(column), cellY(row), cellX(column + width) - cellX(column),
                    cellY(row + height) - cellY(row), HOVER);
        }
    }

    // An item in a cell area on the game's dark blue backing (red when the character can't use it),
    // its picture centred, its sockets and stack count over it. (The stash's grid draws its items
    // this way too.)
    void drawItem(Canvas canvas, Item item, int x, int y, int width, int height) {
        drawItem(canvas, item, x, y, width, height, backOf(item));
    }

    // The same on a backing of another colour (the vendor's blue and red cells).
    void drawItem(Canvas canvas, Item item, int x, int y, int width, int height, Color back) {
        drawItem(canvas, item, x, y, width, height, back, true);
    }

    private void drawItem(Canvas canvas, Item item, int x, int y, int width, int height, Color back,
                          boolean sockets) {
        if (back != null) {
            canvas.drawRectangle(x + 1, y + 1, width - 2, height - 2, back);
        }
        BufferedImage picture = ItemArt.of(item.getBase());
        canvas.drawImage(picture, x + (width - picture.getWidth()) / 2, y + (height - picture.getHeight()) / 2);
        if (sockets) {
            drawSockets(canvas, item, new Rectangle(x, y, width, height));
        }
        drawCount(canvas, item, x, y);
    }

    // The stack count's font, for the capture scenarios' notes.
    public static String countFontText() {
        return "Java serif " + COUNT_SIZE + " px, white, a 1 px dark outline, at +" + COUNT_LEFT + ",+"
                + countBaseline() + " (baseline) from the cell's corner";
    }

    private static int countBaseline() {
        return (int) Math.round(COUNT_SIZE * 0.66) + 4;
    }

    // A stack of 2 or more: its count at the top left of the cell.
    private static void drawCount(Canvas canvas, Item item, int x, int y) {
        if (item.getStackSize() < 2) {
            return;
        }
        Font old = canvas.getFont();
        canvas.setFont(GameFont.serif(COUNT_SIZE, false));
        String count = String.valueOf(item.getStackSize());
        int textX = x + COUNT_LEFT;
        int textY = y + countBaseline();
        // A dark outline all round, so the digits read over the item's picture too.
        canvas.drawString(textX + 1, textY + 1, count, COUNT_SHADOW);
        canvas.drawString(textX - 1, textY + 1, count, COUNT_SHADOW);
        canvas.drawString(textX + 1, textY - 1, count, COUNT_SHADOW);
        canvas.drawString(textX - 1, textY - 1, count, COUNT_SHADOW);
        canvas.drawString(textX, textY, count, Color.WHITE);
        canvas.setFont(old);
    }

    // The sockets of an item drawn over it, with their links and the gems in them.
    private void drawSockets(Canvas canvas, Item item, Rectangle area) {
        List<Item.Socket> sockets = item.getSockets();
        if (sockets.isEmpty()) {
            return;
        }
        Rectangle[] places = socketPlaces(item, area);
        for (int i = 0; i + 1 < sockets.size(); i++) {
            if (item.isLinkedToNext(i)) {
                Rectangle a = places[i];
                Rectangle b = places[i + 1];
                boolean across = a.y == b.y;
                BufferedImage link = across ? linkAcross : linkDown;
                int cx = (a.x + b.x + a.width) / 2;
                int cy = (a.y + b.y + a.height) / 2;
                canvas.drawImage(link, cx - link.getWidth() / 2, cy - link.getHeight() / 2);
            }
        }
        for (int i = 0; i < sockets.size(); i++) {
            Rectangle place = places[i];
            canvas.drawImage(socketPictures.get(sockets.get(i).getColour()), place.x, place.y);
            Item gem = sockets.get(i).getGem();
            if (gem != null) {
                BufferedImage gemPicture = ItemArt.of(gem.getBase());
                int inset = place.width / 8;
                canvas.drawImage(gemPicture, place.x + inset, place.y + inset, place.width - 2 * inset, place.height - 2 * inset);
            }
        }
    }

    // Where each socket of an item sits: one per cell, in the game's order (a single
    // column top to bottom; two columns zigzag: left-right, then right-left, ...).
    private Rectangle[] socketPlaces(Item item, Rectangle area) {
        double cell = CELL * INVENTORY_SCALE;
        int size = socketPictures.get(SocketColour.RED).getWidth();
        double left = area.x + (area.width - item.getWidth() * cell) / 2;
        double top = area.y + (area.height - item.getHeight() * cell) / 2;
        Rectangle[] places = new Rectangle[item.getSockets().size()];
        for (int i = 0; i < places.length; i++) {
            int column;
            int row;
            if (item.getWidth() == 1) {
                column = 0;
                row = i;
            } else {
                row = i / 2;
                column = row % 2 == 0 ? i % 2 : 1 - i % 2;
            }
            int cx = (int) Math.round(left + (column + 0.5) * cell);
            int cy = (int) Math.round(top + (row + 0.5) * cell);
            places[i] = new Rectangle(cx - size / 2, cy - size / 2, size, size);
        }
        return places;
    }

    // The socket under the cursor, on any shown item (equipped or in the bag), or null.
    private Item.Socket socketAt(int x, int y) {
        Object[] target = socketTargetAt(x, y);
        return target == null ? null : (Item.Socket) target[0];
    }

    // The socket under the cursor and its place on the screen ({socket, rectangle}), or null.
    private Object[] socketTargetAt(int x, int y) {
        if (!isOpen()) {
            return null;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Item item = equipment.get(slot);
            if (item != null) {
                Object[] target = socketAt(item, screenFrame(slot), x, y);
                if (target != null) {
                    return target;
                }
            }
        }
        for (Inventory.Placed placed : inventory.getItems()) {
            Rectangle area = new Rectangle(cellX(placed.column()), cellY(placed.row()),
                    cellX(placed.column() + placed.item().getWidth()) - cellX(placed.column()),
                    cellY(placed.row() + placed.item().getHeight()) - cellY(placed.row()));
            Object[] target = socketAt(placed.item(), area, x, y);
            if (target != null) {
                return target;
            }
        }
        return null;
    }

    private Object[] socketAt(Item item, Rectangle area, int x, int y) {
        Rectangle[] places = socketPlaces(item, area);
        for (int i = 0; i < places.length; i++) {
            if (places[i].contains(x, y)) {
                return new Object[]{item.getSockets().get(i), places[i]};
            }
        }
        return null;
    }

    private static BufferedImage scaledPicture(BufferedImage image) {
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * INVENTORY_SCALE),
                (int) Math.round(image.getHeight() * INVENTORY_SCALE));
    }

    // The picture turned a quarter (for links between sockets above each other).
    private static BufferedImage turned(BufferedImage image) {
        BufferedImage turned = ImageLoader.createCompatibleImage(image.getHeight(), image.getWidth(), Transparency.TRANSLUCENT);
        Graphics2D g = turned.createGraphics();
        g.translate(image.getHeight(), 0);
        g.rotate(Math.PI / 2);
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return turned;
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

    // The screen box of the item under the cursor (its equipment slot, or its cells in the bag),
    // which its tooltip sits over; null when no item is there.
    public Rectangle itemBoxAt(int mouseX, int mouseY) {
        if (!isOpen()) {
            return null;
        }
        EquipmentSlot slot = slotAt(mouseX, mouseY);
        if (slot != null) {
            return equipment.get(slot) == null ? null : screenFrame(slot);
        }
        Inventory.Placed placed = isOverGrid(mouseX, mouseY) ? inventory.at(columnAt(mouseX), rowAt(mouseY)) : null;
        if (placed == null) {
            return null;
        }
        Item item = placed.item();
        return new Rectangle(cellX(placed.column()), cellY(placed.row()),
                cellX(placed.column() + item.getWidth()) - cellX(placed.column()),
                cellY(placed.row() + item.getHeight()) - cellY(placed.row()));
    }

    // Where the bottom of a tooltip goes for the bag item under the cursor: above the item's
    // cells, so the tooltip doesn't hide it (or its stack count).
    public int tooltipBottom(int mouseX, int mouseY) {
        if (isOverGrid(mouseX, mouseY)) {
            Inventory.Placed placed = inventory.at(columnAt(mouseX), rowAt(mouseY));
            if (placed != null) {
                return Math.min(mouseY, cellY(placed.row()));
            }
        }
        return mouseY;
    }

    // Boxes on the screen (game pixels), for the capture scenarios' measurements: an
    // equipment slot, a bag cell, the whole grid, the title bar, the gold strip and coin.
    public Rectangle slotBox(EquipmentSlot slot) {
        return screenFrame(slot);
    }

    public Rectangle cellBox(int column, int row) {
        return new Rectangle(cellX(column), cellY(row), cellX(column + 1) - cellX(column), cellY(row + 1) - cellY(row));
    }

    public Rectangle gridBox() {
        return new Rectangle(cellX(0), cellY(0), cellX(Inventory.COLUMNS) - cellX(0), cellY(Inventory.ROWS) - cellY(0));
    }

    public Rectangle titleBarBox() {
        return new Rectangle(left, top, title.getWidth(), title.getHeight());
    }

    public Rectangle goldStripBox() {
        return new Rectangle(x(GOLD_LEFT), y(GOLD_TOP), x(GOLD_RIGHT) - x(GOLD_LEFT), y(GOLD_BOTTOM) - y(GOLD_TOP));
    }

    // The coins as seen: their own pixels, not the picture's see-through edges.
    public Rectangle coinBox() {
        Rectangle strip = goldStripBox();
        return new Rectangle(strip.x + COIN_INSET + coinVisible.x,
                strip.y + (strip.height - coin.getHeight()) / 2 + coinVisible.y, coinVisible.width, coinVisible.height);
    }

    // The box of a picture's pixels that are not (nearly) see-through.
    private static Rectangle visibleBounds(BufferedImage image) {
        int left = image.getWidth();
        int top = image.getHeight();
        int right = -1;
        int bottom = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) > 64) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return right < 0 ? new Rectangle(0, 0, image.getWidth(), image.getHeight())
                : new Rectangle(left, top, right - left + 1, bottom - top + 1);
    }

    // The gold number's box as last drawn (left edge to right edge, digits' top to baseline), or null.
    public Rectangle getLastGoldTextBox() {
        return lastGoldTextBox;
    }

    // The title's box as last drawn (left edge to right edge, capitals' top to baseline), or null.
    public Rectangle getLastTitleBox() {
        return lastTitleBox;
    }

    // The middle of a bag cell on the screen (for scripted clicks).
    public Point cellCentre(int column, int row) {
        return new Point((cellX(column) + cellX(column + 1)) / 2, (cellY(row) + cellY(row + 1)) / 2);
    }

    // The middle of an equipment slot on the screen (for scripted clicks).
    public Point slotCentre(EquipmentSlot slot) {
        Rectangle frame = screenFrame(slot);
        return new Point(frame.x + frame.width / 2, frame.y + frame.height / 2);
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
        // The bag's cells (InventorySquare) at their screen size, each picture pixel taken whole:
        // shrinking the whole panel at once blurred the cells' 1 px edge lines to half their colour
        // (rgb 29,22,13 against the real picture's 64,52,37).
        // Even so the piece's own edge stays darker than the real picture's lines: the squares are
        // laid 1 px apart on a backing of the real lines' colour, which shows between them.
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        BufferedImage square = load("InventorySquare");
        int bodyTop = (int) Math.round(TITLE_HEIGHT * INVENTORY_SCALE);
        int gridLeft = (int) Math.round(GRID_LEFT * INVENTORY_SCALE);
        int gridTop = (int) Math.round(GRID_TOP * INVENTORY_SCALE) - bodyTop;
        int gridRight = (int) Math.round((GRID_LEFT + Inventory.COLUMNS * CELL) * INVENTORY_SCALE);
        int gridBottom = (int) Math.round((GRID_TOP + Inventory.ROWS * CELL) * INVENTORY_SCALE) - bodyTop;
        sg.setColor(GRID_LINE);
        sg.fillRect(gridLeft, gridTop, gridRight - gridLeft, gridBottom - gridTop);
        for (int row = 0; row < Inventory.ROWS; row++) {
            for (int column = 0; column < Inventory.COLUMNS; column++) {
                int cx = (int) Math.round((GRID_LEFT + column * CELL) * INVENTORY_SCALE);
                int cy = (int) Math.round((GRID_TOP + row * CELL) * INVENTORY_SCALE) - bodyTop;
                int nextX = (int) Math.round((GRID_LEFT + (column + 1) * CELL) * INVENTORY_SCALE);
                int nextY = (int) Math.round((GRID_TOP + (row + 1) * CELL) * INVENTORY_SCALE) - bodyTop;
                sg.drawImage(square, cx + 1, cy + 1, nextX - cx - 1, nextY - cy - 1, null);
            }
        }
        sg.dispose();
        return scaled;
    }

    static BufferedImage load(String name) {
        return ImageLoader.load(ART + name + ".png");
    }
}
