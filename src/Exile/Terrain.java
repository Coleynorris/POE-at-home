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
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

// Paints the ground of a zone: sand, rock and water with the game's textures.
//
// The zone's terrain picture (maps/<name>_terrain.png) is small: one pixel covers several
// game pixels. Its red channel says how much sand is there, green how much rock, and blue
// the distance to the edge (into the rock, out to sea, or from the water for sand).
// The ground is painted from it in square pieces, only where the camera looks, and the
// most recently used pieces are kept in memory.
//
// Painting one piece takes several milliseconds, too long for a frame, so a background
// thread paints them. A piece that is wanted but not ready yet is drawn as one flat colour
// (the ground's colour there) until the real piece is stored.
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
    // How many points (per side, every 8th pixel) are averaged for a placeholder's colour:
    // enough that the flat square has the piece's true mean brightness.
    private static final int PLACEHOLDER_SAMPLES = 32;
    // One pixel buffer per painting thread (the painter, and the game thread under the
    // lock), so painting a piece doesn't make a quarter megabyte of garbage each time.
    private static final ThreadLocal<int[]> PIXELS = ThreadLocal.withInitial(() -> new int[PIECE_SIZE * PIECE_SIZE]);

    private static final ConcurrentHashMap<String, Terrain> LOADED = new ConcurrentHashMap<>();
    // One painter for every zone. A daemon thread, so it never keeps the game from closing.
    private static final ExecutorService PAINTER = Executors.newSingleThreadExecutor(job -> {
        Thread thread = new Thread(job, "terrain-painter");
        thread.setDaemon(true);
        // Below the frame loop's priority, which the thread would inherit from it.
        thread.setPriority(Thread.NORM_PRIORITY);
        return thread;
    });
    // Test switch: paints missing pieces on the calling thread, as before the painter
    // existed, so a capture scenario can compare the two.
    static volatile boolean paintOnCallingThread = false;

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
                    if (size() > MAX_PIECES) {
                        // Painted over again later instead of becoming garbage.
                        if (spareImages.size() < SPARE_IMAGES) {
                            spareImages.addLast(eldest.getValue());
                        }
                        return true;
                    }
                    return false;
                }
            };
    // Images of pieces the cache let go, oldest first, reused for new pieces. A piece leaves
    // the cache only after 160 newer ones, long after any frame drew it, and waits behind a
    // few others here before it is painted over. Guarded by this Terrain's lock.
    private final java.util.ArrayDeque<BufferedImage> spareImages = new java.util.ArrayDeque<>();
    private static final int SPARE_IMAGES = 8;
    // Pieces waiting for the painter: those the screen shows come first, then those just
    // outside it. Guarded by this Terrain's lock, like the pieces.
    private final LinkedHashSet<Long> wantedOnScreen = new LinkedHashSet<>();
    private final LinkedHashSet<Long> wantedAhead = new LinkedHashSet<>();
    // The flat colour shown for a piece until it is painted: only the colour is kept (a
    // 256 px square of it is filled when drawn), so waiting pieces cost no image memory.
    // Kept apart from the pieces, so it can never hide a finished one.
    private final LinkedHashMap<Long, Color> placeholders =
            new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, Color> eldest) {
                    return size() > MAX_PIECES;
                }
            };
    // The piece the painter is working on (outside the lock), or -1.
    private long paintingNow = -1;
    private volatile boolean released;
    // Counters for capture scenarios.
    final AtomicInteger paintedByPainter = new AtomicInteger();
    final AtomicInteger paintedOnCallingThread = new AtomicInteger();
    final AtomicInteger placeholdersDrawn = new AtomicInteger();
    final AtomicInteger stoppedWhilePainting = new AtomicInteger();
    // Rows the painter has painted, to show that it stops working on a released ground.
    final AtomicInteger rowsPainted = new AtomicInteger();

    public static Terrain load(ZoneMap map) {
        return LOADED.computeIfAbsent(map.getName(), name -> new Terrain(map));
    }

    // Forgets a zone's ground (and the pieces painted of it) once no kept instance uses it.
    // The painter drops what it still had to paint for it.
    static void release(String mapName) {
        Terrain terrain = LOADED.remove(mapName);
        if (terrain != null) {
            terrain.stopPainting();
        }
    }

    static int loadedCount() {
        return LOADED.size();
    }

    // A second Terrain of a zone, kept under another name, for capture scenarios that need
    // one the zone doesn't draw. Forgotten with release(name).
    static Terrain loadSeparate(String name, ZoneMap map) {
        return LOADED.computeIfAbsent(name, key -> new Terrain(map));
    }

    private Terrain(ZoneMap map) {
        Properties settings = map.getSettings();
        worldWidth = map.getWorldWidth();
        worldHeight = map.getWorldHeight();

        String picturePath = "maps/" + map.getName() + "_terrain.png";
        if (GameFiles.exists(picturePath)) {
            scaleX = GameFiles.decimal(settings, "terrainScaleX");
            scaleY = GameFiles.decimal(settings, "terrainScaleY");
            BufferedImage picture = read(picturePath);
            terrainWidth = picture.getWidth();
            terrainHeight = picture.getHeight();
            terrain = picture.getRGB(0, 0, terrainWidth, terrainHeight, null, 0, terrainWidth);
        } else {
            // A plain test map has no terrain picture: one pixel per tile, made from its tiles.
            scaleX = map.getTileSize();
            scaleY = map.getTileSize();
            terrainWidth = map.getColumns();
            terrainHeight = map.getRows();
            terrain = fromTiles(map);
        }

        String set = "poe/terrain/" + settings.getProperty("groundSet", "beach") + "_";
        sand = texture(set + "sand.png");
        rockFace = texture(set + "rock.png");
        rockTop = texture(set + "rock_top.png");
        water = texture(set + "water.png");
        Color tint = map.getAmbient();
        ambient = tint == null ? null : new double[]{
                tint.getRed(), tint.getGreen(), tint.getBlue(), tint.getAlpha() / 255.0};
    }

    // The terrain picture's pixels for a map without one: walkable tiles are dry sand, rock
    // tiles rock (its lighter top inside), water tiles shallow water. The blue channel is the
    // distance to the edge in DISTANCE_UNIT steps, as in the real pictures.
    private static int[] fromTiles(ZoneMap map) {
        int columns = map.getColumns();
        int rows = map.getRows();
        int[] pixels = new int[columns * rows];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                char tile = map.tileAtCell(column, row);
                int distance = (int) (DISTANCE_UNIT * 6);
                int colour;
                if (tile == ZoneMap.ROCK) {
                    colour = (255 << 8) | distance;
                } else if (tile == ZoneMap.WATER) {
                    colour = (int) (DISTANCE_UNIT * 2);
                } else {
                    colour = (255 << 16) | distance;
                }
                pixels[row * columns + column] = colour;
            }
        }
        return pixels;
    }

    // Draws the ground the camera sees. Call it after camera.apply(canvas).
    public void draw(Canvas canvas, Camera camera) {
        int firstColumn = Math.max(0, camera.getX() / PIECE_SIZE);
        int firstRow = Math.max(0, camera.getY() / PIECE_SIZE);
        int lastColumn = Math.min((worldWidth - 1) / PIECE_SIZE, (camera.getX() + Config.GAME_WIDTH) / PIECE_SIZE);
        int lastRow = Math.min((worldHeight - 1) / PIECE_SIZE, (camera.getY() + Config.GAME_HEIGHT) / PIECE_SIZE);
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                BufferedImage image = piece(column, row);
                if (image != null) {
                    canvas.drawImage(image, column * PIECE_SIZE, row * PIECE_SIZE);
                } else {
                    canvas.drawRectangle(column * PIECE_SIZE, row * PIECE_SIZE, PIECE_SIZE, PIECE_SIZE,
                            placeholder(column, row));
                }
            }
        }
        paintAhead(firstColumn, firstRow, lastColumn, lastRow);
    }

    // Asks for a few of the pieces just outside the screen each frame, so that most are
    // painted before the camera needs them. Waiting pieces that left the screen go behind
    // the ones it shows, and those that left the ring around it are dropped: they would
    // only delay the pieces needed now.
    private synchronized void paintAhead(int firstColumn, int firstRow, int lastColumn, int lastRow) {
        Iterator<Long> onScreen = wantedOnScreen.iterator();
        while (onScreen.hasNext()) {
            long key = onScreen.next();
            if (!within(key, firstColumn, firstRow, lastColumn, lastRow)) {
                onScreen.remove();
                wantedAhead.add(key);
            }
        }
        wantedAhead.removeIf(key -> !within(key, firstColumn - 1, firstRow - 1, lastColumn + 1, lastRow + 1));

        int budget = PIECES_AHEAD_PER_FRAME;
        for (int row = firstRow - 1; row <= lastRow + 1 && budget > 0; row++) {
            for (int column = firstColumn - 1; column <= lastColumn + 1 && budget > 0; column++) {
                boolean inside = column >= 0 && row >= 0
                        && column * PIECE_SIZE < worldWidth && row * PIECE_SIZE < worldHeight;
                long key = key(column, row);
                if (inside && !pieces.containsKey(key) && !isWaiting(key)) {
                    if (paintOnCallingThread) {
                        paintNow(column, row);
                    } else {
                        wantedAhead.add(key);
                        PAINTER.execute(this::paintNext);
                    }
                    budget--;
                }
            }
        }
    }

    private static boolean within(long key, int firstColumn, int firstRow, int lastColumn, int lastRow) {
        int column = (int) key;
        int row = (int) (key >> 32);
        return column >= firstColumn && column <= lastColumn && row >= firstRow && row <= lastRow;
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

    // Paints the pieces around a position ahead of time (during loading), on the calling
    // thread, so the first frames of a zone show no placeholder.
    public void prepareAround(double worldX, double worldY) {
        int column = (int) (worldX / PIECE_SIZE);
        int row = (int) (worldY / PIECE_SIZE);
        int reachX = Config.GAME_WIDTH / PIECE_SIZE / 2 + 2;
        int reachY = Config.GAME_HEIGHT / PIECE_SIZE / 2 + 2;
        for (int r = row - reachY; r <= row + reachY; r++) {
            for (int c = column - reachX; c <= column + reachX; c++) {
                if (c >= 0 && r >= 0 && c * PIECE_SIZE < worldWidth && r * PIECE_SIZE < worldHeight) {
                    paintNow(c, r);
                }
            }
        }
    }

    // The piece to draw now, or null while the painter works on it (draw a placeholder).
    // Never paints (unless the test switch asks for the old way).
    private synchronized BufferedImage piece(int column, int row) {
        long key = key(column, row);
        BufferedImage image = pieces.get(key);
        if (image != null) {
            return image;
        }
        if (paintOnCallingThread) {
            return paintNow(column, row);
        }
        if (wantedAhead.remove(key)) {
            wantedOnScreen.add(key);
        } else if (!isWaiting(key)) {
            wantedOnScreen.add(key);
            PAINTER.execute(this::paintNext);
        }
        placeholdersDrawn.incrementAndGet();
        return null;
    }

    // Paints a piece on the calling thread and stores it (loading screen, test switch).
    private synchronized BufferedImage paintNow(int column, int row) {
        long key = key(column, row);
        BufferedImage image = pieces.get(key);
        if (image == null) {
            image = paint(column * PIECE_SIZE, row * PIECE_SIZE, false, takeSpare());
            paintedOnCallingThread.incrementAndGet();
            store(key, image);
        }
        return image;
    }

    private boolean isWaiting(long key) {
        return key == paintingNow || wantedOnScreen.contains(key) || wantedAhead.contains(key);
    }

    private void store(long key, BufferedImage image) {
        pieces.put(key, image);
        placeholders.remove(key);
        wantedOnScreen.remove(key);
        wantedAhead.remove(key);
    }

    // One job of the painter: paints the most needed waiting piece of this ground, if any.
    // The painting runs outside the lock, so the game thread never waits for it.
    private void paintNext() {
        long key;
        BufferedImage spare;
        synchronized (this) {
            if (released) {
                return;
            }
            LinkedHashSet<Long> from = wantedOnScreen.isEmpty() ? wantedAhead : wantedOnScreen;
            if (from.isEmpty()) {
                return;
            }
            Iterator<Long> first = from.iterator();
            key = first.next();
            first.remove();
            paintingNow = key;
            spare = takeSpare();
        }
        BufferedImage image = paint((int) key * PIECE_SIZE, (int) (key >> 32) * PIECE_SIZE, true, spare);
        synchronized (this) {
            paintingNow = -1;
            if (image == null) {
                stoppedWhilePainting.incrementAndGet();
            } else if (!released && !pieces.containsKey(key)) {
                store(key, image);
                paintedByPainter.incrementAndGet();
            }
        }
    }

    // A piece's flat colour: the average ground colour over a grid of points in the piece
    // (about a thousand reads of the terrain picture, a few hundredths of a millisecond).
    private synchronized Color placeholder(int column, int row) {
        long key = key(column, row);
        Color colour = placeholders.get(key);
        if (colour == null) {
            int step = PIECE_SIZE / PLACEHOLDER_SAMPLES;
            double red = 0;
            double green = 0;
            double blue = 0;
            for (int y = 0; y < PLACEHOLDER_SAMPLES; y++) {
                for (int x = 0; x < PLACEHOLDER_SAMPLES; x++) {
                    int sample = colourAt(column * PIECE_SIZE + x * step + step / 2,
                            row * PIECE_SIZE + y * step + step / 2);
                    red += channel(sample, 16);
                    green += channel(sample, 8);
                    blue += channel(sample, 0);
                }
            }
            int samples = PLACEHOLDER_SAMPLES * PLACEHOLDER_SAMPLES;
            colour = new Color((int) Math.round(red / samples), (int) Math.round(green / samples),
                    (int) Math.round(blue / samples));
            placeholders.put(key, colour);
        }
        return colour;
    }

    private synchronized void stopPainting() {
        released = true;
        wantedOnScreen.clear();
        wantedAhead.clear();
    }

    // For capture scenarios: forgets every painted piece, as if the zone were new.
    synchronized void clearPieces() {
        pieces.clear();
        spareImages.clear();
        placeholders.clear();
        wantedOnScreen.clear();
        wantedAhead.clear();
    }

    synchronized int storedCount() {
        return pieces.size();
    }

    // Pieces waiting for the painter.
    synchronized int queueLength() {
        return wantedOnScreen.size() + wantedAhead.size();
    }

    synchronized BufferedImage storedPiece(int column, int row) {
        return pieces.get(key(column, row));
    }

    // Asks the painter for a piece, as the screen would.
    synchronized void request(int column, int row) {
        long key = key(column, row);
        if (!pieces.containsKey(key) && !isWaiting(key)) {
            wantedOnScreen.add(key);
            PAINTER.execute(this::paintNext);
        }
    }

    // Paints a piece with the same code, without storing it (to compare with the painter's).
    BufferedImage paintForCheck(int column, int row) {
        return paint(column * PIECE_SIZE, row * PIECE_SIZE);
    }

    // The colour the screen shows now for a world point (painted piece or placeholder),
    // or -1 when it has neither.
    synchronized int shownColourAt(int worldX, int worldY) {
        long key = key(worldX / PIECE_SIZE, worldY / PIECE_SIZE);
        BufferedImage image = pieces.get(key);
        if (image != null) {
            return image.getRGB(worldX % PIECE_SIZE, worldY % PIECE_SIZE) & 0xFFFFFF;
        }
        Color colour = placeholders.get(key);
        return colour == null ? -1 : colour.getRGB() & 0xFFFFFF;
    }

    // Shares of sand, rock and water (0-1) at a world point, as the painting reads them.
    double[] sharesAt(double worldX, double worldY) {
        double fx = clamp((worldX + 0.5) / scaleX - 0.5, 0, terrainWidth - 1.001);
        double fy = clamp((worldY + 0.5) / scaleY - 0.5, 0, terrainHeight - 1.001);
        int x0 = (int) fx;
        int y0 = (int) fy;
        int a = terrain[y0 * terrainWidth + x0];
        int b = terrain[y0 * terrainWidth + x0 + 1];
        int c = terrain[(y0 + 1) * terrainWidth + x0];
        int d = terrain[(y0 + 1) * terrainWidth + x0 + 1];
        double sandShare = blend(a, b, c, d, 16, fx - x0, fy - y0) / 255.0;
        double rockShare = blend(a, b, c, d, 8, fx - x0, fy - y0) / 255.0;
        return new double[]{sandShare, rockShare, Math.max(0, 1 - sandShare - rockShare)};
    }

    static int pieceSize() {
        return PIECE_SIZE;
    }

    static int maxPieces() {
        return MAX_PIECES;
    }

    static int piecesAheadPerFrame() {
        return PIECES_AHEAD_PER_FRAME;
    }

    private static long key(int column, int row) {
        return ((long) row << 32) | column;
    }

    private BufferedImage paint(int left, int top) {
        return paint(left, top, false, null);
    }

    // A spare image to paint the next piece into, once enough wait (each has waited behind
    // the others), or null for a new one. Call with the lock held.
    private BufferedImage takeSpare() {
        return spareImages.size() >= SPARE_IMAGES ? spareImages.pollFirst() : null;
    }

    // Paints into the given image (every pixel is set), or a new one when it is null.
    // The painter asks to stop when the ground is released half way through a piece (it
    // looks once per row), and then gets null.
    private BufferedImage paint(int left, int top, boolean stopOnRelease, BufferedImage into) {
        // setRGB below copies the pixels into the image, so the buffer can be used again.
        int[] pixels = PIXELS.get();
        for (int y = 0; y < PIECE_SIZE; y++) {
            if (stopOnRelease && released) {
                return null;
            }
            for (int x = 0; x < PIECE_SIZE; x++) {
                pixels[y * PIECE_SIZE + x] = colourAt(left + x, top + y);
            }
            if (stopOnRelease) {
                rowsPainted.incrementAndGet();
            }
        }
        BufferedImage image = into != null ? into
                : ImageLoader.createCompatibleImage(PIECE_SIZE, PIECE_SIZE, Transparency.OPAQUE);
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
