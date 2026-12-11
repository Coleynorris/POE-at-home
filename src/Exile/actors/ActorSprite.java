package Exile.actors;

import Engine.Canvas;
import Engine.DirectionalAnimation;
import Engine.Facing;
import Engine.SpriteSheet;

import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

// One animation of a character in 8 directions, loaded from a sprite sheet
// ("name.png") and its settings file ("name.properties") in the resources folder.
// It is drawn from the position of the character's feet, not from a corner.
// The picture is loaded once and shared: every monster of the same kind uses the same
// sheet, and only keeps its own place in the animation.
public class ActorSprite {
    private static final ConcurrentHashMap<String, SpriteSheet> SHEETS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Properties> SETTINGS = new ConcurrentHashMap<>();

    // Alpha from which a pixel counts as part of the body (soft edges don't).
    private static final int OPAQUE = 128;

    private final DirectionalAnimation animation;
    private final SpriteSheet sheet;
    // The sheet's path without extension (no tint), as given to the constructor.
    private final String path;
    // getTallestHeadHeight's answer (-1: not measured yet).
    private int tallestHeadHeight = -1;
    private final int frameWidth;
    private final int frameHeight;
    private final int anchorX;
    private final int anchorY;
    private final int frameCount;
    private final int updatesPerFrame;

    // path without extension, e.g. "poe/zombie/zombie_walk1"
    public ActorSprite(String path) {
        this(path, null);
    }

    // light: tint for the zone's ambient light, or null. Tinted sheets are shared too.
    public ActorSprite(String path, Color light) {
        this.path = path;
        Properties settings = SETTINGS.computeIfAbsent(path, key -> loadSettings(key + ".properties"));
        frameWidth = number(settings, "frameWidth");
        frameHeight = number(settings, "frameHeight");
        frameCount = number(settings, "frameCount");
        anchorX = number(settings, "anchorX");
        anchorY = number(settings, "anchorY");

        // A tinted sheet is made from the plain picture, which is then let go (only the
        // version the zone uses stays in memory).
        sheet = light == null
                ? SHEETS.computeIfAbsent(path, key -> new SpriteSheet(key + ".png", frameWidth, frameHeight))
                : SHEETS.computeIfAbsent(sheetKey(path, light),
                        key -> new SpriteSheet(path + ".png", frameWidth, frameHeight).tinted(light));
        updatesPerFrame = number(settings, "updatesPerFrame");
        animation = new DirectionalAnimation(sheet, 0, frameCount, updatesPerFrame);
        animation.setLooping(Boolean.parseBoolean(settings.getProperty("looping", "true")));
    }

    // Loads a sheet now (e.g. on a background thread before it is needed), so that making
    // an ActorSprite of it later is instant.
    public static void preload(String path, Color light) {
        new ActorSprite(path, light);
    }

    // The name a sheet is kept under: its path, plus the tint for a tinted one.
    public static String sheetKey(String path, Color light) {
        return light == null ? path : path + "@" + light.getRGB() + "/" + light.getAlpha();
    }

    // Lets go of sheets nobody needs any more (a dropped zone's monsters). Sprites made
    // from them keep their picture; making a new one loads the sheet again.
    public static void release(Collection<String> keys) {
        for (String key : keys) {
            SHEETS.remove(key);
        }
    }

    public static boolean isLoaded(String key) {
        return SHEETS.containsKey(key);
    }

    // Sheets in memory, plain or tinted.
    public static int countSheets(boolean tinted) {
        int count = 0;
        for (String key : SHEETS.keySet()) {
            count += key.contains("@") == tinted ? 1 : 0;
        }
        return count;
    }

    public void update() {
        animation.update();
    }

    public void draw(Canvas canvas, int feetX, int feetY) {
        animation.draw(canvas, feetX - anchorX, feetY - anchorY);
    }

    // One whole frame, picked by the caller, its feet at (feetX, feetY).
    public void drawFrame(Canvas canvas, Facing facing, int frame, int feetX, int feetY) {
        sheet.draw(canvas, frame, facing.ordinal(), feetX - anchorX, feetY - anchorY);
    }

    // One frame, picked by the caller, cut at the feet: what is below the ground line is not drawn
    // (a totem rising out of the sand or sinking into it).
    public void drawAboveFeet(Canvas canvas, Facing facing, int frame, int feetX, int feetY) {
        sheet.drawTop(canvas, frame, facing.ordinal(), feetX - anchorX, feetY - anchorY, anchorY);
    }

    // How far above the feet the top (highest mostly opaque row) of the tallest frame of
    // this animation is, in any direction: one height for the whole animation, so what is
    // drawn over a character's head stays still while it moves. Measured once.
    public int getTallestHeadHeight() {
        if (tallestHeadHeight < 0) {
            int top = frameHeight;
            for (int row = 0; row < Facing.values().length; row++) {
                for (int column = 0; column < frameCount; column++) {
                    top = Math.min(top, sheet.getTopRow(column, row, OPAQUE));
                }
            }
            tallestHeadHeight = anchorY - top;
        }
        return tallestHeadHeight;
    }

    // The highest and lowest mostly opaque rows of one frame (from the frame's top), as
    // {top, bottom}, or null if the frame is empty: how tall the drawn body is in that frame.
    public int[] getOpaqueRows(Facing facing, int frame) {
        int top = sheet.getTopRow(frame, facing.ordinal(), OPAQUE);
        if (top >= frameHeight) {
            return null;
        }
        for (int y = frameHeight - 1; y >= top; y--) {
            for (int x = 0; x < frameWidth; x++) {
                if (sheet.getAlpha(frame, facing.ordinal(), x, y) >= OPAQUE) {
                    return new int[]{top, y};
                }
            }
        }
        return null;
    }

    // The leftmost and rightmost mostly opaque columns of one frame (from the frame's left), as
    // {left, right}, or null if the frame is empty.
    public int[] getOpaqueSides(Facing facing, int frame) {
        return sheet.getOpaqueSides(frame, facing.ordinal(), OPAQUE);
    }

    // True if the pixel (x, y) of a frame (from the frame's top left) is part of the body.
    public boolean isOpaque(Facing facing, int frame, int x, int y) {
        return sheet.getAlpha(frame, facing.ordinal(), x, y) >= OPAQUE;
    }

    public void setFacing(Facing facing) {
        animation.setFacing(facing);
    }

    // How tall what the current frame shows is (its lowest to its highest mostly opaque row),
    // in sprite pixels: the character's height on screen, feet to top of head.
    public int getShownHeight() {
        int[] rows = sheet.getOpaqueRows(animation.getCurrentFrame(), animation.getFacing().ordinal(), OPAQUE);
        return rows == null ? 0 : rows[1] - rows[0] + 1;
    }

    public void reset() {
        animation.reset();
    }

    public boolean isFinished() {
        return animation.isFinished();
    }

    public int getCurrentFrame() {
        return animation.getCurrentFrame();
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

    // Updates the whole animation takes to play once.
    public int getDuration() {
        return frameCount * updatesPerFrame;
    }

    public int getFrameCount() {
        return frameCount;
    }

    // The sheet this sprite was made from (its path without extension, without the tint).
    public String getPath() {
        return path;
    }

    public static Properties loadSettings(String path) {
        try (InputStream stream = ActorSprite.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) {
                throw new RuntimeException("Sprite settings not found in resources: " + path);
            }
            Properties settings = new Properties();
            settings.load(stream);
            return settings;
        } catch (IOException e) {
            throw new RuntimeException("Unable to load sprite settings: " + path, e);
        }
    }

    public static int number(Properties settings, String key) {
        String value = settings.getProperty(key);
        if (value == null) {
            throw new RuntimeException("Missing sprite setting: " + key);
        }
        return Integer.parseInt(value.trim());
    }
}
