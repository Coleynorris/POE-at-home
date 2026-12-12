---
id: 148-coast-map
title: Build The Coast from the captured overlay, with its three exits, its waypoint and its packs
todo_item: Z02-MAP Build The Coast
completes_item: yes
reference: 148-coast-map.md
scenarios: coast_map_overview, coast_travel, coast_exits_waypoint, coast_map_icons, coast_packs_on_map
---

# Goal
The Coast (`1_1_2`, T:worldareas r6, level 2, waypoint) gets its own map, traced from the user's overlay screenshot
`C:\Projects\poe-extract\captures\1_1_2\overlay_1.png`, in place of "not built yet". Lioneye's Watch's second exit
now leads there and back. The Coast has its three exits where the overlay draws its doors (town, The Mud Flats,
The Tidal Island; the last two lead to areas with no map yet), its waypoint stone where the overlay draws the
waypoint, its music, and the packs the project already makes for it (crabs, Drowned, Gravel Eaters: `AreaPacks`).
The minimap and the Tab map show its doors and waypoint (G14). This spec covers everything TODO Z02-MAP asks.

# Scope
1. **Make the map.** Read `C:\Projects\poe-extract\captures\ACT1_ZONES.md`, `captures\1_1_2\doors.txt` and the
   reference's "Real pictures" first. Run `C:\Projects\poe-extract\scripts\overlay_to_map.py` (usage: `screenshot
   out_dir zone_id --crop x y w h --seed x y --spawn x y`, with `--scale-x`, `--scale-y`, `--tile`, `--close-gaps`,
   `--min-line`, `--cliff-size`) on `overlay_1.png`, never the `_marked` copy. Use the Strand's scales (`tileSize=32`,
   `terrainScaleX=8.0`, `terrainScaleY=11.3`, D16; reference F10). Crop to the walkable outline with a margin, seed
   inside the outline, then fix by hand what the script gets wrong: the big rock island in the middle and the small
   outlined rocks are solid; the open ground between them is walkable. Nothing of the screenshot's UI (buff icons,
   area info box, the "A Dirty Job" quest box, the HUD at the bottom; reference "Real pictures") may become walkable.
2. **Files.** `resources/maps/the_coast.map` and `the_coast.properties` (the keys of `twilight_strand.properties`),
   the terrain picture if the script makes one, and `the_coast.objects`. In `resources/areas/act1.areas` set
   `map=the_coast` on the `1_1_2` line (nothing else on the line changes) and add a comment line above, as the town's.
   In `resources/music.txt` un-comment the `1_1_2` line (T:music r6 `Act1_SandBeach`, reference F6) and add
   `music=Act1_SandBeach` to the properties. Ground and light: `groundSet=beach`, `objectSet=poe/doodads/beach`, and
   the Strand's `ambient`, `lightPool` and `objectShade.*` lines (both are night beaches; the Coast's own `.env` is not
   extracted, reference F7).
3. **Exits.** Three `E` clusters at the overlay's door markers (reference F4), `exits=` in the order the loader
   reads them: to `1_1_town` (the left lobe's top edge), to `1_1_3` (top right) and to `1_1_2a` (right edge, lower).
   The Mud Flats and The Tidal Island have no map yet: their exits behave as the town's Coast exit did until now
   (hover label "<name> (not built yet)", a click shows "(not built yet)" and the player stays). No exit is locked.
   No `exitArt` (no art found for these doors; the default exit drawing of spec 075 stays).
4. **Arrivals.** `entrance.1_1_town=P` with `P` on open ground next to the town exit, looking into the zone; also
   `entrance.1_1_3=` and `entrance.1_1_2a=` (tiles or world pixels) next to those two exits, for when those areas
   exist. In `resources/maps/lioneyes_watch.properties` add `entrance.1_1_2=` next to the town's Coast exit (the
   one at the path behind Bestel). Every arrival point: walkable, the body fits, not on an `E` tile, within 250 px of
   its exit's centre (reference "Limits worked out").
5. **Waypoint.** `waypoint=x,y` (world pixels) at the overlay's waypoint icon (reference F5: about overlay (1926, 624)),
   moved to open ground if needed. The stone is placed by `ZoneScene` as in town. A click on a waypoint stone of an
   area that is not yet activated activates it for good (`WaypointState.activate(<area id>)`) before the world panel
   opens (TODO D08: "stepping to it and clicking activates it for good"); today only towns activate, on entry.
6. **Decoration (D15).** Fill `the_coast.objects` with the beach pieces as the Strand's was made: `place_doodads.py`
   (its usage prints without arguments) with the Strand's sprites, `.ddt` and rooms, then `StrandLookPlacer` if it
   applies to this map as it is (rocks on inner obstacles, weeds at the cliff foot). No piece within 150 px of an exit's
   centre, an arrival point or the waypoint (the tool's lines or a filter after it).
7. **Old scenarios that relied on The Coast having no map** (search `test/scenarios` for `"1_1_2"`, `COAST` and
   `ZoneExits.NOT_BUILT`; at least `Spec035LioneyesWatchMap` `town_rules`, `Spec042WorldPanel` `world_panel_travel`,
   `Spec074WalkBackToTheStrand`, `Spec075ZoneExitsInWorld`): where a scenario used The Coast as an area with no map, it
   now uses one that still has none (`1_1_4_1` The Submerged Passage for a waypoint pin, `1_1_3` for an area), or,
   when the check was about the town's Coast exit itself, it logs the travel to The Coast instead of the refusal. Say
   in the summary which scenarios and lines changed. Scenarios that give The Coast a stand-in map themselves
   (`PortalScript.testMapFor`, the pack scenarios' `withMap`) do not change.
8. **Backlog.** BACKLOG 134 (claude-look) "show the real monster level once The Coast has its own map": on The
   Coast the HUD's info line reads the Coast's level 2 (it reads the area's level already; AC3 checks it).
9. **Scenarios** in a new `test/scenarios/Spec148CoastMap.java` with one `register` line in `ScenarioRegistry`.

# Out of scope
- The cannibals' placed packs `1_1_2-cannibalfire` [637] and `1_1_2-bosspack` [638], Fire Fury (M06, B10): their
  spots are boss/placed spots; they come with those items.
- Where a waypoint traveller arrives (the project's rule "where he left that area, or at its spawn", reference F11):
  unchanged.
- The Coast's look compared with the real game (ground colour, light, density of decoration, cliffs and the sea):
  **no reference found** (no gameplay frame could be saved, reference "Real pictures"). The layout is what is judged.
- Art for the Coast's doors (`exitArt`), the Mud Flats and Tidal Island maps, the Coast's own `.env` light.
- The quest box "A Dirty Job" and other text of the screenshot.
- The crab and Gravel Eater scenarios of specs 133-140 keep putting their monsters on the Strand's map.

# Acceptance criteria
- **AC1** Map: `coast_map_overview.png` shows the whole walkable grid (zoomed out, or the grid drawn beside a scaled
  copy of the overlay's crop) with the overlay's shape: a left lobe, a wide middle with a big solid rock island inside,
  an east part with many small rocks, two exits on the right side (reference "What to look for"); not a rectangle.
  `notes.txt` logs: columns **380 to 560**, rows **250 to 390**, walkable share **25 % to 70 %**, `connected = true`
  (every walkable tile of the main body reachable from `P`; stray pockets under 2 % of the walkable tiles allowed and
  counted), and the number of walkable tiles inside each of the screenshot's UI boxes of the reference (buff icons,
  area info box, quest box, HUD), each mapped through the crop: **0** for all four.
- **AC2** Marks: `notes.txt` logs, in world pixels and tiles, `P`, the three exits' centres with their targets
  (`1_1_town`, `1_1_3`, `1_1_2a`), the three arrival points, and the waypoint, each inside the map; the arrivals and
  the waypoint `walkable = true`; each exit reachable from `P` over walkable tiles (`true` for all three); each arrival
  within **250 px** of its exit's centre (distances logged). The five distances of the reference ("Distances between
  marks": town exit to waypoint 10441, town exit to Mud Flats exit 11252, waypoint to Mud Flats exit 1150, waypoint
  to Tidal Island exit 2133, Mud Flats exit to Tidal Island exit 2555) each within **±30 %**, logged with the expected
  value; and the order `true`: town exit x < waypoint x < Mud Flats exit x < Tidal Island exit x, Mud Flats exit y <
  Tidal Island exit y.
- **AC3** Travel: `coast_travel` starts in the town, clicks the town's Coast exit and waits for The Coast:
  `notes.txt` logs area id `1_1_2`, name "The Coast", level **2** (T:worldareas r6), the loading picture name, the
  player's feet, `walkable = true`, the distance to the Coast's town exit (**at most 250 px**), `music = Act1_SandBeach`,
  and the HUD's info line, which reads "Monster level: 2" (BACKLOG 134 claude-look: "Optional: the Marauder is level 1
  and the crabs level 2 while the HUD says 'Monster level: 1'; show the real monster level once The Coast has its own
  map."). `coast_arrival.png` shows the player on the Coast's ground with the HUD. The
  scenario then clicks the Coast's town exit: the player arrives in `1_1_town` within **250 px** of the town's Coast
  exit on walkable ground (logged), then goes back: `same instance = true` (D4) and the monsters left count equal
  before and after (logged).
- **AC4** Exits not built: hovering the Mud Flats exit logs the label "The Mud Flats (not built yet)" and
  `coast_exit_mudflats.png` shows it; a click logs the line "(not built yet)" and the area stays `1_1_2`. The same for
  the Tidal Island exit ("The Tidal Island (not built yet)"; logged, no shot needed).
- **AC5** Waypoint: `coast_waypoint.png` shows the waypoint stone on the Coast's ground with the player beside it.
  `notes.txt` logs the stone's place (equal to the `waypoint=` mark, within 2 px), `activated has 1_1_2` = **false**
  before the click and **true** after it, the world panel open in travel mode after the click, and The Coast's pin
  state on the panel (activated). Then, travelled to the town by the panel's town pin, a click on the town's stone and
  on The Coast's pin travels back: area `1_1_2` after the loading screen (logged).
- **AC6** Map icons (G14): with the tiles explored (the scenario walks or places the player at each spot and lets
  30 updates pass), `notes.txt` lists the marks each map drew (kind, tile, target): `coast_minimap_waypoint.png`
  (player half way between the waypoint and the Mud Flats exit, reference "Minimap shots"): the minimap marks hold
  `waypoint` and `door 1_1_3`; `coast_minimap_tidal.png`: `door 1_1_2a`; `coast_minimap_town.png`: `door 1_1_town`;
  `coast_tabmap_east.png` (Tab open, player on the waypoint): the Tab map marks hold `waypoint`, `door 1_1_3` and
  `door 1_1_2a`; `coast_tabmap_west.png` (Tab open, player at `P`): `door 1_1_town`. Each door mark's tile is within
  **3 tiles** of its exit's centre tile (logged).
- **AC7** Packs on the map: `coast_packs_on_map` builds **5** new Coast instances on `the_coast` (seeds logged) and logs
  for each pack: id, rarity, planned size, placed size, extra large crab (0 or 1). All pack ids are in
  {`Act1-CoastCrabs`, `Act1-ZombieDrowned`, `Act1-SandspitterEmerge`} (T:monsterpacks r2, r3, r4); every planned size
  without the extra is within its pack's MinCount-MaxCount (rare-led: one more); placed members ≥ **90 %** of planned
  over the 5 instances; **0** monsters on a non-walkable tile. One normal Coast Drowned's life is **28** and its level
  2 (reference "Sample life"). `coast_play.png` shows the player on the Coast map next to one pack, the pack's monsters
  standing on the Coast's ground.
- **AC8** Speed and decoration: in `coast_travel`, 300 updates of walking from `P` towards the east with the instance's
  packs present: average frame time under **16.7 ms**, no frame over **60 ms** (loading-screen frames not counted;
  logged). `notes.txt` logs the number of decoration pieces placed from `the_coast.objects` (**at least 60**) and the
  number within 150 px of an exit's centre, an arrival point or the waypoint (**0**).

# Capture scenarios (new, in `test/scenarios/Spec148CoastMap.java`)
- `coast_map_overview` (new): load The Coast's map, shoot `coast_map_overview.png` (AC1), log AC1 and AC2; stop.
- `coast_travel` (new): start in the Strand with Hillock dead (as `town_arrival`), travel to the town, click the
  town's Coast exit, wait for The Coast, shoot `coast_arrival.png`, log AC3; the 300-update walk east of AC8 with its
  frame times and the decoration counts; back to the town by the Coast's town exit and to the Coast again (AC3's
  return); stop.
- `coast_exits_waypoint` (new): in The Coast, place the player near the Mud Flats exit, hover it, shoot
  `coast_exit_mudflats.png`, click it; the same for the Tidal Island exit (AC4). Walk to the waypoint, shoot
  `coast_waypoint.png`, click it, log AC5, then the town round trip of AC5; stop.
- `coast_map_icons` (new): in The Coast, explore the spots of AC6 and shoot the five pictures; stop.
- `coast_packs_on_map` (new): AC7's five instances and their logs; then in the first one place the player about
  300 px from a pack's centre, on open ground, and shoot `coast_play.png`; stop.

# Allowed differences
- The layout is traced from one screenshot: edges, bays and small rocks may differ from the game by a few tiles; the
  overlay's diagonal view is kept (D16).
- The Coast uses the Strand's beach look, light and decoration pieces (Out of scope: no reference found for its own).
- The exits are drawn with the project's default exit look (spec 075); the minimap and Tab map use the arch icon for
  every door and `WorldPanelWaypointIcon` for the waypoint (spec 125).
- A waypoint traveller arrives where the project's rule puts him (reference F11), not at the waypoint.
- Pack spots are the project's (`AreaInstance`, 22 packs) and the cannibals' placed packs are missing (Out of scope).
- Old scenarios' notes change only on the lines that described The Coast as having no map (Scope 7).
