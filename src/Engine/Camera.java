package Engine;

import java.awt.geom.AffineTransform;

// The part of the world shown on screen. (x, y) is the world position of the screen's
// top-left corner. Draw the world between apply() and reset(); draw the HUD after reset().
//
// The world is drawn ZOOM times larger than its pixels: the screen shows a view of
// GAME_WIDTH / ZOOM by GAME_HEIGHT / ZOOM world pixels. Every conversion between screen and
// world (mouse clicks, labels, culling) goes through this class.
public class Camera {
    // Measured on real PoE 1 frames of The Twilight Strand at 1920x1080 (spec 077): the
    // character stands about 150 px from feet to top of head (video 7sCFij0umto at 150 s);
    // our Marauder's idle picture is 125 world px tall, so the world is drawn 1.2 times larger.
    public static final double ZOOM = 1.2;

    private int x;
    private int y;
    private int worldWidth;
    private int worldHeight;
    private boolean bounded;
    private final double zoom;
    // The canvas's transform before apply(), put back by reset().
    private AffineTransform beforeApply;
    // The zoomed world's transform, put back by unpin().
    private AffineTransform pinned;

    public Camera() {
        this(ZOOM);
    }

    // A camera with its own zoom (1 = one world pixel per screen pixel).
    public Camera(double zoom) {
        this.zoom = zoom;
    }

    // Centres the view on a world position (usually the player).
    public void centerOn(double worldX, double worldY) {
        x = (int) Math.round(worldX - getViewWidth() / 2.0);
        y = (int) Math.round(worldY - getViewHeight() / 2.0);
        clamp();
    }

    // Stops the view at the edges of a world of this size.
    public void setWorldSize(int worldWidth, int worldHeight) {
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
        bounded = true;
        clamp();
    }

    public void apply(Canvas canvas) {
        beforeApply = canvas.getTransform();
        canvas.scale(zoom);
        canvas.translate(-x, -y);
    }

    public void reset(Canvas canvas) {
        if (beforeApply != null) {
            canvas.setTransform(beforeApply);
            beforeApply = null;
        } else {
            canvas.translate(x, y);
        }
    }

    // Between apply() and reset(): draws what follows at its own size (not zoomed), placed
    // so that the world point (worldX, worldY) still lands where the zoomed world shows it.
    // For labels, life bars and numbers, which are read like the HUD: give the point they hang
    // from (a label's bottom middle, the top of a head), then call unpin().
    public void pinAt(Canvas canvas, double worldX, double worldY) {
        pinned = canvas.getTransform();
        AffineTransform flat = new AffineTransform(beforeApply);
        flat.translate(toScreenX(worldX) - worldX, toScreenY(worldY) - worldY);
        canvas.setTransform(flat);
    }

    // Back to the zoomed world after pinAt().
    public void unpin(Canvas canvas) {
        canvas.setTransform(pinned);
    }

    public double toWorldX(int screenX) {
        return screenX / zoom + x;
    }

    public double toWorldY(int screenY) {
        return screenY / zoom + y;
    }

    public int toScreenX(double worldX) {
        return (int) Math.round((worldX - x) * zoom);
    }

    public int toScreenY(double worldY) {
        return (int) Math.round((worldY - y) * zoom);
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public double getZoom() {
        return zoom;
    }

    // World pixels the screen shows across and down.
    public int getViewWidth() {
        return (int) Math.ceil(Config.GAME_WIDTH / zoom);
    }

    public int getViewHeight() {
        return (int) Math.ceil(Config.GAME_HEIGHT / zoom);
    }

    private void clamp() {
        if (!bounded) {
            return;
        }
        x = Math.max(0, Math.min(x, Math.max(0, worldWidth - getViewWidth())));
        y = Math.max(0, Math.min(y, Math.max(0, worldHeight - getViewHeight())));
    }
}
