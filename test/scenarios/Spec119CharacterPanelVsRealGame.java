package scenarios;

import Engine.FrameCapture;
import Exile.actors.CharacterSheet;
import Exile.combat.Stat;
import Exile.ui.CharacterPanel;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import scenarios.Spec080HudVsRealGame.QaHud;
import scenarios.Spec081InventoryPanelVsRealGame.QaInv;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenario of spec 119-character-panel-vs-real-game: the character panel (C) next
// to a real 1080p frame of it.
public final class Spec119CharacterPanelVsRealGame {
    private Spec119CharacterPanelVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_charpanel_look", QaCharPanelLook::new);
    }

    // The real frame and every box read on it: {x, y, width, height} at 1080p, read by eye on 2x
    // and 4x crops of the still (scratch/real in the attempt's folder), +-3 px. The real panel is
    // docked at the top left, as ours: both pictures are measured at the same screen places.
    static final class QaSheet {
        static final QaHud.Real FRAME = new QaHud.Real("YouTube 03ff1Hhj934 at 2:40 (1080p; still 20-300-20/f008): "
                + "the PoE 1 character panel, Defence tab, a level 91 character (a streamer's camera covers part of "
                + "the list's middle)", null, "03ff1Hhj934", "20-300-20/f008.png");
        static final String HOW = "read by eye on 2x/4x crops of the still, +-3 px";
        static final int[] PANEL = {8, 0, 654, 860};
        // PanelTitleBar's place: its metal bar runs x 15-651 (piece columns 10-955), wings' top y 4.
        static final int[] TITLE_BAR = {8, 4, 655, 84};
        // CharacterPanelBackdrop's place, from its orbs and name bar (piece x 175 at 125, orbs below).
        static final int[] SHEET = {7, 92, 654, 218};
        static final int[] ORB_INT = {505, 131, 50, 50};
        static final int[] ORB_STR = {458, 211, 50, 50};
        static final int[] ORB_DEX = {555, 213, 50, 50};
        static final int[] PLATE_INT = {485, 104, 90, 18};
        static final int[] PLATE_STR = {424, 272, 81, 18};
        static final int[] PLATE_DEX = {559, 272, 80, 18};
        static final int[] TAB_OFFENCE = {34, 461, 85, 25};
        static final int[] TAB_DEFENCE = {130, 461, 89, 25};
        static final int[] LIST = {25, 489, 615, 340};
        static final int[] CLOSE = {615, 52, 29, 29};
        // The list's lines: first baseline y 511, one every 17.6 px (15 lines to y 751), labels from
        // x 36, values from x 492; a line's box is the list's width, from 14 px over its baseline.
        static final double FIRST_BASELINE = 511;
        static final double PITCH = 17.6;
        static final int LABEL_LEFT = 36;
        static final int VALUE_LEFT = 492;
        // The pieces' own plates (CharacterPanelBackdrop pixels): Intelligence, Strength, Dexterity.
        static final int[][] PIECE_PLATES = {{710, 22, 135, 28}, {620, 272, 120, 26}, {818, 272, 122, 26}};

        // A text: its area on the screen (the same on both pictures), how its letters are told from
        // the ground (bright: channel sum above the threshold; dark: below it, for the title on the
        // gold plaque).
        // sameWords: both pictures show the same words, so the whole box is compared; otherwise
        // (the name, the area, the numbers) only where the text starts: its left edge and its top.
        record Text(String label, int[] area, int threshold, boolean dark, boolean sameWords) {
        }

        // The thresholds are about half the real text's brightest channel sum (the frame's small
        // letters are dim and soft), well above the dark ground's.
        static final Text TITLE = new Text("'Character' title", new int[]{255, 56, 155, 25}, 250, true, true);
        static final Text NAME = new Text("name line", new int[]{128, 117, 275, 28}, 400, false, false);
        static final Text AREA = new Text("area line", new int[]{160, 149, 245, 22}, 190, false, false);
        static final Text LIFE_LABEL = new Text("'Life' label", new int[]{128, 193, 60, 16}, 170, false, true);
        static final Text LIFE_VALUE = new Text("Life value", new int[]{335, 193, 70, 16}, 170, false, false);
        static final Text MANA_LABEL = new Text("'Mana' label", new int[]{128, 210, 60, 16}, 170, false, true);
        static final Text MANA_VALUE = new Text("Mana value", new int[]{335, 210, 70, 16}, 170, false, false);
        static final Text LEVEL = new Text("level in its ring", new int[]{50, 245, 46, 28}, 500, false, false);
        static final Text NAME_INT = new Text("'Intelligence'", new int[]{486, 105, 88, 17}, 170, false, true);
        static final Text NAME_STR = new Text("'Strength'", new int[]{425, 273, 80, 17}, 170, false, true);
        static final Text NAME_DEX = new Text("'Dexterity'", new int[]{560, 273, 80, 17}, 170, false, true);
        static final Text NUMBER_INT = new Text("Intelligence number", new int[]{512, 147, 36, 19}, 560, false, false);
        static final Text NUMBER_STR = new Text("Strength number", new int[]{465, 227, 36, 19}, 560, false, false);
        static final Text NUMBER_DEX = new Text("Dexterity number", new int[]{562, 229, 36, 19}, 560, false, false);
        // Above the lit tab's brightest edge pixels.
        static final Text OFFENCE = new Text("'Offence' tab name", new int[]{40, 466, 74, 18}, 400, false, true);
        static final Text DEFENCE = new Text("'Defence' tab name", new int[]{136, 466, 78, 18}, 400, false, true);
        // "Armour" only: the camera's horn covers the frame's first line from x 200.
        static final Text FIRST_LABEL = new Text("first line's label 'Armour'", new int[]{30, 499, 90, 15}, 170, false,
                true);
        static final Text FIRST_VALUE = new Text("first line's value", new int[]{485, 499, 120, 15}, 160, false, false);
        // Patches whose mean colour is compared: the list's inside (clear of the camera), the lit
        // tab's and the dim tab's body between their left end and their names.
        static final int[] LIST_INSIDE = {540, 780, 80, 30};
        static final int[] DEFENCE_BODY = {135, 470, 3, 10};
        static final int[] OFFENCE_BODY = {39, 470, 3, 10};
        static final Text[] TEXTS = {TITLE, NAME, AREA, LIFE_LABEL, LIFE_VALUE, MANA_LABEL, MANA_VALUE, LEVEL, NAME_INT,
                NAME_STR, NAME_DEX, NUMBER_INT, NUMBER_STR, NUMBER_DEX, OFFENCE, DEFENCE, FIRST_LABEL, FIRST_VALUE};

        // The real Defence list, read on the frame (small capitals; the wording and case from
        // T:characterpanelstats, the row of each), and the project's Id when it shows it.
        static final String[][] REAL_DEFENCE = {
                {"Armour", "r161", "Armour"},
                {"Estimated Physical Damage reduction", "r164", "ArmourEstimateReduction"},
                {"Evasion Rating", "r167", "Evasion"},
                {"Estimated chance to Evade Attacks", "r168", "EvadeChance"},
                {"Maximum Energy Shield", "r171", "left out: the project has no energy shield yet"},
                {"Energy Shield Recharge per second", "r172", "left out: no energy shield"},
                {"Life Regeneration per Second", "r174", "left out: a new value for CharacterSheet (spec 119 keeps "
                        + "what the panel computes)"},
                {"Mana Regeneration per Second", "r175", "left out: a new value for CharacterSheet (out of scope)"},
                {"Fire Resistance", "r180", "FireResist"},
                {"Cold Resistance", "r182", "ColdResist"},
                {"Lightning Resistance", "r184", "LightningResist"},
                {"Chaos Resistance", "r186", "ChaosResist"},
                {"Chance to Block Attacks (the table's r188 now reads 'Chance to Block Attack Damage')", "r188",
                        "left out: the project has no block"},
                {"Stun Recovery modifier", "r193", "left out: the project has no stun recovery"},
                {"Movement Speed modifier (its end hidden by the camera; the table's wording)", "r228",
                        "left out: a new value for CharacterSheet (out of scope)"},
        };

        // AC1: centres within 10 px, sizes within 8 %.
        static String compare(String what, Rectangle ours, int[] real, String how) {
            double dx = ours.x + ours.width / 2.0 - (real[0] + real[2] / 2.0);
            double dy = ours.y + ours.height / 2.0 - (real[1] + real[3] / 2.0);
            double width = 100.0 * (ours.width - real[2]) / real[2];
            double height = 100.0 * (ours.height - real[3]) / real[3];
            boolean ok = Math.abs(dx) <= 10 && Math.abs(dy) <= 10 && Math.abs(width) <= 8 && Math.abs(height) <= 8;
            return String.format(java.util.Locale.ROOT, "AC1 %s: ours x %d y %d w %d h %d; real x %d y %d w %d h %d "
                            + "(%s); centre off %+.0f,%+.0f px, width %+.1f %%, height %+.1f %% -> %s", what, ours.x,
                    ours.y, ours.width, ours.height, real[0], real[1], real[2], real[3], how, dx, dy, width, height,
                    ok ? "within (10 px, 8 %)" : "OUTSIDE  <-- see AC5");
        }

        // The box of a text's letters on a picture, or null.
        static Rectangle letters(BufferedImage image, Text text) {
            Rectangle area = new Rectangle(text.area()[0], text.area()[1], text.area()[2], text.area()[3]);
            return text.dark() ? dark(image, area, text.threshold()) : QaInv.bright(image, area, text.threshold());
        }

        // The colour of a text: its brightest pixel, or its darkest for a dark text.
        static int[] colour(BufferedImage image, Text text) {
            Rectangle box = letters(image, text);
            if (box == null) {
                return new int[3];
            }
            return text.dark() ? darkest(image, box) : QaHud.brightest(image, box);
        }

        static Rectangle dark(BufferedImage image, Rectangle area, int threshold) {
            int left = Integer.MAX_VALUE;
            int top = Integer.MAX_VALUE;
            int right = -1;
            int bottom = -1;
            for (int y = area.y; y < area.y + area.height; y++) {
                for (int x = area.x; x < area.x + area.width; x++) {
                    int rgb = image.getRGB(x, y);
                    if ((rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255) < threshold) {
                        left = Math.min(left, x);
                        top = Math.min(top, y);
                        right = Math.max(right, x);
                        bottom = Math.max(bottom, y);
                    }
                }
            }
            return right < 0 ? null : new Rectangle(left, top, right - left + 1, bottom - top + 1);
        }

        static int[] darkest(BufferedImage image, Rectangle box) {
            int[] best = {255, 255, 255};
            for (int y = box.y; y < box.y + box.height; y++) {
                for (int x = box.x; x < box.x + box.width; x++) {
                    int rgb = image.getRGB(x, y);
                    int[] c = {rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255};
                    if (c[0] + c[1] + c[2] < best[0] + best[1] + best[2]) {
                        best = c;
                    }
                }
            }
            return best;
        }

        static int[] lineBox(int index) {
            int baseline = (int) Math.round(FIRST_BASELINE + index * PITCH);
            return new int[]{LIST[0], baseline - 14, LIST[2], 18};
        }

        static int[] around(Point centre, int size) {
            return new int[]{centre.x - size / 2, centre.y - size / 2, size, size};
        }
    }

    // AC1-AC8 on a new Marauder (the testing kit) in the Twilight Strand.
    static class QaCharPanelLook extends RequirementsScript {
        private CharacterPanel sheet;
        private java.util.List<Double> frames;
        private int sampled;

        @Override
        protected String name() {
            return "qa_charpanel_look";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (frames != null && sampled++ > 0 && frames.size() < SAMPLE) {
                frames.add(game.getLastFrameMillis());
            }
        }

        @Override
        protected void script() {
            then(1, () -> {
                sheet = zone.getCharacterPanel();
                placeMouse(MOUSE_AWAY);
                note("setup: " + zone.getInstance().getArea().getName() + " (area level " + sheet.getAreaLevel() + "), "
                        + player.getCharacterClass().getDisplayName() + " '" + player.getName() + "', " + character()
                        + "; panel open before C = " + sheet.isOpen());
                pressKey(game, KeyEvent.VK_C, true);
            });
            then(2, () -> pressKey(game, KeyEvent.VK_C, false));
            then(4, () -> {
                note("C pressed: panel open = " + sheet.isOpen() + " at " + box(sheet.bounds()) + ", tab "
                        + sheet.getSelectedTab());
                FrameCapture.request(name());
            });
            then(2, () -> {
                BufferedImage shot = QaHud.saved(name());
                if (shot != null) {
                    FrameCapture.save(name() + "_crop", shot.getSubimage(0, 0, 680, 880));
                }
                writeBoxes(shot);
                writeArt();
                writeColours(shot);
                writeLines("Defence", QaSheet.REAL_DEFENCE);
                writeNumbers();
            });
            leftClick(() -> sheet.tabCentre("Offence"));
            then(1, () -> {
                note("AC7 click on the Offence tab (" + sheet.tabCentre("Offence").x + "," + sheet.tabCentre("Offence").y
                        + ", the panel's own hit-test): selected index " + tabIndex() + " (" + sheet.getSelectedTab() + ")");
                placeMouse(MOUSE_AWAY);
            });
            then(4, () -> FrameCapture.request(name() + "_offence"));
            then(2, () -> {
                writeLines("Offence", null);
                BufferedImage shot = QaHud.saved(name() + "_offence");
                if (shot != null) {
                    FrameCapture.save(name() + "_offence_crop", shot.getSubimage(0, 0, 680, 880));
                }
                QaHud.writeCompare(name(), name(), QaSheet.FRAME, new int[][]{{0, 0, 680, 320}, {0, 300, 680, 580}},
                        null);
                writeDifferences();
            });
            leftClick(() -> sheet.tabCentre("Defence"));
            then(1, () -> note("AC7 click on the Defence tab: selected index " + tabIndex() + " (" + sheet.getSelectedTab()
                    + ")"));
            then(1, () -> {
                Rectangle before = sheet.bounds();
                Point grab = sheet.titleBarPoint();
                game.getMouse().placeAt(grab.x, grab.y);
                game.getMouse().setLeftPressed(true);
                note("AC7 drag start: panel at " + before.x + "," + before.y);
            });
            then(2, () -> {
                Point grab = sheet.titleBarPoint();
                game.getMouse().placeAt(grab.x + 100, grab.y + 50);
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(CLICK_GAP, () -> note("AC7 title bar dragged by +100,+50: panel now at " + sheet.getLeft() + ","
                    + sheet.getTop() + " (moved = " + (sheet.getLeft() != 8 || sheet.getTop() != 0) + ")"));
            leftClick(() -> sheet.closeButtonCentre());
            then(1, () -> note("AC7 click on the close button: isOpen() = " + sheet.isOpen()));
            // AC8: reopened with C (the opening's frame counted), the mouse over the second tab.
            then(1, () -> {
                frames = new java.util.ArrayList<>();
                sampled = 0;
                pressKey(game, KeyEvent.VK_C, true);
            });
            then(2, () -> {
                pressKey(game, KeyEvent.VK_C, false);
                Point second = sheet.tabCentre(CharacterSheet.tabs().get(1).id());
                placeMouse(second);
                note("AC8 reopened: open = " + sheet.isOpen() + " at " + sheet.getLeft() + "," + sheet.getTop()
                        + ", mouse on the second tab at " + second.x + "," + second.y);
            });
            then(SAMPLE + 2, () -> {
            });
            then(1, () -> {
                java.util.List<Double> measured = frames;
                frames = null;
                note(frameTimeSummary("AC8 300 updates, panel open (its opening included), mouse on the second tab",
                        measured));
                note(frameLimits("AC8", measured));
            });
        }

        private int tabIndex() {
            java.util.List<CharacterSheet.Tab> tabs = CharacterSheet.tabs();
            for (int i = 0; i < tabs.size(); i++) {
                if (tabs.get(i).id().equals(sheet.getSelectedTab())) {
                    return i;
                }
            }
            return -1;
        }

        private static String box(Rectangle box) {
            return "x " + box.x + " y " + box.y + " w " + box.width + " h " + box.height;
        }

        // AC1: each element's box against the real one's.
        private void writeBoxes(BufferedImage ours) {
            BufferedImage real = QaSheet.FRAME.load(System.getProperty("capture.dir"));
            note("AC1 real frame: " + QaSheet.FRAME.caption() + "; boxes " + QaSheet.HOW + "; text boxes on both "
                    + "pictures by the same pixel rule in the same screen areas (both panels docked at x 8, y 0)");
            note(QaSheet.compare("whole panel", sheet.bounds(), QaSheet.PANEL, QaSheet.HOW));
            note(QaSheet.compare("title bar (PanelTitleBar)", sheet.titleBarBounds(), QaSheet.TITLE_BAR,
                    "its metal bar's ends x 15-651 = piece columns 10-955"));
            note(QaSheet.compare("sheet (CharacterPanelBackdrop)", sheet.sheetBounds(), QaSheet.SHEET,
                    "from its orbs' and name bar's places"));
            Rectangle sheetBox = sheet.sheetBounds();
            double scale = CharacterPanel.PICTURE_SCALE;
            Stat[] attributes = {Stat.INTELLIGENCE, Stat.STRENGTH, Stat.DEXTERITY};
            int[][] orbs = {QaSheet.ORB_INT, QaSheet.ORB_STR, QaSheet.ORB_DEX};
            int[][] plates = {QaSheet.PLATE_INT, QaSheet.PLATE_STR, QaSheet.PLATE_DEX};
            String[] names = {"Intelligence", "Strength", "Dexterity"};
            for (int i = 0; i < 3; i++) {
                int[] orb = QaSheet.around(sheet.orbCentre(attributes[i]), 50);
                note(QaSheet.compare(names[i] + " orb (the backdrop's ring, 74 piece px)", new Rectangle(orb[0], orb[1],
                        orb[2], orb[3]), orbs[i], QaSheet.HOW));
                int[] p = QaSheet.PIECE_PLATES[i];
                note(QaSheet.compare(names[i] + " name plate (the backdrop's own plate)", new Rectangle(
                        sheetBox.x + (int) Math.round(p[0] * scale), sheetBox.y + (int) Math.round(p[1] * scale),
                        (int) Math.round(p[2] * scale), (int) Math.round(p[3] * scale)), plates[i], QaSheet.HOW));
            }
            note(QaSheet.compare("tab 'Offence'", sheet.tabBounds("Offence"), QaSheet.TAB_OFFENCE, QaSheet.HOW));
            note(QaSheet.compare("tab 'Defence'", sheet.tabBounds("Defence"), QaSheet.TAB_DEFENCE, QaSheet.HOW));
            note(QaSheet.compare("list's box (InnerBorder)", sheet.listBounds(), QaSheet.LIST, QaSheet.HOW));
            note(QaSheet.compare("close button", sheet.closeButtonBox(), QaSheet.CLOSE, QaSheet.HOW));
            java.util.List<CharacterPanel.ShownLine> lines = sheet.shownLines("Defence");
            note(QaSheet.compare("first line (" + lines.get(0).label() + "; real: Armour)", sheet.lineBox(0),
                    QaSheet.lineBox(0), "first baseline y 511, list's width"));
            int last = lines.size() - 1;
            note(QaSheet.compare("last line, by place (ours " + (last + 1) + ". " + lines.get(last).label() + ", real 15. "
                    + "Movement Speed)", sheet.lineBox(last), QaSheet.lineBox(14), "baseline y 751"));
            int chaos = indexOf(lines, "ChaosResist");
            note(QaSheet.compare("last line, by label: Chaos Resistance (ours line " + (chaos + 1) + ", real 12)",
                    sheet.lineBox(chaos), QaSheet.lineBox(11), "baseline y 705"));
            note(String.format(java.util.Locale.ROOT, "AC1 list columns: label left ours x %d, real x %d (%+d px); value "
                            + "left ours x %d, real x %d (%+d px); line pitch ours %d px, real %.1f px; first baseline ours "
                            + "y %d, real y %.0f (%+.0f px)", sheet.labelStart(0).x, QaSheet.LABEL_LEFT,
                    sheet.labelStart(0).x - QaSheet.LABEL_LEFT, sheet.valueLeft(), QaSheet.VALUE_LEFT,
                    sheet.valueLeft() - QaSheet.VALUE_LEFT, sheet.labelStart(1).y - sheet.labelStart(0).y, QaSheet.PITCH,
                    sheet.labelStart(0).y, QaSheet.FIRST_BASELINE, sheet.labelStart(0).y - QaSheet.FIRST_BASELINE));
            if (ours == null || real == null) {
                note("AC1 texts: pictures missing (ours " + (ours != null) + ", real " + (real != null) + ")  <-- WRONG");
                return;
            }
            for (QaSheet.Text text : QaSheet.TEXTS) {
                Rectangle o = QaSheet.letters(ours, text);
                Rectangle r = QaSheet.letters(real, text);
                if (o == null || r == null) {
                    note("AC1 " + text.label() + ": letters not found (ours " + o + ", real " + r + ")  <-- WRONG");
                    continue;
                }
                String what = text.label() + "'s letters (" + (text.dark() ? "darker" : "brighter") + " than sum "
                        + text.threshold() + " in x " + text.area()[0] + " y " + text.area()[1] + " " + text.area()[2]
                        + "x" + text.area()[3] + ")";
                if (text.sameWords()) {
                    note(QaSheet.compare(what, o, new int[]{r.x, r.y, r.width, r.height}, "same rule on the frame"));
                } else {
                    int dx = o.x - r.x;
                    int dy = o.y - r.y;
                    note("AC1 " + what + ", other words than the frame's, so compared where they start: ours x " + o.x
                            + " y " + o.y + " (" + o.width + "x" + o.height + "), real x " + r.x + " y " + r.y + " ("
                            + r.width + "x" + r.height + "); left edge off " + dx + " px, top off " + dy + " px -> "
                            + (Math.abs(dx) <= 10 && Math.abs(dy) <= 10 ? "within 10 px" : "OUTSIDE  <-- see AC5"));
                }
            }
        }

        private static int indexOf(java.util.List<CharacterPanel.ShownLine> lines, String id) {
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).id().equals(id)) {
                    return i;
                }
            }
            return -1;
        }

        // AC2: the pieces.
        private void writeArt() {
            note("AC2 art (ours = the game's): title bar PanelTitleBar 970x124 (same); medallion IconCharacterPanel 113x60 "
                    + "(same: the silhouette over the bar's middle; ours had the bar's bare gold orb); sheet "
                    + "CharacterPanelBackdrop 969x323 (same); ornament over the lower part PanelFrameTop 937x46 (same, "
                    + "y 312-337 on the frame); bottom ornament PanelFrameBottom 936x46 (same, y 830-858); lower ground "
                    + "PanelFiller 986x36 repeated (the frame's dark teal ground; not checked piece by piece); list border "
                    + "InnerBorder Top/Bottom/Left/Right and corners, 4x4, tinted (the game's thin brown border); tabs "
                    + "TabLabelLeft/Middle/Right 31/27/31x42 tinted brown, lit / dim / under the mouse (the frame's rounded "
                    + "brown tabs; ours were InventoryTabSelected / UnSelected, grey, stretched); close button "
                    + "ButtonCloseNormal / Hover at 29 px (same ring). Drawn, not pieces: the list box's dark inside "
                    + "(a fill under the border pieces, its colour read on the frame). No rectangle or circle stands in "
                    + "for a piece.");
        }

        // AC3: each text's colour on both pictures.
        private void writeColours(BufferedImage ours) {
            BufferedImage real = QaSheet.FRAME.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC3 pictures missing  <-- WRONG");
                return;
            }
            Object[][] texts = {{QaSheet.TITLE, CharacterPanel.TITLE_TEXT}, {QaSheet.NAME, CharacterPanel.NAME_TEXT},
                    {QaSheet.AREA, CharacterPanel.AREA_TEXT}, {QaSheet.FIRST_LABEL, CharacterPanel.LABEL_TEXT},
                    {QaSheet.FIRST_VALUE, CharacterPanel.VALUE_TEXT}, {QaSheet.LIFE_LABEL, CharacterPanel.LABEL_TEXT},
                    {QaSheet.LIFE_VALUE, CharacterPanel.VALUE_TEXT}, {QaSheet.MANA_VALUE, CharacterPanel.VALUE_TEXT},
                    {QaSheet.NAME_STR, CharacterPanel.ATTRIBUTE_TEXT}, {QaSheet.NUMBER_STR, CharacterPanel.ORB_TEXT},
                    {QaSheet.LEVEL, CharacterPanel.LEVEL_TEXT},
                    {QaSheet.DEFENCE, CharacterPanel.TAB_TEXT}, {QaSheet.OFFENCE, CharacterPanel.TAB_OFF_TEXT}};
            for (Object[] pair : texts) {
                QaSheet.Text text = (QaSheet.Text) pair[0];
                int[] o = QaSheet.colour(ours, text);
                int[] r = QaSheet.colour(real, text);
                String role = text == QaSheet.DEFENCE ? " (selected tab)" : text == QaSheet.OFFENCE ? " (unselected tab)" : "";
                note("AC3 " + text.label() + role + ": ours " + QaHud.rgb(o) + " (CharacterPanel " + QaHud.rgb(
                        (java.awt.Color) pair[1]) + "), real " + QaHud.rgb(r) + " (" + (text.dark() ? "darkest" : "brightest")
                        + " pixel of its letters) -> within 30 per channel = " + QaInv.close(o, r, 30));
            }
            String[] patches = {"list's inside", "lit tab's body (Defence)", "dim tab's body (Offence)"};
            int[][] boxes = {QaSheet.LIST_INSIDE, QaSheet.DEFENCE_BODY, QaSheet.OFFENCE_BODY};
            for (int i = 0; i < patches.length; i++) {
                Rectangle patch = new Rectangle(boxes[i][0], boxes[i][1], boxes[i][2], boxes[i][3]);
                int[] o = QaInv.mean(ours, patch);
                int[] r = QaInv.mean(real, patch);
                note("AC3 " + patches[i] + " (mean of x " + patch.x + " y " + patch.y + " " + patch.width + "x"
                        + patch.height + "): ours " + QaHud.rgb(o) + ", real " + QaHud.rgb(r) + " -> within 30 per channel = "
                        + QaInv.close(o, r, 30));
            }
        }

        // AC4: the lines of a tab, ours and the real one's.
        private void writeLines(String tab, String[][] real) {
            java.util.List<CharacterPanel.ShownLine> lines = sheet.shownLines(tab);
            StringBuilder ours = new StringBuilder();
            for (int i = 0; i < lines.size(); i++) {
                ours.append(i == 0 ? "" : " | ").append(i + 1).append(". ").append(lines.get(i).label()).append(" = ")
                        .append(lines.get(i).text());
            }
            note("AC4 " + tab + " ours: " + lines.size() + " lines: " + ours);
            if (real == null) {
                note("AC4 " + tab + " real: UNVERIFIED (no frame of the Offence tab found: 03ff1Hhj934 sampled 20-300 s "
                        + "every 20 s and 300-600 s every 30 s shows only Defence); our lines and their order are the data "
                        + "file's (T:characterpanelstats rows), unchanged");
                return;
            }
            StringBuilder list = new StringBuilder();
            int shownSame = 0;
            int computable = 0;
            for (int i = 0; i < real.length; i++) {
                String id = real[i][2];
                boolean ourLine = !id.startsWith("left out");
                CharacterPanel.ShownLine line = ourLine ? find(lines, id) : null;
                if (ourLine) {
                    computable++;
                    if (line != null && line.label().equals(labelOf(real[i][0]))) {
                        shownSame++;
                    }
                }
                list.append(i == 0 ? "" : " | ").append(i + 1).append(". ").append(real[i][0]).append(" (")
                        .append(real[i][1]).append(") -> ").append(ourLine ? line == null ? "MISSING" : "ours line "
                                + (lines.indexOf(line) + 1) + " '" + line.label() + "'" : id);
            }
            note("AC4 " + tab + " real: " + real.length + " lines: " + list);
            note("AC4 " + tab + ": of the real lines the project computes, " + shownSame + " of " + computable
                    + " shown with the same wording and case; ours also lists Life and Mana (the real panel shows them in "
                    + "its header only; kept: charpanel_values reads them on this tab)");
        }

        private static String labelOf(String real) {
            int bracket = real.indexOf(" (");
            return bracket < 0 ? real : real.substring(0, bracket);
        }

        private static CharacterPanel.ShownLine find(java.util.List<CharacterPanel.ShownLine> lines, String id) {
            for (CharacterPanel.ShownLine line : lines) {
                if (line.id().equals(id)) {
                    return line;
                }
            }
            return null;
        }

        // AC4: the level 1 Marauder's numbers as the panel shows them.
        private void writeNumbers() {
            note("AC4 header numbers shown: level " + player.getLevel() + ", Life " + player.getMaximumLife() + ", Mana "
                    + player.getMaximumMana() + ", Strength " + player.getStats().getInt(Stat.STRENGTH) + ", Dexterity "
                    + player.getStats().getInt(Stat.DEXTERITY) + ", Intelligence " + player.getStats().getInt(
                    Stat.INTELLIGENCE) + " (T:characters r0: BaseMaxLife 38, BaseMaxMana 34, Strength 32, Dexterity 14, "
                    + "Intelligence 14; Life and Mana as Player works them out, unchanged by spec 119)");
        }

        private void writeDifferences() {
            for (int i = 0; i < DIFFERENCES.length; i++) {
                note("AC5 difference " + (i + 1) + ": " + DIFFERENCES[i]);
            }
        }
    }

    // AC5: what a player would notice, and what became of it.
    static final String[] DIFFERENCES = {
            "Place: ours hung at x 0, y 160 (606 x 749); the real panel is docked at the top left, x 8, y 0, 654 x 860. "
                    + "Fixed: CharacterPanel LEFT 8, TOP 0 (was 0, 160), PICTURE_SCALE 0.675 (was Window.SCALE 0.625), "
                    + "HEIGHT 1274 picture px (AC1 whole panel).",
            "Close button: ours at the title bar's left end; the real X sits at its right end (x 615-644, y 52-81). "
                    + "Fixed: closeOnRight, CLOSE_RIGHT 27, CLOSE_TOP 77, CLOSE_SIZE 29 (AC1 close button).",
            "Title bar's medallion: ours showed the bar's bare gold orb; the real one holds the character silhouette. "
                    + "Fixed: IconCharacterPanel over the bar (AC2).",
            "Title: ours 'Character' in plain brown letters rgb(60,40,20); the real 'CHARACTER' in heavier, near black "
                    + "small capitals 18 px high. Fixed: GameFont bold small capitals, TITLE_SIZE 25 (was 28), TITLE_TEXT "
                    + "rgb(4,0,0) (AC1 title's letters, AC3 title colour).",
            "Header: ours wrote the class name and 'Level 5' in 28 px letters in the name bars and 'Life 66 / 114' in "
                    + "red and blue; the real writes the character's name, the area's name under it, the level in the ring at "
                    + "the bottom left and 'Life' / 'Mana' with the maximum only, in small dim tan letters. Fixed: name, area "
                    + "line, level ring, NAME_SIZE 23, AREA_SIZE 14, LINE_SIZE 16, LEVEL_SIZE 25, NAME_TEXT, AREA_TEXT, "
                    + "LABEL_TEXT, VALUE_TEXT from the frame (AC1, AC3).",
            "Attribute orbs: ours 28 px numbers and 17 px names in light grey; the real digits 13 px high and dim red-tan "
                    + "names. Fixed: ORB_SIZE 18 (bold), ATTRIBUTE_SIZE 14, ATTRIBUTE_TEXT rgb(123,91,85), the orbs' "
                    + "middles moved to the measured ones (AC1 orb lines).",
            "Tabs: ours two wide grey tabs (330 x 82 picture px) centred under the sheet, 28 px names; the real ones are "
                    + "small brown tabs at the left (x 34, y 461, 85-90 x 25) with 14 px high names. Fixed: TabLabel "
                    + "pieces tinted TAB_TINT / TAB_OFF_TINT, TABS_LEFT 39, TABS_TOP 683, TAB_HEIGHT 37, TAB_PADDING 16, "
                    + "TAB_SIZE 18, TAB_TEXT / TAB_OFF_TEXT from the frame (AC1 tab lines, AC3 tab colours).",
            "List: ours 28 px lines 36 px apart, values right-aligned, the resistances' names in their element's colour "
                    + "and a value over the maximum in blue; the real list: 10 px small capitals 17.6 px apart in a thin "
                    + "bordered box, the values in a column from x 492, every label in one dim tan colour, only a negative "
                    + "value red. Fixed: LIST_SIZE 14, LINE_PITCH 26.07 (17.6 px), VALUE_X 717, InnerBorder box, "
                    + "LIST_BACK (AC1 lines and columns, AC3 label / value / list inside).",
            "Defence order: ours began with Life and Mana; the real begins with Armour (Life and Mana are on the "
                    + "table's Summary tab, shown in the header). Fixed in part: character_panel.txt lists Armour first; "
                    + "Life and Mana kept at the end (charpanel_values reads them on Defence; AC4).",
            "Skill row and its bar between the sheet and the tabs (y 337-450): the real panel lets the player pick "
                    + "the skill the Offence tab describes. Left out: the project's Offence tab always reads the first "
                    + "skill bar slot (CharacterSheet.mainSkill), there is nothing to pick; its place is kept empty so the "
                    + "tabs and the list sit where the real ones do.",
            "Tabs Misc and Charges, and the Defence lines Maximum Energy Shield, Energy Shield Recharge, Life and Mana "
                    + "Regeneration per Second, Chance to Block, Stun Recovery modifier, Movement Speed modifier: left "
                    + "out (no energy shield, block, stun or charges in the project; the regeneration and speed lines "
                    + "would be new CharacterSheet values, out of spec 119's scope). So our last line (Mana, line 10) is "
                    + "not where the real last line (Movement Speed, line 15) is, and Chaos Resistance is line 8, not 12 "
                    + "(AC1 last line lines). Not fixable here.",
            "Portrait: the real panel shows the account's portrait in the box at the top left. Left out: a chosen "
                    + "portrait (PortraitVariations) is an account option the project does not have; the box stays the "
                    + "backdrop's own.",
            "Area line's icon: a small bar icon before the area's name on the frame. Left out: not found in the "
                    + "atlas by name (cut_ui_piece.py --find 'CharacterPanel').",
            "Font: Fontin is not in the project. Not fixable: Dialog stands in, at sizes giving the real capitals' "
                    + "heights; widths differ by a few px (spec 119 allowed differences). This is why some letter boxes "
                    + "of the same words stay outside 8 % in AC1 though their centres are within 10 px: 'Life' and "
                    + "'Mana' (a size that matches the height is a little wide, one px smaller is a little low), 'Armour' in "
                    + "small capitals (Fontin's are wider), 'Intelligence', 'Strength', 'Dexterity' (Dialog's 'g' and "
                    + "'y' reach lower, its 'Strength' is wider and 'Intelligence' narrower than Fontin's).",
    };
}
