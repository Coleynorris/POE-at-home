package Exile.world;

import Exile.actors.Creature;
import java.util.List;

// Where creatures can stand in a zone, and how they move over it: the walkable ground
// of the terrain, minus solid objects, and optionally keeping away from other creatures.
// Used by the player and the monsters alike.
public class Ground {
    // Directions tried, in degrees away from the wanted one, when the way is blocked.
    private static final double[] SLIDE_TURNS = {0, 15, 30, 45, 60, 75, 88};
    // Points around the feet (in body radii) that must all be on walkable ground.
    static final double[][] BODY_POINTS = {
            {0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0.7, 0.7}, {-0.7, 0.7}, {0.7, -0.7}, {-0.7, -0.7}};

    private final Terrain terrain;
    private final ZoneObjects objects;
    // The instance's barrels and chests (a standing barrel or a chest is in the way).
    private List<Container> containers = List.of();

    public Ground(Terrain terrain, ZoneObjects objects) {
        this.terrain = terrain;
        this.objects = objects;
    }

    Terrain getTerrain() {
        return terrain;
    }

    ZoneObjects getObjects() {
        return objects;
    }

    // The containers of the instance the zone shows. Set after the path grid is made (it is
    // shared by every instance), so only the steps go round them, not the routes.
    public void setContainers(List<Container> containers) {
        this.containers = containers;
    }

    // The feet need room on every side: walkable ground all around, no solid object.
    public boolean canStandAt(double x, double y, double radius) {
        for (double[] offset : BODY_POINTS) {
            if (!terrain.isSand(x + offset[0] * radius, y + offset[1] * radius)) {
                return false;
            }
        }
        for (Container container : containers) {
            if (container.blocks(x, y, radius)) {
                return false;
            }
        }
        return !objects.isBlocked(x, y, radius);
    }

    // Moves the creature one step (at most `step` pixels) toward (dx, dy). If the way is
    // blocked, tries directions turned a little more to one side, then the other, so it
    // glides along walls and around objects. The side that worked is tried first next
    // time, so it doesn't wobble. others: creatures to keep `spacing` pixels away from
    // (may be null). Returns false when every direction is blocked.
    public boolean step(Creature creature, double dx, double dy, double step, double radius,
                        List<? extends Creature> others, double spacing) {
        double wanted = Math.atan2(dy, dx);
        int side = creature.getSlideSide();
        for (double turn : SLIDE_TURNS) {
            for (int attempt = 0; attempt < 2; attempt++) {
                double angle = wanted + Math.toRadians(turn) * (attempt == 0 ? side : -side);
                double stepX = Math.cos(angle) * step;
                double stepY = Math.sin(angle) * step;
                double x = creature.getFeetX() + stepX;
                double y = creature.getFeetY() + stepY;
                if (canStandAt(x, y, radius) && isClear(creature, x, y, others, spacing)) {
                    if (turn != 0 && attempt == 1) {
                        creature.setSlideSide(-side);
                    }
                    creature.move(stepX, stepY);
                    return true;
                }
                if (turn == 0) {
                    break;
                }
            }
        }
        return false;
    }

    // True if (x, y) is far enough from every other living creature. Moving away from
    // one that is already too close is always allowed, so creatures never lock together.
    private static boolean isClear(Creature self, double x, double y, List<? extends Creature> others, double spacing) {
        if (others == null) {
            return true;
        }
        for (Creature other : others) {
            if (other == self || other.isDead()) {
                continue;
            }
            double after = Math.hypot(other.getFeetX() - x, other.getFeetY() - y);
            if (after < spacing) {
                double before = Math.hypot(other.getFeetX() - self.getFeetX(), other.getFeetY() - self.getFeetY());
                if (after < before) {
                    return false;
                }
            }
        }
        return true;
    }
}
