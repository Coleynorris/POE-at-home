package Exile.ui;

import Exile.audio.SoundEffects;
import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.image.BufferedImage;

// A panel on the screen (inventory, character...) that opens and closes and has the game's
// golden close button in its title bar. A movable one can be dragged by its title bar
// (it stays on the screen); a fixed one stays where it is, like the game's inventory.
// Positions are in game pixels.
public abstract class Window {
    // The game's pictures are drawn at this size at 1080p.
    protected static final double SCALE = 0.625;
    private static final String CLOSE = "poe/ui/common/ButtonClose";
    // Close button position in title bar picture pixels (top-left corner).
    private static final int CLOSE_X = 34;
    private static final int CLOSE_Y = 66;

    private static BufferedImage closeNormal;
    private static BufferedImage closeHover;

    private final int width;
    private final int height;
    private final int titleHeight;
    // Size of the game's pictures in this window (game pixels per picture pixel).
    private final double scale;
    private final boolean movable;
    private final boolean closeOnRight;
    protected int left;
    protected int top;
    private boolean open;
    private boolean dragging;
    private int grabX;
    private int grabY;

    protected Window(int width, int height, int titleHeight, int left, int top) {
        this(width, height, titleHeight, left, top, SCALE, true, false);
    }

    protected Window(int width, int height, int titleHeight, int left, int top, double scale,
                     boolean movable, boolean closeOnRight) {
        this.scale = scale;
        this.movable = movable;
        this.closeOnRight = closeOnRight;
        this.width = width;
        this.height = height;
        this.titleHeight = titleHeight;
        this.left = left;
        this.top = top;
        if (closeNormal == null) {
            closeNormal = ImageLoader.load(CLOSE + "Normal.png");
            closeHover = ImageLoader.load(CLOSE + "Hover.png");
        }
    }

    // Opening or closing a panel clicks (its close button, its key, or another panel taking its place).
    public void toggle() {
        open = !open;
        dragging = false;
        SoundEffects.fire("ui_click");
    }

    public void close() {
        if (open) {
            SoundEffects.fire("ui_click");
        }
        open = false;
        dragging = false;
    }

    // Left edge of the window on the screen.
    public int getLeft() {
        return left;
    }

    public int getTop() {
        return top;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    protected int getTitleHeight() {
        return titleHeight;
    }

    public boolean isOpen() {
        return open;
    }

    public boolean contains(int x, int y) {
        return open && x >= left && x < left + width && y >= top && y < top + height;
    }

    // A left button press at (x, y). Returns true if this window used it: the close
    // button, a drag of the title bar, or a click inside (see clickInside).
    public boolean press(int x, int y, long time) {
        if (!open) {
            return false;
        }
        if (isOverClose(x, y)) {
            close();
            return true;
        }
        if (movable && contains(x, y) && y < top + titleHeight) {
            dragging = true;
            grabX = x - left;
            grabY = y - top;
            return true;
        }
        return clickInside(x, y, time);
    }

    // Called every update with the mouse: moves the window while its title bar is held.
    public void drag(int x, int y, boolean buttonHeld) {
        if (!dragging) {
            return;
        }
        if (!buttonHeld) {
            dragging = false;
            return;
        }
        left = Math.max(0, Math.min(Config.GAME_WIDTH - width, x - grabX));
        top = Math.max(0, Math.min(Config.GAME_HEIGHT - titleHeight, y - grabY));
    }

    public boolean isDragging() {
        return dragging;
    }

    // A click inside the window, not on the title bar. Returns true if it was used.
    protected abstract boolean clickInside(int x, int y, long time);

    protected void drawCloseButton(Canvas canvas, int mouseX, int mouseY) {
        canvas.drawImage(isOverClose(mouseX, mouseY) ? closeHover : closeNormal,
                closeX(), closeY(), closeSize(), closeSize());
    }

    // The middle of the close button on the screen (for scripted clicks).
    public java.awt.Point closeButtonCentre() {
        return new java.awt.Point(closeX() + closeSize() / 2, closeY() + closeSize() / 2);
    }

    // The close button's box on the screen (the capture scenarios measure it).
    public java.awt.Rectangle closeButtonBox() {
        return new java.awt.Rectangle(closeX(), closeY(), closeSize(), closeSize());
    }

    protected boolean isOverClose(int x, int y) {
        return x >= closeX() && x < closeX() + closeSize() && y >= closeY() && y < closeY() + closeSize();
    }

    // Where the close button sits from the window's corner (picture pixels): made for the
    // inventory's title bar picture; a window with another title bar gives its own.
    protected int closeOffsetX() {
        return CLOSE_X;
    }

    protected int closeOffsetY() {
        return CLOSE_Y;
    }

    private int closeX() {
        int offset = (int) Math.round(closeOffsetX() * scale);
        return closeOnRight ? left + width - offset - closeSize() : left + offset;
    }

    private int closeY() {
        return top + (int) Math.round(closeOffsetY() * scale);
    }

    private int closeSize() {
        return (int) Math.round(closeNormal.getWidth() * closeScale());
    }

    // The close button's size against its picture: the window's scale, unless the window's own
    // picture says otherwise (the inventory's real button is a little larger).
    protected double closeScale() {
        return scale;
    }

    // Picture pixels to screen pixels.
    protected int x(double pictureX) {
        return left + (int) Math.round(pictureX * scale);
    }

    protected int y(double pictureY) {
        return top + (int) Math.round(pictureY * scale);
    }

    protected static BufferedImage scaled(BufferedImage image) {
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * SCALE),
                (int) Math.round(image.getHeight() * SCALE));
    }
}
