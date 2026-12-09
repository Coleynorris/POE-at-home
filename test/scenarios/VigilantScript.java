package scenarios;

import Exile.combat.Buff;
import Exile.actors.CharacterClass;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.combat.Modifier;
import Exile.actors.Player;
import Exile.items.SocketColour;
import Exile.combat.Stat;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.setStat;

// Spec 054: Vigilant Strike and Fortify. Players made for the numbers wear the gem in a Plate
// Vest (Steelskin beside it for the guard test); the real player for the shots.
public abstract class VigilantScript extends SteelskinScript {
    protected static final int FORTIFY_UPDATES = GemType.VIGILANT_STRIKE_FORTIFY_MILLIS * 60 / 1000;
    protected Item vigil;

    @Override
    protected void setUp() {
        vigil = ItemGenerator.gem(GemType.VIGILANT_STRIKE);
        super.setUp();
    }

    // Vigilant Strike in the first socket of a Plate Vest, linked to the second (empty or a
    // support), and a third unlinked socket for another gem (Steelskin) or nothing.
    protected static void wearVigilant(Player who, Item gem, Item linked, Item other) {
        Item vest = new Item(ItemBase.PLATE_VEST);
        vest.setSockets(java.util.List.of(SocketColour.RED, SocketColour.RED, SocketColour.RED),
                new boolean[]{true, false, false});
        vest.getSockets().get(0).setGem(gem);
        vest.getSockets().get(1).setGem(linked);
        vest.getSockets().get(2).setGem(other);
        who.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, vest);
        who.refreshSkills();
    }

    // A Marauder of level 4 made for the numbers, wearing these gems, with no armour (a hit's
    // damage is the damage after armour) and 200 more life.
    protected static Player fortifyPlayer(Item gem, Item other) {
        Player who = new Player(CharacterClass.MARAUDER, 0, 0);
        who.load();
        who.setLevel(4);
        wearVigilant(who, gem, null, other);
        setStat(who, Stat.ARMOUR, 0);
        who.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 200, "vigilant strike test"));
        who.respawn(0, 0);
        return who;
    }

    protected static int fortifyCount(Player who) {
        int count = 0;
        for (Buff buff : who.getBuffs()) {
            count += buff.getName().equals(Player.FORTIFY_NAME) ? 1 : 0;
        }
        return count;
    }

    protected static String fortifyState(Player who) {
        Buff buff = who.getFortifyBuff();
        return buff == null ? "active = false" : String.format(java.util.Locale.ROOT,
                "active = true, %d updates = %.2f s left, icon number %d, picture %s, stacks = %d", buff.getUpdatesLeft(),
                buff.getUpdatesLeft() / 60.0, buff.getSecondsShown(60), buff.getPicture(), fortifyCount(who));
    }
}
