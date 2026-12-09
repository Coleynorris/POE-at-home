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

// A Drowned that only stands (it doesn't notice, walk to or hit the player), for shots.
public class StandingMonster extends Monster {
    StandingMonster(double x, double y, long seed) {
        super(x, y, seed);
    }

    @Override
    public void think(Player player, Ground ground, PathFinder paths, java.util.List<Monster> crowd) {
        if (!isDead()) {
            stop();
        }
    }
}
