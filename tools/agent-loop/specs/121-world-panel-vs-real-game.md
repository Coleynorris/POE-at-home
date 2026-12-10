---
id: 121-world-panel-vs-real-game
title: Match the world panel to the real game: title, pin hover label, map, quest strip and frames
todo_item: QA06 Every panel: inventory, character panel, passive tree, stash, vendors, world panel, quest
completes_item: no
reference: 121-world-panel-vs-real-game.md
scenarios: qa_world_look, world_panel_view, world_panel_pins
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA06 goes one or two panels per spec. Done: inventory (081), vendor windows (116-118), character panel
(119), stash and Escape menu (120). This is the **seventh slice: the world panel** (`U`;
`src/Exile/ui/WorldPanel.java`, which extends `QuestJournalPanel` for the quest list under the map; spec 042
built it and nobody has put it next to a real frame). Find a real 1080p frame of the Act 1 world panel,
measure ours against it, and fix what a player would notice: the window's size and place, the title plate and
its text, the map picture and the pins on it, the quest strip and the quest frames, and above all the text of
the hover label (ours reads "Area level N"; the game's strings are in `clientstrings`, see the reference).

# Scope
1. **Find reference frames** with `video-frames.py` (queries in the reference file) of the PoE 1 world panel
   open in Act 1 (map with the Act 1 pins, the quest list strip under it, 1080p or better). Log the video id
   and time of every frame used in `notes.txt` (`tools/agent-loop/runs/.web-cache/video/<id>/...`). Without a
   usable frame, write **UNVERIFIED** for that element and judge it by the known numbers (atlas piece sizes
   from `cut_ui_piece.py --find "WorldPanel"`, `clientstrings` rows; see the reference).
2. **Measure and compare per element**, ours (1920x1080 capture) against the frame: whole window box, title
   plate and its "World" text, the map picture box, the Act 1 pins' positions (three pins named in the
   reference: town, The Coast, The Mud Flats; compare the centre of each against the frame's), a pin's size,
   the quest strip box, the first quest line (text and colour), the quest frame (main and optional) and the
   text beside it, the player's figure.
3. **Fix the fixable differences**: constants of `WorldPanel` (position, `WIDTH`, gaps, scale) and its
   hover label (`labelOf`: take the game's wording from `clientstrings` rows 741-743, see the reference), text
   colours (the frame's RGB). Use the game's own UI pieces (`cut_ui_piece.py`), never drawn shapes, except the
   hover label's box, which stays as the project's tooltip box. State which constant moved and by how much.
   The label's wording change must keep `world_panel_pins` working (it covers pins with the label).
4. **Side-by-side image** `qa_world_look_compare.png`: ours left, the frame right (same crop of both),
   captioned in `notes.txt` with the video id and time.

# Out of scope
- The other QA06 panels (passive tree, quest journal as its own window, speech panels) and the ones already
  compared (inventory, character panel, vendor windows, stash, Escape menu).
- The other acts' maps, difficulty tabs, the Act selector, the Hideout pin, league pins and waypoint-travel
  logic (spec 042/076: what a click does).
- Pins for areas the project has no map for yet (Act 1 pins stay as in `areas/act1_pins.txt`, apart from any
  position the frame shows to be off by more than the AC1 limit).
- Fontin (Dialog stands in; D18).
- Other BACKLOG lines (`QuestTracker` wrap bug, Nessa's first talk, vendor, character panel, stash and menu
  lines). The BACKLOG line "Monster level: 13 is shown in town" is in scope only as far as the label's
  wording is concerned (AC4).

# Acceptance criteria
- **AC1** Layout: `qa_world_look` logs, for each element of Scope 2, our box (x, y, w, h at 1920x1080) and
  the frame's box (measured on the 1080p still, +-3 px; say how). Every centre is within 10 px of the frame's
  and every width and height within 8 %. A larger gap is either fixed or listed in AC6 as "not fixable" with
  the reason. With no frame: "UNVERIFIED" for that element, plus our box.
- **AC2** Art: the log names the UI atlas piece used for each picture (map, pin icons by state, player
  figure, quest strip, quest frame main and optional, quest emblem, title plate, close button) and the piece
  the real game uses (same, or why not). The screenshots draw no rectangle or circle where the game has a
  piece, except the hover label's box.
- **AC3** Colours: the log gives RGB, ours and the frame's, for the title text, a quest name in the strip, the
  "Quest Complete" suffix or "(Optional)" if the frame shows one, and the text beside the quest frame; each
  within 30 per channel or listed in AC6.
- **AC4** Hover label: the log prints, for the pin of The Coast and for the town pin, the label's lines as
  drawn, next to the game's wording: `clientstrings` r742 `WorldPanelPinPopupMonsterLevel` = "Monster level:
  {0}" for a non-town pin (the area's level in `{0}`; the Coast is level 2, `worldareas` r6 `AreaLevel`),
  and r743 `WorldPanelPinPopupTown` = "Town" for the town pin. Our lines equal these (case included), or a
  frame shows the real wording to be another one, in which case the frame's wording is taken and the log
  says so. Spec 042's rule that the town pin shows no level stays.
- **AC5** Text: the log lists the title text ours and the frame's (`clientstrings` r191 `WorldPanelTitle` =
  "World"); equal, or the frame's wording is taken. If the frame shows an act label (r192 `WorldPanelAct` =
  "Act {0}") and ours has none, either add it or list it as "left out: reason" in AC6.
- **AC6** Differences: `notes.txt` lists at least 6 numbered differences found (where, what a player would
  see, "fixed", "not fixable: reason" or "left out: reason"); each "fixed" shows in this build's screenshot
  or logged values.
- **AC7** Compare image: `qa_world_look_compare.png` exists, ours left; its caption in `notes.txt` names
  the video id and time (or says UNVERIFIED and why).
- **AC8** Behaviour unchanged: the log shows the panel opens with `U` (`isOpen()` true), a click on the close
  button closes it (`isOpen()` false), the player's figure is over the pin of the area the player stands in
  (the pin's `areaId` and the figure's x within 30 px of the pin's), and with the mouse on the Coast pin the
  highlighted pin icon and the label are drawn (`getLastLabelBox()` not null).
- **AC9** Speed: over 300 updates with the panel open and the mouse moving over three pins in turn, the
  average frame time stays under 16.7 ms and no frame goes over 50 ms, opening included.

# Capture scenarios (new, in `test/scenarios/Spec121WorldPanelVsRealGame.java`, registered in `ScenarioRegistry`)
- `qa_world_look`: a new Marauder in Lioneye's Watch with the Coast and the Mud Flats entered (the setup of
  `world_panel_view`), `U` pressed. Shoot the full screen and the panel crop; log AC1-AC5 from tables in
  its code (the frame's boxes with how they were measured), write `qa_world_look_compare.png` and the
  difference list; move the mouse onto the Coast pin, shoot `qa_world_look_hover.png` and log the label
  lines (AC4); click the close button and log `isOpen()`; reopen and run 300 updates with the mouse on the
  town, Coast and Mud Flats pins in turn for AC9.
Existing scenarios under `scenarios` (`world_panel_view`, `world_panel_pins`, from spec 042) are run by the
implementer to check the panel still shows its pins, quest list and label without an exception.

# Allowed differences
- Dialog font instead of Fontin: text widths differ by a few px.
- The frame's world behind the window and the HUD around it; the real panel's other acts, difficulty tabs and
  act selector (listed as "left out").
- The window position if the frame shows it docked elsewhere (state it; position is the project's choice,
  the world panel docks left).
- Pins and quests of areas and quests the project does not have yet.
