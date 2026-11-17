package Exile;

import Engine.ImageLoader;

import java.awt.image.BufferedImage;
import java.util.EnumMap;

// The pictures of item bases (from the game's 2D item art), loaded once and scaled to the
// inventory grid (the game's art is 78 pixels per cell).
public final class ItemArt {
    private static final double SCALE = InventoryPanel.INVENTORY_SCALE;
    private static final EnumMap<ItemBase, BufferedImage> PICTURES = new EnumMap<>(ItemBase.class);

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
}
