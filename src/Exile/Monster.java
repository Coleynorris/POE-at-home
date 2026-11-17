package Exile;

import Engine.Facing;

import java.util.List;
import java.util.Random;

// A monster with simple behaviour:
//   idle   until the player comes within notice range,
//   chase  the player: straight at it when nothing is in the way, else along a route
//          around walls and objects (found again every half second),
//   attack when in reach: the blow lands part-way through the swing, and only hits if
//          the player is still in reach and in front; then waits before swinging again,
//   gives up the chase if the player gets far away.
// Big hits make it flinch (which interrupts its swing); at 0 life it dies.
public class Monster extends Creature {
    // A Drowned zombie of the Twilight Strand (level 1). Values are estimates.
    private static final double LIFE = 22;
    private static final double MIN_DAMAGE = 3;
    private static final double MAX_DAMAGE = 6;
    private static final double NOTICE_RANGE = 520;
    private static final double GIVE_UP_RANGE = 1100;
    private static final double ATTACK_REACH = 70;
    // How far in front the blow reaches when it lands (a little more than to start it).
    private static final double HIT_REACH = 95;
    // Fraction of the swing at which the blow lands.
    private static final double HIT_MOMENT = 0.55;
    private static final int ATTACK_COOLDOWN = 50;
    // Same as the path finder's grid, so every route it finds is wide enough.
    private static final double BODY_RADIUS = 12;
    // Monsters keep this far apart from each other and from the player.
    private static final double SPACING = 46;
    // A hit stuns (flinch, interrupting a swing) only if it takes this share of maximum life.
    private static final double STUN_SHARE = 0.25;

    // Largest search for a route (cells): enough to go around a cliff, cheap enough
    // for many monsters.
    private static final int SEARCH_CELLS = 3000;
    private static final int REPATH_UPDATES = 30;

    private final Random random;
    private Route route;
    private int repathIn;
    private double life = LIFE;
    private boolean chasing;
    private boolean hitDone;
    private int cooldown;

    public Monster(double feetX, double feetY, long seed) {
        super(feetX, feetY);
        random = new Random(seed);
        // Spread the route searches of different monsters over different updates.
        repathIn = random.nextInt(REPATH_UPDATES);
    }

    // One update of behaviour. crowd: the other monsters, to keep apart from.
    public void think(Player player, Ground ground, PathFinder paths, List<Monster> crowd) {
        if (isDead()) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
        }
        double dx = player.getFeetX() - getFeetX();
        double dy = player.getFeetY() - getFeetY();
        double distance = Math.hypot(dx, dy);

        if (getState() == State.ATTACK) {
            landBlow(player, dx, dy, distance);
            return;
        }
        if (!canAct()) {
            return;
        }
        if (player.isDead()) {
            chasing = false;
            stop();
            return;
        }
        if (!chasing && distance <= NOTICE_RANGE) {
            chasing = true;
        } else if (chasing && distance > GIVE_UP_RANGE) {
            chasing = false;
        }
        if (!chasing) {
            stop();
            return;
        }
        if (distance <= ATTACK_REACH) {
            face(Facing.fromVector(dx, dy));
            if (cooldown == 0) {
                attack();
                hitDone = false;
                cooldown = ATTACK_COOLDOWN + getStateDuration(State.ATTACK);
            } else {
                stop();
            }
            return;
        }
        double stepX = dx;
        double stepY = dy;
        double step = Math.min(getSpeed(), distance - ATTACK_REACH + 1);
        if (--repathIn <= 0 && paths.takeSearch()) {
            repathIn = REPATH_UPDATES;
            route = paths.isClear(getFeetX(), getFeetY(), player.getFeetX(), player.getFeetY()) ? null
                    : new Route(paths.find(getFeetX(), getFeetY(), player.getFeetX(), player.getFeetY(), SEARCH_CELLS),
                            player.getFeetX(), player.getFeetY());
        }
        double[] waypoint = route == null ? null : route.next(getFeetX(), getFeetY());
        if (waypoint != null) {
            stepX = waypoint[0] - getFeetX();
            stepY = waypoint[1] - getFeetY();
            step = Math.min(getSpeed(), Math.hypot(stepX, stepY));
        }
        if (!ground.step(this, stepX, stepY, step, BODY_RADIUS, crowd, SPACING)) {
            stop();
        }
    }

    private void landBlow(Player player, double dx, double dy, double distance) {
        if (hitDone || getStateUpdates() < getStateDuration(State.ATTACK) * HIT_MOMENT) {
            return;
        }
        hitDone = true;
        double facingAngle = Math.toRadians(getFacing().degrees());
        boolean inFront = distance == 0
                || (dx * Math.cos(facingAngle) + dy * Math.sin(facingAngle)) / distance > 0.2;
        if (distance <= HIT_REACH && inFront) {
            player.takeDamage(MIN_DAMAGE + random.nextDouble() * (MAX_DAMAGE - MIN_DAMAGE));
        }
    }

    // Loses life (a big hit also makes it flinch, interrupting a swing); at 0 it dies.
    public void takeDamage(double amount) {
        if (isDead() || amount <= 0) {
            return;
        }
        chasing = true;
        life -= amount;
        if (life <= 0) {
            life = 0;
            die();
        } else if (amount >= LIFE * STUN_SHARE) {
            setState(State.FLINCH);
        }
    }

    public double getLife() {
        return life;
    }
}
