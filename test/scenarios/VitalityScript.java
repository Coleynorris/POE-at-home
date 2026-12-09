package scenarios;

import Exile.combat.Buff;
import Exile.actors.CharacterClass;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.combat.Modifier;
import Exile.actors.Player;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Spec 059: Vitality, the first aura. Its gem, and Marauders made for the numbers with it.
public abstract class VitalityScript extends LeapScript {
    protected static final String TOWN = "1_1_town";
    protected Item vitality;

    @Override
    protected void setUp() {
        vitality = ItemGenerator.gem(GemType.VITALITY);
        super.setUp();
    }

    // A Marauder of that level made for the numbers: the gem in the first socket of a Plate Vest,
    // this other gem (or none) in its third, unlinked socket; full life and mana.
    protected static Player auraPlayer(Item gem, Item other, int level) {
        Player who = new Player(CharacterClass.MARAUDER, 0, 0);
        who.load();
        who.setLevel(level);
        wearVigilant(who, gem, null, other);
        who.respawn(0, 0);
        return who;
    }

    protected static String auraState(Player who, Item gem) {
        return String.format(java.util.Locale.ROOT, "on = %b, reserved %d, unreserved max = %d, maximum mana %d, "
                        + "mana %.2f", who.isAuraOn(gem), who.getReservedMana(), who.getUnreservedMaximumMana(),
                who.getMaximumMana(), who.getMana());
    }

    // The player's updates for that many 60ths of a second.
    protected static void run(Player who, int updates) {
        for (int i = 0; i < updates; i++) {
            who.update();
        }
    }

    // The life regenerated per second apart from the auras: the flat stat less the auras' parts,
    // plus the percent of maximum life.
    protected static double otherRegeneration(Player who) {
        double auras = 0;
        for (Buff buff : who.getBuffs()) {
            for (Modifier modifier : buff.getModifiers()) {
                auras += buff.isLasting() && modifier.stat() == Stat.LIFE_REGENERATION ? modifier.value() : 0;
            }
        }
        return who.getStats().get(Stat.LIFE_REGENERATION) - auras
                + who.getMaximumLife() * who.getStats().get(Stat.LIFE_REGENERATION_PERCENT) / 100;
    }
}
