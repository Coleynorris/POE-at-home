package scenarios;

import Exile.world.Container;
import Exile.actors.Creature;
import Exile.world.WaypointObject;
import Exile.ui.WorldPanel;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.pointAtWorld;

// The capture scenarios of spec 076-town-waypoint:
// Draw the waypoint in Lioneye's Watch and open the world panel by clicking it.
public final class Spec076TownWaypoint {
    private Spec076TownWaypoint() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("waypoint_town", WaypointTown::new);
        registry.register("waypoint_hover", WaypointHover::new);
        registry.register("waypoint_click", WaypointClick::new);
    }

    // Spec 076: the waypoint stone of Lioneye's Watch, drawn at the map's mark, named on hover,
    // and clicked to open the world panel.
    abstract static class WaypointScript extends PortalScript {
        protected WaypointObject waypoint;
        protected double[] mark;

        // To the town; the stone and the map's mark found.
        protected void toTown() {
            goTo(TOWN);
            then(1, () -> {
                waypoint = zone.getWaypointObject();
                mark = mark(zone.getInstance().getMap(), "waypoint");
                if (waypoint == null) {
                    throw new IllegalStateException("No waypoint object in " + zone.getArea().getId());
                }
                note(String.format(java.util.Locale.ROOT, "waypoint object at ground (%d, %d), the map's mark"
                                + " waypoint=%.0f,%.0f: difference %.1f px (equal = %b); kind %s, name \"%s\"",
                        waypoint.getGroundX(), waypoint.getGroundY(), mark[0], mark[1],
                        Math.hypot(waypoint.getGroundX() - mark[0], waypoint.getGroundY() - mark[1]),
                        waypoint.getGroundX() == Math.round(mark[0]) && waypoint.getGroundY() == Math.round(mark[1]),
                        waypoint.getKind(), waypoint.getName()));
            });
        }

        // The player, stopped, on open ground that far from the mark, left or right of it first,
        // from where his route reaches the ring's edge.
        protected void standFromWaypoint(double distance) {
            java.util.List<Double> angles = new java.util.ArrayList<>();
            for (int turn = 0; turn <= 60; turn += 5) {
                angles.addAll(java.util.List.of(180.0 + turn, 180.0 - turn, (double) turn, 360.0 - turn));
            }
            for (double degrees : angles) {
                double x = waypoint.getFootX() + Math.cos(Math.toRadians(degrees)) * distance;
                double y = waypoint.getFootY() + Math.sin(Math.toRadians(degrees)) * distance;
                double[] edge = edgeToward(x, y);
                if (!zone.isOpenGround(x, y) || zone.routeShortfall(x, y, edge[0], edge[1]) > 40) {
                    continue;
                }
                placePlayer(x, y);
                note(String.format(java.util.Locale.ROOT, "player put at (%.0f, %.0f), %.0f px from the mark",
                        x, y, markDistance()));
                return;
            }
            throw new IllegalStateException("No open ground " + distance + " px from the waypoint");
        }

        // The point just outside the ring toward a world point (where a body there can stand).
        protected double[] edgeToward(double x, double y) {
            double angle = Math.atan2(y - waypoint.getFootY(), x - waypoint.getFootX());
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double rx = WaypointObject.FOOT_RADIUS_X;
            double ry = WaypointObject.FOOT_RADIUS_Y;
            double edge = rx * ry / Math.hypot(ry * cos, rx * sin) + 20;
            return new double[]{waypoint.getFootX() + cos * edge, waypoint.getFootY() + sin * edge};
        }

        protected double markDistance() {
            return Math.hypot(mark[0] - player.getFeetX(), mark[1] - player.getFeetY());
        }

        // The player's width as drawn now: his picture alone on a see-through image, the
        // columns with a solid pixel (alpha over 40) counted from the first to the last.
        protected int playerDrawnWidth() {
            java.awt.image.BufferedImage alone = new java.awt.image.BufferedImage(400, 400,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = alone.createGraphics();
            graphics.translate(200 - player.getFeetX(), 320 - player.getFeetY());
            player.draw(new Engine.Canvas(graphics));
            graphics.dispose();
            int first = -1;
            int last = -1;
            for (int x = 0; x < alone.getWidth(); x++) {
                for (int y = 0; y < alone.getHeight(); y++) {
                    if ((alone.getRGB(x, y) >>> 24) > 40) {
                        first = first < 0 ? x : first;
                        last = x;
                        break;
                    }
                }
            }
            return first < 0 ? 0 : last - first + 1;
        }

        // True if the player's feet are inside the ring's blocked ground.
        protected boolean feetInside() {
            return waypoint.edgeDistance(player.getFeetX(), player.getFeetY()) == 0;
        }

        protected java.awt.Point ringOnScreen() {
            return new java.awt.Point(zone.getCamera().toScreenX(waypoint.getGroundX()),
                    zone.getCamera().toScreenY(waypoint.getGroundY()));
        }
    }

    // AC1, AC6, AC9: the stone 250 px from the player, the mouse away; its art's sizes and
    // sources; 300 updates of the town's frame times.
    static class WaypointTown extends WaypointScript {
        private final java.util.List<Double> arrival = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "waypoint_town";
        }

        @Override
        protected void script() {
            // The frames from the travel on include the one that loads the town and builds the stone.
            then(1, () -> gathering = arrival);
            toTown();
            then(1, () -> {
                gathering = null;
                standFromWaypoint(250);
            });
            then(5, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            then(1, () -> {
                java.awt.Point ring = ringOnScreen();
                int playerWidth = playerDrawnWidth();
                note(String.format(java.util.Locale.ROOT, "AC1 the stone's centre on the screen (%d, %d), on screen = %b;"
                                + " picture %d x %d px drawn at world (%d, %d), its centre pixel (%d, %d) on the mark;"
                                + " disc %d px across, carved ring (blocked ground) %d x %d px; the player %.0f px from the"
                                + " mark, drawn %d px wide (his picture's solid columns, facing %s) and %d px tall (head"
                                + " height); disc width / player width = %.2f, ring width / player width = %.2f",
                        ring.x, ring.y, ring.x >= 0 && ring.x < 1920 && ring.y >= 0 && ring.y < 1080,
                        waypoint.getPictureWidth(), waypoint.getPictureHeight(), waypoint.getX(), waypoint.getY(),
                        waypoint.getGroundX() - waypoint.getX(), waypoint.getGroundY() - waypoint.getY(),
                        waypoint.getPictureWidth(), 2 * WaypointObject.FOOT_RADIUS_X, 2 * WaypointObject.FOOT_RADIUS_Y,
                        markDistance(), playerWidth, player.getFacing(), player.getHeadHeight(),
                        (double) waypoint.getPictureWidth() / playerWidth,
                        2.0 * WaypointObject.FOOT_RADIUS_X / playerWidth));
                note(String.format(java.util.Locale.ROOT, "AC6 sprite %d x %d px as drawn (the round disc of %s, scale"
                                + " %.2f, its square paving left out); model %.2f x %.2f x %.2f m (the mesh's bounding box);"
                                + " mesh %s, texture %s; still blue glow on the band %.2f-%.2f m of the town's glow mesh %s;"
                                + " placeholder drawing = false; art unverified: the town's own ring is part of its ground"
                                + " tiles (beachencampment_v01_01 .tgm, which the tools only read as a bounding box), so the"
                                + " game's Act 1 waypoint mesh is drawn with the town's waypoint texture (material"
                                + " Act3/waypointc.mat of the town tile)",
                        waypoint.getPictureWidth(), waypoint.getPictureHeight(), WaypointObject.ART, WaypointObject.SCALE,
                        WaypointObject.MODEL_SIZE_METRES[0], WaypointObject.MODEL_SIZE_METRES[1],
                        WaypointObject.MODEL_SIZE_METRES[2], WaypointObject.MESH, WaypointObject.TEXTURE,
                        WaypointObject.GLOW_INNER_METRES, WaypointObject.GLOW_OUTER_METRES, WaypointObject.GLOW_MESH));
                note("AC1 drawn flat (under the characters) = " + waypoint.isFlat() + ", lit up = " + waypoint.isLitUp()
                        + ", mouse at " + game.getMouse().getX() + "," + game.getMouse().getY());
                FrameCapture.request("waypoint_town");
            });
            then(1, () -> gathering = frames);
            then(300, () -> {
            });
            then(1, () -> {
                gathering = null;
                java.util.List<Double> town = frames.subList(0, Math.min(300, frames.size()));
                double total = 0;
                for (double each : town) {
                    total += each;
                }
                double average = town.isEmpty() ? 0 : total / town.size();
                double slowest = VendorSellScript.slowest(town);
                note(String.format(java.util.Locale.ROOT, "AC9 %d updates in the town by the stone: average %.2f ms"
                                + " (under 16.7 = %b), slowest %.2f ms (under 50 = %b)", town.size(), average,
                        average < 16.7, slowest, slowest < 50));
                double arrivalSlowest = VendorSellScript.slowest(arrival);
                note(String.format(java.util.Locale.ROOT, "AC9 %d updates from the travel to the town (the load that"
                                + " builds the stone) to the arrival: slowest %.2f ms (under 50 = %b); over 50 ms: %s",
                        arrival.size(), arrivalSlowest, arrivalSlowest < 50, slowFrames(arrival, 50)));
            });
        }
    }

    // AC2: the mouse over the ring, its label and the brighter picture.
    static class WaypointHover extends WaypointScript {
        @Override
        protected String name() {
            return "waypoint_hover";
        }

        @Override
        protected void script() {
            toTown();
            then(1, () -> standFromWaypoint(250));
            then(5, () -> pointAtWorld(waypoint.getGroundX(), waypoint.getGroundY()));
            then(10, () -> {
            });
            then(1, () -> {
                Container under = zone.containerAt(game.getMouse().getX(), game.getMouse().getY());
                java.awt.Rectangle label = waypoint.labelBounds();
                int labelTop = zone.getCamera().toScreenY(label.y);
                int labelBottom = labelTop + label.height;
                int ringTop = zone.getCamera().toScreenY(waypoint.getY());
                int labelLeft = zone.getCamera().toScreenX(label.x);
                note(String.format(java.util.Locale.ROOT, "AC2 mouse at (%d, %d): object under it \"%s\" (the waypoint"
                                + " = %b); label \"%s\" at screen (%d, %d) %d x %d, its bottom %d above the stone's top edge"
                                + " %d (no overlap = %b); label on the screen and above the HUD (life text near y 840) = %b;"
                                + " picture lit up = %b", game.getMouse().getX(), game.getMouse().getY(),
                        under == null ? "none" : under.getName(), under == waypoint, waypoint.getName(), labelLeft,
                        labelTop, label.width, label.height, labelBottom, ringTop, labelBottom <= ringTop,
                        labelLeft >= 0 && labelTop >= 0 && labelLeft + label.width <= 1920 && labelBottom < 840,
                        waypoint.isLitUp()));
                FrameCapture.request("waypoint_hover");
            });
            // Over a window nothing shows: the world panel opened (U), the mouse where it covers the world.
            then(1, () -> game.getGamePad().press(KeyEvent.VK_U));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_U));
            then(2, () -> {
                WorldPanel window = zone.getWorldPanel();
                game.getMouse().placeAt(window.getLeft() + window.getWidth() / 2, window.getTop() + window.getHeight() / 2);
            });
            then(2, () -> {
                Container under = zone.containerAt(game.getMouse().getX(), game.getMouse().getY());
                note("AC2 over the open world panel at " + game.getMouse().getX() + "," + game.getMouse().getY()
                        + ": object under the mouse = " + (under == null ? "none" : under.getName())
                        + ", waypoint lit up = " + waypoint.isLitUp() + " (nothing shows = "
                        + (under == null && !waypoint.isLitUp()) + ")");
            });
            then(1, () -> game.getGamePad().press(KeyEvent.VK_U));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_U));
        }
    }

    // AC3-AC5, AC8: a click from 400 px walks to the ring and opens the world panel; a walk
    // ordered onto the ring stops at its edge; the Strand has no stone.
    static class WaypointClick extends WaypointScript {
        private int swingsBefore;
        private int warcriesBefore;
        private int usesBefore;
        private boolean attacked;
        private boolean feetEverInside;
        private double clickDistance;
        private double[] beside;

        @Override
        protected String name() {
            return "waypoint_click";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (player != null && waypoint != null && zone != null && zone.getWaypointObject() == waypoint) {
                attacked |= player.getState() == Creature.State.ATTACK;
                feetEverInside |= feetInside();
            }
        }

        @Override
        protected void script() {
            toTown();
            then(1, () -> standFromWaypoint(400));
            then(5, () -> pointAtWorld(waypoint.getGroundX(), waypoint.getGroundY()));
            then(1, () -> {
                clickDistance = markDistance();
                swingsBefore = zone.getCombat().getLog().getSwingCount();
                warcriesBefore = zone.getCombat().getLog().getWarcriesCast();
                usesBefore = zone.getWaypointUses();
                attacked = false;
                feetEverInside = false;
                game.getMouse().setLeftPressed(true);
            });
            then(1, () -> note(String.format(java.util.Locale.ROOT, "click on the stone from %.0f px: waypoint target = %b,"
                            + " walking = %b, world panel open right after the click = %b", clickDistance,
                    zone.getContainerTarget() == waypoint, zone.getWalkTarget() != null, zone.getWorldPanel().isOpen())));
            then(1, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone.getWorldPanel().isOpen(), 1, () -> {
                WorldPanel panel = zone.getWorldPanel();
                double opened = zone.getLastWaypointUseDistance();
                note(String.format(java.util.Locale.ROOT, "AC3 panel opened by click = %b; the player's distance to the"
                                + " mark when it opened %.1f px (at most 160 = %b, at least the footprint radius %d..%d px ="
                                + " %b; the edge of the ring toward him %.1f px away); travel mode = %b",
                        zone.getWaypointUses() > usesBefore, opened, opened <= 160,
                        WaypointObject.FOOT_RADIUS_Y, WaypointObject.FOOT_RADIUS_X,
                        opened >= Math.min(WaypointObject.FOOT_RADIUS_X, WaypointObject.FOOT_RADIUS_Y),
                        waypoint.edgeDistance(player.getFeetX(), player.getFeetY()), panel.isTravelMode()));
                note(String.format(java.util.Locale.ROOT, "AC3 the mark's world position (%.0f, %.0f), the object's"
                                + " (%d, %d): difference %.1f px", mark[0], mark[1], waypoint.getGroundX(),
                        waypoint.getGroundY(), Math.hypot(waypoint.getGroundX() - mark[0], waypoint.getGroundY() - mark[1])));
                for (WorldPanel.PinView pin : panel.getPins()) {
                    if (pin.areaId().equals(TOWN)) {
                        note("AC3 the panel's current area = " + zone.getArea().getId() + " (" + zone.getArea().getName()
                                + "), its pin " + pin.state() + " at " + pin.x() + "," + pin.y()
                                + " with the player figure over it");
                    }
                }
                note(String.format(java.util.Locale.ROOT, "AC5 click used by the ring never attacked = %b (swings %d ->"
                                + " %d, warcries %d -> %d, attack state seen = %b); feet inside the ring during the walk = %b",
                        !attacked && zone.getCombat().getLog().getSwingCount() == swingsBefore && zone.getCombat().getLog().getWarcriesCast() == warcriesBefore,
                        swingsBefore, zone.getCombat().getLog().getSwingCount(), warcriesBefore, zone.getCombat().getLog().getWarcriesCast(), attacked,
                        feetEverInside));
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            then(5, () -> FrameCapture.request("waypoint_click"));
            // A second click on the stone while the panel is open: it stays open, nothing else.
            then(2, () -> {
                swingsBefore = zone.getCombat().getLog().getSwingCount();
                clickDistance = markDistance();
                pointAtWorld(waypoint.getGroundX(), waypoint.getGroundY());
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(20, () -> {
            });
            then(1, () -> note(String.format(java.util.Locale.ROOT, "second click on the stone with the panel open: panel"
                            + " still open = %b, travel mode = %b, swings %d -> %d, attacked = %b, the player moved %.1f px",
                    zone.getWorldPanel().isOpen(), zone.getWorldPanel().isTravelMode(), swingsBefore, zone.getCombat().getLog().getSwingCount(),
                    attacked, Math.abs(markDistance() - clickDistance))));
            then(1, () -> {
                zone.getWorldPanel().close();
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            // AC4: a walk ordered to the ring's centre, from 250 px.
            then(1, () -> {
                standFromWaypoint(250);
                feetEverInside = false;
            });
            then(1, () -> zone.walkTo(waypoint.getFootX(), waypoint.getFootY()));
            then(180, () -> {
            });
            then(1, () -> {
                double edge = waypoint.edgeDistance(player.getFeetX(), player.getFeetY());
                note(String.format(java.util.Locale.ROOT, "AC4 walk to the ring's centre: stopped %.1f px from the mark,"
                                + " %.1f px from the ring's edge; feet ever inside the ring = %b; walking onto the ring"
                                + " blocked = %b", markDistance(), edge, feetEverInside, !feetEverInside && edge > 0));
                // 100 px out from the ring's edge, on open ground the player's route reaches.
                beside = null;
                for (int degrees : new int[]{90, 135, 45, 180, 0, 225, 315, 270}) {
                    double angle = Math.toRadians(degrees);
                    double cos = Math.cos(angle);
                    double sin = Math.sin(angle);
                    double rx = WaypointObject.FOOT_RADIUS_X;
                    double ry = WaypointObject.FOOT_RADIUS_Y;
                    double out = rx * ry / Math.hypot(ry * cos, rx * sin) + 100;
                    double x = waypoint.getFootX() + cos * out;
                    double y = waypoint.getFootY() + sin * out;
                    if (zone.isOpenGround(x, y) && zone.routeShortfall(player.getFeetX(), player.getFeetY(), x, y) < 1) {
                        beside = new double[]{x, y};
                        break;
                    }
                }
                if (beside == null) {
                    throw new IllegalStateException("No open ground 100 px beside the waypoint");
                }
                zone.walkTo(beside[0], beside[1]);
            });
            then(180, () -> {
            });
            then(1, () -> {
                double off = Math.hypot(player.getFeetX() - beside[0], player.getFeetY() - beside[1]);
                note(String.format(java.util.Locale.ROOT, "AC4 walk to (%.0f, %.0f), 100 px beside the ring: the feet ended"
                                + " at (%.1f, %.1f), %.1f px from it (within the walk's 6 px arrival distance,"
                                + " ZoneScene.ARRIVAL_DISTANCE: not blocked = %b)", beside[0], beside[1], player.getFeetX(),
                        player.getFeetY(), off, off <= 6));
            });
            goTo(STRAND);
            then(1, () -> {
                int count = 0;
                for (Container container : zone.getInstance().getContainers()) {
                    count += container instanceof WaypointObject ? 1 : 0;
                }
                note("AC8 waypoint objects in the Strand = " + count + " (the Strand's map has no waypoint= mark: "
                        + (zone.getWaypointSpot() == null) + ")");
            });
        }
    }
}
