package scenarios;

import Engine.FrameCapture;
import Exile.items.GoldPrices;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.Rarity;
import Exile.items.VendorStock;
import Exile.ui.InventoryPanel;
import Exile.ui.ItemTooltip;
import Exile.ui.VendorBuyPanel;
import Exile.ui.VendorSellPanel;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import scenarios.Spec045VendorBuy.VendorBuyScript;
import scenarios.Spec080HudVsRealGame.QaHud;
import scenarios.Spec081InventoryPanelVsRealGame.QaInv;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 116-vendor-windows-vs-real-game:
// Match the vendor purchase and sell windows to the real game.
public final class Spec116VendorWindowsVsRealGame {
    private Spec116VendorWindowsVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_vendor_buy_window", QaVendorBuyWindow::new);
        registry.register("qa_vendor_buy_hover", QaVendorBuyHover::new);
        registry.register("qa_vendor_sell_window", QaVendorSellWindow::new);
    }

    // The real picture and its boxes: every box is {x, y, width, height} at 1080p from the real
    // window's top-left corner (its frame's outer edge, x 375 y 237 of the 2560 x 1440 picture).
    static final class QaVendor {
        static final QaHud.Real PICTURE = new QaHud.Real("tarkleigh_shop.png (C:\\Projects\\poe-extract, the real game "
                + "at 2560x1440 scaled x0.75: Tarkleigh's Purchase window, the inventory open)",
                "C:/Projects/poe-extract/tarkleigh_shop.png", null, null);
        static final String HOW = "read by eye on 2x-6x crops of tarkleigh_shop.png (1080p = 0.75 x the 2560 "
                + "picture), from the frame's top-left (x 375, y 237 at 2560), +-3 px";
        // The real frame's top-left at 1080p (375 x 0.75, 237 x 0.75).
        static final int REAL_X = 281;
        static final int REAL_Y = 178;
        static final int[] WINDOW = {0, 0, 692, 715};
        static final int[] PLAQUE = {223, -7, 246, 47};
        // The line's letters' box as the scenario reads it on the picture (pixels brighter than a
        // channel sum of 150), ascenders and the 'y' included, as ours is read.
        static final int[] SELECT = {28, 61, 164, 16};
        static final int[] TABS = {263, 55, 168, 26};
        static final int[] TAB_1 = {263, 55, 47, 26};
        static final int[] GRID = {27, 82, 638, 584};
        static final int[] FIRST_CELL = {27, 82, 53, 53};
        static final int[] LAST_CELL = {611, 613, 53, 53};
        // The body armour at columns 6-7, rows 0-2 (2 x 3).
        static final int[] ITEM_2X3 = {346, 82, 106, 159};
        static final int[] PLATE = {110, 677, 467, 38};
        static final int[] SEARCH = {343, 683, 231, 27};
        static final int[] CLOSE = {656, 8, 27, 27};
        // The real grid: 850 px for 12 columns and 778.5 px for 11 rows at 2560, x0.75.
        static final double CELL = 53.1;
        static final int REAL_COLUMNS = 12;
        static final int REAL_ROWS = 11;

        // One text of the window: its area (from the frame's top-left, at 1080p), the columns of
        // its capital measured for the cap height (from the text's left edge, or -1: the area's
        // middle 6 px for "-1-"), the brightness threshold (sum of channels) of its letters.
        record Text(String label, int[] area, int capFrom, int capTo, int threshold) {
        }

        static final Text[] TEXTS = {
                new Text("Purchase", new int[]{285, 4, 125, 30}, 0, 9, 450),
                new Text("Select Items To Buy", new int[]{22, 56, 185, 22}, 0, 8, 150),
                new Text("-1-", new int[]{266, 58, 41, 20}, -1, -1, 450),
                new Text("Highlight Items", new int[]{204, 684, 136, 22}, 0, 10, 150),
                new Text("Type keywords here... (search box hint)", new int[]{347, 686, 175, 22}, 0, 8, 300),
        };

        // AC1 / AC8: centres within 10 px, sizes within 8 %.
        static String compare(String ac, String what, Rectangle ours, int[] real) {
            double dx = ours.x + ours.width / 2.0 - (real[0] + real[2] / 2.0);
            double dy = ours.y + ours.height / 2.0 - (real[1] + real[3] / 2.0);
            double width = 100.0 * (ours.width - real[2]) / real[2];
            double height = 100.0 * (ours.height - real[3]) / real[3];
            boolean ok = Math.abs(dx) <= 10 && Math.abs(dy) <= 10 && Math.abs(width) <= 8 && Math.abs(height) <= 8;
            return String.format(java.util.Locale.ROOT, "%s %s: ours x %d y %d w %d h %d; real x %d y %d w %d h %d; "
                            + "centre off %+.0f,%+.0f px, width %+.1f %%, height %+.1f %% -> %s", ac, what, ours.x, ours.y,
                    ours.width, ours.height, real[0], real[1], real[2], real[3], dx, dy, width, height,
                    ok ? "within (10 px, 8 %)" : "OUTSIDE  <-- see AC6");
        }

        // A screen box moved to the window's corner.
        static Rectangle relative(Rectangle box, Rectangle frame) {
            return new Rectangle(box.x - frame.x, box.y - frame.y, box.width, box.height);
        }

        static Rectangle area(int[] box, int x, int y) {
            return new Rectangle(box[0] + x, box[1] + y, box[2], box[3]);
        }

        // A text's cap height and colour on a picture whose window corner is at (x, y).
        static String measure(BufferedImage image, Text text, int x, int y, int[] out) {
            Rectangle whole = QaInv.bright(image, area(text.area(), x, y), text.threshold());
            if (whole == null) {
                return "not found";
            }
            Rectangle cap = text.capFrom() < 0
                    ? new Rectangle(whole.x + whole.width / 2 - 3, whole.y, 6, whole.height)
                    : new Rectangle(whole.x + text.capFrom(), whole.y, text.capTo() - text.capFrom(), whole.height);
            Rectangle letter = QaInv.bright(image, cap, text.threshold());
            int[] colour = QaHud.brightest(image, whole);
            out[0] = letter == null ? 0 : letter.height;
            System.arraycopy(colour, 0, out, 1, 3);
            return "text box x " + (whole.x - x) + " y " + (whole.y - y) + " w " + whole.width + " h " + whole.height
                    + ", capital " + out[0] + " px high, colour " + QaHud.rgb(colour);
        }

        // A compare crop {ours x, y, w, h, real x, y, 0, 0} of the window and a margin.
        static int[] windowCrop(Rectangle frame, int width, int height) {
            int ox = Math.max(0, frame.x - 10);
            int oy = Math.max(0, frame.y - 10);
            return new int[]{ox, oy, width, height, REAL_X - (frame.x - ox), REAL_Y - (frame.y - oy), 0, 0};
        }
    }

    // The shared steps: Tarkleigh's Purchase window opened from his list (spec 045's helpers),
    // 500 gold, the mouse away; the 300 frame times (AC10).
    abstract static class QaVendorBuyScript extends VendorBuyScript {
        protected final java.util.List<Double> sample = new java.util.ArrayList<>();
        protected Rectangle frame;

        protected void openShop() {
            toTarkleigh();
            then(1, () -> player.setGold(500));
            openBuyWindow("AC10 opening");
            then(5, () -> frame = shop.frameBounds());
        }

        // 300 updates with the mouse where the step before left it (a tooltip showing).
        protected void speed(String label) {
            then(1, () -> {
                sample.clear();
                gathering = sample;
            });
            thenWhen(() -> sample.size() >= 301, 1, () -> {
                gathering = null;
                java.util.List<Double> frames = sample.subList(1, 301);
                note(frameTimeSummary("AC10 " + label, frames));
                note(frameLimits("AC10 " + label, frames));
            });
        }

        protected void mouseOn(Rectangle box) {
            game.getMouse().placeAt(box.x + box.width / 2, box.y + box.height / 2);
        }

        // The first stocked item of a kind, or null.
        protected Inventory.Placed stockedKind(Item.Kind kind) {
            for (Inventory.Placed placed : shop.getStock().getItems()) {
                if (placed.item().getKind() == kind) {
                    return placed;
                }
            }
            return null;
        }
    }

    // AC1-AC6, AC9, AC10: the Purchase window against tarkleigh_shop.png.
    static class QaVendorBuyWindow extends QaVendorBuyScript {
        @Override
        protected String name() {
            return "qa_vendor_buy_window";
        }

        @Override
        protected void script() {
            openShop();
            then(4, () -> FrameCapture.request(name()));
            then(2, () -> {
                BufferedImage shot = QaHud.saved(name());
                if (shot != null) {
                    int[] crop = QaVendor.windowCrop(frame, 712, 740);
                    FrameCapture.save(name() + "_crop", shot.getSubimage(crop[0], crop[1], crop[2], crop[3]));
                }
                writeBoxes();
                writeGrid(shot);
                writeArt();
                writeTexts(shot);
                writeDifferences();
            });
            then(2, () -> QaHud.writeCompare(name(), name(), QaVendor.PICTURE,
                    new int[][]{QaVendor.windowCrop(frame, 712, 740)}, null));
            then(1, () -> {
                Inventory.Placed armour = stockedKind(Item.Kind.BODY_ARMOUR);
                mouseOn(shop.itemBounds(armour != null ? armour : shop.getStock().getItems().get(0)));
            });
            speed("qa_vendor_buy_window: 300 updates, the Purchase window open, a stocked item's tooltip showing");
        }

        // AC1, AC2: each element's box against the real one's.
        private void writeBoxes() {
            note("AC1 how the real boxes were read: " + QaVendor.HOW + "; ours: the boxes the panel draws, from its "
                    + "visible frame's top-left " + frame.x + "," + frame.y);
            Rectangle whole = QaVendor.relative(frame, frame);
            note(QaVendor.compare("AC1", "window (visible frame: VendorBuy's columns 13-1042, rows 12-1073)", whole,
                    QaVendor.WINDOW));
            note(String.format(java.util.Locale.ROOT, "AC2 window size: ours %d x %d, real %d x %d (x 375-1297, y "
                            + "237-1190 at 2560, x0.75) -> width %+.1f %%, height %+.1f %% (within 8 %% = %b); picture "
                            + "scale %.3f (VendorSellPanel.PICTURE_SCALE, was 0.68)", whole.width, whole.height,
                    QaVendor.WINDOW[2], QaVendor.WINDOW[3], 100.0 * (whole.width - QaVendor.WINDOW[2]) / QaVendor.WINDOW[2],
                    100.0 * (whole.height - QaVendor.WINDOW[3]) / QaVendor.WINDOW[3],
                    Math.abs(whole.width - QaVendor.WINDOW[2]) <= 0.08 * QaVendor.WINDOW[2]
                            && Math.abs(whole.height - QaVendor.WINDOW[3]) <= 0.08 * QaVendor.WINDOW[3],
                    VendorBuyPanel.PICTURE_SCALE));
            box("header plaque 'Purchase' (VendorHeaderGeneric, its laurels left out)", shop.plaqueBounds(),
                    QaVendor.PLAQUE);
            Rectangle select = selectLine();
            box("'Select Items To Buy' line (its letters' box)", select, QaVendor.SELECT);
            box("the three tabs -1- -2- -3-", shop.tabsBounds(), QaVendor.TABS);
            box("tab -1-", shop.getTab().bounds(), QaVendor.TAB_1);
            box("grid (cells' outer edges)", shop.gridBounds(), QaVendor.GRID);
            box("first cell (0,0)", shop.cellBounds(0, 0), QaVendor.FIRST_CELL);
            box("last cell (11,10)", shop.cellBounds(VendorStock.COLUMNS - 1, VendorStock.ROWS - 1), QaVendor.LAST_CELL);
            Inventory.Placed armour = stockedKind(Item.Kind.BODY_ARMOUR);
            if (armour == null) {
                note("AC1 2x3 item: no body armour in the stock  <-- WRONG");
            } else {
                note("AC1 2x3 item: ours " + armour.item().getName() + " at column " + armour.column() + ", row "
                        + armour.row() + "; real: the body armour at columns 6-7, rows 0-2 (compared by size; the "
                        + "centre by its place in the grid: ours moved to the real one's cell)");
                Rectangle item = shop.itemBounds(armour);
                Rectangle cell = shop.cellBounds(armour.column(), armour.row());
                Rectangle atRealCell = new Rectangle(item.x - cell.x + shop.cellBounds(6, 0).x, item.y - cell.y
                        + shop.cellBounds(6, 0).y, item.width, item.height);
                box("2x3 item's box (as if at columns 6-7, rows 0-2)", atRealCell, QaVendor.ITEM_2X3);
            }
            box("'Highlight Items' plate (SearchLine)", shop.bottomPlateBounds(), QaVendor.PLATE);
            box("search box", shop.searchBounds(), QaVendor.SEARCH);
            box("close button", shop.closeBounds(), QaVendor.CLOSE);
        }

        private void box(String what, Rectangle screen, int[] real) {
            note(QaVendor.compare("AC1", what, QaVendor.relative(screen, frame), real));
        }

        // The "Select Items To Buy" letters' box on our shot (as read on the real picture).
        private Rectangle selectLine() {
            BufferedImage shot = QaHud.saved(name());
            Rectangle found = shot == null ? null : QaInv.bright(shot, QaVendor.area(QaVendor.TEXTS[1].area(), frame.x,
                    frame.y), QaVendor.TEXTS[1].threshold());
            return found == null ? new Rectangle(frame.x, frame.y, 1, 1) : found;
        }

        // AC3: the cells, their colours, the columns and rows.
        private void writeGrid(BufferedImage ours) {
            BufferedImage real = QaVendor.PICTURE.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC3 pictures missing (ours " + (ours != null) + ", real " + (real != null) + ")  <-- WRONG");
                return;
            }
            double cell = InventoryPanel.cellSize();
            note(String.format(java.util.Locale.ROOT, "AC3 grid: ours %d columns x %d rows (VendorStock.COLUMNS x ROWS, "
                            + "ROWS was 12), real %d x %d (counted on the picture: 850 px / 70.8 = 12 columns, 778.5 px / "
                            + "70.8 = 11 rows); cell ours %.2f px, real %.1f px (70.8 px at 2560 x0.75) -> %+.2f px (within 1 = "
                            + "%b)", VendorStock.COLUMNS, VendorStock.ROWS, QaVendor.REAL_COLUMNS, QaVendor.REAL_ROWS, cell,
                    QaVendor.CELL, cell - QaVendor.CELL, Math.abs(cell - QaVendor.CELL) <= 1));
            int rx = QaVendor.REAL_X;
            int ry = QaVendor.REAL_Y;
            // A 10 x 10 patch 4 px inside a cell's top-left corner, clear of the item pictures:
            // real (0,0) under the staff's blue cells and (4,0) under the bow's red cells.
            int[] realBlue = QaInv.mean(real, patch(rx, ry, 0, 0));
            int[] realRed = QaInv.mean(real, patch(rx, ry, 4, 0));
            int[] realEmpty = QaInv.mean(real, inner(rx + QaVendor.LAST_CELL[0], ry + QaVendor.LAST_CELL[1], 53));
            Inventory.Placed blue = firstStocked(false);
            Inventory.Placed red = firstStocked(true);
            int[] ourBlue = blue == null ? new int[3] : QaInv.mean(ours, cornerPatch(shop.cellBounds(blue.column(),
                    blue.row())));
            int[] ourRed = red == null ? new int[3] : QaInv.mean(ours, cornerPatch(shop.cellBounds(red.column(),
                    red.row())));
            Rectangle empty = shop.cellBounds(VendorStock.COLUMNS - 1, VendorStock.ROWS - 1);
            int[] ourEmpty = QaInv.mean(ours, inner(empty.x, empty.y, empty.width));
            cellColour("'can use' (blue) cell, VendorBuyPanel.CAN_USE " + QaHud.rgb(VendorBuyPanel.CAN_USE)
                    + (blue == null ? "" : ", ours under " + blue.item().getName()), ourBlue, realBlue);
            cellColour("'cannot use' (red) cell, VendorBuyPanel.CANNOT_USE " + QaHud.rgb(VendorBuyPanel.CANNOT_USE)
                    + (red == null ? " (no red item in the stock)" : ", ours under " + red.item().getName()), ourRed, realRed);
            cellColour("empty cell (11,10), InventorySquare, mean inside 8 px of its edges", ourEmpty, realEmpty);
            int[] ourLine = QaInv.line(ours, empty.x, empty.y, empty.height);
            int[] realLine = QaInv.line(real, rx + QaVendor.LAST_CELL[0], ry + QaVendor.LAST_CELL[1], 53);
            cellColour("line between the empty cells (10,10) and (11,10), VendorBuyPanel.GRID_LINE "
                    + QaHud.rgb(VendorBuyPanel.GRID_LINE) + " (brightest pixel column within 3 px of the edge)", ourLine,
                    realLine);
            writeTabs(ours, real);
        }

        private void cellColour(String what, int[] ours, int[] real) {
            note("AC3 " + what + ": ours " + QaHud.rgb(ours) + ", real " + QaHud.rgb(real) + " -> within 20 per channel = "
                    + QaInv.close(ours, real, 20));
        }

        private static Rectangle patch(int x, int y, int column, int row) {
            return new Rectangle((int) Math.round(x + QaVendor.GRID[0] + column * QaVendor.CELL) + 4,
                    (int) Math.round(y + QaVendor.GRID[1] + row * QaVendor.CELL) + 4, 14, 14);
        }

        private static Rectangle cornerPatch(Rectangle cell) {
            return new Rectangle(cell.x + 4, cell.y + 4, 14, 14);
        }

        // The tabs' bodies (their tints): the mean of 10 x 6 px under the label of tab -1- and -2-.
        private void writeTabs(BufferedImage ours, BufferedImage real) {
            for (int tab = 0; tab < 2; tab++) {
                int x = QaVendor.TAB_1[0] + 4 + tab * 60;
                int[] o = QaInv.mean(ours, new Rectangle(frame.x + x, frame.y + 74, 10, 5));
                int[] r = QaInv.mean(real, new Rectangle(QaVendor.REAL_X + x, QaVendor.REAL_Y + 74, 10, 5));
                note("AC4 tab " + (tab == 0 ? "-1- (lit)" : "-2-") + " body colour (mean of 10 x 5 px at its bottom "
                        + "left): ours " + QaHud.rgb(o) + ", real " + QaHud.rgb(r) + " -> within 20 per channel = "
                        + QaInv.close(o, r, 20));
            }
        }

        private static Rectangle inner(int x, int y, int size) {
            return new Rectangle(x + 8, y + 8, size - 16, size - 16);
        }

        private Inventory.Placed firstStocked(boolean red) {
            for (Inventory.Placed placed : shop.getStock().getItems()) {
                if (shop.isRed(placed.item()) == red) {
                    return placed;
                }
            }
            return null;
        }

        // AC4: the art of each element.
        private void writeArt() {
            note("AC4 art: window VendorBuy 1055x1098 whole at 0.672 (game: the same piece, not stretched; ours was "
                    + "cut in three and its field stretched to 12 rows); header VendorHeaderGeneric 602x124 at 0.672 "
                    + "(game: the same, at the window's scale; ours was at 0.45); tabs TabLabelLeft/Middle/Right 31/27/31"
                    + "x42, tinted olive (game: the same grey pieces, tinted; ours were BuySellTabActive*, teal, one tab); "
                    + "grid cells InventorySquare 78x78 (game: the same pattern in the empty cells); bottom plate "
                    + "SearchLine 694x53 (game: the same; ours had none: the plate of VendorBuy only); info icon Info "
                    + "64x64 (game: the same); clear button ButtonClearText 27x27 (game: the same); close button "
                    + "ButtonCloseNormal (game: the same ring). Drawn, not pieces: the search box (a black field with a 1 "
                    + "px rim: SEARCH_FILL / SEARCH_RIM; no atlas piece found for the text field: cut_ui_piece.py --find "
                    + "'search|keyword|textinput|inputbox') and the cell backgrounds (CAN_USE, CANNOT_USE, GRID_LINE). "
                    + "The grid's thin rounded gold border: no piece found (12x5/12x6_InventoryBorder*, SelectionBorder* "
                    + "tried: wrong look), left out (AC6).");
        }

        // AC5: each text's size and colour on both pictures, read the same way.
        private void writeTexts(BufferedImage ours) {
            BufferedImage real = QaVendor.PICTURE.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC5 pictures missing  <-- WRONG");
                return;
            }
            String[] fonts = {"Dialog " + VendorBuyPanel.TITLE_SIZE + " px small capitals (GameFont), "
                    + QaHud.rgb(VendorBuyPanel.TITLE_TEXT), "Dialog " + VendorBuyPanel.LINE_SIZE + " px, "
                    + QaHud.rgb(VendorBuyPanel.LINE_TEXT), "Dialog " + VendorBuyPanel.TAB_TEXT_SIZE + " px, "
                    + QaHud.rgb(VendorBuyPanel.TAB_TEXT), "Dialog " + VendorBuyPanel.HIGHLIGHT_SIZE + " px, "
                    + QaHud.rgb(VendorBuyPanel.LINE_TEXT), "Dialog italic " + VendorBuyPanel.HINT_SIZE + " px, "
                    + QaHud.rgb(VendorBuyPanel.HINT_TEXT)};
            for (int i = 0; i < QaVendor.TEXTS.length; i++) {
                QaVendor.Text text = QaVendor.TEXTS[i];
                int[] o = new int[4];
                int[] r = new int[4];
                String ourText = QaVendor.measure(ours, text, frame.x, frame.y, o);
                String realText = QaVendor.measure(real, text, QaVendor.REAL_X, QaVendor.REAL_Y, r);
                double size = r[0] == 0 ? 999 : 100.0 * (o[0] - r[0]) / r[0];
                boolean colour = QaInv.close(new int[]{o[1], o[2], o[3]}, new int[]{r[1], r[2], r[3]}, 25);
                note(String.format(java.util.Locale.ROOT, "AC5 '%s': ours %s (%s); real %s (cap height of its first "
                                + "capital, or of the '1', read on the picture: bright pixels, sum > %d) -> size %+.1f %% "
                                + "(within 15 = %b), colour within 25 per channel = %b", text.label(), ourText, fonts[i],
                        realText, text.threshold(), size, Math.abs(size) <= 15, colour));
            }
        }

        private void writeDifferences() {
            for (int i = 0; i < DIFFERENCES.length; i++) {
                note("AC6 difference " + (i + 1) + ": " + DIFFERENCES[i]);
            }
        }
    }

    // AC6: what a player would notice, and what became of it.
    static final String[] DIFFERENCES = {
            "Window height: ours 788 px (VendorBuy cut in three, its field stretched to 12 rows) against the real "
                    + "715. Fixed: the piece drawn whole, VendorStock.ROWS 12 -> 11 (AC1 window line).",
            "Window scale: VendorSellPanel.PICTURE_SCALE 0.68 -> 0.672 (the real frame is 922 px at 2560 for the "
                    + "piece's 1029 visible columns), shared by the Sell window (AC2 line).",
            "Header: the vendor's name 'Tarkleigh' on a plaque at 0.45 of its size; the game writes 'Purchase' in "
                    + "small capitals on the plaque at the window's scale, its laurels reaching over the bar. Fixed: "
                    + "HEADER_SCALE 0.45 removed (the piece at PICTURE_SCALE), title VendorBuyPanel.TITLE (AC1 plaque, "
                    + "AC5 'Purchase').",
            "Tabs: one teal 'BuySellTab' tab right after the line; the game shows three olive tabs -1- -2- -3- from "
                    + "x 263. Fixed: TabLabel pieces tinted TAB_TINT / TAB_OFF_TINT, TAB_LEFT 404, TAB_PITCH 89 (AC1 "
                    + "tabs lines).",
            "'Select Items To Buy': 20 px tan rgb(176,150,104); the game's orange-gold, capitals 13 px. Fixed: "
                    + "LINE_SIZE 18, LINE_TEXT (AC5 line).",
            "Grid rows: 12 against the real 11. Fixed: VendorStock.ROWS 12 -> 11; the stock now placed top to bottom "
                    + "then left to right as in the real window, so its 24 items always fit (unit test VendorStock).",
            "Item cells: one coloured block per item hid the grid's lines; the game draws them cell by cell, the "
                    + "lines crossing the item. Fixed: VendorBuyPanel.draw fills each cell (AC3 colours).",
            "Grid lines: none drawn between the cells (InventorySquare edge-to-edge); the game's thin brown lines. "
                    + "Fixed: GRID_LINE backing, the squares 1 px apart (AC3 line colour).",
            "Bottom plate: only 'Highlight Items' in tan and an empty box with a bright rim; the game has the "
                    + "SearchLine plate, the Info icon, the orange label, a box with the italic hint 'Type keywords "
                    + "here...' and a clear button. Fixed: SearchLine, Info, ButtonClearText pieces, HINT (AC1 plate and "
                    + "search box, AC5 hint).",
            "Close button: left of the bar's right ornament (CLOSE_RIGHT 925); the game's over it, at x 656 from the "
                    + "window. Fixed: CLOSE_X 1008, CLOSE_Y 44 (AC1 close line).",
            "Grid's border: the game rings the grid with a thin rounded gold line. Not fixable: no atlas piece found "
                    + "for it (12x5_InventoryBorder*, 12x6_InventoryBorder*, SelectionBorder* tried, each a different "
                    + "look); a drawn line would stand in for a game piece.",
            "Price discs: the real picture shows two gold discs joined by a diamond over every item; they are probably "
                    + "the items' sockets (not checked on a frame; ours shows each item's sockets the same way). Left as "
                    + "is.",
            "Inventory / Cosmetics tabs, the party list and the Shop button of the real picture: left out (the "
                    + "project has none; spec 116 allowed differences).",
            "Font: the game's Fontin is not in the project. Not fixable: Java's Dialog stands in at the sizes that "
                    + "give the real capitals' heights (AC5).",
    };

    // AC7: a 2 x 3 body armour and an item of the last occupied row hovered, their tooltips logged.
    static class QaVendorBuyHover extends QaVendorBuyScript {
        @Override
        protected String name() {
            return "qa_vendor_buy_hover";
        }

        @Override
        protected void script() {
            openShop();
            then(1, () -> {
                Inventory.Placed armour = stockedKind(Item.Kind.BODY_ARMOUR);
                note("AC7 hovered first: " + (armour == null ? "no body armour  <-- WRONG" : armour.item().getName()
                        + " (" + armour.item().getWidth() + "x" + armour.item().getHeight() + ") at " + armour.column()
                        + "," + armour.row()));
                mouseOn(shop.itemBounds(armour != null ? armour : shop.getStock().getItems().get(0)));
            });
            then(4, () -> hovered(name(), "body armour"));
            then(1, () -> {
                Inventory.Placed last = lastRow();
                note("AC7 hovered second: " + last.item().getName() + " at " + last.column() + "," + last.row()
                        + ", its bottom row " + (last.row() + last.item().getHeight() - 1) + " (the last occupied row)");
                mouseOn(shop.itemBounds(last));
            });
            then(4, () -> hovered(name() + "_last", "item of the last occupied row"));
            then(2, () -> QaHud.writeCompare(name(), name(), QaVendor.PICTURE,
                    new int[][]{QaVendor.windowCrop(shop.frameBounds(), 1000, 740)}, "no video frame of a vendor item's "
                            + "tooltip with its price was found (searched: 'path of exile vendor purchase items window gold "
                            + "price', 'path of exile 3.25 gold vendor tarkleigh buy', 'poe 3.25 settlers gold vendors act 1 "
                            + "new player guide'; c-ctxMcPgTM sampled every 60 s: no vendor window); the right side is the "
                            + "Purchase window without a tooltip"));
            speed("qa_vendor_buy_hover: 300 updates, the Purchase window open, the last row's item's tooltip showing");
        }

        private Inventory.Placed lastRow() {
            Inventory.Placed last = shop.getStock().getItems().get(0);
            for (Inventory.Placed placed : shop.getStock().getItems()) {
                int bottom = placed.row() + placed.item().getHeight();
                if (bottom > last.row() + last.item().getHeight()) {
                    last = placed;
                }
            }
            return last;
        }

        private void hovered(String shot, String what) {
            Rectangle tip = ItemTooltip.getLastDrawn();
            Item item = shop.itemAt(game.getMouse().getX(), game.getMouse().getY());
            FrameCapture.request(shot);
            if (tip == null || item == null) {
                note("AC7 " + what + ": no tooltip (item " + item + ")  <-- WRONG");
                return;
            }
            int price = GoldPrices.priceOf(item);
            boolean inside = tip.x >= 0 && tip.y >= 0 && tip.x + tip.width <= 1920 && tip.y + tip.height <= 1080;
            note(String.format(java.util.Locale.ROOT, "AC7 %s %s: tooltip box w %d h %d; edges left %d, top %d, right %d, "
                            + "bottom %d (inside the 1920 x 1080 screen = %b); price line '%s' (GoldPrices %d gold), colour "
                            + "white as the other lines, coin picture drawn = false; real: UNVERIFIED (no frame found; "
                            + "reference F9, 'Price: 36 [coin]' style, unverified)", what, item.getName(), tip.width,
                    tip.height, tip.x, tip.y, tip.x + tip.width, tip.y + tip.height, inside, ItemTooltip.costLine(price),
                    price));
        }

        // The price line's colour, read on the shot once it is saved.
        @Override
        protected void speed(String label) {
            then(1, () -> {
                BufferedImage shot = QaHud.saved(name() + "_last");
                Rectangle tip = ItemTooltip.getLastDrawn();
                if (shot != null && tip != null) {
                    int[] colour = QaHud.brightest(shot, new Rectangle(tip.x + 4, tip.y + tip.height - 30, tip.width - 8,
                            26));
                    note("AC7 price line colour (brightest pixel of the tooltip's last 30 px, " + name() + "_last.png): "
                            + QaHud.rgb(colour) + "; real: UNVERIFIED");
                }
            });
            super.speed(label);
        }
    }

    // AC8, AC9: the Sell window with three items in the bag.
    static class QaVendorSellWindow extends VendorSellScript {
        @Override
        protected String name() {
            return "qa_vendor_sell_window";
        }

        @Override
        protected void script() {
            toTarkleigh();
            then(1, () -> {
                bag.add(new Item(ItemBase.RUSTED_SWORD));
                bag.add(make(ItemBase.IRON_HAT, Rarity.MAGIC, true));
                bag.add(make(ItemBase.PLATE_VEST, Rarity.RARE, true));
                note("bag of " + bag.getItems().size() + ": " + bagContents());
            });
            openSellWindow("AC8");
            then(5, () -> FrameCapture.request(name()));
            then(2, () -> {
                Rectangle frame = vendor.frameBounds();
                note("AC8 Sell window: UNVERIFIED (no 1080p frame of the PoE 1 Sell window found; reference F8): only "
                        + "the numbers it shares with the Purchase window are checked; its own boxes are logged for the "
                        + "record against the Purchase window's (same art family, same scale)");
                Rectangle whole = QaVendor.relative(frame, frame);
                note(QaVendor.compare("AC8", "window (visible frame: VendorSell's columns 12-1034, rows 12-1070) "
                        + "against the Purchase window's size (AC2)", whole, QaVendor.WINDOW));
                logged("upper plaque '" + vendor.getVendorPlaque() + "'", vendor.plaqueBounds(true), frame);
                logged("lower plaque '" + VendorSellPanel.YOUR_OFFER + "'", vendor.plaqueBounds(false), frame);
                logged("player's grid (12 x 5, lower field)", vendor.gridBounds(), frame);
                logged("Accept button", vendor.getAcceptButton().bounds(), frame);
                logged("close button", vendor.closeBounds(), frame);
                note(QaVendor.compare("AC8", "close button against the Purchase window's", QaVendor.relative(
                        vendor.closeBounds(), frame), QaVendor.CLOSE));
                double cell = VendorSellPanel.cellSize();
                note(String.format(java.util.Locale.ROOT, "AC8 cell (shared with the Purchase window, AC3): ours %.2f px, "
                        + "real %.1f px -> within 1 = %b; picture scale %.3f as the Purchase window", cell, QaVendor.CELL,
                        Math.abs(cell - QaVendor.CELL) <= 1, VendorSellPanel.PICTURE_SCALE));
            });
            then(2, () -> QaHud.writeCompare(name(), name(), QaVendor.PICTURE,
                    new int[][]{QaVendor.windowCrop(vendor.frameBounds(), 712, 740)}, "no frame of the PoE 1 Sell window "
                            + "was found; the right side is the real Purchase window, which shares its art and scale"));
        }

        private void logged(String what, Rectangle screen, Rectangle frame) {
            Rectangle box = QaVendor.relative(screen, frame);
            note("AC8 " + what + ": ours x " + box.x + " y " + box.y + " w " + box.width + " h " + box.height
                    + " (UNVERIFIED: no frame)");
        }
    }
}
