package Exile;

import Engine.Canvas;
import Engine.Facing;
import Engine.ImageLoader;
import Engine.StaticActor;

import java.awt.*;
import java.awt.image.BufferedImage;

// A standing NPC (town people, the Dying Exile): it never moves or fights; a left click on it
// walks the player up to it and opens the talk window (NpcTalkPanel). Its id is the game's
// (T:npcs Id, e.g. Metadata/NPC/Act1/Tarkleigh). There is no NPC art yet: it is drawn with
// the Marauder's idle animation, its name in a white label over its head, brighter while the
// mouse is over it (as the game's name labels).
public class Npc extends StaticActor {
    // The placeholder look: the Marauder standing.
    private static final String SHEET = "poe/marauder/marauder_idle_unarmed";
    // A click this close to the feet counts as a click on the NPC, as does one on its body
    // (HALF_WIDTH either side, from the feet up to its head) or on its name label.
    public static final double CLICK_RADIUS = 45;
    private static final double HALF_WIDTH = 34;
    private static final int LABEL_SIZE = UiText.TEXT_SIZE;
    private static final int LABEL_PAD_X = 8;
    private static final int LABEL_PAD_Y = 0;
    // The placeholder is the player's own model: a warm brown tint (instead of the zone's
    // light) tells the NPC apart from the player standing next to it.
    private static final Color PLACEHOLDER_TINT = new Color(70, 48, 24, 120);
    // Room between the head and the label's bottom.
    private static final int LABEL_GAP = 8;
    private static final Color LABEL_TEXT = new Color(225, 225, 225);
    private static final Color LABEL_TEXT_HOVER = Color.WHITE;
    // A see-through dark plate hugging the name, as the game's labels in town.
    private static final Color LABEL_BACK = new Color(0, 0, 0, 140);
    private static final Color LABEL_BACK_HOVER = new Color(40, 40, 48, 200);
    private static final Color LABEL_RIM_HOVER = new Color(255, 255, 255, 200);

    private final String id;
    private final String name;
    private final double feetX;
    private final double feetY;
    private ActorSprite sprite;
    // The label in both looks, drawn once.
    private BufferedImage label;
    private BufferedImage labelHovered;
    private int headHeight = 110;

    public Npc(String id, double feetX, double feetY) {
        this.id = id;
        this.name = NpcTalk.get().nameOf(id);
        this.feetX = feetX;
        this.feetY = feetY;
        moveTo((int) Math.round(feetX), (int) Math.round(feetY));
    }

    // Loads its picture (tinted, see PLACEHOLDER_TINT), and draws its name label.
    public void load() {
        sprite = new ActorSprite(SHEET, PLACEHOLDER_TINT);
        sprite.setFacing(Facing.DOWN);
        headHeight = sprite.getTallestHeadHeight();
        label = drawLabel(false);
        labelHovered = drawLabel(true);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getFeetX() {
        return feetX;
    }

    public double getFeetY() {
        return feetY;
    }

    public void update() {
        if (sprite != null) {
            sprite.update();
        }
    }

    // True if a world point is on the NPC: near its feet, on its body or on its label.
    public boolean isUnder(double worldX, double worldY) {
        if (Math.hypot(worldX - feetX, worldY - feetY) <= CLICK_RADIUS) {
            return true;
        }
        if (Math.abs(worldX - feetX) <= HALF_WIDTH && worldY <= feetY && worldY >= feetY - headHeight) {
            return true;
        }
        return label != null && labelBounds().contains(worldX, worldY);
    }

    // The name label in world pixels.
    public Rectangle labelBounds() {
        int width = label == null ? 0 : label.getWidth();
        int height = label == null ? 0 : label.getHeight();
        return new Rectangle((int) Math.round(feetX) - width / 2, (int) Math.round(feetY) - headHeight - LABEL_GAP - height,
                width, height);
    }

    @Override
    public int getDepth() {
        return (int) Math.round(feetY);
    }

    @Override
    public void draw(Canvas canvas) {
        if (sprite != null) {
            sprite.draw(canvas, (int) Math.round(feetX), (int) Math.round(feetY));
        }
    }

    // The name over its head (world pixels: the camera is applied), after every actor so no
    // one covers it.
    public void drawLabel(Canvas canvas, boolean hovered) {
        if (label == null) {
            return;
        }
        Rectangle box = labelBounds();
        canvas.drawImage(hovered ? labelHovered : label, box.x, box.y);
    }

    private BufferedImage drawLabel(boolean hovered) {
        int width = UiText.width(name) + 2 * LABEL_PAD_X;
        int height = UiText.LINE_HEIGHT + 2 * LABEL_PAD_Y;
        BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        canvas.drawRectangle(0, 0, width, height, hovered ? LABEL_BACK_HOVER : LABEL_BACK);
        if (hovered) {
            canvas.drawRectangleOutline(0, 0, width, height, 1, LABEL_RIM_HOVER);
        }
        canvas.setFontSize(LABEL_SIZE);
        UiText.drawShadowed(canvas, name, LABEL_PAD_X, LABEL_PAD_Y + UiText.baseline(0),
                hovered ? LABEL_TEXT_HOVER : LABEL_TEXT);
        graphics.dispose();
        return picture;
    }
}
