package Exile.ui;

import Exile.world.ExploredArea;
import Exile.world.ZoneMap;
import Engine.Canvas;
import Engine.Config;
import Engine.Facing;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.image.BufferedImage;

// The minimap in the top right corner, as in PoE: the explored part of the zone around the
// player, centred on the player and gliding with it, inside the game's corner map art
// (CornerMapBackground under the map, CornerMapForeground over it), its edge fading into
// the game view.
// M shows or hides it; the game keeps one for every zone, so the choice stays.
public class Minimap {
    private static final String ART = "poe/ui/hud/";
    // The art is 402 x 402, scaled once to the size the game shows: measured on the real HUD
    // (C:\Projects\poe-extract\HUD screenshot.png scaled to 1080p, and YouTube Sg2dehWquGg at 2:50,
    // native 1080p) the corner minimap is a square of about 272 x 270 px from x 1642 to 1914 and
    // y 7 to 277, 6 px from the right edge (spec 080; it was 250 px, 26 px from the edge).
    public static final int SIZE = 270;
    // Room between the minimap and the right edge of the screen, and its top.
    public static final int MARGIN = 6;
    public static final int TOP = 7;
    // Screen pixels per tile (32 world px): the panel shows about 60 x 60 tiles, a bit
    // under two screens of the zone, and the patch revealed at the spawn fills about two
    // thirds of it.
    private static final int TILE_PIXELS = ExploredArea.PIXELS_PER_TILE;
    // Width of the panel's soft edge: the whole panel fades out over this many pixels.
    // The real minimap's square has a firm edge (the frames above): only a short fade.
    private static final int FADE = 8;
    private static final Color MARKER = new Color(255, 255, 255);
    private static final Color MARKER_EDGE = new Color(0, 0, 0, 220);
    private static final Color MARKER_POINT = new Color(255, 240, 150);

    private final BufferedImage background = loadScaled("CornerMapBackground");
    private final BufferedImage foreground = loadScaled("CornerMapForeground");
    private final BufferedImage fade = makeFade();
    private boolean visible = true;
    // The panel with the map in it, made again only when the map has moved a whole screen
    // pixel or more is explored: blending the pictures every frame would cost much more.
    // (Premultiplied: Java draws it over the game faster.)
    private final BufferedImage composed = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB_PRE);
    // Forgotten when the zone is left (forget): the minimap lasts the whole game and mustn't
    // keep a dropped zone's map alive.
    private ExploredArea composedFor;
    private int composedX = Integer.MIN_VALUE;
    private int composedY;
    private int composedCount;
    // The door and waypoint icons in the composed panel (screen points), kept until the next compose.
    private final MapMarks marks = new MapMarks();

    // Lets go of the zone it last drew (called when the player leaves it); the next draw
    // composes the panel again.
    public void forget() {
        composedFor = null;
        marks.clear();
    }

    public void toggle() {
        visible = !visible;
    }

    public boolean isVisible() {
        return visible;
    }

    // The panel's place on the screen (the overlay map leaves it clear).
    public static Rectangle bounds() {
        return new Rectangle(Config.GAME_WIDTH - SIZE - MARGIN, TOP, SIZE, SIZE);
    }

    // Lowest screen line the minimap uses, so texts can go under it.
    public static int bottom() {
        return TOP + SIZE;
    }

    // Draws the explored tiles inside the panel, a door on each explored exit, the waypoint
    // (waypointX/Y in world px, or NaN for none) once its tile is explored, and the player
    // marker. The player stays at the middle and the map moves under it one screen pixel at a
    // time (an eighth of a tile), so it glides instead of jumping a tile at once.
    public void draw(Canvas canvas, ExploredArea explored, double playerX, double playerY, Facing facing,
                     double waypointX, double waypointY) {
        if (!visible) {
            // Nothing drawn: no marks, and the panel is composed afresh when it shows again.
            marks.clear();
            composedFor = null;
            return;
        }
        int left = Config.GAME_WIDTH - SIZE - MARGIN;
        // The player's place on the explored picture, in its pixels.
        double perPixel = (double) explored.getMap().getTileSize() / TILE_PIXELS;
        int x = (int) Math.round(playerX / perPixel);
        int y = (int) Math.round(playerY / perPixel);
        if (explored != composedFor || x != composedX || y != composedY || explored.getCount() != composedCount) {
            compose(explored, x, y, waypointX, waypointY);
        }
        canvas.drawImage(composed, left, TOP);
        drawPlayer(canvas, left + SIZE / 2, TOP + SIZE / 2, facing);
    }

    // The backdrop, the explored picture around the player's pixel, the door and waypoint
    // icons and the frame's fade, into the composed picture, then the soft edge. Only the part
    // of the explored picture inside the panel is drawn (at the same scale, so no resampling).
    private void compose(ExploredArea explored, int playerX, int playerY, double waypointX, double waypointY) {
        composedFor = explored;
        composedX = playerX;
        composedY = playerY;
        composedCount = explored.getCount();
        Graphics2D graphics = composed.createGraphics();
        graphics.setComposite(AlphaComposite.Clear);
        graphics.fillRect(0, 0, SIZE, SIZE);
        graphics.setComposite(AlphaComposite.SrcOver);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Canvas canvas = new Canvas(graphics);
        int centre = SIZE / 2;
        canvas.drawImage(background, 0, 0);

        BufferedImage picture = explored.getPicture();
        int fromX = Math.max(0, playerX - centre);
        int fromY = Math.max(0, playerY - centre);
        int toX = Math.min(picture.getWidth(), playerX - centre + SIZE);
        int toY = Math.min(picture.getHeight(), playerY - centre + SIZE);
        if (toX > fromX && toY > fromY) {
            canvas.drawImage(picture, new Rectangle(fromX, fromY, toX - fromX, toY - fromY),
                    centre + fromX - playerX, centre + fromY - playerY, toX - fromX, toY - fromY);
        }
        marks.clear();
        double perPixel = (double) explored.getMap().getTileSize() / TILE_PIXELS;
        for (ZoneMap.Exit exit : explored.getExploredExits()) {
            drawMark(canvas, MapMarks.DOOR, MapMarks.DOOR_ICON, explored, exit.getCentreX(), exit.getCentreY(),
                    perPixel, playerX, playerY, exit.getTarget());
        }
        int tileSize = explored.getMap().getTileSize();
        if (!Double.isNaN(waypointX) && explored.isExplored((int) Math.floor(waypointX / tileSize),
                (int) Math.floor(waypointY / tileSize))) {
            drawMark(canvas, MapMarks.WAYPOINT, MapMarks.WAYPOINT_ICON, explored, waypointX, waypointY, perPixel,
                    playerX, playerY, null);
        }
        canvas.drawImage(foreground, 0, 0);
        // The soft edge: everything keeps only as much of its alpha as the fade picture has.
        graphics.setComposite(AlphaComposite.DstIn);
        graphics.drawImage(fade, 0, 0, null);
        graphics.dispose();
    }

    // An icon centred on a world point, at its own size, while that point is inside the panel
    // clear of the soft edge (half the fade from each side).
    private void drawMark(Canvas canvas, String kind, BufferedImage icon, ExploredArea explored, double worldX,
                          double worldY, double perPixel, int playerX, int playerY, String target) {
        int centre = SIZE / 2;
        int x = centre + (int) Math.round(worldX / perPixel) - playerX;
        int y = centre + (int) Math.round(worldY / perPixel) - playerY;
        int limit = SIZE / 2 - FADE / 2;
        if (Math.abs(x - centre) > limit || Math.abs(y - centre) > limit) {
            return;
        }
        int tileSize = explored.getMap().getTileSize();
        marks.draw(canvas, kind, icon, x, y, Config.GAME_WIDTH - SIZE - MARGIN + x, TOP + y,
                (int) Math.floor(worldX / tileSize), (int) Math.floor(worldY / tileSize), target);
    }

    // The door and waypoint icons the panel shows now (screen points; none while hidden).
    public java.util.List<MapMarks.Mark> getMarks() {
        return marks.list();
    }

    // A small bright dot with a dark outline, and an arrow 8 px long and 3 px wide from its
    // edge toward where the player faces. The overlay map (OverlayMap) uses it too.
    static void drawPlayer(Canvas canvas, int x, int y, Facing facing) {
        double angle = Math.toRadians(facing.degrees());
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        int dotRadius = 3;
        int arrowLength = 8;
        // The arrow starts under the dot's outline, so it joins it.
        int fromX = x + (int) Math.round(cos * dotRadius);
        int fromY = y + (int) Math.round(sin * dotRadius);
        int tipX = x + (int) Math.round(cos * (dotRadius + arrowLength));
        int tipY = y + (int) Math.round(sin * (dotRadius + arrowLength));
        canvas.drawLine(fromX, fromY, tipX, tipY, 5, MARKER_EDGE);
        canvas.drawLine(fromX, fromY, tipX, tipY, 3, MARKER_POINT);
        // A 2 px stroke on a circle 1 px out: the outline covers the 2 px around the dot.
        canvas.drawCircleOutline(x - dotRadius - 1, y - dotRadius - 1, 2 * dotRadius + 2, 2, MARKER_EDGE);
        canvas.drawCircle(x - dotRadius, y - dotRadius, 2 * dotRadius, MARKER);
    }

    private static BufferedImage loadScaled(String name) {
        return ImageLoader.scaled(ImageLoader.load(ART + name + ".png"), SIZE, SIZE);
    }

    // An alpha mask the size of the panel: opaque inside, going smoothly to nothing over
    // the last FADE pixels toward each side (made once).
    private static BufferedImage makeFade() {
        BufferedImage mask = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int toSide = Math.min(Math.min(x, SIZE - 1 - x), Math.min(y, SIZE - 1 - y));
                double t = Math.min(1.0, (toSide + 0.5) / FADE);
                // Smoothstep, so the fade has no visible start line.
                double alpha = t * t * (3 - 2 * t);
                mask.setRGB(x, y, (int) Math.round(alpha * 255) << 24 | 0xFFFFFF);
            }
        }
        return mask;
    }
}
