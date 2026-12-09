package scenarios;

import Exile.items.Inventory;
import Exile.ui.InventoryPanel;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.NpcTalkPanel;
import Exile.items.Rarity;
import Exile.ui.VendorSellPanel;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.describe;

// Spec 041: selling to a vendor. In Lioneye's Watch, Tarkleigh's list opened by a click on
// him, then "Sell Items" clicked: the sell window on the left, the inventory on the right.
// Items move through the zone's real mouse path (a press held one update, then let go).
public abstract class VendorSellScript extends TownNpcScript {
    // Clicks far enough apart that two at one place never make a double click.
    private static final int CLICK_WAIT = 30;
    protected final ItemGenerator maker = new ItemGenerator(new java.util.Random(41));
    protected InventoryPanel bagPanel;
    protected Inventory bag;
    protected VendorSellPanel vendor;
    // Frame times from the click on "Sell Items" (AC9: none over 50 ms while it opens).
    protected final java.util.List<Double> openFrames = new java.util.ArrayList<>();

    // Goes to town, empties the bag (the script fills it), stands near Tarkleigh.
    protected void toTarkleigh() {
        then(1, () -> game.travelTo(TOWN));
        thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
            bagPanel = zone.getInventoryPanel();
            bag = player.getInventory();
            vendor = zone.getVendorPanel();
            for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
                bag.remove(placed.item());
            }
            note("in " + zone.getArea().getName() + ", npcs " + npcIds());
            standFrom(npc(TARKLEIGH), 180);
        });
    }

    // A click on Tarkleigh (walks up, the list opens), then a click on "Sell Items".
    protected void openSellWindow(String label) {
        then(5, () -> pointAtNpc(npc(TARKLEIGH)));
        click();
        thenWhen(() -> zone.getTalkPanel().getList() != null, 5, () ->
                note(label + ": Tarkleigh's list open, rows: " + options()));
        then(1, () -> {
            NpcTalkPanel.MenuRow row = zone.getTalkPanel().getList().row("Sell Items");
            java.awt.Point at = centre(row.bounds());
            game.getMouse().placeAt(at.x, at.y);
            openFrames.clear();
            gathering = openFrames;
            game.getMouse().setLeftPressed(true);
        });
        then(2, () -> game.getMouse().setLeftPressed(false));
        thenWhen(() -> vendor.isOpen(), 30, () -> {
            note(String.format(java.util.Locale.ROOT, "%s: sell window open = %b (vendor %s), inventory open = %b,"
                            + " talk window open = %b, talk list shown = %b", label, vendor.isOpen(),
                    vendor.getVendorName(), zone.isInventoryOpen(), zone.getTalkPanel().isOpen(),
                    zone.getTalkPanel().getList() != null));
            game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
        });
        then(1, () -> {
            gathering = null;
            StringBuilder first = new StringBuilder();
            for (int i = 0; i < Math.min(6, openFrames.size()); i++) {
                first.append(i == 0 ? "" : ", ").append(String.format(java.util.Locale.ROOT, "%.1f", openFrames.get(i)));
            }
            note(String.format(java.util.Locale.ROOT, "AC9 %s: frames from the click on \"Sell Items\" to 30 updates"
                            + " after the window opened: %d (first ones %s ms), slowest %.2f ms (under 50 = %b)", label,
                    openFrames.size(), first, slowest(openFrames), slowest(openFrames) < 50));
        });
    }

    protected static double slowest(java.util.List<Double> frames) {
        return frames.stream().mapToDouble(Double::doubleValue).max().orElse(0);
    }

    protected static java.awt.Point centre(java.awt.Rectangle box) {
        return new java.awt.Point(box.x + box.width / 2, box.y + box.height / 2);
    }

    // A click at a point given when the step runs.
    protected void clickOn(java.util.function.Supplier<java.awt.Point> at) {
        then(1, () -> {
            java.awt.Point point = at.get();
            game.getMouse().placeAt(point.x, point.y);
            game.getMouse().setLeftPressed(true);
        });
        then(CLICK_WAIT, () -> game.getMouse().setLeftPressed(false));
    }

    // The middle of an item's cells in the bag (the inventory on the screen).
    protected java.awt.Point inBag(Item item) {
        for (Inventory.Placed placed : bag.getItems()) {
            if (placed.item() == item) {
                java.awt.Point first = bagPanel.cellCentre(placed.column(), placed.row());
                java.awt.Point last = bagPanel.cellCentre(placed.column() + item.getWidth() - 1,
                        placed.row() + item.getHeight() - 1);
                return new java.awt.Point((first.x + last.x) / 2, (first.y + last.y) / 2);
            }
        }
        throw new IllegalStateException(item.getName() + " is not in the bag");
    }

    // The middle of where an item of that size goes on the grid with its top left cell there.
    protected java.awt.Point onGrid(Item item, int column, int row) {
        java.awt.Point first = vendor.cellCentre(column, row);
        java.awt.Point last = vendor.cellCentre(column + item.getWidth() - 1, row + item.getHeight() - 1);
        return new java.awt.Point((first.x + last.x) / 2, (first.y + last.y) / 2);
    }

    protected Item make(ItemBase base, Rarity rarity, boolean identified) {
        Item item = maker.make(base, rarity);
        if (!identified) {
            item.makeUnidentified();
        }
        return item;
    }

    protected static String describe(Item item) {
        return item.getRarity() + (item.getRarity() == Rarity.NORMAL ? "" : item.isIdentified() ? " identified"
                : " unidentified") + " " + item.getBase().getDisplayName() + " (" + item.getWidth() + "x"
                + item.getHeight() + ")";
    }

    protected String bagContents() {
        StringBuilder text = new StringBuilder();
        for (Inventory.Placed placed : bag.getItems()) {
            Item item = placed.item();
            text.append(text.length() == 0 ? "" : ", ").append(item.getBase().isCurrency()
                    ? item.getStackSize() + " " + item.getBase().getDisplayName() : describe(item))
                    .append(" @").append(placed.column()).append(',').append(placed.row());
        }
        return "[" + text + "]";
    }

    protected boolean inBagNow(Item item) {
        for (Inventory.Placed placed : bag.getItems()) {
            if (placed.item() == item) {
                return true;
            }
        }
        return false;
    }
}
