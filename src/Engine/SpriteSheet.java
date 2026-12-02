package Engine;

import java.awt.*;
import java.awt.image.BufferedImage;

// An image made of a grid of frames that all have the same size.
public class SpriteSheet {
    private final BufferedImage image;
    private final int frameWidth;
    private final int frameHeight;
    // getTopRow's answers, one per frame (-1: not measured yet).
    private int[] topRows;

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

    // Only the top `rows` rows of a frame, at their size (what stands above a ground line).
    public void drawTop(Canvas canvas, int column, int row, int x, int y, int rows) {
        Rectangle bounds = getFrameBounds(column, row);
        bounds.height = Math.max(0, Math.min(frameHeight, rows));
        if (bounds.height > 0) {
            canvas.drawImage(image, bounds, x, y);
        }
    }

    // The first row of a frame (from its top) with a pixel at least this opaque, or the
    // frame's height if it is empty. Measured once per frame, when first asked (so ask a
    // sheet always with the same alpha).
    public int getTopRow(int column, int row, int minimumAlpha) {
        if (topRows == null) {
            topRows = new int[getColumns() * getRows()];
            java.util.Arrays.fill(topRows, -1);
        }
        int index = row * getColumns() + column;
        if (topRows[index] < 0) {
            Rectangle bounds = getFrameBounds(column, row);
            int top = frameHeight;
            for (int y = 0; y < frameHeight && top == frameHeight; y++) {
                for (int x = 0; x < frameWidth; x++) {
                    if (image.getRGB(bounds.x + x, bounds.y + y) >>> 24 >= minimumAlpha) {
                        top = y;
                        break;
                    }
                }
            }
            topRows[index] = top;
        }
        return topRows[index];
    }

    // The leftmost and rightmost columns of a frame (from its left edge) with a pixel at least
    // this opaque, as {left, right}, or null if the frame is empty. Not kept: measure once.
    public int[] getOpaqueSides(int column, int row, int minimumAlpha) {
        Rectangle bounds = getFrameBounds(column, row);
        int left = frameWidth;
        int right = -1;
        for (int y = 0; y < frameHeight; y++) {
            for (int x = 0; x < frameWidth; x++) {
                if (image.getRGB(bounds.x + x, bounds.y + y) >>> 24 >= minimumAlpha) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                }
            }
        }
        return right < 0 ? null : new int[]{left, right};
    }

    // Opacity (0 to 255) of one pixel of a frame, (x, y) from the frame's top left corner.
    public int getAlpha(int column, int row, int x, int y) {
        Rectangle bounds = getFrameBounds(column, row);
        return image.getRGB(bounds.x + x, bounds.y + y) >>> 24;
    }

    // The highest and lowest rows of a frame (from its top edge) with a pixel at least this
    // opaque, as {top, bottom}, or null if the frame is empty. Not kept: measure once.
    public int[] getOpaqueRows(int column, int row, int minimumAlpha) {
        Rectangle bounds = getFrameBounds(column, row);
        int top = frameHeight;
        int bottom = -1;
        for (int y = 0; y < frameHeight; y++) {
            for (int x = 0; x < frameWidth; x++) {
                if (image.getRGB(bounds.x + x, bounds.y + y) >>> 24 >= minimumAlpha) {
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return bottom < 0 ? null : new int[]{top, bottom};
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
