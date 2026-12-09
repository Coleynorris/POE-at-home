package Exile.items;

import Exile.ui.InventoryPanel;
import Engine.ImageLoader;

import java.awt.image.BufferedImage;
import java.util.EnumMap;

// The pictures of item bases (from the game's 2D item art), loaded once and scaled to the
// inventory grid (the game's art is 78 pixels per cell).
public final class ItemArt {
    private static final double SCALE = InventoryPanel.INVENTORY_SCALE;
    private static final EnumMap<ItemBase, BufferedImage> PICTURES = new EnumMap<>(ItemBase.class);
    private static final EnumMap<ItemBase, BufferedImage> GROUND_PICTURES = new EnumMap<>(ItemBase.class);
    // Long side of an item's picture on the ground (world pixels).
    private static final double GROUND_SIZE = 80;
    // A gem is a small stone on the ground, far smaller than a character (its inventory
    // picture at full size read as a big icon lying on the sand).
    private static final double GEM_GROUND_SIZE = 34;

    private ItemArt() {
    }

    public static synchronized BufferedImage of(ItemBase base) {
        return PICTURES.computeIfAbsent(base, b -> {
            String path = b.getPicture().contains("/") ? "poe/" + b.getPicture() : "poe/items/" + b.getPicture();
            BufferedImage image = ImageLoader.load(path + ".png");
            return ImageLoader.scaled(image, (int) Math.round(image.getWidth() * SCALE),
                    (int) Math.round(image.getHeight() * SCALE));
        });
    }

    // Loads every base's picture now (under a loading screen), so the first window that shows
    // many items at once (the inventory beside a vendor's sell window) doesn't stutter.
    public static void prepareAll() {
        for (ItemBase base : ItemBase.values()) {
            of(base);
        }
    }

    // The same picture lying on the ground, under the item's name label: a tall one (a club,
    // a sword) turned to lie flat, and the whole shrunk so its long side is GROUND_SIZE.
    public static synchronized BufferedImage onGround(ItemBase base) {
        return GROUND_PICTURES.computeIfAbsent(base, b -> {
            BufferedImage picture = of(b);
            boolean tall = picture.getHeight() > picture.getWidth();
            int longSide = Math.max(picture.getWidth(), picture.getHeight());
            double size = b.getGem() != null ? GEM_GROUND_SIZE : GROUND_SIZE;
            int width = (int) Math.max(1, Math.round((tall ? picture.getHeight() : picture.getWidth()) * size / longSide));
            int height = (int) Math.max(1, Math.round((tall ? picture.getWidth() : picture.getHeight()) * size / longSide));
            BufferedImage lying = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = lying.createGraphics();
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            if (tall) {
                // A quarter turn: the top of the picture (the club's head) points right.
                graphics.translate(width, 0);
                graphics.rotate(Math.PI / 2);
                graphics.drawImage(picture, 0, 0, height, width, null);
            } else {
                graphics.drawImage(picture, 0, 0, width, height, null);
            }
            graphics.dispose();
            return lying;
        });
    }
}
