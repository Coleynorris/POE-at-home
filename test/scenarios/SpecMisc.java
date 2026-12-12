package scenarios;

import Exile.effects.GroundSlamArt;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.world.StrandLookPlacer;
import Exile.tools.TableAudit;
import Exile.tools.TableSnapshotExport;
import Exile.world.Terrain;
import Exile.world.TownLookPlacer;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec002Minimap.MinimapExplored;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.percentile;
import static scenarios.ScenarioSupport.walkableNear;

// Capture scenarios that belong to no spec file.
public final class SpecMisc {
    private SpecMisc() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("zone_start", ZoneStart::new);
        registry.register("strand_look_place", StrandLookPlace::new);
        registry.register("strand_look_click", StrandLookClick::new);
        registry.register("town_look_place", TownLookPlace::new);
        registry.register("tidal_map_build", TidalMapBuild::new);
        registry.register("table_snapshot_export", TableSnapshotWrite::new);
        registry.register("particle_player_slam_frame_time", ParticlePlayerSlamFrameTime::new);
    }

    // The first zone one second after it has loaded.
    static class ZoneStart implements CaptureScenario {
        // Frame times of updates 1-60 (update and draw of the previous frame), to compare runs.
        private double frameMillis;
        private int frames;
        // The last average measured, for a scenario played after this one in the same run.
        static double lastAverageMillis = -1;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone >= 1 && updatesInZone <= 60) {
                frameMillis += game.getLastFrameMillis();
                frames++;
            }
            if (updatesInZone == 60) {
                lastAverageMillis = frameMillis / frames;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "zone_start: average frame time over updates 1-60 = %.2f ms", lastAverageMillis));
                FrameCapture.request("zone_start");
                FrameCapture.note("zone " + game.getCurrentZone().getInstance().getArea().getName()
                        + ", player at " + Math.round(game.getPlayer().getFeetX())
                        + "," + Math.round(game.getPlayer().getFeetY())
                        + "; shot zone_start, FPS shown " + game.getFps()
                        + ", monsters left " + game.getCurrentZone().getInstance().countLivingMonsters());
            } else if (updatesInZone == 62) {
                game.stop();
            }
        }
    }

    // Spec 087 AC8: three Ground Slams started on the same update, played to the end over 300 updates: frame
    // times, the live particles at the peak, and the pictures made while drawing (none after the first frame).
    // (Registered as particle_player_slam_frame_time: spec 086 gave its Fireball frame-time scenario the same name.)
    static class ParticlePlayerSlamFrameTime extends GroundSlamScript {
        private static final String NAME = "particle_player_slam_frame_time";
        private java.util.List<Double> frames;
        private java.util.List<Integer> madePerFrame;
        private boolean counting;
        private int counted;
        private int peak;
        private int lastMade;
        private int startedAt = -1;
        private int updates;

        @Override
        protected String name() {
            return NAME;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            updates++;
            if (!counting) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            int made = ParticlePlayer.getImagesMade();
            madePerFrame.add(made - lastMade);
            lastMade = made;
            peak = Math.max(peak, zone.getEffects().countSlamParticles());
            counted++;
            if (updates - startedAt == 6) {
                FrameCapture.request(NAME);
                note(NAME + ": +100 ms after the three slams, slams playing " + zone.getEffects().countSlams()
                        + ", live particles " + zone.getEffects().countSlamParticles());
            }
            if (counted == 300) {
                counting = false;
                report();
            }
        }

        @Override
        protected void script() {
            then(1, () -> {
                hitsAndMana();
                wearSlamVest();
                moveAwayFromSpawn();
                placeMouse(MOUSE_AWAY);
            });
            then(5, () -> {
                double radius = PlayerCombat.slamRadius(slamStats());
                double x = player.getFeetX();
                double y = player.getFeetY();
                frames = new java.util.ArrayList<>();
                madePerFrame = new java.util.ArrayList<>();
                lastMade = ParticlePlayer.getImagesMade();
                for (int i = 0; i < 3; i++) {
                    double aim = -Math.PI / 2 + (i - 1) * 2.1;
                    zone.getEffects().addSlam(x + Math.cos(aim) * 60, y + Math.sin(aim) * 60, radius, aim,
                            Math.toRadians(40));
                }
                peak = zone.getEffects().countSlamParticles();
                startedAt = updates;
                counting = true;
                note(String.format(java.util.Locale.ROOT, "setup: three Ground Slam effects started on the same update "
                                + "round the player (wedge radius %.0f px), %d live particles at the start; pictures made "
                                + "so far %d", radius, peak, lastMade));
            });
            then(310, () -> {
            });
        }

        private void report() {
            java.util.List<Double> measured = frames.subList(1, frames.size());
            double average = measured.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            double worst = measured.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            int madeAfterFirst = 0;
            int worstMade = 0;
            for (int i = 1; i < madePerFrame.size(); i++) {
                madeAfterFirst += madePerFrame.get(i);
                worstMade = Math.max(worstMade, madePerFrame.get(i));
            }
            note(frameTimeSummary("AC8 three Ground Slams at once", measured));
            StringBuilder slow = new StringBuilder();
            for (int i = 0; i < measured.size(); i++) {
                if (measured.get(i) > 20) {
                    slow.append(String.format(java.util.Locale.ROOT, " %d:%.1f", i + 1, measured.get(i)));
                }
            }
            note("AC8 frames over 20 ms (update after the start: ms):" + (slow.length() == 0 ? " none" : slow));
            note(String.format(java.util.Locale.ROOT, "AC8 %d updates measured (the first left out): average %.2f ms "
                            + "(under 16.7 = %b), slowest %.2f ms (under 50 = %b); peak live particles %d (under 400 = %b); "
                            + "slams still playing at the end %d", measured.size(), average, average < 16.7, worst,
                    worst < 50, peak, peak < 400, zone.getEffects().countSlams()));
            note(String.format(java.util.Locale.ROOT, "AC8 new BufferedImages made by the particle player: %d on the "
                            + "first frame, %d on the %d frames after it (most on one frame %d): 0 per frame after the "
                            + "first = %b; pictures prepared at loading %d", madePerFrame.isEmpty() ? 0 : madePerFrame.get(0),
                    madeAfterFirst, madePerFrame.size() - 1, worstMade, madeAfterFirst == 0,
                    GroundSlamArt.get().getPlayer().countPictures()));
            note("AC8 that count is kept by ParticlePlayer where it makes pictures, so it would not see one made "
                    + "inside Java2D's drawImage; the line below measures the memory drawing takes instead");
            allocationWhileDrawing();
        }

        // A measure that does not trust the player's own counter: the bytes this thread allocates while three slams
        // are drawn off screen (ground and air layers, every age from the start to the end), from the JVM's
        // per-thread allocation counter. One new picture of a dust puff (some 100 x 300 px, 4 bytes a pixel) would
        // be over 100 000 bytes.
        private void allocationWhileDrawing() {
            java.lang.management.ThreadMXBean bean = java.lang.management.ManagementFactory.getThreadMXBean();
            if (!(bean instanceof com.sun.management.ThreadMXBean counter) || !counter.isThreadAllocatedMemorySupported()) {
                note("AC8 per-thread allocation counter not available in this JVM");
                return;
            }
            counter.setThreadAllocatedMemoryEnabled(true);
            java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(1920, 1080,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = screen.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            GroundSlamArt art = GroundSlamArt.get();
            java.util.List<GroundSlamArt.Slam> slams = new java.util.ArrayList<>();
            for (int i = 0; i < 3; i++) {
                double aim = -Math.PI / 2 + (i - 1) * 2.1;
                slams.add(art.startSeeded(960 + Math.cos(aim) * 60, 540 + Math.sin(aim) * 60, aim, 230, 500 + i));
            }
            // Once untimed, so the first-use costs of Java2D's drawing loops are not counted.
            for (GroundSlamArt.Slam slam : slams) {
                art.drawGround(canvas, slam);
                art.drawAir(canvas, slam);
            }
            long thread = Thread.currentThread().getId();
            ParticlePlayer player = art.getPlayer();
            long particlesTotal = 0;
            long particlesWorst = 0;
            long allTotal = 0;
            int frames = 0;
            while (!slams.get(0).isOver()) {
                long start = counter.getThreadAllocatedBytes(thread);
                for (GroundSlamArt.Slam slam : slams) {
                    player.drawGround(canvas, slam.getImpact());
                    player.drawAir(canvas, slam.getImpact());
                }
                long particles = counter.getThreadAllocatedBytes(thread) - start;
                start = counter.getThreadAllocatedBytes(thread);
                for (GroundSlamArt.Slam slam : slams) {
                    art.drawGround(canvas, slam);
                    art.drawAir(canvas, slam);
                    slam.age();
                }
                allTotal += counter.getThreadAllocatedBytes(thread) - start;
                particlesTotal += particles;
                particlesWorst = Math.max(particlesWorst, particles);
                frames++;
            }
            g.dispose();
            note(String.format(java.util.Locale.ROOT, "AC8 memory allocated while drawing three slams off screen, %d "
                            + "frames to their end (JVM per-thread counter): the particles alone %.0f bytes a frame on "
                            + "average, %d on the worst frame (one new dust-puff picture would be over 100000): no "
                            + "picture made while drawing the particles = %b; the whole slam with its spines %.0f bytes a "
                            + "frame (the difference is the spines' textured polygons, the project's drawing from before "
                            + "this spec, not the particle player)", frames,
                    particlesTotal / (double) Math.max(1, frames), particlesWorst, particlesWorst < 100000,
                    allTotal / (double) Math.max(1, frames)));
        }
    }

    // C09: runs StrandLookPlacer from the repo folder (the loop starts the game there),
    // rewriting resources/maps/twilight_strand.objects with the same fixed seed.
    static class StrandLookPlace implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 1) {
                try {
                    FrameCapture.note("strand_look_place: " + StrandLookPlacer.place(
                            java.nio.file.Path.of("resources/maps/twilight_strand"),
                            java.nio.file.Path.of("resources/poe/doodads/beach")).replace("\n", "; "));
                } catch (java.io.IOException e) {
                    throw new RuntimeException(e);
                }
                FrameCapture.request("strand_look_place");
            } else if (updatesInZone == 3) {
                game.stop();
            }
        }
    }

    // 154: the tool steps of The Tidal Island's map, from the repo folder (Spec154TidalIslandMap's
    // marks): writes the overlay's warm copy for overlay_to_map.py; once the script's map is in
    // resources/maps, stamps the exit and P on it; once place_doodads.py wrote the .objects,
    // comments out the pieces near the marks. Run after each of those steps.
    static class TidalMapBuild implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 1) {
                try {
                    FrameCapture.note("tidal_map_build: " + Exile.tools.OverlayWarmCopy.write(
                            java.nio.file.Path.of(Spec154TidalIslandMap.OVERLAY),
                            java.nio.file.Path.of(Spec154TidalIslandMap.WARM_COPY), Spec154TidalIslandMap.GREY_PATCHES,
                            Spec154TidalIslandMap.SEALS));
                    java.nio.file.Path map = java.nio.file.Path.of("resources/maps/tidal_island.map");
                    if (java.nio.file.Files.exists(map)) {
                        FrameCapture.note("tidal_map_build: " + Exile.tools.MapDoorStamp.stamp(map,
                                Spec154TidalIslandMap.DOOR_MARKS).replace("\n", "; "));
                    }
                    java.nio.file.Path objects = java.nio.file.Path.of("resources/maps/tidal_island.objects");
                    if (java.nio.file.Files.exists(objects)) {
                        FrameCapture.note("tidal_map_build: " + Exile.tools.ClearAroundMarks.clear(
                                ZoneMap.load("tidal_island"), objects, Spec154TidalIslandMap.DECORATION_CLEAR));
                    }
                } catch (java.io.IOException e) {
                    throw new RuntimeException(e);
                }
                FrameCapture.request("tidal_map_build");
            } else if (updatesInZone == 3) {
                game.stop();
            }
        }
    }

    // 078: runs TownLookPlacer from the repo folder, rewriting resources/maps/lioneyes_watch.objects.
    static class TownLookPlace implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 1) {
                try {
                    FrameCapture.note("town_look_place: " + TownLookPlacer.place(
                            java.nio.file.Path.of("resources/maps/lioneyes_watch"),
                            java.nio.file.Path.of("resources/poe/doodads/town")).replace("\n", "; "));
                } catch (java.io.IOException e) {
                    throw new RuntimeException(e);
                }
                FrameCapture.request("town_look_place");
            } else if (updatesInZone == 3) {
                game.stop();
            }
        }
    }

    // Spec 077 AC6, AC9: at the spawn, a click on open ground 400 px from the player through the
    // real mouse path; once the player stops, how far the feet are from the clicked point. Then
    // 300 updates of walking along the beach towards the gate, with their frame times.
    static class StrandLookClick implements CaptureScenario {
        private static final int WALK_UPDATES = 300;
        private ZoneScene zone;
        private Player player;
        private int step;
        private int stepAt;
        private double clickX;
        private double clickY;
        private java.awt.Point clickOnScreen;
        private double lastX;
        private double lastY;
        private int stillSince;
        private java.util.List<java.awt.Point> way;
        private int progress;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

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
            if (zone == null) {
                zone = current;
                player = game.getPlayer();
                zone.getInstance().removeMonstersNowIf(monster -> true);
                stepAt = updatesInZone;
            }
            Engine.Camera camera = zone.getCamera();
            ZoneMap map = zone.getInstance().getMap();
            if (step == 0 && updatesInZone >= stepAt + 60) {
                // The first open point 400 screen px from the player's feet, turning from the right.
                int feetX = camera.toScreenX(player.getFeetX());
                int feetY = camera.toScreenY(player.getFeetY());
                for (int degrees = 0; degrees < 360 && clickOnScreen == null; degrees += 15) {
                    int x = (int) Math.round(feetX + 400 * Math.cos(Math.toRadians(degrees)));
                    int y = (int) Math.round(feetY + 400 * Math.sin(Math.toRadians(degrees)));
                    double worldX = camera.toWorldX(x);
                    double worldY = camera.toWorldY(y);
                    if (x > 300 && x < 1600 && y > 120 && y < 860 && walkableNear(map, worldX, worldY)[0] == worldX
                            && walkableNear(map, worldX, worldY)[1] == worldY) {
                        clickOnScreen = new java.awt.Point(x, y);
                        clickX = worldX;
                        clickY = worldY;
                    }
                }
                game.getMouse().placeAt(clickOnScreen.x, clickOnScreen.y);
                game.getMouse().setLeftPressed(true);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "strand_look_click: AC6 click at screen %d,%d = world %.1f,%.1f (zoom %.2f), %.0f screen px from"
                                + " the player's feet at %.1f,%.1f", clickOnScreen.x, clickOnScreen.y, clickX, clickY,
                        camera.getZoom(), Math.hypot(clickOnScreen.x - feetX, clickOnScreen.y - feetY),
                        player.getFeetX(), player.getFeetY()));
                step = 1;
                stepAt = updatesInZone;
            } else if (step == 1) {
                if (updatesInZone == stepAt + 1) {
                    game.getMouse().setLeftPressed(false);
                    game.getMouse().placeAt(260, 640);
                }
                boolean still = Math.hypot(player.getFeetX() - lastX, player.getFeetY() - lastY) < 0.01;
                stillSince = still ? stillSince + 1 : 0;
                lastX = player.getFeetX();
                lastY = player.getFeetY();
                if ((stillSince >= 20 && updatesInZone > stepAt + 10) || updatesInZone > stepAt + 400) {
                    double distance = Math.hypot(player.getFeetX() - clickX, player.getFeetY() - clickY);
                    FrameCapture.request("strand_look_click");
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "strand_look_click: AC6 arrived after %d updates at %.1f,%.1f: feet %.1f world px = %.1f "
                                    + "screen px from the clicked point (at most 12 = %b)", updatesInZone - stepAt,
                            player.getFeetX(), player.getFeetY(), distance, distance * camera.getZoom(),
                            distance * camera.getZoom() <= 12));
                    way = MinimapExplored.wayToExit(map, player.getFeetX(), player.getFeetY());
                    step = 2;
                    stepAt = updatesInZone + 10;
                }
            } else if (step == 2) {
                progress = MinimapExplored.followWay(zone, player, way, progress);
                if (updatesInZone >= stepAt) {
                    frames.add(game.getLastFrameMillis());
                }
                if (updatesInZone == stepAt + WALK_UPDATES / 2) {
                    FrameCapture.request("strand_look_walk");
                }
                if (updatesInZone >= stepAt + WALK_UPDATES - 1) {
                    java.util.List<Double> sorted = new java.util.ArrayList<>(frames);
                    java.util.Collections.sort(sorted);
                    double total = 0;
                    for (double value : sorted) {
                        total += value;
                    }
                    double average = total / Math.max(1, sorted.size());
                    double slowest = sorted.isEmpty() ? 0 : sorted.get(sorted.size() - 1);
                    FrameCapture.note(frameTimeSummary("strand_look_click: AC9 walking along the beach", frames));
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "strand_look_click: AC9 %d updates: average %.2f ms (under 16.7 = %b), p95 %.2f ms, slowest "
                                    + "%.2f ms (under 50 = %b); ground painted off the game thread = %b; walked to "
                                    + "%.0f,%.0f (way tile %d of %d)", sorted.size(), average, average < 16.7,
                            percentile(sorted, 95), slowest, slowest < 50, !Terrain.paintOnCallingThread,
                            player.getFeetX(), player.getFeetY(), progress, way.size()));
                    step = 3;
                    stepAt = updatesInZone;
                }
            } else if (step == 3 && updatesInZone >= stepAt + 2) {
                game.stop();
            }
        }
    }

    // Spec 072, test only: the table audit's snapshot written by TableSnapshotExport (the same lines as
    // tools/export_table_snapshot.py, which can't be run on every PC) into the capture folder as
    // table_snapshot.txt, and whether the committed resources/test/table_snapshot.txt is the same file.
    static class TableSnapshotWrite implements CaptureScenario {
        private boolean written;

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone < 30) {
                return;
            }
            if (written) {
                game.stop();
                return;
            }
            written = true;
            long start = System.nanoTime();
            Map<String, Integer> counts = new java.util.LinkedHashMap<>();
            java.util.List<String> file = new java.util.ArrayList<>(TableSnapshotExport.header());
            file.addAll(TableSnapshotExport.build(counts));
            double seconds = (System.nanoTime() - start) / 1e9;
            java.io.File out = new java.io.File(System.getProperty("capture.dir"), "table_snapshot.txt");
            try {
                java.nio.file.Files.writeString(out.toPath(), String.join("\n", file) + "\n",
                        java.nio.charset.StandardCharsets.UTF_8);
            } catch (java.io.IOException e) {
                throw new RuntimeException("Unable to write " + out, e);
            }
            for (Map.Entry<String, Integer> count : counts.entrySet()) {
                FrameCapture.note("table_snapshot_export: " + count.getKey() + " " + count.getValue() + " lines");
            }
            java.util.List<String> committed = GameFiles.exists(TableAudit.SNAPSHOT)
                    ? GameFiles.readLines(TableAudit.SNAPSHOT) : java.util.List.of();
            FrameCapture.note(String.format(java.util.Locale.ROOT, "table_snapshot_export: %d lines written to %s in %.1f s"
                    + " by TableSnapshotExport (the Java port of tools/export_table_snapshot.py) from %s; the committed"
                    + " %s is the same file = %b, the same value lines = %b", file.size() - TableSnapshotExport.header().size(),
                    out.getName(), seconds, TableSnapshotExport.TABLES, TableAudit.SNAPSHOT, committed.equals(file),
                    valueLines(committed).equals(valueLines(file))));
            FrameCapture.note("table_snapshot_export: tools/export_table_snapshot.py itself was not run here (the loop's"
                    + " permission rules refuse Python outside C:/Projects/poe-extract/scripts), so its output is untested");
            for (int i = 0; i < Math.min(file.size(), committed.size()); i++) {
                if (!file.get(i).equals(committed.get(i))) {
                    FrameCapture.note("table_snapshot_export: first difference, line " + (i + 1) + ": written \""
                            + file.get(i) + "\", committed \"" + committed.get(i) + "\"");
                    break;
                }
            }
            FrameCapture.request("table_snapshot_export");
        }

        // The lines of a snapshot that are values (not the "#" header, which names its writer).
        static java.util.List<String> valueLines(java.util.List<String> lines) {
            return lines.stream().filter(line -> !line.startsWith("#")).toList();
        }
    }
}
