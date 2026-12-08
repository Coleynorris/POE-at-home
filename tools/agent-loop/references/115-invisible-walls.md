# Reference: blocked places must show why in PoE 1

Status of each fact: **verified** (with the game table or file it came from) or
**unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Twilight Strand is `Id` `1_1_1` (row 5), Lioneye's Watch `1_1_town` (row 4). Both are in scope; no other zone has a map yet | verified | `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py worldareas Id==1_1_1`, `Id==1_1_town` |
| F2 | In PoE 1 the player never stops at a place that shows nothing: the edge of the walkable ground is a cliff face, a rock wall, a building, a palisade, a ship timber, a big rock, or deep water (the player stops at the water's edge where it turns deep). Seen in every Act 1 frame; no table lists it | **unverified** in writing (judge from frames) | gameplay video, W:The_Twilight_Strand_(Act_1) |
| F3 | The layout's walkable shape comes from the layout's `.tgm`/tile data, not from the picture; the project instead uses an overlay screenshot (D16) converted by `overlay_to_map.py`, so a cell's tile letter and the terrain picture can disagree. That is the likely cause of an invisible wall: tile `#` where the picture shows sand, or sand where the tile says rock | cause **unverified** (to be found by the audit) | TODO.md D16, `ZoneMap`, `Terrain` |
| F4 | How the project blocks: `ZoneMap.isWalkable` (tile grid, 32 px), `Terrain.isSand` (smooth terrain picture, used by `Ground` for creatures), solid `Decoration` footprints (`ZoneObjects.isBlocked`) and the `PathFinder` grid of 24 px cells (`PathFinder.CELL`), built from the terrain and the solid objects. A body of 12 px must fit at a cell centre | verified | `src/Exile/PathFinder.java`, `Ground.java`, `ZoneObjects.java`, `ZoneMap.java` |
| F5 | The Strand's gate has a palisade, a ramp and torches (already drawn, spec 075); the town's beach exit has a gate and ramp. The Strand is bounded by cliffs with height (spec 039) | verified (project), real look **unverified** | `resources/maps/twilight_strand.properties` (`exitArt`, `exitGround`), real pictures below |
| F6 | The beach's wall and rock models are in the game's `art/models/terrain/beach/`; the project already exports from there (`resources/poe/doodads/beach/`) | folder **unverified** (check `out/all_files.txt`) | spec 039 / 077 |

## Real pictures on this PC (open with Read; real PoE 1, 2560×1440)
- `C:\Projects\poe-extract\doorway_twilightstrand_to_town.png`: the Strand's palisade, ramp
  and torches at the town exit.
- `C:\Projects\poe-extract\doorway_town_to_twilightstrand.png`: the town side of the same way.
- `C:\Projects\poe-extract\lioneyes_watch.png`: the town.
- `C:\Projects\poe-extract\map_screenshot.png`: the Strand's overlay map (where the
  walkable ground is, shown as the lit shape).
- `C:\Projects\poe-extract\HUD screenshot.png`: a real frame with the world behind it.

## What to look for in reference pictures
- At the start of the Strand: what is on the right of the wake-up spot (cliff, rocks,
  wreck wall, water?). Is the ground there walkable, or is there a visible wall?
- The side edge of the beach: height of the cliff, its lit top lip, its dark side, rock
  texture, grass on top.
- Where beach meets sea: the player walks through shallow water; deep water is darker.
- Around buildings in the town: wall bases, fences, stairs and where the ground stops.
- Gaps: any open-looking ground that the real player is stopped from walking on (rare).

## Search queries for gameplay screenshots
- `path of exile twilight strand start wake up beach`
- `path of exile act 1 twilight strand walkthrough 1080p`
- `path of exile lioneye's watch town walkthrough`
- `path of exile act 1 start twilight strand nessa dying exile`
- `path of exile 3.x act 1 speedrun twilight strand`
Use full-screen, base-game PoE 1 footage; PoE 2 has a beach with a similar name: do not
use it. Frames: `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` then
`frames <id> <start> <end> [every]`.

## Numbers used by the spec
- Grid: 24 px cells (`PathFinder.CELL`), a 12 px body must fit; 8-neighbour grouping.
- AC5's 25-point colour limit and AC7's "+5 cells" are tolerances set for video
  compression and for edge cells, not game data (**unverified** as a measure of "looks like
  a wall"; the reviewers judge the shots).
- No count of invisible places is known in advance; AC2 only requires ≥ 1 in the Strand
  before the fixes (the user saw one at the spawn, TODO.md QA09).
