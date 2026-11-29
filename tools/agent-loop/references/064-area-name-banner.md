# Reference: the area name shown on arrival (PoE 1)

Status of each fact: **verified** (game file / repo file) or **unverified** (with why). No game table gives
the banner's font, position or timing; the reviewers judge them from gameplay pictures.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | On entering an area PoE 1 shows the area's name in large letters in the upper middle of the screen, which fades away after a few seconds (about 3 s); the game is not paused | **unverified** (gameplay knowledge; no file or wiki number) | https://www.poewiki.net/wiki/Area |
| F2 | Area names come from T:worldareas `Name`: `1_1_1` row 5 "The Twilight Strand", AreaLevel 1, `IsTown` false, `HasWaypoint` false; `1_1_town` row 4 "Lioneye's Watch", `IsTown` true, `HasWaypoint` true (AreaLevel 13 in the table) | verified | `lookup.py worldareas Id==1_1_1` and `Id==1_1_town`, 2026-11-28 |
| F3 | The top-right of the HUD shows the area name; "Monster Level: N" there appears in the overlay display modes (TODO G02). This project already draws "Monster level: N    Monsters left: M" under the zone name at all times; left unchanged here | **unverified** for the real game; verified for the repo | `src/Exile/ZoneScene.java` (`drawHud`, `CORNER_LINE_Y`) |
| F4 | The title is drawn in the game's title font (Fontin Smallcaps), light gold/cream, with a thin ornament; exact size, colour and fade curve unknown | **unverified** | gameplay footage only |
| F5 | UI atlas pieces that might serve as the line decoration: `SectionHeading` 960x79 (`InGame/13.dds`), `FloatingTitleBar` 964x163 and `PanelTitleBar` 970x124 (`Common/1.dds`). None is known to be the area title's art; using one is optional | the pieces exist (verified); their use here is **unverified** | `cut_ui_piece.py --find "(Area\|Zone\|Title\|Banner\|Heading)"`, 2026-11-28 |
| F6 | The project updates 60 times per second, so 3 s = 180 updates (the existing `OPEN_LINE_UPDATES` 240 = 4 s) | verified (repo) | `src/Exile/ZoneScene.java` |

## What to look for in reference pictures
- Where the title sits: upper middle, well above the character; roughly a fifth to a quarter of the way down.
- Its size against the screen (letters about 3-4 % of the screen height) and its colour (pale gold/cream).
- That the world and HUD stay normal under it (nothing is dimmed).
- How it fades (in, hold, out) and that it is gone after about 3 to 4 seconds.
- The corner lines at the same moment: the area name small at the top right.

## Search queries for gameplay screenshots
- `path of exile 1 entering area name text top of screen the twilight strand`
- `path of exile area name popup large text enter zone act 1`
- `poe lioneye's watch arrival area title screenshot`
- YouTube: "Path of Exile Act 1 start The Twilight Strand" (first seconds after the loading screen) or a
  Lioneye's Watch arrival; frames with `tools/agent-loop/video-frames.py` (write the video id and time used).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
