package scenarios;

import Exile.actors.CharacterClass;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.actors.Player;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Spec 058: Leap Slam. Players made for the numbers wear the gem in a Plate Vest, with a Driftwood
// Club (or nothing) in the main hand; the real player (with the kit's club) for the tooltip and the jumps.
public abstract class LeapScript extends VigilantScript {
    protected static final String TARKLEIGH = "Metadata/NPC/Act1/Tarkleigh";
    protected Item leapGem;

    @Override
    protected void setUp() {
        leapGem = ItemGenerator.gem(GemType.LEAP_SLAM);
        super.setUp();
    }

    // A Marauder of that level made for the numbers, with the gem in a Plate Vest, this weapon (or
    // none) in the main hand and this item (or none) in the off hand.
    protected static Player leapPlayer(Item gem, Item weapon, Item offHand, int level) {
        Player who = new Player(CharacterClass.MARAUDER, 0, 0);
        who.load();
        who.setLevel(level);
        wearVigilant(who, gem, null, null);
        if (weapon != null) {
            who.getEquipment().equip(EquipmentSlot.MAIN_HAND, weapon);
        } else {
            who.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
        }
        if (offHand != null) {
            who.getEquipment().equip(EquipmentSlot.OFF_HAND, offHand);
        }
        who.refreshSkills();
        who.respawn(0, 0);
        return who;
    }

    protected static String range(double min, double max) {
        return f2(min) + "-" + f2(max);
    }
}
