package scenarios;

import Exile.combat.ActiveSkill;
import Exile.world.CollisionRules;
import Exile.combat.Damage;
import Exile.combat.GemType;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.clearForCombat;
import static scenarios.ScenarioSupport.effectsOf;
import static scenarios.ScenarioSupport.findRun;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.xy;

// The capture scenarios of spec 017-projectile-collision-layers:
// Projectiles fly over water, stop at cliffs and walls, hit the first enemy, and pass through allies.
public final class Spec017ProjectileCollisionLayers {
    private Spec017ProjectileCollisionLayers() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("projectile_over_water", () -> new ProjectileAlongRun(true));
        registry.register("projectile_cliff", () -> new ProjectileAlongRun(false));
        registry.register("projectile_allies", ProjectileAllies::new);
    }

    // How far a point is from the nearest tile that isn't plain floor (the closest edge of
    // that tile), looking up to 4 tiles around it.
    static double distanceToNonFloor(ZoneMap map, double x, double y) {
        int size = map.getTileSize();
        int column = (int) Math.floor(x / size);
        int row = (int) Math.floor(y / size);
        double nearest = Double.MAX_VALUE;
        for (int r = row - 4; r <= row + 4; r++) {
            for (int c = column - 4; c <= column + 4; c++) {
                if (map.tileAtCell(c, r) == ZoneMap.FLOOR) {
                    continue;
                }
                double dx = Math.max(Math.max(c * size - x, 0), x - (c + 1) * size);
                double dy = Math.max(Math.max(r * size - y, 0), y - (r + 1) * size);
                nearest = Math.min(nearest, Math.hypot(dx, dy));
            }
        }
        return nearest;
    }

    // AC1: one line per (layer, tile kind) of CollisionRules.
    static void noteRuleTable() {
        for (CollisionRules.Layer layer : CollisionRules.Layer.values()) {
            for (char tile : CollisionRules.TILE_KINDS) {
                FrameCapture.note("rule: layer " + layer + ", tile " + CollisionRules.kindName(tile) + " -> blocks = "
                        + CollisionRules.blocks(layer, tile));
            }
        }
        FrameCapture.note("rule: PROJECTILE fired by PLAYER hits MONSTER = "
                + CollisionRules.hits(CollisionRules.Side.PLAYER, CollisionRules.Side.MONSTER) + ", hits PLAYER = "
                + CollisionRules.hits(CollisionRules.Side.PLAYER, CollisionRules.Side.PLAYER)
                + "; fired by MONSTER hits PLAYER = "
                + CollisionRules.hits(CollisionRules.Side.MONSTER, CollisionRules.Side.PLAYER) + ", hits MONSTER = "
                + CollisionRules.hits(CollisionRules.Side.MONSTER, CollisionRules.Side.MONSTER));
    }

    // The player's Fireball as the skill bar would cast it (gem level 1, the player's stats).
    static SkillStats fireballStats(Player player) {
        return new ActiveSkill(ItemGenerator.gem(GemType.FIREBALL)).computeStats(player);
    }

    // projectile_over_water (water = true): a Fireball fired along a run of at least 4 water
    // tiles with floor on both sides, the player on the floor before it and a standing
    // Drowned 200 px past it. Logged each update: the tile kind under the projectile. Then
    // 300 updates with a Fireball always in the air, for the frame times (AC6).
    // projectile_cliff (water = false): the same along floor, at least 2 rock tiles, floor;
    // the Drowned stands 100 px past the rock and the Fireball must end in the first rock tile.
    static class ProjectileAlongRun implements CaptureScenario {
        private static final int SETUP = 30;
        private static final int SPEED_UPDATES = 300;
        private static final int SETTLE = 120;
        private final boolean water;
        private final String shotName;
        private TileRun run;
        private ZoneMap map;
        private Monster drowned;
        private SkillStats fireball;
        private double lifeBefore;
        private int stoppedBefore;
        private final java.util.Set<Integer> waterColumns = new java.util.TreeSet<>();
        // One line per update of the first flight: the tile kind under the projectile.
        private final java.util.List<String> flight = new java.util.ArrayList<>();
        private boolean flying;
        private boolean shot;
        private int speedStart = -1;
        private int updatesWithProjectile;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        ProjectileAlongRun(boolean water) {
            this.water = water;
            shotName = water ? "projectile_over_water" : "projectile_cliff";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            SkillEffects effects = effectsOf(zone);
            if (updatesInZone == SETUP) {
                setUp(zone, player, effects);
                if (run == null) {
                    game.stop();
                }
                return;
            }
            if (updatesInZone < SETUP || run == null) {
                return;
            }
            if (updatesInZone == SETUP + SETTLE) {
                fire(player, effects);
            } else if (flying) {
                follow(game, effects, updatesInZone);
            } else if (speedStart >= 0) {
                speed(game, player, effects, updatesInZone);
            }
        }

        private void setUp(ZoneScene zone, Player player, SkillEffects effects) {
            clearForCombat(zone);
            map = zone.getInstance().getMap();
            if (water) {
                noteRuleTable();
            }
            char middle = water ? ZoneMap.WATER : ZoneMap.ROCK;
            int minimum = water ? 4 : 2;
            // Floor after the run: room for the Drowned 200 px (water) or 100 px (cliff) past it.
            int after = water ? 8 : 5;
            // At most 16 tiles, so the player and the Drowned past it are both on screen.
            run = findRun(map, middle, minimum, 16, 3, after);
            if (run == null) {
                FrameCapture.note(shotName + ": no run of " + minimum + " " + CollisionRules.kindName(middle)
                        + " tiles between floor on this map");
                return;
            }
            int size = map.getTileSize();
            double y = (run.row() + 0.5) * size;
            double runStart = run.column() * size;
            double runEnd = (run.column() + run.length()) * size;
            // The player on the middle of the third floor tile before the run (80 px before it).
            player.placeAt(runStart - 2.5 * size, y);
            player.face(Engine.Facing.RIGHT);
            paintGroundAround(zone, player);
            drowned = new StandingMonster(runEnd + (water ? 200 : 100), y, 171);
            zone.prepare(drowned);
            drowned.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(drowned);
            double margin = distanceToNonFloor(map, drowned.getFeetX(), drowned.getFeetY());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: run found on map %s, row %d, columns %d to %d: %d %s tiles (x %.0f to %.0f), floor before "
                            + "and after; player at %.0f,%.0f (%s); Drowned at %.0f,%.0f (%s, life %.1f, dead %b), "
                            + "%.0f px past the run, 0 px off the line (hit reach 34 px), %.1f px from the nearest "
                            + "non-floor tile (margin >= 15 px = %b)",
                    shotName, map.getName(), run.row(), run.column(), run.column() + run.length() - 1, run.length(),
                    CollisionRules.kindName(middle), runStart, runEnd, player.getFeetX(), player.getFeetY(),
                    CollisionRules.kindName(CollisionRules.kindAt(map, player.getFeetX(), player.getFeetY())),
                    drowned.getFeetX(), drowned.getFeetY(),
                    CollisionRules.kindName(CollisionRules.kindAt(map, drowned.getFeetX(), drowned.getFeetY())),
                    drowned.getLife(), drowned.isDead(), drowned.getFeetX() - runEnd, margin, margin >= 15));
        }

        // Fired SETTLE updates after the set-up: the jump there paints a screen of new ground
        // at once, and the FPS shown in the shot counts the frames of the second before it.
        private void fire(Player player, SkillEffects effects) {
            fireball = fireballStats(player);
            lifeBefore = drowned.getLife();
            stoppedBefore = effects.getStoppedByTerrain();
            effects.addProjectileNow(player.getFeetX(), player.getFeetY(), 0, fireball);
            flying = true;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: Fireball fired with SkillEffects.addProjectileNow from %.0f,%.0f, angle 0 (along the run), "
                            + "fire %.1f to %.1f, physical %.1f to %.1f; projectiles flying = %d",
                    shotName, player.getFeetX(), player.getFeetY(), fireball.minFire, fireball.maxFire,
                    fireball.minPhysical, fireball.maxPhysical, effects.countProjectiles()));
        }

        // Called after each update while the first Fireball flies.
        private void follow(ExileGame game, SkillEffects effects, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            java.util.List<double[]> positions = effects.getProjectilePositions();
            int size = map.getTileSize();
            if (!positions.isEmpty()) {
                double[] at = positions.get(0);
                char kind = CollisionRules.kindAt(map, at[0], at[1]);
                int column = (int) Math.floor(at[0] / size);
                if (kind == ZoneMap.WATER) {
                    waterColumns.add(column);
                }
                // Kept and written in one note when the projectile ends: each note opens and
                // closes notes.txt, which would slow the frames shown in the shot.
                flight.add(String.format(java.util.Locale.ROOT,
                        "%s: update %d: projectile at %s, tile %d,%d %s (frame before: %.2f ms)",
                        shotName, updatesInZone, xy(at), column, run.row(), CollisionRules.kindName(kind),
                        game.getLastFrameMillis()));
                boolean shootNow;
                if (water) {
                    // Over the middle of the water strip.
                    shootNow = kind == ZoneMap.WATER && column >= run.column() + run.length() / 2;
                } else {
                    // The next step's middle or end point is rock: this is its last update.
                    shootNow = CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, at[0] + 6.5, at[1])
                            || CollisionRules.blocksAt(CollisionRules.Layer.PROJECTILE, map, at[0] + 13, at[1]);
                }
                if (shootNow && !shot) {
                    shot = true;
                    FrameCapture.request(shotName);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: shot at update %d: %s, projectile at %s over %s, Drowned life %.1f / %.1f, "
                                    + "FPS shown %d",
                            shotName, updatesInZone, water ? "the Fireball in the air above the water strip"
                                    : "the Fireball the update before it ends at the rock",
                            xy(at), CollisionRules.kindName(kind), drowned.getLife(), drowned.getMaximumLife(),
                            game.getFps()));
                }
                return;
            }
            flying = false;
            FrameCapture.note(String.join(System.lineSeparator(), flight));
            double[] end = effects.getLastEnd();
            int stopped = effects.getStoppedByTerrain() - stoppedBefore;
            boolean hit = drowned.getLife() < lifeBefore;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: projectile ended at update %d at %s (tile %s); countProjectiles = %d right after",
                    shotName, updatesInZone, xy(end), CollisionRules.kindName(CollisionRules.kindAt(map, end[0], end[1])),
                    effects.countProjectiles()));
            if (water) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: water tiles crossed = %d (columns %s, need >= 4 -> %b), stoppedByTerrain = %d, hit = %b, "
                                + "Drowned life before %.2f, after %.2f (after < before = %b)",
                        shotName, waterColumns.size(), waterColumns, waterColumns.size() >= 4, stopped, hit, lifeBefore,
                        drowned.getLife(), drowned.getLife() < lifeBefore));
                // AC6: from now on a Fireball is always in the air (fired again as soon as one
                // ends); the Drowned is taken away so the shots fly their whole range.
                zone.getInstance().removeMonsterNow(drowned);
                speedStart = updatesInZone;
            } else {
                double edge = run.column() * size;
                boolean inFirstRock = end[0] >= edge && end[0] < edge + size;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: stoppedByTerrain = %d, hit = %b, Drowned life before %.2f, after %.2f (unchanged = %b); "
                                + "end x %.1f, first rock tile x %.0f to %.0f: inside it = %b, %.1f px past its edge "
                                + "(within 14 px = %b)",
                        shotName, stopped, hit, lifeBefore, drowned.getLife(), drowned.getLife() == lifeBefore, end[0],
                        edge, edge + size, inFirstRock, end[0] - edge, end[0] - edge <= 14));
                speedStart = updatesInZone;
            }
        }

        private void speed(ExileGame game, Player player, SkillEffects effects, int updatesInZone) {
            if (!water) {
                if (updatesInZone == speedStart + 3) {
                    zone(game).getInstance().removeMonsterNow(drowned);
                    game.stop();
                }
                return;
            }
            int done = updatesInZone - speedStart;
            if (done > 1) {
                // The frame before this update (its update and draw), with a projectile flying.
                frames.add(game.getLastFrameMillis());
            }
            if (done <= SPEED_UPDATES) {
                if (effects.countProjectiles() == 0) {
                    effects.addProjectileNow(player.getFeetX(), player.getFeetY(), 0, fireball);
                }
                updatesWithProjectile++;
                return;
            }
            double total = 0;
            double slowest = 0;
            for (double millis : frames) {
                total += millis;
                slowest = Math.max(slowest, millis);
            }
            double average = total / Math.max(1, frames.size());
            FrameCapture.note(frameTimeSummary(shotName + ": frame times with a Fireball in the air", frames));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: %d updates with a projectile in the air; average %.2f ms < 16.7 = %b, slowest %.2f ms < 50 = %b",
                    shotName, updatesWithProjectile, average, average < 16.7, slowest, slowest < 50));
            game.stop();
        }

        private static ZoneScene zone(ExileGame game) {
            return game.getCurrentZone();
        }
    }

    // projectile_allies, one case after the other on a straight run of floor near the spawn:
    // (a) a PLAYER Fireball from 100 px behind the player through its position (shot here);
    // (b) a MONSTER projectile at the player from 200 px; (c) the same with a living Drowned
    // halfway; (d) a PLAYER Fireball reaching two Drowned 20 px apart in the same update, the
    // farther one first in the monster list. Each case waits for its projectile to end.
    static class ProjectileAllies implements CaptureScenario {
        private static final String SHOT = "projectile_allies";
        private static final int SETUP = 30;
        // A monster's shot with a fixed hit, so the life it takes can be checked exactly.
        private static final double MONSTER_HIT = 5;
        private int phase;
        private int phaseStart;
        private double lifeBefore;
        private boolean playerHitSeen;
        private Monster blocker;
        private Monster near;
        private Monster far;
        private double nearBefore;
        private double farBefore;
        private boolean shot;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null || updatesInZone < SETUP) {
                return;
            }
            Player player = game.getPlayer();
            SkillEffects effects = effectsOf(zone);
            int since = updatesInZone - phaseStart;
            switch (phase) {
                case 0 -> {
                    clearForCombat(zone);
                    ZoneMap map = zone.getInstance().getMap();
                    TileRun run = findRun(map, ZoneMap.FLOOR, 14, Integer.MAX_VALUE, 0, 0);
                    if (run == null) {
                        FrameCapture.note(SHOT + ": no straight run of 14 floor tiles on this map");
                        game.stop();
                        return;
                    }
                    int size = map.getTileSize();
                    player.placeAt((run.column() + 5.5) * size, (run.row() + 0.5) * size);
                    player.face(Engine.Facing.DOWN);
                    paintGroundAround(zone, player);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: floor run row %d, columns %d to %d; player at %.0f,%.0f, life %.2f / %d",
                            SHOT, run.row(), run.column(), run.column() + run.length() - 1, player.getFeetX(),
                            player.getFeetY(), player.getLife(), player.getMaximumLife()));
                    // (a)
                    lifeBefore = player.getLife();
                    effects.addProjectileNow(player.getFeetX() - 100, player.getFeetY(), 0, fireballStats(player));
                    next(updatesInZone);
                }
                case 1 -> {
                    java.util.List<double[]> positions = effects.getProjectilePositions();
                    double[] at = positions.isEmpty() ? null : positions.get(0);
                    if (at != null && !shot && Math.abs(at[0] - player.getFeetX()) <= 6.5) {
                        shot = true;
                        FrameCapture.request(SHOT);
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: shot during case (a), update %d: PLAYER projectile at %s passing the player at "
                                        + "%.1f,%.1f; player life %.2f (before %.2f)",
                                SHOT, since, xy(at), player.getFeetX(), player.getFeetY(), player.getLife(), lifeBefore));
                    }
                    if (since == 10) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (a) PLAYER projectile from 100 px behind the player: 10 updates later "
                                        + "projectile at %s (still flying = %b, %.1f px past the player), player life "
                                        + "%.2f -> %.2f, player hit = %b",
                                SHOT, xy(at), at != null, at == null ? 0 : at[0] - player.getFeetX(), lifeBefore,
                                player.getLife(), player.getLife() < lifeBefore));
                    }
                    if (since >= 10 && at == null) {
                        // (b)
                        lifeBefore = player.getLife();
                        effects.addProjectileNow(player.getFeetX() + 200, player.getFeetY(), Math.PI, monsterShot(),
                                CollisionRules.Side.MONSTER);
                        next(updatesInZone);
                    }
                }
                case 2 -> {
                    if (effects.countProjectiles() == 0) {
                        double expected = player.afterDefences(Damage.physical(MONSTER_HIT));
                        double lost = lifeBefore - player.getLife();
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (b) MONSTER projectile from 200 px at the player (%d updates): damage %.1f "
                                        + "physical, %.2f after armour %.0f; player life %.2f -> %.2f (lost %.2f), "
                                        + "player hit = %b, lost = logged damage after armour: %b",
                                SHOT, since, MONSTER_HIT, expected, player.getArmour(), lifeBefore, player.getLife(),
                                lost, lost > 0, Math.abs(lost - expected) <= 0.01));
                        // (c)
                        blocker = new StandingMonster(player.getFeetX() + 100, player.getFeetY(), 172);
                        addMonster(zone, blocker);
                        nearBefore = blocker.getLife();
                        lifeBefore = player.getLife();
                        effects.addProjectileNow(player.getFeetX() + 200, player.getFeetY(), Math.PI, monsterShot(),
                                CollisionRules.Side.MONSTER);
                        next(updatesInZone);
                    }
                }
                case 3 -> {
                    if (effects.countProjectiles() == 0) {
                        double lost = lifeBefore - player.getLife();
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (c) MONSTER projectile from 200 px with a living Drowned at 100 px on its "
                                        + "path: Drowned life %.2f -> %.2f, monster hit = %b; player life %.2f -> %.2f, "
                                        + "player hit afterwards = %b",
                                SHOT, nearBefore, blocker.getLife(), blocker.getLife() < nearBefore, lifeBefore,
                                player.getLife(), lost > 0));
                        zone.getInstance().removeMonsterNow(blocker);
                        // (d): the projectile's first step brings it 10 px before the nearer
                        // Drowned and 30 px before the farther one, both within the 34 px reach.
                        double nearX = player.getFeetX() + 150;
                        double y = player.getFeetY();
                        far = new StandingMonster(nearX + 20, y, 173);
                        near = new StandingMonster(nearX, y, 174);
                        addMonster(zone, far);
                        addMonster(zone, near);
                        nearBefore = near.getLife();
                        farBefore = far.getLife();
                        java.util.List<Monster> list = zone.getInstance().getMonsters();
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (d) two Drowned 20 px apart at x %.0f (nearer) and %.0f (farther); monster "
                                        + "list index: farther %d, nearer %d (farther first = %b)",
                                SHOT, near.getFeetX(), far.getFeetX(), list.indexOf(far), list.indexOf(near),
                                list.indexOf(far) < list.indexOf(near)));
                        effects.addProjectileNow(nearX - 23, y, 0, fireballStats(player));
                        next(updatesInZone);
                    }
                }
                case 4 -> {
                    if (effects.countProjectiles() == 0) {
                        boolean nearHit = near.getLife() < nearBefore;
                        boolean farHit = far.getLife() < farBefore;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (d) PLAYER Fireball ended at %s after %d update(s): nearer life %.2f -> %.2f, "
                                        + "farther life %.2f -> %.2f; first hit = %s, other's life unchanged = %b",
                                SHOT, xy(effects.getLastEnd()), since, nearBefore, near.getLife(), farBefore,
                                far.getLife(), nearHit && !farHit ? "nearer" : farHit ? "farther" : "none", !farHit));
                        zone.getInstance().removeMonsterNow(near);
                        zone.getInstance().removeMonsterNow(far);
                        // (e): a Drowned 5 px behind the projectile's start. After the first
                        // 13 px step it is 18 px from the projectile (inside the 34 px reach)
                        // but behind it, so not on its path.
                        double behindX = player.getFeetX() + 150;
                        blocker = new StandingMonster(behindX, player.getFeetY(), 175);
                        addMonster(zone, blocker);
                        nearBefore = blocker.getLife();
                        effects.addProjectileNow(behindX + 5, player.getFeetY(), 0, fireballStats(player));
                        next(updatesInZone);
                    }
                }
                case 5 -> {
                    if (since == 1) {
                        java.util.List<double[]> positions = effects.getProjectilePositions();
                        double[] at = positions.isEmpty() ? null : positions.get(0);
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (e) PLAYER Fireball fired 5 px in front of a Drowned: after its first step it "
                                        + "is at %s, %.1f px from the Drowned (reach 34 px), still flying = %b",
                                SHOT, xy(at), at == null ? 0 : Math.hypot(at[0] - blocker.getFeetX(),
                                        at[1] - blocker.getFeetY()), at != null));
                    }
                    if (effects.countProjectiles() == 0) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: case (e) projectile ended at %s; Drowned behind its start life %.2f -> %.2f, "
                                        + "hit = %b (a monster behind the projectile is not on its path)",
                                SHOT, xy(effects.getLastEnd()), nearBefore, blocker.getLife(),
                                blocker.getLife() < nearBefore));
                        zone.getInstance().removeMonsterNow(blocker);
                        next(updatesInZone);
                    }
                }
                default -> {
                    if (since == 2) {
                        game.stop();
                    }
                }
            }
        }

        private void next(int updatesInZone) {
            phase++;
            phaseStart = updatesInZone;
        }

        private static SkillStats monsterShot() {
            SkillStats stats = new SkillStats();
            stats.minPhysical = MONSTER_HIT;
            stats.maxPhysical = MONSTER_HIT;
            return stats;
        }

        private static void addMonster(ZoneScene zone, Monster monster) {
            zone.prepare(monster);
            monster.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(monster);
        }
    }
}
