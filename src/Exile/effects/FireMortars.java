package Exile.effects;

import Engine.Canvas;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.Damage;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

// The fire-throwing Cannibals' burning wood (spec 152, T:grantedeffects r2278 ScavengerThrowFire, its projectile
// T:projectiles r568 ScavengerFireMortar with UseTargetLocation): lobbed from the thrower's hand to the spot where the
// player stood at the release, over anything in the way, it bursts there in an area attack. Owned by SkillEffects,
// which updates and draws it. Placeholder look (no game art): a dark-brown stick with an orange flame at one end, high
// over the sand, its shadow on the ground under it; the landing is SkillEffects' fire burst.
public class FireMortars {
    // It leaves at the monster shots' height (SkillEffects.FLIGHT_HEIGHT) and lands on the ground, lifted by an arc
    // at mid-flight (reference 152 F10: the planner's choice, unverified; no table gives the lob's height).
    public static final double LAUNCH_HEIGHT = SkillEffects.getFlightHeight();
    public static final double ARC = 120;
    // The placeholder stick and its flame (px).
    private static final int STICK_LENGTH = 26;
    private static final float STICK_WIDTH = 6f;
    private static final int GLOW_SIZE = 18;
    private static final int CORE_SIZE = 9;
    private static final int SHADOW_WIDTH = 24;
    private static final int SHADOW_HEIGHT = 10;
    // How fast the stick turns over in the air: one radian per this many px along the ground.
    private static final double TUMBLE = 40;
    private static final Color STICK = new Color(78, 48, 24);
    private static final Color GLOW = new Color(255, 130, 20, 170);
    private static final Color CORE = new Color(255, 225, 110);
    private static final Color SHADOW = new Color(0, 0, 0, 110);

    // What one landing did, for capture scenarios: its thrower, its point, how far the player's feet were from it,
    // whether he was within its radius and hit (false: out of the radius, dead, or evaded), the damage before his
    // defences (null without a hit) and the life he lost.
    public record Landing(Monster thrower, double x, double y, double playerDistance, boolean inRadius, boolean hit,
                          Damage damage, double lifeLost) {
    }

    // One piece of wood in the air, for capture scenarios: its point on the ground, its lift, and the world point
    // where it is drawn (straight above the ground point by the lift).
    public record InAir(Monster thrower, double groundX, double groundY, double lift) {
        public double drawnY() {
            return groundY - lift;
        }
    }

    // One piece of wood: where it left and lands, how far it goes along the ground and has gone.
    private static final class Wood {
        final Monster thrower;
        final Supplier<Damage> hit;
        final double fromX;
        final double fromY;
        final double toX;
        final double toY;
        final double length;
        final double speed;
        final double radius;
        double travelled;

        Wood(Monster thrower, Supplier<Damage> hit, double fromX, double fromY, double toX, double toY, double speed,
             double radius) {
            this.thrower = thrower;
            this.hit = hit;
            this.fromX = fromX;
            this.fromY = fromY;
            this.toX = toX;
            this.toY = toY;
            this.length = Math.hypot(toX - fromX, toY - fromY);
            this.speed = speed;
            this.radius = radius;
        }

        double share() {
            return length <= 0 ? 1 : travelled / length;
        }

        double x() {
            return fromX + (toX - fromX) * share();
        }

        double y() {
            return fromY + (toY - fromY) * share();
        }
    }

    private final SkillEffects effects;
    private final List<Wood> flying = new ArrayList<>();
    // The landings of the last update (cleared at the start of each).
    private final List<Landing> landings = new ArrayList<>();

    FireMortars(SkillEffects effects) {
        this.effects = effects;
    }

    // The lift above the ground at a share t (0 to 1) of the flight: from the launch height down to the ground, plus
    // the arc (ARC px at the middle).
    public static double liftAt(double t) {
        return LAUNCH_HEIGHT * (1 - t) + 4 * ARC * t * (1 - t);
    }

    // A piece of wood leaves (fromX, fromY) for the spot (toX, toY), `speed` px per update along the ground; where it
    // lands, the player within `radius` px is struck by thrower's attack (hit rolled then).
    public void launch(Monster thrower, double fromX, double fromY, double toX, double toY, double speed, double radius,
                       Supplier<Damage> hit) {
        flying.add(new Wood(thrower, hit, fromX, fromY, toX, toY, speed, radius));
    }

    // One update: each piece moves on; one whose distance left is a step or less lands on its spot. Terrain does not
    // stop it (it flies over). Totems are not hit.
    void update(Player player) {
        landings.clear();
        for (int i = flying.size() - 1; i >= 0; i--) {
            Wood wood = flying.get(i);
            if (wood.length - wood.travelled > wood.speed) {
                wood.travelled += wood.speed;
                continue;
            }
            wood.travelled = wood.length;
            flying.remove(i);
            land(wood, player);
        }
    }

    // The burst at the spot, and the player within its radius rolled against (as the monsters' shots are).
    private void land(Wood wood, Player player) {
        effects.addBurst(wood.toX, wood.toY, wood.radius);
        double distance = Math.hypot(player.getFeetX() - wood.toX, player.getFeetY() - wood.toY);
        boolean inRadius = !player.isDead() && distance <= wood.radius;
        SkillEffects.MonsterShot shot = inRadius ? effects.strikePlayer(wood.thrower, wood.hit, player, true) : null;
        boolean hit = shot != null && shot.hit();
        landings.add(new Landing(wood.thrower, wood.toX, wood.toY, distance, inRadius, hit,
                hit ? shot.damage() : null, hit ? shot.lifeLost() : 0));
    }

    // The shadows on the ground, under the creatures.
    void drawGround(Canvas canvas) {
        for (Wood wood : flying) {
            canvas.drawArc((int) Math.round(wood.x()) - SHADOW_WIDTH / 2, (int) Math.round(wood.y()) - SHADOW_HEIGHT / 2,
                    SHADOW_WIDTH, SHADOW_HEIGHT, 0, 360, SHADOW);
        }
    }

    // The sticks in the air, over the creatures: tumbling end over end, the flame at the leading end.
    void drawAir(Canvas canvas) {
        for (Wood wood : flying) {
            double x = wood.x();
            double y = wood.y() - liftAt(wood.share());
            double turn = wood.travelled / TUMBLE;
            double halfX = Math.cos(turn) * STICK_LENGTH / 2;
            double halfY = Math.sin(turn) * STICK_LENGTH / 2;
            int tailX = (int) Math.round(x - halfX);
            int tailY = (int) Math.round(y - halfY);
            int headX = (int) Math.round(x + halfX);
            int headY = (int) Math.round(y + halfY);
            canvas.drawLine(tailX, tailY, headX, headY, STICK_WIDTH, STICK);
            canvas.drawCircle(headX - GLOW_SIZE / 2, headY - GLOW_SIZE / 2, GLOW_SIZE, GLOW);
            canvas.drawCircle(headX - CORE_SIZE / 2, headY - CORE_SIZE / 2, CORE_SIZE, CORE);
        }
    }

    // The wood in the air now (made on each call: for capture scenarios).
    public List<InAir> getInAir() {
        List<InAir> all = new ArrayList<>(flying.size());
        for (Wood wood : flying) {
            all.add(new InAir(wood.thrower, wood.x(), wood.y(), liftAt(wood.share())));
        }
        return all;
    }

    // The landings of the last update.
    public List<Landing> getLandings() {
        return landings;
    }

    // Pieces in the air now.
    public int countInAir() {
        return flying.size();
    }
}
