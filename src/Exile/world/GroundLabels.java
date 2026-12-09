package Exile.world;

import Exile.ui.GameFont;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.items.ItemArt;
import Exile.items.ItemBase;
import Engine.Canvas;
import Engine.Config;
import java.awt.*;

// The name labels of the items lying on the ground: where each label sits, which one is under the
// cursor, and how they are drawn.
public final class GroundLabels {
    private final ZoneScene zone;

    GroundLabels(ZoneScene zone) {
        this.zone = zone;
    }

    // An item's picture lies this far below its spot, so the name label (which ends 4 px
    // above the spot) doesn't cover it.
    static final int GROUND_PICTURE_DROP = 12;
    // Items' ground labels as the game draws them (spec 080, measured on YouTube _by-r2rX5WY at
    // 11:30, native 1080p, three stacked magic labels): the name in small capitals (GameFont,
    // capitals 12.5 px high) on a dark box 29 px high with no edge, 12 px of box each side of the
    // text, the labels of a pile stacked 1 px apart. The box is about 86 % opaque (the sand reads
    // through at about a seventh of its brightness).
    public static final int ITEM_LABEL_SIZE = 19;
    public static final int ITEM_LABEL_HEIGHT = 29;
    static final int ITEM_LABEL_PAD = 12;
    static final int ITEM_LABEL_BASELINE = 20;
    public static final Color ITEM_LABEL_BACK = new Color(0, 0, 0, 220);
    // The label under the mouse: a lighter, opaque box with an edge in its text colour (the
    // project's reading of the game's highlight; no frame shows a hovered label: unverified).
    public static final Color ITEM_LABEL_HOVER_BACK = new Color(40, 40, 54, 240);
    // The box's bottom is this far above the item's spot (its picture lies GROUND_PICTURE_DROP under it).
    public static final int ITEM_LABEL_ABOVE_SPOT = 4;
    // Label text colours by kind (PoE's default item filter colours; currency, gems and quest
    // items have their own, the rest the colour of their rarity).
    public static final Color CURRENCY_LABEL = new Color(170, 158, 130);
    public static final Color GEM_LABEL = new Color(27, 162, 155);
    public static final Color QUEST_LABEL = new Color(74, 230, 58);
    static final Color LABEL_SHADOW = new Color(0, 0, 0, 160);
    // Space between two stacked ground labels.
    static final int LABEL_GAP = 1;

    GroundItem labelAt(int x, int y) {
        for (int i = zone.labels.size() - 1; i >= 0; i--) {
            if (((Rectangle) zone.labels.get(i)[1]).contains(x, y)) {
                return (GroundItem) zone.labels.get(i)[0];
            }
        }
        return null;
    }

    // Test hook: the screen box of a ground item's label as last drawn, or null.
    public Rectangle labelBoxOf(GroundItem item) {
        for (Object[] label : zone.labels) {
            if (label[0] == item) {
                return new Rectangle((Rectangle) label[1]);
            }
        }
        return null;
    }

    // The item's own picture lying on its spot, just below its name label (world pixels: the
    // camera is applied). Only items near the screen.
    void drawGroundItemPictures(Canvas canvas) {
        for (GroundItem item : zone.instance.getGroundItems()) {
            int sx = zone.camera.toScreenX(item.x());
            int sy = zone.camera.toScreenY(item.y());
            if (sx < -100 || sx > Config.GAME_WIDTH + 100 || sy < -100 || sy > Config.GAME_HEIGHT + 100) {
                continue;
            }
            java.awt.image.BufferedImage picture = ItemArt.onGround(item.item().getBase());
            canvas.drawImage(picture, (int) Math.round(item.x()) - picture.getWidth() / 2,
                    (int) Math.round(item.y()) + GROUND_PICTURE_DROP - picture.getHeight() / 2);
        }
    }

    // Item names on the ground, in the game's dark box and small capitals, coloured by kind
    // (labelColour). The label under the mouse is highlighted.
    void drawGroundItems(Canvas canvas) {
        zone.labels.clear();
        for (GroundItem item : zone.instance.getGroundItems()) {
            int sx = zone.camera.toScreenX(item.x());
            int sy = zone.camera.toScreenY(item.y());
            if (sx < -200 || sx > Config.GAME_WIDTH + 200 || sy < -50 || sy > Config.GAME_HEIGHT + 50) {
                continue;
            }
            // An unidentified item shows its base name (in its rarity's colour).
            String name = item.item().getShownName();
            int width = GameFont.smallCapsWidth(canvas, name, ITEM_LABEL_SIZE) + 2 * ITEM_LABEL_PAD;
            Rectangle box = new Rectangle(sx - width / 2, sy - ITEM_LABEL_ABOVE_SPOT - ITEM_LABEL_HEIGHT, width,
                    ITEM_LABEL_HEIGHT);
            // Labels don't cover each other: one that would lies just above the one in its way
            // (as the game stacks the labels of a pile of loot).
            moveAboveLabels(box);
            Color colour = labelColour(item.item());
            boolean hovered = box.contains(zone.mouse.getX(), zone.mouse.getY());
            canvas.drawRectangle(box, hovered ? ITEM_LABEL_HOVER_BACK : ITEM_LABEL_BACK);
            if (hovered) {
                canvas.drawRectangleOutline(box.x, box.y, box.width - 1, box.height - 1, 1, colour);
            }
            GameFont.drawSmallCaps(canvas, box.x + ITEM_LABEL_PAD, box.y + ITEM_LABEL_BASELINE, name, ITEM_LABEL_SIZE,
                    colour, LABEL_SHADOW);
            zone.labels.add(new Object[]{item, box});
        }
    }

    // A ground label's text colour: currency, gems and quest items have their own (PoE's default
    // filter colours), other items the colour of their rarity.
    public static Color labelColour(Item item) {
        ItemBase base = item.getBase();
        if (base.isCurrency()) {
            return CURRENCY_LABEL;
        }
        if (base.getGem() != null) {
            return GEM_LABEL;
        }
        if (base.isQuestBook()) {
            return QUEST_LABEL;
        }
        return item.getRarity().getColour();
    }

    // Moves a label up until it overlaps none of those already placed this frame.
    void moveAboveLabels(Rectangle box) {
        boolean moved = true;
        for (int tries = 0; moved && tries <= zone.labels.size(); tries++) {
            moved = false;
            for (Object[] placed : zone.labels) {
                Rectangle other = (Rectangle) placed[1];
                if (other.intersects(box)) {
                    box.y = other.y - box.height - LABEL_GAP;
                    moved = true;
                }
            }
        }
    }
}
