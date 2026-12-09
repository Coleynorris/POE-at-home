package scenarios;

import Exile.world.Ground;
import Exile.actors.Monster;
import Exile.world.PathFinder;
import Exile.actors.Player;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// A monster nobody sees (not drawn, counted as dead, so it is never hit, hovered or
// counted) whose think() runs the scenario's code. ZoneScene calls think() inside its
// update, in the middle of its loop over the monsters: where a summon or a death would
// change the lists in normal play.
public class ScriptMonster extends Monster {
    private final Runnable script;

    ScriptMonster(double x, double y, Runnable script) {
        super(x, y, 0);
        this.script = script;
    }

    @Override
    public void think(Player player, Ground ground, PathFinder paths, java.util.List<Monster> crowd) {
        script.run();
    }

    @Override
    public void update() {
    }

    @Override
    public void draw(Engine.Canvas canvas) {
    }

    @Override
    public boolean isDead() {
        return true;
    }
}
