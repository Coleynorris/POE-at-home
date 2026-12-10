package Exile.ui;

import Exile.actors.PassiveTree;
import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

// The popup of the hovered node on the passive tree, laid out as the real game's (1080p frames of
// YouTube idWoxpHbJ6g at 2:18, 2:42 and 3:42, spec 123): the kind's title bar
// (<Kind>PassiveHeaderLeft / Middle / Right) with the name centred on it, the stat lines under it
// on a dark see-through body, left aligned, and a blank line before the footer.
public class PassiveTooltip {
    private static final String ART = "poe/ui/tree/";
    // The header pieces are 88 px high; the frames' title bars 57-58 px.
    public static final double HEADER_SCALE = 0.65;
    // The frames' narrowest popup ("Melee Damage and Life", 2:18) is 363 px wide, the width of
    // the game's PassiveSkillScreenPassivePopupSeparator piece; wider text widens it.
    public static final int MIN_WIDTH = 363;
    // The stat lines start 5 px inside the body; the longest one ends 7 px before its right edge.
    private static final int TEXT_LEFT = 5;
    private static final int TEXT_RIGHT = 7;
    // Baselines (px): the title 37 under the box's top, the first stat line 41 under the title
    // bar, then a line every 22, the footer 42 under the last line (a blank line), and the
    // body's bottom 13 under the last baseline.
    public static final int TITLE_BASELINE = 37;
    public static final int FIRST_LINE = 41;
    public static final int LINE_HEIGHT = 22;
    public static final int FOOTER_GAP = 42;
    private static final int BOTTOM = 13;
    // Where the popup sits: its top left this far from the mouse.
    private static final int FROM_MOUSE_X = 17;
    private static final int FROM_MOUSE_Y = -6;
    // Text sizes: the title's letters as wide as the frame's (same words), the footer's as high.
    public static final int TITLE_SIZE = 24;
    public static final int TEXT_SIZE = 18;
    // Colours read on the frames (brightest pixel of the letters; spec 123's notes). The stat
    // lines' blue sits between the three frames' (159,155,215), (155,148,245), (157,151,235).
    public static final Color TITLE = new Color(254, 249, 236);
    public static final Color STAT = new Color(152, 148, 240);
    public static final Color FOOTER = new Color(250, 212, 173);
    public static final Color GREY = new Color(150, 150, 150);
    private static final Color BODY = new Color(0, 0, 0, 215);
    private static final Color SHADOW = new Color(0, 0, 0, 200);

    // The header pieces of each kind: [left, middle, right], scaled once.
    private static BufferedImage[][] headers;

    // The popup as last laid out: for this node and footer, its box (the bar's top left at
    // the box's top left).
    private PassiveTree.Node node;
    private String footer;
    private final Rectangle box = new Rectangle();
    private int lastMouseX = Integer.MIN_VALUE;
    private int lastMouseY = Integer.MIN_VALUE;

    static synchronized void preload() {
        if (headers != null) {
            return;
        }
        String[] kinds = {"Normal", "Notable", "Keystone"};
        BufferedImage[][] loaded = new BufferedImage[kinds.length][];
        for (int k = 0; k < kinds.length; k++) {
            loaded[k] = new BufferedImage[3];
            String[] parts = {"Left", "Middle", "Right"};
            for (int p = 0; p < 3; p++) {
                BufferedImage source = ImageLoader.load(ART + kinds[k] + "PassiveHeader" + parts[p] + ".png");
                loaded[k][p] = ImageLoader.scaled(source, (int) Math.round(source.getWidth() * HEADER_SCALE),
                        (int) Math.round(source.getHeight() * HEADER_SCALE));
            }
        }
        headers = loaded;
    }

    // The header pieces of a node's kind (a jewel socket uses the normal one).
    private static BufferedImage[] header(PassiveTree.Node node) {
        return switch (node.getKind()) {
            case NOTABLE -> headers[1];
            case KEYSTONE -> headers[2];
            default -> headers[0];
        };
    }

    public static String title(PassiveTree.Node node) {
        return node.getKind() == PassiveTree.Kind.JEWEL ? "Jewel Socket" : node.getName();
    }

    public static List<String> lines(PassiveTree.Node node) {
        return node.getKind() == PassiveTree.Kind.JEWEL ? List.of("Jewels can't be socketed yet") : node.getLines();
    }

    public static int headerHeight() {
        return headers[0][0].getHeight();
    }

    // Lays the popup out for the node, its footer (null: none) and the mouse. The size is only
    // measured again when the node or the footer changes.
    private void layOut(Canvas canvas, PassiveTree.Node node, String footer, int mouseX, int mouseY) {
        if (node != this.node || !java.util.Objects.equals(footer, this.footer)) {
            this.node = node;
            this.footer = footer;
            BufferedImage[] pieces = header(node);
            canvas.setFontSize(TITLE_SIZE);
            int width = Math.max(MIN_WIDTH, canvas.getTextWidth(title(node)) + pieces[0].getWidth()
                    + pieces[2].getWidth());
            canvas.setFontSize(TEXT_SIZE);
            List<String> lines = lines(node);
            for (String line : lines) {
                width = Math.max(width, canvas.getTextWidth(line) + TEXT_LEFT + TEXT_RIGHT);
            }
            if (footer != null) {
                width = Math.max(width, canvas.getTextWidth(footer) + TEXT_LEFT + TEXT_RIGHT);
            }
            int last = pieces[0].getHeight() + FIRST_LINE + (lines.size() - 1) * LINE_HEIGHT
                    + (footer != null ? FOOTER_GAP : 0);
            box.setSize(width, last + BOTTOM);
            lastMouseX = Integer.MIN_VALUE;
        }
        if (mouseX != lastMouseX || mouseY != lastMouseY) {
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            box.setLocation(Math.max(0, Math.min(mouseX + FROM_MOUSE_X, Config.GAME_WIDTH - box.width)),
                    Math.max(0, Math.min(mouseY + FROM_MOUSE_Y, Config.GAME_HEIGHT - box.height)));
        }
    }

    public void draw(Canvas canvas, PassiveTree.Node node, String footer, Color footerColour, int mouseX, int mouseY) {
        layOut(canvas, node, footer, mouseX, mouseY);
        BufferedImage[] pieces = header(node);
        int barHeight = pieces[0].getHeight();
        int x = box.x;
        int y = box.y;
        canvas.drawRectangle(x, y + barHeight, box.width, box.height - barHeight, BODY);
        int middleWidth = box.width - pieces[0].getWidth() - pieces[2].getWidth();
        canvas.drawImage(pieces[1], x + pieces[0].getWidth(), y, middleWidth, barHeight);
        canvas.drawImage(pieces[0], x, y);
        canvas.drawImage(pieces[2], x + box.width - pieces[2].getWidth(), y);
        canvas.setFontSize(TITLE_SIZE);
        String title = title(node);
        shadowed(canvas, title, x + (box.width - canvas.getTextWidth(title)) / 2, y + TITLE_BASELINE, TITLE);
        canvas.setFontSize(TEXT_SIZE);
        int lineY = y + barHeight + FIRST_LINE;
        for (String line : lines(node)) {
            shadowed(canvas, line, x + TEXT_LEFT, lineY, STAT);
            lineY += LINE_HEIGHT;
        }
        if (footer != null) {
            shadowed(canvas, footer, x + TEXT_LEFT, lineY - LINE_HEIGHT + FOOTER_GAP, footerColour);
        }
    }

    // The popup's box (title bar and body) as last drawn.
    public Rectangle getBounds() {
        return new Rectangle(box);
    }

    private static void shadowed(Canvas canvas, String text, int x, int y, Color colour) {
        canvas.drawString(x + 1, y + 1, text, SHADOW);
        canvas.drawString(x, y, text, colour);
    }
}
