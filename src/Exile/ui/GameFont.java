package Exile.ui;

import Engine.Canvas;

import java.awt.*;

// The game writes its HUD text (flask and skill keys, quest tracker, ground labels) in Fontin, a
// serif, the quest names and the ground labels in small capitals. The project has no font file,
// so Java's default "Dialog" font stands in, the font the HUD used before (the user found it closer
// to the game than Java's serif, playtest 2026-11-29). Small capitals are drawn as capitals at two sizes: an upper-case
// letter (or a digit) at the full size, a lower-case one as a smaller capital.
// Every method sets the canvas's font back to what it was.
public final class GameFont {
    // A lower-case letter is a capital this share of the size: measured on the real ground labels,
    // capitals 12.5 px and small capitals 9.3 px high (YouTube _by-r2rX5WY at 11:30).
    public static final double SMALL_CAPS_SHARE = 0.75;
    private static final java.util.Map<Integer, Font> fonts = new java.util.HashMap<>();

    private GameFont() {
    }

    // The stand-in font at a size (bold or not), made once per size.
    public static Font serif(int size, boolean bold) {
        return fonts.computeIfAbsent(size * 2 + (bold ? 1 : 0),
                key -> new Font(Font.DIALOG, bold ? Font.BOLD : Font.PLAIN, size));
    }

    // Plain text in the serif with a shadow (null: none) 1 px down and right.
    public static void draw(Canvas canvas, int x, int baseline, String text, int size, boolean bold, Color colour,
                            Color shadow) {
        Font old = canvas.getFont();
        canvas.setFont(serif(size, bold));
        if (shadow != null) {
            canvas.drawString(x + 1, baseline + 1, text, shadow);
        }
        canvas.drawString(x, baseline, text, colour);
        canvas.setFont(old);
    }

    public static int width(Canvas canvas, String text, int size, boolean bold) {
        Font old = canvas.getFont();
        canvas.setFont(serif(size, bold));
        int width = canvas.getTextWidth(text);
        canvas.setFont(old);
        return width;
    }

    // Text in small capitals: the capitals at size, the rest at SMALL_CAPS_SHARE of it.
    public static void drawSmallCaps(Canvas canvas, int x, int baseline, String text, int size, Color colour,
                                     Color shadow) {
        drawSmallCaps(canvas, x, baseline, text, size, false, colour, shadow);
    }

    // The same in the bold stand-in (Fontin's strokes on the vendor Sell window's plaques, buttons
    // and hint are heavier than Dialog's plain ones, spec 118).
    public static void drawSmallCaps(Canvas canvas, int x, int baseline, String text, int size, boolean bold,
                                     Color colour, Color shadow) {
        Font old = canvas.getFont();
        int smallSize = smallSize(size);
        int start = 0;
        while (start < text.length()) {
            boolean big = isBig(text.charAt(start));
            int end = start + 1;
            while (end < text.length() && isBig(text.charAt(end)) == big) {
                end++;
            }
            String run = text.substring(start, end).toUpperCase(java.util.Locale.ROOT);
            canvas.setFont(serif(big ? size : smallSize, bold));
            if (shadow != null) {
                canvas.drawString(x + 1, baseline + 1, run, shadow);
            }
            canvas.drawString(x, baseline, run, colour);
            x += canvas.getTextWidth(run);
            start = end;
        }
        canvas.setFont(old);
    }

    public static int smallCapsWidth(Canvas canvas, String text, int size) {
        return smallCapsWidth(canvas, text, size, false);
    }

    public static int smallCapsWidth(Canvas canvas, String text, int size, boolean bold) {
        Font old = canvas.getFont();
        int smallSize = smallSize(size);
        int width = 0;
        // Run by run, as drawSmallCaps draws them.
        int start = 0;
        while (start < text.length()) {
            boolean big = isBig(text.charAt(start));
            int end = start + 1;
            while (end < text.length() && isBig(text.charAt(end)) == big) {
                end++;
            }
            canvas.setFont(serif(big ? size : smallSize, bold));
            width += canvas.getTextWidth(text.substring(start, end).toUpperCase(java.util.Locale.ROOT));
            start = end;
        }
        canvas.setFont(old);
        return width;
    }

    private static int smallSize(int size) {
        return (int) Math.round(size * SMALL_CAPS_SHARE);
    }

    private static boolean isBig(char letter) {
        return !Character.isLowerCase(letter);
    }
}
