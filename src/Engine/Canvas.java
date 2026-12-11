package Engine;

import java.awt.*;
import java.awt.image.BufferedImage;

public class Canvas {
    private Graphics2D graphics;
    // Darkens the picture drawn on, when known (the game's screen), for darken().
    private final ScreenDarkener darkener;
    // drawBlended's pictures kept between beginBlended and endBlended (nested: the depth).
    private final java.util.List<ParticleRaster.Job> blended = new java.util.ArrayList<>();
    private int blendedDepth;
    // drawBlended's added pictures kept between beginHalfLight and endHalfLight, laid on the half layer.
    private final java.util.List<ParticleRaster.Job> halfJobs = new java.util.ArrayList<>();
    private int halfDepth;
    // The half layer's pixels the kept pictures touch (half layer pixels), null when none.
    private Rectangle halfUsed;
    // The half layer: half the screen's width and height, opaque black where nothing is laid. One for the game (a
    // canvas is made every frame; drawing happens on the game's one thread), made at the first use.
    private static BufferedImage halfLayer;
    private static int[] halfPixels;
    private static final ParticleBlend HALF_ADD = new ParticleBlend(ParticleBlend.Mode.ADD, 1, 1);

    public Canvas(Graphics2D graphics) {
        this(graphics, (ScreenDarkener) null);
    }

    // A canvas on a picture that darken() may scale in place (a new darkener each time:
    // for a spare picture; the screen's canvas shares RenderingEngine's).
    public Canvas(Graphics2D graphics, BufferedImage image) {
        this(graphics, new ScreenDarkener(image));
    }

    Canvas(Graphics2D graphics, ScreenDarkener darkener) {
        this.graphics = graphics;
        this.darkener = darkener;
    }

    // Darkens everything drawn so far, as a black layer of that strength (0 to 1) would.
    // Measured on the 1920x1080 screen (death_probe runs of spec 012): a see-through fill
    // or picture over it goes through Java2D's slow blending (8-55 ms), a LookupOp takes
    // 9-24 ms and a RescaleOp over 130 ms. Scaling the pixels in place on the processor's
    // cores (ScreenDarkener) is far cheaper. Without a picture of plain RGB pixels it falls
    // back to the see-through fill.
    public void darken(double strength) {
        if (darkener == null || !darkener.canDarken()) {
            graphics.setPaint(new Color(0, 0, 0, (int) Math.round(255 * strength)));
            graphics.fillRect(0, 0, Config.GAME_WIDTH, Config.GAME_HEIGHT);
            return;
        }
        darkener.darken(strength);
    }

    // The light around a point (screen pixels): everything drawn so far stays as it is within
    // innerRadius and darkens smoothly to edgeKeep (share of its colour kept, 0-1) at
    // outerRadius and beyond. Only on the game's screen picture (nothing happens elsewhere).
    public void darkenAround(int centreX, int centreY, int innerRadius, int outerRadius, double edgeKeep) {
        if (darkener != null && darkener.canDarken()) {
            darkener.darkenAround(centreX, centreY, innerRadius, outerRadius, edgeKeep);
        }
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

    // A clock-style cover over a square (a skill icon on cooldown): the part still to wait,
    // from 12 o'clock counter-clockwise, so the uncovered part grows clockwise from the top as
    // the fraction falls. fraction 1 = all covered, 0 = nothing.
    public void drawSquareSweep(int x, int y, int size, double fraction, Paint paint) {
        double share = Math.max(0, Math.min(1, fraction));
        if (share <= 0) {
            return;
        }
        Shape oldClip = graphics.getClip();
        graphics.clip(new Rectangle(x, y, size, size));
        graphics.setPaint(paint);
        // A circle round the square's corners, so the slice reaches them.
        double radius = size / Math.sqrt(2);
        double centreX = x + size / 2.0;
        double centreY = y + size / 2.0;
        graphics.fill(new java.awt.geom.Arc2D.Double(centreX - radius, centreY - radius, radius * 2, radius * 2,
                90, share * 360, java.awt.geom.Arc2D.PIE));
        graphics.setClip(oldClip);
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

    // A filled shape with these corners, in order.
    public void drawPolygon(int[] xs, int[] ys, Paint paint) {
        graphics.setPaint(paint);
        graphics.fillPolygon(xs, ys, Math.min(xs.length, ys.length));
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

    // Height of the current font above and below the baseline, in pixels.
    public int getTextAscent() {
        return graphics.getFontMetrics().getAscent();
    }

    public int getTextDescent() {
        return graphics.getFontMetrics().getDescent();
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

    // The font of the text drawn afterwards (family, style and size), and setting it back.
    public Font getFont() {
        return graphics.getFont();
    }

    public void setFont(Font font) {
        graphics.setFont(font);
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

    // Draws one part of an image stretched along the line from (x1, y1) to (x2, y2) and turned
    // to its angle: the part's width runs along the line, its height (thickness pixels) across,
    // centred on the line. Smoothed (bilinear), as a turned picture is jagged otherwise.
    public void drawImageAlong(Image image, Rectangle source, double x1, double y1, double x2, double y2,
                               double thickness) {
        double length = Math.hypot(x2 - x1, y2 - y1);
        if (length < 0.5 || source.width <= 0 || source.height <= 0) {
            return;
        }
        java.awt.geom.AffineTransform oldTransform = graphics.getTransform();
        Object oldInterpolation = smooth();
        graphics.translate(x1, y1);
        graphics.rotate(Math.atan2(y2 - y1, x2 - x1));
        graphics.translate(0, -thickness / 2);
        graphics.scale(length / source.width, thickness / source.height);
        graphics.drawImage(image, 0, 0, source.width, source.height,
                source.x, source.y, source.x + source.width, source.y + source.height, null);
        graphics.setTransform(oldTransform);
        restoreInterpolation(oldInterpolation);
    }

    // Draws an image placed by a transform (moved, turned, scaled), only inside the clip shape.
    public void drawImage(Image image, java.awt.geom.AffineTransform transform, Shape clip) {
        Shape oldClip = graphics.getClip();
        Object oldInterpolation = smooth();
        graphics.clip(clip);
        graphics.drawImage(image, transform, null);
        graphics.setClip(oldClip);
        restoreInterpolation(oldInterpolation);
    }

    // Draws an image placed by a transform (moved, turned, scaled), smoothed (bilinear).
    public void drawImage(Image image, java.awt.geom.AffineTransform transform) {
        Object oldInterpolation = smooth();
        graphics.drawImage(image, transform, null);
        restoreInterpolation(oldInterpolation);
    }

    // Draws one part of an image placed by a transform (the part's top left at the transform's origin),
    // smoothed, with a composite (see-through by AlphaComposite, or added light by AdditiveComposite).
    public void drawImage(Image image, Rectangle source, java.awt.geom.AffineTransform transform,
                          Composite composite) {
        java.awt.geom.AffineTransform oldTransform = graphics.getTransform();
        Composite oldComposite = graphics.getComposite();
        Object oldInterpolation = smooth();
        graphics.transform(transform);
        graphics.setComposite(composite);
        graphics.drawImage(image, 0, 0, source.width, source.height,
                source.x, source.y, source.x + source.width, source.y + source.height, null);
        graphics.setComposite(oldComposite);
        graphics.setTransform(oldTransform);
        restoreInterpolation(oldInterpolation);
    }

    // The same with a ParticleBlend: on the game's screen picture (plain RGB pixels in an int array) and a picture
    // of ARGB int pixels, written into the screen's pixels directly (ParticleRaster: Java2D's smoothed, turned
    // drawing through a Composite costs several times more); elsewhere drawn by Java2D through `composite` (the
    // same blend, or the matching AlphaComposite).
    public void drawBlended(BufferedImage image, Rectangle source, java.awt.geom.AffineTransform transform,
                            ParticleBlend blend, Composite composite) {
        BufferedImage screen = darkener == null || !darkener.canDarken() ? null : darkener.image();
        int[] pixels = screen == null ? null : ParticleRaster.pixels(image);
        Rectangle clip = screen == null ? null : deviceClip(screen);
        if (pixels == null || clip == null) {
            // Java2D draws now: what the batch holds goes first, to keep the order.
            flushBlended();
            drawImage(image, source, transform, composite);
            return;
        }
        java.awt.geom.AffineTransform full = graphics.getTransform();
        full.concatenate(transform);
        int[] screenPixels = ((java.awt.image.DataBufferInt) screen.getRaster().getDataBuffer()).getData();
        if (halfDepth > 0 && blend.getMode() == ParticleBlend.Mode.ADD && keepHalf(screen, clip, image, pixels, source,
                full, blend)) {
            return;
        }
        if (blendedDepth == 0) {
            ParticleRaster.draw(screenPixels, screen.getWidth(), clip, image, pixels, source, full, blend);
            return;
        }
        ParticleRaster.Job job = ParticleRaster.prepare(screenPixels, screen.getWidth(), clip, image, pixels, source,
                full, blend);
        if (job != null) {
            blended.add(job);
        }
    }

    // Between these two, drawBlended's pictures are kept and laid together at the end, in their order, the
    // screen's rows shared out to the cores once for all of them (ParticleRaster.drawAll). Only drawBlended may be
    // called in between (it lays the kept ones first when it has to fall back to Java2D).
    public void beginBlended() {
        blendedDepth++;
    }

    public void endBlended() {
        blendedDepth = Math.max(0, blendedDepth - 1);
        if (blendedDepth == 0) {
            flushBlended();
        }
    }

    // Between these two, drawBlended's added pictures (ParticleBlend ADD) are laid at half the screen's resolution on
    // a layer of their own, which endHalfLight then adds to the screen, smoothed: a quarter of the pixels to blend,
    // for large soft lights. Added light sums the same in any order and is clipped at white either way, so the
    // result is the full-size drawing's, smoothed. Measured in qa_skill_charge_frame_time (spec 127): Shield Charge's
    // domes cover about 2.7 million screen pixels an update. Other blends, and a canvas off the game's screen, draw
    // as usual.
    public void beginHalfLight() {
        halfDepth++;
    }

    public void endHalfLight() {
        halfDepth = Math.max(0, halfDepth - 1);
        if (halfDepth > 0 || halfUsed == null) {
            return;
        }
        // What the batch holds was drawn before: it goes first, to keep the order.
        flushBlended();
        ParticleRaster.drawAll(halfJobs);
        halfJobs.clear();
        BufferedImage screen = darkener == null || !darkener.canDarken() ? null : darkener.image();
        Rectangle used = halfUsed;
        halfUsed = null;
        if (screen != null) {
            int[] screenPixels = ((java.awt.image.DataBufferInt) screen.getRaster().getDataBuffer()).getData();
            java.awt.geom.AffineTransform up = new java.awt.geom.AffineTransform(2, 0, 0, 2, 2.0 * used.x,
                    2.0 * used.y);
            ParticleRaster.Job job = ParticleRaster.prepare(screenPixels, screen.getWidth(), new Rectangle(0, 0,
                    screen.getWidth(), screen.getHeight()), halfLayer, halfPixels, used, up, HALF_ADD);
            if (job != null) {
                ParticleRaster.drawAll(java.util.List.of(job.blackIsEmpty()));
            }
        }
        int w = halfLayer.getWidth();
        for (int y = used.y; y < used.y + used.height; y++) {
            java.util.Arrays.fill(halfPixels, y * w + used.x, y * w + used.x + used.width, 0xFF000000);
        }
    }

    // Keeps a picture for the half layer (see beginHalfLight): false when the layer cannot be used.
    private boolean keepHalf(BufferedImage screen, Rectangle clip, BufferedImage image, int[] pixels, Rectangle source,
                             java.awt.geom.AffineTransform full, ParticleBlend blend) {
        int w = (screen.getWidth() + 1) / 2;
        int h = (screen.getHeight() + 1) / 2;
        if (halfLayer == null || halfLayer.getWidth() != w || halfLayer.getHeight() != h) {
            halfLayer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
            halfPixels = ((java.awt.image.DataBufferInt) halfLayer.getRaster().getDataBuffer()).getData();
            java.util.Arrays.fill(halfPixels, 0xFF000000);
        }
        java.awt.geom.AffineTransform half = java.awt.geom.AffineTransform.getScaleInstance(0.5, 0.5);
        half.concatenate(full);
        Rectangle halfClip = new Rectangle(clip.x / 2, clip.y / 2, (clip.x + clip.width + 1) / 2 - clip.x / 2,
                (clip.y + clip.height + 1) / 2 - clip.y / 2).intersection(new Rectangle(0, 0, w, h));
        ParticleRaster.Job job = ParticleRaster.prepare(halfPixels, w, halfClip, image, pixels, source, half, blend);
        if (job == null) {
            return true;
        }
        halfJobs.add(job);
        // One pixel more on each side: the smoothing up to the screen reads the neighbours (black, untouched).
        Rectangle touched = job.bounds();
        touched.grow(1, 1);
        touched = touched.intersection(new Rectangle(0, 0, w, h));
        halfUsed = halfUsed == null ? touched : halfUsed.union(touched);
        return true;
    }

    private void flushBlended() {
        if (!blended.isEmpty()) {
            ParticleRaster.drawAll(blended);
            blended.clear();
        }
    }

    // The screen pixels drawing may touch: the whole picture, cut by a rectangular clip (null for another shape).
    private Rectangle deviceClip(BufferedImage screen) {
        Rectangle whole = new Rectangle(0, 0, screen.getWidth(), screen.getHeight());
        Shape clip = graphics.getClip();
        if (clip == null) {
            return whole;
        }
        if (!(clip instanceof java.awt.geom.Rectangle2D) || graphics.getTransform().getShearX() != 0
                || graphics.getTransform().getShearY() != 0) {
            return null;
        }
        return graphics.getTransform().createTransformedShape(clip).getBounds().intersection(whole);
    }

    private Object smooth() {
        Object old = graphics.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        return old;
    }

    private void restoreInterpolation(Object old) {
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                old != null ? old : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    // Shifts everything drawn afterwards by (dx, dy). Used by Camera to draw the world.
    public void translate(int dx, int dy) {
        graphics.translate(dx, dy);
    }

    // Draws everything afterwards this many times larger (Camera's zoom).
    public void scale(double factor) {
        graphics.scale(factor, factor);
    }

    public java.awt.geom.AffineTransform getTransform() {
        return graphics.getTransform();
    }

    public void setTransform(java.awt.geom.AffineTransform transform) {
        graphics.setTransform(transform);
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
