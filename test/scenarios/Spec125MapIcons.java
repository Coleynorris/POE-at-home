package scenarios;

import Engine.Config;
import Engine.FrameCapture;
import Exile.ui.MapMarks;
import Exile.ui.Minimap;
import Exile.world.ExploredArea;
import Exile.world.ZoneMap;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Locale;
import static scenarios.ScenarioSupport.describeMarks;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.ScenarioSupport.walkableNear;

// The capture scenarios of spec 125-map-exit-and-waypoint-icons: every explored exit of a zone
// as the game's orange door, and the waypoint's icon, on the minimap and on the overlay map (Tab).
public final class Spec125MapIcons {
    private Spec125MapIcons() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_map_icons_town", MapIconsTown::new);
        registry.register("qa_map_icons_strand", MapIconsStrand::new);
        registry.register("qa_map_icons_frame_time", MapIconsFrameTime::new);
    }

    // The shared steps: walking to a spot, and the marks of both maps.
    abstract static class MapIconsScript extends Spec063OverlayMap.OverlayScript {
        // How far from an exit's middle the player stops (tiles), on the way into the zone.
        protected static final int EXIT_STAND = 6;

        // Script steps: walks to the walkable spot nearest two tiles below the waypoint, then
        // waits for the minimap to settle.
        protected void walkToWaypointSteps(String what) {
            then(1, () -> {
                double[] waypoint = zone.getWaypointSpot();
                double[] spot = walkableNear(zone.getInstance().getMap(), waypoint[0], waypoint[1] + 64);
                zone.walkTo(spot[0], spot[1]);
            });
            thenWhen(() -> zone.getWalkTarget() == null, 4, () -> note("walked to " + what + ": player at ("
                    + feet() + "), tile " + playerTile()));
        }

        protected List<MapMarks.Mark> minimapMarks() {
            return game.getMinimap().getMarks();
        }

        protected static int count(List<MapMarks.Mark> marks, String kind) {
            int count = 0;
            for (MapMarks.Mark mark : marks) {
                if (mark.kind().equals(kind)) {
                    count++;
                }
            }
            return count;
        }

        protected static MapMarks.Mark doorTo(List<MapMarks.Mark> marks, String target) {
            for (MapMarks.Mark mark : marks) {
                if (mark.kind().equals(MapMarks.DOOR) && target.equals(mark.target())) {
                    return mark;
                }
            }
            return null;
        }

        protected void noteMarks(String label) {
            note(label + " minimap marks " + describeMarks(minimapMarks()));
            note(label + " overlay marks " + (overlay().isVisible() ? describeMarks(overlay().getMarks()) : "(overlay hidden)"));
        }

        // Each exit: target, middle (tile), explored tiles of its tiles.
        protected void noteExits(String label) {
            ExploredArea explored = zone.getInstance().getExplored();
            int tileSize = explored.getMap().getTileSize();
            for (ZoneMap.Exit each : explored.getMap().getExits()) {
                note(String.format(Locale.ROOT, "%s exit -> %s: middle tile %d,%d (world %.0f, %.0f), explored tiles %d of %d,"
                                + " explored exit = %b", label, each.getTarget(), (int) Math.floor(each.getCentreX() / tileSize),
                        (int) Math.floor(each.getCentreY() / tileSize), each.getCentreX(), each.getCentreY(),
                        explored.getExploredTiles(each), each.getTiles().size(), explored.getExploredExits().contains(each)));
            }
        }

        // AC3: the drawn size of each door on a map against 12-16 x 16-22.
        protected void noteDoorSizes(String label, List<MapMarks.Mark> marks) {
            for (MapMarks.Mark mark : marks) {
                if (mark.kind().equals(MapMarks.DOOR)) {
                    note(String.format(Locale.ROOT, "AC3 %s door -> %s drawn %d x %d px (12-16 wide = %b, 16-22 tall = %b)",
                            label, mark.target(), mark.width(), mark.height(), mark.width() >= 12 && mark.width() <= 16,
                            mark.height() >= 16 && mark.height() <= 22));
                }
            }
        }

        // Where the minimap shows a world point (its panel's middle is the player), unrounded.
        protected double[] onMinimap(double worldX, double worldY) {
            double perPixel = (double) zone.getInstance().getMap().getTileSize() / ExploredArea.PIXELS_PER_TILE;
            java.awt.Rectangle panel = Minimap.bounds();
            return new double[]{panel.x + Minimap.SIZE / 2 + (worldX - player.getFeetX()) / perPixel,
                    panel.y + Minimap.SIZE / 2 + (worldY - player.getFeetY()) / perPixel};
        }

        // Script steps: a tap of Tab if the overlay is not as wanted when the step runs.
        protected void showOverlay(boolean shown) {
            boolean[] tapped = new boolean[1];
            then(2, () -> {
                tapped[0] = overlay().isVisible() != shown;
                if (tapped[0]) {
                    pressKey(game, KeyEvent.VK_TAB, true);
                }
            });
            then(2, () -> {
                if (tapped[0]) {
                    pressKey(game, KeyEvent.VK_TAB, false);
                }
            });
        }

        // AC8: the pictures drawn.
        protected void noteIcons() {
            note("AC8 door icon " + MapMarks.DOOR_FILE + " (a crop of C:\\Projects\\poe-extract\\captures\\1_1_town\\overlay_1.png"
                    + " at 1428,456 15 x 22, the map around the arch made see-through when loaded: crop, not hand-drawn);"
                    + " waypoint icon " + MapMarks.WAYPOINT_FILE);
        }
    }

    // AC1-AC4, AC6, AC8: Lioneye's Watch, by the waypoint, then at the Coast's exit and the beach's.
    static class MapIconsTown extends MapIconsScript {
        private static final String COAST = "1_1_2";

        @Override
        protected String name() {
            return "qa_map_icons_town";
        }

        @Override
        protected void script() {
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
                note("arrived in the town at (" + feet() + "), explored tiles " + zone.getInstance().getExplored().getCount());
                noteIcons();
            });
            then(1, () -> note("waypoint spot (getWaypointSpot) = " + ScenarioSupport.xy(zone.getWaypointSpot())
                    + ", minimap visible = " + game.getMinimap().isVisible()));
            walkToWaypointSteps("beside the waypoint");
            showOverlay(true);
            then(3, () -> {
            });
            then(1, () -> {
                noteExits("AC2 before");
                noteMarks("AC2 before:");
                List<MapMarks.Mark> mini = minimapMarks();
                List<MapMarks.Mark> over = overlay().getMarks();
                for (ZoneMap.Exit each : zone.getInstance().getMap().getExits()) {
                    if (zone.getInstance().getExplored().getExploredTiles(each) == 0) {
                        note("AC2 before: exit -> " + each.getTarget() + " has 0 explored tiles; its door on the minimap = "
                                + (doorTo(mini, each.getTarget()) != null) + ", on the overlay = "
                                + (doorTo(over, each.getTarget()) != null) + " (absent on both = "
                                + (doorTo(mini, each.getTarget()) == null && doorTo(over, each.getTarget()) == null) + ")");
                    }
                }
                noteMinimapWaypoint("AC4");
                FrameCapture.request("qa_map_icons_town_before");
            });
            showOverlay(false);
            // The Coast's exit: up the path behind Bestel; the player stops a few tiles below it.
            then(1, () -> {
            });
            walkToExitSteps(COAST, 0, EXIT_STAND);
            then(3, () -> {
                noteExits("AC1 at the Coast's exit:");
                noteMarks("AC1 minimap_a (at the Coast's exit):");
                noteDoorSizes("minimap frame 1 (at the Coast's exit)", minimapMarks());
                FrameCapture.request("qa_map_icons_town_minimap_a");
            });
            // The beach's exit, back to the Strand: the player stops a few tiles in from it.
            walkToExitSteps(STRAND, EXIT_STAND, 0);
            then(3, () -> {
                noteExits("AC1 at the beach's exit:");
                noteMarks("AC1 minimap_b (at the beach's exit):");
                noteDoorSizes("minimap frame 2 (at the beach's exit)", minimapMarks());
                FrameCapture.request("qa_map_icons_town_minimap_b");
            });
            showOverlay(true);
            then(3, () -> {
            });
            then(1, () -> {
                List<MapMarks.Mark> over = overlay().getMarks();
                noteMarks("AC1 overlay (at the beach's exit):");
                double[] spot = zone.getWaypointSpot();
                int tileSize = zone.getInstance().getMap().getTileSize();
                MapMarks.Mark wp = null;
                for (MapMarks.Mark mark : over) {
                    if (mark.kind().equals(MapMarks.WAYPOINT)) {
                        wp = mark;
                    }
                }
                note(String.format(Locale.ROOT, "AC1 overlay: door marks %d (exactly 2 = %b), to 1_1_1 = %b, to 1_1_2 = %b;"
                                + " waypoint marks %d at tile %s, getWaypointSpot's tile %d,%d (same = %b)",
                        count(over, MapMarks.DOOR), count(over, MapMarks.DOOR) == 2, doorTo(over, STRAND) != null,
                        doorTo(over, COAST) != null, count(over, MapMarks.WAYPOINT),
                        wp == null ? "none" : wp.column() + "," + wp.row(), (int) Math.floor(spot[0] / tileSize),
                        (int) Math.floor(spot[1] / tileSize), wp != null && wp.column() == (int) Math.floor(spot[0] / tileSize)
                                && wp.row() == (int) Math.floor(spot[1] / tileSize)));
                List<MapMarks.Mark> mini = minimapMarks();
                note("AC6 at the beach's exit, the Coast's door (explored) on the minimap = " + (doorTo(mini, COAST) != null)
                        + " (its spot " + spotOf(COAST) + " is outside the panel " + ScenarioSupport.box(Minimap.bounds())
                        + "), on the overlay = " + (doorTo(over, COAST) != null) + " (overlay lists it = "
                        + (doorTo(over, COAST) != null) + ", minimap leaves it out = " + (doorTo(mini, COAST) == null) + ")");
                noteDoorSizes("overlay frame 1 (at the beach's exit)", over);
                FrameCapture.request("qa_map_icons_town_overlay");
            });
            // A second overlay frame elsewhere: the icons keep their size.
            walkToWaypointSteps("back beside the waypoint, overlay on");
            then(1, () -> {
                noteMarks("AC3 overlay frame 2 (beside the waypoint):");
                noteDoorSizes("overlay frame 2 (beside the waypoint)", overlay().getMarks());
                noteMinimapWaypoint("AC4 (again)");
                note("AC1 minimap marks over the three frames: the doors to 1_1_2 (minimap_a) and 1_1_1 (minimap_b) and"
                        + " the waypoint (before) are each drawn where the panel holds them; the two doors are "
                        + distanceTiles() + " tiles apart, the panel shows " + Minimap.SIZE / ExploredArea.PIXELS_PER_TILE
                        + " tiles across, so they never fit in it together");
            });
        }

        // Script steps: walks to a few tiles off an exit's middle (dx, dy tiles), into the zone.
        private void walkToExitSteps(String target, int dx, int dy) {
            then(1, () -> {
                ZoneMap.Exit to = exitTo(target);
                int tileSize = zone.getInstance().getMap().getTileSize();
                double[] spot = walkableNear(zone.getInstance().getMap(), to.getCentreX() + dx * tileSize,
                        to.getCentreY() + dy * tileSize);
                zone.walkTo(spot[0], spot[1]);
            });
            thenWhen(() -> zone.getWalkTarget() == null, 4, () -> {
                ZoneMap.Exit to = exitTo(target);
                note(String.format(Locale.ROOT, "walked toward the exit to %s: player at (%s), %.0f px from its middle",
                        target, feet(), Math.hypot(player.getFeetX() - to.getCentreX(), player.getFeetY() - to.getCentreY())));
            });
        }

        // AC4: the minimap's waypoint icon against the waypoint's world position.
        private void noteMinimapWaypoint(String label) {
            double[] spot = zone.getWaypointSpot();
            double[] expected = onMinimap(spot[0], spot[1]);
            MapMarks.Mark drawn = null;
            for (MapMarks.Mark mark : minimapMarks()) {
                if (mark.kind().equals(MapMarks.WAYPOINT)) {
                    drawn = mark;
                }
            }
            double off = drawn == null ? Double.NaN : Math.hypot(drawn.x() - expected[0], drawn.y() - expected[1]);
            note(String.format(Locale.ROOT, "%s minimap waypoint: expected centre (%.1f, %.1f), drawn centre %s, %s;"
                            + " off by %.1f px (within 2 = %b), size within 32 x 37 = %b", label, expected[0], expected[1],
                    drawn == null ? "none" : "(" + drawn.x() + ", " + drawn.y() + ")",
                    drawn == null ? "-" : drawn.width() + " x " + drawn.height() + " px", off, off <= 2,
                    drawn != null && drawn.width() <= 32 && drawn.height() <= 37));
        }

        private String spotOf(String target) {
            ZoneMap.Exit to = exitTo(target);
            double[] at = onMinimap(to.getCentreX(), to.getCentreY());
            return String.format(Locale.ROOT, "(%.0f, %.0f)", at[0], at[1]);
        }

        private String distanceTiles() {
            ZoneMap.Exit a = exitTo(STRAND);
            ZoneMap.Exit b = exitTo(COAST);
            return String.format(Locale.ROOT, "%.0f", Math.hypot(a.getCentreX() - b.getCentreX(), a.getCentreY()
                    - b.getCentreY()) / zone.getInstance().getMap().getTileSize());
        }
    }

    // AC5: the Strand, along the way to its exit: one door, no waypoint, on both maps.
    static class MapIconsStrand extends MapIconsScript {
        @Override
        protected String name() {
            return "qa_map_icons_strand";
        }

        @Override
        protected void script() {
            then(1, () -> {
                note("in " + game.getCurrentAreaId() + " (The Twilight Strand, where the scenarios start); waypoint spot = "
                        + ScenarioSupport.xy(zone.getWaypointSpot()));
                noteIcons();
                findWay();
            });
            hopSteps();
            then(3, () -> {
            });
            then(1, () -> {
                noteExits("AC5");
                List<MapMarks.Mark> mini = minimapMarks();
                note(String.format(Locale.ROOT, "AC5 minimap: door marks %d (= 1: %b), waypoint marks %d (= 0: %b); %s",
                        count(mini, MapMarks.DOOR), count(mini, MapMarks.DOOR) == 1, count(mini, MapMarks.WAYPOINT),
                        count(mini, MapMarks.WAYPOINT) == 0, describeMarks(mini)));
                noteDoorSizes("Strand minimap", mini);
                FrameCapture.request("qa_map_icons_strand_minimap");
            });
            showOverlay(true);
            then(3, () -> {
            });
            then(1, () -> {
                List<MapMarks.Mark> over = overlay().getMarks();
                note(String.format(Locale.ROOT, "AC5 overlay: door marks %d (= 1: %b), waypoint marks %d (= 0: %b); %s",
                        count(over, MapMarks.DOOR), count(over, MapMarks.DOOR) == 1, count(over, MapMarks.WAYPOINT),
                        count(over, MapMarks.WAYPOINT) == 0, describeMarks(over)));
                noteDoorSizes("Strand overlay", over);
                FrameCapture.request("qa_map_icons_strand_overlay");
            });
        }
    }

    // AC7: the town with both maps open and the player walking back and forth for 300 updates.
    static class MapIconsFrameTime extends MapIconsScript {
        private static final int LEG_UPDATES = 60;
        private static final int LEGS = 5;
        // The walk goes this far each side of a point this far above the waypoint (px).
        private static final double WALK_HALF = 200;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int entriesBefore;
        private java.awt.image.BufferedImage doorBefore;
        private java.awt.image.BufferedImage waypointBefore;

        @Override
        protected String name() {
            return "qa_map_icons_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
            });
            // Test setup: the player is put by each exit for a moment, so both doors are explored
            // and drawn during the walk.
            for (String target : new String[]{STRAND, "1_1_2"}) {
                then(4, () -> {
                    ZoneMap.Exit to = exitTo(target);
                    double[] spot = walkableNear(zone.getInstance().getMap(), to.getCentreX(), to.getCentreY() + 200);
                    player.placeAt(spot[0], spot[1]);
                    player.stop();
                });
            }
            then(4, () -> {
                // Between the waypoint and the middle of the island: the waypoint and the Coast's door both on the
                // overlay, the waypoint on the minimap.
                double[] waypoint = zone.getWaypointSpot();
                double[] spot = walkableNear(zone.getInstance().getMap(), waypoint[0], waypoint[1] - WALK_HALF);
                player.placeAt(spot[0], spot[1]);
                player.stop();
                paintGroundAround(zone, player);
            });
            showOverlay(true);
            then(10, () -> {
            });
            then(1, () -> {
                note("both maps open: minimap visible = " + game.getMinimap().isVisible() + ", overlay visible = "
                        + overlay().isVisible() + "; explored exits " + zone.getInstance().getExplored().getExploredExits().size());
                noteMarks("AC7 at the start:");
                entriesBefore = overlay().getMarkEntriesMade();
                doorBefore = iconOf(overlay().getMarks(), MapMarks.DOOR);
                waypointBefore = iconOf(overlay().getMarks(), MapMarks.WAYPOINT);
            });
            for (int i = 0; i < LEGS; i++) {
                boolean out = i % 2 == 0;
                then(LEG_UPDATES, () -> {
                    gathering = frames;
                    double[] waypoint = zone.getWaypointSpot();
                    double[] spot = walkableNear(zone.getInstance().getMap(), waypoint[0] + (out ? WALK_HALF : -WALK_HALF),
                            waypoint[1] - WALK_HALF);
                    zone.walkTo(spot[0], spot[1]);
                });
            }
            then(1, () -> {
                gathering = null;
                List<Double> counted = frames.subList(0, Math.min(300, frames.size()));
                double total = 0;
                double slowest = 0;
                for (double value : counted) {
                    total += value;
                    slowest = Math.max(slowest, value);
                }
                double average = total / Math.max(1, counted.size());
                note(frameTimeSummary("AC7 both maps open, walking back and forth", counted));
                note(String.format(Locale.ROOT, "AC7 over %d updates: average %.2f ms (under 25 = %b), slowest %.2f ms"
                        + " (none over 100 = %b)", counted.size(), average, average < 25, slowest, slowest <= 100));
                noteMarks("AC7 at the end:");
                int entriesAfter = overlay().getMarkEntriesMade();
                java.awt.image.BufferedImage doorAfter = iconOf(overlay().getMarks(), MapMarks.DOOR);
                java.awt.image.BufferedImage waypointAfter = iconOf(overlay().getMarks(), MapMarks.WAYPOINT);
                note("AC7 overlay map: mark entries made during the 300 frames = " + (entriesAfter - entriesBefore)
                        + " (" + entriesBefore + " before, " + entriesAfter + " after; 0 new objects for the icons = "
                        + (entriesAfter == entriesBefore) + ")");
                boolean same = doorBefore != null && doorBefore == doorAfter && waypointBefore != null
                        && waypointBefore == waypointAfter;
                note("AC7 icon images loaded or scaled during the 300 frames = " + (same ? 0 : "unknown") + " (the door and"
                        + " waypoint pictures drawn at the end are the very ones drawn at the start = " + same
                        + "; MapMarks loads each once, when the class is first used)");
                FrameCapture.request("qa_map_icons_frame_time");
            });
        }

        private static java.awt.image.BufferedImage iconOf(List<MapMarks.Mark> marks, String kind) {
            for (MapMarks.Mark mark : marks) {
                if (mark.kind().equals(kind)) {
                    return mark.icon();
                }
            }
            return null;
        }
    }
}
