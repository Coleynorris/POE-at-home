package scenarios;

import Exile.world.AreaInstance;
import Exile.items.GroundItem;
import Exile.items.ItemGenerator;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Exile.world.Terrain;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.effectsOf;

// Monsters, projectiles and ground items changed while the zone's update walks them.
// Update 0: a unit script of Engine.ChangeList (each check with its expected value),
// then the player is moved to open sand with 20 normal monsters in a grid around, one
// more below for the "end of the update" check, 20 items on the ground and a
// ScriptMonster whose code runs inside every update (set-up: immediate adds). Every
// test monster drops an item when killed (the drop roll forced to succeed).
// A killing projectile hits the inner monster: in that update the hit callback drops
// its item, and the ground item count is logged inside the update and after it; that
// monster and its item are then cleared.
// Then 20 steps, each inside one update (from the ScriptMonster): the grid monster
// whose killing projectile arrives that update dies through the game's hit callback
// (ZoneScene.damage, which drops its item); the step fires the projectile that kills
// the next one, drops an item and removes a set-up item, while looping over those lists.
// At update 600 the counts are logged and the zone is shot; then the zone is put back
// as it was, for the scenarios played after it.
public class SafeChanges implements CaptureScenario {
    private static final int RING = 20;
    // Grid offsets from the player (world pixels = screen pixels at this camera).
    private static final double[] GRID_COLUMNS = {-775, -465, -155, 155, 465, 775};
    private static final double[] GRID_ROWS = {-360, -140, 80, 300};
    private static final double HALF_ROW = 110;
    // A kill drops its item at the monster's feet; the step's own item goes this far
    // below it, the set-up items (removed later) that far.
    private static final double DROPPED_BELOW = 60;
    private static final double ITEM_BELOW = 120;
    private static final double INNER_Y = 120;
    // More than the boss bar's range (ZoneScene.BOSS_BAR_RANGE, 1400).
    private static final double BOSS_AWAY = 1600;
    private static final double CLEAR_AROUND = 1300;
    private static final int FIRST_STEP = 60;
    private static final int STEP_EVERY = 20;
    private static final int SHOT_AT = 600;
    private static final double KILL = 1e9;
    // A killing projectile starts this far left of its victim: at 13 px per update
    // (SkillEffects.PROJECTILE_SPEED) it is within the 34 px hit distance
    // (PROJECTILE_HIT) at its 20th move, so it hits STEP_EVERY updates after it is fired.
    private static final double KILL_LEAD = 13 * STEP_EVERY + 30;
    private final java.util.List<Monster> ring = new java.util.ArrayList<>();
    private ScriptMonster script;
    // The last update the scenario saw (its code runs after each game update), so the
    // ScriptMonster knows which update it is running in.
    private int lastUpdate;
    private int projectilesFired;
    // How the zone was before the test, to put it back for the scenarios after it.
    private final java.util.List<Monster> setAside = new java.util.ArrayList<>();
    private final java.util.Map<Monster, Double> noticeRanges = new java.util.HashMap<>();
    private final java.util.List<GroundItem> itemsBeforeTest = new java.util.ArrayList<>();
    private double playerStartX;
    private double playerStartY;
    private final java.util.List<GroundItem> toRemove = new java.util.ArrayList<>();
    // Seeded: the step items' names are the same each run (chosen so no two long ones
    // sit side by side in a row).
    private final ItemGenerator items = new ItemGenerator(new java.util.Random(3));
    private boolean allPassed = true;
    private Monster inner;
    private ZoneScene zoneOfTest;
    private int innerItemsDuring = -1;
    private int innerHitAt = -1;
    private boolean innerLogged;
    private int steps;
    private int exceptions;
    private int monstersBefore;
    private int livingBefore;
    private int projectilesBefore;
    private int itemsBefore;
    private int projectilesAfterLastStep = -1;

    @Override
    public void update(ExileGame game, int updatesInZone) {
        ZoneScene zone = game.getCurrentZone();
        if (zone == null) {
            return;
        }
        AreaInstance instance = zone.getInstance();
        lastUpdate = updatesInZone;
        if (updatesInZone == 0) {
            unitScript(instance, game.getPlayer());
            setUp(zone, game.getPlayer());
            return;
        }
        if (!innerLogged) {
            if (innerHitAt >= 0) {
                int after = instance.getGroundItems().size();
                FrameCapture.note("ground item dropped from the hit callback at update " + innerHitAt
                        + ": size during update = " + innerItemsDuring + ", size after update = " + after);
                check("ground items after the update = during + 1", innerItemsDuring + 1, after);
                innerLogged = true;
            } else if (updatesInZone > FIRST_STEP - STEP_EVERY - 2) {
                FrameCapture.note("the killing projectile never hit the inner monster");
                allPassed = false;
                innerLogged = true;
            }
        }
        if (updatesInZone == FIRST_STEP - STEP_EVERY - 1) {
            // The inner check is done: its corpse and its drop are cleared (between two
            // updates, so immediately), to keep the grid's labels apart.
            instance.removeMonsterNow(inner);
            for (GroundItem item : java.util.List.copyOf(instance.getGroundItems())) {
                if (!toRemove.contains(item)) {
                    instance.removeGroundItemNow(item);
                }
            }
            monstersBefore = instance.getMonsters().size();
            livingBefore = instance.countLivingMonsters();
            projectilesBefore = effectsOf(zone).countProjectiles();
            itemsBefore = instance.getGroundItems().size();
            FrameCapture.note(String.format("before monsters=%d (living %d) projectiles=%d items=%d",
                    monstersBefore, livingBefore, projectilesBefore, itemsBefore));
        }
        if (steps == RING && projectilesAfterLastStep < 0) {
            projectilesAfterLastStep = effectsOf(zone).countProjectiles();
            FrameCapture.note("after the last step's update: projectiles in flight = " + projectilesAfterLastStep
                    + " (the last one fired at least; older ones have hit or ended)");
        }
        if (updatesInZone == SHOT_AT) {
            FrameCapture.request("safe_changes");
            logAfter(instance, zone);
        } else if (updatesInZone == SHOT_AT + 2) {
            putBack(instance, game.getPlayer());
            game.stop();
        }
    }

    // Runs inside every zone update, from the ScriptMonster's think(), that is inside
    // ZoneScene's loop over the monsters. Each change is asked through the deferred calls.
    private void insideUpdate(ZoneScene zone, Player player) {
        int update = lastUpdate + 1;
        AreaInstance instance = zone.getInstance();
        try {
            if (innerHitAt < 0 && inner.isDead()) {
                // Killed earlier in this update by the projectile loop's hit callback.
                innerHitAt = update;
                innerItemsDuring = instance.getGroundItems().size();
            }
            if (update == FIRST_STEP - STEP_EVERY) {
                fireAt(zone, ring.get(0));
            }
            int step = (update - FIRST_STEP) / STEP_EVERY;
            if (update >= FIRST_STEP && (update - FIRST_STEP) % STEP_EVERY == 0 && step < RING) {
                step(zone, player, step);
            }
        } catch (RuntimeException e) {
            exceptions++;
            FrameCapture.note("update " + update + " threw " + e);
        }
    }

    // One step of the stress test. Its grid monster was killed earlier in this update by
    // the projectile fired at the last step (the game's hit callback, which drops its item).
    private void step(ZoneScene zone, Player player, int step) {
        AreaInstance instance = zone.getInstance();
        Monster victim = ring.get(step);
        GroundItem old = toRemove.get(step);
        int itemsAtStart = instance.getGroundItems().size();
        // All of this runs inside ZoneScene's loop over the monsters; the item changes are
        // also asked inside a loop over the ground items.
        if (step + 1 < RING) {
            fireAt(zone, ring.get(step + 1));
        } else {
            // The last step fires outward, through the corpse, until its range ends.
            double angle = Math.atan2(victim.getFeetY() - player.getFeetY(), victim.getFeetX() - player.getFeetX());
            effectsOf(zone).addProjectile(player.getFeetX(), player.getFeetY(), angle, new SkillStats());
            projectilesFired++;
        }
        for (GroundItem item : instance.getGroundItems()) {
            if (item == old) {
                instance.removeGroundItem(item);
                instance.addGroundItem(new GroundItem(items.random(),
                        victim.getFeetX(), victim.getFeetY() + DROPPED_BELOW));
            }
        }
        steps++;
        if (step == 0) {
            FrameCapture.note("step 1 inside update " + (lastUpdate + 1) + ": victim dead = " + victim.isDead()
                    + " (killed by the hit callback earlier in this update), items " + itemsAtStart + " -> "
                    + instance.getGroundItems().size() + " (its drop, the added and the removed item wait for"
                    + " the end of the update)");
        }
        if (!victim.isDead()) {
            FrameCapture.note("step " + (step + 1) + ": its monster is not dead  <-- WRONG");
            allPassed = false;
        }
    }

    // A killing projectile from KILL_LEAD px left of the monster, toward it (deferred:
    // it joins at the end of this update and hits STEP_EVERY updates later).
    private void fireAt(ZoneScene zone, Monster victim) {
        SkillStats killing = new SkillStats();
        killing.minPhysical = KILL;
        killing.maxPhysical = KILL;
        effectsOf(zone).addProjectile(victim.getFeetX() - KILL_LEAD, victim.getFeetY(), 0, killing);
        projectilesFired++;
    }

    // The zone as it was before the test: test monsters and items out, the zone's own
    // monsters back with their notice range, the player where it stood.
    private void putBack(AreaInstance instance, Player player) {
        zoneOfTest.getCombat().forceDropRoll(null);
        instance.removeMonsterNow(script);
        for (Monster monster : ring) {
            instance.removeMonsterNow(monster);
        }
        for (GroundItem item : java.util.List.copyOf(instance.getGroundItems())) {
            if (!itemsBeforeTest.contains(item)) {
                instance.removeGroundItemNow(item);
            }
        }
        for (Monster monster : setAside) {
            instance.addMonsterNow(monster);
        }
        for (java.util.Map.Entry<Monster, Double> entry : noticeRanges.entrySet()) {
            entry.getKey().setNoticeRange(entry.getValue());
        }
        player.placeAt(playerStartX, playerStartY);
        FrameCapture.note("safe_changes done: test monsters and items taken away, " + setAside.size()
                + " monsters of the zone put back, player back at " + Math.round(playerStartX) + ","
                + Math.round(playerStartY) + "; monsters " + instance.getMonsters().size() + ", items "
                + instance.getGroundItems().size());
    }

    private void logAfter(AreaInstance instance, ZoneScene zone) {
        int monsters = instance.getMonsters().size();
        int living = instance.countLivingMonsters();
        int projectiles = effectsOf(zone).countProjectiles();
        int itemsNow = instance.getGroundItems().size();
        int killed = 0;
        for (Monster monster : ring) {
            killed += monster.isDead() ? 1 : 0;
        }
        FrameCapture.note("exceptions = " + exceptions + " (caught around the scenario code run inside each"
                + " update; one thrown anywhere else in the game's update would have ended the run before this update)");
        FrameCapture.note(String.format("after monsters=%d (living %d) projectiles=%d items=%d",
                monsters, living, projectiles, itemsNow));
        check("steps run", RING, steps);
        check("grid monsters dead", RING, killed);
        check("monsters in the list (corpses stay)", monstersBefore, monsters);
        check("living monsters = before - 20 kills", livingBefore - RING, living);
        check("projectiles fired inside updates (1 before step 1 + 1 per step)", RING + 1, projectilesFired);
        check("projectiles = before + 21 fired - 20 that hit - 1 that reached its range (1100 px / 13 px = 85 updates)",
                projectilesBefore, projectiles);
        check("items = before + 20 kill drops + 20 dropped - 20 removed", itemsBefore + RING, itemsNow);
        boolean removedGone = true;
        for (GroundItem item : toRemove) {
            removedGone &= !instance.getGroundItems().contains(item);
        }
        check("set-up items removed", true, removedGone);
        FrameCapture.note("all checks passed = " + allPassed);
    }

    private void setUp(ZoneScene zone, Player player) {
        zoneOfTest = zone;
        AreaInstance instance = zone.getInstance();
        Terrain terrain = Terrain.load(instance.getMap());
        playerStartX = player.getFeetX();
        playerStartY = player.getFeetY();
        itemsBeforeTest.addAll(instance.getGroundItems());
        for (Monster monster : instance.getMonsters()) {
            noticeRanges.put(monster, monster.getNoticeRange());
            monster.setNoticeRange(0);
        }
        placeOnOpenSand(instance, terrain, player);
        double px = player.getFeetX();
        double py = player.getFeetY();
        // The zone's own monsters near the grid are set aside, so only the grid shows.
        for (Monster monster : instance.getMonsters()) {
            if (!monster.isUnique() && Math.hypot(monster.getFeetX() - px, monster.getFeetY() - py) < CLEAR_AROUND) {
                setAside.add(monster);
            }
        }
        for (Monster monster : setAside) {
            instance.removeMonsterNow(monster);
        }
        for (double[] cell : cells()) {
            double[] spot = sandToward(terrain, px, py, cell[0], cell[1]);
            Monster monster = new Monster(spot[0], spot[1], 100 + ring.size());
            monster.setNoticeRange(0);
            zone.prepare(monster);
            instance.addMonsterNow(monster);
            ring.add(monster);
        }
        double[] innerSpot = sandToward(terrain, px, py, 0, INNER_Y);
        inner = new Monster(innerSpot[0], innerSpot[1], 99);
        inner.setNoticeRange(0);
        // Every test monster (normal) drops exactly one item: the drop roll forced to succeed.
        zone.getCombat().forceDropRoll(0.0);
        zone.prepare(inner);
        instance.addMonsterNow(inner);
        for (double[] cell : cells()) {
            double[] spot = sandToward(terrain, px, py, cell[0], cell[1] + ITEM_BELOW);
            GroundItem item = new GroundItem(items.random(), spot[0], spot[1]);
            instance.addGroundItemNow(item);
            toRemove.add(item);
        }
        script = new ScriptMonster(px, py, () -> insideUpdate(zone, player));
        instance.addMonsterNow(script);
        SkillStats killing = new SkillStats();
        killing.minPhysical = KILL;
        killing.maxPhysical = KILL;
        effectsOf(zone).addProjectile(px, py, Math.atan2(inner.getFeetY() - py, inner.getFeetX() - px), killing);
        FrameCapture.note(String.format("set-up: %d grid monsters, 1 inner monster below the player, %d set-up items,"
                + " 1 script monster (not drawn, counted as dead), %d of the zone's monsters set aside, every test"
                + " monster drops 1 item when killed; monsters %d, items %d", ring.size(), toRemove.size(),
                setAside.size(), instance.getMonsters().size(), instance.getGroundItems().size()));
    }

    // Where the grid monsters stand, from the player: 6 columns, every other one half a
    // row lower, so the item labels of two neighbours are never on the same line; cells
    // that would put a label on the HUD, a globe or the zone's name are left out.
    private java.util.List<double[]> cells() {
        java.util.List<double[]> cells = new java.util.ArrayList<>();
        for (int column = 0; column < GRID_COLUMNS.length; column++) {
            boolean lower = column % 2 == 1;
            for (int row = 0; row < GRID_ROWS.length; row++) {
                double y = GRID_ROWS[row] + (lower ? HALF_ROW : 0);
                boolean last = row == GRID_ROWS.length - 1;
                boolean keep = last ? column == 2 || column == 3 || column == 4
                        : !(row == 0 && column == GRID_COLUMNS.length - 1);
                if (keep && cells.size() < RING) {
                    cells.add(new double[]{GRID_COLUMNS[column], y});
                }
            }
        }
        return cells;
    }

    // Moves the player to the floor tile with the most grid cells on sand, so the
    // monsters and items lie in the open, not squeezed against the cliff. Far from the
    // boss, so his life bar doesn't cover the top row.
    private void placeOnOpenSand(AreaInstance instance, Terrain terrain, Player player) {
        ZoneMap map = instance.getMap();
        java.awt.Point best = null;
        int bestCount = -1;
        for (java.awt.Point tile : map.getFloorTiles()) {
            double x = map.centerX(tile);
            double y = map.centerY(tile);
            boolean nearBoss = false;
            for (Monster monster : instance.getMonsters()) {
                nearBoss |= monster.isUnique() && Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y) < BOSS_AWAY;
            }
            if (nearBoss || !terrain.isSand(x, y) || !terrain.isSand(x, y + INNER_Y)) {
                continue;
            }
            int count = 0;
            for (double[] cell : cells()) {
                double cx = x + cell[0];
                double cy = y + cell[1];
                boolean sand = terrain.isSand(cx, cy) && terrain.isSand(cx, cy + ITEM_BELOW)
                        && terrain.isSand(cx, cy + DROPPED_BELOW);
                // The killing projectile's way, which ends at a wall.
                for (double back = 0; back <= KILL_LEAD && sand; back += 13) {
                    sand = terrain.isSand(cx - back, cy);
                }
                count += sand ? 1 : 0;
            }
            if (count > bestCount) {
                bestCount = count;
                best = tile;
            }
        }
        player.placeAt(map.centerX(best), map.centerY(best));
        FrameCapture.note("set-up: player moved to open sand at " + Math.round(player.getFeetX()) + ","
                + Math.round(player.getFeetY()) + ", grid cells on sand " + bestCount + " of " + RING);
    }

    // The farthest point on sand from (x, y) toward (x + dx, y + dy), so a monster or
    // an item stands on the beach.
    private double[] sandToward(Terrain terrain, double x, double y, double dx, double dy) {
        for (double share = 1; share > 0.1; share -= 0.05) {
            double sx = x + dx * share;
            double sy = y + dy * share;
            if (terrain.isSand(sx, sy)) {
                return new double[]{sx, sy};
            }
        }
        return new double[]{x + dx * 0.1, y + dy * 0.1};
    }

    // Engine.ChangeList on its own, then SkillEffects with a hit that fires a new projectile.
    private void unitScript(AreaInstance instance, Player player) {
        java.util.List<String> plain = new java.util.ArrayList<>(java.util.List.of("a", "b"));
        boolean plainThrew = false;
        try {
            for (String s : plain) {
                if (s.equals("a")) {
                    plain.add("x");
                }
            }
        } catch (java.util.ConcurrentModificationException e) {
            plainThrew = true;
        }
        check("plain ArrayList: add during for-each throws ConcurrentModificationException", true, plainThrew);

        Engine.ChangeList<String> list = new Engine.ChangeList<>();
        list.addNow("a");
        list.addNow("b");
        list.addNow("c");
        int visited = 0;
        boolean threw = false;
        try {
            for (String s : list.items()) {
                visited++;
                if (s.equals("a")) {
                    list.add("d");
                }
            }
        } catch (RuntimeException e) {
            threw = true;
        }
        check("add during iteration throws", false, threw);
        check("items visited in that pass (new one not visited)", 3, visited);
        check("new item in items() before apply()", false, list.items().contains("d"));
        check("size before apply()", 3, list.size());
        list.apply();
        check("size after apply()", 4, list.size());

        threw = false;
        boolean stillThere = false;
        try {
            for (String s : list.items()) {
                if (s.equals("b")) {
                    list.remove("b");
                    stillThere = list.items().contains("b");
                }
            }
        } catch (RuntimeException e) {
            threw = true;
        }
        check("remove during iteration throws", false, threw);
        check("removed item still in items() until apply()", true, stillThere);
        list.apply();
        check("size after apply() of the remove", 3, list.size());
        check("removed item gone after apply()", false, list.items().contains("b"));

        list.add("x");
        list.add("y");
        list.add("z");
        list.apply();
        check("order of adds kept", "[a, c, d, x, y, z]", list.items().toString());

        list.add("w");
        list.remove("w");
        list.apply();
        check("add then remove before apply(): list unchanged", "[a, c, d, x, y, z]", list.items().toString());

        threw = false;
        try {
            list.remove("unknown");
            list.apply();
        } catch (RuntimeException e) {
            threw = true;
        }
        check("remove of an unknown item ignored (no throw)", false, threw);
        check("remove of an unknown item ignored (size)", 6, list.size());

        boolean readOnly = false;
        try {
            list.items().add("v");
        } catch (UnsupportedOperationException e) {
            readOnly = true;
        }
        check("items() is read-only", true, readOnly);

        // A projectile fired from inside a hit (a split): counted only after the update.
        SkillEffects effects = new SkillEffects();
        ZoneMap map = instance.getMap();
        double x = instance.getPlayerX();
        double y = instance.getPlayerY();
        Monster target = new Monster(x + 20, y, 1);
        effects.addProjectile(x, y, 0, new SkillStats());
        effects.applyChanges();
        int[] during = {-1};
        effects.update(java.util.List.of(target), player, map, (monster, damage) -> {
            effects.addProjectile(monster.getFeetX(), monster.getFeetY(), Math.PI / 2, new SkillStats());
            during[0] = effects.countProjectiles();
        }, damage -> { });
        check("projectiles during the update (the one that hit, ending)", 1, during[0]);
        effects.applyChanges();
        check("projectiles after the update (hit one gone, split one in)", 1, effects.countProjectiles());
        effects.update(java.util.List.of(), player, map, (monster, damage) -> { }, damage -> { });
        effects.applyChanges();
        check("split projectile flies the next update (still 1)", 1, effects.countProjectiles());
    }

    private void check(String what, Object expected, Object got) {
        boolean same = expected.equals(got);
        allPassed &= same;
        FrameCapture.note("check " + what + ": expected " + expected + ", got " + got + (same ? "" : "  <-- WRONG"));
    }
}
