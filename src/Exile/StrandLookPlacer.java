package Exile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

// Tool, not part of the game: adds rocks and wreck pieces on the inner obstacles of a zone,
// and weeds along the dune edge and the cliff foot, to the zone's .objects file (C09).
// Run once after place_doodads.py; the result is committed, so every game shows the same.
//
//   java -cp out/agent Exile.StrandLookPlacer resources/maps/twilight_strand resources/poe/doodads/beach
//   (or the capture scenario strand_look_place, which runs it from the repo folder)
//
// Keeps the lines place_doodads.py wrote (the room arrangements and the loose scatter) and
// replaces what an earlier run of this tool added (everything after MARKER). Fixed seed.
//
// 1. Inner obstacles: rock regions of the map ('#', 4-connected) that touch neither the map
//    border nor the long cliff bands (at most OBSTACLE_MAX_TILES tiles). Each gets big pieces
//    (the large rock of the washed_up3 room, the small boat of wall_4a, the tiller of
//    wall_3a) and a fill of beach stones with the weights of the game's "Trims1" list
//    (Metadata/Terrain/Act1/Area1/doodads.ddt). The tiles stay solid: collision is the map's.
// 2. Weeds: the cliff_beach room's weed clump (six weeds where the designers put them, from
//    Metadata/Terrain/Act1/Area1/Rooms/cliff_beach.arm), put down whole at sand spots next to
//    rock and away from water.
public final class StrandLookPlacer {
    static final String MARKER = "# C09: rocks and wreck on the inner obstacles, weeds at the dune edge and cliff foot";
    private static final long SEED = 1;
    private static final int OBSTACLE_MAX_TILES = Terrain.OBSTACLE_MAX_TILES;
    // Mostly large rocks, a wreck piece now and then.
    private static final String[] BIG_PIECES = {
            "beach_largerocks_proj_rock12", "beach_largerocks_proj_rock12", "smallboat_damaged_v06_01",
            "beach_largerocks_proj_rock12", "beach_largerocks_proj_rock12", "tiller_damaged_v01_01"};
    // One big piece per this many obstacle tiles (at least one), this far apart.
    private static final int TILES_PER_BIG_PIECE = 45;
    private static final int BIG_SPACING = 200;
    // A stone every STONE_STEP tiles each way (jittered), none this close to a big piece.
    private static final int STONE_STEP = 2;
    private static final int STONE_CLEAR = 90;
    // T:doodads.ddt (Act1/Area1) group Trims1: weight 1 each (the stones we have sprites of).
    private static final String[] STONES = {
            "newbeach_stones1", "newbeach_stones4", "newbeach_stones5", "newbeach_stones6",
            "newbeach_stones8", "newbeach_stones9", "newbeach_stones10"};
    // cliff_beach.arm: the weeds' room positions (x, y in room units), all at turn 0.
    private static final Object[][] WEED_CLUMP = {
            {83, 177, "beach_weedbig3"}, {113, 195, "beach_weedbig2"}, {79, 179, "beach_weeds2"},
            {107, 188, "beach_weeds3"}, {147, 192, "beach_weeds2"}, {156, 187, "beach_weedbig3"}};
    private static final int WEED_CLUMP_SPACING = 520;
    private static final int WEED_LIMIT = 110;
    // Room units to world pixels, as place_doodads.py (one room unit about 8.7 game pixels,
    // the room seen along a diagonal from above).
    private static final double PIXELS_PER_UNIT = 8.7;
    private static final double DIAGONAL = Math.sqrt(0.5);
    private static final double SQUASH = Math.sqrt(0.5);

    private StrandLookPlacer() {
    }

    public static void main(String[] args) throws IOException {
        System.out.println(place(Path.of(args[0]), Path.of(args[1])));
    }

    // Rewrites <zone>.objects (zone: the map's path without extension, e.g.
    // resources/maps/twilight_strand) and returns what it did, as two lines.
    static String place(Path zone, Path spriteSet) throws IOException {
        Path objectsPath = Path.of(zone + ".objects");
        List<String> map = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of(zone + ".map"), StandardCharsets.UTF_8)) {
            if (!line.isBlank()) {
                map.add(line);
            }
        }
        int tile = 32;
        for (String line : Files.readAllLines(Path.of(zone + ".properties"), StandardCharsets.UTF_8)) {
            if (line.startsWith("tileSize=")) {
                tile = Integer.parseInt(line.substring(9).trim());
            }
        }
        Map<String, List<Integer>> turns = new TreeMap<>();
        for (String line : Files.readAllLines(spriteSet.resolve("sprites.txt"), StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String name = line.split(";")[0];
            int cut = name.lastIndexOf('_');
            turns.computeIfAbsent(name.substring(0, cut), k -> new ArrayList<>())
                    .add(Integer.parseInt(name.substring(cut + 1)));
        }

        int rows = map.size();
        int columns = map.get(0).length();
        Random random = new Random(SEED);
        List<String> added = new ArrayList<>();
        Map<String, Integer> counts = new LinkedHashMap<>();

        List<List<int[]>> obstacles = innerObstacles(map, rows, columns);
        int bigIndex = 0;
        for (List<int[]> cells : obstacles) {
            Set<Long> members = new HashSet<>();
            for (int[] cell : cells) {
                members.add(key(cell[0], cell[1]));
            }
            // Big pieces are wide: only on tiles with obstacle all around.
            List<int[]> core = new ArrayList<>();
            for (int[] cell : cells) {
                boolean inside = true;
                for (int dr = -1; dr <= 1 && inside; dr++) {
                    for (int dc = -1; dc <= 1 && inside; dc++) {
                        inside = members.contains(key(cell[0] + dr, cell[1] + dc));
                    }
                }
                if (inside) {
                    core.add(cell);
                }
            }
            Collections.shuffle(core, random);
            int wanted = Math.max(1, cells.size() / TILES_PER_BIG_PIECE);
            List<double[]> bigs = new ArrayList<>();
            for (int[] cell : core) {
                if (bigs.size() >= wanted) {
                    break;
                }
                double x = (cell[1] + 0.5) * tile;
                double y = (cell[0] + 0.5) * tile;
                if (farFrom(bigs, x, y, BIG_SPACING)) {
                    String name = BIG_PIECES[bigIndex++ % BIG_PIECES.length];
                    added.add(line(name, pick(turns.get(name), random), x, y, counts));
                    bigs.add(new double[]{x, y});
                }
            }
            for (int[] cell : cells) {
                if (cell[0] % STONE_STEP != 0 || cell[1] % STONE_STEP != 0) {
                    continue;
                }
                double x = (cell[1] + random.nextDouble() * STONE_STEP) * tile;
                double y = (cell[0] + random.nextDouble() * STONE_STEP) * tile;
                if (!farFrom(bigs, x, y, STONE_CLEAR)) {
                    continue;
                }
                String name = STONES[random.nextInt(STONES.length)];
                added.add(line(name, pick(turns.get(name), random), x, y, counts));
            }
        }

        // Weed clumps: sand next to rock (within 2 tiles), at least 6 tiles from water.
        double midU = 0;
        double midV = 0;
        for (Object[] weed : WEED_CLUMP) {
            midU += (int) weed[0];
            midV += (int) weed[1];
        }
        midU /= WEED_CLUMP.length;
        midV /= WEED_CLUMP.length;
        List<int[]> spots = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (isFloor(map, row, column) && near(map, row, column, 2, '#') && !near(map, row, column, 6, '~')) {
                    spots.add(new int[]{row, column});
                }
            }
        }
        Collections.shuffle(spots, random);
        // The first clump grows at the foot of the cliff nearest the exit (the gate), where the
        // sand strip is narrow and close to the water, as place_doodads.py gives the exit its
        // own arrangement.
        int[] gate = nearestGateSpot(map, rows, columns);
        if (gate != null) {
            spots.add(0, gate);
        }
        List<double[]> clumps = new ArrayList<>();
        int weeds = 0;
        for (int[] spot : spots) {
            if (weeds > WEED_LIMIT - WEED_CLUMP.length) {
                break;
            }
            double centreX = (spot[1] + 0.5) * tile;
            double centreY = (spot[0] + 0.5) * tile;
            if (!farFrom(clumps, centreX, centreY, WEED_CLUMP_SPACING)) {
                continue;
            }
            clumps.add(new double[]{centreX, centreY});
            // The whole clump turned by a sixth of a turn at a time, so copies differ.
            int sixths = random.nextInt(6);
            double angle = Math.toRadians(sixths * 60);
            for (Object[] weed : WEED_CLUMP) {
                double u0 = (int) weed[0] - midU;
                double v0 = (int) weed[1] - midV;
                double u = u0 * Math.cos(angle) - v0 * Math.sin(angle);
                double v = u0 * Math.sin(angle) + v0 * Math.cos(angle);
                double x = centreX + (u - v) * DIAGONAL * PIXELS_PER_UNIT;
                double y = centreY + (u + v) * DIAGONAL * SQUASH * PIXELS_PER_UNIT;
                int row = (int) (y / tile);
                int column = (int) (x / tile);
                if (row < 0 || row >= rows || column < 0 || column >= columns || !isFloor(map, row, column)) {
                    continue;
                }
                String name = (String) weed[2];
                added.add(line(name, nearestTurn(turns.get(name), 45 + sixths * 60), x, y, counts));
                weeds++;
            }
        }

        List<String> kept = new ArrayList<>();
        for (String line : Files.readAllLines(objectsPath, StandardCharsets.UTF_8)) {
            if (line.startsWith(MARKER)) {
                break;
            }
            if (!line.isBlank()) {
                kept.add(line);
            }
        }
        List<String> out = new ArrayList<>(kept);
        out.add(MARKER + " (StrandLookPlacer, seed " + SEED + ")");
        out.addAll(added);
        Files.write(objectsPath, (String.join("\n", out) + "\n").getBytes(StandardCharsets.UTF_8));

        StringBuilder sizes = new StringBuilder();
        for (List<int[]> cells : obstacles) {
            double sumX = 0;
            double sumY = 0;
            for (int[] cell : cells) {
                sumX += (cell[1] + 0.5) * tile;
                sumY += (cell[0] + 0.5) * tile;
            }
            sizes.append(String.format(" %d tiles at %.0f,%.0f;", cells.size(), sumX / cells.size(), sumY / cells.size()));
        }
        return obstacles.size() + " inner obstacles:" + sizes + "\nadded " + added.size() + " objects " + counts
                + " in " + clumps.size() + " weed clumps; kept " + kept.size() + " lines of place_doodads.py";
    }

    // Rock regions that touch no border and are small: the obstacles inside the beach.
    static List<List<int[]>> innerObstacles(List<String> map, int rows, int columns) {
        boolean[] seen = new boolean[rows * columns];
        List<List<int[]>> inner = new ArrayList<>();
        for (int startRow = 0; startRow < rows; startRow++) {
            for (int startColumn = 0; startColumn < columns; startColumn++) {
                if (seen[startRow * columns + startColumn] || map.get(startRow).charAt(startColumn) != '#') {
                    continue;
                }
                List<int[]> cells = new ArrayList<>();
                boolean border = false;
                ArrayDeque<int[]> open = new ArrayDeque<>();
                open.add(new int[]{startRow, startColumn});
                seen[startRow * columns + startColumn] = true;
                while (!open.isEmpty()) {
                    int[] cell = open.poll();
                    cells.add(cell);
                    border |= cell[0] == 0 || cell[1] == 0 || cell[0] == rows - 1 || cell[1] == columns - 1;
                    int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] step : steps) {
                        int r = cell[0] + step[0];
                        int c = cell[1] + step[1];
                        if (r >= 0 && r < rows && c >= 0 && c < columns && !seen[r * columns + c]
                                && map.get(r).charAt(c) == '#') {
                            seen[r * columns + c] = true;
                            open.add(new int[]{r, c});
                        }
                    }
                }
                if (!border && cells.size() <= OBSTACLE_MAX_TILES) {
                    inner.add(cells);
                }
            }
        }
        return inner;
    }

    // The sand tile next to rock (and at least 3 tiles from water) nearest the exit tiles'
    // middle, or null for a map without an exit.
    private static int[] nearestGateSpot(List<String> map, int rows, int columns) {
        double sumRow = 0;
        double sumColumn = 0;
        int exits = 0;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (map.get(row).charAt(column) == 'E') {
                    sumRow += row;
                    sumColumn += column;
                    exits++;
                }
            }
        }
        if (exits == 0) {
            return null;
        }
        int[] best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (map.get(row).charAt(column) == '.' && near(map, row, column, 2, '#') && !near(map, row, column, 3, '~')) {
                    double distance = Math.hypot(row - sumRow / exits, column - sumColumn / exits);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = new int[]{row, column};
                    }
                }
            }
        }
        return best;
    }

    private static boolean isFloor(List<String> map, int row, int column) {
        char tile = map.get(row).charAt(column);
        return tile == '.' || tile == 'P' || tile == 'E';
    }

    private static boolean near(List<String> map, int row, int column, int reach, char wanted) {
        for (int r = Math.max(0, row - reach); r <= Math.min(map.size() - 1, row + reach); r++) {
            String line = map.get(r);
            for (int c = Math.max(0, column - reach); c <= Math.min(line.length() - 1, column + reach); c++) {
                if (line.charAt(c) == wanted) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean farFrom(List<double[]> points, double x, double y, double spacing) {
        for (double[] point : points) {
            if ((x - point[0]) * (x - point[0]) + (y - point[1]) * (y - point[1]) < spacing * spacing) {
                return false;
            }
        }
        return true;
    }

    private static int pick(List<Integer> turns, Random random) {
        return turns.get(random.nextInt(turns.size()));
    }

    private static int nearestTurn(List<Integer> turns, double degrees) {
        double wanted = ((degrees % 360) + 360) % 360;
        int best = turns.get(0);
        for (int turn : turns) {
            double gap = Math.min(Math.abs(turn - wanted), 360 - Math.abs(turn - wanted));
            double bestGap = Math.min(Math.abs(best - wanted), 360 - Math.abs(best - wanted));
            if (gap < bestGap) {
                best = turn;
            }
        }
        return best;
    }

    private static String line(String name, int turn, double x, double y, Map<String, Integer> counts) {
        String kind = name.contains("weed") ? "weed" : name.contains("stones") || name.contains("rock") ? "rock" : "wreck";
        counts.merge(kind, 1, Integer::sum);
        return String.format(java.util.Locale.ROOT, "%s_%03d;%.0f;%.0f", name, turn, x, y);
    }

    private static long key(int row, int column) {
        return ((long) row << 32) | (column & 0xFFFFFFFFL);
    }
}
