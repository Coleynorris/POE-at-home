package Exile.world;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

// Spec 115: the blocked-cell audit. Walks every cell of a zone's walking grid (PathFinder),
// asks why a blocked cell is blocked, and sorts it by what is drawn there:
//   cliff        the terrain is not sand where the body would stand, and rock is painted there
//   water        the same, with water painted there (the sea and its foam edge)
//   object       a solid object's footprint, under its drawn picture (an opaque pixel within
//                Decoration.FOOT_REACH px of the footprint point the body touches)
//   border       outside the map (drawn black)
//   unexplained  blocked while sand (or sand in shadow) is drawn there, or a footprint no
//                picture covers: an invisible wall
// The unexplained cells that touch (8 neighbours) form one place. Used by capture scenarios
// only; it reads the look the switches give now (Terrain.invisibleWallsLook).
public final class WalkAudit {
    static final String[] CLASSES = {"cliff", "water", "object", "border", "unexplained"};
    private static final int CLIFF = 0;
    private static final int WATER = 1;
    private static final int OBJECT = 2;
    private static final int BORDER = 3;
    private static final int UNEXPLAINED = 4;

    // One place: unexplained cells that touch.
    public record Place(int number, double centreX, double centreY, List<Integer> cells, String cause) {
    }

    final String zone;
    public final int columns;
    final int rows;
    public final int cellSize;
    public final int blocked;
    public final int[] counts = new int[CLASSES.length];
    // Class of each cell, -1 when walkable.
    public final byte[] classes;
    public final List<Place> places = new ArrayList<>();
    final double millis;
    private final String[] causes;

    private WalkAudit(String zone, int columns, int rows, int cellSize, byte[] classes, String[] causes,
                      int blocked, double millis) {
        this.zone = zone;
        this.columns = columns;
        this.rows = rows;
        this.cellSize = cellSize;
        this.classes = classes;
        this.causes = causes;
        this.blocked = blocked;
        this.millis = millis;
        for (byte value : classes) {
            if (value >= 0) {
                counts[value]++;
            }
        }
        groupPlaces();
    }

    static WalkAudit run(ZoneMap map, Ground ground, int cellSize, double radius) {
        long start = System.nanoTime();
        Terrain terrain = ground.getTerrain();
        ZoneObjects objects = ground.getObjects();
        boolean hiddenWalls = Terrain.invisibleWallsLook();
        int columns = map.getWorldWidth() / cellSize;
        int rows = map.getWorldHeight() / cellSize;
        byte[] classes = new byte[columns * rows];
        String[] causes = new String[columns * rows];
        int blocked = 0;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int cell = row * columns + column;
                double x = (column + 0.5) * cellSize;
                double y = (row + 0.5) * cellSize;
                if (ground.canStandAt(x, y, radius)) {
                    classes[cell] = -1;
                    continue;
                }
                blocked++;
                classes[cell] = (byte) classify(map, terrain, objects, x, y, radius, hiddenWalls, causes, cell);
            }
        }
        return new WalkAudit(map.getName(), columns, rows, cellSize, classes, causes, blocked,
                (System.nanoTime() - start) / 1e6);
    }

    // The class of one blocked cell; an unexplained one's cause goes in causes[cell].
    private static int classify(ZoneMap map, Terrain terrain, ZoneObjects objects, double x, double y, double radius,
                                boolean hiddenWalls, String[] causes, int cell) {
        boolean outside = false;
        boolean cliff = false;
        boolean water = false;
        String hidden = null;
        for (double[] offset : Ground.BODY_POINTS) {
            double px = x + offset[0] * radius;
            double py = y + offset[1] * radius;
            if (px < 0 || py < 0 || px >= map.getWorldWidth() || py >= map.getWorldHeight()) {
                outside = true;
                continue;
            }
            if (terrain.isSand(px, py)) {
                continue;
            }
            // The body stops at this point: the ground must show why.
            int drawn = terrain.drawnAt(px, py, hiddenWalls);
            if (drawn == Terrain.DRAWN_CLIFF) {
                cliff = true;
            } else if (drawn == Terrain.DRAWN_WATER) {
                water = true;
            } else if (hidden == null) {
                hidden = "terrain not sand but painted as sand ("
                        + (drawn == Terrain.DRAWN_SHADOW ? "inner obstacle drawn as sand in shadow"
                        : "floor edge drawn over it") + "; map tile '" + map.tileAt(px, py) + "')";
            }
        }
        if (hidden != null) {
            causes[cell] = hidden;
            return UNEXPLAINED;
        }
        if (cliff) {
            return CLIFF;
        }
        if (water) {
            return WATER;
        }
        Decoration blocker = objects.blockerAt(x, y, radius);
        if (blocker != null) {
            // The footprint point the body touches must lie under the picture (Decoration.footDrawn).
            if (blocker.isFootDrawnAt(x, y)) {
                return OBJECT;
            }
            causes[cell] = (blocker.hasDrawnFootprint() ? "object footprint larger than its sprite: "
                    : "object footprint without a drawn sprite: ") + blocker.getName();
            return UNEXPLAINED;
        }
        if (outside) {
            return BORDER;
        }
        causes[cell] = "other: blocked with nothing found in the way";
        return UNEXPLAINED;
    }

    private void groupPlaces() {
        boolean[] seen = new boolean[classes.length];
        int[] queue = new int[classes.length];
        for (int start = 0; start < classes.length; start++) {
            if (seen[start] || classes[start] != UNEXPLAINED) {
                continue;
            }
            int head = 0;
            int tail = 0;
            queue[tail++] = start;
            seen[start] = true;
            while (head < tail) {
                int cell = queue[head++];
                int column = cell % columns;
                int row = cell / columns;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int c = column + dx;
                        int r = row + dy;
                        if (c < 0 || r < 0 || c >= columns || r >= rows) {
                            continue;
                        }
                        int next = r * columns + c;
                        if (!seen[next] && classes[next] == UNEXPLAINED) {
                            seen[next] = true;
                            queue[tail++] = next;
                        }
                    }
                }
            }
            List<Integer> cells = new ArrayList<>();
            double sumX = 0;
            double sumY = 0;
            Map<String, Integer> causeCounts = new TreeMap<>();
            for (int i = 0; i < tail; i++) {
                int cell = queue[i];
                cells.add(cell);
                sumX += (cell % columns + 0.5) * cellSize;
                sumY += (cell / columns + 0.5) * cellSize;
                causeCounts.merge(causes[cell], 1, Integer::sum);
            }
            String cause = null;
            for (Map.Entry<String, Integer> entry : causeCounts.entrySet()) {
                if (cause == null || entry.getValue() > causeCounts.get(cause)) {
                    cause = entry.getKey();
                }
            }
            places.add(new Place(places.size() + 1, sumX / tail, sumY / tail, cells, cause));
        }
        // The biggest places first, renumbered in that order.
        places.sort((a, b) -> Integer.compare(b.cells().size(), a.cells().size()));
        for (int i = 0; i < places.size(); i++) {
            Place place = places.get(i);
            places.set(i, new Place(i + 1, place.centreX(), place.centreY(), place.cells(), place.cause()));
        }
    }

    public int classAt(double worldX, double worldY) {
        int column = (int) Math.floor(worldX / cellSize);
        int row = (int) Math.floor(worldY / cellSize);
        if (column < 0 || row < 0 || column >= columns || row >= rows) {
            return BORDER;
        }
        return classes[row * columns + column];
    }

    public String causeAt(double worldX, double worldY) {
        int column = (int) Math.floor(worldX / cellSize);
        int row = (int) Math.floor(worldY / cellSize);
        if (column < 0 || row < 0 || column >= columns || row >= rows) {
            return "outside the map";
        }
        return causes[row * columns + column];
    }

    public static String className(int value) {
        return value < 0 ? "walkable" : CLASSES[value];
    }

    // The place a world point's cell belongs to, or null.
    public Place placeAt(double worldX, double worldY) {
        int column = (int) Math.floor(worldX / cellSize);
        int row = (int) Math.floor(worldY / cellSize);
        int cell = row * columns + column;
        for (Place place : places) {
            if (place.cells().contains(cell)) {
                return place;
            }
        }
        return null;
    }

    // One line: the zone, the grid, the blocked cells and the count per class.
    public String summary(String label) {
        Map<String, Integer> byClass = new LinkedHashMap<>();
        for (int i = 0; i < CLASSES.length; i++) {
            byClass.put(CLASSES[i], counts[i]);
        }
        return String.format(Locale.ROOT, "audit %s (%s): grid %d x %d cells of %d px, blocked cells %d, by class %s,"
                        + " places %d; audit took %.0f ms (under 2000 = %b)", zone, label, columns, rows, cellSize,
                blocked, byClass, places.size(), millis, millis < 2000);
    }

    // Where a place's cells are, as world pixels: {left, top, right, bottom}.
    public double[] bounds(Place place) {
        double[] box = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (int cell : place.cells()) {
            double x = (cell % columns) * cellSize;
            double y = (cell / columns) * cellSize;
            box[0] = Math.min(box[0], x);
            box[1] = Math.min(box[1], y);
            box[2] = Math.max(box[2], x + cellSize);
            box[3] = Math.max(box[3], y + cellSize);
        }
        return box;
    }
}
