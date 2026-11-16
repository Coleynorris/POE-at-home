package Engine;

import java.awt.*;

public class Canvas {
    private Graphics2D graphics;

    public Canvas(Graphics2D graphics) {
        this.graphics = graphics;
    }

    public void drawRectangle(int x, int y, int width, int height, Paint paint) {
        graphics.setPaint(paint);
        graphics.fillRect(x, y, width, height);
    }

    public void drawRectangle(StaticActor actor, Paint paint) {
        graphics.setPaint(paint);
        graphics.fillRect(actor.x, actor.y, actor.width, actor.height);
    }

    public void drawRectangle(Rectangle rectangle, Paint paint) {
        graphics.setPaint(paint);
        graphics.fillRect(rectangle.x, rectangle.y, rectangle.width, rectangle.height);
    }

    public void drawCircle(int x, int y, int diameter, Paint paint) {
        graphics.setPaint(paint);
        graphics.fillOval(x, y, diameter, diameter);
    }

    public void drawString(int x, int y, String string, Paint paint) {
        graphics.setPaint(paint);
        graphics.drawString(string, x, y);
    }

    // Size, in game pixels, of the text drawn afterwards.
    // The game is drawn at 1920x1080 and shrunk to fit the window, so text meant to be
    // read in the small window needs to be around 28 or more.
    public void setFontSize(int size) {
        graphics.setFont(graphics.getFont().deriveFont((float) size));
    }

    public void drawImage(Image image, int x, int y) {
        graphics.drawImage(image, x, y, null);
    }

    // Draws the whole image resized to width x height.
    public void drawImage(Image image, int x, int y, int width, int height) {
        graphics.drawImage(image, x, y, width, height, null);
    }

    // Draws one part of an image (the source rectangle), at its original size.
    public void drawImage(Image image, Rectangle source, int x, int y) {
        drawImage(image, source, x, y, source.width, source.height);
    }

    // Draws one part of an image (the source rectangle), resized to width x height.
    public void drawImage(Image image, Rectangle source, int x, int y, int width, int height) {
        graphics.drawImage(image,
                x, y, x + width, y + height,
                source.x, source.y, source.x + source.width, source.y + source.height,
                null);
    }

    // Shifts everything drawn afterwards by (dx, dy). Used by Camera to draw the world.
    public void translate(int dx, int dy) {
        graphics.translate(dx, dy);
    }

    // Opacity of everything drawn afterwards: 0 = invisible, 1 = fully visible.
    public void setOpacity(float opacity) {
        float clamped = Math.max(0f, Math.min(1f, opacity));
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clamped));
    }

    public void resetOpacity() {
        graphics.setComposite(AlphaComposite.SrcOver);
    }
}
