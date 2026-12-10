---
id: 119-character-panel-vs-real-game
title: Match the character panel to the real game: sheet header, attribute orbs, tabs and stat lines
todo_item: QA06 Every panel: inventory, character panel, passive tree, stash, vendors, world panel, quest
completes_item: no
reference: 119-character-panel-vs-real-game.md
scenarios: qa_charpanel_look, charpanel_values, charpanel_pictures, charpanel_frame_time
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA06 goes one or two panels per spec. Done: inventory (081), vendor Purchase window (116) and Sell window
(117, 118). This is the **fifth slice: the character panel (C)**, `src/Exile/ui/CharacterPanel.java`
(spec 051 built it from the game's own pictures; nobody has put it next to a real frame yet). Find a real
1080p frame of the panel, measure it against ours, and fix what a player would notice: the panel's size and
place, the title bar, the sheet header (name, "Level N Class" line, life and mana lines), the three
attribute orbs and their numbers, the two tabs, the label/value lines under them and their colours.

# Scope
1. **Find reference frames** with `video-frames.py` (queries in the reference file) of the PoE 1 character
   panel in a new Marauder or Witch, level 1 to 5, at 1080p or better. Log the video id and time of each
   frame used in `notes.txt` (`tools/agent-loop/runs/.web-cache/video/<id>/...`). If no usable frame turns
   up after the searches in the reference, say **UNVERIFIED** per element and judge by AC1 to AC4 only with
   the numbers that are known (the sheet and tab pieces' own sizes, `cut_ui_piece.py --find`).
2. **Measure and compare per element**, ours (1920×1080 capture) against the frame: whole panel box, title
   bar and its "Character" text, the sheet header (name line, level/class line), the Life and Mana lines,
   the Strength, Dexterity and Intelligence orbs and their number boxes, the two tab pieces, the first line
   and the last line of the list (label left, value right), the close button.
3. **Fix the fixable differences**: positions and sizes (constants of `CharacterPanel`), text colours of
   labels, values and the coloured resists (use the frame's RGB), which stats each tab lists and in what
   order (compare with the frame; the list comes from `CharacterSheet.rows`, data file
   `CharacterPanelTabs`), the tab names. Use the game's own UI pieces (`cut_ui_piece.py`), never drawn
   shapes. State which constant moved and by how much.
4. **Side-by-side image** `qa_charpanel_look_compare.png`: ours left, the frame right (same crop of both),
   captioned with the video id and time in `notes.txt`.

# Out of scope
- The other QA06 panels (passive tree, stash, world panel, quest journal, Escape menu, speech panels): later
  slices. Also the already-compared inventory and vendor windows.
- What the panel computes (`CharacterSheet` formulas, spec 051): only which lines show and how they look.
- Adding the real game's tabs or lines the project has no numbers for (list them as "left out").
- Fontin (Dialog stands in; D18).
- Other BACKLOG lines (`QuestTracker` wrap bug, Nessa's first talk, "Monster level" in town, vendor lines).

# Acceptance criteria
- **AC1** Layout: `qa_charpanel_look` logs, for each element of Scope 2, our box (x, y, w, h at 1920×1080)
  and the frame's box (measured on the 1080p still, ±3 px; say how). Every centre is within 10 px of the
  frame's and every width and height within 8 %. A larger gap is either fixed or listed in AC5 as "not
  fixable" with the reason. With no frame: "UNVERIFIED" for that element.
- **AC2** Art: the log names the UI atlas piece used for each of the panel's pictures (title bar, sheet
  backdrop, tab selected / unselected, close button) and the piece the real game uses (same or why not).
  The screenshot draws no rectangle or circle where the game has a piece.
- **AC3** Colours: the log gives RGB, ours and the frame's, for the "Character" title, the name line, a
  label, a value, the Life value, the Mana value and the selected / unselected tab text; each within 30 per
  channel or listed in AC5 with the reason.
- **AC4** Lines: for each tab, the log lists the shown labels in order, ours and the frame's, and the count
  of lines; every label on the frame that the project can compute is shown with the same wording (case
  included); the rest are listed as "left out: reason". The numbers shown for the new level-1 Marauder
  (T:characters r0: `BaseMaxLife` 38, `BaseMaxMana` 34, Strength 32, Dexterity 14, Intelligence 14) are
  logged as before: the `charpanel_values` notes stay the same.
- **AC5** Differences: `notes.txt` lists at least 6 numbered differences found (where, what a player would
  see, "fixed", "not fixable: reason" or "left out: reason"); each "fixed" shows in this build's screenshot
  or logged values.
- **AC6** Compare image: `qa_charpanel_look_compare.png` exists, ours left; its caption in `notes.txt`
  names the video id and time (or says UNVERIFIED and why).
- **AC7** Behaviour unchanged: `charpanel_values` and `charpanel_pictures` end without an exception and
  give the same stat values; dragging by the title bar, the close button and a click on each tab still work
  (logged: the selected tab index after clicks on tab 0 and tab 1, `isOpen()` after the close click).
- **AC8** Speed: over 300 updates with the panel open and the mouse over the second tab, the average frame
  time stays under 16.7 ms and no frame goes over 50 ms, opening included.

# Capture scenarios (new, in `test/scenarios/Spec119CharacterPanelVsRealGame.java`, registered in `ScenarioRegistry`)
- `qa_charpanel_look`: a new Marauder in the Twilight Strand, panel opened with C, shoot the full screen
  and the panel crop on the Defence tab, click the Offence tab (through the panel's own tab hit-test) and
  shoot again; log AC1 to AC4, write the compare image (AC6) and the difference list (AC5) from a table in
  its code, click the close button and log `isOpen()` (AC7), reopen, run 300 updates with the hover on the
  second tab and log AC8.
Existing scenarios under `scenarios` (`charpanel_values`, `charpanel_pictures`, `charpanel_frame_time`, from
spec 051) are run by the implementer to check AC7's "same notes".

# Allowed differences
- Dialog font instead of Fontin: text widths differ by a few px.
- The frame's world behind the panel and the HUD around it.
- The real game's tabs or stat lines the project has no numbers for (listed as "left out").
- The panel's screen position if the frame shows it docked elsewhere (state it; window position is the
  project's choice).
