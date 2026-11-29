# Reference: the waypoint in Lioneye's Watch (PoE 1)

Status of each fact: **verified** (game table / file) or **unverified** (why). Game data wins over
the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Lioneye's Watch (`1_1_town`) has a waypoint | verified | T:worldareas r4 (`HasWaypoint` true; `Connections` 1_1_1, 1_1_2) |
| F2 | Using a waypoint = clicking the waypoint object in the world; it opens the world map window listing the activated waypoints. Towns' waypoints are activated on arrival, the others when first clicked. No waypoint is "used" by walking over it | verified from gameplay; written form in W:Waypoint | poewiki.net/wiki/Waypoint |
| F3 | The town's waypoint object comes from the town's room `Metadata/Terrain/Beach/Town_v2/v2_waypoint1.ao` (extracted at `C:\Projects\poe-extract\out\raw\metadata\terrain\beach\town_v2\v2_waypoint1.ao`, JSON in `out\json\...\v2_waypoint1.ao.json`), whose `FixedMesh` is `Art/Models/Terrain/Beach/BeachTown_v2/beachencampment_v01_01_v2_waypoint1.fmt` | verified (file) | `v2_waypoint1.ao.json` |
| F4 | That mesh is 3 531 bytes with material `Art/Textures/masks/transparentobjectsc.mat`, shape name `wp_meshShape`: very likely the glow / click shape, **not** the stone ring. The ring may be in the town tile (`beachencampment_v01_01.tgt`, `.tdt`) or in `beachencampment_v01_01_waypoint_effect.fmt` (47 bytes: empty). Which file holds the ring | **unverified**: the implementer must look (`fmt_to_obj.py`, then a preview with `preview_obj.py`) and report | `out\075_exits\raw\art\models\terrain\beach\beachtown_v2\` |
| F5 | Other Act 1 beach waypoints use `art/models/terrain/beach/beach_waypoint_v01_01.fmt` (+ `_waypoint.fmt`, `_waypoint_effect.fmt`) and `beach_shipgraveyard_waypoint_v01_01*.fmt`: the same stone-ring family, usable as a fallback for the ring's look. The town's `BeachTown_v3` set has `beachencampment_v03_01_v2_waypoint1.fmt` | file names verified (`out\all_files.txt` lines 2589585-2589595, 2605979-2605983); look **unverified** | `out\all_files.txt` |
| F6 | The waypoint's glow is an animated effect (rune glow, rings, sparks: `Metadata/Terrain/Doodads/Waypoints/Effects/mat/g1/*.mat`, g1 = Act 1) | verified (names). Not drawn here (allowed difference) | `out\all_files.txt` lines 1842257-1842271 |
| F7 | The ring is a flat stone circle on the ground with carved runes, roughly three to four times a character's width; the player stands inside it when teleporting. Exact ratio | **unverified**: measure on a gameplay frame (see queries) | gameplay |
| F8 | The waypoint's icon on the overlay map is `WorldPanelWaypointIcon` 32×37 (already drawn, spec 063) | verified | `out\ui\uiimages1.txt` |
| F9 | Hover shows the name "Waypoint" in white at the top of the object, as other interactive objects do | verified from gameplay (name); position **unverified** | gameplay |

## What to look for in reference pictures
- The ring's size next to a standing character, its colour (grey-brown stone, sand at the base), and
  whether the ground around it is paved or bare sand.
- Whether the centre is hollow (floor shows) or filled.
- How the "Waypoint" label sits relative to the ring when hovered.
- Whether the waypoint stands in the open (it does, in the camp square) or against a wall.
- Which side of the ring the camera sees (the game's camera looks from the south-west at about 45°).

## Search queries for gameplay screenshots
- `path of exile lioneye's watch waypoint screenshot`
- `poe 1 act 1 town waypoint stone ring`
- `lioneye's watch waypoint location poewiki`
- `path of exile waypoint hover label "Waypoint"`
- YouTube: "Path of Exile Act 1 Lioneye's Watch" (pause on the waypoint); "Path of Exile act 1 speedrun
  town portal waypoint" (the player stands next to it often). Use `tools/agent-loop/video-frames.py`
  and note the video id and time of each frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
