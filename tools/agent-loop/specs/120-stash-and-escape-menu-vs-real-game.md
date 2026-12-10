---
id: 120-stash-and-escape-menu-vs-real-game
title: Match the stash window and the Escape menu to the real game: plates, tab, grid frame, button names
todo_item: QA06 Every panel: inventory, character panel, passive tree, stash, vendors, world panel, quest
completes_item: no
reference: 120-stash-and-escape-menu-vs-real-game.md
scenarios: qa_stash_look, qa_escmenu_look, stash_open, escape_menu_open
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA06 goes one or two panels per spec. Done: inventory (081), vendor Purchase and Sell windows (116-118),
character panel (119). This is the **sixth slice: the stash window and the Escape menu**
(`src/Exile/ui/StashPanel.java`, `src/Exile/ui/EscapeMenu.java`; specs 044 and 065 built them and nobody
has put them next to a real frame). Find a real 1080p frame of each, measure ours against it, and fix what
a player would notice: the stash's size and place, title plate, tab piece and its name, grid frame and
cell lines; the menu's size and place, title, button pieces, button labels and their order.

# Scope
1. **Find reference frames** with `video-frames.py` (queries in the reference file) of the PoE 1 stash
   (opened at the Lioneye's Watch stash chest, tab 1, 12x12 grid) and of the Escape menu, at 1080p or
   better. Log the video id and time of every frame used in `notes.txt`
   (`tools/agent-loop/runs/.web-cache/video/<id>/...`). Without a usable frame, write **UNVERIFIED** for
   that element and judge it by the numbers that are known (atlas piece sizes from `cut_ui_piece.py
   --find`; see the reference).
2. **Measure and compare per element**, ours (1920x1080 capture) against the frame.
   Stash: whole window box, title plate and its "Stash" text, the tab piece and its text, the grid box
   (12 columns x 12 rows), one cell's size, the frame line around the grid, the close button.
   Menu: whole box, title and its text, each button's box and label, the gap between buttons.
3. **Fix the fixable differences**: constants of `StashPanel` and `EscapeMenu` (positions, sizes, gaps,
   scale), text colours (use the frame's RGB), the tab's name (the code says `"1"` is a placeholder; use
   the frame's), the menu's button labels and their order (compare with the frame; keep Exit to Character
   Selection and Exit Game working as before). Use the game's own UI pieces (`cut_ui_piece.py`), never
   drawn shapes. State which constant moved and by how much.
4. **Side-by-side images** `qa_stash_look_compare.png` and `qa_escmenu_look_compare.png`: ours left, the
   frame right (same crop of both), each captioned in `notes.txt` with the video id and time.

# Out of scope
- The other QA06 panels (passive tree, world panel, quest journal, speech panels) and the ones already
  compared (inventory, character panel, vendor windows).
- Stash tabs beyond the first, tab renaming, the stash's affinity/folder tabs and league tabs (the project
  has one tab; list them as "left out").
- What the stash does with items (moves, swaps, Ctrl and Shift clicks: spec 044) and what the menu's
  buttons do (spec 065).
- The Options screen (key binding panel) and Fontin (Dialog stands in; D18).
- Other BACKLOG lines (`QuestTracker` wrap bug, Nessa's first talk, "Monster level" in town, vendor and
  character panel lines).

# Acceptance criteria
- **AC1** Stash layout: `qa_stash_look` logs, for each stash element of Scope 2, our box (x, y, w, h at
  1920x1080) and the frame's box (measured on the 1080p still, +-3 px; say how). Every centre is within
  10 px of the frame's and every width and height within 8 %. A larger gap is either fixed or listed in AC6
  as "not fixable" with the reason. With no frame: "UNVERIFIED" for that element, plus our box.
- **AC2** Menu layout: `qa_escmenu_look` logs the same (our box, the frame's box) for the menu elements of
  Scope 2, with the same limits, or "UNVERIFIED".
- **AC3** Art: each log names the UI atlas piece used for each picture (stash: backing top / middle /
  bottom, tab left / middle / right, grid cell, close button; menu: panel, title plate, button) and the
  piece the real game uses (same, or why not). The screenshots draw no rectangle or circle where the game
  has a piece, except the thin grid frame line when the atlas has no piece for it (say so in the log; the
  vendor windows list the same gap in BACKLOG).
- **AC4** Colours: each log gives RGB, ours and the frame's, for the title text, the tab text (stash), a
  button label (menu), and the grid line (stash); each within 30 per channel or listed in AC6.
- **AC5** Text: the log lists the menu's button labels top to bottom, ours and the frame's, and the stash
  tab's name, ours and the frame's; each equal (case included), or the frame's wording is taken, or the
  project's button is listed as "left out: reason" / "extra: reason".
- **AC6** Differences: `notes.txt` lists at least 6 numbered differences found across both panels (where,
  what a player would see, "fixed", "not fixable: reason" or "left out: reason"); each "fixed" shows in
  this build's screenshot or logged values.
- **AC7** Compare images: `qa_stash_look_compare.png` and `qa_escmenu_look_compare.png` exist, ours left;
  each caption in `notes.txt` names the video id and time (or says UNVERIFIED and why).
- **AC8** Behaviour unchanged: the log shows `StashPanel` still holds 12 x 12 cells, `isOpen()` is false
  after the close click, a click on a free cell with an item on the cursor puts it down (same item count in
  the stash before/after: +1), and in the menu a click on Resume closes it (`isOpen()` false), a click on
  Exit Game raises `takeExitRequest()` once and a click on Exit to Character Selection raises
  `takeCharacterSelectionRequest()` once.
- **AC9** Speed: over 300 updates with the stash open (the inventory beside it, mouse over a cell), the
  average frame time stays under 16.7 ms and no frame goes over 50 ms, opening included; the same for 300
  updates with the menu open and the mouse over the second button.

# Capture scenarios (new, in `test/scenarios/Spec120StashAndMenuVsRealGame.java`, registered in `ScenarioRegistry`)
- `qa_stash_look`: a new Marauder in Lioneye's Watch with 3 items in the stash, stash opened by a click on
  the chest (as `stash_open` does), shoot the full screen and the stash crop; log AC1, AC3 (stash part),
  AC4, AC5 (tab name); write `qa_stash_look_compare.png` and the stash rows of the difference list from a
  table in its code; click a free cell with an item held, log the item count (AC8); click the close button
  and log `isOpen()`; reopen and run 300 updates with the hover on a cell for AC9.
- `qa_escmenu_look`: the same character in the Twilight Strand, Escape pressed, shoot the full screen and
  the menu crop; log AC2, AC3 (menu part), AC4, AC5 (labels); write `qa_escmenu_look_compare.png` and the
  menu rows of the difference list; click Resume and log `isOpen()`; reopen, click Exit Game and Exit to
  Character Selection and log the two request flags (AC8); reopen and run 300 updates with the hover on
  the second button for AC9.
Existing scenarios under `scenarios` (`stash_open`, `escape_menu_open`, from specs 044 and 065) are run by
the implementer to check that the stash and the menu still open without an exception.

# Allowed differences
- Dialog font instead of Fontin: text widths differ by a few px.
- The frame's world behind the window and the HUD around it; the real stash's other tabs, tab bar and
  league tabs (listed as "left out").
- The window position if the frame shows it docked elsewhere (state it; position is the project's choice,
  the stash docks left with the inventory on the right).
- The real menu's buttons the project has no screen for (listed as "left out").
