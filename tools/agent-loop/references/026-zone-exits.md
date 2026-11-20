# Reference: zone exits, loading screens, the Strand gate (PoE 1)

Status per row: **verified** (game data on this PC) or **unverified**. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Twilight Strand is `1_1_1` (row 5), level 1, connects to `1_1_town` only; Lioneye's Watch `1_1_town` (row 4) connects to `1_1_1` and `1_1_2` (The Coast); The Coast `1_1_2` connects to the town, `1_1_3` and `1_1_2a` | verified | `lookup.py worldareas Id==1_1_1`, `Id==1_1_town`; `resources/areas/act1.areas` |
| F2 | Loading pictures: the Strand `Art/Textures/Interface/LoadingImages/Act1.dds`; the town `Art/Textures/Interface/LoadingImages/LionEyesWatch.dds`. They are not under `C:\Projects\poe-extract\out` yet: extract with `poe_data_tools.exe` (see its `--help`; read-only, PoE closed), then convert DDS to PNG | names verified, extraction command **unverified** | T:worldareas r4, r5 `LoadingScreens` |
| F3 | The Strand has the area mod `MapNoPortals` (stat `map_disable_portal_use`): portals cannot be used there | verified | `lookup.py mods Id==MapNoPortals`; T:worldareas r5 `ModsKeys` |
| F4 | From play, you reach the town from the Strand through the gate after Hillock and do not walk back: the Strand is not entered again from the town. The wording of the "cannot go back" line is not in the tables | **unverified** | W:The_Twilight_Strand_(Act_1) |
| F5 | While Hillock lives the way to the town is blocked; his death sets the quest flag `a1q1-KilledHillock` (T:queststates r1). The gatekeeper's shout "You finally got the biggun!" is on the wiki (W:Hillock) but `lookup.py npctextaudio Text=biggun` found nothing. "The gate is closed" is the plan's guess | **unverified** | W:Hillock |
| F6 | Hovering an exit shows the destination area's name as a label near the cursor (e.g. "Lioneye's Watch"); clicking walks there, then the loading screen shows. Exact style and position | **unverified** | gameplay |
| F7 | Loading screen: a full-screen concept-art picture of the act, the area name at the bottom. Exact text and layout | **unverified** | gameplay |
| F8 | Instances: D13 keeps the last 5 areas, each expiring 10 minutes after the player leaves; towns never reset | verified (project) | TODO D13, `InstanceCache` |
| F9 | The player arrives at the entrance that matches the area he came from | **unverified** | gameplay |

## What to look for in reference pictures
- The hover label over an area exit (the area's name only, no "Exit to").
- A loading screen: big picture of the act (Act 1: a dark shipwreck coast), the area name at the bottom.
- The player next to the entrance right after the load, the camera centred on him.
- The closed gate at the end of the Strand before Hillock dies, and the open one after.

## Search queries for gameplay screenshots
- `path of exile twilight strand hillock gate open lioneye's watch`
- `path of exile loading screen act 1 "Lioneye's Watch"`
- `path of exile area exit hover name tooltip`
- `poewiki The Twilight Strand (Act 1)` and `poewiki Hillock`
