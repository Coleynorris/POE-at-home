package scenarios;

import Engine.FrameCapture;
import Exile.ExileGame;
import Exile.ui.MapMarks;
import Exile.world.AreaDefinition;
import Exile.world.AreaInstance;
import Exile.world.Decoration;
import Exile.world.ZoneExits;
import Exile.world.ZoneMap;
import Exile.world.ZoneObjects;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.walkableNear;

// The capture scenarios of spec 154-tidal-island-map: The Tidal Island built from the captured
// overlay, with its door to The Coast and its packs. They use spec 148's helpers (Spec148CoastMap's
// CoastScript and PacksOnMapScript).
public final class Spec154TidalIslandMap {
    static final String TIDAL_ISLAND = "1_1_2a";
    static final String COAST = "1_1_2";
    // The overlay screenshot the map is traced from, the copy the script read (OverlayWarmCopy),
    // and the crop given to overlay_to_map.py (with --margin 2000 2000 the script keeps the whole
    // crop, so the grid starts at its corner).
    static final String OVERLAY = "C:/Projects/poe-extract/captures/1_1_2a/overlay_1.png";
    static final String WARM_COPY = "C:/Projects/poe-extract/out/tidal_map/overlay_1_warm.png";
    static final int[] CROP = {760, 110, 1920, 1060};
    // Grey patches inside the island's own outline (its upper part, its middle, its lower part) and
    // inside the small outlined rocks east of it; x0, y0, x1, y1 in screenshot pixels.
    static final int[][] GREY_PATCHES = {
            {1220, 423, 1287, 517}, {1267, 530, 1373, 690}, {1300, 650, 1440, 730}, {1153, 730, 1333, 823},
            {1409, 399, 1421, 411}, {1434, 420, 1443, 424}, {1443, 493, 1467, 505}, {1496, 533, 1504, 538},
            {1481, 607, 1499, 623}};
    // A seal in the outline's colour over the door icon, where the outline stops (the area leaked
    // there, as The Coast's did under its Tidal Island door).
    static final int[][] SEALS = {{985, 228, 1007, 254}};
    // Overlay pixel to tile: column = (x - 760) / 4, row = (y - 110) / 2.832 (tidal_island.properties).
    static final double OVERLAY_LEFT = 760;
    static final double OVERLAY_TOP = 110;
    static final double[] DOOR = {995, 244};
    // The door's floor lies only below its icon (the pocket's top edge), so the exit keeps to a
    // radius of 3 tiles: with The Coast's 5 its tiles spread down the pocket and its centre lay 6.5
    // tiles from the icon.
    static final String[] DOOR_MARKS = {
            "exit", "58.75", "47.32", "3",      // the door to The Coast (995, 244)
            "spawn", "63", "58"};
    // Spec Scope 4: no decoration within 150 px of the exit's centre or the arrival point.
    static final double DECORATION_CLEAR = 150;
    // The screenshot's UI boxes (reference "Real pictures"; x0, y0, x1, y1 in screenshot pixels).
    static final String[] UI_BOX_NAMES = {"buff icons", "area info box", "quest box", "HUD"};
    static final int[][] UI_BOXES = {{10, 10, 390, 110}, {2310, 50, 2560, 220}, {2020, 260, 2560, 380},
            {0, 1130, 2560, 1440}};
    // Reference "Probes": overlay pixel x, y and whether the tile and its 8 neighbours are walkable.
    static final int[][] PROBES = {{1300, 530, 0}, {1267, 797, 0}, {1100, 420, 1}, {1560, 600, 1}};
    // Reference "Limits worked out": the exit's centre within 6 tiles of the door's tile.
    static final double DOOR_LIMIT = 6;
    static final double ARRIVAL_LIMIT = 250;

    private Spec154TidalIslandMap() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("tidal_map_overview", TidalMapOverview::new);
        registry.register("tidal_travel", TidalTravel::new);
        registry.register("tidal_map_icons", TidalMapIcons::new);
        registry.register("tidal_packs_on_map", TidalPacksOnMap::new);
    }

    // Overlay pixel to tile (column, row, with decimals) and to world pixels.
    static double[] overlayTile(double x, double y) {
        return new double[]{(x - OVERLAY_LEFT) / Spec148CoastMap.OVERLAY_PER_COLUMN,
                (y - OVERLAY_TOP) / Spec148CoastMap.OVERLAY_PER_ROW};
    }

    static double[] overlayWorld(ZoneMap map, double x, double y) {
        double[] tile = overlayTile(x, y);
        return new double[]{tile[0] * map.getTileSize(), tile[1] * map.getTileSize()};
    }

    // AC1, AC2: the whole walkable grid beside the overlay's crop, its size, share, connectedness, the
    // UI boxes of the screenshot, the four probes, and the marks.
    static class TidalMapOverview extends Spec148CoastMap.CoastScript {
        @Override
        protected String name() {
            return "tidal_map_overview";
        }

        @Override
        protected void script() {
            toArea(TIDAL_ISLAND, true);
            then(1, this::measure);
            then(1, this::noteMarks);
            then(1, this::picture);
        }

        private void measure() {
            note("AC1 overlay_to_map.py crop " + CROP[0] + " " + CROP[1] + " " + CROP[2] + " " + CROP[3]
                    + " (--margin 2000 2000: the whole crop); overlay pixel (x, y) to tile: column = (x - 760) / 4,"
                    + " row = (y - 110) / 2.832 (32 / 11.3)");
            boolean[][] reached = noteGrid(new int[]{210, 370}, new int[]{240, 420}, new int[]{15, 50});
            noteUiBoxes(OVERLAY_LEFT, OVERLAY_TOP, UI_BOX_NAMES, UI_BOXES);
            int overlapping = 0;
            for (int[] box : UI_BOXES) {
                overlapping += box[0] < CROP[2] && box[2] > CROP[0] && box[1] < CROP[3] && box[3] > CROP[1] ? 1 : 0;
            }
            note("AC1 UI boxes overlapping the crop (drawn yellow on the overview): " + overlapping);
            for (int[] probe : PROBES) {
                noteProbe(probe[0], probe[1], probe[2] == 1);
            }
            noteExitReachable(reached, COAST);
        }

        // A probe's tile and its 8 neighbours, each the walkable state wanted.
        private void noteProbe(int x, int y, boolean wanted) {
            ZoneMap map = map();
            double[] tile = overlayTile(x, y);
            int column = (int) Math.floor(tile[0]);
            int row = (int) Math.floor(tile[1]);
            int same = 0;
            for (int r = row - 1; r <= row + 1; r++) {
                for (int c = column - 1; c <= column + 1; c++) {
                    same += walkable(map.tileAtCell(c, r)) == wanted ? 1 : 0;
                }
            }
            note(String.format(Locale.ROOT, "AC1 probe (%d, %d) -> tile (%d, %d): walkable = %b (wanted %b), its 8"
                            + " neighbours the same: %d of 8 (all = %b)", x, y, column, row, walkable(map.tileAtCell(column, row)),
                    wanted, same - (walkable(map.tileAtCell(column, row)) == wanted ? 1 : 0), same == 9));
        }

        private void noteMarks() {
            ZoneMap map = map();
            note(placeLine("P (spawn)", new double[]{map.getSpawnX(), map.getSpawnY()}));
            noteExitAndArrival(COAST);
            ZoneMap.Exit exit = exitTo(COAST);
            double[] door = overlayTile(DOOR[0], DOOR[1]);
            double column = exit.getCentreX() / map.getTileSize();
            double row = exit.getCentreY() / map.getTileSize();
            double off = Math.hypot(column - door[0], row - door[1]);
            note(String.format(Locale.ROOT, "AC2 the door's tile from the overlay (%.0f, %.0f): (%.2f, %.2f); the exit's"
                            + " centre tile (%.2f, %.2f), target %s: %.2f tiles away (at most %.0f = %b)", DOOR[0], DOOR[1],
                    door[0], door[1], column, row, exit.getTarget(), off, DOOR_LIMIT, off <= DOOR_LIMIT));
            note("AC2 waypoint = " + (map.getSettings().getProperty("waypoint") == null ? "none" : map.getSettings()
                    .getProperty("waypoint")) + " (T:worldareas r7 HasWaypoint false); exits as the zone reads them: "
                    + describeExits(zone));
        }

        private void picture() {
            ZoneMap map = map();
            List<Object[]> marks = new ArrayList<>();
            marks.add(new Object[]{"exit to The Coast", centre(exitTo(COAST))});
            marks.add(new Object[]{"P", new double[]{map.getSpawnX(), map.getSpawnY()}});
            overviewPicture("tidal_map_overview", OVERLAY, CROP, UI_BOXES, marks,
                    "the exit to The Coast and P (the arrival from it)");
        }
    }

    // AC3, AC4, AC7: from the town to The Coast, through its Tidal Island exit to the island, the
    // arrival, the decoration counts, the timed walk from P down the neck towards the island's west
    // side with the packs present, the island's exit hovered, and back to The Coast and to the island
    // again.
    static class TidalTravel extends Spec148CoastMap.CoastScript {
        private static final int WALK_SAMPLE = 300;
        // Where the walk heads: the sand by the island's west side, overlay (1090, 560). It lies
        // about 3200 px from P; 300 updates cover about 2000 px, so the sample ends on the way there
        // (the logged end point and distances say where).
        private static final int[] WALK_TARGET = {1090, 560};
        private final List<Double> walkFrames = new ArrayList<>();
        private boolean timingWalk;
        private double[] walkStart;
        private double[] walkGoal;
        private AreaInstance islandInstance;
        private int monstersBefore;
        private int lifeTopUps;

        @Override
        protected String name() {
            return "tidal_travel";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (zone == null || player == null) {
                return;
            }
            if (timingWalk) {
                walkFrames.add(game.getLastFrameMillis());
                // On again whenever a walk ends short of the sample.
                if (zone.getWalkTarget() == null && walkFrames.size() < WALK_SAMPLE) {
                    walkOn();
                }
            }
            // Test set-up: the packs may notice the level 1 player on the walk; his life is topped up
            // so he is never killed (he never attacks, so the monsters left stay as they are).
            if (TIDAL_ISLAND.equals(game.getCurrentAreaId()) && player.getLife() < player.getMaximumLife() * 0.5) {
                player.refillInTown();
                lifeTopUps++;
            }
        }

        private void walkOn() {
            if (walkGoal == null) {
                double[] world = overlayWorld(map(), WALK_TARGET[0], WALK_TARGET[1]);
                walkGoal = walkableNear(map(), world[0], world[1]);
            }
            zone.walkTo(walkGoal[0], walkGoal[1]);
        }

        @Override
        protected void script() {
            // As coast_exits_waypoint: through the town first, then The Coast.
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 10, () -> note("in the town"));
            toCoast(true);
            thenWhen(() -> !zone.getAreaBanner().isVisible(), 1, () -> {
            });
            then(1, () -> {
                exit = exitTo(TIDAL_ISLAND);
                standFromExit(200);
            });
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC4 on The Coast, exit -> " + TIDAL_ISLAND + " hovered");
                String label = zone.getExits().getLastExitLabel();
                note("AC4 label \"" + label + "\"; not built = " + (label != null && label.contains(ZoneExits.NOT_BUILT)));
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            thenWhen(() -> zone != null && TIDAL_ISLAND.equals(game.getCurrentAreaId()), 30, this::noteArrival);
            then(2, () -> {
                noteDecorations("AC7", 40);
                noteDecorationsOffGround();
                walkFrames.clear();
                walkStart = new double[]{player.getFeetX(), player.getFeetY()};
                timingWalk = true;
                walkOn();
            });
            thenWhen(() -> walkFrames.size() >= WALK_SAMPLE, 1, this::noteWalk);
            exitShotSteps();
            then(1, () -> {
                monstersBefore = zone.getInstance().countLivingMonsters();
                islandInstance = zone.getInstance();
                note("AC3 before leaving The Tidal Island: monsters left " + monstersBefore + "; life topped up (test"
                        + " set-up) " + lifeTopUps + " times");
            });
            clickExitSteps(COAST);
            thenWhen(() -> zone != null && COAST.equals(game.getCurrentAreaId()), 30, () -> {
                ZoneMap.Exit tidalExit = exitTo(TIDAL_ISLAND);
                double away = Math.hypot(player.getFeetX() - tidalExit.getCentreX(), player.getFeetY() - tidalExit.getCentreY());
                note(String.format(Locale.ROOT, "AC3 back in %s: feet (%s), %.0f px from the Coast's Tidal Island exit centre"
                                + " (at most 250 = %b), walkable = %b, the entrance.1_1_2a mark %s", game.getCurrentAreaId(),
                        feet(), away, away <= ARRIVAL_LIMIT, map().isWalkable(player.getFeetX(), player.getFeetY()),
                        ScenarioSupport.xy(map().entranceFrom(TIDAL_ISLAND))));
            });
            clickExitSteps(TIDAL_ISLAND);
            thenWhen(() -> zone != null && TIDAL_ISLAND.equals(game.getCurrentAreaId()), 30, () -> note(String.format(
                    Locale.ROOT, "AC3 to The Tidal Island again: same instance = %b (D4); monsters left %d before, %d after"
                            + " (equal = %b)", zone.getInstance() == islandInstance, monstersBefore,
                    zone.getInstance().countLivingMonsters(), monstersBefore == zone.getInstance().countLivingMonsters())));
        }

        private void noteArrival() {
            AreaDefinition area = zone.getArea();
            ZoneMap map = map();
            ZoneMap.Exit coastExit = exitTo(COAST);
            double away = Math.hypot(player.getFeetX() - coastExit.getCentreX(), player.getFeetY() - coastExit.getCentreY());
            note(String.format(Locale.ROOT, "AC3 area id %s, name \"%s\", level %d (3 = %b), map %s, loading picture %s",
                    area.getId(), area.getName(), area.getLevel(), area.getLevel() == 3, map.getName(),
                    game.getLastLoadingScreen().getPictureName()));
            note(String.format(Locale.ROOT, "AC3 feet (%s), tile (%s), walkable = %b, open ground = %b; %.0f px from the"
                            + " island's exit centre (at most 250 = %b)", feet(), playerTile(),
                    map.isWalkable(player.getFeetX(), player.getFeetY()), zone.isOpenGround(player.getFeetX(), player.getFeetY()),
                    away, away <= ARRIVAL_LIMIT));
            Exile.audio.MusicTable.Line line = game.getMusic().getTable().lineFor(TIDAL_ISLAND);
            note("AC3 music = " + (line == null ? "none" : line.trackId()) + " (music.txt line; the map names "
                    + map.getSettings().getProperty("music") + "; playing " + game.getMusic().getCurrentTrack() + ")");
            note("AC3 the HUD's info line: \"Monster level: " + area.getLevel() + "    Monsters left: "
                    + zone.getInstance().countLivingMonsters() + "\" (drawn = " + Exile.DevMode.isInfoShown()
                    + "; reads \"Monster level: 3\" = " + (area.getLevel() == 3) + ")");
            FrameCapture.request("tidal_arrival");
        }

        // AC7: the decoration pieces standing on a tile that is not walkable (the island, the rocks, the sea).
        private void noteDecorationsOffGround() {
            ZoneObjects objects = ZoneObjects.load(map());
            StringBuilder off = new StringBuilder();
            int count = 0;
            for (Decoration decoration : objects.all()) {
                if (!map().isWalkable(decoration.getGroundX(), decoration.getGroundY())) {
                    count++;
                    off.append(" ").append(decoration.getGroundX()).append(",").append(decoration.getGroundY());
                }
            }
            for (ZoneObjects.BarrelSpot barrel : objects.getBarrelSpots()) {
                if (!map().isWalkable(barrel.x(), barrel.y())) {
                    count++;
                    off.append(" barrel ").append(barrel.x()).append(",").append(barrel.y());
                }
            }
            note("AC7 decoration pieces on a non-walkable tile: " + count + " (0 = " + (count == 0) + ")" + off);
        }

        private void noteWalk() {
            timingWalk = false;
            zone.walkTo(player.getFeetX(), player.getFeetY());
            List<Double> sample = walkFrames.subList(0, WALK_SAMPLE);
            note(frameTimeSummary("AC7 " + WALK_SAMPLE + " updates walking from P down the neck into the body, towards"
                    + " the island's west side, with the packs present", sample));
            double total = 0;
            double slowest = 0;
            for (double millis : sample) {
                total += millis;
                slowest = Math.max(slowest, millis);
            }
            double[] feet = {player.getFeetX(), player.getFeetY()};
            note(String.format(Locale.ROOT, "AC7 walk: average %.2f ms under 16.7 = %b, slowest %.2f ms under 60 = %b;"
                            + " from P (%s) to (%s), tile %s: %.0f px walked in a straight line; the goal by the island's"
                            + " west side (overlay %d, %d) at (%s) was %.0f px from P, %.0f px left (reached = %b);"
                            + " monsters %d, packs %d", total / WALK_SAMPLE, total / WALK_SAMPLE < 16.7, slowest, slowest < 60,
                    ScenarioSupport.xy(walkStart), feet(), playerTile(), distance(walkStart, feet), WALK_TARGET[0],
                    WALK_TARGET[1], ScenarioSupport.xy(walkGoal), distance(walkStart, walkGoal), distance(feet, walkGoal),
                    distance(feet, walkGoal) < 50, zone.getInstance().countLivingMonsters(),
                    zone.getInstance().getPacks().size()));
        }

        // AC4: the player about 200 px below the island's exit, the mouse on it: its drawing, label
        // and the player on one screen.
        private void exitShotSteps() {
            then(1, () -> {
                exit = exitTo(COAST);
                double[] spot = belowExit(exit);
                placePlayer(spot[0], spot[1]);
                note(String.format(Locale.ROOT, "AC4 player put at (%s), %.0f px below the exit's centre (150-250 = %b)",
                        feet(), Math.hypot(spot[0] - exit.getCentreX(), spot[1] - exit.getCentreY()),
                        Math.hypot(spot[0] - exit.getCentreX(), spot[1] - exit.getCentreY()) >= 150
                                && Math.hypot(spot[0] - exit.getCentreX(), spot[1] - exit.getCentreY()) <= 250));
            });
            thenWhen(() -> !zone.getAreaBanner().isVisible(), 5, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC4 on the island, exit -> " + COAST + " hovered");
                int x = zone.getCamera().toScreenX(exit.getCentreX());
                int y = zone.getCamera().toScreenY(exit.getCentreY());
                note(String.format(Locale.ROOT, "AC4 label \"%s\"; the exit's centre on the screen (%d, %d), inside the 1920 x"
                                + " 1080 screen = %b", zone.getExits().getLastExitLabel(), x, y,
                        x >= 0 && y >= 0 && x < Engine.Config.GAME_WIDTH && y < Engine.Config.GAME_HEIGHT));
                FrameCapture.request("tidal_exit");
            });
            then(1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
        }

        // Open ground 150-250 px from the exit's centre, straight below it first, then turning away.
        private double[] belowExit(ZoneMap.Exit which) {
            for (int distance = 200; distance <= 250; distance += 10) {
                for (int turn = 0; turn <= 60; turn += 5) {
                    for (int side : new int[]{1, -1}) {
                        double angle = Math.toRadians(90 + side * turn);
                        double x = which.getCentreX() + Math.cos(angle) * distance;
                        double y = which.getCentreY() + Math.sin(angle) * distance;
                        if (zone.isOpenGround(x, y) && !map().isExit(x, y)) {
                            return new double[]{x, y};
                        }
                    }
                }
            }
            throw new IllegalStateException("No open ground 200-250 px below the exit");
        }
    }

    // AC5: the door on the minimap (player at the arrival) and on the Tab map (player at the overlay's
    // (1100, 420)), and no waypoint mark on either.
    static class TidalMapIcons extends Spec148CoastMap.CoastScript {
        @Override
        protected String name() {
            return "tidal_map_icons";
        }

        @Override
        protected void script() {
            toArea(TIDAL_ISLAND, true);
            // The shots wait for the area's name banner to fade (it lies over the Tab map's door).
            thenWhen(() -> !zone.getAreaBanner().isVisible(), 1, () -> {
            });
            standAt("at the arrival from The Coast", () -> map().entranceFrom(COAST));
            then(1, () -> {
                noteMapMarks("AC5", "tidal_minimap", "minimap", minimapMarks(), MapMarks.WAYPOINT, COAST);
                FrameCapture.request("tidal_minimap");
            });
            standAt("at the overlay's (1100, 420)", () -> overlayWorld(map(), 1100, 420));
            showOverlay(true);
            then(3, () -> {
            });
            then(1, () -> {
                noteMapMarks("AC5", "tidal_tabmap", "Tab map", overlay().getMarks(), MapMarks.WAYPOINT, COAST);
                FrameCapture.request("tidal_tabmap");
            });
            showOverlay(false);
        }
    }

    // AC6: five new Tidal Island instances on tidal_island and their packs; then one pack of the
    // first shown on the island's sand with the player about 300 px away.
    static class TidalPacksOnMap extends Spec148CoastMap.PacksOnMapScript {
        private static final long[] SEEDS = {15401, 15402, 15403, 15404, 15405};

        @Override
        protected String name() {
            return "tidal_packs_on_map";
        }

        @Override
        protected String areaId() {
            return TIDAL_ISLAND;
        }

        @Override
        protected long[] seeds() {
            return SEEDS;
        }

        @Override
        protected String ac() {
            return "AC6";
        }

        @Override
        protected String shot() {
            return "tidal_play";
        }

        // T:monsterpacks MinCount-MaxCount of the island's two packs the project makes (r2, r3), or {0, 0}.
        @Override
        protected int[] range(String id) {
            return switch (id) {
                case "Act1-CoastCrabs" -> new int[]{2, 4};
                case "Act1-ZombieDrowned" -> new int[]{3, 4};
                default -> new int[]{0, 0};
            };
        }

        @Override
        protected boolean waitsForBanner() {
            return true;
        }

        @Override
        protected String packIdsText() {
            return "{Act1-CoastCrabs, Act1-ZombieDrowned}";
        }

        @Override
        protected String areaWord() {
            return "Tidal Island";
        }

        // T:defaultmonsterstats r2 (level 3) MonsterLife 31 x T:monstervarieties r1207 ZombieDrowned1
        // LifeMultiplier 108 % = 33.48.
        @Override
        protected int drownedLife() {
            return 33;
        }

        @Override
        protected int drownedLevel() {
            return 3;
        }
    }
}
