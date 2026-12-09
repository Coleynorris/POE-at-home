package Exile.ui;

import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemArt;
import Exile.actors.Player;
import Exile.world.QuestFlags;
import Exile.items.QuestRewards;
import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

// The window where the player picks the reward of a quest (TODO D04), as PoE 1 shows it after
// a quest reward row of an NPC's list: the game's GenericRewardBackground (a dark panel under
// a gold crest), the quest's name in gold, then one cell per offered item in a row (its icon
// in a slot, its name under it) and a "Close" button. Hover shows the item's tooltip (a gem:
// the inventory's gem tooltip, level 1); a click on an item takes it: it goes into the bag,
// the offer's taken flag is set for good and the window closes. An item the game doesn't have
// yet is greyed out, says so in its tooltip and refuses the click.
// A frameless panel of the UI kit: a click on it is its own. While it is open the window takes
// every click (NpcTalkPanel), so none walks the player.
public class QuestRewardWindow extends UiPanel {
    // The picture's scale: the 68 % of the NPC panel leaves 526 px inside the frame, too narrow
    // for three 28 px names side by side, so the window is drawn larger (the spec allows it).
    public static final double PICTURE_SCALE = 0.9;
    // The top edge (TODO D04: about y = 150, unverified).
    public static final int TOP = 150;
    private static final String PICTURE = "poe/ui/npc/GenericRewardBackground.png";
    // The dark inside of the frame on the picture (atlas pixels, measured on the picture): it
    // runs from column 38 to 812, from row 162 down to row 360. Rows 230 to 300 are plain dark
    // between the side borders: that band is stretched when the content needs more height.
    private static final int INSIDE_LEFT = 38;
    private static final int INSIDE_RIGHT = 812;
    private static final int INSIDE_TOP = 162;
    private static final int INSIDE_BOTTOM = 360;
    private static final int BAND_TOP = 230;
    private static final int BAND_BOTTOM = 300;
    // Layout inside (game pixels).
    private static final int PAD = 12;
    private static final int TITLE_LINE = 40;
    private static final int MOST_PER_ROW = 4;
    private static final int WIDEST_CELL = 232;
    private static final int SLOT = 64;
    private static final int NAME_LINE = 32;
    private static final int NAME_GAP = 6;
    private static final int CELL_GAP = 10;
    private static final int CLOSE_WIDTH = 180;
    // Looks.
    private static final Color NAME_NOT_BUILT = new Color(120, 116, 108);
    private static final Color HOVER_RIM = new Color(255, 236, 190, 210);
    private static final Color GREY_VEIL = new Color(20, 20, 20, 150);
    private static final Color TIP_BACK = new Color(0, 0, 0, 225);
    private static final Color TIP_RIM = new Color(132, 98, 52);
    private static final Color TIP_REASON = new Color(210, 120, 90);
    private static final int TIP_PAD = 14;
    private static final int TIP_GAP = 8;

    private static BufferedImage source;

    // What a take did (the logs and the scenarios read it).
    public enum Result { TAKEN, ALREADY_TAKEN, NOT_BUILT, INVENTORY_FULL, NO_ITEM }

    private final QuestRewards.Offer offer;
    private final QuestFlags flags;
    private final Inventory inventory;
    private final Player player;
    private final String title;
    private final List<Cell> cells = new ArrayList<>();
    private final UiButton closeButton;
    private final BufferedImage frame;
    // Closes the window (the talk panel forgets it).
    private final Runnable onClose;
    // The last take's result, and the item taken.
    private Result lastResult;
    private Item lastTaken;

    // items: the offer's items for the character's class; player: for the gem tooltips (null in
    // tests with no character: no tooltip).
    public QuestRewardWindow(QuestRewards.Offer offer, List<QuestRewards.Offered> items, String title, QuestFlags flags,
                             Inventory inventory, Player player, Runnable onClose) {
        super(width(), height(items), (Config.GAME_WIDTH - width()) / 2, TOP);
        this.offer = offer;
        this.flags = flags;
        this.inventory = inventory;
        this.player = player;
        this.title = title;
        this.onClose = onClose;
        int perRow = perRow(items);
        int cellWidth = cellWidth(items);
        int insideLeft = scaled(INSIDE_LEFT);
        int cellHeight = cellHeight(items);
        int cellsTop = cellsTop();
        for (int i = 0; i < items.size(); i++) {
            int row = i / perRow;
            int inRow = Math.min(perRow, items.size() - row * perRow);
            int rowLeft = insideLeft + (insideWidth() - inRow * cellWidth - (inRow - 1) * CELL_GAP) / 2;
            int column = i % perRow;
            int index = i;
            cells.add(add(new Cell(this, rowLeft + column * (cellWidth + CELL_GAP), cellsTop + row * (cellHeight + CELL_GAP),
                    cellWidth, cellHeight, items.get(i), () -> take(index))));
        }
        int buttonTop = cellsTop + rows(items) * (cellHeight + CELL_GAP) - CELL_GAP + PAD;
        closeButton = add(new UiButton(this, (getWidth() - CLOSE_WIDTH) / 2, buttonTop, CLOSE_WIDTH, "Close", this::closeWindow));
        frame = drawFrame();
    }

    public QuestRewards.Offer getOffer() {
        return offer;
    }

    public String getWindowTitle() {
        return title;
    }

    public List<Cell> getCells() {
        return List.copyOf(cells);
    }

    public UiButton getCloseButton() {
        return closeButton;
    }

    public Result getLastResult() {
        return lastResult;
    }

    public Item getLastTaken() {
        return lastTaken;
    }

    // The cell under a screen point, or null.
    public Cell cellAt(int x, int y) {
        for (Cell cell : cells) {
            if (cell.contains(x, y)) {
                return cell;
            }
        }
        return null;
    }

    @Override
    public String describe() {
        return "quest reward window";
    }

    void show() {
        if (!isOpen()) {
            toggle();
        }
    }

    private void closeWindow() {
        System.out.println("Quest reward " + offer.getId() + ": window closed without taking anything");
        onClose.run();
    }

    // Takes the item of cell n (0 first): into the first free place of the bag, then the
    // offer's flag is set and the window closes. Refused (the window stays open) when the item
    // isn't built or the bag has no room; refused when the offer was already taken.
    public Result take(int n) {
        if (n < 0 || n >= cells.size()) {
            return finish(Result.NO_ITEM, "no item " + n);
        }
        QuestRewards.Offered offered = cells.get(n).offered;
        if (offer.isTaken(flags)) {
            return finish(Result.ALREADY_TAKEN, "refused: already taken (" + offer.takenFlag() + " is set)");
        }
        if (!offered.isBuilt()) {
            return finish(Result.NOT_BUILT, "not built: refused (" + offered.name() + ", " + offered.reward().baseId() + ")");
        }
        Item item = offered.makeItem();
        if (!inventory.add(item)) {
            return finish(Result.INVENTORY_FULL, "refused: inventory full (" + offered.name() + ")");
        }
        lastTaken = item;
        if (offer.takenFlag() != null) {
            flags.set(offer.takenFlag());
        }
        String level = item.getKind() == Item.Kind.GEM ? " level " + item.getGemLevel() : "";
        Result result = finish(Result.TAKEN, "took " + offered.name() + level + " (T:questrewards r"
                + offered.reward().row() + "), set " + offer.takenFlag());
        onClose.run();
        return result;
    }

    private Result finish(Result result, String line) {
        lastResult = result;
        System.out.println("Quest reward " + offer.getId() + ": " + line);
        return result;
    }

    @Override
    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!isOpen()) {
            return;
        }
        canvas.drawImage(frame, left, top);
        super.draw(canvas, mouseX, mouseY);
        Cell hovered = cellAt(mouseX, mouseY);
        if (hovered != null) {
            drawTooltip(canvas, hovered, mouseX, mouseY);
        }
    }

    // A gem: the inventory's gem tooltip for the item as it would be taken (level 1). An item
    // not built: its name and why it can't be taken. Either hangs just under the window, beside
    // the mouse: above it, the box would lie on the window's title, which shows through it.
    private void drawTooltip(Canvas canvas, Cell cell, int mouseX, int mouseY) {
        int below = top + getHeight() + TIP_GAP;
        if (cell.offered.isBuilt() && player != null) {
            // ItemTooltip puts the box's bottom 12 px above the point it is given.
            ItemTooltip.draw(canvas, cell.item, mouseX, below + ItemTooltip.heightOf(cell.item, player) + 12, player);
            return;
        }
        String reason = cell.offered.reason();
        canvas.setFontSize(UiText.TEXT_SIZE);
        int width = Math.max(canvas.getTextWidth(cell.offered.name()), canvas.getTextWidth(reason)) + 2 * TIP_PAD;
        int height = 2 * UiText.LINE_HEIGHT + 2 * TIP_PAD;
        int x = Math.max(0, Math.min(Config.GAME_WIDTH - width, mouseX + 24));
        int y = below;
        canvas.drawRectangle(x, y, width, height, TIP_BACK);
        canvas.drawRectangleOutline(x, y, width, height, 2, TIP_RIM);
        UiText.drawShadowed(canvas, cell.offered.name(), x + TIP_PAD, y + TIP_PAD + UiText.TEXT_SIZE, NAME_NOT_BUILT);
        UiText.drawShadowed(canvas, reason, x + TIP_PAD, y + TIP_PAD + UiText.LINE_HEIGHT + UiText.TEXT_SIZE, TIP_REASON);
    }

    // The window's lines of text and cells (for the notes).
    public Rectangle titleBounds() {
        return new Rectangle(left + scaled(INSIDE_LEFT), top + scaled(INSIDE_TOP) + PAD, insideWidth(), TITLE_LINE);
    }

    // The background (stretched where needed) with the title, drawn once.
    private BufferedImage drawFrame() {
        BufferedImage picture = ImageLoader.createCompatibleImage(getWidth(), getHeight(), Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        BufferedImage art = source();
        int topPart = scaled(BAND_TOP);
        int bottomPart = scaled(art.getHeight() - BAND_BOTTOM);
        int width = getWidth();
        // The crest and the frame's top down to the band, the band stretched, the frame's bottom.
        graphics.drawImage(art, 0, 0, width, topPart, 0, 0, art.getWidth(), BAND_TOP, null);
        graphics.drawImage(art, 0, topPart, width, getHeight() - bottomPart, 0, BAND_TOP, art.getWidth(), BAND_BOTTOM, null);
        graphics.drawImage(art, 0, getHeight() - bottomPart, width, getHeight(), 0, BAND_BOTTOM, art.getWidth(),
                art.getHeight(), null);
        canvas.setFontSize(UiText.TEXT_SIZE);
        FontMetrics font = graphics.getFontMetrics();
        int titleTop = scaled(INSIDE_TOP) + PAD;
        int baseline = titleTop + (TITLE_LINE - font.getAscent() - font.getDescent()) / 2 + font.getAscent();
        UiText.drawShadowed(canvas, title, (width - canvas.getTextWidth(title)) / 2, baseline, UiText.GOLD);
        graphics.dispose();
        UiPanel.countPicture();
        return picture;
    }

    // One offered item: its slot with the icon, its name under it (wrapped to the cell). A
    // built item lights up under the mouse; one not built is greyed out.
    public static class Cell extends UiControl {
        private final QuestRewards.Offered offered;
        // The item as it would be taken (null when not built), for the tooltip.
        private final Item item;
        private final Runnable onClick;
        private final BufferedImage look;
        private final List<String> nameLines;
        private boolean armed;
        private boolean hovered;

        private Cell(UiPanel panel, int x, int y, int width, int height, QuestRewards.Offered offered, Runnable onClick) {
            super(panel, x, y, width, height);
            this.offered = offered;
            this.item = offered.makeItem();
            this.onClick = onClick;
            nameLines = UiText.wrap(offered.name(), width);
            look = drawLook();
        }

        public QuestRewards.Offered getOffered() {
            return offered;
        }

        public String getName() {
            return offered.name();
        }

        public boolean isAvailable() {
            return offered.isBuilt();
        }

        public List<String> getNameLines() {
            return nameLines;
        }

        // The icon's slot on the screen.
        public Rectangle slotBounds() {
            return new Rectangle(screenX() + (width - SLOT) / 2, screenY(), SLOT, SLOT);
        }

        @Override
        public String describe() {
            return "reward " + offered.name();
        }

        // The click counts when the button is let go over the same cell (as the kit's buttons).
        @Override
        protected void press(int pointX, int pointY) {
            armed = true;
            hovered = true;
        }

        @Override
        protected void update(int mouseX, int mouseY, boolean held) {
            hovered = contains(mouseX, mouseY);
            if (armed && !held) {
                armed = false;
                if (hovered) {
                    onClick.run();
                }
            }
        }

        @Override
        protected void reset() {
            armed = false;
            hovered = false;
        }

        @Override
        protected void draw(Canvas canvas, int mouseX, int mouseY) {
            canvas.drawImage(look, screenX(), screenY());
            if (contains(mouseX, mouseY) && offered.isBuilt()) {
                Rectangle slot = slotBounds();
                canvas.drawRectangleOutline(slot.x - 2, slot.y - 2, slot.width + 4, slot.height + 4, 2, HOVER_RIM);
            }
        }

        private BufferedImage drawLook() {
            BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(picture);
            Canvas canvas = new Canvas(graphics);
            int slotX = (width - SLOT) / 2;
            UiPanel.drawInset(canvas, slotX, 0, SLOT, SLOT);
            if (item != null) {
                BufferedImage icon = ItemArt.of(item.getBase());
                // A 2 x 2 book is larger than the slot: it is shrunk to fit inside it.
                double fit = Math.min(1, (SLOT - 8.0) / Math.max(icon.getWidth(), icon.getHeight()));
                int iconWidth = (int) Math.round(icon.getWidth() * fit);
                int iconHeight = (int) Math.round(icon.getHeight() * fit);
                canvas.drawImage(icon, slotX + (SLOT - iconWidth) / 2, (SLOT - iconHeight) / 2, iconWidth, iconHeight);
            } else {
                // Flasks, books and gems not built are shown by name only: a dimmed slot.
                canvas.drawRectangle(slotX + 4, 4, SLOT - 8, SLOT - 8, GREY_VEIL);
            }
            canvas.setFontSize(UiText.TEXT_SIZE);
            FontMetrics font = graphics.getFontMetrics();
            Color colour = !offered.isBuilt() ? NAME_NOT_BUILT
                    : item.getBase().isQuestBook() ? ItemTooltip.QUEST : ItemTooltip.GEM;
            int baseline = SLOT + NAME_GAP + font.getAscent();
            for (String line : nameLines) {
                UiText.drawShadowed(canvas, line, (width - canvas.getTextWidth(line)) / 2, baseline, colour);
                baseline += NAME_LINE;
            }
            graphics.dispose();
            UiPanel.countPicture();
            return picture;
        }
    }

    // Layout, from the picture's size at PICTURE_SCALE.
    private static int scaled(double pictureLength) {
        return (int) Math.round(pictureLength * PICTURE_SCALE);
    }

    private static int width() {
        return scaled(source().getWidth());
    }

    private static int insideWidth() {
        return scaled(INSIDE_RIGHT) - scaled(INSIDE_LEFT);
    }

    private static int perRow(List<QuestRewards.Offered> items) {
        return Math.max(1, Math.min(MOST_PER_ROW, items.size()));
    }

    private static int rows(List<QuestRewards.Offered> items) {
        return Math.max(1, (items.size() + perRow(items) - 1) / perRow(items));
    }

    private static int cellWidth(List<QuestRewards.Offered> items) {
        int perRow = perRow(items);
        return Math.min(WIDEST_CELL, (insideWidth() - 2 * PAD - (perRow - 1) * CELL_GAP) / perRow);
    }

    // Room for the longest name's lines.
    private static int cellHeight(List<QuestRewards.Offered> items) {
        int width = cellWidth(items);
        int lines = 1;
        for (QuestRewards.Offered offered : items) {
            lines = Math.max(lines, UiText.wrap(offered.name(), width).size());
        }
        return SLOT + NAME_GAP + lines * NAME_LINE;
    }

    private static int cellsTop() {
        return scaled(INSIDE_TOP) + PAD + TITLE_LINE + PAD;
    }

    // The picture's height, or more when the cells and the button need it (the band stretched).
    private static int height(List<QuestRewards.Offered> items) {
        int contentBottom = cellsTop() + rows(items) * (cellHeight(items) + CELL_GAP) - CELL_GAP + PAD
                + UiButton.buttonHeight() + PAD;
        int frameBelow = scaled(source().getHeight() - INSIDE_BOTTOM);
        return Math.max(scaled(source().getHeight()), contentBottom + frameBelow);
    }

    private static synchronized BufferedImage source() {
        if (source == null) {
            source = ImageLoader.load(PICTURE);
            UiPanel.countPicture();
        }
        return source;
    }
}
