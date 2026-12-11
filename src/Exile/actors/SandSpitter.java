package Exile.actors;

import Exile.combat.Damageable;
import Exile.world.Ground;
import Exile.world.PathFinder;
import Exile.items.Rarity;
import Exile.effects.SkillEffects;
import Engine.Facing;

import java.util.List;

// The Sand Spitter of The Twilight Strand: a crab-like beast that keeps its distance and spits
// balls of sand at the player instead of walking up to hit. Its numbers are its own table rows
// (MonsterStats kind "Sand Spitter": MonsterVarieties row 508 SandSpitter12, MonsterTypes row 40
// SandSpitterTwilightStrand); its sheets were rendered from the game's SandSpitter1 model (spec 037).
//
// Having noticed the player it walks until it is between its MinimumAttackDistance (6 units) and
// MaximumAttackDistance (30 units) of the player, and keeps to that band: too close, it backs
// away; too far, or with a wall or water in the way, it walks closer (along a route if needed).
// In the band, with a clear line, it faces the player and spits once per attack (AttackSpeed
// 990 ms), the ball leaving at the attack clip's "contact" moment. It never hits in melee.
// Everything else (rarity, modifiers, stun, bleeding, death, drops) is the Monster's.
public class SandSpitter extends Monster {
    public static final String KIND = "Sand Spitter";
    private static final String ART = "poe/sandspitter/sandspitter_";
    private static final String[] SHEETS = {ART + "idle", ART + "walk", ART + "attack", ART + "flinch", ART + "death"};
    // MonsterVarieties row 508 (and row 531, the Gravel Eater): MinimumAttackDistance 6 (units), at
    // Player.PIXELS_PER_UNIT world pixels a unit (rule R1's 8.7, itself unverified).
    public static final double MIN_DISTANCE = 6 * Player.PIXELS_PER_UNIT;
    // The Strand spitter's band and shot range (row 508: MaximumAttackDistance 30); a spitter of another
    // kind works out its own from its kind line (maxDistanceOf).
    public static final double MAX_DISTANCE = maxDistanceOf(KIND);
    // Where it settles when it walks in or backs off: a little inside the band, so a small
    // step of the player doesn't start it walking again (the implementer's choice).
    private static final double WALK_IN_MARGIN = 20;
    private static final double BACK_OFF_TO = MIN_DISTANCE + 40;
    // The spit: about 900 px a second (15 px an update). UNVERIFIED: projectile speeds are not in
    // the tables; a guess until a gameplay video is checked. It flies 1.2 times its attack distance.
    public static final double SHOT_SPEED = 15;
    private static final double SHOT_RANGE_SHARE = 1.2;
    public static final double SHOT_RANGE = SHOT_RANGE_SHARE * MAX_DISTANCE;
    // The ball leaves its mouth, this far in front of its feet.
    private static final double MOUTH = 22;
    // sandspitter1.ao, clip attack1: event "contact" at 0.3745 s of the 1.1 s clip (11 kept
    // frames, each 3 frames at 30 fps; see the sheet's updatesPerFrame).
    private static final double CONTACT_SECONDS = 0.3745;
    private static final double CLIP_SECONDS = 1.1;

    // Its band and shot range, from its kind's MaximumAttackDistance.
    private final double maxDistance;
    private final double walkInTo;
    private final double shotRange;
    private boolean backingAway;
    private boolean walkingIn;
    // The spit fired this update, waiting for releaseShots: x, y, angle.
    private double[] pendingShot;
    private int shotsFired;

    // level: the area's level.
    public SandSpitter(double feetX, double feetY, long seed, int level) {
        this(feetX, feetY, seed, level, KIND, SHEETS);
    }

    // A spitter of another kind line (the Gravel Eater): its own numbers and sheets, the same fight.
    protected SandSpitter(double feetX, double feetY, long seed, int level, String kind, String[] sheets) {
        super(feetX, feetY, seed, level, sheets);
        MonsterStats stats = MonsterStats.of(kind, level, Rarity.NORMAL);
        maxDistance = maxDistanceOf(kind);
        walkInTo = maxDistance - WALK_IN_MARGIN;
        shotRange = SHOT_RANGE_SHARE * maxDistance;
        useStats(stats);
        // MonsterTypes row 40: Evasion 0 (the Drowned keeps the level's 67).
        evasion = stats.evasion();
        hitMoment = CONTACT_SECONDS / CLIP_SECONDS;
        // Never a melee blow: its attack is the spit.
        attackReach = 0;
        hitReach = 0;
    }

    @Override
    protected void fight(Damageable target, Ground ground, PathFinder paths, List<Monster> crowd,
                         double dx, double dy, double distance) {
        // target: the player, or a totem that taunted it; the same band rule for both.
        if (distance < MIN_DISTANCE) {
            backingAway = true;
        } else if (distance >= BACK_OFF_TO) {
            backingAway = false;
        }
        if (distance > maxDistance) {
            walkingIn = true;
        } else if (distance <= walkInTo) {
            walkingIn = false;
        }
        if (backingAway) {
            // Straight away from its target, gliding along what is behind it.
            if (!stepToward(-dx, -dy, getSpeed(), ground, crowd)) {
                // Cornered: it spits from where it is.
                backingAway = false;
            }
            return;
        }
        boolean clear = paths.isClear(getFeetX(), getFeetY(), target.getFeetX(), target.getFeetY());
        if (walkingIn || !clear) {
            walkToward(target.getFeetX(), target.getFeetY(), getSpeed(), ground, paths, crowd);
            return;
        }
        face(Facing.fromVector(dx, dy));
        if (!startAttack()) {
            stop();
        }
    }

    // The attack clip (1.1 s) plays within the attack time (990 ms), a little faster.
    @Override
    public double attackAnimationRate() {
        return Math.max(getAttackSpeed(), getStateDuration(State.ATTACK) / (double) getAttackRestUpdates());
    }

    // The contact moment: the ball leaves its mouth toward where its target stands now.
    @Override
    public void landBlow(Damageable target, double dx, double dy, double distance) {
        double angle = Math.atan2(dy, dx);
        pendingShot = new double[]{getFeetX() + Math.cos(angle) * MOUTH, getFeetY() + Math.sin(angle) * MOUTH, angle};
    }

    @Override
    public void releaseShots(SkillEffects effects) {
        if (pendingShot == null) {
            return;
        }
        effects.addProjectileNow(pendingShot[0], pendingShot[1], pendingShot[2], this, SHOT_SPEED, shotRange);
        pendingShot = null;
        shotsFired++;
    }

    @Override
    public String getTypeName() {
        return KIND;
    }

    // Spits fired since it was made.
    public int getShotsFired() {
        return shotsFired;
    }

    // Its kind's MaximumAttackDistance in world pixels: the far edge of its band.
    public static double maxDistanceOf(String kind) {
        return MonsterStats.of(kind, 1, Rarity.NORMAL).kind().attackDistance() * Player.PIXELS_PER_UNIT;
    }

    public double getMinDistance() {
        return MIN_DISTANCE;
    }

    public double getMaxDistance() {
        return maxDistance;
    }

    public double getShotRange() {
        return shotRange;
    }

    public boolean isBackingAway() {
        return backingAway;
    }
}
