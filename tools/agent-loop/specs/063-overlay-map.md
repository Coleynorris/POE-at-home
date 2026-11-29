---
id: 063-overlay-map
title: Tab shows the explored map over the middle of the screen
todo_item: G01 The overlay map (Tab)
reference: 063-overlay-map.md
scenarios: overlay_map_beach, overlay_map_town, overlay_map_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Pressing Tab draws the explored part of the zone large and see-through over the middle of the screen, as PoE 1's
overlay map does: the player at the centre, the explored ground in the minimap's colours at low opacity, and small
icons for the zone exit, the waypoint (in the town) and the NPCs. The HUD stays readable under and around it, the
corner minimap stays, and the game keeps running (the overlay never pauses anything). Tab again hides it.

# Scope
1. **A class `OverlayMap`** (like `Minimap`, in `src/Exile`) with `toggle()`, `isVisible()` and
   `draw(Canvas, ExploredArea, ...)`. It reuses the zone's `ExploredArea` (its `getPicture()` is 4 px per tile; the
   overlay shows it at **6 px per tile**, so the part inside the screen is drawn scaled by 1.5, nearest-neighbour or
   smooth, either is fine). The player stays at the screen centre of the overlay and the map glides under the player
   as the minimap does; the whole screen is the drawing area (the overlay is not boxed into a frame).
2. **Opacity.** The explored picture is drawn at about **40 %** of its own alpha (**unverified**, the reference file
   says how to judge it). Rock stays darker than floor, water bluer, shore line brighter, as in the minimap, so the
   shape of the beach reads at once. No frame art, no fade at the screen edge needed.
3. **Icons**, each with a thin dark outline so it reads on any ground:
   - the player: the minimap's marker (white dot with an arrow in the facing direction), at the centre;
   - the zone exit: the minimap's gold diamond at the middle of the explored exit tiles, only once explored
     (`hasExploredExit`), a little bigger than on the minimap (about 12 px wide);
   - the waypoint of the town: UI piece `WorldPanelWaypointIcon` (32×37 in the atlas; cut it with
     `cut_ui_piece.py resources/poe/ui/hud WorldPanelWaypointIcon`, drawn at its own size or at 62.5 %), at the
     waypoint's place from the map's `waypoint=` setting (`lioneyes_watch.properties`), shown only when that spot is
     explored;
   - NPCs standing on explored tiles: a small coloured dot (about 8 px, light blue-white; the colour is
     **unverified**) at each `Npc` position. Quest NPCs are not given a different mark in this slice.
   Monsters are not drawn on the overlay (PoE shows none).
4. **Key.** Tab toggles it (`ExileGamePad` gets an overlay key, default `KeyEvent.VK_TAB`, listed on the key binding
   screen as "Overlay map" and in the on-screen key help line next to "M: minimap"). Tab is edge-triggered like M (one
   toggle per press). The choice survives going from zone to zone, like the minimap's. The overlay is drawn **after
   the world and the minimap and before the HUD and the windows**, so the life and mana globes, flasks, skill bar,
   quest tracker, inventory and any open panel are drawn over it and stay readable. A click on the screen while it is
   shown behaves as usual (the overlay takes no clicks).
5. **Zone texts under the overlay.** The zone name, monster count and FPS lines in the top right keep their place
   (G02 will add "Monster Level"; not here).
6. **Test hooks.** Whether the overlay is on, the pixels per tile (6), the number of tiles drawn inside the screen,
   the screen position of the exit icon, the waypoint icon and the NPC dots (or "none"), and the player's tile.

# Out of scope
- "Monster Level: N" and the area name banner (G02), the four overlay modes of the real game (hidden / minimap only /
  big overlay / big over the middle), zooming the overlay with the mouse wheel, dragging it.
- Icons for quest objects, chests, monsters, other players, the stash and the portal. A different mark per NPC.
- Drawing unexplored parts of the zone, or a "reveal all" cheat.
- Changing the minimap's look, its scale or the explored radius (20 tiles).
- The other zones' maps (paused).

# Acceptance criteria
- **AC1** `overlay_map_beach`, screenshot `overlay_off` and `overlay_on` of the same moment, the player standing about
  150 tiles (about 4 800 px) along the beach from the spawn after walking there: with the overlay on, the explored strip
  of the beach (floor, shore line, rock, water) is drawn across the middle of the screen, **the player's marker is at the
  screen centre (±4 px)**, the ground and monsters under it can still be seen through it, and the globes, flask row,
  skill bar and the corner minimap are fully visible and not dimmed. With it off, the picture is the same as before
  this item. `notes.txt` logs "overlay visible = true/false", the pixels per tile (6), the player's tile and the number
  of explored tiles drawn.
- **AC2** In `overlay_on` the explored shape matches the minimap's: the same tiles are light, dark and blue (compare
  the two in the same screenshot), only about 1.5 × larger and fainter. `notes.txt` logs the overlay's drawn
  opacity of a floor tile (a value between 30 % and 55 %) and that the unexplored far side of the zone is empty ("tile
  at the far east explored = false, drawn = false").
- **AC3** `overlay_map_beach` screenshot `overlay_exit`: the player a few hundred px from the beach's exit gate (the
  exit tiles explored): the gold exit diamond is drawn in the right place on the overlay (its centre within 6 px of
  the exit tiles' middle converted to screen pixels at 6 px per tile; the converted position is logged next to the
  drawn one).
- **AC4** `overlay_map_town` screenshot `overlay_town`: the player in Lioneye's Watch with the overlay on: the
  waypoint icon is drawn at the waypoint's place (the game's `WorldPanelWaypointIcon` picture, not a plain shape), and a
  dot for each NPC standing on an explored tile (Nessa, Tarkleigh, Bestel and the others the town has placed; the log
  names each NPC and its screen position, and the number of dots equals the number of NPCs on explored tiles). When the
  town is entered only the area around the spawn is explored, so the scenario first walks to the middle of the town so
  that the waypoint and at least three NPCs are explored.
- **AC5** Toggling: `overlay_map_beach` logs the state after Tab pressed once (true), twice (false), and that the key
  repeating while held does not flicker it (the key held for 10 updates changes the state exactly once). It logs that
  the game is **not paused** while it is on: the update counter and a monster's position keep changing during 60 updates
  with the overlay on. The overlay stays on after the player takes an exit into another zone and comes back (logged).
- **AC6** The key binding screen lists "Overlay map  Tab" (`notes.txt` logs the line shown by the key binding panel for
  the overlay key, and that M still toggles only the minimap and Tab only the overlay: log both states after pressing
  each once).
- **AC7** Speed: `overlay_map_frame_time` walks along the beach for 300 updates with the overlay on: the average
  frame time stays under 16.7 ms and no frame is over 50 ms; the slowest frame and the average are logged next to
  the same scenario with the overlay off (for information, not a limit). The overlay's picture is not rebuilt from the
  tile grid every frame (log how many times it was recomposed: fewer than 300, and in the standing-still part of the
  run zero).
- **AC8** Earlier scenarios still run: `minimap_start` and `minimap_explored` end without an exception, and the
  minimap's screenshot still shows the minimap as before when the overlay is off.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `overlay_map_beach`: wait for The Twilight Strand; walk the player along the beach to the spot of AC1 (the existing
  `minimap_explored` scenario already walks the beach; reuse its walking helper), shoot `overlay_off`, press Tab, shoot
  `overlay_on`, log AC1 and AC2; walk to the exit gate, shoot `overlay_exit`, log AC3; then test the toggle, key
  hold, not-paused and zone-to-zone parts of AC5 and the key binding part of AC6; stop.
- `overlay_map_town`: start in Lioneye's Watch (as the town scenarios do), walk to its middle, press Tab, shoot
  `overlay_town`, log AC4; stop.
- `overlay_map_frame_time`: AC7, overlay on then off over the same walk; log both; stop.

# Allowed differences
- The real overlay's scale, opacity and colours are not in the game files: 6 px per tile, about 40 % and the
  minimap's colours are the TODO's own numbers (**unverified**). The look can differ from the real pictures in the
  exact line colour and shore treatment as long as it reads as a see-through map of the explored area.
- The real overlay draws rotated by 45° (the game's isometric view); this project keeps the layout of the minimap
  (D16: the 2D world keeps the overlay's diagonal view, no un-rotation), so the overlay is the same orientation as the
  minimap.
- NPC dot colour and size, exit icon shape (diamond), and the missing icons for quest objects are fine for this slice.
- The overlay is drawn from the 4 px explored picture scaled 1.5×, so edges may look softer or blockier than the
  game's line-drawn map.
