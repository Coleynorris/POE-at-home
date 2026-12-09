package Exile.ui;

import Exile.world.ExploredArea;
import Exile.actors.Npc;
import Exile.world.ZoneMap;
import Engine.Canvas;
import Engine.Config;
import Engine.Facing;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

// The overlay map (Tab), as in PoE: the explored part of the zone drawn large and
// see-through over the whole screen, the player at the middle and the map gliding under
// him, with small marks for the zone exit, the town's waypoint and the NPCs. It takes no
// clicks and pauses nothing. The game keeps one for every zone, so the choice stays.
public class OverlayMap {
    // Screen pixels per tile (32 world px): the explored picture's 4 scaled by 1.5, so a
    // tile is drawn as a whole number of pixels and nearest-neighbour scaling stays even.
    public static final int PIXELS_PER_TILE = 6;
    // The explored picture keeps this share of its own alpha (TODO G01, unverified): the
    // ground and the monsters under it stay visible.
    public static final float OPACITY = 0.4f;
    // Half the exit diamond's width (a 12 px diamond, a little bigger than the minimap's 8).
    private static final int EXIT_HALF = 6;
    // The NPC dot: about 8 px, light blue-white (unverified), with a dark outline.
    private static final int NPC_DOT = 8;
    private static final Color NPC_MARK = new Color(0xDC, 0xEE, 0xFF);
    private static final Color EDGE = new Color(0, 0, 0, 200);

    private final BufferedImage waypointIcon = ImageLoader.load("poe/ui/hud/WorldPanelWaypointIcon.png");
    private boolean visible;
    // The zone's explored picture at this scale, already faded to OPACITY: drawing it is a
    // single copy a frame. Only the tiles explored since the last frame are scaled into it
    // (premultiplied: Java draws it over the game faster).
    private BufferedImage picture;
    // Forgotten when the zone is left (forget), so a dropped zone's picture isn't kept. Made
    // the first time the overlay shows in a zone, then kept up to date even while hidden, so
    // showing it again costs nothing.
    private ExploredArea pictureFor;
    // The explored tiles' bounds in the picture (in tiles, end excluded): only that part
    // is drawn.
    private int fromColumn;
    private int fromRow;
    private int toColumn;
    private int toRow;
    private int recomposeCount;
    // The longest a frame spent bringing the picture up to date (test hook).
    private long slowestUpdateNanos;

    // What the last frame drew, for capture scenarios.
    private Point lastExit;
    private Point lastWaypoint;
    private final List<String> lastNpcDots = new ArrayList<>();

    public void toggle() {
        visible = !visible;
    }

    public boolean isVisible() {
        return visible;
    }

    // Lets go of the zone it last drew (called when the player leaves it).
    public void forget() {
        pictureFor = null;
        picture = null;
    }

    // Draws the explored picture over the screen (leaving out keepClear, the corner minimap,
    // when given), then the exit, the waypoint (waypointX/Y in world px, or NaN for none),
    // the NPCs on explored tiles and the player at the middle.
    public void draw(Canvas canvas, ExploredArea explored, double playerX, double playerY, Facing facing,
                     List<Npc> npcs, double waypointX, double waypointY, Rectangle keepClear) {
        lastExit = null;
        lastWaypoint = null;
        lastNpcDots.clear();
        long start = System.nanoTime();
        bringUpToDate(explored);
        slowestUpdateNanos = Math.max(slowestUpdateNanos, System.nanoTime() - start);
        if (!visible) {
            return;
        }
        int centreX = Config.GAME_WIDTH / 2;
        int centreY = Config.GAME_HEIGHT / 2;
        // Where the picture's top-left corner lands on the screen.
        int left = centreX - toPixels(explored, playerX);
        int top = centreY - toPixels(explored, playerY);
        Rectangle drawn = new Rectangle(left + fromColumn * PIXELS_PER_TILE, top + fromRow * PIXELS_PER_TILE,
                (toColumn - fromColumn) * PIXELS_PER_TILE, (toRow - fromRow) * PIXELS_PER_TILE);
        if (keepClear == null) {
            drawPart(canvas, drawn, new Rectangle(0, 0, Config.GAME_WIDTH, Config.GAME_HEIGHT), left, top);
        } else {
            // Left of the minimap, then under it: the minimap's corner stays as it is.
            drawPart(canvas, drawn, new Rectangle(0, 0, keepClear.x, Config.GAME_HEIGHT), left, top);
            int bottom = keepClear.y + keepClear.height;
            drawPart(canvas, drawn, new Rectangle(keepClear.x, bottom, Config.GAME_WIDTH - keepClear.x,
                    Config.GAME_HEIGHT - bottom), left, top);
        }

        if (explored.hasExploredExit()) {
            int x = left + (int) Math.round(explored.getExitColumn() * PIXELS_PER_TILE);
            int y = top + (int) Math.round(explored.getExitRow() * PIXELS_PER_TILE);
            if (isShown(x, y, keepClear)) {
                canvas.drawPolygon(xs(x, EXIT_HALF + 1), ys(y, EXIT_HALF + 1), Minimap.EXIT_EDGE);
                canvas.drawPolygon(xs(x, EXIT_HALF), ys(y, EXIT_HALF), Minimap.EXIT_MARK);
                lastExit = new Point(x, y);
            }
        }
        int tileSize = explored.getMap().getTileSize();
        if (!Double.isNaN(waypointX) && explored.isExplored((int) Math.floor(waypointX / tileSize),
                (int) Math.floor(waypointY / tileSize))) {
            int x = left + toPixels(explored, waypointX);
            int y = top + toPixels(explored, waypointY);
            if (isShown(x, y, keepClear)) {
                // The icon has its own dark rim, so no outline is added.
                canvas.drawImage(waypointIcon, x - waypointIcon.getWidth() / 2, y - waypointIcon.getHeight() / 2);
                lastWaypoint = new Point(x, y);
            }
        }
        for (Npc npc : npcs) {
            if (npc.isDead() || !explored.isExplored((int) Math.floor(npc.getFeetX() / tileSize),
                    (int) Math.floor(npc.getFeetY() / tileSize))) {
                continue;
            }
            int x = left + toPixels(explored, npc.getFeetX());
            int y = top + toPixels(explored, npc.getFeetY());
            if (isShown(x, y, keepClear)) {
                canvas.drawCircle(x - NPC_DOT / 2 - 1, y - NPC_DOT / 2 - 1, NPC_DOT + 2, EDGE);
                canvas.drawCircle(x - NPC_DOT / 2, y - NPC_DOT / 2, NPC_DOT, NPC_MARK);
                lastNpcDots.add(npc.getName() + " at (" + x + ", " + y + ")");
            }
        }
        Minimap.drawPlayer(canvas, centreX, centreY, facing);
    }

    // One part of the screen: the explored picture where it overlaps that part.
    private void drawPart(Canvas canvas, Rectangle drawn, Rectangle part, int left, int top) {
        Rectangle area = drawn.intersection(part);
        if (area.isEmpty()) {
            return;
        }
        canvas.drawImage(picture, new Rectangle(area.x - left, area.y - top, area.width, area.height), area.x, area.y);
    }

    // On the screen, and not under the minimap.
    private static boolean isShown(int x, int y, Rectangle keepClear) {
        return x >= 0 && y >= 0 && x < Config.GAME_WIDTH && y < Config.GAME_HEIGHT
                && (keepClear == null || !keepClear.contains(x, y));
    }

    private static int[] xs(int x, int half) {
        return new int[]{x, x + half, x, x - half};
    }

    private static int[] ys(int y, int half) {
        return new int[]{y - half, y, y + half, y};
    }

    // A world position in the overlay picture's pixels.
    private static int toPixels(ExploredArea explored, double world) {
        return (int) Math.round(world * PIXELS_PER_TILE / explored.getMap().getTileSize());
    }

    // Scales the tiles explored since the last frame into the picture (the block the
    // explored area gives). The first time it shows in a zone, the whole explored part is
    // scaled; until then nothing is made.
    private void bringUpToDate(ExploredArea explored) {
        Rectangle block;
        if (explored != pictureFor) {
            if (!visible) {
                return;
            }
            ZoneMap map = explored.getMap();
            pictureFor = explored;
            picture = new BufferedImage(map.getColumns() * PIXELS_PER_TILE, map.getRows() * PIXELS_PER_TILE,
                    BufferedImage.TYPE_INT_ARGB_PRE);
            fromColumn = 0;
            fromRow = 0;
            toColumn = 0;
            toRow = 0;
            explored.takeRevealed();
            block = explored.getExploredBounds();
        } else {
            block = explored.takeRevealed();
        }
        if (block != null) {
            scale(explored, block.x, block.y, block.x + block.width, block.y + block.height);
        }
    }

    // Copies a block of tiles (end excluded) from the explored picture, scaled up and faded,
    // replacing what the picture had there.
    private void scale(ExploredArea explored, int fromX, int fromY, int toX, int toY) {
        ZoneMap map = explored.getMap();
        fromX = Math.max(0, fromX);
        fromY = Math.max(0, fromY);
        toX = Math.min(map.getColumns(), toX);
        toY = Math.min(map.getRows(), toY);
        if (toX <= fromX || toY <= fromY) {
            return;
        }
        recomposeCount++;
        // The block is faded by hand at the explored picture's size, then scaled up by Java's
        // plain scaled copy: its general scaling with an extra alpha took about 50 ms for the
        // walked beach.
        int source = ExploredArea.PIXELS_PER_TILE;
        int sourceWidth = (toX - fromX) * source;
        int sourceHeight = (toY - fromY) * source;
        // The explored picture is TYPE_INT_ARGB: its data elements are its ARGB colours.
        int[] pixels = (int[]) explored.getPicture().getRaster().getDataElements(fromX * source, fromY * source,
                sourceWidth, sourceHeight, null);
        // Each pixel at OPACITY of its alpha and premultiplied, as the picture keeps them.
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = faded(pixels[i]);
        }
        BufferedImage block = new BufferedImage(sourceWidth, sourceHeight, BufferedImage.TYPE_INT_ARGB_PRE);
        block.getRaster().setDataElements(0, 0, sourceWidth, sourceHeight, pixels);
        Graphics2D graphics = picture.createGraphics();
        // Src: the block replaces what was there (see-through stays see-through).
        graphics.setComposite(AlphaComposite.Src);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(block, fromX * PIXELS_PER_TILE, fromY * PIXELS_PER_TILE,
                (toX - fromX) * PIXELS_PER_TILE, (toY - fromY) * PIXELS_PER_TILE, null);
        graphics.dispose();
        if (toColumn == 0) {
            fromColumn = fromX;
            fromRow = fromY;
            toColumn = toX;
            toRow = toY;
        } else {
            fromColumn = Math.min(fromColumn, fromX);
            fromRow = Math.min(fromRow, fromY);
            toColumn = Math.max(toColumn, toX);
            toRow = Math.max(toRow, toY);
        }
    }

    // A colour (ARGB) at OPACITY of its alpha, premultiplied.
    private static int faded(int argb) {
        int alpha = Math.round((argb >>> 24) * OPACITY);
        if (alpha == 0) {
            return 0;
        }
        int red = ((argb >> 16) & 0xFF) * alpha / 255;
        int green = ((argb >> 8) & 0xFF) * alpha / 255;
        int blue = (argb & 0xFF) * alpha / 255;
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    // Test hooks.

    public int getRecomposeCount() {
        return recomposeCount;
    }

    public double getSlowestUpdateMillis() {
        return slowestUpdateNanos / 1e6;
    }

    // Explored tiles inside the screen (as drawn at PIXELS_PER_TILE around the player).
    public int tilesOnScreen(ExploredArea explored, double playerX, double playerY) {
        int tileSize = explored.getMap().getTileSize();
        double halfWidth = Config.GAME_WIDTH / 2.0 / PIXELS_PER_TILE;
        double halfHeight = Config.GAME_HEIGHT / 2.0 / PIXELS_PER_TILE;
        double column = playerX / tileSize;
        double row = playerY / tileSize;
        int count = 0;
        for (int y = (int) Math.floor(row - halfHeight); y <= (int) Math.ceil(row + halfHeight); y++) {
            for (int x = (int) Math.floor(column - halfWidth); x <= (int) Math.ceil(column + halfWidth); x++) {
                if (explored.isExplored(x, y)) {
                    count++;
                }
            }
        }
        return count;
    }

    // The overlay picture's opacity at a tile's middle (0 to 1), or 0 if nothing is drawn there.
    public double drawnOpacityAt(int column, int row) {
        if (picture == null) {
            return 0;
        }
        int x = column * PIXELS_PER_TILE + PIXELS_PER_TILE / 2;
        int y = row * PIXELS_PER_TILE + PIXELS_PER_TILE / 2;
        if (x < 0 || y < 0 || x >= picture.getWidth() || y >= picture.getHeight()) {
            return 0;
        }
        return (picture.getRGB(x, y) >>> 24) / 255.0;
    }

    // Where the last frame drew the exit diamond and the waypoint icon (null: not drawn).
    public Point getLastExit() {
        return lastExit;
    }

    public Point getLastWaypoint() {
        return lastWaypoint;
    }

    // "Name at (x, y)" for each NPC dot the last frame drew.
    public List<String> getLastNpcDots() {
        return List.copyOf(lastNpcDots);
    }
}
