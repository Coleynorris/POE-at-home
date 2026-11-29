---
id: 076-town-waypoint
title: Draw the waypoint in Lioneye's Watch and open the world panel by clicking it
todo_item: C12 [ART] The waypoint in Lioneye's Watch (playtest bug, user 2026-11-29)
reference: 076-town-waypoint.md
scenarios: waypoint_town, waypoint_hover, waypoint_click
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
In the real game the town's waypoint is an object on the ground: a stone ring with a glow that
the player walks to and clicks to open the world panel. In this build the waypoint is only a
mark (`waypoint=2509,2000` in `lioneyes_watch.properties`, comment "nothing is drawn or made
there yet"): the overlay map shows its icon, the town's waypoint is activated just by entering,
and the world panel opens only with the U key. Draw the waypoint in the world from the game's
own model, show "Waypoint" on hover, and make a click walk the player to it and open the world
panel.

# Scope
1. **Art.** Find the town's waypoint model in the game files. The town's room file
   `Metadata/Terrain/Beach/Town_v2/v2_waypoint1.ao` (already extracted under
   `C:\Projects\poe-extract\out\raw\metadata\terrain\beach\town_v2\`) names the mesh
   `Art/Models/Terrain/Beach/BeachTown_v2/beachencampment_v01_01_v2_waypoint1.fmt` (3.5 KB, its
   material is `transparentobjectsc.mat`, so it may be only the glow or the click shape). The
   stone ring itself may be in the town tile (`beachencampment_v01_01.tgt` / `.tdt`) or in
   `…_waypoint_effect.fmt`. Look at all of them, export what makes the ring with the scripts in
   `C:\Projects\poe-extract\scripts` (`fmt_to_obj.py`, then `make_doodad_sprites.py`, as for the
   barrel, the chest and the stash), and render one sprite from the game's camera angle. The
   sprite goes in `resources/poe/doodads/` (a folder next to the beach ones); the pipeline's
   intermediate files stay in `C:\Projects\poe-extract`. If no model that looks like the ring
   can be found, say so in the summary, mark the art **UNVERIFIED**, and draw the ring from the
   game's other Act 1 waypoint model (`art/models/terrain/beach/beach_waypoint_v01_01*.fmt`);
   do not draw a placeholder rectangle.
2. **A waypoint object in the zone.** A small class (for example `WaypointObject`, built like
   `Container` / `Npc`) placed at the map's `waypoint=` mark by `ZoneScene` for any area whose
   map has the mark (today only the town). It is drawn in the world layer, depth-sorted with the
   other objects, with the zone's ambient tint, and it blocks walking like other solid objects:
   its ground footprint covers the ring's base (size from the sprite's ring, not a guess).
   The same class is reused by every later area that has a waypoint.
3. **Hover.** With the mouse over the ring the label "Waypoint" shows (same label style as
   "Stash"), and the picture is the brighter hovered one if the stash has such a look. Over a
   window, nothing shows.
4. **Click.** A left click on the ring walks the player to its edge (not onto the blocked
   footprint) and, on arrival, opens the world panel (the same panel as the U key, spec 042).
   A click that opens the panel never starts an attack or a second walk. Clicking again while
   the panel is open does nothing harmful. The panel keeps its existing rules (the town's pin is
   the current area).
5. **Keep the U key.** U still toggles the panel anywhere (the user's choice for now).
6. **Overlay map.** The overlay's waypoint icon (spec 063) stays at the same place, now over the
   drawn ring.

# Out of scope
- Waypoints of other areas (no maps yet), the glow's animation and particles, the sound of
  using the waypoint, a "waypoint not activated yet" look, the teleport animation, and
  changing which waypoints are activated.

# Acceptance criteria
- **AC1** `waypoint_town.png`: Lioneye's Watch with the player 250 px from the waypoint and the
  mouse away: a stone ring is drawn on the ground at the `waypoint=` mark, rendered from the
  game's model (visible stone detail and lighting, not flat-coloured shapes), the ring's base on
  the ground, not floating or sunk, the ring's width about 3 to 4 times the player's width
  (**UNVERIFIED**, the real ratio comes from the reference pictures; the summary says what was
  compared).
- **AC2** `waypoint_hover.png`: with the mouse over the ring the label "Waypoint" shows above
  it, in the project's label style, and does not overlap the ring's top edge or the HUD.
- **AC3** `waypoint_click.png`: after a click on the ring from 400 px away the player stands at
  the ring's edge and the world panel is open with Lioneye's Watch marked as the current area.
  `notes.txt` logs "panel opened by click = true", the player's distance to the mark when the
  panel opened (at most 160 px, at least the footprint radius), and the mark's world position
  equal to the object's position (difference 0 px).
- **AC4** `notes.txt` logs "walking onto the ring blocked = true": a walk ordered to the ring's
  centre stops at the footprint's edge (the player's feet never inside it), and the walk to a
  point 100 px beside the ring is not blocked.
- **AC5** `notes.txt` logs "click used by the ring never attacked = true": no attack or skill
  use between the click and the panel opening.
- **AC6** `notes.txt` logs the sprite size in pixels, the model's size in metres from the mesh
  and the source files (mesh and texture paths in the game files) of the art actually used, and
  "placeholder drawing = false". If the art is **UNVERIFIED** the note says "art unverified" and
  why.
- **AC7** `waypoint_overlay.png` (or a note) shows that the overlay map's waypoint icon is
  still drawn at the mark: the existing overlay scenario for the town ends without an exception
  and logs the icon's screen position equal to the expected one (spec 063's AC4 note).
- **AC8** Earlier scenarios still run: the town scenarios (NPCs, stash, overlay map, walk-back
  to the Strand, world panel) end without an exception, and the Strand has no waypoint object
  (`notes.txt` logs "waypoint objects in the Strand = 0").
- **AC9** Speed: in the town scene the average frame time over 300 updates stays under 16.7 ms
  and no frame goes over 50 ms, including the update that builds the waypoint.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `waypoint_town`: new game, load Lioneye's Watch, put the player 250 px from the mark with the
  camera on it, mouse away, shoot `waypoint_town`; log the sprite size, model size, sources, the
  object's position and the mark; then run 300 updates and log the average and the slowest frame.
- `waypoint_hover`: the same place, mouse over the ring, wait ~10 updates, shoot `waypoint_hover`.
- `waypoint_click`: the player 400 px from the ring, click it, wait until the panel is open, shoot
  `waypoint_click`; log the click result lines of AC3 and AC5; then order the walk of AC4 and
  log its result; then load the Strand and log AC8's count.

# Allowed differences
- The glow, the rune light and the particles of the real waypoint are not drawn (no particle
  system); a static sprite is enough.
- The font of the "Waypoint" label is the project's font.
- The sprite is rendered at the project's fixed camera angle and light, not PoE's exact per-zone
  lighting.
- The world panel is the one already built (spec 042), not PoE's exact waypoint window.
