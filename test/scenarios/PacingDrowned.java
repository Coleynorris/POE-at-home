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

// A Drowned that stands, or walks back and forth along one line when told to (it never
// notices or hits the player), for bleed_use's moving bleed.
public class PacingDrowned extends Monster {
    private static final int TURN_UPDATES = 40;
    boolean walking;
    double directionX;
    double directionY;
    private int turnIn = TURN_UPDATES / 2;

    PacingDrowned(double x, double y, long seed) {
        super(x, y, seed);
    }

    @Override
    public void think(Player player, Ground ground, PathFinder paths, java.util.List<Monster> crowd) {
        if (isDead()) {
            return;
        }
        if (!walking) {
            stop();
            return;
        }
        if (--turnIn <= 0) {
            directionX = -directionX;
            directionY = -directionY;
            turnIn = TURN_UPDATES;
        }
        move(directionX, directionY);
    }
}
