package Exile.effects;

import Exile.world.CollisionRules;
import Exile.combat.Damage;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.SkillStats;
import Exile.world.ZoneMap;
import Engine.Canvas;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// Molten Strike's effects: the hit on the struck monster, the balls of magma thrown from it, their flights and
// landings, played from the game's particle file (MoltenStrikeArt), or the old ball and fire bursts without it.
// The rolls come from SkillEffects' random and the plays' seeds from its nextPlaySeed, so a seeded run rolls and
// plays the same; the fire bursts are SkillEffects' (the Fireball's end adds them too).
public final class MoltenEffects {
    private final SkillEffects effects;

    MoltenEffects(SkillEffects effects) {
        this.effects = effects;
    }

    // Molten Strike's effects (MoltenStrikeArt): the hits playing on struck monsters, the flights of landed balls
    // whose particles and trail live out their lives, the landings (the plays never draw from `random`, which
    // carries the gameplay; their seeds come from SkillEffects.nextPlaySeed).
    private final MoltenStrikeArt moltenArt = MoltenStrikeArt.get();
    private final List<ParticlePlayer.Play> moltenHits = new ArrayList<>();
    private final List<ParticlePlayer.Play> moltenFading = new ArrayList<>();
    private final List<ParticlePlayer.Play> moltenLandings = new ArrayList<>();
    private final List<List<ParticlePlayer.Play>> moltenPlays = List.of(moltenFading, moltenHits, moltenLandings);
    private ParticlePlayer.Play lastMoltenHit;
    private ParticlePlayer.Play lastMoltenLanding;

    // Molten Strike's balls of magma. Not in the game's tables (reference F7); from the wiki
    // (https://pathofexile.fandom.com/wiki/Molten_Strike, unverified against the data): they
    // land at random over a 270 degree arc (uniform in angle and distance), and explode with a
    // radius of 9 units. Units to pixels as the melee reach (Player.PIXELS_PER_UNIT).
    // The landing distance was the wiki's 5 to 20 units; real footage (spec 124, YouTube
    // lmklxPbpfRw 4:17.1, still 255-258-0.1/f022) shows the balls landing 187 and 237 px from
    // the hit for a character about 120 px high, a mean of 1.77 heights = 1.77 x our 123 px
    // Marauder / 8.70 px per unit = 25 units. The wiki's 15 unit spread is kept, moved out so
    // its middle is 25: 17.5 to 32.5 units (spec 124 allows this one change).
    public static final double BALL_MIN_DISTANCE = 17.5 * Player.PIXELS_PER_UNIT;
    public static final double BALL_MAX_DISTANCE = 32.5 * Player.PIXELS_PER_UNIT;
    public static final double BALL_RADIUS = 9 * Player.PIXELS_PER_UNIT;
    public static final double BALL_ARC_DEGREES = 270;
    // Flight time, about 0.4 s (unverified).
    public static final int BALL_FLIGHT_UPDATES = 24;
    // How high the arc goes, and the steps along the way checked for walls.
    public static final double BALL_ARC_HEIGHT = 90;
    private static final double BALL_STEP = 4;
    // The old look, drawn only when Molten Strike's particle file can't be played or is switched off
    // (MoltenStrikeArt.setShown(false)): a ball about 60 px across, a dark molten core with a bright rim, and a
    // trail; a plain fire burst for the hit and each landing.
    private static final int MAGMA_SIZE = 56;
    private static final int MAGMA_GLOW_SIZE = 76;
    private static final double[] TRAIL_STEPS = {0.05, 0.1, 0.15};
    private static final Color MAGMA_GLOW = new Color(255, 100, 10, 90);
    private static final Color[] MAGMA_COLOURS = {new Color(110, 15, 0), new Color(200, 50, 5),
            new Color(255, 150, 30), new Color(255, 230, 140)};
    private static final float[] MAGMA_STOPS = {0f, 0.45f, 0.8f, 1f};
    // The strike's old fire splash on the monster it hits (without the art).
    public static final double STRIKE_BURST_RADIUS = 60;

    // One ball of magma: where it leaves and lands, the hit it deals, and (filled in when it
    // lands) the monsters it hurt and each hit, for the capture scenarios.
    public static final class MagmaBall {
        public final double fromX;
        public final double fromY;
        public final double toX;
        public final double toY;
        public final double radius;
        public final SkillStats stats;
        public int updatesLeft = BALL_FLIGHT_UPDATES;
        public final List<Monster> hurt = new ArrayList<>();
        public final List<Damage> hits = new ArrayList<>();
        // The file's ball effect riding on it (chunks.ao), and its landing once it lands; null without the art.
        public ParticlePlayer.Play flight;
        private ParticlePlayer.Play landing;

        MagmaBall(double fromX, double fromY, double toX, double toY, double radius, SkillStats stats) {
            this.fromX = fromX;
            this.fromY = fromY;
            this.toX = toX;
            this.toY = toY;
            this.radius = radius;
            this.stats = stats;
        }

        public double getLandX() {
            return toX;
        }

        public double getLandY() {
            return toY;
        }

        public double getRadius() {
            return radius;
        }

        // Its hit's numbers: the strike's, times the balls' damage factor.
        public SkillStats getStats() {
            return stats;
        }

        public boolean hasLanded() {
            return updatesLeft <= 0;
        }

        public List<Monster> getHurt() {
            return hurt;
        }

        public List<Damage> getHits() {
            return hits;
        }

        public ParticlePlayer.Play getFlight() {
            return flight;
        }

        public ParticlePlayer.Play getLanding() {
            return landing;
        }

        // Where it is drawn now (x, y on the screen's world: the ground point lifted by the arc).
        public double[] drawnAt() {
            return ballAt(this, progress());
        }

        // Share of the flight done (0 at the strike, 1 on landing).
        public double progress() {
            return 1 - (double) updatesLeft / BALL_FLIGHT_UPDATES;
        }
    }

    private final List<MagmaBall> balls = new ArrayList<>();

    // Molten Strike's hit on a monster: the file's hit effect at its feet, facing along the swing (`angle`), or
    // the old fire burst without the art. The strike lands in ZoneScene.updateAttack, before updateBalls: the hit
    // plays its first update there in the same update, so the first frame shows its first particles.
    public void addMoltenHit(double feetX, double feetY, double angle) {
        if (!moltenArt.playsHit()) {
            effects.addBurst(feetX, feetY, STRIKE_BURST_RADIUS);
            return;
        }
        lastMoltenHit = moltenArt.startHit(feetX, feetY, angle, effects.nextPlaySeed());
        moltenHits.add(lastMoltenHit);
    }

    // Molten Strike: throws `count` balls from the struck monster's feet. Each lands at its
    // own random point of a 270 degree arc (one random facing for the throw), at a random
    // distance between the inner and outer landing radius. As in the game, a bigger area
    // widens the outer landing radius and each burst by the square root of the area
    // multiplier; the inner radius stays. A ball whose way crosses rock or the map's edge
    // (CollisionRules, TERRAIN layer) lands at the last open point before it. Each ball hits
    // with the strike's numbers times `damageFactor`.
    public List<MagmaBall> throwBalls(double x, double y, int count, SkillStats stats, double damageFactor, ZoneMap map) {
        List<MagmaBall> thrown = new ArrayList<>();
        double facing = effects.random.nextDouble() * Math.PI * 2;
        double halfArc = Math.toRadians(BALL_ARC_DEGREES) / 2;
        double scale = Math.sqrt(stats.areaMultiplier);
        double radius = BALL_RADIUS * scale;
        double outer = BALL_MAX_DISTANCE * scale;
        SkillStats ballStats = stats.withDamageTimes(damageFactor);
        for (int i = 0; i < count; i++) {
            double angle = facing + (effects.random.nextDouble() * 2 - 1) * halfArc;
            double distance = BALL_MIN_DISTANCE + effects.random.nextDouble() * (outer - BALL_MIN_DISTANCE);
            double[] land = lastOpenPoint(map, x, y, Math.cos(angle), Math.sin(angle), distance);
            MagmaBall ball = new MagmaBall(x, y, land[0], land[1], radius, ballStats);
            if (moltenArt.playsFlight()) {
                // The ball's effect rides on it from the struck monster's feet, toward where it lands.
                ball.flight = moltenArt.startFlight(x, y, Math.atan2(land[1] - y, land[0] - x), effects.nextPlaySeed());
            }
            thrown.add(ball);
        }
        balls.addAll(thrown);
        return thrown;
    }

    // The outer landing radius for an area multiplier.
    public static double outerLandingRadius(double areaMultiplier) {
        return BALL_MAX_DISTANCE * Math.sqrt(areaMultiplier);
    }

    // The point `distance` away along a direction, or the last point before terrain stops it.
    private static double[] lastOpenPoint(ZoneMap map, double x, double y, double dx, double dy, double distance) {
        double[] open = {x, y};
        for (double along = BALL_STEP; along < distance + BALL_STEP; along += BALL_STEP) {
            double step = Math.min(along, distance);
            double px = x + dx * step;
            double py = y + dy * step;
            if (CollisionRules.blocksAt(CollisionRules.Layer.TERRAIN, map, px, py)) {
                break;
            }
            open[0] = px;
            open[1] = py;
        }
        return open;
    }

    // Moves the balls; one landing hurts each living monster within its radius once (through
    // hitMonster, which rolls the hit chance and says whether it hit) and leaves a fire
    // flash. Balls never hurt the player. The fire bursts (shared with the Fireball) fade first, as before the move.
    public void updateBalls(List<Monster> monsters, SkillEffects.SkillHit hitMonster) {
        effects.fadeBursts();
        SkillEffects.updatePlays(moltenHits);
        SkillEffects.updatePlays(moltenFading);
        SkillEffects.updatePlays(moltenLandings);
        for (int i = balls.size() - 1; i >= 0; i--) {
            MagmaBall ball = balls.get(i);
            if (--ball.updatesLeft > 0) {
                if (ball.flight != null) {
                    // The emitters ride on the ball along its arc.
                    double[] at = ball.drawnAt();
                    ball.flight.moveTo(at[0], at[1]);
                    ball.flight.update();
                }
                continue;
            }
            balls.remove(i);
            if (ball.flight != null) {
                // Its sparks and trail stop coming at the landing point and live their lives out.
                ball.flight.moveTo(ball.toX, ball.toY);
                ball.flight.update();
                ball.flight.stop();
                moltenFading.add(ball.flight);
            }
            if (moltenArt.playsLanding(ball.stats.areaMultiplier)) {
                ball.landing = moltenArt.startLanding(ball.toX, ball.toY,
                        Math.atan2(ball.toY - ball.fromY, ball.toX - ball.fromX), ball.stats.areaMultiplier,
                        effects.nextPlaySeed());
                ball.landing.update();
                moltenLandings.add(ball.landing);
                lastMoltenLanding = ball.landing;
            } else {
                effects.addBurst(ball.toX, ball.toY, ball.radius);
            }
            for (Monster monster : monsters) {
                if (monster.isDead() || Math.hypot(monster.getFeetX() - ball.toX, monster.getFeetY() - ball.toY) > ball.radius) {
                    continue;
                }
                Damage hit = ball.stats.rollHit(effects.random);
                if (hitMonster.hit(monster, hit, ball.stats)) {
                    ball.hurt.add(monster);
                    ball.hits.add(hit);
                }
            }
        }
    }

    public int countBalls() {
        return balls.size();
    }

    // Test hooks: the newest Molten Strike hit and landing played (kept after they end), the plays going on, and
    // their live particles (hits, balls in flight, landed balls' fading flights, landings).
    public ParticlePlayer.Play getLastMoltenHit() {
        return lastMoltenHit;
    }

    public ParticlePlayer.Play getLastMoltenLanding() {
        return lastMoltenLanding;
    }

    public int countMoltenPlays() {
        int flying = 0;
        for (MagmaBall ball : balls) {
            flying += ball.flight == null ? 0 : 1;
        }
        return moltenHits.size() + moltenFading.size() + moltenLandings.size() + flying;
    }

    public int countMoltenParticles() {
        return countMolten(false);
    }

    // Where every live Molten Strike particle is drawn now ({x, y}): balls in flight in throw order, then the
    // fading flights, the hits and the landings, each in birth order.
    public List<double[]> moltenPositions() {
        List<double[]> at = new ArrayList<>();
        for (MagmaBall ball : balls) {
            if (ball.flight != null) {
                at.addAll(ball.flight.positions());
            }
        }
        for (List<ParticlePlayer.Play> plays : moltenPlays) {
            for (ParticlePlayer.Play play : plays) {
                at.addAll(play.positions());
            }
        }
        return at;
    }

    public int countMoltenTrailPoints() {
        return countMolten(true);
    }

    private int countMolten(boolean trailPoints) {
        List<ParticlePlayer.Play> all = new ArrayList<>();
        for (MagmaBall ball : balls) {
            if (ball.flight != null) {
                all.add(ball.flight);
            }
        }
        all.addAll(moltenHits);
        all.addAll(moltenFading);
        all.addAll(moltenLandings);
        int count = 0;
        for (ParticlePlayer.Play play : all) {
            count += trailPoints ? play.countTrailPoints() : play.countParticles();
        }
        return count;
    }

    public MoltenStrikeArt getMoltenArt() {
        return moltenArt;
    }

    // Where a ball is drawn at a share of its flight: along the line, lifted by the arc.
    private static double[] ballAt(MagmaBall ball, double t) {
        return new double[]{ball.fromX + (ball.toX - ball.fromX) * t,
                ball.fromY + (ball.toY - ball.fromY) * t - BALL_ARC_HEIGHT * 4 * t * (1 - t)};
    }

    // Drawn by SkillEffects.draw, over the creatures, after the slams and impacts and before Flamewood.
    // A ball of magma rises and falls on its way (a parabola over the straight line): the file's ball effect
    // riding on it (or the old ball without the art); then the hits' and landings' particles that face the
    // camera, over the creatures (their flat ones are drawn by drawGround).
    void drawAir(Canvas canvas) {
        for (MagmaBall ball : balls) {
            if (ball.flight != null) {
                // The rock itself (chunks.ao's mesh), its sparks and trail around it.
                double[] at = ball.drawnAt();
                moltenArt.drawRock(canvas, at[0], at[1]);
                ball.flight.draw(canvas, false);
            } else {
                drawBall(canvas, ball);
            }
        }
        for (List<ParticlePlayer.Play> plays : moltenPlays) {
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, false);
            }
        }
    }

    // Drawn by SkillEffects.drawGround, after the Fireball's impacts and before Leap Slam.
    // Molten Strike's flat (XYLock) particles: the landings' ring of light, under the creatures.
    void drawGround(Canvas canvas) {
        for (MagmaBall ball : balls) {
            if (ball.flight != null) {
                ball.flight.draw(canvas, true);
            }
        }
        for (List<ParticlePlayer.Play> plays : moltenPlays) {
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, true);
            }
        }
    }

    // The old ball (only without the art, or with it switched off): the trail's glows at earlier
    // points of the flight, then the ball's glow and its body, a dark molten core with a bright rim.
    private static void drawBall(Canvas canvas, MagmaBall ball) {
        double t = ball.progress();
        for (int i = TRAIL_STEPS.length - 1; i >= 0; i--) {
            double[] at = ballAt(ball, Math.max(0, t - TRAIL_STEPS[i]));
            int size = (int) (MAGMA_SIZE * (0.8 - 0.15 * i));
            canvas.drawCircle((int) at[0] - size / 2, (int) at[1] - size / 2, size,
                    new Color(255, 110 - 20 * i, 10, 110 - 30 * i));
        }
        double[] at = ballAt(ball, t);
        int x = (int) at[0];
        int y = (int) at[1];
        canvas.drawCircle(x - MAGMA_GLOW_SIZE / 2, y - MAGMA_GLOW_SIZE / 2, MAGMA_GLOW_SIZE, MAGMA_GLOW);
        canvas.drawCircle(x - MAGMA_SIZE / 2, y - MAGMA_SIZE / 2, MAGMA_SIZE,
                new RadialGradientPaint(x, y, MAGMA_SIZE / 2f, MAGMA_STOPS, MAGMA_COLOURS));
    }
}
