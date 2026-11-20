package Exile;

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
