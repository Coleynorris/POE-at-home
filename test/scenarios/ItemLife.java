package scenarios;

import Exile.items.Item;
import Exile.combat.Modifier;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// The +life of an item's modifiers (their flat maximum Life).
public final class ItemLife {
    private ItemLife() {
    }

    static int lifeOf(Item item) {
        int value = 0;
        for (Item.Affix affix : item.getAffixes()) {
            for (Modifier m : affix.modifiers()) {
                if (m.stat() == Stat.MAXIMUM_LIFE && m.type() == Modifier.Type.FLAT) {
                    value += (int) m.value();
                }
            }
        }
        return value;
    }
}
