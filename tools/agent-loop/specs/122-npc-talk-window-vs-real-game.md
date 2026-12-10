---
id: 122-npc-talk-window-vs-real-game
title: Match the NPC talk window to the real game: option bars, speech window, dividers and text
todo_item: QA06 Every panel: inventory, character panel, passive tree, stash, vendors, world panel, quest
completes_item: no
reference: 122-npc-talk-vs-real-game.md
scenarios: qa_npc_look, npc_menu, npc_speech, npc_speech_scrolled
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA06 goes one or two panels per spec. Done: inventory (081), vendor windows (116-118), character panel (119),
stash and Escape menu (120), world panel (121). This is the **eighth slice: the speech panels, that is the
NPC talk window** (`src/Exile/ui/NpcTalkPanel.java`, built by spec 021: the option list and the speech
window). Find real 1080p frames of Nessa's, Tarkleigh's or Bestel's talk window in Act 1, measure ours
against them, and fix what a player would notice: the window's place, the bar sizes and gaps, the title text,
the option labels and their colours, the divider, the speech text and its fade, and the Continue / Goodbye
rows.

# Scope
1. **Find reference frames** with `video-frames.py` (queries in the reference file): the option list of an
   Act 1 NPC and the speech window of one dialogue, 1080p or better. Log the video id and time of every
   frame used in `notes.txt` (`tools/agent-loop/runs/.web-cache/video/<id>/...`). Without a usable frame,
   write **UNVERIFIED** for that element and judge it by the atlas piece sizes (reference F1, F2).
2. **Measure and compare per element**, ours (1920x1080 capture) against the frame: for the option list the
   window box, the title bar and the NPC name, the first option bar, the gap between two bars, the divider,
   the last row ("Goodbye"); for the speech window the window box, the title bar, the text area and its
   first line, the fade behind the text, the Continue and Goodbye rows.
3. **Fix the fixable differences**: constants of `NpcTalkPanel` (`TOP`, `ROW_GAP`, `BODY_PAD`, `SPEECH_SIDE`,
   `SPEECH_LINES`, colours) and the labels' wording when a frame shows another one. Use the game's own UI
   pieces (`cut_ui_piece.py`), never drawn shapes, except the project's body fill and rim (reference F7,
   left as is unless a frame shows none) and the quest marker. State which constant moved and by how much.
4. **Side-by-side images** `qa_npc_look_menu_compare.png` and `qa_npc_look_speech_compare.png`: ours left,
   the frame right (same crop of both), captioned in `notes.txt` with the video id and time.

# Out of scope
- The other QA06 panels (passive tree, quest journal as its own window) and the ones already compared.
- The vendor windows, the quest reward window (spec 033) and the talk logic (which options show when).
- Portraits, NPC voices, the "master" menu variant, league NPCs.
- Fontin (Dialog stands in; D18).
- BACKLOG lines not about this window (`QuestTracker` wrap bug, Nessa's first talk, world panel lines).

# Acceptance criteria
- **AC1** Layout: `qa_npc_look` logs, for each element of Scope 2, our box (x, y, w, h at 1920x1080) and the
  frame's box (measured on the 1080p still, +-3 px; say how). Every centre is within 10 px of the frame's
  and every width and height within 8 %. A larger gap is either fixed or listed in AC5 as "not fixable"
  with the reason (a text-dependent box, such as the speech text's, is judged by its first line's place
  and the line height, not by its width). With no frame: "UNVERIFIED" for that element, plus our box.
- **AC2** Art: the log names the atlas piece used for each picture (title bar, option bar narrow and wide,
  divider, speech bar, text fade) and the piece the real game uses (same, or why not). The screenshots draw
  no rectangle or circle where the game has a piece, except the body fill and rim and the quest marker.
- **AC3** Colours and text: the log gives RGB, ours and the frame's, for the NPC name, an option label, the
  hovered label and a speech line, each within 30 per channel or listed in AC5; and the label wording of
  the rows (option titles, "Goodbye", "Continue"), ours and the frame's, equal or the frame's taken.
- **AC4** Behaviour unchanged: the log shows, for Nessa's list, the options present (as `npc_menu` logs
  them), a click on a talk option opens the speech (`getSpeech()` not null), "Continue" returns to the list,
  and a click on "Goodbye" closes the window (`isOpen()` false).
- **AC5** Differences: `notes.txt` lists at least 6 numbered differences found (where, what a player would
  see, "fixed", "not fixable: reason" or "left out: reason"); each "fixed" shows in this build's screenshot
  or logged values.
- **AC6** Compare images: both files of Scope 4 exist, ours left; the captions in `notes.txt` name the video
  id and time (or say UNVERIFIED and why).
- **AC7** Speed: over 300 updates with the speech window open and the mouse moving over its rows, the
  average frame time stays under 16.7 ms and no frame goes over 50 ms, opening included.

# Capture scenarios (new, in `test/scenarios/Spec122NpcTalkWindowVsRealGame.java`, registered in `ScenarioRegistry`)
- `qa_npc_look`: a new Marauder in Lioneye's Watch next to Nessa (the setup of `npc_menu`), talk window
  opened. Shoot the full screen and the window crop (`qa_npc_look_menu.png`), log AC1-AC3 for the list from
  tables in its code (the frame's boxes with how they were measured), write the menu compare image; pick a
  talk option, shoot `qa_npc_look_speech.png`, log the same for the speech window and write the speech
  compare image; click Continue, then Goodbye, and log `getSpeech()` and `isOpen()` (AC4); reopen and run
  300 updates with the mouse moving over the rows (AC7).
Existing scenarios under `scenarios` (`npc_menu`, `npc_speech`, `npc_speech_scrolled`, from spec 021) are run
by the implementer to check the window still shows its list, speech and scrolling without an exception.

# Allowed differences
- Dialog font instead of Fontin: text widths differ by a few px.
- The world behind the window and the HUD around it.
- Rows the project has no screen for (other NPCs' shops, league rows): left out.
- The window position if frames show it hung from the top edge and the project keeps `TOP` for the vendor
  lists (state it).
