package scenarios;

import Exile.combat.Damage;
import Exile.actors.Hillock;
import Exile.world.InstanceCache;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pointAtWorld;

// Spec 026: zone exits. Steps run on every update, the loading screen's too (zone is null
// then), so a shot can be taken during the transition. The other monsters of the Strand
// are taken out and Hillock doesn't notice the player, so nothing walks into the shots.
public abstract class ExitScript implements CaptureScenario {
    protected static final java.awt.Point MOUSE_AWAY = new java.awt.Point(1600, 620);
    private static final int WAIT_LIMIT = 1200;
    protected ExileGame game;
    protected ZoneScene zone;
    protected Player player;
    protected Hillock hillock;
    protected ZoneMap.Exit exit;
    // The instance cache's clock (milliseconds), moved by hand for the expiry check.
    protected long clock = 1_000_000;
    private final InstanceCache cache = new InstanceCache(() -> clock);
    private final java.util.List<Runnable> actions = new java.util.ArrayList<>();
    private final java.util.List<Integer> waits = new java.util.ArrayList<>();
    private final java.util.List<java.util.function.BooleanSupplier> conditions = new java.util.ArrayList<>();
    private boolean started;
    private int index;
    private int waitLeft;
    private int waited;
    // Frame times while the mouse hovers or clicks an exit (AC7: none over 50 ms).
    protected boolean timingHover;
    protected final java.util.List<Double> hoverFrames = new java.util.ArrayList<>();

    @Override
    public boolean startsWithTestingKit() {
        return false;
    }

    @Override
    public InstanceCache makeInstanceCache() {
        return cache;
    }

    protected abstract String name();

    protected abstract void script();

    @Override
    public void update(ExileGame game, int updatesInZone) {
        zone = game.getCurrentZone();
        if (!started) {
            if (zone == null || updatesInZone < 30) {
                return;
            }
            started = true;
            this.game = game;
            player = game.getPlayer();
            FrameCapture.allowFrames(9000);
            zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster instanceof Hillock found) {
                    hillock = found;
                    found.setNoticeRange(0);
                }
            }
            exit = zone.getInstance().getMap().getExits().get(0);
            game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            note("exits of " + zone.getArea().getId() + ": " + describeExits(zone));
            script();
        }
        if (timingHover) {
            hoverFrames.add(game.getLastFrameMillis());
        }
        if (waitLeft > 0) {
            waitLeft--;
            return;
        }
        if (index >= actions.size()) {
            game.stop();
            return;
        }
        java.util.function.BooleanSupplier condition = conditions.get(index);
        if (condition != null && !condition.getAsBoolean()) {
            if (++waited < WAIT_LIMIT) {
                return;
            }
            note("waited " + WAIT_LIMIT + " updates for step " + index + ", running it anyway  <-- WRONG");
        }
        waited = 0;
        waitLeft = waits.get(index) - 1;
        actions.get(index++).run();
    }

    protected void then(int wait, Runnable step) {
        thenWhen(null, wait, step);
    }

    protected void thenWhen(java.util.function.BooleanSupplier condition, int wait, Runnable step) {
        actions.add(step);
        waits.add(wait);
        conditions.add(condition);
    }

    protected void note(String text) {
        FrameCapture.note(name() + ": " + text);
    }

    protected static String describeExits(ZoneScene zone) {
        ZoneMap map = zone.getInstance().getMap();
        StringBuilder text = new StringBuilder();
        for (ZoneMap.Exit each : map.getExits()) {
            text.append(text.length() == 0 ? "" : "; ").append(each.getTiles().size()).append(" tiles around (")
                    .append(Math.round(each.getCentreX())).append(", ").append(Math.round(each.getCentreY()))
                    .append(") -> ").append(each.getTarget()).append(" \"").append(zone.getExits().exitLabel(each))
                    .append("\", lock ").append(each.getLock()).append(", no return ").append(each.isNoReturn())
                    .append(", open = ").append(zone.getExits().describeExitOpen(each));
        }
        return text.toString();
    }

    // Puts the player, stopped, on open ground about that far from the exit's nearest tile.
    protected void standFromExit(double distance) {
        ZoneMap map = zone.getInstance().getMap();
        for (double extra = 0; extra < 400; extra += 10) {
            for (int degrees = 0; degrees < 360; degrees += 10) {
                double angle = Math.toRadians(180 + degrees);
                double x = exit.getCentreX() + Math.cos(angle) * (distance + extra);
                double y = exit.getCentreY() + Math.sin(angle) * (distance + extra);
                double away = map.distanceTo(exit, x, y);
                if (zone.isOpenGround(x, y) && Math.abs(away - distance) <= 20) {
                    player.placeAt(x, y);
                    player.stop();
                    paintGroundAround(zone, player);
                    note(String.format(java.util.Locale.ROOT, "player put at (%.0f, %.0f), %.0f px from the exit's"
                            + " nearest tile", x, y, away));
                    return;
                }
            }
        }
        throw new IllegalStateException("No open ground " + distance + " px from the exit");
    }

    // The mouse on a world point (the camera centred on the player first, as the zone does).
    protected void pointAtWorld(double x, double y) {
        zone.getCamera().centerOn(player.getFeetX(), player.getFeetY());
        game.getMouse().placeAt(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y));
    }

    protected void pointAtExit(ZoneMap.Exit which) {
        pointAtWorld(which.getCentreX(), which.getCentreY());
    }

    protected String exitDistance() {
        return String.format(java.util.Locale.ROOT, "%.1f",
                zone.getInstance().getMap().distanceTo(exit, player.getFeetX(), player.getFeetY()));
    }

    protected String feet() {
        return Math.round(player.getFeetX()) + "," + Math.round(player.getFeetY());
    }

    // Kills Hillock through the player's hit path (it sets a1q1-KilledHillock).
    protected void killHillock() {
        zone.strike(hillock, Damage.physical(1e7));
    }

    protected void noteLabel(String label) {
        String text = zone.getExits().getLastExitLabel();
        note(label + ": exit label = " + (text == null ? "(none)" : text) + ", label box "
                + (zone.getRenderer().getLastExitPromptBox() == null ? "none" : zone.getRenderer().getLastExitPromptBox().toString()
                .replace("java.awt.Rectangle", "")) + ", mouse " + game.getMouse().getX() + ","
                + game.getMouse().getY());
    }

    protected void noteHoverFrames() {
        note(frameTimeSummary("AC7 frames while hovering or clicking an exit", hoverFrames));
        note(frameLimits("AC7 hover/click", hoverFrames));
    }
}
