package Exile.ui;

import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;

// The plaque over a vendor window's top bar: the game's VendorHeaderGeneric (602 x 124) at the
// windows' scale, centred on the frame, the window's title on it in small capitals ("Purchase"
// over VendorBuy, spec 116; "Sell" over VendorSell, spec 117). Both pictures have their top bar
// on the same rows (12 to 75), and the real Sell window (YouTube CmH2xLSFf9w at 0:30) shows the
// same piece over it as the real Purchase window (tarkleigh_shop.png), so one placement serves.
final class VendorHeader {
    // The piece's size, and its place read on the real Purchase window (spec 116): its plaque's
    // top edge (the piece's row 27) 10.6 rows above the frame's top, so the piece's own top on
    // the window picture's row -26; the title's baseline on the piece's row 76.
    static final int WIDTH = 602;
    static final int HEIGHT = 124;
    static final int TOP = -26;
    static final int BASELINE = 76;
    // The plaque without its laurels: the piece's columns 117 to 483, rows 27 to 97.
    private static final int PLAQUE_LEFT = 117;
    private static final int PLAQUE_RIGHT = 483;
    private static final int PLAQUE_TOP = 27;
    private static final int PLAQUE_BOTTOM = 97;
    private static final Color SHADOW = new Color(0, 0, 0, 200);

    private VendorHeader() {
    }

    // Where the piece goes in a window picture whose frame's middle is at that column (screen px).
    static Rectangle box(int middle) {
        int width = scaled(WIDTH);
        return new Rectangle(middle - width / 2, scaled(TOP), width, scaled(HEIGHT));
    }

    // Draws the piece and the title into a window picture being made (once per window).
    static void draw(Graphics2D graphics, Canvas canvas, int middle, String title) {
        BufferedImage header = ImageLoader.load("poe/ui/npc/VendorHeaderGeneric.png");
        UiPanel.countPicture();
        Rectangle box = box(middle);
        graphics.drawImage(header, box.x, box.y, box.width, box.height, null);
        int titleWidth = GameFont.smallCapsWidth(canvas, title, VendorBuyPanel.TITLE_SIZE);
        GameFont.drawSmallCaps(canvas, middle - titleWidth / 2, box.y + scaled(BASELINE), title,
                VendorBuyPanel.TITLE_SIZE, VendorBuyPanel.TITLE_TEXT, SHADOW);
    }

    // The plaque (laurels left out) on the screen, for a window at (left, top).
    static Rectangle plaque(int middle, int left, int top) {
        Rectangle box = box(middle);
        return new Rectangle(left + box.x + scaled(PLAQUE_LEFT), top + box.y + scaled(PLAQUE_TOP),
                scaled(PLAQUE_RIGHT) - scaled(PLAQUE_LEFT), scaled(PLAQUE_BOTTOM) - scaled(PLAQUE_TOP));
    }

    private static int scaled(double pictureLength) {
        return (int) Math.round(pictureLength * VendorSellPanel.PICTURE_SCALE);
    }
}
