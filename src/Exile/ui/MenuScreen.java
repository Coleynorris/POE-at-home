package Exile.ui;

import Exile.ExileGamePad;
import Engine.Canvas;
import Engine.Config;
import Engine.MouseController;
import Engine.Scene;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// A screen of the game outside the world (the title screen, the creation screen): panels of the
// UI kit on a dark background, driven by the mouse. A new left press goes to the topmost open
// panel under it; every panel gets the mouse each update for its buttons' looks and releases.
// A question box (Delete?) shows over a darkened screen and alone takes the mouse. What a button
// does runs after the panels' update, so it may rebuild a panel safely.
public abstract class MenuScreen extends Scene {
    // The flat dark background the project uses instead of the game's 3D scene.
    private static final Color BACKGROUND_TOP = new Color(16, 13, 12);
    private static final Color BACKGROUND_BOTTOM = new Color(4, 4, 6);
    private static final Color HEADING_GLOW = new Color(120, 70, 20, 90);
    private static final Color MODAL_SHADE = new Color(0, 0, 0, 140);
    // The background, drawn once: a gradient filled over the whole screen every frame costs
    // several milliseconds.
    private static java.awt.image.BufferedImage background;

    protected final MouseController mouse;
    protected final ExileGamePad gamePad;
    // Bottom first: the last one is drawn on top and takes a press first.
    private final List<UiPanel> panels = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private UiPanel modal;
    // The press that clicked a button of the last screen is not a new one here.
    private boolean leftWasPressed = true;
    private int updates;

    protected MenuScreen(MouseController mouse, ExileGamePad gamePad) {
        this.mouse = mouse;
        this.gamePad = gamePad;
    }

    protected <T extends UiPanel> T addPanel(T panel) {
        panels.add(panel);
        if (!panel.isOpen()) {
            panel.toggle();
        }
        return panel;
    }

    // Shows a question box over the screen (null: none).
    protected void setModal(UiPanel panel) {
        modal = panel;
        if (panel != null && !panel.isOpen()) {
            panel.toggle();
        }
    }

    // What a button does, run once the panels are updated.
    protected Runnable later(Runnable action) {
        return () -> actions.add(action);
    }

    // A frameless, fixed panel holding controls only (a row of buttons).
    protected static UiPanel bare(int left, int top, int width, int height) {
        return new UiPanel(width, height, left, top) {
        };
    }

    // A framed stone panel with the game's title bar, fixed in place, without a close button.
    protected static UiPanel framed(String title, int left, int top, int width, int height) {
        return new UiPanel(title, width, height, left, top, true, false) {
            @Override
            protected boolean isOverClose(int x, int y) {
                return false;
            }

            @Override
            protected void drawCloseButton(Canvas canvas, int mouseX, int mouseY) {
            }
        };
    }

    // Updates since the screen was shown.
    public int getUpdates() {
        return updates;
    }

    @Override
    public void update() {
        updates++;
        int x = mouse.getX();
        int y = mouse.getY();
        boolean left = mouse.isLeftPressed();
        int wheel = mouse.takeWheelRotation();
        UiPanel question = modal;
        if (left && !leftWasPressed) {
            long now = System.currentTimeMillis();
            if (question != null) {
                question.press(x, y, now);
            } else {
                for (int i = panels.size() - 1; i >= 0; i--) {
                    if (panels.get(i).press(x, y, now)) {
                        break;
                    }
                }
            }
        }
        leftWasPressed = left;
        for (UiPanel panel : panels) {
            if (question == null) {
                panel.update(x, y, left, panel.contains(x, y) ? wheel : 0);
            } else {
                panel.update(-1, -1, false, 0);
            }
        }
        if (question != null) {
            question.update(x, y, left, 0);
        }
        typed(gamePad.takeTyped());
        updateScreen();
        if (!actions.isEmpty()) {
            List<Runnable> run = List.copyOf(actions);
            actions.clear();
            for (Runnable action : run) {
                action.run();
            }
        }
    }

    // The characters typed since the last update (Enter as '\n', BackSpace as '\b').
    protected void typed(String text) {
    }

    protected void updateScreen() {
    }

    // Escape: what it does on this screen.
    public abstract void takeEscape();

    @Override
    public void draw(Canvas canvas) {
        canvas.drawImage(background(), 0, 0);
        drawUnderPanels(canvas);
        int x = modal == null ? mouse.getX() : -1;
        int y = modal == null ? mouse.getY() : -1;
        for (UiPanel panel : panels) {
            panel.draw(canvas, x, y);
        }
        drawOverPanels(canvas, x, y);
        if (modal != null) {
            canvas.drawRectangle(0, 0, Config.GAME_WIDTH, Config.GAME_HEIGHT, MODAL_SHADE);
            modal.draw(canvas, mouse.getX(), mouse.getY());
        }
    }

    protected void drawUnderPanels(Canvas canvas) {
    }

    private static synchronized java.awt.image.BufferedImage background() {
        if (background == null) {
            background = Engine.ImageLoader.createCompatibleImage(Config.GAME_WIDTH, Config.GAME_HEIGHT, Transparency.OPAQUE);
            Graphics2D graphics = background.createGraphics();
            graphics.setPaint(new GradientPaint(0, 0, BACKGROUND_TOP, 0, Config.GAME_HEIGHT, BACKGROUND_BOTTOM));
            graphics.fillRect(0, 0, Config.GAME_WIDTH, Config.GAME_HEIGHT);
            graphics.dispose();
        }
        return background;
    }

    // mouseX, mouseY: -1 while a question box shows.
    protected void drawOverPanels(Canvas canvas, int mouseX, int mouseY) {
    }

    // A large gold heading centred on x.
    protected static void drawHeading(Canvas canvas, String text, int centreX, int baseline, int size) {
        canvas.setFontSize(size);
        int x = centreX - canvas.getTextWidth(text) / 2;
        canvas.drawString(x - 1, baseline + 3, text, HEADING_GLOW);
        canvas.drawString(x + 3, baseline + 3, text, UiText.SHADOW);
        canvas.drawString(x, baseline, text, UiText.GOLD);
        canvas.setFontSize(UiText.TEXT_SIZE);
    }

    @Override
    public void load() {
    }
}
