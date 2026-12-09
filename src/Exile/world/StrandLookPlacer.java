package Exile.world;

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
//   java -cp out/agent Exile.world.StrandLookPlacer resources/maps/twilight_strand resources/poe/doodads/beach
//   (or the capture scenario strand_look_place, which runs it from the repo folder)
//
// Keeps the lines place_doodads.py wrote (the room arrangements and the loose scatter, thinned) and
// replaces what an earlier run of this tool added (everything after MARKER). Fixed seed.
//
// 1. Inner obstacles: rock regions of the map ('#', 4-connected) that touch neither the map
//    border nor the long cliff bands (at most OBSTACLE_MAX_TILES tiles). Each gets big pieces
//    (the large rock of the washed_up3 room, the small boat of wall_4a, the tiller of
//    wall_3a) and a fill of beach stones with the weights of the game's "Trims1" list
//    (Metadata/Terrain/Act1/Area1/doodads.ddt). The tiles stay solid: collision is the map's.
// 2. Weeds: the cliff_beach room's weed clump (six weeds where the designers put them, from
//    Metadata/Terrain/Act1/Area1/Rooms/cliff_beach.arm), put down whole at sand spots next to
//    rock and away from water, then (spec 077) over the open sand as the real frames show.
// 3. Loose stones (spec 077): a few on the open sand, away from the weed clumps.
// 4. Thins place_doodads.py's loose scatter (spec 077): two in three of its lines are commented out.
// 5. The Lioneye's Watch palisade (spec 077) on the cliff top beside the gate and along the
//    rock edge beside Hillock's ground.
// 6. Per-view budgets (spec 077) for the Hillock and exit capture spots: weed clumps and rocks
//    in those two screens are brought within the real frames' counts, with the area's own seed.
public final class StrandLookPlacer {
    static final String MARKER = "# C09: rocks and wreck on the inner obstacles, weeds at the dune edge and cliff foot";
    private static final long SEED = 1;
    private static final int OBSTACLE_MAX_TILES = Terrain.OBSTACLE_MAX_TILES;
    // Mostly large rocks, a wreck piece now and then.
    private static final String[] BIG_PIECES = {
            "beach_largerocks_proj_rock12", "beach_largerocks_proj_rock12", "smallboat_damaged_v06_01",
            "beach_largerocks_proj_rock12", "beach_largerocks_proj_rock12", "tiller_damaged_v01_01"};
    // One big piece per this many obstacle tiles (at least one), this far apart.
    // Spec 077: 120 (was 45): the real frames show about 2 rocks per screen, 45 put 4 large
    // rocks and 90 put 3 on the screen by the gate (its obstacle is 330 tiles).
    private static final int TILES_PER_BIG_PIECE = 120;
    private static final int BIG_SPACING = 200;
    // A stone every STONE_STEP tiles each way (jittered), none this close to a big piece.
    // Spec 077: every 12th tile, the real frames show only a few loose stones per screen
    // (every 2nd tile put about 40 on the screen by the gate, every 8th still 6).
    private static final int STONE_STEP = 12;
    // Spec 077: loose stones on the open sand too (the real frames at 5, 70 and 140 s show two
    // or three per screen away from any cliff), this far from each other.
    private static final int OPEN_STONE_SPACING = 550;
    private static final int OPEN_STONE_LIMIT = 200;
    // place_doodads.py's loose scatter: the last lines it wrote (--scatter 90 loose pieces and
    // --shore-planks 35 planks in the shallows, its defaults; its other 133 lines are the room
    // arrangements). Spec 077: the real frames show one or two wreck piles per screen (video
    // 7sCFij0umto at 5, 70, 140, 150 s), the full scatter put four loose planks around the
    // spawn alone; one in three is kept.
    private static final int SCATTER_LINES = 125;
    private static final int SCATTER_KEEP_ONE_IN = 3;
    private static final String THINNED = "#thinned (spec 077) ";
    // Palisade segments (each about 114 px wide) every 3 tiles, 8 of them, 2 tiles from floor.
    private static final int PALISADE_STEP = 3;
    private static final int PALISADE_SEGMENTS = 8;
    private static final int PALISADE_FLOOR_CLEAR = 2;
    // Hillock's palisade: rows from 10 above him to 4 below, along the rock edge within 20
    // tiles east of him.
    private static final int BOSS_PALISADE_ROWS_ABOVE = 10;
    private static final int BOSS_PALISADE_ROWS_BELOW = 4;
    private static final int BOSS_PALISADE_REACH = 20;
    // The camp wall in Hillock's view (placeBossCamp): across this share of the view's width, at
    // cliff feet in the upper CAMP_UPPER_SHARE of it; each piece's foot this far into its sand
    // tile (tiles); a torch in front of every 3rd piece (from the 2nd), this far (px) before it.
    private static final double CAMP_INNER = 0.75;
    private static final double CAMP_UPPER_SHARE = 0.45;
    private static final double CAMP_FOOT = 0.4;
    private static final int CAMP_TORCH_EVERY = 3;
    private static final int CAMP_TORCH_FRONT = 26;
    // The capture spots' views (CaptureScenarios.StrandLookSpot): Hillock's is 700 px before
    // him, the exit's 300 px from the gate. Budgets {weed clumps min, max, rocks min, max}: the
    // real frames show 5 weed clumps and 3 rocks at Hillock (video 7sCFij0umto at 140 s), 5 weed
    // clumps and 2 rocks at the exit (150 s); the spec allows a factor of 2 either way, the
    // budgets keep a margin inside it for the player's view being a few pixels off.
    static final int HILLOCK_SPOT_BEFORE = 700;
    static final int GATE_SPOT_DISTANCE = 300;
    private static final int[] HILLOCK_BUDGET = {4, 7, 3, 4};
    private static final int[] EXIT_BUDGET = {4, 7, 2, 3};
    // Weed clumps of the spec 077 counts: weeds closer than this (world px) are one clump.
    private static final int CLUMP_REACH = 110;
    // New clumps and stones in a view: in its middle share, 2 tiles from water, this far from
    // any other object; this many tries at most.
    private static final double AREA_INNER = 0.7;
    private static final int AREA_WATER_CLEAR = 2;
    private static final int AREA_SPACING = 200;
    private static final int AREA_TRIES = 400;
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
    // Spec 077: the real frames show weed clumps all over the open sand too (about 10 per
    // screen half way along the beach), not only at the cliff foot: more clumps on open sand,
    // this far from each other and from the water (tiles).
    private static final int OPEN_WEED_SPACING = 380;
    private static final int OPEN_WEED_LIMIT = 600;
    // 3 tiles: the sand strip by the gate is narrow and the real frame at 150 s shows weeds there.
    private static final int OPEN_WEED_WATER_CLEAR = 3;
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
    public static String place(Path zone, Path spriteSet) throws IOException {
        Path objectsPath = Path.of(zone + ".objects");
        List<String> map = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of(zone + ".map"), StandardCharsets.UTF_8)) {
            if (!line.isBlank()) {
                map.add(line);
            }
        }
        int tile = 32;
        double bossX = Double.NaN;
        double bossY = Double.NaN;
        for (String line : Files.readAllLines(Path.of(zone + ".properties"), StandardCharsets.UTF_8)) {
            if (line.startsWith("tileSize=")) {
                tile = Integer.parseInt(line.substring(9).trim());
            } else if (line.startsWith("bossX=")) {
                bossX = Double.parseDouble(line.substring(6).trim());
            } else if (line.startsWith("bossY=")) {
                bossY = Double.parseDouble(line.substring(6).trim());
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
            weeds += placeClump(map, tile, centreX, centreY, midU, midV, random, turns, added, counts);
        }
        // Then the open sand (spec 077): clumps further from each other, away from the water.
        List<int[]> open = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (isFloor(map, row, column) && !near(map, row, column, OPEN_WEED_WATER_CLEAR, '~')
                        && !near(map, row, column, 1, '#')) {
                    open.add(new int[]{row, column});
                }
            }
        }
        Collections.shuffle(open, random);
        int openWeeds = 0;
        for (int[] spot : open) {
            if (openWeeds > OPEN_WEED_LIMIT - WEED_CLUMP.length) {
                break;
            }
            double centreX = (spot[1] + 0.5) * tile;
            double centreY = (spot[0] + 0.5) * tile;
            if (!farFrom(clumps, centreX, centreY, OPEN_WEED_SPACING)) {
                continue;
            }
            clumps.add(new double[]{centreX, centreY});
            openWeeds += placeClump(map, tile, centreX, centreY, midU, midV, random, turns, added, counts);
        }
        // Loose stones on the same open sand, clear of the weed clumps.
        Collections.shuffle(open, random);
        List<double[]> openStones = new ArrayList<>();
        for (int[] spot : open) {
            if (openStones.size() >= OPEN_STONE_LIMIT) {
                break;
            }
            double x = (spot[1] + random.nextDouble()) * tile;
            double y = (spot[0] + random.nextDouble()) * tile;
            if (!farFrom(openStones, x, y, OPEN_STONE_SPACING) || !farFrom(clumps, x, y, STONE_CLEAR)) {
                continue;
            }
            openStones.add(new double[]{x, y});
            String name = STONES[random.nextInt(STONES.length)];
            added.add(line(name, pick(turns.get(name), random), x, y, counts));
        }
        placePalisade(map, rows, columns, tile, added, counts);

        List<String> kept = new ArrayList<>();
        for (String line : Files.readAllLines(objectsPath, StandardCharsets.UTF_8)) {
            if (line.startsWith(MARKER)) {
                break;
            }
            if (!line.isBlank()) {
                kept.add(line);
            }
        }
        // Thin the loose scatter (spec 077): place_doodads.py wrote it last, after its room
        // arrangements. Two in three are commented out (kept in the file, so a rerun thins the
        // same ones).
        int thinned = 0;
        int scatterStart = kept.size() - SCATTER_LINES;
        for (int i = Math.max(1, scatterStart); i < kept.size(); i++) {
            String line = kept.get(i);
            if ((i - scatterStart) % SCATTER_KEEP_ONE_IN != 0 && !line.startsWith("#")) {
                kept.set(i, THINNED + line);
            }
            if (kept.get(i).startsWith(THINNED)) {
                thinned++;
            }
        }
        // 6. The views of the Hillock and exit spots (spec 077 capture scenarios) get their own
        // budgets, so tuning them moves nothing elsewhere on the beach.
        StringBuilder areas = new StringBuilder();
        if (!Double.isNaN(bossX)) {
            placeBossPalisade(map, tile, bossX, bossY, added, counts);
            placeBossCamp(map, tile, bossX - HILLOCK_SPOT_BEFORE, bossY, added, counts);
            areas.append(fitArea("hillock", bossX - HILLOCK_SPOT_BEFORE, bossY, HILLOCK_BUDGET, kept, added, map,
                    tile, midU, midV, turns, counts));
        }
        double[] gateMiddle = gateCentre(map, tile);
        if (gateMiddle != null) {
            int size = tile;
            double[] exitSpot = gateSpot(gateMiddle[0], gateMiddle[1], (x, y) -> floorAt(map, size, x, y)
                    && floorAt(map, size, x + 24, y) && floorAt(map, size, x - 24, y)
                    && floorAt(map, size, x, y + 24) && floorAt(map, size, x, y - 24));
            areas.append(fitArea("exit", exitSpot[0], exitSpot[1], EXIT_BUDGET, kept, added, map, tile, midU, midV,
                    turns, counts));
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
                + " in " + clumps.size() + " weed clumps; kept " + kept.size() + " lines of place_doodads.py, "
                + thinned + " of its loose scatter commented out;" + areas;
    }

    // The palisade of Hillock's ground (spec 077: the real frame at 140 s shows the camp's stakes
    // right beside him): pieces turned 120 degrees along the rock edge east of him that faces his
    // sand, every PALISADE_STEP rows, two tiles into the rock so they never narrow the floor.
    private static void placeBossPalisade(List<String> map, int tile, double bossX, double bossY, List<String> added,
                                          Map<String, Integer> counts) {
        int bossColumn = (int) (bossX / tile);
        int bossRow = (int) (bossY / tile);
        int placed = 0;
        for (int row = Math.max(0, bossRow - BOSS_PALISADE_ROWS_ABOVE); row <= Math.min(map.size() - 1,
                bossRow + BOSS_PALISADE_ROWS_BELOW); row += PALISADE_STEP) {
            String line = map.get(row);
            for (int column = bossColumn; column < Math.min(line.length() - 2, bossColumn + BOSS_PALISADE_REACH); column++) {
                if (isFloor(map, row, column) && line.charAt(column + 1) == '#' && line.charAt(column + 2) == '#') {
                    String name = placed % 2 == 0 ? "palisade_v01_01" : "palisade_v01_02";
                    added.add(line(name, 120, (column + 2.5) * tile, (row + 0.5) * tile, counts));
                    placed++;
                    break;
                }
            }
        }
    }

    // The camp wall along the cliff foot above Hillock's ground (spec 077, review of attempt 3: the
    // real frame at 140 s is dominated by a torch-lit palisade running beside the boss ground; the
    // pieces east of him alone stayed at the edge of the view). A row of palisade pieces turned 0
    // (facing the viewer) standing on the first sand row under the cliff, so they are drawn over
    // the cliff's side wall, every PALISADE_STEP columns across the middle of the view around
    // (centreX, centreY); a torch (the town's towntorch2, the camp's own torch model) in front of
    // every CAMP_TORCH_EVERY-th piece. A column whose cliff foot is not in the upper part of the
    // view, or that has no open sand below it, gets none. No randomness.
    private static void placeBossCamp(List<String> map, int tile, double centreX, double centreY, List<String> added,
                                      Map<String, Integer> counts) {
        double halfWidth = Engine.Config.GAME_WIDTH / Engine.Camera.ZOOM / 2;
        double halfHeight = Engine.Config.GAME_HEIGHT / Engine.Camera.ZOOM / 2;
        int firstColumn = (int) ((centreX - halfWidth * CAMP_INNER) / tile);
        int lastColumn = (int) ((centreX + halfWidth * CAMP_INNER) / tile);
        int topRow = Math.max(1, (int) ((centreY - halfHeight) / tile));
        int lowestRow = (int) ((centreY - halfHeight * (1 - 2 * CAMP_UPPER_SHARE)) / tile);
        int placed = 0;
        for (int column = firstColumn; column <= lastColumn; column += PALISADE_STEP) {
            for (int row = topRow; row <= lowestRow && row + 2 < map.size(); row++) {
                if (map.get(row - 1).charAt(column) == '#' && map.get(row).charAt(column) == '.'
                        && map.get(row + 1).charAt(column) == '.' && map.get(row + 2).charAt(column) == '.') {
                    String name = placed % 2 == 0 ? "palisade_v01_01" : "palisade_v01_02";
                    double x = (column + 0.5) * tile;
                    double y = (row + CAMP_FOOT) * tile;
                    added.add(line(name, 0, x, y, counts));
                    if (placed % CAMP_TORCH_EVERY == 1) {
                        added.add(line(TorchLight.TORCH_PREFIX + "2", 0, x, y + CAMP_TORCH_FRONT, counts));
                    }
                    placed++;
                    break;
                }
            }
        }
    }

    // The gate's middle as ZoneMap works it out (the mean of the E tiles' centres), or null.
    static double[] gateCentre(List<String> map, int tile) {
        double columns = 0;
        double rows = 0;
        int exits = 0;
        for (int row = 0; row < map.size(); row++) {
            for (int column = 0; column < map.get(row).length(); column++) {
                if (map.get(row).charAt(column) == 'E') {
                    columns += column + 0.5;
                    rows += row + 0.5;
                    exits++;
                }
            }
        }
        return exits == 0 ? null : new double[]{columns / exits * tile, rows / exits * tile};
    }

    // The strand_look_exit spot: the walkable point GATE_SPOT_DISTANCE px from the gate's middle
    // nearest to straight below it (the beach side), turning out up to 85 degrees either way.
    public static double[] gateSpot(double gateX, double gateY, java.util.function.BiPredicate<Double, Double> walkable) {
        for (int turn = 0; turn <= 85; turn += 5) {
            for (int side : new int[]{1, -1}) {
                double angle = Math.toRadians(90 + side * turn);
                double x = gateX + Math.cos(angle) * GATE_SPOT_DISTANCE;
                double y = gateY + Math.sin(angle) * GATE_SPOT_DISTANCE;
                if (walkable.test(x, y)) {
                    return new double[]{x, y};
                }
            }
        }
        return new double[]{gateX, gateY + GATE_SPOT_DISTANCE};
    }

    private static boolean floorAt(List<String> map, int tile, double x, double y) {
        int row = (int) Math.floor(y / tile);
        int column = (int) Math.floor(x / tile);
        return row >= 0 && row < map.size() && column >= 0 && column < map.get(row).length() && isFloor(map, row, column);
    }

    // Brings one spot's view (the screen around (centreX, centreY) at the game's zoom) into its
    // budget: {fewest weed clumps, most weed clumps, fewest rocks, most rocks}, counted as the
    // capture scenario counts them (weeds within CLUMP_REACH of each other are one clump). Takes
    // out this tool's own rocks and weed clumps farthest from the middle first, and adds clumps
    // and stones with a seed of the area's own, so nothing outside the view changes. The lines
    // of place_doodads.py are never removed. Returns what it did.
    private static String fitArea(String area, double centreX, double centreY, int[] budget, List<String> kept,
                                  List<String> added, List<String> map, int tile, double midU, double midV,
                                  Map<String, List<Integer>> turns, Map<String, Integer> counts) {
        double halfWidth = Engine.Config.GAME_WIDTH / Engine.Camera.ZOOM / 2;
        double halfHeight = Engine.Config.GAME_HEIGHT / Engine.Camera.ZOOM / 2;
        Random local = new Random(SEED * 31 + area.hashCode());
        int rocksOut = 0;
        int rocksIn = 0;
        int clumpsOut = 0;
        int clumpsIn = 0;
        // Too many rocks: this tool's own, small stones first, farthest from the middle first.
        while (true) {
            List<Placed> rocks = inView(kept, added, "rock", centreX, centreY, halfWidth, halfHeight);
            if (rocks.size() <= budget[3]) {
                break;
            }
            Placed out = null;
            for (Placed rock : rocks) {
                if (rock.ours && (out == null || rank(rock, centreX, centreY) > rank(out, centreX, centreY))) {
                    out = rock;
                }
            }
            if (out == null) {
                break;
            }
            added.remove(out.line);
            counts.merge("rock", -1, Integer::sum);
            rocksOut++;
        }
        // Too many weed clumps: whole clumps of this tool's weeds, farthest from the middle first.
        while (true) {
            List<List<Placed>> groups = groups(inView(kept, added, "weed", centreX, centreY, halfWidth, halfHeight));
            if (groups.size() <= budget[1]) {
                break;
            }
            List<Placed> out = null;
            double outDistance = -1;
            for (List<Placed> group : groups) {
                boolean ours = group.stream().allMatch(weed -> weed.ours);
                double distance = group.stream().mapToDouble(weed -> Math.hypot(weed.x - centreX, weed.y - centreY))
                        .min().orElse(0);
                if (ours && distance > outDistance) {
                    out = group;
                    outDistance = distance;
                }
            }
            if (out == null) {
                break;
            }
            for (Placed weed : out) {
                added.remove(weed.line);
                counts.merge("weed", -1, Integer::sum);
            }
            clumpsOut++;
        }
        // Too few: put the cliff_beach clump (or a stone) down on open sand in the middle of the
        // view, away from water and from the other weeds.
        for (int tries = 0; tries < AREA_TRIES; tries++) {
            List<List<Placed>> groups = groups(inView(kept, added, "weed", centreX, centreY, halfWidth, halfHeight));
            List<Placed> rocks = inView(kept, added, "rock", centreX, centreY, halfWidth, halfHeight);
            boolean wantWeeds = groups.size() < budget[0];
            boolean wantRocks = rocks.size() < budget[2];
            if (!wantWeeds && !wantRocks) {
                break;
            }
            double x = centreX + (local.nextDouble() * 2 - 1) * halfWidth * AREA_INNER;
            double y = centreY + (local.nextDouble() * 2 - 1) * halfHeight * AREA_INNER;
            int row = (int) (y / tile);
            int column = (int) (x / tile);
            if (!floorAt(map, tile, x, y) || near(map, row, column, AREA_WATER_CLEAR, '~')
                    || near(map, row, column, 1, '#') || near(map, row, column, 1, 'E')) {
                continue;
            }
            List<double[]> others = new ArrayList<>();
            for (Placed placed : inView(kept, added, null, centreX, centreY, halfWidth, halfHeight)) {
                others.add(new double[]{placed.x, placed.y});
            }
            if (!farFrom(others, x, y, AREA_SPACING)) {
                continue;
            }
            if (wantWeeds) {
                placeClump(map, tile, x, y, midU, midV, local, turns, added, counts);
                clumpsIn++;
            } else {
                String name = STONES[local.nextInt(STONES.length)];
                added.add(line(name, pick(turns.get(name), local), x, y, counts));
                rocksIn++;
            }
        }
        int weedClumps = groups(inView(kept, added, "weed", centreX, centreY, halfWidth, halfHeight)).size();
        int rocks = inView(kept, added, "rock", centreX, centreY, halfWidth, halfHeight).size();
        return String.format(java.util.Locale.ROOT, " %s view around %.0f,%.0f: rocks -%d +%d, weed clumps -%d +%d"
                        + " placed, now %d weed clumps (budget %d-%d) and %d rocks (budget %d-%d);", area, centreX,
                centreY, rocksOut, rocksIn, clumpsOut, clumpsIn, weedClumps, budget[0], budget[1], rocks, budget[2],
                budget[3]);
    }

    // One object line of the file: whether this tool wrote it (ours), its kind and ground point.
    private record Placed(String line, boolean ours, String kind, double x, double y) {
    }

    // The objects of a kind (null: every kind) whose ground point is in the view.
    private static List<Placed> inView(List<String> kept, List<String> added, String kind, double centreX,
                                       double centreY, double halfWidth, double halfHeight) {
        List<Placed> found = new ArrayList<>();
        for (List<String> lines : List.of(kept, added)) {
            for (String line : lines) {
                if (line.startsWith("#")) {
                    continue;
                }
                String[] fields = line.split(";");
                double x = Double.parseDouble(fields[1]);
                double y = Double.parseDouble(fields[2]);
                String what = ZoneObjects.kindOf(fields[0]);
                if ((kind == null || kind.equals(what)) && Math.abs(x - centreX) <= halfWidth
                        && Math.abs(y - centreY) <= halfHeight) {
                    found.add(new Placed(line, lines == added, what, x, y));
                }
            }
        }
        return found;
    }

    // Small stones go before large rocks, then the farthest from the middle.
    private static double rank(Placed rock, double centreX, double centreY) {
        return (rock.line.contains("stones") ? 1e6 : 0) + Math.hypot(rock.x - centreX, rock.y - centreY);
    }

    // Weeds within CLUMP_REACH of another of the group are one clump (as the capture scenario counts).
    private static List<List<Placed>> groups(List<Placed> weeds) {
        List<List<Placed>> groups = new ArrayList<>();
        boolean[] taken = new boolean[weeds.size()];
        for (int start = 0; start < weeds.size(); start++) {
            if (taken[start]) {
                continue;
            }
            List<Placed> group = new ArrayList<>();
            ArrayDeque<Integer> open = new ArrayDeque<>();
            open.add(start);
            taken[start] = true;
            while (!open.isEmpty()) {
                Placed weed = weeds.get(open.poll());
                group.add(weed);
                for (int other = 0; other < weeds.size(); other++) {
                    if (!taken[other] && Math.hypot(weeds.get(other).x - weed.x, weeds.get(other).y - weed.y) <= CLUMP_REACH) {
                        taken[other] = true;
                        open.add(other);
                    }
                }
            }
            groups.add(group);
        }
        return groups;
    }

    // Puts the cliff_beach weed clump down whole at a point, turned by a random sixth of a turn
    // (so copies differ), leaving out the weeds that would fall off the floor. Returns how many.
    private static int placeClump(List<String> map, int tile, double centreX, double centreY, double midU,
                                  double midV, Random random, Map<String, List<Integer>> turns, List<String> added,
                                  Map<String, Integer> counts) {
        int sixths = random.nextInt(6);
        double angle = Math.toRadians(sixths * 60);
        int placed = 0;
        for (Object[] weed : WEED_CLUMP) {
            double u0 = (int) weed[0] - midU;
            double v0 = (int) weed[1] - midV;
            double u = u0 * Math.cos(angle) - v0 * Math.sin(angle);
            double v = u0 * Math.sin(angle) + v0 * Math.cos(angle);
            double x = centreX + (u - v) * DIAGONAL * PIXELS_PER_UNIT;
            double y = centreY + (u + v) * DIAGONAL * SQUASH * PIXELS_PER_UNIT;
            int row = (int) (y / tile);
            int column = (int) (x / tile);
            if (row < 0 || row >= map.size() || column < 0 || column >= map.get(0).length() || !isFloor(map, row, column)) {
                continue;
            }
            String name = (String) weed[2];
            added.add(line(name, nearestTurn(turns.get(name), 45 + sixths * 60), x, y, counts));
            placed++;
        }
        return placed;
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
    // Lioneye's Watch palisade (spec 077: the real frames at 140 and 150 s show the camp's wall of
    // sharpened stakes at the gate; model Metadata/Terrain/Doodads/Encampment/palisade_v01_01/02.ao,
    // exported with export_doodads.py). A row along the cliff top on the land side of the gate:
    // on rock tiles only, kept PALISADE_FLOOR_CLEAR tiles from any floor so it never narrows a path.
    // No randomness, so the other placements stay the same.
    private static void placePalisade(List<String> map, int rows, int columns, int tile, List<String> added,
                                      Map<String, Integer> counts) {
        int gateRow = -1;
        int gateColumn = Integer.MAX_VALUE;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (map.get(row).charAt(column) == 'E') {
                    gateRow = Math.max(gateRow, row);
                    gateColumn = Math.min(gateColumn, column);
                }
            }
        }
        if (gateRow < 0) {
            return;
        }
        int placed = 0;
        for (int column = gateColumn - PALISADE_STEP; column >= 0 && placed < PALISADE_SEGMENTS; column -= PALISADE_STEP) {
            int row = gateRow - 1;
            if (map.get(row).charAt(column) != '#' || near(map, row, column, PALISADE_FLOOR_CLEAR, '.')
                    || near(map, row, column, PALISADE_FLOOR_CLEAR, 'E')) {
                continue;
            }
            String name = placed % 2 == 0 ? "palisade_v01_01" : "palisade_v01_02";
            added.add(line(name, 0, (column + 0.5) * tile, (row + 0.5) * tile, counts));
            placed++;
        }
    }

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
        String kind = name.contains("weed") ? "weed" : name.contains("stones") || name.contains("rock") ? "rock"
                : name.startsWith("palisade") ? "palisade" : name.startsWith(TorchLight.TORCH_PREFIX) ? "torch" : "wreck";
        counts.merge(kind, 1, Integer::sum);
        return String.format(java.util.Locale.ROOT, "%s_%03d;%.0f;%.0f", name, turn, x, y);
    }

    private static long key(int row, int column) {
        return ((long) row << 32) | (column & 0xFFFFFFFFL);
    }
}
