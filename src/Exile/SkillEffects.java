package Exile;

import Engine.Camera;
import Engine.Canvas;
import Engine.ChangeList;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

// What skills leave in the world: projectiles that fly until they hit an enemy or a wall
// (Fireball), and short-lived area flashes (Ground Slam). Placeholder looks (glowing balls,
// a fading wedge) until the game's effects are extracted.
public class SkillEffects {
    // World pixels per update, and how far a projectile flies.
    private static final double PROJECTILE_SPEED = 13;
    private static final double PROJECTILE_RANGE = 1100;
    private static final double PROJECTILE_HIT = 34;
    // Projectiles are drawn this high above the ground (chest height).
    private static final int FLIGHT_HEIGHT = 55;
    // The glow and its bright core: in PoE the Fireball's head is about half a Drowned's
    // height (https://www.poewiki.net/wiki/Fireball screenshot).
    private static final int BALL_SIZE = 60;
    private static final int CORE_SIZE = 30;
    private static final int FLASH_UPDATES = 14;
    private static final Color FIRE_OUTER = new Color(255, 120, 20, 120);
    private static final Color FIRE_INNER = new Color(255, 220, 120);

    private record Projectile(double[] position, double dx, double dy, SkillStats stats, double[] left,
                              CollisionRules.Side side) {
    }

    private record Flash(double x, double y, double radius, double angle, double halfAngle, int[] left) {
    }

    // Fired and ended projectiles join or leave at the end of the zone's update (applyChanges),
    // so a hit that fires another one (a split, a summon) can't break the loop in update.
    private final ChangeList<Projectile> projectiles = new ChangeList<>();
    private final List<Flash> flashes = new ArrayList<>();
    private final Random random = new Random();
    // Projectiles ended by rock, a cliff or the map's edge since the zone began.
    private int stoppedByTerrain;
    // Where the last projectile to end was at that moment, or null.
    private double[] lastEnd;

    // Asked during an update (from a hit: a split, a chain): the projectile joins at
    // applyChanges and flies from the next update on.
    public void addProjectile(double x, double y, double angle, SkillStats stats) {
        projectiles.add(make(x, y, angle, stats, CollisionRules.Side.PLAYER));
    }

    // Joins at once: only for code that runs while no loop over the projectiles is going
    // on (the player's skill, released before update moves them), so it flies this update.
    public void addProjectileNow(double x, double y, double angle, SkillStats stats) {
        addProjectileNow(x, y, angle, stats, CollisionRules.Side.PLAYER);
    }

    // The same for a projectile of either side (a monster's shot hits only the player).
    public void addProjectileNow(double x, double y, double angle, SkillStats stats, CollisionRules.Side side) {
        projectiles.addNow(make(x, y, angle, stats, side));
    }

    private static Projectile make(double x, double y, double angle, SkillStats stats, CollisionRules.Side side) {
        return new Projectile(new double[]{x, y}, Math.cos(angle), Math.sin(angle), stats,
                new double[]{PROJECTILE_RANGE}, side);
    }

    // Does the projectile changes asked during the update (end of ZoneScene.update).
    public void applyChanges() {
        projectiles.apply();
    }

    public void addFlash(double x, double y, double radius, double angle, double halfAngle) {
        flashes.add(new Flash(x, y, radius, angle, halfAngle, new int[]{FLASH_UPDATES}));
    }

    // Moves projectiles. One reaching a tile that stops projectiles (CollisionRules: rock,
    // a cliff, the map's edge) or the end of its range is gone; water and low ground don't
    // stop it. One touching a living creature of the other side deals its damage (through
    // hitMonster or hitPlayer) and is gone; its own side is passed through.
    public void update(List<Monster> monsters, Player player, ZoneMap map, BiConsumer<Monster, Damage> hitMonster,
                       Consumer<Damage> hitPlayer) {
        update(monsters, List.of(), player, map, hitMonster, hitPlayer, (container, damage) -> { });
    }

    // The same, where the player's projectiles also break the standing barrels they touch
    // (after the monsters: a monster met on the way takes the hit).
    public void update(List<Monster> monsters, List<Container> containers, Player player, ZoneMap map,
                       BiConsumer<Monster, Damage> hitMonster, Consumer<Damage> hitPlayer,
                       BiConsumer<Container, Damage> hitContainer) {
        // Newest first, as before: it decides which of two projectiles reaching a monster in
        // the same update hits it.
        List<Projectile> flying = projectiles.items();
        for (int i = flying.size() - 1; i >= 0; i--) {
            Projectile p = flying.get(i);
            double fromX = p.position()[0];
            double fromY = p.position()[1];
            if (moveUntilStopped(p, map)) {
                stoppedByTerrain++;
                end(p);
                continue;
            }
            p.left()[0] -= PROJECTILE_SPEED;
            if (p.left()[0] <= 0) {
                end(p);
                continue;
            }
            Monster monster = firstMonsterOnPath(p, monsters, fromX, fromY);
            Container barrel = monster == null ? barrelOnPath(p, containers) : null;
            if (monster != null) {
                hitMonster.accept(monster, p.stats().rollHit(random));
                end(p);
            } else if (barrel != null) {
                hitContainer.accept(barrel, p.stats().rollHit(random));
                end(p);
            } else if (CollisionRules.hits(p.side(), CollisionRules.Side.PLAYER) && !player.isDead()
                    && Math.hypot(player.getFeetX() - p.position()[0], player.getFeetY() - p.position()[1])
                    <= PROJECTILE_HIT) {
                hitPlayer.accept(p.stats().rollHit(random));
                end(p);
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
            canvas.drawCircle(x - BALL_SIZE / 2, y - BALL_SIZE / 2, BALL_SIZE, FIRE_OUTER);
            canvas.drawCircle(x - CORE_SIZE / 2, y - CORE_SIZE / 2, CORE_SIZE, FIRE_INNER);
        }
    }

    // One step of 13 px, tested at its middle and its end so a thin wall corner isn't
    // skipped. When stopped (true) the projectile stays at the first point inside the wall.
    private static boolean moveUntilStopped(Projectile p, ZoneMap map) {
        double[] at = p.position();
        for (double share : new double[]{0.5, 1}) {
            double x = at[0] + p.dx() * PROJECTILE_SPEED * share;
            double y = at[1] + p.dy() * PROJECTILE_SPEED * share;
            if (CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, x, y)) {
                at[0] = x;
                at[1] = y;
                return true;
            }
        }
        at[0] += p.dx() * PROJECTILE_SPEED;
        at[1] += p.dy() * PROJECTILE_SPEED;
        return false;
    }

    // Of the living monsters in reach of a shot that can hit them, the one met first:
    // nearest to where the projectile was before this step, measured along its direction
    // (not the first in the list). Null if none.
    private static Monster firstMonsterOnPath(Projectile p, List<Monster> monsters, double fromX, double fromY) {
        if (!CollisionRules.hits(p.side(), CollisionRules.Side.MONSTER)) {
            return null;
        }
        Monster first = null;
        double best = Double.MAX_VALUE;
        for (Monster monster : monsters) {
            if (monster.isDead() || Math.hypot(monster.getFeetX() - p.position()[0],
                    monster.getFeetY() - p.position()[1]) > PROJECTILE_HIT) {
                continue;
            }
            double along = (monster.getFeetX() - fromX) * p.dx() + (monster.getFeetY() - fromY) * p.dy();
            // Behind where the projectile was before this step: already passed (or behind
            // the caster at the first step), so not on its path.
            if (along < 0) {
                continue;
            }
            if (along < best) {
                best = along;
                first = monster;
            }
        }
        return first;
    }

    // A standing barrel the player's projectile touches, or null.
    private static Container barrelOnPath(Projectile p, List<Container> containers) {
        if (!CollisionRules.hits(p.side(), CollisionRules.Side.MONSTER)) {
            return null;
        }
        for (Container container : containers) {
            if (container.getKind() == Container.Kind.BARREL && container.isSolid()
                    && container.edgeDistance(p.position()[0], p.position()[1]) <= PROJECTILE_HIT / 2.0) {
                return container;
            }
        }
        return null;
    }

    // Gone at the end of the update (applyChanges), so the loop over them goes on safely.
    private void end(Projectile p) {
        lastEnd = p.position().clone();
        projectiles.remove(p);
    }

    public int countProjectiles() {
        return projectiles.size();
    }

    // How many projectiles rock, a cliff or the map's edge has ended.
    public int getStoppedByTerrain() {
        return stoppedByTerrain;
    }

    // Where the last projectile to end was then (x, y), or null if none has ended.
    public double[] getLastEnd() {
        return lastEnd == null ? null : lastEnd.clone();
    }

    // Where each flying projectile is (copies of x, y), oldest first.
    public List<double[]> getProjectilePositions() {
        List<double[]> positions = new ArrayList<>();
        for (Projectile p : projectiles.items()) {
            positions.add(p.position().clone());
        }
        return positions;
    }
}
