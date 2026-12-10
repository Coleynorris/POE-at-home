package Exile.ui;

import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

// A window of the UI kit, made like PoE's stone windows (stash, inventory): the game's window
// title bar (PanelTitleBar: gold ornamented ends and the winged gold plate in the middle)
// with the title in dark letters on the plate and the golden close button at its right end,
// as InventoryPanel draws it, over a stone body (the inventory's InventoryPanelUpperBackground
// framed by its border pieces). The controls (UiButton, UiList, UiText) sit on it. One place
// says what a click lands on (hit): the close button, a control, the title bar, or the panel
// itself; a click anywhere on an open panel is the panel's, so it never also walks the player.
// The game's pieces (buttons, scrollbar, borders) are drawn at KIT_SCALE: at that size a
// 28 px label fits the buttons with room to spare. The title bar picture is scaled to the
// panel's width, keeping its shape.
public abstract class UiPanel extends Window implements UiElement {
    public static final double KIT_SCALE = 0.8;
    // The game's window title bar (969 x 123 picture pixels), the one InventoryPanel uses.
    private static final String TITLE_BAR = "PanelTitleBar";
    private static final int BAR_PICTURE_WIDTH = 969;
    private static final int BAR_PICTURE_HEIGHT = 123;
    // The gold plate on that picture (picture pixels, measured on a 4x crop): its flat inside
    // runs from row 71 to row 115, its middle is column 484 (where InventoryPanel centres
    // "Inventory"). The title is centred on it in height: InventoryPanel's baseline (row 113)
    // is made for its smaller scale and would put a 28 px title's descenders on the rim.
    private static final int PLATE_TOP = 71;
    private static final int PLATE_BOTTOM = 115;
    static final int PLATE_MIDDLE_X = 484;
    // Where InventoryPanel puts its close button on that picture: its corner from the right
    // end and the top.
    private static final int CLOSE_FROM_RIGHT = 34;
    private static final int CLOSE_FROM_TOP = 66;
    // The title: dark letters on the gold plate, as the game's stash and inventory windows
    // write theirs (and as InventoryPanel does).
    private static final Color TITLE_TEXT = new Color(60, 40, 20);
    private static final Color TITLE_GLOW = new Color(255, 230, 170, 120);
    // The stone picture is the inventory's: its equipment slot outlines are dimmed under a
    // veil inside the side frames, so the body reads as plain stone with its grain.
    private static final Color BODY_VEIL = new Color(10, 12, 14, 175);
    // Width of the carved side frames of InventoryPanelUpperBackground (picture pixels,
    // measured on the picture: the stone starts at column 50).
    private static final int STONE_FRAME = 50;
    // The stash tab's plain backing (cut from the UI atlas: StashTabBackingPiece Top, Middle,
    // Bottom, 997 x 92 each), for panels with a plain body.
    private static final String STASH_BACKING = "poe/ui/common/StashTabBackingPiece";
    // Insets (the list's, the paragraph's): an almost flat dark field with a 2 px bronze rim
    // and a dark line inside it, like the game's stash grid and text panels.
    private static final Color INSET_FILL = new Color(10, 10, 14);
    private static final Color INSET_RIM = new Color(132, 98, 52);
    private static final Color INSET_RIM_DARK = new Color(52, 38, 22);
    // Pictures made for the kit since the game started (the notes check none are made while playing).
    private static int picturesMade;
    private static BufferedImage stone;

    public static final UiElement TITLE = () -> "title";
    public static final UiElement CLOSE = () -> "close button";

    private final String title;
    private final List<UiControl> controls = new ArrayList<>();
    // Title bar with its title, and the stone body, drawn once (null for a frameless panel).
    private final BufferedImage background;
    // False for a panel with no stone, title bar or close button (the NPC talk window: its
    // own pictures float over the world).
    private final boolean framed;
    // What the last press landed on (for the logs).
    private UiElement lastHit;

    // A movable panel of that size (game pixels) at (left, top).
    protected UiPanel(String title, int width, int height, int left, int top) {
        this(title, width, height, left, top, false);
    }

    // plainBody: the body is the stash's plain backing (StashTabBackingPieceTop, Middle
    // repeated, Bottom: dark stone with a thin gold rim) instead of the inventory's stone,
    // whose equipment slots show through its veil. For windows with no slots (the journal).
    protected UiPanel(String title, int width, int height, int left, int top, boolean plainBody) {
        this(title, width, height, left, top, plainBody, true);
    }

    // movable false: a panel docked to its place (the world panel), its title bar never drags.
    protected UiPanel(String title, int width, int height, int left, int top, boolean plainBody, boolean movable) {
        super(width, height, titleBarHeight(width), left, top, KIT_SCALE, movable, true);
        this.title = title;
        framed = true;
        background = drawBackground(width, height, plainBody);
    }

    // A fixed panel without stone, title bar or close button: only its controls (and what the
    // subclass draws) show. A click anywhere on its rectangle is still the panel's.
    protected UiPanel(int width, int height, int left, int top) {
        super(width, height, 0, left, top, KIT_SCALE, false, true);
        this.title = "";
        framed = false;
        background = null;
    }

    // The title bar's height for a panel of that width (the picture keeps its shape).
    public static int titleBarHeight(int width) {
        return (int) Math.round((double) BAR_PICTURE_HEIGHT * width / BAR_PICTURE_WIDTH);
    }

    // Game pixels per title bar picture pixel.
    private double barScale() {
        return (double) getWidth() / BAR_PICTURE_WIDTH;
    }

    protected <T extends UiControl> T add(T control) {
        controls.add(control);
        return control;
    }

    // Takes a control off the panel (a panel whose content changes makes it again).
    protected void remove(UiControl control) {
        controls.remove(control);
    }

    @Override
    public String describe() {
        return "panel";
    }

    public String getTitle() {
        return title;
    }

    // The title bar on the screen now (its winged plate included).
    public Rectangle titleBarBounds() {
        return new Rectangle(left, top, getWidth(), getTitleHeight());
    }

    // The topmost thing of the open panel under a point: the close button, a control, the
    // title bar, or the panel itself (empty stone); null if the point is off the panel.
    public UiElement hit(int x, int y) {
        if (!contains(x, y)) {
            return null;
        }
        if (isOverClose(x, y)) {
            return CLOSE;
        }
        for (int i = controls.size() - 1; i >= 0; i--) {
            if (controls.get(i).contains(x, y)) {
                return controls.get(i);
            }
        }
        if (y < top + getTitleHeight()) {
            return TITLE;
        }
        return this;
    }

    public UiElement getLastHit() {
        return lastHit;
    }

    @Override
    public boolean press(int x, int y, long time) {
        lastHit = isOpen() ? hit(x, y) : null;
        return super.press(x, y, time);
    }

    // Not the title bar or the close button (Window handles those): gives the press to the
    // control under it. Any point on the panel uses the click up.
    @Override
    protected boolean clickInside(int x, int y, long time) {
        if (hit(x, y) instanceof UiControl control) {
            control.press(x, y);
        }
        return contains(x, y);
    }

    // Every update: the mouse for the controls' looks, releases and drags, the wheel (notches
    // turned since the last update) for the control under the mouse, and the title bar drag.
    public void update(int mouseX, int mouseY, boolean held, int wheel) {
        if (!isOpen()) {
            return;
        }
        for (UiControl control : controls) {
            control.update(mouseX, mouseY, held);
        }
        if (wheel != 0 && hit(mouseX, mouseY) instanceof UiControl control) {
            control.wheel(wheel);
        }
        drag(mouseX, mouseY, held);
    }

    @Override
    public void toggle() {
        super.toggle();
        resetControls();
    }

    @Override
    public void close() {
        super.close();
        resetControls();
    }

    private void resetControls() {
        for (UiControl control : controls) {
            control.reset();
        }
    }

    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!isOpen()) {
            return;
        }
        if (framed) {
            canvas.drawImage(background, left, top);
            drawCloseButton(canvas, mouseX, mouseY);
        }
        drawUnderControls(canvas, mouseX, mouseY);
        for (UiControl control : controls) {
            control.draw(canvas, mouseX, mouseY);
        }
    }

    // What a panel shows on its body under its controls (the world panel's map); nothing here.
    protected void drawUnderControls(Canvas canvas, int mouseX, int mouseY) {
    }

    // A frameless panel has no close button.
    @Override
    protected boolean isOverClose(int x, int y) {
        return framed && super.isOverClose(x, y);
    }

    // Where InventoryPanel has it on the same bar picture. Window multiplies these by the
    // kit's scale, so they are given back in kit picture pixels.
    @Override
    protected int closeOffsetX() {
        return (int) Math.round(CLOSE_FROM_RIGHT * barScale() / KIT_SCALE);
    }

    @Override
    protected int closeOffsetY() {
        return (int) Math.round(CLOSE_FROM_TOP * barScale() / KIT_SCALE);
    }

    private BufferedImage drawBackground(int width, int height, boolean plainBody) {
        BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = prepare(picture);
        Canvas canvas = new Canvas(graphics);
        int bar = getTitleHeight();
        if (plainBody) {
            drawPlainBody(canvas, bar, width, height);
        } else {
            drawStoneBody(canvas, bar, width, height);
        }
        drawTitleBar(canvas, graphics, width, bar);
        graphics.dispose();
        countPicture();
        return picture;
    }

    // The stash's backing pieces across the body, scaled to the panel's width (keeping their
    // shape): the top piece under the title bar, the bottom piece at the bottom, the middle
    // piece repeated between them (the last one cut).
    private void drawPlainBody(Canvas canvas, int bar, int width, int height) {
        BufferedImage top = scaledToWidth(ImageLoader.load(STASH_BACKING + "Top.png"), width);
        BufferedImage middle = scaledToWidth(ImageLoader.load(STASH_BACKING + "Middle.png"), width);
        BufferedImage bottom = scaledToWidth(ImageLoader.load(STASH_BACKING + "Bottom.png"), width);
        countPicture();
        int bottomTop = height - bottom.getHeight();
        for (int y = bar + top.getHeight(); y < bottomTop; y += middle.getHeight()) {
            int part = Math.min(middle.getHeight(), bottomTop - y);
            canvas.drawImage(middle, new Rectangle(0, 0, width, part), 0, y);
        }
        canvas.drawImage(top, 0, bar);
        canvas.drawImage(bottom, 0, bottomTop);
    }

    private static BufferedImage scaledToWidth(BufferedImage image, int width) {
        return ImageLoader.scaled(image, width, (int) Math.round((double) image.getHeight() * width / image.getWidth()));
    }

    // The inventory's stone across the body, its slots dimmed under a veil, framed by the
    // inventory's border pieces.
    private void drawStoneBody(Canvas canvas, int bar, int width, int height) {
        // The stone body: the inventory's stone picture across the body.
        canvas.drawImage(stone(), 0, bar, width, height - bar);
        BufferedImage side = piece("poe/ui/inventory/12x5_InventoryBorderLeft");
        // The picture's own carved side frames (its outer STONE_FRAME columns) stay bright.
        int frame = (int) Math.round(STONE_FRAME * width / (double) stone().getWidth());
        canvas.drawRectangle(frame, bar, width - 2 * frame, height - bar, BODY_VEIL);
        // The frame pieces at their own size: the sides repeated down, the bottom across.
        BufferedImage otherSide = piece("poe/ui/inventory/12x5_InventoryBorderRight");
        BufferedImage bottom = piece("poe/ui/inventory/12x5_InventoryBorderBottom");
        int bottomTop = height - bottom.getHeight();
        for (int y = bar; y < bottomTop; y += side.getHeight()) {
            int part = Math.min(side.getHeight(), bottomTop - y);
            canvas.drawImage(side, new Rectangle(0, 0, side.getWidth(), part), 0, y);
            canvas.drawImage(otherSide, new Rectangle(0, 0, otherSide.getWidth(), part), width - otherSide.getWidth(), y);
        }
        canvas.drawImage(bottom, 0, bottomTop, width, bottom.getHeight());
    }

    private void drawTitleBar(Canvas canvas, Graphics2D graphics, int width, int bar) {
        // The game's window title bar across the top (scaled once, here), the title on its
        // plate where InventoryPanel writes "Inventory".
        canvas.drawImage(InventoryPanel.load(TITLE_BAR), 0, 0, width, bar);
        countPicture();
        drawTitle(canvas, graphics, title, barScale());
    }

    // The title on the bar's gold plate (into the picture made once). A panel measured on the
    // real game draws its own (the stash's medallion and small capitals); it runs while the
    // panel is being built, so it may only use constants.
    protected void drawTitle(Canvas canvas, Graphics2D graphics, String title, double barScale) {
        canvas.setFontSize(UiText.TEXT_SIZE);
        FontMetrics font = graphics.getFontMetrics();
        int plateTop = (int) Math.round(PLATE_TOP * barScale);
        int plateHeight = (int) Math.round((PLATE_BOTTOM - PLATE_TOP) * barScale);
        int baseline = plateTop + (plateHeight - font.getAscent() - font.getDescent()) / 2 + font.getAscent();
        int x = (int) Math.round(PLATE_MIDDLE_X * barScale) - canvas.getTextWidth(title) / 2;
        // A light edge under the dark letters, as if cut into the metal.
        canvas.drawString(x + 1, baseline + 1, title, TITLE_GLOW);
        canvas.drawString(x, baseline, title, TITLE_TEXT);
    }

    // A dark inset with a bronze rim (behind a list or a paragraph), into a picture being
    // made: a near-flat dark field, a 2 px bronze rim and a dark line inside it.
    static void drawInset(Canvas canvas, int x, int y, int width, int height) {
        canvas.drawRectangle(x, y, width, height, INSET_FILL);
        canvas.drawRectangleOutline(x + 1, y + 1, width - 3, height - 3, 2, INSET_RIM);
        canvas.drawRectangleOutline(x + 3, y + 3, width - 7, height - 7, 1, INSET_RIM_DARK);
    }

    // Left piece, middle piece repeated (the last one cut), right piece, across a width.
    static void drawRow(Canvas canvas, BufferedImage[] row, int x, int y, int width) {
        BufferedImage start = row[0];
        BufferedImage middle = row[1];
        BufferedImage end = row[2];
        int right = x + width - end.getWidth();
        for (int at = x + start.getWidth(); at < right; at += middle.getWidth()) {
            int piece = Math.min(middle.getWidth(), right - at);
            canvas.drawImage(middle, new Rectangle(0, 0, piece, middle.getHeight()), at, y);
        }
        canvas.drawImage(start, x, y);
        canvas.drawImage(end, right, y);
    }

    // The game's tab pieces (TabLabelLeft, Middle, Right: grey, tinted by the game) scaled to a
    // tab's height (keeping their shape) and tinted, made once by the panel that uses them (the
    // vendor's, the character panel's and the stash's tabs). The caller counts them if it counts.
    static BufferedImage[] tabLabelPieces(int height, Color tint) {
        String[] ends = {"Left", "Middle", "Right"};
        BufferedImage[] pieces = new BufferedImage[3];
        for (int i = 0; i < 3; i++) {
            BufferedImage image = ImageLoader.load("poe/ui/npc/TabLabel" + ends[i] + ".png");
            int width = (int) Math.round(image.getWidth() * (double) height / image.getHeight());
            pieces[i] = VendorBuyPanel.tinted(ImageLoader.scaled(image, width, height), tint);
        }
        return pieces;
    }

    // A piece of the game's UI at the kit's scale (scaled once, when loaded).
    static BufferedImage piece(String path) {
        return piece(path, KIT_SCALE);
    }

    // The same at another scale (game pixels per piece pixel).
    static BufferedImage piece(String path, double scale) {
        BufferedImage image = ImageLoader.load(path + ".png");
        countPicture();
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * scale),
                (int) Math.round(image.getHeight() * scale));
    }

    // The inventory's stone picture (InventoryPanelUpperBackground), loaded once.
    private static synchronized BufferedImage stone() {
        if (stone == null) {
            stone = InventoryPanel.load("InventoryPanelUpperBackground");
            countPicture();
        }
        return stone;
    }

    // A picture's graphics with the screen's smoothing (RenderingEngine), for the kit's
    // pictures drawn once.
    public static Graphics2D prepare(BufferedImage picture) {
        Graphics2D graphics = picture.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        return graphics;
    }

    static synchronized void countPicture() {
        picturesMade++;
    }

    public static synchronized int getPicturesMade() {
        return picturesMade;
    }
}
