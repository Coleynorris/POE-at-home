package Exile;

import Engine.Canvas;
import Engine.StaticActor;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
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
// Its picture is the project's own drawing: a carved wooden pole on a stone foot.
public class Totem extends StaticActor implements Damageable {
    public static final String NAME = "Totem";
    public static final double LIFE_MULTIPLIER = 1.20;
    // Monsters within this distance of a standing totem are taunted by it: 30 units at
    // Player.PIXELS_PER_UNIT (the game's base radius is not in the rows read: reference F5, unverified).
    public static final double TAUNT_RADIUS = 30 * Player.PIXELS_PER_UNIT;
    // How far from the player it can be put: base_totem_range in pixels (8.7 px per unit is
    // TODO R1's scale, unverified for this stat: reference F4).
    public static final double PLACEMENT_RANGE = GemType.TOTEM_RANGE_UNITS * Player.PIXELS_PER_UNIT;
    // Its last half second it fades out (the project's choice; the game's totem sinks).
    private static final int FADE_UPDATES = 30;
    private static final int UPDATES_PER_SECOND = 60;
    // Its picture, in world pixels, and its feet in it: drawn on a 56 x 128 grid, then scaled so
    // it stands a little taller than a Drowned.
    private static final double SCALE = 1.25;
    private static final int PICTURE_WIDTH = (int) Math.round(56 * SCALE);
    private static final int PICTURE_HEIGHT = (int) Math.round(128 * SCALE);
    private static final int GRID_FOOT_Y = 118;
    private static final int FOOT_Y = (int) Math.round(GRID_FOOT_Y * SCALE);
    private static final int FOOTPRINT_WIDTH = 40;
    private static final int FOOTPRINT_HEIGHT = 20;
    private static BufferedImage picture;

    private final Player owner;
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
        setDimensions(FOOTPRINT_WIDTH, FOOTPRINT_HEIGHT);
        moveTo((int) Math.round(feetX) - FOOTPRINT_WIDTH / 2, (int) Math.round(feetY) - FOOTPRINT_HEIGHT / 2);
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

    // One update: its trigger cools down, its time runs down; at 0 it expires.
    public void update() {
        if (triggerUpdatesLeft > 0) {
            triggerUpdatesLeft--;
        }
        if (isDead()) {
            return;
        }
        updatesLeft--;
        if (updatesLeft <= 0) {
            updatesLeft = 0;
            expired = true;
        }
    }

    // Taken away at once (a newer totem of the player replaces it, or the player left the area).
    public void remove() {
        removed = true;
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
        }
    }

    // A monster's blow at it in reach: counted, landed or not (for the capture scenarios).
    void countBlow(boolean landed) {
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

    @Override
    public void draw(Canvas canvas) {
        if (isDead()) {
            return;
        }
        BufferedImage image = picture();
        int x = (int) Math.round(feetX) - PICTURE_WIDTH / 2;
        int y = (int) Math.round(feetY) - FOOT_Y;
        if (updatesLeft < FADE_UPDATES) {
            canvas.setOpacity(Math.max(0.05f, updatesLeft / (float) FADE_UPDATES));
            canvas.drawImage(image, x, y);
            canvas.resetOpacity();
        } else {
            canvas.drawImage(image, x, y);
        }
    }

    // Draw order follows the feet, as the creatures'.
    @Override
    public int getDepth() {
        return (int) Math.round(feetY);
    }

    // Makes its picture now (the zone calls this under the loading screen).
    public static void prepare() {
        picture();
    }

    private static synchronized BufferedImage picture() {
        if (picture == null) {
            picture = drawPicture();
        }
        return picture;
    }

    // A wooden pole with a carved face and two side horns, on a flat stone, with a shadow; dark
    // outlines so it reads on the light sand.
    private static BufferedImage drawPicture() {
        BufferedImage image = new BufferedImage(PICTURE_WIDTH, PICTURE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(SCALE, SCALE);
        // Grid coordinates from here on (56 x 128, the feet at GRID_FOOT_Y).
        int middle = 28;
        int foot = GRID_FOOT_Y;
        Color outline = new Color(30, 18, 10);
        // Shadow and stone foot.
        g.setColor(new Color(0, 0, 0, 90));
        g.fillOval(middle - 26, foot - 8, 52, 18);
        g.setColor(new Color(92, 88, 80));
        g.fillOval(middle - 19, foot - 9, 38, 15);
        g.setColor(outline);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(middle - 19, foot - 9, 38, 15);
        // The pole: a little wider at the bottom, its top rounded.
        Path2D pole = new Path2D.Double();
        pole.moveTo(middle - 13, foot - 2);
        pole.lineTo(middle - 10, 22);
        pole.quadTo(middle, 8, middle + 10, 22);
        pole.lineTo(middle + 13, foot - 2);
        pole.closePath();
        g.setPaint(new GradientPaint(middle - 13, 0, new Color(96, 58, 30), middle + 13, 0, new Color(150, 96, 52)));
        g.fill(pole);
        // Grain lines down the wood.
        g.setColor(new Color(70, 42, 22));
        g.setStroke(new BasicStroke(1f));
        g.drawLine(middle - 5, 60, middle - 6, foot - 6);
        g.drawLine(middle + 4, 64, middle + 5, foot - 8);
        // Bands of rope.
        g.setColor(new Color(190, 160, 100));
        g.fillRect(middle - 12, 74, 24, 4);
        g.fillRect(middle - 12, 94, 25, 4);
        g.setColor(outline);
        g.setStroke(new BasicStroke(2f));
        g.draw(pole);
        // Horns either side of the head.
        g.setColor(new Color(210, 196, 160));
        Path2D left = new Path2D.Double();
        left.moveTo(middle - 9, 30);
        left.quadTo(middle - 26, 26, middle - 25, 8);
        left.quadTo(middle - 18, 22, middle - 8, 24);
        left.closePath();
        Path2D right = new Path2D.Double();
        right.moveTo(middle + 9, 30);
        right.quadTo(middle + 26, 26, middle + 25, 8);
        right.quadTo(middle + 18, 22, middle + 8, 24);
        right.closePath();
        g.fill(left);
        g.fill(right);
        g.setColor(outline);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(left);
        g.draw(right);
        // The carved face: brow, glowing eyes, open mouth.
        g.setColor(new Color(60, 34, 16));
        g.fillRect(middle - 9, 32, 18, 3);
        g.setColor(new Color(255, 120, 40));
        g.fillOval(middle - 8, 37, 6, 5);
        g.fillOval(middle + 2, 37, 6, 5);
        g.setColor(new Color(40, 20, 10));
        g.fillRoundRect(middle - 6, 47, 12, 12, 4, 4);
        g.setColor(new Color(230, 220, 190));
        g.fillRect(middle - 5, 48, 2, 3);
        g.fillRect(middle - 1, 48, 2, 3);
        g.fillRect(middle + 3, 48, 2, 3);
        g.dispose();
        return image;
    }

    // How far above its feet the top of its picture is (for its small life bar; the horn tips
    // start a little below the picture's top).
    public int getHeadHeight() {
        return FOOT_Y - (int) Math.round(8 * SCALE);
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
