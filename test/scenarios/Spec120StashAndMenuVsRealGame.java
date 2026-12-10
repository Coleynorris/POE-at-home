package scenarios;

import Engine.FrameCapture;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.ui.EscapeMenu;
import Exile.ui.StashPanel;
import Exile.ui.UiButton;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import scenarios.Spec080HudVsRealGame.QaHud;
import scenarios.Spec081InventoryPanelVsRealGame.QaInv;
import scenarios.Spec119CharacterPanelVsRealGame.QaSheet;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 120-stash-and-escape-menu-vs-real-game: the stash window and
// the Escape menu next to real frames of them.
public final class Spec120StashAndMenuVsRealGame {
    private Spec120StashAndMenuVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_stash_look", QaStashLook::new);
        registry.register("qa_escmenu_look", QaEscMenuLook::new);
    }

    static final int SAMPLE = 300;

    // Spec 119's box comparison (centres within 10 px, sizes within 8 %); this spec lists its
    // differences under AC6.
    static String compare(String what, Rectangle ours, int[] real, String how) {
        return QaSheet.compare(what, ours, real, how).replace("see AC5", "see AC6");
    }
    static final String HOW = "read by eye on 3x/4x crops of the still (scratch/real in the attempt's folder), +-3 px";

    // The real stash: a 12 x 12 tab of a player's stash at 1080p, docked at the top left as
    // ours, the inventory on the right. Boxes {x, y, width, height}.
    static final class RealStash {
        static final QaHud.Real FRAME = new QaHud.Real("YouTube AwLjj-g-aK4 at 1:45 (native 1080p; still 5-145-10/f011): "
                + "the PoE 1 stash, its 'Trade' tab (12 x 12, coloured green by the player) open, the default tabs '1', "
                + "'2', '3' beside it, the inventory on the right (a streamer's camera at the bottom middle)", null,
                "AwLjj-g-aK4", "5-145-10/f011.png");
        // The backing's dark edge on the right at x 661, its bottom ornaments end near y 790.
        static final int[] PANEL = {0, 0, 662, 790};
        static final int[] TITLE_PLATE = {222, 50, 221, 37};
        // The tab bar's first tab ('5', at the bar's start after the left arrow) and the plain tab '1'.
        static final int[] FIRST_TAB = {43, 98, 51, 25};
        static final int[] TAB_ONE = {107, 98, 47, 25};
        static final int[] GRID_FRAME = {15, 125, 636, 636};
        static final int[] CLOSE = {616, 55, 27, 27};
        // The letters: darker than sum 160 (the letters' cores; our plate's grain is darker
        // than the frame's and reaches 250).
        static final QaSheet.Text TITLE = new QaSheet.Text("'Stash' title", new int[]{294, 56, 78, 23}, 160, true, true);
        static final QaSheet.Text TAB_DIGIT = new QaSheet.Text("tab name '1'", new int[]{120, 101, 22, 19}, 420, false,
                true);
        // The tab's body left of its digit.
        static final int[] TAB_BODY = {112, 106, 5, 10};
        // The cell lines: the brightest pixel across the line between columns 6 and 7, in row 11
        // (empty on the frame), and the frame line's mean down its left side by row 11.
        static final int CELL_LINE_ROW_Y = 735;
        static final int FRAME_LINE_Y = 700;
    }

    // The real Escape menu: a 720p still read at 1080p (x 1.5, the loader scales it).
    static final class RealMenu {
        static final QaHud.Real FRAME = new QaHud.Real("YouTube BAUdr95t3Yo at 1:20 (720p, scaled x1.5 to 1080p; still "
                + "0-360-20/f005): the PoE 1 Escape menu in a town, six buttons, the mouse on the fifth", null,
                "BAUdr95t3Yo", "0-360-20/f005.png");
        static final int[] PANEL = {799, 271, 336, 280};
        static final int BUTTON_LEFT = 817;
        static final int BUTTON_WIDTH = 298;
        static final int BUTTON_HEIGHT = 34;
        static final int FIRST_TOP = 293;
        static final double PITCH = 40.6;
        // The real labels top to bottom (clientstrings rows), as the frame writes them (capitals).
        static final String[][] LABELS = {
                {"Resume Game", "r544 EscapeMenuResume"},
                {"Options", "r545 EscapeMenuOptions"},
                {"Microtransaction Shop", "r546 EscapeMenuShop"},
                {"Exit to Log In Screen", "r547 EscapeMenuExitToLogin"},
                {"Exit to Character Selection", "r548 EscapeMenuExitToCharacterSelect"},
                {"Exit Path of Exile", "r549 EscapeMenuExitToDesktop"},
        };

        static int[] button(int slot) {
            return new int[]{BUTTON_LEFT, (int) Math.round(FIRST_TOP + PITCH * slot), BUTTON_WIDTH, BUTTON_HEIGHT};
        }

        // A button's label: the bright letters in the middle of its box.
        static QaSheet.Text label(int[] box, String name) {
            return new QaSheet.Text("label '" + name + "'", new int[]{box[0] + 14, box[1] + 6, box[2] - 28, box[3] - 12},
                    480, false, true);
        }

        static int slotOf(String label) {
            for (int i = 0; i < LABELS.length; i++) {
                if (LABELS[i][0].equals(label)) {
                    return i;
                }
            }
            return -1;
        }
    }

    // AC1, AC3-AC9 (stash part): the stash opened by a click on the chest in Lioneye's Watch.
    static class QaStashLook extends Spec044Stash.StashScript {
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int before;

        @Override
        protected String name() {
            return "qa_stash_look";
        }

        @Override
        protected void script() {
            toTown();
            then(1, () -> {
                stash.place(new Item(ItemBase.IRON_RING), 0, 0);
                stash.place(new Item(ItemBase.PLATE_VEST), 2, 0);
                stash.place(new Item(ItemBase.RUSTED_SWORD), 5, 0);
                note("setup: " + zone.getArea().getName() + ", " + player.getCharacterClass().getDisplayName() + " '"
                        + player.getName() + "' level " + player.getLevel() + "; stash items " + stash.getItems().size());
                standFromChest(300);
            });
            thenWhen(() -> !zone.getAreaBanner().isVisible(), 5, () -> {
            });
            clickChest("open");
            then(5, () -> {
                game.getMouse().placeAt(MOUSE_FREE.x, MOUSE_FREE.y);
                FrameCapture.request(name());
            });
            then(2, () -> {
                BufferedImage shot = QaHud.saved(name());
                if (shot != null) {
                    FrameCapture.save(name() + "_crop", shot.getSubimage(0, 0, 680, 820));
                }
                writeBoxes(shot);
                writeArt();
                writeColours(shot);
                note("AC5 tab name: ours '" + StashPanel.TAB_NAME + "', the frame's default tabs '1', '2', '3' (its first "
                        + "plain tab '1') -> equal = " + StashPanel.TAB_NAME.equals("1") + "; title ours '" + panel.getTitle()
                        + "' (clientstrings r1045 StashPanelTitle 'Stash'), the frame's 'STASH' in small capitals");
                QaHud.writeCompare(name(), name(), RealStash.FRAME, new int[][]{{0, 0, 680, 820}, {0, 0, 680, 140}}, null);
                writeDifferences(STASH_DIFFERENCES, 1);
            });
            // AC8: the grid, a ring put down on a free cell, the close button.
            then(1, () -> {
                before = stash.getItems().size();
                bagPanel.hold(new Item(ItemBase.IRON_RING));
                note("AC8 stash grid " + stash.getColumns() + " x " + stash.getRows() + " (StashPanel " + StashPanel.COLUMNS
                        + " x " + StashPanel.ROWS + "); items before the click " + before + ", a ring on the cursor");
            });
            clickOn(() -> panel.cellCentre(8, 8));
            then(1, () -> note("AC8 click on the free cell (8,8) at " + panel.cellCentre(8, 8).x + ","
                    + panel.cellCentre(8, 8).y + ": items " + before + " -> " + stash.getItems().size() + " (+1 = "
                    + (stash.getItems().size() == before + 1) + "), cursor empty = " + (bagPanel.getHeld() == null)
                    + "; " + panel.getLastMove()));
            clickOn(() -> panel.closeButtonCentre());
            then(1, () -> note("AC8 click on the close button at " + panel.closeButtonCentre().x + ","
                    + panel.closeButtonCentre().y + ": isOpen() = " + panel.isOpen()));
            // AC9: reopened by a click on the chest (the opening counted), then the mouse on a cell.
            then(1, () -> {
                frames.clear();
                gathering = frames;
            });
            then(2, this::pointAtChest);
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(1, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> panel.isOpen(), 1, () -> {
                Point cell = panel.cellCentre(4, 6);
                game.getMouse().placeAt(cell.x, cell.y);
                note("AC9 reopened: open = " + panel.isOpen() + ", inventory open = " + zone.isInventoryOpen()
                        + ", mouse on cell (4,6) at " + cell.x + "," + cell.y);
            });
            thenWhen(() -> frames.size() >= SAMPLE, 1, () -> {
                gathering = null;
                java.util.List<Double> measured = new java.util.ArrayList<>(frames.subList(0, SAMPLE));
                note(frameTimeSummary("AC9 300 updates, stash open (its opening included), inventory beside, mouse on "
                        + "a cell", measured));
                note(frameLimits("AC9", measured));
            });
        }

        // AC1: each element's box against the real one's.
        private void writeBoxes(BufferedImage ours) {
            note("AC1 real frame: " + RealStash.FRAME.caption() + "; boxes " + HOW + "; both windows docked at x 0, y 0");
            note(compare("whole window", panel.bounds(), RealStash.PANEL, HOW));
            Rectangle bar = panel.titleBarBounds();
            note(compare("title plate (PanelTitleBar's gold plate, piece columns 323-646, rows 73-127)",
                    plate(bar), RealStash.TITLE_PLATE, HOW));
            Rectangle tab = panel.tabBounds();
            note(compare("tab, place: ours (our one tab) against the real bar's first tab", tab,
                    RealStash.FIRST_TAB, HOW));
            note(compare("tab, size: ours against the real plain tab '1' (same name)", new Rectangle(
                    RealStash.TAB_ONE[0], tab.y, tab.width, tab.height), RealStash.TAB_ONE, HOW + "; our box moved "
                    + "across onto the real '1' to compare the sizes only"));
            note(compare("grid with its frame line (12 x 12)", panel.gridFrameBounds(), RealStash.GRID_FRAME,
                    HOW));
            Rectangle grid = panel.gridBounds();
            double cell = grid.width / 12.0;
            double realCell = (RealStash.GRID_FRAME[2] - 4) / 12.0;
            note(String.format(java.util.Locale.ROOT, "AC1 one cell: ours %.2f px (the bag's, InventoryPanel.cellSize), "
                    + "real %.2f px (the frame's inside 632 / 12) -> %+.1f %%", cell, realCell, 100 * (cell - realCell)
                    / realCell));
            note(compare("close button", panel.closeButtonBox(), RealStash.CLOSE, HOW));
            BufferedImage real = RealStash.FRAME.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC1 texts: pictures missing (ours " + (ours != null) + ", real " + (real != null) + ")  <-- WRONG");
                return;
            }
            Rectangle o = QaSheet.letters(ours, RealStash.TITLE);
            Rectangle r = QaSheet.letters(real, RealStash.TITLE);
            note(o == null || r == null ? "AC1 title letters not found (ours " + o + ", real " + r + ")  <-- WRONG"
                    : compare("'Stash' title's letters (darker than sum 160, same area on both)", o,
                    new int[]{r.x, r.y, r.width, r.height}, "same rule on the frame"));
            o = QaSheet.letters(ours, ourDigit());
            r = QaSheet.letters(real, RealStash.TAB_DIGIT);
            note(o == null || r == null ? "AC1 tab digit not found (ours " + o + ", real " + r + ")  <-- WRONG"
                    : String.format(java.util.Locale.ROOT, "AC1 tab name '1' letters (brighter than sum %d): ours %d x %d, "
                            + "%d px from the tab's left and %d from its top; real %d x %d, %d and %d px into the real "
                            + "'1' -> height %+.1f %%", RealStash.TAB_DIGIT.threshold(), o.width, o.height, o.x - tab.x,
                    o.y - tab.y, r.width, r.height, r.x - RealStash.TAB_ONE[0], r.y - RealStash.TAB_ONE[1],
                    100.0 * (o.height - r.height) / r.height));
        }

        // Our tab's digit, looked for at our tab's place.
        private QaSheet.Text ourDigit() {
            Rectangle tab = panel.tabBounds();
            return new QaSheet.Text("tab name '1'", new int[]{tab.x + 6, tab.y + 3, tab.width - 12, tab.height - 6},
                    RealStash.TAB_DIGIT.threshold(), false, true);
        }

        // The gold plate's place on the title bar picture (PanelTitleBar 969 x 123: the plate
        // from column 323 to 646, row 73 to 127, read on a 4x crop of the piece), on the screen.
        private static Rectangle plate(Rectangle bar) {
            double scale = bar.width / 969.0;
            return new Rectangle(bar.x + (int) Math.round(323 * scale), bar.y + (int) Math.round(73 * scale),
                    (int) Math.round(323 * scale), (int) Math.round(54 * scale));
        }

        private void writeArt() {
            note("AC3 stash art (ours / the real game's): backing StashTabBackingPieceTop / Middle / Bottom 997x92 "
                    + "(InGame/13.dds; the real stash's dark backing, the same pieces by name); title bar PanelTitleBar "
                    + "970x124 (same); medallion IconStashPanel 113x60 (InGame/16.dds; the frame's chest in the bar's "
                    + "middle, same); tab TabLabelLeft / Middle / Right 31/27/31x42 (Common/4.dds) tinted "
                    + QaHud.rgb(StashPanel.TAB_TINT) + " (the real tabs are the same rounded pieces in the tab's colour: "
                    + "green ones the player coloured, brown '1', '2', '3'; ours were BuySellTabActive*, the vendor's "
                    + "teal tab); grid cell InventorySquare 78x78 (InGame/16.dds, the bag's cell; the real stash's cells "
                    + "look the same as its bag's on the frame); close button ButtonCloseNormal / Hover (same ring). Drawn, "
                    + "not a piece: the grid's 2 px frame line (the atlas has no piece for it, cut_ui_piece.py --find "
                    + "'Grid|Square|Cell|Stash' lists none; the vendor windows list the same gap in BACKLOG) and the dark "
                    + "under the cells. No other rectangle or circle stands in for a piece.");
        }

        // AC4: title, tab name, cell line and frame line colours on both pictures.
        private void writeColours(BufferedImage ours) {
            BufferedImage real = RealStash.FRAME.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC4 pictures missing  <-- WRONG");
                return;
            }
            colour("title text 'Stash' (darkest pixel of its letters)", QaSheet.colour(ours, RealStash.TITLE),
                    QaSheet.colour(real, RealStash.TITLE), StashPanel.TITLE_TEXT);
            colour("tab name '1' (brightest pixel of its letters)", QaSheet.colour(ours, ourDigit()),
                    QaSheet.colour(real, RealStash.TAB_DIGIT), StashPanel.TAB_TEXT);
            Rectangle tab = panel.tabBounds();
            int[] body = RealStash.TAB_BODY;
            colour("tab body (mean of 5 x 10 px left of the digit)", QaInv.mean(ours, new Rectangle(tab.x + 5, body[1],
                    body[2], body[3])), QaInv.mean(real, new Rectangle(body[0], body[1], body[2], body[3])),
                    StashPanel.TAB_TINT);
            // The line between columns 6 and 7: on each picture, 14 px around it in an empty row.
            Rectangle grid = panel.gridBounds();
            int ourLine = grid.x + (int) Math.round(grid.width * 6 / 12.0);
            int realLine = RealStash.GRID_FRAME[0] + 2 + (int) Math.round((RealStash.GRID_FRAME[2] - 4) * 6 / 12.0);
            int ourRow = grid.y + (int) Math.round(grid.height * 11.5 / 12);
            colour("grid cell line between columns 6 and 7 (brightest pixel of 14 px across it, row 11)",
                    QaHud.brightest(ours, new Rectangle(ourLine - 7, ourRow, 14, 1)),
                    QaHud.brightest(real, new Rectangle(realLine - 7, RealStash.CELL_LINE_ROW_Y, 14, 1)), null);
            Rectangle frame = panel.gridFrameBounds();
            colour("grid frame line (mean of its left side, 2 x 20 px by row 11)", QaInv.mean(ours, new Rectangle(frame.x,
                    ourRow - 10, 2, 20)), QaInv.mean(real, new Rectangle(RealStash.GRID_FRAME[0], RealStash.FRAME_LINE_Y,
                    2, 20)), StashPanel.GRID_RIM);
        }

        private void colour(String what, int[] ours, int[] real, java.awt.Color constant) {
            note("AC4 " + what + ": ours " + QaHud.rgb(ours) + (constant == null ? "" : " (constant " + QaHud.rgb(constant)
                    + ")") + ", real " + QaHud.rgb(real) + " -> within 30 per channel = " + QaInv.close(ours, real, 30));
        }

        private void writeDifferences(String[] list, int first) {
            for (int i = 0; i < list.length; i++) {
                note("AC6 difference " + (first + i) + ": " + list[i]);
            }
        }
    }

    // AC2-AC9 (menu part): the Escape menu on the Twilight Strand.
    static class QaEscMenuLook extends Spec065EscapeMenu.EscapeMenuScript {
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "qa_escmenu_look";
        }

        @Override
        protected void script() {
            thenWhen(() -> !zone.getAreaBanner().isVisible(), 5, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                note("setup: " + zone.getArea().getName() + ", " + player.getCharacterClass().getDisplayName() + " '"
                        + player.getName() + "' level " + player.getLevel() + "; menu open before Escape = "
                        + menu().isOpen());
            });
            escape();
            then(4, () -> {
                note("Escape pressed: menu open = " + menu().isOpen() + " at " + AreaBannerScript.box(menu().bounds()));
                FrameCapture.request(name());
            });
            then(2, () -> {
                BufferedImage shot = QaHud.saved(name());
                if (shot != null) {
                    FrameCapture.save(name() + "_crop", shot.getSubimage(760, 240, 400, 360));
                }
                writeBoxes(shot);
                writeArt();
                writeColours(shot);
                writeLabels();
                QaHud.writeCompare(name(), name(), RealMenu.FRAME, new int[][]{{760, 240, 400, 360}}, null);
                for (int i = 0; i < MENU_DIFFERENCES.length; i++) {
                    note("AC6 difference " + (STASH_DIFFERENCES.length + 1 + i) + ": " + MENU_DIFFERENCES[i]);
                }
            });
            // AC8: Resume Game closes it.
            clickButton(EscapeMenu.RESUME);
            then(1, () -> note("AC8 click on '" + EscapeMenu.RESUME + "': isOpen() = " + menu().isOpen()));
            // AC8: the two exits on a menu of their own (the zone's would end the run or go to the
            // title screen when it reads them): one click on each, each request read twice.
            then(1, () -> {
                EscapeMenu spare = new EscapeMenu(() -> {
                });
                spare.open();
                boolean[] exit = clickAndRead(spare, EscapeMenu.EXIT_GAME, spare::takeExitRequest);
                spare.open();
                boolean[] selection = clickAndRead(spare, EscapeMenu.CHARACTER_SELECTION,
                        spare::takeCharacterSelectionRequest);
                note("AC8 click on '" + EscapeMenu.EXIT_GAME + "' (a second menu, opened): takeExitRequest() "
                        + exit[0] + " then " + exit[1] + " (raised once = " + (exit[0] && !exit[1]) + "), menu closed = "
                        + exit[2]);
                note("AC8 click on '" + EscapeMenu.CHARACTER_SELECTION + "': takeCharacterSelectionRequest() "
                        + selection[0] + " then " + selection[1] + " (raised once = " + (selection[0] && !selection[1])
                        + "), menu closed = " + selection[2] + "; the zone's own handling of both is spec 065's "
                        + "(escape_menu_open, title_screen_flow)");
            });
            // AC9: reopened with Escape (the opening counted), the mouse on the second button.
            then(1, () -> {
                frames.clear();
                gathering = frames;
            });
            escape();
            then(1, () -> {
                Point second = centre(menu().getButtons().get(1).bounds());
                game.getMouse().placeAt(second.x, second.y);
                note("AC9 reopened: open = " + menu().isOpen() + ", mouse on the second button ('"
                        + menu().getButtons().get(1).getLabel() + "') at " + second.x + "," + second.y);
            });
            thenWhen(() -> frames.size() >= SAMPLE, 1, () -> {
                gathering = null;
                java.util.List<Double> measured = new java.util.ArrayList<>(frames.subList(0, SAMPLE));
                note("AC9 second button's look while hovered: " + menu().getButtons().get(1).getLook());
                note(frameTimeSummary("AC9 300 updates, menu open (its opening included), mouse on the second button",
                        measured));
                note(frameLimits("AC9", measured));
            });
        }

        // A press and a release on a button's middle; the request read twice; the menu closed.
        private static boolean[] clickAndRead(EscapeMenu menu, String label,
                                              java.util.function.BooleanSupplier request) {
            Point at = centre(menu.button(label).bounds());
            menu.press(at.x, at.y, 0);
            menu.update(at.x, at.y, true);
            menu.update(at.x, at.y, false);
            boolean first = request.getAsBoolean();
            boolean second = request.getAsBoolean();
            return new boolean[]{first, second, !menu.isOpen()};
        }

        private void writeBoxes(BufferedImage ours) {
            note("AC2 real frame: " + RealMenu.FRAME.caption() + "; boxes " + HOW + " (720p pixels x 1.5)");
            note(compare("whole menu", menu().bounds(), RealMenu.PANEL, HOW).replace("AC1", "AC2"));
            note("AC2 title: ours none, the frame's none (no title plate, no close button) -> same");
            java.util.List<UiButton> buttons = menu().getButtons();
            for (int i = 0; i < buttons.size(); i++) {
                UiButton button = buttons.get(i);
                note(compare("button " + (i + 1) + " by place ('" + button.getLabel() + "' in the real slot "
                        + (i + 1) + ", '" + RealMenu.LABELS[i][0] + "')", button.bounds(), RealMenu.button(i), HOW)
                        .replace("AC1", "AC2"));
                int slot = RealMenu.slotOf(button.getLabel());
                if (slot != i) {
                    note(compare("button '" + button.getLabel() + "' by label (real slot " + (slot + 1) + ")",
                            button.bounds(), RealMenu.button(slot), HOW).replace("AC1", "AC2")
                            + " (two real buttons above it are left out: AC6)");
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC2 gap between buttons: ours %d px, real %.1f px (pitch %.1f - "
                            + "height %d)", buttons.get(1).bounds().y - buttons.get(0).bounds().y - buttons.get(0).bounds().height,
                    RealMenu.PITCH - RealMenu.BUTTON_HEIGHT, RealMenu.PITCH, RealMenu.BUTTON_HEIGHT));
            BufferedImage real = RealMenu.FRAME.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC2 labels: pictures missing  <-- WRONG");
                return;
            }
            for (int i = 0; i < buttons.size(); i++) {
                String label = buttons.get(i).getLabel();
                int slot = RealMenu.slotOf(label);
                Rectangle o = QaSheet.letters(ours, RealMenu.label(rect(buttons.get(i).bounds()), label));
                Rectangle r = QaSheet.letters(real, RealMenu.label(RealMenu.button(slot), label));
                if (o == null || r == null) {
                    note("AC2 label '" + label + "': letters not found (ours " + o + ", real " + r + ")  <-- WRONG");
                    continue;
                }
                // Same words: the letters' size; their place in their own button.
                Rectangle moved = new Rectangle(o.x, o.y - buttons.get(i).bounds().y + RealMenu.button(slot)[1], o.width,
                        o.height);
                note(compare("label '" + label + "' letters (brighter than sum 480; ours moved by its button's "
                        + "place onto the real slot " + (slot + 1) + ")", moved, new int[]{r.x, r.y, r.width, r.height},
                        "same rule on the frame").replace("AC1", "AC2"));
            }
        }

        private static int[] rect(Rectangle box) {
            return new int[]{box.x, box.y, box.width, box.height};
        }

        private void writeArt() {
            note("AC3 menu art (ours / the real game's): panel frame LoadingScreenBorder TopLeft / Top / TopRight / Left / "
                    + "Right / BottomLeft / Bottom / BottomRight (corners 66x66, sides 128x23 / 22x128, Common/1-3.dds) at "
                    + EscapeMenu.BORDER_SCALE + " over the stash's dark StashTabBackingPieceMiddle (the frame shows a thin "
                    + "dark metal edge with small curled corners on a near-black ground; the atlas names no Escape menu "
                    + "piece, cut_ui_piece.py --find 'Escape|GameMenu|Menu' lists none, so which piece the game uses is "
                    + "UNVERIFIED and these are the closest look); title plate: none (the frame has none; ours was "
                    + "PanelTitleBar with 'Menu'); buttons ButtonGeneric Normal / Hover / Pressed Left / Middle / Right "
                    + "32/32/31x58 (Common/1,3,4.dds) at " + String.format(java.util.Locale.ROOT, "%.3f",
                    EscapeMenu.BUTTON_SCALE) + " (34 px high; the frame's buttons: the same bronze bracket ends and the "
                    + "dark red body glowing orange at the bottom, brighter under the mouse; same). No rectangle or circle "
                    + "stands in for a piece.");
        }

        private void writeColours(BufferedImage ours) {
            BufferedImage real = RealMenu.FRAME.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC4 pictures missing  <-- WRONG");
                return;
            }
            UiButton first = menu().getButtons().get(0);
            QaSheet.Text o = RealMenu.label(rect(first.bounds()), first.getLabel());
            QaSheet.Text r = RealMenu.label(RealMenu.button(0), first.getLabel());
            int[] ourColour = QaSheet.colour(ours, o);
            int[] realColour = QaSheet.colour(real, r);
            note("AC4 button label '" + first.getLabel() + "' (brightest pixel of its letters, not under the mouse): ours "
                    + QaHud.rgb(ourColour) + " (EscapeMenu.LABEL_TEXT " + QaHud.rgb(EscapeMenu.LABEL_TEXT) + "), real "
                    + QaHud.rgb(realColour) + " -> within 30 per channel = " + QaInv.close(ourColour, realColour, 30));
            note("AC4 title text: none on either (no title)");
            Rectangle body = first.bounds();
            int[] ourBody = QaInv.mean(ours, new Rectangle(body.x + 30, body.y + 4, 20, body.height - 8));
            int[] button = RealMenu.button(0);
            int[] realBody = QaInv.mean(real, new Rectangle(button[0] + 30, button[1] + 4, 20, button[3] - 8));
            note("AC4 button body (mean of 20 px wide left of the label): ours " + QaHud.rgb(ourBody) + ", real "
                    + QaHud.rgb(realBody) + " -> within 30 per channel = " + QaInv.close(ourBody, realBody, 30));
        }

        private void writeLabels() {
            java.util.List<UiButton> buttons = menu().getButtons();
            StringBuilder ours = new StringBuilder();
            for (int i = 0; i < buttons.size(); i++) {
                ours.append(i == 0 ? "" : " | ").append(i + 1).append(". '").append(buttons.get(i).getLabel())
                        .append("' drawn '").append(buttons.get(i).getShownLabel().toUpperCase(java.util.Locale.ROOT))
                        .append("' (whole = ").append(buttons.get(i).getLabel().equals(buttons.get(i).getShownLabel()))
                        .append(")");
            }
            note("AC5 labels top to bottom, ours: " + ours);
            StringBuilder real = new StringBuilder();
            for (int i = 0; i < RealMenu.LABELS.length; i++) {
                String label = RealMenu.LABELS[i][0];
                boolean shown = false;
                for (UiButton button : buttons) {
                    shown |= button.getLabel().equals(label);
                }
                String fate = shown ? "ours, the same words and case"
                        : i == 2 ? "left out: the project has no microtransaction shop"
                        : "left out: the project has no log in screen (its title screen lists the characters)";
                real.append(i == 0 ? "" : " | ").append(i + 1).append(". '").append(label).append("' (clientstrings ")
                        .append(RealMenu.LABELS[i][1]).append("; the frame: '").append(label.toUpperCase(
                                java.util.Locale.ROOT)).append("') -> ").append(fate);
            }
            note("AC5 labels top to bottom, real: " + real);
            note("AC5 order: ours keeps the real order of the four it has = " + inRealOrder(buttons));
        }

        private static boolean inRealOrder(java.util.List<UiButton> buttons) {
            int last = -1;
            for (UiButton button : buttons) {
                int slot = RealMenu.slotOf(button.getLabel());
                if (slot <= last) {
                    return false;
                }
                last = slot;
            }
            return true;
        }
    }

    // AC6: what a player would notice, and what became of it. Stash rows first.
    static final String[] STASH_DIFFERENCES = {
            "Stash width: ours 678 px (the side-panel scale 0.68 on the backing); the real window 662. Fixed: "
                    + "StashPanel.WIDTH 662 (-16 px), the title bar scaling with it (AC1 whole window, title plate).",
            "Stash title: ours 'Stash' in plain 28 px Dialog, brown rgb(60,40,20), the bar's bare gold orb; the real "
                    + "'STASH' in heavier near-black small capitals and the stash's chest medallion. Fixed: IconStashPanel "
                    + "over the bar, TITLE_SIZE 22 bold small capitals, TITLE_TEXT from the frame (AC1 title letters, "
                    + "AC4 title colour).",
            "Stash tab: ours the vendor's teal BuySellTabActive tab, 98 x 41 at the grid's left edge (x 24), its '1' in "
                    + "24 px; the real tabs are small rounded brown TabLabel tabs 25 px high from x 43 ('1' 47 px wide). "
                    + "Fixed: TabLabel pieces tinted TAB_TINT, TAB_LEFT 43, TAB_WIDTH 47, TAB_HEIGHT 25 (was 41), "
                    + "TAB_TEXT_SIZE 18 (was 24), TAB_TEXT from the frame (AC1 tab lines, AC4 tab colours).",
            "Stash grid's place: ours started at y 138 (6 px under the tab, the tab 4 px under the bar); the real grid's "
                    + "frame line is at y 125, right under the tab. Fixed: TAB_GAP 14 (was 4), GRID_GAP 2 (was 6), "
                    + "BOTTOM_GAP 29 (was 26) (AC1 grid line).",
            "Stash grid frame line: ours 1 px bronze rgb(132,98,52); the real 2 px line in the tab's colour (green on "
                    + "the frame: the player coloured that tab). Fixed in part: 2 px (RIM), in the uncoloured tabs' brown "
                    + "GRID_RIM = TAB_TINT; the green itself is left out: tab colours are a premium feature the project "
                    + "does not have (AC4 frame line).",
            "Stash: the real window's other tabs, the tab bar's arrows and drop-down list, the folder and settings "
                    + "buttons over the title bar's right end and the 'Highlight Items' search line under the window. "
                    + "Left out: one tab (spec 120 out of scope).",
            "Stash backing: ours shows the StashTabBackingPieceTop's thin gold inset rim around the tab row (y 95-125); "
                    + "the frame's tab row sits on plain dark ground. Not changed: the backing is the game's own piece and "
                    + "the frame does not show how the real window crops it (it may be hidden under its tab bar).",
            "Stash cells: the real cell lines are a light grey; ours are the bag's InventorySquare cells. Not changed: "
                    + "the real stash and bag cells look the same on the frame and ours use the game's piece (AC4 cell "
                    + "line gives both colours).",
    };

    // AC6, menu rows.
    static final String[] MENU_DIFFERENCES = {
            "Menu title: ours a PanelTitleBar with 'Menu' on its plate; the real menu has no title. Fixed: the title "
                    + "bar is gone (a frameless panel with its own frame pieces) (AC2 title).",
            "Menu labels: ours 'Resume', 'Exit Game' in 28 px mixed case; the real 'RESUME GAME', 'OPTIONS', 'EXIT TO "
                    + "CHARACTER SELECTION', 'EXIT PATH OF EXILE' in capitals about 11 px high. Fixed: the clientstrings "
                    + "wording (r544, r545, r548, r549), bold capitals at LABEL_SIZE 13, LABEL_TEXT from the frame (AC5, AC4).",
            "Menu size and place: ours 520 px wide in the middle of the screen, the buttons 46 px high 16 px apart; the "
                    + "real one 336 px wide from y 271, buttons 298 x 34 one every 41 px. Fixed: WIDTH 336 (-184), TOP "
                    + "271, MARGIN 18 (was 50), TOP_GAP 22 (was 30 under the title bar), BUTTON_GAP 7 (was 16), BOTTOM_GAP "
                    + "21 (was 40), BUTTON_SCALE 34/58 (was the kit's 0.8) (AC2 lines).",
            "Menu buttons: the real menu has six, 'Microtransaction Shop' and 'Exit to Log In Screen' between Options "
                    + "and Exit to Character Selection. Left out: the project has no shop and no log in screen. So ours "
                    + "is 200 px high, not 280, and its last two buttons sit two slots higher than the same labels on "
                    + "the frame (AC2 whole menu height and the 'by label' lines). Not fixable without those screens.",
            "Menu frame: the real thin dark metal edge with curled corners; ours was the kit's stone body with a gold "
                    + "rim. Changed to the LoadingScreenBorder pieces; which piece the real menu uses is UNVERIFIED "
                    + "(no piece named for the menu in the atlas).",
            "Menu across: the frame's menu centre is x 967 on a 720p still; ours stays centred on x 960 (a 7 px "
                    + "difference within the still's reading; position is the project's choice).",
            "Menu labels' height: ours 10 px by the sum-480 rule, the frame's 8-9 px with the same widths (within 5 %). "
                    + "Not fixable: the frame is a 720p still enlarged x1.5, whose soft top and bottom rows fall under "
                    + "the rule (by eye on the 4x crop its capitals are 7 px at 720p, 10.5 at 1080p, as ours); a size "
                    + "one smaller makes the words 8 % narrower than the frame's. 'Exit to Character Selection' is "
                    + "under the mouse on the frame (lit, the cursor over its 'CH'), so its box is not comparable.",
    };
}
