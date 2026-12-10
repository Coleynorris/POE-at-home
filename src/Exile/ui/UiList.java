package Exile.ui;

import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

// A scrolling list of text lines with the game's scrollbar on its right: ScrollbarUp at the
// top, ScrollbarDown at the bottom, ScrollbarTrack repeated between them, and the thumb
// (ScrollbarThumbTop, ThumbMiddle repeated, ThumbBottom) whose length is the share of the
// lines that shows. The wheel over the list, a click on an arrow (one line), a click on the
// track (one page) and dragging the thumb all scroll. Only whole lines show, so nothing is
// drawn outside the list. The first line shown never goes below the first line or so far
// that blank space shows after the last.
public class UiList extends UiControl {
    // Lines per wheel notch (the usual Windows setting; PoE's own value is not in its data).
    public static final int LINES_PER_NOTCH = 3;
    private static final String ART = "poe/ui/common/Scrollbar";
    // Room above and below the lines (the paragraph inset's own padding, so both insets
    // read alike), and left of them.
    private static final int PAD = UiText.INSET_PAD;
    private static final int TEXT_LEFT = 14;
    // The atlas pieces mix cold grey (the thumb's rim) with brown and orange; each pixel is
    // put on one bronze ramp by its brightness, so the bar reads as one warm bronze, as the
    // game's stash scrollbar does. The arrows are brightened more, so their glyph reads on
    // the dark track.
    private static final int[] BRONZE_DARK = {34, 24, 12};
    private static final int[] BRONZE_LIGHT = {200, 150, 90};
    private static final double THUMB_LIFT = 0.8;
    private static final double ARROW_LIFT = 0.5;
    // The selected line of a selectable list: a faint gold band with a gold rim.
    private static final Color SELECTED_BAND = new Color(232, 188, 128, 45);
    private static final Color SELECTED_RIM = new Color(232, 188, 128, 150);
    private static final Color HOVER_BAND = new Color(232, 188, 128, 20);
    // Room between a line and its suffix.
    private static final String SUFFIX_GAP = "   ";

    private enum Part { TEXT, UP, DOWN, THUMB, ABOVE_THUMB, BELOW_THUMB }

    private static BufferedImage up;
    private static BufferedImage down;
    private static BufferedImage track;
    private static BufferedImage thumbTop;
    private static BufferedImage thumbMiddle;
    private static BufferedImage thumbBottom;

    private final List<String> lines = new ArrayList<>();
    private final int visible;
    // The text's font size and the room per line (the kit's, or a window's own smaller text).
    private final int textSize;
    private final int lineHeight;
    // False: no dark inset behind the lines (the panel draws its own backing).
    private final boolean inset;
    // The background, the frame and the scrollbar's arrows and track: drawn once.
    private final BufferedImage frame;
    // The thumb at its length, drawn once.
    private final BufferedImage thumb;
    // Index of the first line shown.
    private int first;
    private boolean draggingThumb;
    // Where on the thumb it was grabbed (pixels from its top).
    private int grabY;
    private boolean barShown = true;
    // Per line (after wrapping): its colour (null: the kit's text colour), and a suffix drawn
    // after it in its own colour (the journal's gold "Quest Complete"), or null.
    private final Map<Integer, Color> lineColours = new HashMap<>();
    private final Map<Integer, String> suffixes = new HashMap<>();
    private final Map<Integer, Color> suffixColours = new HashMap<>();
    // Per line: a text drawn against the right end of the line (the title screen's
    // "Level 12 Marauder" beside the name), and its colour.
    private final Map<Integer, String> rightTexts = new HashMap<>();
    private final Map<Integer, Color> rightColours = new HashMap<>();
    // A selectable list: a click on a line selects it (drawn on a gold band) and tells this.
    private IntConsumer onSelect;
    private int selected = -1;
    private boolean hoverShown;

    // entries: each is wrapped to the list's text width (one entry may take several lines).
    public UiList(UiPanel panel, int x, int y, int width, int visibleLines, List<String> entries) {
        this(panel, x, y, width, visibleLines, entries, true);
    }

    // inset: the lines sit in the kit's dark inset; without it, only the lines and the
    // scrollbar are drawn. An empty entry is kept as a blank line (a paragraph break).
    public UiList(UiPanel panel, int x, int y, int width, int visibleLines, List<String> entries, boolean inset) {
        this(panel, x, y, width, visibleLines, entries, inset, false);
    }

    // barOnlyWhenNeeded: no scrollbar at all when every line shows (an NPC's short speech,
    // as the game's dialogue window has none then); the text keeps the same width.
    public UiList(UiPanel panel, int x, int y, int width, int visibleLines, List<String> entries, boolean inset,
                  boolean barOnlyWhenNeeded) {
        this(panel, x, y, width, visibleLines, entries, inset, barOnlyWhenNeeded, UiText.TEXT_SIZE, UiText.LINE_HEIGHT);
    }

    // textSize, lineHeight: text of that font size, one line every lineHeight pixels (the NPC
    // speech's smaller text) instead of the kit's.
    public UiList(UiPanel panel, int x, int y, int width, int visibleLines, List<String> entries, boolean inset,
                  boolean barOnlyWhenNeeded, int textSize, int lineHeight) {
        super(panel, x, y, width, heightFor(visibleLines, lineHeight));
        loadPieces();
        visible = visibleLines;
        this.inset = inset;
        this.textSize = textSize;
        this.lineHeight = lineHeight;
        for (String entry : entries) {
            List<String> wrapped = UiText.wrap(entry, textWidth(), textSize);
            if (wrapped.isEmpty()) {
                lines.add("");
            } else {
                lines.addAll(wrapped);
            }
        }
        barShown = !barOnlyWhenNeeded || lines.size() > visible;
        frame = drawFrame();
        thumb = drawThumb();
    }

    // Line (0 = the first) drawn in that colour, with a suffix after it in another (or null).
    public void setLineLook(int line, Color colour, String suffix, Color suffixColour) {
        lineColours.put(line, colour);
        if (suffix != null) {
            suffixes.put(line, suffix);
            suffixColours.put(line, suffixColour);
        }
    }

    // A selectable list that also marks the line under the mouse with a faint band (the title
    // screen's character list; the game's other lists don't).
    public void showHover() {
        hoverShown = true;
    }

    // A text drawn right-aligned at the end of a line, in its own colour.
    public void setRightText(int line, String text, Color colour) {
        rightTexts.put(line, text);
        rightColours.put(line, colour);
    }

    // The right-aligned text of a line (0 = the first), or null.
    public String getRightText(int line) {
        return rightTexts.get(line);
    }

    // The box of a shown line on the screen (0 = the first line of the list), or null if hidden.
    public Rectangle lineBounds(int line) {
        if (line < first || line >= first + visible) {
            return null;
        }
        return new Rectangle(screenX() + TEXT_LEFT / 2, screenY() + PAD + (line - first) * lineHeight,
                textWidth() + TEXT_LEFT, lineHeight);
    }

    // Makes the lines selectable: a click on one selects it and calls back with its index.
    public void onSelect(IntConsumer callback) {
        onSelect = callback;
    }

    // The selected line (0 = the first), or -1.
    public int getSelected() {
        return selected;
    }

    public void select(int line) {
        selected = line >= 0 && line < lines.size() ? line : -1;
    }

    // The line under a screen point (0 = the first), or -1.
    public int lineAt(int pointX, int pointY) {
        if (partAt(pointX, pointY) != Part.TEXT) {
            return -1;
        }
        int offset = pointY - screenY() - PAD;
        if (offset < 0) {
            return -1;
        }
        int line = first + offset / lineHeight;
        return offset / lineHeight < visible && line < lines.size() ? line : -1;
    }

    // False when the list has no scrollbar (see barOnlyWhenNeeded).
    public boolean isBarShown() {
        return barShown;
    }

    // The list's height for that many lines shown (its padding included).
    public static int heightFor(int visibleLines) {
        return heightFor(visibleLines, UiText.LINE_HEIGHT);
    }

    // The same with lines that far apart.
    public static int heightFor(int visibleLines, int lineHeight) {
        return visibleLines * lineHeight + 2 * PAD;
    }

    // Room above the first line (and under the last).
    public static int padding() {
        return PAD;
    }

    @Override
    public String describe() {
        return "list";
    }

    // What a point of the list is, for the logs: "list" or "list scrollbar ...".
    public String describe(int pointX, int pointY) {
        return switch (partAt(pointX, pointY)) {
            case TEXT -> "list";
            case UP -> "list scrollbar up arrow";
            case DOWN -> "list scrollbar down arrow";
            case THUMB -> "list scrollbar thumb";
            default -> "list scrollbar track";
        };
    }

    // 1 for the first line.
    public int getFirstVisible() {
        return first + 1;
    }

    public int getLastVisible() {
        return Math.min(lines.size(), first + visible);
    }

    public int getVisibleLines() {
        return visible;
    }

    public int getLineCount() {
        return lines.size();
    }

    public String getLine(int number) {
        return lines.get(number - 1);
    }

    // The lines after wrapping, blank ones included.
    public List<String> getLines() {
        return lines;
    }

    public void scrollBy(int lines) {
        scrollTo(first + lines);
    }

    public void scrollTo(int firstIndex) {
        first = Math.max(0, Math.min(maxFirst(), firstIndex));
    }

    public boolean isDraggingThumb() {
        return draggingThumb;
    }

    // The thumb and the track on the screen (for scripted clicks and the notes).
    public Rectangle thumbBounds() {
        return new Rectangle(barX(), thumbY(), barWidth(), thumbHeight());
    }

    public Rectangle trackBounds() {
        return new Rectangle(barX(), trackTop(), barWidth(), trackHeight());
    }

    public Rectangle upArrowBounds() {
        return new Rectangle(barX(), screenY(), barWidth(), up.getHeight());
    }

    public Rectangle downArrowBounds() {
        return new Rectangle(barX(), screenY() + height - down.getHeight(), barWidth(), down.getHeight());
    }

    // A point on the text of a line shown (1 = the top line shown).
    public Point textPoint(int row) {
        return new Point(screenX() + TEXT_LEFT + 40, screenY() + PAD + (row - 1) * lineHeight + lineHeight / 2);
    }

    @Override
    protected void press(int pointX, int pointY) {
        switch (partAt(pointX, pointY)) {
            case UP -> scrollBy(-1);
            case DOWN -> scrollBy(1);
            case ABOVE_THUMB -> scrollBy(-visible);
            case BELOW_THUMB -> scrollBy(visible);
            case THUMB -> {
                draggingThumb = true;
                grabY = pointY - thumbY();
            }
            default -> {
                int line = onSelect == null ? -1 : lineAt(pointX, pointY);
                if (line >= 0) {
                    selected = line;
                    onSelect.accept(line);
                }
            }
        }
    }

    @Override
    protected void update(int mouseX, int mouseY, boolean held) {
        if (!draggingThumb) {
            return;
        }
        if (!held) {
            draggingThumb = false;
            return;
        }
        // The thumb's top follows the mouse; the line shown is the nearest to its place.
        int room = trackHeight() - thumbHeight();
        if (room <= 0) {
            return;
        }
        int top = Math.max(0, Math.min(room, mouseY - grabY - trackTop()));
        scrollTo((int) Math.round((double) top / room * maxFirst()));
    }

    @Override
    protected void wheel(int notches) {
        scrollBy(notches * LINES_PER_NOTCH);
    }

    @Override
    protected void reset() {
        draggingThumb = false;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY) {
        int left = screenX();
        int top = screenY();
        canvas.drawImage(frame, left, top);
        if (barShown) {
            canvas.drawImage(thumb, barX(), thumbY());
        }
        canvas.setFontSize(textSize);
        int bandWidth = textWidth() + TEXT_LEFT;
        // The line under the mouse of a selectable list: a fainter band than the selected one's.
        int hovered = onSelect == null || !hoverShown ? -1 : lineAt(mouseX, mouseY);
        if (hovered >= 0 && hovered != selected) {
            int bandY = top + PAD + (hovered - first) * lineHeight;
            canvas.drawRectangle(left + TEXT_LEFT / 2, bandY, bandWidth, lineHeight, HOVER_BAND);
        }
        if (selected >= first && selected < first + visible) {
            int bandY = top + PAD + (selected - first) * lineHeight;
            canvas.drawRectangle(left + TEXT_LEFT / 2, bandY, bandWidth, lineHeight, SELECTED_BAND);
            canvas.drawRectangleOutline(left + TEXT_LEFT / 2, bandY, bandWidth, lineHeight, 1, SELECTED_RIM);
        }
        for (int row = 0; row < visible && first + row < lines.size(); row++) {
            int line = first + row;
            int baseline = top + PAD + UiText.baseline(row, textSize, lineHeight);
            String text = lines.get(line);
            UiText.drawShadowed(canvas, text, left + TEXT_LEFT, baseline, lineColours.getOrDefault(line, UiText.TEXT));
            String suffix = suffixes.get(line);
            if (suffix != null) {
                UiText.drawShadowed(canvas, suffix, left + TEXT_LEFT + UiText.width(text + SUFFIX_GAP, textSize),
                        baseline, suffixColours.get(line));
            }
            String right = rightTexts.get(line);
            if (right != null) {
                UiText.drawShadowed(canvas, right, left + TEXT_LEFT + textWidth() - UiText.width(right, textSize),
                        baseline, rightColours.get(line));
            }
        }
    }

    public int thumbHeight() {
        int smallest = thumbTop.getHeight() + thumbBottom.getHeight();
        if (lines.size() <= visible) {
            return trackHeight();
        }
        return Math.max(smallest, (int) Math.round((double) trackHeight() * visible / lines.size()));
    }

    public int trackHeight() {
        return height - up.getHeight() - down.getHeight();
    }

    private int thumbY() {
        int room = trackHeight() - thumbHeight();
        return trackTop() + (maxFirst() == 0 ? 0 : (int) Math.round((double) room * first / maxFirst()));
    }

    private int trackTop() {
        return screenY() + up.getHeight();
    }

    private int maxFirst() {
        return Math.max(0, lines.size() - visible);
    }

    private int barWidth() {
        return track.getWidth();
    }

    private int barX() {
        return screenX() + width - barWidth();
    }

    // Room for the text of a line, in pixels.
    public int textWidth() {
        return textWidthFor(width);
    }

    // Room for the text of a line in a list that wide (a panel sizes itself with it).
    public static int textWidthFor(int width) {
        loadPieces();
        return width - track.getWidth() - 2 * TEXT_LEFT;
    }

    private Part partAt(int pointX, int pointY) {
        if (!barShown || pointX < barX()) {
            return Part.TEXT;
        }
        if (upArrowBounds().contains(pointX, pointY)) {
            return Part.UP;
        }
        if (downArrowBounds().contains(pointX, pointY)) {
            return Part.DOWN;
        }
        if (pointY < thumbY()) {
            return Part.ABOVE_THUMB;
        }
        return pointY < thumbY() + thumbHeight() ? Part.THUMB : Part.BELOW_THUMB;
    }

    private BufferedImage drawFrame() {
        BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        int bar = barWidth();
        if (inset) {
            UiPanel.drawInset(canvas, 0, 0, width - bar, height);
        }
        if (!barShown) {
            graphics.dispose();
            UiPanel.countPicture();
            return picture;
        }
        canvas.drawImage(up, width - bar, 0);
        int trackEnd = height - down.getHeight();
        for (int at = up.getHeight(); at < trackEnd; at += track.getHeight()) {
            int piece = Math.min(track.getHeight(), trackEnd - at);
            canvas.drawImage(track, new Rectangle(0, 0, bar, piece), width - bar, at);
        }
        canvas.drawImage(down, width - bar, trackEnd);
        graphics.dispose();
        UiPanel.countPicture();
        return picture;
    }

    private BufferedImage drawThumb() {
        int length = thumbHeight();
        BufferedImage picture = ImageLoader.createCompatibleImage(barWidth(), length, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        int middleEnd = length - thumbBottom.getHeight();
        for (int at = thumbTop.getHeight(); at < middleEnd; at += thumbMiddle.getHeight()) {
            int piece = Math.min(thumbMiddle.getHeight(), middleEnd - at);
            canvas.drawImage(thumbMiddle, new Rectangle(0, 0, thumbMiddle.getWidth(), piece), 0, at);
        }
        canvas.drawImage(thumbTop, 0, 0);
        canvas.drawImage(thumbBottom, 0, middleEnd);
        graphics.dispose();
        UiPanel.countPicture();
        return picture;
    }

    // A copy of a piece with every pixel on the bronze ramp by its brightness (transparency
    // kept). With spread, the piece's own darkest and brightest pixels go to the ends of the
    // ramp (the arrow pieces are dim, so their glyph would hardly stand out of the plate).
    // lift < 1 brightens: the brightness is raised to that power before the ramp.
    private static BufferedImage bronze(BufferedImage piece, double lift, boolean spread) {
        BufferedImage coloured = ImageLoader.toCompatibleImage(piece);
        double darkest = spread ? 1 : 0;
        double brightest = spread ? 0 : 1;
        for (int y = 0; spread && y < coloured.getHeight(); y++) {
            for (int x = 0; x < coloured.getWidth(); x++) {
                int argb = coloured.getRGB(x, y);
                if ((argb >>> 24) > 0) {
                    double value = brightness(argb);
                    darkest = Math.min(darkest, value);
                    brightest = Math.max(brightest, value);
                }
            }
        }
        double range = Math.max(0.01, brightest - darkest);
        for (int y = 0; y < coloured.getHeight(); y++) {
            for (int x = 0; x < coloured.getWidth(); x++) {
                int argb = coloured.getRGB(x, y);
                double value = Math.max(0, Math.min(1, (brightness(argb) - darkest) / range));
                double t = Math.pow(value, lift);
                int nr = (int) Math.round(BRONZE_DARK[0] + (BRONZE_LIGHT[0] - BRONZE_DARK[0]) * t);
                int ng = (int) Math.round(BRONZE_DARK[1] + (BRONZE_LIGHT[1] - BRONZE_DARK[1]) * t);
                int nb = (int) Math.round(BRONZE_DARK[2] + (BRONZE_LIGHT[2] - BRONZE_DARK[2]) * t);
                coloured.setRGB(x, y, (argb & 0xFF000000) | (nr << 16) | (ng << 8) | nb);
            }
        }
        return coloured;
    }

    // A pixel's brightness, 0 to 1.
    private static double brightness(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return (0.3 * r + 0.59 * g + 0.11 * b) / 255.0;
    }

    private static synchronized void loadPieces() {
        if (up == null) {
            up = bronze(UiPanel.piece(ART + "Up"), ARROW_LIFT, true);
            down = bronze(UiPanel.piece(ART + "Down"), ARROW_LIFT, true);
            track = UiPanel.piece(ART + "Track");
            thumbTop = bronze(UiPanel.piece(ART + "ThumbTop"), THUMB_LIFT, false);
            thumbMiddle = bronze(UiPanel.piece(ART + "ThumbMiddle"), THUMB_LIFT, false);
            thumbBottom = bronze(UiPanel.piece(ART + "ThumbBottom"), THUMB_LIFT, false);
        }
    }
}
