package scenarios;

import Exile.items.EquipmentSlot;
import Exile.items.Item;
import Exile.world.ZoneMap;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Spec 035: Lioneye's Watch. Like the exit scenarios they start on the Strand (its monsters
// gone but Hillock) and travel to the town.
public abstract class TownScript extends ExitScript {
    protected static final String TOWN = "1_1_town";
    protected static final String STRAND = "1_1_1";
    protected static final String[] MARKS = {"waypoint", "stash", "npc.nessa", "npc.bestel", "npc.tarkleigh"};
    private static final EquipmentSlot[] FLASKS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
            EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};

    // A place the map's settings give ("x,y", world pixels), or null.
    protected static double[] mark(ZoneMap map, String key) {
        String value = map.getSettings().getProperty(key);
        if (value == null || value.isBlank()) {
            return null;
        }
        String[] parts = value.split(",");
        return new double[]{Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim())};
    }

    protected static double distance(double[] a, double[] b) {
        return Math.hypot(a[0] - b[0], a[1] - b[1]);
    }

    // "index: ms" of the frames slower than a limit.
    protected static String slowFrames(java.util.List<Double> millis, double limit) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < millis.size(); i++) {
            if (millis.get(i) > limit) {
                text.append(text.length() == 0 ? "" : ", ").append(i).append(": ")
                        .append(String.format(java.util.Locale.ROOT, "%.1f", millis.get(i)));
            }
        }
        return text.length() == 0 ? "none" : text.toString();
    }

    protected static boolean walkable(char tile) {
        return tile == ZoneMap.FLOOR || tile == ZoneMap.SPAWN || tile == ZoneMap.EXIT;
    }

    protected java.util.List<Item> flasks() {
        java.util.List<Item> list = new java.util.ArrayList<>();
        for (EquipmentSlot slot : FLASKS) {
            Item flask = player.getEquipment().get(slot);
            if (flask != null) {
                list.add(flask);
            }
        }
        return list;
    }

    // Life, mana and every flask's charges with their maximum.
    protected String values() {
        StringBuilder text = new StringBuilder(String.format(java.util.Locale.ROOT, "life %.1f / %d, mana %.1f / %d",
                player.getLife(), player.getMaximumLife(), player.getMana(), player.getMaximumMana()));
        for (Item flask : flasks()) {
            text.append(String.format(java.util.Locale.ROOT, ", %s %.1f / %d charges", flask.getName(),
                    flask.getExactCharges(), flask.getBase().getMaxCharges()));
        }
        return text.toString();
    }

    protected boolean allFull() {
        boolean full = player.getLife() >= player.getMaximumLife() && player.getMana() >= player.getMaximumMana();
        for (Item flask : flasks()) {
            full &= flask.getExactCharges() >= flask.getBase().getMaxCharges();
        }
        return full;
    }

    // Life to 40%, mana to 30%, every flask down to one charge.
    protected void lowerValues() {
        player.takeDamage(player.getLife() - player.getMaximumLife() * 0.4);
        player.spendMana(player.getMana() - player.getMaximumMana() * 0.3);
        for (Item flask : flasks()) {
            flask.setCharges(1);
        }
    }

    protected ZoneMap.Exit exitTo(String areaId) {
        for (ZoneMap.Exit each : zone.getInstance().getMap().getExits()) {
            if (areaId.equals(each.getTarget())) {
                return each;
            }
        }
        throw new IllegalStateException("No exit to " + areaId);
    }
}
