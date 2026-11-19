# Reference: the minimap (PoE 1)

Status of each fact: **verified** (with the game file it came from) or **unverified** (with
why). The UI atlas index is `C:\Projects\poe-extract\out\ui\uiimages1.txt`; pieces were
listed on 2026-11-18 with `cut_ui_piece.py --find`. No game table gives the minimap's scale
or reveal radius, so those are unverified and the reviewers judge them from screenshots.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | PoE 1 has a minimap drawn in the top right corner of the screen, showing the explored part of the area around the player (fog of war), and a full-screen overlay mode (out of scope here) | **unverified** from files (layout seen in gameplay); wiki describes the minimap and overlay | https://www.poewiki.net/wiki/Minimap |
| F2 | Corner map art at 1080p: `CornerMapBackground` 402×402 (`InGame/9.dds`) and `CornerMapForeground` 402×402 (`InGame/12.dds`). The `4K/` copies are 543×543: ignore them, the game is drawn at 1920×1080. Not yet in `resources/poe`: cut them with `cut_ui_piece.py resources/poe/ui/hud CornerMapBackground CornerMapForeground` | verified (names and sizes). **Unverified**: what they look like and whether the default minimap uses them (they may only be used by the "corner" mode), look at the cut pictures first | `uiimages1.txt` |
| F3 | The minimap is centred on the player and scrolls as the player moves; the explored area is kept for the whole stay in the area and is remembered when the player comes back to the same instance | **unverified** (gameplay knowledge, wiki) | https://www.poewiki.net/wiki/Minimap |
| F4 | Scale: about one minimap pixel for several world units, so the minimap shows roughly the area of one or two screens around the player. Suggested here: 1 minimap pixel per 1 tile (32 world px), i.e. about 12×12 tiles in a 402-px frame at 3 px per tile (**estimate**: pick what looks right; keep it fixed) | **unverified** (estimate) | — |
| F5 | Reveal radius: PoE reveals roughly what the screen shows; suggested here 14 tiles (about 450 world px), a bit over the half-height of the screen (540 px) is also fine | **unverified** (estimate) | — |
| F6 | Colours: the in-game minimap draws walkable ground as light/white-grey lines and walls as dark; water is not special. In this project use three clear colours: floor light, rock dark grey, water blue, all with some transparency | **unverified** (art choice) | — |
| F7 | Key: Tab cycles the overlay map mode in PoE 1 (the minimap is a separate toggle in the options); this project has no Tab use yet | **unverified** | https://www.poewiki.net/wiki/Minimap |
| F8 | Zone grid in this project: `resources/maps/twilight_strand.map`, 455×300 tiles of 32 px (`ZoneMap`; `.`/`#`/`~`/`P`/`E`), walkable test `ZoneMap.isWalkable`, tiles `ZoneMap.tileAt` | verified (repo files) | `resources/maps/twilight_strand.properties` |

## What to look for in reference pictures
- Where the minimap sits (top right, how far from the edges, its size compared to the
  screen) and how far the explored part reaches around the player.
- That unexplored space is empty or dark, and explored space is clearly drawn.
- The player marker (small and bright, at the centre).
- Whether the frame is drawn over the map or the map shows with transparency.

## Search queries for gameplay screenshots
- `path of exile minimap top right corner screenshot`
- `path of exile corner minimap act 1 twilight strand`
- `poe 1 mini map overlay options`
- `path of exile map fog of war explored minimap`
- YouTube: "Path of Exile act 1 league start" (look at the top right corner).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
