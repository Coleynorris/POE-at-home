package Engine;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyListener;
import java.awt.image.BufferedImage;

public class RenderingEngine {
    private JPanel mainPanel;
    private Screen screen;

    private BufferedImage bufferedImage;
    private Graphics2D bufferGraphics;
    // One for the screen picture, kept: it holds the pixel array and its worker threads.
    private ScreenDarkener darkener;

    public RenderingEngine() {
        initializeScreen();
        initializePanel();
        initializeBuffer();
    }

    private void initializePanel() {
        mainPanel = new JPanel();
        mainPanel.setBackground(Color.BLACK);
        mainPanel.setFocusable(true);
        // Tab reaches the key listeners (a game key), instead of moving the focus.
        mainPanel.setFocusTraversalKeysEnabled(false);
        mainPanel.setDoubleBuffered(true);
        screen.setPanel(mainPanel);
    }

    public void addKeyListener(KeyListener keyListener) {
        mainPanel.addKeyListener(keyListener);
    }

    public void addMouseController(MouseController mouseController) {
        mouseController.attachTo(this);
        mainPanel.addMouseListener(mouseController);
        mainPanel.addMouseMotionListener(mouseController);
        mainPanel.addMouseWheelListener(mouseController);
    }

    // Turns a position in the window into a position in the game image
    // (undoes the scaling to the window size and the black bars).
    public Point toGamePoint(int panelX, int panelY) {
        Rectangle viewport = getViewport();
        if (viewport.width <= 0 || viewport.height <= 0) {
            return new Point(panelX, panelY);
        }
        int gameX = (int) Math.floor((panelX - viewport.x) * (double) bufferedImage.getWidth() / viewport.width);
        int gameY = (int) Math.floor((panelY - viewport.y) * (double) bufferedImage.getHeight() / viewport.height);
        return new Point(gameX, gameY);
    }

    private void initializeScreen() {
        screen = new Screen();
        screen.setSize(Config.WINDOW_WIDTH, Config.WINDOW_HEIGHT);
    }

    private void initializeBuffer() {
        bufferedImage = ImageLoader.createCompatibleImage(
                Config.GAME_WIDTH, Config.GAME_HEIGHT, Transparency.OPAQUE);
        darkener = new ScreenDarkener(bufferedImage);
    }

    public void start() {
        screen.start();
    }

    public Canvas buildCanvas() {
        disposeBufferGraphics();
        bufferGraphics = bufferedImage.createGraphics();
        bufferGraphics.setRenderingHints(buildRenderingHints());
        bufferGraphics.setPaint(Color.BLACK);
        bufferGraphics.fillRect(0, 0, bufferedImage.getWidth(), bufferedImage.getHeight());
        return new Canvas(bufferGraphics, darkener);
    }

    private RenderingHints buildRenderingHints() {
        RenderingHints hints = new RenderingHints(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        hints.put(RenderingHints.KEY_INTERPOLATION, getInterpolation());
        return hints;
    }

    // Smooth (bilinear) scaling looks better but is much slower at this resolution.
    private Object getInterpolation() {
        return Config.SMOOTH_SCALING
                ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
                : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;
    }

    // Size of the game area (internal resolution), not of the window.
    public int getWidth() {
        return bufferedImage.getWidth();
    }

    public int getHeight() {
        return bufferedImage.getHeight();
    }

    // The finished game image of this frame (for FrameCapture).
    BufferedImage getFrameImage() {
        return bufferedImage;
    }

    public void drawOnScreen() {
        disposeBufferGraphics();
        Graphics2D graphics = (Graphics2D) mainPanel.getGraphics();
        if (graphics == null) {
            return;
        }
        Rectangle viewport = getViewport();
        drawBars(graphics, viewport);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, getInterpolation());
        graphics.drawImage(bufferedImage,
                viewport.x, viewport.y,
                viewport.x + viewport.width, viewport.y + viewport.height,
                0, 0,
                bufferedImage.getWidth(), bufferedImage.getHeight(),
                null);
        graphics.dispose();
    }

    // Area of the window where the game is drawn: as large as possible
    // while keeping the game's aspect ratio (black bars fill the rest).
    public Rectangle getViewport() {
        int panelWidth = mainPanel.getWidth();
        int panelHeight = mainPanel.getHeight();
        double scale = Math.min(
                (double) panelWidth / bufferedImage.getWidth(),
                (double) panelHeight / bufferedImage.getHeight());
        int width = (int) Math.round(bufferedImage.getWidth() * scale);
        int height = (int) Math.round(bufferedImage.getHeight() * scale);
        return new Rectangle((panelWidth - width) / 2, (panelHeight - height) / 2, width, height);
    }

    private void drawBars(Graphics2D graphics, Rectangle viewport) {
        int panelWidth = mainPanel.getWidth();
        int panelHeight = mainPanel.getHeight();
        graphics.setPaint(Color.BLACK);
        graphics.fillRect(0, 0, viewport.x, panelHeight);
        graphics.fillRect(viewport.x + viewport.width, 0,
                panelWidth - viewport.x - viewport.width, panelHeight);
        graphics.fillRect(0, 0, panelWidth, viewport.y);
        graphics.fillRect(0, viewport.y + viewport.height,
                panelWidth, panelHeight - viewport.y - viewport.height);
    }

    private void disposeBufferGraphics() {
        if (bufferGraphics != null) {
            bufferGraphics.dispose();
            bufferGraphics = null;
        }
    }

    public void stop() {
        screen.stop();
    }

    public void fullScreen() {
        screen.fullScreen();
    }

    public void windowed() {
        screen.windowed();
    }

    public boolean isFullScreen() {
        return screen.isFullScreen();
    }
}
