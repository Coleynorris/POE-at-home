package Exile.ui;

import Exile.audio.SoundEffects;
import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;

// The game's generic button (ButtonGeneric{Normal,Hover,Pressed}{Left,Middle,Right}): left
// end, middle repeated to the width, right end, the label centred in gold. Hover while the
// mouse is over it, pressed while the left button is held on it (darker, the label a pixel
// lower), as PoE's buttons. A click counts when the button is let go over the same button
// that took the press; let go elsewhere, nothing happens. A disabled button keeps the
// normal pieces with a greyed label and ignores clicks (the "Resurrect in Town" look).
public class UiButton extends UiControl {
    public enum Look { NORMAL, HOVER, PRESSED, DISABLED }

    // A label in the game's small capitals (bold Dialog for Fontin's heavier strokes) at its own
    // size and colours (enabled; disabled), for the buttons whose real look was measured (the
    // vendor Sell window's Accept and Cancel, spec 118). Without it, the kit's gold label.
    // bold: Dialog's bold for Fontin's heavier strokes; capitals: every letter a full capital (the
    // Escape menu's labels, spec 120) instead of small capitals.
    public record Letters(int size, Color enabled, Color disabled, boolean bold, boolean capitals) {
        public Letters(int size, Color enabled, Color disabled) {
            this(size, enabled, disabled, true, false);
        }
    }

    private static final String ART = "poe/ui/hud/ButtonGeneric";
    private static final Color HOVER_TEXT = new Color(255, 222, 170);
    private static final Color PRESSED_TEXT = new Color(205, 165, 110);
    private static final Color DISABLED_TEXT = new Color(120, 116, 108);
    private static final Color DISABLED_SHADE = new Color(30, 30, 30, 150);
    private static final Color PRESSED_SHADE = new Color(0, 0, 0, 115);
    // Room kept free at each end of the label.
    private static final int LABEL_MARGIN = 12;

    // The game's pieces at each scale buttons use (the kit's, the Escape menu's), loaded once.
    private static final java.util.Map<Double, BufferedImage[][]> piecesByScale = new java.util.HashMap<>();

    private final String label;
    private final Runnable onClick;
    private final Letters letters;
    private String shownLabel;
    // One picture per look, drawn when the button is made (no scaling or text while playing).
    private final BufferedImage[] looks = new BufferedImage[Look.values().length];
    private boolean enabled = true;
    // The left button went down on this button and is still held.
    private boolean armed;
    private boolean hovered;
    private boolean held;
    private int clicks;
    private int cancelledReleases;

    // width: at least the two ends; the height is the pieces' height.
    public UiButton(UiPanel panel, int x, int y, int width, String label, Runnable onClick) {
        this(panel, x, y, width, label, onClick, null);
    }

    // letters: the label's small capitals and colours, or null for the kit's gold label.
    public UiButton(UiPanel panel, int x, int y, int width, String label, Runnable onClick, Letters letters) {
        this(panel, x, y, width, label, onClick, letters, UiPanel.KIT_SCALE);
    }

    // scale: game pixels per piece pixel (a button measured on the real game at its own size).
    public UiButton(UiPanel panel, int x, int y, int width, String label, Runnable onClick, Letters letters,
                    double scale) {
        super(panel, x, y, Math.max(width, minimumWidth(scale)), pieces(scale)[0][0].getHeight());
        this.label = label;
        this.onClick = onClick;
        this.letters = letters;
        BufferedImage[][] set = pieces(scale);
        for (Look look : Look.values()) {
            looks[look.ordinal()] = drawLook(look, set);
        }
    }

    public static int minimumWidth() {
        return minimumWidth(UiPanel.KIT_SCALE);
    }

    private static int minimumWidth(double scale) {
        return pieces(scale)[0][0].getWidth() + pieces(scale)[0][2].getWidth();
    }

    public static int buttonHeight() {
        return buttonHeight(UiPanel.KIT_SCALE);
    }

    public static int buttonHeight(double scale) {
        return pieces(scale)[0][0].getHeight();
    }

    @Override
    public String describe() {
        return "button " + label;
    }

    public String getLabel() {
        return label;
    }

    // The label as drawn: shorter than getLabel when it had to be cut to fit (test hook).
    public String getShownLabel() {
        return shownLabel;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            armed = false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    // The look the button has now, from the mouse it was last given.
    public Look getLook() {
        if (!enabled) {
            return Look.DISABLED;
        }
        if (armed && hovered && held) {
            return Look.PRESSED;
        }
        return hovered ? Look.HOVER : Look.NORMAL;
    }

    // Clicks delivered (released over the button) since it was made.
    public int getClicks() {
        return clicks;
    }

    // Presses let go away from the button: no click.
    public int getCancelledReleases() {
        return cancelledReleases;
    }

    @Override
    protected void press(int pointX, int pointY) {
        if (enabled) {
            armed = true;
            held = true;
            hovered = true;
        }
    }

    @Override
    protected void update(int mouseX, int mouseY, boolean held) {
        this.held = held;
        hovered = contains(mouseX, mouseY);
        if (armed && !held) {
            armed = false;
            if (hovered && enabled) {
                clicks++;
                SoundEffects.fire("ui_click");
                if (onClick != null) {
                    onClick.run();
                }
            } else {
                cancelledReleases++;
            }
        }
    }

    @Override
    protected void reset() {
        armed = false;
        hovered = false;
        held = false;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY) {
        canvas.drawImage(looks[getLook().ordinal()], screenX(), screenY());
    }

    private BufferedImage drawLook(Look look, BufferedImage[][] pieces) {
        BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        BufferedImage[] set = pieces[look == Look.HOVER ? 1 : look == Look.PRESSED ? 2 : 0];
        UiPanel.drawRow(canvas, set, 0, 0, width);
        if (look == Look.DISABLED) {
            canvas.drawRectangle(4, 4, width - 8, height - 8, DISABLED_SHADE);
        } else if (look == Look.PRESSED) {
            // The game's pressed plate is only a little darker than the normal one: a shade
            // inside the rim makes the push easier to see.
            canvas.drawRectangle(4, 4, width - 8, height - 8, PRESSED_SHADE);
        }
        if (letters != null) {
            drawLetters(canvas, look);
            graphics.dispose();
            UiPanel.countPicture();
            return picture;
        }
        canvas.setFontSize(UiText.TEXT_SIZE);
        Color colour = switch (look) {
            case NORMAL -> UiText.GOLD;
            case HOVER -> HOVER_TEXT;
            case PRESSED -> PRESSED_TEXT;
            case DISABLED -> DISABLED_TEXT;
        };
        String text = label;
        // A label too long for the button loses letters at its end rather than run over the edges.
        while (text.length() > 1 && canvas.getTextWidth(text) > width - 2 * LABEL_MARGIN) {
            text = text.substring(0, text.length() - 1);
        }
        shownLabel = text;
        int textX = (width - canvas.getTextWidth(text)) / 2;
        FontMetrics font = graphics.getFontMetrics();
        int baseline = (height - font.getAscent() - font.getDescent()) / 2 + font.getAscent();
        // Pressed: the label goes a pixel down, as if the plate were pushed in.
        int shift = look == Look.PRESSED ? 1 : 0;
        UiText.drawShadowed(canvas, text, textX + shift, baseline + shift, colour);
        graphics.dispose();
        UiPanel.countPicture();
        return picture;
    }

    // The label in small capitals (shown as capitals), the capitals centred on the plate.
    private void drawLetters(Canvas canvas, Look look) {
        Color colour = switch (look) {
            case NORMAL -> letters.enabled();
            case HOVER -> HOVER_TEXT;
            case PRESSED -> PRESSED_TEXT;
            case DISABLED -> letters.disabled();
        };
        // Full capitals: every letter at the size (an upper-case text has no small capitals).
        String text = letters.capitals() ? label.toUpperCase(java.util.Locale.ROOT) : label;
        boolean bold = letters.bold();
        while (text.length() > 1 && GameFont.smallCapsWidth(canvas, text, letters.size(), bold) > width - 2 * LABEL_MARGIN) {
            text = text.substring(0, text.length() - 1);
        }
        // Full capitals: the label as given, as long as it was drawn (its case is the drawing's).
        shownLabel = letters.capitals() ? label.substring(0, text.length()) : text.toUpperCase(java.util.Locale.ROOT);
        int textX = (width - GameFont.smallCapsWidth(canvas, text, letters.size(), bold)) / 2;
        // Dialog's capitals are 0.72 of its size high.
        int baseline = (height + (int) Math.round(letters.size() * 0.72)) / 2;
        int shift = look == Look.PRESSED ? 1 : 0;
        GameFont.drawSmallCaps(canvas, textX + shift, baseline + shift, text, letters.size(), bold, colour,
                UiText.SHADOW);
    }

    // Normal, hover and pressed sets of left, middle and right pieces at a scale.
    private static synchronized BufferedImage[][] pieces(double scale) {
        return piecesByScale.computeIfAbsent(scale, key -> {
            String[] looks = {"Normal", "Hover", "Pressed"};
            BufferedImage[][] set = new BufferedImage[looks.length][];
            for (int i = 0; i < looks.length; i++) {
                set[i] = new BufferedImage[]{UiPanel.piece(ART + looks[i] + "Left", key),
                        UiPanel.piece(ART + looks[i] + "Middle", key), UiPanel.piece(ART + looks[i] + "Right", key)};
            }
            return set;
        });
    }
}
