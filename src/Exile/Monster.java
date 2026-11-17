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
    // Defaults: a Drowned zombie of the Twilight Strand (level 1). Values are estimates
    // except the experience (MonsterVarieties: Drowned 90%). Other kinds (Hillock) change
    // them in their constructor.
    protected double maximumLife = 22;
    protected double minDamage = 3;
    protected double maxDamage = 6;
    protected double noticeRange = 520;
    protected double giveUpRange = 1100;
    protected double attackReach = 70;
    // How far in front the blow reaches when it lands (a little more than to start it).
    protected double hitReach = 95;
    // Fraction of the swing at which the blow lands.
    protected double hitMoment = 0.55;
    protected int attackCooldown = 50;
    // Monsters keep this far apart from each other and from the player.
    protected double spacing = 46;
    // A hit stuns (flinch, interrupting a swing) only if it takes this share of maximum life.
    protected double stunShare = 0.25;
    // Experience it gives, in percent of a normal monster of its level.
    protected double experiencePercent = 90;
    // Same as the path finder's grid, so every route it finds is wide enough.
    private static final double BODY_RADIUS = 12;

    // Largest search for a route (cells): enough to go around a cliff, cheap enough
    // for many monsters.
    private static final int SEARCH_CELLS = 3000;
    private static final int REPATH_UPDATES = 30;

    private final Random random;
    private Route route;
    private int repathIn;
    private double life;
    private boolean chasing;
    private boolean hitDone;
    private int cooldown;

    public Monster(double feetX, double feetY, long seed) {
        this(feetX, feetY, seed, ZOMBIE_SHEETS);
    }

    // sheets: one sprite sheet per Creature.State.
    protected Monster(double feetX, double feetY, long seed, String[] sheets) {
        super(feetX, feetY, sheets);
        random = new Random(seed);
        // Spread the route searches of different monsters over different updates.
        repathIn = random.nextInt(REPATH_UPDATES);
    }

    // One update of behaviour. crowd: the other monsters, to keep apart from.
    public void think(Player player, Ground ground, PathFinder paths, List<Monster> crowd) {
        fillLife();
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
        if (!chasing && distance <= noticeRange) {
            chasing = true;
        } else if (chasing && distance > giveUpRange) {
            chasing = false;
        }
        if (!chasing) {
            stop();
            return;
        }
        if (distance <= attackReach) {
            face(Facing.fromVector(dx, dy));
            if (cooldown == 0) {
                chooseAttack();
                attack();
                hitDone = false;
                cooldown = attackCooldown + getStateDuration(State.ATTACK);
            } else {
                stop();
            }
            return;
        }
        double stepX = dx;
        double stepY = dy;
        double step = Math.min(getSpeed(), distance - attackReach + 1);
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
        if (!ground.step(this, stepX, stepY, step, BODY_RADIUS, crowd, spacing)) {
            stop();
        }
    }

    private void landBlow(Player player, double dx, double dy, double distance) {
        if (hitDone || getStateUpdates() < getStateDuration(State.ATTACK) * hitMoment) {
            return;
        }
        hitDone = true;
        double facingAngle = Math.toRadians(getFacing().degrees());
        boolean inFront = distance == 0
                || (dx * Math.cos(facingAngle) + dy * Math.sin(facingAngle)) / distance > 0.2;
        if (distance <= hitReach && inFront) {
            player.takeDamage(minDamage + random.nextDouble() * (maxDamage - minDamage));
        }
    }

    // Loses life (a big hit also makes it flinch, interrupting a swing); at 0 it dies.
    public void takeDamage(double amount) {
        fillLife();
        if (isDead() || amount <= 0) {
            return;
        }
        chasing = true;
        life -= amount;
        if (life <= 0) {
            life = 0;
            die();
        } else if (amount >= maximumLife * stunShare) {
            setState(State.FLINCH);
        }
    }

    // Called just before each swing: a monster with several attacks picks one here.
    protected void chooseAttack() {
    }

    // The life starts full once the kind has set its maximum (first update).
    private void fillLife() {
        if (life == 0 && !isDead()) {
            life = maximumLife;
        }
    }

    public double getMaximumLife() {
        return maximumLife;
    }

    // Name shown over its life bar (unique monsters), or null.
    public String getName() {
        return null;
    }

    // Unique monsters (bosses): a life bar at the top of the screen, more loot.
    public boolean isUnique() {
        return false;
    }

    protected boolean isChasing() {
        return chasing;
    }

    protected Random getRandom() {
        return random;
    }

    public double getLife() {
        fillLife();
        return life;
    }

    public double getExperiencePercent() {
        return experiencePercent;
    }
}
