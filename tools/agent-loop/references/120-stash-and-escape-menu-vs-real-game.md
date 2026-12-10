# Reference: the stash window and the Escape menu (PoE 1)

Status: **verified** (the game's atlas, the project's own constants) or **unverified**. Continues
`119-character-panel-vs-real-game.md` (same method). No data table gives a window's layout, so no table
row is cited here.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The stash's backing is three pieces, `StashTabBackingPieceTop`, `...Middle`, `...Bottom`, each 997x92 atlas pixels (InGame/13.dds). The title plate is `PanelTitleBar` (970x124, Common/1.dds). | verified | `cut_ui_piece.py --find "StashTab\|PanelTitleBar"`, run this session |
| F2 | The project draws the stash at the side-panel scale 0.68, so it is 997 x 0.68 = 678 px wide (`StashPanel.WIDTH`). The vendor's real window uses the same 0.68 (spec 116). | verified (project constants) | `StashPanel.java` lines 33-35 |
| F3 | The atlas has no plain stash tab piece; the project uses the vendor's `BuySellTabActive` Left / Middle / Right (83x61) and the name "1" as a placeholder. The `Deepwater/StashTabLabel*` and `StashTabButton*` pieces belong to the Deepwater league: do not use. | verified (atlas); the real tab's piece and name **unverified** | `StashPanel.java` lines 38-45; `--find` output |
| F4 | The real stash grid has 12 columns x 12 rows of the bag's cell size, framed by a thin line; the first tab of a new account is named "1" (wiki's Stash page). | **unverified** here (wiki + play memory) | poewiki.net `Stash` |
| F5 | The Escape menu is a small panel in the middle of the screen with a title and stacked buttons; the exact labels, their order and their count (Resume, Options, Log Out / Exit to Character Selection, Exit) are **unverified**. | **unverified** | to be read from frames |
| F6 | The menu has no close X (the project's code says so; the real one is **unverified**). | **unverified** | `EscapeMenu.java` line 114 |
| F7 | Piece sizes for the menu's button: `ButtonBackground` 269x73, `ButtonBackgroundTwo` 579x69, `ButtonBackgroundThree` 897x91, `ButtonGenericNormalLeft/Right` 32x58 / 31x58 (Common). Which of them the real menu uses is **unverified**. | atlas verified; use **unverified** | `--find "Button"` run this session |

## What to look for in reference pictures
- Stash: the window's left and top edge on a 1920x1080 still, the title's text and colour, the tab's name
  and shape, the grid's first and last cell, the frame line colour, and whether the inventory is open on
  the right.
- Menu: the panel's edges, the title (is there one?), the number of buttons and their labels in order,
  the button piece and its letter colour (normal and hover), the gap between buttons.

## Search queries for gameplay frames
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile stash tab first time act 1 Lioneye's Watch"`
- `... search "path of exile new account guide stash inventory 1080p"`
- `... search "path of exile escape menu options exit to character selection"`
- `... search "path of exile act 1 Twilight Strand first minutes"`, then `frames <id> <start> <end> [every]`.
- Web: poewiki.net/wiki/Stash.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- none yet.
