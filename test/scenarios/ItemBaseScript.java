package scenarios;

import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.ui.ItemTooltip;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Shared by the item base scenarios: the testing kit (club in the hand), notes named after the scenario.
public abstract class ItemBaseScript extends GemScript {
    // The 11 gear bases of the enum with the numbers ItemBase had typed in before the file:
    // damage, attack time, critical (hundredths of %), reach, width, height.
    protected static final Object[][] TYPED_BEFORE = {
            {ItemBase.DRIFTWOOD_CLUB, 6, 8, 690, 500, 11, 1, 3},
            {ItemBase.RUSTED_SWORD, 4, 9, 645, 500, 11, 1, 3},
            {ItemBase.DRIFTWOOD_MAUL, 10, 16, 769, 500, 13, 2, 4},
            {ItemBase.SPLINTERED_TOWER_SHIELD, 0, 0, 0, 0, 0, 2, 4},
            {ItemBase.IRON_HAT, 0, 0, 0, 0, 0, 2, 2},
            {ItemBase.PLATE_VEST, 0, 0, 0, 0, 0, 2, 3},
            {ItemBase.IRON_GAUNTLETS, 0, 0, 0, 0, 0, 2, 2},
            {ItemBase.IRON_GREAVES, 0, 0, 0, 0, 0, 2, 2},
            {ItemBase.RUSTIC_SASH, 0, 0, 0, 0, 0, 2, 1},
            {ItemBase.CORAL_AMULET, 0, 0, 0, 0, 0, 1, 1},
            {ItemBase.IRON_RING, 0, 0, 0, 0, 0, 1, 1}};

    protected java.util.List<String> tooltip(Item item) {
        return ItemTooltip.textOf(item, player);
    }

    protected static String lineStarting(java.util.List<String> lines, String start) {
        for (String line : lines) {
            if (line.startsWith(start)) {
                return line;
            }
        }
        return "(none)";
    }
}
