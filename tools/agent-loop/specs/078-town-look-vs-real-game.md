---
id: 078-town-look-vs-real-game
title: Give Lioneye's Watch its walls, buildings and torches from the game's town tile
todo_item: QA03 Lioneye's Watch: buildings, walls, NPC places and poses, waypoint, stash, lighting
reference: 078-town-look-vs-real-game.md
scenarios: town_look_entrance, town_look_nessa, town_look_tarkleigh, town_look_bestel, town_look_waypoint_stash
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Lioneye's Watch today is a painted island: `lioneyes_watch.properties` says "No terrain
picture ... No decorations (.objects) yet", so the town has ground, water and the NPCs, the
waypoint and the stash, but no buildings, walls, huts, notice board or torches. In the real
game the town is a walled camp with huts, a palisade, a notice board and torches. Give the
town those objects, from the game's own town tile and room files, then compare five views of
the town with frames of the real town and fix the differences a player would notice. This
is the first slice of QA03: **the town's objects, ground and light**. NPC poses are checked
here, but NPC art is not redone.

# Scope
1. **Find the town's objects in the game files.** The town tile is
   `Metadata/Terrain/Beach/Town_v2/beachencampment_v01_01.tdt` and the meshes
   `Art/Models/Terrain/Beach/BeachTown_v2/` (already extracted under
   `C:\Projects\poe-extract\out\raw\...`; the waypoint item, C12 / spec 076, worked from the
   same folder and left `tgms/beachtoocean_town_v02_c*r*.tgm` JSON under
   `C:\Projects\poe-extract\out\076_waypoint`). List which object pieces the tile has (huts
   `hutdoodads01`, `v2_letterpoles`, `v2_noticeboard`, `towntorch2`, wall and palisade pieces,
   any others) with their position inside the tile, in the summary. Where a piece cannot be
   exported (no fixed mesh), say which one and why; do not draw a placeholder for it.
2. **Render and place them.** Export each piece that can be exported with the scripts in
   `C:\Projects\poe-extract\scripts` (`export_doodads.py`, `fmt_to_obj.py`,
   `make_doodad_sprites.py`, `place_doodads.py`, as for the Strand's wreck pieces). Sprites go
   in `resources/poe/doodads/town/` (new folder; its own `sprites.txt`). Add
   `resources/maps/lioneyes_watch.objects` and register it in `lioneyes_watch.properties`
   (replace the "No decorations" comment). Positions: from the tile's piece offsets where the
   overlay's wall line and the `.map` agree; where they cannot be placed from the files, put
   them along the walls and building footprints drawn in the overlay screenshot
   (`C:\Projects\poe-extract\captures\1_1_town\overlay_1.png`) by hand, and say which ones.
3. **Solid pieces block walking.** Huts, wall pieces and the notice board have a ground
   footprint taken from the mesh (as the barrel and the Strand's rocks do); torches and
   letter poles may be decoration only. The NPCs' marks (`npc.nessa`, `npc.bestel`,
   `npc.tarkleigh`), the waypoint, the stash, and the two exits stay reachable: a path exists
   from the arrival point `P` to each of them after the objects are placed (log this).
4. **Light.** Torches get a warm glow where they stand (a soft orange light pool like the
   Strand's `lightPool` if the engine has one, otherwise a glow sprite from the game's own
   fire effect mesh; **UNVERIFIED** colour: take it from the frame). The town's ambient
   (`ambient=14,24,60,70` today) is compared with a frame of the real town at night/evening
   and set from the average colour; the number is not in a table, so say so.
5. **Compare five views with real frames** (the reference file lists how to find them):
   the arrival at the beach end, Nessa and the stash, Tarkleigh's raised ground, Bestel and
   the notice board, the waypoint. For each: a `town_look_<view>_compare.png` with ours on
   the left and the frame on the right (1920×1080 each), and in `notes.txt` the video id and
   time of the frame. If a view has no usable frame, take the closest one and write
   **UNVERIFIED** for that view; it is then judged by AC1 to AC3 only, not AC5.
6. **NPC places and poses.** For each of Nessa, Bestel and Tarkleigh: log our position, its
   distance to the nearest object (stash, notice board, wall, hut) and its facing, and from
   the frame the same relation (which object it stands next to, which way it faces,
   estimated by eye). Move an NPC (the `npc.*` mark in `lioneyes_watch.properties`) only if
   the frame clearly shows a different neighbour or facing, and say so; the spec-036 rule
   that a body fits on its mark still holds.

# Out of scope
- Redoing NPC art or animations, idle poses beyond facing, the waypoint and stash art
  (done in 076 and 073), zone exits drawn in the world (C10, blocked, its own item), the
  overlay map, the minimap, sounds, water animation, other towns, and the town portal.
- Exact copies of every small prop (barrels, crates, bunting) that the files do not make
  easy to place; list the ones left out.

# Acceptance criteria
- **AC1** `town_look_entrance.png`: after arriving from the Strand the screenshot shows at
  least three kinds of town object from the game's models (for example hut, wall or palisade
  piece, torch, notice board), each shaded and tinted with the town's ambient, none a flat
  rectangle. `notes.txt` logs the number placed per kind and the sprite files used.
- **AC2** Source: `notes.txt` logs, per kind, the game file the mesh came from (path under
  `Art/Models/Terrain/Beach/BeachTown_v2/` or similar) and whether its position came from
  the tile or was placed by hand from the overlay. Pieces that could not be exported are
  listed with the reason (at most these may be missing; none replaced by a drawn shape).
- **AC3** Walking: `notes.txt` logs "path from P to each of nessa, bestel, tarkleigh, waypoint,
  stash, exit 1_1_1, exit 1_1_2 = true" using the game's own path finder, a click-walk from
  `P` to the waypoint's edge that ends within 12 px of the aimed point, and that a click
  aimed into a hut's footprint stops at its edge (the player's centre never inside a solid
  footprint over 300 updates of walking along the wall).
- **AC4** Size: in `notes.txt`, for each of the five views: the player's height in pixels
  (ours), and the same measured by eye on the reference frame (one number each, no independent
  world-width estimate needed); ours within 20 % of the frame's, since the frames come from
  videos of different resolution. One hut's width in pixels (ours vs the frame) is logged
  where a hut is in both; no limit for that line, it is for the reviewers.
- **AC5** Light and colour: for each view that is not UNVERIFIED, `notes.txt` logs the
  whole-frame average colour of ours and of the reference frame (RGB) and the difference per
  channel, which is at most 25 on every channel (looser than the Strand's 15: videos are
  re-encoded and the real town has many lit surfaces). The torches' pool or glow is visible
  in `town_look_entrance.png` or `town_look_nessa.png`.
- **AC6** Compare images: `town_look_<view>_compare.png` exist for all five views, ours left
  and the real frame right, with a short caption each of the video id and time.
- **AC7** Differences: `notes.txt` lists at least 5 numbered differences found over the five
  views (each: where, what a player would see, and "fixed" or "not fixable: reason" or "left
  out: reason"). Every difference marked "fixed" must be visible as fixed in the screenshots
  of this build; none that is obvious in a compare image may be missing from the list.
- **AC8** NPC check: for each of the three NPCs `notes.txt` logs our neighbour object and
  facing and the frame's, and whether it was moved ("moved = false" is fine when they agree
  or when no frame shows the NPC; the reason is written).
- **AC9** Behaviour unchanged: the earlier town scenarios (`town_arrival`, `town_rules`,
  `town_npcs_placed`, `town_npc_talk`, `town_enemy_at_the_gate`, `strand_town_round_trip`,
  `waypoint_town`, `overlay_map_town`, `area_banner_town`) end without an exception, and the
  overlay map still shows the town (walls may now appear on it only if the map's `.map`
  grid changed; if the grid changes, log how many tiles changed and why).
- **AC10** Speed: in the town, over 300 updates of walking from `P` to the waypoint, the
  average frame time stays under 16.7 ms and no frame goes over 50 ms; creating the
  town's objects on entry adds no frame over 50 ms (log the slowest update of the arrival).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `town_look_entrance`: arrive from the Strand (`P`), shoot `town_look_entrance.png`; log
  the object counts per kind and sources (AC1, AC2), the path checks and wall test (AC3),
  and the 300-update walk to the waypoint with frame times and the arrival's slowest update
  (AC10).
- `town_look_nessa`: stand 250 px from Nessa with the stash in view, shoot; log player
  height, average colour and the NPC lines (AC4, AC5, AC8).
- `town_look_tarkleigh`: the same at Tarkleigh's raised ground.
- `town_look_bestel`: the same at Bestel and the notice board.
- `town_look_waypoint_stash`: the same at the waypoint, with the stash if both fit.
  Each of the last four writes its `_compare.png` (ours beside the frame, loaded from the
  frame file in the run's cache) and the colour lines. The difference list (AC7) is written
  once, by the last scenario, from a table in the scenario's code.

# Allowed differences
- The camera, light and ground are this project's fixed ones, not the game's per-zone render:
  fire and water motion, the pebble layer and the town's dynamic light are not reproduced.
- Real footage is from a later build (league content, newer props): objects in a frame that
  the base game's town tile does not have are not required.
- The project's font and name labels differ from the video's.
- The town's layout is the hand-traced overlay (D16), so a wall's exact length or a hut's exact
  place may differ from the frame by a few tiles; the order of objects along the path may not.
- Torches whose models cannot be exported may be represented only by their glow if the glow
  sprite comes from the game's files; if not even that is possible, they are listed as left
  out and AC5's torch-light line is waived.
