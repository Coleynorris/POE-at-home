package Engine;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

public class ImageLoader {

    // Loads an image from the resources folder (e.g. "images/player.png"),
    // converted to the screen's format so it draws fast.
    public static BufferedImage load(String path) {
        try (InputStream stream = ImageLoader.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) {
                throw new RuntimeException("Image not found in resources: " + path);
            }
            BufferedImage image = ImageIO.read(stream);
            if (image == null) {
                throw new RuntimeException("Unsupported image format: " + path);
            }
            return toCompatibleImage(image);
        } catch (IOException e) {
            throw new RuntimeException("Unable to load image: " + path, e);
        }
    }

    // Loads only one rectangle of an image from the resources folder (e.g. one row of a very
    // long sprite sheet), so the rest is never held in memory.
    public static BufferedImage loadRegion(String path, Rectangle region) {
        try (InputStream stream = ImageLoader.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) {
                throw new RuntimeException("Image not found in resources: " + path);
            }
            try (ImageInputStream input = ImageIO.createImageInputStream(stream)) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) {
                    throw new RuntimeException("Unsupported image format: " + path);
                }
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    ImageReadParam settings = reader.getDefaultReadParam();
                    settings.setSourceRegion(region);
                    return toCompatibleImage(reader.read(0, settings));
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Unable to load image: " + path, e);
        }
    }

    public static BufferedImage toCompatibleImage(BufferedImage image) {
        BufferedImage compatible = createCompatibleImage(
                image.getWidth(), image.getHeight(), Transparency.TRANSLUCENT);
        Graphics2D graphics = compatible.createGraphics();
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        return compatible;
    }

    // With no screen (the unit tests run headless) a plain ARGB image: the same pixels, only slower to draw.
    public static BufferedImage createCompatibleImage(int width, int height, int transparency) {
        if (GraphicsEnvironment.isHeadless()) {
            return new BufferedImage(width, height, transparency == Transparency.OPAQUE
                    ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB);
        }
        return GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice()
                .getDefaultConfiguration()
                .createCompatibleImage(width, height, transparency);
    }

    // Returns a copy resized to width x height with smooth (bicubic) scaling.
    // Resize once when loading and keep the result: smooth scaling every frame is slow.
    public static BufferedImage scaled(BufferedImage image, int width, int height) {
        BufferedImage scaled = createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = scaled.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.drawImage(image, 0, 0, width, height, null);
        graphics.dispose();
        return scaled;
    }

    // Returns a tinted copy of the image (transparent pixels stay transparent).
    // The colour's alpha sets the strength: new Color(255, 220, 0, 90) is a light yellow tint.
    // Tint once when loading and keep the result, not every frame.
    public static BufferedImage tint(BufferedImage image, Color color) {
        BufferedImage tinted = toCompatibleImage(image);
        Graphics2D graphics = tinted.createGraphics();
        graphics.setComposite(AlphaComposite.SrcAtop);
        graphics.setPaint(color);
        graphics.fillRect(0, 0, tinted.getWidth(), tinted.getHeight());
        graphics.dispose();
        return tinted;
    }
}
