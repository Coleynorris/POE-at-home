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

    // Fills the bottom part of a circle, like liquid in a globe: fraction 0 = empty, 1 = full.
    public void drawCirclePart(int x, int y, int diameter, double fraction, Paint paint) {
        double level = Math.max(0, Math.min(1, fraction));
        Shape oldClip = graphics.getClip();
        graphics.clip(new java.awt.geom.Ellipse2D.Double(x, y, diameter, diameter));
        graphics.setPaint(paint);
        int height = (int) Math.round(diameter * level);
        graphics.fillRect(x, y + diameter - height, diameter, height);
        graphics.setClip(oldClip);
    }

    // A filled pie slice of the ellipse in (x, y, width, height): angles in degrees,
    // counter-clockwise from the right (Java's convention).
    public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle, Paint paint) {
        graphics.setPaint(paint);
        graphics.fillArc(x, y, width, height, startAngle, arcAngle);
    }

    public void drawLine(int x1, int y1, int x2, int y2, float thickness, Paint paint) {
        Stroke oldStroke = graphics.getStroke();
        graphics.setStroke(new BasicStroke(thickness, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        graphics.setPaint(paint);
        graphics.drawLine(x1, y1, x2, y2);
        graphics.setStroke(oldStroke);
    }

    // Part of a circle's outline: centre, radius, start and length in degrees
    // (counter-clockwise from 3 o'clock, as Graphics2D measures them).
    public void drawArcOutline(double centreX, double centreY, double radius, double startAngle,
                               double arcAngle, float thickness, Paint paint) {
        Stroke oldStroke = graphics.getStroke();
        graphics.setStroke(new BasicStroke(thickness, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        graphics.setPaint(paint);
        graphics.draw(new java.awt.geom.Arc2D.Double(centreX - radius, centreY - radius, radius * 2, radius * 2,
                startAngle, arcAngle, java.awt.geom.Arc2D.OPEN));
        graphics.setStroke(oldStroke);
    }

    public void drawCircleOutline(int x, int y, int diameter, int thickness, Paint paint) {
        Stroke oldStroke = graphics.getStroke();
        graphics.setStroke(new BasicStroke(thickness));
        graphics.setPaint(paint);
        graphics.drawOval(x, y, diameter, diameter);
        graphics.setStroke(oldStroke);
    }

    public void drawRectangleOutline(int x, int y, int width, int height, int thickness, Paint paint) {
        Stroke oldStroke = graphics.getStroke();
        graphics.setStroke(new BasicStroke(thickness));
        graphics.setPaint(paint);
        graphics.drawRect(x, y, width, height);
        graphics.setStroke(oldStroke);
    }

    // Width in pixels of a text at the current font size.
    public int getTextWidth(String text) {
        return graphics.getFontMetrics().stringWidth(text);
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
