package Exile.ui;

import Exile.ExileGamePad;
import Exile.combat.GemType;
import Exile.actors.Player;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.EnumMap;

// The key binding screen (O): one row per skill slot with the slot's skill and a key box.
// Click a key box, then press the new key (Escape or a click elsewhere cancels). A key the
// game uses for something else is refused; a key of another skill slot is swapped with it.
// Made of the game's panel pictures (title bar, filler, bottom frame, button background).
public class KeyBindingPanel extends Window {
    private static final String COMMON = "poe/ui/common/";
    // Layout in picture pixels (the panel is as wide as the game's title bar).
    private static final int WIDTH = 970;
    private static final int TITLE_HEIGHT = 123;
    private static final int TITLE_X = 484;
    // High enough that the descenders stay inside the title bar's plaque.
    private static final int TITLE_Y = 105;
    private static final int ROWS_TOP = TITLE_HEIGHT + 40;
    private static final int ROW_HEIGHT = 120;
    private static final int NUMBER_X = 50;
    private static final int ICON_X = 100;
    private static final int ICON_SIZE = 92;
    private static final int NAME_X = 222;
    // Long and flat like the key boxes of the game's options window.
    private static final int KEY_BOX_X = 550;
    private static final int KEY_BOX_WIDTH = 360;
    private static final int KEY_BOX_HEIGHT = 56;
    // Under the skill rows, the game keys shown for information (not changed here): the
    // overlay map's key.
    private static final int FIXED_ROWS_TOP = ROWS_TOP + SkillBar.SLOTS * ROW_HEIGHT;
    private static final int FIXED_ROW_HEIGHT = 90;
    private static final int MESSAGE_Y = FIXED_ROWS_TOP + FIXED_ROW_HEIGHT + 45;
    // The game's panel bottom (970 x 316, two ornate bands) closes the window; the reset
    // button sits between its bands.
    private static final int BOTTOM_TOP = MESSAGE_Y + 32;
    private static final int BOTTOM_HEIGHT = 316;
    private static final int RESET_WIDTH = 440;
    private static final int RESET_HEIGHT = 73;
    private static final int RESET_TOP = BOTTOM_TOP + (BOTTOM_HEIGHT - RESET_HEIGHT) / 2;
    // The button picture's ends are kept as they are when it is made wider.
    private static final int BUTTON_END = 24;
    private static final int HEIGHT = BOTTOM_TOP + BOTTOM_HEIGHT;
    // How long a message stays (updates, one second is 60).
    private static final int MESSAGE_UPDATES = 240;

    private static final Color TITLE = new Color(60, 40, 20);
    private static final Color GOLD = new Color(220, 190, 130);
    private static final Color TEXT = new Color(200, 200, 200);
    // The muted gold of the action names in the game's options window (#C8A96A).
    private static final Color LABEL = new Color(200, 169, 106);
    private static final Color EMPTY = new Color(127, 127, 127);
    private static final Color REFUSED = new Color(230, 60, 50);
    private static final Color HOVER_EDGE = new Color(160, 140, 100);
    private static final Color WAITING_EDGE = new Color(240, 200, 110);
    private static final Color WAITING_BACK = new Color(240, 200, 110, 40);
    private static final Color SHADOW = new Color(0, 0, 0, 200);
    private static final int TITLE_SIZE = 28;
    private static final int TEXT_SIZE = 26;
    private static final int KEY_SIZE = 26;
    private static final int WAITING_SIZE = 20;

    private final Player player;
    private final ExileGamePad gamePad;
    private final BufferedImage title = scaled(InventoryPanel.load("PanelTitleBar"));
    private final BufferedImage body = buildBody();
    private final BufferedImage keyBox;
    private final BufferedImage resetButton;
    private final EnumMap<GemType, BufferedImage> icons = new EnumMap<>(GemType.class);
    private BufferedImage emptySlot;
    // The slot waiting for its new key, or -1.
    private int waitingSlot = -1;
    private String message;
    private Color messageColour;
    private int messageLeft;

    public KeyBindingPanel(Player player, ExileGamePad gamePad) {
        // Movable, with the close button at the right end of the title bar as in PoE's windows.
        super((int) Math.round(WIDTH * SCALE), (int) Math.round(HEIGHT * SCALE), (int) Math.round(TITLE_HEIGHT * SCALE),
                640, 140, SCALE, true, true);
        this.player = player;
        this.gamePad = gamePad;
        BufferedImage button = ImageLoader.load(COMMON + "ButtonBackground.png");
        keyBox = widened(button, KEY_BOX_WIDTH, KEY_BOX_HEIGHT);
        resetButton = widened(button, RESET_WIDTH, RESET_HEIGHT);
    }

    // Called every update: takes the key pressed for the waiting slot, if any.
    public void update() {
        if (messageLeft > 0 && --messageLeft == 0) {
            message = null;
        }
        if (waitingSlot < 0) {
            return;
        }
        // Read in this order: the pad stores the key before it stops waiting.
        boolean stillWaiting = gamePad.isWaitingForKey();
        int key = gamePad.takeCaughtKey();
        if (key != ExileGamePad.NO_KEY) {
            bind(waitingSlot, key);
        } else if (!stillWaiting) {
            cancel();
        }
    }

    public boolean isWaiting() {
        return waitingSlot >= 0;
    }

    public int getWaitingSlot() {
        return waitingSlot;
    }

    public String getMessage() {
        return message;
    }

    // The new key of a slot: Escape cancels, a key the game uses is refused, a key of
    // another slot is swapped with this slot's key.
    private void bind(int slot, int key) {
        waitingSlot = -1;
        gamePad.stopWaitingForKey();
        if (key == KeyEvent.VK_ESCAPE) {
            return;
        }
        String use = gamePad.useOf(key);
        if (use != null) {
            show("Key already used by " + use, REFUSED);
            return;
        }
        SkillBar bar = player.getSkillBar();
        int other = bar.slotWithKey(key);
        if (other >= 0 && other != slot) {
            bar.setKey(other, bar.getKey(slot));
            show("Swapped with slot " + (other + 1) + " (now " + bar.getKeyName(other) + ")", TEXT);
        } else {
            message = null;
        }
        bar.setKey(slot, key);
        gamePad.watchSkillKeys(bar.getKeys());
    }

    public void resetKeys() {
        cancel();
        player.getSkillBar().resetKeys();
        gamePad.watchSkillKeys(player.getSkillBar().getKeys());
        show("Keys reset to Q W E R T", TEXT);
    }

    private void cancel() {
        if (waitingSlot >= 0) {
            gamePad.stopWaitingForKey();
        }
        waitingSlot = -1;
    }

    private void show(String text, Color colour) {
        message = text;
        messageColour = colour;
        messageLeft = MESSAGE_UPDATES;
    }

    @Override
    public void toggle() {
        cancel();
        super.toggle();
    }

    @Override
    public void close() {
        cancel();
        super.close();
    }

    // A click anywhere while a key box waits cancels it, except on a key box (that one
    // waits instead). The cancelling click is used up: the player doesn't walk.
    @Override
    public boolean press(int x, int y, long time) {
        boolean wasWaiting = isWaiting();
        if (wasWaiting && keyBoxAt(x, y) < 0) {
            cancel();
        }
        return super.press(x, y, time) || wasWaiting;
    }

    @Override
    protected boolean clickInside(int x, int y, long time) {
        int slot = keyBoxAt(x, y);
        if (slot >= 0) {
            waitingSlot = slot;
            message = null;
            gamePad.waitForKey();
            return true;
        }
        if (resetBox().contains(x, y)) {
            resetKeys();
            return true;
        }
        return contains(x, y);
    }

    // The slot whose key box is at (x, y), or -1.
    private int keyBoxAt(int x, int y) {
        if (!isOpen()) {
            return -1;
        }
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            if (keyBoxRect(slot).contains(x, y)) {
                return slot;
            }
        }
        return -1;
    }

    // The middle of a slot's key box on the screen (for scripted clicks).
    public Point keyBoxCentre(int slot) {
        Rectangle box = keyBoxRect(slot);
        return new Point(box.x + box.width / 2, box.y + box.height / 2);
    }

    public Point resetButtonCentre() {
        Rectangle box = resetBox();
        return new Point(box.x + box.width / 2, box.y + box.height / 2);
    }

    private Rectangle keyBoxRect(int slot) {
        int top = ROWS_TOP + slot * ROW_HEIGHT + (ROW_HEIGHT - KEY_BOX_HEIGHT) / 2;
        return new Rectangle(x(KEY_BOX_X), y(top), keyBox.getWidth(), keyBox.getHeight());
    }

    private Rectangle resetBox() {
        return new Rectangle(x((WIDTH - RESET_WIDTH) / 2.0), y(RESET_TOP), resetButton.getWidth(), resetButton.getHeight());
    }

    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!isOpen()) {
            return;
        }
        canvas.drawImage(title, left, top);
        canvas.drawImage(body, left, y(TITLE_HEIGHT));
        canvas.setFontSize(TITLE_SIZE);
        String name = "Key Bindings";
        canvas.drawString(x(TITLE_X) - canvas.getTextWidth(name) / 2, y(TITLE_Y), name, TITLE);
        drawCloseButton(canvas, mouseX, mouseY);

        SkillBar bar = player.getSkillBar();
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            drawRow(canvas, bar, slot, mouseX, mouseY);
        }
        drawFixedRow(canvas, "Overlay map", KeyEvent.getKeyText(gamePad.getOverlayMapKey()));
        if (message != null) {
            canvas.setFontSize(TEXT_SIZE);
            centred(canvas, message, x(WIDTH / 2.0), y(MESSAGE_Y), messageColour);
        }
        Rectangle reset = resetBox();
        canvas.drawImage(resetButton, reset.x, reset.y);
        if (reset.contains(mouseX, mouseY)) {
            canvas.drawRectangleOutline(reset.x + 2, reset.y + 2, reset.width - 4, reset.height - 4, 1, HOVER_EDGE);
        }
        canvas.setFontSize(TEXT_SIZE);
        centred(canvas, "Reset to default", reset.x + reset.width / 2, reset.y + reset.height / 2 + TEXT_SIZE / 3, GOLD);
    }

    // Slot number, the skill's icon (or an empty slot), its name, and the key box.
    private void drawRow(Canvas canvas, SkillBar bar, int slot, int mouseX, int mouseY) {
        int rowTop = ROWS_TOP + slot * ROW_HEIGHT;
        int middle = y(rowTop + ROW_HEIGHT / 2.0);
        canvas.setFontSize(TEXT_SIZE);
        shadowed(canvas, String.valueOf(slot + 1), x(NUMBER_X), middle + TEXT_SIZE / 3, GOLD);

        int iconSize = (int) Math.round(ICON_SIZE * SCALE);
        int iconX = x(ICON_X);
        int iconY = middle - iconSize / 2;
        // The HUD's own skill slot picture; a skill's icon goes inside it.
        if (emptySlot == null) {
            emptySlot = Hud.skillSlotPicture(iconSize);
        }
        canvas.drawImage(emptySlot, iconX, iconY);
        Skill skill = bar.skillIn(slot, player.getSkills());
        if (skill != null) {
            int inset = iconSize / 13;
            BufferedImage icon = icons.computeIfAbsent(skill.getType(), type -> ImageLoader.scaled(
                    ImageLoader.load("poe/skills/" + type.getPicture() + ".png"), iconSize - 2 * inset, iconSize - 2 * inset));
            canvas.drawImage(icon, iconX + inset, iconY + inset);
        }
        String name = skill == null ? "Empty slot" : skill.getType().getDisplayName();
        shadowed(canvas, name, x(NAME_X), middle + TEXT_SIZE / 3, skill == null ? EMPTY : LABEL);

        Rectangle box = keyBoxRect(slot);
        canvas.drawImage(keyBox, box.x, box.y);
        boolean waiting = slot == waitingSlot;
        if (waiting) {
            canvas.drawRectangle(box.x + 3, box.y + 3, box.width - 6, box.height - 6, WAITING_BACK);
            canvas.drawRectangleOutline(box.x + 1, box.y + 1, box.width - 2, box.height - 2, 2, WAITING_EDGE);
            canvas.setFontSize(WAITING_SIZE);
            centred(canvas, "Press a key…", box.x + box.width / 2, box.y + box.height / 2 + WAITING_SIZE / 3,
                    WAITING_EDGE);
        } else {
            if (box.contains(mouseX, mouseY)) {
                canvas.drawRectangleOutline(box.x + 2, box.y + 2, box.width - 4, box.height - 4, 1, HOVER_EDGE);
            }
            canvas.setFontSize(KEY_SIZE);
            centred(canvas, bar.getKeyName(slot), box.x + box.width / 2, box.y + box.height / 2 + KEY_SIZE / 3,
                    Color.WHITE);
        }
    }

    // A game key's row: its action's name and its key in a box like the skills' (the box
    // takes no click: these keys are fixed).
    private void drawFixedRow(Canvas canvas, String action, String key) {
        int middle = y(FIXED_ROWS_TOP + FIXED_ROW_HEIGHT / 2.0);
        canvas.setFontSize(TEXT_SIZE);
        shadowed(canvas, action, x(NAME_X), middle + TEXT_SIZE / 3, LABEL);
        int boxTop = middle - keyBox.getHeight() / 2;
        canvas.drawImage(keyBox, x(KEY_BOX_X), boxTop);
        canvas.setFontSize(KEY_SIZE);
        centred(canvas, key, x(KEY_BOX_X) + keyBox.getWidth() / 2, boxTop + keyBox.getHeight() / 2 + KEY_SIZE / 3,
                Color.WHITE);
    }

    // The overlay map's line as the panel shows it, e.g. "Overlay map  Tab" (test hook).
    public String overlayMapLine() {
        return "Overlay map  " + KeyEvent.getKeyText(gamePad.getOverlayMapKey());
    }

    private static void centred(Canvas canvas, String text, int centreX, int baseline, Color colour) {
        shadowed(canvas, text, centreX - canvas.getTextWidth(text) / 2, baseline, colour);
    }

    private static void shadowed(Canvas canvas, String text, int x, int y, Color colour) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }

    // The game's button picture resized: its two ends kept as wide as they are, the middle
    // stretched to the new width, all of it squeezed to the new height.
    private static BufferedImage widened(BufferedImage button, int width, int height) {
        int sourceHeight = button.getHeight();
        BufferedImage wide = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D g = wide.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int end = BUTTON_END;
        int sourceMiddle = button.getWidth() - 2 * end;
        g.drawImage(button, 0, 0, end, height, 0, 0, end, sourceHeight, null);
        g.drawImage(button, end, 0, width - end, height, end, 0, end + sourceMiddle, sourceHeight, null);
        g.drawImage(button, width - end, 0, width, height, button.getWidth() - end, 0, button.getWidth(), sourceHeight, null);
        g.dispose();
        return scaled(wide);
    }

    // Everything under the title bar, put together once: the game's panel filler down
    // the body, its frame, and the panel bottom across the full width, scaled to 1080p.
    private static BufferedImage buildBody() {
        int height = HEIGHT - TITLE_HEIGHT;
        BufferedImage full = ImageLoader.createCompatibleImage(WIDTH, height, Transparency.OPAQUE);
        Graphics2D g = full.createGraphics();
        g.setColor(new Color(12, 12, 14));
        g.fillRect(0, 0, WIDTH, height);
        BufferedImage filler = InventoryPanel.load("PanelFiller");
        for (int y = 0; y < height; y += filler.getHeight()) {
            g.drawImage(filler, 0, y, WIDTH, filler.getHeight(), null);
        }
        // The game's frame pieces (the ones round the inventory grid) on the top and both
        // sides of the rows, so the content is framed all round; the panel bottom closes it.
        int framed = BOTTOM_TOP - TITLE_HEIGHT;
        BufferedImage left = InventoryPanel.load("12x5_InventoryBorderLeft");
        BufferedImage right = InventoryPanel.load("12x5_InventoryBorderRight");
        BufferedImage topBorder = InventoryPanel.load("12x5_InventoryBorderTop");
        g.drawImage(left, 0, 0, left.getWidth(), framed, null);
        g.drawImage(right, WIDTH - right.getWidth(), 0, right.getWidth(), framed, null);
        g.drawImage(topBorder, 0, 0, WIDTH, topBorder.getHeight(), null);
        g.drawImage(InventoryPanel.load("PanelBottom"), 0, framed, null);
        g.dispose();
        BufferedImage scaled = ImageLoader.createCompatibleImage((int) Math.round(WIDTH * SCALE),
                (int) Math.round(height * SCALE), Transparency.OPAQUE);
        Graphics2D sg = scaled.createGraphics();
        sg.drawImage(scaled(full), 0, 0, null);
        sg.dispose();
        return scaled;
    }
}
