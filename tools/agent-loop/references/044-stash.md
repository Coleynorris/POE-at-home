# Reference: the stash (PoE 1)

Status of each fact: **verified** (game table and row, or the piece list of the UI atlas) or **unverified**
(why). Tables are the ones dumped from the local install (`tools/agent-loop/GAME_DATA.md`), read with
`lookup.py`; pieces with `cut_ui_piece.py --find`. **The game data wins** over the wiki. The wiki page is W:Stash
(https://www.poewiki.net/wiki/Stash); it was not fetched while writing this file, so every wiki-only statement
is marked **unverified**.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A town has a stash that the player opens by clicking it; it holds items and is shared by all the account's characters in a league (the TODO's reading: "shared by all characters and kept forever") | **unverified** (wiki not fetched); this project: one shared stash for the player, kept for the whole session, saved later by S01 | W:Stash; TODO D10 |
| F2 | A normal stash tab is a **12 x 12** grid; "quad" tabs are 24 x 24; the game gives a new account 4 tabs. This project: one 12 x 12 tab | **unverified** (grid size known from play; no table with it was found) | W:Stash |
| F3 | The stash window opens on the left of the screen and the inventory opens at the same time on the right (as the vendor windows). Ctrl + click moves an item between the two; Shift + click is a stack split, not used here | **unverified** layout; seen in the user's own gameplay pictures of the vendor windows (`C:\Projects\poe-extract\tarkleigh_shop.png`, `inventory.png`) | gameplay pictures |
| F4 | UI art of the stash window: `StashTabBackingPieceTop`, `…Middle`, `…Bottom`, each 997 x 92 atlas pixels (`InGame/13.dds`). The three are already cut into `resources/poe/ui/common` and used by `UiPanel.plainBody`. The grid frame itself has no separate piece in the list; the cells are drawn like the bag's | verified (piece list) | `cut_ui_piece.py --find "(?i)stash"` |
| F5 | Other stash pieces that exist but are out of scope here: `StashTickBox` 54 x 54, `StashTick` 54 x 54, `ButtonStashLock…` 59 x 66, `ButtonStashPlus…` 53 x 53, `StashAffinity…`, `IconStashPanel` 113 x 60 (the menu icon) | verified (piece list) | same |
| F6 | The bag's grid is 12 x 5 cells (`Inventory.COLUMNS` / `ROWS`); the stash uses the same cell size so an item looks the same size in both. 12 rows must fit under the title at 1080 px: at the bag's on-screen cell (935 / 12 atlas px x 1080 / panel height) 12 rows are about 1.2 times the bag's 5-row grid height x 2.4, so check and scale the window to fit | verified from the code (`InventoryPanel.CELL`); the fit is a measurement for the implementer | `src/Exile/InventoryPanel.java` |
| F7 | In the town the stash is a chest by the wall at the top left of Lioneye's Watch; the overlay screenshot shows two chests there and the left one is the stash (position `stash=2109,589` in world pixels, taken from the overlay by eye) | position read from the user's overlay screenshot (`captures/1_1_town/overlay_1.png`); which model the game draws is **unverified**. The `chests` table has rows named "Stash" (r193 to r195, Victario's Stash quest chest, `victariostash_01.ao`) that are the Act 3 quest chests, not the town stash | `chests` r193–195; `lioneyes_watch.properties` |
| F8 | Ctrl + click on an item sends it to the other container's first free spot that fits it; if it does not fit, nothing happens. Stackable items (scrolls, shards) merge into stacks of the same kind first | **unverified** merge detail; the bag's existing rules (`Inventory.add`, `merge`) are the model | gameplay |
| F9 | Clicking the chest from afar walks the character to it first, then opens the window; moving far away closes it | **unverified** distance; the project closes at 400 px | gameplay |
| F10 | Hovering the stash shows its name "Stash" and the pointer changes | **unverified** exact look | gameplay |

## What to look for in reference pictures
- The stash window's position (left edge, top at the screen's top), its width compared with the screen, and that the
  inventory is on the right at the same time.
- The grid: 12 columns by 12 rows of square cells, the cell size compared with the bag's, the dark backing and the
  thin line frame around the grid.
- The title plate on top ("Stash"), the tab names under it (only one tab here), and the close button.
- How an item that is larger than one cell fills several cells; the highlight under the hovered item.
- The stash chest in town: size compared with the character, its colour, whether it lights up when hovered.

## Search queries for gameplay screenshots
- `path of exile stash tab 12x12 screenshot`
- `path of exile act 1 Lioneye's Watch stash location`
- `poe 1 stash and inventory open side by side`
- `path of exile stash chest town screenshot`
- YouTube: "Path of Exile Lioneye's Watch town tour" (pause on the stash).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
