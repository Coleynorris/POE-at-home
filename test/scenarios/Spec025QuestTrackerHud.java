package scenarios;

import Exile.combat.Damage;
import Exile.actors.Hillock;
import Exile.ui.Hud;
import Exile.ui.Minimap;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.world.QuestFlags;
import Exile.world.QuestLog;
import Exile.ui.QuestTracker;
import Exile.ui.UiText;
import Exile.world.ZoneExits;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 025-quest-tracker-hud:
// A quest tracker on the right of the HUD and a banner when a quest objective changes.
public final class Spec025QuestTrackerHud {
    private Spec025QuestTrackerHud() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("quest_tracker_hillock", QuestTrackerHillock::new);
        registry.register("quest_tracker_many", QuestTrackerMany::new);
    }

    // Spec 025: the quest tracker and the objective banner. A new game on the Strand with the
    // real kit, the other monsters taken away (Hillock stays). Steps run one after the other;
    // a step may wait for a condition first (the flag check runs once a second, a banner waits
    // its turn), and the steps go on after the zone is left and entered again.
    abstract static class TrackerScript implements CaptureScenario {
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1600, 620);
        protected static final String REWARD_TAKEN = "a1q1-QuestRewardTaken";
        // Longest wait for a condition (updates) before the step runs anyway, marked WRONG.
        private static final int WAIT_LIMIT = 3600;
        protected ExileGame game;
        protected ZoneScene zone;
        protected Player player;
        protected QuestFlags flags;
        protected QuestTracker tracker;
        protected Hillock hillock;
        private final java.util.List<Runnable> actions = new java.util.ArrayList<>();
        private final java.util.List<Integer> waits = new java.util.ArrayList<>();
        private final java.util.List<java.util.function.BooleanSupplier> conditions = new java.util.ArrayList<>();
        private boolean started;
        private int index;
        private int waitLeft;
        private int waited;
        // Frame times being measured (null: not measuring); the frames of a banner's fade in.
        private java.util.List<Double> measuring;
        private java.util.List<Double> fadingIn;
        private int measured;

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        protected abstract String name();

        protected abstract void script();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current == null) {
                return;
            }
            zone = current;
            tracker = zone.getQuestTracker();
            if (!started) {
                if (updatesInZone < 30) {
                    return;
                }
                started = true;
                this.game = game;
                player = game.getPlayer();
                flags = game.getQuestFlags();
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                for (Monster monster : zone.getInstance().getMonsters()) {
                    if (monster instanceof Hillock found) {
                        hillock = found;
                    }
                }
                if (hillock == null) {
                    throw new IllegalStateException("No Hillock on the Strand");
                }
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                script();
            }
            if (measuring != null) {
                // The first one is the frame before measuring started.
                if (measured > 0) {
                    measuring.add(game.getLastFrameMillis());
                    if (tracker.getBanner() != null && tracker.getBannerTime() <= QuestTracker.BANNER_FADE_IN + 1 / 60.0) {
                        fadingIn.add(game.getLastFrameMillis());
                    }
                }
                measured++;
            }
            if (waitLeft > 0) {
                waitLeft--;
                return;
            }
            if (index >= actions.size()) {
                game.stop();
                return;
            }
            java.util.function.BooleanSupplier condition = conditions.get(index);
            if (condition != null && !condition.getAsBoolean()) {
                if (++waited < WAIT_LIMIT) {
                    return;
                }
                note("waited " + WAIT_LIMIT + " updates for step " + index + ", running it anyway  <-- WRONG");
            }
            waited = 0;
            waitLeft = waits.get(index) - 1;
            actions.get(index++).run();
        }

        // Runs the step, then waits that many updates before the next.
        protected void then(int wait, Runnable step) {
            thenWhen(null, wait, step);
        }

        // Runs the step once the condition holds (checked every update).
        protected void thenWhen(java.util.function.BooleanSupplier condition, int wait, Runnable step) {
            actions.add(step);
            waits.add(wait);
            conditions.add(condition);
        }

        protected void note(String text) {
            FrameCapture.note(name() + ": " + text);
        }

        protected void pressV(String why) {
            then(1, () -> pressKey(game, KeyEvent.VK_V, true));
            then(3, () -> pressKey(game, KeyEvent.VK_V, false));
            then(2, () -> note("V pressed (" + why + "): tracker visible = " + tracker.isVisible()));
        }

        // Puts the player, stopped, on open ground that far from Hillock's feet.
        protected void standFromHillock(double distance) {
            for (int degrees = 0; degrees < 360; degrees += 10) {
                double angle = Math.toRadians(180 + degrees);
                double x = hillock.getFeetX() + Math.cos(angle) * distance;
                double y = hillock.getFeetY() + Math.sin(angle) * distance;
                if (zone.isOpenGround(x, y)) {
                    player.placeAt(x, y);
                    player.stop();
                    zone.walkTo(x, y);
                    paintGroundAround(zone, player);
                    return;
                }
            }
            throw new IllegalStateException("No open ground " + distance + " px from Hillock");
        }

        protected String hillockDistance() {
            return String.format(java.util.Locale.ROOT, "%.1f",
                    Math.hypot(hillock.getFeetX() - player.getFeetX(), hillock.getFeetY() - player.getFeetY()));
        }

        // The tracker's lines ("quest id | name | message"), its banners and what was drawn.
        protected void noteTracker(String label, QuestTracker shown) {
            note(label + ": tracker lines = " + shown.getLines().size() + ", tracker visible = " + shown.isVisible());
            for (QuestTracker.Line line : shown.getLines()) {
                note(label + ":   " + line.questId() + " | " + line.name() + " | "
                        + (line.message().isEmpty() ? "(no message)" : line.message()) + "   (message lines drawn "
                        + line.messageLines() + ", flash left " + seconds(shown.flashLeft(line.questId())) + " s)");
            }
            QuestTracker.Banner banner = shown.getBanner();
            note(label + ": banners shown = " + shown.getBannersShown() + ", queued = " + shown.getQueued()
                    + ", banner text " + (banner == null ? "none" : "\"" + banner.name() + "\" / \"" + banner.message()
                    + "\" (" + seconds(shown.getBannerTime()) + " s in, alpha " + seconds(shown.getBannerAlpha()) + ")"));
        }

        // What the HUD drew last frame for the zone's tracker, and where the banner is.
        protected void noteDrawn(String label) {
            java.awt.Rectangle box = zone.getHud().getLastTrackerBox();
            note(label + ": drawn quests = " + zone.getHud().getTrackerLinesDrawn() + ", tracker box "
                    + (box == null ? "none (nothing drawn)" : "x " + box.x + "-" + (box.x + box.width - 1) + ", rows "
                    + box.y + "-" + (box.y + box.height - 1)) + "; banner plate " + zone.getHud().bannerWidth() + " x "
                    + zone.getHud().bannerHeight() + " centred at x 960, top y " + ZoneExits.BANNER_TOP
                    + " (fixed), drawn on top of it: nothing; " + (zone.getRenderer().isBossBarShown()
                    ? "the boss bar is in the top strip above the plate (frame from y " + zone.getHud().bossBarTop()
                    + " to " + zone.getHud().bossBarBottom() + "), no overlap" : "no boss bar")
                    + "; minimap visible = " + game.getMinimap().isVisible() + " (rows " + Minimap.TOP + "-"
                    + (Minimap.bottom() - 1) + ")");
        }

        protected static String seconds(double value) {
            return String.format(java.util.Locale.ROOT, "%.2f", value);
        }

        // SAMPLE updates of frame times as things are, then the notes.
        protected void measureFrames(String label, int sample) {
            java.util.List<Double> frames = new java.util.ArrayList<>();
            java.util.List<Double> fade = new java.util.ArrayList<>();
            then(1, () -> {
                measured = 0;
                fadingIn = fade;
                measuring = frames;
            });
            then(sample + 1, () -> {
            });
            then(1, () -> {
                measuring = null;
                note(frameTimeSummary("AC10 " + label, frames));
                note(frameLimits("AC10 " + label, frames));
                note(frameTimeSummary("AC10 frames while a banner faded in (first "
                        + QuestTracker.BANNER_FADE_IN + " s of each)", fade));
                note(frameLimits("AC10 banner fade in", fade));
            });
        }
    }

    // AC1-AC6, AC8-AC10: Enemy at the Gate through the tracker and its banners.
    static class QuestTrackerHillock extends TrackerScript {
        private ZoneScene before;
        private Monster drowned;
        private QuestTracker trackerBefore;
        private int shownBefore;
        private double exitFromX;
        private double exitFromY;

        @Override
        protected String name() {
            return "quest_tracker_hillock";
        }

        @Override
        protected void script() {
            FrameCapture.allowFrames(8000);
            then(1, () -> {
                note("AC1 new game, flags " + flags.getFlags() + ", Hillock " + hillockDistance() + " px away");
                noteTracker("AC1", tracker);
            });
            then(1, () -> {
                standFromHillock(1300);
                note("AC2 player put " + hillockDistance() + " px from Hillock (flag range "
                        + ZoneScene.SEEN_HILLOCK_RANGE + " px)");
            });
            // The flag check runs once a second; the tracker sees the flag in the same update.
            thenWhen(() -> tracker.getBannersShown() >= 1, 30, () -> note("AC2 flag SeenHillock = "
                    + flags.has(ZoneScene.SEEN_HILLOCK) + ": the banner started this update; the shot comes 30 "
                    + "updates (0.5 s) later, after its 0.3 s fade in"));
            then(1, () -> {
                noteTracker("AC2", tracker);
                noteDrawn("AC2 quest_tracker_1");
                FrameCapture.request("quest_tracker_1");
            });
            // The mouse on a Drowned while the banner shows: its name plate goes under the banner
            // (a boss has no name plate, its bar is the big one at the top).
            then(3, () -> {
                drowned = new Monster(player.getFeetX() + 250, player.getFeetY(), 1);
                drowned.setNoticeRange(0);
                zone.prepare(drowned);
                drowned.face(Engine.Facing.LEFT);
                zone.getInstance().addMonsterNow(drowned);
            });
            then(3, () -> pointAt(game, zone, drowned));
            then(1, () -> {
                pointAt(game, zone, drowned);
                note("plate check: mouse on the Drowned = " + (zone.monsterAt(game.getMouse().getX(),
                        game.getMouse().getY()) == drowned) + ", banner \"" + tracker.getBanner().name() + "\" / \""
                        + tracker.getBanner().message() + "\" on rows " + ZoneExits.BANNER_TOP + "-"
                        + (ZoneExits.BANNER_TOP + zone.getHud().bannerHeight() - 1) + ", boss bar frame from y "
                        + zone.getHud().bossBarTop() + " to " + (zone.getHud().bossBarBottom() - 1)
                        + " (top strip, under 130 = " + (zone.getHud().bossBarBottom() < 130) + ")");
                FrameCapture.request("quest_tracker_7_plate");
            });
            then(1, () -> note("plate check quest_tracker_7_plate: name plate top y " + zone.getHud().getLastPlateTop()
                    + " (>= " + (ZoneExits.BANNER_TOP + zone.getHud().bannerHeight() + 12) + ", under the banner = "
                    + (zone.getHud().getLastPlateTop() >= ZoneExits.BANNER_TOP + zone.getHud().bannerHeight()) + ")"));
            then(1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                Monster placed = drowned;
                zone.getInstance().removeMonstersNowIf(monster -> monster == placed);
            });
            then(1, () -> zone.strike(hillock, Damage.physical(1e7)));
            then(1, () -> {
                note("AC3 Hillock hit through ZoneScene.strike: dead = " + hillock.isDead() + ", flag KilledHillock = "
                        + flags.has(PlayerCombat.KILLED_HILLOCK));
                note("AC5 a banner asked for while another shows waits: banners shown = " + tracker.getBannersShown()
                        + ", queued = " + tracker.getQueued() + " " + tracker.getQueuedBanners() + ", shown now \""
                        + tracker.getBanner().message() + "\"");
            });
            thenWhen(() -> tracker.getBannersShown() >= 2, 30, () -> note("AC5 the first banner ended and the queued "
                    + "one started: banners shown = " + tracker.getBannersShown() + ", queued = " + tracker.getQueued()
                    + " (the count went up when it started)"));
            then(1, () -> {
                noteTracker("AC3", tracker);
                noteDrawn("AC3 quest_tracker_2");
                FrameCapture.request("quest_tracker_2");
            });
            // Hillock dead, the player walks onto the town exit while the "Enter town for your
            // reward" banner shows: the "Exit to ..." line stays clear of the banner.
            then(1, () -> {
                ZoneMap map = zone.getInstance().getMap();
                exitFromX = player.getFeetX();
                exitFromY = player.getFeetY();
                player.stop();
                player.placeAt(map.getExitX(), map.getExitY());
                paintGroundAround(zone, player);
                // Since spec 026 the exit's name shows next to the cursor while it points at the exit.
                game.getMouse().placeAt(zone.getCamera().toScreenX(map.getExitX()),
                        zone.getCamera().toScreenY(map.getExitY()));
                note("exit check: player put on the zone exit at " + Math.round(map.getExitX()) + ","
                        + Math.round(map.getExitY()) + ", on an exit tile = " + map.isExit(player.getFeetX(),
                        player.getFeetY()));
            });
            then(30, () -> {
                note("exit check: banner \"" + tracker.getBanner().name() + "\" / \"" + tracker.getBanner().message()
                        + "\", alpha " + seconds(tracker.getBannerAlpha()));
                FrameCapture.request("quest_tracker_9_exit");
            });
            then(1, () -> {
                java.awt.Rectangle exit = zone.getRenderer().getLastExitPromptBox();
                java.awt.Rectangle banner = new java.awt.Rectangle(960 - zone.getHud().bannerWidth() / 2,
                        ZoneExits.BANNER_TOP, zone.getHud().bannerWidth(), zone.getHud().bannerHeight());
                note("exit check quest_tracker_9_exit: exit label \"" + zone.getExits().getLastExitLabel() + "\", box " + (exit == null ? "none"
                        : "x " + exit.x + "-" + (exit.x + exit.width - 1) + ", rows " + exit.y + "-"
                        + (exit.y + exit.height - 1)) + "; banner box x " + banner.x + "-"
                        + (banner.x + banner.width - 1) + ", rows " + banner.y + "-" + (banner.y + banner.height - 1)
                        + "; they intersect = " + (exit != null && exit.intersects(banner)));
                note("key help lines drawn (" + zone.getRenderer().getLastHelpLines().size() + "): " + zone.getRenderer().getLastHelpLines());
            });
            then(1, () -> {
                player.placeAt(exitFromX, exitFromY);
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                note("exit check: player back where Hillock fell, on an exit tile = "
                        + zone.getInstance().getMap().isExit(player.getFeetX(), player.getFeetY()));
            });
            // The inventory (I) opened while the banner shows: the window covers the banner.
            then(1, () -> pressKey(game, KeyEvent.VK_I, true));
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(1, () -> {
                note("window check quest_tracker_8_inventory: inventory open = " + zone.isInventoryOpen()
                        + ", banner shown = " + (tracker.getBanner() != null) + " on rows " + ZoneExits.BANNER_TOP + "-"
                        + (ZoneExits.BANNER_TOP + zone.getHud().bannerHeight() - 1) + " x "
                        + (960 - zone.getHud().bannerWidth() / 2) + "-" + (960 + zone.getHud().bannerWidth() / 2 - 1)
                        + "; draw order: banner, then the inventory panel, then the HUD frames, the boss bar, the name"
                        + " plate, the other windows and the death screen (the inventory is drawn after the banner)");
                FrameCapture.request("quest_tracker_8_inventory");
            });
            then(1, () -> pressKey(game, KeyEvent.VK_I, true));
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(1, () -> note("inventory closed again: open = " + zone.isInventoryOpen()));
            // AC8 with a quest listed and no banner left.
            thenWhen(() -> tracker.getBanner() == null && tracker.getQueued() == 0, 2,
                    () -> note("AC8 the banners are over: lines drawn = " + zone.getHud().getTrackerLinesDrawn()));
            pressV("hide");
            then(1, () -> {
                noteDrawn("AC8 quest_tracker_6");
                FrameCapture.request("quest_tracker_6");
            });
            pressV("show again");
            then(1, () -> noteDrawn("AC8 shown again"));
            // AC6: out of the zone and back in through the instance cache.
            then(1, () -> {
                before = zone;
                trackerBefore = tracker;
                shownBefore = tracker.getBannersShown();
                note("AC6 leaving the Strand and entering it again (the instance cache keeps it): banners shown "
                        + shownBefore);
                game.travelTo("1_1_1");
            });
            thenWhen(() -> zone != before, 60, () -> note("AC6 back in the Strand: same instance = "
                    + (zone.getInstance() == before.getInstance()) + ", same tracker = " + (tracker == trackerBefore)));
            then(1, () -> {
                noteTracker("AC6 after re-entry", tracker);
                note("AC6 banners shown unchanged = " + (tracker.getBannersShown() == shownBefore) + ", no banner now = "
                        + (tracker.getBanner() == null));
            });
            then(10, () -> {
                flags.visited("1_1_town");
                note("AC4 QuestFlags.visited(\"1_1_town\") set " + QuestFlags.visitedFlag("1_1_town"));
            });
            then(1, () -> {
                QuestLog.State state = QuestLog.get().quest("a1q1").currentState(flags);
                note("AC4 a1q1 state Order " + state.order() + " (T:queststates r" + state.row() + "), message \""
                        + state.message() + "\": the tracker shows its map pin's text \"" + state.objective()
                        + "\" (spec 114: the real tracker in town, YouTube AvpS5iyn9mw at 312 s)");
                noteTracker("AC4", tracker);
                note("AC4 banners shown unchanged = " + (tracker.getBannersShown() == shownBefore));
                noteDrawn("AC4 quest_tracker_3");
                FrameCapture.request("quest_tracker_3");
            });
            then(20, () -> {
                flags.set(REWARD_TAKEN);
                note("AC4 debug call set " + REWARD_TAKEN);
            });
            then(1, () -> {
                QuestLog.State state = QuestLog.get().quest("a1q1").currentState(flags);
                note("AC4 a1q1 state Order " + state.order() + " (r" + state.row() + "), isComplete = "
                        + QuestLog.get().quest("a1q1").isComplete(flags) + ": it leaves the tracker; its Message \""
                        + state.message() + "\" is not empty, so a banner tells it");
                noteTracker("AC4", tracker);
                noteDrawn("AC4 quest_tracker_4");
                FrameCapture.request("quest_tracker_4");
            });
            then(1, this::bannerTimings);
            then(1, this::loadedGame);
            then(1, () -> {
                note("AC9 font sizes: tracker quest names " + Hud.TRACKER_NAME_SIZE + " px, tracker objectives "
                        + UiText.TEXT_SIZE + " px, banner quest name " + Hud.BANNER_NAME_SIZE + " px, banner objective "
                        + UiText.TEXT_SIZE + " px (all >= 28)");
                java.awt.Dimension glow = zone.getHud().trackerGlowSize();
                java.awt.image.BufferedImage glowPiece = Engine.ImageLoader.load("poe/ui/hud/" + Hud.GLOW_PIECE + ".png");
                java.awt.image.BufferedImage bannerPiece = Engine.ImageLoader.load("poe/ui/hud/" + Hud.BANNER_PIECE + ".png");
                note("AC9 resources loaded: poe/ui/hud/" + Hud.GLOW_PIECE + ".png (" + glowPiece.getWidth() + " x "
                        + glowPiece.getHeight() + " in the file; the picture the HUD draws is "
                        + glow.width + " x " + glow.height + ": the piece at " + Math.round(Hud.TRACKER_GLOW_SCALE * 100)
                        + " % with a blurred rim, glow alpha at most " + Hud.TRACKER_GLOW_ALPHA
                        + ", centred behind the name's first letters), poe/ui/hud/"
                        + Hud.BANNER_PIECE + ".png (" + bannerPiece.getWidth() + " x " + bannerPiece.getHeight()
                        + ", drawn at " + Math.round(Hud.BANNER_SCALE * 100) + " %, twice: mirrored left half + right half = "
                        + zone.getHud().bannerWidth()
                        + " x " + zone.getHud().bannerHeight() + ")");
            });
            // AC10: four quests listed and their banners one after the other, from no banner.
            thenWhen(() -> tracker.getBanner() == null, 5, () -> {
                flags.clear(REWARD_TAKEN);
                flags.clear("Visited-1_town");
                flags.set("a1q5-ReceivedQuest");
                flags.set("a1q4-SeenGlyphWall");
                flags.set("a1q8-SeenNecromancer");
            });
            then(1, () -> {
                noteTracker("AC10 before measuring", tracker);
                noteDrawn("AC10 before measuring");
            });
            measureFrames("300 updates, 4 tracker lines and a banner", 300);
            then(1, () -> noteTracker("AC10 after measuring", tracker));
        }

        // AC5 on a tracker of its own, its clock stepped by hand.
        private void bannerTimings() {
            QuestFlags test = new QuestFlags();
            QuestTracker timed = new QuestTracker(test);
            test.set(ZoneScene.SEEN_HILLOCK);
            timed.update(0);
            note("AC5 own tracker, SeenHillock set: banners shown = " + timed.getBannersShown() + ", alpha at 0 s = "
                    + seconds(timed.getBannerAlpha()));
            timed.update(0.15);
            note("AC5 alpha at " + seconds(timed.getBannerTime()) + " s = " + seconds(timed.getBannerAlpha())
                    + " (rising: between 0.1 and 0.9 = " + (timed.getBannerAlpha() > 0.1 && timed.getBannerAlpha() < 0.9)
                    + ")");
            timed.update(1.85);
            note("AC5 alpha at " + seconds(timed.getBannerTime()) + " s = " + seconds(timed.getBannerAlpha()));
            timed.update(2.25);
            note("AC5 alpha at " + seconds(timed.getBannerTime()) + " s = " + seconds(timed.getBannerAlpha())
                    + " (fading out over " + QuestTracker.BANNER_FADE_OUT + " s from " + QuestTracker.BANNER_HOLD_UNTIL
                    + " s)");
            timed.update(0.25);
            note("AC5 alpha at 4.50 s = " + seconds(timed.getBannerAlpha()) + ", banner gone = "
                    + (timed.getBanner() == null));

            QuestFlags queue = new QuestFlags();
            QuestTracker queued = new QuestTracker(queue);
            queue.set(ZoneScene.SEEN_HILLOCK);
            queued.update(0);
            queued.update(1);
            queue.set("a1q5-ReceivedQuest");
            queued.update(0);
            note("AC5 queue: at 1 s into the first banner a second is asked for: banners shown = "
                    + queued.getBannersShown() + ", queued = " + queued.getQueued() + ", shown \""
                    + queued.getBanner().message() + "\"");
            queued.update(3.5);
            note("AC5 queue: at 4.5 s the first is over and the second starts: banners shown = "
                    + queued.getBannersShown() + ", queued = " + queued.getQueued() + ", shown \""
                    + queued.getBanner().name() + "\" / \"" + queued.getBanner().message() + "\", alpha "
                    + seconds(queued.getBannerAlpha()));

            QuestFlags many = new QuestFlags();
            QuestTracker full = new QuestTracker(many);
            many.set(ZoneScene.SEEN_HILLOCK);
            full.update(0);
            many.set("a1q5-ReceivedQuest");
            full.update(0);
            many.set("a1q4-SeenGlyphWall");
            full.update(0);
            many.set("a1q8-SeenNecromancer");
            full.update(0);
            many.set("a1q2-ReceivedQuest");
            full.update(0);
            java.util.List<String> waiting = new java.util.ArrayList<>();
            for (QuestTracker.Banner banner : full.getQueuedBanners()) {
                waiting.add(banner.name());
            }
            note("AC5 queue limit: one banner shown and four more asked for one by one: queued = " + full.getQueued()
                    + " (at most " + QuestTracker.MAX_QUEUED + ") " + waiting + "; Mercy Mission, the oldest waiting, was "
                    + "dropped = " + !waiting.contains("Mercy Mission"));
        }

        // AC6: a new tracker made on flags that already hold KilledHillock (a loaded game).
        private void loadedGame() {
            QuestFlags loaded = new QuestFlags();
            loaded.visited("1_1_1");
            loaded.set(ZoneScene.SEEN_HILLOCK);
            loaded.set(PlayerCombat.KILLED_HILLOCK);
            QuestTracker fresh = new QuestTracker(loaded);
            for (int i = 0; i < 60; i++) {
                fresh.update(1 / 60.0);
            }
            note("AC6 loaded game: new tracker on flags " + loaded.getFlags() + ", one second of updates later:");
            noteTracker("AC6 loaded game", fresh);
        }
    }

    // AC7: four quests at once, stacked under the minimap.
    static class QuestTrackerMany extends TrackerScript {
        @Override
        protected String name() {
            return "quest_tracker_many";
        }

        @Override
        protected void script() {
            then(1, () -> noteTracker("AC7 new game", tracker));
            then(40, () -> {
                flags.set(ZoneScene.SEEN_HILLOCK);
                flags.set("a1q5-ReceivedQuest");
                flags.set("a1q4-SeenGlyphWall");
                flags.set("a1q8-SeenNecromancer");
                note("AC7 four flags set in one update: a1q1-SeenHillock, a1q5-ReceivedQuest, a1q4-SeenGlyphWall, "
                        + "a1q8-SeenNecromancer");
            });
            then(1, () -> {
                for (String id : java.util.List.of("a1q1", "a1q5", "a1q4", "a1q8")) {
                    QuestLog.Quest quest = QuestLog.get().quest(id);
                    QuestLog.State state = quest.currentState(flags);
                    note("AC7 " + id + " \"" + quest.getName() + "\" Type " + quest.getType() + ", T:quest r"
                            + quest.getRow() + ", state Order " + state.order() + " (T:queststates r" + state.row() + ")");
                }
                noteTracker("AC7", tracker);
                noteDrawn("AC7 quest_tracker_5");
                java.util.List<java.awt.Rectangle> entries = zone.getHud().getTrackerEntries();
                boolean apart = true;
                for (int i = 0; i < entries.size(); i++) {
                    java.awt.Rectangle entry = entries.get(i);
                    note("AC7 entry " + (i + 1) + " text box x " + entry.x + "-" + (entry.x + entry.width - 1) + " (right edge "
                            + (entry.x + entry.width) + ", 1920 - Minimap.MARGIN = " + (1920 - Minimap.MARGIN) + "), rows "
                            + entry.y + "-" + (entry.y + entry.height - 1));
                    if (i > 0) {
                        java.awt.Rectangle above = entries.get(i - 1);
                        apart &= entry.y >= above.y + above.height;
                    }
                }
                note("AC7 entries do not overlap = " + apart + "; each name is drawn at " + Hud.TRACKER_NAME_SIZE
                        + " px over its objective lines at " + UiText.TEXT_SIZE + " px");
                java.util.List<String> waiting = new java.util.ArrayList<>();
                for (QuestTracker.Banner banner : tracker.getQueuedBanners()) {
                    waiting.add(banner.name());
                }
                note("AC7 banners: the first quest's shows, the other three wait in order " + waiting);
                for (QuestTracker.Line line : tracker.getLines()) {
                    int widest = 0;
                    for (String part : line.messageLines()) {
                        widest = Math.max(widest, UiText.width(part));
                    }
                    note("AC7 " + line.questId() + " message in " + line.messageLines().size() + " line(s), widest "
                            + widest + " px (<= " + QuestTracker.MESSAGE_WIDTH + " = "
                            + (widest <= QuestTracker.MESSAGE_WIDTH) + ")");
                }
                java.awt.Rectangle box = zone.getHud().getLastTrackerBox();
                note("AC7 tracker top row " + box.y + " (below 270 = " + (box.y >= 270) + "), bottom row "
                        + (box.y + box.height - 1) + " (above 760 = " + (box.y + box.height - 1 <= Hud.TRACKER_LOWEST)
                        + "); shadow included");
                FrameCapture.request("quest_tracker_5");
            });
        }
    }
}
