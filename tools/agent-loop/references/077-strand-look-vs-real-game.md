# Reference: how The Twilight Strand looks in PoE 1

Status of each fact: **verified** (with the game table or file it came from) or
**unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Twilight Strand is `Id` `1_1_1`, area level 1, no waypoint, not a town, leads to Lioneye's Watch; area mod `MapNoPortals`; tags `no_tempests`, `area_with_water`; loading screen `Art/Textures/Interface/LoadingImages/Act1.dds` | verified | `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py worldareas Id==1_1_1` → `_row` 5 |
| F2 | Three layouts exist, picked at random per instance: `TwilightStrand4/5/6` (`macro_beach4/5/6.tgr`) | verified | `lookup.py topologies Id=TwilightStrand` → rows 0–2 |
| F3 | The area's environment (sky, fog, ambient light colours) is `Metadata/EnvironmentSettings/1_1_1.env`, from `environments` row `1_1` (`_row` 3). The file's colours are **not read yet**: unpack it with `poe_data_tools` and read them before tuning `ambient=14,24,60,70` (the project's present value, picked by eye) | path verified, values **unverified** | `lookup.py environments Id==1_1` → `Base_ENVFile` |
| F4 | The bosses: Hillock is the area's boss (`ZombieBossHillockNormal`), standing near the exit to town | verified | worldareas r5 `Bosses_MonsterVarietiesKeys` |
| F5 | The real beach is a long diagonal strip at night/dusk: dark blue-grey sky, wet dark sand, shallow water at one side with white foam lines, wreck timbers and ship pieces, rocks, dead vegetation, scattered barrels; the Large Chest lies about half way, the Dying Exile near the start | verified from play, **unverified** in writing | W:The_Twilight_Strand_(Act_1), gameplay video |
| F6 | The decorations are placed by the layout's room files (`.arm`) and read by `place_doodads.py`; the beach's art folder in the game files is `art/models/terrain/beach/` (and `art/textures/terrain/beach/` for ground), already used for `resources/poe/doodads/beach/` | **unverified** (folder names: check `out/all_files.txt`) | project spec 039 |
| F7 | The project draws at 1920×1080 internal resolution (D7). The real zoom is not in the tables: measure the player's height in the video frame instead of trusting any number. A Marauder at the project's 80 px per metre sprite scale is about 144 px if 1.8 m tall (the 1.8 m is itself **unverified**) | **unverified** (measure the video frame) | project settings |
| F8 | Camera: PoE 1's camera is fixed at an angle above the ground, with a fixed zoom, no player zoom control; the project's sprites use a camera 45° above the ground and the overlay's diagonal view (D16) | verified (D16), **unverified** (zoom value) | TODO.md D7, D16 |
| F9 | Dark edges: the real game fades the far edge of the visible area to black/fog; the light is brightest around the player. Whether the project's "darkness" matches is what AC5 tests | **unverified** | gameplay video |

## What to look for in reference pictures
- **Ground**: the sand's colour (wet dark brown-grey vs. dry lighter), whether texture
  repeats, small stones and shell details, the shoreline's wet band and foam.
- **Water**: colour (dark teal-blue), transparency over sand, the wave line, foam, any
  reflection of light.
- **Cliffs**: how tall they look, the lit top edge and the dark side, rock texture,
  vegetation on top.
- **Decorations**: wreck planks and ship ribs, rocks, dead grass and weeds, barrels,
  driftwood piles; their density near the start vs. near Hillock; the Dying Exile and the
  Large Chest with their surroundings.
- **Light**: overall brightness and blue tint, the pool of light near the player and the
  darker edges, any sky glow.
- **Zoom**: the player's height in pixels; how many player-heights fit across the screen;
  compare with a barrel or the chest as a known object.
- Pictures with the minimap/overlay on top of the world, mods, or Atlas/Path of Exile 2
  footage (PoE 2 also has a beach by this name: do not use it) do not count.

## Search queries for gameplay screenshots
- `path of exile twilight strand walkthrough`
- `path of exile act 1 twilight strand hillock`
- `path of exile 3.x act 1 speedrun twilight strand`
- `poe twilight strand dying exile start`
- `poe twilight strand large chest support gem`
- `poe twilight strand screenshot` (wiki picture via `web-cache.py`)
- YouTube: "Path of Exile 1 Act 1 Twilight Strand no commentary 1080p" (frames of the
  start, the exile, the chest, Hillock and the gate to town).
- Use `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` then
  `frames <id> <start> <end> [every]`; write the video id and time of each frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
