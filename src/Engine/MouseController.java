package Engine;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;

// Mouse position and buttons. Register it with Game.addMouseController().
// The position is given in game pixels (0..GAME_WIDTH, 0..GAME_HEIGHT), whatever the
// window size, so it matches what is drawn. Use a Camera to turn it into a world position.
public class MouseController implements MouseListener, MouseMotionListener {
    private RenderingEngine engine;
    private volatile int panelX;
    private volatile int panelY;
    private volatile boolean leftPressed;
    private volatile boolean rightPressed;
    private volatile boolean middlePressed;
    private volatile boolean insideWindow;

    void attachTo(RenderingEngine engine) {
        this.engine = engine;
    }

    public int getX() {
        return toGamePoint().x;
    }

    public int getY() {
        return toGamePoint().y;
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
