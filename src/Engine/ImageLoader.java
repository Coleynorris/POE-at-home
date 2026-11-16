package Engine;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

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

    public static BufferedImage toCompatibleImage(BufferedImage image) {
        BufferedImage compatible = createCompatibleImage(
                image.getWidth(), image.getHeight(), Transparency.TRANSLUCENT);
        Graphics2D graphics = compatible.createGraphics();
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        return compatible;
    }

    public static BufferedImage createCompatibleImage(int width, int height, int transparency) {
        return GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice()
                .getDefaultConfiguration()
                .createCompatibleImage(width, height, transparency);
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
