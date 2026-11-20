package Engine;

import java.awt.*;
import java.awt.image.BufferedImage;

// Simple screen shown while another scene loads: a black screen (or a picture) with a
// message and moving dots. It can be asked to stay a few updates even when the next scene
// is ready sooner, so it never just flickers.
public class LoadingScene extends Scene {
    private static final int TEXT_SIZE = 48;
    private static final int UPDATES_PER_DOT = 20;
    private static final int MAX_DOTS = 3;
    // The dark band the message sits on when there is a picture.
    private static final int BAND_HEIGHT = 110;
    private static final Color BAND = new Color(0, 0, 0, 200);
    private static final Color SHADOW = new Color(0, 0, 0, 200);

    private final String message;
    private final BufferedImage picture;
    private final String pictureName;
    private final int minimumUpdates;
    private int updates;

    public LoadingScene(String message) {
        this(message, null, null, 0);
    }

    // picture: drawn cover-fitted to the whole screen (null: black); its name is kept for
    // tests. minimumUpdates: the screen shows at least this long.
    public LoadingScene(String message, BufferedImage picture, String pictureName, int minimumUpdates) {
        this.message = message;
        this.picture = picture == null ? null : coverFit(picture);
        this.pictureName = pictureName;
        this.minimumUpdates = minimumUpdates;
    }

    @Override
    public void load() {
        updates = 0;
    }

    @Override
    public void update() {
        updates++;
    }

    @Override
    public boolean isFinished() {
        return updates >= minimumUpdates;
    }

    // Updates shown so far.
    public int getUpdates() {
        return updates;
    }

    // The picture's name, or null on a black screen.
    public String getPictureName() {
        return picture == null ? null : pictureName;
    }

    @Override
    public void draw(Canvas canvas) {
        int dots = (updates / UPDATES_PER_DOT) % (MAX_DOTS + 1);
        canvas.setFontSize(TEXT_SIZE);
        if (picture == null) {
            canvas.drawRectangle(0, 0, Config.GAME_WIDTH, Config.GAME_HEIGHT, Color.BLACK);
            canvas.drawString(80, Config.GAME_HEIGHT - 80, message + ".".repeat(dots), Color.WHITE);
            return;
        }
        canvas.drawImage(picture, 0, 0);
        int bandTop = Config.GAME_HEIGHT - BAND_HEIGHT;
        canvas.drawRectangle(0, bandTop, Config.GAME_WIDTH, BAND_HEIGHT, BAND);
        // Centred on the message without its dots, so it doesn't shift as they come and go.
        int x = (Config.GAME_WIDTH - canvas.getTextWidth(message)) / 2;
        int baseline = bandTop + (BAND_HEIGHT + canvas.getTextAscent() - canvas.getTextDescent()) / 2;
        String shown = message + ".".repeat(dots);
        canvas.drawString(x + 2, baseline + 2, shown, SHADOW);
        canvas.drawString(x, baseline, shown, Color.WHITE);
    }

    // The picture scaled to cover the screen, its middle kept (made once, not every frame).
    private static BufferedImage coverFit(BufferedImage picture) {
        if (picture.getWidth() == Config.GAME_WIDTH && picture.getHeight() == Config.GAME_HEIGHT) {
            return picture;
        }
        double scale = Math.max((double) Config.GAME_WIDTH / picture.getWidth(),
                (double) Config.GAME_HEIGHT / picture.getHeight());
        int width = (int) Math.ceil(picture.getWidth() * scale);
        int height = (int) Math.ceil(picture.getHeight() * scale);
        BufferedImage scaled = ImageLoader.scaled(picture, width, height);
        BufferedImage screen = ImageLoader.createCompatibleImage(Config.GAME_WIDTH, Config.GAME_HEIGHT,
                Transparency.OPAQUE);
        Graphics2D graphics = screen.createGraphics();
        graphics.drawImage(scaled, (Config.GAME_WIDTH - width) / 2, (Config.GAME_HEIGHT - height) / 2, null);
        graphics.dispose();
        return screen;
    }
}
