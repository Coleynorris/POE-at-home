package Exile.actors;

import Exile.ui.UiPanel;
import Exile.ui.UiText;
import Engine.Canvas;
import Engine.Facing;
import Engine.ImageLoader;
import Engine.StaticActor;

import java.awt.*;
import java.awt.image.BufferedImage;

// A standing NPC (town people, the Dying Exile): it never moves or fights; a left click on it
// walks the player up to it and opens the talk window (NpcTalkPanel). Its id is the game's
// (T:npcs Id, e.g. Metadata/NPC/Act1/Tarkleigh). An NPC with its own sheet (NpcSprite: Nessa,
// Tarkleigh, Bestel, from the game's models) plays its idle loop facing the camera; the others
// are drawn with the Marauder's idle animation as a placeholder. Its name is in a white label
// over its head, brighter while the mouse is over it (as the game's name labels). A lying NPC
// (the Dying Exile) is the placeholder turned a quarter round; once dead it stays there,
// darker, with no label and no clicks.
public class Npc extends StaticActor {
    // The placeholder look: the Marauder standing.
    private static final String SHEET = CharacterClass.MARAUDER.getIdleSheet();
    // Town NPCs stand facing the camera.
    private static final Facing FACING = Facing.DOWN;
    // A click this close to the feet counts as a click on the NPC, as does one on its body
    // (from the feet up to its head, as wide as the drawn figure reaches either side; the
    // placeholder HALF_WIDTH either side) or on its name label.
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

    // A lying NPC (the Dying Exile): the placeholder turned a quarter round, its head to the
    // left; its label hangs this far above its feet, and a click within LYING_HALF_LENGTH
    // either side and LYING_HALF_THICKNESS above or below the feet is on it.
    private static final int LYING_LABEL_HEIGHT = 56;
    private static final double LYING_HALF_LENGTH = 60;
    private static final double LYING_HALF_THICKNESS = 34;
    // A dead NPC is drawn darker (a corpse on the sand).
    private static final Color DEAD_SHADE = new Color(0, 0, 0, 110);
    private static final Color BLOOD = new Color(110, 10, 8, 190);
    private static final Color BLOOD_DARK = new Color(70, 4, 4, 220);

    private final String id;
    private final String name;
    private final double feetX;
    private final double feetY;
    private final boolean lying;
    private boolean dead;
    // The placeholder (null once the NPC's own sheet is loaded), or its own idle loop.
    private ActorSprite sprite;
    private NpcSprite ownSprite;
    // The lying picture, drawn once, and where its corner goes from the feet.
    private BufferedImage lyingPicture;
    private BufferedImage deadPicture;
    private int lyingOffsetX;
    private int lyingOffsetY;
    // The label in both looks, drawn once.
    private BufferedImage label;
    private BufferedImage labelHovered;
    private int headHeight = 110;
    // How far the body reaches left and right of the feet (the click area's sides).
    private double reachLeft = HALF_WIDTH;
    private double reachRight = HALF_WIDTH;

    public Npc(String id, double feetX, double feetY) {
        this(id, feetX, feetY, false);
    }

    // lying: drawn lying on the ground instead of standing.
    public Npc(String id, double feetX, double feetY, boolean lying) {
        this.id = id;
        this.name = NpcTalk.get().nameOf(id);
        this.feetX = feetX;
        this.feetY = feetY;
        this.lying = lying;
        moveTo((int) Math.round(feetX), (int) Math.round(feetY));
    }

    // Loads its picture: its own sheet if it has one (a standing NPC), else the tinted
    // placeholder (see PLACEHOLDER_TINT); then draws its name label. Slow the first time a
    // sheet is read: call it while loading (the zone loads its NPCs on the loading thread).
    public void load() {
        String own = NpcSprite.pathFor(id);
        if (!lying && NpcSprite.exists(own)) {
            ownSprite = new NpcSprite(own, FACING);
            headHeight = ownSprite.getTallestHeadHeight();
            reachLeft = ownSprite.getReachLeft();
            reachRight = ownSprite.getReachRight();
            // Each NPC starts somewhere else in its loop (picked from its id, so always the
            // same place), so the town's people don't all breathe in step.
            ownSprite.startAt(Math.floorMod(id.hashCode(), ownSprite.getFrameCount()));
        } else {
            sprite = new ActorSprite(SHEET, PLACEHOLDER_TINT);
            sprite.setFacing(FACING);
            headHeight = sprite.getTallestHeadHeight();
        }
        if (lying) {
            drawLyingPictures();
        }
        label = drawLabel(false);
        labelHovered = drawLabel(true);
    }

    // The standing figure's first frame turned a quarter round (counter-clockwise: the head
    // goes left), so the body lies along the ground centred on the feet point.
    private void drawLyingPictures() {
        int width = sprite.getFrameWidth();
        int height = sprite.getFrameHeight();
        BufferedImage standing = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = standing.createGraphics();
        sprite.draw(new Canvas(graphics), sprite.getAnchorX(), sprite.getAnchorY());
        graphics.dispose();
        lyingPicture = ImageLoader.createCompatibleImage(height, width, Transparency.TRANSLUCENT);
        graphics = lyingPicture.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // (x, y) of the standing picture goes to (y, width - x).
        graphics.translate(0, width);
        graphics.rotate(-Math.PI / 2);
        graphics.drawImage(standing, 0, 0, null);
        graphics.dispose();
        deadPicture = ImageLoader.toCompatibleImage(lyingPicture);
        graphics = deadPicture.createGraphics();
        graphics.setComposite(AlphaComposite.SrcAtop);
        graphics.setColor(DEAD_SHADE);
        graphics.fillRect(0, 0, deadPicture.getWidth(), deadPicture.getHeight());
        // A blood stain on his chest, where the corpse bit him (about a third of the way from
        // the head to the feet).
        graphics.setComposite(AlphaComposite.SrcOver);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int chestX = sprite.getAnchorY() - headHeight * 2 / 3;
        int chestY = width - sprite.getAnchorX();
        graphics.setColor(BLOOD);
        graphics.fillOval(chestX - 20, chestY - 10, 40, 20);
        graphics.setColor(BLOOD_DARK);
        graphics.fillOval(chestX - 10, chestY - 5, 22, 11);
        graphics.dispose();
        // The body's middle (half way from the feet to the head) on the feet point.
        lyingOffsetX = -(sprite.getAnchorY() - headHeight / 2);
        lyingOffsetY = -(width - sprite.getAnchorX());
    }

    public boolean isLying() {
        return lying;
    }

    // The NPC is killed (the Dying Exile): it lies on, darker, with no label, and can no
    // longer be clicked.
    public void die() {
        dead = true;
    }

    public boolean isDead() {
        return dead;
    }

    // False once dead: a click or the mouse over it finds nothing.
    public boolean isClickable() {
        return !dead;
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

    // The way the figure faces as drawn (its own sheet's row, or the placeholder's).
    public Facing getFacing() {
        return ownSprite != null ? ownSprite.getFacing() : FACING;
    }

    public double getFeetY() {
        return feetY;
    }

    // True if it is drawn with the Marauder placeholder (no sheet of its own, or lying).
    public boolean usesPlaceholder() {
        return ownSprite == null;
    }

    // Its own idle loop, or null for the placeholder.
    public NpcSprite getOwnSprite() {
        return ownSprite;
    }

    // How far its click area reaches left and right of the feet, in pixels.
    public double getReachLeft() {
        return reachLeft;
    }

    public double getReachRight() {
        return reachRight;
    }

    // Feet to the top of its head (the tallest frame), in pixels.
    public int getHeadHeight() {
        return headHeight;
    }

    public void update() {
        if (ownSprite != null) {
            ownSprite.update();
        } else if (sprite != null) {
            sprite.update();
        }
    }

    // True if a world point is on the NPC: near its feet, on its body or on its label.
    public boolean isUnder(double worldX, double worldY) {
        if (dead) {
            return false;
        }
        if (Math.hypot(worldX - feetX, worldY - feetY) <= CLICK_RADIUS) {
            return true;
        }
        if (lying) {
            if (Math.abs(worldX - feetX) <= LYING_HALF_LENGTH && Math.abs(worldY - feetY) <= LYING_HALF_THICKNESS) {
                return true;
            }
        } else if (worldX >= feetX - reachLeft && worldX <= feetX + reachRight && worldY <= feetY
                && worldY >= feetY - headHeight) {
            return true;
        }
        return label != null && labelBounds().contains(worldX, worldY);
    }

    // The name label in world pixels.
    public Rectangle labelBounds() {
        int width = label == null ? 0 : label.getWidth();
        int height = label == null ? 0 : label.getHeight();
        int above = lying ? LYING_LABEL_HEIGHT : headHeight;
        return new Rectangle((int) Math.round(feetX) - width / 2, (int) Math.round(feetY) - above - LABEL_GAP - height,
                width, height);
    }

    @Override
    public int getDepth() {
        return (int) Math.round(feetY);
    }

    @Override
    public void draw(Canvas canvas) {
        if (lyingPicture != null) {
            canvas.drawImage(dead ? deadPicture : lyingPicture, (int) Math.round(feetX) + lyingOffsetX,
                    (int) Math.round(feetY) + lyingOffsetY);
        } else if (ownSprite != null) {
            ownSprite.draw(canvas, (int) Math.round(feetX), (int) Math.round(feetY));
        } else if (sprite != null) {
            sprite.draw(canvas, (int) Math.round(feetX), (int) Math.round(feetY));
        }
    }

    // The name over its head (world pixels: the camera is applied), after every actor so no
    // one covers it. A dead NPC has none.
    public void drawLabel(Canvas canvas, boolean hovered) {
        if (label == null || dead) {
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
