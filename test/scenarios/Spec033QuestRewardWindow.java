package scenarios;

import Exile.actors.CharacterClass;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.ui.ItemTooltip;
import Exile.world.QuestFlags;
import Exile.world.QuestLog;
import Exile.ui.QuestRewardWindow;
import Exile.items.QuestRewards;
import Exile.ui.QuestTracker;
import Exile.ui.UiText;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec032Act1DialogueFlags.DialogueScript;
import static scenarios.ScenarioSupport.close;

// The capture scenarios of spec 033-quest-reward-window:
// Quest reward window where the player picks one of the offered gems.
public final class Spec033QuestRewardWindow {
    private Spec033QuestRewardWindow() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("reward_window_logic", RewardWindowLogic::new);
        registry.register("reward_window_panel", RewardWindowPanel::new);
    }

    // Spec 033 (TODO D04), shared by the two reward window scenarios: the offers, what the
    // table says of each (copied here from T:questrewardoffers and T:questrewards to check
    // resources/quest_rewards.txt), and notes on the window.
    abstract static class RewardScript extends DialogueScript {
        // Offer id, its T:questrewardoffers row, its QuestFlag (null: none), its rows in
        // T:questrewards, its Marauder rows.
        protected static final Object[][] OFFERS = {
                {"a1q1", 0, "a1q1-QuestRewardTaken", "r0-35", "r13-15"},
                {"a1q5", 1, "a1q5-QuestRewardTaken", "r535-537", "r535-537 (every class)"},
                {"a1q5b", 2, "a1q5-QuestReward2Taken", "r538-581", "r550-552"},
                {"a1q4", 3, "a1q4-QuestRewardTaken", "r36-69", "r47-50"},
                {"a1q4b", 4, "a1q4-QuestReward2Taken", "r70-81", "r73"},
                {"a1q8", 5, null, "r686", "r686 (every class)"},
                {"a1q7", 6, null, "r675", "r675 (every class)"},
                {"a1q2", 7, "a1q2-QuestRewardTaken", "r148-188", "r158-161"},
                {"a1q2b", 8, "a1q2-NessaRewardTaken", "r82-126 (gems; r127-147 body armours left out)", "r95-99"},
                {"a1q6", 9, null, "r682", "r682 (every class)"},
                {"a1q3", 10, "a1q3-QuestRewardTaken", "r189-245", "r209-215"},
                {"a1q9", 11, null, "r683", "r683 (every class)"},
        };
        // T:queststates r0 Text (a1q1, Order 0), copied from the table.
        protected static final String QUEST_COMPLETE = "Quest Complete - You have killed Hillock and received a reward "
                + "from Tarkleigh.";
        // T:queststates r1 and r3 Text.
        protected static final String TALK_TO_TARKLEIGH = "You have killed Hillock, the zombie attacking the town. Talk "
                + "to Tarkleigh for a reward.";
        protected static final String ENTER_THE_GATE = "You have killed Hillock, the zombie attacking the town. Enter "
                + "through the gate for a reward.";

        protected int gemCount() {
            int count = 0;
            for (Inventory.Placed placed : bag.getItems()) {
                if (placed.item().getKind() == Item.Kind.GEM) {
                    count++;
                }
            }
            return count;
        }

        protected String gemsInBag() {
            StringBuilder names = new StringBuilder();
            for (Inventory.Placed placed : bag.getItems()) {
                if (placed.item().getKind() == Item.Kind.GEM) {
                    names.append(names.length() == 0 ? "" : ", ").append(placed.item().getName()).append(" level ")
                            .append(placed.item().getGemLevel()).append(" at cell (").append(placed.column()).append(", ")
                            .append(placed.row()).append(')');
                }
            }
            return names.length() == 0 ? "none" : names.toString();
        }

        // "Ground Slam (available), Molten Strike (available), ..."
        protected static String cellsOf(QuestRewardWindow window) {
            StringBuilder text = new StringBuilder();
            for (QuestRewardWindow.Cell cell : window.getCells()) {
                text.append(text.length() == 0 ? "" : ", ").append(cell.getName()).append(cell.isAvailable() ? " (available)"
                        : " (not built: " + cell.getOffered().reason() + ")");
            }
            return text.toString();
        }

        protected String journalLine() {
            QuestLog.State state = QuestLog.get().quest("a1q1").currentState(game.getQuestFlags());
            return state == null ? "not started" : "T:queststates r" + state.row() + " \"" + state.text() + "\"";
        }

        protected void noteWindow(String label, QuestRewardWindow window) {
            if (window == null) {
                FrameCapture.note(name() + ": " + label + ": no reward window open");
                return;
            }
            boolean onScreen = window.getLeft() >= 0 && window.getTop() >= 0 && window.getLeft() + window.getWidth() <= 1920
                    && window.getTop() + window.getHeight() <= 1080;
            FrameCapture.note(name() + ": " + label + ": reward window of " + window.getOffer().getId() + " \""
                    + window.getWindowTitle() + "\" at (" + window.getLeft() + ", " + window.getTop() + ") size "
                    + window.getWidth() + " x " + window.getHeight() + "; centred = " + (window.getLeft() * 2
                    + window.getWidth() == 1920) + " (middle x " + (window.getLeft() + window.getWidth() / 2)
                    + "), on the screen = " + onScreen + "; background GenericRewardBackground 849 x 393 at "
                    + QuestRewardWindow.PICTURE_SCALE + "; text " + UiText.TEXT_SIZE + " px (font height "
                    + UiText.fontHeight() + " px)");
            int k = 1;
            for (QuestRewardWindow.Cell cell : window.getCells()) {
                FrameCapture.note(name() + ": " + label + ":   cell " + k++ + " \"" + cell.getName() + "\" (T:questrewards r"
                        + cell.getOffered().reward().row() + ", " + cell.getOffered().reward().baseId() + ") available = "
                        + cell.isAvailable() + ", name lines " + cell.getNameLines() + ", slot " + cell.slotBounds()
                        + ", cell " + cell.bounds() + " (inside the window: " + new java.awt.Rectangle(window.getLeft(),
                        window.getTop(), window.getWidth(), window.getHeight()).contains(cell.bounds()) + ")");
            }
            FrameCapture.note(name() + ": " + label + ":   button \"" + window.getCloseButton().getLabel() + "\" "
                    + window.getCloseButton().bounds());
        }
    }

    // AC1-AC6, AC10: the reward data, the items shown for the Marauder, taking Molten Strike
    // through the debug hook (no NPC panel), the refused takes, the journal text and the frame
    // times with a reward window open.
    static class RewardWindowLogic extends RewardScript {
        private QuestRewardWindow taken;

        @Override
        protected String name() {
            return "reward_window_logic";
        }

        @Override
        protected void script() {
            frameCriterion = "AC10";
            then(1, this::noteData);
            then(1, this::noteItems);
            then(1, this::takeMoltenStrike);
            then(1, this::takeAgain);
            then(1, this::takeIntoFullBag);
            then(1, this::takeNotBuilt);
            then(1, this::noteJournal);
            // AC10: the a1q5 window open (its flag is not set), the mouse on a cell: its tooltip
            // is drawn every frame.
            then(2, () -> {
                talk.openReward("a1q5");
                placeMouse(centre(talk.getReward().getCells().get(1).slotBounds()));
            });
            measureFrames("reward window a1q5 open, the mouse on a cell (its tooltip drawn)");
            then(1, () -> {
                // One shot so the capture run has a picture (the spec asks for none): the window
                // the frame times were measured with.
                FrameCapture.request("reward_window_logic");
                FrameCapture.note(name() + ": AC10 window still open after the frames = " + (talk.getReward() != null)
                        + "; shot reward_window_logic (the a1q5 window of the frame times)");
            });
            then(2, () -> {
            });
        }

        // AC1: per offer the rows loaded, the table rows, the Marauder's rows and the taken flag.
        private void noteData() {
            QuestRewards rewards = QuestRewards.get();
            FrameCapture.note(name() + ": AC1 resources/quest_rewards.txt loaded: " + rewards.getOffers().size()
                    + " offers");
            for (Object[] expected : OFFERS) {
                QuestRewards.Offer offer = rewards.offer((String) expected[0]);
                java.util.List<QuestRewards.Reward> rows = offer.getRewards();
                StringBuilder marauder = new StringBuilder();
                for (QuestRewards.Reward reward : rows) {
                    if (reward.isFor(CharacterClass.MARAUDER)) {
                        marauder.append(marauder.length() == 0 ? "" : ", ").append('r').append(reward.row()).append(' ')
                                .append(rewards.nameOf(reward.baseId()));
                    }
                }
                boolean flagEqual = java.util.Objects.equals(offer.takenFlag(), expected[2]);
                FrameCapture.note(name() + ": AC1 offer " + offer.getId() + " (T:questrewardoffers r" + expected[1]
                        + ", quest " + offer.getQuestId() + "): " + rows.size() + " rows loaded, T:questrewards "
                        + rowSpan(rows) + " (table: " + expected[3] + "); Marauder rows: " + marauder + " (table: "
                        + expected[4] + "); taken flag " + offer.takenFlag() + " equals the table (" + expected[2] + ") = "
                        + flagEqual);
            }
            QuestRewards.Offer a1q1 = rewards.offer("a1q1");
            java.util.List<QuestRewards.Offered> mine = a1q1.itemsFor(CharacterClass.MARAUDER);
            FrameCapture.note(name() + ": AC1 a1q1 has 36 rows = " + (a1q1.getRewards().size() == 36) + ", 3 for the Marauder = "
                    + (mine.size() == 3) + ": " + mine.get(0).name() + " r" + mine.get(0).reward().row() + ", "
                    + mine.get(1).name() + " r" + mine.get(1).reward().row() + ", " + mine.get(2).name() + " r"
                    + mine.get(2).reward().row());
        }

        // "r0-35" for a run of rows, else the runs joined.
        private static String rowSpan(java.util.List<QuestRewards.Reward> rows) {
            StringBuilder text = new StringBuilder();
            int start = -1;
            int last = -2;
            for (QuestRewards.Reward reward : rows) {
                if (reward.row() != last + 1) {
                    if (start >= 0) {
                        text.append(text.length() == 0 ? "" : ", ").append('r').append(start)
                                .append(start == last ? "" : "-" + last);
                    }
                    start = reward.row();
                }
                last = reward.row();
            }
            if (start >= 0) {
                text.append(text.length() == 0 ? "" : ", ").append('r').append(start).append(start == last ? "" : "-" + last);
            }
            return text.toString();
        }

        // AC2: the items the windows show for the Marauder (opened by the debug hook).
        private void noteItems() {
            game.getQuestFlags().clearAll();
            talk.openReward("a1q1");
            QuestRewardWindow window = talk.getReward();
            FrameCapture.note(name() + ": AC2 a1q1 for the Marauder: " + cellsOf(window) + " -> \"Ground Slam, Molten "
                    + "Strike, Shield Crush\" all available = " + (cellsOf(window).equals("Ground Slam (available), "
                    + "Molten Strike (available), Shield Crush (available)")));
            talk.close();
            talk.openReward("a1q5");
            window = talk.getReward();
            boolean noneBuilt = true;
            for (QuestRewardWindow.Cell cell : window.getCells()) {
                noneBuilt &= !cell.isAvailable();
            }
            FrameCapture.note(name() + ": AC2 a1q5 for the Marauder: " + cellsOf(window) + "; " + window.getCells().size()
                    + " items, all not built = " + noneBuilt);
            talk.close();
            for (String id : new String[]{"a1q5b", "a1q4", "a1q4b", "a1q2b", "a1q2", "a1q3", "a1q6", "a1q7", "a1q8", "a1q9"}) {
                talk.openReward(id);
                FrameCapture.note(name() + ": AC2 (other offers, debug hook) " + id + ": " + cellsOf(talk.getReward()));
                talk.close();
            }
        }

        // AC3, AC6 before: Molten Strike taken from a1q1 through the debug hook.
        private void takeMoltenStrike() {
            QuestFlags flags = game.getQuestFlags();
            flags.clearAll();
            flags.set(TOWN);
            flags.set(KILLED_HILLOCK);
            FrameCapture.note(name() + ": AC6 before the take (flags " + flags.getFlags() + "): journal a1q1 = "
                    + journalLine() + "; equals r1 \"Talk to Tarkleigh\" = " + journalLine().contains(TALK_TO_TARKLEIGH)
                    + ", equals r3 \"Enter through the gate\" = " + journalLine().contains(ENTER_THE_GATE));
            int gemsBefore = gemCount();
            boolean flagBefore = flags.has(REWARD_TAKEN);
            java.util.List<String> optionsBefore = game.visibleOptionTitles(TARKLEIGH);
            talk.openReward("a1q1");
            taken = talk.getReward();
            QuestRewardWindow.Result result = taken.take(1);
            FrameCapture.note(name() + ": AC3 take item 2 of a1q1 (" + taken.getCells().get(1).getName() + "): result "
                    + result + "; window open after = " + (talk.getReward() != null));
            FrameCapture.note(name() + ": AC3 inventory gems before " + gemsBefore + ", after " + gemCount() + " (+1 = "
                    + (gemCount() == gemsBefore + 1) + "); the gem taken: " + taken.getLastTaken().getName() + " level "
                    + taken.getLastTaken().getGemLevel() + " (Molten Strike level 1 = " + (taken.getLastTaken().getBase()
                    == ItemBase.MOLTEN_STRIKE_GEM && taken.getLastTaken().getGemLevel() == 1) + "); bag gems: " + gemsInBag());
            FrameCapture.note(name() + ": AC3 flag " + REWARD_TAKEN + " before " + (flagBefore ? "set" : "unset") + ", after "
                    + (flags.has(REWARD_TAKEN) ? "set" : "unset"));
            java.util.List<String> optionsAfter = game.visibleOptionTitles(TARKLEIGH);
            FrameCapture.note(name() + ": AC3 Tarkleigh's visible options before " + optionsBefore + " (Hillock Reward present = "
                    + optionsBefore.contains("Hillock Reward") + "), after " + optionsAfter + " (Hillock Reward present = "
                    + optionsAfter.contains("Hillock Reward") + ")");
        }

        // AC4: a second take on a1q1 (the hook again, and the old window), then a full bag.
        private void takeAgain() {
            QuestFlags flags = game.getQuestFlags();
            int gemsBefore = gemCount();
            java.util.Set<String> flagsBefore = new java.util.TreeSet<>(flags.getFlags());
            boolean reopened = talk.openReward("a1q1");
            QuestRewardWindow.Result again = taken.take(0);
            boolean refused = !reopened && again == QuestRewardWindow.Result.ALREADY_TAKEN;
            FrameCapture.note(name() + ": AC4 second take on a1q1: open again by the hook = " + reopened + " (window shown = "
                    + (talk.getReward() != null) + "), take on the old window = " + again + " -> second take refused = "
                    + refused);
            FrameCapture.note(name() + ": AC4 inventory gems " + gemsBefore + " -> " + gemCount() + " (unchanged = "
                    + (gemCount() == gemsBefore) + "); flags unchanged = " + flagsBefore.equals(new java.util.TreeSet<>(
                    flags.getFlags())) + " " + flags.getFlags());
        }

        private void takeIntoFullBag() {
            QuestFlags flags = game.getQuestFlags();
            // Test hook: the flag taken away, the bag filled with gems, so a1q1 opens again.
            flags.clear(REWARD_TAKEN);
            java.util.List<Inventory.Placed> kept = new java.util.ArrayList<>(bag.getItems());
            int filler = 0;
            while (bag.add(new Item(ItemBase.HEAVY_STRIKE_GEM))) {
                filler++;
            }
            talk.openReward("a1q1");
            QuestRewardWindow window = talk.getReward();
            QuestRewardWindow.Result result = window.take(0);
            FrameCapture.note(name() + ": AC4 bag filled (" + filler + " Heavy Strike gems added, " + bag.getItems().size()
                    + " items): take Ground Slam from a1q1 -> " + result + "; inventory full: refused, offer still open = "
                    + (result == QuestRewardWindow.Result.INVENTORY_FULL && talk.getReward() == window) + "; flag "
                    + REWARD_TAKEN + " unset = " + !flags.has(REWARD_TAKEN));
            talk.close();
            for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
                if (!kept.contains(placed)) {
                    bag.remove(placed.item());
                }
            }
            flags.set(REWARD_TAKEN);
            FrameCapture.note(name() + ": AC4 filler taken out (bag gems: " + gemsInBag() + "), " + REWARD_TAKEN
                    + " set back (the Molten Strike take)");
        }

        // AC5: a not built item of a1q5 refused; the offer stays open.
        private void takeNotBuilt() {
            QuestFlags flags = game.getQuestFlags();
            talk.openReward("a1q5");
            QuestRewardWindow window = talk.getReward();
            int gemsBefore = bag.getItems().size();
            QuestRewardWindow.Result result = window.take(0);
            FrameCapture.note(name() + ": AC5 take " + window.getCells().get(0).getName() + " from a1q5 -> " + result
                    + " (not built: refused = " + (result == QuestRewardWindow.Result.NOT_BUILT) + "); offer still open = "
                    + (talk.getReward() == window) + "; a1q5-QuestRewardTaken unset = " + !flags.has("a1q5-QuestRewardTaken")
                    + "; bag items " + gemsBefore + " -> " + bag.getItems().size());
            talk.close();
        }

        // AC6: the journal with the three flags.
        private void noteJournal() {
            QuestFlags flags = game.getQuestFlags();
            QuestLog.State state = QuestLog.get().quest("a1q1").currentState(flags);
            FrameCapture.note(name() + ": AC6 flags " + flags.getFlags() + ": journal a1q1 = " + journalLine()
                    + "; equals T:queststates r0 word for word = " + (state != null && QUEST_COMPLETE.equals(state.text()))
                    + "; quest complete = " + QuestLog.get().quest("a1q1").isComplete(flags));
        }
    }

    // AC7-AC9: Tarkleigh's list opened through the click path after Hillock's kill, "Hillock
    // Reward" clicked, Ground Slam hovered then clicked, the inventory open with it; then the
    // a1q5 window (debug hook) with a not built item hovered.
    static class RewardWindowPanel extends RewardScript {
        // Updates (60 a second) a flag's tracker banner takes to go, with a margin.
        private static final int BANNER_WAIT = (int) Math.ceil(QuestTracker.BANNER_SECONDS * 60) + 60;
        // A ground point left of the window, away from Tarkleigh and the HUD.
        private static final java.awt.Point GROUND = new java.awt.Point(420, 760);
        private String placeBefore;
        private int gemsBefore;

        @Override
        protected String name() {
            return "reward_window_panel";
        }

        @Override
        protected void script() {
            then(1, () -> {
                QuestFlags flags = game.getQuestFlags();
                flags.clearAll();
                flags.set(TOWN);
                flags.set(KILLED_HILLOCK);
                standAt(tarkleigh, 100);
                FrameCapture.note(name() + ": flags " + flags.getFlags() + " (the town stands in the first zone: Lioneye's "
                        + "Watch's map is not built, M01); Tarkleigh's options " + game.visibleOptionTitles(TARKLEIGH));
            });
            then(BANNER_WAIT, () -> {
            });
            click(() -> onNpc(tarkleigh));
            then(2, () -> {
                placeMouse(MOUSE_AWAY);
                FrameCapture.note(name() + ": clicked Tarkleigh: list open = " + (talk.getList() != null) + ", rows "
                        + rowsOf(talk.getList()));
            });
            click(() -> centre(talk.getList().row("Hillock Reward").bounds()));
            then(2, () -> placeMouse(MOUSE_AWAY));
            then(2, () -> {
                FrameCapture.request("reward_window_open");
                FrameCapture.note(name() + ": AC7 reward_window_open: \"Hillock Reward\" clicked: list open = "
                        + (talk.getList() != null) + ", reward window open = " + (talk.getReward() != null)
                        + "; flag a1q1-QuestRewardSeen set by the row = " + game.getQuestFlags().has("a1q1-QuestRewardSeen"));
                noteWindow("AC7 reward_window_open", talk.getReward());
            });
            // AC9: a click outside the window while it is open.
            then(1, () -> {
                placeBefore = playerPlace();
                placeMouse(GROUND);
            });
            click(() -> GROUND);
            then(20, () -> {
            });
            then(1, () -> FrameCapture.note(name() + ": AC9 click on the ground outside the open window " + GROUND
                    + ": window still open = " + (talk.getReward() != null) + ", player " + placeBefore + " -> "
                    + playerPlace() + " (equal = " + placeBefore.equals(playerPlace()) + "), walk target "
                    + zone.getWalkTarget() + " (the click did nothing)"));
            then(1, () -> placeMouse(centre(talk.getReward().getCells().get(0).slotBounds())));
            then(2, () -> {
                QuestRewardWindow.Cell cell = talk.getReward().getCells().get(0);
                FrameCapture.request("reward_window_tooltip");
                FrameCapture.note(name() + ": AC7 reward_window_tooltip: mouse on \"" + cell.getName() + "\" "
                        + centre(cell.slotBounds()) + "; tooltip lines " + ItemTooltip.textOf(cell.getOffered().makeItem(),
                        player));
            });
            // AC9: the click on Ground Slam takes it and never moves the player.
            then(1, () -> {
                placeBefore = playerPlace();
                gemsBefore = gemCount();
            });
            click(() -> centre(talk.getReward().getCells().get(0).slotBounds()));
            then(10, () -> {
            });
            then(1, () -> {
                FrameCapture.note(name() + ": AC9 click on the Ground Slam cell: player " + placeBefore + " -> " + playerPlace()
                        + " (equal = " + placeBefore.equals(playerPlace()) + "), walk target " + zone.getWalkTarget());
                FrameCapture.note(name() + ": AC7 taken: reward window open = " + (talk.getReward() != null) + ", talk open = "
                        + talk.isOpen() + "; gems " + gemsBefore + " -> " + gemCount() + "; bag gems: " + gemsInBag()
                        + "; flag " + REWARD_TAKEN + " set = " + game.getQuestFlags().has(REWARD_TAKEN));
            });
            // AC9: after it closed, a click on the ground is not swallowed: it walks.
            click(() -> GROUND);
            then(1, () -> {
                FrameCapture.note(name() + ": AC9 click on the ground after the window closed: walk target "
                        + zone.getWalkTarget() + " (not swallowed = " + (zone.getWalkTarget() != null) + ")");
                standAt(tarkleigh, 100);
                placeMouse(MOUSE_AWAY);
            });
            // The take completes the quest: the tracker's "Quest Complete" banner shows at the top
            // (QuestTracker.BANNER_SECONDS); it is let fade before the next shots.
            then(BANNER_WAIT, () -> {
            });
            // AC7: the inventory open (the I key's toggle), then Tarkleigh's list again.
            then(4, () -> {
                if (!panel.isOpen()) {
                    panel.toggle();
                }
            });
            click(() -> onNpc(tarkleigh));
            then(2, () -> placeMouse(MOUSE_AWAY));
            then(2, () -> {
                FrameCapture.request("reward_window_taken");
                FrameCapture.note(name() + ": AC7 reward_window_taken: inventory open = " + panel.isOpen() + ", bag gems: "
                        + gemsInBag() + "; Tarkleigh's list open = " + (talk.getList() != null) + " with rows "
                        + (talk.getList() == null ? "-" : rowsOf(talk.getList())) + " (Hillock Reward gone = "
                        + !game.visibleOptionTitles(TARKLEIGH).contains("Hillock Reward") + "); player " + playerPlace()
                        + ", " + distance(tarkleigh) + " px from Tarkleigh; journal a1q1 = " + journalLine());
            });
            // AC8: the a1q5 window by the debug hook, a not built item hovered.
            then(1, () -> {
                talk.close();
                panel.close();
                boolean opened = talk.openReward("a1q5");
                FrameCapture.note(name() + ": AC8 a1q5 opened by the debug hook = " + opened);
                noteWindow("AC8 reward_window_notbuilt", talk.getReward());
                placeMouse(centre(talk.getReward().getCells().get(0).slotBounds()));
            });
            then(2, () -> {
                QuestRewardWindow.Cell cell = talk.getReward().getCells().get(0);
                FrameCapture.request("reward_window_notbuilt");
                FrameCapture.note(name() + ": AC8 reward_window_notbuilt: mouse on \"" + cell.getName() + "\": greyed = "
                        + !cell.isAvailable() + ", tooltip \"" + cell.getName() + "\" / \"" + cell.getOffered().reason() + "\"");
            });
            // Escape closes it (the game's quit key goes to the windows first).
            then(1, () -> FrameCapture.note(name() + ": Escape taken by the window = " + zone.getInput().takeEscape()
                    + ", reward window open after = " + (talk.getReward() != null)));
        }
    }
}
