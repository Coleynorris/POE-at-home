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

// A Drowned of a given level that only stands (as StandingMonster, which is level 1).
public class StandingDrowned extends Monster {
    StandingDrowned(double x, double y, long seed, int level) {
        super(x, y, seed, level);
    }

    @Override
    public void think(Player player, Ground ground, PathFinder paths, java.util.List<Monster> crowd) {
        if (!isDead()) {
            stop();
        }
    }
}
