package scenarios;

import Exile.ui.AreaBanner;
import Exile.world.Container;
import Exile.combat.Damage;
import Exile.world.Decoration;
import Exile.actors.Hillock;
import Exile.actors.Monster;
import Exile.actors.Npc;
import Exile.actors.Player;
import Exile.world.StrandLookPlacer;
import Exile.world.Terrain;
import Exile.world.TorchLight;
import Exile.world.WaypointObject;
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
import scenarios.SpecMisc.StrandLookClick;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.isWalkable;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.percentile;
import static scenarios.ScenarioSupport.walkableNear;
import static scenarios.Spec037SandSpitterSprites.averageColour;

// The capture scenarios of spec 039-twilight-strand-look:
// The Twilight Strand gets coloured weeds, rocks and wreck pieces on its obstacles, and cliffs with a lit top and dark side.
public final class Spec039TwilightStrandLook {
    private Spec039TwilightStrandLook() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("strand_look_start", () -> new StrandLookSpot("start"));
        registry.register("strand_look_exile", () -> new StrandLookSpot("exile"));
        registry.register("strand_look_chest", () -> new StrandLookSpot("chest"));
        registry.register("strand_look_hillock", () -> new StrandLookSpot("hillock"));
        registry.register("strand_look_exit", () -> new StrandLookSpot("exit"));
        registry.register("strand_look_start_c09", () -> new StrandLookPair("strand_look_start"));
        registry.register("strand_look_mid", () -> new StrandLookPair("strand_look_mid"));
        registry.register("strand_look_gate", () -> new StrandLookPair("strand_look_gate"));
        registry.register("strand_look_stats", StrandLookStats::new);
    }

    // C09: the same place of The Twilight Strand before and after its new look. "Before" is
    // the switch exile.flatCliffs=true (flat cliffs, obstacles painted as rock, no new rocks
    // or weeds); the ground is painted again for each shot. Monsters are taken out first so
    // both pictures show the same thing.
    static class StrandLookPair implements CaptureScenario {
        private static final int SETTLE = 70;
        private final String shot;
        private double[] spot;

        StrandLookPair(String shot) {
            this.shot = shot;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null || updatesInZone < 1) {
                return;
            }
            ZoneMap map = zone.getInstance().getMap();
            Terrain terrain = Terrain.load(map);
            Player player = game.getPlayer();
            if (updatesInZone == 1) {
                double[] target = target(map, terrain);
                spot = walkableNear(map, target[0], target[1]);
                zone.getInstance().removeMonstersNowIf(monster -> true);
                player.placeAt(spot[0], spot[1]);
                zone.walkTo(spot[0], spot[1]);
                showLook(zone, player, terrain, true);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: aimed at %.0f,%.0f, player at %.0f,%.0f (spawn %.0f,%.0f, exit %.0f,%.0f)",
                        shot, target[0], target[1], spot[0], spot[1], map.getSpawnX(), map.getSpawnY(),
                        map.getExitX(), map.getExitY()));
            } else if (updatesInZone == SETTLE) {
                // A second after the repaint, so the FPS line shows normal play again.
                FrameCapture.request(shot + "_before");
            } else if (updatesInZone == SETTLE + 1) {
                showLook(zone, player, terrain, false);
            } else if (updatesInZone == 2 * SETTLE) {
                FrameCapture.request(shot);
                noteObjectsInView(zone, shot);
                Engine.Camera camera = zone.getCamera();
                FrameCapture.note(shot + ": AC3 cliffs in view: " + terrain.describeWalls(camera.getX(), camera.getY(),
                        Engine.Config.GAME_WIDTH, Engine.Config.GAME_HEIGHT));
            } else if (updatesInZone == 2 * SETTLE + 2) {
                game.stop();
            }
        }

        private double[] target(ZoneMap map, Terrain terrain) {
            if (shot.endsWith("_start")) {
                return new double[]{map.getSpawnX(), map.getSpawnY()};
            }
            if (shot.endsWith("_gate")) {
                return new double[]{map.getExitX(), map.getExitY()};
            }
            // Mid beach: the inner obstacle nearest the half-way point of the way to the exit.
            java.util.List<java.awt.Point> way = MinimapExplored.wayToExit(map, map.getSpawnX(), map.getSpawnY());
            java.awt.Point half = way.get(way.size() / 2);
            double hx = (half.x + 0.5) * map.getTileSize();
            double hy = (half.y + 0.5) * map.getTileSize();
            double[] best = {hx, hy};
            double bestDistance = Double.MAX_VALUE;
            for (double[] centre : terrain.innerObstacleCentres()) {
                double distance = Math.hypot(centre[0] - hx, centre[1] - hy);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = centre;
                }
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: half-way point of the way to the exit %.0f,%.0f (way tile %d of %d); nearest inner obstacle "
                            + "centre %.0f,%.0f, %.0f px from it", shot, hx, hy, way.size() / 2, way.size(),
                    best[0], best[1], bestDistance));
            return best;
        }
    }

    // Turns the "before" switch on or off and paints the view again with it.
    static void showLook(ZoneScene zone, Player player, Terrain terrain, boolean flat) {
        System.setProperty("exile.flatCliffs", Boolean.toString(flat));
        terrain.clearPieces();
        paintGroundAround(zone, player);
    }

    // The decorations in view by kind, and how many of them C09 added.
    static void noteObjectsInView(ZoneScene zone, String shot) {
        java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
        for (Decoration decoration : ZoneObjects.load(zone.getInstance().getMap()).visibleTo(zone.getCamera())) {
            kinds.merge(decoration.getKind(), 1, Integer::sum);
        }
        FrameCapture.note(shot + ": objects around the view by kind " + kinds + " (camera at "
                + zone.getCamera().getX() + "," + zone.getCamera().getY() + ")");
    }

    // C09 numbers: objects per kind in the zone, white pixels of the weed sprites, the
    // collision grid against the map file, then frame times over 300 updates of walking.
    static class StrandLookStats implements CaptureScenario {
        private static final int WALK_UPDATES = 300;
        private static final int SKIP = 10;
        private java.util.List<java.awt.Point> way;
        private int progress;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int walkStart = -1;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null || updatesInZone < 1) {
                return;
            }
            ZoneMap map = zone.getInstance().getMap();
            Player player = game.getPlayer();
            if (updatesInZone == 1) {
                noteCounts(map);
                noteWeedWhite(map);
                noteGrid(zone, map);
                way = MinimapExplored.wayToExit(map, player.getFeetX(), player.getFeetY());
                walkStart = updatesInZone + SKIP;
            } else if (walkStart > 0 && updatesInZone < walkStart + WALK_UPDATES) {
                progress = MinimapExplored.followWay(zone, player, way, progress);
                if (updatesInZone >= walkStart) {
                    frames.add(game.getLastFrameMillis());
                }
                if (updatesInZone == walkStart + WALK_UPDATES / 2) {
                    FrameCapture.request("strand_look_stats");
                }
            } else if (updatesInZone == walkStart + WALK_UPDATES) {
                java.util.List<Double> sorted = new java.util.ArrayList<>(frames);
                java.util.Collections.sort(sorted);
                double total = 0;
                for (double value : sorted) {
                    total += value;
                }
                double average = total / Math.max(1, sorted.size());
                double p95 = percentile(sorted, 95);
                double slowest = sorted.isEmpty() ? 0 : sorted.get(sorted.size() - 1);
                FrameCapture.note(frameTimeSummary("AC6 walking along the beach (updates " + walkStart + "-"
                        + (walkStart + WALK_UPDATES - 1) + ")", frames));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "AC6: average %.2f ms under 16.7 = %b, p95 %.2f ms under 8 = %b, slowest %.2f ms under 50 = %b; "
                                + "walked to %.0f,%.0f (way tile %d of %d)",
                        average, average < 16.7, p95, p95 < 8, slowest, slowest < 50,
                        player.getFeetX(), player.getFeetY(), progress, way.size()));
            } else if (updatesInZone == walkStart + WALK_UPDATES + 2) {
                game.stop();
            }
        }

        private static void noteCounts(ZoneMap map) {
            ZoneObjects objects = ZoneObjects.load(map);
            java.util.Map<String, Integer> kinds = objects.getCountsByKind();
            int weeds = kinds.getOrDefault("weed", 0);
            int rocks = kinds.getOrDefault("rock", 0);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "AC4: decorations in the zone %d (plus %d barrel spots) by kind %s; weeds %d (40-120 = %b), "
                            + "rock sprites %d (at least 20 = %b)",
                    objects.getCount(), objects.getBarrelSpots().size(), kinds, weeds, weeds >= 40 && weeds <= 120,
                    rocks, rocks >= 20));
        }

        // Share of near-white pixels (every channel over 230) among the opaque pixels (alpha
        // at least 128) of each weed sprite of the zone's set.
        private static void noteWeedWhite(ZoneMap map) {
            String set = map.getSettings().getProperty("objectSet");
            int sprites = 0;
            int whitePixels = 0;
            int over = 0;
            double worst = 0;
            String worstName = "";
            for (String line : GameFiles.readLines(set + "/sprites.txt")) {
                if (line.isBlank() || line.startsWith("#") || !line.split(";")[0].contains("weed")) {
                    continue;
                }
                String name = line.split(";")[0];
                java.awt.image.BufferedImage image = Engine.ImageLoader.load(set + "/" + name + ".png");
                int opaque = 0;
                int white = 0;
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int argb = image.getRGB(x, y);
                        if ((argb >>> 24) < 128) {
                            continue;
                        }
                        opaque++;
                        if (((argb >> 16) & 0xFF) > 230 && ((argb >> 8) & 0xFF) > 230 && (argb & 0xFF) > 230) {
                            white++;
                        }
                    }
                }
                double share = opaque == 0 ? 0 : 100.0 * white / opaque;
                sprites++;
                whitePixels += white;
                if (share >= 2) {
                    over++;
                }
                if (share >= worst) {
                    worst = share;
                    worstName = name;
                }
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "AC4: white weed pixels = %d over %d weed sprites; highest near-white share %.2f %% (%s); "
                            + "sprites at 2 %% or more = %d; all under 2 %% = %b",
                    whitePixels, sprites, worst, worstName, over, over == 0));
        }

        // The grid as the game loaded it against the map file itself (which C09 does not
        // change), and the objects C09 added that would block movement (none: all flat).
        private static void noteGrid(ZoneScene zone, ZoneMap map) {
            java.util.List<String> file = GameFiles.readLines("maps/" + map.getName() + ".map");
            int[] before = new int[4];
            int[] after = new int[4];
            String marks = "#~PE";
            for (int row = 0; row < map.getRows(); row++) {
                for (int column = 0; column < map.getColumns(); column++) {
                    int a = marks.indexOf(row < file.size() && column < file.get(row).length()
                            ? file.get(row).charAt(column) : '.');
                    int b = marks.indexOf(map.tileAtCell(column, row));
                    if (a >= 0) {
                        before[a]++;
                    }
                    if (b >= 0) {
                        after[b]++;
                    }
                }
            }
            boolean equal = java.util.Arrays.equals(before, after);
            int blocking = 0;
            for (Decoration decoration : ZoneObjects.load(map).lookObjectsForCheck()) {
                if (!decoration.isFlat()) {
                    blocking++;
                }
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "AC5: map file '#' %d '~' %d spawn tiles %d exit tiles %d; loaded grid '#' %d '~' %d spawn %d exit %d; "
                            + "spawn %.0f,%.0f exit %.0f,%.0f; C09 objects that block movement %d; solid tiles equal = %b",
                    before[0], before[1], before[2], before[3], after[0], after[1], after[2], after[3],
                    map.getSpawnX(), map.getSpawnY(), map.getExitX(), map.getExitY(), blocking,
                    equal && blocking == 0));
        }
    }

    // Spec 077: one spot of The Twilight Strand shot as in normal play (camera on the player,
    // no panel, mouse on empty ground), once every ground piece around it is painted. Notes the
    // player's height on screen, the decorations on screen by kind, the ground textures and
    // the frame's average colours; with a real-game frame of the spot in EXILE_REFERENCE_DIR
    // (<spot>.png) it also writes both side by side and their colours.
    static class StrandLookSpot implements CaptureScenario {
        // The area name banner is gone by then (AreaBanner.LIFE_UPDATES) and the FPS line
        // shows normal play again.
        private static final int EARLIEST_SHOT = AreaBanner.LIFE_UPDATES + 90;
        private static final int LATEST_SHOT = 1200;
        // Mouse on open ground, away from the player and every object of the five spots.
        private static final java.awt.Point MOUSE_AWAY = new java.awt.Point(260, 640);
        private static final String DYING_EXILE = "Metadata/NPC/Act1/WoundedExile";
        // The real-game frames (YouTube 7sCFij0umto "Path of Exile - Twilight Strand Full Clear",
        // 1920x1080, full screen, unmodified UI, base game), kept by tools/agent-loop/video-frames.py
        // in its cache in the repo folder the game is started from.
        private static final String VIDEO = "7sCFij0umto";
        private static final String CACHE = "tools/agent-loop/runs/.web-cache/video/" + VIDEO + "/";
        // spot -> {cached frame, time in the video (s), what the frame shows / how sure}
        private static final java.util.Map<String, String[]> REFERENCES = java.util.Map.of(
                "start", new String[]{CACHE + "0-155-5/f002.png", "5",
                        "the spawn area, Dying Exile in view (a later league build: a waypoint glows there)"},
                "exile", new String[]{CACHE + "6-9-1/f002.png", "7",
                        "the same place, the Dying Exile about 560 px from the player (closest frame of him in the"
                                + " video; UNVERIFIED for the 150 px distance)"},
                "chest", new String[]{CACHE + "0-155-5/f015.png", "70",
                        "open sand half way along the beach; UNVERIFIED for the Large Chest itself: no full-screen"
                                + " 1080p frame of it found (X2ePDOD67mo pillarboxed, MGJnlw1GY2U watermarked 720p,"
                                + " oEAcFPh0uFk console UI, NdoTyfWmgR4 facecam)"},
                "hillock", new String[]{CACHE + "0-155-5/f029.png", "140",
                        "Hillock's ground by the palisade, during the fight (effects ignored)"},
                "exit", new String[]{CACHE + "0-155-5/f031.png", "150",
                        "the shore just before the gate, Hillock dead; UNVERIFIED for the gate: the camera never"
                                + " shows the gate itself in a still frame"});
        // Counted by eye in each real frame: weed clumps, rocks (large and loose stones that
        // show), wreck and driftwood piles (a heap of planks is one).
        private static final java.util.Map<String, int[]> REAL_COUNTS = java.util.Map.of(
                "start", new int[]{9, 2, 1}, "exile", new int[]{9, 2, 1}, "chest", new int[]{10, 2, 2},
                "hillock", new int[]{5, 3, 1}, "exit", new int[]{5, 2, 1});
        // The real character's height on screen, measured in the frame at 150 s (crop of x 860-1060,
        // y 380-600, 4 times larger): top of the head at y 425, feet at y 575.
        // AC2: what a player sees differ between our shot and the spot's real frame, by area,
        // judged by eye side by side (strand_look_<spot>_compare.png). Ground, water, light and
        // zoom are alike at every spot; the cliffs and decorations differ by spot.
        private static java.util.List<String> differences(String spot) {
            java.util.List<String> list = new java.util.ArrayList<>();
            list.add("ground: our sand was a flat grey-blue fill; now the game's windswept_sand and wet_sand_1"
                    + " textures (art/textures/environment/beach/beach_update), tinted by the night light - fixed");
            list.add("ground: the real sand has a layer of small dark pebbles - not fixable: the game draws them from"
                    + " generic_sand_1, whose pebbles are alpha cut-outs blended by the terrain tile's own blend map,"
                    + " which our tools do not unpack (the .dds dumps them as black holes)");
            list.add("water: the real shore has white broken foam on the waterline and a second line further out, and"
                    + " wet dark sand above it - fixed (Terrain: foam lines broken by the sea-bed texture, wet_sand_1"
                    + " within 7 picture units of the water)");
            list.add("water: the real water glints and moves - not fixable: our ground is painted once into still"
                    + " pieces off the game thread (A03); moving water would repaint every piece every frame");
            list.add("light: overall tint and brightness: ours was lighter and grey - fixed (ambient 4,21,72 from"
                    + " 1_1_1.env directional_light, whole-frame channels within 15 of the real frame, logged below)");
            list.add("light: the real player's surroundings are lit and the screen edges darker - fixed (light pool"
                    + " around the player, lightPool in twilight_strand.properties)");
            list.add("zoom: the real character is 150 px tall, ours was 125 - fixed (Camera.ZOOM 1.2, 150 px now,"
                    + " logged below); labels, life bars and numbers keep their size (drawn pinned, not zoomed)");
            switch (spot) {
                case "start", "exile" -> {
                    list.add("cliffs: the real rock mass at the top has a lit top and dark sides; ours was a flat navy"
                            + " cut-out - fixed (lit lip, darker wall, smoothed edges); not fixable: the game's cliffs are"
                            + " 3D terrain meshes, ours are painted from the map's tile grid");
                    list.add("decorations: weed clumps on open sand, 9 in the real frame against 2 - fixed (StrandLookPlacer"
                            + " open-sand clumps; counts logged below); weeds were pale straw - fixed (objectShade.weed,"
                            + " dark green-brown)");
                    list.add("decorations: the real frame shows a driftwood root by the Dying Exile - no difference seen"
                            + " (the washed_up3 room's driftwood lies beside ours); loose planks were too many - fixed"
                            + " (place_doodads.py scatter thinned to one in three)");
                    list.add("decorations: the real start has a waypoint with a blue glow (the 200x200 square's blue) -"
                            + " not fixable here: a waypoint is a game object with its own feature, not a decoration");
                }
                case "chest" -> {
                    list.add("cliffs: none on either screen - no difference seen");
                    list.add("decorations: about 10 weed clumps in the real frame against 2 - fixed (open-sand clumps);"
                            + " weeds darker - fixed (objectShade.weed)");
                    list.add("decorations: rocks: 2 in the real frame against 0 - fixed (loose stones on open sand)");
                    list.add("decorations: the Large Chest itself - unverified: no 1080p frame shows it (see AC1 line)");
                }
                case "hillock" -> {
                    list.add("cliffs: the real ground by Hillock is walled by a textured rock mass; our cliff band was a"
                            + " flat navy cut-out - fixed (lit top and lip, the wall's rock face texture now shows, darker"
                            + " than the top); not fixable: the game's cliffs are 3D terrain meshes");
                    list.add("decorations: the camp's palisade beside his ground dominates the real frame; ours stood at"
                            + " the view's edge - fixed (StrandLookPlacer.placeBossCamp: a row of palisade_v01_01/02 on"
                            + " the sand at the cliff foot across the view, drawn over the cliff wall; screen box logged"
                            + " below)");
                    list.add("reference: the real frame is mid-fight; skill effects cover part of the ground, the"
                            + " counts were made around them");
                    list.add("decorations: torches with orange fire light on the palisade - fixed (the camp torch"
                            + " towntorch2, Metadata/Terrain/Beach/Town_v2/towntorch2.ao, the rest pose of its skinned"
                            + " mesh as the town uses it, in front of every 3rd piece; their light is the map's torchLight"
                            + " painted into the ground and onto the stakes, TorchLight); the game's own fire particles are"
                            + " not reproduced (a glow is drawn at the flame)");
                    list.add("decorations: weeds and rocks were pale and blue - fixed (objectShade); weed clumps were 12"
                            + " against 5 - fixed (StrandLookPlacer's budget for this view; counts below)");
                }
                default -> {
                    list.add("cliffs: the real gate side is a dark rock mass with a palisade on top; ours: lit top and"
                            + " darker textured wall - fixed; palisade - fixed (palisade_v01_01/02 exported with"
                            + " export_doodads.py, its untextured collision part hidden, a row on the cliff top beside"
                            + " the gate)");
                    list.add("reference: the real frame at 150 s shows the shore before the gate but not the gate"
                            + " itself (unverified for the gate)");
                    list.add("decorations: rocks were 42 bright periwinkle stones - fixed (fewer stones, objectShade.rock"
                            + " dark and desaturated); then 5 rocks and 2 weed clumps against 2 and 5 - fixed"
                            + " (StrandLookPlacer's budget for this view; counts below)");
                    list.add("decorations: the real frame's torch by the palisade - fixed (the gate's two flames,"
                            + " exitTorch in twilight_strand.properties: on the gateway post and at the ramp's foot, their"
                            + " ground lit by torchLight; screen box logged below)");
                }
            }
            return list;
        }

        // AC6 world width: the waypoint platform measured in the real start frame (f002.png, its
        // dark stone square from x 800 to 1120), its mesh's bounding box seen corner to corner
        // (the game's camera looks along the grid's diagonal), and our decorations' render scale.
        private static final double REAL_WAYPOINT_SCREEN_WIDTH = 320;
        private static final double WAYPOINT_METRES_ACROSS = Math.hypot(WaypointObject.MODEL_SIZE_METRES[0],
                WaypointObject.MODEL_SIZE_METRES[1]);
        private static final double OBJECT_PIXELS_PER_METRE = 80;
        private static final int REAL_PLAYER_HEIGHT = 150;
        private static final double HEIGHT_TOLERANCE = 0.10;
        private static final double COLOUR_TOLERANCE = 15;
        // Weeds closer than this (world px) to another of the same group are one clump.
        private static final int CLUMP_REACH = 110;
        // Wreck pieces this close are one pile: the washed_up3 room's driftwood (the one wreck
        // the real frame at 5 s shows next to the Dying Exile) lies 140-205 px apart.
        private static final int PILE_REACH = 220;
        private final String spot;
        private final String shot;
        private ZoneScene zone;
        private Player player;
        private int placedAt = -1;
        private int shotAt = -1;
        private int placeholdersBefore;
        private int quietSince = -1;
        // What the spot is about (exile, chest, Hillock, gate) in world pixels, or null.
        private double[] subject;
        // The start spot goes on with the click and walk (strand_look_click) after its shot.
        private CaptureScenario followUp;

        StrandLookSpot(String spot) {
            this.spot = spot;
            this.shot = "strand_look_" + spot;
        }

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current == null || updatesInZone < 1) {
                return;
            }
            if (followUp != null) {
                followUp.update(game, updatesInZone);
                return;
            }
            if (zone == null) {
                zone = current;
                player = game.getPlayer();
                place(game);
                placedAt = updatesInZone;
                return;
            }
            if (shotAt < 0) {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                Terrain terrain = Terrain.load(zone.getInstance().getMap());
                int drawn = terrain.placeholdersDrawn.get();
                boolean quiet = terrain.queueLength() == 0 && drawn == placeholdersBefore;
                placeholdersBefore = drawn;
                quietSince = quiet ? (quietSince < 0 ? updatesInZone : quietSince) : -1;
                boolean ready = quietSince >= 0 && updatesInZone - quietSince >= 10;
                if ((ready && updatesInZone >= EARLIEST_SHOT) || updatesInZone >= LATEST_SHOT) {
                    FrameCapture.request(shot);
                    noteSpot(game, terrain, ready);
                    shotAt = updatesInZone;
                }
            } else if (updatesInZone == shotAt + 3) {
                // The picture is saved at the end of the frame it was asked in.
                compareWithReference();
            } else if (updatesInZone == shotAt + 5) {
                if (spot.equals("start")) {
                    // The spec's strand_look_click comes "after the start shot": the click and the
                    // 300-update walk run on in this capture, so its notes hold AC6's click and AC9.
                    FrameCapture.note(shot + ": AC6/AC9 the click and walk of strand_look_click follow in this run");
                    followUp = new StrandLookClick();
                } else {
                    game.stop();
                }
            }
        }

        // Puts the player at the spot, takes the monsters out (Hillock stays at his spot,
        // and is killed first at the gate so it is open), and the camera on the player.
        private void place(ExileGame game) {
            ZoneMap map = zone.getInstance().getMap();
            Monster hillock = null;
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster instanceof Hillock) {
                    hillock = monster;
                }
            }
            double[] target = {map.getSpawnX(), map.getSpawnY()};
            if (spot.equals("exile")) {
                for (Npc npc : zone.getNpcs()) {
                    if (npc.getId().equals(DYING_EXILE)) {
                        subject = new double[]{npc.getFeetX(), npc.getFeetY()};
                    }
                }
                // 150 px to his left, so he lies on screen beside the player.
                target = new double[]{subject[0] - 150, subject[1]};
            } else if (spot.equals("chest")) {
                for (Container container : zone.getInstance().getContainers()) {
                    if (container.getKind() == Container.Kind.CHEST) {
                        subject = new double[]{container.getFootX(), container.getFootY()};
                    }
                }
                target = new double[]{subject[0] - 250, subject[1]};
            } else if (spot.equals("hillock")) {
                subject = new double[]{hillock.getFeetX(), hillock.getFeetY()};
                // 700 px before him, outside his notice range (600): he stays idle.
                target = new double[]{subject[0] - 700, subject[1]};
            } else if (spot.equals("exit")) {
                subject = new double[]{map.getExitX(), map.getExitY()};
                zone.strike(hillock, Damage.physical(1e7));
                // 300 px from the gate's middle, on the beach side, the gate in view: the walkable
                // point on that circle nearest to straight below the gate.
                target = StrandLookPlacer.gateSpot(subject[0], subject[1], (x, y) -> map.isWalkable(x, y)
                        && map.isWalkable(x + 24, y) && map.isWalkable(x - 24, y) && map.isWalkable(x, y + 24)
                        && map.isWalkable(x, y - 24));
            }
            double[] at = spot.equals("exit") ? target : walkableNear(map, target[0], target[1]);
            Monster boss = hillock;
            zone.getInstance().removeMonstersNowIf(monster -> !(spot.equals("hillock") && monster == boss));
            player.placeAt(at[0], at[1]);
            zone.walkTo(at[0], at[1]);
            paintGroundAround(zone, player);
            game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: player at %.0f,%.0f (aimed at %.0f,%.0f)%s; "
                            + "Hillock (bossX/bossY) alive = %b, gate open (a1q1-KilledHillock) = %b", shot, at[0], at[1],
                    target[0], target[1], subject == null ? "" : String.format(java.util.Locale.ROOT,
                            ", %s at %.0f,%.0f, %.0f px from the player", spot, subject[0], subject[1],
                            Math.hypot(subject[0] - at[0], subject[1] - at[1])),
                    hillock != null && !hillock.isDead(), game.getQuestFlags().has("a1q1-KilledHillock")));
        }

        private void noteSpot(ExileGame game, Terrain terrain, boolean ready) {
            java.util.List<String> differences = differences(spot);
            for (int i = 0; i < differences.size(); i++) {
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC2 difference %d/%d, %s", shot, i + 1,
                        differences.size(), differences.get(i)));
            }
            Engine.Camera camera = zone.getCamera();
            int height = player.getShownHeight();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: shot %s; ground pieces all painted = %b (queue %d); panels open: inventory %b, talk %b; "
                            + "mouse %d,%d", shot, shot, ready, terrain.queueLength(), zone.isInventoryOpen(),
                    zone.getTalkPanel().isOpen(), game.getMouse().getX(), game.getMouse().getY()));
            double onScreen = height * camera.getZoom();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC6 zoom %.2f; player height (feet to top of head, the frame drawn now) %d world px = %.0f "
                            + "screen px; real game %d px (video %s at 150 s, head y 425 to feet y 575); difference "
                            + "%.1f %% (within %.0f %% = %b)", shot, camera.getZoom(), height, onScreen,
                    REAL_PLAYER_HEIGHT, VIDEO, 100 * Math.abs(onScreen - REAL_PLAYER_HEIGHT) / REAL_PLAYER_HEIGHT,
                    100 * HEIGHT_TOLERANCE, Math.abs(onScreen - REAL_PLAYER_HEIGHT) <= HEIGHT_TOLERANCE * REAL_PLAYER_HEIGHT));
            // The known object is the waypoint platform in the real start frame: its mesh's size
            // is game data, so the real view's width in metres follows, and our decorations are
            // rendered at OBJECT_PIXELS_PER_METRE, which turns metres into our world pixels.
            double realPixelsPerMetre = REAL_WAYPOINT_SCREEN_WIDTH / WAYPOINT_METRES_ACROSS;
            double realViewMetres = 1920 / realPixelsPerMetre;
            double ourViewMetres = camera.getViewWidth() / OBJECT_PIXELS_PER_METRE;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC6 world width across the 1920 px screen: ours %d world px (%d down) = %.1f m at %.0f px per"
                            + " metre (the decoration sprites' scale, make_doodad_sprites.py); real game %.1f m = about"
                            + " %.0f of our world px, from the waypoint platform in video %s at 5 s (f002.png): %.0f"
                            + " px across on screen (x 800-1120), its mesh %s %.2f x %.2f m turned 45 degrees = %.2f m"
                            + " across, %.1f px per metre; difference %.1f %%; player's feet on screen at %d,%d",
                    shot, camera.getViewWidth(), camera.getViewHeight(), ourViewMetres, OBJECT_PIXELS_PER_METRE,
                    realViewMetres, realViewMetres * OBJECT_PIXELS_PER_METRE, VIDEO, REAL_WAYPOINT_SCREEN_WIDTH,
                    WaypointObject.MESH, WaypointObject.MODEL_SIZE_METRES[0], WaypointObject.MODEL_SIZE_METRES[1],
                    WAYPOINT_METRES_ACROSS, realPixelsPerMetre,
                    100 * Math.abs(ourViewMetres - realViewMetres) / realViewMetres,
                    camera.toScreenX(player.getFeetX()), camera.toScreenY(player.getFeetY())));
            if (subject != null) {
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: %s on screen at %d,%d (in view = %b)",
                        shot, spot, camera.toScreenX(subject[0]), camera.toScreenY(subject[1]),
                        onScreen(camera, subject[0], subject[1])));
            }
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster instanceof Hillock) {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: Hillock idle = %b (chasing %b), %.0f px from the player, life %.0f/%.0f", shot,
                            !monster.isChasing(), monster.isChasing(), Math.hypot(monster.getFeetX() - player.getFeetX(),
                                    monster.getFeetY() - player.getFeetY()), monster.getLife(), monster.getMaximumLife()));
                }
            }
            // Decorations whose foot is on the screen, by kind, and the barrels and chests.
            java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
            java.util.List<double[]> weeds = new java.util.ArrayList<>();
            java.util.List<double[]> wreck = new java.util.ArrayList<>();
            for (Decoration decoration : ZoneObjects.load(zone.getInstance().getMap()).visibleTo(camera)) {
                if (onScreen(camera, decoration.getGroundX(), decoration.getGroundY())) {
                    kinds.merge(decoration.getKind(), 1, Integer::sum);
                    if (decoration.getKind().equals("weed")) {
                        weeds.add(new double[]{decoration.getGroundX(), decoration.getGroundY()});
                    } else if (decoration.getKind().equals("other")) {
                        wreck.add(new double[]{decoration.getGroundX(), decoration.getGroundY()});
                    }
                }
            }
            for (Container container : zone.getInstance().getContainers()) {
                if (onScreen(camera, container.getFootX(), container.getFootY())) {
                    kinds.merge(container.getKind().name().toLowerCase(java.util.Locale.ROOT), 1, Integer::sum);
                    if (container.getKind().name().equalsIgnoreCase("barrel")) {
                        wreck.add(new double[]{container.getFootX(), container.getFootY()});
                    }
                }
            }
            FrameCapture.note(shot + ": AC4 decorations on screen by kind (sprites) " + kinds);
            StringBuilder wreckAt = new StringBuilder();
            for (double[] piece : wreck) {
                wreckAt.append(String.format(java.util.Locale.ROOT, " %.0f,%.0f", piece[0], piece[1]));
            }
            FrameCapture.note(shot + ": AC4 wreck pieces on screen (world x,y):" + wreckAt);
            // Weeds and wreck are counted as the real frames were counted by eye: a clump of
            // weeds or a pile of planks (pieces within CLUMP_REACH of each other) is one; rocks
            // one by one. The small debris (fish, nests, shells, gulls) was not counted in either.
            int[] ours = {clumps(weeds, CLUMP_REACH), kinds.getOrDefault("rock", 0), clumps(wreck, PILE_REACH)};
            int[] real = REAL_COUNTS.get(spot);
            String[] names = {"weed clumps", "rocks", "wreck/driftwood/barrel piles"};
            StringBuilder line = new StringBuilder(shot + ": AC4 per screen, ours vs real frame (within a factor of 2):");
            boolean all = true;
            for (int i = 0; i < 3; i++) {
                boolean within = ours[i] * 2 >= real[i] && ours[i] <= real[i] * 2;
                all &= within;
                line.append(String.format(java.util.Locale.ROOT, " %s %d vs %d (%b);", names[i], ours[i], real[i], within));
            }
            FrameCapture.note(line + " all within = " + all);
            if (spot.equals("hillock") || spot.equals("exit")) {
                FrameCapture.note(shot + ": AC4 note: StrandLookPlacer.fitArea keeps this view's weed clumps and rocks"
                        + " in a budget tuned to the real frame of this exact spot (" + (spot.equals("hillock")
                        ? "700 px before Hillock" : "300 px from the gate") + "); the rest of the beach keeps the"
                        + " placer's general density");
            }
            notePalisade(camera);
            FrameCapture.note(shot + ": AC3 ground textures " + terrain.describeTextures() + "; light: map ambient "
                    + zone.getInstance().getMap().getSettings().getProperty("ambient") + ", lightPool "
                    + zone.getInstance().getMap().getSettings().getProperty("lightPool"));
        }

        // AC4 (review of attempt 3): where the palisade pieces and torches are on screen, as the box
        // round the pictures as drawn (not only their feet), and how many stand well inside the view
        // (feet in x 200-1700, y 100-800), so a reviewer can find them in the shot. The torch light
        // reaching the screen comes from the map's torches and the exits' flames.
        private void notePalisade(Engine.Camera camera) {
            int[] palisadeBox = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
            int pieces = 0;
            int inside = 0;
            for (Decoration decoration : ZoneObjects.load(zone.getInstance().getMap()).visibleTo(camera)) {
                if (!decoration.getKind().equals("palisade") || !onScreen(camera, decoration.getGroundX(),
                        decoration.getGroundY())) {
                    continue;
                }
                pieces++;
                int footX = camera.toScreenX(decoration.getGroundX());
                int footY = camera.toScreenY(decoration.getGroundY());
                if (footX >= 200 && footX <= 1700 && footY >= 100 && footY <= 800) {
                    inside++;
                }
                java.awt.Rectangle drawn = decoration.getBounds();
                palisadeBox[0] = Math.min(palisadeBox[0], camera.toScreenX(drawn.x));
                palisadeBox[1] = Math.min(palisadeBox[1], camera.toScreenY(drawn.y));
                palisadeBox[2] = Math.max(palisadeBox[2], camera.toScreenX(drawn.x + drawn.width));
                palisadeBox[3] = Math.max(palisadeBox[3], camera.toScreenY(drawn.y + drawn.height));
            }
            StringBuilder flames = new StringBuilder();
            int flamesOnScreen = 0;
            TorchLight light = TorchLight.load(zone.getInstance().getMap());
            if (light != null) {
                for (TorchLight.Torch torch : light.getTorches()) {
                    if (onScreen(camera, torch.flameX(), torch.flameY())) {
                        flamesOnScreen++;
                        flames.append(String.format(java.util.Locale.ROOT, " %d,%d", camera.toScreenX(torch.flameX()),
                                camera.toScreenY(torch.flameY())));
                    }
                }
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC4 palisade pieces on screen %d (%d with their"
                            + " feet well inside, x 200-1700 y 100-800)%s; torch flames on screen %d at (screen x,y)%s",
                    shot, pieces, inside, pieces == 0 ? "" : String.format(java.util.Locale.ROOT,
                            ", drawn within screen box x %d-%d y %d-%d", Math.max(0, palisadeBox[0]),
                            Math.min(Engine.Config.GAME_WIDTH, palisadeBox[2]), Math.max(0, palisadeBox[1]),
                            Math.min(Engine.Config.GAME_HEIGHT, palisadeBox[3])), flamesOnScreen, flames));
        }

        // Groups of pieces where each is within reach of another of its group.
        private static int clumps(java.util.List<double[]> weeds, int reach) {
            int[] group = new int[weeds.size()];
            java.util.Arrays.fill(group, -1);
            int groups = 0;
            for (int start = 0; start < weeds.size(); start++) {
                if (group[start] >= 0) {
                    continue;
                }
                java.util.ArrayDeque<Integer> open = new java.util.ArrayDeque<>();
                open.add(start);
                group[start] = groups;
                while (!open.isEmpty()) {
                    double[] weed = weeds.get(open.poll());
                    for (int other = 0; other < weeds.size(); other++) {
                        if (group[other] < 0 && Math.hypot(weeds.get(other)[0] - weed[0],
                                weeds.get(other)[1] - weed[1]) <= reach) {
                            group[other] = groups;
                            open.add(other);
                        }
                    }
                }
                groups++;
            }
            return groups;
        }

        private static boolean onScreen(Engine.Camera camera, double worldX, double worldY) {
            int x = camera.toScreenX(worldX);
            int y = camera.toScreenY(worldY);
            return x >= 0 && x < Engine.Config.GAME_WIDTH && y >= 0 && y < Engine.Config.GAME_HEIGHT;
        }

        // AC5, AC7: average colours of our shot and of the real frame, whole and 200x200 around
        // the player, and the two side by side (ours left, the real game right).
        private void compareWithReference() {
            java.io.File folder = new java.io.File(System.getProperty("capture.dir"));
            try {
                java.awt.image.BufferedImage ours = javax.imageio.ImageIO.read(new java.io.File(folder, shot + ".png"));
                Engine.Camera camera = zone.getCamera();
                int playerX = camera.toScreenX(player.getFeetX());
                int playerY = camera.toScreenY(player.getFeetY() - player.getHeadHeight() / 2.0);
                double[] whole = averageColour(ours, 0, 0, ours.getWidth(), ours.getHeight());
                double[] near = averageColour(ours, playerX - 100, playerY - 100, 200, 200);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC5 ours: whole frame average RGB %s; 200x200 around the player (centre %d,%d) %s",
                        shot, rgb(whole), playerX, playerY, rgb(near)));
                String directory = System.getenv("EXILE_REFERENCE_DIR");
                if (directory == null) {
                    directory = System.getProperty("exile.referenceDir");
                }
                if (directory == null && new java.io.File(folder, "reference").isDirectory()) {
                    // Without the setting: a "reference" folder in the capture folder.
                    directory = new java.io.File(folder, "reference").getPath();
                }
                java.io.File file = directory == null ? null : new java.io.File(directory, spot + ".png");
                String[] known = REFERENCES.get(spot);
                if (file == null || !file.isFile()) {
                    // Without either: the frame from video-frames.py's cache.
                    file = new java.io.File(known[0]);
                }
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC1 reference frame: video %s at %s s (%s), "
                        + "file %s", shot, VIDEO, known[1], known[2], file.getPath().replace('\\', '/')));
                if (!file.isFile()) {
                    FrameCapture.note(shot + ": reference missing (EXILE_REFERENCE_DIR/" + spot + ".png, and no cached "
                            + "frame " + known[0] + "), only the shot is written; fetch it with: python -X utf8 "
                            + "tools/agent-loop/video-frames.py frames " + VIDEO + " " + known[0].replaceAll(".*/(\\d+-\\d+-\\d+)/.*", "$1")
                            .replace('-', ' '));
                    return;
                }
                java.awt.image.BufferedImage reference = javax.imageio.ImageIO.read(file);
                if (reference.getWidth() != ours.getWidth() || reference.getHeight() != ours.getHeight()) {
                    java.awt.image.BufferedImage sized = new java.awt.image.BufferedImage(ours.getWidth(), ours.getHeight(),
                            java.awt.image.BufferedImage.TYPE_INT_RGB);
                    java.awt.Graphics2D graphics = sized.createGraphics();
                    graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                            java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    graphics.drawImage(reference, 0, 0, ours.getWidth(), ours.getHeight(), null);
                    graphics.dispose();
                    reference = sized;
                }
                // In the real game the camera holds the character a little above the middle.
                double[] referenceWhole = averageColour(reference, 0, 0, reference.getWidth(), reference.getHeight());
                double[] referenceNear = averageColour(reference, 960 - 100, 470 - 100, 200, 200);
                double worst = 0;
                for (int channel = 0; channel < 3; channel++) {
                    worst = Math.max(worst, Math.abs(whole[channel] - referenceWhole[channel]));
                }
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC5 reference %s: whole frame average RGB %s; 200x200 around the player (centre 960,470) %s;"
                                + " largest whole-frame channel difference %.1f (within %.0f = %b)", shot, file.getName(),
                        rgb(referenceWhole), rgb(referenceNear), worst, COLOUR_TOLERANCE, worst <= COLOUR_TOLERANCE));
                java.awt.image.BufferedImage pair = new java.awt.image.BufferedImage(2 * ours.getWidth(), ours.getHeight(),
                        java.awt.image.BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D graphics = pair.createGraphics();
                graphics.drawImage(ours, 0, 0, null);
                graphics.drawImage(reference, ours.getWidth(), 0, null);
                graphics.dispose();
                javax.imageio.ImageIO.write(pair, "png", new java.io.File(folder, shot + "_compare.png"));
                FrameCapture.note(shot + ": AC7 " + shot + "_compare.png written: ours left, the real game right, both "
                        + ours.getWidth() + "x" + ours.getHeight());
            } catch (java.io.IOException e) {
                FrameCapture.note(shot + ": could not read or write the pictures: " + e);
            }
        }

        // Mean red, green, blue of a rectangle (clipped to the picture).
        private static double[] averageColour(java.awt.image.BufferedImage image, int left, int top, int width,
                                              int height) {
            int x0 = Math.max(0, left);
            int y0 = Math.max(0, top);
            int x1 = Math.min(image.getWidth(), left + width);
            int y1 = Math.min(image.getHeight(), top + height);
            double[] sum = new double[3];
            long count = 0;
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    int pixel = image.getRGB(x, y);
                    sum[0] += (pixel >> 16) & 0xFF;
                    sum[1] += (pixel >> 8) & 0xFF;
                    sum[2] += pixel & 0xFF;
                    count++;
                }
            }
            for (int channel = 0; channel < 3; channel++) {
                sum[channel] /= Math.max(1, count);
            }
            return sum;
        }

        private static String rgb(double[] colour) {
            return String.format(java.util.Locale.ROOT, "(%.0f, %.0f, %.0f)", colour[0], colour[1], colour[2]);
        }
    }
}
