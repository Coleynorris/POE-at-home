---
id: 035-lioneyes-watch-map
title: Build Lioneye's Watch from the captured overlay, with no fighting in town
todo_item: Z01-MAP Build Lioneye's Watch
reference: 035-lioneyes-watch-map.md
scenarios: town_map_overview, town_arrival, town_rules
min_fidelity: 5
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Lioneye's Watch gets its own map, made from the user's overlay screenshot
`C:\Projects\poe-extract\captures\1_1_town\overlay_1.png` (2560x1440), in place of the plain
`test_room` map. It is the town of the game: a small camp on an island, no monsters, skills and damage
off, life, mana and flasks full on entry, never reset. The exit to The Coast is placed where the overlay
marks it. The map is the work here; the NPCs, the stash and the waypoint panel come in later items
(Z01-NPC, D10, D08).

# Scope
1. **Make the map.** Run `C:\Projects\poe-extract\scripts\overlay_to_map.py` on the screenshot (it prints
   its usage without arguments: `--crop`, `--seed`, `--spawn`, scale and tile options). Look at the
   picture first: the town is the small island in the middle of the overlay (about x 750-1300, y 300-620
   in the 2000-wide view; multiply by 1.28 for real pixels). The thin light line is the walkable outline
   the game drew. The labels "Nessa", "Bestel", "Tarkleigh", the yellow "!" marks, the waypoint symbol
   (near x 1065, y 485) and the orange marks are on it. Crop to the island, seed the fill inside the line,
   then fix by hand what the script gets wrong. The screen texts and HUD of the screenshot (quest text at
   the top right, the bars at the bottom) must not leak into the map. Use the scales of The Twilight
   Strand's properties (`terrainScaleX=8.0`, `terrainScaleY=11.3`, `tileSize=32`, D16) unless the town
   then comes out under 60 or over 200 tiles across; if so, change them and say why.
2. **Files.** `resources/maps/lioneyes_watch.map` and `.properties` (same keys as
   `twilight_strand.properties`: size, `groundSet`, `objectSet`, `ambient`, `exits`, entrances), the
   terrain picture if the script makes one, and an `.objects` file only if you place decorations (optional;
   if skipped, say so). `groundSet=beach` is fine. In `resources/areas/act1.areas` set `map=lioneyes_watch`
   for `1_1_town` and update the comment above it. `test_room.map` stays in the repo.
3. **Exits.** Two `E` clusters:
   - to The Coast (`1_1_2`): where the overlay marks the way out towards the Coast; it has no map yet, so
     the hover label reads "The Coast (not built yet)" and a click shows "(not built yet)", as the test
     map's right exit does today (spec 026);
   - to The Twilight Strand (`1_1_1`): marked no-return, as in the test map. Put it at the end of the island
     where the player arrives, with `entrance.1_1_1=` at the arrival point (feet on walkable ground,
     looking into the town).
4. **Marks for later items.** In `.properties`, as plain keys the later items will read (names are yours):
   `waypoint=<x>,<y>` (world pixels, from the overlay's waypoint symbol), `stash=<x>,<y>`, and
   `npc.nessa=`, `npc.tarkleigh=`, `npc.bestel=` from the overlay's labels and "!" marks. Nothing is drawn
   at those places and no NPC is created (Z01-NPC does that). The loader must read the file without error.
5. **Town rules.** In an area where `AreaDefinition.isTown()` is true:
   - no monsters or packs are made (`AreaInstance` already skips them; keep it);
   - on entering, life, mana and all flask charges are set to full (W:Town, B08);
   - using a skill (skill bar keys, mouse buttons bound to skills) is refused: nothing is cast, no mana is
     used, no projectile or effect appears; walking, the panels and the talk windows work as always;
   - the instance never expires (D13; already so, log it).
   A second visit refills again.
6. **Quest flag.** Arriving from the Strand sets `Visited-1_town` (`ZoneScene` already does; log it).
7. **Music.** The town's music is `Act1_Encampment` (T:music r5); sound is not built (S02), so only log the
   id with the area.
8. **Minimap.** The town's explored map shows on the existing minimap without errors.
9. **Scenarios** `town_map_overview`, `town_arrival`, `town_rules` in `src/Exile/CaptureScenarios.java`.

# Out of scope
- The NPCs standing in town and being clickable (Z01-NPC), the stash chest (D10), the waypoint and world
  panel (D08), shops, portals, a noticeboard, ambient life, playing music, town lighting.
- The Coast's map; the "A Fate Foretold" quest text in the screenshot corner.
- Detailed decoration: a few placed objects are enough, or none. The layout is what is judged.

# Acceptance criteria
- **AC1** `town_map_overview.png`: the whole town map (zoomed out, or the walkable grid beside the terrain
  picture) shows an island-like camp, long from lower left to upper right as in the overlay, with a walkable
  inner area and a rock/water border; it is not a rectangle like the test room. The shape is recognisably
  that of the overlay (a long diagonal body, a wider part at the upper right, a tongue of land towards the
  lower left).
- **AC2** `notes.txt` logs the map size in tiles (60 to 200 wide, 40 to 200 high), the walkable share (20 %
  to 70 %), `connected = true` (every walkable tile of the main body is reachable from the spawn; stray
  pockets under 2 % of the walkable tiles are allowed and counted), and the positions of the spawn, both
  exits, `waypoint`, `stash` and the three NPC marks, each inside the map and `walkable = true` (or moved
  to the nearest open ground, with the distance logged).
- **AC3** The marks keep the overlay's relations, logged as `true/false`, all `true`: the Coast exit lies at
  the end of the island away from the Strand entrance; Nessa's and Bestel's marks are within 400 px of each
  other; Tarkleigh's mark is nearer the Coast exit than Nessa's and Bestel's are; the waypoint lies between
  the Strand entrance and Tarkleigh's mark. (Read from the labels in the screenshot; the order is
  **unverified**.)
- **AC4** `town_arrival.png` (from `1_1_1` through the exit): the player stands on the arrival point, the
  camera on him, the HUD intact, no black hole in the ground. `notes.txt` logs area id `1_1_town`, name
  "Lioneye's Watch", level 13, feet position, `walkable = true`, `Visited-1_town = true`, `monsters = 0`,
  `music = Act1_Encampment`.
- **AC5** Refill: `town_rules` lowers life, mana and every flask's charges (logs the values), enters the
  town and logs them again: all at their maximum. After leaving and returning (`same instance = true`) with
  them lowered again, they are full again.
- **AC6** `town_rules.png` and `notes.txt`: with a skill gem on the bar, pressing its key and clicking with
  it bound to a mouse button log `skill use in town = refused`, mana unchanged, no effect or projectile added.
  The same actions in The Twilight Strand log `skill use in strand = allowed` with mana lower. A click on
  open ground in town still moves the player (`moved = true`).
- **AC7** Exits: hovering the Coast exit logs the label "The Coast (not built yet)"; a click on it shows
  "(not built yet)" and the area stays `1_1_town`. A click on the Strand exit shows "You cannot go back
  there" and the area stays (`no return = true`).
- **AC8** Speed: the average frame time over 300 updates while walking across the town stays under 16.7 ms
  and no frame is over 50 ms; loading the town map causes no single game-thread frame over 100 ms (logged).
- **AC9** Earlier scenarios (at least `zone_exit_travel`, `zone_exit_hover`, `minimap_explored`, `npc_menu`
  and an inventory one) still end without an exception. If `zone_exit_travel` needs its expectations
  changed for the new arrival point, say what changed.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `town_map_overview`: load Lioneye's Watch, shoot the whole map zoomed out (or a debug picture of the
  walkable grid beside the terrain), log the size, walkable share, connectedness, the marks and their
  relations (AC2, AC3); stop.
- `town_arrival`: start in the Strand with Hillock dead (as `zone_exit_travel`), click the exit, wait for
  the town, shoot the arrival, walk about 600 px towards the Coast exit and shoot again; log the AC4 values
  and the frame-time statistics of the walk; stop.
- `town_rules`: in the Strand lower life, mana and flasks, travel to the town, log the full values and the
  cast attempts, and the same cast in the Strand (AC6); leave and return (AC5); hover and click both exits
  (AC7); shoot `town_rules.png` at the end of the cast test; stop.

# Allowed differences
- The layout is traced from one screenshot, so edges, small bays and cliffs may differ from the game by a
  few tiles. The town's real buildings, banners, fires and props are not reproduced (decoration is
  optional) and the lighting is the project's.
- Scale follows the project's diagonal mapping (D16), not PoE's camera.
- Exit labels and closed-exit lines follow spec 026.
- The marks' exact positions may be nudged to open ground.
