package scenarios;

import Engine.FrameCapture;
import Engine.ImageLoader;
import Exile.items.GoldPrices;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.Rarity;
import Exile.ui.InventoryPanel;
import Exile.ui.ItemTooltip;
import Exile.ui.NpcTalkPanel;
import Exile.ui.UiElement;
import Exile.ui.UiPanel;
import Exile.ui.VendorSellPanel;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Locale;
import scenarios.Spec080HudVsRealGame.QaHud;
import scenarios.Spec081InventoryPanelVsRealGame.QaInv;
import scenarios.Spec116VendorWindowsVsRealGame.QaVendor;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 117-vendor-sell-window-look:
// Give the vendor sell window the header and grid border of the real game.
public final class Spec117VendorSellWindowLook {
    private Spec117VendorSellWindowLook() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_vendor_sell_look", QaVendorSellLook::new);
        registry.register("qa_vendor_price_line", QaVendorPriceLine::new);
    }

    // The video searches made for the reference frames (reference 117).
    static final String[] QUERIES = {"path of exile sell items to vendor window 1080p",
            "path of exile how to sell items vendor beginner guide", "path of exile vendor item tooltip price gold",
            "poe 3.25 settlers gold vendor buying items cost gold",
            "path of exile 1 new player guide buying from vendors gold 3.25",
            "path of exile act 1 Tarkleigh sell vendor recipe"};

    // The real Sell window: YouTube CmH2xLSFf9w ("Vendor Recipes That Matter in Act 1 (PoE Beginner
    // Guide)", native 1080p, the current game: gold in the inventory) at 0:30, Nessa's empty Sell
    // window. Boxes read by eye on 4x and 6x crops of the still, +-2 px.
    static final class RealSell {
        static final QaHud.Real FRAME = new QaHud.Real("YouTube CmH2xLSFf9w at 0:30 (native 1080p; still "
                + "0-180-10/f004): Nessa's Sell window, current game (gold shown)", null, "CmH2xLSFf9w", "0-180-10/f004.png");
        static final String SOURCE = "YouTube CmH2xLSFf9w at 0:30 (still 0-180-10/f004.png); also tlYXcrKsvSQ at 0:28 "
                + "(still 0-62-4/f008.png, an older look with a coin medallion over the plaque) says 'Sell'";
        // The visible frame's top-left corner and the window's width on the still (8x crop).
        static final int X = 283;
        static final int Y = 178;
        static final int WIDTH = 687;
        // The header plaque (its pillars and cap included, laurels left out; 8x crops of its two
        // ends) and the area of the word's letters.
        static final int[] PLAQUE = {504, 170, 247, 47};
        static final Rectangle TEXT_AREA = new Rectangle(560, 182, 140, 30);
    }

    // The upper field, the two plaque slots and the plate of VendorSell.png, scanned on the art.
    static final class ArtScan {
        // A field pixel: near-black (sum of the channels at most this).
        static final int DARK = 30;
        // A field's thin line: brighter than LINE; the dark gap outside it: at most DARK.
        static final int LINE = 60;
        // A plaque slot's gold rim: brighter than RIM; the gap outside it darker than GAP.
        static final int RIM = 100;
        static final int GAP = 60;

        private ArtScan() {
        }

        static int sum(BufferedImage art, int x, int y) {
            int rgb = art.getRGB(x, y);
            return (rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255);
        }

        // From a seed inside a near-black box, the last near-black pixel in a direction.
        static int dark(BufferedImage art, int x, int y, int dx, int dy) {
            while (inside(art, x + dx, y + dy) && sum(art, x + dx, y + dy) <= DARK) {
                x += dx;
                y += dy;
            }
            return dx != 0 ? x : y;
        }

        // From a seed inside a box, the outer edge of its rim (or line) in a direction: past the
        // first pixel brighter than rim, the last one before the gap (darker than gap).
        static int rim(BufferedImage art, int x, int y, int dx, int dy, int rim, int gap) {
            boolean seen = false;
            while (inside(art, x + dx, y + dy)) {
                int next = sum(art, x + dx, y + dy);
                if (seen && next < gap) {
                    break;
                }
                seen |= next > rim;
                x += dx;
                y += dy;
            }
            return dx != 0 ? x : y;
        }

        static boolean inside(BufferedImage art, int x, int y) {
            return x >= 0 && y >= 0 && x < art.getWidth() && y < art.getHeight();
        }

        // {left, top, right, bottom}: right and bottom are the last pixel + 1, as the constants.
        // Left and right are read along row y, top and bottom along column columnX.
        static int[] darkBox(BufferedImage art, int x, int columnX, int y) {
            return new int[]{dark(art, x, y, -1, 0), dark(art, columnX, y, 0, -1), dark(art, x, y, 1, 0) + 1,
                    dark(art, columnX, y, 0, 1) + 1};
        }

        static int[] rimBox(BufferedImage art, int x, int columnX, int y, int rim, int gap) {
            return new int[]{rim(art, x, y, -1, 0, rim, gap), rim(art, columnX, y, 0, -1, rim, gap),
                    rim(art, x, y, 1, 0, rim, gap) + 1, rim(art, columnX, y, 0, 1, rim, gap) + 1};
        }

        // The sums along a line, for the record: "x: sum" from a to b.
        static String profile(BufferedImage art, int fixed, int from, int to, boolean horizontal) {
            StringBuilder text = new StringBuilder();
            for (int i = from; i <= to; i++) {
                text.append(i == from ? "" : " ").append(i).append(':')
                        .append(horizontal ? sum(art, i, fixed) : sum(art, fixed, i));
            }
            return text.toString();
        }
    }

    // The constants spec 117 moved, with their old values (AC3).
    static final String[][] MOVED = {{"FIELD_LEFT", "45"}, {"FIELD_RIGHT", "1001"}, {"PLAQUE_RIGHT", "690"},
            {"PLATE_LEFT", "75"}, {"PLATE_TOP", "1000"}, {"PLATE_BOTTOM", "1062"}};

    // A private int constant of VendorSellPanel (the boxes of its picture, read for the record).
    static int constant(String name) {
        try {
            java.lang.reflect.Field field = VendorSellPanel.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.getInt(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("VendorSellPanel." + name, e);
        }
    }

    // AC1-AC5, AC9, AC10: the Sell window with three items in the bag.
    static class QaVendorSellLook extends VendorSellScript {
        private final java.util.List<Double> sample = new java.util.ArrayList<>();
        private Rectangle frame;

        @Override
        protected String name() {
            return "qa_vendor_sell_look";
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
            openSellWindow("AC10 opening");
            then(5, () -> {
                frame = vendor.frameBounds();
                FrameCapture.request(name());
            });
            then(2, () -> {
                BufferedImage shot = QaHud.saved(name());
                if (shot != null) {
                    int[] crop = cropOf(frame);
                    FrameCapture.save(name() + "_crop", shot.getSubimage(crop[0], crop[1], crop[2], crop[3]));
                }
                writeHeader(shot);
                writeFields();
                writeBorder(shot);
                writeCell();
            });
            then(2, () -> QaHud.writeCompare(name(), name(), RealSell.FRAME, new int[][]{cropOf(frame)}, null));
            then(1, () -> {
                note(String.format(Locale.ROOT, "AC10 opening: %d frames from the click on \"Sell Items\" to 30 updates "
                        + "after the window opened, slowest %.2f ms (under 50 = %b)", openFrames.size(),
                        slowest(openFrames), slowest(openFrames) < 50));
                sample.clear();
                gathering = sample;
            });
            thenWhen(() -> sample.size() >= 301, 1, () -> {
                gathering = null;
                java.util.List<Double> frames = sample.subList(1, 301);
                note(frameTimeSummary("AC10 qa_vendor_sell_look: 300 updates, the Sell window open", frames));
                note(frameLimits("AC10 qa_vendor_sell_look: 300 updates, the Sell window open", frames));
            });
        }

        // The window and a margin on our shot, the real window's corner for the right side.
        private static int[] cropOf(Rectangle frame) {
            int ox = Math.max(0, frame.x - 10);
            int oy = Math.max(0, frame.y - 10);
            return new int[]{ox, oy, 712, 740, RealSell.X - (frame.x - ox), RealSell.Y - (frame.y - oy), 0, 0};
        }

        // AC1, AC2: what the top bar holds, the plaque's box and word.
        private void writeHeader(BufferedImage shot) {
            Rectangle bar = vendor.barBounds();
            java.util.LinkedHashSet<String> widgets = new java.util.LinkedHashSet<>();
            int tabs = 0;
            for (int y = bar.y; y < bar.y + bar.height; y += 4) {
                for (int x = bar.x; x < bar.x + bar.width; x += 4) {
                    UiElement hit = vendor.hit(x, y);
                    String what = hit == null ? "nothing" : hit == vendor ? "the window (art)" : hit.describe();
                    if (widgets.add(what) && hit instanceof VendorSellPanel.Tab) {
                        tabs++;
                    }
                }
            }
            Rectangle plaque = vendor.headerBounds();
            Rectangle close = vendor.closeBounds();
            // Bright letters (the old vendor's name was gold, sum above 450) on the bar away from
            // the header piece (VendorHeaderGeneric, 602 columns at the window's scale, laurels
            // included) and the close button.
            int bright = 0;
            int pieceWidth = scaled(602);
            Rectangle piece = new Rectangle(plaque.x + plaque.width / 2 - pieceWidth / 2 - 2, bar.y - 20, pieceWidth + 4,
                    bar.height + 40);
            if (shot != null) {
                for (int y = bar.y; y < bar.y + bar.height; y++) {
                    for (int x = bar.x; x < bar.x + bar.width; x++) {
                        int rgb = shot.getRGB(x, y);
                        int sum = (rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255);
                        if (sum > 450 && !piece.contains(x, y) && !close.contains(x, y)) {
                            bright++;
                        }
                    }
                }
            }
            note("AC1 top bar (x " + bar.x + " y " + bar.y + " w " + bar.width + " h " + bar.height + "), what a point of it "
                    + "hits every 4 px: " + widgets + "; tabs " + tabs + " (count of tabs = 0: " + (tabs == 0) + ")");
            note("AC1 vendor's name drawn = " + (bright > 20) + " (" + vendor.getVendorName() + "; " + bright
                    + " bright pixels, sum > 450, on the bar outside the header piece and the close button)");
            Rectangle relative = QaVendor.relative(plaque, frame);
            note(QaVendor.compare("AC1", "header plaque against the Purchase window's (Spec116 QaVendor.PLAQUE)", relative,
                    QaVendor.PLAQUE).replace("see AC6", "spec 117 AC1"));
            int windowMiddle = frame.x + frame.width / 2;
            int plaqueMiddle = plaque.x + plaque.width / 2;
            note(String.format(Locale.ROOT, "AC1 plaque centre x %d, window (visible frame) centre x %d: %+d px (within 10 = "
                    + "%b); real: plaque centre %d, window centre %d (%+d px)", plaqueMiddle, windowMiddle,
                    plaqueMiddle - windowMiddle, Math.abs(plaqueMiddle - windowMiddle) <= 10,
                    RealSell.PLAQUE[0] + RealSell.PLAQUE[2] / 2, RealSell.X + RealSell.WIDTH / 2,
                    RealSell.PLAQUE[0] + RealSell.PLAQUE[2] / 2 - (RealSell.X + RealSell.WIDTH / 2)));
            note(QaVendor.compare("AC1", "header plaque against the real Sell window's (" + RealSell.SOURCE + ")",
                    relative, new int[]{RealSell.PLAQUE[0] - RealSell.X, RealSell.PLAQUE[1] - RealSell.Y,
                            RealSell.PLAQUE[2], RealSell.PLAQUE[3]}).replace("see AC6", "spec 117 AC1"));
            BufferedImage real = RealSell.FRAME.load(System.getProperty("capture.dir"));
            // The letters inside the plaque's inner panel (its pillars and rims left out).
            Rectangle inner = new Rectangle(plaque.x + 30, plaque.y + 8, plaque.width - 60, plaque.height - 16);
            Rectangle ourText = shot == null ? null : QaInv.bright(shot, inner, 450);
            Rectangle realText = real == null ? null : QaInv.bright(real, RealSell.TEXT_AREA, 450);
            note("AC1 header text '" + VendorSellPanel.TITLE + "' (the frame's text: 'SELL' in small capitals, read on "
                    + RealSell.SOURCE + "); ours letters " + box(ourText) + " colour "
                    + QaHud.rgb(QaHud.brightest(shot, ourText == null ? inner : ourText)) + ", real letters " + box(realText)
                    + " colour " + QaHud.rgb(QaHud.brightest(real, realText == null ? RealSell.TEXT_AREA : realText)));
            note("AC2 header frame: " + RealSell.SOURCE + "; text used 'Sell' (verified on the frame, not the guess)");
            note("AC2 the real window also shows (out of this spec's scope, for the backlog): the upper plaque reads "
                    + "\"Nessa's Offer\" and the lower \"Your Offer\" (ours: \"Items to Sell\" over the upper field, "
                    + "\"Vendor's Offer\" over the lower); both fields are 12 x 5 grids; an empty offer grid shows \"Place "
                    + "your items here to offer them to the vendor\" (CmH2xLSFf9w at 1:10); Accept and Cancel on the plates");
        }

        private static String box(Rectangle box) {
            return box == null ? "not found" : "x " + box.x + " y " + box.y + " w " + box.width + " h " + box.height;
        }

        // AC3: the fields, the plaque slots and the plate scanned on VendorSell.png against the
        // panel's constants.
        private void writeFields() {
            BufferedImage art = ImageLoader.load("poe/ui/npc/VendorSell.png");
            note("AC3 scan of VendorSell.png (" + art.getWidth() + " x " + art.getHeight() + "): a field or the plate is the "
                    + "near-black run (sum of channels <= " + ArtScan.DARK + ") from a seed inside it along its row (y 330, "
                    + "790, 1031) and a column clear of the plaques (x 200, 192); a plaque slot is the run from a seed inside it out to the outer edge of its gold rim (past a "
                    + "pixel brighter than " + ArtScan.RIM + ", up to the gap darker than " + ArtScan.GAP + "); right and "
                    + "bottom are the last pixel + 1");
            int line = ArtScan.LINE;
            int dark = ArtScan.DARK + 1;
            compare("upper field (near-black)", ArtScan.darkBox(art, 524, 200, 330),
                    new String[]{"FIELD_LEFT", "UPPER_TOP", "FIELD_RIGHT", "UPPER_BOTTOM"});
            compare("upper field out to its thin grey line, for the record", ArtScan.rimBox(art, 524, 200, 330, line,
                    dark), null);
            compare("lower field (near-black)", ArtScan.darkBox(art, 524, 200, 790),
                    new String[]{"FIELD_LEFT", "LOWER_TOP", "FIELD_RIGHT", "LOWER_BOTTOM"});
            compare("lower field out to its thin grey line, for the record", ArtScan.rimBox(art, 524, 200, 790, line,
                    dark), null);
            compare("upper plaque slot (out to its gold rim)", ArtScan.rimBox(art, 524, 524, 108, ArtScan.RIM, ArtScan.GAP),
                    new String[]{"PLAQUE_LEFT", "UPPER_PLAQUE_TOP", "PLAQUE_RIGHT", "UPPER_PLAQUE_BOTTOM"});
            compare("lower plaque slot (out to its gold rim)", ArtScan.rimBox(art, 524, 524, 565, ArtScan.RIM, ArtScan.GAP),
                    new String[]{"PLAQUE_LEFT", "LOWER_PLAQUE_TOP", "PLAQUE_RIGHT", "LOWER_PLAQUE_BOTTOM"});
            compare("left plate (near-black)", ArtScan.darkBox(art, 192, 192, 1031),
                    new String[]{"PLATE_LEFT", "PLATE_TOP", "PLATE_RIGHT", "PLATE_BOTTOM"});
            compare("left plate out to its rim, for the record", ArtScan.rimBox(art, 192, 192, 1031, line, dark), null);
            for (String[] moved : MOVED) {
                note("AC3 constant moved (more than 2 atlas px from the scan): VendorSellPanel." + moved[0] + " " + moved[1]
                        + " -> " + constant(moved[0]));
            }
            note("AC3 profiles (sums of the channels), for the record: row 330 at the fields' left edge "
                    + ArtScan.profile(art, 330, 38, 52, true) + " | right edge " + ArtScan.profile(art, 330, 994, 1008, true));
            note("AC3 profiles: column 200 at the upper field's top " + ArtScan.profile(art, 200, 128, 145, false)
                    + " | bottom " + ArtScan.profile(art, 200, 528, 545, false) + " | lower field's top "
                    + ArtScan.profile(art, 200, 586, 600, false) + " | bottom " + ArtScan.profile(art, 200, 984, 998, false));
            note("AC3 profiles: row 108 at the upper plaque's left rim " + ArtScan.profile(art, 108, 345, 365, true)
                    + " | right rim " + ArtScan.profile(art, 108, 680, 700, true) + " | column 524 at its top "
                    + ArtScan.profile(art, 524, 75, 92, false) + " | bottom " + ArtScan.profile(art, 524, 125, 142, false));
            note("AC3 profiles: the left plate, row 1031 " + ArtScan.profile(art, 1031, 66, 90, true) + " | "
                    + ArtScan.profile(art, 1031, 300, 318, true) + " | column 192 " + ArtScan.profile(art, 192, 994, 1008, false)
                    + " | " + ArtScan.profile(art, 192, 1052, 1068, false));
        }

        // A scanned box against the panel's constants (names null: logged only).
        private void compare(String what, int[] scanned, String[] names) {
            if (names == null) {
                note("AC3 " + what + " (atlas px): left " + scanned[0] + ", top " + scanned[1] + ", right " + scanned[2]
                        + ", bottom " + scanned[3]);
                return;
            }
            StringBuilder text = new StringBuilder();
            int worst = 0;
            for (int i = 0; i < 4; i++) {
                int value = constant(names[i]);
                worst = Math.max(worst, Math.abs(value - scanned[i]));
                text.append(i == 0 ? "" : ", ").append(names[i]).append(' ').append(value).append(" / scanned ")
                        .append(scanned[i]);
            }
            note("AC3 " + what + " (atlas px): " + text + " -> largest difference " + worst + " (at most 2 = "
                    + (worst <= 2) + ")");
        }

        // AC4: the 12x5_InventoryBorder pieces around the grid, at the bag's scale (the cells are
        // the bag's), placed as InventoryPanel places them: where they would go against the field.
        private void writeBorder(BufferedImage shot) {
            double s = InventoryPanel.INVENTORY_SCALE;
            Rectangle grid = vendor.gridBounds();
            int fieldLeft = vendor.getLeft() + scaled(constant("FIELD_LEFT"));
            int fieldRight = vendor.getLeft() + scaled(constant("FIELD_RIGHT"));
            // The player's grid lies in the lower field since spec 118.
            int fieldTop = vendor.getTop() + scaled(constant("LOWER_TOP"));
            int fieldBottom = vendor.getTop() + scaled(constant("LOWER_BOTTOM"));
            int plaqueBottom = vendor.getTop() + scaled(constant("LOWER_PLAQUE_BOTTOM"));
            Rectangle top = new Rectangle(grid.x, grid.y - (int) Math.round(14 * s), (int) Math.round(936 * s),
                    (int) Math.round(15 * s));
            Rectangle left = new Rectangle(grid.x - (int) Math.round(16 * s), top.y, (int) Math.round(17 * s),
                    (int) Math.round(420 * s));
            Rectangle right = new Rectangle(grid.x + grid.width, top.y, left.width, left.height);
            Rectangle bottom = new Rectangle(grid.x, grid.y + grid.height, top.width, top.height);
            note("AC4 grid border: 12x5_InventoryBorderTop/Bottom/Left/Right NOT USED. At the bag's scale ("
                    + String.format(Locale.ROOT, "%.4f", s) + ", the cells are the bag's) and placed as InventoryPanel "
                    + "places them, flush with the cells, they would take: top " + box(top) + ", bottom " + box(bottom)
                    + ", left " + box(left) + ", right " + box(right));
            note("AC4 why not: the grid fills the lower field (field x " + fieldLeft + "-" + fieldRight + ", y " + fieldTop
                    + "-" + fieldBottom + "; grid " + box(grid) + "): the top piece would reach " + (fieldTop - top.y)
                    + " px above the field, over the plaque strip (its slot ends at y " + plaqueBottom + "), the bottom one "
                    + (bottom.y + bottom.height - fieldBottom) + " px below it, the sides " + (fieldLeft - left.x) + " and "
                    + (right.x + right.width - fieldRight) + " px over the frame; and the real Sell window (" + RealSell.SOURCE
                    + ") rings its grid with a 1 px grey line and a dark gap, not the pieces' 10 px stone band (crops "
                    + "real_grid_bottomright_6x.png, border_top_left_end_16x.png in the scratch folder). That line is "
                    + "VendorSell's own (the field's thin grey line, AC3 profiles: columns 46-49 and 998-1000); our grid "
                    + "of the bag's cells is " + grid.width + " px for a near-black inside of " + (fieldRight - fieldLeft)
                    + " px, so its outer cells sit on that line. The grid stays as it was.");
            note("AC4 cells: first (0,0) " + box(cell(0, 0)) + ", last (11,4) " + box(cell(VendorSellPanel.COLUMNS - 1,
                    VendorSellPanel.ROWS - 1)));
        }

        private Rectangle cell(int column, int row) {
            java.awt.Point centre = vendor.cellCentre(column, row);
            int size = (int) Math.round(VendorSellPanel.cellSize());
            return new Rectangle(centre.x - size / 2, centre.y - size / 2, size, size);
        }

        // AC5: the Sell grid's cell against the real vendor's.
        private void writeCell() {
            Rectangle grid = vendor.gridBounds();
            double cell = VendorSellPanel.cellSize();
            note(String.format(Locale.ROOT, "AC5 Sell grid cell: ours %.2f px (grid %d x %d px for %d x %d cells), real "
                            + "vendor %.1f px (spec 116 reference F4) -> %+.2f px (within 1 = %b)", cell, grid.width,
                    grid.height, VendorSellPanel.COLUMNS, VendorSellPanel.ROWS, QaVendor.CELL, cell - QaVendor.CELL,
                    Math.abs(cell - QaVendor.CELL) <= 1));
        }

        private static int scaled(int pictureLength) {
            return (int) Math.round(pictureLength * VendorSellPanel.PICTURE_SCALE);
        }
    }

    // AC6, AC7, AC10: Tarkleigh's Purchase window, the mouse on a 2 x 3 item, 300 updates.
    static class QaVendorPriceLine extends Spec116VendorWindowsVsRealGame.QaVendorBuyScript {
        private int picturesAtOpening;
        private int picturesAtSample;

        @Override
        protected String name() {
            return "qa_vendor_price_line";
        }

        @Override
        protected void script() {
            toTarkleigh();
            then(1, () -> player.setGold(500));
            openCounted();
            then(5, () -> {
                frame = shop.frameBounds();
                Inventory.Placed armour = stockedKind(Item.Kind.BODY_ARMOUR);
                note("AC6 hovered: " + (armour == null ? "no body armour  <-- WRONG" : armour.item().getName() + " ("
                        + armour.item().getWidth() + "x" + armour.item().getHeight() + ") at " + armour.column() + ","
                        + armour.row()));
                mouseOn(shop.itemBounds(armour != null ? armour : shop.getStock().getItems().get(0)));
            });
            then(4, () -> FrameCapture.request(name()));
            then(2, this::writePriceLine);
            then(1, () -> picturesAtSample = UiPanel.getPicturesMade());
            speed("qa_vendor_price_line: 300 updates, the Purchase window open, a 2x3 item's tooltip showing");
            then(1, () -> {
                int made = UiPanel.getPicturesMade();
                note("AC7 backing picture made " + (made - picturesAtOpening) + " time(s) from the click on \"Purchase "
                        + "Items\" to the end of the 300 updates (nothing bought: the stock never changed; must be 1), " + (made - picturesAtSample) + " during the 300 updates themselves "
                        + "(UiPanel.getPicturesMade, which VendorBuyPanel.buildBackings counts; nothing else on the screen "
                        + "makes a kit picture then)");
                note("AC7 the 116 grid colours: see qa_vendor_buy_window's notes.txt, the AC3 lines (unchanged within 5 "
                        + "per channel)");
            });
        }

        // Tarkleigh's list, then "Purchase Items": the kit's picture count taken as it is pressed
        // (the list's own pictures are made before).
        private void openCounted() {
            then(5, () -> pointAtNpc(npc(TARKLEIGH)));
            click();
            thenWhen(() -> zone.getTalkPanel().getList() != null, 5, () ->
                    note("Tarkleigh's list open, rows: " + options()));
            then(1, () -> {
                shop = zone.getBuyPanel();
                NpcTalkPanel.MenuRow row = zone.getTalkPanel().getList().row("Purchase Items");
                java.awt.Point at = centre(row.bounds());
                game.getMouse().placeAt(at.x, at.y);
                buyOpenFrames.clear();
                gathering = buyOpenFrames;
                picturesAtOpening = UiPanel.getPicturesMade();
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> shop.isOpen(), 30, () -> {
                note("purchase window open = " + shop.isOpen() + " (vendor " + shop.getVendorName() + "), "
                        + shop.getStock().getItems().size() + " items in stock");
                game.getMouse().placeAt(1100, 300);
            });
            then(1, () -> {
                gathering = null;
                note(String.format(Locale.ROOT, "AC10 opening: %d frames from the click on \"Purchase Items\" to 30 "
                                + "updates after the window opened, slowest %.2f ms (under 50 = %b)", buyOpenFrames.size(),
                        slowest(buyOpenFrames), slowest(buyOpenFrames) < 50));
            });
        }

        // AC6: the tooltip's last line on the shot.
        private void writePriceLine() {
            Rectangle tip = ItemTooltip.getLastDrawn();
            Item item = shop.itemAt(game.getMouse().getX(), game.getMouse().getY());
            BufferedImage shot = QaHud.saved(name());
            if (tip == null || item == null || shot == null) {
                note("AC6 no tooltip (item " + item + ", shot " + (shot != null) + ")  <-- WRONG");
                return;
            }
            int price = GoldPrices.priceOf(item);
            int[] colour = QaHud.brightest(shot, new Rectangle(tip.x + 4, tip.y + tip.height - 30, tip.width - 8, 26));
            note("AC6 tooltip of " + item.getName() + ": box " + "x " + tip.x + " y " + tip.y + " w " + tip.width + " h "
                    + tip.height + "; last line '" + ItemTooltip.costLine(price) + "' (GoldPrices " + price + " gold), "
                    + "colour " + QaHud.rgb(colour) + " (brightest pixel of the tooltip's last 30 px), coin piece drawn = "
                    + "false (none: the line is text only)");
            note("AC6 price line: UNVERIFIED, no frame found (no frame of a vendor's stocked item with its tooltip in the "
                    + "videos tried; queries: " + String.join(" | ", QUERIES) + "; frames looked at: CmH2xLSFf9w 0:00-2:50 "
                    + "every 10 s (Nessa's Sell window and talk list, no Purchase tooltip), tlYXcrKsvSQ 0:00-0:56 every 4 s "
                    + "(Sell window, pre-gold game)); the line is left as it was");
        }
    }
}
