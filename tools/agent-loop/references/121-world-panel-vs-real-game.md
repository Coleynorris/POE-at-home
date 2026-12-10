# Reference: the world panel (PoE 1)

Status: **verified** (the game's atlas and string table, the project's own constants) or **unverified**.
Continues `120-stash-and-escape-menu-vs-real-game.md` (same method). No data table gives a window's layout.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The map pictures are 903x571 atlas pixels, one per act (`WorldPanelMapAct1` ... `Act11`). The quest strip `WorldPanelQuestListBackground` is 946x131, the quest frames `WorldPanelQuestFrame` / `WorldPanelOptionalQuestFrame` 104x107, the pins (`...TownPinIcon`, `...ActivatedWaypointPinIcon`, `...VisitedWaypointPinIcon`, `...VisitedPinIcon`, `...RevealedPinIcon`) 48x48, the player's figure `WorldPanelPlayerIcon` 26x45, the dashed link `WorldPanelConnection` 24x13. | verified | `cut_ui_piece.py --find "WorldPanel"`, run this session |
| F2 | The panel's title is "World": `clientstrings` r191 `WorldPanelTitle`. | verified | `lookup.py clientstrings Id=WorldPanel` |
| F3 | The act label is "Act {0}" (r192 `WorldPanelAct`) and "Part {0}" (r193 `WorldPanelPart`). Whether the Act 1 frame shows "Act 1" on the panel, and where, is **unverified**. | string verified; use **unverified** | same |
| F4 | A pin's hover popup uses `WorldPanelPinPopupMonsterLevel` = "Monster level: {0}" (r742), `WorldPanelPinPopupClickToTravel` = "Click to travel to {0}" (r741) and, for a town, `WorldPanelPinPopupTown` = "Town" (r743). Which lines a pin shows when (the area's name first? the click line only for a waypoint you can travel to?) is **unverified** until a frame shows it. The project shows the name and "Area level N" now (`WorldPanel.labelOf`), so the wording differs from r742. | strings verified; layout **unverified** | same |
| F5 | The Coast is area level 2 (`worldareas` r6, `AreaLevel`; R4 of the plan), the Mud Flats level 4 (r8), the town (`1_1_town`, r4) has none shown. | verified | `lookup.py worldareas Id==1_1_2` etc. (R4 in the plan) |
| F6 | The project draws side panels at 0.68 of the atlas size (`WorldPanel.PICTURE_SCALE`): the map is 903 x 0.68 = 614 px wide, 571 x 0.68 = 388 px high; the strip 643 x 89 px. | verified (project constants) | `WorldPanel.java` lines 40-50 |
| F7 | The real panel's map is drawn at the atlas size scaled to the panel's width; whether the real window is 0.68 of the atlas pieces on a 1080p screen is **unverified**. | **unverified** | to be read from frames |

## What to look for in reference pictures
- The window's left, top and right edge on a 1920x1080 still; the title text and its colour.
- The map's box, the town pin and the two next pins of the coast (their centres), the dashed links, the
  player's figure over the town pin.
- The quest strip under the map: how many names it shows, their colour, whether "(Optional)" and a gold
  "Quest Complete" follow a name, the quest frame and the text beside it.
- A hover popup on a pin: its lines (area name? "Monster level: N"? "Click to travel to ..."), box colours.
- An act label ("Act 1") or tabs near the title.

## Search queries for gameplay frames
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile world panel act 1 waypoint map hover monster level"`
- `... search "path of exile act 1 walkthrough waypoint world map quest list 1080p"`
- `... search "path of exile quest tracker world screen act 1 Lioneye's Watch"`, then
  `frames <id> <start> <end> [every]`.
- Web: poewiki.net/wiki/World_screen (page name **unverified**), poewiki.net/wiki/Waypoint.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- none yet.
