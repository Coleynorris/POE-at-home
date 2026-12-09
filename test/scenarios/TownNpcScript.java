package scenarios;

import Exile.items.Inventory;
import Exile.items.Item;
import Exile.actors.Npc;
import Exile.ui.NpcTalkPanel;
import Exile.world.QuestLog;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pointAtWorld;

// Spec 036: Nessa, Tarkleigh and Bestel in Lioneye's Watch. Like the town scenarios they
// start on the Strand and travel to the town.
public abstract class TownNpcScript extends TownScript {
    protected static final String NESSA = "Metadata/NPC/Act1/Nessa";
    protected static final String TARKLEIGH = "Metadata/NPC/Act1/Tarkleigh";
    protected static final String BESTEL = "Metadata/NPC/Act1/Bestel";
    // Each NPC's id and the map's mark it stands on (T:npcs r1, r0, r2).
    protected static final String[][] PEOPLE = {{TARKLEIGH, "npc.tarkleigh"}, {NESSA, "npc.nessa"},
            {BESTEL, "npc.bestel"}};
    // The zone's name, monster count and FPS lines under the minimap (screen pixels, with a
    // margin): an NPC label there is not drawn.
    private static final int CORNER_LEFT = 1380;
    private static final int CORNER_BOTTOM = 430;
    // Frame times being gathered (null: not gathering).
    protected java.util.List<Double> gathering;
    // Updates counted by the script (for "opened after n updates").
    protected int updates;

    @Override
    public void update(ExileGame game, int updatesInZone) {
        updates++;
        if (gathering != null) {
            gathering.add(game.getLastFrameMillis());
        }
        super.update(game, updatesInZone);
    }

    protected Npc npc(String id) {
        for (Npc npc : zone.getNpcs()) {
            if (npc.getId().equals(id)) {
                return npc;
            }
        }
        throw new IllegalStateException("No NPC " + id + " in " + game.getCurrentAreaId());
    }

    protected String npcIds() {
        StringBuilder text = new StringBuilder();
        for (Npc npc : zone.getNpcs()) {
            text.append(text.length() == 0 ? "" : ", ").append(npc.getName()).append(" (").append(npc.getId())
                    .append(')');
        }
        return text.toString();
    }

    // Puts the player, stopped, on the open ground nearest a point.
    protected void placeNear(double x, double y) {
        for (int distance = 0; distance <= 400; distance += 10) {
            for (int degrees = 0; degrees < 360; degrees += 15) {
                double px = x + Math.cos(Math.toRadians(degrees)) * distance;
                double py = y + Math.sin(Math.toRadians(degrees)) * distance;
                if (zone.isOpenGround(px, py)) {
                    placePlayer(px, py);
                    return;
                }
            }
        }
        throw new IllegalStateException("No open ground near " + Math.round(x) + ", " + Math.round(y));
    }

    protected void placePlayer(double x, double y) {
        player.placeAt(x, y);
        player.stop();
        zone.walkTo(x, y);
        paintGroundAround(zone, player);
    }

    // Puts the player on open ground about that far left or right of the NPC (so both are on
    // the screen), from where his route reaches the NPC's talking range, and where the NPC's
    // name label is on the screen clear of the zone's name lines in the top right corner
    // (a label there is left out, ZoneScene.draw).
    protected void standFrom(Npc npc, double distance) {
        // Left and right first, then turning up and down from them in 5 degree steps.
        java.util.List<Double> angles = new java.util.ArrayList<>();
        for (int turn = 0; turn <= 60; turn += 5) {
            angles.addAll(java.util.List.of(180.0 + turn, 180.0 - turn, (double) turn, 360.0 - turn));
        }
        // The asked distance first; an NPC with props all around him (the town's look) is
        // approached from nearer, 100 px at a time.
        for (double from = distance; from >= Math.min(distance, 200); from -= 100) {
            for (double degrees : angles) {
                double x = npc.getFeetX() + Math.cos(Math.toRadians(degrees)) * from;
                double y = npc.getFeetY() + Math.sin(Math.toRadians(degrees)) * from;
                if (!zone.isOpenGround(x, y) || zone.routeShortfall(x, y, npc.getFeetX(), npc.getFeetY())
                        > ZoneScene.TALK_RANGE) {
                    continue;
                }
                placePlayer(x, y);
                Engine.Camera camera = zone.getCamera();
                java.awt.Rectangle label = npc.labelBounds();
                int left = camera.toScreenX(label.x);
                int top = camera.toScreenY(label.y);
                boolean shown = left >= 0 && top >= 0 && left + label.width <= Engine.Config.GAME_WIDTH
                        && !(left + label.width > CORNER_LEFT && top < CORNER_BOTTOM);
                if (shown) {
                    note(String.format(java.util.Locale.ROOT, "player put at (%.0f, %.0f), %.0f px from %s; the NPC's"
                            + " label on the screen at (%d, %d)", x, y, zone.distanceTo(npc), npc.getName(), left, top));
                    return;
                }
            }
        }
        throw new IllegalStateException("No open ground " + distance + " px from " + npc.getName());
    }

    // The middle of a standing NPC's body on the screen (the camera on the player).
    protected void pointAtNpc(Npc npc) {
        pointAtWorld(npc.getFeetX(), npc.getFeetY() - npc.getHeadHeight() / 2.0);
    }

    protected void click() {
        then(1, () -> game.getMouse().setLeftPressed(true));
        then(2, () -> game.getMouse().setLeftPressed(false));
    }

    protected String hovered() {
        Npc under = zone.npcAt(game.getMouse().getX(), game.getMouse().getY());
        return under == null ? "none" : under.getName();
    }

    // The option names of the open list, Goodbye included.
    protected String options() {
        NpcTalkPanel.OptionList list = zone.getTalkPanel().getList();
        if (list == null) {
            return "(no list)";
        }
        StringBuilder text = new StringBuilder();
        for (NpcTalkPanel.MenuRow row : list.getRows()) {
            text.append(text.length() == 0 ? "" : ", ").append(row.getLabel());
        }
        return text.toString();
    }

    protected int gemCount() {
        int count = 0;
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            if (placed.item().getKind() == Item.Kind.GEM) {
                count++;
            }
        }
        return count;
    }

    protected String journal() {
        QuestLog.Quest quest = QuestLog.get().quest("a1q1");
        QuestLog.State state = quest.currentState(game.getQuestFlags());
        return state == null ? "a1q1 not started" : "a1q1 journal T:queststates r" + state.row() + " \"" + state.text()
                + "\" (message \"" + state.message() + "\", complete = " + quest.isComplete(game.getQuestFlags()) + ")";
    }

    // The rows of the NPC's list the data shows now (NpcTalk, without opening the window).
    protected String dataOptions(String id) {
        return game.visibleOptionTitles(id).toString();
    }
}
