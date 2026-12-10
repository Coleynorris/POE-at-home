package scenarios;

import Exile.world.ExploredArea;
import Exile.actors.Monster;
import Exile.actors.Npc;
import Exile.ui.MapMarks;
import Exile.ui.OverlayMap;
import Exile.actors.Player;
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
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.walkableNear;

// The capture scenarios of spec 063-overlay-map:
// Tab shows the explored map over the middle of the screen.
public final class Spec063OverlayMap {
    private Spec063OverlayMap() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("overlay_map_beach", OverlayMapBeach::new);
        registry.register("overlay_map_town", OverlayMapTown::new);
        registry.register("overlay_map_frame_time", OverlayMapFrameTime::new);
    }

    // G01 (spec 063): the overlay map (Tab). The scripts start on the Strand with its monsters
    // gone but Hillock (idle), and walk the player along the shortest way to the exit with
    // the minimap_explored scenario's helpers.
    abstract static class OverlayScript extends TownNpcScript {
        // How far along the beach the player walks for the first shots (spec: about 150 tiles).
        protected static final double BEACH_WALK = 4800;
        // A walk is split in parts this long, each one step of the script (a step waits at
        // most 1200 updates; at 4.5 px an update this is about 450).
        private static final double WALK_PART = 2000;
        // The hops to the exit: way tiles per update, and how many before the exit to stop.
        private static final int HOP = 4;
        private static final int EXIT_STOP_BEFORE = 14;
        protected java.util.List<java.awt.Point> way;
        protected int progress;
        // Walking: px still to go (distance walk), or updates left (timed walk).
        private double walkLeft;
        private int walkUpdatesLeft;
        private double lastX;
        private double lastY;
        protected double walked;
        // Hopping toward the exit.
        private boolean hopping;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current != null && (walkLeft > 0 || walkUpdatesLeft > 0)) {
                Player walker = game.getPlayer();
                double step = Math.hypot(walker.getFeetX() - lastX, walker.getFeetY() - lastY);
                walked += step;
                walkLeft -= step;
                lastX = walker.getFeetX();
                lastY = walker.getFeetY();
                if (walkUpdatesLeft > 0) {
                    walkUpdatesLeft--;
                }
                if (walkLeft <= 0 && walkUpdatesLeft <= 0 || progress >= way.size() - EXIT_STOP_BEFORE) {
                    walkLeft = 0;
                    walkUpdatesLeft = 0;
                    walker.stop();
                    current.walkTo(walker.getFeetX(), walker.getFeetY());
                } else {
                    progress = MinimapExplored.followWay(current, walker, way, progress);
                }
            } else if (current != null && hopping) {
                int stop = Math.max(0, way.size() - 1 - EXIT_STOP_BEFORE);
                if (progress < stop) {
                    progress = Math.min(stop, progress + HOP);
                    java.awt.Point tile = way.get(progress);
                    int tileSize = current.getInstance().getMap().getTileSize();
                    game.getPlayer().placeAt((tile.x + 0.5) * tileSize, (tile.y + 0.5) * tileSize);
                    game.getPlayer().stop();
                } else {
                    hopping = false;
                    paintGroundAround(current, game.getPlayer());
                }
            }
            super.update(game, updatesInZone);
        }

        protected boolean isWalking() {
            return walkLeft > 0 || walkUpdatesLeft > 0 || hopping;
        }

        // The way from where the player stands to the exit; the walks follow it.
        protected void findWay() {
            way = MinimapExplored.wayToExit(zone.getInstance().getMap(), player.getFeetX(), player.getFeetY());
            progress = 0;
            note("way to the exit: " + way.size() + " tiles");
        }

        // Script steps: walks that far along the way, in parts.
        protected void walkSteps(double distance) {
            for (double left = distance; left > 0; left -= WALK_PART) {
                double part = Math.min(WALK_PART, left);
                then(1, () -> startWalk(part, 0));
                thenWhen(() -> !isWalking(), 1, () -> {
                });
            }
        }

        // Starts a walk of that many px or that many updates (whichever is given).
        protected void startWalk(double distance, int updates) {
            lastX = player.getFeetX();
            lastY = player.getFeetY();
            walkLeft = distance;
            walkUpdatesLeft = updates;
        }

        // Script steps: hops the player along the rest of the way, a few tiles an update (each
        // hop reveals the ground around it, as walking would), to a few hundred px from the exit.
        protected void hopSteps() {
            then(1, () -> hopping = true);
            thenWhen(() -> !hopping, 3, () -> {
            });
        }

        // Script steps: a press of a key and its release.
        protected void tapKey(int key) {
            then(2, () -> pressKey(game, key, true));
            then(2, () -> pressKey(game, key, false));
        }

        protected OverlayMap overlay() {
            return game.getOverlayMap();
        }

        // The overlay's first mark of a kind in the last frame, or null.
        protected MapMarks.Mark firstMark(String kind) {
            for (MapMarks.Mark mark : overlay().getMarks()) {
                if (mark.kind().equals(kind)) {
                    return mark;
                }
            }
            return null;
        }

        protected String playerTile() {
            int tileSize = zone.getInstance().getMap().getTileSize();
            return (int) Math.floor(player.getFeetX() / tileSize) + "," + (int) Math.floor(player.getFeetY() / tileSize);
        }

        // Whether it is on, its scale, the player's tile and marker, and the explored tiles drawn.
        protected void noteOverlay(String shot) {
            ExploredArea explored = zone.getInstance().getExplored();
            note(String.format(java.util.Locale.ROOT, "%s: overlay visible = %b, pixels per tile %d, player tile %s"
                            + " (world %.0f, %.0f), the player's marker at the screen centre (%d, %d), his body drawn at"
                            + " (%d, %d), explored tiles %d, explored tiles drawn inside the screen %d, minimap visible = %b,"
                            + " recomposed %d times so far (the slowest picture update took %.2f ms)", shot,
                    overlay().isVisible(), OverlayMap.PIXELS_PER_TILE,
                    playerTile(), player.getFeetX(), player.getFeetY(), Engine.Config.GAME_WIDTH / 2,
                    Engine.Config.GAME_HEIGHT / 2, zone.getCamera().toScreenX(player.getFeetX()),
                    zone.getCamera().toScreenY(player.getFeetY()), explored.getCount(),
                    overlay().isVisible() ? overlay().tilesOnScreen(explored, player.getFeetX(), player.getFeetY()) : 0,
                    game.getMinimap().isVisible(), overlay().getRecomposeCount(), overlay().getSlowestUpdateMillis()));
        }

        // A few idle Drowned around the player (seen through the overlay); returns the first.
        protected Monster placeMonsters(int count, double distance) {
            Monster first = null;
            for (int i = 0; i < count; i++) {
                double angle = Math.PI * 2 * i / count + 0.4;
                double[] spot = walkableNear(zone.getInstance().getMap(), player.getFeetX() + Math.cos(angle) * distance,
                        player.getFeetY() + Math.sin(angle) * distance * 0.6);
                Monster monster = new Monster(spot[0], spot[1], 11 + i);
                monster.setNoticeRange(0);
                zone.prepare(monster);
                zone.getInstance().addMonsterNow(monster);
                if (first == null) {
                    first = monster;
                }
            }
            return first;
        }
    }

    // AC1 to AC6: the overlay over the walked beach, at the exit gate, the toggle, the held
    // key, the game going on under it, into the town and back, and the key binding screen.
    static class OverlayMapBeach extends OverlayScript {
        private Monster chaser;
        private double chaserX;
        private double chaserY;
        private int updatesBefore;
        private boolean beforeHold;
        private int changes;
        private boolean lastState;

        @Override
        protected String name() {
            return "overlay_map_beach";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            // Counts how often the state changes while the key is held (AC5).
            if (this.game != null && overlay().isVisible() != lastState) {
                changes++;
                lastState = overlay().isVisible();
            }
            super.update(game, updatesInZone);
        }

        @Override
        protected void script() {
            then(1, () -> {
                findWay();
                note("overlay visible at the start = " + overlay().isVisible() + " (off by default)");
            });
            walkSteps(BEACH_WALK);
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "AC1 walked %.0f px (%.0f tiles) along the beach from the spawn",
                        walked, walked / zone.getInstance().getMap().getTileSize()));
                placeMonsters(3, 260);
            });
            then(20, () -> {
            });
            then(1, () -> {
                FrameCapture.request("overlay_off");
                noteOverlay("AC1 overlay_off");
            });
            tapKey(java.awt.event.KeyEvent.VK_TAB);
            then(3, () -> {
            });
            then(1, () -> {
                FrameCapture.request("overlay_on");
                noteOverlay("AC1 overlay_on");
                noteOpacity();
            });
            hopSteps();
            then(1, () -> {
                ExploredArea explored = zone.getInstance().getExplored();
                int tileSize = explored.getMap().getTileSize();
                boolean seen = !explored.getExploredExits().isEmpty();
                double column = seen ? explored.getExploredExits().get(0).getCentreX() / tileSize : 0;
                double row = seen ? explored.getExploredExits().get(0).getCentreY() / tileSize : 0;
                int expectedX = Engine.Config.GAME_WIDTH / 2 + (int) Math.round(column
                        * OverlayMap.PIXELS_PER_TILE - player.getFeetX() * OverlayMap.PIXELS_PER_TILE / tileSize);
                int expectedY = Engine.Config.GAME_HEIGHT / 2 + (int) Math.round(row
                        * OverlayMap.PIXELS_PER_TILE - player.getFeetY() * OverlayMap.PIXELS_PER_TILE / tileSize);
                MapMarks.Mark drawn = firstMark(MapMarks.DOOR);
                FrameCapture.request("overlay_exit");
                noteOverlay("AC3 overlay_exit");
                note(String.format(java.util.Locale.ROOT, "AC3 player %s px from the exit's nearest tile; explored exit"
                                + " tiles = %b, the exit's middle (tiles) %.2f, %.2f; converted at 6 px per tile to the screen:"
                                + " (%d, %d); exit door drawn at %s; off by %s px (within 6 = %s)", exitDistance(),
                        seen, column, row, expectedX, expectedY,
                        drawn == null ? "none" : "(" + drawn.x() + ", " + drawn.y() + ")",
                        drawn == null ? "-" : String.format(java.util.Locale.ROOT, "%.1f",
                                Math.hypot(drawn.x() - expectedX, drawn.y() - expectedY)),
                        drawn == null ? "false" : String.valueOf(Math.hypot(drawn.x() - expectedX, drawn.y() - expectedY) <= 6)));
                note("AC3 waypoint icon on the Strand = " + (firstMark(MapMarks.WAYPOINT) == null ? "none" : "drawn")
                        + ", NPC dots = " + overlay().getLastNpcDots());
            });
            // AC5: the toggle, from off.
            tapKey(java.awt.event.KeyEvent.VK_TAB);
            then(1, () -> note("AC5 overlay hidden for the toggle test: visible = " + overlay().isVisible()));
            tapKey(java.awt.event.KeyEvent.VK_TAB);
            then(1, () -> note("AC5 Tab pressed once: visible = " + overlay().isVisible()));
            tapKey(java.awt.event.KeyEvent.VK_TAB);
            then(1, () -> {
                note("AC5 Tab pressed twice: visible = " + overlay().isVisible());
                beforeHold = overlay().isVisible();
                changes = 0;
            });
            // The key held for 10 updates: the keyboard repeats the press while it is held.
            for (int i = 0; i < 10; i++) {
                then(1, () -> pressKey(game, java.awt.event.KeyEvent.VK_TAB, true));
            }
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_TAB, false));
            then(1, () -> note("AC5 Tab held for 10 updates (pressed again each update, as the key repeats): before "
                    + beforeHold + ", after " + overlay().isVisible() + ", state changes " + changes
                    + " (exactly once = " + (changes == 1) + ")"));
            // AC5: the game goes on under it.
            then(1, () -> {
                chaser = placeMonsters(1, 420);
                chaser.setNoticeRange(2000);
                chaserX = chaser.getFeetX();
                chaserY = chaser.getFeetY();
                updatesBefore = updates;
            });
            then(60, () -> {
            });
            then(1, () -> {
                double moved = Math.hypot(chaser.getFeetX() - chaserX, chaser.getFeetY() - chaserY);
                note(String.format(java.util.Locale.ROOT, "AC5 not paused: overlay visible = %b during 60 updates; update"
                                + " counter %d -> %d; a Drowned walking at the player moved from (%.0f, %.0f) to (%.0f, %.0f),"
                                + " %.0f px (changed = %b)", overlay().isVisible(), updatesBefore, updates, chaserX, chaserY,
                        chaser.getFeetX(), chaser.getFeetY(), moved, moved > 1));
                FrameCapture.request("overlay_running");
                zone.getInstance().removeMonsterNow(chaser);
            });
            // AC5: through the gate into the town, and back.
            then(1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                killHillock();
            });
            then(5, () -> {
                exit = exitTo(TOWN);
                note("gate open after Hillock's death = " + zone.getExits().describeExitOpen(exit));
                pointAtExit(exit);
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 20, () -> {
            });
            then(1, () -> {
                note("AC5 took the exit into " + game.getCurrentAreaId() + ": overlay visible = " + overlay().isVisible());
                FrameCapture.request("overlay_after_exit");
            });
            // Back to the Strand the way the L key and waypoints bring the player (the town's beach
            // exit is open too since spec 074; strand_town_round_trip walks through it).
            then(2, () -> game.travelTo(STRAND));
            thenWhen(() -> zone != null && STRAND.equals(game.getCurrentAreaId()), 20, () -> {
            });
            then(2, () -> {
                note("AC5 back in " + game.getCurrentAreaId() + ": overlay visible = " + overlay().isVisible());
                noteOverlay("AC5 overlay_back");
                FrameCapture.request("overlay_back");
            });
            // AC6: the key binding screen, and M and Tab each switching only their own map.
            tapKey(java.awt.event.KeyEvent.VK_O);
            then(3, () -> {
            });
            then(1, () -> {
                note("AC6 key binding panel open = " + zone.getKeyBindingPanel().isOpen() + ", its overlay line \""
                        + zone.getKeyBindingPanel().overlayMapLine() + "\"; Tab is refused for a skill as \""
                        + game.getGamePad().useOf(java.awt.event.KeyEvent.VK_TAB) + "\"");
                FrameCapture.request("overlay_keys");
            });
            tapKey(java.awt.event.KeyEvent.VK_O);
            then(1, () -> note("AC6 before: minimap visible = " + game.getMinimap().isVisible() + ", overlay visible = "
                    + overlay().isVisible()));
            tapKey(java.awt.event.KeyEvent.VK_M);
            then(1, () -> note("AC6 after M once: minimap visible = " + game.getMinimap().isVisible()
                    + ", overlay visible = " + overlay().isVisible()));
            tapKey(java.awt.event.KeyEvent.VK_M);
            tapKey(java.awt.event.KeyEvent.VK_TAB);
            then(1, () -> note("AC6 after M again and Tab once: minimap visible = " + game.getMinimap().isVisible()
                    + ", overlay visible = " + overlay().isVisible()));
            then(3, () -> pressKey(game, java.awt.event.KeyEvent.VK_F1, true));
            then(1, () -> {
                note("AC6 key help with F1 held: " + zone.getRenderer().getLastHelpLines());
                FrameCapture.request("overlay_help");
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_F1, false));
        }

        // AC2: a floor tile's drawn opacity, and the far east of the zone neither explored nor drawn.
        private void noteOpacity() {
            ExploredArea explored = zone.getInstance().getExplored();
            ZoneMap map = explored.getMap();
            int column = (int) Math.floor(player.getFeetX() / map.getTileSize());
            int row = (int) Math.floor(player.getFeetY() / map.getTileSize());
            String floor = "none found";
            search:
            for (int distance = 0; distance < 10; distance++) {
                for (int dy = -distance; dy <= distance; dy++) {
                    for (int dx = -distance; dx <= distance; dx++) {
                        int c = column + dx;
                        int r = row + dy;
                        if (map.tileAtCell(c, r) == ZoneMap.FLOOR && map.tileAtCell(c - 1, r) != ZoneMap.WATER
                                && map.tileAtCell(c + 1, r) != ZoneMap.WATER && map.tileAtCell(c, r - 1) != ZoneMap.WATER
                                && map.tileAtCell(c, r + 1) != ZoneMap.WATER && explored.isExplored(c, r)) {
                            double opacity = overlay().drawnOpacityAt(c, r);
                            floor = String.format(java.util.Locale.ROOT, "tile %d,%d: %.1f %% (the minimap's floor alpha"
                                            + " 210 / 255 = 82.4 %% x %.0f %% = %.1f %%; between 30 and 55 = %b)", c, r,
                                    opacity * 100, OverlayMap.OPACITY * 100, 210 / 255.0 * OverlayMap.OPACITY * 100,
                                    opacity >= 0.30 && opacity <= 0.55);
                            break search;
                        }
                    }
                }
            }
            note("AC2 overlay's drawn opacity of a floor tile: " + floor);
            int east = map.getColumns() - 5;
            int middle = map.getRows() / 2;
            note("AC2 tile at the far east (" + east + "," + middle + ") explored = " + explored.isExplored(east, middle)
                    + ", drawn = " + (overlay().drawnOpacityAt(east, middle) > 0));
        }
    }

    // AC4: Lioneye's Watch with the overlay on: the waypoint icon and the NPCs' dots.
    static class OverlayMapTown extends OverlayScript {
        // The points the player walks through: by the waypoint, up to the NPCs (Nessa and
        // Bestel, then Tarkleigh further east), then the middle of the town.
        private static final double[][] ROUTE = {{2380, 1960}, {2700, 900}, {2600, 650}, {3150, 800}, {2700, 1300}};

        @Override
        protected String name() {
            return "overlay_map_town";
        }

        @Override
        protected void script() {
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
            });
            then(1, () -> note("arrived in the town at (" + feet() + "), explored tiles "
                    + zone.getInstance().getExplored().getCount() + "; NPCs: " + npcIds()));
            for (double[] point : ROUTE) {
                then(1, () -> {
                    double[] spot = walkableNear(zone.getInstance().getMap(), point[0], point[1]);
                    zone.walkTo(spot[0], spot[1]);
                });
                thenWhen(() -> zone.getWalkTarget() == null, 5, () -> note("walked to (" + feet() + ")"));
            }
            tapKey(java.awt.event.KeyEvent.VK_TAB);
            then(3, () -> {
            });
            then(1, () -> {
                FrameCapture.request("overlay_town");
                noteOverlay("AC4 overlay_town");
                ExploredArea explored = zone.getInstance().getExplored();
                int tileSize = explored.getMap().getTileSize();
                double[] waypoint = zone.getWaypointSpot();
                MapMarks.Mark mark = firstMark(MapMarks.WAYPOINT);
                java.awt.Point drawn = mark == null ? null : new java.awt.Point(mark.x(), mark.y());
                int expectedX = Engine.Config.GAME_WIDTH / 2 + (int) Math.round((waypoint[0] - player.getFeetX())
                        * OverlayMap.PIXELS_PER_TILE / tileSize);
                int expectedY = Engine.Config.GAME_HEIGHT / 2 + (int) Math.round((waypoint[1] - player.getFeetY())
                        * OverlayMap.PIXELS_PER_TILE / tileSize);
                note(String.format(java.util.Locale.ROOT, "AC4 waypoint (map's waypoint= %.0f,%.0f) explored = %b;"
                                + " expected on the screen at (%d, %d), WorldPanelWaypointIcon (32 x 37) drawn centred at %s",
                        waypoint[0], waypoint[1], explored.isExplored((int) (waypoint[0] / tileSize),
                                (int) (waypoint[1] / tileSize)), expectedX, expectedY,
                        drawn == null ? "none" : "(" + drawn.x + ", " + drawn.y + ")"));
                int onExplored = 0;
                StringBuilder all = new StringBuilder();
                for (Npc npc : zone.getNpcs()) {
                    boolean seen = explored.isExplored((int) Math.floor(npc.getFeetX() / tileSize),
                            (int) Math.floor(npc.getFeetY() / tileSize));
                    if (seen && !npc.isDead()) {
                        onExplored++;
                    }
                    all.append(all.length() == 0 ? "" : "; ").append(npc.getName()).append(String.format(
                            java.util.Locale.ROOT, " at world (%.0f, %.0f), on an explored tile = %b", npc.getFeetX(),
                            npc.getFeetY(), seen));
                }
                java.util.List<String> dots = overlay().getLastNpcDots();
                note("AC4 NPCs: " + all);
                note("AC4 NPC dots drawn: " + dots.size() + " " + dots + "; NPCs on explored tiles " + onExplored
                        + " (equal = " + (dots.size() == onExplored) + ")");
                MapMarks.Mark door = firstMark(MapMarks.DOOR);
                note("AC4 exit door = " + (door == null ? "none" : "at (" + door.x() + ", " + door.y() + ")"));
            });
        }
    }

    // AC7: frame times walking along the beach with the overlay on, then the same walk with it
    // off, and how often the overlay's picture was made again (none while standing still).
    static class OverlayMapFrameTime extends OverlayScript {
        private static final int WALK_UPDATES = 300;
        private static final int STAND_UPDATES = 60;
        private final java.util.List<Double> onFrames = new java.util.ArrayList<>();
        private final java.util.List<Double> offFrames = new java.util.ArrayList<>();
        private double startX;
        private double startY;
        private int recomposedBefore;

        @Override
        protected String name() {
            return "overlay_map_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                findWay();
                startX = player.getFeetX();
                startY = player.getFeetY();
            });
            tapKey(java.awt.event.KeyEvent.VK_TAB);
            then(5, () -> {
            });
            then(1, () -> recomposedBefore = overlay().getRecomposeCount());
            then(STAND_UPDATES, () -> {
            });
            then(1, () -> {
                note("AC7 standing still " + STAND_UPDATES + " updates with the overlay on (visible = "
                        + overlay().isVisible() + "): recomposed " + (overlay().getRecomposeCount() - recomposedBefore)
                        + " times (zero = " + (overlay().getRecomposeCount() == recomposedBefore) + ")");
                recomposedBefore = overlay().getRecomposeCount();
                gathering = onFrames;
                startWalk(0, WALK_UPDATES);
            });
            thenWhen(() -> !isWalking(), 1, () -> {
                gathering = null;
                note(frameTimeSummary("AC7 overlay on, walking " + WALK_UPDATES + " updates", onFrames));
                note(frameLimits("AC7 overlay on", onFrames));
                note(String.format(java.util.Locale.ROOT, "AC7 overlay on: walked %.0f px, the overlay's picture"
                                + " recomposed %d times in %d updates (fewer than 300 = %b), average under 16.7 ms = %b,"
                                + " no frame over 50 ms = %b; the slowest picture update (first show included) took"
                                + " %.2f ms", walked, overlay().getRecomposeCount() - recomposedBefore,
                        WALK_UPDATES, overlay().getRecomposeCount() - recomposedBefore < 300,
                        average(onFrames) < 16.7, max(onFrames) <= 50, overlay().getSlowestUpdateMillis()));
                FrameCapture.request("overlay_frame_time");
            });
            tapKey(java.awt.event.KeyEvent.VK_TAB);
            then(1, () -> {
                player.placeAt(startX, startY);
                player.stop();
                paintGroundAround(zone, player);
                progress = 0;
                walked = 0;
            });
            then(5, () -> {
            });
            then(1, () -> {
                gathering = offFrames;
                startWalk(0, WALK_UPDATES);
            });
            thenWhen(() -> !isWalking(), 1, () -> {
                gathering = null;
                note(frameTimeSummary("AC7 overlay off (for information), the same walk", offFrames));
                note(String.format(java.util.Locale.ROOT, "AC7 overlay off: visible = %b, walked %.0f px; average %.2f ms"
                                + " and slowest %.2f ms, against %.2f ms and %.2f ms with it on", overlay().isVisible(),
                        walked, average(offFrames), max(offFrames), average(onFrames), max(onFrames)));
            });
        }

        private static double average(java.util.List<Double> millis) {
            return millis.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        }

        private static double max(java.util.List<Double> millis) {
            return millis.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        }
    }
}
