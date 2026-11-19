---
id: 005-safe-actor-changes
title: Monsters, projectiles and ground items are added and removed safely during an update
todo_item: A01 Safe add and remove of actors during the update loop
reference: 005-safe-actor-changes.md
scenarios: safe_changes
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Today the zone's lists (`AreaInstance.monsters`, `AreaInstance.groundItems`,
`SkillEffects.projectiles`) are plain `ArrayList`s that are changed wherever the code
happens to be, some of it inside a loop over the same list (for example `SkillEffects.update`
calls the hit callback, which can drop an item or add a monster, while it walks the
projectiles and the monsters). Add one safe way to add and remove things while an update is
running, so later features (monsters that summon, projectiles that split, loot drops on
death, totems) cannot throw `ConcurrentModificationException`. **Nothing visible changes.**

# Scope
1. **Deferred changes.** A small reusable helper (new class, `src/Engine` if it has no game
   dependency, else `src/Exile`), for example `ChangeList<T>`: `add(T)` and `remove(T)` called
   during an update are only recorded; `apply()` performs them in the order asked; `items()`
   gives a read-only view of the live list; `size()`. Adding and removing the same item
   before `apply()` leaves it out. Removing something that is not in the list is ignored.
2. **Use it** for the three lists above: monsters and ground items in `AreaInstance`,
   projectiles in `SkillEffects`. Callers that add or remove during the frame go through
   `add` / `remove`. `ZoneScene.update` calls `apply()` for all three once, at the end of the
   update. Code outside an update (building a zone, a capture scenario at set-up time) may
   still use an immediate add; give it an explicit method name (for example `addNow`).
3. The hit callback and `updatePickUp` (which removes the picked item) are changed to use the
   deferred calls.
4. Existing behaviour is kept: monsters and projectiles still act, drop items and vanish at
   the same updates as before. A change asked during update N is visible from update N+1.

# Out of scope
- Removing corpses after a delay, an object pool, thread safety across threads, flashes
  (`SkillEffects.flashes`, they are only touched inside `update`), decorations and the draw
  queue, and any new gameplay.

# Acceptance criteria
- **AC1** `safe_changes` notes log a unit script with `check <what>: expected <x>, got <y>`
  lines, all equal: add during iteration of the same list does not throw and the new item is
  not visited in that pass; `remove` during iteration does not throw and the item is still
  in `items()` until `apply()`; after `apply()` the size is right; order of adds is kept;
  add then remove of one item before `apply()` leaves the list unchanged; removing an unknown
  item is ignored.
- **AC2** `safe_changes` notes log the stress test: inside single updates, for 600 updates,
  the scenario kills 20 monsters (each kill drops a ground item through the real damage
  path), spawns 20 projectiles and 20 ground items; the line `exceptions = 0` is logged,
  with the counts of monsters, projectiles and ground items before and after
  (`before monsters=.. projectiles=.. items=..` / `after ...`) and the counts are what the
  calls should give (the summary shows the arithmetic).
- **AC3** The notes show that the changes are applied at the end of the update: a projectile
  or ground item added from inside a hit callback appears in the count only in the next
  update (`size during update = N`, `size after update = N+1`).
- **AC4** `safe_changes.png`, taken at the end of the stress test, shows the zone drawn
  normally (HUD, player, the ground items lying on the sand with their labels) and no
  frame with missing monsters; the capture logs show no new exceptions and the older
  scenarios (`zone_start`, `monster_packs`, `cooldown_in_game`) still run.
- **AC5** A reviewer greps the diff: no `getMonsters().add(`, `getGroundItems().add(` or
  `.remove(` on these three lists is left inside an update path outside the helper's `apply`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `safe_changes`: at the first update of the zone run the unit script of AC1 with the helper,
  then place 20 normal monsters in a ring around the player (set-up time, immediate add is
  allowed); on each of the next updates up to 600, in one update kill a monster through the
  same call the game uses for damage (so its loot drop runs), fire one projectile and drop
  one ground item through the deferred calls, and also ask for a remove of a ground item
  already on the ground. Count thrown exceptions in a try/catch around the game update
  (or read the capture log) and write `exceptions = <n>`. Log the counts before and after,
  the AC3 sizes once, shoot `safe_changes` at update 600, stop.

# Allowed differences
- Names of the helper and of its methods may differ if the same behaviour can be read from
  the notes.
- Dead monsters stay in the list as corpses, as today; the "20 kills" check counts them as
  dead, not removed.
- Counts may differ by projectiles that already ended (hit or range) when logged, if the
  summary says so.
