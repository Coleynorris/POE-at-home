# Reference: the overlay map (PoE 1)

Status of each fact: **verified** (with the game file or repo file it came from) or **unverified** (with why).
No game table gives the overlay's scale, opacity or colours; the reviewers judge them from gameplay pictures.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | In PoE 1 the Tab key (default) cycles the automap through its display modes; the "overlay" mode draws the explored map large and see-through over the middle of the screen with the player at its centre, and the game keeps running underneath. The corner minimap is a separate setting (this project: M) | **unverified** from files (gameplay knowledge; the wiki describes the minimap and overlay) | https://www.poewiki.net/wiki/Minimap |
| F2 | The map shows only what the player has explored (fog of war), kept for the whole stay in the instance | **unverified** (gameplay knowledge); in this project `ExploredArea` already does it (`REVEAL_RADIUS` 20 tiles) | https://www.poewiki.net/wiki/Minimap; `src/Exile/ExploredArea.java` |
| F3 | Waypoint icon piece: `WorldPanelWaypointIcon`, 32×37 in the UI atlas (`InGame/14.dds`). The TODO writes 31×36; the atlas index says 32×37: use the index | verified | `C:\Projects\poe-extract\out\ui\uiimages1.txt`; `cut_ui_piece.py --find "WorldPanelWaypointIcon"` on 2026-11-28 |
| F4 | The game draws exits, waypoints and NPCs as small icons on the overlay (the town waypoint is a blue-ish symbol; quest NPCs have their own marks). The real icon for exits and NPCs is **unverified** (no piece was found with `--find "Overlay\|MapIcon\|Minimap"` for the base game: the hits are league pieces such as Delve and Sanctum); this project uses a gold diamond (exit, as on the minimap) and a small dot (NPC) | **unverified** | `cut_ui_piece.py --find` |
| F5 | Scale: the TODO gives 6 px per tile; the real overlay's scale is **unverified**. For comparison the minimap here is 4 px per tile; the screen at 6 px per tile shows 320 × 180 tiles, i.e. the explored radius of 20 tiles (a patch about 240 px wide) is small against the screen at the start, and a walk along the beach draws a long strip | **unverified** | TODO G01; `ExploredArea.PIXELS_PER_TILE` |
| F6 | Opacity about 40 %, same colours as the minimap (floor light, rock near black, water dark blue, shore bright line) | **unverified** (TODO's number) | TODO G01; `ExploredArea` colours |
| F7 | The Twilight Strand grid: `resources/maps/twilight_strand.map`, 455 × 300 tiles of 32 px; Lioneye's Watch: 130 × 101 tiles, waypoint at world (2509, 2000) (`waypoint=` in `lioneyes_watch.properties`) | verified (repo files) | `resources/maps/*.properties` |
| F8 | Lioneye's Watch: `1_1_town`, area level 13 in the table (row 4: `IsTown` true, `HasWaypoint` true); The Twilight Strand: `1_1_1`, row 5, level 1, no waypoint. The overlay shows no waypoint icon on the Strand | verified | `lookup.py worldareas Id==1_1_town` and `Id==1_1_1` |
| F9 | The real overlay is drawn rotated to the game's isometric view (45°). This project keeps its map orientation (D16) | verified (decision) | TODO D16 |

## What to look for in reference pictures
- How much of the screen the overlay covers and where its centre is (the player, in the middle of the screen).
- How transparent it is: the ground, monsters and the player's body stay visible through it; the lines are thin and
  light; unexplored space is empty, not dark.
- The player's marker at the centre and the small icons: waypoint, exits (where the game shows a door-like mark),
  NPCs; their size against the map.
- The HUD (globes, flasks, skill bar, quest tracker) is drawn over the overlay and is not dimmed.
- That the corner minimap can be shown at the same time or not.

## Search queries for gameplay screenshots
- `path of exile overlay map tab act 1 twilight strand`
- `path of exile 1 automap overlay lioneye's watch waypoint icon`
- `poe overlay map transparent middle of screen`
- `path of exile map overlay options minimap mode tab`
- YouTube: "Path of Exile act 1 Twilight Strand league start", pause on frames where Tab is on (also see
  `tools/agent-loop/video-frames.py`, GAME_DATA.md).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
