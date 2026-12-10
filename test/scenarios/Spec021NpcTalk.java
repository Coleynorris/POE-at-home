package scenarios;

import Exile.actors.Npc;
import Exile.actors.NpcTalk;
import Exile.ui.NpcTalkPanel;
import Exile.ui.UiList;
import Exile.ui.UiText;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 021-npc-talk:
// NPC talk: click an NPC, walk to them, pick from an option list and read their speech.
public final class Spec021NpcTalk {
    private Spec021NpcTalk() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("npc_menu", NpcMenu::new);
        registry.register("npc_speech", NpcSpeech::new);
        registry.register("npc_walk_talk", NpcWalkTalk::new);
    }

    // AC1-AC3, AC8: Tarkleigh about 300 px away clicked through the click path, the player
    // walks up, the mouse on "Introduction"; the rows, their looks and the frame times.
    static class NpcMenu extends NpcScript {
        private String before;
        private int swingsBefore;

        @Override
        protected String name() {
            return "npc_menu";
        }

        @Override
        protected void script() {
            // From the north: he ends up below the player, his label clear of the list.
            then(1, () -> standAt(tarkleigh, 300, new double[]{270, 255, 285, 240, 300, 180, 0}));
            then(4, () -> {
                before = playerPlace();
                swingsBefore = zone.getCombat().getLog().getSwingCount();
                FrameCapture.note("npc_menu: player at " + before + ", " + distance(tarkleigh) + " px from Tarkleigh");
            });
            click(() -> onNpc(tarkleigh));
            then(1, () -> FrameCapture.note("npc_menu: clicked Tarkleigh at " + game.getMouse().getX() + ", "
                    + game.getMouse().getY() + " (his body): talk window open = " + talk.isOpen() + ", walking to him = "
                    + (zone.getTalkTarget() == tarkleigh)));
            then(120, () -> {
            });
            then(1, () -> {
                NpcTalkPanel.OptionList list = talk.getList();
                FrameCapture.note("npc_menu: after the walk: player " + before + " -> " + playerPlace() + ", distance "
                        + distance(tarkleigh) + " px (<= 150 = " + (zone.distanceTo(tarkleigh) <= 150)
                        + "), talk window open = " + talk.isOpen() + ", list of " + (list == null ? "none" : list.getName())
                        + ", attacks started = " + (zone.getCombat().getLog().getSwingCount() - swingsBefore));
                placeMouse(centre(list.row("Introduction").bounds()));
            });
            then(4, () -> {
                NpcTalkPanel.OptionList list = talk.getList();
                FrameCapture.request("npc_menu");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_menu: list at (%d, %d) size %d x %d: centre x = %d (|centre - 960| = %d <= 40: %b), top y = %d "
                                + "(hangs from the top edge as the game's, spec 122: %b); name \"%s\" (%d px, "
                                + "NpcTalkPanel.NAME_TEXT) centred on the title bar %s (an NPCMenuBar%s piece); one dark "
                                + "see-through body (15,12,10 at 200/255, 1 px bronze rim) behind the title bar and every row",
                        list.getLeft(), list.getTop(), list.getWidth(), list.getHeight(),
                        list.getLeft() + list.getWidth() / 2, Math.abs(list.getLeft() + list.getWidth() / 2 - 960),
                        Math.abs(list.getLeft() + list.getWidth() / 2 - 960) <= 40, list.getTop(),
                        list.getTop() == NpcTalkPanel.TOP, list.getName(), NpcTalkPanel.NAME_TEXT_SIZE,
                        list.titleBarBounds(), list.isWide() ? "Wide" : ""));
                FrameCapture.note("npc_menu: title bar " + (list.isWide() ? "NPCMenuBarWide (642x71 atlas px)"
                        : "NPCMenuBar (396x71 atlas px)") + " at " + NpcTalkPanel.PICTURE_SCALE + " scale; rows of plain "
                        + "text " + list.getRows().get(0).bounds().width + " x " + list.getRows().get(0).bounds().height
                        + " px, NPCDivider (257x4) between two kinds of rows (spec 122); widest label "
                        + widestLabel(list) + " px; label font " + NpcTalkPanel.ROW_TEXT_SIZE + " px; no quest marker "
                        + "(the game's quest rows have none, spec 122)");
                int k = 1;
                int lastRank = -1;
                boolean ordered = true;
                for (NpcTalkPanel.MenuRow row : list.getRows()) {
                    NpcTalk.Option option = row.getOption();
                    FrameCapture.note("npc_menu: option " + k++ + ": " + option.title() + " category=" + option.category()
                            + " marked=" + row.isMarked() + " (row " + row.bounds() + ")");
                    ordered &= option.category().getRank() >= lastRank;
                    lastRank = option.category().getRank();
                }
                FrameCapture.note("npc_menu: categories ordered = " + ordered
                        + " (QuestReward, Gossip, Quests, BuyItems, SellItems, IdentifyItems, Goodbye; spec 122)");
                for (NpcTalkPanel.MenuRow row : list.getRows()) {
                    FrameCapture.note("npc_menu: row " + row.getOption().title() + " look=" + row.getLook());
                }
                FrameCapture.note("npc_menu: mouse at (" + game.getMouse().getX() + ", " + game.getMouse().getY()
                        + "), the middle of row Introduction; Tarkleigh's label hovered = "
                        + (zone.npcAt(game.getMouse().getX(), game.getMouse().getY()) != null));
                java.awt.Rectangle label = tarkleigh.labelBounds();
                int labelTop = zone.getCamera().toScreenY(label.y);
                FrameCapture.note("npc_menu: Tarkleigh's label \"" + tarkleigh.getName() + "\" on the screen at ("
                        + zone.getCamera().toScreenX(label.x) + ", " + labelTop + ") size " + label.width + " x " + label.height
                        + ", below the list's bottom (" + (list.getTop() + list.getHeight()) + ") = "
                        + (labelTop >= list.getTop() + list.getHeight()));
            });
            measureFrames("option list open, mouse on Introduction");
        }

        private static int widestLabel(NpcTalkPanel.OptionList list) {
            int widest = 0;
            for (NpcTalkPanel.MenuRow row : list.getRows()) {
                widest = Math.max(widest, UiText.width(row.getOption().title(), NpcTalkPanel.ROW_TEXT_SIZE));
            }
            return widest;
        }
    }

    // AC4, AC5, AC8: "Introduction" picked (speech text against the table), Continue, then
    // the Hillock reward text (two paragraphs; since D03 the r23 "Introduction" says it while
    // the reward isn't taken) scrolled by the wheel; frame times with the speech open.
    static class NpcSpeech extends NpcScript {
        private static final String REWARD_TAKEN = "a1q1-QuestRewardTaken";
        private int firstBefore;

        @Override
        protected String name() {
            return "npc_speech";
        }

        @Override
        protected void script() {
            // Since D03 the flags pick Tarkleigh's "Introduction": r24 (TarkleighIntroduction) once
            // the Hillock reward is taken, r23 (the two-paragraph TarkleighHillockReward) before.
            then(1, () -> {
                standAt(tarkleigh, 100);
                game.getQuestFlags().set(REWARD_TAKEN);
            });
            then(4, () -> {
            });
            click(() -> onNpc(tarkleigh));
            then(2, () -> FrameCapture.note("npc_speech: clicked Tarkleigh from " + distance(tarkleigh)
                    + " px: talk window open = " + talk.isOpen()));
            click(() -> centre(talk.getList().row("Introduction").bounds()));
            then(2, () -> placeMouse(new java.awt.Point(960, 1000)));
            then(2, () -> {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                FrameCapture.request("npc_speech");
                noteSpeech(speech, NpcTalk.get().text("TarkleighIntroduction"), "T:npctextaudio r21 TarkleighIntroduction");
            });
            click(() -> centre(talk.getSpeech().getContinueButton().bounds()));
            then(2, () -> FrameCapture.note("npc_speech: Continue -> list open = " + (talk.getList() != null)
                    + ", speech open = " + (talk.getSpeech() != null)));
            // The reward not taken: "Introduction" is r23, the two-paragraph text.
            then(1, () -> game.getQuestFlags().clear(REWARD_TAKEN));
            then(2, () -> {
            });
            click(() -> centre(talk.getList().row("Introduction").bounds()));
            then(2, () -> {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                noteSpeech(speech, NpcTalk.get().text("TarkleighHillockReward"), "T:npctextaudio r20 TarkleighHillockReward");
                FrameCapture.note("npc_speech: Hillock Reward paragraphs = " + speech.paragraphs()
                        + " (a blank line between them: line " + blankLine(speech.getLines()) + " is empty)");
                placeMouse(speech.getLines().textPoint(2));
            });
            then(2, () -> {
                UiList lines = talk.getSpeech().getLines();
                firstBefore = lines.getFirstVisible();
                FrameCapture.request("npc_speech_reward");
                FrameCapture.note("npc_speech: Hillock Reward needs scrolling = " + (lines.getLineCount() > lines.getVisibleLines())
                        + " (" + lines.getLineCount() + " lines, " + lines.getVisibleLines() + " shown); first visible before = "
                        + firstBefore);
            });
            for (int i = 0; i < 3; i++) {
                then(2, () -> game.getMouse().turnWheel(1));
            }
            then(2, () -> {
                UiList lines = talk.getSpeech().getLines();
                FrameCapture.request("npc_speech_scrolled");
                FrameCapture.note("npc_speech: after 3 wheel steps: first visible = " + lines.getFirstVisible()
                        + " (greater than " + firstBefore + " = " + (lines.getFirstVisible() > firstBefore) + "), last visible "
                        + lines.getLastVisible() + " of " + lines.getLineCount());
            });
            measureFrames("speech panel open (Hillock Reward), mouse on its text");
            // The scrolled text left with Continue and picked again starts at its first line.
            then(1, () -> FrameCapture.note("npc_speech: before Continue: Hillock Reward first visible = "
                    + talk.getSpeech().getLines().getFirstVisible()));
            click(() -> centre(talk.getSpeech().getContinueButton().bounds()));
            click(() -> centre(talk.getList().row("Introduction").bounds()));
            then(2, () -> placeMouse(new java.awt.Point(960, 1000)));
            then(2, () -> {
                UiList lines = talk.getSpeech().getLines();
                FrameCapture.request("npc_speech_reopen");
                FrameCapture.note("npc_speech: Continue, then Hillock Reward picked again: first visible after reopen = "
                        + lines.getFirstVisible() + " (= 1: " + (lines.getFirstVisible() == 1) + "), first line \""
                        + lines.getLine(lines.getFirstVisible()) + "\"");
            });
        }

        private void noteSpeech(NpcTalkPanel.Speech speech, String table, String source) {
            UiList lines = speech.getLines();
            StringBuilder shown = new StringBuilder();
            int widest = 0;
            for (String line : lines.getLines()) {
                shown.append(shown.length() == 0 ? "" : line.isEmpty() ? "\n" : " ").append(line);
                widest = Math.max(widest, UiText.width(line, NpcTalkPanel.ROW_TEXT_SIZE));
            }
            // A blank line stands for the table's paragraph break.
            String fromList = shown.toString().replace(" \n ", NpcTalk.PARAGRAPH_BREAK).replace("\n ", NpcTalk.PARAGRAPH_BREAK);
            boolean equal = fromList.equals(table);
            FrameCapture.note("npc_speech: speech \"" + speech.getTitle() + "\" open = " + (talk.getSpeech() == speech)
                    + ", list open = " + (talk.getList() != null) + "; text from " + source);
            FrameCapture.note("npc_speech: speech text equals table = " + equal + "; number of lines = " + lines.getLineCount()
                    + ", shown " + lines.getVisibleLines() + "; widest line = " + widest + " px, block width = "
                    + lines.textWidth() + " px (<= : " + (widest <= lines.textWidth()) + "); panel " + speech.getLeft() + ", "
                    + speech.getTop() + " size " + speech.getWidth() + " x " + speech.getHeight()
                    + "; row \"" + speech.getContinueButton().getLabel() + "\" " + speech.getContinueButton().bounds()
                    + " (the only row, as the game's speech; Goodbye is the list's last row)");
            for (int i = 1; i <= lines.getLineCount(); i++) {
                FrameCapture.note("npc_speech:   line " + i + ": \"" + lines.getLine(i) + "\" (" + UiText.width(lines.getLine(i),
                        NpcTalkPanel.ROW_TEXT_SIZE) + " px)");
            }
        }

        private static int blankLine(UiList lines) {
            for (int i = 1; i <= lines.getLineCount(); i++) {
                if (lines.getLine(i).isEmpty()) {
                    return i;
                }
            }
            return -1;
        }
    }

    // AC6, AC7: the seven cases of the walk-and-talk path, the Dying Exile's list, no attack
    // on NPC clicks, and the inventory closing the window.
    static class NpcWalkTalk extends NpcScript {
        private String before;
        private int swingsBefore;
        private int swingsAtStart;
        // Update at which the window opened during case 1 (-1: not yet), and what was seen then.
        private int openedAt = -1;
        private String atOpening;
        private boolean watchOpening;
        private int pressAt;
        // Where the player was when the window closed during case 4.
        private boolean watchClosing;
        private String atClosing = "never";

        @Override
        protected String name() {
            return "npc_walk_talk";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (watchOpening && openedAt < 0 && talk.isOpen()) {
                openedAt = updates;
                atOpening = "player " + playerPlace() + ", distance " + distance(tarkleigh) + " px (<= 150 = "
                        + (zone.distanceTo(tarkleigh) <= 150) + "), walk stopped = " + (zone.getWalkTarget() == null);
            }
            if (watchClosing && atClosing.equals("never") && !talk.isOpen()) {
                atClosing = "at player " + playerPlace() + ", " + distance(tarkleigh) + " px from Tarkleigh (> 400 = "
                        + (zone.distanceTo(tarkleigh) > 400) + ")";
            }
        }

        @Override
        protected void script() {
            then(1, () -> swingsAtStart = zone.getCombat().getLog().getSwingCount());

            // (1) From 600 px: closed right after the click, open once within 150 px.
            then(1, () -> standAt(tarkleigh, 600));
            then(4, this::remember);
            click(() -> onNpc(tarkleigh));
            then(1, () -> {
                watchOpening = true;
                FrameCapture.note("npc_walk_talk: case 1: click on Tarkleigh from " + before + " (" + distance(tarkleigh)
                        + " px): right after the click talk window open = " + talk.isOpen() + ", walking to him = "
                        + (zone.getTalkTarget() == tarkleigh));
            });
            then(200, () -> {
            });
            then(1, () -> {
                watchOpening = false;
                FrameCapture.note("npc_walk_talk: case 1: talk window open = " + talk.isOpen() + " at update " + openedAt
                        + ": " + atOpening + "; player " + before + " -> " + playerPlace() + ", attacks started = "
                        + (zone.getCombat().getLog().getSwingCount() - swingsBefore));
            });

            // (3) A click inside the open window (the name band, no row): consumed, no walk.
            then(1, () -> {
                remember();
                NpcTalkPanel.OptionList list = talk.getList();
                placeMouse(new java.awt.Point(list.getLeft() + 20, list.getTop() + 20));
                game.getMouse().setLeftPressed(true);
            });
            // (A step's wait comes after it: the next step runs that many updates later.)
            then(20, () -> {
                FrameCapture.note("npc_walk_talk: case 3: press inside the window at (" + game.getMouse().getX() + ", "
                        + game.getMouse().getY() + "): over the window = " + zone.isOverWindow(game.getMouse().getX(),
                        game.getMouse().getY()) + ", consumed = " + zone.isClickTaken());
                game.getMouse().setLeftPressed(false);
            });
            then(1, () -> FrameCapture.note("npc_walk_talk: case 3: 20 updates later: player " + before + " -> "
                    + playerPlace() + ", player moved = " + !before.equals(playerPlace()) + ", talk window still open = "
                    + talk.isOpen()));

            // (4) The player walks 450 px away: the window closes on the way.
            then(150, () -> {
                remember();
                double[] away = awayFrom(tarkleigh, 450);
                zone.walkTo(away[0], away[1]);
                watchClosing = true;
                FrameCapture.note("npc_walk_talk: case 4: walking to (" + Math.round(away[0]) + ", " + Math.round(away[1])
                        + "), 450 px from Tarkleigh; talk window open = " + talk.isOpen());
            });
            then(1, () -> {
                watchClosing = false;
                FrameCapture.note("npc_walk_talk: case 4: closed " + atClosing + "; at the end of the walk: player " + before
                        + " -> " + playerPlace() + ", distance " + distance(tarkleigh) + " px, walk target "
                        + (zone.getWalkTarget() == null ? "none (arrived)" : "still set") + ": talk window open = "
                        + talk.isOpen());
            });

            // (2) From 80 px: open in the update that reads the click.
            then(1, () -> standAt(tarkleigh, 80));
            then(4, this::remember);
            then(1, () -> {
                placeMouse(onNpc(tarkleigh));
                game.getMouse().setLeftPressed(true);
                pressAt = updates;
            });
            then(1, () -> FrameCapture.note("npc_walk_talk: case 2: click on Tarkleigh from " + before + " ("
                    + distance(tarkleigh) + " px): talk window open = " + talk.isOpen() + " after " + (updates - pressAt)
                    + " update (the one that read the press); player " + before + " -> " + playerPlace()
                    + ", attacks started = " + (zone.getCombat().getLog().getSwingCount() - swingsBefore)));
            then(2, () -> game.getMouse().setLeftPressed(false));

            // (7) "Goodbye" closes it.
            then(1, this::remember);
            click(() -> centre(talk.getList().row("Goodbye").bounds()));
            then(2, () -> FrameCapture.note("npc_walk_talk: case 7: click on the Goodbye row: talk window open = "
                    + talk.isOpen() + "; player " + before + " -> " + playerPlace() + ", player moved = "
                    + !before.equals(playerPlace())));

            // (6) Escape closes the speech and the list in one press.
            click(() -> onNpc(tarkleigh));
            click(() -> centre(talk.getList().row("Introduction").bounds()));
            then(1, () -> {
                remember();
                FrameCapture.note("npc_walk_talk: case 6: before Escape: speech open = " + (talk.getSpeech() != null)
                        + ", list open = " + (talk.getList() != null) + ", player " + before);
                pressKey(game, KeyEvent.VK_ESCAPE, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_ESCAPE, false));
            then(2, () -> FrameCapture.note("npc_walk_talk: case 6: one Escape press: speech open = "
                    + (talk.getSpeech() != null) + ", list open = " + (talk.getList() != null) + ", talk window open = "
                    + talk.isOpen() + " (the game still runs); player " + before + " -> " + playerPlace()
                    + ", player moved = " + !before.equals(playerPlace())));

            // (7, again) from a speech: Continue, then the list's Goodbye (since spec 122 the
            // speech has only the Continue row, as the game's).
            click(() -> onNpc(tarkleigh));
            // "Lioneye's Watch" (T:npctalk r29) shows for any flags; since D03 "Brutus" needs Visited-1_7.
            click(() -> centre(talk.getList().row("Lioneye's Watch").bounds()));
            then(1, this::remember);
            click(() -> centre(talk.getSpeech().getContinueButton().bounds()));
            click(() -> centre(talk.getList().row("Goodbye").bounds()));
            then(2, () -> FrameCapture.note("npc_walk_talk: case 7: Continue, then the list's Goodbye: talk window open = "
                    + talk.isOpen() + "; player " + before + " -> " + playerPlace() + ", player moved = "
                    + !before.equals(playerPlace())));

            // (5) A click on empty ground while walking to the NPC cancels the talk.
            then(1, () -> standAt(tarkleigh, 600));
            then(4, this::remember);
            click(() -> onNpc(tarkleigh));
            then(10, () -> {
            });
            click(() -> {
                double[] ground = awayFrom(tarkleigh, zone.distanceTo(tarkleigh) + 150);
                return new java.awt.Point(zone.getCamera().toScreenX(ground[0]), zone.getCamera().toScreenY(ground[1]));
            });
            then(150, () -> FrameCapture.note("npc_walk_talk: case 5: clicked empty ground at (" + game.getMouse().getX()
                    + ", " + game.getMouse().getY() + ") while walking to Tarkleigh: walking to him = "
                    + (zone.getTalkTarget() == tarkleigh)));
            then(1, () -> FrameCapture.note("npc_walk_talk: case 5: at arrival (walk target "
                    + (zone.getWalkTarget() == null ? "none, arrived" : "still set") + "): player " + before + " -> "
                    + playerPlace() + ", distance " + distance(tarkleigh) + " px, open = " + talk.isOpen()));

            // The Dying Exile has no list (spec 022): his speech opens at once. This scenario
            // starts with the testing kit's club in hand, so it is his weapon speech.
            then(1, () -> standAt(exile, 80));
            then(4, this::remember);
            click(() -> onNpc(exile));
            then(2, () -> {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                FrameCapture.request("npc_walk_talk_exile_speech");
                FrameCapture.note("npc_walk_talk: Dying Exile clicked from " + distance(exile) + " px: talk window open = "
                        + talk.isOpen() + ", option list shown = " + (talk.getList() != null) + ", speech text equals "
                        + "T:npctextaudio r154 WoundedExileBeachWeapon = " + (speech != null
                        && speech.getText().equals(NpcTalk.get().text("WoundedExileBeachWeapon")))
                        + ", attacks started = " + (zone.getCombat().getLog().getSwingCount() - swingsBefore));
            });

            // AC7: the inventory opened while the window is open closes it (with Tarkleigh:
            // the exile's scene goes on once his speech is closed).
            then(1, () -> {
                talk.close();
                FrameCapture.note("npc_walk_talk: AC7 attacks started over every NPC click = "
                        + (zone.getCombat().getLog().getSwingCount() - swingsAtStart));
            });
            then(1, () -> standAt(tarkleigh, 80));
            then(4, this::remember);
            click(() -> onNpc(tarkleigh));
            then(1, () -> {
                FrameCapture.note("npc_walk_talk: AC7 before I: talk window open = " + talk.isOpen() + ", inventory open = "
                        + zone.isInventoryOpen());
                pressKey(game, KeyEvent.VK_I, true);
            });
            then(3, () -> pressKey(game, KeyEvent.VK_I, false));
            then(2, () -> {
                FrameCapture.request("npc_walk_talk_inventory");
                FrameCapture.note("npc_walk_talk: AC7 after I: talk window open = " + talk.isOpen() + ", inventory open = "
                        + zone.isInventoryOpen());
            });
        }

        private void remember() {
            before = playerPlace();
            swingsBefore = zone.getCombat().getLog().getSwingCount();
        }

        // A point on open ground that far from the NPC, on the player's side (straight on
        // from the NPC through the player), or the nearest such point found around it.
        private double[] awayFrom(Npc npc, double distance) {
            double base = Math.atan2(player.getFeetY() - npc.getFeetY(), player.getFeetX() - npc.getFeetX());
            for (int step = 0; step < 12; step++) {
                double angle = base + Math.toRadians(step % 2 == 0 ? step * 10 : -step * 10);
                double x = npc.getFeetX() + Math.cos(angle) * distance;
                double y = npc.getFeetY() + Math.sin(angle) * distance;
                if (clearLine(x, y, player.getFeetX(), player.getFeetY())) {
                    return new double[]{x, y};
                }
            }
            return new double[]{npc.getFeetX() + Math.cos(base) * distance, npc.getFeetY() + Math.sin(base) * distance};
        }
    }
}
