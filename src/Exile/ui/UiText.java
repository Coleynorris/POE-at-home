package Exile.ui;

import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

// A paragraph of the UI kit wrapped to a width in pixels: whole words go on a line while
// they fit, a word longer than the width is cut into pieces that fit. Left aligned, one
// line every LINE_HEIGHT pixels. Also holds the kit's font and colours, shared by the list,
// the buttons and the panel.
// The font is the one every screen of the game already draws with (the inventory, the death
// screen, the HUD): Java's default "Dialog" font, at TEXT_SIZE pixels.
public class UiText extends UiControl {
    // The Phase 1 rule: text at least 28 px high on the 1920x1080 screen.
    public static final int TEXT_SIZE = 28;
    public static final int LINE_HEIGHT = 36;
    // Light stone grey for text, gold for titles and button labels, as in PoE's windows.
    public static final Color TEXT = new Color(200, 196, 186);
    public static final Color GOLD = new Color(232, 188, 128);
    public static final Color SHADOW = new Color(0, 0, 0, 200);

    private static FontMetrics metrics;

    private final List<String> lines;
    // Drawn once: the text never changes after the block is made.
    private final BufferedImage picture;

    // Room between the text and the edge of its inset, when it has one.
    public static final int INSET_PAD = 14;

    private final int pad;

    public UiText(UiPanel panel, int x, int y, int width, String text) {
        this(panel, x, y, width, text, false);
    }

    // inset: the text sits in a dark stone inset with a bronze rim (UiPanel.drawInset), drawn
    // INSET_PAD pixels round the text's own box (x, y, width and the lines' height).
    public UiText(UiPanel panel, int x, int y, int width, String text, boolean inset) {
        super(panel, x, y, width, wrap(text, width).size() * LINE_HEIGHT);
        lines = wrap(text, width);
        pad = inset ? INSET_PAD : 0;
        // Two pixels more each way for the shadow.
        picture = ImageLoader.createCompatibleImage(width + 2 * pad + 2, height + 2 * pad + 2, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        if (inset) {
            UiPanel.drawInset(canvas, 0, 0, width + 2 * pad, height + 2 * pad);
        }
        canvas.setFontSize(TEXT_SIZE);
        for (int i = 0; i < lines.size(); i++) {
            drawShadowed(canvas, lines.get(i), pad, pad + baseline(i), TEXT);
        }
        graphics.dispose();
        UiPanel.countPicture();
    }

    @Override
    public String describe() {
        return "text";
    }

    public List<String> getLines() {
        return lines;
    }

    // The widest line in pixels (never more than the block's width).
    public int maxLineWidth() {
        int widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, width(line));
        }
        return widest;
    }

    public int getBlockWidth() {
        return width;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY) {
        canvas.drawImage(picture, screenX() - pad, screenY() - pad);
    }

    // The baseline of line i from the top of a block (the text sits in the middle of its line).
    public static int baseline(int line) {
        FontMetrics font = metrics();
        return line * LINE_HEIGHT + (LINE_HEIGHT - font.getAscent() - font.getDescent()) / 2 + font.getAscent();
    }

    // Words put on lines no wider than width pixels; a word wider than that is cut.
    public static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            String longer = line.isEmpty() ? word : line + " " + word;
            if (width(longer) <= width) {
                line = new StringBuilder(longer);
                continue;
            }
            if (!line.isEmpty()) {
                lines.add(line.toString());
                line = new StringBuilder();
            }
            // A word too long for a line of its own is cut where the width runs out.
            String rest = word;
            while (width(rest) > width) {
                int fits = 1;
                while (fits < rest.length() && width(rest.substring(0, fits + 1)) <= width) {
                    fits++;
                }
                lines.add(rest.substring(0, fits));
                rest = rest.substring(fits);
            }
            line.append(rest);
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    public static int width(String text) {
        return metrics().stringWidth(text);
    }

    // The font's height in pixels (ascent + descent + leading), for the notes.
    public static int fontHeight() {
        return metrics().getHeight();
    }

    public static String fontName() {
        return metrics().getFont().getFontName();
    }

    // Measured on a picture set up as the screen is (the same default font and hints).
    private static synchronized FontMetrics metrics() {
        if (metrics == null) {
            BufferedImage scratch = ImageLoader.createCompatibleImage(1, 1, Transparency.TRANSLUCENT);
            Graphics2D graphics = UiPanel.prepare(scratch);
            graphics.setFont(graphics.getFont().deriveFont((float) TEXT_SIZE));
            metrics = graphics.getFontMetrics();
            graphics.dispose();
        }
        return metrics;
    }

    public static void drawShadowed(Canvas canvas, String text, int x, int y, Color colour) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }
}
