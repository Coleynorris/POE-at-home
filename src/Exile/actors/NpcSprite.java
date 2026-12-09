package Exile.actors;

import Engine.Animation;
import Engine.Canvas;
import Engine.Facing;
import Engine.ImageLoader;
import Engine.SpriteSheet;

import java.awt.*;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

// A town NPC's idle loop from its own sheet (resources/poe/npc/<name>_idle: the game's model
// rendered like the monsters' sheets, 8 rows in Facing order, DOWN first). The sheets are
// long (Nessa's whole 32 s idle is 159 frames wide): only the row of the facing the NPC
// stands in is read from the file, the other seven never take memory.
// Rows are loaded once and shared; each sprite keeps its own place in the loop.
public class NpcSprite {
    private static final String FOLDER = "poe/npc/";
    private static final ConcurrentHashMap<String, SpriteSheet> ROWS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Properties> SETTINGS = new ConcurrentHashMap<>();
    // Alpha from which a pixel counts as part of the body (as ActorSprite).
    private static final int OPAQUE = 128;

    private final Animation animation;
    private final SpriteSheet row;
    private final int frameWidth;
    private final int frameHeight;
    private final int anchorX;
    private final int anchorY;
    private final int frameCount;
    private final int updatesPerFrame;
    private final Facing facing;
    // getTallestHeadHeight's answer (-1: not measured yet).
    private int tallestHeadHeight = -1;
    // How far the body reaches left and right of the feet in any frame (-1: not measured yet).
    private int reachLeft = -1;
    private int reachRight = -1;

    // The sheet of an NPC: the last part of its id (T:npcs Id), in lower case, e.g.
    // Metadata/NPC/Act1/Nessa -> poe/npc/nessa_idle.
    public static String pathFor(String npcId) {
        String name = npcId.substring(npcId.lastIndexOf('/') + 1).toLowerCase(java.util.Locale.ROOT);
        return FOLDER + name + "_idle";
    }

    // True if the NPC has its own sheet (the Dying Exile has none).
    public static boolean exists(String path) {
        return NpcSprite.class.getClassLoader().getResource(path + ".properties") != null;
    }

    // Reads the sheet's settings (frame size, count, feet, speed).
    public static Properties settingsOf(String path) {
        return SETTINGS.computeIfAbsent(path, key -> ActorSprite.loadSettings(key + ".properties"));
    }

    public NpcSprite(String path, Facing facing) {
        this.facing = facing;
        Properties settings = settingsOf(path);
        frameWidth = ActorSprite.number(settings, "frameWidth");
        frameHeight = ActorSprite.number(settings, "frameHeight");
        frameCount = ActorSprite.number(settings, "frameCount");
        anchorX = ActorSprite.number(settings, "anchorX");
        anchorY = ActorSprite.number(settings, "anchorY");
        updatesPerFrame = ActorSprite.number(settings, "updatesPerFrame");
        row = ROWS.computeIfAbsent(path + "#" + facing, key -> new SpriteSheet(ImageLoader.loadRegion(path + ".png",
                new Rectangle(0, facing.ordinal() * frameHeight, frameWidth * frameCount, frameHeight)),
                frameWidth, frameHeight));
        animation = new Animation(row, 0, frameCount, updatesPerFrame);
        animation.setLooping(Boolean.parseBoolean(settings.getProperty("looping", "true")));
    }

    public void update() {
        animation.update();
    }

    // The way the drawn row of the sheet faces.
    public Facing getFacing() {
        return facing;
    }

    public void draw(Canvas canvas, int feetX, int feetY) {
        animation.draw(canvas, feetX - anchorX, feetY - anchorY);
    }

    // How far above the feet the top of the tallest frame of the loop is: one height for the
    // whole loop, so the name label over the head stays still. Measured once.
    public int getTallestHeadHeight() {
        if (tallestHeadHeight < 0) {
            int top = frameHeight;
            for (int column = 0; column < frameCount; column++) {
                top = Math.min(top, row.getTopRow(column, 0, OPAQUE));
            }
            tallestHeadHeight = anchorY - top;
        }
        return tallestHeadHeight;
    }

    // Pixels the body reaches left of the feet (an arm held out, a leg set wide), in the
    // widest frame of the loop: the click area follows the drawn figure. Measured once.
    public int getReachLeft() {
        measureReach();
        return reachLeft;
    }

    // The same to the right of the feet.
    public int getReachRight() {
        measureReach();
        return reachRight;
    }

    private void measureReach() {
        if (reachLeft >= 0) {
            return;
        }
        int left = anchorX;
        int right = anchorX;
        for (int column = 0; column < frameCount; column++) {
            int[] sides = row.getOpaqueSides(column, 0, OPAQUE);
            if (sides != null) {
                left = Math.min(left, sides[0]);
                right = Math.max(right, sides[1]);
            }
        }
        reachLeft = anchorX - left;
        reachRight = right - anchorX;
    }

    // Starts the loop from this frame (wrapped into the loop's length).
    public void startAt(int frame) {
        animation.startAt(frame);
    }

    // The frame of the loop on screen now (0 = the first).
    public int getCurrentFrame() {
        return animation.getCurrentFrame();
    }

    public int getFrameCount() {
        return frameCount;
    }

    public int getUpdatesPerFrame() {
        return updatesPerFrame;
    }

    public int getFrameWidth() {
        return frameWidth;
    }

    public int getFrameHeight() {
        return frameHeight;
    }

    public int getAnchorX() {
        return anchorX;
    }

    public int getAnchorY() {
        return anchorY;
    }
}
