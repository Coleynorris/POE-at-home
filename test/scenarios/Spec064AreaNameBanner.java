package scenarios;

import Exile.ui.AreaBanner;
import Exile.world.AreaInstance;
import Exile.ui.InventoryPanel;
import Exile.actors.Npc;
import Exile.ui.OverlayMap;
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
import static scenarios.ScenarioSupport.clickAt;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.walkableNear;

// The capture scenarios of spec 064-area-name-banner:
// Show the area's name in large letters for a few seconds when entering a zone.
public final class Spec064AreaNameBanner {
    private Spec064AreaNameBanner() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("area_banner_strand", AreaBannerStrand::new);
        registry.register("area_banner_town", AreaBannerTown::new);
        registry.register("area_banner_frame_time", AreaBannerFrameTime::new);
    }

    // AC1-AC4: the banner 60 and 360 updates after a new game's load, the timing table of a
    // fresh banner, then every kind of arrival and the moments it must not start again.
    static class AreaBannerStrand extends AreaBannerScript {
        private AreaInstance strandInstance;
        private int leftBefore;

        @Override
        protected String name() {
            return "area_banner_strand";
        }

        @Override
        protected void script() {
            then(1, () -> {
                strandInstance = zone.getInstance();
                note("new game loaded: " + describe());
            });
            // AC1: 60 updates after the load (the banner counts every update of the zone).
            thenWhen(() -> banner().getUpdatesLeft() <= AreaBanner.LIFE_UPDATES - 60, 1, () -> {
                FrameCapture.request("banner_1s");
                note("AC1 banner_1s: " + describe());
                noteLook("AC1 banner_1s");
                note("AC1 the corner lines are drawn as before: \"" + zone.getArea().getName() + "\" and \"Monster level: "
                        + zone.getArea().getLevel() + "    Monsters left: " + zone.getInstance().countLivingMonsters()
                        + "\" at the top right under the minimap");
            });
            then(1, this::noteTiming);
            // AC2: 360 updates after the load.
            thenWhen(() -> updatesNow + 1 >= 360, 1, () -> {
                FrameCapture.request("banner_6s");
                AreaBanner banner = banner();
                note("AC2 banner_6s: " + describe());
                note("AC2 visible = " + banner.isVisible() + ", updates left = " + banner.getUpdatesLeft());
            });
            // AC4: through the exit gate into the town (Hillock killed first: his death opens it).
            then(1, () -> {
                killHillock();
                exit = exitTo(TOWN);
            });
            then(5, () -> standFromExit(300));
            then(5, () -> pointAtExit(exit));
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> inArea(TOWN), 1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                note("AC4 through the exit gate, right after the load: " + describe() + " (\"Lioneye's Watch\" = "
                        + "Lioneye's Watch".equals(banner().getText()) + ", visible = " + banner().isVisible() + ")");
            });
            then(30, () -> {
            });
            then(1, () -> FrameCapture.request("banner_arrival_town"));
            // Back to the Strand's kept instance the way the L key and the waypoints bring the
            // player (the town's beach exit is open too since spec 074).
            then(1, () -> game.travelTo(STRAND));
            thenWhen(() -> inArea(STRAND), 1, () -> note("AC4 back to the cached instance, right after the load: "
                    + describe() + "; same instance as before = " + (zone.getInstance() == strandInstance)
                    + ", Hillock still dead = " + hillock.isDead()));
            // AC4: the inventory opened and closed: no restart.
            then(10, () -> {
            });
            then(1, () -> {
                leftBefore = banner().getUpdatesLeft();
                restarts = 0;
                note("AC4 before the inventory: updates left " + leftBefore);
            });
            tapKey(java.awt.event.KeyEvent.VK_I);
            then(1, () -> note("AC4 inventory open = " + zone.getInventoryPanel().isOpen() + ": " + describe()));
            tapKey(java.awt.event.KeyEvent.VK_I);
            then(1, () -> {
                int left = banner().getUpdatesLeft();
                note(String.format(java.util.Locale.ROOT, "AC4 inventory closed again (open = %b): updates left %d -> %d,"
                                + " still counting down = %b, restarts seen = %d (no reset to 180 = %b)",
                        zone.getInventoryPanel().isOpen(), leftBefore, left, left < leftBefore, restarts,
                        restarts == 0 && left != AreaBanner.LIFE_UPDATES));
                leftBefore = left;
            });
            // AC4: death, then "Resurrect at Checkpoint" in the same zone: no restart.
            killPlayer("AC4 checkpoint");
            clickDeathButton(() -> zone.getDeathPanel().getCheckpointBox());
            then(5, () -> {
                int left = banner().getUpdatesLeft();
                note(String.format(java.util.Locale.ROOT, "AC4 after Resurrect at Checkpoint (alive = %b, same zone %s):"
                                + " updates left %d -> %d, restarts seen = %d (no reset to 180 = %b); %s", !player.isDead(),
                        game.getCurrentAreaId(), leftBefore, left, restarts,
                        restarts == 0 && left != AreaBanner.LIFE_UPDATES, describe()));
            });
            // AC4: death, then "Resurrect in Town". The project's button is still greyed (spec 012:
            // it ignores clicks), so after the ignored click the scenario does what it will do:
            // the player rises and goes to the town through the loading screen.
            killPlayer("AC4 town");
            clickDeathButton(() -> zone.getDeathPanel().getTownBox());
            then(1, () -> {
                note("AC4 Resurrect in Town clicked: still dead = " + player.isDead() + ", clicks ignored by the greyed"
                        + " button " + zone.getDeathPanel().getTownClicksIgnored() + "; the scenario raises the player"
                        + " and sends him to the town in its place");
                player.respawn(player.getFeetX(), player.getFeetY());
                game.travelTo(TOWN);
            });
            thenWhen(() -> inArea(TOWN), 1, () -> note("AC4 after dying and going to the town, right after the load: "
                    + describe()));
            then(20, () -> {
            });
            then(1, () -> note("AC4 restarts seen inside one zone over the whole run: " + restarts));
        }

        // AC3: a fresh banner stepped one update at a time.
        private void noteTiming() {
            AreaBanner fresh = new AreaBanner();
            fresh.show("The Twilight Strand");
            java.util.Set<Integer> listed = java.util.Set.of(0, 15, 30, 90, 150, 165, 179, 180, 181);
            java.util.Map<Integer, Double> alphas = new java.util.HashMap<>();
            int life = 0;
            for (int update = 0; update <= 181; update++) {
                if (listed.contains(update)) {
                    alphas.put(update, fresh.getAlpha());
                    note(String.format(java.util.Locale.ROOT, "AC3 update %d: alpha %.3f, visible = %b, updates left %d",
                            update, fresh.getAlpha(), fresh.isVisible(), fresh.getUpdatesLeft()));
                }
                if (fresh.isVisible()) {
                    life++;
                }
                fresh.update();
            }
            note(String.format(java.util.Locale.ROOT, "AC3 checks: 0 at update 0 = %b; 15 in 0.4-0.6 = %b; 1 at 30 = %b;"
                            + " 1 at 90 = %b; 165 in 0.4-0.6 = %b; 0 at 180 = %b; 0 at 181 = %b; total life %d updates"
                            + " (180 = %b) = fade in %d + hold %d + fade out %d", alphas.get(0) == 0,
                    alphas.get(15) >= 0.4 && alphas.get(15) <= 0.6, alphas.get(30) == 1, alphas.get(90) == 1,
                    alphas.get(165) >= 0.4 && alphas.get(165) <= 0.6, alphas.get(180) == 0, alphas.get(181) == 0, life,
                    life == 180, AreaBanner.FADE_IN_UPDATES, AreaBanner.HOLD_UNTIL - AreaBanner.FADE_IN_UPDATES,
                    AreaBanner.LIFE_UPDATES - AreaBanner.HOLD_UNTIL));
        }
    }

    // AC5-AC7: Lioneye's Watch 60 updates after arrival, with the overlay map on, under the
    // inventory (and a click through it), then beside the objective banner.
    static class AreaBannerTown extends AreaBannerScript {
        @Override
        protected String name() {
            return "area_banner_town";
        }

        @Override
        protected void script() {
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> inArea(TOWN), 1, () -> note("arrived: " + describe()));
            thenWhen(() -> inArea(TOWN) && banner().getUpdatesLeft() <= AreaBanner.LIFE_UPDATES - 60, 1, () -> {
                FrameCapture.request("banner_town");
                note("AC5 banner_town: " + describe());
                noteLook("AC5 banner_town");
            });
            tapKey(java.awt.event.KeyEvent.VK_TAB);
            then(1, () -> {
                FrameCapture.request("banner_town_overlay");
                OverlayMap overlay = game.getOverlayMap();
                note("AC5 banner_town_overlay: overlay visible = " + overlay.isVisible() + "; " + describe());
                noteLook("AC5 banner_town_overlay");
                // ZoneScene.drawHud draws the overlay map first, the banner after it.
                note("AC5 banner over overlay = " + (overlay.isVisible() && banner().isVisible()
                        && banner().getLastTextBox() != null));
            });
            tapKey(java.awt.event.KeyEvent.VK_TAB);
            // AC6: the inventory open while the banner shows.
            tapKey(java.awt.event.KeyEvent.VK_I);
            then(1, () -> {
                FrameCapture.request("banner_under_inventory");
                InventoryPanel panel = zone.getInventoryPanel();
                java.awt.Rectangle drawn = banner().getLastBox();
                note(String.format(java.util.Locale.ROOT, "AC6 banner_under_inventory: inventory open = %b, its left edge"
                                + " x %d; banner box %s; they overlap over x %d-%d = %b (the panel is drawn after the banner);"
                                + " %s", panel.isOpen(), panel.getLeft(), box(drawn), panel.getLeft(), drawn.x + drawn.width,
                        drawn.x + drawn.width > panel.getLeft(), describe()));
            });
            // The inventory (right) misses the centred name; the character panel (left) beside it
            // reaches over it, to show a window covering the banner.
            tapKey(java.awt.event.KeyEvent.VK_C);
            then(1, () -> {
                FrameCapture.request("banner_under_panels");
                java.awt.Rectangle window = zone.getCharacterPanel().bounds();
                java.awt.Rectangle drawn = banner().getLastBox();
                note("AC6 banner_under_panels: character panel open = " + zone.getCharacterPanel().isOpen() + ", box "
                        + box(window) + "; inventory open = " + zone.getInventoryPanel().isOpen() + "; banner box "
                        + box(drawn) + "; they overlap = " + window.intersects(drawn) + " (the windows are drawn after the"
                        + " banner, so a panel reaching it would cover it)");
            });
            tapKey(java.awt.event.KeyEvent.VK_C);
            // The talk window hangs at the top middle: it does cover the name. The player is put
            // beside the nearest NPC and his window opened (as a click on him would).
            then(1, () -> {
                Npc nearest = null;
                for (Npc npc : zone.getNpcs()) {
                    if (npc.isClickable() && (nearest == null || Math.hypot(npc.getFeetX() - player.getFeetX(),
                            npc.getFeetY() - player.getFeetY()) < Math.hypot(nearest.getFeetX() - player.getFeetX(),
                            nearest.getFeetY() - player.getFeetY()))) {
                        nearest = npc;
                    }
                }
                double[] spot = walkableNear(zone.getInstance().getMap(), nearest.getFeetX() + 100, nearest.getFeetY());
                player.placeAt(spot[0], spot[1]);
                player.stop();
                paintGroundAround(zone, player);
                zone.getTalkPanel().open(nearest);
            });
            then(2, () -> {
                FrameCapture.request("banner_under_talk_window");
                java.awt.Rectangle window = zone.getTalkPanel().bounds();
                java.awt.Rectangle drawn = banner().getLastBox();
                note("AC6 banner_under_talk_window: talk window open = " + zone.getTalkPanel().isOpen() + ", box "
                        + box(window) + "; banner box " + box(drawn) + "; they overlap = "
                        + (window != null && window.intersects(drawn)) + "; the name left out under the see-through"
                        + " window (as the NPC labels are) = " + banner().isLastHidden() + "; " + describe());
            });
            then(2, () -> zone.getTalkPanel().close());
            // AC6: a click on open ground under the banner, left of the panel, starts a walk.
            then(1, () -> {
                java.awt.Point spot = groundUnderBanner();
                note("AC6 click on the ground under the banner at screen " + spot.x + "," + spot.y + " (inside the banner's"
                        + " box = " + banner().getLastBox().contains(spot) + ", over a window = "
                        + zone.isOverWindow(spot.x, spot.y) + "); walk target before = " + zone.getWalkTarget());
                clickAt(game, spot);
            });
            then(2, () -> {
                java.awt.geom.Point2D target = zone.getWalkTarget();
                note("AC6 walk target after the click = " + target + "; click through = " + (target != null));
                game.getMouse().setLeftPressed(false);
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            tapKey(java.awt.event.KeyEvent.VK_I);
            // AC7: the objective banner at the same time.
            then(1, () -> zone.getQuestTracker().showBanner("Test Objective", "Find the test objective in the town"));
            then(25, () -> {
            });
            then(1, () -> {
                FrameCapture.request("banner_with_objective");
                java.awt.Rectangle objective = zone.getRenderer().objectiveBannerBox();
                java.awt.Rectangle area = banner().getLastBox();
                note("AC7 banner_with_objective: objective banner \"" + zone.getQuestTracker().getBanner()
                        + "\" alpha " + zone.getQuestTracker().getBannerAlpha() + "; " + describe());
                noteLook("AC7 banner_with_objective");
                note("AC7 objective banner box " + box(objective) + "; area banner box (letters, rim, line) " + box(area)
                        + "; area name baseline moved from " + AreaBanner.BASELINE + " to " + banner().getLastBaseline()
                        + "; overlap = " + objective.intersects(area));
            });
        }

        // A screen point on open ground inside the banner's box, left of the inventory panel.
        private java.awt.Point groundUnderBanner() {
            java.awt.Rectangle drawn = banner().getLastBox();
            int right = Math.min(drawn.x + drawn.width, zone.getInventoryPanel().getLeft()) - 10;
            for (int y = drawn.y + drawn.height / 2; y < drawn.y + drawn.height; y += 6) {
                for (int x = drawn.x + 20; x < right; x += 10) {
                    double worldX = zone.getCamera().getX() + x;
                    double worldY = zone.getCamera().getY() + y;
                    if (zone.isOpenGround(worldX, worldY) && !zone.isOverWindow(x, y)) {
                        return new java.awt.Point(x, y);
                    }
                }
            }
            return new java.awt.Point(drawn.x + 40, drawn.y + drawn.height / 2);
        }
    }

    // AC8: frame times of a 300-update walk along the beach from the moment the Strand is
    // entered (its kept instance), the banner showing for the first 180.
    static class AreaBannerFrameTime extends AreaBannerScript {
        private static final int WALK_UPDATES = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private java.util.List<java.awt.Point> way;
        private int progress;
        private int walkLeft;
        private int bannerUpdates;
        private double startX;
        private double startY;

        @Override
        protected String name() {
            return "area_banner_frame_time";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current != null && walkLeft > 0) {
                if (current.getAreaBanner().isVisible()) {
                    bannerUpdates++;
                }
                progress = MinimapExplored.followWay(current, game.getPlayer(), way, progress);
                if (--walkLeft == 0) {
                    game.getPlayer().stop();
                    current.walkTo(game.getPlayer().getFeetX(), game.getPlayer().getFeetY());
                }
            }
            super.update(game, updatesInZone);
        }

        @Override
        protected void script() {
            // The Strand entered again, so the walk starts on the arrival's first update.
            then(1, () -> game.travelTo(STRAND));
            thenWhen(() -> inArea(STRAND), 1, () -> {
                way = MinimapExplored.wayToExit(zone.getInstance().getMap(), player.getFeetX(), player.getFeetY());
                progress = 0;
                startX = player.getFeetX();
                startY = player.getFeetY();
                walkLeft = WALK_UPDATES;
                gathering = frames;
                note("walk starts: " + describe());
            });
            thenWhen(() -> walkLeft == 0, 1, () -> {
                gathering = null;
                note(String.format(java.util.Locale.ROOT, "AC8 walked %.0f px in %d updates, the banner visible during"
                                + " %d of them; %s", Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY),
                        WALK_UPDATES, bannerUpdates, describe()));
                note(frameTimeSummary("AC8 frames of the walk", frames));
                note(frameLimits("AC8 walk with the banner", frames));
                java.util.List<Double> withBanner = frames.subList(0, Math.min(AreaBanner.LIFE_UPDATES, frames.size()));
                note(frameTimeSummary("AC8 the first 180 (banner showing)", withBanner));
                note(frameTimeSummary("AC8 the last 120 (banner gone)", frames.subList(withBanner.size(), frames.size())));
                FrameCapture.request("banner_frame_time");
            });
        }
    }
}
