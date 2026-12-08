---
id: 115-invisible-walls
title: Show a wall or let the player walk wherever the ground blocks walking without showing why
todo_item: QA09 Invisible walls: places that block walking but show no wall
completes_item: yes
reference: 115-invisible-walls.md
scenarios: invisible_walls_strand, invisible_walls_town, invisible_walls_spawn_bump
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Today some places stop the player but look walkable or only look like a dark shadow with
the ground still visible through it. The user's example: at the start of The Twilight Strand,
the wall on the right of the spawn is see-through, yet the player bumps into it as if it
were solid. Find every such place in the two built zones (The Twilight Strand and Lioneye's
Watch), and for each one either draw the game's own cliff / wall / object art over it, or
make it walkable where the real game lets the player walk. Afterwards every blocked place
shows a reason: a cliff or rock wall, a building or object, or deep water.

# Scope
1. **A blocked-cell audit** (a new function the scenarios call, in the code that owns the
   walkable grid; no change to how blocking is decided yet). It walks every 24 px cell
   of the zone's `PathFinder` grid (`PathFinder.CELL`), asks why the cell is blocked, and
   classifies each blocked cell by what is *drawn* there. Reasons a cell can be blocked, as
   the code stands: the terrain says "not sand" (`Terrain.isSand`, used by `Ground`), a solid
   object's footprint covers it (`ZoneObjects.isBlocked`), the map's tile grid says rock
   (`ZoneMap.isWalkable`), or it is outside the map. Classes:
   - `cliff`: the terrain picture's rock, painted as rock with its cliff look (spec 039);
   - `water`: deep water painted as deep water (shallow water is walkable in PoE 1);
   - `object`: inside the footprint of a solid object whose sprite is drawn there (log the
     object's name);
   - `border`: outside the playable area but with a cliff, wall or black edge drawn;
   - `unexplained`: none of the above, i.e. blocked while the ground drawn there is sand,
     shallow water, or only a darkened ground. **These are the invisible walls.**
2. **Fix each `unexplained` place** one of two ways, whichever the real game does there
   (frames of the real spot, reference file):
   - draw the game's own art over it: rock, cliff, wall, building, ship timber, palisade,
     taken from the game's models/textures through the pipeline in GAME_DATA.md
     (`export_doodads.py`, `make_doodad_sprites.py`, as for `barrel1old`) or from the
     terrain painter's cliff shading; a drawn placeholder shape does not count;
   - or make the cells walkable (fix the map tile, the terrain picture, the object
     footprint, or the walk test), when the real game's player can walk there.
   The user's example (the wall right of the Strand's spawn) must be one of the places
   found and fixed.
3. **Both zones.** Audit and fix The Twilight Strand and Lioneye's Watch. (`test_room` is a
   test map and is not audited.) Spots the audit finds are grouped into places: cells that
   touch (8-neighbourhood) form one place; each place gets a number, its centre in world
   pixels, its size in cells and the cause.
4. **Not a rule change.** The player must still not walk through real cliffs, objects
   and deep water: the number of blocked cells may only go down where a place was made
   walkable, and every reachable place (spawn, the Exile, the Large Chest, Hillock's
   ground, the gate, the town's NPCs and exits) must stay reachable.

# Out of scope
- Other zones (no map yet), monsters, the HUD, panels, effects.
- Making the cliffs prettier in general (spec 039 and 077 did that); only blocked places
  with no visible reason are in scope.
- Invisible walls made by monsters or creatures.
- Changing the zones' overall shape or adding decorations that the real zone doesn't have.

# Acceptance criteria
- **AC1** `notes.txt` of `invisible_walls_strand` and `invisible_walls_town` log the
  audit: the zone, the grid size (columns × rows of 24 px cells), the number of blocked
  cells, and the number in each class (`cliff`, `water`, `object`, `border`, `unexplained`),
  printed **before** the fixes are applied (the scenario can run the audit with the old
  data by a test switch `-Dexile.invisibleWalls=true`, set and cleared by the scenario
  only, as spec 039 did with `exile.flatCliffs`; the switch restores the pre-fix map,
  footprints and walk test) and **after**.
- **AC2** After the fixes, `unexplained` = 0 in both zones. Before the fixes,
  `unexplained` ≥ 1 in The Twilight Strand (the spawn's right-hand wall is in it, AC4);
  if the audit finds 0 there, the audit is wrong and the attempt fails.
- **AC3** `notes.txt` lists every place found (before-fix audit): number, zone, centre
  (x, y), size in cells, cause (one of: map tile says rock but terrain says sand; terrain
  not sand but painted as sand; object footprint without a drawn sprite; object footprint
  larger than its sprite; outside the map with no edge drawn; other, described), and what
  was done: `art: <file>` (the game art drawn there), or `walkable` with the changed
  file, or `not fixable: <reason>` (allowed only with a reason; at most 2 such places and
  they must be cells that stay blocked but are then drawn as a dark rock edge).
- **AC4** `invisible_walls_spawn_bump` puts the player at the Strand's spawn, then
  presses a move command to the point 300 px to the right of the spawn (the user's
  example; if that point is off the map, use the nearest point right of the spawn that was
  `unexplained` in the before audit). It logs: the point, the position where the player
  stopped, the class of the cell that stopped them, and the blocking cause. After the
  fixes the class is `cliff`, `object` or `water`, or the player did not stop (walkable).
  The shot `invisible_walls_spawn_bump.png` shows the player at the stop point and the
  wall in front of them drawn as cliff, rock or object, not as plain sand or
  a dark film over sand.
- **AC5** The "see-through" test, as a number: for every place fixed by art, the
  scenario logs the average drawn colour of the place's cells (the frame pixels at the
  cell centres) next to the average drawn colour of 200 sampled walkable sand cells of
  the zone (all channels 0–255). The two averages differ by at least 25 in at least one
  channel and the place is not lighter than the sand in all channels at once (a wall is not
  a bright patch). For places made walkable this AC doesn't apply (log "walkable").
- **AC6** For each place found (up to 8 shots; the rest are listed in the notes), a
  screenshot `invisible_walls_<zone>_<n>.png` of the place before the fix (switch on) and
  `…_<n>_fixed.png` after, camera centred on the place, no panel open, the same size
  1920×1080. At least the Strand's spawn wall has both.
- **AC7** Reachability: after the fixes, `notes.txt` logs the `PathFinder` result (found /
  not found) from the spawn to each of: the Dying Exile, the Large Chest, Hillock's
  place, the Strand's gate (Strand); from the town's entrance to each NPC, the stash, the
  waypoint and both exits (town). All found. Also logs the blocked-cell total before and
  after; after ≤ before + (number of cells that were art-covered and were walkable
  before: 0 is expected, so after ≤ before + 5).
- **AC8** Reference check: for the user's example spot and for each other place found
  (up to 5), `notes.txt` names the real picture or video frame used (video id and time, or
  `C:\Projects\poe-extract\doorway_twilightstrand_to_town.png` / `lioneyes_watch.png`)
  and says in one line whether the real game shows a wall there, or the player walks there.
  A place with no real picture found is marked **unverified** and, by default, is
  covered with the nearest kind of wall art that the zone already uses.
- **AC9** Earlier scenarios still run without an exception: `zone_start`, `ground_walk`,
  `large_chest_open`, `barrel_break`, `exile_no_weapon`, `zone_exit_gate`,
  `strand_town_round_trip`, `strand_look_start`, `first_run_strand` and `first_run_town`.
- **AC10** Speed: in a 300-update walk along the beach the average frame time stays under
  16.7 ms and no frame goes over 50 ms; the audit itself (one call per zone) finishes in
  under 2000 ms. Added wall art must not make ground painting slower than that
  limit.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `invisible_walls_strand`: load The Twilight Strand, run the audit with the switch on
  (before) and off (after), log AC1 / AC3 / AC5 / AC7 values, then for each place found
  shoot the before and after shots (AC6), the camera centred on the place's centre.
  Ends with the 300-update walk and its frame times (AC10).
- `invisible_walls_town`: the same in Lioneye's Watch, entered from the Strand's gate.
- `invisible_walls_spawn_bump`: AC4, with the before and after shots side by side in one
  PNG (`…_compare.png`, before left, after right).

# Allowed differences
- Where no real picture of a spot exists, the wall art may be the zone's own cliff or wall
  piece (marked **unverified** in the notes).
- A wall's exact outline may differ from the real zone's; only "blocked places show a
  reason, walkable places aren't blocked" is judged.
- The audit's classes follow this build's drawing; the real game's tile shapes may differ.
- Video compression and the project's fixed camera and lighting may move colours by a few
  points (AC5 allows 25).
