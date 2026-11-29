package Exile;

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
    // The torch head's middle, this far below the top of its picture (towntorch2's iron cage).
    private static final int FLAME_BELOW_TOP = 12;
    // One per map (Optional.empty: the map has no torch light), shared by its ground and objects.
    private static final ConcurrentHashMap<String, Optional<TorchLight>> LOADED = new ConcurrentHashMap<>();

    // A torch's ground point and the point its flame burns at (world pixels).
    public record Torch(int groundX, int groundY, int flameX, int flameY) {
    }

    private final List<Torch> torches;
    private final double[] colour;
    private final double strength;
    private final int radius;
    private final BufferedImage flame;

    private TorchLight(List<Torch> torches, double[] colour, double strength, int radius) {
        this.torches = torches;
        this.colour = colour;
        this.strength = strength;
        this.radius = radius;
        flame = glow();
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
        String set = map.getSettings().getProperty("objectSet");
        String placements = "maps/" + map.getName() + ".objects";
        if (value == null || value.isBlank() || set == null || !GameFiles.exists(placements)) {
            return null;
        }
        Map<String, String[]> sprites = new HashMap<>();
        for (String line : GameFiles.readLines(set + "/sprites.txt")) {
            if (line.startsWith(TORCH_PREFIX)) {
                String[] fields = line.split(";");
                sprites.put(fields[0], fields);
            }
        }
        List<Torch> torches = new ArrayList<>();
        Map<String, Integer> widths = new HashMap<>();
        for (String line : GameFiles.readLines(placements)) {
            if (!line.startsWith(TORCH_PREFIX)) {
                continue;
            }
            String[] fields = line.split(";");
            String[] sprite = sprites.get(fields[0]);
            int width = widths.computeIfAbsent(fields[0], n -> ImageLoader.load(set + "/" + n + ".png").getWidth());
            int x = Integer.parseInt(fields[1]);
            int y = Integer.parseInt(fields[2]);
            int left = x - Integer.parseInt(sprite[1]);
            int top = y - Integer.parseInt(sprite[2]);
            torches.add(new Torch(x, y, left + width / 2, top + FLAME_BELOW_TOP));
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
        BufferedImage result = new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                int argb = picture.getRGB(x, y);
                int red = (int) lit((argb >> 16) & 255, 0, amount);
                int green = (int) lit((argb >> 8) & 255, 1, amount);
                int blue = (int) lit(argb & 255, 2, amount);
                result.setRGB(x, y, (argb & 0xFF000000) | (red << 16) | (green << 8) | blue);
            }
        }
        return result;
    }

    // The flames' glows (after the characters, so a flame is never hidden by its own pole's sorting).
    public void drawFlames(Canvas canvas, Camera camera) {
        for (Torch torch : torches) {
            if (torch.flameX() > camera.getX() - FLAME_RADIUS && torch.flameX() < camera.getX() + Config.GAME_WIDTH + FLAME_RADIUS
                    && torch.flameY() > camera.getY() - FLAME_RADIUS
                    && torch.flameY() < camera.getY() + Config.GAME_HEIGHT + FLAME_RADIUS) {
                canvas.drawImage(flame, torch.flameX() - FLAME_RADIUS, torch.flameY() - FLAME_RADIUS);
            }
        }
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
