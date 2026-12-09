package scenarios;

import Exile.world.AreaInstance;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.world.Terrain;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec001MagicRareMonsters.MonsterPacks;
import scenarios.Spec002Minimap.MinimapExplored;
import scenarios.Spec004CooldownClass.CooldownInGame;
import scenarios.Spec006FreeZoneResources.FreeZoneResources;
import scenarios.Spec009MonsterLifeBars.LifeBars;
import scenarios.SpecMisc.ZoneStart;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.percentile;

// The capture scenarios of spec 010-ground-pieces-off-thread:
// New ground pieces are painted on a background thread, so walking does not hitch.
public final class Spec010GroundPiecesOffThread {
    private Spec010GroundPiecesOffThread() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("ground_walk", Spec010GroundPiecesOffThread::olderThenGroundWalk);
    }

    // Walks the whole beach to Hillock's gate with every ground piece forgotten at the
    // start, so each one is painted on the way: frame times, which thread painted, and how
    // long placeholders showed. Then the first part of the same walk with the old painting
    // on the game thread, to compare. Then: the ground filling in after the pieces are
    // forgotten, walking back through the cache, the painter's pieces against the old
    // painting, and a released ground that stops being painted.
    //
    // The whole walk takes about 4000 updates, more than a capture run's 90 s at 60 frames a
    // second, so frames run without the wait for the next sixtieth of a second
    // (FrameCapture.setUnpaced). The player still moves the normal 4.5 px each update, and
    // the frame times (update + draw) don't include the wait; the painter only gets less
    // real time per update than in play, which makes placeholders more likely, not less.
    static class GroundWalk implements CaptureScenario {
        // Frame times are kept from this many updates into a walk.
        private static final int SKIP_FIRST = 5;
        // The walk ends this many way tiles before the exit (the gate would load the town).
        private static final int STOP_BEFORE_EXIT = 18;
        // Safety stop for a walk that gets stuck.
        private static final int GIVE_UP = 7000;
        // The comparison with the old painting covers the first updates of the same walk.
        private static final int SYNC_SEGMENT = 900;
        private static final int LAST_FRAMES = 30;
        // Screen points checked for black, per side.
        private static final int GRID = 20;
        private static final int CAMERA_SHIFT = 600;
        private static final long READY_AFTER_MILLIS = 2000;
        private static final long RELEASE_WAIT_MILLIS = 500;
        // Way tiles per update when going back to the start.
        private static final int BACK_HOP = 4;
        // The ground the zone doesn't draw, for the pixel check and the release check.
        private static final String CHECK_NAME = "ground_walk_check";

        private enum Step { WALK, SYNC_WALK, FILL_IN, BACK, SAME_PIXELS, RELEASE }

        private Step step = Step.WALK;
        private int stepStart;
        private Terrain terrain;
        private java.util.List<java.awt.Point> way;
        private int progress;
        private int stopAt;
        private final java.util.List<Double> frameMillis = new java.util.ArrayList<>();
        private final java.util.List<Integer> placeholdersPerFrame = new java.util.ArrayList<>();
        // Pieces painted so far (either thread), read at the same updates as frameMillis.
        private final java.util.List<Integer> paintedSoFar = new java.util.ArrayList<>();
        // The painter walk's first SYNC_SEGMENT frames, to compare with the old painting.
        private java.util.List<Double> painterSegment = java.util.List.of();
        // Whether Hillock stood in (or just around) the view, at the same updates.
        private final java.util.List<Boolean> bossShown = new java.util.ArrayList<>();
        private int walkUpdates;
        private long walkStartNanos;
        private long[] garbageBefore;
        private int placeholdersBefore;
        // The camera of the frame being drawn, to look at what it showed on the next update.
        private int cameraX;
        private int cameraY;
        private int shotCheckAt = -1;
        private int shotTile;
        private double startX;
        private double startY;
        private long stepStartMillis;
        private boolean readyRequested;
        // Walk back.
        private int backFrames;
        private int backBlack;
        private int backPlaceholderFrames;
        // Pixel check and release check.
        private Terrain check;
        private int[][] chosen;
        private String[] chosenKinds;
        private int paintedAtRelease;
        private int rowsAtRelease;
        private boolean released;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            if (updatesInZone == 1) {
                start(zone, game.getPlayer());
                stepStart = updatesInZone;
                return;
            }
            if (updatesInZone < 1) {
                return;
            }
            // Placeholders drawn by the frame finished since the last update.
            int placeholders = terrain.placeholdersDrawn.get() - placeholdersBefore;
            placeholdersBefore = terrain.placeholdersDrawn.get();
            switch (step) {
                case WALK, SYNC_WALK -> walk(game, zone, updatesInZone, placeholders);
                case FILL_IN -> fillIn(game, zone, updatesInZone - stepStart, placeholders);
                case BACK -> back(game, zone, updatesInZone, placeholders);
                case SAME_PIXELS -> samePixels(game, updatesInZone - stepStart);
                case RELEASE -> release(game, zone, updatesInZone - stepStart);
            }
        }

        private void next(Step next, int updatesInZone) {
            step = next;
            stepStart = updatesInZone;
            stepStartMillis = System.currentTimeMillis();
        }

        private void start(ZoneScene zone, Player player) {
            FrameCapture.allowFrames(20_000);
            FrameCapture.setUnpaced(true);
            AreaInstance instance = zone.getInstance();
            instance.removeMonstersNowIf(monster -> !monster.isUnique());
            for (Monster monster : instance.getMonsters()) {
                monster.setNoticeRange(0);
            }
            way = MinimapExplored.wayToExit(instance.getMap(), player.getFeetX(), player.getFeetY());
            stopAt = Math.max(0, way.size() - 1 - STOP_BEFORE_EXIT);
            startX = player.getFeetX();
            startY = player.getFeetY();
            terrain = Terrain.load(instance.getMap());
            shotTile = chooseShotTile(instance.getMap());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "ground_walk: way to Hillock's gate %d tiles from the spawn %.0f,%.0f (MinimapExplored.wayToExit; "
                            + "the walk stops %d tiles before the exit), monsters cleared but the boss, player speed "
                            + "%.1f px per update, frames run without waiting (capture only), %d processors",
                    way.size(), startX, startY, STOP_BEFORE_EXIT, player.getSpeed(),
                    Runtime.getRuntime().availableProcessors()));
            beginWalk(zone, player);
        }

        // From the spawn, as if the zone were entered for the first time: nothing stored, then
        // the loading screen's pieces only, and the counters start at 0.
        private void beginWalk(ZoneScene zone, Player player) {
            player.placeAt(startX, startY);
            // The frame drawn after this update already looks at the start.
            zone.getCamera().centerOn(startX, startY);
            progress = 0;
            walkUpdates = 0;
            frameMillis.clear();
            placeholdersPerFrame.clear();
            paintedSoFar.clear();
            bossShown.clear();
            terrain.clearPieces();
            int emptied = terrain.storedCount();
            terrain.prepareAround(startX, startY);
            FrameCapture.note("ground_walk: " + (Terrain.paintOnCallingThread ? "old synchronous painting" : "painter thread")
                    + " walk begins at the spawn: stored pieces after forgetting = " + emptied
                    + ", after the loading-screen paint = " + terrain.storedCount() + " (not counted)");
            terrain.paintedByPainter.set(0);
            terrain.paintedOnCallingThread.set(0);
            terrain.placeholdersDrawn.set(0);
            placeholdersBefore = 0;
            garbageBefore = garbageCollection();
            walkStartNanos = System.nanoTime();
        }

        // Garbage collections so far: {count, milliseconds}.
        private static long[] garbageCollection() {
            long[] total = new long[2];
            for (java.lang.management.GarbageCollectorMXBean collector
                    : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) {
                total[0] += Math.max(0, collector.getCollectionCount());
                total[1] += Math.max(0, collector.getCollectionTime());
            }
            return total;
        }

        private String garbageDuringWalk() {
            long[] now = garbageCollection();
            return "garbage collections during the walk: " + (now[0] - garbageBefore[0]) + ", "
                    + (now[1] - garbageBefore[1]) + " ms in total";
        }

        private void walk(ExileGame game, ZoneScene zone, int updatesInZone, int placeholders) {
            Player player = game.getPlayer();
            walkUpdates++;
            placeholdersPerFrame.add(placeholders);
            if (walkUpdates > SKIP_FIRST) {
                frameMillis.add(game.getLastFrameMillis());
                paintedSoFar.add(terrain.paintedByPainter.get() + terrain.paintedOnCallingThread.get());
                bossShown.add(bossOnScreen(zone));
            }
            if (updatesInZone == shotCheckAt) {
                noteShot(placeholders);
            }
            progress = MinimapExplored.followWay(zone, player, way, progress);
            if (step == Step.WALK) {
                if (shotCheckAt < 0 && progress >= shotTile) {
                    FrameCapture.request("ground_walk");
                    cameraX = zone.getCamera().getX();
                    cameraY = zone.getCamera().getY();
                    shotCheckAt = updatesInZone + 1;
                    int[] grounds = groundPoints(cameraX, cameraY);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "ground_walk: shot while walking, walk update %d (way tile %d of %d, %d tiles from half way "
                                    + "%d: the tile nearest half way whose view has sand, rock and water), player at "
                                    + "%.0f,%.0f; points of a %dx%d screen grid that are sand %d, rock %d, water %d",
                            walkUpdates, progress, stopAt, Math.abs(progress - stopAt / 2), stopAt / 2,
                            player.getFeetX(), player.getFeetY(), GRID, GRID, grounds[0], grounds[1], grounds[2]));
                }
                if (progress >= stopAt || walkUpdates >= GIVE_UP) {
                    zone.walkTo(player.getFeetX(), player.getFeetY());
                    noteWalk(player);
                    noteSavedShot();
                    next(Step.BACK, updatesInZone);
                }
            } else if (walkUpdates >= SYNC_SEGMENT) {
                zone.walkTo(player.getFeetX(), player.getFeetY());
                noteSynchronousWalk(player);
                Terrain.paintOnCallingThread = false;
                next(Step.FILL_IN, updatesInZone);
            }
        }

        // What the shot's frame showed: placeholders, and black where the ground is sand or water.
        private void noteShot(int placeholders) {
            int[] drawn = blackOnSandAndWater(cameraX, cameraY);
            FrameCapture.note("ground_walk: placeholder pieces drawn in the shot's frame = " + placeholders
                    + "; queue " + terrain.queueLength());
            FrameCapture.note("ground_walk: black pixels in the last shot = " + drawn[0] + " (colours the ground was "
                    + "drawn with, " + drawn[1] + " points of a " + GRID + "x" + GRID + " screen grid on sand and water)");
        }

        // The same grid read from the saved ground_walk.png. Done after the walk, so reading the
        // file doesn't count in a walk frame.
        private void noteSavedShot() {
            java.io.File file = new java.io.File(System.getProperty("capture.dir"), "ground_walk.png");
            try {
                java.awt.image.BufferedImage picture = javax.imageio.ImageIO.read(file);
                int[] saved = pureBlackInPicture(picture, cameraX, cameraY);
                FrameCapture.note("ground_walk.png: pure black (0x000000) pixels = " + saved[0] + " (" + saved[1]
                        + " points of the same grid on sand and water, read from the saved picture, HUD areas left out)");
            } catch (java.io.IOException | RuntimeException e) {
                FrameCapture.note("ground_walk.png: could not read the saved picture: " + e);
            }
        }

        // Pure black points of the same grid in the saved picture, on sand and water, away from
        // the HUD (help text at the top, minimap and zone plate top right, globes and bars at
        // the bottom), which has black of its own: {black, checked}.
        private int[] pureBlackInPicture(java.awt.image.BufferedImage picture, int x, int y) {
            int black = 0;
            int checked = 0;
            for (int row = 0; row < GRID; row++) {
                for (int column = 0; column < GRID; column++) {
                    int screenX = (int) ((column + 0.5) * Engine.Config.GAME_WIDTH / GRID);
                    int screenY = (int) ((row + 0.5) * Engine.Config.GAME_HEIGHT / GRID);
                    boolean hud = screenY < 140 || screenY > 840 || (screenX > 1440 && screenY < 380);
                    if (hud || terrain.sharesAt(x + screenX, y + screenY)[1] > 0.5) {
                        continue;
                    }
                    checked++;
                    if ((picture.getRGB(screenX, screenY) & 0xFFFFFF) == 0) {
                        black++;
                    }
                }
            }
            return new int[]{black, checked};
        }

        private void noteSynchronousWalk(Player player) {
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "ground_walk (old synchronous painting, test switch on): first %d updates of the same walk, ended at "
                            + "way tile %d, player at %.0f,%.0f, %.1f s",
                    walkUpdates, progress, player.getFeetX(), player.getFeetY(),
                    (System.nanoTime() - walkStartNanos) / 1e9));
            FrameCapture.note(frameTimeSummary("ground_walk frame time (update + draw), old synchronous painting, first "
                    + SYNC_SEGMENT + " updates", frameMillis));
            FrameCapture.note(frameTimeSummary("ground_walk frame time (update + draw), painter thread, same first "
                    + SYNC_SEGMENT + " updates", painterSegment));
            noteSplit("old synchronous painting", "a piece was painted on the game thread");
            noteSlowest("old synchronous painting");
            FrameCapture.note(garbageDuringWalk());
            FrameCapture.note("pieces painted on the game thread during the old synchronous walk = "
                    + terrain.paintedOnCallingThread.get() + ", on the worker = " + terrain.paintedByPainter.get());
        }

        // The walk's frames in two groups: those during which a piece was painted (on either
        // thread) and those during which nothing was, so the ground's own cost shows apart from
        // the rest of the frame.
        private void noteSplit(String label, String paintedWhat) {
            java.util.List<Double> painted = new java.util.ArrayList<>();
            java.util.List<Double> nothing = new java.util.ArrayList<>();
            for (int i = 0; i < frameMillis.size(); i++) {
                boolean any = i > 0 && paintedSoFar.get(i) > paintedSoFar.get(i - 1);
                (any ? painted : nothing).add(frameMillis.get(i));
            }
            FrameCapture.note("frame split, " + label + ": " + frameTimeSummary(paintedWhat + " during the frame", painted)
                    + " | " + frameTimeSummary("nothing painted during the frame", nothing));
        }

        // The five slowest frames, with the pieces painted (on any thread) while each ran.
        private void noteSlowest(String label) {
            java.util.List<Integer> order = new java.util.ArrayList<>();
            for (int i = 0; i < frameMillis.size(); i++) {
                order.add(i);
            }
            order.sort((a, b) -> Double.compare(frameMillis.get(b), frameMillis.get(a)));
            StringBuilder line = new StringBuilder("slowest frames, " + label + ":");
            for (int i = 0; i < Math.min(5, order.size()); i++) {
                int index = order.get(i);
                // Both lists are filled at the update after a frame: the difference with the
                // update before is what was painted while that frame ran.
                int painted = index > 0 ? paintedSoFar.get(index) - paintedSoFar.get(index - 1) : 0;
                line.append(String.format(java.util.Locale.ROOT,
                        " %.2f ms (walk update %d, %d pieces painted during it, Hillock in view %b);",
                        frameMillis.get(index), index + SKIP_FIRST + 1, painted, bossShown.get(index)));
            }
            int firstBoss = bossShown.indexOf(true);
            line.append(" Hillock first in view at walk update ")
                    .append(firstBoss < 0 ? "never" : String.valueOf(firstBoss + SKIP_FIRST + 1));
            FrameCapture.note(line.toString());
        }

        // Hillock's feet within the view or 300 px around it (his sprite is that big).
        private static boolean bossOnScreen(ZoneScene zone) {
            int left = zone.getCamera().getX();
            int top = zone.getCamera().getY();
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster.isUnique() && monster.getFeetX() > left - 300
                        && monster.getFeetX() < left + Engine.Config.GAME_WIDTH + 300
                        && monster.getFeetY() > top - 300 && monster.getFeetY() < top + Engine.Config.GAME_HEIGHT + 300) {
                    return true;
                }
            }
            return false;
        }

        private void noteWalk(Player player) {
            double seconds = (System.nanoTime() - walkStartNanos) / 1e9;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "ground_walk: walk ended at way tile %d of %d (reached the gate = %b) after %d updates at the "
                            + "normal speed (%.1f px per update), player at %.0f,%.0f (%.0f px from the start), "
                            + "%.1f s (%.0f updates per second)",
                    progress, stopAt, progress >= stopAt, walkUpdates, player.getSpeed(), player.getFeetX(),
                    player.getFeetY(), Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY), seconds,
                    walkUpdates / Math.max(0.001, seconds)));
            painterSegment = new java.util.ArrayList<>(frameMillis.subList(0,
                    Math.min(frameMillis.size(), SYNC_SEGMENT - SKIP_FIRST)));
            java.util.List<Double> sorted = new java.util.ArrayList<>(frameMillis);
            java.util.Collections.sort(sorted);
            double p95 = percentile(sorted, 95);
            double slowest = sorted.isEmpty() ? 0 : sorted.get(sorted.size() - 1);
            FrameCapture.note(frameTimeSummary("ground_walk frame time (update + draw), painter thread, whole walk",
                    frameMillis));
            // The same p95 over the frames during which no piece was painted: what the rest of
            // the frame costs on this machine, without the ground's work.
            // Frames over 16 ms are counted with those of them during which a piece was stored.
            java.util.List<Double> nothing = new java.util.ArrayList<>();
            int over16 = 0;
            int over16Painting = 0;
            for (int i = 0; i < frameMillis.size(); i++) {
                boolean painted = i > 0 && !paintedSoFar.get(i).equals(paintedSoFar.get(i - 1));
                if (!painted) {
                    nothing.add(frameMillis.get(i));
                }
                if (frameMillis.get(i) > 16) {
                    over16++;
                    over16Painting += painted ? 1 : 0;
                }
            }
            java.util.Collections.sort(nothing);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "ground_walk: p95 within 4 ms = %b (%.2f ms), no frame over 16 ms = %b (slowest %.2f ms); "
                            + "p95 of the frames that painted nothing = %.2f ms (the machine's baseline without the ground); "
                            + "frames over 16 ms = %d, of which a piece was stored during %d",
                    p95 <= 4, p95, slowest <= 16, slowest, percentile(nothing, 95), over16, over16Painting));
            noteSplit("painter thread", "the painter stored a piece");
            noteSlowest("painter thread");
            FrameCapture.note(garbageDuringWalk());
            int onGameThread = terrain.paintedOnCallingThread.get();
            int onWorker = terrain.paintedByPainter.get();
            FrameCapture.note("pieces painted on the game thread during the walk = " + onGameThread);
            FrameCapture.note("pieces painted on the worker = " + onWorker + " (at least 20 = " + (onWorker >= 20) + ")");

            int total = 0;
            int lastFrames = 0;
            int run = 0;
            int longest = 0;
            int framesWithPlaceholders = 0;
            for (int i = 0; i < placeholdersPerFrame.size(); i++) {
                int count = placeholdersPerFrame.get(i);
                total += count;
                if (i >= placeholdersPerFrame.size() - LAST_FRAMES) {
                    lastFrames += count;
                }
                run = count > 0 ? run + 1 : 0;
                longest = Math.max(longest, run);
                framesWithPlaceholders += count > 0 ? 1 : 0;
            }
            FrameCapture.note("placeholder pieces drawn during the walk = " + total + " (in " + framesWithPlaceholders
                    + " of " + placeholdersPerFrame.size() + " frames), in the last " + LAST_FRAMES + " frames = " + lastFrames);
            FrameCapture.note("longest run of frames with a placeholder = " + longest + " frames (under 60 = "
                    + (longest < 60) + "), PIECES_AHEAD_PER_FRAME = " + Terrain.piecesAheadPerFrame());
            FrameCapture.note("stored pieces after the walk = " + terrain.storedCount() + " (MAX_PIECES "
                    + Terrain.maxPieces() + ", within = " + (terrain.storedCount() <= Terrain.maxPieces()) + ")");
        }

        // The camera 600 px west of the player over a forgotten ground: the first frame shows
        // placeholders, the frame 2 s later (real time) the painted ground.
        private void fillIn(ExileGame game, ZoneScene zone, int updates, int placeholders) {
            Player player = game.getPlayer();
            if (updates == 1) {
                terrain.clearPieces();
                FrameCapture.request("ground_walk_start");
                stepStartMillis = System.currentTimeMillis();
            }
            zone.getCamera().centerOn(player.getFeetX() - CAMERA_SHIFT, player.getFeetY());
            long waited = System.currentTimeMillis() - stepStartMillis;
            if (updates == 2) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "ground_walk_start: camera centre %d px west of the player (asked %d), %d pieces on screen, "
                                + "placeholders drawn in the first frame after the pieces were forgotten = %d, queue now %d",
                        Math.round(player.getFeetX()) - (zone.getCamera().getX() + Engine.Config.GAME_WIDTH / 2),
                        CAMERA_SHIFT, piecesOnScreen(zone), placeholders, terrain.queueLength()));
            } else if (updates > 2 && !readyRequested && waited >= READY_AFTER_MILLIS) {
                FrameCapture.request("ground_walk_ready");
                readyRequested = true;
                FrameCapture.note("ground_walk_ready: shot " + waited + " ms after ground_walk_start (" + updates
                        + " updates later)");
            } else if (readyRequested) {
                FrameCapture.note("ground_walk_ready: placeholders left = " + placeholders
                        + ", queue " + terrain.queueLength() + ", stored pieces " + terrain.storedCount());
                notePlaceholderBrightness(zone);
                next(Step.SAME_PIXELS, stepStart + updates);
            }
        }

        // Each flat placeholder square of ground_walk_start.png against the same square once
        // painted in ground_walk_ready.png (same camera): mean colour of a 64x64 patch in the
        // middle of every whole piece on screen away from the HUD.
        private void notePlaceholderBrightness(ZoneScene zone) {
            java.io.File folder = new java.io.File(System.getProperty("capture.dir"));
            try {
                java.awt.image.BufferedImage start = javax.imageio.ImageIO.read(new java.io.File(folder, "ground_walk_start.png"));
                java.awt.image.BufferedImage ready = javax.imageio.ImageIO.read(new java.io.File(folder, "ground_walk_ready.png"));
                int size = Terrain.pieceSize();
                int cameraLeft = zone.getCamera().getX();
                int cameraTop = zone.getCamera().getY();
                int patches = 0;
                double total = 0;
                double worst = 0;
                String worstAt = "";
                for (int top = -(cameraTop % size); top + size <= Engine.Config.GAME_HEIGHT; top += size) {
                    for (int left = -(cameraLeft % size); left + size <= Engine.Config.GAME_WIDTH; left += size) {
                        int x = left + size / 2 - 32;
                        int y = top + size / 2 - 32;
                        boolean hud = y < 140 || y + 64 > 840 || (x + 64 > 1440 && y < 380);
                        if (left < 0 || top < 0 || hud) {
                            continue;
                        }
                        double[] flat = patchMean(start, x, y);
                        double[] painted = patchMean(ready, x, y);
                        double difference = 0;
                        for (int channel = 0; channel < 3; channel++) {
                            difference = Math.max(difference, Math.abs(flat[channel] - painted[channel]));
                        }
                        patches++;
                        total += difference;
                        if (difference >= worst) {
                            worst = difference;
                            worstAt = String.format(java.util.Locale.ROOT, "screen %d,%d: flat (%.0f,%.0f,%.0f) vs "
                                            + "painted (%.0f,%.0f,%.0f)", x, y, flat[0], flat[1], flat[2],
                                    painted[0], painted[1], painted[2]);
                        }
                    }
                }
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "placeholder brightness: %d whole pieces compared (64x64 patch in each, ground_walk_start.png "
                                + "vs ground_walk_ready.png), largest channel difference %.1f levels on average, "
                                + "%.1f at most (%s); within 5 levels on average = %b",
                        patches, total / Math.max(1, patches), worst, worstAt, total / Math.max(1, patches) <= 5));
            } catch (java.io.IOException | RuntimeException e) {
                FrameCapture.note("placeholder brightness: could not read the shots: " + e);
            }
        }

        private static double[] patchMean(java.awt.image.BufferedImage picture, int x, int y) {
            double[] sum = new double[3];
            for (int dy = 0; dy < 64; dy++) {
                for (int dx = 0; dx < 64; dx++) {
                    int rgb = picture.getRGB(x + dx, y + dy);
                    sum[0] += (rgb >> 16) & 0xFF;
                    sum[1] += (rgb >> 8) & 0xFF;
                    sum[2] += rgb & 0xFF;
                }
            }
            for (int channel = 0; channel < 3; channel++) {
                sum[channel] /= 64 * 64;
            }
            return sum;
        }

        private int piecesOnScreen(ZoneScene zone) {
            int size = Terrain.pieceSize();
            int x = zone.getCamera().getX();
            int y = zone.getCamera().getY();
            int columns = (x + Engine.Config.GAME_WIDTH) / size - x / size + 1;
            int rows = (y + Engine.Config.GAME_HEIGHT) / size - y / size + 1;
            return columns * rows;
        }

        // Back to the start along the same way, a little faster than walking, looking at
        // every frame for black ground.
        private void back(ExileGame game, ZoneScene zone, int updatesInZone, int placeholders) {
            Player player = game.getPlayer();
            if (updatesInZone > stepStart + 1) {
                backFrames++;
                backBlack += blackOnSandAndWater(cameraX, cameraY)[0];
                backPlaceholderFrames += placeholders > 0 ? 1 : 0;
            }
            if (progress > 0) {
                progress = Math.max(0, progress - BACK_HOP);
                int tileSize = zone.getInstance().getMap().getTileSize();
                java.awt.Point tile = way.get(progress);
                player.placeAt((tile.x + 0.5) * tileSize, (tile.y + 0.5) * tileSize);
                zone.walkTo(player.getFeetX(), player.getFeetY());
                zone.getCamera().centerOn(player.getFeetX(), player.getFeetY());
                cameraX = zone.getCamera().getX();
                cameraY = zone.getCamera().getY();
            } else {
                FrameCapture.note("walk back from the gate to the start (" + BACK_HOP + " way tiles per update): " + backFrames
                        + " frames, black pixels seen = " + backBlack + " (" + GRID + "x" + GRID
                        + " grid on sand and water, every frame), frames with a placeholder = " + backPlaceholderFrames
                        + ", stored pieces " + terrain.storedCount() + " (MAX_PIECES " + Terrain.maxPieces() + ")");
                // The first part of the same walk again, with the old painting.
                Terrain.paintOnCallingThread = true;
                beginWalk(zone, player);
                next(Step.SYNC_WALK, updatesInZone);
            }
        }

        // The way tile nearest half way whose view (camera on it, as the zone puts it) shows
        // sand, rock and water, or half way itself if none does.
        private int chooseShotTile(ZoneMap map) {
            int best = stopAt / 2;
            int bestDistance = Integer.MAX_VALUE;
            for (int i = 0; i <= stopAt; i++) {
                int[] view = viewAt(map, i);
                int distance = Math.abs(i - stopAt / 2);
                if (distance < bestDistance && showsAllGrounds(view[0], view[1])) {
                    best = i;
                    bestDistance = distance;
                }
            }
            // Why the shot is not at half way: what the views there show.
            StringBuilder line = new StringBuilder("ground_walk: views around half way (way tile: sand/rock/water "
                    + "points of the " + GRID + "x" + GRID + " grid; the shot needs " + MIN_POINTS[0] + "/" + MIN_POINTS[1]
                    + "/" + MIN_POINTS[2] + "; chosen "
                    + best + ", " + Math.abs(best - stopAt / 2) + " tiles from half way " + stopAt / 2 + "):");
            for (int i = Math.max(0, stopAt / 2 - 60); i <= Math.min(stopAt, stopAt / 2 + 60); i += 10) {
                int[] view = viewAt(map, i);
                int[] seen = groundPoints(view[0], view[1]);
                line.append(' ').append(i).append(": ").append(seen[0]).append('/').append(seen[1])
                        .append('/').append(seen[2]).append(';');
            }
            FrameCapture.note(line.toString());
            return best;
        }

        // The camera's top left corner when the player stands on way tile i (clamped to the map).
        private int[] viewAt(ZoneMap map, int i) {
            int tileSize = map.getTileSize();
            double x = (way.get(i).x + 0.5) * tileSize;
            double y = (way.get(i).y + 0.5) * tileSize;
            int left = (int) Math.max(0, Math.min(Math.round(x) - Engine.Config.GAME_WIDTH / 2,
                    map.getWorldWidth() - Engine.Config.GAME_WIDTH));
            int top = (int) Math.max(0, Math.min(Math.round(y) - Engine.Config.GAME_HEIGHT / 2,
                    map.getWorldHeight() - Engine.Config.GAME_HEIGHT));
            return new int[]{left, top};
        }

        // Points of a screen grid with this camera that must be sand, rock and water. The
        // middle of the beach shows only a thin rock edge, so a few rock points are enough;
        // the sea needs more, or it only shows in a corner behind the HUD.
        private static final int[] MIN_POINTS = {10, 3, 10};

        private boolean showsAllGrounds(int x, int y) {
            int[] seen = groundPoints(x, y);
            return seen[0] >= MIN_POINTS[0] && seen[1] >= MIN_POINTS[1] && seen[2] >= MIN_POINTS[2];
        }

        // Points of a screen grid with this camera that are mostly sand, rock and water.
        private int[] groundPoints(int x, int y) {
            int[] seen = new int[3];
            for (int row = 0; row < GRID; row++) {
                for (int column = 0; column < GRID; column++) {
                    double[] shares = terrain.sharesAt(x + (column + 0.5) * Engine.Config.GAME_WIDTH / GRID,
                            y + (row + 0.5) * Engine.Config.GAME_HEIGHT / GRID);
                    for (int kind = 0; kind < 3; kind++) {
                        seen[kind] += shares[kind] > 0.8 ? 1 : 0;
                    }
                }
            }
            return seen;
        }

        // Black (or missing) points of a screen grid where the ground is sand or water, as the
        // frame with that camera drew them: {black, checked}.
        private int[] blackOnSandAndWater(int x, int y) {
            int black = 0;
            int checked = 0;
            for (int row = 0; row < GRID; row++) {
                for (int column = 0; column < GRID; column++) {
                    int worldX = x + (int) ((column + 0.5) * Engine.Config.GAME_WIDTH / GRID);
                    int worldY = y + (int) ((row + 0.5) * Engine.Config.GAME_HEIGHT / GRID);
                    if (terrain.sharesAt(worldX, worldY)[1] > 0.5) {
                        continue;
                    }
                    checked++;
                    int colour = terrain.shownColourAt(worldX, worldY);
                    if (colour <= 0) {
                        black++;
                    }
                }
            }
            return new int[]{black, checked};
        }

        // Three pieces (all sand, some rock, some water) painted by the painter on a ground
        // the zone doesn't draw, compared pixel by pixel with the same pieces painted directly.
        private void samePixels(ExileGame game, int updates) {
            if (updates == 1) {
                ZoneMap map = game.getCurrentZone().getInstance().getMap();
                check = Terrain.loadSeparate(CHECK_NAME, map);
                choosePieces(map, game.getPlayer());
                for (int[] piece : chosen) {
                    check.request(piece[0], piece[1]);
                }
                return;
            }
            boolean ready = true;
            for (int[] piece : chosen) {
                ready &= check.storedPiece(piece[0], piece[1]) != null;
            }
            if (!ready && System.currentTimeMillis() - stepStartMillis < 5000) {
                return;
            }
            FrameCapture.note("pixel check: waited " + (updates - 1) + " updates for the painter, all stored = " + ready
                    + ", painted by the painter " + check.paintedByPainter.get() + ", on the calling thread "
                    + check.paintedOnCallingThread.get());
            for (int i = 0; i < chosen.length; i++) {
                int column = chosen[i][0];
                int row = chosen[i][1];
                java.awt.image.BufferedImage stored = check.storedPiece(column, row);
                java.awt.image.BufferedImage direct = check.paintForCheck(column, row);
                int size = Terrain.pieceSize();
                boolean identical = stored != null
                        && java.util.Arrays.equals(stored.getRGB(0, 0, size, size, null, 0, size),
                        direct.getRGB(0, 0, size, size, null, 0, size));
                FrameCapture.note("piece " + column + "," + row + " (" + chosenKinds[i] + ") identical = " + identical);
            }
            next(Step.RELEASE, stepStart + updates);
        }

        // The pieces nearest the player that are all sand, have the most rock, have the most water.
        private void choosePieces(ZoneMap map, Player player) {
            int size = Terrain.pieceSize();
            int columns = map.getWorldWidth() / size;
            int rows = map.getWorldHeight() / size;
            chosen = new int[3][];
            chosenKinds = new String[]{"sand", "rock", "water"};
            double[] bestDistance = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    double sand = 1;
                    double rock = 0;
                    double water = 0;
                    for (int y = 0; y < 8; y++) {
                        for (int x = 0; x < 8; x++) {
                            double[] shares = check.sharesAt(column * size + x * 32 + 16, row * size + y * 32 + 16);
                            sand = Math.min(sand, shares[0]);
                            rock = Math.max(rock, shares[1]);
                            water = Math.max(water, shares[2]);
                        }
                    }
                    boolean[] kinds = {sand >= 0.99, rock >= 0.9 && water < 0.1, water >= 0.9 && rock < 0.1};
                    double distance = Math.hypot((column + 0.5) * size - player.getFeetX(),
                            (row + 0.5) * size - player.getFeetY());
                    for (int kind = 0; kind < 3; kind++) {
                        if (kinds[kind] && distance < bestDistance[kind]) {
                            bestDistance[kind] = distance;
                            chosen[kind] = new int[]{column, row};
                        }
                    }
                }
            }
        }

        // A ground with many pieces waiting is released while the painter works on one of
        // them: the painter stops that piece half way and paints nothing more for it.
        private void release(ExileGame game, ZoneScene zone, int updates) {
            if (updates == 1) {
                Player player = game.getPlayer();
                int size = Terrain.pieceSize();
                int column = (int) (player.getFeetX() / size);
                int row = (int) (player.getFeetY() / size);
                for (int r = Math.max(0, row - 5); r <= row + 5; r++) {
                    for (int c = Math.max(0, column - 5); c <= column + 5; c++) {
                        check.request(c, r);
                    }
                }
                stepStartMillis = System.currentTimeMillis();
            } else if (!released && (paintingHalfWay() || System.currentTimeMillis() - stepStartMillis >= 2000)) {
                // Released while the painter is in the middle of a piece.
                int queued = check.queueLength();
                int rowsBefore = check.rowsPainted.get();
                Terrain.release(CHECK_NAME);
                released = true;
                paintedAtRelease = check.paintedByPainter.get();
                rowsAtRelease = check.rowsPainted.get();
                stepStartMillis = System.currentTimeMillis();
                FrameCapture.note("release: queue before release = " + queued + ", pieces painted so far "
                        + paintedAtRelease + ", the piece being painted was " + (rowsBefore % Terrain.pieceSize())
                        + " rows of " + Terrain.pieceSize() + " in, queue right after release = " + check.queueLength());
            } else if (released && System.currentTimeMillis() - stepStartMillis >= RELEASE_WAIT_MILLIS) {
                int rowsAfter = check.rowsPainted.get() - rowsAtRelease;
                FrameCapture.note("queue after release = " + check.queueLength());
                FrameCapture.note("painted after release = " + (check.paintedByPainter.get() - paintedAtRelease)
                        + " (over " + (System.currentTimeMillis() - stepStartMillis) + " ms)");
                FrameCapture.note("release: rows painted after release = " + rowsAfter + " (at most the row in "
                        + "progress), pieces stopped half way = " + check.stoppedWhilePainting.get()
                        + ", stopped within one row = " + (rowsAfter <= 1));
                FrameCapture.note("release: the zone's own ground still loaded = "
                        + (Terrain.load(zone.getInstance().getMap()) == terrain) + ", painter thread is a daemon = "
                        + painterIsDaemon());
                FrameCapture.note("ground_walk: last step done, painter thread daemon = " + painterIsDaemon()
                        + ", live threads that are not daemons: " + liveUserThreads() + "; scenario ends");
                game.stop();
            }
        }

        // True while the painter is well inside a piece of the check ground (not between two).
        private boolean paintingHalfWay() {
            int rowsIn = check.rowsPainted.get() % Terrain.pieceSize();
            return check.paintedByPainter.get() > 0 && rowsIn >= 16 && rowsIn <= Terrain.pieceSize() - 16;
        }

        // Names of the live threads that would keep the program running.
        private static String liveUserThreads() {
            java.util.List<String> names = new java.util.ArrayList<>();
            for (Thread thread : Thread.getAllStackTraces().keySet()) {
                if (thread.isAlive() && !thread.isDaemon()) {
                    names.add(thread.getName());
                }
            }
            java.util.Collections.sort(names);
            return names.toString();
        }

        private static boolean painterIsDaemon() {
            for (Thread thread : Thread.getAllStackTraces().keySet()) {
                if (thread.getName().equals("terrain-painter")) {
                    return thread.isDaemon();
                }
            }
            return false;
        }
    }

    // The older scenarios whose screens the bars could change first, so their notes (checks,
    // exceptions) and shots (boss bar, name plate, HUD, ground labels) come with life_bars':
    // safe_changes, zone_start (its frame time, to compare with life_bars'), monster_packs
    // and target_normal; then life_bars, all in one run.
    // The older scenarios first, in the same run, so their notes (exceptions, zone_start's
    // frame time) and pictures sit next to ground_walk's: safe_changes, zone_start,
    // monster_packs, cooldown_in_game and free_zone_resources (on its fake-clock cache, as in
    // its own run), back to the Strand, life_bars, minimap_explored, then ground_walk. All
    // of it fits the capture's 90 s only with frames run without waiting (each update still
    // moves the world by the same amount; frame times never included the wait).
    static CaptureScenario olderThenGroundWalk() {
        FrameCapture.allowFrames(40_000);
        FrameCapture.setUnpaced(true);
        FreeZoneResources free = new FreeZoneResources();
        return new Sequence(java.util.List.of("safe_changes", "zone_start", "monster_packs", "cooldown_in_game",
                "free_zone_resources", "back_to_the_strand", "life_bars", "minimap_explored", "ground_walk"),
                java.util.List.of(SafeChanges::new, ZoneStart::new, MonsterPacks::new, CooldownInGame::new, () -> free,
                        BackToStrand::new, LifeBars::new, MinimapExplored::new, GroundWalk::new),
                free.makeInstanceCache());
    }

    // free_zone_resources ends on a blank screen: enters the Strand again for the next part.
    static class BackToStrand implements CaptureScenario {
        private boolean travelled;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null && !travelled) {
                travelled = true;
                game.travelTo("1_1_1");
            } else if (zone != null && updatesInZone >= 5) {
                FrameCapture.note("back in " + zone.getInstance().getArea().getName());
                game.stop();
            }
        }
    }
}
