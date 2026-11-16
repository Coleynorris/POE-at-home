package Engine;

import java.awt.*;
import java.awt.image.BufferedImage;

// An image made of a grid of frames that all have the same size.
public class SpriteSheet {
    private final BufferedImage image;
    private final int frameWidth;
    private final int frameHeight;

    public SpriteSheet(String path, int frameWidth, int frameHeight) {
        this(ImageLoader.load(path), frameWidth, frameHeight);
    }

    public SpriteSheet(BufferedImage image, int frameWidth, int frameHeight) {
        if (frameWidth <= 0 || frameHeight <= 0) {
            throw new IllegalArgumentException("Frame size must be positive");
        }
        this.image = image;
        this.frameWidth = frameWidth;
        this.frameHeight = frameHeight;
    }

    public void draw(Canvas canvas, int column, int row, int x, int y) {
        canvas.drawImage(image, getFrameBounds(column, row), x, y);
    }

    public void draw(Canvas canvas, int column, int row, int x, int y, int width, int height) {
        canvas.drawImage(image, getFrameBounds(column, row), x, y, width, height);
    }

    public Rectangle getFrameBounds(int column, int row) {
        if (column < 0 || column >= getColumns() || row < 0 || row >= getRows()) {
            throw new IndexOutOfBoundsException("No frame at column " + column + ", row " + row
                    + " (sheet has " + getColumns() + " columns and " + getRows() + " rows)");
        }
        return new Rectangle(column * frameWidth, row * frameHeight, frameWidth, frameHeight);
    }

    // Same sheet with a colour tint (e.g. for magic or rare monsters).
    public SpriteSheet tinted(Color color) {
        return new SpriteSheet(ImageLoader.tint(image, color), frameWidth, frameHeight);
    }

    public int getColumns() {
        return image.getWidth() / frameWidth;
    }

    public int getRows() {
        return image.getHeight() / frameHeight;
    }

    public int getFrameWidth() {
        return frameWidth;
    }

    public int getFrameHeight() {
        return frameHeight;
    }
}
