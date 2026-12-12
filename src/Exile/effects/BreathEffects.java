package Exile.effects;

import Engine.Canvas;
import Exile.actors.Monster;
import Exile.combat.Damage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntToDoubleFunction;
import java.util.function.Supplier;

// A monster's fire breath (the Cannibal Fire-eater's, spec 153): each volley of flames it lets go, the flames in
// the air with the fire spray's particles riding on them (FireSprayArt), the particles of ended flames living out
// their lives, and the breath hits on the player. The flames are monster shots of SkillEffects (moved, stopped by
// terrain and hitting the player there); a volley hits the player at most once, a spell with no accuracy roll.
// Owned, updated and drawn by SkillEffects.
public final class BreathEffects {
    // How many releases and hits are kept for the capture scenarios (the newest; older ones are dropped).
    private static final int KEPT = 16;

    private final SkillEffects effects;
    private final FireSprayArt art = FireSprayArt.get();
    private final List<Flame> flying = new ArrayList<>();
    private final List<Flame> fading = new ArrayList<>();
    private final List<Volley> releases = new ArrayList<>();
    private final List<BreathHit> hits = new ArrayList<>();
    private int volleysReleased;
    private int hitsMade;

    BreathEffects(SkillEffects effects) {
        this.effects = effects;
    }

    // One volley: who let it go, where on the ground (x, y) toward which aim (radians), its number since the zone
    // began, and whether it has hit the player yet.
    public static final class Volley {
        private final Monster shooter;
        private final double x;
        private final double y;
        private final double aim;
        private final int number;
        private boolean hit;

        Volley(Monster shooter, double x, double y, double aim, int number) {
            this.shooter = shooter;
            this.x = x;
            this.y = y;
            this.aim = aim;
            this.number = number;
        }

        public Monster getShooter() {
            return shooter;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getAim() {
            return aim;
        }

        public int getNumber() {
            return number;
        }

        public boolean hasHit() {
            return hit;
        }

        // The first flame of the volley to reach the player hits him; any other flies on. True: this one hits.
        boolean takeHit() {
            if (hit) {
                return false;
            }
            hit = true;
            return true;
        }
    }

    // One flame: its volley, its direction (radians), its point on the ground (the projectile's own, moved by
    // SkillEffects), how high it flies, and its particles' play (null without the art).
    public static final class Flame {
        private final Volley volley;
        private final double angle;
        private final double[] position;
        private final double lift;
        private final ParticlePlayer.Play play;

        Flame(Volley volley, double angle, double[] position, double lift, ParticlePlayer.Play play) {
            this.volley = volley;
            this.angle = angle;
            this.position = position;
            this.lift = lift;
            this.play = play;
        }

        public Volley getVolley() {
            return volley;
        }

        public double getAngle() {
            return angle;
        }

        // Its point on the ground, and where it is drawn (x, y lifted), world px; copies.
        public double[] getGroundPoint() {
            return position.clone();
        }

        public double[] getDrawnAt() {
            return new double[]{position[0], position[1] - lift};
        }

        public double getLift() {
            return lift;
        }

        public ParticlePlayer.Play getPlay() {
            return play;
        }

        public int countParticles() {
            return play == null ? 0 : play.countParticles();
        }
    }

    // A volley's hit on the player: its volley, the damage before defences, the life he lost, and whether an
    // accuracy roll was made (never: the breath is a spell).
    public record BreathHit(Volley volley, Damage damage, double lifeLost, boolean accuracyRolled) {
    }

    // A volley of `count` flames from (x, y) on the ground, the flame i turned offsetDegrees(i) off `aim`, each
    // flying straight at `speed` px per update for `range` px, drawn `lift` px up; `hit`: the damage of its hit.
    // Called while no loop over the projectiles is going on (Monster.releaseShots): they fly from the next update.
    public Volley release(Monster shooter, double x, double y, double aim, int count, IntToDoubleFunction offsetDegrees,
                          double speed, double range, double lift, Supplier<Damage> hit) {
        Volley volley = new Volley(shooter, x, y, aim, ++volleysReleased);
        keep(releases, volley);
        for (int i = 0; i < count; i++) {
            double angle = aim + Math.toRadians(offsetDegrees.applyAsDouble(i));
            ParticlePlayer.Play play = art.plays() ? art.start(x, y - lift, angle, effects.nextPlaySeed()) : null;
            double[] position = {x, y};
            Flame flame = new Flame(volley, angle, position, lift, play);
            flying.add(flame);
            effects.addBreathFlameNow(position, angle, shooter, speed, range, hit, flame);
        }
        return volley;
    }

    // A flame's end (a wall, the end of its range): its particles stop coming and live out their lives.
    void ended(Flame flame) {
        flying.remove(flame);
        if (flame.play != null) {
            flame.play.stop();
            fading.add(flame);
        }
    }

    void recordHit(Volley volley, Damage damage, double lifeLost, boolean accuracyRolled) {
        keep(hits, new BreathHit(volley, damage, lifeLost, accuracyRolled));
        hitsMade++;
    }

    private static <T> void keep(List<T> list, T item) {
        if (list.size() == KEPT) {
            list.remove(0);
        }
        list.add(item);
    }

    // The ended flames' particles play on; those over leave.
    void update() {
        for (int i = fading.size() - 1; i >= 0; i--) {
            fading.get(i).play.update();
            if (fading.get(i).play.isOver()) {
                fading.remove(i);
            }
        }
    }

    // The ended flames' particles, over the creatures (a flame in the air is drawn with its projectile).
    void draw(Canvas canvas) {
        for (Flame flame : fading) {
            flame.play.draw(canvas, true);
            flame.play.draw(canvas, false);
        }
    }

    // Test hooks: the flames in the air and the ended ones still playing, the newest releases and hits, their
    // totals, the live particles in all, the art.
    public List<Flame> getFlying() {
        return flying;
    }

    public List<Flame> getFading() {
        return fading;
    }

    public List<Volley> getReleases() {
        return releases;
    }

    public List<BreathHit> getHits() {
        return hits;
    }

    public int getVolleysReleased() {
        return volleysReleased;
    }

    public int getHitsMade() {
        return hitsMade;
    }

    public int countParticles() {
        int count = 0;
        for (Flame flame : flying) {
            count += flame.countParticles();
        }
        for (Flame flame : fading) {
            count += flame.countParticles();
        }
        return count;
    }

    public FireSprayArt getArt() {
        return art;
    }
}
