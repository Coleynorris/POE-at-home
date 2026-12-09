package scenarios;

import Exile.ui.AreaBanner;
import Exile.world.Container;
import Exile.world.Decoration;
import Exile.world.Ground;
import Exile.actors.Npc;
import Exile.world.PathFinder;
import Exile.world.Terrain;
import Exile.world.WalkAudit;
import Exile.world.ZoneMap;
import Exile.world.ZoneObjects;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec002Minimap.MinimapExplored;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;

// The capture scenarios of spec 115-invisible-walls:
// Show a wall or let the player walk wherever the ground blocks walking without showing why.
public final class Spec115InvisibleWalls {
    private Spec115InvisibleWalls() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("invisible_walls_strand", () -> new InvisibleWalls(false));
        registry.register("invisible_walls_town", () -> new InvisibleWalls(true));
        registry.register("invisible_walls_spawn_bump", InvisibleWallsSpawnBump::new);
    }

    // Spec 115: the switch that brings back the ground's look from before the fixes (its invisible
    // walls), set and cleared by these scenarios only; the ground is painted again each time.
    static final String INVISIBLE_WALLS = "exile.invisibleWalls";

    static void showInvisibleWalls(ZoneScene zone, boolean on, double[] centre) {
        System.setProperty(INVISIBLE_WALLS, Boolean.toString(on));
        Terrain terrain = Terrain.load(zone.getInstance().getMap());
        terrain.clearPieces();
        zone.holdCameraOn(centre);
        // Painted here (the town's ground is too slow for the painter thread to finish the screen
        // before the shot: placeholders would show), only what the camera sees.
        Engine.Camera camera = zone.getCamera();
        terrain.prepareView(camera.getX(), camera.getY(), camera.getViewWidth(), camera.getViewHeight());
    }

    // The audit of the zone shown, with the look of the switch (on: before the fixes).
    static WalkAudit auditWalls(ZoneScene zone, boolean before) {
        ZoneMap map = zone.getInstance().getMap();
        System.setProperty(INVISIBLE_WALLS, Boolean.toString(before));
        try {
            return PathFinder.audit(map, new Ground(Terrain.load(map), ZoneObjects.load(map)));
        } finally {
            System.clearProperty(INVISIBLE_WALLS);
        }
    }

    // Spec 115: the blocked-cell audit of a zone before the fixes (the switch on) and after, every
    // place it finds with a shot of it before and after, the colour test of the places fixed with
    // art, the ways between the zone's places, then a 300-update walk and its frame times.
    static class InvisibleWalls extends TownScript {
        private static final int MAX_SHOTS = 8;
        private static final int MAX_REFERENCES = 5;
        // Two seconds after the repaint and the last shot's writing: the FPS line counts the frames of
        // the last whole second (GameTime), so it shows normal play again.
        private static final int SETTLE = 130;
        // Updates past the banner's life before the first shot (its fade has ended).
        private static final int BANNER_MARGIN = 20;
        private static final int SAND_SAMPLES = 200;
        private static final int WALK_UPDATES = 300;
        private static final int WALK_SKIP = 10;
        // The screen part clear of the HUD (orbs and bars below, minimap and quest lines top right).
        private static final java.awt.Rectangle FREE_SCREEN = new java.awt.Rectangle(0, 60, 1600, 800);
        // AC5: a wall differs from the sand by this much in one channel at least.
        private static final double COLOUR_GAP = 25;
        private static final String CLIFF_ART = "art: the game's cliff textures resources/poe/terrain/beach_rock.png"
                + " (side) and beach_rock_top.png (top), painted with the cliff shading (Terrain.shapeRock)";
        private static final String EDGE_WALK = "the floor drawn past the tiles by the wandering edge is walked on"
                + " (Terrain.isSand)";
        private final boolean town;
        private final String zoneName;
        private WalkAudit before;
        private WalkAudit after;
        private int walkLeft = -1;
        private java.util.List<java.awt.Point> way;
        private int progress;
        private final java.util.List<Double> walkFrames = new java.util.ArrayList<>();

        InvisibleWalls(boolean town) {
            this.town = town;
            this.zoneName = town ? "town" : "strand";
        }

        @Override
        protected String name() {
            return "invisible_walls_" + zoneName;
        }

        @Override
        protected void script() {
            // The first shot comes SETTLE updates after the audit: the area's name banner is gone by
            // then (it lives AreaBanner.LIFE_UPDATES), so the audit only waits for the rest of it.
            int wait = Math.max(1, AreaBanner.LIFE_UPDATES - SETTLE + BANNER_MARGIN);
            if (town) {
                // Entered from the Strand's gate side: the town's entrance from 1_1_1.
                then(1, () -> game.travelTo(TOWN));
                thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), wait, this::audit);
            } else {
                then(wait, this::audit);
            }
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (walkLeft < 0 || zone == null) {
                return;
            }
            progress = MinimapExplored.followWay(zone, player, way, progress);
            if (walkLeft <= WALK_UPDATES) {
                walkFrames.add(game.getLastFrameMillis());
            }
            walkLeft--;
            if (walkLeft == 0) {
                walkLeft = -1;
                note(frameTimeSummary("AC10 walk (" + WALK_UPDATES + " updates)", walkFrames));
                double total = 0;
                double slowest = 0;
                for (double millis : walkFrames) {
                    total += millis;
                    slowest = Math.max(slowest, millis);
                }
                double average = total / Math.max(1, walkFrames.size());
                note(String.format(java.util.Locale.ROOT, "AC10: average frame %.2f ms (under 16.7 = %b), slowest %.2f ms"
                                + " (under 50 = %b), walked to %.0f,%.0f (way tile %d of %d)", average, average < 16.7,
                        slowest, slowest < 50, player.getFeetX(), player.getFeetY(), progress, way.size()));
            }
        }

        private void audit() {
            ZoneMap map = zone.getInstance().getMap();
            zone.getInstance().removeMonstersNowIf(monster -> true);
            before = auditWalls(zone, true);
            after = auditWalls(zone, false);
            note("AC1 " + before.summary("before the fixes, switch " + INVISIBLE_WALLS + "=true"));
            note("AC1 " + after.summary("after the fixes"));
            note(String.format(java.util.Locale.ROOT, "AC2: unexplained before %d (at least 1 expected in the Strand),"
                            + " after %d (0 = %b)", before.counts[4], after.counts[4], after.counts[4] == 0));
            for (WalkAudit.Place place : before.places) {
                double[] box = before.bounds(place);
                note(String.format(java.util.Locale.ROOT, "AC3 place %d, zone %s: centre (%.0f, %.0f), size %d cells"
                                + " (box x %.0f-%.0f, y %.0f-%.0f), cause: %s; done: %s", place.number(), map.getName(),
                        place.centreX(), place.centreY(), place.cells().size(), box[0], box[2], box[1], box[3],
                        place.cause(), fixOf(place)));
            }
            for (int i = 0; i < Math.min(MAX_REFERENCES, before.places.size()); i++) {
                WalkAudit.Place place = before.places.get(i);
                note(String.format(java.util.Locale.ROOT, "AC8 place %d (%.0f, %.0f): %s", place.number(),
                        place.centreX(), place.centreY(), reference(map, place)));
            }
            noteReachability(map);
            note("AC5: " + Terrain.describeInnerObstacles());
            note(String.format(java.util.Locale.ROOT, "AC7: blocked cells before %d, after %d; after <= before + 5 = %b",
                    before.blocked, after.blocked, after.blocked <= before.blocked + 5));
            for (int i = 0; i < before.places.size(); i++) {
                WalkAudit.Place place = before.places.get(i);
                if (i >= MAX_SHOTS) {
                    note("AC6 place " + place.number() + ": no shot (only the first " + MAX_SHOTS + " places are shot)");
                    continue;
                }
                double[] centre = {place.centreX(), place.centreY()};
                String shot = "invisible_walls_" + zoneName + "_" + place.number();
                // The player stands on the open ground nearest the place with the walk rule of the
                // shot: on a place made walkable, the fixed shot has them standing in it.
                then(1, () -> {
                    showInvisibleWalls(zone, true, centre);
                    standNear(centre);
                });
                then(SETTLE, () -> FrameCapture.request(shot));
                then(1, () -> {
                    showInvisibleWalls(zone, false, centre);
                    standNear(centre);
                });
                then(SETTLE, () -> FrameCapture.request(shot + "_fixed"));
                then(2, () -> noteColours(place, shot + "_fixed"));
            }
            then(1, this::startWalk);
            thenWhen(() -> walkLeft < 0, 2, () -> System.clearProperty(INVISIBLE_WALLS));
        }

        // What was done for a place, from the audit after the fixes.
        private String fixOf(WalkAudit.Place place) {
            int walkable = 0;
            int unexplained = 0;
            for (int cell : place.cells()) {
                int value = after.classes[cell];
                if (value < 0) {
                    walkable++;
                } else if (value == 4) {
                    unexplained++;
                }
            }
            if (unexplained > 0) {
                return "NOT FIXED: " + unexplained + " cells still unexplained";
            }
            if (walkable == place.cells().size()) {
                return place.cause().startsWith("object") ? "walkable: the footprint trimmed to the drawn picture"
                        + " (src/Exile/Decoration.java blocks/footDrawn, ZoneObjects.java)" : "walkable";
            }
            if (place.cause().contains("floor edge")) {
                // The drawn floor is walked on; a cell still blocked has rock or water drawn within the
                // body's reach (its class in the audit after: cliff or water, not unexplained).
                return String.format(java.util.Locale.ROOT, "walkable: %s; %d of its %d cells now open, the other %d"
                        + " blocked by the rock or water drawn beside them", EDGE_WALK, walkable,
                        place.cells().size(), place.cells().size() - walkable);
            }
            String art = place.cause().contains("inner obstacle") ? CLIFF_ART : "art: the object's own sprite";
            return art + (walkable > 0 ? "; " + walkable + " of its cells walkable" : "");
        }

        // AC8: the real picture of a place and what it shows there.
        private String reference(ZoneMap map, WalkAudit.Place place) {
            return InvisibleWallsReferences.describe(town, map, place);
        }

        private void noteReachability(ZoneMap map) {
            Ground ground = new Ground(Terrain.load(map), ZoneObjects.load(map));
            PathFinder paths = PathFinder.load(map, ground);
            java.util.Map<String, double[]> targets = new java.util.LinkedHashMap<>();
            double[] from;
            if (town) {
                from = map.entranceFrom(STRAND);
                for (String key : MARKS) {
                    targets.put(key, mark(map, key));
                }
                for (ZoneMap.Exit each : map.getExits()) {
                    targets.put("exit to " + each.getTarget(), new double[]{each.getCentreX(), each.getCentreY()});
                }
            } else {
                from = new double[]{map.getSpawnX(), map.getSpawnY()};
                for (Npc npc : zone.getInstance().getNpcs()) {
                    targets.put("npc " + npc.getId(), new double[]{npc.getFeetX(), npc.getFeetY()});
                }
                for (Container container : zone.getInstance().getContainers()) {
                    if (!container.getId().contains("arrel")) {
                        targets.put("chest " + container.getName(), new double[]{container.getGroundX(), container.getGroundY()});
                    }
                }
                targets.put("Hillock's place", new double[]{GameFiles.decimal(map.getSettings(), "bossX"),
                        GameFiles.decimal(map.getSettings(), "bossY")});
                ZoneMap.Exit gate = map.getExits().get(0);
                targets.put("the gate", new double[]{gate.getCentreX(), gate.getCentreY()});
            }
            boolean all = true;
            for (java.util.Map.Entry<String, double[]> target : targets.entrySet()) {
                boolean found = paths.connects(from[0], from[1], target.getValue()[0], target.getValue()[1]);
                all &= found;
                note(String.format(java.util.Locale.ROOT, "AC7 path from (%.0f, %.0f) to %s (%.0f, %.0f): %s", from[0],
                        from[1], target.getKey(), target.getValue()[0], target.getValue()[1], found ? "found" : "NOT FOUND"));
            }
            note("AC7: all found = " + all);
        }

        // The player stands on open ground near a place, so its light pool lights it.
        private void standNear(double[] centre) {
            for (int distance = 0; distance <= 1200; distance += 12) {
                int steps = Math.max(1, distance / 6);
                for (int step = 0; step < steps; step++) {
                    double angle = Math.PI * 2 * step / steps;
                    double x = centre[0] + Math.cos(angle) * distance;
                    double y = centre[1] + Math.sin(angle) * distance;
                    if (zone.isOpenGround(x, y)) {
                        player.placeAt(x, y);
                        player.stop();
                        return;
                    }
                }
            }
        }

        // AC5: the frame's colour at the place's cells against 200 walkable sand cells on screen.
        private void noteColours(WalkAudit.Place place, String shot) {
            if (!fixOf(place).startsWith("art")) {
                note("AC5 place " + place.number() + ": walkable");
                return;
            }
            java.awt.image.BufferedImage frame;
            try {
                frame = javax.imageio.ImageIO.read(new java.io.File(System.getProperty("capture.dir"), shot + ".png"));
            } catch (java.io.IOException e) {
                note("AC5 place " + place.number() + ": could not read " + shot + ".png: " + e);
                return;
            }
            Engine.Camera camera = zone.getCamera();
            ZoneMap map = zone.getInstance().getMap();
            Terrain terrain = Terrain.load(map);
            double[] wall = new double[4];
            // Also apart: the cells whose centre is drawn as rock, and those whose centre is still sand
            // (the rim: the body stops 12 px before the drawn edge, as at every cliff).
            double[] rockCentres = new double[4];
            int rim = 0;
            // The cells an object's picture covers show that object (a palisade, a tower), not the
            // ground's fix: left out, and counted.
            java.util.List<Decoration> drawn = ZoneObjects.load(map).visibleTo(camera);
            int underObjects = 0;
            java.util.List<double[]> measured = new java.util.ArrayList<>();
            for (int cell : place.cells()) {
                double x = (cell % after.columns + 0.5) * after.cellSize;
                double y = (cell / after.columns + 0.5) * after.cellSize;
                if (covered(drawn, x, y)) {
                    underObjects++;
                    continue;
                }
                measured.add(new double[]{x, y});
                addPixel(frame, camera, x, y, wall);
                if (terrain.drawnAt(x, y, false) == Terrain.DRAWN_SAND) {
                    rim++;
                } else {
                    addPixel(frame, camera, x, y, rockCentres);
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC5 place %d: %d of its %d cells have their centre on drawn sand"
                            + " (the rim); its other cells on screen (%d) average RGB %.0f, %.0f, %.0f", place.number(),
                    rim, place.cells().size(), (int) rockCentres[3], rockCentres[0] / Math.max(1, rockCentres[3]),
                    rockCentres[1] / Math.max(1, rockCentres[3]), rockCentres[2] / Math.max(1, rockCentres[3])));
            note("AC5 place " + place.number() + ": " + underObjects + " of its cells lie under an object's picture"
                    + " (the object is seen there) and are left out");
            java.util.List<double[]> sand = new java.util.ArrayList<>();
            for (int cell = 0; cell < after.classes.length; cell++) {
                double x = (cell % after.columns + 0.5) * after.cellSize;
                double y = (cell / after.columns + 0.5) * after.cellSize;
                if (after.classes[cell] >= 0 || !FREE_SCREEN.contains(camera.toScreenX(x), camera.toScreenY(y))
                        || terrain.drawnAt((int) x, (int) y, false) != Terrain.DRAWN_SAND
                        || Math.hypot(x - player.getFeetX(), y - player.getFeetY()) < 100 || covered(drawn, x, y)) {
                    continue;
                }
                sand.add(new double[]{x, y, nearest(measured, x, y)});
            }
            // The walkable sand nearest the place: the same light pool and wet shading as the place
            // (the screen darkens away from the player, who stands by the place).
            sand.sort(java.util.Comparator.comparingDouble(point -> point[2]));
            double[] ground = new double[4];
            for (int i = 0; i < sand.size() && ground[3] < SAND_SAMPLES; i++) {
                addPixel(frame, camera, sand.get(i)[0], sand.get(i)[1], ground);
            }
            if (wall[3] == 0 || ground[3] == 0) {
                note("AC5 place " + place.number() + ": no cells on screen to measure (" + (int) wall[3] + " place cells, "
                        + (int) ground[3] + " sand cells)");
                return;
            }
            double gap = 0;
            boolean lighterInAll = true;
            for (int channel = 0; channel < 3; channel++) {
                double a = wall[channel] / wall[3];
                double b = ground[channel] / ground[3];
                gap = Math.max(gap, Math.abs(a - b));
                lighterInAll &= a > b;
            }
            note(String.format(java.util.Locale.ROOT, "AC5 place %d (%s): drawn colour of its %d cells on screen RGB %.0f,"
                            + " %.0f, %.0f; of the %d walkable sand cells nearest it RGB %.0f, %.0f, %.0f; largest channel gap %.0f"
                            + " (at least %.0f = %b); lighter in all channels = %b; pass = %b", place.number(), shot,
                    (int) wall[3], wall[0] / wall[3], wall[1] / wall[3], wall[2] / wall[3], (int) ground[3],
                    ground[0] / ground[3], ground[1] / ground[3], ground[2] / ground[3], gap, COLOUR_GAP,
                    gap >= COLOUR_GAP, lighterInAll, gap >= COLOUR_GAP && !lighterInAll));
            note(String.format(java.util.Locale.ROOT, "AC5 place %d: brightness place / sand %.2f (the real spawn frame's"
                    + " rock / sand: see the AC8 line of the place at the spawn)", place.number(),
                    luma(wall) / Math.max(1e-9, luma(ground))));
        }

        // Distance from (x, y) to the nearest of these points.
        private static double nearest(java.util.List<double[]> points, double x, double y) {
            double best = Double.MAX_VALUE;
            for (double[] point : points) {
                best = Math.min(best, Math.hypot(point[0] - x, point[1] - y));
            }
            return best;
        }

        private static double luma(double[] sums) {
            return (0.299 * sums[0] + 0.587 * sums[1] + 0.114 * sums[2]) / Math.max(1, sums[3]);
        }

        private static boolean covered(java.util.List<Decoration> drawn, double x, double y) {
            for (Decoration decoration : drawn) {
                if (decoration.isDrawnNear(x, y, 4)) {
                    return true;
                }
            }
            return false;
        }

        // Adds the frame pixel at a world point to sums {red, green, blue, count}, if it is on the
        // part of the screen the HUD leaves free.
        private static void addPixel(java.awt.image.BufferedImage frame, Engine.Camera camera, double x, double y,
                                     double[] sums) {
            int sx = camera.toScreenX(x);
            int sy = camera.toScreenY(y);
            if (!FREE_SCREEN.contains(sx, sy) || sx >= frame.getWidth() || sy >= frame.getHeight()) {
                return;
            }
            int rgb = frame.getRGB(sx, sy);
            sums[0] += (rgb >> 16) & 0xFF;
            sums[1] += (rgb >> 8) & 0xFF;
            sums[2] += rgb & 0xFF;
            sums[3]++;
        }

        private void startWalk() {
            ZoneMap map = zone.getInstance().getMap();
            zone.holdCameraOn(null);
            double[] start = town ? map.entranceFrom(STRAND) : new double[]{map.getSpawnX(), map.getSpawnY()};
            player.placeAt(start[0], start[1]);
            player.stop();
            paintGroundAround(zone, player);
            way = MinimapExplored.wayToExit(map, start[0], start[1]);
            progress = 0;
            walkLeft = WALK_UPDATES + WALK_SKIP;
        }
    }

    // Spec 115, AC8: the real picture of each place found, and whether the real game shows a wall
    // there or lets the player walk.
    static final class InvisibleWallsReferences {
        private static final String CACHE = "tools/agent-loop/runs/.web-cache/video/7sCFij0umto/0-155-5/";
        // The real spawn frame (video 7sCFij0umto at 5 s): the dark rock mass above the waypoint, and
        // the lit sand below left of it (screen boxes x, y, width, height).
        static final String SPAWN_FRAME = CACHE + "f002.png";
        static final int[] REAL_ROCK_BOX = {650, 40, 300, 180};
        static final int[] REAL_SAND_BOX = {500, 620, 300, 180};

        static String describe(boolean town, ZoneMap map, WalkAudit.Place place) {
            double fromSpawnX = place.centreX() - map.getSpawnX();
            double fromSpawnY = place.centreY() - map.getSpawnY();
            if (!town && Math.hypot(fromSpawnX, fromSpawnY) < 1500) {
                return "the user's example (the wall up and right of the spawn); real picture " + SPAWN_FRAME
                        + " (video 7sCFij0umto at 5 s, the spawn): the real game shows a wall there, a dark rock mass"
                        + " standing out of the sand above the wake-up spot, the player walks round it; "
                        + measure() + "; done: cliff art";
            }
            if (town) {
                return "real picture C:\\Projects\\poe-extract\\lioneyes_watch.png (the town): the real town's floor"
                        + " ends at rock, walls and palisades, never at open-looking paving; UNVERIFIED for this exact"
                        + " spot (the picture is the whole town from far): made walkable, the paving drawn there"
                        + " is walked on";
            }
            return "real pictures " + CACHE + "f015.png and f029.png (video 7sCFij0umto at 70 s and 140 s, half way"
                    + " and near Hillock): the real beach has dark rock masses standing in the sand that the player"
                    + " walks round, as at the spawn; UNVERIFIED for this exact spot (no frame shows it): covered"
                    + " with the zone's own cliff art";
        }

        // Mean RGB of the rock and of the sand boxes in the real spawn frame, and their brightness ratio.
        static String measure() {
            try {
                java.awt.image.BufferedImage frame = javax.imageio.ImageIO.read(new java.io.File(SPAWN_FRAME));
                double[] rock = mean(frame, REAL_ROCK_BOX);
                double[] sand = mean(frame, REAL_SAND_BOX);
                return String.format(java.util.Locale.ROOT, "measured in it: rock box %s mean RGB %.0f, %.0f, %.0f, sand"
                                + " box %s mean RGB %.0f, %.0f, %.0f, rock/sand brightness %.2f",
                        java.util.Arrays.toString(REAL_ROCK_BOX), rock[0], rock[1], rock[2],
                        java.util.Arrays.toString(REAL_SAND_BOX), sand[0], sand[1], sand[2], rock[3] / sand[3]);
            } catch (java.io.IOException | RuntimeException e) {
                return "could not read the frame: " + e;
            }
        }

        private static double[] mean(java.awt.image.BufferedImage frame, int[] box) {
            double[] sums = new double[4];
            for (int y = box[1]; y < box[1] + box[3]; y++) {
                for (int x = box[0]; x < box[0] + box[2]; x++) {
                    int rgb = frame.getRGB(x, y);
                    sums[0] += (rgb >> 16) & 0xFF;
                    sums[1] += (rgb >> 8) & 0xFF;
                    sums[2] += rgb & 0xFF;
                }
            }
            int count = box[2] * box[3];
            for (int i = 0; i < 3; i++) {
                sums[i] /= count;
            }
            sums[3] = 0.299 * sums[0] + 0.587 * sums[1] + 0.114 * sums[2];
            return sums;
        }
    }

    // Spec 115, AC4: the player at the Strand's spawn is sent 300 px to the right (the user's
    // example of an invisible wall), once with the look from before the fixes and once after;
    // where they stop, and what stops them. Both shots side by side in one picture.
    static class InvisibleWallsSpawnBump extends TownScript {
        private static final double RIGHT = 300;
        private static final int STILL_UPDATES = 20;
        private static final int WALK_LIMIT = 400;
        private double[] spawn;
        private double[] target;
        private WalkAudit before;
        private double lastX;
        private double lastY;
        private int still;
        private int walked;

        @Override
        protected String name() {
            return "invisible_walls_spawn_bump";
        }

        @Override
        protected void script() {
            then(AreaBanner.LIFE_UPDATES, this::setUp);
            // The point 300 px to the right, as the spec asks (open sand in this build, see the notes).
            walk(true, () -> target);
            then(1, () -> report(true, false));
            walk(false, () -> target);
            then(1, () -> report(false, false));
            // Then the wall the user saw: the nearest point right of the spawn that was unexplained
            // before the fixes, aimed a little past it so the player walks into it.
            walk(true, () -> wallTarget);
            then(1, () -> report(true, true));
            walk(false, () -> wallTarget);
            then(1, () -> report(false, true));
            then(2, this::compare);
            then(1, () -> System.clearProperty(INVISIBLE_WALLS));
        }

        // How far past the nearest unexplained point the second move command aims.
        private static final double PAST_THE_WALL = 96;
        private double[] wallTarget;

        private void setUp() {
            ZoneMap map = zone.getInstance().getMap();
            zone.getInstance().removeMonstersNowIf(monster -> true);
            spawn = new double[]{map.getSpawnX(), map.getSpawnY()};
            target = new double[]{spawn[0] + RIGHT, spawn[1]};
            before = auditWalls(zone, true);
            if (target[0] >= map.getWorldWidth()) {
                // Off the map: the nearest point right of the spawn that was unexplained before.
                for (double x = spawn[0]; x < map.getWorldWidth(); x += 4) {
                    if (before.classAt(x, spawn[1]) == 4) {
                        target[0] = x;
                        break;
                    }
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC4: spawn (%.0f, %.0f), move command to (%.0f, %.0f), %.0f px to the"
                            + " right; that point before the fixes: %s", spawn[0], spawn[1], target[0], target[1],
                    target[0] - spawn[0], WalkAudit.className(before.classAt(target[0], target[1]))));
            WalkAudit now = auditWalls(zone, false);
            for (int degrees = -60; degrees <= 60; degrees += 15) {
                note("AC4 looking right of the spawn: " + firstBlocked(before, degrees, "before") + "; "
                        + firstBlocked(now, degrees, "after"));
            }
            // The unexplained cell (before the fixes) right of the spawn nearest to it.
            double best = Double.MAX_VALUE;
            double[] nearest = null;
            for (int cell = 0; cell < before.classes.length; cell++) {
                double x = (cell % before.columns + 0.5) * before.cellSize;
                double y = (cell / before.columns + 0.5) * before.cellSize;
                double distance = Math.hypot(x - spawn[0], y - spawn[1]);
                if (before.classes[cell] == 4 && x > spawn[0] && distance < best) {
                    best = distance;
                    nearest = new double[]{x, y};
                }
            }
            double dx = (nearest[0] - spawn[0]) / best;
            double dy = (nearest[1] - spawn[1]) / best;
            wallTarget = new double[]{nearest[0] + dx * PAST_THE_WALL, nearest[1] + dy * PAST_THE_WALL};
            WalkAudit.Place place = before.placeAt(nearest[0], nearest[1]);
            note(String.format(java.util.Locale.ROOT, "AC4: the nearest point right of the spawn that was unexplained before"
                            + " the fixes: (%.0f, %.0f), %.0f px away (%s), in place %s; second move command to (%.0f, %.0f),"
                            + " %.0f px past it", nearest[0], nearest[1], best, before.causeAt(nearest[0], nearest[1]),
                    place == null ? "-" : place.number() + String.format(java.util.Locale.ROOT, " (centre %.0f, %.0f)",
                            place.centreX(), place.centreY()), wallTarget[0], wallTarget[1], PAST_THE_WALL));
        }

        // The first blocked cell from the spawn in a direction (0: right, negative: up), and its class.
        private String firstBlocked(WalkAudit audit, int degrees, String label) {
            double dx = Math.cos(Math.toRadians(degrees));
            double dy = Math.sin(Math.toRadians(degrees));
            for (double distance = 0; distance < 2000; distance += 6) {
                double x = spawn[0] + dx * distance;
                double y = spawn[1] + dy * distance;
                int value = audit.classAt(x, y);
                if (value >= 0) {
                    return String.format(java.util.Locale.ROOT, "%d degrees %s: blocked %.0f px away at (%.0f, %.0f),"
                            + " class %s%s", degrees, label, distance, x, y, WalkAudit.className(value),
                            value == 4 ? " (" + audit.causeAt(x, y) + ")" : "");
                }
            }
            return degrees + " degrees " + label + ": nothing blocked within 2000 px";
        }

        // Puts the player at the spawn with the look of the switch, clicks the target and waits until
        // the player stands still (or gets there).
        private void walk(boolean hiddenWalls, java.util.function.Supplier<double[]> to) {
            then(1, () -> {
                aim = to.get();
                player.placeAt(spawn[0], spawn[1]);
                player.stop();
                // The same slide side each time, so both walks take the same way along a wall.
                player.setSlideSide(1);
                showInvisibleWalls(zone, hiddenWalls, null);
                paintGroundAround(zone, player);
                game.getMouse().placeAt(zone.getCamera().toScreenX(aim[0]), zone.getCamera().toScreenY(aim[1]));
                zone.walkTo(aim[0], aim[1]);
                lastX = player.getFeetX();
                lastY = player.getFeetY();
                still = 0;
                walked = 0;
            });
            thenWhen(() -> {
                walked++;
                if (Math.hypot(player.getFeetX() - lastX, player.getFeetY() - lastY) < 0.5) {
                    still++;
                } else {
                    still = 0;
                }
                lastX = player.getFeetX();
                lastY = player.getFeetY();
                return still >= STILL_UPDATES || walked >= WALK_LIMIT;
            }, 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
        }

        // Where the last walk aimed.
        private double[] aim;

        // Notes where the player stopped and what stopped them; the walk into the wall is shot.
        private void report(boolean hiddenWalls, boolean shoot) {
            String label = (shoot ? "move into the wall, " : "move 300 px right, ")
                    + (hiddenWalls ? "before the fixes" : "after the fixes");
            WalkAudit audit = hiddenWalls ? before : auditWalls(zone, false);
            double x = player.getFeetX();
            double y = player.getFeetY();
            boolean arrived = Math.hypot(aim[0] - x, aim[1] - y) < 8;
            String stopper = "none (the player did not stop: walkable)";
            if (!arrived) {
                // The first blocked cell straight ahead of the feet, towards the target.
                double dx = (aim[0] - x) / Math.hypot(aim[0] - x, aim[1] - y);
                double dy = (aim[1] - y) / Math.hypot(aim[0] - x, aim[1] - y);
                stopper = "nothing blocked within 48 px ahead";
                for (double ahead = 4; ahead <= 48; ahead += 4) {
                    double px = x + dx * ahead;
                    double py = y + dy * ahead;
                    int value = audit.classAt(px, py);
                    if (value >= 0) {
                        String cause = audit.causeAt(px, py);
                        stopper = String.format(java.util.Locale.ROOT, "cell at (%.0f, %.0f), class %s, cause %s", px, py,
                                WalkAudit.className(value), cause != null ? cause : causeOf(value));
                        break;
                    }
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC4 %s: aimed at (%.0f, %.0f), the player stopped at (%.0f, %.0f) after"
                            + " %d updates, %.0f px from the point (got there = %b); stopped by: %s", label, aim[0],
                    aim[1], x, y, walked, Math.hypot(aim[0] - x, aim[1] - y), arrived, stopper));
            if (shoot) {
                FrameCapture.request(hiddenWalls ? "invisible_walls_spawn_bump_before" : "invisible_walls_spawn_bump");
            }
        }

        private static String causeOf(int value) {
            return switch (value) {
                case 0 -> "terrain not sand, drawn as rock (cliff)";
                case 1 -> "terrain not sand, drawn as water";
                case 2 -> "a solid object's footprint under its sprite";
                default -> "outside the map";
            };
        }

        // Before left, after right, in one picture.
        private void compare() {
            try {
                java.io.File folder = new java.io.File(System.getProperty("capture.dir"));
                java.awt.image.BufferedImage left = javax.imageio.ImageIO.read(
                        new java.io.File(folder, "invisible_walls_spawn_bump_before.png"));
                java.awt.image.BufferedImage right = javax.imageio.ImageIO.read(
                        new java.io.File(folder, "invisible_walls_spawn_bump.png"));
                java.awt.image.BufferedImage both = new java.awt.image.BufferedImage(left.getWidth() + right.getWidth(),
                        Math.max(left.getHeight(), right.getHeight()), java.awt.image.BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D graphics = both.createGraphics();
                graphics.drawImage(left, 0, 0, null);
                graphics.drawImage(right, left.getWidth(), 0, null);
                graphics.dispose();
                FrameCapture.save("invisible_walls_spawn_bump_compare", both);
                note("AC4: invisible_walls_spawn_bump_compare.png: before the fixes left, after right");
            } catch (java.io.IOException e) {
                note("AC4: could not write the comparison: " + e);
            }
        }
    }
}
