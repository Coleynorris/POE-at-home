# Reference: area transitions drawn in the world (PoE 1)

Status of each fact: **verified** (with the file or table) or **unverified**. **The game data
wins** over the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | In PoE 1 an area change is a world object the player clicks (a gate, door, stairs, cave mouth, path arch). Hovering it shows the name of the area behind it. They are placed by the area's layout, not by the quest | verified from play; the label is already built (spec 026) | gameplay; W:Area_transition |
| F2 | Game files that look like the beach and town transitions: `Metadata/Terrain/Beach/Transitions/beachtown_south_entrance_area_transition.ao` (skinned mesh `Art/Models/Terrain/Beach/areatransitions/southentrance/beachtown_south_entrance_area_transition.sm`, skeleton `.ast`, animation named `open` with the sounds `Shore_Door_1.ogg` at 0.07 s and `Shore_Door_2.ogg` at 0.93 s: a door that opens in about one second); the tile sets `beachtown_south_entrance.tdt`, `beachtown_south_entrance_part2.tdt`, `beachtown_north_entrance.tdt` / `_v2.tdt`; the town graph `Metadata/Terrain/Act1/Town/graphs/beachtown.dgr`; the quest object `Metadata/QuestObjects/SouthBeachTownEntrance.ot`; the town pieces under `Metadata/Terrain/Beach/town_v2` (`beachencampment_v01_01.tdt`) and `town_v3` | **unverified** which file is the Strand's gate and which are the town's two exits: the names fit ("beach town south entrance"), nothing in the tables links an exit to its object. The implementer reads the `.tdt` / `.ot` / `.dgr` / `.arm` files to confirm, and logs "matched by name only" if it cannot | `C:\Projects\poe-extract\out\all_files.txt`, `out\json\metadata\terrain\beach\transitions\` |
| F3 | `areatransitioninfo` (T:areatransitioninfo, 120 rows) holds the cut-scene animations and ground pieces played when travelling between areas (for example row 0, `1_4_7` to `1_5_1`, `SlavePensIntroGround`). It does **not** hold the doors' objects. Check `StartingArea==1_1_1` and `1_1_town`: no row was found for them in this dump | verified (empty for Act 1's start) | `lookup.py areatransitioninfo StartingArea==1_1_town` |
| F4 | The Strand's gate to town is closed until Hillock is dead; the gatekeeper then calls "You finally got the biggun!" | project data from spec 026, the shout is **unverified** (not in `npctextaudio`) | `twilight_strand.properties`, W:Hillock |
| F5 | Sprite scale of this project: 80 px per metre, camera 45° above the ground, 1920×1080 | project setting (barrel, chest: specs 023, 073) | TODO "Sprite settings" |
| F6 | Whether the real gate shows a closed and an open look, or only one door animation, is not in the tables. The `.ao` has an `open` animation, so first and last frame are used | **unverified** reading | F2 |

## What to look for in reference pictures
- The Strand: the end of the beach after Hillock, the gate's size relative to the character,
  its look closed (before the fight, seen from the beach) and open.
- Lioneye's Watch: the two ways out, the beach side and the path up to The Coast (the
  stairs / arch behind Bestel), how big they are next to the NPCs.
- Whether the exit is lit differently from its surroundings (a glow, a path of light).
- Which way the gate faces the camera.

## Search queries for gameplay screenshots
- `path of exile twilight strand gate lioneye's watch hillock killed`
- `path of exile lioneye's watch town map exits coast`
- `poe 1 lioneye's watch beach entrance door`
- `poewiki Lioneye's Watch` and `poewiki The Twilight Strand (Act 1)` (map pictures)
- YouTube: "Path of Exile Act 1 Hillock gate open" (use `tools/agent-loop/video-frames.py`,
  write the video id and time of each frame used)

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
