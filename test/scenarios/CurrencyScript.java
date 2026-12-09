package scenarios;

import Exile.items.Inventory;
import Exile.ui.InventoryPanel;
import Exile.items.Item;
import Exile.actors.Player;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describe;

// Currency scenarios: a list of steps run one after the other once the zone has loaded
// (monsters cleared, the bag emptied, the inventory open). Clicks go through the real
// mouse path: the button is held for one update, then let go.
public abstract class CurrencyScript implements CaptureScenario {
    // Clicks at the same place closer than the double click time would count as one.
    protected static final int CLICK_GAP = 30;
    protected ExileGame game;
    protected ZoneScene zone;
    protected Player player;
    protected InventoryPanel panel;
    protected Inventory bag;
    private final java.util.List<Runnable> steps = new java.util.ArrayList<>();
    private final java.util.List<Integer> waits = new java.util.ArrayList<>();
    private int index;
    private int nextAt;

    @Override
    public void update(ExileGame game, int updatesInZone) {
        ZoneScene current = game.getCurrentZone();
        if (current == null || updatesInZone < 30) {
            return;
        }
        if (zone == null) {
            this.game = game;
            zone = current;
            player = game.getPlayer();
            panel = zone.getInventoryPanel();
            bag = player.getInventory();
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            if (clearsBag()) {
                for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
                    bag.remove(placed.item());
                }
            }
            if (!panel.isOpen()) {
                panel.toggle();
            }
            game.getMouse().placeAt(300, 300);
            setUp();
            nextAt = updatesInZone + 2;
        }
        everyUpdate();
        if (updatesInZone < nextAt) {
            return;
        }
        if (index >= steps.size()) {
            game.stop();
            return;
        }
        int wait = waits.get(index);
        steps.get(index++).run();
        nextAt = updatesInZone + wait;
    }

    // Fills the bag and lists the steps.
    protected abstract void setUp();

    // False for a scenario of the real start: the kit's bag (3 Scrolls of Wisdom) stays.
    protected boolean clearsBag() {
        return true;
    }

    protected void everyUpdate() {
    }

    protected void then(int wait, Runnable step) {
        steps.add(step);
        waits.add(wait);
    }

    protected void leftClick(java.util.function.Supplier<java.awt.Point> at) {
        then(1, () -> {
            java.awt.Point point = at.get();
            game.getMouse().placeAt(point.x, point.y);
            game.getMouse().setLeftPressed(true);
        });
        then(CLICK_GAP, () -> game.getMouse().setLeftPressed(false));
    }

    protected void rightClick(java.util.function.Supplier<java.awt.Point> at) {
        then(1, () -> {
            java.awt.Point point = at.get();
            game.getMouse().placeAt(point.x, point.y);
            game.getMouse().setRightPressed(true);
        });
        then(2, () -> game.getMouse().setRightPressed(false));
    }

    protected java.util.function.Supplier<java.awt.Point> cell(int column, int row) {
        return () -> panel.cellCentre(column, row);
    }

    protected void put(Item item, int column, int row) {
        if (!bag.place(item, column, row)) {
            FrameCapture.note("could not place " + item.getName() + " at " + column + "," + row + "  <-- WRONG");
        }
    }

    protected Item stackAt(int column, int row) {
        Inventory.Placed placed = bag.at(column, row);
        return placed == null ? null : placed.item();
    }

    protected static String count(Item item) {
        return item == null ? "none" : String.valueOf(item.getStackSize());
    }

    // Name, rarity, modifiers (P: prefix, S: suffix) and sockets ("R-G B": "-" is a link).
    protected static String describe(Item item) {
        StringBuilder text = new StringBuilder(item.getName() + " (" + item.getRarity() + ", "
                + item.getAffixes().size() + " modifiers: ");
        for (int i = 0; i < item.getAffixes().size(); i++) {
            Item.Affix affix = item.getAffixes().get(i);
            text.append(i == 0 ? "" : "; ").append(affix.prefix() ? "P " : "S ").append(affix.text());
        }
        return text.append("; sockets ").append(sockets(item)).append(")").toString();
    }

    protected static String sockets(Item item) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < item.getSockets().size(); i++) {
            text.append(item.getSockets().get(i).getColour().name().charAt(0));
            if (i + 1 < item.getSockets().size()) {
                text.append(item.isLinkedToNext(i) ? "-" : " ");
            }
        }
        return text.isEmpty() ? "none" : text.toString();
    }

    protected static int count(Item item, boolean prefix) {
        int found = 0;
        for (Item.Affix affix : item.getAffixes()) {
            if (affix.prefix() == prefix) {
                found++;
            }
        }
        return found;
    }
}
