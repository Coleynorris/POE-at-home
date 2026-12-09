package scenarios;

import Exile.world.Container;
import Exile.world.Decoration;
import Exile.actors.Npc;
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
import scenarios.Spec076TownWaypoint.WaypointScript;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 078-town-look-vs-real-game:
// Give Lioneye's Watch its walls, buildings and torches from the game's town tile.
public final class Spec078TownLookVsRealGame {
    private Spec078TownLookVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("town_look_entrance", () -> new TownLook("entrance"));
        registry.register("town_look_nessa", () -> new TownLook("nessa"));
        registry.register("town_look_tarkleigh", () -> new TownLook("tarkleigh"));
        registry.register("town_look_bestel", () -> new TownLook("bestel"));
        registry.register("town_look_waypoint_stash", () -> new TownLook("waypoint_stash"));
    }

    // Spec 078: one view of Lioneye's Watch beside a frame of the real game (YouTube
    // Vu88XNjYXPQ, cached by the agent loop's video fetch): our shot, then
    // town_look_<view>_compare.png (ours left, the frame right, each 1920 x 1080), the whole-frame
    // average colours, the player's height in both, and for the NPC views where the NPC stands
    // and faces. The entrance view also checks the town's objects, routes, walls and frame times;
    // the last view (waypoint_stash) writes the table of differences.
    static class TownLook extends WaypointScript {
        private static final String FRAMES = "tools/agent-loop/runs/.web-cache/video/Vu88XNjYXPQ/";
        private static final String VIDEO = "Vu88XNjYXPQ";
        // Ours and the frame's player height may differ by at most this share (AC4), and each
        // average colour channel by this much (AC5).
        private static final double HEIGHT_SHARE = 0.20;
        private static final int COLOUR_LIMIT = 25;
        private static final int SETTLE = 60;
        private static final int WALK_UPDATES = 300;
        // A player stopped by a footprint stands this close to its edge at most: his body's
        // radius (12, ZoneScene.BODY_RADIUS) plus the path grid's cell (24, PathFinder).
        private static final int EDGE_GAP = 36;
        // An NPC "stands by" a piece whose footprint centre is at most this far from his feet
        // (about two body heights on screen).
        private static final int NEIGHBOUR_REACH = 300;
        // How far in from P the entrance view stands (pixels).
        private static final int ENTRANCE_STEPS = 300;
        // view; frame file; second of the video; the player's height on the frame at 1920 x 1080
        // (pixels, measured by eye on the 1280 x 720 frame, times 1.5); what the frame shows.
        private static final String[][] VIEWS = {
                {"entrance", "130-250-5/f003.png", "140", "131",
                        "arrival on the beach, the gate's stone pillars and stakes ahead"},
                {"nessa", "130-250-5/f005.png", "150", "142",
                        "Nessa by the chimney fire, the stash on her left, Bestel and the notice board right"},
                {"tarkleigh", "250-420-10/f003.png", "270", "150",
                        "Tarkleigh by a stone gate pillar between two torches"},
                {"bestel", "130-250-5/f016.png", "205", "128",
                        "Bestel in front of the tent, the notice board on his right"},
                {"waypoint_stash", "130-250-5/f004.png", "145", "128",
                        "UNVERIFIED: this build of the game has no waypoint in town; the frame is the plaza"
                                + " from the gate (wall, stakes, torches, stash)"}};
        // Each kind of town piece: the game mesh it was rendered from (AC2).
        private static final String[][] SOURCES = {
                {"wall", "Art/Models/Terrain/Beach/BeachTown_v2/beachtownwall01-04.fmt"},
                {"hut", "Art/Models/Terrain/Beach/BeachTown_v2/v2_hutdoodads01.fmt"},
                {"noticeboard", "Art/Models/Terrain/Beach/BeachTown_v2/v2_noticeboard.fmt"},
                {"letterpoles", "Art/Models/Terrain/Beach/BeachTown_v2/v2_letterpoles.fmt, letterpoles04.fmt"},
                {"chimney", "Art/Models/Terrain/Beach/BeachTown_v2/fireplace01.fmt"},
                {"ruin", "Art/Models/Terrain/Beach/BeachTown_v2/ruin01.fmt"},
                {"bodybag", "Art/Models/Terrain/Beach/BeachTown_v2/bodybag01-03.fmt"},
                {"torch", "Metadata/Terrain/Beach/Town_v2/towntorch2.ao -> skinned mesh"
                        + " encampment_extras_612e10a0.smd (rest pose), texture torch_colour.dds"}};
        // Where each NPC stands and faces on the frame (AC8), read by eye from the frames above:
        // view; id; the piece beside him; what the frame shows; the way he faces; how far he
        // stands from that piece on the frame, in body heights (feet to the piece's foot, over
        // his own height there).
        private static final String[][] NPC_FRAMES = {
                {"nessa", NESSA, "chimney", "by the stone chimney and its fire, the stash on her left; faces the"
                        + " camera", "DOWN", "1.8"},
                {"tarkleigh", TARKLEIGH, "wall", "beside the stone gate pillar, torches either side; faces the"
                        + " camera", "DOWN", "1.5"},
                {"bestel", BESTEL, "hut", "in front of the tent, the notice board on his right; faces the camera",
                        "DOWN", "1.0"}};
        // AC7: what still differs from the real town.
        private static final String[] DIFFERENCES = {
                "1. Whole town | the real walls, tents and huts are one mesh baked into the town tile"
                        + " (tgms/beachencampment_v01_01.tgm), which the extractor can't read; ours are the separate"
                        + " BeachTown_v2 pieces placed by rule along the traced map's edges | the outline of the town"
                        + " is the same, the wall line and tents are not where the real ones are | not fixable",
                "2. Torches | the real flame is a particle effect (encam_torch.pet), with flicker and smoke;"
                        + " ours is the torch mesh with a still drawn glow | a torch that doesn't move | not fixable"
                        + " (no particle system)",
                "3. Shadows | the real torches throw long character and post shadows across the paving; ours"
                        + " throw none | the paving is evenly lit round a torch | left out",
                "4. Camera | the real camera looks down at an angle with perspective, so far things are"
                        + " smaller; ours is the same scale everywhere | the top of the screen looks closer | not"
                        + " fixable (2D game)",
                "5. Stash | the real stash is a pile of crates and barrels by a torch; ours is the chest"
                        + " from spec D10 | another picture for the stash | left out",
                "6. Ground | the real town is paved with flagstones; ours had beach sand | now the game's"
                        + " cobblestone texture (cobblestone_colour_bc1.dds) | fixed",
                "7. Light | the real town is dark with orange pools round its fires; ours was a flat dim"
                        + " blue | darker night light and torch light painted on the ground and objects | fixed",
                "8. Clutter | the real town has crates, barrels, beds, bodies in bags and rope; ours has"
                        + " three body bags (bodybag01-03) by the stash and Tarkleigh's gate, no crates, barrels or"
                        + " beds | an emptier plaza | partly fixed (the town's own crates and barrels are in the"
                        + " baked tile mesh)",
                "9. Waypoint | the build in the videos has no town waypoint | our waypoint stone can't be"
                        + " compared | not fixable (no frame)",
                "10. Tents | the real town's tents behind Nessa and Bestel are about 660 px wide on the frame"
                        + " (440 px at 1280 x 720) and there are several; ours are two v2_hutdoodads01 pieces, 421 px"
                        + " wide | the tents look smaller | not fixable (the big tents are part of the baked tile"
                        + " mesh; v2_hutdoodads01 is drawn at the game's own scale)",
                "11. Town edge | the real town's edge is tall stone walls and cliffs; ours is the BeachTown_v2"
                        + " palisade and stone pieces along every edge of the floor, with the floor's edge drawn"
                        + " ragged | lower walls with small gaps | partly fixed",
                "12. Torch light | the real fires light the paving strongly orange and leave the rest very"
                        + " dark; ours is set from the frames' colours but has no flicker | still light pools |"
                        + " fixed as far as a still light goes"};

        private final String view;
        private final String[] row;
        private ZoneObjects objects;
        private double[] arrival;
        private final java.util.List<Double> walkFrames = new java.util.ArrayList<>();
        private boolean watchFrames;
        private boolean watchSolids;
        private int insideSolid;
        private int watched;

        TownLook(String view) {
            this.view = view;
            String[] found = null;
            for (String[] each : VIEWS) {
                if (each[0].equals(view)) {
                    found = each;
                }
            }
            row = found;
        }

        @Override
        protected String name() {
            return "town_look_" + view;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (watchFrames && game.getCurrentZone() != null) {
                walkFrames.add(game.getLastFrameMillis());
            }
            if (watchSolids && objects != null && player != null) {
                watched++;
                if (objects.isBlocked(player.getFeetX(), player.getFeetY(), 0)) {
                    insideSolid++;
                }
            }
            super.update(game, updatesInZone);
        }

        @Override
        protected void script() {
            boolean entrance = view.equals("entrance");
            if (entrance) {
                then(1, () -> gathering = new java.util.ArrayList<>());
            }
            toTown();
            then(1, () -> {
                objects = ZoneObjects.load(zone.getInstance().getMap());
                arrival = new double[]{player.getFeetX(), player.getFeetY()};
                if (entrance) {
                    noteArrival();
                }
            });
            then(1, () -> {
                switch (view) {
                    // A few steps in from P toward the waypoint, as the frame (a few seconds after
                    // arriving) looks into the town past the gate.
                    case "entrance" -> {
                        double angle = Math.atan2(waypoint.getFootY() - arrival[1], waypoint.getFootX() - arrival[0]);
                        placeNear(arrival[0] + Math.cos(angle) * ENTRANCE_STEPS,
                                arrival[1] + Math.sin(angle) * ENTRANCE_STEPS);
                        note(String.format(java.util.Locale.ROOT, "entrance view: player at (%.0f, %.0f), %.0f px"
                                        + " from P", player.getFeetX(), player.getFeetY(),
                                Math.hypot(player.getFeetX() - arrival[0], player.getFeetY() - arrival[1])));
                    }
                    case "nessa" -> standFrom(npc(NESSA), 250);
                    case "tarkleigh" -> standFrom(npc(TARKLEIGH), 250);
                    // Further left, so Tarkleigh (690 px right of Bestel) and his label are wholly
                    // off the screen rather than cut by its edge.
                    case "bestel" -> standFrom(npc(BESTEL), 360);
                    default -> standInSightOfWaypoint();
                }
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            then(SETTLE, () -> {
            });
            // After the area's name banner has faded: it would lie over the NPCs' name labels.
            thenWhen(() -> !zone.getAreaBanner().isVisible(), 1, () -> {
                FrameCapture.request(name());
                noteKindsOnScreen();
            });
            thenWhen(() -> shot().exists(), 5, this::compare);
            if (entrance) {
                then(1, this::noteObjects);
                then(1, this::noteRoutes);
                walkToWaypoint();
                hutWall();
            }
            if (view.equals("waypoint_stash")) {
                then(1, () -> {
                    for (String line : DIFFERENCES) {
                        note("AC7 " + line);
                    }
                });
            }
            then(1, () -> game.stop());
        }

        // The player 250-400 px from the waypoint, left or right first, on open ground from where
        // the ring's edge can be reached, and not standing behind a wall piece (one drawn in front
        // of him would hide him in the shot).
        private void standInSightOfWaypoint() {
            for (int distance = 250; distance <= 400; distance += 50) {
                for (int turn = 0; turn <= 90; turn += 10) {
                    for (double degrees : new double[]{180 + turn, 180 - turn, turn, 360 - turn}) {
                        double x = waypoint.getFootX() + Math.cos(Math.toRadians(degrees)) * distance;
                        double y = waypoint.getFootY() + Math.sin(Math.toRadians(degrees)) * distance;
                        double[] edge = edgeToward(x, y);
                        if (zone.isOpenGround(x, y) && zone.routeShortfall(x, y, edge[0], edge[1]) <= 40
                                && !hiddenAt(x, y)) {
                            placePlayer(x, y);
                            note(String.format(java.util.Locale.ROOT, "player put at (%.0f, %.0f), %.0f px from the"
                                    + " waypoint's mark, not behind any piece", x, y, markDistance()));
                            return;
                        }
                    }
                }
            }
            standFromWaypoint(250);
        }

        // True if a solid piece drawn in front of a body standing at (x, y) covers it.
        private boolean hiddenAt(double x, double y) {
            for (Decoration decoration : objects.all()) {
                if (decoration.isFlat() || decoration.getDepth() <= y) {
                    continue;
                }
                if (x + 30 > decoration.getX() && x - 30 < decoration.getX() + decoration.getWidth()
                        && y > decoration.getY() && y - 125 < decoration.getY() + decoration.getHeight()) {
                    return true;
                }
            }
            return false;
        }

        // AC1: the kinds of town pieces whose picture lies at least partly on the screen.
        private void noteKindsOnScreen() {
            Engine.Camera camera = zone.getCamera();
            java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
            for (Decoration decoration : objects.visibleTo(camera)) {
                int left = camera.toScreenX(decoration.getX());
                int top = camera.toScreenY(decoration.getY());
                if (left < Engine.Config.GAME_WIDTH && top < Engine.Config.GAME_HEIGHT
                        && left + decoration.getWidth() > 0 && top + decoration.getHeight() > 0) {
                    kinds.merge(decoration.getKind(), 1, Integer::sum);
                }
            }
            note("AC1 " + name() + ".png: pieces on the screen by kind " + kinds + " (" + kinds.size() + " kinds, at"
                    + " least 3 = " + (kinds.size() >= 3) + ")");
        }

        private java.io.File shot() {
            return new java.io.File(System.getProperty("capture.dir", "."), name() + ".png");
        }

        private void noteArrival() {
            java.util.List<Double> frames = gathering;
            gathering = null;
            double slowest = 0;
            int at = -1;
            for (int i = 0; i < frames.size(); i++) {
                if (frames.get(i) > slowest) {
                    slowest = frames.get(i);
                    at = i;
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC10 arrival: %d updates from travelTo to %d in town, slowest"
                    + " update %.2f ms (index %d); %s", frames.size(), 30, slowest, at,
                    frameTimeSummary("arrival", frames)));
            note(String.format(java.util.Locale.ROOT, "arrival at (%.0f, %.0f)", arrival[0], arrival[1]));
        }

        // Ours beside the frame, the colours and heights compared (AC4, AC5, AC6), and the NPC (AC8).
        private void compare() {
            boolean verified = !row[4].startsWith("UNVERIFIED");
            try {
                java.awt.image.BufferedImage ours = javax.imageio.ImageIO.read(shot());
                java.awt.image.BufferedImage frame = javax.imageio.ImageIO.read(new java.io.File(FRAMES + row[1]));
                int width = Engine.Config.GAME_WIDTH;
                int height = Engine.Config.GAME_HEIGHT;
                java.awt.image.BufferedImage both = new java.awt.image.BufferedImage(width * 2, height,
                        java.awt.image.BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D graphics = both.createGraphics();
                graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                        java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                graphics.drawImage(ours, 0, 0, width, height, null);
                graphics.drawImage(frame, width, 0, width, height, null);
                int seconds = Integer.parseInt(row[2]);
                String time = seconds / 60 + ":" + String.format("%02d", seconds % 60);
                caption(graphics, 0, "OURS: " + name() + " (Lioneye's Watch)");
                caption(graphics, width, "REAL GAME: YouTube " + VIDEO + " at " + seconds + " s (" + time + ")"
                        + (verified ? "" : "  UNVERIFIED: no frame of the town waypoint"));
                graphics.dispose();
                FrameCapture.save(name() + "_compare", both);
                note("AC6 " + name() + "_compare.png: ours left (" + ours.getWidth() + " x " + ours.getHeight()
                        + "), frame right (" + frame.getWidth() + " x " + frame.getHeight() + " scaled to " + width
                        + " x " + height + "); frame = video " + VIDEO + " at " + seconds + " s (" + time + "), file "
                        + row[1] + ": " + row[4]);
                double[] ourColour = average(ours);
                double[] frameColour = average(frame);
                double worst = 0;
                for (int channel = 0; channel < 3; channel++) {
                    worst = Math.max(worst, Math.abs(ourColour[channel] - frameColour[channel]));
                }
                note(String.format(java.util.Locale.ROOT, "AC5 %s whole-frame average RGB ours (%.1f, %.1f, %.1f),"
                                + " frame (%.1f, %.1f, %.1f), largest channel difference %.1f: %s", view,
                        ourColour[0], ourColour[1], ourColour[2], frameColour[0], frameColour[1], frameColour[2], worst,
                        verified ? "under " + COLOUR_LIMIT + " = " + (worst <= COLOUR_LIMIT) : "UNVERIFIED, not checked"));
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
            int ourHeight = playerDrawnHeight();
            int frameHeight = Integer.parseInt(row[3]);
            double share = Math.abs(ourHeight - frameHeight) / (double) frameHeight;
            note(String.format(java.util.Locale.ROOT, "AC4 %s player height ours %d px (drawn rows), frame %d px"
                            + " (by eye, 1280x720 x 1.5): difference %.0f %%, within %.0f %% = %b%s", view, ourHeight,
                    frameHeight, share * 100, HEIGHT_SHARE * 100, share <= HEIGHT_SHARE,
                    verified ? "" : " (UNVERIFIED view)"));
            if (view.equals("nessa") || view.equals("bestel")) {
                for (Decoration decoration : objects.all()) {
                    if (decoration.getKind().equals("hut")) {
                        note("AC4 (reviewers only) hut width ours " + decoration.getWidth() + " px (v2_hutdoodads01),"
                                + " frame's tent about 660 px (440 px on the 1280 x 720 frame, by eye)");
                        break;
                    }
                }
            }
            for (String[] person : NPC_FRAMES) {
                if (person[0].equals(view)) {
                    noteNpc(person);
                }
            }
        }

        private static void caption(java.awt.Graphics2D graphics, int left, String text) {
            graphics.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 30));
            int width = graphics.getFontMetrics().stringWidth(text) + 30;
            graphics.setColor(new java.awt.Color(0, 0, 0, 190));
            graphics.fillRect(left + 10, 10, width, 48);
            graphics.setColor(java.awt.Color.WHITE);
            graphics.drawString(text, left + 25, 44);
        }

        private static double[] average(java.awt.image.BufferedImage image) {
            double[] sum = new double[3];
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int rgb = image.getRGB(x, y);
                    sum[0] += (rgb >> 16) & 255;
                    sum[1] += (rgb >> 8) & 255;
                    sum[2] += rgb & 255;
                }
            }
            double count = (double) image.getWidth() * image.getHeight();
            return new double[]{sum[0] / count, sum[1] / count, sum[2] / count};
        }

        // The player's height as drawn now: rows with a solid pixel (alpha over 40), first to last.
        private int playerDrawnHeight() {
            return drawnHeight(player::draw, player.getFeetX(), player.getFeetY());
        }

        // A figure drawn alone on a see-through image: rows with a solid pixel, first to last.
        private static int drawnHeight(java.util.function.Consumer<Engine.Canvas> draw, double feetX, double feetY) {
            java.awt.image.BufferedImage alone = new java.awt.image.BufferedImage(400, 400,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = alone.createGraphics();
            graphics.translate(200 - feetX, 320 - feetY);
            draw.accept(new Engine.Canvas(graphics));
            graphics.dispose();
            int first = -1;
            int last = -1;
            for (int y = 0; y < alone.getHeight(); y++) {
                for (int x = 0; x < alone.getWidth(); x++) {
                    if ((alone.getRGB(x, y) >>> 24) > 40) {
                        first = first < 0 ? y : first;
                        last = y;
                        break;
                    }
                }
            }
            return first < 0 ? 0 : last - first + 1;
        }

        // AC8: the object nearest the NPC and its facing, against the frame.
        private void noteNpc(String[] person) {
            Npc npc = npc(person[1]);
            Decoration nearest = null;
            double best = Double.MAX_VALUE;
            // The nearest piece of the kind the frame shows beside the NPC.
            double expected = Double.MAX_VALUE;
            for (Decoration decoration : objects.all()) {
                if (decoration.getKind().equals("torch")) {
                    continue;
                }
                int[] foot = decoration.getFootprint();
                double distance = Math.hypot(foot[0] - npc.getFeetX(), foot[1] - npc.getFeetY());
                if (distance < best) {
                    best = distance;
                    nearest = decoration;
                }
                if (decoration.getKind().equals(person[2])) {
                    expected = Math.min(expected, distance);
                }
            }
            double[] mark = mark(zone.getInstance().getMap(), "npc." + person[0]);
            double moved = Math.hypot(mark[0] - npc.getFeetX(), mark[1] - npc.getFeetY());
            Engine.Facing facing = npc.getFacing();
            Engine.Facing frameFacing = Engine.Facing.valueOf(person[4]);
            // His own height in ours (feet to head), to put the distance in body heights as on the frame.
            double body = npc.getHeadHeight();
            note(String.format(java.util.Locale.ROOT, "AC8 %s: ours stands at (%.0f, %.0f), nearest object %s"
                            + " (footprint %.0f px away); our nearest %s (the frame's neighbour kind) %.0f px away ="
                            + " %.1f body heights (his height %.0f px, Npc.getHeadHeight), on the frame about %s body heights (by"
                            + " eye); ours faces %s (Npc.getFacing, the row of his sheet drawn), the frame %s; frame:"
                            + " %s; neighbour within %d px = %b, facing matches = %b; moved=%b (%.0f px from the map's"
                            + " mark): %s", npc.getName(), npc.getFeetX(), npc.getFeetY(),
                    nearest == null ? "none" : nearest.getKind(), best, person[2], expected, expected / body, body,
                    person[5], facing, frameFacing, person[3], NEIGHBOUR_REACH, expected <= NEIGHBOUR_REACH,
                    facing == frameFacing, moved > 0, moved,
                    moved > 0 ? "moved off a footprint onto open ground"
                            : "the mark (map overlay, Z01) already has the frame's neighbour beside it, so it stays"));
        }

        // AC1, AC2: the town's pieces by kind, their sprite files and where they come from.
        private void noteObjects() {
            java.util.Map<String, java.util.Set<String>> files = new java.util.TreeMap<>();
            for (String line : GameFiles.readLines("maps/" + zone.getInstance().getMap().getName() + ".objects")) {
                if (!line.isBlank() && !line.startsWith("#")) {
                    String sprite = line.split(";")[0];
                    files.computeIfAbsent(ZoneObjects.kindOf(sprite), k -> new java.util.TreeSet<>())
                            .add("resources/poe/doodads/town/" + sprite + ".png");
                }
            }
            note("AC1 objects in the town by kind " + objects.getCountsByKind() + " (" + objects.getCount()
                    + " in all, " + objects.getCountsByKind().size() + " kinds)");
            for (java.util.Map.Entry<String, java.util.Set<String>> kind : files.entrySet()) {
                note("AC1 " + kind.getKey() + " sprite files: " + kind.getValue());
            }
            for (String[] source : SOURCES) {
                note("AC2 " + source[0] + ": mesh " + source[1] + "; position by hand (TownLookPlacer's rules on"
                        + " the traced map), not from the tile");
            }
            note("AC2 not exported: the town tile's own walls, tents and huts (baked into"
                    + " tgms/beachencampment_v01_01.tgm, a format the extractor can't read); the tile's fire sub-meshes"
                    + " Fire1-Fire11 (their .fmt files are empty, 47 bytes); the torch flame (a particle effect,"
                    + " Metadata/Particles/enviro_effects/torches/encam_torch.pet); bodybag04-06 left out (three are"
                    + " enough clutter for the plaza's size)");
        }

        // AC3: the game's own route search from the arrival point to each place.
        private void noteRoutes() {
            ZoneMap map = zone.getInstance().getMap();
            double[] edge = edgeToward(arrival[0], arrival[1]);
            java.util.List<Object[]> targets = new java.util.ArrayList<>();
            for (String person : new String[]{"nessa", "bestel", "tarkleigh"}) {
                Npc npc = npc(person.equals("nessa") ? NESSA : person.equals("bestel") ? BESTEL : TARKLEIGH);
                targets.add(new Object[]{person, npc.getFeetX(), npc.getFeetY(), (double) ZoneScene.TALK_RANGE});
            }
            targets.add(new Object[]{"waypoint", edge[0], edge[1], 40.0});
            Container stash = zone.getStashChest();
            double[] stashMark = mark(map, "stash");
            targets.add(new Object[]{"stash", stash == null ? stashMark[0] : stash.getFootX(),
                    stash == null ? stashMark[1] : stash.getFootY(), (double) ZoneScene.TALK_RANGE});
            for (ZoneMap.Exit each : map.getExits()) {
                targets.add(new Object[]{"exit " + each.getTarget(), each.getCentreX(), each.getCentreY(), 64.0});
            }
            for (Object[] target : targets) {
                double shortfall = zone.routeShortfall(arrival[0], arrival[1], (double) target[1], (double) target[2]);
                note(String.format(java.util.Locale.ROOT, "AC3 path from P to %s = %b (route ends %.0f px from"
                                + " (%.0f, %.0f), allowed %.0f; ZoneScene.routeShortfall, the click's path search)",
                        target[0], shortfall <= (double) target[3], shortfall, (double) target[1], (double) target[2],
                        (double) target[3]));
            }
        }

        // AC3, AC10: click-walk from P to the waypoint's edge, frame times and solids watched.
        private void walkToWaypoint() {
            double[][] aim = new double[1][];
            // Each step's wait runs after it: start (150), shot (150), then the 300 counted.
            then(WALK_UPDATES / 2, () -> {
                placePlayer(arrival[0], arrival[1]);
                // The ring's edge point nearest P's side where the body fits and the route ends
                // (the edge straight toward P can lie on rock): turning from P's direction in
                // 10 degree steps, either way.
                double toward = Math.toDegrees(Math.atan2(arrival[1] - waypoint.getFootY(),
                        arrival[0] - waypoint.getFootX()));
                int turned = 0;
                for (int turn = 0; turn <= 180 && aim[0] == null; turn += 10) {
                    for (int side : new int[]{1, -1}) {
                        double degrees = toward + turn * side;
                        double[] edge = edgeToward(waypoint.getFootX() + Math.cos(Math.toRadians(degrees)) * 1000,
                                waypoint.getFootY() + Math.sin(Math.toRadians(degrees)) * 1000);
                        if (aim[0] == null && zone.isOpenGround(edge[0], edge[1])
                                && zone.routeShortfall(arrival[0], arrival[1], edge[0], edge[1]) == 0) {
                            aim[0] = edge;
                            turned = turn * side;
                        }
                    }
                }
                note(String.format(java.util.Locale.ROOT, "AC3 aimed point: the ring's edge %d degrees from the line"
                        + " to P, the nearest where the body fits, (%.0f, %.0f)", turned, aim[0][0], aim[0][1]));
                zone.walkTo(aim[0][0], aim[0][1]);
                walkFrames.clear();
                watchFrames = true;
                watchSolids = true;
                insideSolid = 0;
                watched = 0;
            });
            then(WALK_UPDATES / 2, () -> FrameCapture.request(name() + "_walk"));
            then(1, () -> {
                watchFrames = false;
                double average = walkFrames.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                double slowest = walkFrames.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                note(String.format(java.util.Locale.ROOT, "AC10 %d updates walking from P to the waypoint: average"
                                + " %.2f ms under 16.7 = %b, slowest %.2f ms under 50 = %b; %s", walkFrames.size(),
                        average, average < 16.7, slowest, slowest < 50, frameTimeSummary("walk", walkFrames)));
            });
            thenWhen(() -> zone.getWalkTarget() == null, 10, () -> {
                watchSolids = false;
                double off = Math.hypot(player.getFeetX() - aim[0][0], player.getFeetY() - aim[0][1]);
                note(String.format(java.util.Locale.ROOT, "AC3 click-walk from P to the waypoint's edge (%.0f, %.0f):"
                                + " ends at (%.0f, %.0f), %.1f px from the aimed point, within 12 = %b; feet inside a"
                                + " solid footprint on %d of %d updates", aim[0][0], aim[0][1], player.getFeetX(),
                        player.getFeetY(), off, off <= 12, insideSolid, watched));
            });
        }

        // AC3: a click aimed into the hut's footprint stops at its edge; the feet never get inside.
        private void hutWall() {
            int[][] hut = new int[1][];
            then(WALK_UPDATES / 2, () -> {
                for (Decoration decoration : objects.all()) {
                    if (decoration.getKind().equals("hut")) {
                        hut[0] = decoration.getFootprint();
                    }
                }
                placeNear(hut[0][0], hut[0][1] + hut[0][3] + 140);
                zone.walkTo(hut[0][0], hut[0][1]);
                watchSolids = true;
                insideSolid = 0;
                watched = 0;
            });
            then(WALK_UPDATES / 2, () -> FrameCapture.request(name() + "_hut_wall"));
            then(1, () -> {
                watchSolids = false;
                int[] f = hut[0];
                double ellipse = Math.hypot((player.getFeetX() - f[0]) / f[2], (player.getFeetY() - f[1]) / f[3]);
                double centre = Math.hypot(player.getFeetX() - f[0], player.getFeetY() - f[1]);
                double gap = centre * (1 - 1 / ellipse);
                note(String.format(java.util.Locale.ROOT, "AC3 click aimed at the hut's footprint centre (%d, %d),"
                                + " radii %d x %d: the player stops at (%.0f, %.0f), %.0f px outside the footprint's edge"
                                + " (stops at the edge, under %d px = %b); feet inside a solid footprint on %d of %d"
                                + " updates (never = %b)", f[0], f[1], f[2], f[3], player.getFeetX(), player.getFeetY(),
                        gap, EDGE_GAP, ellipse >= 1 && gap <= EDGE_GAP, insideSolid,
                        watched, insideSolid == 0));
            });
        }
    }
}
