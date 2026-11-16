package Engine;

import java.awt.*;

// Simple screen shown while another scene loads: a black screen with a message
// and moving dots. Extend it and override draw() for a picture or a progress bar.
public class LoadingScene extends Scene {
    private static final int TEXT_SIZE = 48;
    private static final int UPDATES_PER_DOT = 20;
    private static final int MAX_DOTS = 3;

    private final String message;
    private int updates;

    public LoadingScene(String message) {
        this.message = message;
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
    public void draw(Canvas canvas) {
        canvas.drawRectangle(0, 0, Config.GAME_WIDTH, Config.GAME_HEIGHT, Color.BLACK);
        canvas.setFontSize(TEXT_SIZE);
        int dots = (updates / UPDATES_PER_DOT) % (MAX_DOTS + 1);
        canvas.drawString(80, Config.GAME_HEIGHT - 80, message + ".".repeat(dots), Color.WHITE);
    }
}
