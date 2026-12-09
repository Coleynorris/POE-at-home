package scenarios;

import Exile.world.InstanceCache;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.world.TownPortal;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.pointAtWorld;

// Spec 043: the Portal Scroll and the town portal. A new game on the Strand (its other
// monsters gone); The Coast (1_1_2, no map yet, parent town 1_1_town, no MapNoPortals) is
// played on the test room of C08 as the stand-in area.
public abstract class PortalScript extends TownNpcScript {
    protected static final String STAND_IN = "1_1_2";
    protected static final int SCROLLS = 7;

    @Override
    public String testMapFor(String areaId) {
        return STAND_IN.equals(areaId) ? "test_room" : null;
    }

    protected InstanceCache cache() {
        return game.getInstances();
    }

    protected int scrolls() {
        return player.getInventory().count(ItemBase.PORTAL_SCROLL);
    }

    // One stack of that many Portal Scrolls in the bag, the kit's own taken out.
    protected void giveScrolls(int count) {
        Inventory bag = player.getInventory();
        for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
            if (placed.item().getBase() == ItemBase.PORTAL_SCROLL) {
                bag.remove(placed.item());
            }
        }
        bag.add(new Item(ItemBase.PORTAL_SCROLL, count));
    }

    protected java.awt.Point scrollCell() {
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            if (placed.item().getBase() == ItemBase.PORTAL_SCROLL) {
                return zone.getInventoryPanel().cellCentre(placed.column(), placed.row());
            }
        }
        throw new IllegalStateException("No Portal Scroll in the bag");
    }

    protected void goTo(String areaId) {
        then(1, () -> {
            game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            game.travelTo(areaId);
        });
        thenWhen(() -> zone != null && areaId.equals(game.getCurrentAreaId()), 30, () ->
                note("in " + areaId + " (" + zone.getArea().getName() + ", map " + zone.getArea().getMapName()
                        + "), feet " + feet()));
    }

    protected void openInventory() {
        then(2, () -> {
            if (!zone.isInventoryOpen()) {
                zone.getInventoryPanel().toggle();
            }
        });
    }

    protected void closeInventory() {
        then(2, () -> {
            if (zone.isInventoryOpen()) {
                zone.getInventoryPanel().toggle();
            }
        });
    }

    // A right click on the Portal Scroll stack in the open inventory (the mouse stays there).
    protected void rightClickScroll() {
        then(1, () -> {
            java.awt.Point cell = scrollCell();
            game.getMouse().placeAt(cell.x, cell.y);
        });
        then(1, () -> game.getMouse().setRightPressed(true));
        then(1, () -> game.getMouse().setRightPressed(false));
    }

    // A left click on a portal's middle (the mouse stays there).
    protected void clickPortal(java.util.function.Supplier<TownPortal> which) {
        then(2, () -> pointAtPortal(which.get()));
        then(1, () -> game.getMouse().setLeftPressed(true));
        then(2, () -> game.getMouse().setLeftPressed(false));
    }

    protected void pointAtPortal(TownPortal portal) {
        pointAtWorld(portal.getFeetX(), portal.getFeetY() - TownPortal.getOvalHeight() / 2.0);
    }

    protected double distanceTo(TownPortal portal) {
        return Math.hypot(portal.getFeetX() - player.getFeetX(), portal.getFeetY() - player.getFeetY());
    }

    // The player's portal (the area side), or null.
    protected TownPortal portal() {
        return cache().getPlayerPortal();
    }

    protected String describePortals() {
        TownPortal open = portal();
        return open == null ? "no portal open" : open.describe() + "; twin " + open.getTwin().describe();
    }
}
