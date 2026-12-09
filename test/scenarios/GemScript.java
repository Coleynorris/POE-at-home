package scenarios;

import Exile.items.EquipmentSlot;
import Exile.items.Item;
import Exile.ui.Minimap;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// Spec 027: gem levels and experience. The testing kit (the club holds Heavy Strike linked
// to Added Fire Damage), the bag emptied, the inventory closed, no monsters but Hillock.
public abstract class GemScript extends CurrencyScript {
    // Open sand right of the player, away from the HUD and the gem entries.
    protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1250, 420);
    protected static final int SAMPLE = 300;
    protected Item club;
    protected Item heavyStrike;
    protected Item addedFire;
    private java.util.List<Double> measuring;
    private int measured;

    @Override
    protected void setUp() {
        panel.close();
        club = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
        heavyStrike = club.getSockets().get(0).getGem();
        addedFire = club.getSockets().get(1).getGem();
        placeMouse(MOUSE_AWAY);
        note("setup: " + club.getName() + " in the main hand, sockets: " + gemsOf(club) + "; player level "
                + player.getLevel() + ", experience " + player.getExperience());
        script();
    }

    protected abstract String name();

    protected abstract void script();

    // AC10: where the quest tracker's box ends next to the gem entries' column.
    protected String beside(java.awt.Rectangle tracker) {
        java.util.List<Item> gems = player.gemsToLevelUp();
        int textEdge = zone.getHud().trackerRight(player);
        if (tracker == null) {
            return "; no tracker";
        }
        if (gems.isEmpty()) {
            return "; no entry: tracker text edge " + textEdge + " (usual place 1920 - Minimap.MARGIN = "
                    + (Engine.Config.GAME_WIDTH - Minimap.MARGIN) + "), box right " + (tracker.x + tracker.width);
        }
        java.awt.Rectangle column = zone.getHud().gemEntryBox(gems.size() - 1).union(zone.getHud().gemEntryBox(0));
        return "; entries' column x " + column.x + "-" + (column.x + column.width) + ", y " + column.y + "-"
                + (column.y + column.height) + "; tracker text edge " + textEdge + " (" + (column.x - textEdge)
                + " px left of the entries), box right " + (tracker.x + tracker.width)
                + "; tracker and entries overlap = " + tracker.intersects(column);
    }

    @Override
    protected void everyUpdate() {
        if (measuring != null) {
            if (measured > 0) {
                measuring.add(game.getLastFrameMillis());
            }
            measured++;
        }
    }

    protected void note(String text) {
        FrameCapture.note(name() + ": " + text);
    }

    protected void placeMouse(java.awt.Point point) {
        game.getMouse().placeAt(point.x, point.y);
    }

    // SAMPLE updates of frame times, then the average and the slowest in the notes.
    protected void measureFrames(String label) {
        java.util.List<Double> frames = new java.util.ArrayList<>();
        then(1, () -> {
            measured = 0;
            measuring = frames;
        });
        then(SAMPLE + 1, () -> {
        });
        then(1, () -> {
            measuring = null;
            note(frameTimeSummary("AC8 " + label, frames));
            note(frameLimits("AC8 " + label, frames));
        });
    }

    protected static String gem(Item gem) {
        return String.format(java.util.Locale.ROOT, "%s level %d, experience %.1f", gem.getName(), gem.getGemLevel(),
                gem.getGemExperience());
    }

    protected static String gemsOf(Item item) {
        StringBuilder text = new StringBuilder();
        for (Item.Socket socket : item.getSockets()) {
            text.append(text.length() == 0 ? "" : ", ").append(socket.getColour()).append(": ")
                    .append(socket.getGem() == null ? "empty" : gem(socket.getGem()));
        }
        return text.toString();
    }

    protected String entries() {
        java.util.List<Item> gems = player.gemsToLevelUp();
        StringBuilder text = new StringBuilder(gems.size() + " entr" + (gems.size() == 1 ? "y" : "ies"));
        for (int i = 0; i < gems.size(); i++) {
            java.awt.Rectangle box = zone.getHud().gemEntryBox(i);
            java.awt.Rectangle button = zone.getHud().gemButtonBox(i);
            text.append(String.format(" [%s: entry x %d-%d, y %d-%d (bottom %d, centre x %d); button %dx%d at (%d, %d)]",
                    gems.get(i).getName(), box.x, box.x + box.width, box.y, box.y + box.height, box.y + box.height,
                    box.x + box.width / 2, button.width, button.height, button.x, button.y));
        }
        return text.toString();
    }

    protected String place() {
        return String.format(java.util.Locale.ROOT, "(%.1f, %.1f)", player.getFeetX(), player.getFeetY());
    }

    // The middle of the first "+" button.
    protected java.awt.Point firstButton() {
        java.awt.Rectangle button = zone.getHud().gemButtonBox(0);
        return new java.awt.Point(button.x + button.width / 2, button.y + button.height / 2);
    }

    // A point over the gem in the open inventory (its socket on the equipped item).
    protected java.awt.Point overSocketed(Item gem, EquipmentSlot slot) {
        java.awt.Point centre = panel.slotCentre(slot);
        for (int dy = -120; dy <= 120; dy += 3) {
            for (int dx = -80; dx <= 80; dx += 3) {
                if (panel.itemAt(centre.x + dx, centre.y + dy) == gem) {
                    return new java.awt.Point(centre.x + dx + 4, centre.y + dy + 4);
                }
            }
        }
        throw new IllegalStateException("The gem's socket was not found on the screen");
    }
}
