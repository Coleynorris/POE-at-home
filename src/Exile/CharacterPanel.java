package Exile;

import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;

// The character screen (C), made of the game's own pictures: the title bar, the character
// sheet header (name and level bars, the three attribute orbs) and the bottom frame.
// It shows the class, level, Strength, Dexterity, Intelligence, life and mana; every other
// stat stays internal. It can be dragged by its title bar and closed with the golden X.
public class CharacterPanel extends Window {
    private static final int WIDTH = 969;
    private static final int TITLE_HEIGHT = 123;
    private static final int SHEET_TOP = TITLE_HEIGHT;
    private static final int SHEET_HEIGHT = 322;
    private static final int HEIGHT = SHEET_TOP + SHEET_HEIGHT + 45;
    // Places on the sheet picture (picture pixels, relative to the sheet's top-left).
    private static final int TITLE_X = 484;
    private static final int TITLE_Y = 113;
    private static final int BARS_CENTRE_X = 389;
    private static final int NAME_Y = 68;
    private static final int LEVEL_Y = 114;
    private static final int LINES_LEFT = 200;
    private static final int LINES_RIGHT = 580;
    private static final int LIFE_Y = 185;
    private static final int MANA_Y = 240;
    private static final int[] STRENGTH_ORB = {705, 218};
    private static final int[] DEXTERITY_ORB = {852, 218};
    private static final int[] INTELLIGENCE_ORB = {777, 97};
    private static final int[] STRENGTH_BOX = {680, 290};
    private static final int[] DEXTERITY_BOX = {879, 290};
    private static final int[] INTELLIGENCE_BOX = {776, 42};

    private static final Color TITLE = new Color(60, 40, 20);
    private static final Color GOLD = new Color(220, 190, 130);
    private static final Color TEXT = new Color(200, 200, 200);
    private static final Color LIFE = new Color(225, 80, 70);
    private static final Color MANA = new Color(110, 140, 255);
    private static final Color SHADOW = new Color(0, 0, 0, 200);
    private static final int TEXT_SIZE = 28;
    private static final int LABEL_SIZE = 17;

    private final Player player;
    // The title bar has see-through parts; the sheet under it is solid (faster to draw).
    private final BufferedImage title = scaled(InventoryPanel.load("PanelTitleBar"));
    private final BufferedImage sheet = buildSheet();

    public CharacterPanel(Player player) {
        super((int) Math.round(WIDTH * SCALE), (int) Math.round(HEIGHT * SCALE), (int) Math.round(TITLE_HEIGHT * SCALE),
                0, 160);
        this.player = player;
    }

    @Override
    protected boolean clickInside(int x, int y, long time) {
        return contains(x, y);
    }

    public void draw(Canvas canvas, int mouseX, int mouseY) {
        if (!isOpen()) {
            return;
        }
        canvas.drawImage(title, left, top);
        canvas.drawImage(sheet, left, y(SHEET_TOP));
        canvas.setFontSize(TEXT_SIZE);
        centred(canvas, "Character", x(TITLE_X), y(TITLE_Y), TITLE);
        drawCloseButton(canvas, mouseX, mouseY);

        Stats stats = player.getStats();
        String className = player.getCharacterClass().getDisplayName();
        centred(canvas, className, x(BARS_CENTRE_X), sheetY(NAME_Y), GOLD);
        centred(canvas, "Level " + player.getLevel(), x(BARS_CENTRE_X), sheetY(LEVEL_Y), TEXT);
        line(canvas, "Life", (int) Math.ceil(player.getLife()) + " / " + player.getMaximumLife(), LIFE_Y, LIFE);
        line(canvas, "Mana", (int) Math.ceil(player.getMana()) + " / " + player.getMaximumMana(), MANA_Y, MANA);

        orb(canvas, STRENGTH_ORB, STRENGTH_BOX, "Strength", stats.getInt(Stat.STRENGTH));
        orb(canvas, DEXTERITY_ORB, DEXTERITY_BOX, "Dexterity", stats.getInt(Stat.DEXTERITY));
        orb(canvas, INTELLIGENCE_ORB, INTELLIGENCE_BOX, "Intelligence", stats.getInt(Stat.INTELLIGENCE));
    }

    private void line(Canvas canvas, String name, String value, int sheetY, Color colour) {
        canvas.setFontSize(TEXT_SIZE);
        shadowed(canvas, name, x(LINES_LEFT), sheetY(sheetY), colour);
        shadowed(canvas, value, x(LINES_RIGHT) - canvas.getTextWidth(value), sheetY(sheetY), TEXT);
    }

    // The value in the attribute's orb, its name in the small box under (or over) it.
    private void orb(Canvas canvas, int[] orb, int[] box, String name, int value) {
        canvas.setFontSize(TEXT_SIZE);
        centred(canvas, String.valueOf(value), x(orb[0]), sheetY(orb[1]) + 10, Color.WHITE);
        canvas.setFontSize(LABEL_SIZE);
        centred(canvas, name, x(box[0]), sheetY(box[1]) + 6, TEXT);
    }

    private int sheetY(int sheetPictureY) {
        return y(SHEET_TOP + sheetPictureY);
    }

    private static void centred(Canvas canvas, String text, int centreX, int baseline, Color colour) {
        shadowed(canvas, text, centreX - canvas.getTextWidth(text) / 2, baseline, colour);
    }

    private static void shadowed(Canvas canvas, String text, int x, int y, Color colour) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }

    private static BufferedImage buildSheet() {
        int height = HEIGHT - SHEET_TOP;
        BufferedImage full = ImageLoader.createCompatibleImage(WIDTH, height, Transparency.OPAQUE);
        Graphics2D g = full.createGraphics();
        g.setColor(new Color(12, 12, 14));
        g.fillRect(0, 0, WIDTH, height);
        g.drawImage(ImageLoader.load("poe/ui/common/CharacterPanelBackdrop.png"), 0, 0, null);
        g.drawImage(InventoryPanel.load("PanelFrameBottom"), (WIDTH - 936) / 2, SHEET_HEIGHT, null);
        g.dispose();
        BufferedImage scaled = ImageLoader.createCompatibleImage((int) Math.round(WIDTH * SCALE),
                (int) Math.round(height * SCALE), Transparency.OPAQUE);
        Graphics2D sg = scaled.createGraphics();
        sg.drawImage(scaled(full), 0, 0, null);
        sg.dispose();
        return scaled;
    }
}
