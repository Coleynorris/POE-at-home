package Exile;

import Engine.Camera;
import Engine.Canvas;
import Engine.Config;
import Engine.ImageLoader;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

// Paints the ground of a zone: sand, rock and water with the game's textures.
//
// The zone's terrain picture (maps/<name>_terrain.png) is small: one pixel covers several
// game pixels. Its red channel says how much sand is there, green how much rock, and blue
// the distance to the edge (into the rock, out to sea, or from the water for sand).
// The ground is painted from it in square pieces, only where the camera looks, and the
// most recently used pieces are kept in memory.
public class Terrain {
    private static final int PIECE_SIZE = 256;
    private static final int MAX_PIECES = 160;
    private static final int PIECES_AHEAD_PER_FRAME = 1;
    private static final int TEXTURE_SIZE = 512;
    private static final double DISTANCE_UNIT = 8.0;
    // Overall colour of the light (a cool evening light for the Twilight Strand).
    private static final double[] LIGHT = {0.86, 0.92, 1.0};
    // The sand texture is almost white: this brings it back to a sand colour.
    private static final double[] SAND_TINT = {0.92, 0.86, 0.72};

    private static final ConcurrentHashMap<String, Terrain> LOADED = new ConcurrentHashMap<>();

    private final int[] terrain;
    private final int terrainWidth;
    private final int terrainHeight;
    private final double scaleX;
    private final double scaleY;
    private final int worldWidth;
    private final int worldHeight;
    private final int[] sand;
    private final int[] rockFace;
    private final int[] rockTop;
    private final int[] water;
    // The zone's ambient tint (red, green, blue, strength 0-1), or null.
    private final double[] ambient;
    private final LinkedHashMap<Long, BufferedImage> pieces =
            new LinkedHashMap<>(MAX_PIECES, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, BufferedImage> eldest) {
                    return size() > MAX_PIECES;
                }
            };

    public static Terrain load(ZoneMap map) {
        return LOADED.computeIfAbsent(map.getName(), name -> new Terrain(map));
    }

    // Forgets a zone's ground (and the pieces painted of it) once no kept instance uses it.
    static void release(String mapName) {
        LOADED.remove(mapName);
    }

    static int loadedCount() {
        return LOADED.size();
    }

    private Terrain(ZoneMap map) {
        Properties settings = map.getSettings();
        scaleX = GameFiles.decimal(settings, "terrainScaleX");
        scaleY = GameFiles.decimal(settings, "terrainScaleY");
        worldWidth = map.getWorldWidth();
        worldHeight = map.getWorldHeight();

        BufferedImage picture = read("maps/" + map.getName() + "_terrain.png");
        terrainWidth = picture.getWidth();
        terrainHeight = picture.getHeight();
        terrain = picture.getRGB(0, 0, terrainWidth, terrainHeight, null, 0, terrainWidth);

        String set = "poe/terrain/" + settings.getProperty("groundSet", "beach") + "_";
        sand = texture(set + "sand.png");
        rockFace = texture(set + "rock.png");
        rockTop = texture(set + "rock_top.png");
        water = texture(set + "water.png");
        Color tint = map.getAmbient();
        ambient = tint == null ? null : new double[]{
                tint.getRed(), tint.getGreen(), tint.getBlue(), tint.getAlpha() / 255.0};
    }

    // Draws the ground the camera sees. Call it after camera.apply(canvas).
    public void draw(Canvas canvas, Camera camera) {
        int firstColumn = Math.max(0, camera.getX() / PIECE_SIZE);
        int firstRow = Math.max(0, camera.getY() / PIECE_SIZE);
        int lastColumn = Math.min((worldWidth - 1) / PIECE_SIZE, (camera.getX() + Config.GAME_WIDTH) / PIECE_SIZE);
        int lastRow = Math.min((worldHeight - 1) / PIECE_SIZE, (camera.getY() + Config.GAME_HEIGHT) / PIECE_SIZE);
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                canvas.drawImage(piece(column, row), column * PIECE_SIZE, row * PIECE_SIZE);
            }
        }
        paintAhead(firstColumn - 1, firstRow - 1, lastColumn + 1, lastRow + 1);
    }

    // Paints a few of the pieces just outside the screen each frame, so that walking
    // never has to paint a whole row of new pieces in a single frame.
    private void paintAhead(int firstColumn, int firstRow, int lastColumn, int lastRow) {
        int budget = PIECES_AHEAD_PER_FRAME;
        for (int row = firstRow; row <= lastRow && budget > 0; row++) {
            for (int column = firstColumn; column <= lastColumn && budget > 0; column++) {
                boolean inside = column >= 0 && row >= 0
                        && column * PIECE_SIZE < worldWidth && row * PIECE_SIZE < worldHeight;
                if (inside && !pieces.containsKey(key(column, row))) {
                    piece(column, row);
                    budget--;
                }
            }
        }
    }

    // True where the ground is sand. This follows the smooth outline of the terrain
    // picture, not the square tiles of the map, so walls have no steps to catch on.
    public boolean isSand(double worldX, double worldY) {
        if (worldX < 0 || worldY < 0 || worldX >= worldWidth || worldY >= worldHeight) {
            return false;
        }
        double fx = clamp((worldX + 0.5) / scaleX - 0.5, 0, terrainWidth - 1.001);
        double fy = clamp((worldY + 0.5) / scaleY - 0.5, 0, terrainHeight - 1.001);
        int x0 = (int) fx;
        int y0 = (int) fy;
        double sandShare = blend(terrain[y0 * terrainWidth + x0], terrain[y0 * terrainWidth + x0 + 1],
                terrain[(y0 + 1) * terrainWidth + x0], terrain[(y0 + 1) * terrainWidth + x0 + 1],
                16, fx - x0, fy - y0);
        return sandShare >= 128;
    }

    // Paints the pieces around a position ahead of time (during loading),
    // so the first frames of a zone don't stutter.
    public void prepareAround(double worldX, double worldY) {
        int column = (int) (worldX / PIECE_SIZE);
        int row = (int) (worldY / PIECE_SIZE);
        int reachX = Config.GAME_WIDTH / PIECE_SIZE / 2 + 2;
        int reachY = Config.GAME_HEIGHT / PIECE_SIZE / 2 + 2;
        for (int r = row - reachY; r <= row + reachY; r++) {
            for (int c = column - reachX; c <= column + reachX; c++) {
                if (c >= 0 && r >= 0 && c * PIECE_SIZE < worldWidth && r * PIECE_SIZE < worldHeight) {
                    piece(c, r);
                }
            }
        }
    }

    private synchronized BufferedImage piece(int column, int row) {
        long key = key(column, row);
        BufferedImage image = pieces.get(key);
        if (image == null) {
            image = paint(column * PIECE_SIZE, row * PIECE_SIZE);
            pieces.put(key, image);
        }
        return image;
    }

    private static long key(int column, int row) {
        return ((long) row << 32) | column;
    }

    private BufferedImage paint(int left, int top) {
        int[] pixels = new int[PIECE_SIZE * PIECE_SIZE];
        for (int y = 0; y < PIECE_SIZE; y++) {
            for (int x = 0; x < PIECE_SIZE; x++) {
                pixels[y * PIECE_SIZE + x] = colourAt(left + x, top + y);
            }
        }
        BufferedImage image = ImageLoader.createCompatibleImage(PIECE_SIZE, PIECE_SIZE, Transparency.OPAQUE);
        image.setRGB(0, 0, PIECE_SIZE, PIECE_SIZE, pixels, 0, PIECE_SIZE);
        return image;
    }

    private int colourAt(int worldX, int worldY) {
        // Read the terrain picture between its pixels, so edges come out smooth.
        double fx = clamp((worldX + 0.5) / scaleX - 0.5, 0, terrainWidth - 1.001);
        double fy = clamp((worldY + 0.5) / scaleY - 0.5, 0, terrainHeight - 1.001);
        int x0 = (int) fx;
        int y0 = (int) fy;
        double tx = fx - x0;
        double ty = fy - y0;
        int a = terrain[y0 * terrainWidth + x0];
        int b = terrain[y0 * terrainWidth + x0 + 1];
        int c = terrain[(y0 + 1) * terrainWidth + x0];
        int d = terrain[(y0 + 1) * terrainWidth + x0 + 1];
        double sandShare = blend(a, b, c, d, 16, tx, ty) / 255.0;
        double rockShare = blend(a, b, c, d, 8, tx, ty) / 255.0;
        double distance = blend(a, b, c, d, 0, tx, ty) / DISTANCE_UNIT;
        double waterShare = Math.max(0, 1 - sandShare - rockShare);

        int texel = (worldY & (TEXTURE_SIZE - 1)) * TEXTURE_SIZE + (worldX & (TEXTURE_SIZE - 1));
        double red = 0;
        double green = 0;
        double blue = 0;

        if (sandShare > 0) {
            // Sand gets darker and cooler close to the water.
            double wet = 0.75 * clamp(1 - distance / 5, 0, 1);
            int colour = sand[texel];
            red += sandShare * channel(colour, 16) * SAND_TINT[0] * (1 - 0.45 * wet);
            green += sandShare * channel(colour, 8) * SAND_TINT[1] * (1 - 0.38 * wet);
            blue += sandShare * channel(colour, 0) * SAND_TINT[2] * (1 - 0.28 * wet);
        }
        if (rockShare > 0) {
            // The edge of a rock is its dark side wall; further in is its lighter top.
            double top = smooth(clamp((distance - 4) / 4, 0, 1));
            double wall = 0.45 + 0.35 * clamp(distance / 6, 0, 1);
            int face = rockFace[texel];
            int flat = rockTop[texel];
            red += rockShare * (channel(face, 16) * wall * (1 - top) + channel(flat, 16) * 0.9 * top);
            green += rockShare * (channel(face, 8) * wall * (1 - top) + channel(flat, 8) * 0.9 * top);
            blue += rockShare * (channel(face, 0) * wall * (1 - top) + channel(flat, 0) * 0.9 * top);
        }
        if (waterShare > 0) {
            // Shallow water shows the sea bed; it fades to dark blue further out.
            double deep = clamp(distance / 22, 0, 1);
            double foam = 70 * clamp(1 - distance / 1.3, 0, 1);
            int bed = water[texel];
            red += waterShare * (channel(bed, 16) * 0.42 * (1 - deep) + 16 * deep + foam);
            green += waterShare * (channel(bed, 8) * 0.62 * (1 - deep) + 34 * deep + foam);
            blue += waterShare * (channel(bed, 0) * 0.80 * (1 - deep) + 60 * deep + foam);
        }
        red *= LIGHT[0];
        green *= LIGHT[1];
        blue *= LIGHT[2];
        if (ambient != null) {
            red += (ambient[0] - red) * ambient[3];
            green += (ambient[1] - green) * ambient[3];
            blue += (ambient[2] - blue) * ambient[3];
        }
        return pack(red, green, blue);
    }

    private static double blend(int a, int b, int c, int d, int shift, double tx, double ty) {
        double top = channel(a, shift) * (1 - tx) + channel(b, shift) * tx;
        double bottom = channel(c, shift) * (1 - tx) + channel(d, shift) * tx;
        return top * (1 - ty) + bottom * ty;
    }

    private static int channel(int colour, int shift) {
        return (colour >> shift) & 0xFF;
    }

    private static int pack(double red, double green, double blue) {
        return ((int) clamp(red, 0, 255) << 16) | ((int) clamp(green, 0, 255) << 8) | (int) clamp(blue, 0, 255);
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static int[] texture(String path) {
        BufferedImage image = read(path);
        if (image.getWidth() != TEXTURE_SIZE || image.getHeight() != TEXTURE_SIZE) {
            throw new RuntimeException("Ground texture must be " + TEXTURE_SIZE + " pixels square: " + path);
        }
        return image.getRGB(0, 0, TEXTURE_SIZE, TEXTURE_SIZE, null, 0, TEXTURE_SIZE);
    }

    private static BufferedImage read(String path) {
        try (InputStream stream = Terrain.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) {
                throw new RuntimeException("Image not found in resources: " + path);
            }
            return ImageIO.read(stream);
        } catch (IOException e) {
            throw new RuntimeException("Unable to load image: " + path, e);
        }
    }
}
