package scenarios;

import Engine.FrameCapture;
import Engine.ImageLoader;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.Rarity;
import Exile.ui.UiButton;
import Exile.ui.VendorSellPanel;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import scenarios.Spec080HudVsRealGame.QaHud;
import scenarios.Spec081InventoryPanelVsRealGame.QaInv;
import scenarios.Spec117VendorSellWindowLook.ArtScan;
import scenarios.Spec117VendorSellWindowLook.RealSell;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenario of spec 118-vendor-sell-window-offers:
// Lay out the vendor sell window like the real one: vendor's offer on top, your offer below, Cancel button.
public final class Spec118VendorSellWindowOffers {
    private Spec118VendorSellWindowOffers() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_vendor_sell_offers", QaVendorSellOffers::new);
    }

    // The real empty Sell window with the hint: YouTube CmH2xLSFf9w at 1:10 (native 1080p).
    static final QaHud.Real HINT_FRAME = new QaHud.Real("YouTube CmH2xLSFf9w at 1:10 (native 1080p; still "
            + "0-180-10/f008): Nessa's empty Sell window, \"Nessa's Offer\" over the upper grid, \"Your Offer\" over the "
            + "lower one with the hint, Accept (grey) and Cancel (orange)", null, "CmH2xLSFf9w", "0-180-10/f008.png");

    // Boxes of the real words on f008.png (read by eye on 2x, 4x and 8x crops, +-2 px; the
    // measures inside them are the scenario's): each holds its word's letters and dark plate only.
    static final class RealWords {
        static final Rectangle VENDOR_PLAQUE = new Rectangle(555, 232, 150, 22);
        static final Rectangle PLAYER_PLAQUE = new Rectangle(565, 541, 130, 22);
        static final Rectangle ACCEPT = new Rectangle(360, 856, 100, 24);
        static final Rectangle CANCEL = new Rectangle(800, 856, 100, 24);
        static final Rectangle HINT = new Rectangle(390, 692, 480, 26);
        // The real window's centre x and its lower field (reference F3).
        static final int WINDOW_CENTRE_X = 626;
        static final int LOWER_FIELD_TOP = 572;
        static final int LOWER_FIELD_BOTTOM = 838;

        private RealWords() {
        }
    }

    // A word's colour: the mean of the brightest share of its letter pixels (by the sum of the
    // channels; a letter pixel is at least half as bright as the box's brightest), steadier than
    // the single brightest pixel and the same measure on both pictures.
    static int[] topMean(BufferedImage image, Rectangle box, double share) {
        int[] top = QaHud.brightest(image, box);
        int threshold = (top[0] + top[1] + top[2]) / 2;
        List<Integer> pixels = new ArrayList<>();
        for (int y = Math.max(0, box.y); y < Math.min(image.getHeight(), box.y + box.height); y++) {
            for (int x = Math.max(0, box.x); x < Math.min(image.getWidth(), box.x + box.width); x++) {
                if (sum(image.getRGB(x, y)) >= threshold) {
                    pixels.add(image.getRGB(x, y));
                }
            }
        }
        pixels.sort((a, b) -> Integer.compare(sum(b), sum(a)));
        int count = Math.max(1, (int) Math.round(pixels.size() * share));
        long r = 0;
        long g = 0;
        long b = 0;
        for (int i = 0; i < count && i < pixels.size(); i++) {
            int rgb = pixels.get(i);
            r += rgb >> 16 & 255;
            g += rgb >> 8 & 255;
            b += rgb & 255;
        }
        return new int[]{(int) Math.round((double) r / count), (int) Math.round((double) g / count),
                (int) Math.round((double) b / count)};
    }

    static int sum(int rgb) {
        return (rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255);
    }

    // The box of a word's letters: the pixels at least 60 % as bright as the brightest of the box.
    static Rectangle letters(BufferedImage image, Rectangle box) {
        int[] top = QaHud.brightest(image, box);
        int threshold = Math.max(150, (int) Math.round(0.6 * (top[0] + top[1] + top[2])));
        return QaInv.bright(image, box, threshold);
    }

    static int bright(BufferedImage image, Rectangle box, int threshold) {
        int count = 0;
        for (int y = Math.max(0, box.y); y < Math.min(image.getHeight(), box.y + box.height); y++) {
            for (int x = Math.max(0, box.x); x < Math.min(image.getWidth(), box.x + box.width); x++) {
                if (sum(image.getRGB(x, y)) > threshold) {
                    count++;
                }
            }
        }
        return count;
    }

    static boolean within(int[] a, int[] b, int limit) {
        return Math.abs(a[0] - b[0]) <= limit && Math.abs(a[1] - b[1]) <= limit && Math.abs(a[2] - b[2]) <= limit;
    }

    static String box(Rectangle box) {
        return box == null ? "not found" : "x " + box.x + " y " + box.y + " w " + box.width + " h " + box.height;
    }

    static int[] rgbAt(BufferedImage image, int x, int y) {
        int rgb = image.getRGB(x, y);
        return new int[]{rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255};
    }

    // AC1-AC10: the Sell window empty, with one, two and three items, Cancel, Accept, 300 updates.
    static class QaVendorSellOffers extends VendorSellScript {
        private final List<Double> sample = new ArrayList<>();
        private Rectangle frame;
        private Item sword;
        private Item hat;
        private Item vest;
        private int bagBefore;
        private int brightHintEmpty;
        private Rectangle hintBox;

        @Override
        protected String name() {
            return "qa_vendor_sell_offers";
        }

        @Override
        protected void script() {
            toTarkleigh();
            then(1, () -> {
                sword = new Item(ItemBase.RUSTED_SWORD);
                hat = make(ItemBase.IRON_HAT, Rarity.MAGIC, true);
                vest = make(ItemBase.PLATE_VEST, Rarity.RARE, true);
                bag.add(sword);
                bag.add(hat);
                bag.add(vest);
                note("bag of " + bag.getItems().size() + ": " + bagContents());
            });
            openSellWindow("AC10 opening");
            then(5, () -> {
                frame = vendor.frameBounds();
                FrameCapture.request(name());
            });
            then(2, this::writeEmpty);
            offerThree();
            then(1, () -> FrameCapture.request(name() + "_items"));
            then(2, this::writeOffered);
            clickOn(() -> centre(vendor.getCancelButton().bounds()));
            then(1, this::writeCancelled);
            reofferAndAccept();
        }

        // Two items by click (pick up in the bag, put down on the grid), one by Ctrl + click;
        // a shot after the first (AC5) and after the second (AC9).
        private void offerThree() {
            then(1, () -> bagBefore = bag.getItems().size());
            clickOn(() -> inBag(sword));
            clickOn(() -> onGrid(sword, 0, 0));
            then(1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                FrameCapture.request(name() + "_one");
            });
            then(2, this::writeHintGone);
            clickOn(() -> inBag(hat));
            clickOn(() -> onGrid(hat, 2, 0));
            then(1, () -> {
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                FrameCapture.request(name() + "_two");
            });
            then(2, () -> note("AC9 two items offered: " + vendor.getOffered().getItems().size() + ", offer "
                    + vendor.describeOffer()));
            then(1, () -> game.getGamePad().press(KeyEvent.VK_CONTROL));
            clickOn(() -> inBag(vest));
            then(1, () -> {
                game.getGamePad().release(KeyEvent.VK_CONTROL);
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
        }

        // After Cancel: the three again by Ctrl + click, 300 updates with the mouse on a free cell
        // (AC10), then Accept (AC4), the compare image (AC9).
        private void reofferAndAccept() {
            then(1, () -> game.getGamePad().press(KeyEvent.VK_CONTROL));
            clickOn(() -> inBag(sword));
            clickOn(() -> inBag(hat));
            clickOn(() -> inBag(vest));
            then(1, () -> {
                game.getGamePad().release(KeyEvent.VK_CONTROL);
                note("AC10 offered again by Ctrl + click: " + vendor.getOffered().getItems().size() + " items, offer "
                        + vendor.describeOffer());
                Point free = vendor.cellCentre(VendorSellPanel.COLUMNS - 1, VendorSellPanel.ROWS - 1);
                game.getMouse().placeAt(free.x, free.y);
            });
            then(1, () -> {
                note(String.format(Locale.ROOT, "AC10 opening: %d frames from the click on \"Sell Items\" to 30 updates "
                        + "after the window opened, slowest %.2f ms (under 50 = %b)", openFrames.size(),
                        slowest(openFrames), slowest(openFrames) < 50));
                sample.clear();
                gathering = sample;
            });
            thenWhen(() -> sample.size() >= 301, 1, () -> {
                gathering = null;
                List<Double> frames = sample.subList(1, 301);
                String label = "AC10 qa_vendor_sell_offers: 300 updates, the Sell window open, 3 items offered, the "
                        + "mouse on the free cell (11,4)";
                note(frameTimeSummary(label, frames));
                note(frameLimits(label, frames));
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            then(1, () -> note("AC4 before Accept: bag " + bagContents()));
            clickOn(() -> centre(vendor.getAcceptButton().bounds()));
            then(1, this::writeAccepted);
            then(1, this::writeCompare);
        }

        // Shot 1, the empty window: AC1, AC2, AC3, AC5, AC6 (disabled), AC7, AC8.
        private void writeEmpty() {
            BufferedImage shot = QaHud.saved(name());
            if (shot == null) {
                note("no shot of the empty window  <-- WRONG");
                return;
            }
            int[] crop = cropOf(frame);
            FrameCapture.save(name() + "_crop", shot.getSubimage(crop[0], crop[1], crop[2], crop[3]));
            writePlaques(shot);
            writeGrids();
            writeCells(shot);
            writeHint(shot);
            writeCancelBox();
            writeButtons(shot);
            writeColours(shot);
        }

        // AC1: each plaque's words, their letters' box and the slot's.
        private void writePlaques(BufferedImage shot) {
            String[] words = {vendor.getVendorPlaque(), VendorSellPanel.YOUR_OFFER};
            for (int i = 0; i < 2; i++) {
                boolean upper = i == 0;
                Rectangle slot = vendor.plaqueBounds(upper);
                Rectangle inner = new Rectangle(slot.x + 12, slot.y + 6, slot.width - 24, slot.height - 12);
                Rectangle text = letters(shot, inner);
                boolean inside = text != null && slot.contains(text);
                double dx = text == null ? 99 : text.getCenterX() - slot.getCenterX();
                double dy = text == null ? 99 : text.getCenterY() - slot.getCenterY();
                note(String.format(Locale.ROOT, "AC1 %s plaque: text '%s' (vendor %s; expected '%s'), letters %s, slot %s "
                                + "(plaqueBounds(%b)); inside = %b, centre off %+.1f,%+.1f px (within 6 = %b)",
                        upper ? "upper" : "lower", words[i], vendor.getVendorName(),
                        upper ? VendorSellPanel.plaqueFor(vendor.getVendorName()) : "Your Offer", box(text), box(slot),
                        upper, inside, dx, dy, Math.abs(dx) <= 6 && Math.abs(dy) <= 6));
            }
        }

        // AC2: both grids against their fields as scanned on VendorSell.png (spec 117 AC3).
        private void writeGrids() {
            BufferedImage art = ImageLoader.load("poe/ui/npc/VendorSell.png");
            Rectangle upperField = screenBox(ArtScan.darkBox(art, 524, 200, 330));
            Rectangle lowerField = screenBox(ArtScan.darkBox(art, 524, 200, 790));
            double cell = VendorSellPanel.cellSize();
            note(String.format(Locale.ROOT, "AC2 cell size %.2f px (real 637 / 12 = 53.08 on f008.png) -> %+.2f (within 1 "
                    + "= %b); fields scanned on VendorSell.png (near-black runs from (524,330) and (524,790), scaled): "
                    + "upper %s, lower %s; offerBounds() %s", cell, cell - 637 / 12.0, Math.abs(cell - 637 / 12.0) <= 1,
                    box(upperField), box(lowerField), box(vendor.offerBounds())));
            grid("vendor's grid (upper field)", vendor.vendorGridBounds(), upperField);
            grid("player's grid (lower field, gridBounds())", vendor.gridBounds(), lowerField);
        }

        private void grid(String what, Rectangle grid, Rectangle field) {
            int left = grid.x - field.x;
            int right = field.x + field.width - (grid.x + grid.width);
            int top = grid.y - field.y;
            int bottom = field.y + field.height - (grid.y + grid.height);
            boolean ok = true;
            for (int d : new int[]{left, right, top, bottom}) {
                ok &= d >= 0 && d <= 6;
            }
            note("AC2 " + what + ": " + box(grid) + ", columns " + VendorSellPanel.COLUMNS + ", rows " + VendorSellPanel.ROWS
                    + "; distance to its field: left " + left + ", right " + right + ", top " + top + ", bottom " + bottom
                    + " (all 0 to 6 = " + ok + ")");
        }

        private Rectangle screenBox(int[] art) {
            return new Rectangle(vendor.getLeft() + scaled(art[0]), vendor.getTop() + scaled(art[1]),
                    scaled(art[2]) - scaled(art[0]), scaled(art[3]) - scaled(art[1]));
        }

        // AC3: the corner cells' centres and left edges in both fields of the empty window.
        private void writeCells(BufferedImage shot) {
            BufferedImage art = ImageLoader.load("poe/ui/npc/VendorSell.png");
            int[][] plain = {rgbAt(art, 524, 330), rgbAt(art, 524, 790)};
            Rectangle[] grids = {vendor.vendorGridBounds(), vendor.gridBounds()};
            double cell = VendorSellPanel.cellSize();
            int[][] corners = {{0, 0}, {11, 0}, {0, 4}, {11, 4}};
            for (int g = 0; g < 2; g++) {
                StringBuilder text = new StringBuilder();
                boolean nearBlack = true;
                boolean lines = true;
                for (int[] c : corners) {
                    int x = grids[g].x + (int) Math.round(c[0] * cell);
                    int y = grids[g].y + (int) Math.round(c[1] * cell);
                    int[] centre = rgbAt(shot, x + (int) Math.round(cell / 2), y + (int) Math.round(cell / 2));
                    int[] edge = brightestOf(shot, x, y + (int) Math.round(cell / 2) - 4, 2, 8);
                    int lineDiff = Math.max(Math.abs(edge[0] - centre[0]), Math.max(Math.abs(edge[1] - centre[1]),
                            Math.abs(edge[2] - centre[2])));
                    nearBlack &= within(centre, plain[g], 25);
                    lines &= lineDiff >= 6;
                    text.append(" (").append(c[0]).append(',').append(c[1]).append(") centre ").append(QaHud.rgb(centre))
                            .append(" edge ").append(QaHud.rgb(edge)).append(" (line differs by ").append(lineDiff)
                            .append(");");
                }
                note("AC3 " + (g == 0 ? "upper (vendor's)" : "lower (player's)") + " field, plain near-black "
                        + QaHud.rgb(plain[g]) + " (VendorSell.png at " + (g == 0 ? "524,330" : "524,790") + "):" + text
                        + " centres within 25 of the plain field = " + nearBlack + ", InventorySquare cell lines drawn "
                        + "(edge differs by 6 or more) = " + lines);
            }
        }

        // The brightest pixel of a small box (a cell's line, which may fall on either of two columns).
        private static int[] brightestOf(BufferedImage image, int x, int y, int width, int height) {
            return QaHud.brightest(image, new Rectangle(x - 1, y, width + 1, height));
        }

        // AC5, empty grid: the hint's box, its centre against the lower field's, its bright pixels.
        private void writeHint(BufferedImage shot) {
            Rectangle grid = vendor.gridBounds();
            hintBox = QaInv.bright(shot, grid, 450);
            Rectangle field = vendor.fieldBounds(false);
            if (hintBox == null) {
                note("AC5 hint not found on the empty grid  <-- WRONG");
                return;
            }
            brightHintEmpty = bright(shot, hintBox, 450);
            double dx = hintBox.getCenterX() - field.getCenterX();
            double dy = hintBox.getCenterY() - field.getCenterY();
            note(String.format(Locale.ROOT, "AC5 hint '%s' drawn = %b: letters %s (bright pixels, sum > 450, on the lower "
                            + "grid), centre %.0f,%.0f, lower field centre %.0f,%.0f: off %+.1f,%+.1f (within 8 = %b); bright "
                            + "pixels in the box %d (> 150 = %b); letters' height %d px", VendorSellPanel.HINT,
                    vendor.isHintShown(), box(hintBox), hintBox.getCenterX(), hintBox.getCenterY(), field.getCenterX(),
                    field.getCenterY(), dx, dy, Math.abs(dx) <= 8 && Math.abs(dy) <= 8, brightHintEmpty, brightHintEmpty > 150,
                    hintBox.height));
            BufferedImage real = HINT_FRAME.load(System.getProperty("capture.dir"));
            Rectangle realHint = real == null ? null : QaInv.bright(real, RealWords.HINT, 450);
            if (realHint != null) {
                note(String.format(Locale.ROOT, "AC5 real hint (f008.png): letters %s, centre %.0f,%.0f against the window's "
                                + "centre x %d and the lower field's centre y %d; letters' height %d px; colour %s (ours %s)",
                        box(realHint), realHint.getCenterX(), realHint.getCenterY(), RealWords.WINDOW_CENTRE_X,
                        (RealWords.LOWER_FIELD_TOP + RealWords.LOWER_FIELD_BOTTOM) / 2, realHint.height,
                        QaHud.rgb(topMean(real, realHint, 0.05)), QaHud.rgb(topMean(shot, hintBox, 0.05))));
            }
        }

        // AC5 with one item on the grid.
        private void writeHintGone() {
            BufferedImage shot = QaHud.saved(name() + "_one");
            if (shot == null || hintBox == null) {
                note("AC5 no shot with one item or no hint box  <-- WRONG");
                return;
            }
            int now = bright(shot, hintBox, 450);
            note("AC5 one item on the grid (" + vendor.getOffered().getItems().size() + "): bright pixels in the hint's box "
                    + now + " (empty grid " + brightHintEmpty + "; at most half = " + (now * 2 <= brightHintEmpty)
                    + "); hint drawn = " + vendor.isHintShown());
        }

        // AC6: Cancel's box against the mirror of Accept's across the window's centre.
        private void writeCancelBox() {
            Rectangle accept = vendor.getAcceptButton().bounds();
            Rectangle cancel = vendor.getCancelButton().bounds();
            double mirrorX = 2 * frame.getCenterX() - accept.getCenterX();
            double dx = cancel.getCenterX() - mirrorX;
            double dy = cancel.getCenterY() - accept.getCenterY();
            boolean size = Math.abs(cancel.width - accept.width) <= 4 && Math.abs(cancel.height - accept.height) <= 4;
            note(String.format(Locale.ROOT, "AC6 Cancel %s, Accept %s; window centre x %.1f; Cancel centre off the mirror "
                            + "of Accept's by %+.1f,%+.1f (within 6 = %b); size within 4 of Accept's = %b", box(cancel),
                    box(accept), frame.getCenterX(), dx, dy, Math.abs(dx) <= 6 && Math.abs(dy) <= 6, size));
            BufferedImage art = ImageLoader.load("poe/ui/npc/VendorSell.png");
            int[] right = ArtScan.darkBox(art, 850, 850, 1031);
            int[] left = ArtScan.darkBox(art, 192, 192, 1031);
            note("AC6 plates scanned on VendorSell.png (near-black runs from (192,1031) and (850,1031), atlas px): left "
                    + left[0] + "-" + left[2] + " x " + left[1] + "-" + left[3] + ", right " + right[0] + "-" + right[2]
                    + " x " + right[1] + "-" + right[3] + "; the mirror of the left one (columns 12 + 1034 - x): "
                    + (1046 - left[2]) + "-" + (1046 - left[0]) + " (largest difference " + Math.max(Math.abs(1046 - left[2]
                    - right[0]), Math.abs(1046 - left[0] - right[2])) + ")");
            note("AC6 empty grid: Cancel enabled = " + vendor.getCancelButton().isEnabled() + " (expected false), look "
                    + vendor.getCancelButton().getLook() + "; Accept enabled = " + vendor.getAcceptButton().isEnabled());
        }

        // AC7: ACCEPT (disabled) and CANCEL letters, ours against the real frame's.
        private void writeButtons(BufferedImage shot) {
            BufferedImage real = HINT_FRAME.load(System.getProperty("capture.dir"));
            if (real == null) {
                note("AC7 no real frame f008.png  <-- WRONG");
                return;
            }
            button(shot, real, vendor.getAcceptButton(), RealWords.ACCEPT, "disabled, nothing offered");
            note("AC7 CANCEL on the empty window: the real one is orange (enabled) with nothing offered, "
                    + QaHud.rgb(topMean(real, RealWords.CANCEL, 0.05)) + "; ours is disabled until an item is offered "
                    + "(spec 118 scope 3, AC6), grey " + QaHud.rgb(topMean(shot, new Rectangle(
                    vendor.getCancelButton().bounds().x + 20, vendor.getCancelButton().bounds().y
                    + vendor.getCancelButton().bounds().height / 2 - 12, vendor.getCancelButton().bounds().width - 40, 24),
                    0.05)) + "; its enabled letters are compared with three items offered, below");
        }

        private void button(BufferedImage shot, BufferedImage real, UiButton button, Rectangle realBox, String state) {
            Rectangle b = button.bounds();
            Rectangle ourBox = new Rectangle(b.x + 20, b.y + b.height / 2 - 12, b.width - 40, 24);
            Rectangle ourLetters = letters(shot, ourBox);
            Rectangle realLetters = letters(real, realBox);
            int[] ours = topMean(shot, ourBox, 0.05);
            int[] theirs = topMean(real, realBox, 0.05);
            int ourHeight = ourLetters == null ? 0 : ourLetters.height;
            int realHeight = realLetters == null ? 0 : realLetters.height;
            note(String.format(Locale.ROOT, "AC7 %s (%s): shown label '%s' (capitals = %b); letters ours %s, real %s; height "
                            + "ours %d, real %d (within 3 = %b); colour (mean of the brightest 5 %% of the box) ours %s, real "
                            + "%s (within 40 = %b)", button.getLabel().toUpperCase(Locale.ROOT), state, button.getShownLabel(),
                    button.getShownLabel().equals(button.getShownLabel().toUpperCase(Locale.ROOT)), box(ourLetters),
                    box(realLetters), ourHeight, realHeight, Math.abs(ourHeight - realHeight) <= 3, QaHud.rgb(ours),
                    QaHud.rgb(theirs), within(ours, theirs, 40)));
        }

        // AC8: the plaques' and the header's letter colours, ours against the real frames'.
        private void writeColours(BufferedImage shot) {
            BufferedImage real = HINT_FRAME.load(System.getProperty("capture.dir"));
            BufferedImage header = RealSell.FRAME.load(System.getProperty("capture.dir"));
            if (real == null || header == null) {
                note("AC8 no real frame  <-- WRONG");
                return;
            }
            Rectangle upper = vendor.plaqueBounds(true);
            Rectangle lower = vendor.plaqueBounds(false);
            Rectangle plaque = vendor.headerBounds();
            colour("'Nessa's Offer' (ours '" + vendor.getVendorPlaque() + "')", topMean(shot, inner(upper), 0.05),
                    topMean(real, RealWords.VENDOR_PLAQUE, 0.05), "f008.png");
            colour("'Your Offer'", topMean(shot, inner(lower), 0.05), topMean(real, RealWords.PLAYER_PLAQUE, 0.05),
                    "f008.png");
            int[] realSell = topMean(header, RealSell.TEXT_AREA, 0.05);
            colour("'SELL' (header)", topMean(shot, new Rectangle(plaque.x + 30, plaque.y + 8, plaque.width - 60,
                    plaque.height - 16), 0.05), realSell, "f004.png");
            java.awt.Color title = Exile.ui.VendorBuyPanel.TITLE_TEXT;
            int worst = Math.max(Math.abs(title.getRed() - realSell[0]), Math.max(Math.abs(title.getGreen() - realSell[1]),
                    Math.abs(title.getBlue() - realSell[2])));
            note("AC8 header colour: VendorHeader draws VendorBuyPanel.TITLE_TEXT " + QaHud.rgb(title) + ", the real 'SELL' "
                    + QaHud.rgb(realSell) + ": largest channel difference " + worst + " (more than 25 = " + (worst > 25)
                    + ", so " + (worst > 25 ? "it must change" : "kept, shared with the Purchase window") + ")");
        }

        private static Rectangle inner(Rectangle slot) {
            return new Rectangle(slot.x + 12, slot.y + 6, slot.width - 24, slot.height - 12);
        }

        private void colour(String what, int[] ours, int[] real, String still) {
            note("AC8 " + what + ": real " + QaHud.rgb(real) + " (" + still + ", mean of the brightest 5 % of the word's "
                    + "box), ours " + QaHud.rgb(ours) + " (within 40 = " + within(ours, real, 40) + ")");
        }

        // AC4, AC5, AC6, AC7 with three items offered.
        private void writeOffered() {
            List<Inventory.Placed> items = vendor.getOffered().getItems();
            Rectangle lower = vendor.fieldBounds(false);
            Rectangle upper = vendor.fieldBounds(true);
            double cell = VendorSellPanel.cellSize();
            Rectangle grid = vendor.gridBounds();
            boolean allInside = true;
            StringBuilder boxes = new StringBuilder();
            for (Inventory.Placed placed : items) {
                Item item = placed.item();
                Rectangle at = new Rectangle(grid.x + (int) Math.round(placed.column() * cell),
                        grid.y + (int) Math.round(placed.row() * cell), (int) Math.round(item.getWidth() * cell),
                        (int) Math.round(item.getHeight() * cell));
                allInside &= lower.contains(at);
                boxes.append(boxes.length() == 0 ? "" : "; ").append(item.getBase().getDisplayName()).append(" @")
                        .append(placed.column()).append(',').append(placed.row()).append(' ').append(box(at));
            }
            note("AC4 offered (2 by click, 1 by Ctrl + click): getOffered() holds " + items.size() + " items (3 = "
                    + (items.size() == 3) + "): " + boxes + "; every box inside the lower field " + box(lower) + " = "
                    + allInside);
            java.util.Map<ItemBase, Integer> shown = new java.util.LinkedHashMap<>();
            StringBuilder cells = new StringBuilder();
            boolean inOrder = true;
            List<Item> stacks = vendor.getOfferStacks();
            for (int i = 0; i < stacks.size(); i++) {
                shown.merge(stacks.get(i).getBase(), stacks.get(i).getStackSize(), Integer::sum);
                Rectangle c = vendor.offerCellBounds(i);
                Point first = new Point(c.x - vendor.vendorGridBounds().x, c.y - vendor.vendorGridBounds().y);
                inOrder &= upper.contains(c) && first.y == 0 && Math.abs(first.x - Math.round(i * cell)) <= 1;
                cells.append(cells.length() == 0 ? "" : "; ").append(stacks.get(i).getStackSize()).append(' ')
                        .append(stacks.get(i).getBase().getDisplayName()).append(" in cell (").append(i).append(",0) ")
                        .append(box(c));
            }
            String shownText = VendorSellPanel.describe(shown);
            note("AC4 upper field shows " + cells + " -> " + shownText + "; describeOffer() " + vendor.describeOffer()
                    + " (equal = " + shownText.equals(vendor.describeOffer()) + "); cells from (0,0) in order inside the "
                    + "upper field = " + inOrder);
            BufferedImage shot = QaHud.saved(name() + "_items");
            note("AC6 with items: Cancel enabled = " + vendor.getCancelButton().isEnabled() + " (expected true), Accept "
                    + "enabled = " + vendor.getAcceptButton().isEnabled() + "; hint drawn = " + vendor.isHintShown());
            BufferedImage real = HINT_FRAME.load(System.getProperty("capture.dir"));
            if (shot != null && real != null) {
                button(shot, real, vendor.getCancelButton(), RealWords.CANCEL, "enabled, three items offered");
                note("AC7 ACCEPT enabled with items: ours " + QaHud.rgb(topMean(shot, new Rectangle(
                        vendor.getAcceptButton().bounds().x + 20, vendor.getAcceptButton().bounds().y
                        + vendor.getAcceptButton().bounds().height / 2 - 12, vendor.getAcceptButton().bounds().width - 40,
                        24), 0.05)) + " (the enabled colour; the real enabled Accept is UNVERIFIED, no frame with an offer)");
            }
        }

        // AC6 after the click on Cancel.
        private void writeCancelled() {
            note("AC6 after Cancel: getOffered() holds " + vendor.getOffered().getItems().size() + " items (empty = "
                    + vendor.getOffered().getItems().isEmpty() + "); bag items " + bag.getItems().size() + " (before the "
                    + "offer " + bagBefore + ", back = " + (bag.getItems().size() == bagBefore) + "), the three in the bag = "
                    + (inBagNow(sword) && inBagNow(hat) && inBagNow(vest)) + " " + bagContents() + "; window isOpen() = "
                    + vendor.isOpen() + "; Cancel enabled = " + vendor.getCancelButton().isEnabled() + "; offer "
                    + vendor.describeOffer());
            note("AC6 Cancel: window stays open (real game UNVERIFIED)");
        }

        // AC4 after Accept.
        private void writeAccepted() {
            int payment = 0;
            for (Inventory.Placed placed : bag.getItems()) {
                if (placed.item().getBase().isCurrency()) {
                    payment += placed.item().getStackSize();
                }
            }
            note("AC4 after Accept: lower grid items " + vendor.getOffered().getItems().size() + " (empty = "
                    + vendor.getOffered().getItems().isEmpty() + "), upper field stacks " + vendor.getOfferStacks().size()
                    + " (empty = " + vendor.getOfferStacks().isEmpty() + "), bag " + bagContents() + " (" + payment
                    + " fragments and shards), the three sold = " + !(inBagNow(sword) || inBagNow(hat) || inBagNow(vest)));
        }

        // AC9: ours (empty, and with two items) on the left, the real empty window (f008) on the right.
        private void writeCompare() {
            String folder = System.getProperty("capture.dir");
            BufferedImage empty = QaHud.saved(name());
            BufferedImage two = QaHud.saved(name() + "_two");
            BufferedImage real = HINT_FRAME.load(folder);
            if (empty == null || two == null || real == null) {
                note("AC9 compare image not written (shots " + (empty != null) + ", " + (two != null) + ", real "
                        + (real != null) + ")  <-- WRONG");
                return;
            }
            int[] crop = cropOf(frame);
            int w = crop[2];
            int h = crop[3];
            BufferedImage out = new BufferedImage(2 * w + 30, 2 * h + 140, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = out.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 20));
            g.setColor(java.awt.Color.WHITE);
            BufferedImage[] ours = {empty, two};
            String[] captions = {"Ours: the empty window (" + name() + ".png)", "Ours: two items offered (" + name()
                    + "_two.png)"};
            for (int row = 0; row < 2; row++) {
                int y = 10 + row * (h + 60);
                g.drawImage(ours[row].getSubimage(crop[0], crop[1], w, h), 0, y, null);
                g.drawImage(real.getSubimage(crop[4], crop[5], w, h), w + 30, y, null);
                g.drawString(captions[row], 10, y + h + 30);
                g.drawString("Real: YouTube CmH2xLSFf9w at 1:10 (f008.png), the empty window", w + 40, y + h + 30);
            }
            g.dispose();
            FrameCapture.save(name() + "_compare", out);
            note("AC9 " + name() + "_compare.png: ours on the left (top: the empty window; bottom: two items offered and "
                    + "the vendor's offer filled), right: the real Sell window, YouTube CmH2xLSFf9w at 1:10 (still "
                    + "0-180-10/f008.png, the empty window with the hint; its header read on the same video at 0:30, "
                    + "f004.png); the real game has no frame with items offered");
        }

        // The window and a margin on our shot, and the same box around the real window's corner.
        private static int[] cropOf(Rectangle frame) {
            int ox = Math.max(0, frame.x - 10);
            int oy = Math.max(0, frame.y - 30);
            return new int[]{ox, oy, 712, 760, RealSell.X - (frame.x - ox), RealSell.Y - (frame.y - oy)};
        }

        private static int scaled(int pictureLength) {
            return (int) Math.round(pictureLength * VendorSellPanel.PICTURE_SCALE);
        }
    }
}
