package Exile;

import Engine.Camera;
import Engine.Canvas;
import Engine.ChangeList;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;

// What skills leave in the world: projectiles that fly until they hit a monster or a wall
// (Fireball), and short-lived area flashes (Ground Slam). Placeholder looks (glowing balls,
// a fading wedge) until the game's effects are extracted.
public class SkillEffects {
    // World pixels per update, and how far a projectile flies.
    private static final double PROJECTILE_SPEED = 13;
    private static final double PROJECTILE_RANGE = 1100;
    private static final double PROJECTILE_HIT = 34;
    // Projectiles are drawn this high above the ground (chest height).
    private static final int FLIGHT_HEIGHT = 55;
    private static final int FLASH_UPDATES = 14;
    private static final Color FIRE_OUTER = new Color(255, 120, 20, 120);
    private static final Color FIRE_INNER = new Color(255, 220, 120);

    private record Projectile(double[] position, double dx, double dy, SkillStats stats, double[] left) {
    }

    private record Flash(double x, double y, double radius, double angle, double halfAngle, int[] left) {
    }

    // Fired and ended projectiles join or leave at the end of the zone's update (applyChanges),
    // so a hit that fires another one (a split, a summon) can't break the loop in update.
    private final ChangeList<Projectile> projectiles = new ChangeList<>();
    private final List<Flash> flashes = new ArrayList<>();
    private final Random random = new Random();

    // Asked during an update (from a hit: a split, a chain): the projectile joins at
    // applyChanges and flies from the next update on.
    public void addProjectile(double x, double y, double angle, SkillStats stats) {
        projectiles.add(new Projectile(new double[]{x, y}, Math.cos(angle), Math.sin(angle), stats,
                new double[]{PROJECTILE_RANGE}));
    }

    // Joins at once: only for code that runs while no loop over the projectiles is going
    // on (the player's skill, released before update moves them), so it flies this update.
    public void addProjectileNow(double x, double y, double angle, SkillStats stats) {
        projectiles.addNow(new Projectile(new double[]{x, y}, Math.cos(angle), Math.sin(angle), stats,
                new double[]{PROJECTILE_RANGE}));
    }

    // Does the projectile changes asked during the update (end of ZoneScene.update).
    public void applyChanges() {
        projectiles.apply();
    }

    public void addFlash(double x, double y, double radius, double angle, double halfAngle) {
        flashes.add(new Flash(x, y, radius, angle, halfAngle, new int[]{FLASH_UPDATES}));
    }

    // Moves projectiles: one hitting a living monster deals its damage (through `hit`) and
    // is gone; one reaching a wall or its range is gone.
    public void update(List<Monster> monsters, Terrain terrain, BiConsumer<Monster, Damage> hit) {
        // Newest first, as before: it decides which of two projectiles reaching a monster in
        // the same update hits it.
        List<Projectile> flying = projectiles.items();
        for (int i = flying.size() - 1; i >= 0; i--) {
            Projectile p = flying.get(i);
            p.position()[0] += p.dx() * PROJECTILE_SPEED;
            p.position()[1] += p.dy() * PROJECTILE_SPEED;
            p.left()[0] -= PROJECTILE_SPEED;
            boolean gone = p.left()[0] <= 0 || !terrain.isSand(p.position()[0], p.position()[1]);
            for (Monster monster : monsters) {
                if (!gone && !monster.isDead() && Math.hypot(monster.getFeetX() - p.position()[0],
                        monster.getFeetY() - p.position()[1]) <= PROJECTILE_HIT) {
                    hit.accept(monster, p.stats().rollHit(random));
                    gone = true;
                }
            }
            if (gone) {
                projectiles.remove(p);
            }
        }
        for (int i = flashes.size() - 1; i >= 0; i--) {
            if (--flashes.get(i).left()[0] <= 0) {
                flashes.remove(i);
            }
        }
    }

    // Drawn in world coordinates (after camera.apply).
    public void draw(Canvas canvas, Camera camera) {
        for (Flash f : flashes) {
            int alpha = 150 * f.left()[0] / FLASH_UPDATES;
            int size = (int) Math.round(f.radius() * 2);
            int start = (int) Math.round(-Math.toDegrees(f.angle() + f.halfAngle()));
            canvas.drawArc((int) (f.x() - f.radius()), (int) (f.y() - f.radius()), size, size, start,
                    (int) Math.round(Math.toDegrees(2 * f.halfAngle())), new Color(230, 190, 120, alpha));
        }
        for (Projectile p : projectiles.items()) {
            int x = (int) p.position()[0];
            int y = (int) p.position()[1] - FLIGHT_HEIGHT;
            canvas.drawCircle(x - 18, y - 18, 36, FIRE_OUTER);
            canvas.drawCircle(x - 9, y - 9, 18, FIRE_INNER);
        }
    }

    public int countProjectiles() {
        return projectiles.size();
    }
}
