---
id: 039-twilight-strand-look
title: The Twilight Strand gets coloured weeds, rocks and wreck pieces on its obstacles, and cliffs with a lit top and dark side
todo_item: C09 The Twilight Strand's look: cliffs, inner obstacles, weeds
reference: 039-twilight-strand-look.md
scenarios: strand_look_start, strand_look_mid, strand_look_gate, strand_look_stats
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The beach of The Twilight Strand looks like the game's: bounded by cliffs that have a lit top
and a dark side, with rocks and wreck pieces standing inside it as objects (not painted as
flat rock), and weeds in colour (today the weeds that exist render white).

# Scope
1. **Weeds in colour.** Fix the weed material in `C:\Projects\poe-extract\scripts\make_doodad_sprites.py`
   (and `render_doodads.py` if needed) so the weed models render with their own texture and
   alpha cut-out, not white. Models in `C:\Projects\poe-extract\models\doodads`:
   `beach_weeds2`, `beach_weeds3`, `beach_weedbig2`, `beach_weedbig3`. Render them like the other
   decorations (6 angles, same camera) into `resources/poe/doodads/beach/` and add them to
   `sprites.txt`. Scripts stay outside the repo; only the sprites are committed (D10).
2. **Rock and wreck sprites.** Render the rock models the same way: `beach_largerocks_proj_rock12`
   and `newbeach_stones*` (`newbeach_stones4` already exists as a sprite; add at least four more of
   `newbeach_stones1/5/6/8/9/10`), plus whichever wreck pieces of the room files are missing.
3. **Objects on the inner obstacles.** Rock tiles of the map that are *inner obstacles* (rock
   regions that don't touch the map border or the long cliff bands) get rock and wreck
   sprites placed on them in `resources/maps/twilight_strand.objects`, using the room files'
   own placements where `place_doodads.py` provides them (`C:\Projects\poe-extract\scripts\place_doodads.py`,
   fixed seed), so that an inner obstacle shows as an object standing on the sand. The painted
   rock under them is toned down to sand-coloured shadow so it doesn't show as a flat grey
   patch. The tiles stay solid (collision does not change).
4. **Weeds placed.** Place weeds along the dune edge and near the cliff foot (a light scatter,
   at most 120 weed sprites in the zone), from the same placement script and a fixed seed.
5. **Cliff shading by height.** In `Terrain` the cliff (rock band that bounds the beach) is
   painted with a lit top (lighter, `beach_rock_top`) and a dark side wall whose width and
   darkness grow with the cliff's height, which comes from the terrain picture's blue
   channel (distance into the rock). Today cliffs are painted flat. A cliff edge facing
   the viewer (south side of a band) shows the dark wall; the top is lit from the upper left.
   The new painting stays on the background thread (A03).

# Out of scope
- Other zones, trees, tide or water animation, new collision rules, any new monster or item.
- Changing the map's walkable shape or the player's spawn, the exit, the chests or the NPCs.
- Animating weeds (no wind).

# Acceptance criteria
- **AC1** `strand_look_start.png`, `strand_look_mid.png`, `strand_look_gate.png`: each shows the
  same place as the `_before` picture saved by the scenario from the unchanged ground
  (see Capture scenarios) and shows at least one weed sprite in green/brown colour.
  No white or light-grey weed silhouette is visible.
- **AC2** In at least two of the three pictures an inner obstacle is drawn as one or more rock
  or wreck objects standing on sand: its footprint is no longer a uniform flat grey-rock patch.
- **AC3** Cliffs: in the three pictures every cliff edge facing the viewer shows a lighter top
  surface and a darker side wall (the wall is visibly darker than the top, and the wall is
  at least 12 px tall on screen where the cliff is higher than 2 tiles).
- **AC4** `notes.txt` logs the number of objects per kind in the zone: weeds (sprite names
  containing `weed`) between 40 and 120, rock sprites (`stones` or `rock`) at least 20, and
  "white weed pixels = 0": the share of near-white pixels (all channels > 230) among the
  opaque pixels of each weed sprite is under 2 %.
- **AC5** `notes.txt` logs the collision grid before and after: "solid tiles equal = true"
  (the same count of `#` and `~` tiles, and the player spawn and exit unchanged).
- **AC6** Speed, in the same capture: while the scenario walks the player along the beach for 300
  updates, the average frame time stays under 16.7 ms and no frame is over 50 ms; the p95 stays
  under 8 ms. These numbers are logged.
- **AC7** Earlier scenarios (`target_normal`, `monster_packs`, `projectile_cliff`, the town
  scenarios) still run to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `strand_look_start`: in The Twilight Strand, camera on the player's start (the spawn
  `P`). Shoot `strand_look_start.png`. Also shoot `strand_look_start_before.png` with a
  switch (system property `exile.flatCliffs=true`, added by this item and read only by the
  scenario) that paints the cliffs flat and hides the new rock and weed objects, so
  reviewers can compare the same place.
- `strand_look_mid`: the same pair, camera at the middle of the beach (halfway along the path
  from spawn to exit, on the nearest inner obstacle).
- `strand_look_gate`: the same pair, camera at Hillock's gate (the exit `E`).
- `strand_look_stats`: log the AC4 counts and AC5 grid check, then walk the player along the
  beach for 300 updates and log the average, p95 and slowest frame times (AC6). Stop.

# Allowed differences
- Rock and weed placement is generated from our map, not PoE's; the exact positions differ.
- Cliff height is a stylised estimate from the terrain picture (the real height field is in
  binary tile meshes the tool does not convert).
- Lighting is a simple fixed light from the upper left, not PoE's lighting.
- The font and the HUD are the project's.
