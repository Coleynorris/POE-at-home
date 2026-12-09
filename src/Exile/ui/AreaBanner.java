package Exile.ui;

import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

// The area's name in large letters at the top middle of the screen for a few seconds after
// arriving in a zone, as in PoE (G02). It fades in, stays, then fades out; the game goes on
// under it and it takes no clicks. Separate from the quest tracker's objective banner.
// Time counts in game updates (60 a second), so it lasts as long at any frame rate.
// The name and its line are drawn once into a picture when the banner starts (under the
// loading screen), so a frame only draws that picture at the banner's opacity.
public class AreaBanner {
    // Fade in over 0.5 s, fully drawn until 2.5 s, faded out at 3.0 s (spec 064, unverified:
    // judged from gameplay footage; no game table gives it).
    public static final int FADE_IN_UPDATES = 30;
    public static final int HOLD_UNTIL = 150;
    public static final int LIFE_UPDATES = 180;
    // The project's font, large: about 40 px capitals, 3-4 % of the screen's height as in the
    // game's title (the real font is Fontin Smallcaps, not in this project).
    public static final int TEXT_SIZE = 56;
    // The name's baseline on the 1920x1080 screen, centred at x 960 (spec 064, unverified:
    // a fifth to a quarter of the way down, well above the character).
    public static final int BASELINE = 250;
    // How far the name may go up to clear the objective banner; when that is not enough it
    // goes just under the objective banner instead.
    public static final int MAX_SHIFT_UP = 40;
    private static final int GAP_TO_OTHER = 8;
    // Pale gold-white letters with a dark rim, so they read on sand and on dark ground.
    public static final Color TEXT = new Color(242, 226, 188);
    private static final Color RIM = new Color(16, 11, 6, 235);
    private static final Color SHADOW = new Color(0, 0, 0, 150);
    private static final int RIM_WIDTH = 2;
    private static final int SHADOW_OFFSET = 3;
    // The thin gold line under the name, a little wider than it, fading at both ends.
    public static final Color LINE = new Color(205, 168, 104);
    private static final int LINE_BELOW_BASELINE = 18;
    private static final int LINE_THICKNESS = 2;
    private static final int LINE_OVERHANG = 30;
    // Room round the text in the picture for the rim, the shadow and the line's ends.
    private static final int PAD = LINE_OVERHANG + 4;

    private String name;
    private int age;
    private boolean shown;
    private BufferedImage picture;
    // Where the baseline sits in the picture, and the text's ink box and the picture's drawn
    // box inside it.
    private int pictureBaseline;
    private Rectangle textInPicture;
    private Rectangle inkInPicture;
    // On the screen, as last drawn (null: not drawn yet).
    private Rectangle lastTextBox;
    private Rectangle lastBox;
    private int lastBaseline;
    private boolean lastHidden;

    // Starts the banner again from nothing with this area name.
    public void show(String areaName) {
        name = areaName;
        age = 0;
        shown = true;
        makePicture();
    }

    // One game update.
    public void update() {
        if (shown && age < LIFE_UPDATES) {
            age++;
        }
    }

    public boolean isVisible() {
        return shown && age < LIFE_UPDATES;
    }

    // Rising from 0 to 1 over the fade in, 1 until HOLD_UNTIL, then falling to 0 at the end.
    public double getAlpha() {
        if (!isVisible()) {
            return 0;
        }
        if (age < FADE_IN_UPDATES) {
            return age / (double) FADE_IN_UPDATES;
        }
        if (age < HOLD_UNTIL) {
            return 1;
        }
        return (LIFE_UPDATES - age) / (double) (LIFE_UPDATES - HOLD_UNTIL);
    }

    public int getUpdatesLeft() {
        return shown ? LIFE_UPDATES - age : 0;
    }

    public String getText() {
        return name;
    }

    // Draws the name at the top middle. avoid: the objective banner's box while it shows (or
    // null): the name goes up to MAX_SHIFT_UP px to clear it, else just under it. hiddenUnder:
    // a see-through window (the talk window) or null; under it the name is left out, as the
    // NPCs' labels are: through the window's body it would read as one of its lines.
    public void draw(Canvas canvas, Rectangle avoid, Rectangle hiddenUnder) {
        if (!isVisible() || picture == null) {
            return;
        }
        int baseline = BASELINE;
        if (avoid != null && boxAt(baseline).intersects(avoid)) {
            baseline = BASELINE - MAX_SHIFT_UP;
            if (boxAt(baseline).intersects(avoid)) {
                baseline = avoid.y + avoid.height + GAP_TO_OTHER + pictureBaseline - inkInPicture.y;
            }
        }
        int left = (Config.GAME_WIDTH - picture.getWidth()) / 2;
        int top = baseline - pictureBaseline;
        lastHidden = hiddenUnder != null && boxAt(baseline).intersects(hiddenUnder);
        if (!lastHidden) {
            canvas.setOpacity((float) getAlpha());
            canvas.drawImage(picture, left, top);
            canvas.resetOpacity();
        }
        lastBaseline = baseline;
        lastTextBox = new Rectangle(left + textInPicture.x, top + textInPicture.y, textInPicture.width,
                textInPicture.height);
        lastBox = new Rectangle(left + inkInPicture.x, top + inkInPicture.y, inkInPicture.width, inkInPicture.height);
    }

    // The drawn box (text, rim and line) with the name's baseline there.
    private Rectangle boxAt(int baseline) {
        int left = (Config.GAME_WIDTH - picture.getWidth()) / 2;
        int top = baseline - pictureBaseline;
        return new Rectangle(left + inkInPicture.x, top + inkInPicture.y, inkInPicture.width, inkInPicture.height);
    }

    // The ink of the letters on the screen as last drawn (capture scenarios), or null.
    public Rectangle getLastTextBox() {
        return lastTextBox;
    }

    // Everything drawn (letters, rim, shadow, line) as last drawn, or null.
    public Rectangle getLastBox() {
        return lastBox;
    }

    public int getLastBaseline() {
        return lastBaseline;
    }

    // True when the last frame left the name out under a see-through window.
    public boolean isLastHidden() {
        return lastHidden;
    }

    private void makePicture() {
        BufferedImage scratch = ImageLoader.createCompatibleImage(1, 1, Transparency.TRANSLUCENT);
        Graphics2D measure = UiPanel.prepare(scratch);
        Font font = measure.getFont().deriveFont((float) TEXT_SIZE);
        measure.setFont(font);
        FontMetrics metrics = measure.getFontMetrics();
        FontRenderContext context = measure.getFontRenderContext();
        Rectangle2D ink = font.createGlyphVector(context, name).getVisualBounds();
        int textWidth = metrics.stringWidth(name);
        measure.dispose();

        int width = textWidth + 2 * PAD;
        pictureBaseline = PAD + metrics.getAscent();
        int height = pictureBaseline + Math.max(metrics.getDescent(), LINE_BELOW_BASELINE + LINE_THICKNESS) + PAD;
        picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setFont(font);
        int x = PAD;
        int y = pictureBaseline;
        // The line first, so the letters' rim lies over it where a descender reaches it.
        int lineY = y + LINE_BELOW_BASELINE;
        int lineLeft = x - LINE_OVERHANG;
        int lineWidth = textWidth + 2 * LINE_OVERHANG;
        Color clear = new Color(LINE.getRed(), LINE.getGreen(), LINE.getBlue(), 0);
        graphics.setPaint(new Color(0, 0, 0, 140));
        graphics.fillRect(lineLeft + LINE_OVERHANG / 2, lineY + LINE_THICKNESS, lineWidth - LINE_OVERHANG, 1);
        graphics.setPaint(new LinearGradientPaint(lineLeft, 0, lineLeft + lineWidth, 0, new float[] {0f, 0.2f, 0.8f, 1f},
                new Color[] {clear, LINE, LINE, clear}));
        graphics.fillRect(lineLeft, lineY, lineWidth, LINE_THICKNESS);
        // A soft shadow, the dark rim all round, then the letters.
        graphics.setPaint(SHADOW);
        graphics.drawString(name, x + SHADOW_OFFSET, y + SHADOW_OFFSET);
        graphics.setPaint(RIM);
        for (int dx = -RIM_WIDTH; dx <= RIM_WIDTH; dx++) {
            for (int dy = -RIM_WIDTH; dy <= RIM_WIDTH; dy++) {
                if (dx != 0 || dy != 0) {
                    graphics.drawString(name, x + dx, y + dy);
                }
            }
        }
        graphics.setPaint(TEXT);
        graphics.drawString(name, x, y);
        graphics.dispose();

        textInPicture = new Rectangle(x + (int) Math.floor(ink.getX()), y + (int) Math.floor(ink.getY()),
                (int) Math.ceil(ink.getWidth()), (int) Math.ceil(ink.getHeight()));
        // The rim and shadow reach a few px past the letters; the line reaches its overhang.
        int inkTop = textInPicture.y - RIM_WIDTH;
        int inkBottom = Math.max(textInPicture.y + textInPicture.height + SHADOW_OFFSET, lineY + LINE_THICKNESS + 1);
        int inkLeft = Math.min(textInPicture.x - RIM_WIDTH, lineLeft);
        int inkRight = Math.max(textInPicture.x + textInPicture.width + SHADOW_OFFSET, lineLeft + lineWidth);
        inkInPicture = new Rectangle(inkLeft, inkTop, inkRight - inkLeft, inkBottom - inkTop);
    }
}
