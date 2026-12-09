package scenarios;

import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Inventory;
import Exile.ui.InventoryPanel;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.items.Rarity;
import Exile.ui.VendorSellPanel;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 041-vendor-sell:
// Selling items to a vendor for shards and fragments.
public final class Spec041VendorSell {
    private Spec041VendorSell() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("vendor_sell_window", VendorSellWindow::new);
        registry.register("vendor_sell_accept", VendorSellAccept::new);
    }

    // AC1-AC5, AC8, AC9 of spec 041.
    static class VendorSellWindow extends VendorSellScript {
        private Item sword;
        private Item magicHat;
        private Item rareVest;
        private Item magicGloves;
        private Item rareBoots;
        private Item ring;
        private Item amulet;
        private Item scroll;
        private Item flask;
        private Item gem;
        private Item wornHat;
        private double feetX;
        private double feetY;
        private final java.util.List<Double> sample = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "vendor_sell_window";
        }

        @Override
        protected void script() {
            toTarkleigh();
            then(1, () -> {
                // The bag of 10: normal, magic and rare, identified and not, a Scroll of Wisdom,
                // a flask and a gem; a helmet worn.
                sword = new Item(ItemBase.RUSTED_SWORD);
                magicHat = make(ItemBase.IRON_HAT, Rarity.MAGIC, true);
                rareVest = make(ItemBase.PLATE_VEST, Rarity.RARE, true);
                magicGloves = make(ItemBase.IRON_GAUNTLETS, Rarity.MAGIC, false);
                rareBoots = make(ItemBase.IRON_GREAVES, Rarity.RARE, false);
                ring = new Item(ItemBase.IRON_RING);
                amulet = make(ItemBase.CORAL_AMULET, Rarity.MAGIC, true);
                scroll = new Item(ItemBase.SCROLL_OF_WISDOM);
                flask = new Item(ItemBase.SMALL_LIFE_FLASK);
                gem = ItemGenerator.gem(GemType.HEAVY_STRIKE);
                for (Item item : new Item[]{sword, magicHat, rareVest, magicGloves, rareBoots, ring, amulet, scroll, flask,
                        gem}) {
                    if (!bag.add(item)) {
                        note("could not add " + item.getName() + "  <-- WRONG");
                    }
                }
                wornHat = make(ItemBase.IRON_HAT, Rarity.MAGIC, true);
                Item old = player.getEquipment().equip(EquipmentSlot.HELMET, wornHat);
                note("bag of " + bag.getItems().size() + ": " + bagContents() + "; helmet worn: " + describe(wornHat)
                        + " (replacing " + (old == null ? "nothing" : old.getName()) + ")");
            });
            openSellWindow("AC1");
            then(1, () -> {
                java.awt.Rectangle panel = new java.awt.Rectangle(vendor.getLeft(), vendor.getTop(), vendor.getWidth(),
                        vendor.getHeight());
                int inventoryLeft = zone.getInventoryLeft();
                note(String.format(java.util.Locale.ROOT, "AC1 sell window at (%d, %d) %d x %d (docked left = %b, top = %b),"
                                + " art VendorSell 1048 x 1084 at %.2f; title \"%s\"; tabs: %s (presses %d), %s; inventory"
                                + " open = %b, its left edge x = %d; the window's right edge x = %d: overlap = %b; talk"
                                + " list gone = %b", panel.x, panel.y, panel.width, panel.height, panel.x == 0,
                        panel.y == 0, VendorSellPanel.PICTURE_SCALE, vendor.getVendorName(),
                        vendor.getSellTab().getLabel() + " active", vendor.getSellTab().getPresses(),
                        vendor.getBuyTab().getLabel() + " inactive", zone.isInventoryOpen(), inventoryLeft,
                        panel.x + panel.width, panel.x + panel.width > inventoryLeft,
                        zone.getTalkPanel().getList() == null && !zone.getTalkPanel().isOpen()));
                note("AC1 grid on the screen " + vendor.gridBounds() + " (" + VendorSellPanel.COLUMNS + " x "
                        + VendorSellPanel.ROWS + " cells of " + String.format(java.util.Locale.ROOT, "%.2f",
                        InventoryPanel.cellSize()) + " px, the bag's), offer area " + vendor.offerBounds()
                        + ", Accept button " + vendor.getAcceptButton().bounds());
                note("AC3 empty grid: offer = " + vendor.describeOffer() + ", accept enabled = "
                        + vendor.getAcceptButton().isEnabled() + " (expected {} and false: "
                        + (vendor.getOffer().isEmpty() && !vendor.getAcceptButton().isEnabled()) + ")");
            });
            // AC8: five clicks on the window and the inventory beside it; none walks the player.
            noWalk("an empty grid cell", () -> vendor.cellCentre(6, 2));
            noWalk("the Buy tab", () -> centre(vendor.getBuyTab().bounds()));
            noWalk("the Sell tab", () -> centre(vendor.getSellTab().bounds()));
            noWalk("the Accept button (greyed, empty offer)", () -> centre(vendor.getAcceptButton().bounds()));
            noWalk("an empty cell of the inventory", () -> bagPanel.cellCentre(11, 4));
            then(1, () -> note(String.format(java.util.Locale.ROOT, "AC8 buy tab inert = %b (Buy pressed %d times; the sell"
                            + " window still open = %b, still on Sell, nothing bought: bag %d items, grid %d items)",
                    vendor.getBuyTab().getPresses() > 0 && vendor.isOpen() && bag.getItems().size() == 10
                            && vendor.getOffered().getItems().isEmpty(), vendor.getBuyTab().getPresses(), vendor.isOpen(),
                    bag.getItems().size(), vendor.getOffered().getItems().size())));
            // AC4: currency, a flask, a gem, then the worn helmet dropped on the grid.
            refusedDrop("Scroll of Wisdom", () -> scroll);
            refusedDrop("Small Life Flask", () -> flask);
            refusedDrop("Heavy Strike gem", () -> gem);
            clickOn(() -> bagPanel.slotCentre(EquipmentSlot.HELMET));
            then(1, () -> note("AC4 picked the worn helmet off its slot: held = "
                    + (bagPanel.getHeld() == wornHat) + ", from equipment = " + bagPanel.isHeldFromEquipment()));
            clickOn(() -> vendor.cellCentre(2, 1));
            then(1, () -> note(String.format(java.util.Locale.ROOT, "AC4 worn helmet dropped on the grid: refused = %b"
                            + " (\"%s\"), back on the helmet slot = %b, on the grid = %b, held = %b", vendor.wasLastRefused(),
                    vendor.getLastRefusal(), player.getEquipment().get(EquipmentSlot.HELMET) == wornHat,
                    !vendor.getOffered().getItems().isEmpty(), bagPanel.getHeld() != null)));
            // AC5: Ctrl + click a ring to the grid and back.
            then(1, () -> game.getGamePad().press(KeyEvent.VK_CONTROL));
            then(1, () -> note("AC5 before: bag items " + bag.getItems().size() + ", grid items "
                    + vendor.getOffered().getItems().size()));
            clickOn(() -> inBag(ring));
            then(1, () -> note("AC5 Ctrl + click on the Iron Ring in the bag: bag items " + bag.getItems().size()
                    + ", grid items " + vendor.getOffered().getItems().size() + ", offer = " + vendor.describeOffer()));
            clickOn(() -> {
                Inventory.Placed placed = vendor.getOffered().getItems().get(0);
                return onGrid(placed.item(), placed.column(), placed.row());
            });
            then(1, () -> {
                game.getGamePad().release(KeyEvent.VK_CONTROL);
                note("AC5 Ctrl + click on the ring on the grid: bag items " + bag.getItems().size() + ", grid items "
                        + vendor.getOffered().getItems().size() + " (bag items 10 -> 9 -> 10, grid items 0 -> 1 -> 0)");
            });
            // AC3: the offer for each case of the rule, built on the grid (test-only moves).
            offerCase("normal (Rusted Sword)", () -> new Item[]{sword}, 1, 0, 0);
            offerCase("magic identified (Iron Hat)", () -> new Item[]{magicHat}, 0, 1, 0);
            offerCase("rare identified (Plate Vest)", () -> new Item[]{rareVest}, 0, 0, 1);
            offerCase("magic unidentified (Iron Gauntlets)", () -> new Item[]{magicGloves}, 0, 2, 0);
            offerCase("rare unidentified (Iron Greaves)", () -> new Item[]{rareBoots}, 0, 0, 2);
            offerCase("mix of three (normal ring, magic identified amulet, rare unidentified boots)",
                    () -> new Item[]{ring, amulet, rareBoots}, 1, 1, 2);
            offerCase("mix of all seven sellable items", () -> new Item[]{sword, magicHat, rareVest, magicGloves,
                    rareBoots, ring, amulet}, 2, 4, 3);
            then(1, () -> note("AC3 empty grid again: offer = " + vendor.describeOffer() + ", accept enabled = "
                    + vendor.getAcceptButton().isEnabled()));
            // AC2: the Rusted Sword and the magic helmet put on the grid through clicks.
            clickOn(() -> inBag(sword));
            clickOn(() -> onGrid(sword, 1, 1));
            clickOn(() -> inBag(magicHat));
            clickOn(() -> onGrid(magicHat, 3, 1));
            then(1, () -> game.getMouse().placeAt(1100, 300));
            then(10, () -> {
                note("AC2 grid: " + gridContents() + "; offer = " + vendor.describeOffer() + " (expected {Scroll Fragment:"
                        + " 1, Transmutation Shard: 1, Alteration Shard: 0} = " + vendor.describeOffer().equals(
                        "{Scroll Fragment: 1, Transmutation Shard: 1, Alteration Shard: 0}") + "), icons shown: "
                        + vendor.getOffer().keySet() + ", accept enabled = " + vendor.getAcceptButton().isEnabled());
                note("vendor_sell_window.png: bag " + bag.getItems().size() + " items " + bagContents());
                FrameCapture.request("vendor_sell_window");
            });
            // AC5: closing with two items on the grid gives both back.
            then(5, () -> {
                note("AC5 before closing: bag items " + bag.getItems().size() + ", grid items "
                        + vendor.getOffered().getItems().size());
                game.getGamePad().press(KeyEvent.VK_ESCAPE);
            });
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(2, () -> note("AC5 Escape: sell window open = " + vendor.isOpen() + ", inventory open = "
                    + zone.isInventoryOpen() + ", bag items = " + bag.getItems().size() + " (sword back = "
                    + inBagNow(sword) + ", helmet back = " + inBagNow(magicHat) + "), grid items "
                    + vendor.getOffered().getItems().size()));
            // AC9: opened again from the list, 10 items offered, 300 updates measured.
            openSellWindow("AC9");
            then(1, () -> {
                Item[] extra = {new Item(ItemBase.IRON_RING), make(ItemBase.IRON_RING, Rarity.MAGIC, true),
                        make(ItemBase.IRON_RING, Rarity.RARE, false), new Item(ItemBase.CORAL_AMULET),
                        make(ItemBase.CORAL_AMULET, Rarity.MAGIC, false), make(ItemBase.CORAL_AMULET, Rarity.RARE, true),
                        new Item(ItemBase.RUSTIC_SASH), make(ItemBase.RUSTIC_SASH, Rarity.MAGIC, true),
                        new Item(ItemBase.IRON_GAUNTLETS), make(ItemBase.IRON_GREAVES, Rarity.MAGIC, true)};
                for (Item item : extra) {
                    vendor.getOffered().add(item);
                }
                // One move through the window so the offer follows (the ring goes on and back).
                vendor.offerFromBag(ring);
                vendor.returnToBag(ring);
                game.getMouse().placeAt(vendor.cellCentre(8, 3).x, vendor.cellCentre(8, 3).y);
                note("AC9 offered items " + vendor.getOffered().getItems().size() + ", offer = " + vendor.describeOffer());
                sample.clear();
                gathering = sample;
            });
            thenWhen(() -> sample.size() >= 301, 1, () -> {
                gathering = null;
                java.util.List<Double> frames = sample.subList(1, 301);
                note(frameTimeSummary("AC9 300 updates with both panels open and 10 offered items", frames));
                note(frameLimits("AC9 both panels open, 10 offered items", frames));
                FrameCapture.request("vendor_sell_window_ten");
            });
            then(2, () -> {
                vendor.close();
                note("closed: offered items back in the bag: bag items " + bag.getItems().size());
            });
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
                note(String.format(java.util.Locale.ROOT, "AC8 click on %s at (%d, %d): player moved = %b (%.1f px),"
                                + " click taken by a window = %b, walk target %s", what, game.getMouse().getX(),
                        game.getMouse().getY(), moved > 0.5, moved, zone.isOverWindow(game.getMouse().getX(),
                                game.getMouse().getY()), zone.getWalkTarget() == null ? "none" : "("
                                + Math.round(zone.getWalkTarget().getX()) + ", " + Math.round(zone.getWalkTarget().getY())
                                + ")"));
            });
        }

        // An item of the bag picked up and dropped on the grid: refused, back in its cell.
        private void refusedDrop(String what, java.util.function.Supplier<Item> item) {
            java.awt.Point[] cell = new java.awt.Point[1];
            then(1, () -> cell[0] = inBag(item.get()));
            clickOn(() -> cell[0]);
            then(1, () -> note("AC4 picked up the " + what + ": held = " + (bagPanel.getHeld() == item.get())));
            clickOn(() -> vendor.cellCentre(5, 2));
            then(1, () -> note(String.format(java.util.Locale.ROOT, "AC4 %s dropped on the grid: refused = %b (\"%s\"),"
                            + " still in the bag = %b (same cell = %b), on the grid = %b, held = %b; bag items %d", what,
                    vendor.wasLastRefused(), vendor.getLastRefusal(), inBagNow(item.get()),
                    inBagNow(item.get()) && inBag(item.get()).equals(cell[0]), !vendor.getOffered().getItems().isEmpty(),
                    bagPanel.getHeld() != null, bag.getItems().size())));
        }

        // Items moved onto the grid, the offer noted against the rule, the items moved back.
        private void offerCase(String label, java.util.function.Supplier<Item[]> chosen, int fragments, int transmutation,
                               int alteration) {
            then(2, () -> {
                Item[] items = chosen.get();
                for (Item item : items) {
                    vendor.offerFromBag(item);
                }
                String expected = "{Scroll Fragment: " + fragments + ", Transmutation Shard: " + transmutation
                        + ", Alteration Shard: " + alteration + "}";
                String offer = vendor.describeOffer();
                note("AC3 " + label + ": grid " + gridContents() + ": offer = " + offer + ", accept enabled = "
                        + vendor.getAcceptButton().isEnabled() + "; the rule gives " + expected + ": equal = "
                        + offer.equals(expected));
                for (Item item : items) {
                    vendor.returnToBag(item);
                }
            });
        }

        private String gridContents() {
            StringBuilder text = new StringBuilder();
            for (Inventory.Placed placed : vendor.getOffered().getItems()) {
                text.append(text.length() == 0 ? "" : ", ").append(describe(placed.item())).append(" @")
                        .append(placed.column()).append(',').append(placed.row());
            }
            return "[" + text + "]";
        }
    }

    // AC6, AC7 of spec 041: a normal and a magic item sold onto 4 Scroll Fragments and 19
    // Transmutation Shards; then a full bag refuses an offer that needs a new cell.
    static class VendorSellAccept extends VendorSellScript {
        private Item sword;
        private Item hat;
        private Item vest;
        private int itemsBefore;

        @Override
        protected String name() {
            return "vendor_sell_accept";
        }

        @Override
        protected void script() {
            toTarkleigh();
            then(1, () -> {
                bag.place(new Item(ItemBase.SCROLL_FRAGMENT, 4), 0, 0);
                bag.place(new Item(ItemBase.TRANSMUTATION_SHARD, 19), 1, 0);
                sword = new Item(ItemBase.RUSTED_SWORD);
                hat = make(ItemBase.IRON_HAT, Rarity.MAGIC, true);
                bag.add(sword);
                bag.add(hat);
                note("bag: " + bagContents());
            });
            openSellWindow("open");
            clickOn(() -> inBag(sword));
            clickOn(() -> onGrid(sword, 0, 0));
            clickOn(() -> inBag(hat));
            clickOn(() -> onGrid(hat, 2, 0));
            then(2, () -> {
                itemsBefore = bag.getItems().size() + vendor.getOffered().getItems().size();
                note("AC6 before Accept: bag " + bagContents() + " (" + bag.getItems().size() + " items), grid "
                        + vendor.getOffered().getItems().size() + " items, offer = " + vendor.describeOffer()
                        + "; fragments " + bag.count(ItemBase.SCROLL_FRAGMENT) + ", transmutation shards "
                        + bag.count(ItemBase.TRANSMUTATION_SHARD) + ", Scrolls of Wisdom "
                        + bag.count(ItemBase.SCROLL_OF_WISDOM) + ", Orbs of Transmutation "
                        + bag.count(ItemBase.ORB_OF_TRANSMUTATION));
            });
            clickOn(() -> centre(vendor.getAcceptButton().bounds()));
            then(1, () -> game.getMouse().placeAt(1100, 300));
            then(10, () -> {
                int sold = 2;
                int after = bag.getItems().size();
                note("AC6 after Accept: bag " + bagContents() + " (" + after + " items), grid "
                        + vendor.getOffered().getItems().size() + " items, offer = " + vendor.describeOffer()
                        + ", accept enabled = " + vendor.getAcceptButton().isEnabled());
                note(String.format(java.util.Locale.ROOT, "AC6 fragments 4 -> 5 turned into %d Scroll of Wisdom with %d"
                                + " fragments left (%b); transmutation shards 19 -> 20 turned into %d Orb of Transmutation with"
                                + " %d shards left (%b); sword gone = %b, helmet gone = %b",
                        bag.count(ItemBase.SCROLL_OF_WISDOM), bag.count(ItemBase.SCROLL_FRAGMENT),
                        bag.count(ItemBase.SCROLL_OF_WISDOM) == 1 && bag.count(ItemBase.SCROLL_FRAGMENT) == 0,
                        bag.count(ItemBase.ORB_OF_TRANSMUTATION), bag.count(ItemBase.TRANSMUTATION_SHARD),
                        bag.count(ItemBase.ORB_OF_TRANSMUTATION) == 1 && bag.count(ItemBase.TRANSMUTATION_SHARD) == 0,
                        !inBagNow(sword), !inBagNow(hat)));
                // Gained: 1 fragment and 1 shard, each landing on its stack (no new cell); each
                // full stack then became one scroll or orb in its own cell (stacks 2 -> 2).
                int gained = 0;
                note(String.format(java.util.Locale.ROOT, "AC6 items in the bag: before %d (2 stacks + 2 offered), sold %d,"
                                + " new cells %d: before - sold + gained = %d, bag now %d (equal = %b)", itemsBefore, sold,
                        gained, itemsBefore - sold + gained, after, itemsBefore - sold + gained == after));
                FrameCapture.request("vendor_sell_accept");
            });
            // AC7: a rare Plate Vest offered, then every free cell of the bag filled.
            then(2, () -> {
                vest = make(ItemBase.PLATE_VEST, Rarity.RARE, true);
                bag.add(vest);
            });
            clickOn(() -> inBag(vest));
            clickOn(() -> onGrid(vest, 0, 0));
            then(2, () -> {
                int filled = 0;
                while (bag.add(new Item(ItemBase.IRON_RING))) {
                    filled++;
                }
                itemsBefore = bag.getItems().size();
                note("AC7 bag filled with " + filled + " Iron Rings: " + itemsBefore + " items, free cells = "
                        + freeCells() + "; grid " + vendor.getOffered().getItems().size() + " items, offer = "
                        + vendor.describeOffer() + " (Alteration Shards: no stack of them in the bag, a new cell needed)");
            });
            clickOn(() -> centre(vendor.getAcceptButton().bounds()));
            then(1, () -> game.getMouse().placeAt(1100, 300));
            then(10, () -> {
                note(String.format(java.util.Locale.ROOT, "AC7 Accept with a full bag: accept refused = %b, bag unchanged = %b"
                                + " (%d -> %d items, vest still offered = %b, no Alteration Shard = %b), grid unchanged = %b"
                                + " (%d items), offer = %s, red line \"%s\" shown = %b", vendor.isNoRoomShown(),
                        bag.getItems().size() == itemsBefore, itemsBefore, bag.getItems().size(),
                        vendor.getOffered().getItems().size() == 1 && vendor.getOffered().getItems().get(0).item() == vest,
                        bag.count(ItemBase.ALTERATION_SHARD) == 0, vendor.getOffered().getItems().size() == 1,
                        vendor.getOffered().getItems().size(), vendor.describeOffer(), VendorSellPanel.NO_ROOM_TEXT,
                        vendor.isNoRoomShown()));
                FrameCapture.request("vendor_sell_accept_full");
            });
        }

        private int freeCells() {
            int free = 0;
            for (int column = 0; column < Inventory.COLUMNS; column++) {
                for (int row = 0; row < Inventory.ROWS; row++) {
                    if (bag.at(column, row) == null) {
                        free++;
                    }
                }
            }
            return free;
        }
    }
}
