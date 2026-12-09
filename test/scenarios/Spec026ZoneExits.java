package scenarios;

import Exile.world.AreaInstance;
import Exile.actors.Hillock;
import Exile.world.InstanceCache;
import Exile.actors.Monster;
import Exile.actors.MonsterPack;
import Exile.combat.PlayerCombat;
import Exile.world.ZoneExits;
import Exile.world.ZoneMap;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.isWalkable;

// The capture scenarios of spec 026-zone-exits:
// Zone exits take the player to the next area through a loading screen with the area's picture.
public final class Spec026ZoneExits {
    private Spec026ZoneExits() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("zone_exit_gate", ZoneExitGate::new);
        registry.register("zone_exit_hover", ZoneExitHover::new);
        registry.register("zone_exit_travel", ZoneExitTravel::new);
    }

    // AC2, AC5: the Strand's gate with Hillock alive, then after his death.
    static class ZoneExitGate extends ExitScript {
        private double beforeX;
        private double beforeY;
        private String distanceBefore;

        @Override
        protected String name() {
            return "zone_exit_gate";
        }

        @Override
        protected void script() {
            then(1, () -> {
                note("Hillock alive = " + !hillock.isDead() + ", flag " + PlayerCombat.KILLED_HILLOCK + " = "
                        + game.getQuestFlags().has(PlayerCombat.KILLED_HILLOCK));
                standFromExit(300);
            });
            then(5, () -> {
                timingHover = true;
                pointAtExit(exit);
            });
            then(1, () -> {
                noteLabel("AC2 hover");
                note("AC2 exit open = " + zone.getExits().describeExitOpen(exit));
                note("gate locked while Hillock alive = " + String.valueOf(zone.getExits().exitClosedReason(exit)).startsWith("locked"));
                FrameCapture.request("zone_exit_gate_label");
            });
            then(2, () -> {
                beforeX = player.getFeetX();
                beforeY = player.getFeetY();
                note("AC5 click on the closed exit: area " + game.getCurrentAreaId() + ", feet " + feet());
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(30, () -> {
            });
            then(1, () -> {
                double moved = Math.hypot(player.getFeetX() - beforeX, player.getFeetY() - beforeY);
                note(String.format(java.util.Locale.ROOT, "AC5 33 updates after the click: moved = %b (%.1f px), feet %s,"
                        + " area %s (unchanged = %b), walking = %b, line \"%s\" (shown %d updates = 2 s)", moved > 0.5,
                        moved, feet(), game.getCurrentAreaId(), "1_1_1".equals(game.getCurrentAreaId()),
                        zone.getWalkTarget() != null, zone.getClosedLine(), ZoneExits.CLOSED_LINE_UPDATES));
                FrameCapture.request("zone_exit_gate");
            });
            thenWhen(() -> zone.getClosedLine() == null, 1, () -> note("the closed-gate line is gone again"));
            then(1, () -> {
                timingHover = false;
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                killHillock();
            });
            then(40, () -> note("AC5 Hillock killed: dead = " + hillock.isDead() + ", flag "
                    + PlayerCombat.KILLED_HILLOCK + " = " + game.getQuestFlags().has(PlayerCombat.KILLED_HILLOCK)
                    + "; gate locked = " + String.valueOf(zone.getExits().exitClosedReason(exit)).startsWith("locked")
                    + ", exit open = " + zone.getExits().describeExitOpen(exit) + ", gatekeeper's line \"" + zone.getOpenLine()
                    + "\" (shown " + ZoneExits.OPEN_LINE_UPDATES + " updates = 4 s)"));
            then(2, () -> {
                note("AC5 41 updates after the kill the line still shows: \"" + zone.getOpenLine() + "\"");
                FrameCapture.request("zone_exit_gate_open");
            });
            then(2, () -> {
                timingHover = true;
                pointAtExit(exit);
            });
            then(1, () -> {
                distanceBefore = exitDistance();
                note("AC5 click on the open exit: distance to the exit before = " + distanceBefore + " px, area "
                        + game.getCurrentAreaId());
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(25, () -> {
            });
            then(1, () -> {
                timingHover = false;
                if (zone == null) {
                    note("AC5 the player already reached the exit (loading)");
                    return;
                }
                note("AC5 28 updates after the click: distance to the exit after = " + exitDistance()
                        + " px (before " + distanceBefore + "), walking to the exit = " + (zone.getExits().getExitTarget() == exit)
                        + ", line \"" + zone.getOpenLine() + "\" left");
                noteHoverFrames();
            });
        }
    }

    // AC1: the exit's label with Hillock dead, and none once the mouse leaves it.
    static class ZoneExitHover extends ExitScript {
        @Override
        protected String name() {
            return "zone_exit_hover";
        }

        @Override
        protected void script() {
            then(1, this::killHillock);
            // After the gatekeeper's line and the quest banner are over (zone_exit_gate shows them).
            thenWhen(() -> zone.getOpenLine() == null && zone.getQuestTracker().getBanner() == null
                    && zone.getQuestTracker().getQueued() == 0, 1, () -> {
                note("Hillock dead = " + hillock.isDead() + ", flag " + PlayerCombat.KILLED_HILLOCK + " = "
                        + game.getQuestFlags().has(PlayerCombat.KILLED_HILLOCK) + "; the gatekeeper's line and the quest"
                        + " banner are over");
                standFromExit(300);
            });
            then(5, () -> {
                timingHover = true;
                pointAtExit(exit);
            });
            then(1, () -> {
                noteLabel("AC1 hover");
                note("AC1 exit open = " + zone.getExits().describeExitOpen(exit));
                FrameCapture.request("zone_exit_hover");
            });
            then(2, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            then(2, () -> {
                timingHover = false;
                noteLabel("AC1 mouse moved off the exit");
                FrameCapture.request("zone_exit_hover_off");
                noteHoverFrames();
            });
        }
    }

    // AC3, AC4, AC6, AC7: through the open gate to the town, its two exits (the beach one open
    // since spec 074, the Coast one with no map), then the Strand again through the instance cache.
    static class ZoneExitTravel extends ExitScript {
        private AreaInstance strand;
        private java.util.List<MonsterPack> packsBefore;
        private boolean hillockDeadBefore;
        private boolean loadingShot;
        private int loadingUpdatesSeen;
        private final java.util.List<Double> afterArrival = new java.util.ArrayList<>();
        private boolean measuring;
        private ZoneMap.Exit leftExit;
        private ZoneMap.Exit rightExit;
        private double beforeX;
        private double beforeY;

        @Override
        protected String name() {
            return "zone_exit_travel";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (measuring) {
                afterArrival.add(game.getLastFrameMillis());
            }
            // The loading screen as it shows: one shot 10 updates in, and its updates counted.
            if (game != null && this.game != null && game.getCurrentZone() == null && strand != null) {
                Engine.LoadingScene loading = game.getLastLoadingScreen();
                loadingUpdatesSeen = Math.max(loadingUpdatesSeen, loading.getUpdates());
                if (!loadingShot && loading.getUpdates() == 10) {
                    loadingShot = true;
                    FrameCapture.request("zone_exit_loading");
                }
            }
        }

        @Override
        protected void script() {
            then(1, this::killHillock);
            then(1, () -> {
                strand = zone.getInstance();
                packsBefore = new java.util.ArrayList<>(strand.getPacks());
                hillockDeadBefore = hillock.isDead();
                standFromExit(300);
            });
            then(5, () -> {
                timingHover = true;
                pointAtExit(exit);
            });
            then(1, () -> {
                noteLabel("hover before the click");
                note("AC3 area before = " + game.getCurrentAreaId() + ", exit open = " + zone.getExits().describeExitOpen(exit)
                        + ", distance to the exit " + exitDistance() + " px");
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> {
                timingHover = false;
                note("AC3 the player reached the exit tile: the loading screen shows (standing on it without a"
                        + " click loads nothing: the zone only travels for a clicked exit)");
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            thenWhen(() -> zone != null, 30, () -> {
                Engine.LoadingScene loading = game.getLastLoadingScreen();
                note("AC3 area after = " + game.getCurrentAreaId() + " (" + zone.getArea().getName() + ")");
                note("AC3 loading picture = " + (loading.getPictureName() == null ? "none" : loading.getPictureName()
                        + " (resources/poe/ui/loading/" + loading.getPictureName() + ".png, T:worldareas r4 LoadingScreens"
                        + " LionEyesWatch.dds)") + ", loading screen shown " + loadingUpdatesSeen + " updates (>= "
                        + ExileGame.LOADING_MIN_UPDATES + " = " + (loadingUpdatesSeen >= ExileGame.LOADING_MIN_UPDATES)
                        + "), shot zone_exit_loading taken at update 10 = " + loadingShot);
                note("exits of " + zone.getArea().getId() + ": " + describeExits(zone));
            });
            then(301, () -> {
                ZoneMap map = zone.getInstance().getMap();
                double[] entrance = map.entranceFrom("1_1_1");
                Engine.Camera camera = zone.getCamera();
                note(String.format(java.util.Locale.ROOT, "AC4 feet (%.0f, %.0f); the map's entrance from 1_1_1 is"
                                + " (%.0f, %.0f) (entrance.1_1_1=P, the spawn at tile 32,67), %.0f px away; walkable = %b (tile '%c', open"
                                + " ground %b); on screen at (%d, %d), camera at (%d, %d) on a %d x %d world (centred on him,"
                                + " held at the map's edges)", player.getFeetX(), player.getFeetY(), entrance[0], entrance[1],
                        Math.hypot(player.getFeetX() - entrance[0], player.getFeetY() - entrance[1]),
                        map.isWalkable(player.getFeetX(), player.getFeetY()) && zone.isOpenGround(player.getFeetX(),
                                player.getFeetY()), map.tileAt(player.getFeetX(), player.getFeetY()),
                        zone.isOpenGround(player.getFeetX(), player.getFeetY()), camera.toScreenX(player.getFeetX()),
                        camera.toScreenY(player.getFeetY()), camera.getX(), camera.getY(), map.getWorldWidth(),
                        map.getWorldHeight()));
                FrameCapture.request("zone_exit_arrived");
                measuring = true;
            });
            then(1, () -> {
                measuring = false;
                // The first is the frame before measuring started.
                java.util.List<Double> frames = afterArrival.subList(1, afterArrival.size());
                note(frameTimeSummary("AC7 300 updates after arrival", frames));
                note(frameLimits("AC7 after arrival", frames));
                java.util.List<ZoneMap.Exit> exits = zone.getInstance().getMap().getExits();
                leftExit = exits.get(0);
                rightExit = exits.get(exits.size() - 1);
                timingHover = true;
                pointAtExit(leftExit);
            });
            then(1, () -> {
                noteLabel("AC6 left exit hover");
                beforeX = player.getFeetX();
                beforeY = player.getFeetY();
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            // The road back to the Strand is open (spec 074): the click sends the player walking
            // to it. strand_town_round_trip takes it; here the walk is called off after a few
            // steps so the rest of this scenario stays in the town.
            then(10, () -> {
            });
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "AC6 left exit (to %s): open = %s, line \"%s\", walking to it ="
                                + " %b (moved %.1f px), area %s", leftExit.getTarget(), zone.getExits().describeExitOpen(leftExit),
                        zone.getClosedLine(), zone.getExits().getExitTarget() == leftExit,
                        Math.hypot(player.getFeetX() - beforeX, player.getFeetY() - beforeY), game.getCurrentAreaId()));
                zone.walkTo(player.getFeetX(), player.getFeetY());
                FrameCapture.request("zone_exit_town_left");
            });
            // Lioneye's Watch is wider than the screen: the player is put 300 px from the right
            // exit (The Coast) first, so it is on screen. That jump paints the new view's ground at
            // once (a test set-up, not play), so its frame is left out of the hover timing.
            then(2, () -> {
                timingHover = false;
                exit = rightExit;
                standFromExit(300);
            });
            then(5, () -> {
                timingHover = true;
                pointAtExit(rightExit);
            });
            then(1, () -> {
                noteLabel("AC6 right exit hover");
                beforeX = player.getFeetX();
                beforeY = player.getFeetY();
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(20, () -> {
            });
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "AC6 right exit (to %s): line \"%s\", moved %.1f px, area %s"
                                + " (stays 1_1_town = %b)", rightExit.getTarget(), zone.getClosedLine(),
                        Math.hypot(player.getFeetX() - beforeX, player.getFeetY() - beforeY), game.getCurrentAreaId(),
                        "1_1_town".equals(game.getCurrentAreaId())));
                FrameCapture.request("zone_exit_town_right");
                timingHover = false;
                noteHoverFrames();
            });
            then(1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                game.travelTo("1_1_1");
            });
            thenWhen(() -> zone != null && "1_1_1".equals(game.getCurrentAreaId()), 1, () -> {
                AreaInstance now = zone.getInstance();
                boolean hillockDead = false;
                for (Monster monster : now.getMonsters()) {
                    if (monster instanceof Hillock found) {
                        hillockDead = found.isDead();
                    }
                }
                note("AC6 travelTo(\"1_1_1\") within 10 minutes: same instance = " + (now == strand) + ", same pack list = "
                        + now.getPacks().equals(packsBefore) + " (" + now.getPacks().size() + " packs), Hillock dead = "
                        + hillockDead + " (before: " + hillockDeadBefore + ")");
            });
            then(1, () -> game.travelTo("1_1_town"));
            thenWhen(() -> zone != null && "1_1_town".equals(game.getCurrentAreaId()), 1, () -> {
                clock += InstanceCache.EXPIRY_MILLIS + 60_000;
                note("back in the town; the cache's clock moved on 11 minutes");
                game.travelTo("1_1_1");
            });
            thenWhen(() -> zone != null && "1_1_1".equals(game.getCurrentAreaId()), 1, () -> {
                AreaInstance now = zone.getInstance();
                note("AC6 travelTo(\"1_1_1\") 11 minutes after leaving: same instance = " + (now == strand)
                        + ", Hillock dead in the new one = " + (now.getMonsters().stream()
                        .anyMatch(monster -> monster instanceof Hillock && monster.isDead())));
            });
        }
    }
}
