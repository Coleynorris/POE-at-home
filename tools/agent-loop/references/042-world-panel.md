# Reference: the world panel, area pins and waypoints (PoE 1, Act 1)

Status of each fact: **verified** (game table / atlas row) or **unverified**. The game data wins over the wiki.
Atlas index: `C:\Projects\poe-extract\out\ui\uiimages1.txt`; find pieces with
`python -X utf8 C:/Projects/poe-extract/scripts/cut_ui_piece.py --find "WorldPanel"` (ignore the `4K/` and
`Console/` copies).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Act 1 has nine waypoints: Lioneye's Watch (`1_1_town`, r4), The Coast (`1_1_2`, r6), The Submerged Passage (`1_1_4_1`, r11), The Ledge (`1_1_5`, r12), The Climb (`1_1_6`, r13), The Lower Prison (`1_1_7_1`, r14), Prisoner's Gate (`1_1_8`, r16), The Ship Graveyard (`1_1_9`, r17), The Cavern of Wrath (`1_1_11_1`, r19). Every other Act 1 area has none | verified | `worldareas.HasWaypoint` (`lookup.py worldareas HasWaypoint==True --cols Id,Name,AreaLevel`) |
| F2 | Area levels shown on the hover label: Strand 1, Coast 2, Tidal Island 3, Mud Flats 4, Fetid Pool 5, Submerged Passage 5, Flooded Depths 6, Ledge 6, Climb 7, Lower Prison 8, Upper Prison 9, Prisoner's Gate 10, Ship Graveyard 11, Ship Graveyard Cave 12, Cavern of Wrath 12, Cavern of Anger 13. The town's row says level 13 (a table quirk: towns show no level) | verified (table); **unverified** which of these the game prints on the pin label, and in what wording ("Area level 2" is this project's) | `worldareas.AreaLevel` rows 4-20 |
| F3 | The Act 1 map picture is `WorldPanelMapAct1`, 903×571 (the plain atlas piece; TODO.md rounds to 902×570); the 4K copy is 1219×771. Other pieces (plain, 1080p): `WorldPanelTownPinIcon`, `WorldPanelTownHighlightedPinIcon`, `WorldPanelActivatedWaypointPinIcon`, `WorldPanelActivatedWaypointHighlightedPinIcon`, `WorldPanelVisitedWaypointPinIcon`, `WorldPanelVisitedPinIcon`, `WorldPanelRevealedPinIcon` (all 48×48), `WorldPanelPlayerIcon` 26×45, `WorldPanelConnection` 24×13 (+ `…Highlighted` 24×13, `…Fade` 24×13), `WorldPanelBrokenConnectionIcon` 23×23, `WorldPanelQuestListBackground` 946×131, `WorldPanelQuestFrame` / `WorldPanelOptionalQuestFrame` 104×107, `WorldPanelWaypointIcon` 32×37, `WorldPanelDivider` 29×106, `WorldPanelTownPortalIcon` 30×33, `HUDWorldPanelNormal/Hover/Down` 47×45 (the HUD button) | verified (sizes read from the index). Highlighted twins exist only for the town and the activated waypoint pin; the visited, visited-waypoint and revealed pins have none: brighten the normal one | `uiimages1.txt`; `cut_ui_piece.py --find "WorldPanel"` |
| F4 | `WorldPanelWaypointPinEclipse` 85×85 is a glow ring behind a pin (probably the current-area or hovered effect) | piece verified; **unverified** use | `uiimages1.txt` |
| F5 | Pin meaning: town pin = the act's town; activated waypoint pin = a waypoint the character has activated (travel allowed); visited waypoint pin = a waypoint area that was entered but whose waypoint is not activated; visited pin = entered, no waypoint (or not a waypoint target); revealed pin = known but never entered | names from the art; the meaning is **unverified** (look at gameplay pictures: grey/dim pins for never-visited areas, coloured ones for visited) | `uiimages1.txt` piece names; W:Waypoint |
| F6 | Waypoints are activated by walking to the stone and clicking it once; after that the character can travel to it from any other waypoint stone, free of charge, forever (per character). The world panel opens when the stone is clicked and lists the activated waypoints of the act (and of earlier acts, through tabs) | wiki; **unverified** here, not looked up in a table (read W:Waypoint) | https://www.poewiki.net/wiki/Waypoint |
| F7 | The town's waypoint: the character can use it as soon as it is in town (it is activated on arrival). | **unverified** (gameplay memory; check a first-time Lioneye's Watch video) | — |
| F8 | The world panel can be opened with the key U (default binding) anywhere, but then travel is not possible: clicking a pin does nothing | the key is `U` in this project's plan (TODO D08); **unverified** whether the game allows clicks to travel when opened by key (it does not, from memory: travel needs a waypoint stone or a portal) | W:Waypoint, gameplay |
| F9 | Travelling by waypoint loads the target area: a new instance of the area (monsters reset) unless the instance still exists. This project uses D13 (keep 5 areas, 10 minutes) | decision D13 (project); the game's own instance lifetime is not in the tables | TODO.md D13 |
| F10 | The Twilight Strand has `MapNoPortals`, and the Strand cannot be entered again from the town; it is not a waypoint target | verified for the mod (T:worldareas r5 area mods, C08) | TODO.md C08 |
| F11 | Pin positions on the map picture are not in the dumped tables (a `mappins` table may exist but was not dumped; `lookup.py --dump worldpanelpins` found nothing) | **unverified**: place pins by eye on the picture | — |
| F12 | The quest list under the map shows each active quest with its frame (main quest frame, optional quest frame) and its current state text | layout **unverified**; quest names and texts come from `resources/quests.txt` (T:queststates) as for C06 | TODO.md C06; `WorldPanelQuestListBackground` |

## What to look for in reference pictures
- The map picture: the coast, the beach to the left, rivers and caves, the prison tower; where each named area
  sits on it (use it to place the pins; Act 1 areas are labelled on the art in some versions).
- The pins: their size relative to the map (48 px on a 903 px picture), which icon each state uses, whether
  never-visited pins are dim, and the glow ring around the pin under the cursor or the current one.
- The player icon: a small figure above the current area's pin.
- Lines between pins: short repeated dash pieces (`WorldPanelConnection`) laid along the link; highlighted when
  the link touches the hovered pin (**unverified**).
- The quest list under the map: background strip, quest frame icons, text colour and size.
- The panel's position: docked to the left, the inventory-free side; the title bar.

## Search queries for gameplay screenshots
- `path of exile world panel act 1 waypoint map screenshot`
- `path of exile waypoint panel lioneye's watch the coast pin`
- `poe 1 act 1 world map panel quest list`
- `path of exile activated waypoint pin icon world panel`
- `poewiki Waypoint` (https://www.poewiki.net/wiki/Waypoint) and `poewiki Act 1 map`
- YouTube: "Path of Exile Act 1 waypoint travel" (pause on the open panel).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
