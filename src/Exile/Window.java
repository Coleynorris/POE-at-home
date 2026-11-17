package Exile;

import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.image.BufferedImage;

// A panel on the screen (inventory, character...) that opens and closes, has the game's
// golden close button at the top left of its title bar, and can be dragged by its title
// bar. Positions are in game pixels; the panel stays on the screen.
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
    protected int left;
    protected int top;
    private boolean open;
    private boolean dragging;
    private int grabX;
    private int grabY;

    protected Window(int width, int height, int titleHeight, int left, int top) {
        this.width = width;
        this.height = height;
        this.titleHeight = titleHeight;
        this.left = left;
        this.top = top;
        if (closeNormal == null) {
            closeNormal = scaled(ImageLoader.load(CLOSE + "Normal.png"));
            closeHover = scaled(ImageLoader.load(CLOSE + "Hover.png"));
        }
    }

    public void toggle() {
        open = !open;
        dragging = false;
    }

    public void close() {
        open = false;
        dragging = false;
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
        if (contains(x, y) && y < top + titleHeight) {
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
                left + (int) Math.round(CLOSE_X * SCALE), top + (int) Math.round(CLOSE_Y * SCALE));
    }

    private boolean isOverClose(int x, int y) {
        int bx = left + (int) Math.round(CLOSE_X * SCALE);
        int by = top + (int) Math.round(CLOSE_Y * SCALE);
        return x >= bx && x < bx + closeNormal.getWidth() && y >= by && y < by + closeNormal.getHeight();
    }

    // Picture pixels to screen pixels.
    protected int x(double pictureX) {
        return left + (int) Math.round(pictureX * SCALE);
    }

    protected int y(double pictureY) {
        return top + (int) Math.round(pictureY * SCALE);
    }

    protected static BufferedImage scaled(BufferedImage image) {
        return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * SCALE),
                (int) Math.round(image.getHeight() * SCALE));
    }
}
