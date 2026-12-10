package scenarios;

import Engine.FrameCapture;
import Exile.ui.QuestStrip;
import Exile.ui.UiList;
import Exile.ui.WorldPanel;
import Exile.world.AreaDefinition;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import scenarios.Spec080HudVsRealGame.QaHud;
import scenarios.Spec081InventoryPanelVsRealGame.QaInv;
import scenarios.Spec119CharacterPanelVsRealGame.QaSheet;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenario of spec 121-world-panel-vs-real-game: the world panel (U) next to a real
// frame of it at 1080p.
public final class Spec121WorldPanelVsRealGame {
    private Spec121WorldPanelVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_world_look", QaWorldLook::new);
    }

    static final int SAMPLE = 300;
    static final String HOW = "read by eye on 3x/4x crops of the still (scratch/real in the attempt's folder), +-3 px";

    // The real panel: Act 1, opened at the Coast's waypoint, the mouse on The Submerged
    // Passage's pin (its popup open), every Act 1 quest done. Boxes {x, y, width, height}.
    static final class RealWorld {
        static final QaHud.Real FRAME = new QaHud.Real("YouTube LkXlaR_YS_M at 1:15 (native 1080p; still 0-300-15/f006): "
                + "the PoE 1 world panel open on Act 1 at the Coast's waypoint, the mouse on The Submerged Passage's pin "
                + "(its popup open), the quest strip with seven completed quests, The Marooned Mariner selected", null,
                "LkXlaR_YS_M", "0-300-15/f006.png");
        // The window's dark right edge at x 661; its bottom ornament ends near y 848, its body near 860.
        static final int[] WINDOW = {0, 0, 662, 860};
        static final int[] TITLE_PLATE = {222, 50, 226, 37};
        static final int[] CLOSE = {616, 55, 27, 27};
        static final int[] PART_TAB = {165, 105, 111, 26};
        static final int[] ACT_TAB = {152, 139, 61, 27};
        // The map picture inside its 3 px bronze rim.
        static final int[] MAP = {31, 168, 606, 387};
        // Ring centres (4x crop), a ring 24 px across.
        static final Point TOWN = new Point(209, 442);
        static final Point COAST = new Point(223, 403);
        static final Point MUD_FLATS = new Point(243, 372);
        static final int PIN = 24;
        static final int[] STRIP = {37, 558, 600, 82};
        static final int[] FIRST_FRAME = {87, 566, 65, 67};
        static final int[] TEXT_BOX = {29, 675, 612, 147};
        // The figure over the Coast's ring: 12 x 19 px, its feet 3 px above the ring's centre.
        static final int[] FIGURE = {218, 381, 12, 19};
        // Texts: the title's dark letters, the box's name ("The Marooned Mariner") and its first
        // text line ("Quest Complete - You have slain ..."), its "Quest Complete" alone, the
        // popup's name and "Monster level: 5", the tabs' names.
        static final QaSheet.Text TITLE = new QaSheet.Text("'World' title", new int[]{280, 55, 110, 28}, 60, true, true);
        static final QaSheet.Text NAME_LINE = new QaSheet.Text("text box's quest name", new int[]{38, 684, 290, 28}, 300,
                false, false);
        static final QaSheet.Text TEXT_LINE = new QaSheet.Text("text box's first text line", new int[]{38, 721, 560, 22},
                250, false, false);
        static final QaSheet.Text COMPLETE = new QaSheet.Text("'Quest Complete' at the text's start",
                new int[]{38, 721, 140, 22}, 250, false, true);
        static final QaSheet.Text POPUP_NAME = new QaSheet.Text("popup's area name", new int[]{318, 312, 210, 24}, 300,
                false, false);
        static final QaSheet.Text POPUP_LEVEL = new QaSheet.Text("popup's 'Monster level: 5'",
                new int[]{318, 342, 110, 18}, 300, false, true);
        static final QaSheet.Text PART_NAME = new QaSheet.Text("'Part 1' tab name", new int[]{190, 108, 62, 20}, 450,
                false, true);
        static final int[] PART_BODY = {170, 110, 18, 14};
        static final int[] ACT_BODY = {156, 144, 8, 14};
    }

    // AC1-AC9: the panel in Lioneye's Watch, the Coast and the Mud Flats entered.
    static class QaWorldLook extends Spec042WorldPanel.WorldPanelScript {
        protected static final String MUD_FLATS = "1_1_3";
        private static final Point MOUSE_FREE = new Point(1500, 900);
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "qa_world_look";
        }

        @Override
        protected void script() {
            then(5, this::killHillock);
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
                waypoints().enter(game.getAct1().get(COAST));
                waypoints().enter(game.getAct1().get(MUD_FLATS));
                game.getMouse().placeAt(MOUSE_FREE.x, MOUSE_FREE.y);
                note("setup: " + zone.getArea().getName() + ", " + player.getCharacterClass().getDisplayName() + " '"
                        + player.getName() + "' level " + player.getLevel() + "; " + sets() + "; panel open before U = "
                        + panel().isOpen());
            });
            thenWhen(() -> !zone.getAreaBanner().isVisible(), 5, () -> {
            });
            key(KeyEvent.VK_U);
            then(5, () -> {
                note("AC8 U pressed: isOpen() = " + panel().isOpen() + ", travel mode = " + panel().isTravelMode());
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
                writeTexts();
                QaHud.writeCompare(name(), name(), RealWorld.FRAME, new int[][]{{0, 0, 680, 880}, {150, 300, 200, 220},
                        {200, 20, 270, 160}, {20, 550, 640, 290}}, null);
                for (int i = 0; i < DIFFERENCES.length; i++) {
                    note("AC6 difference " + (i + 1) + ": " + DIFFERENCES[i]);
                }
                // The figure found in the screenshot itself: its green pixels (green 40 over red and
                // blue) in a strip 14-34 px above the pin's centre, clear of the pin's own ring
                // (12 px round its centre) and the town ring's green house.
                AreaDefinition here = game.getAct1().get(game.getCurrentAreaId());
                Point pin = pinCentre(here.getId());
                Rectangle drawn = shot == null ? null : greenPixels(shot, new Rectangle(pin.x - 30, pin.y - 34, 60, 20));
                note(drawn == null ? "AC8 player's figure: no green figure pixels found above the pin of " + here.getId()
                        + "  <-- WRONG" : String.format(java.util.Locale.ROOT, "AC8 player's figure over the pin of %s "
                                + "(the area the player stands in, %s): read on the screenshot, its green pixels from x %d "
                                + "to %d (centre %.1f), the pin's x %d (act1_pins.txt) -> %.1f px apart (within 30 = %b)",
                        here.getId(), here.getName(), drawn.x, drawn.x + drawn.width - 1, drawn.getCenterX(), pin.x,
                        Math.abs(drawn.getCenterX() - pin.x), Math.abs(drawn.getCenterX() - pin.x) <= 30));
                Point coast = pinCentre(COAST);
                game.getMouse().placeAt(coast.x, coast.y);
            });
            then(3, () -> {
                FrameCapture.request(name() + "_hover");
                WorldPanel.PinView under = panel().pinViewAt(game.getMouse().getX(), game.getMouse().getY());
                note("AC8 mouse on the Coast's pin at " + game.getMouse().getX() + "," + game.getMouse().getY() + ": pin "
                        + (under == null ? "none" : under.areaId() + " (" + under.state() + ", drawn highlighted)")
                        + "; getLastLabelBox() = " + panel().getLastLabelBox() + " (not null = "
                        + (panel().getLastLabelBox() != null) + "); icons under the label " + (panel().getLastLabelBox()
                        == null ? "-" : panel().pinsUnder(panel().getLastLabelBox())));
                writeLabels();
            });
            then(2, () -> writePopupColours(QaHud.saved(name() + "_hover")));
            clickOn(() -> panel().closeButtonCentre());
            then(1, () -> note("AC8 click on the close button at " + panel().closeButtonCentre().x + ","
                    + panel().closeButtonCentre().y + ": isOpen() = " + panel().isOpen()));
            // AC9: reopened with U (the opening counted), the mouse on the town, the Coast and the
            // Mud Flats in turn, ten updates on each.
            then(1, () -> {
                frames.clear();
                gathering = frames;
            });
            key(KeyEvent.VK_U);
            thenWhen(() -> frames.size() >= SAMPLE, 1, () -> {
                gathering = null;
                java.util.List<Double> measured = new java.util.ArrayList<>(frames.subList(0, SAMPLE));
                note("AC9 reopened: isOpen() = " + panel().isOpen() + "; the mouse moved over " + TOWN + ", " + COAST
                        + " and " + MUD_FLATS + " in turn, 10 updates on each");
                note(frameTimeSummary("AC9 300 updates, world panel open (its opening included), mouse over three pins in "
                        + "turn", measured));
                note(frameLimits("AC9", measured));
            });
        }

        // While the frames are gathered, the mouse goes round the three pins.
        @Override
        public void update(Exile.ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (gathering != null && zone != null && panel().isOpen()) {
                String[] round = {TOWN, COAST, MUD_FLATS};
                Point at = pinCentre(round[(updates / 10) % 3]);
                game.getMouse().placeAt(at.x, at.y);
            }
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

        // The box of the dark pixels (red + green + blue under a threshold) in the first unbroken
        // run of rows of an area that hold any: a line of letters, ending at the first blank row,
        // so a dark rim further down is not counted. Null if none.
        private static Rectangle firstDarkRows(BufferedImage image, int[] area, int threshold) {
            Rectangle found = null;
            for (int y = area[1]; y < area[1] + area[3]; y++) {
                boolean any = false;
                for (int x = area[0]; x < area[0] + area[2]; x++) {
                    if (dark(image, x, y, threshold)) {
                        any = true;
                        found = found == null ? new Rectangle(x, y, 1, 1) : found.union(new Rectangle(x, y, 1, 1));
                    }
                }
                if (!any && found != null) {
                    return found;
                }
            }
            return found;
        }

        private static boolean dark(BufferedImage image, int x, int y, int threshold) {
            int rgb = image.getRGB(x, y);
            return (rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255) < threshold;
        }

        // The box of the strongly green pixels inside an area of a picture, or null.
        private static Rectangle greenPixels(BufferedImage image, Rectangle area) {
            Rectangle found = null;
            for (int y = Math.max(0, area.y); y < Math.min(image.getHeight(), area.y + area.height); y++) {
                for (int x = Math.max(0, area.x); x < Math.min(image.getWidth(), area.x + area.width); x++) {
                    int rgb = image.getRGB(x, y);
                    int r = rgb >> 16 & 255;
                    int g = rgb >> 8 & 255;
                    int b = rgb & 255;
                    if (g > r + 40 && g > b + 40) {
                        found = found == null ? new Rectangle(x, y, 1, 1) : found.union(new Rectangle(x, y, 1, 1));
                    }
                }
            }
            return found;
        }

        private static String compare(String what, Rectangle ours, int[] real) {
            return QaSheet.compare(what, ours, real, HOW).replace("see AC5", "see AC6");
        }

        private static Rectangle around(Point centre, int size) {
            return new Rectangle(centre.x - size / 2, centre.y - size / 2, size, size);
        }

        private static int[] box(Point centre, int size) {
            return new int[]{centre.x - size / 2, centre.y - size / 2, size, size};
        }

        // AC1: each element's box against the frame's.
        private void writeBoxes(BufferedImage ours) {
            WorldPanel world = panel();
            note("AC1 real frame: " + RealWorld.FRAME.caption() + "; boxes " + HOW + "; both windows docked at x 0, y 0");
            note(compare("whole window", world.bounds(), RealWorld.WINDOW));
            note(compare("title plate (PanelTitleBar's gold plate, piece columns 323-646, rows 73-127)",
                    plate(world.titleBarBounds()), RealWorld.TITLE_PLATE));
            note(compare("close button", world.closeButtonBox(), RealWorld.CLOSE));
            note(compare("'Part 1' tab", screen(WorldPanel.PART_TAB), RealWorld.PART_TAB));
            note(compare("'Act 1' tab", screen(WorldPanel.ACT_TAB), RealWorld.ACT_TAB));
            note(compare("map picture", world.mapBounds(), RealWorld.MAP));
            int pin = (int) Math.round(48 * WorldPanel.PIN_SCALE);
            note(compare("town pin (Lioneye's Watch)", around(pinCentre(TOWN), pin), box(RealWorld.TOWN, RealWorld.PIN)));
            note(compare("The Coast's pin", around(pinCentre(COAST), pin), box(RealWorld.COAST, RealWorld.PIN)));
            note(compare("The Mud Flats' pin", around(pinCentre(MUD_FLATS), pin), box(RealWorld.MUD_FLATS,
                    RealWorld.PIN)));
            note("AC1 pin size: ours " + pin + " px (48 x " + WorldPanel.PIN_SCALE + "), the frame's rings " + RealWorld.PIN
                    + " px -> " + String.format(java.util.Locale.ROOT, "%+.1f %%", 100.0 * (pin - RealWorld.PIN)
                    / RealWorld.PIN));
            note(compare("quest strip", world.stripBounds(), RealWorld.STRIP));
            QuestStrip strip = world.getStrip();
            Rectangle first = strip == null ? null : strip.frameBounds(0);
            note(first == null ? "AC1 first quest frame: none shown  <-- WRONG"
                    : compare("first quest frame (main: WorldPanelQuestFrame; the frame's first is a main quest's)", first,
                    RealWorld.FIRST_FRAME));
            note("AC1 optional quest frame: none listed in this setup (" + strip.getIds() + "); WorldPanelOptionalQuestFrame "
                    + "has the main frame's size (104 x 107) and is drawn at the same scale and pitch by QuestStrip, so "
                    + "its box is the first frame's line above; the frame's optional quest (The Marooned Mariner, the 7th "
                    + "frame) is the same size there");
            note(compare("text box under the strip (the quest's name over its text)", world.textBounds(),
                    RealWorld.TEXT_BOX));
            // The figure stands on the current area's pin: the frame's, moved from the Coast's
            // ring onto ours, to compare its size and its place on its pin.
            Point here = pinCentre(game.getCurrentAreaId());
            int[] real = RealWorld.FIGURE;
            int[] moved = {real[0] - RealWorld.COAST.x + here.x, real[1] - RealWorld.COAST.y + here.y, real[2], real[3]};
            note(compare("player's figure (the frame's on the Coast's ring, moved by its place on its ring onto our "
                    + game.getCurrentAreaId() + " ring)", world.figureBounds(), moved));
            if (ours == null) {
                note("AC1 title letters: our picture is missing  <-- WRONG");
                return;
            }
            BufferedImage realShot = RealWorld.FRAME.load(System.getProperty("capture.dir"));
            if (realShot == null) {
                note("AC1 title letters: the frame is missing  <-- WRONG");
                return;
            }
            Rectangle o = firstDarkRows(ours, RealWorld.TITLE.area(), RealWorld.TITLE.threshold());
            Rectangle r = firstDarkRows(realShot, RealWorld.TITLE.area(), RealWorld.TITLE.threshold());
            note(o == null || r == null ? "AC1 title letters not found (ours " + o + ", real " + r + ")  <-- WRONG"
                    : compare("'World' title's letters (darker than sum 60, same area on both; the first unbroken "
                    + "run of rows holding such pixels, so the plate's dark lower rim under a blank row is left out)",
                    o, new int[]{r.x, r.y, r.width, r.height}));
            UiList text = world.getTextList();
            if (text != null) {
                Rectangle name = text.lineBounds(0);
                Rectangle ourName = QaInv.bright(ours, name, RealWorld.NAME_LINE.threshold());
                Rectangle realName = QaSheet.letters(realShot, RealWorld.NAME_LINE);
                note("AC1 first quest line (the text box's quest name; the frame's strip has no names): ours '"
                        + world.getTextLines().get(0) + "' letters " + ourName + ", the frame's 'The Marooned Mariner' "
                        + "letters " + realName + " (left edges " + (ourName == null ? "-" : ourName.x) + " / "
                        + (realName == null ? "-" : realName.x) + ", tops " + (ourName == null ? "-" : ourName.y) + " / "
                        + (realName == null ? "-" : realName.y) + "; different words, so only where they start)");
            }
        }

        // A panel rectangle on the screen.
        private Rectangle screen(Rectangle panelBox) {
            return new Rectangle(panel().getLeft() + panelBox.x, panel().getTop() + panelBox.y, panelBox.width,
                    panelBox.height);
        }

        // The gold plate on the title bar picture (PanelTitleBar 969 x 123: columns 323-646,
        // rows 73-127), on the screen.
        private static Rectangle plate(Rectangle bar) {
            double scale = bar.width / 969.0;
            return new Rectangle(bar.x + (int) Math.round(323 * scale), bar.y + (int) Math.round(73 * scale),
                    (int) Math.round(323 * scale), (int) Math.round(54 * scale));
        }

        // AC2: the pieces, ours and the game's.
        private void writeArt() {
            note("AC2 art (ours / the real game's): map WorldPanelMapAct1 903x571 (InGame/5.dds) at "
                    + WorldPanel.PICTURE_SCALE + " (same picture: its place names line up with the frame's); pins "
                    + "WorldPanelTownPinIcon / TownHighlightedPinIcon, ActivatedWaypointPinIcon / ...HighlightedPinIcon, "
                    + "VisitedWaypointPinIcon, VisitedPinIcon, RevealedPinIcon 48x48 (InGame/9.dds) at "
                    + WorldPanel.PIN_SCALE + " (the frame's cyan activated rings, green town ring and dark rings are "
                    + "these; same); links WorldPanelConnection / ConnectionHighlighted 24x13 (same dashes); player's "
                    + "figure WorldPanelPlayerIcon 26x45 (InGame/3.dds) at " + WorldPanel.FIGURE_SCALE + " (the frame's "
                    + "green figure; same); quest strip WorldPanelQuestListBackground 946x131 (InGame/12.dds) at "
                    + String.format(java.util.Locale.ROOT, "%.3f", QuestStrip.SCALE) + " (same); quest frames "
                    + "WorldPanelQuestFrame (main) / WorldPanelOptionalQuestFrame (optional) 104x107 (InGame/9.dds, "
                    + "12.dds) at the strip's scale (same, grey for a completed quest as on the frame); quest emblem: "
                    + "each quest's own icon, T:quest Icon_DDSFile (Art/2DArt/QuestIcons/hillock.dds for a1q1, "
                    + "medicinechest a1q5, mudflats a1q4, dirtyjob a1q8, deepdweller a1q7, brutus a1q2, fairgraves "
                    + "a1q6, merveil a1q3, forest a1q9; dumped with poe_data_tools dump-art), as the frame's frames "
                    + "show (ours was the stand-in WorldPanelVisitedQuestLocationIcon, deleted); title plate "
                    + "PanelTitleBar 970x124 with the medallion IconWorldPanel 113x60 (InGame/16.dds; the frame's '!' "
                    + "medallion, same); tabs WorldPanelDifficultyTabLabel 166x41 (InGame/12.dds; the frame's 'Part' "
                    + "tabs) and TabLabelLeft / Middle / Right (Common/4.dds; the frame's 'Act' tabs) tinted; close "
                    + "button ButtonCloseNormal / Hover (same ring); the label's waypoint icon WorldPanelWaypointIcon "
                    + "32x37 (InGame/14.dds; the frame's popup shows it after the name). Drawn, not a piece: the hover "
                    + "label's box (the project's tooltip box, the spec's exception) and the text box's inset (the "
                    + "kit's UiList inset; the atlas names no piece for it). No other rectangle or circle stands in "
                    + "for a piece.");
        }

        // AC3: text colours on both pictures.
        private void writeColours(BufferedImage ours) {
            BufferedImage real = RealWorld.FRAME.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC3 pictures missing  <-- WRONG");
                return;
            }
            colour("title text 'World' (darkest pixel of its letters)", QaSheet.colour(ours, RealWorld.TITLE),
                    QaSheet.colour(real, RealWorld.TITLE), WorldPanel.TITLE_TEXT);
            UiList text = panel().getTextList();
            if (text == null) {
                note("AC3 text box: none shown  <-- WRONG");
                return;
            }
            colour("quest name in the text box (the frame's strip shows no names; brightest pixel)",
                    QaHud.brightest(ours, text.lineBounds(0)), QaSheet.colour(real, RealWorld.NAME_LINE),
                    WorldPanel.TEXT_NAME);
            colour("text beside / under the quest frame (its first line; brightest pixel)",
                    QaHud.brightest(ours, text.lineBounds(1)), QaSheet.colour(real, RealWorld.TEXT_LINE),
                    WorldPanel.TEXT_BODY);
            note("AC3 'Quest Complete' on the frame: the start of the text line in the text's own colour "
                    + QaHud.rgb(QaSheet.colour(real, RealWorld.COMPLETE)) + " (not a gold suffix after a name: the strip "
                    + "has no names); ours writes the state's text, 'Quest Complete - ...' included when the quest is "
                    + "done, in TEXT_BODY " + QaHud.rgb(WorldPanel.TEXT_BODY) + "; no '(Optional)' shows on the frame");
            colour("'Part 1' tab name (brightest pixel)", QaHud.brightest(ours, screen(new Rectangle(190, 108, 62, 20))),
                    QaSheet.colour(real, RealWorld.PART_NAME), WorldPanel.TAB_TEXT);
            int[] p = RealWorld.PART_BODY;
            colour("'Part 1' tab body (mean left of its name)", QaInv.mean(ours, new Rectangle(p[0], p[1], p[2], p[3])),
                    QaInv.mean(real, new Rectangle(p[0], p[1], p[2], p[3])), null);
            int[] a = RealWorld.ACT_BODY;
            colour("'Act 1' tab body (mean left of its name)", QaInv.mean(ours, new Rectangle(a[0], a[1], a[2], a[3])),
                    QaInv.mean(real, new Rectangle(a[0], a[1], a[2], a[3])), null);
        }

        // The hover label's colours, ours on the Coast's pin, the frame's on The Submerged Passage's.
        private void writePopupColours(BufferedImage ours) {
            BufferedImage real = RealWorld.FRAME.load(System.getProperty("capture.dir"));
            Rectangle box = panel().getLastLabelBox();
            if (ours == null || real == null || box == null) {
                note("AC3 label colours: pictures or label missing  <-- WRONG");
                return;
            }
            // The name's own letters only (the waypoint icon after it is bluish white).
            String coastName = game.getAct1().get(COAST).getName();
            Rectangle name = new Rectangle(box.x + 10, box.y + 10, Exile.ui.UiText.width(coastName), 36);
            Rectangle level = new Rectangle(box.x + 10, box.y + 46, box.width - 20, 36);
            colour("hover label's area name (brightest pixel)", QaHud.brightest(ours, name),
                    QaSheet.colour(real, RealWorld.POPUP_NAME), WorldPanel.LABEL_NAME);
            colour("hover label's 'Monster level' line (brightest pixel)", QaHud.brightest(ours, level),
                    QaSheet.colour(real, RealWorld.POPUP_LEVEL), WorldPanel.LABEL_LINE);
        }

        private void colour(String what, int[] ours, int[] real, java.awt.Color constant) {
            note("AC3 " + what + ": ours " + QaHud.rgb(ours) + (constant == null ? "" : " (constant " + QaHud.rgb(constant)
                    + ")") + ", real " + QaHud.rgb(real) + " -> within 30 per channel = " + QaInv.close(ours, real, 30));
        }

        // AC4: the hover label's lines next to the game's wording.
        private void writeLabels() {
            AreaDefinition coast = game.getAct1().get(COAST);
            AreaDefinition town = game.getAct1().get(TOWN);
            java.util.List<String> coastLines = WorldPanel.labelOf(coast);
            java.util.List<String> townLines = WorldPanel.labelOf(town);
            String coastWanted = "Monster level: " + coast.getLevel();
            note("AC4 Coast pin label drawn: " + quoted(coastLines) + "; the game's: clientstrings r742 "
                    + "WorldPanelPinPopupMonsterLevel 'Monster level: {0}' with {0} = " + coast.getLevel() + " (T:worldareas "
                    + "r6 AreaLevel 2; the frame's popup reads 'Monster level: 5' on The Submerged Passage, the same "
                    + "wording) -> second line equal = " + coastLines.get(1).equals(coastWanted) + ", level 2 = "
                    + (coast.getLevel() == 2));
            note("AC4 town pin label drawn: " + quoted(townLines) + "; the game's: clientstrings r743 WorldPanelPinPopupTown "
                    + "'Town' -> second line equal = " + townLines.get(1).equals("Town") + "; no level shown (the "
                    + "table's 13) = " + townLines.stream().noneMatch(line -> line.contains("13")));
        }

        private static String quoted(java.util.List<String> lines) {
            return "'" + String.join("' / '", lines) + "'";
        }

        // AC5: title and act label.
        private void writeTexts() {
            note("AC5 title: ours '" + panel().getTitle() + "' (clientstrings r191 WorldPanelTitle 'World'), the frame's "
                    + "'WORLD' in small capitals -> equal = " + "World".equals(panel().getTitle()));
            note("AC5 act label: the frame shows tabs 'Part 1' 'Part 2' 'Epilogue' (r193 WorldPanelPart 'Part {0}') and "
                    + "'Act 1' ... 'Act 5' (r192 WorldPanelAct 'Act {0}') over the map; ours '" + WorldPanel.PART + "' and '"
                    + WorldPanel.ACT + "' on the frame's tab pieces at their places; the other tabs left out (AC6)");
        }
    }

    // AC6: what a player would notice, and what became of it.
    static final String[] DIFFERENCES = {
            "Window: ours 680 px wide from y 40, 825 px down; the real one 662 wide from the top left down to y 860, as "
                    + "the stash window. Fixed: WIDTH 662 (-18), TOP 0 (-40), HEIGHT 856 (AC1 whole window).",
            "Title: ours 'World' in plain 28 px Dialog on the bare gold plate; the real 'WORLD' in dark small capitals "
                    + "under the world medallion. Fixed: IconWorldPanel over the bar, TITLE_SIZE 24 bold small capitals "
                    + "(AC1 title plate and letters, AC3 title colour).",
            "Close button: ours the kit's at the bar's own place; the real one 27 px at (616, 55). Fixed: CLOSE_SIZE 27, "
                    + "CLOSE_RIGHT 19, CLOSE_TOP 55 (AC1 close button).",
            "Tabs: the real panel has 'Part 1' 'Part 2' 'Epilogue' and 'Act 1' ... 'Act 5' tabs between the title and "
                    + "the map; ours had none and the map right under the title. Fixed in part: 'Part 1' "
                    + "(WorldPanelDifficultyTabLabel) and 'Act 1' (TabLabel pieces) at the frame's places, the map moved "
                    + "down to y 168 (+32); the other parts and acts left out: one act (spec 121 out of scope).",
            "Pins: ours 33 px rings (the 0.68 scale), the figure 18 x 31; the real rings 24 px, the figure 12 x 19. "
                    + "Fixed: PIN_SCALE 0.5 for pins, dashes and the label's icon, FIGURE_SCALE 0.45, the figure's feet "
                    + "3 px over the ring's centre (AC1 pin size, figure).",
            "Pin places: ours placed by eye in spec 042 (the Coast 38 px too high and 12 px right, the Mud Flats 47 px "
                    + "right and 38 px too high, the Strand 25 px too low); the frame shows every Act 1 ring but three. "
                    + "Fixed: act1_pins.txt read on the frame for 14 areas (AC1 three pins); the Upper Prison (no ring "
                    + "of its own on the frame), the Flooded Depths and the Cavern of Anger (under the popup or not "
                    + "reached) are UNVERIFIED and keep a place by eye.",
            "Hover label: ours 'The Coast / Area level 2', the town's only its name; the real popup 'Monster level: 5' "
                    + "under the name with the waypoint icon after it. Fixed: clientstrings r742 'Monster level: {0}', "
                    + "r743 'Town' for the town, WorldPanelWaypointIcon after a waypoint area's name, the frame's colours "
                    + "(AC4, AC3 label). Left out: the popup's area picture, its flavour line ('Slime, shadow, and sharp "
                    + "sharp teeth.') and its pointer (the box stays the project's tooltip box, as the spec says).",
            "Quest strip: ours two lines of quest names on the strip; the real strip has no names, a row of quest frames "
                    + "with each quest's own icon (grey when done). Fixed: QuestStrip, the frames at 0.634 one every 75 "
                    + "px, the icons from T:quest Icon_DDSFile (AC1 strip and first frame, AC2).",
            "Quest frame and text: ours one frame with a stand-in emblem left of the text; the real panel has no frame "
                    + "there: a bronze-rimmed box across the panel with the quest's name over its text. Fixed: the box "
                    + "at (30, 676) 610 wide, the name in TEXT_NAME, the text in TEXT_BODY (AC1 text box, AC3).",
            "Text box size: the real box is 147 px high (its name about 24 px, its text 19 px, three rows); ours was "
                    + "172 px (four lines of the kit's 28 px text, +17 %). Fixed: TEXT_LINES 3 (was 4), 136 px (-7.5 %), "
                    + "BOTTOM_GAP 44 (was 8) so the window still ends at y 856; a text longer than the name and two "
                    + "lines shows the kit's scrollbar (AC1 text box). The text stays the kit's 28 px "
                    + "(UiText.TEXT_SIZE), larger than the frame's 19 px.",
            "Under the strip the real panel has a thin red bar (y 650-665, red to x 445); ours has none. Left out: "
                    + "what it shows (the strip's scroll position or the act's progress) is UNVERIFIED on one still.",
            "Map buttons: the real map has an 'i' button at its top left and four round buttons down its right edge "
                    + "(legend and filters); ours has none. Left out: they open panels the project does not have.",
            "Quest order: the frame's strip starts with other quests (it is scrolled, its last frame The Marooned "
                    + "Mariner); ours lists the journal's order (main quests first). Not changed: the journal's rule "
                    + "(spec 024), and the frame does not show its first frames.",
            "Title letters' box: the word was narrower than the frame's (68 px at 22 px). Fixed: TITLE_SIZE 24. The "
                    + "measure was fixed too: our plate's lower rim (rows 79 and 82, under a blank row) is darker than "
                    + "the frame's and was counted as letters; the AC1 line now takes only the first unbroken run of "
                    + "dark rows on both pictures (AC1 'World' title's letters).",
            "Tab rows' ground: the real tabs sit on a dark teal band, the 'Act' tabs on a dark bar across the panel; "
                    + "ours on the stash's dark backing (StashTabBackingPieceTop). Not changed: the atlas names no piece "
                    + "for that band (cut_ui_piece.py --find 'WorldPanel' lists none), and drawing it would be a "
                    + "rectangle where the game has art.",    };
}
