package Exile.world;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

// Tool, not part of the game: writes Lioneye's Watch's objects (maps/lioneyes_watch.objects) from
// the pieces of the game's town (Art/Models/Terrain/Beach/BeachTown_v2/, sprites in
// resources/poe/doodads/town). Run once; the result is committed, so every game shows the same.
//
//   java -cp out/agent Exile.world.TownLookPlacer resources/maps/lioneyes_watch resources/poe/doodads/town
//
// The game's town tile (beachencampment_v01_01.tdt / .tmd) places its huts and walls inside its
// own ground mesh (.tgm, which nothing here can read), not as objects with offsets, and its
// layout is not the hand-traced map's (D16). So every piece is placed by rule on the traced map:
// 1. Palisade and stone wall pieces (beachtownwall01-04) all round the floor: on rock or water
//    tiles whose neighbour is town floor, each turned to face the floor, its footprint kept off
//    the floor so the floor stays as it was. The camera-facing (south) pieces keep away from the
//    marks, where they would hide the people standing there.
// 2. Pieces next to the NPC marks, after the frames of the real town (Vu88XNjYXPQ 150 s and
//    205 s): the stone chimney with its fire between the stash and Nessa, a tent behind Nessa
//    and Bestel and another past the stash, the notice board and letter poles to Bestel's right,
//    body bags lying by the stash and by Tarkleigh's gate.
// 3. The stone ruin (ruin01) on the largest inner rock block, its footprint on the rock.
// 4. Torches: as many as the tile has fire points (11: Fire1-Fire11 in beachencampment_v01_01.tmd,
//    Fire7 has no mesh but still a point), by the stash, the NPCs, the waypoint, the way in from
//    the beach and the way out to The Coast, each on open floor next to the rock, clear of the
//    waypoint's ring and of the other marks.
// A piece is only kept if the marks keep room for a body and every mark can still be reached from
// the arrival point P on the tiles (checked here; the game's own path finder checks it again in
// the capture scenario town_look_entrance).
public final class TownLookPlacer {
    private static final String[] NORTH_WALLS = {"beachtownwall01_180", "beachtownwall02_180", "beachtownwall04_180",
            "beachtownwall01_180", "beachtownwall03_180", "beachtownwall02_180"};
    private static final String[] WEST_WALLS = {"beachtownwall01_090", "beachtownwall02_090", "beachtownwall04_090"};
    private static final String[] EAST_WALLS = {"beachtownwall01_270", "beachtownwall02_270", "beachtownwall04_270"};
    private static final String[] SOUTH_WALLS = {"beachtownwall03_000", "beachtownwall01_000", "beachtownwall02_000",
            "beachtownwall04_000"};
    // Wall pieces at least this far apart (ground points): about one piece's width (their
    // footprints are 180-290 px wide), so the fence closes with small gaps.
    private static final int WALL_SPACING = 170;
    // No camera-facing (south) wall piece this close to a mark: it would hide who stands there.
    private static final int FRONT_CLEAR = 260;
    // A torch keeps this far from the NPC, stash and arrival marks, and this much more than the
    // ring's radius from the waypoint (a waypoint stands free in the game).
    private static final int TORCH_MARK_CLEAR = 90;
    private static final int TORCH_WAYPOINT_CLEAR = WaypointObject.FOOT_RADIUS_X + 70;
    // No wall piece this close to an exit's middle (the way out stays open and visible).
    private static final int EXIT_CLEAR = 300;
    // A mark keeps this much room from any footprint (an NPC's body needs 24, ZoneScene).
    private static final int MARK_ROOM = 40;
    // A body standing on a mark, as drawn: about this wide either side and this tall (the
    // player and NPCs are 94-127 px from feet to head, notes of town_look_* and town_npcs_placed).
    private static final int BODY_HALF_WIDTH = 30;
    private static final int BODY_HEIGHT = 130;
    // At most this share of a footprint may lie on town floor.
    private static final double MAX_FLOOR_SHARE = 0.12;
    private static final int TORCHES = 11;
    // A side wall needs at least this many floor tiles in a row beside it (no corridor).
    private static final int OPEN_FLOOR_RUN = 4;
    // No torch this close to the arrival point P (it would stand in front of the arriving player).
    private static final int ARRIVAL_CLEAR = 200;

    private final List<String> map = new ArrayList<>();
    private final int tile;
    private final int rows;
    private final int columns;
    private final Map<String, int[]> sprites = new HashMap<>();
    private final Map<String, double[]> marks = new LinkedHashMap<>();
    private final List<double[]> exits = new ArrayList<>();
    private final List<double[]> solids = new ArrayList<>();
    private final List<String> lines = new ArrayList<>();
    private final Map<String, Integer> counts = new LinkedHashMap<>();
    private final List<double[]> walls = new ArrayList<>();
    private final List<double[]> torches = new ArrayList<>();

    private TownLookPlacer(Path zone, Path spriteSet) throws IOException {
        for (String line : Files.readAllLines(Path.of(zone + ".map"), StandardCharsets.UTF_8)) {
            if (!line.isBlank()) {
                map.add(line);
            }
        }
        rows = map.size();
        columns = map.get(0).length();
        Properties settings = new Properties();
        try (var reader = Files.newBufferedReader(Path.of(zone + ".properties"), StandardCharsets.UTF_8)) {
            settings.load(reader);
        }
        tile = Integer.parseInt(settings.getProperty("tileSize").trim());
        for (String line : Files.readAllLines(spriteSet.resolve("sprites.txt"), StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split(";");
            java.awt.image.BufferedImage picture = javax.imageio.ImageIO.read(spriteSet.resolve(f[0] + ".png").toFile());
            sprites.put(f[0], new int[]{Integer.parseInt(f[1]), Integer.parseInt(f[2]), f[3].equals("true") ? 1 : 0,
                    Integer.parseInt(f[4]), Integer.parseInt(f[5]), Integer.parseInt(f[6]), Integer.parseInt(f[7]),
                    picture.getWidth(), picture.getHeight()});
        }
        for (String key : new String[]{"waypoint", "stash", "npc.nessa", "npc.bestel", "npc.tarkleigh"}) {
            String[] xy = settings.getProperty(key).split(",");
            marks.put(key, new double[]{Double.parseDouble(xy[0].trim()), Double.parseDouble(xy[1].trim())});
        }
        marks.put("P", centreOf('P'));
        // Exits: the 'E' tiles in two groups, left (to the Strand) and right (to The Coast).
        double[] left = {0, 0, 0};
        double[] right = {0, 0, 0};
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (at(column, row) == 'E') {
                    double[] group = column < columns / 2 ? left : right;
                    group[0] += (column + 0.5) * tile;
                    group[1] += (row + 0.5) * tile;
                    group[2]++;
                }
            }
        }
        for (double[] group : new double[][]{left, right}) {
            exits.add(new double[]{group[0] / group[2], group[1] / group[2]});
        }
    }

    public static void main(String[] args) throws IOException {
        System.out.println(place(Path.of(args[0]), Path.of(args[1])));
    }

    // Rewrites <zone>.objects and returns what it placed, one line per kind.
    public static String place(Path zone, Path spriteSet) throws IOException {
        TownLookPlacer placer = new TownLookPlacer(zone, spriteSet);
        placer.placeAll();
        List<String> out = new ArrayList<>();
        out.add("# sprite;x;y   (written by TownLookPlacer from the town's meshes, BeachTown_v2; positions by rule on");
        out.add("# the traced map, not from the game tile: see TownLookPlacer)");
        out.addAll(placer.lines);
        Files.write(Path.of(zone + ".objects"), out, StandardCharsets.UTF_8);
        StringBuilder report = new StringBuilder("placed " + placer.lines.size() + " objects " + placer.counts);
        for (Map.Entry<String, double[]> mark : placer.marks.entrySet()) {
            report.append("\n").append(mark.getKey()).append(" reachable from P on the tiles = ")
                    .append(placer.reachable(mark.getValue()));
        }
        for (int i = 0; i < placer.exits.size(); i++) {
            report.append("\nexit ").append(i == 0 ? "1_1_1" : "1_1_2").append(" reachable from P on the tiles = ")
                    .append(placer.reachable(placer.exits.get(i)));
        }
        return report.toString();
    }

    private void placeAll() {
        double[] stash = marks.get("stash");
        double[] nessa = marks.get("npc.nessa");
        double[] bestel = marks.get("npc.bestel");
        double[] tarkleigh = marks.get("npc.tarkleigh");
        double[] waypoint = marks.get("waypoint");
        double[] arrival = marks.get("P");

        // 2. Next to the marks first, so the walls leave them room.
        solidNear("fireplace01_000", (stash[0] + nessa[0]) / 2, Math.min(stash[1], nessa[1]) - 40, 1.0);
        solidNear("v2_hutdoodads01_180", (nessa[0] + bestel[0]) / 2, Math.min(nessa[1], bestel[1]) - 80, 0.6);
        solidNear("v2_noticeboard_180", bestel[0] + 170, bestel[1] + 70, 1.0);
        // A second tent on the stash's far side (the real town has several, Vu88XNjYXPQ 150 s).
        solidNear("v2_hutdoodads01_180", stash[0] - 320, stash[1] - 40, 0.6);
        // Body bags lying by the stash and by Tarkleigh's gate, as the frames' clutter
        // (bodybag01-03, BeachTown_v2).
        flatClear("bodybag01_090", stash[0] - 40, stash[1] + 140);
        flatClear("bodybag02_090", stash[0] + 120, stash[1] + 170);
        flatClear("bodybag03_090", tarkleigh[0] - 120, tarkleigh[1] + 200);
        flatNear("letterpoles04_000", bestel[0] + 280, bestel[1] + 110);
        flatNear("v2_letterpoles_090", tarkleigh[0] - 240, tarkleigh[1] + 120);
        // 3. The ruin on the deepest rock.
        placeRuin();
        // 1. The wall line.
        placeWalls();
        // 4. Torches, beside the places a player goes to.
        double[][] torchSpots = {
                {stash[0] + 70, stash[1] + 60}, {nessa[0] - 90, nessa[1] + 60}, {bestel[0] + 90, bestel[1] + 40},
                {tarkleigh[0] - 80, tarkleigh[1] - 40}, {tarkleigh[0] + 80, tarkleigh[1] + 60},
                {waypoint[0] - 240, waypoint[1] - 40}, {waypoint[0] + 240, waypoint[1] - 40},
                {arrival[0] + 420, arrival[1] - 260}, {arrival[0] + 700, arrival[1] - 140},
                {exits.get(1)[0], exits.get(1)[1] + 200}, {(stash[0] + waypoint[0]) / 2, (stash[1] + waypoint[1]) / 2},
                // Spares, used only if a spot above finds no room.
                {waypoint[0], waypoint[1] + 200}, {(arrival[0] + waypoint[0]) / 2, (arrival[1] + waypoint[1]) / 2},
                {waypoint[0] - 300, waypoint[1] - 400}, {nessa[0] + 150, nessa[1] + 400},
                {stash[0] - 250, stash[1] + 300}, {tarkleigh[0] - 400, tarkleigh[1] + 300},
                {arrival[0] - 400, arrival[1] - 200}, {waypoint[0] + 100, waypoint[1] - 600}};
        for (int i = 0; i < torchSpots.length && torches.size() < TORCHES; i++) {
            torchNear(torchSpots[i][0], torchSpots[i][1]);
        }
    }

    // Wall pieces all round the floor, wherever it meets rock or water, footprints off the
    // floor. The north side first (it hides nothing), then the west and east sides, then the
    // south side, whose pieces face the camera.
    private void placeWalls() {
        int[] index = new int[4];
        for (int side = 0; side < 4; side++) {
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    placeWall(side, column, row, index);
                }
            }
        }
    }

    // side: 0 north (the floor below the tile), 1 west (floor to its right), 2 east (floor to
    // its left), 3 south (floor above it).
    private void placeWall(int side, int column, int row, int[] index) {
        if (isFloor(column, row)) {
            return;
        }
        boolean edge = switch (side) {
            case 0 -> isFloor(column, row + 1);
            case 1 -> isFloor(column + 1, row) && !isFloor(column - 1, row);
            case 2 -> isFloor(column - 1, row) && !isFloor(column + 1, row);
            default -> isFloor(column, row - 1) && !isFloor(column, row + 1);
        };
        if (!edge) {
            return;
        }
        // A side wall stands up the screen and covers some floor beside it: not in a passage
        // narrower than this.
        if ((side == 1 || side == 2) && floorRun(column, row, side == 1 ? 1 : -1) < OPEN_FLOOR_RUN) {
            return;
        }
        String[] pieces = side == 0 ? NORTH_WALLS : side == 1 ? WEST_WALLS : side == 2 ? EAST_WALLS : SOUTH_WALLS;
        String name = pieces[index[side] % pieces.length];
        int[] s = sprites.get(name);
        double x;
        double y;
        if (side == 0) {
            // The footprint's bottom on the floor's edge line.
            x = (column + 0.5) * tile;
            y = (row + 1) * tile - (s[4] + s[6]) - 2;
        } else if (side == 1) {
            x = (column + 1) * tile - (s[3] + s[5]) - 2;
            y = (row + 0.5) * tile;
        } else if (side == 2) {
            x = column * tile - (s[3] - s[5]) + 2;
            y = (row + 0.5) * tile;
        } else {
            // The footprint's top on the floor's edge line.
            x = (column + 0.5) * tile;
            y = row * tile - (s[4] - s[6]) + 2;
        }
        if (!farFrom(walls, x, y, WALL_SPACING) || !farFrom(exits, x, y, EXIT_CLEAR)) {
            return;
        }
        // A wall facing the camera hides what stands just above it: none in front of a mark.
        if (side == 3 && !farFrom(new ArrayList<>(marks.values()), x, y, FRONT_CLEAR)) {
            return;
        }
        if (fits(name, x, y, MAX_FLOOR_SHARE)) {
            keep(name, x, y, "wall");
            walls.add(new double[]{x, y});
            index[side]++;
        }
    }

    // ruin01 at the rock tile furthest from any floor or water whose footprint stays on rock.
    private void placeRuin() {
        int[] s = sprites.get("ruin01_000");
        double best = -1;
        double[] spot = null;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (at(column, row) != '#') {
                    continue;
                }
                double x = (column + 0.5) * tile - s[3];
                double y = (row + 0.5) * tile - s[4];
                int depth = rockDepth(column, row);
                if (depth > best && fits("ruin01_000", x, y, 0.0)) {
                    best = depth;
                    spot = new double[]{x, y};
                }
            }
        }
        if (spot != null) {
            keep("ruin01_000", spot[0], spot[1], "ruin");
        }
    }

    // A solid piece at the nearest spot to (x, y) where it fits (rings of growing size).
    private void solidNear(String name, double x, double y, double floorShare) {
        for (int distance = 0; distance <= 400; distance += 8) {
            int steps = Math.max(1, distance / 8);
            for (int step = 0; step < steps; step++) {
                double angle = Math.PI * 2 * step / steps;
                double px = Math.round(x + Math.cos(angle) * distance);
                double py = Math.round(y + Math.sin(angle) * distance);
                if (fits(name, px, py, floorShare)) {
                    keep(name, px, py, kindOf(name));
                    return;
                }
            }
        }
        System.out.println("no room for " + name + " near " + x + "," + y);
    }

    // A flat piece on floor next to rock, nearest (x, y).
    private void flatNear(String name, double x, double y) {
        double[] spot = floorByRock(x, y);
        if (spot != null) {
            keep(name, spot[0], spot[1], kindOf(name));
        }
    }

    // A lying piece on the floor tile nearest (x, y) that leaves the marks free.
    private void flatClear(String name, double x, double y) {
        for (int distance = 0; distance <= 200; distance += 16) {
            for (int degrees = 0; degrees < 360; degrees += 30) {
                double px = Math.round(x + Math.cos(Math.toRadians(degrees)) * distance);
                double py = Math.round(y + Math.sin(Math.toRadians(degrees)) * distance);
                double[] spot = {px, py};
                if (isFloor((int) (px / tile), (int) (py / tile)) && clearOfMarks(spot)) {
                    keep(name, px, py, kindOf(name));
                    return;
                }
            }
        }
    }

    private void torchNear(double x, double y) {
        double[] spot = floorByRock(x, y);
        double[] arrival = marks.get("P");
        // Not in front of the arriving player: a torch's flame is at a body's chest height.
        if (spot != null && farFrom(torches, spot[0], spot[1], 120)
                && Math.hypot(spot[0] - arrival[0], spot[1] - arrival[1]) > ARRIVAL_CLEAR && clearOfMarks(spot)
                && fits("towntorch2_000", spot[0], spot[1], 1.0)) {
            keep("towntorch2_000", spot[0], spot[1], "torch");
            torches.add(spot);
        }
    }

    // True if a torch or a lying piece at the spot leaves every mark free: the waypoint's ring
    // and a margin, and a body's room round the others.
    private boolean clearOfMarks(double[] spot) {
        for (Map.Entry<String, double[]> mark : marks.entrySet()) {
            double dx = spot[0] - mark.getValue()[0];
            double dy = spot[1] - mark.getValue()[1];
            if (mark.getKey().equals("waypoint")) {
                // A torch below the stone rises in front of it: its picture's height counts too.
                int rise = sprites.get("towntorch2_000")[1];
                if (Math.abs(dx) < TORCH_WAYPOINT_CLEAR && dy > -TORCH_WAYPOINT_CLEAR
                        && dy < TORCH_WAYPOINT_CLEAR + rise) {
                    return false;
                }
            } else if (Math.hypot(dx, dy) < TORCH_MARK_CLEAR) {
                return false;
            }
        }
        return true;
    }

    // The centre of the floor tile nearest (x, y) that touches rock, at most 8 tiles away.
    private double[] floorByRock(double x, double y) {
        double best = Double.MAX_VALUE;
        double[] spot = null;
        int column = (int) (x / tile);
        int row = (int) (y / tile);
        for (int r = row - 8; r <= row + 8; r++) {
            for (int c = column - 8; c <= column + 8; c++) {
                if (!isFloor(c, r) || !(at(c - 1, r) == '#' || at(c + 1, r) == '#' || at(c, r - 1) == '#'
                        || at(c, r + 1) == '#')) {
                    continue;
                }
                double px = (c + 0.5) * tile;
                double py = (r + 0.5) * tile;
                double d = Math.hypot(px - x, py - y);
                if (d < best) {
                    best = d;
                    spot = new double[]{px, py};
                }
            }
        }
        return spot;
    }

    // True if the piece's footprint keeps the marks' room, lies mostly off the floor (at most
    // floorShare of it on floor), and every mark and exit stays reachable from P with it there.
    private boolean fits(String name, double x, double y, double floorShare) {
        int[] s = sprites.get(name);
        if (s[2] == 1) {
            return true;
        }
        double[] foot = {x + s[3], y + s[4], s[5], s[6]};
        for (Map.Entry<String, double[]> entry : marks.entrySet()) {
            double[] mark = entry.getValue();
            double dx = (mark[0] - foot[0]) / (foot[2] + MARK_ROOM);
            double dy = (mark[1] - foot[1]) / (foot[3] + MARK_ROOM);
            if (dx * dx + dy * dy < 1) {
                return false;
            }
            // A piece drawn in front of a mark (its base lower on the screen) must not cover it:
            // the waypoint's ring, or a body standing there.
            double reach = entry.getKey().equals("waypoint") ? WaypointObject.FOOT_RADIUS_X : BODY_HALF_WIDTH;
            double left = x - s[0];
            double top = y - s[1];
            if (foot[1] > mark[1] && mark[0] + reach > left && mark[0] - reach < left + s[7]
                    && mark[1] > top && mark[1] - BODY_HEIGHT < top + s[8]) {
                return false;
            }
        }
        int inside = 0;
        int onFloor = 0;
        for (double py = foot[1] - foot[3]; py <= foot[1] + foot[3]; py += 8) {
            for (double px = foot[0] - foot[2]; px <= foot[0] + foot[2]; px += 8) {
                double dx = (px - foot[0]) / foot[2];
                double dy = (py - foot[1]) / foot[3];
                if (dx * dx + dy * dy > 1) {
                    continue;
                }
                inside++;
                if (isFloor((int) Math.floor(px / tile), (int) Math.floor(py / tile))) {
                    onFloor++;
                }
            }
        }
        if (inside == 0 || onFloor > floorShare * inside) {
            return false;
        }
        if (onFloor == 0) {
            return true;
        }
        solids.add(foot);
        boolean open = true;
        for (double[] mark : marks.values()) {
            open &= reachable(mark);
        }
        for (double[] exit : exits) {
            open &= reachable(exit);
        }
        solids.remove(solids.size() - 1);
        return open;
    }

    private void keep(String name, double x, double y, String kind) {
        int[] s = sprites.get(name);
        if (s[2] == 0) {
            solids.add(new double[]{x + s[3], y + s[4], s[5], s[6]});
        }
        lines.add(String.format(Locale.ROOT, "%s;%.0f;%.0f", name, x, y));
        counts.merge(kind, 1, Integer::sum);
    }

    // Breadth-first search over floor tiles a body fits on (no footprint over the tile's centre,
    // widened by the body's 12 px), from P to the floor tile nearest the target.
    boolean reachable(double[] target) {
        boolean[] open = new boolean[rows * columns];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                open[row * columns + column] = isFloor(column, row) && !covered((column + 0.5) * tile, (row + 0.5) * tile);
            }
        }
        int start = nearestOpen(open, marks.get("P"));
        int goal = nearestOpen(open, target);
        if (start < 0 || goal < 0) {
            return false;
        }
        boolean[] seen = new boolean[open.length];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(start);
        seen[start] = true;
        while (!queue.isEmpty()) {
            int cell = queue.poll();
            if (cell == goal) {
                return true;
            }
            int column = cell % columns;
            int row = cell / columns;
            int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] step : steps) {
                int c = column + step[0];
                int r = row + step[1];
                if (c >= 0 && r >= 0 && c < columns && r < rows && open[r * columns + c] && !seen[r * columns + c]) {
                    seen[r * columns + c] = true;
                    queue.add(r * columns + c);
                }
            }
        }
        return false;
    }

    private int nearestOpen(boolean[] open, double[] point) {
        int column = (int) (point[0] / tile);
        int row = (int) (point[1] / tile);
        for (int reach = 0; reach <= 4; reach++) {
            for (int r = row - reach; r <= row + reach; r++) {
                for (int c = column - reach; c <= column + reach; c++) {
                    if (c >= 0 && r >= 0 && c < columns && r < rows && open[r * columns + c]) {
                        return r * columns + c;
                    }
                }
            }
        }
        return -1;
    }

    private boolean covered(double x, double y) {
        for (double[] foot : solids) {
            double dx = (x - foot[0]) / (foot[2] + 12);
            double dy = (y - foot[1]) / (foot[3] + 12);
            if (dx * dx + dy * dy < 1) {
                return true;
            }
        }
        return false;
    }

    // Floor tiles in a row from beside (column, row) going one way (step +1 or -1).
    private int floorRun(int column, int row, int step) {
        int run = 0;
        for (int c = column + step; isFloor(c, row); c += step) {
            run++;
        }
        return run;
    }

    // Steps from a rock tile to the nearest tile that isn't rock (up to 12).
    private int rockDepth(int column, int row) {
        for (int reach = 1; reach <= 12; reach++) {
            for (int r = row - reach; r <= row + reach; r++) {
                for (int c = column - reach; c <= column + reach; c++) {
                    if (at(c, r) != '#') {
                        return reach;
                    }
                }
            }
        }
        return 12;
    }

    private double[] centreOf(char wanted) {
        double sx = 0;
        double sy = 0;
        int n = 0;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (at(column, row) == wanted) {
                    sx += (column + 0.5) * tile;
                    sy += (row + 0.5) * tile;
                    n++;
                }
            }
        }
        return new double[]{sx / n, sy / n};
    }

    private static boolean farFrom(List<double[]> points, double x, double y, double distance) {
        for (double[] p : points) {
            if (Math.hypot(p[0] - x, p[1] - y) < distance) {
                return false;
            }
        }
        return true;
    }

    private char at(int column, int row) {
        if (row < 0 || row >= rows || column < 0 || column >= map.get(row).length()) {
            return '~';
        }
        return map.get(row).charAt(column);
    }

    private boolean isFloor(int column, int row) {
        char c = at(column, row);
        return c == '.' || c == 'P' || c == 'E';
    }

    private static String kindOf(String name) {
        return ZoneObjects.kindOf(name);
    }
}
