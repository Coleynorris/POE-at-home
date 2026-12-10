---
id: 125-map-exit-and-waypoint-icons
title: Show every exit and the waypoint with the game's icons on the minimap and the Tab map
todo_item: G14 Every exit and the waypoint on the minimap and the Tab map, as in the base game
completes_item: yes
reference: references/125-map-exit-and-waypoint-icons.md
scenarios: qa_map_icons_town, qa_map_icons_strand, qa_map_icons_frame_time
---

## Goal
The corner minimap and the Tab overlay map show each area transition of the zone (every exit, not
one averaged point) with the game's orange door icon, and the waypoint with its icon, once the player has
explored that spot. Today `ExploredArea` keeps one averaged exit point and both maps draw it as a gold
diamond, and the minimap has no waypoint icon (the Tab map already draws the waypoint).

## Scope
1. `ExploredArea`: know each exit of the zone separately (`ZoneMap.getExits()`: centre, target area id).
   An exit counts as explored once any of its tiles is explored. Replace the single averaged exit
   (`hasExploredExit`, `getExitColumn`, `getExitRow`) by the list of explored exits. Remove the old
   averaged-exit code, do not keep both.
2. The door icon: cut from the user's capture (the game's minimap icon sheet is not in the UI atlas, see
   the reference) into `resources/poe/ui/hud/MapDoorIcon.png` with `crop.py` from
   `C:\Projects\poe-extract\captures\1_1_town\overlay_1.png` (orange arch at about 1429-1443 x 452-474),
   keeping its transparent surround as clean as the crop allows (a hand-drawn arch of the same
   shape and orange is also accepted if the crop is too muddy; say which in the notes).
3. `Minimap` draws one door icon per explored exit and the waypoint icon (`WorldPanelWaypointIcon`, the
   one `OverlayMap` already loads) when the waypoint's tile is explored. The waypoint position comes from
   `ZoneScene.getWaypointSpot()`; pass it to the minimap draw the way `OverlayMap.draw` gets it.
   Icons keep one size on screen whatever the map position; they are drawn only while inside the panel,
   clear of the soft edge (as the diamond was).
4. `OverlayMap` draws one door icon per explored exit instead of the diamond; its waypoint code stays.
5. Both maps keep the list of marks they drew in the last frame (kind `door` or `waypoint`, tile, and for
   a door the target area id), replacing `getLastExit`/`getLastWaypoint`; the scenarios read that
   list. Update the existing scenarios that read the old getters (`Spec002Minimap`, `Spec063OverlayMap`,
   `Spec075ZoneExitsInWorld` if it does) so that they still log the same facts.
6. No new work per frame: the minimap draws the icons inside its existing "compose only when the map
   moved" step; the overlay map allocates nothing per frame for them.

## Out of scope
- Other icons (quest, NPC dots, the minimap's other marks).
- An exit's tooltip, door open/closed states, the World Panel.
- The different X icon the real map shows for some exits (see Allowed differences).
- Hiding exits of other zones; a zone with no exit simply draws none.

## Acceptance criteria
AC1. In Lioneye's Watch (two exits and a waypoint, `resources/maps/lioneyes_watch.properties`
`exits=1_1_1,1_1_2`), with both exits and the waypoint explored, `notes.txt` lists for the minimap and for
the overlay map each drawn mark (kind, tile, target): exactly two `door` marks, with targets `1_1_1` and
`1_1_2`, and one `waypoint` mark at the tile of `getWaypointSpot()`. The screenshots
`qa_map_icons_town_minimap.png` and `qa_map_icons_town_overlay.png` show the same marks on screen at those places.
AC2. An unexplored exit is not drawn: in the same scenario, before the player walks near the second exit,
a note lists the marks of each map and the door whose tiles are all unexplored is absent; the note logs the
number of explored tiles of that exit (0). After the walk the door appears (note + `qa_map_icons_town_before.png`
vs the AC1 pictures).
AC3. Icon size: the door icon is drawn 12 to 16 px wide and 16 to 22 px tall on screen (1920x1080) on both maps
(the capture's door is about 15 x 21 px at 2560x1440, i.e. 11 x 16 at 1920; the project's maps run at a larger
scale than the capture, hence the range), and does not change between two
zoom/position frames; `notes.txt` logs the icon's drawn size on each map in both frames.
AC4. The waypoint icon is drawn on the minimap at its tile, centred, 32 x 37 px or smaller, and its position
matches the waypoint's world position within 2 px (note logs expected and drawn centre).
AC5. In The Twilight Strand (`exits=1_1_town`) the scenario shows its one exit door on both maps once explored
(`qa_map_icons_strand_minimap.png`, `qa_map_icons_strand_overlay.png`), no waypoint mark, and no gold diamond remains
on either map (note: count of marks of kind `door` = 1, of kind `waypoint` = 0).
AC6. A door icon whose position would fall outside the minimap panel (or inside its 4 px soft edge) is not
drawn on the minimap: the scenario puts the player far from the explored exit and logs the mark list
(no `door` on the minimap, while the overlay map, which is full screen, still lists it when on screen).
AC7. Speed, in `qa_map_icons_frame_time` (town, minimap and overlay map both open, player walking
back and forth): the average frame time over 300 updates is under 25 ms and no frame is over 100 ms.
The log also gives the number of new objects the icon drawing made per frame (must be 0 on the overlay map,
counted by a code path the scenario can read, e.g. cached icon images reused: log the number of icon images
loaded/scaled during the 300 frames, must be 0).
AC8. The door and the waypoint icons used are the ones named in Scope 2/3 (log the resource file names and
whether the door is a crop or hand-drawn).

## Capture scenarios
- `qa_map_icons_town` (new, class `Spec125MapIcons`): copy the shape of `OverlayMapTown` in
  `Spec063OverlayMap`. Travel to the town (`game.travelTo`), stand by the waypoint (explored at the
  spawn), note the marks of both maps (AC2: only the waypoint and the nearer exit, if the second is
  out of reveal range; if both exits are within the reveal radius from the spawn, walk to the far one
  first and note the "before" state from a fresh instance by clearing the explored mask is NOT allowed:
  use a start spot far from both exits, such as the middle of the island). Shoot `qa_map_icons_town_before`
  (minimap, overlay open). Walk to the Coast exit, then to the beach exit, shoot
  `qa_map_icons_town_minimap` (minimap with both doors in the panel if they fit, otherwise one
  shot per door: name them `..._minimap_a`, `..._minimap_b`), then press Tab and shoot
  `qa_map_icons_town_overlay`. Notes as AC1-AC4, AC6, AC8.
- `qa_map_icons_strand` (new): travel to The Twilight Strand, walk to its exit, shoot minimap and overlay
  (names above), note AC5.
- `qa_map_icons_frame_time` (new): AC7.

## Allowed differences
- The real map draws the beach-end exit of the town with a small orange X (seen in the capture at about
  1280,699) and the waypoint as a blue ring with a small figure; this project draws the arch for every
  exit and the existing `WorldPanelWaypointIcon` for the waypoint (the only waypoint art in the atlas).
- Dialog font, project-scale map zoom, the town's labels (NPC names) not drawn on the minimap.
- The door arch may be blurry (cropped from a 2560x1440 frame).
