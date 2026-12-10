package Exile.ui;

import Engine.Canvas;
import Engine.ImageLoader;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

// The icons the minimap and the overlay map put on a zone (an orange door on each explored
// exit, the waypoint's icon), and the marks a map drew in its last frame. As in PoE the icons
// keep their size on the screen whatever the map's scale. The entries are reused from frame to
// frame, so drawing the marks makes no new objects.
public final class MapMarks {
    public static final String DOOR = "door";
    public static final String WAYPOINT = "waypoint";
    // The door: the orange arch the real map draws on an exit, cut from a 2560 x 1440 frame of
    // Lioneye's Watch (C:\Projects\poe-extract\captures\1_1_town\overlay_1.png, the Coast exit's
    // arch at x 1428, y 456, 15 x 22 px); the game's minimap icon sheet is not in the UI atlas.
    public static final String DOOR_FILE = "poe/ui/hud/MapDoorIcon.png";
    // The waypoint: the atlas's only waypoint art (Art/2DArt/UIImages/InGame/WorldPanelWaypointIcon, 32 x 37).
    public static final String WAYPOINT_FILE = "poe/ui/hud/WorldPanelWaypointIcon.png";
    // Loaded once for every map and zone.
    static final BufferedImage DOOR_ICON = cutDoor(ImageLoader.load(DOOR_FILE));
    static final BufferedImage WAYPOINT_ICON = ImageLoader.load(WAYPOINT_FILE);

    // One drawn mark: its kind, the tile it marks, the exit's target area (null for the
    // waypoint), the icon's centre on the screen, its drawn size and the picture used.
    public record Mark(String kind, int column, int row, String target, int x, int y, int width, int height,
                       BufferedImage icon) {
        public String describe() {
            return kind + " at tile " + column + "," + row + (target == null ? "" : " -> " + target)
                    + ", drawn centred at (" + x + ", " + y + "), " + width + " x " + height + " px";
        }
    }

    // A reused entry: the same fields as Mark, written over each frame.
    private static final class Entry {
        String kind;
        int column;
        int row;
        String target;
        int x;
        int y;
        BufferedImage icon;
    }

    private final List<Entry> entries = new ArrayList<>();
    private int used;

    // Forgets the last frame's marks (the entries stay for the next one).
    void clear() {
        used = 0;
    }

    // Draws an icon centred on (x, y) of the canvas and keeps it as a mark at the screen point
    // (screenX, screenY) (the same unless the canvas is a picture drawn elsewhere later).
    void draw(Canvas canvas, String kind, BufferedImage icon, int x, int y, int screenX, int screenY,
              int column, int row, String target) {
        canvas.drawImage(icon, x - icon.getWidth() / 2, y - icon.getHeight() / 2);
        if (used == entries.size()) {
            entries.add(new Entry());
        }
        Entry entry = entries.get(used++);
        entry.kind = kind;
        entry.column = column;
        entry.row = row;
        entry.target = target;
        entry.x = screenX;
        entry.y = screenY;
        entry.icon = icon;
    }

    // The marks of the last frame (a copy).
    public List<Mark> list() {
        List<Mark> marks = new ArrayList<>(used);
        for (int i = 0; i < used; i++) {
            Entry e = entries.get(i);
            marks.add(new Mark(e.kind, e.column, e.row, e.target, e.x, e.y, e.icon.getWidth(), e.icon.getHeight(),
                    e.icon));
        }
        return marks;
    }

    // Entries made so far: it grows only when a frame draws more marks than any before.
    public int entriesMade() {
        return entries.size();
    }

    // The crop is a rectangle of the real map: only the arch is kept, its dark rim with it,
    // and the map around it is made see-through (the outline follows the arch in the crop:
    // a pointed top, small shoulders at a third of its height, straight sides).
    static BufferedImage cutDoor(BufferedImage crop) {
        int width = crop.getWidth();
        int height = crop.getHeight();
        BufferedImage door = ImageLoader.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
        Graphics2D graphics = door.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(Color.WHITE);
        graphics.fill(archOutline(width, height));
        // Keeps the crop only where the outline is.
        graphics.setComposite(AlphaComposite.SrcIn);
        graphics.drawImage(crop, 0, 0, null);
        graphics.dispose();
        return door;
    }

    // The arch's outline in a width x height box, measured on the 15 x 22 crop at 20 times.
    static Shape archOutline(int width, int height) {
        double sx = width / 15.0;
        double sy = height / 22.0;
        Path2D.Double arch = new Path2D.Double();
        arch.moveTo(7.5 * sx, 0);
        arch.quadTo(2.5 * sx, 1.5 * sy, 1.2 * sx, 7 * sy);
        arch.lineTo(0.2 * sx, 7.6 * sy);
        arch.lineTo(0.2 * sx, 9.6 * sy);
        arch.lineTo(1.2 * sx, 10.2 * sy);
        arch.lineTo(1.2 * sx, 21 * sy);
        arch.lineTo(13.8 * sx, 21 * sy);
        arch.lineTo(13.8 * sx, 10.2 * sy);
        arch.lineTo(14.8 * sx, 9.6 * sy);
        arch.lineTo(14.8 * sx, 7.6 * sy);
        arch.lineTo(13.8 * sx, 7 * sy);
        arch.quadTo(12.5 * sx, 1.5 * sy, 7.5 * sx, 0);
        arch.closePath();
        return arch;
    }
}
