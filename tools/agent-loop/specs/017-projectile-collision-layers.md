---
id: 017-projectile-collision-layers
title: Projectiles fly over water, stop at cliffs and walls, hit the first enemy, and pass through allies
todo_item: A04 Collision layers: walls, creatures, projectiles
reference: 017-projectile-collision-layers.md
scenarios: projectile_over_water, projectile_cliff, projectile_allies
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
First slice of the TODO item A04: give projectiles their own collision rules. Today
`SkillEffects.update` ends a projectile as soon as `Terrain.isSand` is false, so a Fireball dies over
shallow water exactly as over a cliff, and it only ever tests monsters. After this slice a projectile
crosses water and low ground, stops at rock, cliff and the map edge, hits the first enemy on its path
(not the nearest one in the list), and never hits the player or other friendly creatures. The creature
vs creature layer ("creatures block each other") is left for a later slice.

# Scope
1. **A rule table.** A small class (for example `CollisionRules`) with three layers `TERRAIN`,
   `CREATURE`, `PROJECTILE` and a pure function `blocks(layer, tileOrKind)` / a table, so the rules are
   data, not scattered `if`s. Rules for this slice:
   - a projectile is stopped by `ZoneMap.ROCK` (rock, cliff) and by anything outside the map;
   - a projectile is NOT stopped by `FLOOR`, `SPAWN`, `EXIT` or `WATER` tiles;
   - a projectile is stopped by a hostile creature it touches, never by a friendly one;
   - walking rules (what blocks a creature) are unchanged.
2. **Terrain test by map tile.** `SkillEffects.update` asks the zone map (`ZoneMap.tileAt`, the tile
   grid) through the rule table instead of `Terrain.isSand`. It must be passed the `ZoneMap` (or a
   `Predicate<double[]>` built from it) by `ZoneScene`. Terrain stops are logged by a counter
   (`stoppedByTerrain`) the scenarios can read.
3. **Fast projectiles don't tunnel.** The projectile moves 13 px per update; with 32 px tiles it cannot
   skip a wall tile, but the step is tested at the end point and the middle point (6.5 px) so a thin
   wall corner is not skipped. (Keep it simple; no swept-circle maths.)
4. **First enemy on the path.** If two living monsters are inside `PROJECTILE_HIT` in the same update,
   the one nearest to the projectile's previous position along its direction is hit, not the first in the
   list. Only one monster is hit; the projectile is gone.
5. **Allies.** Projectiles fired by the player skip the player. The `Projectile` record gets an owner
   side (`PLAYER` or `MONSTER`); the update hits monsters for `PLAYER` shots and the player for
   `MONSTER` shots (no monster fires yet: the player-hit path only has to exist and be callable from a
   scenario through `addProjectileNow`). A `MONSTER` projectile skips other monsters.
6. Effects still apply at the end of the update with `ChangeList` (A01): ending a projectile inside the
   loop must not throw.

# Out of scope
- Creature vs creature blocking, push-out, pathfinding around monsters.
- Projectile art, speed and range changes, pierce / chain / fork, projectile arcs.
- Monster projectiles that actually come out of a monster (Sand Spitter is item C02).
- Low debris and doodads as obstacles (no object has a collision shape yet).

# Acceptance criteria
- **AC1** `notes.txt` prints the rule table: one line per (layer, tile kind) for `FLOOR`, `WATER`,
  `ROCK`, `EXIT`, outside the map, with `blocks = true/false`. Projectile row: FLOOR false, WATER false,
  EXIT false, ROCK true, outside true.
- **AC2** `projectile_over_water`: the scenario finds, on the Twilight Strand map, a horizontal run of at
  least 4 `WATER` tiles with floor on both sides (read from `ZoneMap`, no hard-coded coordinate), puts the
  player on the floor before it and a Drowned (15 px of margin, not dead) 200 px behind the water, and
  fires a Fireball (the real `SkillEffects.addProjectileNow` with the Fireball's `SkillStats`) along the
  run. Logged: tiles crossed that were water (>= 4), `stoppedByTerrain = 0`, `hit = true`, the monster's
  life before and after (after < before).
- **AC3** `projectile_cliff`: the scenario finds a run of floor, then at least 2 `ROCK` tiles, then floor
  again, with a Drowned beyond the rock; the Fireball goes along it. Logged: `stoppedByTerrain = 1`,
  `hit = false`, the monster's life unchanged, the position where the projectile ended (inside the first
  rock tile, within 14 px of its edge) and `countProjectiles = 0` right after.
- **AC4** `projectile_allies`: (a) the player fires through its own position, from 100 px behind it to
  100 px in front (a projectile of side `PLAYER` placed behind the player): `player hit = false`, the
  projectile still flying 10 updates later; (b) a `MONSTER` projectile fired at the player from 200 px
  away: `player hit = true`, player life reduced by the logged damage; (c) a `MONSTER` projectile whose
  path crosses another living monster before the player: `monster hit = false`, player hit afterwards;
  (d) two Drowned 20 px apart on the projectile's line, the farther one first in the monster list: the
  nearer one is hit (`first hit = nearer`), the other's life is unchanged.
- **AC5** One screenshot per scenario: `projectile_over_water.png` (the Fireball in the air above the
  water strip, player and Drowned visible), `projectile_cliff.png` (the Fireball just before the rock, or
  the first frame after it vanished, the Drowned unhurt behind it), `projectile_allies.png` (player with a
  projectile passing its position, no damage number on the player). The log line next to each shot names
  the case.
- **AC6** Speed: while `projectile_over_water` runs (300 updates with a projectile in the air) the average
  frame time stays under 16.7 ms and no frame goes over 50 ms.
- **AC7** Earlier scenarios (`target_*`, `monster_packs`, `safe_changes`, Hillock, death, flask, buff and
  `combat_*` scenarios) still end without an exception; `safe_changes` still logs its counts and
  "exceptions = 0".

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `projectile_over_water`: wait for the zone, find the water run, place player and Drowned, fire,
  step update by update logging the projectile's tile kind each update until it ends, log AC2 and AC6,
  shoot when the projectile is over the water.
- `projectile_cliff`: same, with the rock run (AC3); shoot the update before the projectile ends.
- `projectile_allies`: log AC4 (a) to (d) one case after the other, shoot during (a).
- Log the AC1 table once, in the first of them.

# Allowed differences
- The projectile's look stays the placeholder glowing ball; no splash or impact effect.
- Tiles are 32 px squares, so a projectile ends at the tile edge, not on the smooth cliff outline of the
  terrain picture (up to about 14 px off).
- If the map has no run of 4 water tiles between floor, the scenario may lay the test line on the closest
  row of water it finds and log that it did; it must not edit the map file.
