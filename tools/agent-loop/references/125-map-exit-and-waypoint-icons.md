# Reference for spec 125: exit doors and the waypoint on the minimap and the Tab map

## How PoE 1 does it
- Both the corner minimap and the full-screen overlay map (Tab) mark area transitions with an orange icon
  and the waypoint with its own icon; they appear once the spot has been seen (fog of war). All exits
  of a zone show at once. Source: W:Minimap (https://www.poewiki.net/wiki/Minimap), and the user's capture
  `C:\Projects\poe-extract\captures\1_1_town\overlay_1.png` (2560x1440, Lioneye's Watch).
- Exits per zone, from the game data:
  - `worldareas` r4 `1_1_town` (Lioneye's Watch): connections `1_1_1`, `1_1_2`; `HasWaypoint` true.
  - `worldareas` r5 `1_1_1` (The Twilight Strand): connection `1_1_town`; no waypoint.
  - `worldareas` r6 `1_1_2` (The Coast): connections `1_1_town`, `1_1_3`, `1_1_2a`; `HasWaypoint` true
    (matches the three doors in `captures\1_1_2\doors.txt`).
  (Looked up with `lookup.py worldareas Id==<id>` in this session. The `AreaLevel` printed for the town, 13, is irrelevant here.)

## What the capture shows (measured on crops, scale 8x, in 2560x1440 pixels)
- Orange door arch of the Coast exit near (1436, 463): about 15 wide x 21 high, flat orange with a darker
  right side; this is the icon to crop. Matches the TODO's "about 16 x 22".
- Beach-end exit near (1280, 699): a small orange X, about 10 x 10 (**unverified** whether the game uses X for
  a transition already visited or for the one you arrived from).
- Waypoint near (1366, 621): a pale-blue ring (about 23 x 16) with a small figure inside; the atlas has no
  piece of it. The atlas does have `WorldPanelWaypointIcon` (32 x 37, `Art/2DArt/UIImages/InGame/WorldPanelWaypointIcon`,
  found with `cut_ui_piece.py --find`), already cut to `resources/poe/ui/hud/WorldPanelWaypointIcon.png`.
- Icons keep the same screen size whatever the zoom of the map (frames of the minimap at different
  positions: **unverified**, from play experience only).

## Numbers for the limits
- The project's door icon target size: the capture's 15 x 21 at 2560 wide scales by 0.75 to 11 x 16 at 1920.
  AC3's range (12-16 x 16-22) allows the crop's 15 x 21 as is; the project's maps zoom is not the game's, so
  no exact ratio is claimed (**unverified**).
- Frame time: the existing `overlay_map_frame_time` scenario keeps the overlay under the old limits;
  25 ms average / 100 ms worst leaves room above the HUD's usual 16.7 ms.

## Searching for reference pictures
- "path of exile minimap exit icon", "path of exile overlay map waypoint icon act 1", "poe minimap
  area transition orange door", "path of exile the coast overlay map three exits".
- What to look for: one orange mark per exit, all visible at the same time; the waypoint ring in blue; the
  marks do not scale with map zoom.
