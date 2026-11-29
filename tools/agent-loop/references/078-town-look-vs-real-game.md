# Reference: Lioneye's Watch, the town (PoE 1)

Status of each fact: **verified** (with the game table or file it came from) or
**unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Lioneye's Watch is area `1_1_town`, `_row` 4 of worldareas, a town with a waypoint; its loading screen is `LionEyesWatch.dds` | verified | `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py worldareas Id==1_1_town --cols Id,Name,LoadingScreens` |
| F2 | The town tile used by this build's files is `Metadata/Terrain/Beach/Town_v2/beachencampment_v01_01.tdt`, with the room-object files `v2_hutdoodads01.ao`, `v2_letterpoles.ao`, `v2_noticeboard.ao`, `v2_waypoint1.ao`, `towntorch2.ao` in the same folder | verified (files exist) | `C:\Projects\poe-extract\out\raw\metadata\terrain\beach\town_v2\` |
| F3 | `v2_hutdoodads01.ao` is a fixed mesh `Art/Models/Terrain/Beach/BeachTown_v2/hutdoodads01.fmt` with four `walk_tri` hull triangles in its corners (the footprint of the hut's props: use these as a guide for the ground footprint) | verified | `v2_hutdoodads01.ao` |
| F4 | The hut `.ao` hulls are given in the file's own units around the object origin (values about ±14); the scale to game pixels is **unverified**: use the mesh's metres at 80 px per metre (the barrel's setting) | **unverified** (scale) | `v2_hutdoodads01.ao`; barrel setting in spec 073 |
| F5 | The town's ground is a mesh made of cells `beachtoocean_town_v02_c<col>r<row>.tgm` (columns 1-9, rows 1-3); the 076 run already unpacked their JSON | verified (files) | `C:\Projects\poe-extract\out\076_waypoint\json\art\models\terrain\beach\beachtown_v2\tgms\` |
| F6 | In the real game the town is a camp on a beach, bounded by a wooden palisade with a gate to the beach (south) and a path up to The Coast (north), huts and tents inside, torches along the paths and a notice board; NPCs stand near the stash, the notice board and the raised ground. Positions of each are from video, **unverified** until a frame is found | **unverified** | gameplay video; W:Lioneye's_Watch |
| F7 | Town music is `Act1_Encampment` (T:music r5); the area's night-blue ambient colour is a guess in this build (`ambient=14,24,60,70`) and is not in a table | **unverified** (colour) | `resources/maps/lioneyes_watch.properties` |
| F8 | NPC placements already in the build: Nessa `2440,333` by the stash `2109,589`, Bestel `2749,435`, Tarkleigh `3440,740` (raised ground at the gate to The Coast), from the overlay screenshot's marks | verified (what the build has), **unverified** against play | `lioneyes_watch.properties`; W:Vendor for Tarkleigh's place |
| F9 | The area transition at the beach end uses the `beachtown_south_entrance` pieces (a gate with fire basins); this is C10's job and is not part of this spec | verified (files) | `out/075_exits/raw/art/models/terrain/beach/areatransitions/southentrance/` |
| F10 | One tile of the town map is 32 px in this build, the map is 130 × 101 tiles (4160 × 3232 px); the sprites are drawn at 80 px per metre like the Strand's | verified | `lioneyes_watch.properties`; spec 073 |

## What to look for in reference pictures
- The wall: its height compared with the NPCs, the sharpened wooden stakes, the gate opening
  and whether the wall is lit by torches (orange) against a blue night.
- The huts and tents: roof colour and shape, how close they stand to the paths, doors that
  face the path.
- The torches: how tall, where they stand along the paths, the size and colour of their light.
- The notice board and letter poles: size against Bestel.
- The overall colour: the town is darker and bluer than the sand beach at the edges and lit
  orange around the torches.
- Which way each NPC faces and what it stands next to.
- Frames from a different league build can show extra props (pipes, banners, Atlas-era
  decorations): ignore them.

## Search queries for gameplay screenshots
- `path of exile lioneye's watch town`
- `path of exile lioneye's watch nessa stash`
- `path of exile lioneye's watch tarkleigh`
- `path of exile lioneye's watch waypoint`
- `path of exile act 1 town night torches palisade`
- `poewiki Lioneye's Watch` (wiki pictures of the map and the NPC places)
- YouTube: "Path of Exile Act 1 Lioneye's Watch" and "Path of Exile Act 1 speedrun town portal"
  then `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` and
  `frames <id> <start> <end> [every]`. The video `7sCFij0umto` (used for the Strand in 077's
  work) may also show the town at its start or end: check before searching further.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
