package Exile.world;

import Exile.GameFiles;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

// The fixed layout of a zone: a grid of tiles read from a text file, one character per tile.
//   .  floor      #  rock or cliff      ~  water      P  player spawn      E  exit
// Positions are in world pixels; (0, 0) is the top-left corner of the map.
public class ZoneMap {
    public static final char FLOOR = '.';
    public static final char ROCK = '#';
    public static final char WATER = '~';
    public static final char SPAWN = 'P';
    public static final char EXIT = 'E';

    // Each map file is read once, however many times the zone is entered.
    private static final ConcurrentHashMap<String, ZoneMap> LOADED = new ConcurrentHashMap<>();

    private final String name;
    private final char[][] tiles;
    private final int tileSize;
    private final int columns;
    private final int rows;
    private final Properties settings;
    private final List<Point> floorTiles = new ArrayList<>();
    private final Color ambient;
    private Point spawnTile;
    // The middle of the exit tiles (world pixels), or NaN when the map has none.
    private double exitX = Double.NaN;
    private double exitY = Double.NaN;

    // name: the map files in resources/maps without extension, e.g. "twilight_strand"
    public static ZoneMap load(String name) {
        return LOADED.computeIfAbsent(name, ZoneMap::new);
    }

    // Forgets a map no kept instance uses (see ZoneResources); the next load reads it again.
    static void release(String name) {
        LOADED.remove(name);
    }

    static int loadedCount() {
        return LOADED.size();
    }

    private ZoneMap(String name) {
        this.name = name;
        settings = GameFiles.readProperties("maps/" + name + ".properties");
        tileSize = GameFiles.number(settings, "tileSize");
        columns = GameFiles.number(settings, "columns");
        rows = GameFiles.number(settings, "rows");
        ambient = readAmbient(settings.getProperty("ambient"));

        List<String> lines = GameFiles.readLines("maps/" + name + ".map");
        if (lines.size() < rows) {
            throw new RuntimeException("Map " + name + " has " + lines.size() + " rows, expected " + rows);
        }
        tiles = new char[rows][columns];
        double exitColumns = 0;
        double exitRows = 0;
        int exits = 0;
        for (int row = 0; row < rows; row++) {
            String line = lines.get(row);
            if (line.length() < columns) {
                throw new RuntimeException("Map " + name + ", row " + row + " is too short");
            }
            for (int column = 0; column < columns; column++) {
                char tile = line.charAt(column);
                tiles[row][column] = tile;
                if (tile == SPAWN) {
                    spawnTile = new Point(column, row);
                }
                if (tile == FLOOR) {
                    floorTiles.add(new Point(column, row));
                }
                if (tile == EXIT) {
                    exitColumns += column + 0.5;
                    exitRows += row + 0.5;
                    exits++;
                }
            }
        }
        if (exits > 0) {
            exitX = exitColumns / exits * tileSize;
            exitY = exitRows / exits * tileSize;
        }
        if (spawnTile == null) {
            throw new RuntimeException("Map " + name + " has no player spawn (P)");
        }
        findExits();
    }

    // One zone exit: a group of touching E tiles and where it leads. The map's settings say,
    // for the groups from left to right ("exits": target area ids separated by commas), and
    // per target area: "exitLock.<id>" (a quest flag the exit needs), "exitNoReturn.<id>=true"
    // (the area can't be entered again from here), "exitOpenLine.<id>" (said when it opens),
    // "exitArt.<id>" (the object standing on it, ExitArt), "exitGround.<id>" (a picture lying on the
    // ground there, under the characters) and "exitTorch.<id>=dx,dy,height[,fire][;...]" (flames
    // burning by it: the ground point under each, in pixels from the exit's centre, and the flame's
    // height above it; a flame on a post of the gateway, or "fire": a camp fire on the ground).
    public static final class Exit {
        private final List<Point> tiles;
        private final double centreX;
        private final double centreY;
        private final String target;
        private final String lock;
        private final boolean noReturn;
        private final String openLine;
        private final String art;
        private final String ground;
        private final List<Flame> flames;

        private Exit(List<Point> tiles, double centreX, double centreY, String target, String lock,
                     boolean noReturn, String openLine, String art, String ground, List<Flame> flames) {
            this.tiles = List.copyOf(tiles);
            this.centreX = centreX;
            this.centreY = centreY;
            this.target = target;
            this.lock = lock;
            this.noReturn = noReturn;
            this.openLine = openLine;
            this.art = art;
            this.ground = ground;
            this.flames = List.copyOf(flames);
        }

        // The pictures drawn at the exit ("<closed>[,<open>]", see ExitArt), or null: not drawn.
        public String getArt() {
            return art;
        }

        // The picture lying on the ground at the exit (a ramp), or null.
        public String getGround() {
            return ground;
        }

        // The flames burning by the exit (world pixels), maybe none.
        public List<Flame> getFlames() {
            return flames;
        }

        // Tiles (column, row).
        public List<Point> getTiles() {
            return tiles;
        }

        public double getCentreX() {
            return centreX;
        }

        public double getCentreY() {
            return centreY;
        }

        // The area id it leads to, or null when the settings don't say.
        public String getTarget() {
            return target;
        }

        // The quest flag needed to use it, or null.
        public String getLock() {
            return lock;
        }

        public boolean isNoReturn() {
            return noReturn;
        }

        // A line shown when the lock opens, or null.
        public String getOpenLine() {
            return openLine;
        }
    }

    // A flame by an exit: the ground point under it (its light spreads from there) and the point
    // where it burns (world pixels); fire: a camp fire on the ground, drawn with its flames rising
    // from the logs (TorchLight), not only a torch's glow.
    public record Flame(int groundX, int groundY, int flameX, int flameY, boolean fire) {
    }

    private final List<Exit> exits = new ArrayList<>();

    // Groups the E tiles (touching, diagonals too) and gives each group its target.
    private void findExits() {
        boolean[][] seen = new boolean[rows][columns];
        List<List<Point>> groups = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (tiles[row][column] != EXIT || seen[row][column]) {
                    continue;
                }
                List<Point> group = new ArrayList<>();
                java.util.ArrayDeque<Point> open = new java.util.ArrayDeque<>();
                open.add(new Point(column, row));
                seen[row][column] = true;
                while (!open.isEmpty()) {
                    Point tile = open.poll();
                    group.add(tile);
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            int c = tile.x + dx;
                            int r = tile.y + dy;
                            if (tileAtCell(c, r) == EXIT && !seen[r][c]) {
                                seen[r][c] = true;
                                open.add(new Point(c, r));
                            }
                        }
                    }
                }
                groups.add(group);
            }
        }
        // From left to right, as the settings list them.
        groups.sort(java.util.Comparator.comparingDouble(ZoneMap::middleColumn));
        String[] targets = settings.getProperty("exits", "").trim().split(",");
        for (int i = 0; i < groups.size(); i++) {
            List<Point> group = groups.get(i);
            double sumX = 0;
            double sumY = 0;
            for (Point tile : group) {
                sumX += centerX(tile);
                sumY += centerY(tile);
            }
            String target = i < targets.length && !targets[i].isBlank() ? targets[i].trim() : null;
            String lock = target == null ? null : blankToNull(settings.getProperty("exitLock." + target));
            boolean noReturn = target != null
                    && Boolean.parseBoolean(settings.getProperty("exitNoReturn." + target, "false").trim());
            String openLine = target == null ? null : blankToNull(settings.getProperty("exitOpenLine." + target));
            String art = target == null ? null : blankToNull(settings.getProperty("exitArt." + target));
            double centreX = sumX / group.size();
            double centreY = sumY / group.size();
            String ground = target == null ? null : blankToNull(settings.getProperty("exitGround." + target));
            List<Flame> flames = new ArrayList<>();
            String flameValue = target == null ? null : blankToNull(settings.getProperty("exitTorch." + target));
            if (flameValue != null) {
                for (String spot : flameValue.split(";")) {
                    String[] fields = spot.split(",");
                    int x = (int) Math.round(centreX) + Integer.parseInt(fields[0].trim());
                    int y = (int) Math.round(centreY) + Integer.parseInt(fields[1].trim());
                    boolean fire = fields.length > 3 && fields[3].trim().equals("fire");
                    flames.add(new Flame(x, y, x, y - Integer.parseInt(fields[2].trim()), fire));
                }
            }
            exits.add(new Exit(group, centreX, centreY, target, lock, noReturn, openLine, art, ground, flames));
        }
    }

    private static double middleColumn(List<Point> group) {
        double sum = 0;
        for (Point tile : group) {
            sum += tile.x;
        }
        return sum / group.size();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    // The zone's exits, from left to right.
    public List<Exit> getExits() {
        return java.util.Collections.unmodifiableList(exits);
    }

    // The exit whose tile is at a world point, or null.
    public Exit exitAtPoint(double worldX, double worldY) {
        if (!isExit(worldX, worldY)) {
            return null;
        }
        Point cell = new Point((int) Math.floor(worldX / tileSize), (int) Math.floor(worldY / tileSize));
        for (Exit exit : exits) {
            if (exit.tiles.contains(cell)) {
                return exit;
            }
        }
        return null;
    }

    // The exit with a tile within `reach` world pixels of a point (on it: 0), the nearest, or null.
    public Exit exitNear(double worldX, double worldY, double reach) {
        Exit best = null;
        double bestDistance = reach;
        for (Exit exit : exits) {
            double distance = distanceTo(exit, worldX, worldY);
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = exit;
            }
        }
        return best;
    }

    // Distance from a world point to the nearest edge of an exit's tiles (0 inside one).
    public double distanceTo(Exit exit, double worldX, double worldY) {
        double best = Double.MAX_VALUE;
        for (Point tile : exit.tiles) {
            double left = tile.x * tileSize;
            double top = tile.y * tileSize;
            double dx = Math.max(Math.max(left - worldX, 0), worldX - (left + tileSize));
            double dy = Math.max(Math.max(top - worldY, 0), worldY - (top + tileSize));
            best = Math.min(best, Math.hypot(dx, dy));
        }
        return best;
    }

    // The middle of the exit's tile nearest a world point.
    public double[] nearestTileCentre(Exit exit, double worldX, double worldY) {
        Point nearest = exit.tiles.get(0);
        for (Point tile : exit.tiles) {
            if (Math.hypot(centerX(tile) - worldX, centerY(tile) - worldY)
                    < Math.hypot(centerX(nearest) - worldX, centerY(nearest) - worldY)) {
                nearest = tile;
            }
        }
        return new double[]{centerX(nearest), centerY(nearest)};
    }

    // Where a player coming from that area arrives: the settings' "entrance.<area id>"
    // ("P" for the spawn, or "column,row"); the spawn when there is none.
    public double[] entranceFrom(String areaId) {
        String value = areaId == null ? null : blankToNull(settings.getProperty("entrance." + areaId));
        if (value == null || value.equals(String.valueOf(SPAWN))) {
            return new double[]{getSpawnX(), getSpawnY()};
        }
        String[] parts = value.split(",");
        Point tile = new Point(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()));
        return new double[]{centerX(tile), centerY(tile)};
    }

    // True if the map lists an entrance for players coming from that area.
    public boolean hasEntranceFrom(String areaId) {
        return blankToNull(settings.getProperty("entrance." + areaId)) != null;
    }

    public boolean isWalkable(double worldX, double worldY) {
        char tile = tileAt(worldX, worldY);
        return tile == FLOOR || tile == SPAWN || tile == EXIT;
    }

    public boolean isExit(double worldX, double worldY) {
        return tileAt(worldX, worldY) == EXIT;
    }

    // Tile at a world position; anything outside the map counts as rock.
    public char tileAt(double worldX, double worldY) {
        int column = (int) Math.floor(worldX / tileSize);
        int row = (int) Math.floor(worldY / tileSize);
        if (column < 0 || row < 0 || column >= columns || row >= rows) {
            return ROCK;
        }
        return tiles[row][column];
    }

    // Tile at a grid position (column, row); outside the map counts as rock.
    public char tileAtCell(int column, int row) {
        if (column < 0 || row < 0 || column >= columns || row >= rows) {
            return ROCK;
        }
        return tiles[row][column];
    }

    public int getColumns() {
        return columns;
    }

    public int getRows() {
        return rows;
    }

    public double getSpawnX() {
        return (spawnTile.x + 0.5) * tileSize;
    }

    public double getSpawnY() {
        return (spawnTile.y + 0.5) * tileSize;
    }

    public boolean hasExit() {
        return !Double.isNaN(exitX);
    }

    // The middle of the exit tiles (the end of the zone's route).
    public double getExitX() {
        return exitX;
    }

    public double getExitY() {
        return exitY;
    }

    // Every plain floor tile (column, row), for placing monsters and objects.
    public List<Point> getFloorTiles() {
        return floorTiles;
    }

    public double centerX(Point tile) {
        return (tile.x + 0.5) * tileSize;
    }

    public double centerY(Point tile) {
        return (tile.y + 0.5) * tileSize;
    }

    public String getName() {
        return name;
    }

    public int getTileSize() {
        return tileSize;
    }

    public int getWorldWidth() {
        return columns * tileSize;
    }

    public int getWorldHeight() {
        return rows * tileSize;
    }

    // Colour laid over everything in the zone for its mood (evening, cave...), or null.
    // Each picture is tinted with it once when loaded, not every frame.
    public Color getAmbient() {
        return ambient;
    }

    // The light around the player: "inner radius,outer radius,share kept at the edge" (screen
    // pixels, 0-1), or null for an evenly lit zone.
    public double[] getLightPool() {
        String value = settings.getProperty("lightPool");
        if (value == null || value.isBlank()) {
            return null;
        }
        String[] parts = value.split(",");
        return new double[]{Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim()),
                Double.parseDouble(parts[2].trim())};
    }

    // "red,green,blue,strength" (0-255 each).
    private static Color readAmbient(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String[] parts = value.split(",");
        return new Color(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()),
                Integer.parseInt(parts[2].trim()), Integer.parseInt(parts[3].trim()));
    }

    public Properties getSettings() {
        return settings;
    }
}
