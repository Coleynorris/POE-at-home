package Exile.combat;

import Exile.world.CollisionRules;
import Exile.items.ItemArt;
import Exile.items.ItemBase;
import Exile.actors.Monster;
import Exile.world.ZoneMap;
import Engine.Canvas;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.EnumMap;

// One spectral copy of the player's weapon thrown by Spectral Throw (spec 104). It flies from the player toward the
// aim for RANGE px (or to the cursor when nearer), turns, and flies back to the player at the same speed, vanishing
// when it reaches her. It crosses water; going out, rock and the map's edge stop it (CollisionRules' projectile layer),
// and it turns there. It pierces: every monster it touches can be hit, and each one it hit (or missed) is remembered
// for GemType.SPECTRAL_THROW_FORGET_HIT_MILLIS, so the way back can hit it again. ZoneScene finds the monsters it
// touches and rolls the hits; this class keeps its flight, its memory and its look.
//
// Range, speed and the return rule are not in the dumped tables (reference F5, unverified): 500 px out, 18 px an update
// (Burning Arrow's speed, spec 100), back at the same speed. Its look: the weapon's own item picture (ItemArt), spinning,
// tinted a pale spectral blue with a glow, and two fainter copies trailing it: the game's weapon is a 3D model
// (spectral_weapon_throw.sm) not drawn here, and its effect file names no trail or overlay emitter that would stand in
// for them (spec 112 scope 4). The effect file's own particles ride on it besides (SpectralThrowArt, SkillEffects).
public class SpectralThrow {
    private static final int UPDATES_PER_SECOND = 60;
    public static final double SPEED = 18;
    public static final double RANGE = 500;
    // A monster this close to the weapon's ground point is touched (px): the Fireball's PROJECTILE_HIT, wider than a
    // step (18 px), so no monster is jumped over.
    public static final double HIT_RADIUS = 34;
    // The look only: the picture's longest side (world px), its glow, its turn per update (radians), and the trail.
    public static final int PICTURE_SIZE = 84;
    private static final int GLOW_SPREAD = 6;
    private static final Color GLOW = new Color(150, 225, 255);
    private static final Color TINT = new Color(185, 235, 255);
    private static final double SPIN_PER_UPDATE = Math.toRadians(32);
    private static final int TRAIL = 2;
    private static final float[] TRAIL_OPACITY = {0.45f, 0.22f};
    private static final Color SHADOW = new Color(60, 140, 200, 60);
    // The pictures made for each weapon base, once per game.
    private static final EnumMap<ItemBase, BufferedImage> PICTURES = new EnumMap<>(ItemBase.class);

    private final int id;
    private final SkillStats stats;
    private final BufferedImage picture;
    private final double lift;
    private final double startX;
    private final double startY;
    private final double dirX;
    private final double dirY;
    private double outLeft;
    private double x;
    private double y;
    private boolean returning;
    private boolean stoppedByTerrain;
    private double turnX;
    private double turnY;
    private int turnAge = -1;
    // The way it flies now (radians on the ground): the throw's angle going out, toward the player coming back.
    private double heading;
    private boolean over;
    private int age;
    private double spin;
    // Where it was the last updates (for the trail): x, y and spin, newest first.
    private final double[][] trail = new double[TRAIL][3];
    private int trailFilled;
    // The monsters it touched and the update (of its own age) each was last rolled on.
    private final java.util.Map<Monster, Integer> touched = new java.util.IdentityHashMap<>();
    private final AffineTransform transform = new AffineTransform();

    // From (x, y) on the ground toward `angle`, out `distance` px (RANGE at most), drawn `lift` px above the ground.
    public SpectralThrow(int id, ItemBase weapon, SkillStats stats, double x, double y, double angle, double distance,
                         double lift) {
        this.id = id;
        this.stats = stats;
        this.picture = pictureOf(weapon);
        this.lift = lift;
        this.startX = x;
        this.startY = y;
        this.x = x;
        this.y = y;
        this.dirX = Math.cos(angle);
        this.dirY = Math.sin(angle);
        this.heading = angle;
        this.outLeft = Math.max(0, Math.min(RANGE, distance));
    }

    // One update of its flight: out along its line (turning at the end of its range or at rock), then back toward the
    // player's feet; over once it reaches them.
    public void update(ZoneMap map, double playerX, double playerY) {
        age++;
        for (int i = TRAIL - 1; i > 0; i--) {
            trail[i][0] = trail[i - 1][0];
            trail[i][1] = trail[i - 1][1];
            trail[i][2] = trail[i - 1][2];
        }
        trail[0][0] = x;
        trail[0][1] = y;
        trail[0][2] = spin;
        trailFilled = Math.min(TRAIL, trailFilled + 1);
        spin += SPIN_PER_UPDATE;
        if (!returning) {
            double step = Math.min(SPEED, outLeft);
            double nextX = x + dirX * step;
            double nextY = y + dirY * step;
            if (CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, nextX, nextY)) {
                stoppedByTerrain = true;
                turn();
                return;
            }
            x = nextX;
            y = nextY;
            outLeft -= step;
            if (outLeft <= 0) {
                turn();
            }
            return;
        }
        double dx = playerX - x;
        double dy = playerY - y;
        double distance = Math.hypot(dx, dy);
        heading = Math.atan2(dy, dx);
        if (distance <= SPEED) {
            x = playerX;
            y = playerY;
            over = true;
            return;
        }
        x += dx / distance * SPEED;
        y += dy / distance * SPEED;
    }

    private void turn() {
        returning = true;
        turnX = x;
        turnY = y;
        turnAge = age;
    }

    // True when the monster's feet are within its reach now.
    public boolean touches(Monster monster) {
        return Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y) <= HIT_RADIUS;
    }

    // True when the monster may be rolled against now: never touched, or last rolled at least the forget time ago.
    public boolean canHit(Monster monster) {
        Integer last = touched.get(monster);
        return last == null || (age - last) * 1000.0 / UPDATES_PER_SECOND >= GemType.SPECTRAL_THROW_FORGET_HIT_MILLIS;
    }

    // The monster was rolled against now (hit or missed): remembered from this update.
    public void remember(Monster monster) {
        touched.put(monster, age);
    }

    // The weapon's picture tinted spectral, scaled so its longest side is PICTURE_SIZE, with its glow: made once per
    // base and kept.
    public static synchronized BufferedImage pictureOf(ItemBase base) {
        return PICTURES.computeIfAbsent(base, SpectralThrow::makePicture);
    }

    private static BufferedImage makePicture(ItemBase base) {
        BufferedImage item = ItemArt.of(base);
        double scale = PICTURE_SIZE / (double) Math.max(item.getWidth(), item.getHeight());
        int width = (int) Math.max(1, Math.round(item.getWidth() * scale));
        int height = (int) Math.max(1, Math.round(item.getHeight() * scale));
        BufferedImage shape = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = shape.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(item, 0, 0, width, height, null);
        graphics.setComposite(AlphaComposite.SrcIn);
        graphics.setColor(GLOW);
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        BufferedImage result = new BufferedImage(width + 2 * GLOW_SPREAD, height + 2 * GLOW_SPREAD,
                BufferedImage.TYPE_INT_ARGB);
        graphics = result.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // The glow: the shape spread around in rings, fainter the further out.
        for (int ring = GLOW_SPREAD; ring >= 1; ring--) {
            float alpha = 0.12f + 0.25f * (GLOW_SPREAD - ring) / GLOW_SPREAD;
            graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            for (int step = 0; step < 12; step++) {
                double angle = Math.PI * 2 * step / 12;
                graphics.drawImage(shape, GLOW_SPREAD + (int) Math.round(Math.cos(angle) * ring),
                        GLOW_SPREAD + (int) Math.round(Math.sin(angle) * ring), null);
            }
        }
        // The weapon over it, washed toward the pale spectral colour (a ghostly copy, not the item itself).
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));
        graphics.drawImage(item, GLOW_SPREAD, GLOW_SPREAD, width, height, null);
        BufferedImage tint = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D tintGraphics = tint.createGraphics();
        tintGraphics.drawImage(shape, 0, 0, null);
        tintGraphics.setComposite(AlphaComposite.SrcIn);
        tintGraphics.setColor(TINT);
        tintGraphics.fillRect(0, 0, width, height);
        tintGraphics.dispose();
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_ATOP, 0.55f));
        graphics.drawImage(tint, GLOW_SPREAD, GLOW_SPREAD, null);
        graphics.dispose();
        return result;
    }

    // Its faint shadow on the ground, the trail, then the spinning weapon `lift` px above its ground point.
    public void draw(Canvas canvas) {
        canvas.drawArc((int) Math.round(x) - 22, (int) Math.round(y) - 7, 44, 14, 0, 360, SHADOW);
        for (int i = trailFilled - 1; i >= 0; i--) {
            canvas.setOpacity(TRAIL_OPACITY[i]);
            drawAt(canvas, trail[i][0], trail[i][1], trail[i][2]);
        }
        canvas.resetOpacity();
        drawAt(canvas, x, y, spin);
    }

    private void drawAt(Canvas canvas, double atX, double atY, double angle) {
        transform.setToTranslation(atX, atY - lift);
        transform.rotate(angle);
        transform.translate(-picture.getWidth() / 2.0, -picture.getHeight() / 2.0);
        canvas.drawImage(picture, transform);
    }

    public boolean isOver() {
        return over;
    }

    public boolean isReturning() {
        return returning;
    }

    // Going out, rock or the map's edge made it turn early.
    public boolean wasStoppedByTerrain() {
        return stoppedByTerrain;
    }

    // Where it turned and how far that is from where it was thrown (0 before it turns).
    public double getTurnX() {
        return turnX;
    }

    public double getTurnY() {
        return turnY;
    }

    public double getOutDistance() {
        return returning ? Math.hypot(turnX - startX, turnY - startY) : 0;
    }

    // The update of its flight it turned on (-1: not yet), and its updates so far.
    public int getTurnAge() {
        return turnAge;
    }

    public int getAge() {
        return age;
    }

    public int getId() {
        return id;
    }

    public SkillStats getStats() {
        return stats;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getLift() {
        return lift;
    }

    public double getHeading() {
        return heading;
    }
}
