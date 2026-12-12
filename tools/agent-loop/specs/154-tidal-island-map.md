---
id: 154-tidal-island-map
title: Build The Tidal Island from the captured overlay, with its door to The Coast and its packs
todo_item: Z03-MAP Build The Tidal Island
completes_item: yes
reference: 154-tidal-island-map.md
scenarios: tidal_map_overview, tidal_travel, tidal_map_icons, tidal_packs_on_map
---

# Goal
The Tidal Island (`1_1_2a`, T:worldareas r7, level 3, no waypoint, one door to The Coast) gets its own map, traced from
the user's overlay screenshot `C:\Projects\poe-extract\captures\1_1_2a\overlay_1.png`, in place of "not built yet".
The Coast's Tidal Island exit now leads there and back. The island has its one exit where the overlay draws its door,
its music, and the packs the project already makes for it (crabs and Drowned: `AreaPacks`). The minimap and the Tab map
show its door (G14). This spec covers everything TODO Z03-MAP asks, the same way spec 148 built The Coast.
Backlog lines this spec answers: spec 148 claude-data "The Mud Flats and Tidal Island exits stay '(not built yet)'"
(the Tidal Island half) and spec 148 claude-look "No screenshot shows the exit's own drawing ... A shot that frames the
exit would let a reviewer judge the default exit art" (AC4 frames the island's exit).

# Scope
1. **Make the map.** Read `C:\Projects\poe-extract\captures\ACT1_ZONES.md`, `captures\1_1_2a\doors.txt` and the
   reference's "Real pictures" first. Run `C:\Projects\poe-extract\scripts\overlay_to_map.py` on `overlay_1.png` (never
   the `_marked` copy). Its `--crop` takes the corners **X0 Y0 X1 Y1** (e.g. `760 110 1920 1060`, reference F10),
   `--seed` on open sand inside the outline (e.g. `1100 420`), `--spawn` near the door (e.g. `1035 300`). Use the
   Coast's scales (`tileSize=32`, 8.0 and 11.3, reference F9). Then fix by hand what the script gets wrong: the big
   island in the middle (reference: about x 1080-1500, y 390-897) and the small outlined rocks east of it are solid; the
   door's pocket at the top left and the neck under it are walkable. If the outline leaks (a gap under the door icon,
   or where the user's character glows on the island's west edge, about (1180, 597)), trace from a copy with a small
   patch over that spot, as `the_coast.properties` says spec 148 did, and say so in the properties' comment. Put the
   exit and `P` with `Exile.tools.MapDoorStamp` if the script's own are off.
2. **Files.** `resources/maps/tidal_island.map`, `tidal_island.properties` (the keys of `the_coast.properties` with a
   comment giving the crop, the seed and the overlay-pixel-to-tile formula), the terrain picture if the script makes
   one, and `tidal_island.objects`. In `resources/areas/act1.areas` set `map=tidal_island` on the `1_1_2a` line
   (nothing else on the line changes) and add a comment line above it, as the Coast's. In `resources/music.txt`
   un-comment the `1_1_2a` line (T:music r7 `Act1_TidalIsland`, reference F5), add a comment line above it as the
   Coast's, and add `music=Act1_TidalIsland` to the properties. Ground and light: `groundSet=beach`,
   `objectSet=poe/doodads/beach`, the Coast's `ambient`, `lightPool` and `objectShade.*` lines (the island's own
   `1_1_2a.env` is not extracted, reference F6).
3. **Exit and arrival.** One `E` cluster at the overlay's door (995, 244), `exits=1_1_2`, no `exitArt` (the default exit
   drawing of spec 075). `entrance.1_1_2=P`, with `P` on open ground in the door's pocket or just below it, off the `E`
   tiles, the body fitting, within 250 px of the exit's centre. No `waypoint=` line (T:worldareas r7 HasWaypoint false).
   The Coast's `entrance.1_1_2a=441,206` already exists (reference F3) and does not change.
4. **Decoration (D15).** Fill `tidal_island.objects` with the beach pieces as The Coast's was made (`place_doodads.py`,
   its usage prints without arguments, with the Strand's sprites, `.ddt` and rooms; `StrandLookPlacer` only if it applies
   to this map). No piece within 150 px of the exit's centre or the arrival point; none on the island's solid tiles.
5. **Old scenarios that relied on The Tidal Island having no map** (search `test/scenarios` for `"1_1_2a"`,
   `TIDAL_ISLAND` and `NOT_BUILT`): spec 148's `coast_exits_waypoint` runs `notBuiltSteps(TIDAL_ISLAND, null)`. That
   step now only hovers the Coast's Tidal Island exit and logs its label ("The Tidal Island", without "(not built
   yet)"), and does not click it (the travel is this spec's `tidal_travel`); the Mud Flats steps and everything after
   them stay as they are. Scenarios that build a `1_1_2a` instance on a map they pass themselves (specs 131, 136, 140)
   do not change. Say in the summary which scenarios and lines changed.
6. **Scenarios** in a new `test/scenarios/Spec154TidalIslandMap.java` with one `register` line in
   `ScenarioRegistry`, calling spec 148's helpers (marks, distances, map icons, pack logs) where they fit, copying no
   measuring code. A map-building tool scenario, if one is needed, is registered as a tool (BACKLOG 148 claude-code:
   "The coast_map_build tool scenario is registered next to the real scenarios"), not next to the four above.

# Out of scope
- Hailrake and the medicine chest (B11), the placed packs `1_1_2a-cannibalfire` [635] and `1_1_2a-bosspack` [636], the
  `Act1-Cannibal` pack [8] and the Tide Striders' `Act1-WaterElementalTidalCoast` [6] (M06, M08, B11).
- The island's look compared with the real game (sand colour, light, the island's grass and shrubs, the wreck and the
  whale skeleton): **no reference found** at play zoom (reference "Real pictures"). The layout is what is judged.
- Art for the island's door (`exitArt`), the island's own `.env` light, a waypoint (none in the game).
- The Mud Flats exit of The Coast stays "(not built yet)" (Z04-MAP).
- The quest box "A Dirty Job" and other text of the screenshot.

# Acceptance criteria
- **AC1** Map: `tidal_map_overview.png` shows the whole walkable grid (zoomed out, or the grid drawn beside a scaled
  copy of the overlay's crop) with the overlay's shape: one irregular body with a big closed hole (the island) in the
  middle, a small pocket with the exit at the top left opening down into the body, small holes (rocks) east of the
  island; not a rectangle. `notes.txt` logs: the crop and the overlay-pixel-to-tile formula used; columns **210 to
  370**, rows **240 to 420**, walkable share **15 % to 50 %**, `connected = true` (every walkable tile of the main body
  reachable from `P`; stray pockets under 2 % of the walkable tiles allowed and counted); the number of walkable tiles
  inside each of the screenshot's UI boxes of the reference (buff icons, area info box, quest box, HUD), each mapped
  through the crop: **0** for all four; and the four probes of the reference ("Probes"), each mapped to its tile:
  (1300, 530) and (1267, 797) `walkable = false`, (1100, 420) and (1560, 600) `walkable = true`, each with its 8
  neighbours the same.
- **AC2** Marks: `notes.txt` logs, in world pixels and tiles, `P`, the exit's centre with its target (`1_1_2`) and the
  arrival point `entrance.1_1_2`; all inside the map; the arrival `walkable = true`; the exit reachable from `P` over
  walkable tiles (`true`); the arrival within **250 px** of the exit's centre (distance logged); the door's tile from
  the overlay (995, 244) through the logged formula and the exit centre's distance from it: **at most 6 tiles**;
  `waypoint = none`.
- **AC3** Travel: `tidal_travel` gets to The Coast as spec 148's `coast_exits_waypoint` does, places the player next
  to the Coast's Tidal Island exit and clicks it, then waits for The Tidal Island: `notes.txt` logs area id `1_1_2a`,
  name "The Tidal Island", level **3** (T:worldareas r7), the loading picture name, the player's feet, `walkable =
  true`, the distance to the island's exit (**at most 250 px**), `music = Act1_TidalIsland`, and the HUD's info line,
  which reads "Monster level: 3". `tidal_arrival.png` shows the player on the island's ground with the HUD. The
  scenario then clicks the island's exit: the player arrives in `1_1_2` within **250 px** of the Coast's Tidal Island
  exit's centre on walkable ground (logged), then goes back through it: `same instance = true` (D4) and the monsters
  left count equal before and after (logged).
- **AC4** Exits: on The Coast, hovering the Tidal Island exit logs the label "The Tidal Island" and the line
  `not built = false` (BACKLOG 148 claude-data). On the island, with the player about 150 to 250 px below the exit and
  the mouse on it, `tidal_exit.png` shows the exit's own drawing (spec 075's default look) whole on screen, the hover
  label "The Coast" and the player; `notes.txt` logs the label, the exit's centre on screen and that it lies inside the
  1920 × 1080 screen (`true`).
- **AC5** Map icons (G14): with the tiles explored (the scenario places the player at each spot and lets 30 updates
  pass), `notes.txt` lists the marks each map drew (kind, tile, target): `tidal_minimap.png` (player at the arrival):
  the minimap marks hold `door 1_1_2`; `tidal_tabmap.png` (Tab open, player at the overlay's (1100, 420) mapped to the
  grid, reference "Tab map shot"): the Tab map marks hold `door 1_1_2`, and no `waypoint` mark on either map. Each door
  mark's tile is within **3 tiles** of the exit's centre tile (logged).
- **AC6** Packs on the map: `tidal_packs_on_map` builds **5** new Tidal Island instances on `tidal_island` (seeds
  logged) and logs for each pack: id, rarity, planned size, placed size, extra large crab (0 or 1). All pack ids are in
  {`Act1-CoastCrabs`, `Act1-ZombieDrowned`} (T:monsterpacks r2, r3); every planned size without the extra is within
  its pack's MinCount-MaxCount (rare-led: one more); placed members ≥ **90 %** of planned over the 5 instances; **0**
  monsters on a non-walkable tile (the island included). One normal Tidal Island Drowned's life is **33** and its level
  3 (reference "Sample life"). `tidal_play.png` shows the player on the island's map next to one pack, the pack's
  monsters standing on the sand.
- **AC7** Speed and decoration: in `tidal_travel`, 300 updates of walking from `P` down into the body and round the
  island's west side with the instance's packs present: average frame time under **16.7 ms**, no frame over **60 ms**
  (loading-screen frames not counted; logged). `notes.txt` logs the number of decoration pieces placed from
  `tidal_island.objects` (**at least 40**), the number within 150 px of the exit's centre or the arrival point (**0**)
  and the number on a non-walkable tile (**0**).

# Capture scenarios (new, in `test/scenarios/Spec154TidalIslandMap.java`)
- `tidal_map_overview` (new): load The Tidal Island's map, shoot `tidal_map_overview.png` (AC1), log AC1 and AC2; stop.
- `tidal_travel` (new): get to The Coast (as `coast_exits_waypoint`), hover the Coast's Tidal Island exit and log AC4's
  Coast line, click it, wait for The Tidal Island, shoot `tidal_arrival.png`, log AC3; the 300-update walk of AC7 with
  its frame times and the decoration counts; place the player below the exit, hover it, shoot `tidal_exit.png` (AC4);
  back to The Coast by the exit and to the island again (AC3's return); stop.
- `tidal_map_icons` (new): in The Tidal Island, explore the two spots of AC5 and shoot the two pictures; stop.
- `tidal_packs_on_map` (new): AC6's five instances and their logs; then in the first one place the player about 300 px
  from a pack's centre, on open sand, and shoot `tidal_play.png`; stop.

# Allowed differences
- The layout is traced from one screenshot: edges, bays and small rocks may differ from the game by a few tiles; the
  overlay's diagonal view is kept (D16). The island is drawn as the project's solid rock/cliff, not the game's grassy
  mound.
- The Tidal Island uses the Strand's beach look, light and decoration pieces, as The Coast does (Out of scope: no
  reference found for its own).
- The exit is drawn with the project's default exit look (spec 075); the minimap and Tab map use the arch icon for the
  door (spec 125).
- Pack spots are the project's (`AreaInstance`, 22 packs) and the island's cannibals, Tide Striders, placed packs and
  Hailrake are missing (Out of scope).
- Spec 148's `coast_exits_waypoint` notes change only on the Tidal Island exit's lines (Scope 5).
