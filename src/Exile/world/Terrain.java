package Exile.world;

import Exile.GameFiles;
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
    // How far from the water (terrain picture distance units) the wet sand texture reaches.
    private static final double WET_REACH = 7;
    // How many points (per side, every 8th pixel) are averaged for a placeholder's colour:
    // enough that the flat square has the piece's true mean brightness.
    private static final int PLACEHOLDER_SAMPLES = 32;
    // Cliff shading (shapeRock). Distances are in terrain picture pixels; the blue channel
    // stops at 255, so MAX_DISTANCE is the deepest rock it can tell.
    private static final double MAX_DISTANCE = 255 / DISTANCE_UNIT;
    private static final int CLIFF_REACH = 40;
    // Side wall height (picture pixels, about 11 world pixels each) for the lowest and the
    // highest cliff, and its brightness (share of the rock texture) for both.
    private static final double WALL_LOW = 1.5;
    private static final double WALL_HIGH = 9;
    // Green value from which a picture pixel is all rock (below it, rock fading into sand).
    private static final int FULL_ROCK = 250;
    // Spec 077: lighter than C09's 0.68 / 0.45, so the rock texture still shows on the side
    // under the night light instead of a flat navy band (attempt 2's 0.8 / 0.58 still read as
    // navy in review); still well under the lit top (TOP_LIGHT and the lip).
    private static final double WALL_DARK_LOW = 1.0;
    private static final double WALL_DARK_HIGH = 0.78;
    // The wall's foot keeps this share of its shade (it darkens towards the sand).
    private static final double WALL_FOOT = 0.75;
    // The side wall's texture (beach_rock.png, the game's cliff face) averages about 50 of 255:
    // under the night tint it went flat navy. This much brighter, its cracks and ledges show,
    // still darker than the lit top (beach_rock_top.png at TOP_LIGHT).
    // Spec 077, review of attempt 3: the face still read as a flat navy wall, so its contrast is
    // raised round the texture's mean (faceChannel) and the gain lowered a little: dark cracks,
    // lighter ledges, the same mean brightness about.
    private static final double WALL_FACE_GAIN = 1.6;
    private static final double FACE_MEAN = 50;
    private static final double FACE_CONTRAST = 2.2;
    // How much brighter the lip above a wall is, and how many picture pixels either side the
    // wall shares are averaged over (smoothWalls). Spec 077, review of attempt 3: the lip
    // (0.7, 1.2 pixels wide) was barely lighter than the face; it is now a clear bright band
    // about 25 world px deep (LIP_WIDTH picture pixels either side of the wall's top).
    private static final double LIP_LIGHT = 1.6;
    private static final double LIP_WIDTH = 2.2;
    // The top light is kept per picture pixel in a byte, this many to 1.0 (so up to almost 4).
    private static final double LIGHT_UNIT = 64;
    private static final int WALL_SMOOTH = 2;
    private static final int WALL_STRETCH = 4;
    // The top of a cliff catches the light: brighter than the flat rock was.
    private static final double TOP_LIGHT = 1.3;
    // How far in from an edge facing the light (or away from it) the top is brighter (darker).
    private static final int EDGE_LIGHT_REACH = 4;
    // Largest rock region (in map tiles of 32 px) still taken as an inner obstacle.
    static final int OBSTACLE_MAX_TILES = 4000;
    // An inner obstacle's ground: sand in the shadow of the objects standing on it.
    private static final double OBSTACLE_SHADOW = 0.68;
    // Spec 115: an inner obstacle's top is the dark rock mass of the real frames. In the real spawn
    // frame (video 7sCFij0umto at 5 s, f002.png) the rock mass above the waypoint (box 650,40
    // 300x180, mean RGB 17, 21, 25) against the lit sand below it (box 500,620 300x180, mean RGB 40,
    // 49, 55) is this share of the sand's colour per channel (logged by invisible_walls_strand, AC8).
    // Both are final screen colours, so an obstacle's lit top is painted at this share of the final
    // colour the sand would have at the same pixel (its wet shading and the night tint included).
    static final double[] REAL_ROCK_TO_SAND = {17.0 / 40, 21.0 / 49, 25.0 / 55};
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
    public static volatile boolean paintOnCallingThread = false;

    private final int[] terrain;
    private final int terrainWidth;
    private final int terrainHeight;
    private final double scaleX;
    private final double scaleY;
    private final int worldWidth;
    private final int worldHeight;
    private final String texturePrefix;
    private final int[] sand;
    // Or null: the sand is only darkened near the water.
    private final int[] wetSand;
    private final int[] rockFace;
    private final int[] rockTop;
    // plainTopBrightness, worked out once when the ground loads.
    private final double plainTop;
    private final int[] water;
    // The zone's ambient tint (red, green, blue, strength 0-1), or null.
    private final double[] ambient;
    private final int sandZoom;
    // The zone's torch light (the town), or null.
    private final TorchLight torchLight;
    // How far (pixels) the floor's edge may wander from the tiles' straight lines (0: not at
    // all), and the size of the bumps it makes.
    private final int edgeJitter;
    private static final int JITTER_CELL = 40;
    // The look of the rock, per terrain picture pixel (0-255 each), worked out once when the
    // ground loads (see shapeRock): how much of the pixel is a cliff's dark side wall, how
    // dark that wall is, how bright the lit top is (128 = normal), and whether the pixel is
    // part of an inner obstacle (painted as sand in shadow: its rocks are objects on it).
    private final byte[] wall;
    private final byte[] wallShade;
    private final byte[] topLight;
    private final byte[] obstacle;
    private final boolean shaped;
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
    public final AtomicInteger paintedByPainter = new AtomicInteger();
    public final AtomicInteger paintedOnCallingThread = new AtomicInteger();
    public final AtomicInteger placeholdersDrawn = new AtomicInteger();
    public final AtomicInteger stoppedWhilePainting = new AtomicInteger();
    // Rows the painter has painted, to show that it stops working on a released ground.
    public final AtomicInteger rowsPainted = new AtomicInteger();

    public static Terrain load(ZoneMap map) {
        return LOADED.computeIfAbsent(map.getName(), name -> new Terrain(map));
    }

    // Forgets a zone's ground (and the pieces painted of it) once no kept instance uses it.
    // The painter drops what it still had to paint for it.
    public static void release(String mapName) {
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
    public static Terrain loadSeparate(String name, ZoneMap map) {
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
        texturePrefix = set;
        // The walkable ground's texture; a map may name its own ("groundTexture", e.g. the town's
        // cobblestones) and keep the set's rock and water.
        String groundTexture = settings.getProperty("groundTexture");
        sand = texture(groundTexture == null ? set + "sand.png" : "poe/terrain/" + groundTexture.trim() + ".png");
        // The wet band along the water, where the set has its own texture.
        wetSand = GameFiles.exists(set + "wet_sand.png") ? texture(set + "wet_sand.png") : null;
        // The ground texture drawn this many times smaller (the town's paving stones at the
        // size of the real town's, about half a man's height).
        sandZoom = Integer.parseInt(settings.getProperty("groundTextureZoom", "1").trim());
        // The torches' light, painted into the ground round each torch.
        torchLight = TorchLight.load(map);
        edgeJitter = Integer.parseInt(settings.getProperty("edgeJitter", "0").trim());
        rockFace = texture(set + "rock.png");
        rockTop = texture(set + "rock_top.png");
        water = texture(set + "water.png");
        Color tint = map.getAmbient();
        ambient = tint == null ? null : new double[]{
                tint.getRed(), tint.getGreen(), tint.getBlue(), tint.getAlpha() / 255.0};

        // Only a real terrain picture has the distances the cliff shading needs; the plain
        // test maps and the town keep their flat rock.
        shaped = GameFiles.exists(picturePath);
        int size = shaped ? terrainWidth * terrainHeight : 0;
        wall = new byte[size];
        wallShade = new byte[size];
        topLight = new byte[size];
        obstacle = new byte[size];
        if (shaped) {
            markInnerObstacles();
            shapeRock();
        }
        plainTop = plainTopBrightness();
    }

    // The mean brightness of the rock top texture, lit as a plain top (0.9 x TOP_LIGHT, as in
    // colourAt): an inner obstacle's shading is taken against it (spec 115).
    private double plainTopBrightness() {
        double sum = 0;
        for (int texel : rockTop) {
            sum += brightness(texel);
        }
        return Math.max(1, 0.9 * TOP_LIGHT * sum / rockTop.length);
    }

    // True where the terrain picture has an inner obstacle (a rock region touching no border).
    boolean isInnerObstacleAt(double worldX, double worldY) {
        if (!shaped) {
            return false;
        }
        int x = (int) clamp(worldX / scaleX, 0, terrainWidth - 1);
        int y = (int) clamp(worldY / scaleY, 0, terrainHeight - 1);
        return (obstacle[y * terrainWidth + x] & 0xFF) >= 128;
    }

    // For capture notes: how the inner obstacles are coloured.
    public static String describeInnerObstacles() {
        return String.format(java.util.Locale.ROOT, "inner obstacles: each pixel's lit top is RGB %.2f, %.2f, %.2f"
                        + " of the final colour the sand would have at that pixel (the real spawn frame's rock / sand,"
                        + " f002.png), shaded by the rock's own light; the rocks standing on them likewise",
                REAL_ROCK_TO_SAND[0], REAL_ROCK_TO_SAND[1], REAL_ROCK_TO_SAND[2]);
    }

    // Test switch for capture scenarios (-Dexile.flatCliffs=true, set and cleared by the
    // scenario only): the cliffs painted flat and the inner obstacles as rock, as before C09.
    static boolean flatLook() {
        return Boolean.getBoolean("exile.flatCliffs");
    }

    // Test switch for capture scenarios (-Dexile.invisibleWalls=true, set and cleared by the
    // scenario only): the ground painted as before spec 115, with its invisible walls: the inner
    // obstacles as sand in shadow, and the floor's wandering edge drawn over blocked ground.
    static boolean invisibleWallsLook() {
        return Boolean.getBoolean("exile.invisibleWalls");
    }

    private boolean isRockPixel(int index) {
        return channel(terrain[index], 8) >= 128;
    }

    // Distance into the rock (in terrain pixels) at a pixel, 0 outside rock and on its edge.
    // The blue channel of a sand or water pixel measures something else (the distance from
    // the water), and so does that of the few pixels where rock fades into sand.
    private double rockDistance(int x, int y) {
        x = Math.max(0, Math.min(terrainWidth - 1, x));
        y = Math.max(0, Math.min(terrainHeight - 1, y));
        int colour = terrain[y * terrainWidth + x];
        return channel(colour, 8) >= FULL_ROCK ? channel(colour, 0) / DISTANCE_UNIT : 0;
    }

    // Inner obstacles: rock regions of the picture that touch no border of it and are small
    // (the long cliff bands are large and run off the map). Same rule as StrandLookPlacer,
    // which puts the rock and wreck objects on them.
    private void markInnerObstacles() {
        int maxPixels = (int) (OBSTACLE_MAX_TILES * 32.0 * 32.0 / (scaleX * scaleY));
        boolean[] seen = new boolean[terrain.length];
        int[] queue = new int[terrain.length];
        for (int start = 0; start < terrain.length; start++) {
            if (seen[start] || !isRockPixel(start)) {
                continue;
            }
            int head = 0;
            int tail = 0;
            boolean border = false;
            queue[tail++] = start;
            seen[start] = true;
            while (head < tail) {
                int index = queue[head++];
                int x = index % terrainWidth;
                int y = index / terrainWidth;
                border |= x == 0 || y == 0 || x == terrainWidth - 1 || y == terrainHeight - 1;
                if (x > 0) {
                    tail = visit(index - 1, seen, queue, tail);
                }
                if (x < terrainWidth - 1) {
                    tail = visit(index + 1, seen, queue, tail);
                }
                if (y > 0) {
                    tail = visit(index - terrainWidth, seen, queue, tail);
                }
                if (y < terrainHeight - 1) {
                    tail = visit(index + terrainWidth, seen, queue, tail);
                }
            }
            if (!border && tail <= maxPixels) {
                for (int i = 0; i < tail; i++) {
                    obstacle[queue[i]] = (byte) 255;
                }
            }
        }
    }

    private int visit(int index, boolean[] seen, int[] queue, int tail) {
        if (!seen[index] && isRockPixel(index)) {
            seen[index] = true;
            queue[tail++] = index;
        }
        return tail;
    }

    // Cliff shading by height. The inner obstacles get it too (spec 115): blocked ground must
    // show a wall, and painted as sand in shadow they were invisible walls.
    // Seen from above at an angle, a cliff's vertical side shows
    // only where the cliff faces the viewer: it rises on screen from its foot (where the
    // sand starts, straight below) up to the edge of the top. So a rock pixel belongs to the
    // side wall when the sand lies straight below it, nearer than the wall's height.
    // The height is the depth of the rock behind that foot (the largest distance into the
    // rock within CLIFF_REACH pixels above it): a thin ledge is low, the wide cliff bands are
    // high. A higher wall is taller and darker; each wall is darkest at its foot.
    // The top is lit from the upper left: brighter along edges facing up or left, and along
    // the lip above a wall; a little darker along edges facing right.
    private void shapeRock() {
        int wallReach = (int) Math.ceil(WALL_HIGH) + 1;
        for (int y = 0; y < terrainHeight; y++) {
            for (int x = 0; x < terrainWidth; x++) {
                int index = y * terrainWidth + x;
                topLight[index] = (byte) Math.round(LIGHT_UNIT * TOP_LIGHT);
                if (!isRockPixel(index)) {
                    continue;
                }
                double light = TOP_LIGHT;
                int below = stepsToSand(x, y, 0, 1, wallReach + 2);
                if (below <= wallReach + 1) {
                    int footY = y + below;
                    double height = 0;
                    for (int up = 1; up <= CLIFF_REACH && height < MAX_DISTANCE; up++) {
                        height = Math.max(height, rockDistance(x, footY - up));
                    }
                    double high = clamp(height / MAX_DISTANCE, 0, 1);
                    double wallHeight = WALL_LOW + (WALL_HIGH - WALL_LOW) * high;
                    // below - 0.5: the foot is half way into the pixel where the sand starts.
                    double rise = below - 0.5;
                    double wallPart = 1 - smooth(clamp(rise - wallHeight + 0.5, 0, 1));
                    double shade = (WALL_DARK_LOW - (WALL_DARK_LOW - WALL_DARK_HIGH) * high)
                            * (WALL_FOOT + (1 - WALL_FOOT) * clamp(rise / wallHeight, 0, 1));
                    wall[index] = (byte) Math.round(255 * clamp(wallPart, 0, 1));
                    wallShade[index] = (byte) Math.round(255 * clamp(shade, 0, 1));
                    // The lip above the wall catches the moonlight (spec 077: the real cliffs
                    // show a bright edge over a dark side).
                    light += LIP_LIGHT * Math.max(0, 1 - Math.abs(rise - wallHeight - 0.6) / LIP_WIDTH);
                }
                int above = stepsToSand(x, y, 0, -1, EDGE_LIGHT_REACH);
                int left = stepsToSand(x, y, -1, 0, EDGE_LIGHT_REACH);
                int right = stepsToSand(x, y, 1, 0, EDGE_LIGHT_REACH);
                light += 0.4 * (1 - Math.min(above, left) / (double) EDGE_LIGHT_REACH);
                light -= 0.12 * (1 - right / (double) EDGE_LIGHT_REACH) * (1 - (wall[index] & 0xFF) / 255.0);
                topLight[index] = (byte) Math.round(LIGHT_UNIT * clamp(light, 0, 255.0 / LIGHT_UNIT));
            }
        }
        smoothWalls();
    }

    // The wall's foot follows the picture's pixel columns, so a slanted cliff edge comes out
    // in steps: each row of the wall shares is averaged with its neighbours across (rock
    // pixels only, of the same kind: a cliff band and an inner obstacle are not mixed), so the
    // steps blend into a slope.
    private void smoothWalls() {
        byte[] wallCopy = wall.clone();
        byte[] shadeCopy = wallShade.clone();
        for (int y = 0; y < terrainHeight; y++) {
            for (int x = 0; x < terrainWidth; x++) {
                int index = y * terrainWidth + x;
                if (!isRockPixel(index)) {
                    continue;
                }
                int wallSum = 0;
                int count = 0;
                int shadeSum = 0;
                int shades = 0;
                for (int dx = -WALL_SMOOTH; dx <= WALL_SMOOTH; dx++) {
                    int px = x + dx;
                    if (px < 0 || px >= terrainWidth || !isRockPixel(index + dx)
                            || obstacle[index + dx] != obstacle[index]) {
                        continue;
                    }
                    wallSum += wallCopy[index + dx] & 0xFF;
                    count++;
                    if ((wallCopy[index + dx] & 0xFF) > 0) {
                        shadeSum += shadeCopy[index + dx] & 0xFF;
                        shades++;
                    }
                }
                wall[index] = (byte) (wallSum / count);
                if (shades > 0) {
                    wallShade[index] = (byte) (shadeSum / shades);
                }
            }
        }
    }

    // Pixels from (x, y) in direction (dx, dy) to the first one that isn't rock, or reach
    // when there is none that close.
    private int stepsToSand(int x, int y, int dx, int dy, int reach) {
        for (int step = 1; step < reach; step++) {
            int px = x + dx * step;
            int py = y + dy * step;
            if (px < 0 || py < 0 || px >= terrainWidth || py >= terrainHeight) {
                return reach;
            }
            if (!isRockPixel(py * terrainWidth + px)) {
                return step;
            }
        }
        return reach;
    }

    // For capture scenarios: the cliff side walls inside a part of the world, measured as the
    // screen shows them. Every 4th column is followed down; a run of wall pixels (more than
    // half wall) that ends on sand or water is one wall. Also the mean brightness of the
    // painted wall pixels against the painted top pixels.
    public String describeWalls(int left, int top, int width, int height) {
        if (!shaped) {
            return "no terrain picture: flat rock";
        }
        java.util.List<Integer> runs = new java.util.ArrayList<>();
        double wallLight = 0;
        double topLightSum = 0;
        int wallPixels = 0;
        int topPixels = 0;
        for (int x = Math.max(0, left); x < Math.min(worldWidth, left + width); x += 4) {
            int run = 0;
            boolean cut = true;
            for (int y = Math.max(0, top); y < Math.min(worldHeight, top + height); y++) {
                double[] look = lookAt(x, y);
                boolean rock = look[0] > 0.5 && look[2] < 0.5;
                if (rock && look[1] > 0.5) {
                    run++;
                    wallLight += brightness(colourAt(x, y, false, false));
                    wallPixels++;
                } else {
                    if (run > 0 && !rock && !cut) {
                        runs.add(run);
                    }
                    if (rock && look[1] < 0.05) {
                        topLightSum += brightness(colourAt(x, y, false, false));
                        topPixels++;
                    }
                    run = 0;
                    cut = false;
                }
            }
        }
        java.util.Collections.sort(runs);
        int atLeast12 = 0;
        for (int run : runs) {
            if (run >= 12) {
                atLeast12++;
            }
        }
        return String.format(java.util.Locale.ROOT,
                "%d wall columns (every 4th px) ending on sand: shortest %d px, median %d px, tallest %d px, %d of them "
                        + "at least 12 px; brightness wall %.1f vs top %.1f (wall darker = %b)",
                runs.size(), runs.isEmpty() ? 0 : runs.get(0), runs.isEmpty() ? 0 : runs.get(runs.size() / 2),
                runs.isEmpty() ? 0 : runs.get(runs.size() - 1), atLeast12,
                wallLight / Math.max(1, wallPixels), topLightSum / Math.max(1, topPixels),
                wallPixels > 0 && topPixels > 0 && wallLight / wallPixels < topLightSum / topPixels);
    }

    // Rock share, wall share and obstacle share at a world point, read between pixels.
    private double[] lookAt(double worldX, double worldY) {
        double fx = clamp((worldX + 0.5) / scaleX - 0.5, 0, terrainWidth - 1.001);
        double fy = clamp((worldY + 0.5) / scaleY - 0.5, 0, terrainHeight - 1.001);
        int x0 = (int) fx;
        int y0 = (int) fy;
        int a = y0 * terrainWidth + x0;
        int c = a + terrainWidth;
        double rockShare = blend(terrain[a], terrain[a + 1], terrain[c], terrain[c + 1], 8, fx - x0, fy - y0) / 255.0;
        return new double[]{rockShare, blendBytes(wall, a, a + 1, c, c + 1, fx - x0, fy - y0),
                blendBytes(obstacle, a, a + 1, c, c + 1, fx - x0, fy - y0)};
    }

    private static double brightness(int colour) {
        return 0.299 * channel(colour, 16) + 0.587 * channel(colour, 8) + 0.114 * channel(colour, 0);
    }

    // The middle of each inner obstacle (world pixels), for capture scenarios.
    public java.util.List<double[]> innerObstacleCentres() {
        java.util.List<double[]> centres = new java.util.ArrayList<>();
        boolean[] seen = new boolean[terrain.length];
        int[] queue = new int[terrain.length];
        for (int start = 0; start < terrain.length; start++) {
            if (seen[start] || obstacle[start] == 0) {
                continue;
            }
            int head = 0;
            int tail = 0;
            queue[tail++] = start;
            seen[start] = true;
            double sumX = 0;
            double sumY = 0;
            while (head < tail) {
                int index = queue[head++];
                int x = index % terrainWidth;
                int y = index / terrainWidth;
                sumX += x;
                sumY += y;
                int[] next = {x > 0 ? index - 1 : -1, x < terrainWidth - 1 ? index + 1 : -1,
                        y > 0 ? index - terrainWidth : -1, y < terrainHeight - 1 ? index + terrainWidth : -1};
                for (int other : next) {
                    if (other >= 0 && !seen[other] && obstacle[other] != 0) {
                        seen[other] = true;
                        queue[tail++] = other;
                    }
                }
            }
            centres.add(new double[]{(sumX / tail + 0.5) * scaleX, (sumY / tail + 0.5) * scaleY, tail});
        }
        return centres;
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
        int lastColumn = Math.min((worldWidth - 1) / PIECE_SIZE, (camera.getX() + camera.getViewWidth()) / PIECE_SIZE);
        int lastRow = Math.min((worldHeight - 1) / PIECE_SIZE, (camera.getY() + camera.getViewHeight()) / PIECE_SIZE);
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
        if (sandAt(worldX, worldY)) {
            return true;
        }
        // Spec 115: where the floor's edge wanders (edgeJitter, the town), floor drawn over a
        // blocked tile is walked on too: it looked walkable and stopped the player. Only ground is
        // added, none taken away. The capture switch tests the tiles alone, as before.
        if (edgeJitter > 0 && !invisibleWallsLook()) {
            int pixelX = (int) Math.floor(worldX);
            int pixelY = (int) Math.floor(worldY);
            return sandAt(worldX + jitterX(pixelX, pixelY), worldY + jitterY(pixelX, pixelY));
        }
        return false;
    }

    // The terrain picture's sand share at a world point is at least half.
    private boolean sandAt(double worldX, double worldY) {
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

    // Paints the pieces a view of the world (a box in world pixels) overlaps, on the calling thread:
    // only those, where prepareAround also paints a margin round a whole screen.
    public void prepareView(double left, double top, double width, double height) {
        int firstColumn = Math.max(0, (int) Math.floor(left / PIECE_SIZE));
        int firstRow = Math.max(0, (int) Math.floor(top / PIECE_SIZE));
        int lastColumn = (int) Math.floor((left + width) / PIECE_SIZE);
        int lastRow = (int) Math.floor((top + height) / PIECE_SIZE);
        for (int r = firstRow; r <= lastRow && r * PIECE_SIZE < worldHeight; r++) {
            for (int c = firstColumn; c <= lastColumn && c * PIECE_SIZE < worldWidth; c++) {
                paintNow(c, r);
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
            boolean flat = flatLook();
            boolean hiddenWalls = invisibleWallsLook();
            double red = 0;
            double green = 0;
            double blue = 0;
            for (int y = 0; y < PLACEHOLDER_SAMPLES; y++) {
                for (int x = 0; x < PLACEHOLDER_SAMPLES; x++) {
                    int sample = colourAt(column * PIECE_SIZE + x * step + step / 2,
                            row * PIECE_SIZE + y * step + step / 2, flat, hiddenWalls);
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
    public synchronized void clearPieces() {
        pieces.clear();
        spareImages.clear();
        placeholders.clear();
        wantedOnScreen.clear();
        wantedAhead.clear();
    }

    public synchronized int storedCount() {
        return pieces.size();
    }

    // Pieces waiting for the painter.
    public synchronized int queueLength() {
        return wantedOnScreen.size() + wantedAhead.size();
    }

    public synchronized BufferedImage storedPiece(int column, int row) {
        return pieces.get(key(column, row));
    }

    // Asks the painter for a piece, as the screen would.
    public synchronized void request(int column, int row) {
        long key = key(column, row);
        if (!pieces.containsKey(key) && !isWaiting(key)) {
            wantedOnScreen.add(key);
            PAINTER.execute(this::paintNext);
        }
    }

    // Paints a piece with the same code, without storing it (to compare with the painter's).
    public BufferedImage paintForCheck(int column, int row) {
        return paint(column * PIECE_SIZE, row * PIECE_SIZE);
    }

    // The colour the screen shows now for a world point (painted piece or placeholder),
    // or -1 when it has neither.
    public synchronized int shownColourAt(int worldX, int worldY) {
        long key = key(worldX / PIECE_SIZE, worldY / PIECE_SIZE);
        BufferedImage image = pieces.get(key);
        if (image != null) {
            return image.getRGB(worldX % PIECE_SIZE, worldY % PIECE_SIZE) & 0xFFFFFF;
        }
        Color colour = placeholders.get(key);
        return colour == null ? -1 : colour.getRGB() & 0xFFFFFF;
    }

    // Shares of sand, rock and water (0-1) at a world point, as the painting reads them.
    public double[] sharesAt(double worldX, double worldY) {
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

    // The ground texture files this ground paints with (for capture notes).
    public String describeTextures() {
        return texturePrefix + "sand.png, " + (wetSand != null ? texturePrefix + "wet_sand.png, " : "")
                + texturePrefix + "rock.png, " + texturePrefix + "rock_top.png, " + texturePrefix + "water.png";
    }

    public static int pieceSize() {
        return PIECE_SIZE;
    }

    public static int maxPieces() {
        return MAX_PIECES;
    }

    public static int piecesAheadPerFrame() {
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
        boolean flat = flatLook();
        boolean hiddenWalls = invisibleWallsLook();
        for (int y = 0; y < PIECE_SIZE; y++) {
            if (stopOnRelease && released) {
                return null;
            }
            for (int x = 0; x < PIECE_SIZE; x++) {
                pixels[y * PIECE_SIZE + x] = colourAt(left + x, top + y, flat, hiddenWalls);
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

    // Where the painter reads the terrain picture for a world pixel. A map made of tiles may ask
    // for its edges to be shaken ("edgeJitter", pixels), so the line between floor and rock or
    // water wanders instead of following the tiles. Walking follows the tiles, and since spec 115
    // also the floor drawn past them (isSand).
    private boolean jitters() {
        return edgeJitter > 0;
    }

    private double jitterX(int worldX, int worldY) {
        return edgeJitter * (valueNoise(worldX, worldY, 0) * 2 - 1);
    }

    private double jitterY(int worldX, int worldY) {
        return edgeJitter * (valueNoise(worldX, worldY, 1) * 2 - 1);
    }

    // What is drawn at a world point, for the blocked-cell audit (WalkAudit): DRAWN_SAND when the
    // sand texture makes at least half of the painted colour (the share isSand tests), else
    // DRAWN_CLIFF or DRAWN_WATER by the larger of the two, or DRAWN_SHADOW for an inner obstacle
    // painted as sand in shadow; with the look the switches give now.
    public static final int DRAWN_SAND = 0;
    static final int DRAWN_SHADOW = 1;
    static final int DRAWN_CLIFF = 2;
    static final int DRAWN_WATER = 3;

    public int drawnAt(double worldX, double worldY, boolean hiddenWalls) {
        // The painter shakes whole pixels: the shake of the pixel the point lies in.
        int pixelX = (int) Math.floor(worldX);
        int pixelY = (int) Math.floor(worldY);
        boolean shaken = jitters();
        double sampleX = shaken ? worldX + jitterX(pixelX, pixelY) : worldX;
        double sampleY = shaken ? worldY + jitterY(pixelX, pixelY) : worldY;
        double fx = clamp((sampleX + 0.5) / scaleX - 0.5, 0, terrainWidth - 1.001);
        double fy = clamp((sampleY + 0.5) / scaleY - 0.5, 0, terrainHeight - 1.001);
        int x0 = (int) fx;
        int y0 = (int) fy;
        int ia = y0 * terrainWidth + x0;
        int ic = ia + terrainWidth;
        // 0-255, read as isSand reads it.
        double sandShare = blend(terrain[ia], terrain[ia + 1], terrain[ic], terrain[ic + 1], 16, fx - x0, fy - y0);
        double rockShare = blend(terrain[ia], terrain[ia + 1], terrain[ic], terrain[ic + 1], 8, fx - x0, fy - y0);
        double waterShare = Math.max(0, 255 - sandShare - rockShare);
        if (sandShare >= 128) {
            return DRAWN_SAND;
        }
        if (rockShare >= waterShare) {
            boolean shadow = shaped && hiddenWalls && !flatLook()
                    && blendBytes(obstacle, ia, ia + 1, ic, ic + 1, fx - x0, fy - y0) >= 0.5;
            return shadow ? DRAWN_SHADOW : DRAWN_CLIFF;
        }
        return DRAWN_WATER;
    }

    // flat: the rock as before C09 (one wall rule for every edge, obstacles as rock).
    // hiddenWalls: as before spec 115 (inner obstacles as sand in shadow, see invisibleWallsLook).
    private int colourAt(int worldX, int worldY, boolean flat, boolean hiddenWalls) {
        // Read the terrain picture between its pixels, so edges come out smooth.
        boolean shaken = jitters();
        double sampleX = shaken ? worldX + jitterX(worldX, worldY) : worldX;
        double sampleY = shaken ? worldY + jitterY(worldX, worldY) : worldY;
        double fx = clamp((sampleX + 0.5) / scaleX - 0.5, 0, terrainWidth - 1.001);
        double fy = clamp((sampleY + 0.5) / scaleY - 0.5, 0, terrainHeight - 1.001);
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
        int sandTexel = sandZoom == 1 ? texel
                : ((worldY * sandZoom) & (TEXTURE_SIZE - 1)) * TEXTURE_SIZE + ((worldX * sandZoom) & (TEXTURE_SIZE - 1));
        double red = 0;
        double green = 0;
        double blue = 0;
        // The sand's colour at this pixel (also what an inner obstacle's colour is taken from).
        double sandRed = 0;
        double sandGreen = 0;
        double sandBlue = 0;
        // Spec 115: the part of this pixel that is an inner obstacle drawn as rock, and its light
        // against a plain lit top.
        double obstaclePart = 0;
        double obstacleLight = 0;

        if (sandShare > 0 || (rockShare > 0 && shaped && !flat && !hiddenWalls)) {
            // Sand gets darker and cooler close to the water.
            double wet = 0.75 * clamp(1 - distance / 5, 0, 1);
            int colour = sand[sandTexel];
            if (wetSand != null && distance < WET_REACH) {
                // The game's wet sand texture takes over towards the water. Its black streaks
                // are cut-outs (no colour in the file): the dry sand shows there.
                int damp = wetSand[sandTexel];
                if (channel(damp, 16) + channel(damp, 8) + channel(damp, 0) > 45) {
                    colour = mix(colour, damp, smooth(clamp(1 - distance / WET_REACH, 0, 1)));
                }
            }
            sandRed = channel(colour, 16) * SAND_TINT[0] * (1 - 0.45 * wet);
            sandGreen = channel(colour, 8) * SAND_TINT[1] * (1 - 0.38 * wet);
            sandBlue = channel(colour, 0) * SAND_TINT[2] * (1 - 0.28 * wet);
            red += sandShare * sandRed;
            green += sandShare * sandGreen;
            blue += sandShare * sandBlue;
        }
        if (rockShare > 0 && (flat || !shaped)) {
            // The edge of a rock is its dark side wall; further in is its lighter top.
            double top = smooth(clamp((distance - 4) / 4, 0, 1));
            double wall = 0.45 + 0.35 * clamp(distance / 6, 0, 1);
            int face = rockFace[texel];
            int plain = rockTop[texel];
            red += rockShare * (channel(face, 16) * wall * (1 - top) + channel(plain, 16) * 0.9 * top);
            green += rockShare * (channel(face, 8) * wall * (1 - top) + channel(plain, 8) * 0.9 * top);
            blue += rockShare * (channel(face, 0) * wall * (1 - top) + channel(plain, 0) * 0.9 * top);
        } else if (rockShare > 0) {
            int ia = y0 * terrainWidth + x0;
            int ib = ia + 1;
            int ic = ia + terrainWidth;
            int id = ic + 1;
            // Spec 115: the inner obstacles are cliffs like the others (lit top, dark side), so the
            // ground the body can't stand on shows why; the switch paints them as before.
            double innerShare = blendBytes(obstacle, ia, ib, ic, id, tx, ty);
            double wallPart = blendBytes(wall, ia, ib, ic, id, tx, ty);
            double shade = blendBytes(wallShade, ia, ib, ic, id, tx, ty);
            double light = blendBytes(topLight, ia, ib, ic, id, tx, ty) / LIGHT_UNIT * 255.0;
            // The wall's texture is stretched upward, so it reads as a vertical face with
            // streaks running down it.
            // Between two rows of the texture the colour is blended: repeating each row WALL_STRETCH
            // times gave blocks of noisy pixels along the cliffs instead of streaks.
            int faceColumn = worldX & (TEXTURE_SIZE - 1);
            int faceRow = Math.floorDiv(worldY, WALL_STRETCH);
            int face = mix(rockFace[(faceRow & (TEXTURE_SIZE - 1)) * TEXTURE_SIZE + faceColumn],
                    rockFace[((faceRow + 1) & (TEXTURE_SIZE - 1)) * TEXTURE_SIZE + faceColumn],
                    Math.floorMod(worldY, WALL_STRETCH) / (double) WALL_STRETCH);
            int plain = rockTop[texel];
            int ground = sand[sandTexel];
            // Cliff: dark side wall where it faces the viewer, lit top elsewhere.
            double faceShade = shade * WALL_FACE_GAIN;
            double topLit = 0.9 * light * (1 - wallPart);
            double faceRed = faceChannel(face, 16) * faceShade * wallPart;
            double faceGreen = faceChannel(face, 8) * faceShade * wallPart;
            double faceBlue = faceChannel(face, 0) * faceShade * wallPart;
            double rockRed = faceRed + channel(plain, 16) * topLit;
            double rockGreen = faceGreen + channel(plain, 8) * topLit;
            double rockBlue = faceBlue + channel(plain, 0) * topLit;
            double cliff = rockShare * (1 - innerShare);
            red += cliff * rockRed;
            green += cliff * rockGreen;
            blue += cliff * rockBlue;
            double inner = rockShare * innerShare;
            if (hiddenWalls) {
                // Inner obstacle before spec 115: sand in shadow; the rocks and wreck on it are objects.
                double under = inner * OBSTACLE_SHADOW;
                red += under * channel(ground, 16) * SAND_TINT[0];
                green += under * channel(ground, 8) * SAND_TINT[1];
                blue += under * channel(ground, 0) * SAND_TINT[2];
            } else {
                // Spec 115: a dark rock mass, its colour set after the zone light from the sand's.
                // Its light against a plain lit top: the top's own (the lip along the edges facing
                // the light brighter), and its side face's at most a plain top's share, since the
                // stretched face texture is brighter than the top in streaks and a side wall
                // facing the viewer is the dark part of a cliff.
                obstaclePart = inner;
                double faceLight = (0.299 * faceRed + 0.587 * faceGreen + 0.114 * faceBlue) / plainTop;
                double topPart = (0.299 * (rockRed - faceRed) + 0.587 * (rockGreen - faceGreen)
                        + 0.114 * (rockBlue - faceBlue)) / plainTop;
                obstacleLight = Math.min(wallPart, faceLight) + topPart;
            }
        }
        if (waterShare > 0) {
            // Shallow water shows the sea bed; it fades to dark blue further out.
            double deep = clamp(distance / 22, 0, 1);
            int bed = water[texel];
            // Foam (spec 077: the real shore shows white broken foam on the waterline and a
            // second line further out). Broken up by the sea bed texture's light spots.
            double pattern = smooth(clamp((brightness(bed) / 255.0 - 0.3) * 2.5, 0, 1));
            double edge = clamp(1 - distance / 3.5, 0, 1);
            double outer = Math.max(0, 1 - Math.abs(distance - 6) / 1.5);
            double foam = 70 * edge + 220 * edge * pattern + 140 * outer * pattern;
            red += waterShare * (channel(bed, 16) * 0.42 * (1 - deep) + 16 * deep + foam);
            green += waterShare * (channel(bed, 8) * 0.62 * (1 - deep) + 34 * deep + foam);
            blue += waterShare * (channel(bed, 0) * 0.80 * (1 - deep) + 60 * deep + foam);
        }
        // The zone light and the ambient tint (a blend towards its colour) on everything but the
        // inner obstacle's part, which takes its final colour from the sand's below.
        double strength = ambient == null ? 0 : ambient[3];
        double rest = 1 - obstaclePart;
        red = red * LIGHT[0] * (1 - strength) + (ambient == null ? 0 : ambient[0] * strength * rest);
        green = green * LIGHT[1] * (1 - strength) + (ambient == null ? 0 : ambient[1] * strength * rest);
        blue = blue * LIGHT[2] * (1 - strength) + (ambient == null ? 0 : ambient[2] * strength * rest);
        if (obstaclePart > 0) {
            // Spec 115: the real frame's rock / sand share of the final colour the sand would have
            // here (REAL_ROCK_TO_SAND), at the rock's own light (lit lips brighter, faces darker).
            red += obstaclePart * obstacleLight * REAL_ROCK_TO_SAND[0] * finalChannel(sandRed, 0, strength);
            green += obstaclePart * obstacleLight * REAL_ROCK_TO_SAND[1] * finalChannel(sandGreen, 1, strength);
            blue += obstaclePart * obstacleLight * REAL_ROCK_TO_SAND[2] * finalChannel(sandBlue, 2, strength);
        }
        if (torchLight != null) {
            double amount = torchLight.amountAt(worldX, worldY);
            if (amount > 0) {
                red = torchLight.lit(red, 0, amount);
                green = torchLight.lit(green, 1, amount);
                blue = torchLight.lit(blue, 2, amount);
            }
        }
        return pack(red, green, blue);
    }

    private static double blend(int a, int b, int c, int d, int shift, double tx, double ty) {
        double top = channel(a, shift) * (1 - tx) + channel(b, shift) * tx;
        double bottom = channel(c, shift) * (1 - tx) + channel(d, shift) * tx;
        return top * (1 - ty) + bottom * ty;
    }

    // A per-pixel look value (0-255) read between pixels, as 0-1.
    private static double blendBytes(byte[] values, int a, int b, int c, int d, double tx, double ty) {
        double top = (values[a] & 0xFF) * (1 - tx) + (values[b] & 0xFF) * tx;
        double bottom = (values[c] & 0xFF) * (1 - tx) + (values[d] & 0xFF) * tx;
        return (top * (1 - ty) + bottom * ty) / 255.0;
    }

    // a and b mixed: share of b (0-1).
    private static int mix(int a, int b, double share) {
        int red = (int) Math.round(channel(a, 16) * (1 - share) + channel(b, 16) * share);
        int green = (int) Math.round(channel(a, 8) * (1 - share) + channel(b, 8) * share);
        int blue = (int) Math.round(channel(a, 0) * (1 - share) + channel(b, 0) * share);
        return (red << 16) | (green << 8) | blue;
    }

    private static int channel(int colour, int shift) {
        return (colour >> shift) & 0xFF;
    }

    // A channel of the cliff face texture with its contrast raised round the texture's mean, so
    // its cracks and ledges still read as rock under the night tint.
    private static double faceChannel(int colour, int shift) {
        return Math.max(0, FACE_MEAN + (channel(colour, shift) - FACE_MEAN) * FACE_CONTRAST);
    }

    // A colour channel (before the zone light) as it ends up on screen: the zone light, then the
    // blend towards the ambient tint of this strength.
    private double finalChannel(double value, int channel, double strength) {
        return value * LIGHT[channel] * (1 - strength) + (ambient == null ? 0 : ambient[channel] * strength);
    }

    private static int pack(double red, double green, double blue) {
        return ((int) clamp(red, 0, 255) << 16) | ((int) clamp(green, 0, 255) << 8) | (int) clamp(blue, 0, 255);
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }

    // Smooth noise between 0 and 1 (a random value at each corner of a JITTER_CELL grid, blended
    // between them), the same for a point every time; seed picks one of several fields.
    private static double valueNoise(int worldX, int worldY, int seed) {
        double gx = worldX / (double) JITTER_CELL;
        double gy = worldY / (double) JITTER_CELL;
        int x0 = (int) Math.floor(gx);
        int y0 = (int) Math.floor(gy);
        double tx = smooth(gx - x0);
        double ty = smooth(gy - y0);
        double top = corner(x0, y0, seed) * (1 - tx) + corner(x0 + 1, y0, seed) * tx;
        double bottom = corner(x0, y0 + 1, seed) * (1 - tx) + corner(x0 + 1, y0 + 1, seed) * tx;
        return top * (1 - ty) + bottom * ty;
    }

    private static double corner(int x, int y, int seed) {
        long h = x * 73856093L ^ y * 19349663L ^ seed * 83492791L;
        h = (h ^ (h >>> 13)) * 0x5bd1e995L;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65535.0;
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
