package scenarios;

import Exile.combat.Damage;
import Exile.items.GroundItem;
import Exile.actors.Hillock;
import Exile.actors.Monster;
import Exile.combat.PlayerCombat;
import Exile.world.QuestFlags;
import Exile.ui.QuestJournalPanel;
import Exile.world.QuestLog;
import Exile.items.StartingKit;
import Exile.ui.UiText;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec012DeathScreen.DeathScreen;
import scenarios.Spec016AttackByClicking.AttackClick;
import scenarios.Spec020UiKit.UiKitPanelShot;
import scenarios.Spec021NpcTalk.NpcMenu;
import scenarios.Spec022DyingExileHungryCorpse.ExileGemDrop;
import scenarios.Spec023ChestsBarrelsRuthless.LargeChestOpen;
import scenarios.SpecMisc.ZoneStart;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 024-quest-states-journal:
// Quests keep flags and a journal shows the text of the state that fits, starting with Enemy at the Gate.
public final class Spec024QuestStatesJournal {
    private Spec024QuestStatesJournal() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("quest_flags_hillock", QuestFlagsHillock::new);
        registry.register("quest_journal_panel", Spec024QuestStatesJournal::questJournalThenOlder);
    }

    // quest_journal_panel (spec 024) on a new game with the real kit, then, in the same run,
    // the older scenarios AC8 names, each with an "AC8 regression" line in the notes when it
    // ends: exile_gem_drop and large_chest_open (real kit; the run uses large_chest_open's
    // clock-driven cache, as its own run does), then zone_start, ui_kit_panel (now on Y),
    // npc_menu, death_screen and attack_click with the testing kit given first, as their own
    // runs start. Frames run without waiting so the whole run fits the capture's 90 s (frame
    // times never included the wait); the journal's own part runs at the normal pace, so its
    // pictures show the real FPS.
    static CaptureScenario questJournalThenOlder() {
        FrameCapture.allowFrames(40_000);
        LargeChestOpen chest = new LargeChestOpen();
        return new Sequence(java.util.List.of("quest_journal_panel", "exile_gem_drop", "large_chest_open", "zone_start",
                "ui_kit_panel", "npc_menu", "death_screen", "attack_click"),
                java.util.List.of(QuestJournalShots::new, () -> new FreshStart(new ExileGemDrop(), false, false),
                        () -> new FreshStart(chest, false, true), () -> new FreshStart(new ZoneStart(), true, true),
                        () -> new FreshStart(new UiKitPanelShot(), false, true),
                        () -> new FreshStart(new NpcMenu(), false, true),
                        () -> new FreshStart(new DeathScreen(), false, true),
                        () -> new FreshStart(new AttackClick(), false, true)),
                chest.makeInstanceCache()).startingWithRealKit().withRegressionLines();
    }

    // A part of a sequence started as in a run of its own: the windows an earlier part left
    // open (the UI kit test panel, the journal, the talk window) are closed first; with
    // clearGround the earlier parts' loot is taken off the ground (a run of its own has none;
    // exile_gem_drop keeps it, it needs the new game's club lying there); for a part whose own
    // run starts with the testing kit, the kit is given (StartingKit.giveTesting, the J key).
    // From the first of these parts on, frames run without waiting.
    static class FreshStart implements CaptureScenario {
        private final CaptureScenario part;
        private final boolean giveTestingKit;
        private final boolean clearGround;
        private boolean started;

        FreshStart(CaptureScenario part, boolean giveTestingKit, boolean clearGround) {
            this.part = part;
            this.giveTestingKit = giveTestingKit;
            this.clearGround = clearGround;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (!started && zone != null) {
                started = true;
                FrameCapture.setUnpaced(true);
                zone.getUiKitPanel().close();
                zone.getJournalPanel().close();
                zone.getTalkPanel().close();
                if (clearGround) {
                    for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                        zone.getInstance().removeGroundItemNow(item);
                    }
                }
                if (giveTestingKit) {
                    StartingKit.giveTesting(game.getPlayer());
                    game.getPlayer().refreshSkills();
                    FrameCapture.note("(testing kit given: the next scenarios' own runs start with it)");
                }
            }
            part.update(game, updatesInZone);
        }
    }

    // Spec 024: quest flags and the journal. The Strand without its other monsters (Hillock
    // stays), the bag as the new game gives it.
    abstract static class QuestScript extends CurrencyScript {
        protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1600, 620);
        protected static final String REWARD_TAKEN = "a1q1-QuestRewardTaken";
        protected QuestFlags flags;
        protected QuestLog log;
        protected Hillock hillock;
        protected QuestJournalPanel journal;
        // Frame times being measured (null: not measuring).
        private java.util.List<Double> measuring;
        private int measured;

        // A new game, with the real starting kit.
        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        protected boolean clearsBag() {
            return false;
        }

        @Override
        protected void setUp() {
            panel.close();
            flags = game.getQuestFlags();
            log = QuestLog.get();
            journal = zone.getJournalPanel();
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster instanceof Hillock found) {
                    hillock = found;
                }
            }
            if (hillock == null) {
                throw new IllegalStateException("No Hillock on the Strand");
            }
            placeMouse(MOUSE_AWAY);
            script();
        }

        protected abstract String name();

        protected abstract void script();

        @Override
        protected void everyUpdate() {
            if (measuring != null) {
                if (measured > 0) {
                    measuring.add(game.getLastFrameMillis());
                }
                measured++;
            }
        }

        protected void note(String text) {
            FrameCapture.note(name() + ": " + text);
        }

        protected void placeMouse(java.awt.Point point) {
            game.getMouse().placeAt(point.x, point.y);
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

        // A quest's current state for the notes: "a1q1 state = Order 4 (r4), text "...", message "..."".
        protected String state(String questId) {
            QuestLog.Quest quest = log.quest(questId);
            QuestLog.State state = quest.currentState(flags);
            if (state == null) {
                return questId + " state = none (not started, not listed)";
            }
            return questId + " state = Order " + state.order() + " (T:queststates r" + state.row() + "), text \""
                    + state.text() + "\", message \"" + state.message() + "\", isComplete = " + quest.isComplete(flags);
        }

        protected static String flagsOf(QuestLog.State state) {
            return "present " + state.present() + " missing " + state.missing();
        }

        // Kills Hillock through the player's hit path (ZoneScene.strike, as a blow does).
        protected void killHillock() {
            zone.strike(hillock, Damage.physical(1e7));
        }

        protected void pressU(String why) {
            then(1, () -> pressKey(game, KeyEvent.VK_U, true));
            then(3, () -> pressKey(game, KeyEvent.VK_U, false));
            then(1, () -> note("U pressed (" + why + "): open = " + journal.isOpen()));
        }

        protected void noteJournal(String shot) {
            note(shot + ": journal \"" + journal.getTitle() + "\" open = " + journal.isOpen() + " at (" + journal.getLeft()
                    + ", " + journal.getTop() + ") size " + journal.getWidth() + " x " + journal.getHeight()
                    + "; list lines " + journal.getListLines() + "; selected "
                    + (journal.getSelected() == null ? "none" : "\"" + journal.getSelected().getName() + "\"")
                    + "; text lines " + journal.getTextLines() + "; text size " + UiText.TEXT_SIZE + " px");
            for (QuestLog.Quest quest : journal.getListed()) {
                QuestLog.State state = quest.currentState(flags);
                note(shot + ":   listed " + quest.getId() + " \"" + quest.getName() + "\" T:quest r" + quest.getRow()
                        + " Type " + quest.getType() + " -> suffix " + (quest.isOptional() ? "\"(Optional)\"" : "none")
                        + (quest.isComplete(flags) ? ", gold \"" + QuestJournalPanel.COMPLETE + "\"" : "")
                        + "; state Order " + state.order() + " (r" + state.row() + "), message \"" + state.message() + "\"");
            }
        }

        // SAMPLE updates of frame times as things are, then a note.
        protected void measureFrames(String label, int sample) {
            java.util.List<Double> frames = new java.util.ArrayList<>();
            then(1, () -> {
                measured = 0;
                measuring = frames;
            });
            then(sample + 1, () -> {
            });
            then(1, () -> {
                measuring = null;
                note(frameTimeSummary("AC8 " + label, frames));
                note(frameLimits("AC8 " + label, frames));
            });
        }
    }

    // AC1-AC5: the data file's load, Enemy at the Gate through its flags on the Strand (Hillock
    // seen at 1300 px but not at 1500 px, killed through the hit path), the town and reward
    // flags, clearing, and the first-fit rule on The Siren's Cadence.
    static class QuestFlagsHillock extends QuestScript {
        @Override
        protected String name() {
            return "quest_flags_hillock";
        }

        @Override
        protected void script() {
            then(1, () -> {
                note("AC1 data file resources/quests.txt loaded: quests = " + log.getQuests().size() + ", states = "
                        + log.getStateCount());
                for (QuestLog.Quest quest : log.getQuests()) {
                    note("AC6 T:quest r" + quest.getRow() + " " + quest.getId() + " \"" + quest.getName() + "\" Type "
                            + quest.getType() + " (read from the table)");
                }
                note("AC3 flags treated as set in this build (no tutorials): " + QuestFlags.TREATED_AS_SET);
            });
            then(1, () -> {
                note("AC1 a1q1 states in table order:");
                for (QuestLog.State state : log.quest("a1q1").getStates()) {
                    note("AC1   r" + state.row() + " Order " + state.order() + " " + flagsOf(state) + " message \""
                            + state.message() + "\"");
                }
            });
            then(1, () -> {
                int total = 0;
                for (QuestLog.Quest quest : log.getQuests()) {
                    java.util.List<QuestLog.State> states = quest.getStates();
                    total += states.size();
                    note("AC5 " + quest.getId() + " " + states.size() + " states (r" + states.get(0).row() + "-r"
                            + states.get(states.size() - 1).row() + ")");
                }
                note("AC5 sum of all nine = " + total + " (expected 73), a1q7 + a1q8 = "
                        + (log.quest("a1q7").getStates().size() + log.quest("a1q8").getStates().size())
                        + " rows (expected 17, r48-r64)");
            });
            then(1, () -> {
                note("AC2 new game: flags set " + flags.getFlags() + " (entering the Strand set its Visited- flag, "
                        + "WorldAreas 1_1_1 -> " + QuestFlags.visitedFlag("1_1_1") + "); Hillock at ("
                        + Math.round(hillock.getFeetX()) + ", " + Math.round(hillock.getFeetY()) + "), player "
                        + hillockDistance() + " px from him");
                note("AC2 " + state("a1q1"));
            });
            // Each step's wait comes after it: 90 updates (the check runs once a second).
            then(90, () -> standFromHillock(1500));
            then(1, () -> note("AC2 player placed " + hillockDistance() + " px from Hillock, 90 updates later: flag "
                    + "SeenHillock = " + flags.has(ZoneScene.SEEN_HILLOCK) + "; " + state("a1q1")));
            then(90, () -> standFromHillock(1300));
            then(1, () -> {
                note("AC2 player moved " + hillockDistance() + " px from Hillock (range "
                        + ZoneScene.SEEN_HILLOCK_RANGE + " px), 90 updates later: flag SeenHillock = "
                        + flags.has(ZoneScene.SEEN_HILLOCK) + "; " + state("a1q1"));
                FrameCapture.request("quest_flags_hillock_1300px");
            });
            then(5, this::killHillock);
            then(1, () -> {
                note("AC3 Hillock hit through ZoneScene.strike: dead = " + hillock.isDead() + "; flag KilledHillock = "
                        + flags.has(PlayerCombat.KILLED_HILLOCK) + "; " + state("a1q1"));
                QuestLog.State tutorial = log.quest("a1q1").getStates().get(2);
                note("AC3 r2 (Order 2, " + flagsOf(tutorial) + ") fits = " + tutorial.fits(flags)
                        + ": CompletedPassivePointTutorial and CompletedAllTutorials are treated as set");
            });
            then(1, () -> {
                flags.visited("1_1_town");
                note("AC4 QuestFlags.visited(\"1_1_town\") set " + QuestFlags.visitedFlag("1_1_town")
                        + " (T:queststates r1 uses Visited-1_town): has = " + flags.has("Visited-1_town") + "; "
                        + state("a1q1"));
            });
            then(1, () -> {
                flags.set(REWARD_TAKEN);
                note("AC4 debug call set " + REWARD_TAKEN + ": " + state("a1q1"));
            });
            then(1, () -> {
                flags.clearAll();
                note("AC4 every flag cleared: flags " + flags.getFlags() + "; " + state("a1q1"));
            });
            then(1, () -> {
                flags.set("a1q3-SeenMerveil");
                note("AC5 only a1q3-SeenMerveil set: " + state("a1q3"));
                flags.set("a1q3-QuestRewardTaken");
                note("AC5 a1q3-SeenMerveil and a1q3-QuestRewardTaken set: " + state("a1q3")
                        + " (first fitting state wins, by lowest Order)");
                flags.clearAll();
                note("AC5 cleared again: " + state("a1q3") + "; change counter = " + flags.getChanges());
            });
        }
    }

    // AC6-AC8: the journal opened with U through the key events, its four pictures between the
    // flag changes, a click inside it, U and Escape closing it, frame times with it open.
    static class QuestJournalShots extends QuestScript {
        private String targetBefore;
        private String placeBefore;

        @Override
        protected String name() {
            return "quest_journal_panel";
        }

        private String walkTarget() {
            java.awt.geom.Point2D target = zone.getWalkTarget();
            return target == null ? "none" : "(" + Math.round(target.getX()) + ", " + Math.round(target.getY()) + ")";
        }

        private String playerPlace() {
            return "(" + Math.round(player.getFeetX()) + ", " + Math.round(player.getFeetY()) + ")";
        }

        @Override
        protected void script() {
            then(1, () -> note("new game: " + state("a1q1")));
            pressU("new game");
            // Each step's wait comes after it.
            then(2, () -> {
                noteJournal("quest_journal_1");
                FrameCapture.request("quest_journal_1");
            });
            then(90, () -> standFromHillock(1300));
            then(2, () -> {
                note("player " + hillockDistance() + " px from Hillock, 90 updates later: flag SeenHillock = "
                        + flags.has(ZoneScene.SEEN_HILLOCK) + "; " + state("a1q1"));
                noteJournal("quest_journal_2");
                FrameCapture.request("quest_journal_2");
            });
            then(5, () -> {
                killHillock();
                flags.visited("1_1_town");
            });
            then(2, () -> {
                note("Hillock dead = " + hillock.isDead() + ", flags " + flags.getFlags() + "; " + state("a1q1"));
                noteJournal("quest_journal_3");
                FrameCapture.request("quest_journal_3");
            });
            then(5, () -> {
                flags.set(REWARD_TAKEN);
                flags.set("a1q5-ReceivedQuest");
            });
            then(2, () -> {
                note(state("a1q1"));
                note(state("a1q5"));
                noteJournal("quest_journal_4");
                FrameCapture.request("quest_journal_4");
            });
            // A click on the list's second line (Mercy Mission), through the real click path.
            then(1, () -> {
                targetBefore = walkTarget();
                placeBefore = playerPlace();
            });
            java.util.function.Supplier<java.awt.Point> secondLine = () -> journal.getList().textPoint(2);
            then(20, () -> {
                java.awt.Point point = secondLine.get();
                placeMouse(point);
                game.getMouse().setLeftPressed(true);
            });
            then(10, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> {
                java.awt.Point point = secondLine.get();
                String after = walkTarget();
                note("AC7 left click at (" + point.x + ", " + point.y + ") inside the journal (held 20 updates): "
                        + "over window = " + zone.isOverWindow(point.x, point.y) + ", click taken by the panel, last hit "
                        + journal.getLastHit().describe() + "; walk target before " + targetBefore + ", after " + after
                        + "; player " + placeBefore + " -> " + playerPlace() + "; player target unchanged = "
                        + (targetBefore.equals(after) && placeBefore.equals(playerPlace())));
                noteJournal("quest_journal_5");
                FrameCapture.request("quest_journal_5");
                placeMouse(MOUSE_AWAY);
            });
            then(1, () -> note("AC8 measuring with the journal open = " + journal.isOpen()
                    + " and the once-a-second flag check running"));
            measureFrames("300 updates, journal open", 300);
            pressU("again, to close");
            pressU("again, to open");
            then(1, () -> pressKey(game, KeyEvent.VK_ESCAPE, true));
            then(3, () -> pressKey(game, KeyEvent.VK_ESCAPE, false));
            then(1, () -> note("AC7 Escape pressed: open = " + journal.isOpen() + " (the game goes on)"));
        }
    }
}
