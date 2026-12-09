package scenarios;

import Exile.actors.Npc;
import Exile.ui.NpcTalkPanel;
import Exile.ui.UiPanel;
import Exile.world.ZoneScene;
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
import static scenarios.ScenarioSupport.paintGroundAround;

// NPC talk scenarios (spec 021): the monsters cleared, the inventory closed, the player
// put at a distance from an NPC of the Twilight Strand (the map settings place them), then
// clicks through the zone's real mouse path.
public abstract class NpcScript extends CurrencyScript {
    protected static final String TARKLEIGH = "Metadata/NPC/Act1/Tarkleigh";
    protected static final String DYING_EXILE = "Metadata/NPC/Act1/WoundedExile";
    protected static final int SAMPLE = 300;
    protected NpcTalkPanel talk;
    protected Npc tarkleigh;
    protected Npc exile;
    // Frame times being measured (null: not measuring).
    protected java.util.List<Double> measuring;
    private int measured;
    // The acceptance criterion the frame time notes are for.
    protected String frameCriterion = "AC8";
    // The update count of the script (for "same update" notes).
    protected int updates;

    // These scenarios were written when Tarkleigh stood on the Strand (before the town was
    // built): a stand-in of him is put there again, where the Strand's map had him.
    @Override
    public String extraNpcs(String areaId) {
        return "1_1_1".equals(areaId) ? TARKLEIGH + "@480,-260" : "";
    }

    @Override
    protected void setUp() {
        panel.close();
        talk = zone.getTalkPanel();
        tarkleigh = npc(TARKLEIGH);
        exile = npc(DYING_EXILE);
        FrameCapture.note(name() + ": NPCs in the zone: " + describeNpc(tarkleigh) + "; " + describeNpc(exile)
                + "; talk range " + ZoneScene.TALK_RANGE + " px, closes beyond " + ZoneScene.TALK_CLOSE_DISTANCE + " px");
        script();
    }

    protected abstract String name();

    protected abstract void script();

    @Override
    protected void everyUpdate() {
        updates++;
        if (measuring != null) {
            if (measured > 0) {
                measuring.add(game.getLastFrameMillis());
            }
            measured++;
        }
    }

    // SAMPLE updates of frame times with the window as it is, then a note.
    protected void measureFrames(String label) {
        java.util.List<Double> frames = new java.util.ArrayList<>();
        int[] picturesBefore = new int[1];
        then(1, () -> {
            picturesBefore[0] = UiPanel.getPicturesMade();
            measured = 0;
            measuring = frames;
        });
        then(SAMPLE + 1, () -> {
        });
        then(1, () -> {
            measuring = null;
            FrameCapture.note(frameTimeSummary(name() + ": " + frameCriterion + " " + label, frames));
            FrameCapture.note(frameLimits(name() + ": " + frameCriterion + " " + label, frames));
            FrameCapture.note(name() + ": " + frameCriterion + " pictures made during those updates = "
                    + (UiPanel.getPicturesMade() - picturesBefore[0]) + " (menu pictures scaled once, when loaded)");
        });
    }

    protected Npc npc(String id) {
        for (Npc npc : zone.getNpcs()) {
            if (npc.getId().equals(id)) {
                return npc;
            }
        }
        throw new IllegalStateException("No NPC " + id + " in the zone");
    }

    protected static String describeNpc(Npc npc) {
        return npc.getName() + " (" + npc.getId() + ") at (" + Math.round(npc.getFeetX()) + ", "
                + Math.round(npc.getFeetY()) + ")";
    }

    // Puts the player on open ground that far from the NPC, with open ground all the way
    // to it (a straight walk), as sideways as possible so the NPC is on the screen; stopped.
    protected void standAt(Npc npc, double distance) {
        standAt(npc, distance, new double[]{180, 0, 160, 200, 20, 340, 140, 220, 40, 320, 120, 240, 60, 300, 90, 270});
    }

    // The same, trying the directions (degrees from the NPC, screen axes) in that order.
    protected void standAt(Npc npc, double distance, double[] angles) {
        for (double degrees : angles) {
            double angle = Math.toRadians(degrees);
            double x = npc.getFeetX() + Math.cos(angle) * distance;
            double y = npc.getFeetY() + Math.sin(angle) * distance;
            if (clearLine(x, y, npc.getFeetX(), npc.getFeetY())) {
                placePlayer(x, y);
                return;
            }
        }
        throw new IllegalStateException("No open ground " + distance + " px from " + npc.getName());
    }

    protected void placePlayer(double x, double y) {
        player.placeAt(x, y);
        player.stop();
        zone.walkTo(x, y);
        paintGroundAround(zone, player);
    }

    protected boolean clearLine(double fromX, double fromY, double toX, double toY) {
        double length = Math.hypot(toX - fromX, toY - fromY);
        for (double at = 0; at <= length - Npc.CLICK_RADIUS; at += 16) {
            double t = at / Math.max(1, length);
            if (!zone.isOpenGround(fromX + (toX - fromX) * t, fromY + (toY - fromY) * t)) {
                return false;
            }
        }
        return true;
    }

    // The middle of the NPC's body on the screen (a lying one: its feet point, the middle
    // of the body lying along the ground).
    protected java.awt.Point onNpc(Npc npc) {
        return new java.awt.Point(zone.getCamera().toScreenX(npc.getFeetX()),
                zone.getCamera().toScreenY(npc.getFeetY() - (npc.isLying() ? 0 : 50)));
    }

    protected static java.awt.Point centre(java.awt.Rectangle box) {
        return new java.awt.Point(box.x + box.width / 2, box.y + box.height / 2);
    }

    protected void placeMouse(java.awt.Point point) {
        game.getMouse().placeAt(point.x, point.y);
    }

    // A press held for one update, then let go (the click path reads the press).
    protected void click(java.util.function.Supplier<java.awt.Point> at) {
        then(1, () -> {
            java.awt.Point point = at.get();
            placeMouse(point);
            game.getMouse().setLeftPressed(true);
        });
        then(2, () -> game.getMouse().setLeftPressed(false));
    }

    protected String playerPlace() {
        return "(" + Math.round(player.getFeetX()) + ", " + Math.round(player.getFeetY()) + ")";
    }

    protected String distance(Npc npc) {
        return String.format(java.util.Locale.ROOT, "%.1f", zone.distanceTo(npc));
    }

    protected String rowsOf(NpcTalkPanel.OptionList list) {
        StringBuilder titles = new StringBuilder();
        for (NpcTalkPanel.MenuRow row : list.getRows()) {
            titles.append(titles.length() == 0 ? "" : ", ").append(row.getOption().title());
        }
        return titles.toString();
    }
}
