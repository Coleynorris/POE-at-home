package Exile.world;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;

// Finds a way around walls and objects (A* search) on a grid of small cells covering the
// zone. A cell is walkable when a body fits at its centre (same rule as movement, see
// Ground). The grid is built once per zone, during loading. Paths are straightened:
// waypoints that can be skipped in a straight line are dropped.
public class PathFinder {
    public static final int CELL = 24;
    // Size of the body the grid is made for (the player's; monsters are close enough).
    static final double BODY_RADIUS = 12;
    private static final double DIAGONAL = Math.sqrt(2);

    private static final ConcurrentHashMap<String, PathFinder> LOADED = new ConcurrentHashMap<>();

    private final int columns;
    private final int rows;
    private final boolean[] walkable;
    // Search state, reused between searches (a search only clears what it touched).
    private final float[] cost;
    private final int[] cameFrom;
    private final int[] visitedIn;
    private final boolean[] closed;
    private int search;
    // Monster searches allowed in the current update (see takeSearch).
    private int searchesLeft;
    // The barrels and chests of the instance the zone shows: the grid is shared by every
    // instance of the zone, so a cell they cover is tested when searched, not stored.
    private volatile List<Container> containers = List.of();

    public static PathFinder load(ZoneMap map, Ground ground) {
        return LOADED.computeIfAbsent(map.getName(), name -> new PathFinder(map, ground));
    }

    // Spec 115: why each cell of a zone's grid is blocked, by what is drawn there (WalkAudit).
    // Works the cells out again with the same rule as the grid, so the capture switch
    // (Terrain.invisibleWallsLook) can audit the look before the fixes.
    public static WalkAudit audit(ZoneMap map, Ground ground) {
        return WalkAudit.run(map, ground, CELL, BODY_RADIUS);
    }

    // Forgets a zone's grid once no kept instance uses it.
    static void release(String mapName) {
        LOADED.remove(mapName);
    }

    static int loadedCount() {
        return LOADED.size();
    }

    private PathFinder(ZoneMap map, Ground ground) {
        columns = map.getWorldWidth() / CELL;
        rows = map.getWorldHeight() / CELL;
        walkable = new boolean[columns * rows];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                walkable[row * columns + column] =
                        ground.canStandAt((column + 0.5) * CELL, (row + 0.5) * CELL, BODY_RADIUS);
            }
        }
        cost = new float[walkable.length];
        cameFrom = new int[walkable.length];
        visitedIn = new int[walkable.length];
        closed = new boolean[walkable.length];
    }

    // A path finder over a grid given cell by cell (true = open ground), row after row: for the unit
    // tests and for tools, with no map behind it.
    public static PathFinder ofGrid(int columns, int rows, boolean[] walkable) {
        return new PathFinder(columns, rows, walkable.clone());
    }

    private PathFinder(int columns, int rows, boolean[] walkable) {
        this.columns = columns;
        this.rows = rows;
        this.walkable = walkable;
        cost = new float[walkable.length];
        cameFrom = new int[walkable.length];
        visitedIn = new int[walkable.length];
        closed = new boolean[walkable.length];
    }

    // Waypoints (world positions) from (fromX, fromY) to (toX, toY), not including the
    // start, ending at the target (or as close to it as the grid allows). If the search
    // gives up after maxCells cells, the path leads to the closest point it reached.
    // Returns an empty list when no step can be made.
    public synchronized List<double[]> find(double fromX, double fromY, double toX, double toY, int maxCells) {
        int start = nearestWalkable(cellOf(fromX, fromY));
        int goal = nearestWalkable(cellOf(toX, toY));
        if (start < 0 || goal < 0) {
            return List.of();
        }
        search++;
        PriorityQueue<double[]> open = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        visit(start, 0, -1);
        open.add(new double[]{estimate(start, goal), start});
        int best = start;
        double bestEstimate = estimate(start, goal);
        int expanded = 0;
        while (!open.isEmpty() && expanded < maxCells) {
            int cell = (int) open.poll()[1];
            if (closed[cell]) {
                continue;
            }
            closed[cell] = true;
            expanded++;
            double left = estimate(cell, goal);
            if (left < bestEstimate) {
                bestEstimate = left;
                best = cell;
            }
            if (cell == goal) {
                break;
            }
            int column = cell % columns;
            int row = cell / columns;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (dx == 0 && dy == 0) {
                        continue;
                    }
                    int c = column + dx;
                    int r = row + dy;
                    if (!isWalkable(c, r)) {
                        continue;
                    }
                    // No cutting corners: a diagonal step needs both sides free.
                    if (dx != 0 && dy != 0 && (!isWalkable(column + dx, row) || !isWalkable(column, row + dy))) {
                        continue;
                    }
                    int next = r * columns + c;
                    double newCost = cost[cell] + (dx != 0 && dy != 0 ? DIAGONAL : 1);
                    if (visitedIn[next] != search || newCost < cost[next]) {
                        if (visitedIn[next] == search && closed[next]) {
                            continue;
                        }
                        visit(next, newCost, cell);
                        open.add(new double[]{newCost + estimate(next, goal), next});
                    }
                }
            }
        }
        return straighten(fromX, fromY, cellsTo(best), best == goal ? toX : Double.NaN, toY);
    }

    // Monsters may search for routes only this many times per update; the others wait
    // for a following update, so many monsters never search in the same frame.
    public void startUpdate(int searches) {
        searchesLeft = searches;
    }

    public boolean takeSearch() {
        if (searchesLeft <= 0) {
            return false;
        }
        searchesLeft--;
        return true;
    }

    // The containers of the instance now shown (ZoneScene.load).
    public void setContainers(List<Container> containers) {
        this.containers = containers;
    }

    // True if a body can go from a to b in a straight line (checked on the grid).
    public boolean isClear(double ax, double ay, double bx, double by) {
        double length = Math.hypot(bx - ax, by - ay);
        int steps = Math.max(1, (int) Math.ceil(length / (CELL / 2.0)));
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            int cell = cellOf(ax + (bx - ax) * t, ay + (by - ay) * t);
            if (cell < 0 || !isOpen(cell)) {
                return false;
            }
        }
        return true;
    }

    // A walkable cell that no standing barrel or chest covers.
    private boolean isOpen(int cell) {
        if (!walkable[cell]) {
            return false;
        }
        double x = (cell % columns + 0.5) * CELL;
        double y = (cell / columns + 0.5) * CELL;
        for (Container container : containers) {
            if (container.blocks(x, y, BODY_RADIUS)) {
                return false;
            }
        }
        return true;
    }

    private void visit(int cell, double newCost, int from) {
        if (visitedIn[cell] != search) {
            closed[cell] = false;
        }
        visitedIn[cell] = search;
        cost[cell] = (float) newCost;
        cameFrom[cell] = from;
    }

    // Octile distance: the cost of the shortest way with no walls.
    private double estimate(int cell, int goal) {
        int dx = Math.abs(cell % columns - goal % columns);
        int dy = Math.abs(cell / columns - goal / columns);
        return Math.max(dx, dy) + (DIAGONAL - 1) * Math.min(dx, dy);
    }

    private List<Integer> cellsTo(int end) {
        List<Integer> cells = new ArrayList<>();
        for (int cell = end; cell >= 0; cell = cameFrom[cell]) {
            cells.add(0, cell);
        }
        return cells;
    }

    // Keeps only the waypoints needed to go around obstacles in straight lines.
    // targetX is NaN when the path stops short of the target (ends at a cell centre).
    private List<double[]> straighten(double fromX, double fromY, List<Integer> cells, double targetX, double targetY) {
        List<double[]> points = new ArrayList<>();
        for (int i = 1; i < cells.size(); i++) {
            int cell = cells.get(i);
            points.add(new double[]{(cell % columns + 0.5) * CELL, (cell / columns + 0.5) * CELL});
        }
        if (!Double.isNaN(targetX) && (points.isEmpty() || isClear(points.get(points.size() - 1)[0],
                points.get(points.size() - 1)[1], targetX, targetY))) {
            points.add(new double[]{targetX, targetY});
        }
        List<double[]> path = new ArrayList<>();
        double x = fromX;
        double y = fromY;
        int i = 0;
        while (i < points.size()) {
            int furthest = i;
            for (int j = points.size() - 1; j > i; j--) {
                if (isClear(x, y, points.get(j)[0], points.get(j)[1])) {
                    furthest = j;
                    break;
                }
            }
            double[] point = points.get(furthest);
            path.add(point);
            x = point[0];
            y = point[1];
            i = furthest + 1;
        }
        return path;
    }

    private int cellOf(double x, double y) {
        int column = (int) Math.floor(x / CELL);
        int row = (int) Math.floor(y / CELL);
        if (column < 0 || row < 0 || column >= columns || row >= rows) {
            return -1;
        }
        return row * columns + column;
    }

    private boolean isWalkable(int column, int row) {
        return column >= 0 && row >= 0 && column < columns && row < rows && isOpen(row * columns + column);
    }

    // The cell itself if walkable, else the closest walkable one within a few cells.
    private int nearestWalkable(int cell) {
        if (cell < 0) {
            return -1;
        }
        if (isOpen(cell)) {
            return cell;
        }
        int column = cell % columns;
        int row = cell / columns;
        for (int reach = 1; reach <= 8; reach++) {
            int best = -1;
            double bestDistance = Double.MAX_VALUE;
            for (int r = row - reach; r <= row + reach; r++) {
                for (int c = column - reach; c <= column + reach; c++) {
                    if (isWalkable(c, r)) {
                        double distance = Math.hypot(c - column, r - row);
                        if (distance < bestDistance) {
                            bestDistance = distance;
                            best = r * columns + c;
                        }
                    }
                }
            }
            if (best >= 0) {
                return best;
            }
        }
        return -1;
    }

    // For checks: true if a search from one point gets to the other (to its cell, or the
    // walkable cell nearest it), however long the way.
    public boolean connects(double fromX, double fromY, double toX, double toY) {
        int goal = nearestWalkable(cellOf(toX, toY));
        List<double[]> path = find(fromX, fromY, toX, toY, walkable.length);
        if (goal < 0) {
            return false;
        }
        if (path.isEmpty()) {
            return nearestWalkable(cellOf(fromX, fromY)) == goal;
        }
        double[] end = path.get(path.size() - 1);
        return (end[0] == toX && end[1] == toY) || cellOf(end[0], end[1]) == goal;
    }

    // For checks: number of walkable cells.
    int countWalkable() {
        int count = 0;
        for (boolean cell : walkable) {
            if (cell) {
                count++;
            }
        }
        return count;
    }
}
