package Exile.world;

import java.awt.*;
import java.awt.image.BufferedImage;

// The part of a zone the player has seen (fog of war), for the minimap. Kept by the zone's
// AreaInstance, so leaving and coming back finds it as it was.
// Next to the mask it keeps a picture of the zone at the minimap's scale (four pixels per
// tile), where only the explored tiles are painted (the rest is see-through): the minimap
// draws part of it instead of walking through the tiles every frame.
// As in PoE, the walkable ground is the light part and rock and cliffs are near black;
// water is a dark blue, and the shore gets a thin bright line. The explored part simply
// stops at the fog, with no line along it.
public class ExploredArea {
    // Tiles within this distance of the player become explored (in tiles: 20 x 32 = 640
    // world px, a bit more than the 540 px the screen shows above and below the player).
    public static final int REVEAL_RADIUS = 20;
    // Picture pixels per tile, the same as the minimap's scale, so it is drawn unscaled;
    // the shore line takes one of the four.
    public static final int PIXELS_PER_TILE = 4;
    // Tile colours, a little see-through so the minimap's backdrop shows under them.
    private static final Color FLOOR = new Color(0xD2, 0xCC, 0xBA, 210);
    private static final Color SHORE = new Color(252, 248, 236, 255);
    private static final Color ROCK = new Color(0x0E, 0x10, 0x12, 235);
    private static final Color WATER = new Color(0x24, 0x39, 0x5F, 220);
    private static final Color EXIT = new Color(255, 205, 60, 255);

    private final ZoneMap map;
    private final int columns;
    private final int rows;
    private final boolean[] explored;
    private final BufferedImage picture;
    private int count;
    // The tile the player was last revealed from: nothing new to reveal while it is the same.
    private int lastColumn = -1;
    private int lastRow = -1;
    // Sum and number of the explored exit tiles, for the exit marker (their middle).
    private long exitColumns;
    private long exitRows;
    private int exitCount;
    // The block of tiles revealed since the last takeRevealed (end excluded; empty when
    // fromColumn > toColumn), so the overlay map scales only that part again.
    private int revealedFromColumn = Integer.MAX_VALUE;
    private int revealedFromRow = Integer.MAX_VALUE;
    private int revealedToColumn = Integer.MIN_VALUE;
    private int revealedToRow = Integer.MIN_VALUE;
    // The block of all explored tiles (end excluded), the same way.
    private int exploredFromColumn = Integer.MAX_VALUE;
    private int exploredFromRow = Integer.MAX_VALUE;
    private int exploredToColumn = Integer.MIN_VALUE;
    private int exploredToRow = Integer.MIN_VALUE;

    public ExploredArea(ZoneMap map) {
        this.map = map;
        columns = map.getColumns();
        rows = map.getRows();
        explored = new boolean[columns * rows];
        picture = new BufferedImage(columns * PIXELS_PER_TILE, rows * PIXELS_PER_TILE, BufferedImage.TYPE_INT_ARGB);
    }

    // Marks the tiles in a circle around a world position as explored. Only does work
    // when the position is on a new tile (a few hundred tiles, never the whole grid).
    public void revealAround(double worldX, double worldY) {
        int tileSize = map.getTileSize();
        int column = (int) Math.floor(worldX / tileSize);
        int row = (int) Math.floor(worldY / tileSize);
        if (column == lastColumn && row == lastRow) {
            return;
        }
        lastColumn = column;
        lastRow = row;
        int radiusSquared = REVEAL_RADIUS * REVEAL_RADIUS;
        for (int dy = -REVEAL_RADIUS; dy <= REVEAL_RADIUS; dy++) {
            int y = row + dy;
            if (y < 0 || y >= rows) {
                continue;
            }
            int half = (int) Math.sqrt(radiusSquared - dy * dy);
            int from = Math.max(0, column - half);
            int to = Math.min(columns - 1, column + half);
            for (int x = from; x <= to; x++) {
                reveal(x, y);
            }
        }
    }

    private void reveal(int column, int row) {
        int index = row * columns + column;
        if (explored[index]) {
            return;
        }
        explored[index] = true;
        count++;
        revealedFromColumn = Math.min(revealedFromColumn, column);
        revealedFromRow = Math.min(revealedFromRow, row);
        revealedToColumn = Math.max(revealedToColumn, column + 1);
        revealedToRow = Math.max(revealedToRow, row + 1);
        exploredFromColumn = Math.min(exploredFromColumn, column);
        exploredFromRow = Math.min(exploredFromRow, row);
        exploredToColumn = Math.max(exploredToColumn, column + 1);
        exploredToRow = Math.max(exploredToRow, row + 1);
        if (map.tileAtCell(column, row) == ZoneMap.EXIT) {
            exitColumns += column;
            exitRows += row;
            exitCount++;
        }
        paint(column, row);
    }

    // Paints one newly explored tile. Walkable ground gets the light line on each side that
    // faces water. That depends on the map only, so a tile never needs painting again.
    private void paint(int column, int row) {
        char tile = map.tileAtCell(column, row);
        int px = column * PIXELS_PER_TILE;
        int py = row * PIXELS_PER_TILE;
        if (!isWalkable(tile) || tile == ZoneMap.EXIT) {
            int colour = (tile == ZoneMap.ROCK ? ROCK : tile == ZoneMap.WATER ? WATER : EXIT).getRGB();
            for (int sy = 0; sy < PIXELS_PER_TILE; sy++) {
                for (int sx = 0; sx < PIXELS_PER_TILE; sx++) {
                    picture.setRGB(px + sx, py + sy, colour);
                }
            }
            return;
        }
        boolean shoreLeft = isWater(column - 1, row);
        boolean shoreRight = isWater(column + 1, row);
        boolean shoreUp = isWater(column, row - 1);
        boolean shoreDown = isWater(column, row + 1);
        int last = PIXELS_PER_TILE - 1;
        for (int sy = 0; sy < PIXELS_PER_TILE; sy++) {
            for (int sx = 0; sx < PIXELS_PER_TILE; sx++) {
                boolean shore = (sx == 0 && shoreLeft) || (sx == last && shoreRight)
                        || (sy == 0 && shoreUp) || (sy == last && shoreDown);
                picture.setRGB(px + sx, py + sy, (shore ? SHORE : FLOOR).getRGB());
            }
        }
    }

    private boolean isWater(int column, int row) {
        return map.tileAtCell(column, row) == ZoneMap.WATER;
    }

    private static boolean isWalkable(char tile) {
        return tile == ZoneMap.FLOOR || tile == ZoneMap.SPAWN || tile == ZoneMap.EXIT;
    }

    public boolean isExplored(int column, int row) {
        return column >= 0 && row >= 0 && column < columns && row < rows && explored[row * columns + column];
    }

    // Number of explored tiles.
    public int getCount() {
        return count;
    }

    // The zone at PIXELS_PER_TILE pixels per tile; unexplored tiles are see-through.
    public BufferedImage getPicture() {
        return picture;
    }

    // The block of tiles (x, y = first column and row) revealed since the last call, or null
    // if none; the next call starts afresh.
    public Rectangle takeRevealed() {
        if (revealedToColumn <= revealedFromColumn) {
            return null;
        }
        Rectangle block = new Rectangle(revealedFromColumn, revealedFromRow, revealedToColumn - revealedFromColumn,
                revealedToRow - revealedFromRow);
        revealedFromColumn = Integer.MAX_VALUE;
        revealedFromRow = Integer.MAX_VALUE;
        revealedToColumn = Integer.MIN_VALUE;
        revealedToRow = Integer.MIN_VALUE;
        return block;
    }

    // The block of tiles holding every explored tile, or null if none is.
    public Rectangle getExploredBounds() {
        if (exploredToColumn <= exploredFromColumn) {
            return null;
        }
        return new Rectangle(exploredFromColumn, exploredFromRow, exploredToColumn - exploredFromColumn,
                exploredToRow - exploredFromRow);
    }

    public boolean hasExploredExit() {
        return exitCount > 0;
    }

    // The middle of the explored exit tiles (in tiles, from the map's top-left corner).
    public double getExitColumn() {
        return exitCount == 0 ? 0 : (double) exitColumns / exitCount + 0.5;
    }

    public double getExitRow() {
        return exitCount == 0 ? 0 : (double) exitRows / exitCount + 0.5;
    }

    public ZoneMap getMap() {
        return map;
    }
}
