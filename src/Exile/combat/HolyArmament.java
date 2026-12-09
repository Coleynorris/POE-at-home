package Exile.combat;

import Exile.items.ItemArt;
import Exile.items.ItemBase;
import Exile.actors.Monster;
import Engine.Canvas;
import Engine.StaticActor;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.EnumMap;

// A Holy Armament (Holy Strike, spec 103): a copy of the player's main-hand weapon summoned next to the monster a
// Holy Strike hit. It is the player's minion: undamageable (it has no life, monsters never aim at it, hits and
// projectiles pass it, it blocks nothing), it lives the skill's base duration (10 s, T:grantedeffectstatsets r11402
// base_skill_effect_duration 10000) and attacks with the numbers it was given at its summon (the player's Holy Strike
// hit with active_skill_minion_damage_+%_final, ZoneScene.summonArmament). ZoneScene chooses its target and rolls its
// hits; this class keeps its time, its attack timer, its place and its look.
//
// Its look: the weapon's own item picture (ItemArt) standing on its handle with a pale blue-white glow around it,
// swinging toward its target when it attacks, fading in at its summon and out once its time ends or it is taken
// away (a newer one past the limit, the player's death). A game-art effect is not needed (reference F7).
public class HolyArmament extends StaticActor {
    private static final int UPDATES_PER_SECOND = 60;
    // The look only (no table has these): the picture's height standing on the ground (world px, about a character's
    // waist), the glow's spread around it, and how long the fade in, the fade out and one swing play (updates).
    public static final int PICTURE_HEIGHT = 96;
    private static final int GLOW_SPREAD = 7;
    private static final Color GLOW = new Color(205, 228, 255);
    private static final Color GROUND_GLOW = new Color(190, 220, 255, 70);
    private static final int FADE_IN_UPDATES = 8;
    public static final int FADE_OUT_UPDATES = 20;
    public static final int SWING_UPDATES = 18;
    // The swing: leaning back from the target, then over toward it (degrees), then upright again.
    private static final double WIND_BACK_DEGREES = 25;
    private static final double SWING_DEGREES = 75;
    // It hovers a little over the ground, bobbing slowly (px, updates per bob).
    private static final double HOVER = 6;
    private static final double BOB = 3;
    private static final double BOB_UPDATES = 90;
    private static final int FOOTPRINT = 20;
    // The pictures made for each weapon base (the picture with its glow), once per game.
    private static final EnumMap<ItemBase, BufferedImage> PICTURES = new EnumMap<>(ItemBase.class);

    private final int id;
    private final BufferedImage picture;
    private final ItemBase weapon;
    private final SkillStats stats;
    private final double reach;
    private final int durationUpdates;
    // Updates between two attacks (the player's own Holy Strike time: unverified, the tables have no minion
    // attack time), and the updates left before the next one may start.
    private final double attackUpdates;
    private double attackWait;
    private final AffineTransform transform = new AffineTransform();
    private double feetX;
    private double feetY;
    private int age;
    // The update its last swing began (-1: none yet), the side it swings toward (1: right, -1: left).
    private int swingStart = -1;
    private int swingSide = 1;
    // The update it stopped (its time ended or it was taken away; -1: still standing), and why.
    private int endAge = -1;
    private boolean expired;
    private int attacks;

    // weaponBase: the main-hand weapon copied; stats: its hit's numbers (made once at the summon); reach: its melee
    // reach in px; attackMillis: the time between its attacks; durationMillis: how long it lives.
    public HolyArmament(int id, ItemBase weaponBase, SkillStats stats, double reach, double attackMillis,
                        int durationMillis, double feetX, double feetY) {
        this.id = id;
        this.weapon = weaponBase;
        this.picture = pictureOf(weaponBase);
        this.stats = stats;
        this.reach = reach;
        this.durationUpdates = durationMillis * UPDATES_PER_SECOND / 1000;
        this.attackUpdates = attackMillis * UPDATES_PER_SECOND / 1000;
        this.attackWait = attackUpdates;
        this.feetX = feetX;
        this.feetY = feetY;
        setDimensions(FOOTPRINT, FOOTPRINT);
        place();
    }

    // The weapon's picture standing upright, scaled to PICTURE_HEIGHT, with its glow: made once per base and kept.
    public static synchronized BufferedImage pictureOf(ItemBase base) {
        return PICTURES.computeIfAbsent(base, HolyArmament::makePicture);
    }

    private static BufferedImage makePicture(ItemBase base) {
        BufferedImage item = ItemArt.of(base);
        double scale = PICTURE_HEIGHT / (double) item.getHeight();
        int width = (int) Math.max(1, Math.round(item.getWidth() * scale));
        int height = PICTURE_HEIGHT;
        // The weapon's shape in the glow's colour.
        BufferedImage shape = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = shape.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(item, 0, 0, width, height, null);
        graphics.setComposite(AlphaComposite.SrcIn);
        graphics.setColor(GLOW);
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        // The glow: that shape spread around in rings, fainter the further out, then the weapon over it, brightened
        // toward the same pale colour.
        BufferedImage result = new BufferedImage(width + 2 * GLOW_SPREAD, height + 2 * GLOW_SPREAD,
                BufferedImage.TYPE_INT_ARGB);
        graphics = result.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for (int ring = GLOW_SPREAD; ring >= 1; ring--) {
            float alpha = 0.10f + 0.22f * (GLOW_SPREAD - ring) / GLOW_SPREAD;
            graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            for (int step = 0; step < 12; step++) {
                double angle = Math.PI * 2 * step / 12;
                graphics.drawImage(shape, GLOW_SPREAD + (int) Math.round(Math.cos(angle) * ring),
                        GLOW_SPREAD + (int) Math.round(Math.sin(angle) * ring), null);
            }
        }
        graphics.setComposite(AlphaComposite.SrcOver);
        graphics.drawImage(item, GLOW_SPREAD, GLOW_SPREAD, width, height, null);
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_ATOP, 0.35f));
        graphics.drawImage(shape, GLOW_SPREAD, GLOW_SPREAD, null);
        graphics.dispose();
        return result;
    }

    // One update: its time runs down (at 0 it stops and fades out), its attack timer too, its swing plays.
    public void update() {
        age++;
        if (endAge >= 0) {
            return;
        }
        if (attackWait > 0) {
            attackWait--;
        }
        if (age >= durationUpdates) {
            expired = true;
            endAge = age;
        }
    }

    // Taken away before its time (a newer armament past the limit, the player's death): it stops at once and fades.
    public void remove() {
        if (endAge < 0) {
            endAge = age;
        }
    }

    // True while it stands and fights (not stopped, whether or not its fade is over).
    public boolean isActive() {
        return endAge < 0;
    }

    // Stopped and its fade played to the end: nothing of it is left to draw.
    public boolean isGone() {
        return endAge >= 0 && age - endAge >= FADE_OUT_UPDATES;
    }

    public boolean hasExpired() {
        return expired;
    }

    // True when the monster's feet are within its reach.
    public boolean reaches(Monster monster) {
        return Math.hypot(monster.getFeetX() - feetX, monster.getFeetY() - feetY) <= reach;
    }

    // Moves toward a point at a speed (px per update), stopping `stop` px short of it.
    public void walkToward(double x, double y, double speed, double stop) {
        double dx = x - feetX;
        double dy = y - feetY;
        double distance = Math.hypot(dx, dy);
        if (distance <= stop || distance == 0) {
            return;
        }
        double step = Math.min(speed, distance - stop);
        feetX += dx / distance * step;
        feetY += dy / distance * step;
        place();
    }

    // Ready for its next attack (its timer has run out).
    public boolean isReady() {
        return isActive() && attackWait <= 0;
    }

    // Starts an attack at the monster: the swing toward it plays, the timer starts over.
    public void swingAt(Monster monster) {
        attackWait += attackUpdates;
        if (attackWait < 0) {
            attackWait = 0;
        }
        swingStart = age;
        swingSide = monster.getFeetX() >= feetX ? 1 : -1;
        attacks++;
    }

    private void place() {
        moveTo((int) Math.round(feetX) - FOOTPRINT / 2, (int) Math.round(feetY) - FOOTPRINT / 2);
    }

    // How see-through it is now: fading in at the start, out once stopped.
    public float opacity() {
        if (endAge >= 0) {
            return Math.max(0f, 1f - (age - endAge) / (float) FADE_OUT_UPDATES);
        }
        return Math.min(1f, (age + 1) / (float) FADE_IN_UPDATES);
    }

    // The lean now (radians, toward the target positive): back, then over, then upright again.
    public double swingAngle() {
        if (swingStart < 0 || age - swingStart >= SWING_UPDATES) {
            return 0;
        }
        double t = (age - swingStart) / (double) SWING_UPDATES;
        double degrees;
        if (t < 0.3) {
            degrees = -WIND_BACK_DEGREES * (t / 0.3);
        } else if (t < 0.6) {
            degrees = -WIND_BACK_DEGREES + (WIND_BACK_DEGREES + SWING_DEGREES) * ((t - 0.3) / 0.3);
        } else {
            degrees = SWING_DEGREES * (1 - (t - 0.6) / 0.4);
        }
        return Math.toRadians(degrees) * swingSide;
    }

    public boolean isSwinging() {
        return swingStart >= 0 && age - swingStart < SWING_UPDATES;
    }

    // Its soft light on the ground, then the weapon standing on its handle end over its feet, turned by the swing.
    @Override
    public void draw(Canvas canvas) {
        float opacity = opacity();
        if (opacity <= 0) {
            return;
        }
        canvas.setOpacity(opacity);
        int x = (int) Math.round(feetX);
        int y = (int) Math.round(feetY);
        canvas.drawArc(x - 26, y - 9, 52, 18, 0, 360, GROUND_GLOW);
        double lift = HOVER + BOB * Math.sin(age * Math.PI * 2 / BOB_UPDATES);
        // The pivot: the bottom middle of the weapon (its handle end), over its feet.
        double pivotX = picture.getWidth() / 2.0;
        double pivotY = picture.getHeight() - GLOW_SPREAD;
        transform.setToTranslation(feetX, feetY - lift);
        transform.rotate(swingAngle());
        transform.translate(-pivotX, -pivotY);
        canvas.drawImage(picture, transform);
        canvas.resetOpacity();
    }

    // Draw order follows the feet, as the creatures'.
    @Override
    public int getDepth() {
        return (int) Math.round(feetY);
    }

    // Seconds of its time left (0 once stopped).
    public double getSecondsLeft() {
        return endAge >= 0 ? 0 : Math.max(0, durationUpdates - age) / (double) UPDATES_PER_SECOND;
    }

    public int getId() {
        return id;
    }

    public int getAge() {
        return age;
    }

    // The update it stopped on (-1: still standing).
    public int getEndAge() {
        return endAge;
    }

    public int getAttacks() {
        return attacks;
    }

    public SkillStats getStats() {
        return stats;
    }

    public double getReach() {
        return reach;
    }

    public double getAttackMillis() {
        return attackUpdates * 1000 / UPDATES_PER_SECOND;
    }

    public ItemBase getWeapon() {
        return weapon;
    }

    public double getFeetX() {
        return feetX;
    }

    public double getFeetY() {
        return feetY;
    }
}
