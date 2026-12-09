package Exile.ui;

import Engine.Canvas;

import java.awt.*;

// A part of a UI kit panel (button, list, text block). Its place is kept from the panel's
// top-left corner, so it follows the panel when the panel is dragged. Sizes are in game
// pixels (1920x1080 screen).
public abstract class UiControl implements UiElement {
    private final UiPanel panel;
    protected final int x;
    protected final int y;
    protected final int width;
    protected final int height;

    protected UiControl(UiPanel panel, int x, int y, int width, int height) {
        this.panel = panel;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    // Where the control is on the screen now.
    public Rectangle bounds() {
        return new Rectangle(screenX(), screenY(), width, height);
    }

    public boolean contains(int pointX, int pointY) {
        return pointX >= screenX() && pointX < screenX() + width && pointY >= screenY() && pointY < screenY() + height;
    }

    protected int screenX() {
        return panel.getLeft() + x;
    }

    protected int screenY() {
        return panel.getTop() + y;
    }

    // A new left click on the control (the panel found it with hit).
    protected void press(int pointX, int pointY) {
    }

    // Every update while the panel is open: the mouse and whether the left button is held.
    protected void update(int mouseX, int mouseY, boolean held) {
    }

    // Wheel notches turned over the control (positive: toward the user).
    protected void wheel(int notches) {
    }

    // The panel closed: forget a press or a drag in progress.
    protected void reset() {
    }

    protected abstract void draw(Canvas canvas, int mouseX, int mouseY);
}
