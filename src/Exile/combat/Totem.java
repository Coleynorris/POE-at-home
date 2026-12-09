package Exile.combat;

import Exile.actors.ActorSprite;
import Exile.effects.DecoyTotemArt;
import Exile.actors.Monster;
import Exile.actors.MonsterStats;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Engine.Canvas;
import Engine.Facing;
import Engine.StaticActor;

import java.awt.*;
import java.util.Random;

// A totem the player put on the ground (Decoy Totem): it stands where it was put, has life and a
// time limit, and monsters near it attack it instead of the player (Monster.think). It cannot
// move or attack (base_deal_no_damage), every attack on it lands (totems_cannot_evade), it takes
// no stun and has no armour. It is gone at 0 life or when its time runs out.
//
// Its life is a monster's: the default monster life of its level (T:defaultmonsterstats
// MonsterLife, monster_stats.txt) x the totem monster's LifeMultiplier 120 % (T:monstervarieties
// r2344 Metadata/Monsters/Totems/TauntTotem, Name "Totem") x (1 + the gem's totem_life_+% / 100).
// Its level is the player's when it is cast: the tables don't say (reference F3, unverified).
//
// Its picture is the game's totem model (red.ao -> Art/Models/Effects/totems/totem_red.sm, rig.ast),
// rendered to sheets like the monsters': it rises out of the ground when put down (clip "emerge"),
// stands (clip "passive", the action Idle of totem_strength.act) and sinks back (clip "submerge",
// the action Death) for its last half second of time or once its life is gone.
public class Totem extends StaticActor implements Damageable {
    public static final String NAME = "Totem";
    public static final double LIFE_MULTIPLIER = 1.20;
    // Monsters within this distance of a standing totem are taunted by it: 30 units at
    // Player.PIXELS_PER_UNIT (the game's base radius is not in the rows read: reference F5, unverified).
    public static final double TAUNT_RADIUS = 30 * Player.PIXELS_PER_UNIT;
    // How far from the player it can be put: base_totem_range in pixels (8.7 px per unit is
    // TODO R1's scale, unverified for this stat: reference F4).
    public static final double PLACEMENT_RANGE = GemType.TOTEM_RANGE_UNITS * Player.PIXELS_PER_UNIT;
    public static final String RISE_SHEET = "poe/totem/totem_rise";
    public static final String IDLE_SHEET = "poe/totem/totem_idle";
    public static final String SINK_SHEET = "poe/totem/totem_sink";
    // The sink plays in the last half second of its time, or in the half second after its life is
    // gone (the game's 1.5 s clip played 3 times as fast).
    public static final int SINK_UPDATES = 30;
    private static final int UPDATES_PER_SECOND = 60;
    // The sheets show the totem from the front; it does not turn.
    private static final Facing FACING = Facing.DOWN;
    private static final int FOOTPRINT_WIDTH = 40;
    private static final int FOOTPRINT_HEIGHT = 20;

    private final Player owner;
    // Its three sheets, tinted with the zone's light as its owner's (shared by every totem).
    private final ActorSprite rise;
    private final ActorSprite idle;
    private final ActorSprite sink;
    // Updates since it was put down, and the update its sink began on (-1: not sinking).
    private int age;
    private int sinkStart = -1;
    // getHalfWidth's answer (-1: not measured yet).
    private int halfWidth = -1;
    private final double feetX;
    private final double feetY;
    private final int level;
    private final int lifeBonus;
    private final double maximumLife;
    private final int duration;
    private double life;
    private int updatesLeft;
    private boolean died;
    private boolean expired;
    private boolean removed;
    // Monster blows aimed at it in reach, and how many landed (all: it cannot evade).
    private int blowsAimed;
    private int blowsLanded;
    private double damageTaken;
    // Flamewood Support: the gem's level (0: a plain totem), what launches its Avenging Flame
    // (ZoneScene), the updates left before the trigger is ready again, the bolts launched, and the
    // enemy hits that came while the trigger was cooling down.
    private int flamewoodLevel;
    private FlameLauncher launcher;
    private int triggerUpdatesLeft;
    private int boltsLaunched;
    private int hitsDuringCooldown;
    // The skill's ground effect (DecoyTotemArt), started at its feet with its rise and aged with it; it ends
    // when the file's particles are gone, or with the totem once its sink is over (nothing is drawn after).
    private final ParticlePlayer.Effect groundEffect;

    // Launches one Avenging Flame from this totem at the monster that hit it.
    public interface FlameLauncher {
        void launch(Totem totem, Monster attacker);
    }

    // level: the player's level when it was cast; lifeBonus: the gem's totem_life_+%.
    public Totem(Player owner, double feetX, double feetY, int level, int lifeBonus, int durationMillis) {
        this.owner = owner;
        this.feetX = feetX;
        this.feetY = feetY;
        this.level = level;
        this.lifeBonus = lifeBonus;
        maximumLife = lifeFor(level, lifeBonus);
        life = maximumLife;
        duration = durationMillis * UPDATES_PER_SECOND / 1000;
        updatesLeft = duration;
        Color light = owner == null ? null : owner.getLight();
        rise = new ActorSprite(RISE_SHEET, light);
        idle = new ActorSprite(IDLE_SHEET, light);
        sink = new ActorSprite(SINK_SHEET, light);
        setDimensions(FOOTPRINT_WIDTH, FOOTPRINT_HEIGHT);
        moveTo((int) Math.round(feetX) - FOOTPRINT_WIDTH / 2, (int) Math.round(feetY) - FOOTPRINT_HEIGHT / 2);
        groundEffect = DecoyTotemArt.get().start(feetX, feetY);
    }

    // A totem's life at a level with a life bonus (percent): the level's monster life x 1.20 x
    // (1 + bonus / 100), rounded to a whole number. Levels past the table use its last row.
    public static double lifeFor(int level, int lifeBonus) {
        return Math.round(exactLifeFor(level, lifeBonus));
    }

    public static double exactLifeFor(int level, int lifeBonus) {
        return monsterLife(level) * LIFE_MULTIPLIER * (1 + lifeBonus / 100.0);
    }

    // The default monster life of a level (monster_stats.txt), the last row for a higher level.
    public static double monsterLife(int level) {
        java.util.Map<Integer, MonsterStats.Level> levels = MonsterStats.levels();
        int last = 1;
        for (int each : levels.keySet()) {
            last = Math.max(last, each);
        }
        return MonsterStats.level(Math.max(1, Math.min(last, level))).life();
    }

    // A totem cast with Flamewood linked (ZoneScene.finishCast): from now on an enemy's hit sets off
    // Avenging Flame through `launcher`.
    public void makeFlamewood(int gemLevel, FlameLauncher launcher) {
        this.flamewoodLevel = gemLevel;
        this.launcher = launcher;
    }

    // An enemy's hit has landed on it (a monster's blow in reach or its shot; after takeHit). A
    // flamewood totem whose trigger is ready launches one Avenging Flame at that monster and starts the
    // 1000 ms cooldown, shared by every monster hitting it; a hit during the cooldown sets off nothing.
    // The hit that kills it still triggers when ready (the tables don't say: reference F6, unverified).
    public void struckBy(Monster attacker) {
        if (flamewoodLevel <= 0 || launcher == null || expired || removed) {
            return;
        }
        if (triggerUpdatesLeft > 0) {
            hitsDuringCooldown++;
            return;
        }
        triggerUpdatesLeft = GemType.FLAMEWOOD_COOLDOWN_MILLIS * UPDATES_PER_SECOND / 1000;
        boltsLaunched++;
        launcher.launch(this, attacker);
    }

    // One update: its trigger cools down, its time runs down; at 0 it expires. Its sink begins
    // SINK_UPDATES before that, and goes on (only drawn) after it is gone.
    public void update() {
        age++;
        groundEffect.update();
        if (triggerUpdatesLeft > 0) {
            triggerUpdatesLeft--;
        }
        if (isDead()) {
            return;
        }
        updatesLeft--;
        if (updatesLeft <= SINK_UPDATES) {
            startSink();
        }
        if (updatesLeft <= 0) {
            updatesLeft = 0;
            expired = true;
        }
    }

    // Taken away (a newer totem of the player replaces it): gone at once, its sink still plays.
    public void remove() {
        removed = true;
        startSink();
    }

    private void startSink() {
        if (sinkStart < 0) {
            sinkStart = age;
        }
    }

    // Every hit landed on it loses its whole damage: it has no armour, resistances or stun.
    @Override
    public void takeHit(Damage damage, Random random) {
        if (isDead()) {
            return;
        }
        double amount = Math.max(0, damage.total());
        damageTaken += amount;
        life -= amount;
        if (life <= 0) {
            life = 0;
            died = true;
            startSink();
        }
    }

    // A monster's blow at it in reach: counted, landed or not (for the capture scenarios).
    public void countBlow(boolean landed) {
        blowsAimed++;
        if (landed) {
            blowsLanded++;
        }
    }

    @Override
    public boolean canEvade() {
        return false;
    }

    // Gone: killed, out of time, or replaced.
    @Override
    public boolean isDead() {
        return died || expired || removed;
    }

    public boolean hasDied() {
        return died;
    }

    public boolean hasExpired() {
        return expired;
    }

    public boolean wasRemoved() {
        return removed;
    }

    // True for a monster standing within the taunt radius of this totem while it stands.
    public boolean taunts(Monster monster) {
        return !isDead() && !monster.isDead()
                && Math.hypot(monster.getFeetX() - feetX, monster.getFeetY() - feetY) <= TAUNT_RADIUS;
    }

    // The frame of the rise, the stand or the sink for its age; what is under the ground line is
    // not drawn, so it comes out of the sand and goes back into it. Nothing once the sink is over.
    @Override
    public void draw(Canvas canvas) {
        if (isSinkOver()) {
            return;
        }
        int x = (int) Math.round(feetX);
        int y = (int) Math.round(feetY);
        currentSprite().drawAboveFeet(canvas, FACING, currentFrame(), x, y);
    }

    // The sheet showing now: the sink once it began, else the rise until it played once, else the stand.
    public ActorSprite currentSprite() {
        if (sinkStart >= 0) {
            return sink;
        }
        return age < rise.getDuration() ? rise : idle;
    }

    // The path of currentSprite()'s sheet.
    public String currentSheet() {
        if (sinkStart >= 0) {
            return SINK_SHEET;
        }
        return age < rise.getDuration() ? RISE_SHEET : IDLE_SHEET;
    }

    // Its frame in currentSprite(): the rise once at the sheet's speed, the stand looping after it,
    // the sink spread over SINK_UPDATES.
    public int currentFrame() {
        if (sinkStart >= 0) {
            int into = Math.min(age - sinkStart, SINK_UPDATES - 1);
            return into * sink.getFrameCount() / SINK_UPDATES;
        }
        if (age < rise.getDuration()) {
            return age / rise.getUpdatesPerFrame();
        }
        return (age - rise.getDuration()) / idle.getUpdatesPerFrame() % idle.getFrameCount();
    }

    // Its ground effect under it (DecoyTotemArt): drawn before the creatures; its camera-facing part after them.
    public void drawGroundEffect(Canvas canvas) {
        if (!isSinkOver()) {
            DecoyTotemArt.get().drawGround(canvas, groundEffect);
        }
    }

    public void drawAirEffect(Canvas canvas) {
        if (!isSinkOver()) {
            DecoyTotemArt.get().drawAir(canvas, groundEffect);
        }
    }

    public ParticlePlayer.Effect getGroundEffect() {
        return groundEffect;
    }

    // Its effect's particles alive now (0 once the effect is over or the totem's sink is).
    public int countEffectParticles() {
        return isSinkOver() || groundEffect.isOver() ? 0 : groundEffect.countLive();
    }

    // Its sink played to the end: nothing of it is left to draw.
    public boolean isSinkOver() {
        return sinkStart >= 0 && age - sinkStart >= SINK_UPDATES;
    }

    public boolean isSinking() {
        return sinkStart >= 0 && !isSinkOver();
    }

    // How fast the sink plays next to the game's clip (its frames at the sheet's own speed).
    public static double sinkSpeedUp(ActorSprite sink) {
        return sink.getDuration() / (double) SINK_UPDATES;
    }

    // Updates since it was put down, and the one its sink began on (-1: none yet).
    public int getAge() {
        return age;
    }

    public int getSinkStart() {
        return sinkStart;
    }

    // Draw order follows the feet, as the creatures'.
    @Override
    public int getDepth() {
        return (int) Math.round(feetY);
    }

    // Loads its sheets now, tinted with the zone's light (the zone calls this under the loading
    // screen), so the first Decoy Totem doesn't stutter. Loaded once, shared by every totem.
    public static void prepare(Color light) {
        ActorSprite.preload(RISE_SHEET, light);
        ActorSprite.preload(IDLE_SHEET, light);
        ActorSprite.preload(SINK_SHEET, light);
        // Its ground effect's pictures too (prepared at loading).
        DecoyTotemArt.get();
    }

    // How far above its feet the top of the standing model is (its small life bar, its name plate's
    // hover box).
    public int getHeadHeight() {
        return idle.getTallestHeadHeight();
    }

    // How far left or right of its feet the standing model reaches (its hover box), measured once.
    public int getHalfWidth() {
        if (halfWidth < 0) {
            int[] sides = idle.getOpaqueSides(FACING, 0);
            halfWidth = sides == null ? FOOTPRINT_WIDTH / 2
                    : Math.max(idle.getAnchorX() - sides[0], sides[1] - idle.getAnchorX());
        }
        return halfWidth;
    }

    // Updates of its time left, and seconds.
    public int getUpdatesLeft() {
        return updatesLeft;
    }

    public double getSecondsLeft() {
        return updatesLeft / (double) UPDATES_PER_SECOND;
    }

    public int getDurationUpdates() {
        return duration;
    }

    @Override
    public double getFeetX() {
        return feetX;
    }

    @Override
    public double getFeetY() {
        return feetY;
    }

    @Override
    public double getLife() {
        return life;
    }

    public double getMaximumLife() {
        return maximumLife;
    }

    @Override
    public double getFullLife() {
        return maximumLife;
    }

    @Override
    public double getEvasion() {
        return 0;
    }

    @Override
    public double getArmour() {
        return 0;
    }

    public Player getOwner() {
        return owner;
    }

    public int getLevel() {
        return level;
    }

    public int getLifeBonus() {
        return lifeBonus;
    }

    public int getBlowsAimed() {
        return blowsAimed;
    }

    public int getBlowsLanded() {
        return blowsLanded;
    }

    public double getDamageTaken() {
        return damageTaken;
    }

    // Test hooks for Flamewood: the gem's level (0: none), whether the trigger is ready and the ms
    // of cooldown left, the bolts launched, and the hits that came during the cooldown.
    public int getFlamewoodLevel() {
        return flamewoodLevel;
    }

    public boolean isTriggerReady() {
        return flamewoodLevel > 0 && triggerUpdatesLeft == 0;
    }

    public int getTriggerMillisLeft() {
        return triggerUpdatesLeft * 1000 / UPDATES_PER_SECOND;
    }

    public int getBoltsLaunched() {
        return boltsLaunched;
    }

    public int getHitsDuringCooldown() {
        return hitsDuringCooldown;
    }
}
