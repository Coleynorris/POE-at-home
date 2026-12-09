package scenarios;

import Exile.items.BaseData;
import Exile.items.GoldPrices;
import Exile.items.Inventory;
import Exile.ui.InventoryPanel;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.ui.ItemTooltip;
import Exile.ui.NpcTalkPanel;
import Exile.items.Rarity;
import Exile.ui.VendorBuyPanel;
import Exile.items.VendorStock;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 045-vendor-buy:
// Buying weapons and armour from Tarkleigh with gold.
public final class Spec045VendorBuy {
    private Spec045VendorBuy() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("vendor_buy_window", VendorBuyWindow::new);
        registry.register("vendor_buy_purchase", VendorBuyPurchase::new);
    }

    // Spec 045: Tarkleigh's purchase window and gold. A new game (level 1) in Lioneye's Watch,
    // the bag emptied, the player near Tarkleigh.
    abstract static class VendorBuyScript extends VendorSellScript {
        protected VendorBuyPanel shop;
        // Frame times from the click on "Purchase Items" (AC10: none over 50 ms while it opens).
        protected final java.util.List<Double> buyOpenFrames = new java.util.ArrayList<>();

        // A click on Tarkleigh (walks up, the list opens), then a click on "Purchase Items".
        protected void openBuyWindow(String label) {
            then(5, () -> pointAtNpc(npc(TARKLEIGH)));
            click();
            thenWhen(() -> zone.getTalkPanel().getList() != null, 5, () ->
                    note(label + ": Tarkleigh's list open, rows: " + options()));
            then(1, () -> {
                shop = zone.getBuyPanel();
                NpcTalkPanel.MenuRow row = zone.getTalkPanel().getList().row("Purchase Items");
                java.awt.Point at = centre(row.bounds());
                game.getMouse().placeAt(at.x, at.y);
                buyOpenFrames.clear();
                gathering = buyOpenFrames;
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> shop.isOpen(), 30, () -> {
                note(String.format(java.util.Locale.ROOT, "%s: purchase window open = %b (vendor %s), inventory open = %b,"
                                + " talk window open = %b, talk list shown = %b", label, shop.isOpen(), shop.getVendorName(),
                        zone.isInventoryOpen(), zone.getTalkPanel().isOpen(), zone.getTalkPanel().getList() != null));
                game.getMouse().placeAt(1100, 300);
            });
            then(1, () -> {
                gathering = null;
                note(String.format(java.util.Locale.ROOT, "AC10 %s: frames from the click on \"Purchase Items\" to 30"
                                + " updates after the window opened: %d, slowest %.2f ms (under 50 = %b)", label,
                        buyOpenFrames.size(), slowest(buyOpenFrames), slowest(buyOpenFrames) < 50));
            });
        }

        // The first stocked item of a base, or null.
        protected Inventory.Placed stocked(ItemBase base) {
            for (Inventory.Placed placed : shop.getStock().getItems()) {
                if (placed.item().getBase() == base) {
                    return placed;
                }
            }
            return null;
        }

        // The Driftwood Club, else the first Rusted Sword (the spec's item to hover and buy).
        protected Inventory.Placed clubOrSword() {
            Inventory.Placed placed = stocked(ItemBase.DRIFTWOOD_CLUB);
            return placed != null ? placed : stocked(ItemBase.RUSTED_SWORD);
        }

        protected static int dropLevel(Item item) {
            return item.getBase().getData().dropLevel();
        }

        protected String cursorItem() {
            Item held = bagPanel.getHeld();
            return held == null ? "none" : held.getName();
        }
    }

    // AC1-AC4, AC8-AC10 of spec 045.
    static class VendorBuyWindow extends VendorBuyScript {
        private double feetX;
        private double feetY;
        private Inventory.Placed hoverTarget;
        private final java.util.List<Double> sample = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "vendor_buy_window";
        }

        @Override
        protected void script() {
            toTarkleigh();
            then(1, () -> {
                player.setGold(500);
                note("level " + player.getLevel() + ", gold " + player.getGold() + ", bag " + bagContents());
            });
            openBuyWindow("AC1");
            then(5, () -> {
                java.awt.Rectangle panel = new java.awt.Rectangle(shop.getLeft(), shop.getTop(), shop.getWidth(),
                        shop.getHeight());
                int inventoryLeft = zone.getInventoryLeft();
                note(String.format(java.util.Locale.ROOT, "AC1 purchase window at (%d, %d) %d x %d (docked left = %b, top = %b),"
                                + " art VendorBuy 1055 x 1098 at %.2f (field stretched to 12 rows), header VendorHeaderGeneric;"
                                + " title \"%s\"; line \"%s\"; tab \"%s\" (one tab); \"%s\" and the search box %s; inventory"
                                + " open = %b, its left edge x = %d; the window's right edge x = %d: overlap = %b; talk list"
                                + " gone = %b", panel.x, panel.y, panel.width, panel.height, panel.x == 0, panel.y == 0,
                        VendorBuyPanel.PICTURE_SCALE, shop.getVendorName(), VendorBuyPanel.SELECT_TEXT,
                        shop.getTab().getLabel(), VendorBuyPanel.HIGHLIGHT_TEXT, shop.searchBounds(), zone.isInventoryOpen(),
                        inventoryLeft, panel.x + panel.width, panel.x + panel.width > inventoryLeft,
                        zone.getTalkPanel().getList() == null && !zone.getTalkPanel().isOpen()));
                note("AC1 grid on the screen " + shop.gridBounds() + " (" + VendorBuyPanel.COLUMNS + " x "
                        + VendorBuyPanel.ROWS + " cells of " + String.format(java.util.Locale.ROOT, "%.2f",
                        InventoryPanel.cellSize()) + " px, the bag's)");
                stockNotes();
                int red = 0;
                for (Inventory.Placed placed : shop.getStock().getItems()) {
                    red += shop.isRed(placed.item()) ? 1 : 0;
                }
                note(String.format(java.util.Locale.ROOT, "AC2 items in the grid %d (at least 12 = %b): on blue cells %d, on"
                                + " red cells %d (level %d below their DropLevel); gold under the equipment reads \"%s\" (500 ="
                                + " %b)", shop.getStock().getItems().size(), shop.getStock().getItems().size() >= 12,
                        shop.getStock().getItems().size() - red, red, player.getLevel(), bagPanel.getLastGoldText(),
                        bagPanel.getLastGoldText().equals("500")));
                FrameCapture.request("vendor_buy_window");
            });
            // AC3: the mouse on the Driftwood Club (or the first Rusted Sword).
            then(2, () -> {
                hoverTarget = clubOrSword();
                java.awt.Point at = shop.itemCentre(hoverTarget);
                game.getMouse().placeAt(at.x, at.y);
            });
            then(5, () -> {
                Item item = hoverTarget.item();
                BaseData data = item.getBase().getData();
                note("AC3 mouse on the stocked " + item.getName() + " @" + hoverTarget.column() + "," + hoverTarget.row()
                        + " (hovered by the window = " + (shop.itemAt(game.getMouse().getX(), game.getMouse().getY()) == item)
                        + "); tooltip lines " + ItemTooltip.textOf(item, player) + " + \""
                        + ItemTooltip.costLine(GoldPrices.priceOf(item)) + "\"");
                note(String.format(java.util.Locale.ROOT, "AC3 E01 numbers of %s (item_bases.txt %s): damage %d-%d, %d ms per"
                                + " attack (%.2f per second), critical %.2f %%, range %d, requires level %d, %d Str; price"
                                + " %d gold = goldpricefromitemlevel %s unknown_0 for DropLevel %d", data.name(), data.sourceRows(),
                        data.damageMin(), data.damageMax(), data.speed(), 1000.0 / data.speed(), data.critical() / 100.0,
                        data.rangeMax(), data.dropLevel(), data.reqStr(), GoldPrices.priceOf(item),
                        GoldPrices.rowFor(data.dropLevel()), data.dropLevel()));
                FrameCapture.request("vendor_buy_hover");
            });
            // AC10: 300 updates with both panels open and the stock drawn, the mouse on the grid.
            then(1, () -> {
                java.awt.Point at = shop.itemCentre(shop.getStock().getItems().get(0));
                game.getMouse().placeAt(at.x, at.y);
                sample.clear();
                gathering = sample;
            });
            thenWhen(() -> sample.size() >= 301, 1, () -> {
                gathering = null;
                java.util.List<Double> frames = sample.subList(1, 301);
                note(frameTimeSummary("AC10 300 updates with both panels open and " + shop.getStock().getItems().size()
                        + " stocked items drawn", frames));
                note(frameLimits("AC10 both panels open, stock drawn", frames));
                game.getMouse().placeAt(1100, 300);
            });
            // AC9: five clicks on the window and the inventory beside it; none walks the player.
            noWalk("an empty cell of the stock grid", this::emptyStockCell);
            noWalk("the -1- tab", () -> shop.tabCentre());
            noWalk("the search box", () -> centre(shop.searchBounds()));
            noWalk("an empty cell of the inventory", () -> bagPanel.cellCentre(11, 4));
            noWalk("the close cross", () -> shop.closeCrossCentre());
            then(1, () -> note(String.format(java.util.Locale.ROOT, "AC9 after the five clicks: tab pressed %d times, nothing"
                            + " bought (gold %d, bag %d items, cursor %s); the close cross closed the window = %b and the"
                            + " inventory = %b", shop.getTab().getPresses(), player.getGold(), bag.getItems().size(),
                    cursorItem(), !shop.isOpen(), !zone.isInventoryOpen())));
            // AC4: the stock is the same when the window opens again.
            then(1, () -> note("AC4 stock before reopening: " + stockList()));
            openBuyWindow("reopen");
            then(2, () -> note("AC4 stock after reopening: " + stockList() + " (the same object = "
                    + (shop.getStock() == player.getWeaponStock()) + ")"));
            // AC8: thousands separators, drawn.
            then(1, () -> player.setGold(1250));
            then(3, () -> note("AC8 gold 1250 -> \"" + bagPanel.getLastGoldText() + "\" (drawn by InventoryPanel.drawGold;"
                    + " \"1,250\" = " + bagPanel.getLastGoldText().equals("1,250") + "); 999 -> \""
                    + InventoryPanel.goldText(999) + "\", 1000000 -> \"" + InventoryPanel.goldText(1000000) + "\""));
            then(1, () -> {
                player.setGold(500);
                note("AC8 gold before the zone change: " + player.getGold());
                shop.close();
                game.getMouse().placeAt(1100, 300);
                game.travelTo(STRAND);
            });
            thenWhen(() -> zone != null && STRAND.equals(game.getCurrentAreaId()), 10, () ->
                    note("AC8 in " + zone.getArea().getName() + " (through the loading screen): gold " + player.getGold()));
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 10, () -> {
                bagPanel = zone.getInventoryPanel();
                note("AC8 back in " + zone.getArea().getName() + ": gold " + player.getGold() + " (same = "
                        + (player.getGold() == 500) + ")");
                standFrom(npc(NESSA), 180);
            });
            // AC8: Nessa's "Purchase Items" still answers NOT_YET.
            then(5, () -> pointAtNpc(npc(NESSA)));
            click();
            thenWhen(() -> zone.getTalkPanel().getList() != null, 5, () -> {
                note("Nessa's list open, rows: " + options());
                NpcTalkPanel.MenuRow row = zone.getTalkPanel().getList().row("Purchase Items");
                java.awt.Point at = centre(row.bounds());
                game.getMouse().placeAt(at.x, at.y);
                game.getMouse().setLeftPressed(true);
            });
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(5, () -> {
                NpcTalkPanel.Speech speech = zone.getTalkPanel().getSpeech();
                note("AC8 nessa buy = " + (speech == null ? "(no speech)" : speech.getText()) + " (purchase window open = "
                        + zone.getBuyPanel().isOpen() + "; NOT_YET = " + (speech != null
                        && NpcTalkPanel.NOT_YET.equals(speech.getText())) + ")");
            });
        }

        // AC4: what the stock holds and the prices of six items of different levels.
        private void stockNotes() {
            VendorStock stock = shop.getStock();
            java.util.Set<String> classes = new java.util.TreeSet<>();
            int highest = 0;
            boolean allNormal = true;
            for (Inventory.Placed placed : stock.getItems()) {
                BaseData data = placed.item().getBase().getData();
                classes.add(data.itemClass());
                highest = Math.max(highest, data.dropLevel());
                allNormal &= placed.item().getRarity() == Rarity.NORMAL;
            }
            note("AC4 stock: item count " + stock.getItems().size() + " (24 = " + (stock.getItems().size() == 24)
                    + "), classes " + classes + ", highest DropLevel " + highest + " (level " + player.getLevel() + " + "
                    + VendorStock.LEVELS_ABOVE + " = " + stock.getHighestLevel() + ", equal = "
                    + (highest == stock.getHighestLevel()) + "), all normal = " + allNormal + "; left out (not built yet): "
                    + stock.getLeftOut());
            note("AC4 stock " + stockList());
            // Two of each level present (the stock of a level 1 character reaches DropLevel 3).
            java.util.Map<Integer, Integer> perLevel = new java.util.TreeMap<>();
            StringBuilder prices = new StringBuilder();
            int listed = 0;
            for (Inventory.Placed placed : stock.getItems()) {
                int level = dropLevel(placed.item());
                if (perLevel.getOrDefault(level, 0) >= 2 || listed >= 6) {
                    continue;
                }
                perLevel.merge(level, 1, Integer::sum);
                listed++;
                int price = GoldPrices.priceOf(placed.item());
                prices.append(prices.length() == 0 ? "" : "; ").append(placed.item().getName()).append(": DropLevel ")
                        .append(level).append(" -> ").append(price).append(" (goldpricefromitemlevel ")
                        .append(GoldPrices.rowFor(level)).append(" unknown_0 = ").append(GoldPrices.forLevel(level))
                        .append(", equal = ").append(price == GoldPrices.forLevel(level)).append(')');
            }
            note("AC4 prices: " + prices);
        }

        private String stockList() {
            StringBuilder text = new StringBuilder();
            for (Inventory.Placed placed : shop.getStock().getItems()) {
                text.append(text.length() == 0 ? "" : ", ").append(placed.item().getName()).append(" L")
                        .append(dropLevel(placed.item())).append(" @").append(placed.column()).append(',')
                        .append(placed.row()).append(shop.isRed(placed.item()) ? " red" : " blue");
            }
            return "[" + text + "]";
        }

        private java.awt.Point emptyStockCell() {
            java.awt.Rectangle grid = shop.gridBounds();
            double cell = InventoryPanel.cellSize();
            for (int row = VendorStock.ROWS - 1; row >= 0; row--) {
                for (int column = VendorStock.COLUMNS - 1; column >= 0; column--) {
                    if (shop.getStock().getGrid().at(column, row) == null) {
                        return new java.awt.Point((int) (grid.x + (column + 0.5) * cell), (int) (grid.y + (row + 0.5) * cell));
                    }
                }
            }
            throw new IllegalStateException("No empty cell in the stock");
        }

        // A click on a point; the player's feet before and 20 updates after.
        private void noWalk(String what, java.util.function.Supplier<java.awt.Point> at) {
            then(1, () -> {
                feetX = player.getFeetX();
                feetY = player.getFeetY();
            });
            clickOn(at);
            then(1, () -> {
                double moved = Math.hypot(player.getFeetX() - feetX, player.getFeetY() - feetY);
                note(String.format(java.util.Locale.ROOT, "AC9 click on %s at (%d, %d): player moved = %b (%.1f px),"
                                + " walk target %s", what, game.getMouse().getX(), game.getMouse().getY(), moved > 0.5, moved,
                        zone.getWalkTarget() == null ? "none" : "(" + Math.round(zone.getWalkTarget().getX()) + ", "
                                + Math.round(zone.getWalkTarget().getY()) + ")"));
            });
        }
    }

    // AC5-AC7 of spec 045: a purchase onto the cursor, one refused for want of gold, a Ctrl +
    // click into the bag and one refused for want of room.
    static class VendorBuyPurchase extends VendorBuyScript {
        private Inventory.Placed target;
        private Item targetItem;
        private int goldBefore;
        private int bagBefore;
        private int stockBefore;

        @Override
        protected String name() {
            return "vendor_buy_purchase";
        }

        @Override
        protected void script() {
            toTarkleigh();
            then(1, () -> player.setGold(500));
            openBuyWindow("open");
            // AC5: a plain click on a 36-gold item with 500 gold.
            then(2, () -> {
                target = clubOrSword();
                targetItem = target.item();
                goldBefore = player.getGold();
                stockBefore = shop.getStock().getItems().size();
                note("AC5 target " + targetItem.getName() + " @" + target.column() + "," + target.row() + ", DropLevel "
                        + dropLevel(targetItem) + ", price " + GoldPrices.priceOf(targetItem) + " gold");
            });
            clickOn(() -> shop.itemCentre(target));
            then(1, () -> {
                note(String.format(java.util.Locale.ROOT, "AC5 click: gold %d -> %d, cursor item = %s (the stocked one = %b),"
                                + " stock count %d -> %d (a new %s in its cell = %b)", goldBefore, player.getGold(),
                        cursorItem(), bagPanel.getHeld() == targetItem, stockBefore, shop.getStock().getItems().size(),
                        targetItem.getName(), shop.getStock().getGrid().at(target.column(), target.row()) != null
                                && shop.getStock().getGrid().at(target.column(), target.row()).item().getBase()
                                == targetItem.getBase()));
                bagBefore = bag.getItems().size();
                target = shop.getStock().getGrid().at(target.column(), target.row());
            });
            clickOn(() -> {
                java.awt.Point first = bagPanel.cellCentre(0, 0);
                java.awt.Point last = bagPanel.cellCentre(targetItem.getWidth() - 1, targetItem.getHeight() - 1);
                return new java.awt.Point((first.x + last.x) / 2, (first.y + last.y) / 2);
            });
            then(1, () -> note("AC5 the cursor item put in the bag: bag items " + bagBefore + " -> " + bag.getItems().size()
                    + " (in the bag = " + inBagNow(targetItem) + "), cursor item = " + cursorItem()));
            // AC6: the same click with 30 gold.
            then(1, () -> {
                player.setGold(30);
                goldBefore = player.getGold();
                bagBefore = bag.getItems().size();
            });
            clickOn(() -> shop.itemCentre(target));
            then(1, () -> {
                game.getMouse().placeAt(1100, 300);
                note(String.format(java.util.Locale.ROOT, "AC6 click with 30 gold: gold %d -> %d, cursor item = %s, refused ="
                                + " %s, bag items %d -> %d; red line \"%s\" shown", goldBefore, player.getGold(), cursorItem(),
                        shop.wasLastRefused() ? shop.getLastRefusal() : "no", bagBefore, bag.getItems().size(),
                        shop.getMessage()));
            });
            then(3, () -> {
                note("vendor_buy_poor.png: the line shown = \"" + shop.getMessage() + "\"");
                FrameCapture.request("vendor_buy_poor");
            });
            // AC7: Ctrl + click with 500 gold, straight into the bag.
            then(1, () -> {
                player.setGold(500);
                goldBefore = player.getGold();
                bagBefore = bag.getItems().size();
                game.getGamePad().press(KeyEvent.VK_CONTROL);
            });
            clickOn(() -> shop.itemCentre(target));
            then(1, () -> {
                game.getGamePad().release(KeyEvent.VK_CONTROL);
                note(String.format(java.util.Locale.ROOT, "AC7 Ctrl + click with 500 gold: bag items %d -> %d, gold %d -> %d,"
                                + " cursor item = %s, bought into the bag = %b", bagBefore, bag.getItems().size(), goldBefore,
                        player.getGold(), cursorItem(), shop.getLastBought() != null && inBagNow(shop.getLastBought())));
            });
            // AC7: the bag filled (60 cells' worth), Ctrl + click again.
            then(1, () -> {
                int filled = 0;
                while (bag.add(new Item(ItemBase.IRON_RING))) {
                    filled++;
                }
                int cells = 0;
                for (Inventory.Placed placed : bag.getItems()) {
                    cells += placed.item().getWidth() * placed.item().getHeight();
                }
                player.setGold(500);
                goldBefore = player.getGold();
                bagBefore = bag.getItems().size();
                note("AC7 bag filled with " + filled + " Iron Rings: " + bagBefore + " items covering " + cells + " of "
                        + Inventory.COLUMNS * Inventory.ROWS + " cells");
                game.getGamePad().press(KeyEvent.VK_CONTROL);
            });
            clickOn(() -> shop.itemCentre(target));
            then(1, () -> {
                game.getGamePad().release(KeyEvent.VK_CONTROL);
                game.getMouse().placeAt(1100, 300);
                note(String.format(java.util.Locale.ROOT, "AC7 Ctrl + click with a full bag: refused = %s, gold %d -> %d"
                                + " (unchanged = %b), bag items %d -> %d, cursor item = %s; red line \"%s\" shown",
                        shop.wasLastRefused() ? shop.getLastRefusal() : "no", goldBefore, player.getGold(), goldBefore == player.getGold(), bagBefore,
                        bag.getItems().size(), cursorItem(), shop.getMessage()));
            });
            then(3, () -> {
                note("vendor_buy_full.png: the line shown = \"" + shop.getMessage() + "\"");
                FrameCapture.request("vendor_buy_full");
            });
        }
    }
}
