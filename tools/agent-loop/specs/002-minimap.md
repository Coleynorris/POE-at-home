---
id: 002-minimap
title: Minimap in the top right corner that shows the explored part of the zone
todo_item: HUD: life/mana globes done (`Hud`)
reference: 002-minimap.md
scenarios: minimap_start, minimap_explored
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The game has a **minimap** in the top right corner, as in PoE 1 (the TODO line says
"Minimap still to do"). It is drawn from the zone's map grid. Only the part of the zone the
player has already seen is shown (fog of war), and it grows as the player walks. The player
is a marker in the middle of it. Walls, floor and water can be told apart.

# Scope
1. **Minimap view** (new class, e.g. `Minimap`, drawn by `Hud`/`ZoneScene.drawHud` before
   the windows): a square at the top right of the 1920×1080 screen, using the game's corner
   map pieces `CornerMapBackground` and `CornerMapForeground` (402×402, reference F2; cut with
   `cut_ui_piece.py` into `resources/poe/ui/hud`) as frame and backdrop. The map is drawn
   inside the frame, centred on the player, at a fixed scale (reference F4), so it scrolls as
   the player moves. It must not cover the zone name, the help text or the FPS counter that
   already sit at the top of the screen (move those texts if they collide).
2. **Explored area.** An "explored" mask the size of the zone grid, kept per zone
   instance (in `AreaInstance`, so leaving and coming back keeps it, D4). Every update,
   tiles within a reveal radius of the player (reference F5) become explored. Only explored
   tiles are drawn; the rest of the minimap shows the backdrop only. The mask is cheap to
   update and draw (no per-frame scan of the whole 455×300 grid; draw only the tiles inside
   the frame).
3. **Tile colours.** Walkable floor, rock/cliff and water get three clearly different
   colours (reference F6), semi-transparent so the frame art shows through. Exit tiles
   (`E`) that have been explored get a marker.
4. **Player marker.** A bright dot or arrow at the minimap's centre; it turns toward the
   player's facing if cheap, else a plain dot.
5. **Toggle.** The key `M` shows/hides the minimap (reference F7 says PoE uses Tab for the
   overlay; Tab is not used in this project, so Tab is fine too: pick one and write it in the
   help text). The state stays when changing zone.
6. **Notes.** The capture scenarios log the explored tile count (see below).

# Out of scope
- The large full-screen overlay map (the second mode), monsters/NPCs/waypoint icons on the
  minimap, quest markers, map zoom keys, the world-map act panels, saving the explored area
  to a file.
- Changing the zone layout, the camera or the terrain painting.

# Acceptance criteria
- **AC1** `minimap_start.png`: the minimap is at the top right inside the game's corner map
  frame (`CornerMapForeground`/`Background` art, not a plain rectangle, unless the summary says
  why the art couldn't be cut). Right after spawning, only a small area around the
  player is shown, the rest is empty backdrop. The player marker is at the centre.
- **AC2** `minimap_explored.png`: after the player has walked a long way along the beach,
  a long explored strip is shown with the shoreline visible (floor, rock and water in three
  colours), with the unexplored part still empty. The strip is clearly larger than in
  AC1.
- **AC3** The minimap does not hide the zone name, the help text, the FPS counter, the
  boss bar or the name plate in the screenshots (those that are visible stay readable).
- **AC4** `notes.txt` logs, for each shot: explored tile count, and the player's tile.
  `minimap_explored` count is clearly greater than `minimap_start` count and no greater than
  the zone's walkable plus border tile count.
- **AC5** Tiles far from the player (beyond the reveal radius of everywhere the player
  has been) are never explored: the notes log "unexplored sample tile (far east): false".
- **AC6** After leaving and re-entering the zone through the cache (as the L key does),
  the explored count is the same as before leaving; the notes log
  "after reload: same explored count = true".
- **AC7** Toggling the key hides the minimap (a third shot, `minimap_hidden.png`, or a
  note "minimap visible = false" with the top right of the screen empty) and shows it again.
- **AC8** Normal play still works: the HUD, flasks, skill bar, inventory, tree screen and
  ground labels look the same as before in the screenshots, and the capture logs have no
  new exceptions. The average frame time in the notes does not get worse by more than
  1 ms.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `minimap_start`: wait for the zone and 30 updates, shoot `minimap_start`, log the
  explored count and the player's tile, stop.
- `minimap_explored`: wait for the zone, then walk the player along the beach toward the
  exit for a few hundred updates by moving the simulated mouse (or by setting the target
  point, as the other scenarios do), without fighting (clear or ignore monsters so it
  doesn't die). Shoot `minimap_explored` once about 3000 px has been walked, log the explored
  count, the player's tile and the far-east sample note (AC5). Then do the reload as the L
  key does, log the explored count after it ("after reload: same explored count = …"), hide
  the minimap with its key, shoot `minimap_hidden`, show it again, log "minimap visible = true",
  and stop.

# Allowed differences
- The map is drawn from our own tile grid, so its shape follows the overlay-derived layout,
  not the real minimap of the game (which is built from the game's tile meshes).
- Colours may differ from PoE's as long as floor, rock and water are clearly distinct.
- The reveal radius and scale may be adjusted for readability (reference F4, F5 are
  estimates).
- The font is the project's font.
