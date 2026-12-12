package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.actors.Monster;
import Exile.actors.MonsterPack;
import Exile.tools.ClearAroundMarks;
import Exile.tools.MapDoorStamp;
import Exile.ui.MapMarks;
import Exile.ui.WorldPanel;
import Exile.world.AreaDefinition;
import Exile.world.AreaInstance;
import Exile.world.Decoration;
import Exile.world.WaypointObject;
import Exile.world.ZoneMap;
import Exile.world.ZoneObjects;
import java.awt.Color;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import static scenarios.ScenarioSupport.describeMarks;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.walkableNear;

// The capture scenarios of spec 148-coast-map: The Coast built from the captured overlay, with its
// three exits, its waypoint and its packs.
public final class Spec148CoastMap {
    static final String COAST = "1_1_2";
    static final String MUD_FLATS = "1_1_3";
    static final String TIDAL_ISLAND = "1_1_2a";
    static final String TOWN_ID = "1_1_town";
    // Overlay pixel to tile: column = (x - 310) / 4, row = (y - 159) / 2.832 (the_coast.properties).
    static final double OVERLAY_LEFT = 310;
    static final double OVERLAY_TOP = 159;
    static final double OVERLAY_PER_COLUMN = 4;
    static final double OVERLAY_PER_ROW = 32 / 11.3;
    static final String[] DOOR_MARKS = {
            "exit", "79.75", "200.57", "5",     // town door (629, 727)
            "exit", "425.25", "135.25", "5",    // The Mud Flats (2011, 542)
            "exit", "452.0", "210.46", "5",     // The Tidal Island (2118, 755)
            "spawn", "72", "211"};
    // Spec Scope 6: no decoration within 150 px of an exit's centre, an arrival point or the waypoint.
    static final double DECORATION_CLEAR = 150;
    // The overlay screenshot the map is traced from, and the crop given to overlay_to_map.py.
    static final String OVERLAY = "C:/Projects/poe-extract/captures/1_1_2/overlay_1.png";
    static final int[] CROP = {230, 120, 2300, 1100};
    // The screenshot's UI boxes (reference "Real pictures"; x0, y0, x1, y1 in screenshot pixels).
    static final String[] UI_BOX_NAMES = {"buff icons", "area info box", "quest box", "HUD"};
    static final int[][] UI_BOXES = {{50, 10, 330, 100}, {2300, 50, 2560, 220}, {2020, 260, 2560, 390},
            {0, 1130, 2560, 1440}};
    // Reference "Distances between marks" (world px, from the overlay's markers).
    static final double TOWN_TO_WAYPOINT = 10441;
    static final double TOWN_TO_MUD_FLATS = 11252;
    static final double WAYPOINT_TO_MUD_FLATS = 1150;
    static final double WAYPOINT_TO_TIDAL = 2133;
    static final double MUD_FLATS_TO_TIDAL = 2555;
    static final double ARRIVAL_LIMIT = 250;

    private Spec148CoastMap() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("coast_map_build", CoastMapBuild::new);
        registry.register("coast_map_overview", CoastMapOverview::new);
        registry.register("coast_travel", CoastTravel::new);
        registry.register("coast_exits_waypoint", CoastExitsWaypoint::new);
        registry.register("coast_map_icons", CoastMapIcons::new);
        registry.register("coast_packs_on_map", CoastPacksOnMap::new);
    }

    // Tool run (as strand_look_place), from the repo folder: stamps the three doors and the spawn on
    // resources/maps/the_coast.map, then (after place_doodads.py wrote the_coast.objects) comments out
    // the decorations within DECORATION_CLEAR px of the marks.
    static class CoastMapBuild implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 1) {
                try {
                    FrameCapture.note("coast_map_build: " + MapDoorStamp.stamp(
                            java.nio.file.Path.of("resources/maps/the_coast.map"), DOOR_MARKS).replace("\n", "; "));
                    FrameCapture.note("coast_map_build: " + ClearAroundMarks.clear(ZoneMap.load("the_coast"),
                            java.nio.file.Path.of("resources/maps/the_coast.objects"), DECORATION_CLEAR));
                } catch (java.io.IOException e) {
                    throw new RuntimeException(e);
                }
                FrameCapture.request("coast_map_build");
            } else if (updatesInZone == 3) {
                game.stop();
            }
        }
    }

    // What the scenarios of a map traced from an overlay share (The Coast's, The Tidal Island's of
    // spec 154): getting there, putting the player down, measuring the grid, the marks, the map icons,
    // the decoration and the travel steps.
    abstract static class CoastScript extends Spec125MapIcons.MapIconsScript {
        private static final int GRID_CELL = 3;
        private static final int GAP = 20;
        private static final int HEADER = 50;

        // Script steps: straight to The Coast (from the Strand: no entrance, so the spawn P),
        // 30 updates there; clear: its monsters taken away (test set-up, nothing walks into the shots).
        protected void toCoast(boolean clear) {
            toArea(COAST, clear);
        }

        protected void toArea(String areaId, boolean clear) {
            then(1, () -> game.travelTo(areaId));
            thenWhen(() -> zone != null && areaId.equals(game.getCurrentAreaId()), 30, () -> {
                if (clear) {
                    zone.getInstance().removeMonstersNowIf(monster -> true);
                }
                note("in " + zone.getArea().getId() + " \"" + zone.getArea().getName() + "\", map "
                        + zone.getInstance().getMap().getName() + ", feet (" + feet() + "), monsters taken away = " + clear);
            });
        }

        // Script steps: stands 300 px from the exit to the area, hovers it and clicks it.
        protected void clickExitSteps(String target) {
            then(1, () -> {
                exit = exitTo(target);
                standFromExit(300);
            });
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("exit -> " + target + " hovered");
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
        }

        // Script steps: the player put at a spot, 30 updates to explore round it.
        protected void standAt(String what, java.util.function.Supplier<double[]> where) {
            then(30, () -> {
                double[] wanted = where.get();
                double[] spot = walkableNear(map(), wanted[0], wanted[1]);
                placePlayer(spot[0], spot[1]);
                note("player put " + what + " at (" + feet() + "), tile " + playerTile());
            });
        }

        protected boolean[][] reachedFromSpawn() {
            ZoneMap map = map();
            boolean[][] reached = new boolean[map.getRows()][map.getColumns()];
            java.util.ArrayDeque<Point> open = new java.util.ArrayDeque<>();
            Point spawn = new Point((int) (map.getSpawnX() / map.getTileSize()), (int) (map.getSpawnY() / map.getTileSize()));
            reached[spawn.y][spawn.x] = true;
            open.add(spawn);
            int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            while (!open.isEmpty()) {
                Point tile = open.poll();
                for (int[] side : sides) {
                    int c = tile.x + side[0];
                    int r = tile.y + side[1];
                    if (c >= 0 && r >= 0 && c < map.getColumns() && r < map.getRows() && !reached[r][c]
                            && walkable(map.tileAtCell(c, r))) {
                        reached[r][c] = true;
                        open.add(new Point(c, r));
                    }
                }
            }
            return reached;
        }

        // AC1: the grid's size and walkable share against their limits ({low, high} each), and the
        // walkable tiles reached from P; returns the tiles reached.
        protected boolean[][] noteGrid(int[] columnLimits, int[] rowLimits, int[] shareLimits) {
            ZoneMap map = map();
            int columns = map.getColumns();
            int rows = map.getRows();
            boolean[][] reached = reachedFromSpawn();
            int walkableCount = 0;
            int reachedCount = 0;
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    walkableCount += walkable(map.tileAtCell(column, row)) ? 1 : 0;
                    reachedCount += reached[row][column] ? 1 : 0;
                }
            }
            double share = 100.0 * walkableCount / (columns * rows);
            note(String.format(Locale.ROOT, "AC1 map %s: %d x %d tiles of %d px (%d x %d world px); columns %d-%d = %b,"
                            + " rows %d-%d = %b; walkable %d of %d tiles = %.1f %% (%d-%d = %b)", map.getName(), columns, rows,
                    map.getTileSize(), map.getWorldWidth(), map.getWorldHeight(), columnLimits[0], columnLimits[1],
                    columns >= columnLimits[0] && columns <= columnLimits[1], rowLimits[0], rowLimits[1],
                    rows >= rowLimits[0] && rows <= rowLimits[1], walkableCount, columns * rows, share, shareLimits[0],
                    shareLimits[1], share >= shareLimits[0] && share <= shareLimits[1]));
            int stray = walkableCount - reachedCount;
            note(String.format(Locale.ROOT, "AC1 connected = %b: %d of %d walkable tiles reached from P; stray pockets %d"
                            + " tiles = %.2f %% (under 2 %% = %b)", stray < 0.02 * walkableCount, reachedCount, walkableCount,
                    stray, 100.0 * stray / walkableCount, stray < 0.02 * walkableCount));
            return reached;
        }

        // AC1: the screenshot's UI boxes through the crop (overlay pixel (left, top) is the grid's
        // corner): the walkable tiles whose centre falls inside each.
        protected void noteUiBoxes(double left, double top, String[] names, int[][] boxes) {
            ZoneMap map = map();
            for (int i = 0; i < boxes.length; i++) {
                int[] box = boxes[i];
                int inside = 0;
                for (int row = 0; row < map.getRows(); row++) {
                    for (int column = 0; column < map.getColumns(); column++) {
                        double x = left + (column + 0.5) * OVERLAY_PER_COLUMN;
                        double y = top + (row + 0.5) * OVERLAY_PER_ROW;
                        if (x >= box[0] && x < box[2] && y >= box[1] && y < box[3] && walkable(map.tileAtCell(column, row))) {
                            inside++;
                        }
                    }
                }
                note(String.format(Locale.ROOT, "AC1 walkable tiles inside the screenshot's %s (%d-%d x %d-%d px): %d"
                        + " (0 = %b)", names[i], box[0], box[2], box[1], box[3], inside, inside == 0));
            }
        }

        protected void noteExitReachable(boolean[][] reached, String target) {
            ZoneMap.Exit exit = exitTo(target);
            boolean reachable = false;
            for (Point tile : exit.getTiles()) {
                reachable |= reached[tile.y][tile.x];
            }
            note("AC2 exit to " + target + " reachable from P over walkable tiles = " + reachable);
        }

        // "<name> at (x, y), tile (c, r), inside = .., walkable = .., open ground for the body = ..".
        protected String placeLine(String name, double[] spot) {
            ZoneMap map = map();
            boolean inside = spot[0] >= 0 && spot[1] >= 0 && spot[0] < map.getWorldWidth() && spot[1] < map.getWorldHeight();
            return String.format(Locale.ROOT, "AC2 %s at (%.0f, %.0f), tile (%s), inside = %b, walkable = %b, open ground"
                            + " for the body = %b, on an exit tile = %b", name, spot[0], spot[1], tileOf(spot), inside,
                    map.isWalkable(spot[0], spot[1]), zone.isOpenGround(spot[0], spot[1]), map.isExit(spot[0], spot[1]));
        }

        // AC2: the exit to an area, its centre, and the arrival point from that area with its distance.
        protected void noteExitAndArrival(String target) {
            ZoneMap map = map();
            ZoneMap.Exit exit = exitTo(target);
            note(placeLine("exit -> " + exit.getTarget() + " (" + exit.getTiles().size() + " tiles), centre", centre(exit)));
            double[] arrival = map.entranceFrom(target);
            double away = distance(arrival, centre(exit));
            note(placeLine("arrival entrance." + target, arrival) + String.format(Locale.ROOT, "; %.0f px from its exit's"
                    + " centre (at most %.0f = %b)", away, ARRIVAL_LIMIT, away <= ARRIVAL_LIMIT));
        }

        // The marks of one map: each door's tile against its exit's centre tile (within 3 tiles).
        protected void noteMapMarks(String ac, String shot, String which, List<MapMarks.Mark> marks, String... wanted) {
            note(ac + " " + shot + ": " + which + " marks " + describeMarks(marks));
            int tileSize = map().getTileSize();
            for (String each : wanted) {
                if (each.equals(MapMarks.WAYPOINT)) {
                    note(ac + " " + shot + ": " + which + " holds waypoint = " + (count(marks, MapMarks.WAYPOINT) > 0));
                    continue;
                }
                MapMarks.Mark door = doorTo(marks, each);
                ZoneMap.Exit exit = exitTo(each);
                int column = (int) Math.floor(exit.getCentreX() / tileSize);
                int row = (int) Math.floor(exit.getCentreY() / tileSize);
                if (door == null) {
                    note(ac + " " + shot + ": " + which + " holds door " + each + " = false  <-- WRONG");
                    continue;
                }
                int off = Math.max(Math.abs(door.column() - column), Math.abs(door.row() - row));
                note(String.format(Locale.ROOT, "%s %s: %s holds door %s = true, at tile (%d, %d), the exit's centre tile"
                        + " (%d, %d): %d tiles off (within 3 = %b)", ac, shot, which, each, door.column(), door.row(), column,
                        row, off, off <= 3));
            }
        }

        // The decoration pieces placed from the map's .objects, and those near the marks.
        protected void noteDecorations(String ac, int atLeast) {
            ZoneObjects objects = ZoneObjects.load(map());
            List<double[]> marks = ClearAroundMarks.marks(map());
            int near = 0;
            double nearest = Double.MAX_VALUE;
            for (Decoration decoration : objects.all()) {
                for (double[] spot : marks) {
                    double away = Math.hypot(decoration.getGroundX() - spot[0], decoration.getGroundY() - spot[1]);
                    nearest = Math.min(nearest, away);
                    near += away < DECORATION_CLEAR ? 1 : 0;
                }
            }
            for (ZoneObjects.BarrelSpot barrel : objects.getBarrelSpots()) {
                for (double[] spot : marks) {
                    double away = Math.hypot(barrel.x() - spot[0], barrel.y() - spot[1]);
                    nearest = Math.min(nearest, away);
                    near += away < DECORATION_CLEAR ? 1 : 0;
                }
            }
            int placed = objects.all().size() + objects.getBarrelSpots().size();
            note(String.format(Locale.ROOT, "%s decoration pieces placed from %s.objects: %d (%d decorations, %d"
                            + " barrel spots; at least %d = %b), by kind %s; within %.0f px of an exit's centre, an arrival"
                            + " point or the waypoint (%d marks): %d (0 = %b), the nearest %.0f px", ac, map().getName(), placed,
                    objects.all().size(), objects.getBarrelSpots().size(), atLeast, placed >= atLeast,
                    objects.getCountsByKind(), DECORATION_CLEAR, marks.size(), near, near == 0, nearest));
        }

        // Top: the overlay's crop, scaled to the grid's width, with the UI boxes; below: the tiles,
        // 3 px each, with the marks ({label, double[] spot} each).
        protected void overviewPicture(String shot, String overlayPath, int[] crop, int[][] boxes, List<Object[]> marks,
                                       String showing) {
            ZoneMap map = map();
            int gridWidth = map.getColumns() * GRID_CELL;
            int gridHeight = map.getRows() * GRID_CELL;
            BufferedImage overlay = null;
            try {
                overlay = javax.imageio.ImageIO.read(new java.io.File(overlayPath));
            } catch (java.io.IOException e) {
                note("the overlay screenshot could not be read: " + e);
            }
            double cropScale = (double) gridWidth / (crop[2] - crop[0]);
            int cropHeight = overlay == null ? 0 : (int) Math.round((crop[3] - crop[1]) * cropScale);
            int gridTop = HEADER + cropHeight + (overlay == null ? 0 : HEADER);
            BufferedImage picture = new BufferedImage(gridWidth + 2 * GAP, gridTop + gridHeight + GAP, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, picture.getWidth(), picture.getHeight(), new Color(20, 20, 24));
            canvas.setFontSize(22);
            if (overlay != null) {
                canvas.drawString(GAP, 32, "The overlay screenshot, crop (" + crop[0] + ", " + crop[1] + ")-(" + crop[2] + ", "
                        + crop[3] + "); yellow: its UI boxes", Color.WHITE);
                graphics.drawImage(overlay, GAP, HEADER, GAP + gridWidth, HEADER + cropHeight, crop[0], crop[1], crop[2], crop[3], null);
                graphics.setColor(Color.YELLOW);
                for (int[] box : boxes) {
                    int x0 = GAP + (int) Math.round((Math.max(box[0], crop[0]) - crop[0]) * cropScale);
                    int y0 = HEADER + (int) Math.round((Math.max(box[1], crop[1]) - crop[1]) * cropScale);
                    int x1 = GAP + (int) Math.round((Math.min(box[2], crop[2]) - crop[0]) * cropScale);
                    int y1 = HEADER + (int) Math.round((Math.min(box[3], crop[3]) - crop[1]) * cropScale);
                    if (x1 > x0 && y1 > y0) {
                        graphics.drawRect(x0, y0, x1 - x0, y1 - y0);
                    }
                }
            }
            canvas.drawString(GAP, gridTop - 18, zone.getArea().getName() + "'s tiles (" + map.getColumns() + " x "
                    + map.getRows() + "): floor, rock, water, exits (orange), P (green); red: the marks", Color.WHITE);
            drawGrid(canvas, map, gridTop);
            drawMarks(canvas, map, gridTop, marks);
            graphics.dispose();
            FrameCapture.save(shot, picture);
            note("AC1 " + shot + ".png: top the overlay's crop scaled to the grid's width, below the tiles at "
                    + GRID_CELL + " px each with " + showing);
        }

        private void drawGrid(Engine.Canvas canvas, ZoneMap map, int top) {
            Color floor = new Color(200, 185, 150);
            Color rock = new Color(90, 85, 80);
            Color exit = new Color(255, 140, 0);
            Color spawn = new Color(0, 255, 0);
            Color water = new Color(40, 70, 110);
            for (int row = 0; row < map.getRows(); row++) {
                for (int column = 0; column < map.getColumns(); column++) {
                    char tile = map.tileAtCell(column, row);
                    Color colour = tile == ZoneMap.FLOOR ? floor : tile == ZoneMap.ROCK ? rock : tile == ZoneMap.EXIT ? exit
                            : tile == ZoneMap.SPAWN ? spawn : water;
                    canvas.drawRectangle(GAP + column * GRID_CELL, top + row * GRID_CELL, GRID_CELL, GRID_CELL, colour);
                }
            }
        }

        private void drawMarks(Engine.Canvas canvas, ZoneMap map, int top, List<Object[]> marks) {
            double scale = (double) GRID_CELL / map.getTileSize();
            canvas.setFontSize(18);
            for (Object[] each : marks) {
                double[] spot = (double[]) each[1];
                int x = GAP + (int) (spot[0] * scale);
                int y = top + (int) (spot[1] * scale);
                canvas.drawCircle(x - 6, y - 6, 12, Color.RED);
                // Labels of the marks on the right side go to the left of their dot, inside the picture.
                String label = (String) each[0];
                int textX = x > GAP + map.getColumns() * GRID_CELL * 3 / 4 ? x - 10 - canvas.getTextWidth(label) : x + 9;
                // P is just below an exit: its label goes under its dot.
                int textY = label.equals("P") ? y + 22 : y - 8;
                canvas.drawString(textX + 1, textY + 1, label, Color.BLACK);
                canvas.drawString(textX, textY, label, Color.WHITE);
            }
        }

        protected void placePlayer(double x, double y) {
            player.placeAt(x, y);
            player.stop();
            paintGroundAround(zone, player);
        }

        protected ZoneMap map() {
            return zone.getInstance().getMap();
        }

        protected double[] centre(ZoneMap.Exit exit) {
            return new double[]{exit.getCentreX(), exit.getCentreY()};
        }

        protected double[] waypointMark() {
            return mark(map(), "waypoint");
        }

        protected String tileOf(double[] spot) {
            return (int) Math.floor(spot[0] / map().getTileSize()) + "," + (int) Math.floor(spot[1] / map().getTileSize());
        }
    }

    // AC1, AC2: the whole walkable grid beside the overlay's crop, its size, share, connectedness, the
    // UI boxes of the screenshot, and the marks with their distances and order.
    static class CoastMapOverview extends CoastScript {
        @Override
        protected String name() {
            return "coast_map_overview";
        }

        @Override
        protected void script() {
            toCoast(true);
            then(1, this::measure);
            then(1, this::noteMarks);
            then(1, this::picture);
        }

        private void measure() {
            boolean[][] reached = noteGrid(new int[]{380, 560}, new int[]{250, 390}, new int[]{25, 70});
            noteUiBoxes(OVERLAY_LEFT, OVERLAY_TOP, UI_BOX_NAMES, UI_BOXES);
            for (String target : new String[]{TOWN_ID, MUD_FLATS, TIDAL_ISLAND}) {
                noteExitReachable(reached, target);
            }
        }

        private void noteMarks() {
            ZoneMap map = map();
            note(placeLine("P (spawn)", new double[]{map.getSpawnX(), map.getSpawnY()}));
            for (String target : new String[]{TOWN_ID, MUD_FLATS, TIDAL_ISLAND}) {
                noteExitAndArrival(target);
            }
            double[] waypoint = waypointMark();
            note(placeLine("waypoint (waypoint= mark)", waypoint));
            double[] town = centre(exitTo(TOWN_ID));
            double[] mud = centre(exitTo(MUD_FLATS));
            double[] tidal = centre(exitTo(TIDAL_ISLAND));
            noteDistance("town exit -> waypoint", town, waypoint, TOWN_TO_WAYPOINT);
            noteDistance("town exit -> Mud Flats exit", town, mud, TOWN_TO_MUD_FLATS);
            noteDistance("waypoint -> Mud Flats exit", waypoint, mud, WAYPOINT_TO_MUD_FLATS);
            noteDistance("waypoint -> Tidal Island exit", waypoint, tidal, WAYPOINT_TO_TIDAL);
            noteDistance("Mud Flats exit -> Tidal Island exit", mud, tidal, MUD_FLATS_TO_TIDAL);
            note(String.format(Locale.ROOT, "AC2 order = %b: town exit x %.0f < waypoint x %.0f < Mud Flats exit x %.0f <"
                            + " Tidal Island exit x %.0f, and Mud Flats exit y %.0f < Tidal Island exit y %.0f",
                    town[0] < waypoint[0] && waypoint[0] < mud[0] && mud[0] < tidal[0] && mud[1] < tidal[1],
                    town[0], waypoint[0], mud[0], tidal[0], mud[1], tidal[1]));
            note("AC2 exits as the zone reads them: " + describeExits(zone));
        }

        private void noteDistance(String what, double[] a, double[] b, double expected) {
            double measured = distance(a, b);
            double off = 100 * (measured - expected) / expected;
            note(String.format(Locale.ROOT, "AC2 %s: %.0f px, expected %.0f (reference), %+.1f %% (within 30 %% = %b)", what,
                    measured, expected, off, Math.abs(off) <= 30));
        }

        private void picture() {
            ZoneMap map = map();
            List<Object[]> marks = new ArrayList<>();
            marks.add(new Object[]{"town exit", centre(exitTo(TOWN_ID))});
            marks.add(new Object[]{"Mud Flats exit", centre(exitTo(MUD_FLATS))});
            marks.add(new Object[]{"Tidal Island exit", centre(exitTo(TIDAL_ISLAND))});
            marks.add(new Object[]{"waypoint", waypointMark()});
            marks.add(new Object[]{"P", new double[]{map.getSpawnX(), map.getSpawnY()}});
            overviewPicture("coast_map_overview", OVERLAY, CROP, UI_BOXES, marks, "the exits, arrivals, P and the waypoint");
        }
    }

    // AC3, AC8: from the town through its Coast exit to The Coast and back, the arrival, the walk east
    // with the packs present and its frame times, the decoration counts, and the same instance again.
    static class CoastTravel extends CoastScript {
        private static final int WALK_SAMPLE = 300;
        private final List<Double> walkFrames = new ArrayList<>();
        private boolean timingWalk;
        private AreaInstance coastInstance;
        private int monstersBefore;
        private double startX;
        private int lifeTopUps;

        @Override
        protected String name() {
            return "coast_travel";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (zone == null || player == null) {
                return;
            }
            if (timingWalk) {
                walkFrames.add(game.getLastFrameMillis());
                // On east whenever a walk ends short of the sample.
                if (zone.getWalkTarget() == null && walkFrames.size() < WALK_SAMPLE) {
                    walkEast(1500);
                }
            }
            // Test set-up: the packs may notice the level 1 player on the walk; his life is topped up
            // so he is never killed (he never attacks, so the monsters left stay as they are).
            if (COAST.equals(game.getCurrentAreaId()) && player.getLife() < player.getMaximumLife() * 0.5) {
                player.refillInTown();
                lifeTopUps++;
            }
        }

        private void walkEast(double distance) {
            double[] spot = walkableNear(map(), player.getFeetX() + distance, player.getFeetY());
            zone.walkTo(spot[0], spot[1]);
        }

        @Override
        protected void script() {
            then(5, this::killHillock);
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () ->
                    note("in the town, Hillock dead = " + hillock.isDead()));
            clickExitSteps(COAST);
            thenWhen(() -> zone != null && COAST.equals(game.getCurrentAreaId()), 30, this::noteArrival);
            then(2, () -> {
                noteDecorations("AC8", 60);
                monstersBefore = zone.getInstance().countLivingMonsters();
                startX = player.getFeetX();
                walkFrames.clear();
                timingWalk = true;
                walkEast(3000);
            });
            thenWhen(() -> walkFrames.size() >= WALK_SAMPLE, 1, () -> {
                timingWalk = false;
                zone.walkTo(player.getFeetX(), player.getFeetY());
                List<Double> sample = walkFrames.subList(0, WALK_SAMPLE);
                note(frameTimeSummary("AC8 " + WALK_SAMPLE + " updates walking east from P with the packs present", sample));
                double total = 0;
                double slowest = 0;
                for (double millis : sample) {
                    total += millis;
                    slowest = Math.max(slowest, millis);
                }
                note(String.format(Locale.ROOT, "AC8 walk: average %.2f ms under 16.7 = %b, slowest %.2f ms under 60 = %b;"
                                + " walked %.0f px east, feet (%s), monsters %d, packs %d", total / WALK_SAMPLE,
                        total / WALK_SAMPLE < 16.7, slowest, slowest < 60, player.getFeetX() - startX, feet(),
                        zone.getInstance().countLivingMonsters(), zone.getInstance().getPacks().size()));
                monstersBefore = zone.getInstance().countLivingMonsters();
                coastInstance = zone.getInstance();
                note("AC3 before leaving The Coast: monsters left " + monstersBefore + "; life topped up (test set-up) "
                        + lifeTopUps + " times");
            });
            clickExitSteps(TOWN_ID);
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
                ZoneMap.Exit coastExit = exitTo(COAST);
                double away = Math.hypot(player.getFeetX() - coastExit.getCentreX(), player.getFeetY() - coastExit.getCentreY());
                note(String.format(Locale.ROOT, "AC3 back in %s: feet (%s), %.0f px from the town's Coast exit centre (at most"
                                + " 250 = %b), walkable = %b, the entrance.1_1_2 mark %s", game.getCurrentAreaId(), feet(), away,
                        away <= ARRIVAL_LIMIT, map().isWalkable(player.getFeetX(), player.getFeetY()),
                        ScenarioSupport.xy(map().entranceFrom(COAST))));
                FrameCapture.request("coast_travel_town_return");
            });
            clickExitSteps(COAST);
            thenWhen(() -> zone != null && COAST.equals(game.getCurrentAreaId()), 30, () -> note(String.format(Locale.ROOT,
                    "AC3 to The Coast again: same instance = %b (D4); monsters left %d before, %d after (equal = %b)",
                    zone.getInstance() == coastInstance, monstersBefore, zone.getInstance().countLivingMonsters(),
                    monstersBefore == zone.getInstance().countLivingMonsters())));
        }

        private void noteArrival() {
            AreaDefinition area = zone.getArea();
            ZoneMap map = map();
            ZoneMap.Exit townExit = exitTo(TOWN_ID);
            double away = Math.hypot(player.getFeetX() - townExit.getCentreX(), player.getFeetY() - townExit.getCentreY());
            note(String.format(Locale.ROOT, "AC3 area id %s, name \"%s\", level %d (2 = %b), map %s, loading picture %s",
                    area.getId(), area.getName(), area.getLevel(), area.getLevel() == 2, map.getName(),
                    game.getLastLoadingScreen().getPictureName()));
            note(String.format(Locale.ROOT, "AC3 feet (%s), tile (%s), walkable = %b, open ground = %b; %.0f px from the"
                            + " Coast's town exit centre (at most 250 = %b)", feet(), playerTile(),
                    map.isWalkable(player.getFeetX(), player.getFeetY()), zone.isOpenGround(player.getFeetX(), player.getFeetY()),
                    away, away <= ARRIVAL_LIMIT));
            Exile.audio.MusicTable.Line line = game.getMusic().getTable().lineFor(COAST);
            note("AC3 music = " + (line == null ? "none" : line.trackId()) + " (music.txt line; the map names "
                    + map.getSettings().getProperty("music") + "; playing " + game.getMusic().getCurrentTrack() + ")");
            note("AC3 the HUD's info line: \"Monster level: " + area.getLevel() + "    Monsters left: "
                    + zone.getInstance().countLivingMonsters() + "\" (drawn = " + Exile.DevMode.isInfoShown()
                    + "; reads \"Monster level: 2\" = " + (area.getLevel() == 2) + ")");
            FrameCapture.request("coast_arrival");
        }
    }

    // AC4, AC5: the Mud Flats exit (an area with no map) and the Tidal Island exit (hovered only), then
    // the waypoint stone: activated by the click, the world panel, and the round trip to the town and
    // back by the waypoints.
    static class CoastExitsWaypoint extends CoastScript {
        private WaypointObject stone;

        @Override
        protected String name() {
            return "coast_exits_waypoint";
        }

        // Script steps: by the exit, hover (label, optional shot), click, the line and the area.
        private void notBuiltSteps(String target, String shot) {
            hoverSteps(target, shot);
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(30, () -> {
            });
            then(1, () -> note("AC4 click on the exit -> " + target + ": line \"" + zone.getClosedLine() + "\", area "
                    + game.getCurrentAreaId() + " (stays 1_1_2 = " + COAST.equals(game.getCurrentAreaId()) + ")"));
        }

        // Script steps: by the exit, hover it, its label (optional shot); no click.
        private void hoverSteps(String target, String shot) {
            then(1, () -> {
                exit = exitTo(target);
                standFromExit(200);
            });
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC4 exit -> " + target + " hovered");
                String label = zone.getExits().getLastExitLabel();
                note("AC4 label \"" + label + "\" = \"" + zone.getExits().exitLabel(exit) + "\"");
                if (shot != null) {
                    FrameCapture.request(shot);
                }
            });
        }

        private WorldPanel panel() {
            return zone.getWorldPanel();
        }

        private WorldPanel.PinView pin(String areaId) {
            for (WorldPanel.PinView each : panel().getPins()) {
                if (each.areaId().equals(areaId)) {
                    return each;
                }
            }
            throw new IllegalStateException("No pin for " + areaId);
        }

        // Script steps: the mouse on a pin of the open world panel, and a click.
        private void clickPin(String areaId) {
            then(1, () -> game.getMouse().placeAt(pin(areaId).x(), pin(areaId).y()));
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(3, () -> game.getMouse().setLeftPressed(false));
        }

        // Script steps: a click on the zone's waypoint stone from where the player stands; waits for
        // the world panel.
        private void clickStone() {
            then(2, () -> {
                stone = zone.getWaypointObject();
                pointAtWorld(stone.getGroundX(), stone.getGroundY());
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(2, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> panel().isOpen(), 2, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
        }

        @Override
        protected void script() {
            // Through the town first, as in play (entering it activates its waypoint).
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 10, () -> note("in the town: activated "
                    + game.getWaypoints().getActivated()));
            toCoast(true);
            // The shots wait for the area's name banner to fade, so no text lies near the labels.
            thenWhen(() -> !zone.getAreaBanner().isVisible(), 1, () -> {
            });
            notBuiltSteps(MUD_FLATS, "coast_exit_mudflats");
            // The Tidal Island has its map since spec 154: its exit is only hovered (the travel is tidal_travel).
            hoverSteps(TIDAL_ISLAND, null);
            // And for the "(not built yet)" line to go.
            thenWhen(() -> zone.getClosedLine() == null, 1, () -> {
            });
            then(1, () -> {
                stone = zone.getWaypointObject();
                double[] markSpot = waypointMark();
                note(String.format(Locale.ROOT, "AC5 waypoint stone at (%d, %d), the waypoint= mark (%.0f, %.0f): %.1f px apart"
                                + " (within 2 = %b)", stone.getGroundX(), stone.getGroundY(), markSpot[0], markSpot[1],
                        Math.hypot(stone.getGroundX() - markSpot[0], stone.getGroundY() - markSpot[1]),
                        Math.hypot(stone.getGroundX() - markSpot[0], stone.getGroundY() - markSpot[1]) <= 2));
                // Beside the stone, below it (the camera's side), on open ground.
                double[] spot = walkableNear(map(), stone.getGroundX() + 60, stone.getGroundY()
                        + WaypointObject.FOOT_RADIUS_Y + 60);
                placePlayer(spot[0], spot[1]);
                note("player put beside the stone at (" + feet() + ")");
            });
            then(5, () -> {
                note("AC5 before the click: activated has 1_1_2 = " + game.getWaypoints().isActivated(COAST)
                        + ", activated " + game.getWaypoints().getActivated());
                FrameCapture.request("coast_waypoint");
            });
            clickStone();
            then(5, () -> {
                note("AC5 after the click: activated has 1_1_2 = " + game.getWaypoints().isActivated(COAST)
                        + ", activated " + game.getWaypoints().getActivated() + "; world panel open = " + panel().isOpen()
                        + ", travel mode = " + panel().isTravelMode() + "; The Coast's pin " + pin(COAST).state()
                        + ", the town's pin " + pin(TOWN_ID).state());
                FrameCapture.request("coast_waypoint_panel");
            });
            clickPin(TOWN_ID);
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> note("AC5 the town's pin"
                    + " travelled to " + game.getCurrentAreaId() + " (waypoint travels " + game.getWaypointTravels() + ")"));
            clickStone();
            then(5, () -> note("AC5 in the town, the stone clicked: world panel open = " + panel().isOpen()
                    + ", travel mode = " + panel().isTravelMode() + ", The Coast's pin " + pin(COAST).state()));
            clickPin(COAST);
            thenWhen(() -> zone == null, 1, () -> note("AC5 The Coast's pin clicked: loading, picture "
                    + game.getLastLoadingScreen().getPictureName()));
            thenWhen(() -> zone != null && COAST.equals(game.getCurrentAreaId()), 30, () -> note("AC5 after the loading"
                    + " screen: area " + game.getCurrentAreaId() + " (1_1_2 = " + COAST.equals(game.getCurrentAreaId())
                    + "), \"" + zone.getArea().getName() + "\", feet (" + feet() + ")"));
        }
    }

    // AC6: the doors and the waypoint on the minimap and on the Tab map, at the spots of the spec.
    static class CoastMapIcons extends CoastScript {
        @Override
        protected String name() {
            return "coast_map_icons";
        }

        private void noteMarks(String shot, String which, List<MapMarks.Mark> marks, String... wanted) {
            noteMapMarks("AC6", shot, which, marks, wanted);
        }

        @Override
        protected void script() {
            toCoast(true);
            // Exploring round the waypoint and the Mud Flats exit first.
            standAt("by the Mud Flats exit", () -> new double[]{exitTo(MUD_FLATS).getCentreX(),
                    exitTo(MUD_FLATS).getCentreY() + 200});
            standAt("by the waypoint", () -> {
                double[] spot = waypointMark();
                return new double[]{spot[0], spot[1] + 100};
            });
            standAt("half way between the waypoint and the Mud Flats exit", () -> {
                double[] spot = waypointMark();
                return new double[]{(spot[0] + exitTo(MUD_FLATS).getCentreX()) / 2, (spot[1] + exitTo(MUD_FLATS).getCentreY()) / 2};
            });
            then(1, () -> {
                noteMarks("coast_minimap_waypoint", "minimap", minimapMarks(), MapMarks.WAYPOINT, MUD_FLATS);
                FrameCapture.request("coast_minimap_waypoint");
            });
            standAt("at the Tidal Island arrival", () -> map().entranceFrom(TIDAL_ISLAND));
            then(1, () -> {
                noteMarks("coast_minimap_tidal", "minimap", minimapMarks(), TIDAL_ISLAND);
                FrameCapture.request("coast_minimap_tidal");
            });
            standAt("at P", () -> new double[]{map().getSpawnX(), map().getSpawnY()});
            then(1, () -> {
                noteMarks("coast_minimap_town", "minimap", minimapMarks(), TOWN_ID);
                FrameCapture.request("coast_minimap_town");
            });
            standAt("on the waypoint", () -> {
                double[] spot = waypointMark();
                return new double[]{spot[0], spot[1] + WaypointObject.FOOT_RADIUS_Y + 20};
            });
            showOverlay(true);
            then(3, () -> {
            });
            then(1, () -> {
                noteMarks("coast_tabmap_east", "Tab map", overlay().getMarks(), MapMarks.WAYPOINT, MUD_FLATS, TIDAL_ISLAND);
                FrameCapture.request("coast_tabmap_east");
            });
            showOverlay(false);
            standAt("at P", () -> new double[]{map().getSpawnX(), map().getSpawnY()});
            showOverlay(true);
            then(3, () -> {
            });
            then(1, () -> {
                noteMarks("coast_tabmap_west", "Tab map", overlay().getMarks(), TOWN_ID);
                FrameCapture.request("coast_tabmap_west");
            });
            showOverlay(false);
        }
    }

    // New instances of an area on its map and their packs (sizes against T:monsterpacks, placed share,
    // monsters off the walkable tiles, a normal Drowned's life); then one pack of the first shown on
    // the area's ground with the player about 300 px away.
    abstract static class PacksOnMapScript extends CoastScript {
        private static final double PLAY_DISTANCE = 300;
        private final List<AreaInstance> built = new ArrayList<>();
        private int planned;
        private int placed;
        private int offGround;
        private int badSizes;
        private int otherIds;

        // The area, the seeds of its instances, the AC label of the checks and the shot's name.
        protected abstract String areaId();

        protected abstract long[] seeds();

        protected abstract String ac();

        protected abstract String shot();

        // T:monsterpacks MinCount-MaxCount of the area's packs, or {0, 0} for a pack not of the area.
        protected abstract int[] range(String id);

        // "the three" / "the two": the area's packs, for the totals line.
        protected abstract String packIdsText();

        // The area's name in the life line ("Coast"), and a normal Drowned's life and level there.
        protected abstract String areaWord();

        protected abstract int drownedLife();

        protected abstract int drownedLevel();

        @Override
        protected void script() {
            toArea(areaId(), true);
            then(1, () -> {
                for (long seed : seeds()) {
                    build(seed);
                }
                note(String.format(Locale.ROOT, "%s over %d instances: placed %d of %d planned = %.1f %% (at least 90 = %b);"
                                + " planned sizes outside MinCount-MaxCount %d (0 = %b); pack ids outside %s %d (0 = %b);"
                                + " monsters on a non-walkable tile %d (0 = %b)", ac(), built.size(), placed, planned,
                        100.0 * placed / planned, placed >= 0.9 * planned, badSizes, badSizes == 0, packIdsText(), otherIds,
                        otherIds == 0, offGround, offGround == 0));
                noteSampleLife();
            });
            if (waitsForBanner()) {
                thenWhen(() -> !zone.getAreaBanner().isVisible(), 1, () -> {
                });
            }
            then(10, this::showPack);
            then(1, () -> FrameCapture.request(shot()));
        }

        // Whether the shot waits for the area's name banner to fade (it lies over the pack otherwise).
        protected boolean waitsForBanner() {
            return false;
        }

        private void build(long seed) {
            AreaDefinition area = game.getAct1().get(areaId());
            AreaInstance instance = new AreaInstance(area, seed);
            built.add(instance);
            ZoneMap map = instance.getMap();
            note(String.format(Locale.ROOT, "%s instance seed %d: area %s level %d, map %s, %d packs", ac(), seed, area.getId(),
                    area.getLevel(), map.getName(), instance.getPacks().size()));
            for (MonsterPack pack : instance.getPacks()) {
                int[] range = range(pack.id());
                int rolled = pack.plannedSize() - pack.extras();
                int lowest = range[0] + (pack.kind() == MonsterPack.Kind.RARE_LED ? 1 : 0);
                int highest = range[1] + (pack.kind() == MonsterPack.Kind.RARE_LED ? 1 : 0);
                boolean sizeOk = range[0] > 0 && rolled >= lowest && rolled <= highest;
                badSizes += sizeOk ? 0 : 1;
                otherIds += range[0] > 0 ? 0 : 1;
                planned += pack.plannedSize();
                placed += pack.members().size();
                int off = 0;
                for (Monster member : pack.members()) {
                    off += map.isWalkable(member.getFeetX(), member.getFeetY()) ? 0 : 1;
                }
                offGround += off;
                note(String.format(Locale.ROOT, "%s seed %d pack %s, %s, planned %d (without the extra %d, in %d-%d = %b),"
                                + " placed %d, extra large crab %d, centre (%.0f, %.0f), off the walkable tiles %d", ac(), seed,
                        pack.id(), pack.kind(), pack.plannedSize(), rolled, lowest, highest, sizeOk, pack.members().size(),
                        pack.extras(), pack.centreX(), pack.centreY(), off));
            }
        }

        private void noteSampleLife() {
            for (AreaInstance instance : built) {
                for (MonsterPack pack : instance.getPacks()) {
                    for (Monster member : pack.members()) {
                        if (pack.id().equals("Act1-ZombieDrowned") && member.getRarity() == Exile.items.Rarity.NORMAL) {
                            note(String.format(Locale.ROOT, "%s a normal %s Drowned (\"%s\", %s): life %.2f (%d = %b),"
                                            + " level %d (%d = %b)", ac(), areaWord(), member.getName(), member.getKind().name(),
                                    member.getMaximumLife(), drownedLife(), Math.round(member.getMaximumLife()) == drownedLife(),
                                    member.getLevel(), drownedLevel(), member.getLevel() == drownedLevel()));
                            return;
                        }
                    }
                }
            }
            note(ac() + " no normal " + areaWord() + " Drowned in the five instances  <-- WRONG");
        }

        // The first instance's first Drowned or crab pack (standing above the sand) with open ground
        // about 300 px from its centre: its members put on the shown area, the player there.
        private void showPack() {
            AreaInstance first = built.get(0);
            for (MonsterPack pack : first.getPacks()) {
                if (pack.id().equals("Act1-SandspitterEmerge") || pack.members().isEmpty()) {
                    continue;
                }
                for (int degrees = 90; degrees < 450; degrees += 15) {
                    double angle = Math.toRadians(degrees);
                    double x = pack.centreX() + Math.cos(angle) * PLAY_DISTANCE;
                    double y = pack.centreY() + Math.sin(angle) * PLAY_DISTANCE;
                    if (zone.isOpenGround(x, y)) {
                        zone.getInstance().removeMonstersNowIf(monster -> true);
                        for (Monster member : pack.members()) {
                            zone.prepare(member);
                            member.setNoticeRange(0);
                            zone.getInstance().addMonsterNow(member);
                        }
                        placePlayer(x, y);
                        player.face(Engine.Facing.fromVector(pack.centreX() - x, pack.centreY() - y));
                        note(String.format(Locale.ROOT, "%s %s: seed %d pack %s %s, centre (%.0f, %.0f), %d members on"
                                        + " walkable tiles = %b; the player at (%s), %.0f px from the centre, on open ground = %b",
                                ac(), shot(), seeds()[0], pack.id(), pack.kind(), pack.centreX(), pack.centreY(),
                                pack.members().size(), allWalkable(pack), feet(), Math.hypot(player.getFeetX() - pack.centreX(),
                                        player.getFeetY() - pack.centreY()), zone.isOpenGround(x, y)));
                        return;
                    }
                }
            }
            note(ac() + " " + shot() + ": no pack with open ground 300 px away  <-- WRONG");
        }

        private boolean allWalkable(MonsterPack pack) {
            for (Monster member : pack.members()) {
                if (!map().isWalkable(member.getFeetX(), member.getFeetY())) {
                    return false;
                }
            }
            return true;
        }
    }

    // AC7: five new Coast instances on the_coast and their packs; then one pack of the first shown
    // on the Coast's ground with the player about 300 px away.
    static class CoastPacksOnMap extends PacksOnMapScript {
        private static final long[] SEEDS = {14801, 14802, 14803, 14804, 14805};

        @Override
        protected String name() {
            return "coast_packs_on_map";
        }

        @Override
        protected String areaId() {
            return COAST;
        }

        @Override
        protected long[] seeds() {
            return SEEDS;
        }

        @Override
        protected String ac() {
            return "AC7";
        }

        @Override
        protected String shot() {
            return "coast_play";
        }

        // T:monsterpacks MinCount-MaxCount of the Coast's three packs (r2, r3, r4), or {0, 0}.
        @Override
        protected int[] range(String id) {
            return switch (id) {
                case "Act1-CoastCrabs" -> new int[]{2, 4};
                case "Act1-ZombieDrowned", "Act1-SandspitterEmerge" -> new int[]{3, 4};
                default -> new int[]{0, 0};
            };
        }

        @Override
        protected String packIdsText() {
            return "the three";
        }

        @Override
        protected String areaWord() {
            return "Coast";
        }

        @Override
        protected int drownedLife() {
            return 28;
        }

        @Override
        protected int drownedLevel() {
            return 2;
        }
    }
}
