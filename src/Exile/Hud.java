package Exile;

import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;

// What is drawn over the zone for the player: the game's own bottom frame (statues,
// flask and skill slots) with the life and mana globes, and the character menu (C).
// The pictures come from PoE's UI files (resources/poe/ui/hud) and are scaled once.
public class Hud {
    private static final String ART = "poe/ui/hud/";
    // Size of the game's UI pictures at 1080p (they are made for 4K-ready screens).
    private static final double SCALE = 0.625;
    // Where the globe sits inside each frame picture (picture pixels): centre and size.
    private static final int LIFE_CENTRE_X = 218;
    private static final int MANA_CENTRE_X = 692;
    private static final int GLOBE_CENTRE_Y = 166;
    private static final int GLOBE_PICTURE_SIZE = 322;
    private static final int TEXT_SIZE = 28;
    private static final int TITLE_SIZE = 36;
    private static final Color SHADOW = new Color(0, 0, 0, 170);
    private static final Color PANEL = new Color(16, 12, 10, 225);
    private static final Color PANEL_RIM = new Color(150, 120, 70);
    private static final Color GOLD = new Color(220, 190, 130);
    private static final int PANEL_X = 40;
    private static final int PANEL_Y = 170;
    private static final int PANEL_WIDTH = 480;
    private static final int PANEL_HEIGHT = 340;
    private static final int LINE_HEIGHT = 44;

    private final BufferedImage leftFrame = load("MainLeft", 1);
    private final BufferedImage rightFrame = load("MainRight", 1);
    private final int globeSize = (int) Math.round(GLOBE_PICTURE_SIZE * SCALE);
    private final BufferedImage[] life = globe("OrbLife");
    private final BufferedImage[] mana = globe("OrbMana");
    private final int frameTop = Config.GAME_HEIGHT - leftFrame.getHeight();
    private final int rightFrameX = Config.GAME_WIDTH - rightFrame.getWidth();
    private boolean characterMenuOpen;

    public void toggleCharacterMenu() {
        characterMenuOpen = !characterMenuOpen;
    }

    public boolean isCharacterMenuOpen() {
        return characterMenuOpen;
    }

    public void draw(Canvas canvas, Player player) {
        int globeTop = frameTop + (int) Math.round(GLOBE_CENTRE_Y * SCALE) - globeSize / 2;
        drawGlobe(canvas, (int) Math.round(LIFE_CENTRE_X * SCALE) - globeSize / 2, globeTop,
                life, player.getLife(), player.getMaximumLife());
        drawGlobe(canvas, rightFrameX + (int) Math.round(MANA_CENTRE_X * SCALE) - globeSize / 2, globeTop,
                mana, player.getMana(), player.getMaximumMana());
        canvas.drawImage(leftFrame, 0, frameTop);
        canvas.drawImage(rightFrame, rightFrameX, frameTop);
        if (characterMenuOpen) {
            drawCharacterMenu(canvas, player);
        }
    }

    // An empty globe, the liquid up to the current level, then the glass highlight.
    private void drawGlobe(Canvas canvas, int x, int y, BufferedImage[] layers, double value, int maximum) {
        canvas.drawImage(layers[0], x, y);
        double fraction = maximum == 0 ? 0 : Math.max(0, Math.min(1, value / maximum));
        int height = (int) Math.round(globeSize * fraction);
        if (height > 0) {
            canvas.drawImage(layers[1], new Rectangle(0, globeSize - height, globeSize, height),
                    x, y + globeSize - height);
        }
        canvas.drawImage(layers[2], x, y);
        canvas.setFontSize(TEXT_SIZE);
        String text = (int) Math.ceil(value) + " / " + maximum;
        drawText(canvas, x + (globeSize - canvas.getTextWidth(text)) / 2, y - 14, text, Color.WHITE);
    }

    private BufferedImage[] globe(String name) {
        return new BufferedImage[]{load(name + "Background", GLOBE_PICTURE_SIZE / 314.0),
                load(name + "Content", GLOBE_PICTURE_SIZE / 314.0),
                load(name + "Foreground", GLOBE_PICTURE_SIZE / 314.0)};
    }

    // Loads a UI picture at 1080p size; extra: further scaling of this picture.
    private static BufferedImage load(String name, double extra) {
        BufferedImage image = ImageLoader.load(ART + name + ".png");
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * SCALE * extra),
                (int) Math.round(image.getHeight() * SCALE * extra));
    }

    private void drawCharacterMenu(Canvas canvas, Player player) {
        canvas.drawRectangle(PANEL_X, PANEL_Y, PANEL_WIDTH, PANEL_HEIGHT, PANEL);
        canvas.drawRectangleOutline(PANEL_X, PANEL_Y, PANEL_WIDTH, PANEL_HEIGHT, 3, PANEL_RIM);
        int left = PANEL_X + 30;
        int right = PANEL_X + PANEL_WIDTH - 30;
        int y = PANEL_Y + 55;
        canvas.setFontSize(TITLE_SIZE);
        drawText(canvas, left, y, player.getCharacterClass().getDisplayName(), GOLD);
        canvas.setFontSize(TEXT_SIZE);
        String level = "Level " + player.getLevel();
        drawText(canvas, right - canvas.getTextWidth(level), y, level, GOLD);
        y += LINE_HEIGHT + 16;
        Stats stats = player.getStats();
        drawLine(canvas, left, right, y, "Strength", String.valueOf(stats.getInt(Stat.STRENGTH)));
        drawLine(canvas, left, right, y += LINE_HEIGHT, "Dexterity", String.valueOf(stats.getInt(Stat.DEXTERITY)));
        drawLine(canvas, left, right, y += LINE_HEIGHT, "Intelligence", String.valueOf(stats.getInt(Stat.INTELLIGENCE)));
        y += 16;
        drawLine(canvas, left, right, y += LINE_HEIGHT, "Life",
                (int) Math.ceil(player.getLife()) + " / " + player.getMaximumLife());
        drawLine(canvas, left, right, y += LINE_HEIGHT, "Mana",
                (int) Math.ceil(player.getMana()) + " / " + player.getMaximumMana());
    }

    private void drawLine(Canvas canvas, int left, int right, int y, String name, String value) {
        drawText(canvas, left, y, name, Color.WHITE);
        drawText(canvas, right - canvas.getTextWidth(value), y, value, Color.WHITE);
    }

    private void drawText(Canvas canvas, int x, int y, String text, Color colour) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }
}
