package Engine;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;

// Mouse position and buttons. Register it with Game.addMouseController().
// The position is given in game pixels (0..GAME_WIDTH, 0..GAME_HEIGHT), whatever the
// window size, so it matches what is drawn. Use a Camera to turn it into a world position.
public class MouseController implements MouseListener, MouseMotionListener, MouseWheelListener {
    private RenderingEngine engine;
    private volatile int panelX;
    private volatile int panelY;
    private volatile boolean leftPressed;
    private volatile boolean rightPressed;
    private volatile boolean middlePressed;
    private volatile boolean insideWindow;
    private volatile Point placed;
    // Wheel notches turned since the last takeWheelRotation (negative: away from the user).
    private int wheelRotation;

    void attachTo(RenderingEngine engine) {
        this.engine = engine;
    }

    public int getX() {
        return placed != null ? placed.x : toGamePoint().x;
    }

    public int getY() {
        return placed != null ? placed.y : toGamePoint().y;
    }

    // Scripted runs (screenshots): puts the pointer at a game pixel and keeps it there,
    // whatever the real mouse does, until release() is called.
    public void placeAt(int gameX, int gameY) {
        placed = new Point(gameX, gameY);
    }

    public void release() {
        placed = null;
    }

    // Scripted runs: holds the left button down (true) or lets it go (false).
    public void setLeftPressed(boolean pressed) {
        leftPressed = pressed;
    }

    // Scripted runs: holds the right button down (true) or lets it go (false).
    public void setRightPressed(boolean pressed) {
        rightPressed = pressed;
    }

    public boolean isLeftPressed() {
        return leftPressed;
    }

    public boolean isRightPressed() {
        return rightPressed;
    }

    public boolean isMiddlePressed() {
        return middlePressed;
    }

    // The wheel notches turned since the last call (negative: turned away from the user,
    // usually "zoom in"), then starts counting again from 0.
    public synchronized int takeWheelRotation() {
        int rotation = wheelRotation;
        wheelRotation = 0;
        return rotation;
    }

    // Scripted runs: turns the wheel by some notches (positive: toward the user), as the
    // real wheel does.
    public synchronized void turnWheel(int notches) {
        wheelRotation += notches;
    }

    @Override
    public synchronized void mouseWheelMoved(MouseWheelEvent e) {
        remember(e);
        wheelRotation += e.getWheelRotation();
    }

    public boolean isInsideWindow() {
        return insideWindow;
    }

    private Point toGamePoint() {
        if (engine == null) {
            return new Point(panelX, panelY);
        }
        return engine.toGamePoint(panelX, panelY);
    }

    private void remember(MouseEvent e) {
        panelX = e.getX();
        panelY = e.getY();
    }

    private void setButton(MouseEvent e, boolean pressed) {
        switch (e.getButton()) {
            case MouseEvent.BUTTON1 -> leftPressed = pressed;
            case MouseEvent.BUTTON2 -> middlePressed = pressed;
            case MouseEvent.BUTTON3 -> rightPressed = pressed;
            default -> { }
        }
    }

    @Override
    public void mousePressed(MouseEvent e) {
        remember(e);
        setButton(e, true);
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        remember(e);
        setButton(e, false);
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        remember(e);
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        remember(e);
    }

    @Override
    public void mouseEntered(MouseEvent e) {
        insideWindow = true;
    }

    @Override
    public void mouseExited(MouseEvent e) {
        insideWindow = false;
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        // Presses and releases are enough.
    }
}
