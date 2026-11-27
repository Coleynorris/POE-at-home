---
id: 044-stash
title: Stash chest in Lioneye's Watch with a 12 by 12 stash window
todo_item: D10 The stash
reference: 044-stash.md
scenarios: stash_open, stash_move, stash_persist
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Lioneye's Watch has a **stash**: a chest by the top-left wall (the `stash=2109,589` mark of
`lioneyes_watch.properties`). Clicking it walks the player to it and opens the stash window docked to the
left edge, with the inventory open on the right. The stash is one tab of **12 x 12 cells**. Items move
between the bag and the stash by click as in the bag, and Ctrl + click sends an item across. The stash
content is kept when the player changes zone and comes back.

# Scope
1. **Data.** A `Stash` class (a grid like `Inventory`, 12 columns x 12 rows; reuse `Inventory` with
   a constructor taking the size, not a copy of it) owned by the game, not by the area instance, so it
   survives zone changes and instance expiry (D13). One tab only. A save file is **not** part of this
   item (S01 writes one later); keep the stash reachable from one place so S01 can serialise it.
2. **The chest in town.** A clickable stash object at the `stash` mark of the town map (read the mark from
   the map's properties; the other marks stay unused). Drawn with a chest sprite: reuse the Large Chest
   art of C05 or a doodad chest if one exists; if none looks right, a drawn closed chest is acceptable
   and the summary says why. Hover shows the label "Stash" (the label style of other clickable objects)
   and the pointer as clickable. A left click walks to it (as for NPCs and chests) and opens the window
   on arrival. Not placed in other areas.
3. **The window.** A `StashPanel` built on `UiPanel` (D01) with `plainBody` (the stash backing,
   `StashTabBackingPieceTop/Middle/Bottom`, already cut to `resources/poe/ui/common`), a title "Stash"
   on the title plate, a close button, docked to the left edge from y = 0 at the project's side-panel
   scale (68 %). The grid has 12 x 12 cells of the same size as the bag's cells, drawn with the same
   cell look as the bag; the grid must fit the screen height (1080 px): if 12 rows at the bag's cell size do
   not fit under the title, scale the whole window to fit and say so. The inventory opens at the same time
   on the right (as for the vendor window). Escape, the close button, walking away from the chest by more
   than 400 px, or closing the inventory closes both.
4. **Moving items.** Exactly the rules of the bag: a click on a stash item picks it up onto the cursor;
   a click on a free spot with an item on the cursor puts it down (it keeps its size; one item in the way is
   swapped onto the cursor; more than one in the way refuses); stackable items merge as in the bag.
   **Ctrl + click** on a bag item sends it to the first free spot of the stash, and Ctrl + click on a
   stash item sends it to the bag; if there is no room, nothing moves and one console line says so. An item
   put down at a spot where it does not fit is refused and stays on the cursor. Tooltips show on hover
   in the stash as in the bag (reuse `ItemTooltip`). Items taken from an equipment slot may also be put
   in the stash.
5. **Persistence.** The stash is not reset by `ExileGame.enter`, by the death screen or by the
   instance cache; entering a zone and coming back, or leaving town and returning through the loading
   screen, keeps every item at the same cell.
6. **Starting kit.** The stash starts empty. A testing key (the same debug key area as the testing kit; name
   it in the summary) may put the sample items used by the scenarios there; it is not a game feature.
7. **Click rule.** A click used by the stash window or the bag never moves the player (D01).

# Out of scope
- More than one tab, tab names and colours, the folder and affinity buttons, search ("Highlight Items"),
  the stash's currency tabs, quad tabs, the "+" button, public stash and trading.
- Saving the stash to disk (S01), the gold count, selling or buying (D07, D11).
- A stash in any other town, and the stash in the hideout.
- Sounds (S03).

# Acceptance criteria
- **AC1** `stash_open.png`: in Lioneye's Watch the chest is visible on the ground at the mark, with the label
  "Stash" shown on hover. A second shot shows the player standing next to it and both windows open:
  the stash on the left (title "Stash", dark grid of 12 x 12 cells, nothing outside the screen) and the
  inventory on the right, not overlapping each other.
- **AC2** `notes.txt` logs the stash size "stash = 12x12", the window's left, top, right and bottom pixel
  bounds (inside 0..1920 and 0..1080), and that a click on the chest from 600 px away
  logs a walk first and the window opening only on arrival ("opened on arrival = true").
- **AC3** `stash_move.png`: a 2 x 3 item (for example a body armour) has been moved from the bag into the
  stash by a click, and a one-cell item by Ctrl + click; both are drawn in the stash grid on the cells they cover,
  with the cursor free. The notes log each item's position before and after
  (e.g. "bag (4,1) -> stash (2,3)").
- **AC4** The notes log, for a stash that is full on the first rows: a Ctrl + click of a bag item that has no room
  leaves it in the bag ("no room = bag unchanged"); a put-down over two items is refused; a put-down over
  one item swaps it onto the cursor.
- **AC5** Ctrl + click on a stash item sends it to the bag's first free spot; the notes log the bag and stash
  item counts before and after (the sum stays the same).
- **AC6** `stash_persist`: the notes log the stash content (item name, column, row) before leaving town for the
  Strand's test exit or the Coast stand-in (as C08 does), after coming back through the loading screen, and after
  the instance cache has dropped the town's instance if it can (fake clock as in the D13 test); the three lists
  are equal ("stash survives zone change = true").
- **AC7** Hover over a stash item shows the same tooltip as in the bag (screenshot `stash_tooltip.png`); the
  grid cells under a hovered item are highlighted like the bag's.
- **AC8** Speed: while the stash and the inventory are open with 20 items in the stash, the average frame
  time over 300 updates stays under 16.7 ms and no frame goes over 50 ms in the frame in which the
  window opens.
- **AC9** The earlier scenarios still run: the inventory, vendor sell, town portal and zone exit scenarios end
  without an exception. The bag, equipment and flasks look unchanged in their screenshots.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `stash_open`: start in Lioneye's Watch with the testing kit; place the player 600 px from the chest; shoot the
  chest (`stash_chest.png`) and hover it (`stash_hover.png`); click it; wait for the walk and the window; shoot
  `stash_open.png`; log the bounds and "opened on arrival".
- `stash_move`: with the stash open, put a 2 x 3 item and a 1 x 1 item in the bag; move the first by click and the
  second by Ctrl + click (simulated mouse events through the panels, not direct calls); shoot `stash_move.png`;
  hover a stash item and shoot `stash_tooltip.png`; log positions; then the AC4 and AC5 cases with logs.
- `stash_persist`: fill the stash with three items, close it, leave through an exit and come back (or enter the
  stand-in area), log the three contents of AC6, shoot the town again with the stash reopened
  (`stash_persist.png`); log the frame-time numbers of AC8.

# Allowed differences
- One tab of 12 x 12 instead of the game's four tabs (the TODO says "one tab for now").
- The chest's look may differ from the real town stash model (**unverified** which model the game uses).
- The window may be scaled a little differently from the real one to fit 1080 px; positions are by eye
  (**unverified**, no table gives UI layout).
- The project's font and title plate, as in the other windows.
