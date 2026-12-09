package scenarios;

import Exile.items.Equipment;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.ui.InventoryPanel;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.ItemTooltip;
import Exile.items.Rarity;
import Exile.items.SocketColour;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec080HudVsRealGame.QaHud;
import scenarios.Spec080HudVsRealGame.QaHudScript;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 081-inventory-panel-vs-real-game:
// Match the inventory panel and item tooltips to the real game.
public final class Spec081InventoryPanelVsRealGame {
    private Spec081InventoryPanelVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_inventory_empty", QaInventoryEmpty::new);
        registry.register("qa_inventory_kit", QaInventoryKit::new);
        registry.register("qa_inventory_tooltips", QaInventoryTooltips::new);
    }

    // The inventory scenarios (spec 081): the real picture, its boxes at 1080p, and the measures
    // taken the same way on both pictures (a box's mean colour, the grid line, the bright digits).
    static final class QaInv {
        static final QaHud.Real PICTURE = new QaHud.Real("inventory.png (C:\\Projects\\poe-extract, the real game "
                + "at 2560x1440 scaled x0.75: a new character in the Twilight Strand, inventory open, 49 gold)",
                "C:/Projects/poe-extract/inventory.png", null, null);
        static final String HOW = "read by eye on 1:1 crops of inventory.png (x 1664-2560; 1080p = 1248 + 0.75 x, "
                + "0.75 y), +-3 px";
        // Reference boxes {x, y, width, height} at 1080p: the slots' outer frames, as ours below.
        static final int[] REF_PANEL = {1255, 0, 665, 1080};
        static final int[] REF_TITLE_BAR = {1255, 0, 665, 90};
        static final int[] REF_TITLE_TEXT = {1526, 58, 123, 18};
        static final int[] REF_CLOSE = {1869, 52, 30, 30};
        static final int[] REF_MAIN_HAND = {1323, 118, 112, 217};
        static final int[] REF_OFF_HAND = {1736, 118, 112, 217};
        static final int[] REF_HELMET = {1530, 106, 112, 112};
        static final int[] REF_BODY = {1530, 223, 112, 165};
        static final int[] REF_AMULET = {1659, 211, 60, 59};
        static final int[] REF_LEFT_RING = {1453, 275, 60, 60};
        static final int[] REF_RIGHT_RING = {1659, 275, 60, 60};
        static final int[] REF_GLOVES = {1401, 341, 111, 111};
        static final int[] REF_BOOTS = {1660, 341, 112, 111};
        static final int[] REF_BELT = {1530, 394, 112, 60};
        static final int[][] REF_FLASKS = {{1461, 465, 50, 100}, {1514, 465, 50, 100}, {1567, 465, 50, 100},
                {1619, 465, 50, 100}, {1672, 465, 50, 100}};
        static final int[] REF_GOLD_STRIP = {1263, 549, 125, 23};
        static final int[] REF_COIN = {1271, 553, 18, 13};
        static final int[] REF_GRID = {1272, 588, 632, 263};
        static final int[] REF_FIRST_CELL = {1272, 588, 53, 53};
        static final int[] REF_LAST_CELL = {1851, 798, 53, 53};
        // The real cell: 843 px for 12 columns at 2560 wide = 70.25, x0.75.
        static final double REF_CELL = 52.7;

        static EquipmentSlot[] slots() {
            return new EquipmentSlot[]{EquipmentSlot.MAIN_HAND, EquipmentSlot.OFF_HAND, EquipmentSlot.HELMET,
                    EquipmentSlot.BODY_ARMOUR, EquipmentSlot.AMULET, EquipmentSlot.LEFT_RING, EquipmentSlot.RIGHT_RING,
                    EquipmentSlot.GLOVES, EquipmentSlot.BOOTS, EquipmentSlot.BELT};
        }

        static int[] refOf(EquipmentSlot slot) {
            return switch (slot) {
                case MAIN_HAND -> REF_MAIN_HAND;
                case OFF_HAND -> REF_OFF_HAND;
                case HELMET -> REF_HELMET;
                case BODY_ARMOUR -> REF_BODY;
                case AMULET -> REF_AMULET;
                case LEFT_RING -> REF_LEFT_RING;
                case RIGHT_RING -> REF_RIGHT_RING;
                case GLOVES -> REF_GLOVES;
                case BOOTS -> REF_BOOTS;
                case BELT -> REF_BELT;
                case FLASK_1 -> REF_FLASKS[0];
                case FLASK_2 -> REF_FLASKS[1];
                case FLASK_3 -> REF_FLASKS[2];
                case FLASK_4 -> REF_FLASKS[3];
                case FLASK_5 -> REF_FLASKS[4];
            };
        }

        // AC1's check (spec 081): centres within 10 px, sizes within 8 %.
        static String compare(String what, Rectangle ours, int[] real, String how) {
            double dx = ours.x + ours.width / 2.0 - (real[0] + real[2] / 2.0);
            double dy = ours.y + ours.height / 2.0 - (real[1] + real[3] / 2.0);
            double width = 100.0 * (ours.width - real[2]) / real[2];
            double height = 100.0 * (ours.height - real[3]) / real[3];
            boolean ok = Math.abs(dx) <= 10 && Math.abs(dy) <= 10 && Math.abs(width) <= 8 && Math.abs(height) <= 8;
            return String.format(java.util.Locale.ROOT, "AC1 %s: ours x %d y %d w %d h %d; real x %d y %d w %d h %d "
                            + "(%s); centre off %+.0f,%+.0f px, width %+.1f %%, height %+.1f %% -> %s", what, ours.x,
                    ours.y, ours.width, ours.height, real[0], real[1], real[2], real[3], how, dx, dy, width, height,
                    ok ? "within (10 px, 8 %)" : "OUTSIDE  <-- see AC6");
        }

        // The mean colour of a box of a picture.
        static int[] mean(java.awt.image.BufferedImage image, Rectangle box) {
            long r = 0;
            long g = 0;
            long b = 0;
            long n = 0;
            for (int y = Math.max(0, box.y); y < Math.min(image.getHeight(), box.y + box.height); y++) {
                for (int x = Math.max(0, box.x); x < Math.min(image.getWidth(), box.x + box.width); x++) {
                    int rgb = image.getRGB(x, y);
                    r += rgb >> 16 & 255;
                    g += rgb >> 8 & 255;
                    b += rgb & 255;
                    n++;
                }
            }
            return n == 0 ? new int[3] : new int[]{(int) (r / n), (int) (g / n), (int) (b / n)};
        }

        // The grid line between two cells: of the pixel columns within 3 px of the edge x, the
        // brightest one's mean colour over the cell's height (its ends left out).
        static int[] line(java.awt.image.BufferedImage image, int edgeX, int top, int height) {
            int[] best = {0, 0, 0};
            for (int x = edgeX - 3; x <= edgeX + 3; x++) {
                int[] column = mean(image, new Rectangle(x, top + 8, 1, height - 16));
                if (column[0] + column[1] + column[2] > best[0] + best[1] + best[2]) {
                    best = column;
                }
            }
            return best;
        }

        // A strip's top edge: of the pixel rows within 2 px of y, the brightest one's mean colour
        // over the strip's middle (the coin and the number left out: the 30 px after its left end).
        static int[] edge(java.awt.image.BufferedImage image, int left, int y, int width) {
            int[] best = {0, 0, 0};
            for (int row = y - 2; row <= y + 2; row++) {
                int[] mean = mean(image, new Rectangle(left + 30, row, width - 70, 1));
                if (mean[0] + mean[1] + mean[2] > best[0] + best[1] + best[2]) {
                    best = mean;
                }
            }
            return best;
        }

        // The box around the pixels of an area brighter than a sum of channels (text on a dark
        // back), or null.
        static Rectangle bright(java.awt.image.BufferedImage image, Rectangle area, int threshold) {
            int left = Integer.MAX_VALUE;
            int top = Integer.MAX_VALUE;
            int right = -1;
            int bottom = -1;
            for (int y = Math.max(0, area.y); y < Math.min(image.getHeight(), area.y + area.height); y++) {
                for (int x = Math.max(0, area.x); x < Math.min(image.getWidth(), area.x + area.width); x++) {
                    int rgb = image.getRGB(x, y);
                    if ((rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255) > threshold) {
                        left = Math.min(left, x);
                        top = Math.min(top, y);
                        right = Math.max(right, x);
                        bottom = Math.max(bottom, y);
                    }
                }
            }
            return right < 0 ? null : new Rectangle(left, top, right - left + 1, bottom - top + 1);
        }

        // The bluest pixel of an area (a modifier line's colour): blue well above red and green.
        static int[] bluest(java.awt.image.BufferedImage image, Rectangle area) {
            int[] best = {0, 0, 0};
            int bestScore = -1;
            for (int y = Math.max(0, area.y); y < Math.min(image.getHeight(), area.y + area.height); y++) {
                for (int x = Math.max(0, area.x); x < Math.min(image.getWidth(), area.x + area.width); x++) {
                    int rgb = image.getRGB(x, y);
                    int r = rgb >> 16 & 255;
                    int g = rgb >> 8 & 255;
                    int b = rgb & 255;
                    int score = b + b - r - g + b;
                    if (b > 150 && score > bestScore) {
                        bestScore = score;
                        best = new int[]{r, g, b};
                    }
                }
            }
            return best;
        }

        static boolean close(int[] a, int[] b, int limit) {
            return Math.abs(a[0] - b[0]) <= limit && Math.abs(a[1] - b[1]) <= limit && Math.abs(a[2] - b[2]) <= limit;
        }

        static int[] rgbOf(java.awt.Color colour) {
            return new int[]{colour.getRed(), colour.getGreen(), colour.getBlue()};
        }

        static String box(Rectangle box) {
            return box == null ? "none" : "x " + box.x + " y " + box.y + " w " + box.width + " h " + box.height;
        }
    }

    // The inventory scenarios' base: the Strand with the inventory open, the panel emptied first,
    // and the frame times over 300 updates (AC9).
    abstract static class QaInventoryScript extends QaHudScript {
        protected static final int FRAMES = 300;
        protected InventoryPanel panel;
        protected Inventory bag;
        protected Equipment gear;

        @Override
        protected void script() {
            then(1, () -> {
                panel = zone.getInventoryPanel();
                bag = player.getInventory();
                gear = player.getEquipment();
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    gear.unequip(slot);
                }
                for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
                    bag.remove(placed.item());
                }
                player.setGold(0);
                player.refreshSkills();
                if (!panel.isOpen()) {
                    panel.toggle();
                }
            });
            steps();
        }

        protected abstract void steps();

        protected void put(Item item, int column, int row) {
            if (!bag.place(item, column, row)) {
                note("could not place " + item.getName() + " at " + column + "," + row + "  <-- WRONG");
            }
        }

        protected void mouseOn(java.awt.Point point) {
            game.getMouse().placeAt(point.x, point.y);
        }

        // 300 updates with the mouse where the step before left it, then their times logged.
        protected void speed(String label) {
            then(1, () -> {
                frames.clear();
                recording = true;
            });
            thenWhen(() -> frames.size() >= FRAMES, 1, () -> {
                recording = false;
                java.util.List<Double> measured = new java.util.ArrayList<>(frames.subList(0, FRAMES));
                note(frameTimeSummary("AC9 " + label, measured));
                note(frameLimits("AC9 " + label, measured));
            });
        }

        // The panel's part of a saved shot, saved as <shot>_panel.png.
        protected void savePanelCrop(String shot) {
            java.awt.image.BufferedImage image = QaHud.saved(shot);
            if (image == null) {
                note(shot + ".png not found for the panel crop  <-- WRONG");
                return;
            }
            int left = Math.max(0, panel.getLeft() - 10);
            FrameCapture.save(shot + "_panel", image.getSubimage(left, 0, image.getWidth() - left, image.getHeight()));
        }
    }

    // AC1-AC3: nothing equipped or carried, the inventory open; each element's box against the real
    // picture's, the art pieces, the grid's cells and colours.
    static class QaInventoryEmpty extends QaInventoryScript {
        @Override
        protected String name() {
            return "qa_inventory_empty";
        }

        @Override
        protected void steps() {
            then(4, () -> FrameCapture.request(name()));
            then(2, () -> {
                savePanelCrop(name());
                Rectangle whole = new Rectangle(panel.getLeft(), panel.getTop(), panel.getWidth(), panel.getHeight());
                FrameCapture.note(QaInv.compare("whole panel box", whole, QaInv.REF_PANEL,
                        "the frame's outer left edge to the screen's right edge, full height, " + QaInv.HOW));
                FrameCapture.note(QaInv.compare("title bar (PanelTitleBar picture; real: the ornate header down to the "
                        + "top of the slot area)", panel.titleBarBox(), QaInv.REF_TITLE_BAR, QaInv.HOW));
                FrameCapture.note(QaInv.compare("title text 'Inventory' (capitals' top to baseline)",
                        panel.getLastTitleBox(), QaInv.REF_TITLE_TEXT, QaInv.HOW));
                FrameCapture.note(QaInv.compare("close button", panel.closeButtonBox(), QaInv.REF_CLOSE,
                        "the gold ring's outer edge, " + QaInv.HOW));
                for (EquipmentSlot slot : QaInv.slots()) {
                    FrameCapture.note(QaInv.compare(slot + " slot (ours: the click box; real: the slot's outer "
                            + "frame)", panel.slotBox(slot), QaInv.refOf(slot), QaInv.HOW));
                }
                EquipmentSlot[] flasks = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2, EquipmentSlot.FLASK_3,
                        EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};
                for (EquipmentSlot flask : flasks) {
                    FrameCapture.note(QaInv.compare(flask + " slot (between the thin dividers of the flask frame)",
                            panel.slotBox(flask), QaInv.refOf(flask), QaInv.HOW));
                }
                FrameCapture.note(QaInv.compare("gold strip (dark plate)", panel.goldStripBox(), QaInv.REF_GOLD_STRIP,
                        QaInv.HOW));
                FrameCapture.note(QaInv.compare("gold coin", panel.coinBox(), QaInv.REF_COIN, QaInv.HOW));
                FrameCapture.note(QaInv.compare("bag grid box (12 x 5 cells)", panel.gridBox(), QaInv.REF_GRID,
                        "outer edges of the cells, " + QaInv.HOW));
                FrameCapture.note(QaInv.compare("first cell (0,0)", panel.cellBox(0, 0), QaInv.REF_FIRST_CELL,
                        QaInv.HOW));
                FrameCapture.note(QaInv.compare("last cell (11,4)", panel.cellBox(11, 4), QaInv.REF_LAST_CELL,
                        QaInv.HOW));
                writeArt();
                writeGrid();
            });
            then(2, () -> QaHud.writeCompare(name(), name(), QaInv.PICTURE,
                    new int[][]{{1250, 0, 670, 480}, {1250, 440, 670, 430}}, null));
            then(1, () -> mouseOn(panel.cellCentre(5, 3)));
            speed("qa_inventory_empty: 300 updates, inventory open (empty), mouse on an empty cell (no tooltip: "
                    + "nothing to hover)");
        }

        private void writeArt() {
            note("AC2 art: panel title bar PanelTitleBar (game: the same piece, with its Inventory/Cosmetics tabs "
                    + "left out); slot area InventoryPanelUpperBackground (game: the same piece: the slot frames, the "
                    + "faint item silhouettes in the empty slots and the flask frame are part of it); bag cells "
                    + "InventorySquare x60 (game: the same); grid border 12x5_InventoryBorderTop/Bottom/Left/Right "
                    + "(game: the same); under the grid PanelBottom (game: the same); close button ButtonCloseNormal "
                    + "(game: the same); gold coin CoinPileTier2 (game: the "
                    + "same coin pile, the Gold item's art: ItemVisualIdentity CurrencyGoldCoin); gold strip: a see-through black plate with a 1 px dull-gold "
                    + "edge (no atlas piece holds the game's strip; see AC6). Equipment slot silhouettes: "
                    + "in InventoryPanelUpperBackground itself, as in the game. No rectangle or circle is drawn in "
                    + "place of a piece in qa_inventory_empty.png (the only drawn plate is the gold strip's backing).");
        }

        private void writeGrid() {
            java.awt.image.BufferedImage ours = QaHud.saved(name());
            java.awt.image.BufferedImage real = QaInv.PICTURE.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC3 pictures missing (ours " + (ours != null) + ", real " + (real != null) + ")  <-- WRONG");
                return;
            }
            Rectangle cell = panel.cellBox(5, 3);
            double ourCell = InventoryPanel.cellSize();
            note(String.format(java.util.Locale.ROOT, "AC3 grid: %d columns x %d rows = %d cells; cell ours %.2f px "
                            + "(drawn %d x %d), real %.1f px (843 px for 12 columns at 2560, x0.75; rows 350 px for 5) "
                            + "-> %+.2f px (within 1 = %b)", Inventory.COLUMNS, Inventory.ROWS,
                    Inventory.COLUMNS * Inventory.ROWS, ourCell, cell.width, cell.height, QaInv.REF_CELL,
                    ourCell - QaInv.REF_CELL, Math.abs(ourCell - QaInv.REF_CELL) <= 1));
            // An empty cell's middle (its InventorySquare pattern included) on both pictures: cell (5,3).
            int inset = 8;
            int[] ourBack = QaInv.mean(ours, new Rectangle(cell.x + inset, cell.y + inset, cell.width - 2 * inset,
                    cell.height - 2 * inset));
            int realX = (int) Math.round(QaInv.REF_GRID[0] + 5 * QaInv.REF_CELL);
            int realY = (int) Math.round(QaInv.REF_GRID[1] + 3 * QaInv.REF_CELL);
            int size = (int) Math.round(QaInv.REF_CELL);
            int[] realBack = QaInv.mean(real, new Rectangle(realX + inset, realY + inset, size - 2 * inset,
                    size - 2 * inset));
            note("AC3 cell background (mean of the empty cell (5,3) inside 8 px of its edges): ours "
                    + QaHud.rgb(ourBack) + ", real " + QaHud.rgb(realBack) + " -> within 20 per channel = "
                    + QaInv.close(ourBack, realBack, 20));
            int[] ourLine = QaInv.line(ours, cell.x + cell.width, cell.y, cell.height);
            int[] realLine = QaInv.line(real, realX + size, realY, size);
            note("AC3 grid line (the brightest pixel column within 3 px of the edge between cells (5,3) and (6,3), "
                    + "its mean over the cell's height): ours " + QaHud.rgb(ourLine) + ", real " + QaHud.rgb(realLine)
                    + " -> within 20 per channel = " + QaInv.close(ourLine, realLine, 20));
        }
    }

    // AC4: the real starting kit (the club in the main hand, life flasks in slots 1 and 2, a mana
    // flask in 5, 3 Scrolls of Wisdom), a two-socket linked sword and a gem in the bag, 49 gold.
    static class QaInventoryKit extends QaInventoryScript {
        @Override
        protected String name() {
            return "qa_inventory_kit";
        }

        @Override
        protected void steps() {
            then(1, () -> {
                Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
                club.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED), new boolean[]{true, false});
                gear.equip(EquipmentSlot.MAIN_HAND, club);
                gear.equip(EquipmentSlot.FLASK_1, new Item(ItemBase.SMALL_LIFE_FLASK));
                gear.equip(EquipmentSlot.FLASK_2, new Item(ItemBase.SMALL_LIFE_FLASK));
                gear.equip(EquipmentSlot.FLASK_5, new Item(ItemBase.SMALL_MANA_FLASK));
                player.refreshSkills();
                put(ItemGenerator.gem(GemType.HEAVY_STRIKE), 0, 0);
                Item sword = new Item(ItemBase.RUSTED_SWORD);
                sword.setSockets(java.util.List.of(SocketColour.RED, SocketColour.GREEN), new boolean[]{true, false});
                put(sword, 0, 1);
                // The real picture's stack sits in the last cell (11,4).
                put(new Item(ItemBase.SCROLL_OF_WISDOM, 3), Inventory.COLUMNS - 1, Inventory.ROWS - 1);
                player.setGold(49);
            });
            then(4, () -> FrameCapture.request(name()));
            then(2, () -> {
                savePanelCrop(name());
                StringBuilder kit = new StringBuilder();
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    Item item = gear.get(slot);
                    if (item != null) {
                        kit.append(slot).append(" = ").append(item.getName()).append("; ");
                    }
                }
                for (Inventory.Placed placed : bag.getItems()) {
                    Item item = placed.item();
                    kit.append("bag ").append(placed.column()).append(",").append(placed.row()).append(" = ")
                            .append(item.getName()).append(item.getStackSize() > 1 ? " x" + item.getStackSize() : "")
                            .append(item.getSockets().isEmpty() ? "" : " (" + item.getSockets().size() + " sockets, "
                                    + "linked " + item.isLinkedToNext(0) + ")").append("; ");
                }
                note("AC4 kit: " + kit + "gold " + player.getGold() + ", drawn '" + panel.getLastGoldText() + "'");
                measureCountAndGold();
            });
            then(2, () -> QaHud.writeCompare(name(), name(), QaInv.PICTURE,
                    new int[][]{{1250, 440, 670, 430}, {1255, 540, 140, 40}, {1845, 792, 64, 64}}, null));
            then(1, () -> mouseOn(panel.cellCentre(0, 2)));
            then(3, () -> {
                FrameCapture.request(name() + "_sockets");
                note("qa_inventory_kit_sockets.png: the mouse on the sword: its two linked sockets (red, green) show, "
                        + "and its tooltip above it; in qa_inventory_kit.png (mouse away) no socket shows, as on the "
                        + "real picture, where neither the equipped sword nor the one in the bag shows its sockets");
            });
            speed("qa_inventory_kit: 300 updates, inventory open with the kit, the sword's tooltip showing");
        }

        // The item backings, read the same way on both pictures: a corner of the gem's cell (0,0)
        // that its picture leaves free, and a free corner inside the main hand slot.
        private void measureBacks(java.awt.image.BufferedImage ours, java.awt.image.BufferedImage real) {
            Rectangle cell = panel.cellBox(0, 0);
            int[] ourItem = QaInv.mean(ours, new Rectangle(cell.x + 3, cell.y + 3, 7, 7));
            int[] realItem = QaInv.mean(real, new Rectangle(QaInv.REF_FIRST_CELL[0] + 3, QaInv.REF_FIRST_CELL[1] + 3, 7, 7));
            note("AC4 item backing in the bag (mean of 7 x 7 px at +3,+3 of the cell (0,0), beside the gem): ours "
                    + QaHud.rgb(ourItem) + ", real " + QaHud.rgb(realItem) + " -> within 20 = "
                    + QaInv.close(ourItem, realItem, 20));
            // The sword's cell (0,3): its right part, clear of the blade on both pictures.
            Rectangle sword = panel.cellBox(0, 3);
            int[] ourSword = QaInv.mean(ours, new Rectangle(sword.x + 36, sword.y + 6, 12, 12));
            int realX = QaInv.REF_FIRST_CELL[0];
            int realY = (int) Math.round(QaInv.REF_FIRST_CELL[1] + 3 * QaInv.REF_CELL);
            int[] realSword = QaInv.mean(real, new Rectangle(realX + 36, realY + 6, 12, 12));
            note("AC4 item backing in the bag (mean of 12 x 12 px at +36,+6 of the cell (0,3), beside the sword): ours "
                    + QaHud.rgb(ourSword) + ", real " + QaHud.rgb(realSword) + " -> within 20 = "
                    + QaInv.close(ourSword, realSword, 20));
            // The real picture's 2 x 2 item on red (one the character can't use): cell (2,0)'s top right.
            int redX = (int) Math.round(QaInv.REF_FIRST_CELL[0] + 2 * QaInv.REF_CELL);
            int[] realRed = QaInv.mean(real, new Rectangle(redX + 36, QaInv.REF_FIRST_CELL[1] + 4, 12, 10));
            note("AC4 unusable item's backing on the real picture (cell (2,0)'s top right, 12 x 10 px): "
                    + QaHud.rgb(realRed) + "; ours InventoryPanel.UNUSABLE_BACK (the kit has no such item)");
            Rectangle hand = panel.slotBox(EquipmentSlot.MAIN_HAND);
            int[] realHand = QaInv.REF_MAIN_HAND;
            int[] ourSlot = QaInv.mean(ours, new Rectangle(hand.x + 88, hand.y + 180, 12, 12));
            int[] realSlot = QaInv.mean(real, new Rectangle(realHand[0] + 88, realHand[1] + 180, 12, 12));
            note("AC4 equipped item's backing (mean of 12 x 12 px at +88,+180 of the main hand frame, clear of the "
                    + "weapon): ours " + QaHud.rgb(ourSlot) + ", real " + QaHud.rgb(realSlot) + " -> within 20 = "
                    + QaInv.close(ourSlot, realSlot, 20));
        }

        // The stack count's digits and the gold number, found the same way on both pictures: the
        // box of the bright pixels in the cell's top-left quarter, and right of the coin in the strip.
        private void measureCountAndGold() {
            java.awt.image.BufferedImage ours = QaHud.saved(name());
            java.awt.image.BufferedImage real = QaInv.PICTURE.load(System.getProperty("capture.dir"));
            if (ours == null || real == null) {
                note("AC4 pictures missing  <-- WRONG");
                return;
            }
            measureBacks(ours, real);
            Rectangle ourCell = panel.cellBox(Inventory.COLUMNS - 1, Inventory.ROWS - 1);
            int[] realCell = QaInv.REF_LAST_CELL;
            // The digit's corner of the cell only (the scroll's bright end reaches the quarter's right).
            Rectangle ourDigits = QaInv.bright(ours, new Rectangle(ourCell.x, ourCell.y, 16, 22), 600);
            Rectangle realDigits = QaInv.bright(real, new Rectangle(realCell[0], realCell[1], 16, 22), 600);
            note("AC4 stack count '3' (white pixels, sum > 600, in the cell's top-left 16 x 22 px): ours "
                    + QaInv.box(ourDigits) + " = " + offset(ourDigits, ourCell.x, ourCell.y) + " from the cell's "
                    + "corner, font: " + InventoryPanel.countFontText() + "; real " + QaInv.box(realDigits) + " = "
                    + offset(realDigits, realCell[0], realCell[1]) + " from the cell's corner, the game's Fontin, "
                    + "white with a dark shadow, top left of the cell");
            if (ourDigits != null && realDigits != null) {
                note(String.format(java.util.Locale.ROOT, "AC4 stack count digit height ours %d px, real %d px "
                                + "(%+d); corner offset difference %+d,%+d px", ourDigits.height, realDigits.height,
                        ourDigits.height - realDigits.height, ourDigits.x - ourCell.x - (realDigits.x - realCell[0]),
                        ourDigits.y - ourCell.y - (realDigits.y - realCell[1])));
            }
            Rectangle ourStrip = panel.goldStripBox();
            Rectangle ourCoin = panel.coinBox();
            int[] realStrip = QaInv.REF_GOLD_STRIP;
            int[] realCoin = QaInv.REF_COIN;
            Rectangle ourNumber = QaInv.bright(ours, new Rectangle(ourCoin.x + ourCoin.width + 8, ourStrip.y,
                    ourStrip.x + ourStrip.width - ourCoin.x - ourCoin.width - 8, ourStrip.height), 330);
            Rectangle realNumber = QaInv.bright(real, new Rectangle(realCoin[0] + realCoin[2] + 8, realStrip[1],
                    realStrip[0] + realStrip[2] - realCoin[0] - realCoin[2] - 8, realStrip[3]), 330);
            int[] ourColour = QaHud.brightest(ours, ourNumber == null ? ourStrip : ourNumber);
            int[] realColour = QaHud.brightest(real, realNumber == null ? new Rectangle(realStrip[0], realStrip[1],
                    realStrip[2], realStrip[3]) : realNumber);
            note("AC4 gold number '49' (pixels with a channel sum > 330 right of the coin): ours " + QaInv.box(ourNumber)
                    + " colour " + QaHud.rgb(ourColour) + "; real " + QaInv.box(realNumber) + " colour "
                    + QaHud.rgb(realColour));
            if (ourNumber != null && realNumber != null) {
                double ourDx = ourNumber.x + ourNumber.width / 2.0 - (ourCoin.x + ourCoin.width / 2.0);
                double ourDy = ourNumber.y + ourNumber.height / 2.0 - (ourCoin.y + ourCoin.height / 2.0);
                double realDx = realNumber.x + realNumber.width / 2.0 - (realCoin[0] + realCoin[2] / 2.0);
                double realDy = realNumber.y + realNumber.height / 2.0 - (realCoin[1] + realCoin[3] / 2.0);
                double gap = Math.hypot(ourDx - realDx, ourDy - realDy);
                note(String.format(java.util.Locale.ROOT, "AC4 gold number's centre from the coin's centre: ours "
                                + "%+.1f,%+.1f px, real %+.1f,%+.1f px -> %.1f px apart (within 8 = %b); digit height "
                                + "ours %d, real %d; colour within 25 = %b", ourDx, ourDy, realDx, realDy, gap,
                        gap <= 8, ourNumber.height, realNumber.height, QaInv.close(ourColour, realColour, 25)));
            }
            int[] ourEdge = QaInv.edge(ours, ourStrip.x, ourStrip.y, ourStrip.width);
            int[] realEdge = QaInv.edge(real, realStrip[0], realStrip[1], realStrip[2]);
            note("AC4 gold strip's edge (the brightest row within 2 px of its top, mean over its middle): ours "
                    + QaHud.rgb(ourEdge) + " (InventoryPanel.GOLD_FRAME " + QaHud.rgb(QaInv.rgbOf(InventoryPanel.GOLD_FRAME))
                    + "), real " + QaHud.rgb(realEdge) + " -> within 20 = " + QaInv.close(ourEdge, realEdge, 20));
        }

        private static String offset(Rectangle digits, int x, int y) {
            return digits == null ? "-" : "+" + (digits.x - x) + ",+" + (digits.y - y);
        }
    }

    // AC5-AC7: a normal, a magic and a rare item in the bag, each hovered in turn (and a rare one in
    // the last cell); each tooltip's box, header, colours against the real frames'; the three side by
    // side in qa_inventory_tooltips.png; the list of differences.
    static class QaInventoryTooltips extends QaInventoryScript {
        private static final String[] KINDS = {"normal", "magic", "rare"};
        private final Item[] items = new Item[3];
        // Each tooltip, centred over its item, stays over the panel (none reaches the world's
        // labels left of it).
        private final java.awt.Point[] cells = {new java.awt.Point(2, 0), new java.awt.Point(5, 0),
                new java.awt.Point(7, 2)};
        private final Rectangle[] tips = new Rectangle[3];
        // The magic frame's modifier blue, read in measureTooltips (the rare's are the same colour).
        private int[] magicFrameMod;

        @Override
        protected String name() {
            return "qa_inventory_tooltips";
        }

        @Override
        protected void steps() {
            then(1, () -> {
                items[0] = new Item(ItemBase.PLATE_VEST);
                items[1] = ItemGenerator.rolls(ItemBase.RUSTED_SWORD, Rarity.MAGIC, 8, 1, 8101).get(0);
                items[2] = ItemGenerator.rolls(ItemBase.IRON_RING, Rarity.RARE, 8, 1, 8102).get(0);
                Item corner = ItemGenerator.rolls(ItemBase.IRON_RING, Rarity.RARE, 8, 1, 8103).get(0);
                for (Item item : new Item[]{items[0], items[1], items[2], corner}) {
                    item.identify();
                }
                for (int i = 0; i < 3; i++) {
                    put(items[i], cells[i].x, cells[i].y);
                }
                put(corner, Inventory.COLUMNS - 1, Inventory.ROWS - 1);
                for (int i = 0; i < 3; i++) {
                    note("item " + KINDS[i] + ": " + String.join(" | ", shownText(items[i])));
                }
            });
            for (int i = 0; i < 3; i++) {
                int index = i;
                then(1, () -> mouseOn(panel.cellCentre(cells[index].x, cells[index].y)));
                then(3, () -> {
                    tips[index] = ItemTooltip.getLastDrawn();
                    FrameCapture.request(name() + "_" + KINDS[index]);
                });
            }
            then(1, () -> mouseOn(panel.cellCentre(Inventory.COLUMNS - 1, Inventory.ROWS - 1)));
            then(3, () -> {
                Rectangle tip = ItemTooltip.getLastDrawn();
                FrameCapture.request(name() + "_corner");
                if (tip == null) {
                    note("AC5 last cell: no tooltip drawn  <-- WRONG");
                } else {
                    boolean inside = tip.x >= 0 && tip.y >= 0 && tip.x + tip.width <= Engine.Config.GAME_WIDTH
                            && tip.y + tip.height <= Engine.Config.GAME_HEIGHT;
                    note("AC5 tooltip of the rare ring in the last cell (11,4), mouse at " + game.getMouse().getX() + ","
                            + game.getMouse().getY() + ": left " + tip.x + ", top " + tip.y + ", right "
                            + (tip.x + tip.width) + ", bottom " + (tip.y + tip.height) + " (screen 1920 x 1080) -> "
                            + "inside the screen = " + inside);
                }
            });
            then(2, () -> {
                measureTooltips();
                composeTooltips();
            });
            // The compare of the scenario: our magic tooltip's shot against the real magic frame,
            // the crop around each tooltip and the item under it; the normal and the rare against
            // their own frames in two more compares.
            then(2, () -> QaHud.writeCompare(name(), name(), QaInvTips.FRAME,
                    new int[][]{tipCrop(tips[1], QaInvTips.REF_MAGIC, 70)}, null));
            then(2, () -> QaHud.writeCompare(name() + "_normal", name() + "_normal", QaInvTips.NORMAL_FRAME,
                    new int[][]{tipCrop(tips[0], QaInvTips.REF_NORMAL, 70)}, null));
            then(2, () -> QaHud.writeCompare(name() + "_rare", name() + "_rare", QaInvTips.RARE_FRAME,
                    new int[][]{tipCrop(tips[2], QaInvTips.REF_RARE, 20)}, null));
            then(1, () -> mouseOn(panel.cellCentre(cells[2].x, cells[2].y)));
            speed("qa_inventory_tooltips: 300 updates, inventory open, the rare ring's tooltip showing");
            then(1, this::writeDifferences);
        }

        // AC5: each tooltip's box, header height, name and modifier colours (read on our shot the way
        // they are read on the real frame), against the frame's values.
        private void measureTooltips() {
            for (int i = 0; i < 3; i++) {
                java.awt.image.BufferedImage shot = QaHud.saved(name() + "_" + KINDS[i]);
                Rectangle tip = tips[i];
                if (shot == null || tip == null) {
                    note("AC5 " + KINDS[i] + ": no shot or no tooltip  <-- WRONG");
                    continue;
                }
                int header = ItemTooltip.headerHeightOf(items[i]);
                int[] name = i == 2 ? yellowest(shot, tip.x, tip.y, tip.width, header)
                        : nameColour(shot, tip.x, tip.y, tip.width, header);
                int[] mod = QaInv.bluest(shot, new Rectangle(tip.x, tip.y + header, tip.width, tip.height - header));
                int[] ref = QaInvTips.refOf(i);
                String common = String.format(java.util.Locale.ROOT, "AC5 %s tooltip (%s): ours box %d x %d at %d,%d, "
                                + "header %d px, name %s (%s in the middle half of the header), modifiers %s "
                                + "(bluest under the header)", KINDS[i], items[i].getName(), tip.width, tip.height, tip.x,
                        tip.y, header, QaHud.rgb(name), i == 2 ? "yellowest" : "brightest", QaHud.rgb(mod));
                java.awt.image.BufferedImage still = QaInvTips.frameOf(i).load(System.getProperty("capture.dir"));
                if (still == null) {
                    note(common + "; real: the frame " + QaInvTips.frameOf(i).caption() + " could not be read  <-- WRONG");
                } else {
                    int[] refNameColour = i == 2 ? yellowest(still, ref[0], ref[1], ref[2], ref[4])
                            : nameColour(still, ref[0], ref[1], ref[2], ref[4]);
                    // The rare frame's modifiers: above the streamer's camera, which covers its bottom right.
                    int modBottom = i == 2 ? QaInvTips.RARE_MOD_BOTTOM : ref[1] + ref[3];
                    int[] refMod = QaInv.bluest(still, new Rectangle(ref[0], ref[1] + ref[4], ref[2],
                            modBottom - ref[1] - ref[4]));
                    if (i == 1) {
                        magicFrameMod = refMod;
                    }
                    double width = 100.0 * (tip.width - ref[2]) / ref[2];
                    boolean hasMods = !ItemTooltip.modLinesOf(items[i], player).isEmpty();
                    note(String.format(java.util.Locale.ROOT, "%s; real frame box %d x %d at %d,%d, header %d px, name %s, "
                                    + "modifiers %s (%s; %s) -> header %+d px (within 10 %% = %b), name colour within 25 = "
                                    + "%b, modifier colour within 25 = %b; whole-box width %+.1f %% and height %+.1f %% "
                                    + "for the record only (the two boxes hold different texts: the width is judged on "
                                    + "the same text in the next line)", common, ref[2], ref[3], ref[0], ref[1], ref[4],
                            QaHud.rgb(refNameColour), QaHud.rgb(refMod), QaInvTips.frameOf(i).caption(), QaInvTips.HOW,
                            header - ref[4], Math.abs(header - ref[4]) <= ref[4] / 10.0,
                            QaInv.close(name, refNameColour, 25), !hasMods || QaInv.close(mod, refMod, 25), width,
                            100.0 * (tip.height - ref[3]) / ref[3]));
                    if (i == 2) {
                        int line = sameLineWidth(QaInvTips.RARE_LINE);
                        double gap = 100.0 * (line - QaInvTips.RARE_LINE_WIDTH) / QaInvTips.RARE_LINE_WIDTH;
                        note(String.format(java.util.Locale.ROOT, "AC5 rare tooltip width on the same text: the frame's "
                                        + "widest whole line '%s' is %d px wide on the frame (x 1123-1526, read by eye at "
                                        + "x8), ours %d px -> %+.1f %% (within 10 = %b; the frame's box is set by its "
                                        + "Alt-view lines, so one line is compared, not the box)", QaInvTips.RARE_LINE,
                                QaInvTips.RARE_LINE_WIDTH, line, gap, Math.abs(gap) <= 10));
                        // The frame's white text keeps its full brightness, its thin blue strokes don't.
                        int[] white = QaHud.brightest(still, QaInvTips.RARE_WHITE_LINE);
                        int[] magicMod = magicFrameMod == null ? QaInv.rgbOf(QaInvTips.MOD) : magicFrameMod;
                        note("AC5 rare frame's modifier blue: its white line 'Item Level: 86' peaks at "
                                + QaHud.rgb(white) + ", so the still is not dimmed; its blue lines peak at "
                                + QaHud.rgb(refMod) + ", " + (magicMod[2] - refMod[2]) + " lower in blue than the "
                                + "magic frame's (a video keeps colour at half resolution, which washes out "
                                + "thin coloured letters: white has no colour to lose). The game draws every rarity's "
                                + "modifiers in the same blue: ours " + QaHud.rgb(mod) + " against the magic frame's "
                                + QaHud.rgb(magicMod) + " within 25 = " + QaInv.close(mod, magicMod, 25)
                                + "; against this frame's own washed-out blue: within 25 = " + QaInv.close(mod, refMod, 25)
                                + " (ours kept at the game's one blue)");
                    } else {
                        int same = sameTextWidth(i);
                        double sameGap = 100.0 * (same - ref[2]) / ref[2];
                        note(String.format(java.util.Locale.ROOT, "AC5 %s tooltip width on the same text (the frame's "
                                        + "own: %s): ours %d px, real %d px -> %+.1f %% (within 10 = %b)", KINDS[i],
                                String.join(" | ", QaInvTips.textOf(i)), same, ref[2], sameGap, Math.abs(sameGap) <= 10));
                    }
                }
                Rectangle item = panel.cellBox(cells[i].x, cells[i].y);
                int itemCentre = item.x + item.width * items[i].getWidth() / 2;
                note("AC5 " + KINDS[i] + " tooltip placement: the item's cells start at " + item.x + "," + item.y
                        + " (centre x " + itemCentre + "); the box's centre x " + (tip.x + tip.width / 2) + ", its bottom "
                        + (tip.y + tip.height) + " (the game: centred over the item, the bottom on the item's top edge; "
                        + "kept inside the screen)");
            }
        }

        // How wide we draw one body line.
        private static int sameLineWidth(String line) {
            java.awt.image.BufferedImage scratch = new java.awt.image.BufferedImage(1, 1,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = scratch.createGraphics();
            int width = ItemTooltip.lineWidth(new Engine.Canvas(g), line);
            g.dispose();
            return width;
        }

        // The lines an item's box shows under its name, in order (the kind line only where drawn).
        private java.util.List<String> shownText(Item item) {
            java.util.List<String> lines = new java.util.ArrayList<>();
            lines.add(item.getShownName());
            for (ItemTooltip.ShownLine line : ItemTooltip.shownLinesOf(item, player)) {
                lines.add(line.text());
            }
            if (!ItemTooltip.kindLineShown(item, player)) {
                lines.remove(1);
            }
            return lines;
        }

        // A compare crop {x, y, w, h, real x, real y, 0, 0}: the same size around our tooltip and the
        // real one, both centred, their bottoms (plus the item under them) at the crop's bottom.
        private static int[] tipCrop(Rectangle tip, int[] ref, int below) {
            Rectangle ours = tip == null ? new Rectangle(1300, 300, 300, 200) : tip;
            int w = Math.min(1900, Math.max(ours.width, ref[2]) + 40);
            int h = Math.min(1060, Math.max(ours.height, ref[3]) + below + 20);
            int ox = Math.max(0, Math.min(1920 - w, ours.x + ours.width / 2 - w / 2));
            int oy = Math.max(0, Math.min(1080 - h, ours.y + ours.height + below - h));
            int rx = Math.max(0, Math.min(1920 - w, ref[0] + ref[2] / 2 - w / 2));
            int ry = Math.max(0, Math.min(1080 - h, ref[1] + ref[3] + below - h));
            // Eight numbers: writeCompare takes the real side's place from the 5th and 6th.
            return new int[]{ox, oy, w, h, rx, ry, 0, 0};
        }

        // Our box's width for the real frame's name and lines (the first is the name).
        private static int sameTextWidth(int kind) {
            java.util.List<String> text = QaInvTips.textOf(kind);
            java.awt.image.BufferedImage scratch = new java.awt.image.BufferedImage(1, 1,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = scratch.createGraphics();
            int width = ItemTooltip.boxWidthFor(new Engine.Canvas(g), kind == 0 ? Rarity.NORMAL : Rarity.MAGIC,
                    text.get(0), text.subList(1, text.size()));
            g.dispose();
            return width;
        }

        // A tooltip name's colour: the brightest pixel in the middle half of the header (its ends
        // carry the header's ornaments).
        private static int[] nameColour(java.awt.image.BufferedImage image, int x, int y, int width, int header) {
            return QaHud.brightest(image, new Rectangle(x + width / 4, y + 4, width / 2, header - 8));
        }

        // A rare name's colour: the yellowest pixel in the middle half of the header (the brightest
        // one is a near-white edge of a letter on the video still).
        private static int[] yellowest(java.awt.image.BufferedImage image, int x, int y, int width, int header) {
            int[] best = {0, 0, 0};
            int bestScore = Integer.MIN_VALUE;
            for (int py = y + 4; py < y + header - 4; py++) {
                for (int px = x + width / 4; px < x + width * 3 / 4; px++) {
                    int rgb = image.getRGB(px, py);
                    int r = rgb >> 16 & 255;
                    int g = rgb >> 8 & 255;
                    int b = rgb & 255;
                    int score = r + g - 2 * b;
                    if (r + g > 360 && score > bestScore) {
                        bestScore = score;
                        best = new int[]{r, g, b};
                    }
                }
            }
            return best;
        }

        // qa_inventory_tooltips_all.png: the three tooltips side by side, each crop of its own shot.
        private void composeTooltips() {
            java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(1920, 1080,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = out.createGraphics();
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 22));
            int x = 10;
            for (int i = 0; i < 3; i++) {
                java.awt.image.BufferedImage shot = QaHud.saved(name() + "_" + KINDS[i]);
                Rectangle tip = tips[i];
                if (shot == null || tip == null) {
                    continue;
                }
                Rectangle cell = panel.cellBox(cells[i].x, cells[i].y);
                int left = Math.max(0, Math.min(tip.x, cell.x) - 10);
                int top = Math.max(0, tip.y - 10);
                int right = Math.min(1920, Math.max(tip.x + tip.width, cell.x + cell.width * items[i].getWidth()) + 10);
                int bottom = Math.min(1080, cell.y + cell.height * items[i].getHeight() + 10);
                int width = Math.min(right - left, 620);
                int height = Math.min(bottom - top, 1000);
                g.drawImage(shot.getSubimage(left, top, width, height), x, 40, null);
                g.setColor(java.awt.Color.WHITE);
                g.drawString(KINDS[i], x, 28);
                x += width + 20;
            }
            g.setColor(java.awt.Color.WHITE);
            g.drawString("Cut from qa_inventory_tooltips_normal.png, _magic.png and _rare.png (one hovered item each)",
                    10, 1060);
            g.dispose();
            FrameCapture.save(name() + "_all", out);
            // The scenario's own picture: a whole screen as the game shows it, one item hovered (the
            // game shows one tooltip at a time), the magic one as in the real frame.
            java.awt.image.BufferedImage magic = QaHud.saved(name() + "_magic");
            if (magic != null) {
                FrameCapture.save(name(), magic);
            }
            note(name() + ".png: the whole screen with the magic sword hovered (the same frame as " + name()
                    + "_magic.png); " + name() + "_normal.png and _rare.png: the same with the normal and the rare item "
                    + "hovered; " + name() + "_all.png: the three tooltips side by side, each cut from its own shot");
        }

        // AC6: what a player would see differ, and what became of it.
        private void writeDifferences() {
            for (int i = 0; i < QaInvTips.DIFFERENCES.length; i++) {
                FrameCapture.note("AC6 difference " + (i + 1) + ": " + QaInvTips.DIFFERENCES[i]);
            }
        }
    }

    // The real tooltip frames (spec 081 AC5) and the difference list (AC6).
    static final class QaInvTips {
        static final QaHud.Real FRAME = new QaHud.Real("YouTube 5JIktdFO2Ek at 2:00 (native 1080p; still 20-260-20/f006): "
                + "the inventory open, the magic 'Spiny Leather Belt of Thick Skin' hovered, its tooltip centred above it",
                null, "5JIktdFO2Ek", "20-260-20/f006.png");
        static final QaHud.Real NORMAL_FRAME = new QaHud.Real("YouTube y-sWDickAD8 at 2:35 (native 1080p; still "
                + "20-190-15/f010): the normal 'Heavy Belt' hovered in the bag", null, "y-sWDickAD8", "20-190-15/f010.png");
        static final QaHud.Real RARE_FRAME = new QaHud.Real("YouTube Y0Vw2i-m2uc at 2:00 (native 1080p; still "
                + "60-300-60/f002): the identified rare 'Cataclysm Guardian' Triumphant Lamellar hovered in the "
                + "inventory, shown with the Alt key's modifier details; the streamer's camera covers its bottom right",
                null, "Y0Vw2i-m2uc", "60-300-60/f002.png");
        static final String HOW = "boxes read by eye at x2 zoom on the stills, +-2 px; colours read by the scenario on "
                + "the stills the same way as on ours";
        // {x, y, width, height, header height} of the real normal, magic and rare tooltips at 1080p
        // (the rare's box from its frame's outer edge, x 1081-1567, y 180-640; its two-line header
        // 180-239).
        static final int[] REF_NORMAL = {1390, 697, 290, 100, 32};
        static final int[] REF_MAGIC = {1216, 434, 427, 154, 32};
        static final int[] REF_RARE = {1081, 180, 486, 460, 59};
        // The rare frame's modifier colour is read above y 560 (the camera covers the box below).
        static final int RARE_MOD_BOTTOM = 560;
        // The rare frame's white 'Item Level: 86' line.
        static final Rectangle RARE_WHITE_LINE = new Rectangle(1270, 298, 120, 22);
        // The rare frame's widest whole line (as the Alt view writes it, with its roll range), and
        // its width on the frame.
        static final String RARE_LINE = "13(12-13)% increased Stun and Block Recovery";
        static final int RARE_LINE_WIDTH = 403;
        static final java.awt.Color MOD = new java.awt.Color(136, 136, 255);

        static int[] refOf(int kind) {
            return kind == 0 ? REF_NORMAL : kind == 1 ? REF_MAGIC : REF_RARE;
        }

        static QaHud.Real frameOf(int kind) {
            return kind == 0 ? NORMAL_FRAME : kind == 1 ? FRAME : RARE_FRAME;
        }

        // The text of the real frames' tooltips (read on the stills): the name, then the lines.
        static java.util.List<String> textOf(int kind) {
            return kind == 0 ? java.util.List.of("Heavy Belt", "Requires Level 8", "+25 to Strength")
                    : java.util.List.of("Spiny Leather Belt of Thick Skin", "Requires Level 8", "+36 to maximum Life",
                    "13% increased Stun and Block Recovery", "Reflects 6 Physical Damage to Melee Attackers");
        }

        static final String[] DIFFERENCES = {
                "Mana number over the bag: with the inventory open, 'Mana: 47/47' sat over the bag's last row; the "
                        + "game leaves it out while the inventory is open (YouTube 5JIktdFO2Ek at 1:20 and 2:00). Fixed: "
                        + "Hud.setManaTextCovered, set by ZoneScene while the inventory is open (qa_inventory_kit.png).",
                "Title: 'Inventory' in 28 px sans-serif, mixed case, 113 px wide; the game's is in small capitals 18 "
                        + "px high, 123 px wide. Fixed: InventoryPanel.TEXT_SIZE 28 -> 26 in GameFont small capitals "
                        + "(114 x 17 px, AC1 line).",
                "Close button: 27 px at y 45; the game's is 30 px at y 52. Fixed: CLOSE_SCALE 0.75 (Window.closeScale), "
                        + "CLOSE_RIGHT 31, CLOSE_TOP 76 picture px (AC1: now 30 px at 1869,52, the real box).",
                "Equipment slots: the click boxes were 6-15 % smaller than the frames (amulet, rings, belt -15 %); the "
                        + "game takes a click on the frame. Fixed: EquipmentSlot boxes = the frames' outer edges in "
                        + "InventoryPanelUpperBackground (e.g. AMULET 598,187,75,74 -> 591,178,89,89; MAIN_HAND "
                        + "100,50,153,308 -> 93,42,167,323), all within 4 px and 3.4 % of the real frames (AC1 lines).",
                "Gold: a 23 px market icon, the number near white rgb(220,214,200) in 20 px sans-serif, the strip "
                        + "from x 1271; the game's: a coin pile 18 x 13, the number gold rgb(205,176,88) with 12 px "
                        + "digits, the strip from x 1263. Fixed: the Gold item's own picture (ItemVisualIdentity "
                        + "CurrencyGoldCoin, row 15042: Art/2DItems/Currency/Ruthless/CoinPileTier2.dds) at 22 px, "
                        + "GOLD_TEXT rgb(205,176,88) in 18 px serif, GOLD_LEFT 20 -> 9, GOLD_RIGHT 196 -> 192, "
                        + "COIN_INSET 4 -> 6 (AC4: 2.8 px from the real place against its coin).",
                "Bag grid lines: rgb(30,23,16), half the real colour, the 1 px edge of InventorySquare blurred when "
                        + "the whole panel was shrunk; the game's rgb(64,52,37). Fixed: the cells drawn at screen size, "
                        + "1 px apart on a backing of the real lines' colour (InventoryPanel.GRID_LINE; AC3 line).",
                "Item backings: grey, blue or yellow by rarity over the whole item; the game's: one dark blue "
                        + "rgb(4,4,29) for every item, dark red rgb(43,4,4) when the character can't use it, cell by "
                        + "cell with the grid's lines across. Fixed: ITEM_BACK, UNUSABLE_BACK, backOf (AC4 lines, "
                        + "qa_inventory_kit.png).",
                "Equipped items: a grey plate rgb(26,26,32) in the slot; the game's slot stays near black "
                        + "rgb(9,12,11) behind the item, the silhouette hidden. Fixed: EQUIPPED_BACK rgb(8,8,10).",
                "Sockets: drawn on every item all the time; on the real picture neither the equipped sword nor the "
                        + "one in the bag shows its sockets (they show on the item under the mouse). Fixed: only the "
                        + "hovered item's sockets (qa_inventory_kit.png against qa_inventory_kit_sockets.png). The game "
                        + "also has an option to show them always (seen in YouTube AwLjj-g-aK4 at 1:25): not added.",
                "Stack count: 22 px sans-serif; the game's: serif digits 13 px high. Fixed: COUNT_SIZE 22 -> 18 serif, "
                        + "digits 12 px at +4,+4 of the cell (AC4 line).",
                "Tooltip size: name 30 px and lines 26 px sans-serif 34 px apart, header 55 / 88 px, the magic sword's "
                        + "box 511 px wide; the game's: small capitals (name capitals 13 px, lines 11.5 px) 23.5 px "
                        + "apart, header 32 px. Fixed: ItemTooltip NAME_SIZE 20, TEXT_SIZE 19 small capitals, LINE 23, "
                        + "SECTION_GAP 6, header pictures at 32/55 (AC5 lines).",
                "Tooltip place: 24 px right of the cursor and 12 px above it; the game's is centred over the item, "
                        + "its bottom on the item's top edge. Fixed: ItemTooltip.drawOver from ZoneScene with "
                        + "InventoryPanel.itemBoxAt (AC5 placement lines).",
                "Requirements line: all white; the game writes the words grey and the numbers white. Fixed (the "
                        + "numbers not met stay red).",
                "Tooltip first line: ours showed the item's kind in grey ('Body Armour', 'Ring') on every box, which made "
                        + "the boxes a line taller than the game's; the game writes a class line for weapons (and a gem's "
                        + "tags) only: the real Heavy Belt, Spiny Leather Belt and Triumphant Lamellar boxes start with "
                        + "their properties. Fixed: ItemTooltip.kindLineShown leaves it out for armour, shields, belts, "
                        + "rings, amulets and flasks (the text lists other scenarios read are unchanged; the 'item' "
                        + "lines above list what the boxes show).",
                "Gold strip: a see-through black plate with no edge; the game's has a thin dull-gold edge. No piece "
                        + "for the strip was found in the atlas index (cut_ui_piece.py --find "
                        + "'gold|coin|money|strip|plate|TextBox|InputBox|Field|Counter|Amount|Currency'). Fixed as "
                        + "near as it goes: the plate kept, with a 1 px edge in the real edge's colour "
                        + "(InventoryPanel.GOLD_FRAME; AC4 line).",
                "Font: the game's Fontin is not in the project. Not fixable: no font file may be added; Java's serif "
                        + "in small capitals (GameFont) stands in, a little narrower (the lines drawn at 19 px).",
                "Inventory / Cosmetics tabs and the I / II weapon swap buttons: left out (the project has neither; "
                        + "spec 081 out of scope).",
                "Rare tooltip header: ours 51 px high (the 88 px two-line piece at the single-line 32/55 scale); "
                        + "the game's 59 px (a real identified rare, YouTube Y0Vw2i-m2uc at 2:00). Fixed: "
                        + "ItemTooltip.TWO_LINE_HEADER_SCALE 59/88 for the rare and unique headers (AC5 rare line; "
                        + "qa_inventory_tooltips_rare_compare.png).",
                "World labels under tooltips: the normal tooltip, centred over a Plate Vest in the bag's first "
                        + "columns, reached left of the panel over the world, where an NPC's name showed faintly "
                        + "through its see-through body. In the game too a tooltip stays centred over its item (and so "
                        + "can reach over the world); the scenario now puts its items where each tooltip stays over "
                        + "the panel (qa_inventory_tooltips_normal.png). The body's slightly see-through black is kept.",
                "Title bar: 84 px high against the real header's 90 (-6.7 %, within AC1's 8 %). Left as is.",
        };
    }
}
