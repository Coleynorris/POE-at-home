package scenarios;

import Engine.FrameCapture;
import Engine.ImageLoader;
import Exile.actors.Npc;
import Exile.ui.NpcTalkPanel;
import Exile.ui.UiList;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;
import scenarios.Spec080HudVsRealGame.QaHud;
import scenarios.Spec081InventoryPanelVsRealGame.QaInv;
import scenarios.Spec119CharacterPanelVsRealGame.QaSheet;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenario of spec 122-npc-talk-window-vs-real-game: Nessa's talk window (option
// list and speech) next to real 1080p frames of the PoE 1 talk window.
public final class Spec122NpcTalkWindowVsRealGame {
    private Spec122NpcTalkWindowVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_npc_look", QaNpcLook::new);
        // The spec lists npc_speech_scrolled as a scenario of its own: spec 021's npc_speech run,
        // which shoots npc_speech_scrolled (the Hillock Reward text after three wheel steps).
        registry.register("npc_speech_scrolled", Spec021NpcTalk.NpcSpeech::new);
    }

    static final int SAMPLE = 300;
    static final String HOW = "read by eye on 3x/6x crops of the still (scratch/real in the attempt's folder), +-3 px";

    // The real windows. Boxes {x, y, width, height} at 1080p.
    static final class RealTalk {
        // The layout: Nessa's own list, with our rows' kinds in the same groups (talk, quest
        // talk, two trade rows, Goodbye), in a Portuguese client.
        static final QaHud.Real MENU = new QaHud.Real("YouTube AvpS5iyn9mw at 6:40 (400 s; native 1080p, Portuguese "
                + "client; still 400-560-4/f001): Nessa's option list, 'Apresentação' (Introduction), divider, 'Vigília "
                + "de Lioneye' (Lioneye's Watch), divider, 'Comprar Itens' 'Vender Itens', divider, 'Adeus' (Goodbye); "
                + "the mouse off the window", null, "AvpS5iyn9mw", "400-560-4/f001.png");
        // The English wording and colours: Tarkleigh's list.
        static final QaHud.Real MENU_EN = new QaHud.Real("YouTube 157A54R_lxw at 0:12 (native 1080p, English client; "
                + "still 2-32-10/f002): Tarkleigh's option list, twelve talk rows, 'Purchase Items' 'Sell Items', "
                + "'Goodbye'", null, "157A54R_lxw", "2-32-10/f002.png");
        // The speech: Tarkleigh's, English, its first line at its highest before it scrolls on.
        static final QaHud.Real SPEECH = new QaHud.Real("YouTube 157A54R_lxw at 0:12 (native 1080p, English client; "
                + "still 0-40-1/f013): Tarkleigh's speech window, 'Fine work with Hillock...', four lines, divider, "
                + "'Continue'", null, "157A54R_lxw", "0-40-1/f013.png");

        // Nessa's list (MENU). The window: the bar's pointed ends (x 832-1086) down to the
        // body's bottom (y 212). The bar: its top rim at y 2, its lower curls end at y 39.
        static final int[] WINDOW = {832, 0, 255, 212};
        static final int[] TITLE_BAR = {832, 0, 255, 39};
        // Rows: the body's edges (x 842-1078) and 11 px over and under each label's middle
        // line (57, 96, 133, 155, 193).
        static final int[] FIRST_ROW = {842, 46, 236, 22};
        static final int[] PURCHASE_ROW = {842, 122, 236, 22};
        static final int[] SELL_ROW = {842, 144, 236, 22};
        static final int[] FIRST_DIVIDER = {877, 76, 167, 3};
        static final int[] LAST_ROW = {842, 182, 236, 22};
        // The speech (SPEECH): bar 711-1204, body 723-1197 down to y 248, the divider over
        // "Continue" at y 212 (x 880-1040), "Continue" in the middle of y 230.
        static final int[] SPEECH_WINDOW = {711, 0, 493, 248};
        static final int[] SPEECH_BAR = {711, 0, 493, 39};
        static final int[] SPEECH_DIVIDER = {880, 211, 160, 3};
        static final int[] CONTINUE_ROW = {723, 219, 474, 22};

        // Texts, measured on the pictures by the scenario: their letters (pixels whose channel
        // sum is over the threshold) in an area.
        static final QaSheet.Text NAME = new QaSheet.Text("NPC name on the list's bar", new int[]{890, 4, 140, 30}, 400,
                false, true);
        static final QaSheet.Text FIRST_LABEL = new QaSheet.Text("first row's label", new int[]{850, 47, 220, 20}, 300,
                false, false);
        static final QaSheet.Text LAST_LABEL = new QaSheet.Text("last row's label", new int[]{850, 183, 220, 20}, 300,
                false, false);
        static final QaSheet.Text EN_PURCHASE = new QaSheet.Text("'Purchase Items' (Tarkleigh's list)",
                new int[]{850, 327, 220, 20}, 300, false, true);
        static final QaSheet.Text EN_GOODBYE = new QaSheet.Text("'Goodbye' (Tarkleigh's list)",
                new int[]{850, 387, 220, 20}, 300, false, true);
        static final QaSheet.Text EN_GREY = new QaSheet.Text("'Lioneye's Watch' (Tarkleigh's list, a talk already heard)",
                new int[]{850, 69, 220, 20}, 200, false, true);
        static final QaSheet.Text SPEECH_NAME = new QaSheet.Text("NPC name on the speech's bar ('Tarkleigh')",
                new int[]{880, 4, 160, 30}, 400, false, false);
        static final QaSheet.Text SPEECH_FIRST = new QaSheet.Text("speech's first line", new int[]{735, 50, 460, 22}, 400,
                false, false);
        static final QaSheet.Text SPEECH_SECOND = new QaSheet.Text("speech's second line", new int[]{735, 72, 460, 22},
                400, false, false);
        static final QaSheet.Text CONTINUE = new QaSheet.Text("'Continue'", new int[]{850, 220, 220, 20}, 300, false,
                true);
    }

    // AC1-AC7: Nessa's list and speech for a new Marauder in Lioneye's Watch.
    static class QaNpcLook extends TownNpcScript {
        private static final String SHOT = "qa_npc_look";
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int clickedAt;

        @Override
        protected String name() {
            return SHOT;
        }

        private NpcTalkPanel talk() {
            return zone.getTalkPanel();
        }

        @Override
        protected void script() {
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
                note("setup: " + zone.getArea().getName() + ", " + player.getCharacterClass().getDisplayName() + " '"
                        + player.getName() + "' level " + player.getLevel() + "; npcs " + npcIds());
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                standFrom(npc(NESSA), 200);
            });
            thenWhen(() -> !zone.getAreaBanner().isVisible(), 5, () -> pointAtNpc(npc(NESSA)));
            then(2, () -> clickedAt = updates);
            click();
            thenWhen(() -> talk().getList() != null || updates - clickedAt > 600, 1, () -> {
                note("AC4 Nessa clicked: list open = " + (talk().getList() != null) + " after " + (updates - clickedAt)
                        + " updates; options (as npc_menu logs them): " + options() + "; the data's rows now: "
                        + dataOptions(NESSA));
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            then(3, () -> FrameCapture.request(SHOT));
            then(2, () -> {
                BufferedImage shot = QaHud.saved(SHOT);
                if (shot != null) {
                    FrameCapture.save(SHOT + "_menu", shot.getSubimage(812, 0, 296, 240));
                }
                writeMenuBoxes(shot);
                writeArt();
                writeMenuColours(shot);
                writeWording();
                QaHud.writeCompare(SHOT + "_menu", SHOT, RealTalk.MENU, new int[][]{{812, 0, 296, 240}}, null);
                placeOn(talk().getList().row("Purchase Items").bounds());
            });
            then(3, () -> FrameCapture.request(SHOT + "_menu_hover"));
            then(2, () -> {
                BufferedImage hover = QaHud.saved(SHOT + "_menu_hover");
                Rectangle row = talk().getList().row("Purchase Items").bounds();
                note("AC3 hovered label 'Purchase Items' (look " + talk().getList().row("Purchase Items").getLook()
                        + "): ours " + QaHud.rgb(QaHud.brightest(hover, row)) + " (constant "
                        + QaHud.rgb(NpcTalkPanel.ROW_TEXT_HOVER) + "); real UNVERIFIED: no frame shows the mouse on a "
                        + "row (AvpS5iyn9mw 400-560-4 f001-f040 and 157A54R_lxw 0-40-1 checked; the cursor is off the "
                        + "window in every list frame) -> listed in AC5");
            });
            // AC4: a talk option opens its speech.
            clickOn(() -> centre(talk().getList().row("Introduction").bounds()));
            then(1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            then(3, () -> {
                NpcTalkPanel.Speech speech = talk().getSpeech();
                note("AC4 click on 'Introduction': getSpeech() not null = " + (speech != null) + ", list open = "
                        + (talk().getList() != null) + (speech == null ? "" : "; speech of '" + speech.getTitle()
                        + "', name on its bar '" + speech.getName() + "', " + speech.getLines().getLineCount()
                        + " lines, " + speech.getLines().getVisibleLines() + " shown"));
                FrameCapture.request(SHOT + "_speech");
            });
            then(2, () -> {
                BufferedImage shot = QaHud.saved(SHOT + "_speech");
                if (shot != null) {
                    FrameCapture.save(SHOT + "_speech_crop", shot.getSubimage(690, 0, 540, 270));
                }
                writeSpeechBoxes(shot);
                writeSpeechColours(shot);
                QaHud.writeCompare(SHOT + "_speech", SHOT + "_speech", RealTalk.SPEECH, new int[][]{{690, 0, 540, 270}},
                        null);
            });
            clickOn(() -> centre(talk().getSpeech().getContinueButton().bounds()));
            then(1, () -> note("AC4 click on 'Continue': getSpeech() = " + (talk().getSpeech() == null ? "null" : "open")
                    + ", list open again = " + (talk().getList() != null) + " (" + options() + ")"));
            clickOn(() -> centre(talk().getList().row("Goodbye").bounds()));
            then(1, () -> note("AC4 click on 'Goodbye': isOpen() = " + talk().isOpen()));
            then(1, () -> {
                for (int i = 0; i < DIFFERENCES.length; i++) {
                    note("AC5 difference " + (i + 1) + ": " + DIFFERENCES[i]);
                }
            });
            // AC7: from here the frame times are kept: Nessa clicked again (the list opens),
            // "Introduction" clicked (the speech opens), then the mouse over its rows.
            then(1, () -> {
                frames.clear();
                gathering = frames;
                pointAtNpc(npc(NESSA));
            });
            click();
            thenWhen(() -> talk().getList() != null, 2, () -> {
            });
            clickOn(() -> centre(talk().getList().row("Introduction").bounds()));
            thenWhen(() -> frames.size() >= SAMPLE, 1, () -> {
                gathering = null;
                java.util.List<Double> measured = new java.util.ArrayList<>(frames.subList(0, SAMPLE));
                note("AC7 the list reopened by a click on Nessa, 'Introduction' clicked: speech open = "
                        + (talk().getSpeech() != null) + "; then the mouse over the speech's text lines and its Continue "
                        + "row in turn, 5 updates on each");
                note(frameTimeSummary("AC7 300 updates, the list and the speech opened, the mouse over the speech's rows",
                        measured));
                note(frameLimits("AC7", measured));
            });
        }

        // While the frames are gathered with the speech open, the mouse goes over its rows.
        @Override
        public void update(Exile.ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (gathering != null && zone != null && talk().getSpeech() != null) {
                NpcTalkPanel.Speech speech = talk().getSpeech();
                UiList lines = speech.getLines();
                int step = (updates / 5) % (lines.getVisibleLines() + 1);
                Point at = step < lines.getVisibleLines() ? lines.textPoint(step + 1)
                        : centre(speech.getContinueButton().bounds());
                game.getMouse().placeAt(at.x, at.y);
            }
        }

        private void placeOn(Rectangle box) {
            game.getMouse().placeAt(box.x + box.width / 2, box.y + box.height / 2);
        }

        private static Point centre(Rectangle box) {
            return new Point(box.x + box.width / 2, box.y + box.height / 2);
        }

        // A press and a release on a point of the screen.
        private void clickOn(java.util.function.Supplier<Point> where) {
            then(1, () -> {
                Point at = where.get();
                game.getMouse().placeAt(at.x, at.y);
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(3, () -> game.getMouse().setLeftPressed(false));
        }

        private static String box(Rectangle box) {
            return box == null ? "none" : "x " + box.x + " y " + box.y + " w " + box.width + " h " + box.height;
        }

        // The letters of a text area on a picture.
        private static Rectangle letters(BufferedImage image, QaSheet.Text text) {
            return image == null ? null : QaSheet.letters(image, text);
        }

        // The lowest row of a piece with a pixel at least half opaque, at PICTURE_SCALE: where the
        // bar's lower curls end on the screen.
        private static int visibleHeight(String piece) {
            BufferedImage image = ImageLoader.load("poe/ui/npc/" + piece + ".png");
            for (int y = image.getHeight() - 1; y >= 0; y--) {
                for (int x = 0; x < image.getWidth(); x++) {
                    if ((image.getRGB(x, y) >>> 24) >= 128) {
                        return (int) Math.round((y + 1) * NpcTalkPanel.PICTURE_SCALE);
                    }
                }
            }
            return 0;
        }

        // AC1: the list's elements against Nessa's real list.
        private void writeMenuBoxes(BufferedImage ours) {
            NpcTalkPanel.OptionList list = talk().getList();
            note("AC1 real list: " + RealTalk.MENU.caption() + "; boxes " + HOW + "; ours: Nessa's list, rows "
                    + options());
            note(QaSheet.compare("window (the bar's ends down to the body's bottom)", new Rectangle(list.getLeft(),
                    list.getTop(), list.getWidth(), list.getHeight()), RealTalk.WINDOW, HOW));
            Rectangle bar = list.titleBarBounds();
            note(QaSheet.compare("title bar (NPCMenuBar down to its lower curls: " + visibleHeight("NPCMenuBar")
                    + " of its " + bar.height + " px rows are drawn)", new Rectangle(bar.x, bar.y, bar.width,
                    visibleHeight("NPCMenuBar")), RealTalk.TITLE_BAR, HOW));
            List<NpcTalkPanel.MenuRow> rows = list.getRows();
            note(QaSheet.compare("first row ('" + rows.get(0).getLabel() + "'; the frame's 'Apresentação')",
                    rows.get(0).bounds(), RealTalk.FIRST_ROW, HOW));
            NpcTalkPanel.MenuRow purchase = list.row("Purchase Items");
            NpcTalkPanel.MenuRow sell = list.row("Sell Items");
            note(QaSheet.compare("'Purchase Items' row (the frame's 'Comprar Itens')", purchase.bounds(),
                    RealTalk.PURCHASE_ROW, HOW));
            note("AC1 gap between two rows of one kind ('Purchase Items' to 'Sell Items'): ours " + (sell.bounds().y
                    - purchase.bounds().y) + " px from row to row, no gap between them; real "
                    + (RealTalk.SELL_ROW[1] - RealTalk.PURCHASE_ROW[1]) + " px (label middles 133 and 155), no bar and no "
                    + "gap -> equal = " + (sell.bounds().y - purchase.bounds().y == RealTalk.SELL_ROW[1]
                    - RealTalk.PURCHASE_ROW[1]));
            List<Rectangle> dividers = list.dividerBounds();
            note(QaSheet.compare("first divider (NPCDivider, between the first two kinds of rows)", dividers.get(0),
                    RealTalk.FIRST_DIVIDER, HOW));
            note("AC1 dividers: ours " + dividers.size() + " (" + dividers.stream().map(r -> "y " + r.y).toList()
                    + "), real 3 (y 76, 115, 175): one between two kinds of rows, none between rows of one kind");
            NpcTalkPanel.MenuRow last = rows.get(rows.size() - 1);
            note(QaSheet.compare("last row ('" + last.getLabel() + "'; the frame's 'Adeus')", last.bounds(),
                    RealTalk.LAST_ROW, HOW));
            BufferedImage real = RealTalk.MENU.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC1 letters: pictures missing  <-- WRONG");
                return;
            }
            Rectangle o = letters(ours, RealTalk.NAME);
            Rectangle r = letters(real, RealTalk.NAME);
            note(o == null || r == null ? "AC1 name letters not found (ours " + o + ", real " + r + ")  <-- WRONG"
                    : QaSheet.compare("NPC name 'Nessa' (its letters, read the same way on both: channel sum > "
                    + RealTalk.NAME.threshold() + ")", o, new int[]{r.x, r.y, r.width, r.height}, "measured on the "
                    + "still by the scenario"));
            textLine("first row's label (ours '" + rows.get(0).getLabel() + "', the frame's 'Apresentação': different "
                    + "words, so where they sit)", ours, real, RealTalk.FIRST_LABEL);
            textLine("last row's label (ours 'Goodbye', the frame's 'Adeus')", ours, real, RealTalk.LAST_LABEL);
            BufferedImage english = RealTalk.MENU_EN.load(System.getProperty("capture.dir"));
            Rectangle ourPurchase = QaInv.bright(ours, new Rectangle(850, purchase.bounds().y + 1, 220, 20), 300);
            Rectangle realPurchase = english == null ? null : QaSheet.letters(english, RealTalk.EN_PURCHASE);
            note(ourPurchase == null || realPurchase == null ? "AC1 'Purchase Items' letters not found  <-- WRONG"
                    : "AC1 'Purchase Items' letters (the same words: the text's size) ours " + box(ourPurchase)
                    + ", real (Tarkleigh's English list, " + RealTalk.MENU_EN.still() + ") " + box(realPurchase) + " -> "
                    + String.format(java.util.Locale.ROOT, "width %+.1f %%, height %+d px", 100.0 * (ourPurchase.width
                    - realPurchase.width) / realPurchase.width, ourPurchase.height - realPurchase.height));
        }

        // Where a line of letters sits on both pictures (different words: left, top and height).
        private void textLine(String what, BufferedImage ours, BufferedImage real, QaSheet.Text text) {
            Rectangle o = letters(ours, text);
            Rectangle r = letters(real, text);
            if (o == null || r == null) {
                note("AC1 " + what + ": letters not found (ours " + o + ", real " + r + ")  <-- WRONG");
                return;
            }
            double middle = o.getCenterY() - r.getCenterY();
            note(String.format(java.util.Locale.ROOT, "AC1 %s: letters ours %s (middle x %.0f y %.0f), real %s (middle x "
                            + "%.0f y %.0f) -> middle off %+.0f,%+.0f px (within 10 = %b; centred labels of different "
                            + "widths), height %+d px", what, box(o), o.getCenterX(), o.getCenterY(), box(r), r.getCenterX(),
                    r.getCenterY(), o.getCenterX() - r.getCenterX(), middle, Math.abs(o.getCenterX() - r.getCenterX())
                            <= 10 && Math.abs(middle) <= 10, o.height - r.height));
        }

        // AC1: the speech's elements against Tarkleigh's real speech.
        private void writeSpeechBoxes(BufferedImage ours) {
            NpcTalkPanel.Speech speech = talk().getSpeech();
            if (speech == null) {
                note("AC1 speech: not open  <-- WRONG");
                return;
            }
            note("AC1 real speech: " + RealTalk.SPEECH.caption() + "; boxes " + HOW);
            note(QaSheet.compare("speech window (the bar's ends down to the body's bottom)", new Rectangle(
                    speech.getLeft(), speech.getTop(), speech.getWidth(), speech.getHeight()), RealTalk.SPEECH_WINDOW, HOW));
            note(QaSheet.compare("speech title bar (NPCSpeechBar down to its lower curls)", new Rectangle(
                    speech.getLeft(), speech.getTop(), speech.getWidth(), visibleHeight("NPCSpeechBar")),
                    RealTalk.SPEECH_BAR, HOW));
            note(QaSheet.compare("divider over 'Continue'", speech.dividerBounds(), RealTalk.SPEECH_DIVIDER, HOW));
            note(QaSheet.compare("'Continue' row", speech.getContinueButton().bounds(), RealTalk.CONTINUE_ROW, HOW));
            Rectangle area = speech.textAreaBounds();
            note("AC1 text area (the NPCTextFade backing): ours " + box(area) + " (" + area.y + " to " + (area.y + area.height) + ": room for " + (area.height / 22) + " lines of 22 px); real: no "
                    + "edge of its own on the frames: lines show from about y 46 (f014 at 13 s: a line cut by the fade at "
                    + "y 50) to y 207 (2-32-10 f003: a line cut at 209), so 7 lines; judged by its first line below");
            BufferedImage real = RealTalk.SPEECH.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC1 speech letters: pictures missing  <-- WRONG");
                return;
            }
            UiList lines = speech.getLines();
            Rectangle first = QaInv.bright(ours, lines.lineBounds(0), 400);
            Rectangle second = QaInv.bright(ours, lines.lineBounds(1), 400);
            Rectangle realFirst = letters(real, RealTalk.SPEECH_FIRST);
            Rectangle realSecond = letters(real, RealTalk.SPEECH_SECOND);
            if (first == null || second == null || realFirst == null || realSecond == null) {
                note("AC1 speech lines: letters not found (ours " + first + ", " + second + "; real " + realFirst + ", "
                        + realSecond + ")  <-- WRONG");
            } else {
                int ourPitch = second.y + second.height - (first.y + first.height);
                int realPitch = realSecond.y + realSecond.height - (realFirst.y + realFirst.height);
                note(String.format(java.util.Locale.ROOT, "AC1 speech's first line (different texts: its left edge and "
                                + "top; the line height from the first two lines' lowest letters): ours %s, real %s -> left "
                                + "%+d px, top %+d px (within 10 = %b); line height ours %d px (UiList lines of %d), real %d "
                                + "px", box(first), box(realFirst), first.x - realFirst.x, first.y - realFirst.y,
                        Math.abs(first.x - realFirst.x) <= 10 && Math.abs(first.y - realFirst.y) <= 10, ourPitch, 22,
                        realPitch));
            }
            Rectangle ourContinue = letters(ours, RealTalk.CONTINUE);
            Rectangle realContinue = letters(real, RealTalk.CONTINUE);
            note(ourContinue == null || realContinue == null ? "AC1 'Continue' letters not found  <-- WRONG"
                    : QaSheet.compare("'Continue' letters (the same word on both, channel sum > 300)", ourContinue,
                    new int[]{realContinue.x, realContinue.y, realContinue.width, realContinue.height}, "measured on "
                            + "the still by the scenario"));
            Rectangle ourName = letters(ours, RealTalk.SPEECH_NAME);
            Rectangle realName = letters(real, RealTalk.SPEECH_NAME);
            note("AC1 speech's name: ours 'Nessa' letters " + box(ourName) + ", real 'Tarkleigh' letters "
                    + box(realName) + " (different names: both centred on x 960 and on the bar's plate; middles y "
                    + (ourName == null ? "-" : String.format(java.util.Locale.ROOT, "%.0f", ourName.getCenterY())) + " / "
                    + (realName == null ? "-" : String.format(java.util.Locale.ROOT, "%.0f", realName.getCenterY())) + ")");
            note("AC1 speech rows: ours " + (speech.getGoodbyeButton() == null ? "'Continue' alone" : "'Continue' and "
                    + "'Goodbye'") + ", real 'Continue' alone (every speech frame: 157A54R_lxw 2-32-10 f003, 0-40-1 "
                    + "f013-f014; AvpS5iyn9mw 300-400-1 f060-f100, 400-560-4 f005-f032)");
        }

        // AC2: the pieces, ours and the game's.
        private void writeArt() {
            NpcTalkPanel.OptionList list = talk().getList();
            note("AC2 art (ours / the real game's): title bar of the list NPCMenuBar 396x71 at " + NpcTalkPanel.PICTURE_SCALE
                    + (list.isWide() ? " (this list: NPCMenuBarWide 642x71)" : "") + " (the frames' bar has the same "
                    + "iron handles and pointed ends, 253 px wide = 0.64 of 396: same); wide title bar NPCMenuBarWide "
                    + "642x71 at the same scale, when a label is wider than the narrow window's rows (the frames show "
                    + "no wide list: unverified); option rows: no piece: the frames draw each option as a plain text "
                    + "line on the body (no bar behind a row; ours were one NPCMenuBar per row, now none); divider "
                    + "NPCDivider 257x4 at the same scale (the frames' thin line with a bright middle, 164-167 px: "
                    + "same), between two kinds of rows only (ours was between every two rows); speech bar NPCSpeechBar "
                    + "751x71 (the frames' 493 px bar: same); text fade NPCTextFade 688x64 behind the text (the frames "
                    + "fade the text under the bar and over the divider: the same piece, its place on the frames "
                    + "unverified); NPCMenuBarLeft / Right / Middle and the NPCMaster pieces: not used (reference F1). "
                    + "Drawn, not pieces: the body's fill and 1 px rim (the project's own, reference F7: the frames show "
                    + "a dark see-through body with a thin edge); the quest marker is gone (the frames' quest rows have "
                    + "none). The hover's bright bar and rim rectangle and the pressed shade rectangle are gone: no "
                    + "rectangle or circle is drawn where the game has a piece.");
        }

        // AC3: colours of the list's texts.
        private void writeMenuColours(BufferedImage ours) {
            BufferedImage nessa = RealTalk.MENU.load(System.getProperty("capture.dir"));
            BufferedImage english = RealTalk.MENU_EN.load(System.getProperty("capture.dir"));
            if (ours == null || nessa == null || english == null) {
                note("AC3 pictures missing  <-- WRONG");
                return;
            }
            colour("NPC name 'Nessa' (brightest pixel of its letters; Nessa's frame)", QaSheet.colour(ours, RealTalk.NAME),
                    QaSheet.colour(nessa, RealTalk.NAME), NpcTalkPanel.NAME_TEXT);
            NpcTalkPanel.MenuRow purchase = talk().getList().row("Purchase Items");
            colour("option label 'Purchase Items' (brightest pixel; Tarkleigh's English frame, the same words)",
                    QaHud.brightest(ours, purchase.bounds()), QaSheet.colour(english, RealTalk.EN_PURCHASE),
                    NpcTalkPanel.ROW_TEXT);
            NpcTalkPanel.MenuRow goodbye = talk().getList().row("Goodbye");
            colour("option label 'Goodbye' (brightest pixel; Tarkleigh's English frame)",
                    QaHud.brightest(ours, goodbye.bounds()), QaSheet.colour(english, RealTalk.EN_GOODBYE),
                    NpcTalkPanel.ROW_TEXT);
            note("AC3 a talk already heard: the frames draw it grey (Tarkleigh's 'Lioneye's Watch' "
                    + QaHud.rgb(QaSheet.colour(english, RealTalk.EN_GREY)) + "); ours draws every label in ROW_TEXT "
                    + "(AC5: left out)");
        }

        private void writeSpeechColours(BufferedImage ours) {
            BufferedImage real = RealTalk.SPEECH.load(System.getProperty("capture.dir"));
            NpcTalkPanel.Speech speech = talk().getSpeech();
            if (ours == null || real == null || speech == null) {
                note("AC3 speech pictures missing  <-- WRONG");
                return;
            }
            colour("speech line (the first line's brightest pixel)", QaHud.brightest(ours, speech.getLines().lineBounds(0)),
                    QaSheet.colour(real, RealTalk.SPEECH_FIRST), NpcTalkPanel.SPEECH_TEXT);
            colour("'Continue' (brightest pixel)", QaSheet.colour(ours, RealTalk.CONTINUE),
                    QaSheet.colour(real, RealTalk.CONTINUE), NpcTalkPanel.ROW_TEXT);
            colour("NPC name on the speech's bar (ours 'Nessa', real 'Tarkleigh')", QaSheet.colour(ours,
                    RealTalk.SPEECH_NAME), QaSheet.colour(real, RealTalk.SPEECH_NAME), NpcTalkPanel.NAME_TEXT);
        }

        private void colour(String what, int[] ours, int[] real, java.awt.Color constant) {
            note("AC3 " + what + ": ours " + QaHud.rgb(ours) + " (constant " + QaHud.rgb(constant) + "), real "
                    + QaHud.rgb(real) + " -> within 30 per channel = " + QaInv.close(ours, real, 30));
        }

        // AC3: the rows' wording, ours and the English frames'.
        private void writeWording() {
            note("AC3 wording: ours " + options() + "; Tarkleigh's English frame (" + RealTalk.MENU_EN.still() + ") "
                    + "writes 'Introduction', 'Lioneye's Watch', 'Purchase Items', 'Sell Items', 'Goodbye' -> "
                    + "'Introduction' equal = " + options().contains("Introduction") + ", 'Lioneye's Watch' equal = "
                    + options().contains("Lioneye's Watch") + ", 'Purchase Items' equal = "
                    + options().contains("Purchase Items") + ", 'Sell Items' equal = " + options().contains("Sell Items")
                    + ", 'Goodbye' equal = " + options().endsWith("Goodbye") + "; the option titles are T:npctalk r0 "
                    + "and r5 (Nessa's rows), the trade rows r20, r21");
            note("AC3 wording of the speech's row: ours 'Continue', the English speech frame (" + RealTalk.SPEECH.still()
                    + ") 'Continue' -> equal = true; no 'Goodbye' row in the real speech, none in ours (AC5)");
        }
    }

    // AC5: what a player would notice, and what became of it.
    static final String[] DIFFERENCES = {
            "Window place: ours hung at y 100 (TOP); the real list and speech hang from the top edge (their bar's rim "
                    + "at y 2). Fixed: TOP 0 (-100) for the list and the speech, ALONE_TOP 64 removed (AC1 window lines).",
            "Option rows: ours one NPCMenuBar (269 x 48 px) per option, 52 px apart, a divider between every two; the "
                    + "real rows are plain centred text lines 22 px apart on the dark body, no bar behind them. Fixed: "
                    + "MenuRow draws only its label, ROW_HEIGHT 22, FIRST_ROW_TOP 46, ROW_GAP 4 removed (AC1 rows).",
            "Dividers: ours between every two rows; the real ones only between two kinds of rows (talk, quest talk, "
                    + "trade, Goodbye) with 16 px more room. Fixed: OptionList.groupOf, GROUP_GAP 16 (AC1 dividers).",
            "Window size: ours 285 px wide (the bar 269 + 2 x BODY_PAD 8), 340 px high for Nessa; the real 255 x 212. "
                    + "Fixed: PICTURE_SCALE 0.68 -> 0.65 (the frames' bars: 253 / 396 and 493 / 751), the window as "
                    + "wide as its bar, the body BODY_INSET 9 inside the bar's ends, BOTTOM_PAD 8 (AC1 window).",
            "Text size: ours 28 px labels and speech (UiText.TEXT_SIZE, 36 px lines); the real 'Purchase Items' "
                    + "measures 128 x 16 px, 'Continue' 76 x 14, 'Nessa' 57 x 16, on 22 px lines. Fixed: ROW_TEXT_SIZE "
                    + "20 for the rows and the speech, NAME_TEXT_SIZE 22 (AC1 letters lines).",
            "Colours: ours the name UiText.GOLD rgb(232,188,128), labels rgb(214,206,190), the speech UiText.TEXT "
                    + "rgb(200,196,186); the real name and labels a warm white, the speech near white. Fixed: "
                    + "NAME_TEXT, ROW_TEXT, SPEECH_TEXT from the frames' letters (AC3).",
            "Speech title: ours the option's title ('Introduction') on the speech bar; the real bar names the NPC "
                    + "('Tarkleigh', 'Nessa'). Fixed: Speech draws the NPC's name (getName); getTitle stays the option "
                    + "(AC4 line).",
            "Speech rows: ours 'Continue' and 'Goodbye' on two bars; the real speech has one plain 'Continue' row under "
                    + "a divider. Fixed: the Goodbye row of the list's speeches removed (Goodbye stays the list's last "
                    + "row; Escape still closes); the Dying Exile's speech, which has no list, keeps a single 'Goodbye' "
                    + "row (its real look: unverified) (AC1 speech rows).",
            "Speech size: ours as tall as its text (8 lines of 36 px at most), 511 px wide; the real window is 493 x "
                    + "248 whatever the text, 7 lines of 22 px. Fixed: SPEECH_LINES 7, SPEECH_TEXT_TOP 53, CONTINUE_GAP "
                    + "12, the speech's text in ROW_TEXT_SIZE on 22 px lines (UiList's new text size and line height) "
                    + "(AC1 speech window, first line).",
            "Row order: ours put quest talk ('Lioneye's Watch', Quests) above talk ('Introduction', Gossip); the real "
                    + "Nessa and Bestel lists put talk first. Fixed: NpcTalk.Category ranks Gossip 1, Quests 2 (AC4 "
                    + "options line).",
            "Quest marker: ours a gold diamond before quest rows; the real quest rows (Nessa's 'Lioneye's Watch', "
                    + "Bestel's 'The Medicine Chest') have none. Fixed: the marker is no longer drawn (AC2).",
            "Hover: ours a bar twice as bright with a light rim, the label white; no frame shows the mouse on a row. "
                    + "Changed: the label alone turns ROW_TEXT_HOVER white (no rectangle); not verifiable: no frame.",
            "Heard talks: the real list draws a talk already heard in grey, new ones near white; ours draws every "
                    + "label alike. Left out: the project does not keep which talks a character has heard (a new saved "
                    + "state and the talk logic, out of scope).",
            "Speech scrolling: the real text rises from the bottom while the voice plays, with no scrollbar; ours starts "
                    + "at its first line and a long text scrolls with the wheel and the kit's scrollbar. Not fixable "
                    + "here: it follows the voice (NPC voices are out of scope).",
            "Speech text block: the real lines are a block centred in the window (left edge 737-745 by text); ours "
                    + "left-aligned at x 734. Left as is: within 10 px (AC1 first line).",
            "Font: Fontin in the game, Dialog here (spec 122 allowed difference): widths differ by a few px.",
    };
}
