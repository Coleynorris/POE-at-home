package Exile;

import Engine.Canvas;
import Engine.ImageLoader;
import Engine.StaticActor;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Something in a zone that holds items: a barrel, broken by a hit, or a chest, opened by a
// click. Its id and name are the game's (T:chests). A barrel blocks the way while it stands;
// a chest always does. Each instance of a zone has its own (AreaInstance), so a broken barrel
// or an open chest stays that way when the player comes back.
public class Container extends StaticActor {
    // STASH: the town's stash chest (D10): it never opens or drops anything; a click opens the
    // stash window (ZoneScene), whose items the game keeps (Stash).
    public enum Kind { BARREL, CHEST, STASH }

    public enum State { INTACT, BROKEN, CLOSED, OPEN }

    // T:chests r8 and r39.
    public static final String BARREL_ID = "Metadata/Chests/Barrel1old";
    public static final String LARGE_CHEST_ID = "Metadata/Chests/CopperChestEpic3";
    // The town stash is not a row of T:chests (its "Stash" rows r193-195 are Victario's Act 3
    // quest chests): the project's own id.
    public static final String STASH_ID = "Stash";
    // A barrel drops one item this often (spec 023; the game's chance is not in its tables:
    // unverified, W:Barrel only says "sometimes").
    public static final double BARREL_DROP_CHANCE = 0.15;
    // Any hit breaks a barrel (W:Barrel: one hit).
    private static final double BARREL_LIFE = 1;
    // The barrel's pictures (cut from the rendered frames, 80 px per metre like the beach
    // objects), the pixel of each on the barrel's ground point, and the ground it covers
    // standing (about the 0.6 m width of the model).
    private static final String BARREL_ART = "poe/doodads/beach/";
    private static final int[] BARREL_ANCHOR = {43, 62};
    private static final int[] BROKEN_BARREL_ANCHOR = {193, 97};
    private static final int BARREL_FOOT_Y = -4;
    private static final int BARREL_FOOT_RADIUS_X = 24;
    private static final int BARREL_FOOT_RADIUS_Y = 14;
    private static final java.util.Map<Color, BufferedImage[]> BARREL_PICTURES = new java.util.HashMap<>();
    // The Large Chest's placeholder picture (world pixels) and the ground it covers.
    private static final int CHEST_WIDTH = 132;
    private static final int CHEST_BODY = 62;
    private static final int CHEST_LID = 30;
    private static final int CHEST_FOOT_RADIUS_X = 58;
    private static final int CHEST_FOOT_RADIUS_Y = 26;
    private static final Color WOOD = new Color(104, 64, 30);
    private static final Color WOOD_DARK = new Color(62, 36, 16);
    private static final Color COPPER = new Color(184, 115, 51);
    private static final Color COPPER_DARK = new Color(112, 64, 28);
    private static final Color INSIDE = new Color(20, 12, 6);
    // The name label while the mouse is over a closed chest, as the NPCs' labels (D02).
    private static final int LABEL_PAD_X = 8;
    private static final int LABEL_GAP = 8;
    private static final Color LABEL_BACK = new Color(40, 40, 48, 200);
    private static final Color LABEL_RIM = new Color(255, 255, 255, 200);

    private final Kind kind;
    private final String id;
    private final String name;
    private final int groundX;
    private final int groundY;
    private final int footX;
    private final int footY;
    private final int footRadiusX;
    private final int footRadiusY;
    // The pictures before and after (standing / broken, closed / open), each with the pixel
    // that sits on the ground position.
    private final BufferedImage[] pictures;
    private final int[][] anchors;
    // Items it always drops, and the chance of one random item more.
    private final List<GemType> gems;
    private final double randomDropChance;
    private State state;
    private double life;
    private int hitsTaken;
    private int itemsDropped;
    private BufferedImage label;
    // The stash's brighter picture while the mouse is over it (null for the others).
    private BufferedImage hovered;
    private boolean mouseOver;

    private Container(Kind kind, String id, String name, int groundX, int groundY, BufferedImage[] pictures,
                      int[][] anchors, int footX, int footY, int footRadiusX, int footRadiusY, List<GemType> gems,
                      double randomDropChance) {
        this.kind = kind;
        this.id = id;
        this.name = name;
        this.groundX = groundX;
        this.groundY = groundY;
        this.pictures = pictures;
        this.anchors = anchors;
        this.footX = groundX + footX;
        this.footY = groundY + footY;
        this.footRadiusX = Math.max(1, footRadiusX);
        this.footRadiusY = Math.max(1, footRadiusY);
        this.gems = gems;
        this.randomDropChance = randomDropChance;
        state = kind == Kind.BARREL ? State.INTACT : State.CLOSED;
        life = BARREL_LIFE;
        place();
    }

    // A barrel (T:chests r8 Barrel1old, "Barrel") standing where the map's barrel sprite lies.
    // Its pictures are the game's own barrel (model Art/Models/Chests/Barrels/Barrel1old, the
    // skinned mesh rendered facing down with make_sprites.py): the first frame of its "open"
    // animation standing, the last one its planks scattered on the ground.
    public static Container barrel(int groundX, int groundY, Color ambient) {
        BufferedImage[] pictures = barrelPictures(ambient);
        return new Container(Kind.BARREL, BARREL_ID, "Barrel", groundX, groundY, pictures,
                new int[][]{BARREL_ANCHOR, BROKEN_BARREL_ANCHOR}, 0, BARREL_FOOT_Y, BARREL_FOOT_RADIUS_X,
                BARREL_FOOT_RADIUS_Y, List.of(), BARREL_DROP_CHANCE);
    }

    // Loaded once per zone light: every barrel shares them.
    private static synchronized BufferedImage[] barrelPictures(Color ambient) {
        return BARREL_PICTURES.computeIfAbsent(ambient == null ? Color.WHITE : ambient, light -> {
            BufferedImage standing = ImageLoader.load(BARREL_ART + "barrel1old_intact.png");
            BufferedImage broken = ImageLoader.load(BARREL_ART + "barrel1old_broken.png");
            return ambient == null ? new BufferedImage[]{standing, broken}
                    : new BufferedImage[]{ImageLoader.tint(standing, ambient), ImageLoader.tint(broken, ambient)};
        });
    }

    // A chest of the map's settings, by its T:chests id. Only the Large Chest so far: it holds
    // the Marauder's first support gem, Ruthless Support (T:characters r0 StartSupportGem).
    public static Container chest(String id, int groundX, int groundY, Color ambient) {
        if (!id.equals(LARGE_CHEST_ID)) {
            throw new IllegalArgumentException("Unknown chest: " + id);
        }
        BufferedImage closed = chestPicture(false);
        BufferedImage open = chestPicture(true);
        if (ambient != null) {
            closed = ImageLoader.tint(closed, ambient);
            open = ImageLoader.tint(open, ambient);
        }
        int anchorY = CHEST_LID + CHEST_BODY;
        Container chest = new Container(Kind.CHEST, id, "Large Chest", groundX, groundY, new BufferedImage[]{closed, open},
                new int[][]{{CHEST_WIDTH / 2, anchorY}, {CHEST_WIDTH / 2, anchorY}}, 0, -CHEST_FOOT_RADIUS_Y / 2,
                CHEST_FOOT_RADIUS_X, CHEST_FOOT_RADIUS_Y, List.of(GemType.RUTHLESS), 0);
        chest.label = drawLabel(chest.name);
        return chest;
    }

    // The town's stash at its map mark ("stash", Lioneye's Watch): the Large Chest's closed
    // picture (no stash model has been rendered: which one the game uses is unverified), named
    // "Stash" on hover like the other chests. It stays closed, so it stays clickable; while the
    // mouse is over it the zone draws it brighter (hoveredPicture).
    public static Container stash(int groundX, int groundY, Color ambient) {
        BufferedImage closed = chestPicture(false);
        if (ambient != null) {
            closed = ImageLoader.tint(closed, ambient);
        }
        int anchorY = CHEST_LID + CHEST_BODY;
        int[] anchor = {CHEST_WIDTH / 2, anchorY};
        Container stash = new Container(Kind.STASH, STASH_ID, "Stash", groundX, groundY,
                new BufferedImage[]{closed, closed}, new int[][]{anchor, anchor}, 0, -CHEST_FOOT_RADIUS_Y / 2,
                CHEST_FOOT_RADIUS_X, CHEST_FOOT_RADIUS_Y, List.of(), 0);
        stash.label = drawLabel(stash.name);
        stash.hovered = brighter(closed);
        return stash;
    }

    // The picture with its colours lifted (the hovered stash), its see-through parts kept.
    // One RescaleOp on a plain ARGB copy (colours x 1.3 + 12, alpha unchanged).
    private static BufferedImage brighter(BufferedImage picture) {
        BufferedImage copy = new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = copy.createGraphics();
        graphics.drawImage(picture, 0, 0, null);
        graphics.dispose();
        java.awt.image.RescaleOp lift = new java.awt.image.RescaleOp(new float[]{1.3f, 1.3f, 1.3f, 1f},
                new float[]{12f, 12f, 12f, 0f}, null);
        BufferedImage bright = lift.filter(copy, null);
        BufferedImage result = ImageLoader.createCompatibleImage(picture.getWidth(), picture.getHeight(),
                Transparency.TRANSLUCENT);
        Graphics2D target = result.createGraphics();
        target.drawImage(bright, 0, 0, null);
        target.dispose();
        return result;
    }

    // Placeholder chest: a wooden box with copper bands, its lid shut or thrown open.
    private static BufferedImage chestPicture(boolean open) {
        int height = CHEST_LID + CHEST_BODY;
        BufferedImage picture = ImageLoader.createCompatibleImage(CHEST_WIDTH, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = picture.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int bodyTop = CHEST_LID;
        if (open) {
            // The lid stands up behind the box, the dark inside shows over the front.
            graphics.setColor(WOOD_DARK);
            graphics.fillRect(6, 0, CHEST_WIDTH - 12, CHEST_LID + 6);
            graphics.setColor(COPPER_DARK);
            graphics.fillRect(6, 0, CHEST_WIDTH - 12, 5);
            graphics.fillRect(22, 0, 8, CHEST_LID + 6);
            graphics.fillRect(CHEST_WIDTH - 30, 0, 8, CHEST_LID + 6);
            graphics.setColor(INSIDE);
            graphics.fillRect(4, bodyTop, CHEST_WIDTH - 8, 14);
        } else {
            // The rounded lid on top of the box.
            graphics.setColor(WOOD);
            graphics.fillRoundRect(2, 4, CHEST_WIDTH - 4, CHEST_LID + 14, 30, 26);
            graphics.setColor(COPPER);
            graphics.fillRect(22, 6, 8, CHEST_LID);
            graphics.fillRect(CHEST_WIDTH - 30, 6, 8, CHEST_LID);
            graphics.setColor(COPPER_DARK);
            graphics.drawRoundRect(2, 4, CHEST_WIDTH - 5, CHEST_LID + 14, 30, 26);
        }
        int frontTop = bodyTop + (open ? 14 : 8);
        graphics.setColor(WOOD);
        graphics.fillRect(2, frontTop, CHEST_WIDTH - 4, height - frontTop - 2);
        graphics.setColor(WOOD_DARK);
        for (int plank = frontTop + 16; plank < height - 4; plank += 16) {
            graphics.drawLine(4, plank, CHEST_WIDTH - 5, plank);
        }
        graphics.setColor(COPPER);
        graphics.fillRect(2, frontTop, CHEST_WIDTH - 4, 6);
        graphics.fillRect(2, height - 8, CHEST_WIDTH - 4, 6);
        graphics.fillRect(22, frontTop, 8, height - frontTop - 2);
        graphics.fillRect(CHEST_WIDTH - 30, frontTop, 8, height - frontTop - 2);
        // The lock plate in the middle.
        graphics.fillRect(CHEST_WIDTH / 2 - 10, frontTop + 2, 20, 22);
        graphics.setColor(INSIDE);
        graphics.fillOval(CHEST_WIDTH / 2 - 3, frontTop + 9, 6, 8);
        graphics.setColor(COPPER_DARK);
        graphics.drawRect(2, frontTop, CHEST_WIDTH - 5, height - frontTop - 3);
        graphics.dispose();
        return picture;
    }

    private static BufferedImage drawLabel(String text) {
        int width = UiText.width(text) + 2 * LABEL_PAD_X;
        int height = UiText.LINE_HEIGHT;
        BufferedImage picture = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = UiPanel.prepare(picture);
        Canvas canvas = new Canvas(graphics);
        canvas.drawRectangle(0, 0, width, height, LABEL_BACK);
        canvas.drawRectangleOutline(0, 0, width, height, 1, LABEL_RIM);
        canvas.setFontSize(UiText.TEXT_SIZE);
        UiText.drawShadowed(canvas, text, LABEL_PAD_X, UiText.baseline(0), Color.WHITE);
        graphics.dispose();
        return picture;
    }

    // Puts the picture of the current state on its ground position.
    private void place() {
        int index = state == State.INTACT || state == State.CLOSED ? 0 : 1;
        moveTo(groundX - anchors[index][0], groundY - anchors[index][1]);
        setDimensions(pictures[index].getWidth(), pictures[index].getHeight());
    }

    private BufferedImage picture() {
        return pictures[state == State.INTACT || state == State.CLOSED ? 0 : 1];
    }

    // A hit on a standing barrel: it loses life and breaks at none (any hit breaks it). True
    // if it broke now. A chest or a broken barrel takes no hits.
    public boolean takeHit(double damage) {
        if (state != State.INTACT || damage <= 0) {
            return false;
        }
        hitsTaken++;
        // Even the weakest hit takes all of its life.
        life -= Math.max(damage, BARREL_LIFE);
        if (life > 0) {
            return false;
        }
        state = State.BROKEN;
        place();
        return true;
    }

    // Opens a closed chest. True if it opened now (an open chest stays as it is).
    public boolean open() {
        if (state != State.CLOSED) {
            return false;
        }
        state = State.OPEN;
        place();
        return true;
    }

    // The items it lets fall as it breaks or opens: its fixed ones, and maybe a random one.
    public List<Item> rollDrops(ItemGenerator generator, Random random) {
        List<Item> items = new ArrayList<>();
        for (GemType gem : gems) {
            items.add(ItemGenerator.gem(gem));
        }
        if (randomDropChance > 0 && random.nextDouble() < randomDropChance) {
            items.add(generator.random());
        }
        itemsDropped += items.size();
        return items;
    }

    // True while it stands in the way: a standing barrel, any chest.
    public boolean isSolid() {
        return state != State.BROKEN;
    }

    // True if a body of this radius at (worldX, worldY) would be inside it.
    public boolean blocks(double worldX, double worldY, double radius) {
        if (!isSolid()) {
            return false;
        }
        double dx = (worldX - footX) / (footRadiusX + radius);
        double dy = (worldY - footY) / (footRadiusY + radius);
        return dx * dx + dy * dy < 1;
    }

    // Distance from a point to the edge of the ground it covers (0 inside).
    public double edgeDistance(double worldX, double worldY) {
        double dx = worldX - footX;
        double dy = worldY - footY;
        double distance = Math.hypot(dx, dy);
        if (distance == 0) {
            return 0;
        }
        double cos = dx / distance;
        double sin = dy / distance;
        double edge = footRadiusX * footRadiusY / Math.hypot(footRadiusY * cos, footRadiusX * sin);
        return Math.max(0, distance - edge);
    }

    // True while a click on it does something: a standing barrel (attacked), a closed chest.
    public boolean isClickable() {
        return state == State.INTACT || state == State.CLOSED;
    }

    // True if a world point is on it: its picture or the ground it covers.
    public boolean isUnder(double worldX, double worldY) {
        return isClickable() && (getBounds().contains(worldX, worldY) || edgeDistance(worldX, worldY) == 0
                || label != null && labelBounds().contains(worldX, worldY));
    }

    // Lying flat (a broken barrel): drawn under the characters.
    public boolean isFlat() {
        return state == State.BROKEN;
    }

    @Override
    public int getDepth() {
        return footY;
    }

    @Override
    public void draw(Canvas canvas) {
        canvas.drawImage(mouseOver && hovered != null ? hovered : picture(), x, y);
    }

    // The mouse is over it now (the stash lights up; set by the zone before drawing).
    public void setMouseOver(boolean over) {
        mouseOver = over;
    }

    public boolean isLitUp() {
        return mouseOver && hovered != null;
    }

    // The name label over a chest (world pixels).
    public Rectangle labelBounds() {
        int width = label == null ? 0 : label.getWidth();
        int height = label == null ? 0 : label.getHeight();
        return new Rectangle(groundX - width / 2, y - LABEL_GAP - height, width, height);
    }

    // Its name while the mouse is over it (world pixels: the camera is applied). Chests only.
    public void drawLabel(Canvas canvas) {
        if (label != null && isClickable()) {
            Rectangle box = labelBounds();
            canvas.drawImage(label, box.x, box.y);
        }
    }

    public Kind getKind() {
        return kind;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public State getState() {
        return state;
    }

    public double getFootX() {
        return footX;
    }

    public double getFootY() {
        return footY;
    }

    public int getGroundX() {
        return groundX;
    }

    public int getGroundY() {
        return groundY;
    }

    // The bottom of the ground it covers (chest drops lie in front of it, below this).
    public double getFrontY() {
        return footY + footRadiusY;
    }

    public int getHitsTaken() {
        return hitsTaken;
    }

    public int getItemsDropped() {
        return itemsDropped;
    }
}
