package Exile.world;

import Exile.GameFiles;
import Engine.Camera;
import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// The light of a zone's torches (Lioneye's Watch's towntorch2 pieces). The game's flame is a
// particle effect (Metadata/Particles/enviro_effects/torches/encam_torch.pet) and its light a
// dynamic light; neither is reproduced. Instead:
// - the ground round each torch is painted lit, warm and fading with distance (Terrain, once
//   per ground piece), and the objects near a torch are lit the same way when they load
//   (ZoneObjects), so nothing is added to each frame;
// - a small bright glow is drawn where each flame burns (drawFlames, after the characters).
// Set by the map's "torchLight=red,green,blue,strength,radius". The colour and strength are read
// from the frames of the real town (lit flagstones round the torches), not from a table.
public final class TorchLight {
    // The lit ground is an ellipse this much flatter than wide: the ground seen from the camera's angle.
    private static final double GROUND_SQUASH = 0.7;
    // How much brighter a surface gets in the middle of the light, per unit of strength: the
    // torch's colour times this is added to its own brightness (so dark stones turn orange
    // and keep their texture).
    private static final double GAIN = 3.0;
    // The flame's glow: radius in pixels, and its colours from the middle out.
    private static final int FLAME_RADIUS = 30;
    private static final Color[] FLAME = {new Color(255, 236, 170, 240), new Color(255, 160, 50, 170),
            new Color(255, 110, 20, 0)};

    // Sprites whose name starts with this are torches (maps/<zone>.objects).
    static final String TORCH_PREFIX = "towntorch";
    // An object's torch light is rounded to steps of this much and kept under this.
    private static final double OBJECT_LIGHT_STEP = 0.1;
    private static final double MAX_OBJECT_LIGHT = 0.3;
    // The torch head's middle, this far below the top of its picture (towntorch2's iron cage).
    private static final int FLAME_BELOW_TOP = 12;
    // One per map (Optional.empty: the map has no torch light), shared by its ground and objects.
    private static final ConcurrentHashMap<String, Optional<TorchLight>> LOADED = new ConcurrentHashMap<>();

    // A torch's ground point and the point its flame burns at (world pixels); fire: a camp fire on
    // the ground, whose flames rise from that point (fireFrames) over the glow.
    public record Torch(int groundX, int groundY, int flameX, int flameY, boolean fire) {
    }

    // A camp fire's flames: a few frames shown in turn so it flickers, each FIRE_WIDTH x FIRE_HEIGHT,
    // the base of the flames at the bottom middle. About half a body tall (the player is 107 px), as
    // the fire at the foot of the Strand's ramp in the real screenshot (doorway_twilightstrand_to_town.png).
    private static final int FIRE_WIDTH = 56;
    private static final int FIRE_HEIGHT = 72;
    private static final int FIRE_FRAMES = 4;
    private static final long FIRE_FRAME_NANOS = 110_000_000L;

    private final List<Torch> torches;
    private final double[] colour;
    private final double strength;
    private final int radius;
    private final BufferedImage flame;
    private final BufferedImage[] fireFrames;

    private TorchLight(List<Torch> torches, double[] colour, double strength, int radius) {
        this.torches = torches;
        this.colour = colour;
        this.strength = strength;
        this.radius = radius;
        flame = glow();
        fireFrames = new BufferedImage[FIRE_FRAMES];
        for (int i = 0; i < FIRE_FRAMES; i++) {
            fireFrames[i] = fireFrame(i);
        }
    }

    // The zone's torch light, or null when the map has no "torchLight" setting or no torch.
    // Read from the map's settings and the torch lines of its objects file, so the ground
    // (Terrain) and the objects (ZoneObjects) can each ask for it.
    public static TorchLight load(ZoneMap map) {
        return LOADED.computeIfAbsent(map.getName(), name -> Optional.ofNullable(read(map))).orElse(null);
    }

    static void release(String mapName) {
        LOADED.remove(mapName);
    }

    private static TorchLight read(ZoneMap map) {
        String value = map.getSettings().getProperty("torchLight");
        if (value == null || value.isBlank()) {
            return null;
        }
        List<Torch> torches = new ArrayList<>();
        String set = map.getSettings().getProperty("objectSet");
        String placements = "maps/" + map.getName() + ".objects";
        if (set != null && GameFiles.exists(placements)) {
            Map<String, String[]> sprites = torchSprites(set);
            Map<String, Integer> widths = new HashMap<>();
            for (String line : GameFiles.readLines(placements)) {
                if (!line.startsWith(TORCH_PREFIX)) {
                    continue;
                }
                String[] fields = line.split(";");
                int width = widths.computeIfAbsent(fields[0], n -> ImageLoader.load(set + "/" + n + ".png").getWidth());
                torches.add(torch(Integer.parseInt(fields[1]), Integer.parseInt(fields[2]), sprites.get(fields[0]), width));
            }
        }
        // The flames by the exits (exitTorch): on a post of the gateway or on the ground, with no
        // pole of their own.
        for (ZoneMap.Exit exit : map.getExits()) {
            for (ZoneMap.Flame flame : exit.getFlames()) {
                torches.add(new Torch(flame.groundX(), flame.groundY(), flame.flameX(), flame.flameY(), flame.fire()));
            }
        }
        if (torches.isEmpty()) {
            return null;
        }
        String[] parts = value.split(",");
        double[] colour = {Integer.parseInt(parts[0].trim()) / 255.0, Integer.parseInt(parts[1].trim()) / 255.0,
                Integer.parseInt(parts[2].trim()) / 255.0};
        return new TorchLight(java.util.Collections.unmodifiableList(torches), colour,
                Double.parseDouble(parts[3].trim()), Integer.parseInt(parts[4].trim()));
    }

    // The torch sprites of an object set's sprites.txt, by name.
    private static Map<String, String[]> torchSprites(String set) {
        Map<String, String[]> sprites = new HashMap<>();
        for (String line : GameFiles.readLines(set + "/sprites.txt")) {
            if (line.startsWith(TORCH_PREFIX)) {
                String[] fields = line.split(";");
                sprites.put(fields[0], fields);
            }
        }
        return sprites;
    }

    // A torch standing at (x, y): its flame burns in the head at the top of its picture.
    private static Torch torch(int x, int y, String[] sprite, int width) {
        int left = x - Integer.parseInt(sprite[1]);
        int top = y - Integer.parseInt(sprite[2]);
        return new Torch(x, y, left + width / 2, top + FLAME_BELOW_TOP, false);
    }

    // The light on an object whose footprint is at (x, y): rounded to steps of OBJECT_LIGHT_STEP
    // (so pieces close together share one lit copy of their picture) and kept under
    // MAX_OBJECT_LIGHT (so a post right beside a torch isn't burnt white).
    public double objectAmountAt(double x, double y) {
        return Math.round(Math.min(amountAt(x, y), MAX_OBJECT_LIGHT) / OBJECT_LIGHT_STEP) * OBJECT_LIGHT_STEP;
    }

    // A picture lying on the ground, its top left corner at (left, top) in the world, lit pixel by
    // pixel like the ground under it (a new picture; the same one when no light reaches it).
    public BufferedImage litOnGround(BufferedImage picture, int left, int top) {
        int width = picture.getWidth();
        int height = picture.getHeight();
        if (amountAt(left + width / 2.0, top + height / 2.0) <= 0 && !reaches(left, top, width, height)) {
            return picture;
        }
        int[] pixels = picture.getRGB(0, 0, width, height, null, 0, width);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = pixels[y * width + x];
                if ((argb >>> 24) == 0) {
                    continue;
                }
                double amount = amountAt(left + x, top + y);
                if (amount > 0) {
                    int red = (int) lit((argb >> 16) & 255, 0, amount);
                    int green = (int) lit((argb >> 8) & 255, 1, amount);
                    int blue = (int) lit(argb & 255, 2, amount);
                    pixels[y * width + x] = (argb & 0xFF000000) | (red << 16) | (green << 8) | blue;
                }
            }
        }
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, width, height, pixels, 0, width);
        return result;
    }

    // True if some torch's light reaches into the rectangle.
    private boolean reaches(int left, int top, int width, int height) {
        for (Torch torch : torches) {
            if (torch.groundX() > left - radius && torch.groundX() < left + width + radius
                    && torch.groundY() > top - radius && torch.groundY() < top + height + radius) {
                return true;
            }
        }
        return false;
    }

    // How much torch light falls on a ground point (0 = none): each torch's strength, fading
    // smoothly to nothing at its radius, added up.
    public double amountAt(double worldX, double worldY) {
        double amount = 0;
        for (Torch torch : torches) {
            double dx = worldX - torch.groundX();
            double dy = (worldY - torch.groundY()) / GROUND_SQUASH;
            double distance = Math.sqrt(dx * dx + dy * dy);
            if (distance < radius) {
                double left = 1 - distance / radius;
                amount += strength * left * left;
            }
        }
        return amount;
    }

    // A colour (each channel 0-255) under that much torch light.
    public double lit(double channelValue, int channel, double amount) {
        return Math.min(255, channelValue * (1 + amount * GAIN * colour[channel]));
    }

    // A picture lit by that much torch light (a new picture; the same one when there is none).
    public BufferedImage lit(BufferedImage picture, double amount) {
        if (amount <= 0) {
            return picture;
        }
        int width = picture.getWidth();
        int height = picture.getHeight();
        // All pixels at once: much faster than one getRGB / setRGB per pixel (a zone's exit
        // pictures are lit while it loads).
        int[] pixels = picture.getRGB(0, 0, width, height, null, 0, width);
        for (int i = 0; i < pixels.length; i++) {
            int argb = pixels[i];
            if ((argb >>> 24) == 0) {
                continue;
            }
            int red = (int) lit((argb >> 16) & 255, 0, amount);
            int green = (int) lit((argb >> 8) & 255, 1, amount);
            int blue = (int) lit(argb & 255, 2, amount);
            pixels[i] = (argb & 0xFF000000) | (red << 16) | (green << 8) | blue;
        }
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, width, height, pixels, 0, width);
        return result;
    }

    // The flames' glows (after the characters, so a flame is never hidden by its own pole's sorting).
    public void drawFlames(Canvas canvas, Camera camera) {
        int fireFrame = (int) ((System.nanoTime() / FIRE_FRAME_NANOS) % FIRE_FRAMES);
        for (Torch torch : torches) {
            if (torch.flameX() > camera.getX() - FLAME_RADIUS - FIRE_WIDTH
                    && torch.flameX() < camera.getX() + Config.GAME_WIDTH + FLAME_RADIUS + FIRE_WIDTH
                    && torch.flameY() > camera.getY() - FLAME_RADIUS
                    && torch.flameY() < camera.getY() + Config.GAME_HEIGHT + FIRE_HEIGHT) {
                canvas.drawImage(flame, torch.flameX() - FLAME_RADIUS, torch.flameY() - FLAME_RADIUS);
                if (torch.fire()) {
                    canvas.drawImage(fireFrames[fireFrame], torch.flameX() - FIRE_WIDTH / 2,
                            torch.flameY() - FIRE_HEIGHT + 6);
                }
            }
        }
    }

    // One frame of a camp fire's flames: three tongues (a tall one in the middle, two shorter ones
    // beside it) bright yellow at the base, orange, then fading to nothing at the tips; each frame
    // gives them other heights and sways so the fire flickers.
    private static BufferedImage fireFrame(int frame) {
        BufferedImage image = new BufferedImage(FIRE_WIDTH, FIRE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        int[] heights = {58, 66, 54, 62};
        int[] sways = {-4, 3, 5, -2};
        int base = FIRE_HEIGHT - 4;
        int middle = FIRE_WIDTH / 2;
        tongue(graphics, middle - 11, base, 9, heights[(frame + 2) % 4] * 2 / 3, sways[(frame + 1) % 4] - 3);
        tongue(graphics, middle + 11, base, 9, heights[(frame + 3) % 4] * 2 / 3, sways[(frame + 3) % 4] + 3);
        tongue(graphics, middle, base, 13, heights[frame], sways[frame]);
        // The white-hot heart of the fire, on the logs.
        graphics.setPaint(new RadialGradientPaint(new Point2D.Double(middle, base - 6), 14,
                new float[]{0f, 1f}, new Color[]{new Color(255, 250, 220, 230), new Color(255, 200, 90, 0)}));
        graphics.fillOval(middle - 14, base - 20, 28, 28);
        graphics.dispose();
        return image;
    }

    private static void tongue(Graphics2D graphics, int x, int base, int halfWidth, int height, int sway) {
        java.awt.geom.Path2D.Double shape = new java.awt.geom.Path2D.Double();
        shape.moveTo(x - halfWidth, base);
        shape.quadTo(x - halfWidth, base - height * 0.55, x + sway, base - height);
        shape.quadTo(x + halfWidth, base - height * 0.55, x + halfWidth, base);
        shape.closePath();
        graphics.setPaint(new java.awt.LinearGradientPaint(x, base, x, base - height, new float[]{0f, 0.35f, 0.75f, 1f},
                new Color[]{new Color(255, 236, 150, 245), new Color(255, 150, 40, 235), new Color(230, 70, 15, 170),
                        new Color(180, 30, 5, 0)}));
        graphics.fill(shape);
    }

    public int getRadius() {
        return radius;
    }

    public List<Torch> getTorches() {
        return torches;
    }

    private static BufferedImage glow() {
        BufferedImage image = new BufferedImage(FLAME_RADIUS * 2, FLAME_RADIUS * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setPaint(new RadialGradientPaint(new Point2D.Double(FLAME_RADIUS, FLAME_RADIUS), FLAME_RADIUS,
                new float[]{0f, 0.3f, 1f}, FLAME));
        graphics.fillOval(0, 0, FLAME_RADIUS * 2, FLAME_RADIUS * 2);
        graphics.dispose();
        return image;
    }
}
