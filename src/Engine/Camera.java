package Engine;

// The part of the world shown on screen. (x, y) is the world position of the screen's
// top-left corner. Draw the world between apply() and reset(); draw the HUD after reset().
public class Camera {
    private int x;
    private int y;
    private int worldWidth;
    private int worldHeight;
    private boolean bounded;

    // Centres the view on a world position (usually the player).
    public void centerOn(double worldX, double worldY) {
        x = (int) Math.round(worldX) - Config.GAME_WIDTH / 2;
        y = (int) Math.round(worldY) - Config.GAME_HEIGHT / 2;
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
        canvas.translate(-x, -y);
    }

    public void reset(Canvas canvas) {
        canvas.translate(x, y);
    }

    public double toWorldX(int screenX) {
        return screenX + x;
    }

    public double toWorldY(int screenY) {
        return screenY + y;
    }

    public int toScreenX(double worldX) {
        return (int) Math.round(worldX) - x;
    }

    public int toScreenY(double worldY) {
        return (int) Math.round(worldY) - y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    private void clamp() {
        if (!bounded) {
            return;
        }
        x = Math.max(0, Math.min(x, Math.max(0, worldWidth - Config.GAME_WIDTH)));
        y = Math.max(0, Math.min(y, Math.max(0, worldHeight - Config.GAME_HEIGHT)));
    }
}
