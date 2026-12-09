package scenarios;

import Exile.actors.CharacterClass;
import Exile.combat.Damageable;
import Exile.combat.GemType;
import Exile.items.Item;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.Totem;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Spec 055: Decoy Totem. Players made for the numbers wear the gem in a Plate Vest; the real
// player for the shots.
public abstract class DecoyScript extends VigilantScript {
    protected static final int TOTEM_UPDATES = GemType.TOTEM_DURATION_MILLIS * 60 / 1000;
    protected Item decoy;

    @Override
    protected void setUp() {
        decoy = ItemGenerator.gem(GemType.DECOY_TOTEM);
        super.setUp();
    }

    // A Marauder of that level made for the numbers, wearing the gem in a Plate Vest.
    protected static Player totemPlayer(Item gem, int level) {
        Player who = new Player(CharacterClass.MARAUDER, 0, 0);
        who.load();
        who.setLevel(level);
        wearVigilant(who, gem, null, null);
        who.respawn(0, 0);
        return who;
    }

    // What a monster went for at its last decision: "player", "totem" or "none".
    protected String targetOf(Monster monster) {
        Damageable target = monster.getTarget();
        return target == null ? "none" : target instanceof Totem ? "totem" : target == player ? "player" : "other";
    }

    protected static String totemState(Totem totem) {
        return totem == null ? "none" : String.format(java.util.Locale.ROOT, "at (%.1f, %.1f), life %.1f / %.0f, "
                        + "%d updates = %.2f s left, died %b, expired %b, removed %b", totem.getFeetX(), totem.getFeetY(),
                totem.getLife(), totem.getMaximumLife(), totem.getUpdatesLeft(), totem.getSecondsLeft(),
                totem.hasDied(), totem.hasExpired(), totem.wasRemoved());
    }
}
