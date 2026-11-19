---
id: 006-free-zone-resources
title: A zone's sprite sheets and ground pictures are freed when its instance leaves the cache
todo_item: A02 Free a zone's sprite sheets and ground pieces when its instance leaves the cache
reference: 006-free-zone-resources.md
scenarios: free_zone_resources
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Today everything a zone loads stays in memory for the whole run: `ActorSprite.SHEETS` (the
Drowned's and Hillock's sprite sheets, plain and ambient-tinted), and the per-map static
caches `Terrain.LOADED` (with its painted 256 px pieces), `ZoneObjects.LOADED` (decoration
pictures), `PathFinder.LOADED` and `ZoneMap.LOADED`. With 16 Act 1 zones and an instance cache
that keeps only 5 areas (D13), memory would grow with every zone ever visited. When
`InstanceCache` drops an instance (expired after 10 minutes, or pushed out as the oldest of
more than 5), the resources only that zone used must be released. **Nothing visible changes.**

# Scope
1. **Know who uses what.** Resources that belong to a zone (sprite sheets of the monsters
   and the boss placed in it, its terrain, decorations, path finder, map) are counted by
   the instances that use them. A resource used by two cached instances is kept until the
   last of them is dropped. Sheets of the player, the HUD, the ground items and any area
   still in the cache are never released. Choose the simplest design (for example a
   reference count per key, or each instance listing its keys and a release step that checks
   the others); the sheets and caches above are the minimum.
2. **Release on drop.** `InstanceCache` releases an instance's resources when it removes it
   (in `removeExpired` and `removeOldest`). The area the player is standing in is never
   dropped (already so). Towns never reset, so they are never released.
3. **Loading again still works.** Entering a dropped area builds a fresh instance and loads
   what it needs again, with no exception and the same look.
4. **Counters for the test.** Expose read-only counts: loaded sprite sheets (plain and
   tinted), and loaded entries of the four per-map caches, plus a way to read used heap
   after `System.gc()`.

# Out of scope
- Painting pieces off the game thread (A03), changing `Terrain.MAX_PIECES`, freeing
  resources of the HUD or the inventory, unloading when the window closes, and changing the
  cache rules themselves (5 areas, 10 minutes).

# Acceptance criteria
- **AC1** `notes.txt` logs `loaded counts` for three moments, each on one line:
  `before` (player's sheets loaded, no zone built), `inside` (the Twilight Strand built and
  drawn for at least 60 updates) and `after` (instance dropped). Each line gives sheets,
  terrain, objects, pathfinders and maps counts. `inside` has more than `before` in
  sheets and in all four per-map counts; `after` equals `before` in every count.
- **AC2** `notes.txt` logs used heap after `System.gc()` for the same three moments
  (`before heap MB`, `inside heap MB`, `after heap MB`). `after` is within 5 % of
  `before`, and `inside` is higher than `before` (so the test could see a leak).
- **AC3** The drop is done by the cache's own rules with a fake clock: one run drops the
  instance by expiry (clock moved 10 minutes after `leave`), a second run by overflow
  (the cache pushed past 5 areas with six areas, the oldest dropped; the extra areas may be
  copies of the Strand's definition under other ids). Both log `dropped = true` and the
  counts after.
- **AC4** A resource used by two instances is kept: with two cached instances that share
  the Strand's map (two ids, same map file), dropping one logs counts unchanged from
  `inside`; dropping the second brings them back to `before`.
- **AC5** The player and the zone the player is in are untouched: after the drop the
  Marauder's sheets are still loaded (their count is part of `before`), and a line
  `player zone untouched = true` shows the current instance kept its sheets.
- **AC6** Re-entering the dropped area logs `reload ok = true`: no exception, a new instance
  (`same instance = false`), and the counts equal `inside` again.
- **AC7** `free_zone_resources.png`, taken after the re-entry, shows the Strand drawn as in
  `zone_start.png` (ground, decorations, a monster with its sprite, HUD). The older
  scenarios (`zone_start`, `monster_packs`, `safe_changes`) still run with no new exception,
  and the average frame time of `zone_start` is not more than 1 ms worse than before.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `free_zone_resources`: use an `InstanceCache` with a fake clock (as in the D13 test) so
  that time can be moved by hand. Log `before`; enter the Strand and let it run 60 updates;
  log `inside`; leave and move the clock 10 minutes; make the cache drop the instance
  (any `enter` call does it); log `after` and `dropped`. Then repeat with the overflow
  case (AC3), then the shared-map case (AC4), then enter the Strand again (AC6), wait 30
  updates, shoot `free_zone_resources`, log `reload ok`, stop. Heap is read after
  `System.gc()` and a short wait; if the garbage collector runs late, the scenario may
  repeat the read up to 5 times and log the lowest value.

# Allowed differences
- Names of the counters and the way instances declare what they use may differ if the
  same numbers can be read from the notes.
- Heap numbers are approximate; 5 % is the limit, and the summary says how the number was
  taken. A pure count check (AC1) may be the main proof if heap is noisy, but the heap
  lines must still be logged.
- Pieces of the ground that the player had painted may simply be dropped with their
  `Terrain`; no per-piece release is required.
