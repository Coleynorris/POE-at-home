---
id: 123-passive-tree-screen-vs-real-game
title: Match the passive tree screen to the real game: points bar wording, node frames, tooltip and refund footer
todo_item: QA06 Every panel: inventory, character panel, passive tree, stash, vendors, world panel, quest
completes_item: yes
reference: 123-passive-tree-vs-real-game.md
scenarios: qa_tree_look, tree_bubbles, tree_links_zoom_near
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA06 goes one or two panels per spec. Done: inventory (081), vendor windows (116-118), character panel (119),
stash and Escape menu (120), world panel (121; since D08 the key U opens the world panel, which *is* the
quest journal, so the journal is covered by 121), NPC talk window (122). This is the **last slice: the passive
tree screen** (`src/Exile/ui/PassiveTreeScreen.java`). Find real 1080p frames of the passive tree, measure
ours against them, and fix what a player would notice: the points bar and its wording, the node frames and
their sizes per node kind, the allocation tooltip (title, stat lines, colours, footer), the refund footer and
the start-class bubbles. The tree's data (nodes, links, link art of spec 068) is not touched.

# Scope
1. **Find reference frames** with `video-frames.py` (queries in the reference file): the tree at the start
   zoom with the points bar, a hovered notable (tooltip), a hovered keystone, and a hovered allocated node
   (refund footer), 1080p or better. Log the video id and time of every frame used in `notes.txt`
   (`tools/agent-loop/runs/.web-cache/video/<id>/...`). Without a usable frame write **UNVERIFIED** for that
   element and judge it by the game data and atlas sizes (reference F1-F5).
2. **Wording from the game's strings** (reference F3): the points bar and the refund line use the game's
   text. Today the bar reads "N Passive Skill Points Left" and "M Refund Points"; the table has
   `HUDPassivePoint(s)` ("{0} Passive Skill Point(s) available") and `PassiveTreeRefundLeft` /
   `PassiveTreeRefundsLeft` ("{0} Refund Point(s) Left"). Use the frame's wording when a frame shows one,
   else the table's. State which was taken and why.
3. **Measure and compare per element**, ours (1920x1080 capture) against the frame: the points bar box and
   its text baseline, the refund bar, the frame size of a small node, a notable and a keystone relative to
   the node's icon (frame width / icon width), the tooltip box (width, title line, separator, stat lines,
   footer), and the start-class bubbles.
4. **Fix the fixable differences**: `BAR_TOP`, the bar texts, `NORMAL_RADIUS` / `BIG_RADIUS` /
   `KEYSTONE_RADIUS`, the tooltip constants and colours (`GOLD`, `MOD`, `GREY`, `TOOLTIP_*`), the footer
   strings. Use the game's own pieces (`cut_ui_piece.py --find`), never drawn shapes where a piece exists
   (the tooltip body fill may stay drawn: no atlas piece for it was found, reference F4). State which
   constant moved and by how much.
5. **Side-by-side images** `qa_tree_look_bar_compare.png` (points bar, a crop of the top 200 px) and
   `qa_tree_look_tooltip_compare.png` (a hovered notable and its surroundings): ours left, the frame right
   (same crop of both), captioned in `notes.txt` with the video id and time.

# Out of scope
- The tree's data, the links' art (spec 068), zoom levels, panning, the tile cache, ascendancies, masteries
  and jewels (not in the project).
- Fontin (Dialog stands in; D18).
- Passive points logic (how many points a level or quest gives), respec rules.
- BACKLOG lines not about this screen (`QuestTracker` wrap bug, Nessa's first talk, vendor and world panel
  lines).

# Acceptance criteria
- **AC1** Layout: `qa_tree_look` logs, for each element of Scope 3, our box (x, y, w, h at 1920x1080) and
  the frame's box (measured on the 1080p still, +-3 px; say how). Every centre is within 10 px of the
  frame's and every width and height within 8 %, or the difference is listed in AC5 as "not fixable" with
  the reason (a text-dependent box, such as the tooltip's width, is judged by its title line's place and the
  line height). With no frame: "UNVERIFIED" for that element, plus our box.
- **AC2** Node frames: the log gives, for a small node, a notable and a keystone at the start zoom, the
  drawn frame's width in px, the icon's width, the ratio (ours and the frame's, within 0.1) and the atlas
  piece used (`PassiveSkillScreenPassiveFrame...`, `...NotableFrame...`, `...KeystoneFrame...`, state
  Normal / CanAllocate / Active). The screenshot draws no circle or rectangle where the game has a piece.
- **AC3** Wording: the log prints the points bar line and the refund line for 0, 1 and 2 points / refunds
  (read from `getLastBarLines()`), each equal to the string chosen in Scope 2 with the number filled in.
- **AC4** Tooltip text and colours: the log gives the title, the stat lines and the footer of a hovered
  notable, a keystone and an allocated node (`footer(node)` for the footer), with the RGB of the title, a
  stat line and the footer, ours and the frame's, each within 30 per channel or listed in AC5. Node names
  equal the rows of `passiveskills` (Thick Skin, T:passiveskills r734; Resolute Technique, r712, a keystone).
- **AC5** Differences: `notes.txt` lists at least 6 numbered differences found (where, what a player would
  see, "fixed", "not fixable: reason" or "left out: reason"); each "fixed" shows in this build's screenshot
  or logged values.
- **AC6** Compare images: both files of Scope 5 exist, ours left; the captions in `notes.txt` name the video
  id and time (or say UNVERIFIED and why).
- **AC7** Behaviour unchanged: the log shows that a left click on a "can allocate" node next to the start
  spends one point (`getUnspentPoints()` down by 1), a right click on it with a refund point refunds it
  (unspent up by 1, refund points down by 1), and with no refund point the footer is `NO_REFUND_POINTS`.
- **AC8** Speed: over 300 updates with the tree open and the mouse moving over nodes, the average frame time
  stays under 16.7 ms and no frame after the first one goes over 50 ms.

# Capture scenarios
- `qa_tree_look` (new, in `test/scenarios/Spec123PassiveTreeScreenVsRealGame.java`, registered in
  `ScenarioRegistry`): a new Marauder with 2 unspent points and 1 refund point; open the tree at the start
  zoom centred on the Marauder's start. Shoot the full screen (`qa_tree_look_full.png`) and the top crop
  (`qa_tree_look_bar.png`); log AC1-AC3 (the frame's boxes, with how they were measured, written in the
  scenario's tables); hover a notable and a keystone near the start, shoot `qa_tree_look_tooltip.png` and
  log AC4; write the two compare images; run the AC7 clicks and log the points; set 0, 1 and 2 points and
  refunds and log the bar lines (AC3); run 300 updates with the mouse moving (AC8).
- Existing scenarios under `scenarios` (`tree_bubbles`, `tree_links_zoom_near`, from spec 068 and earlier)
  are run by the implementer to check the bubbles and the links still draw without an exception.

# Allowed differences
- Dialog font instead of Fontin: text widths differ by a few px.
- The tree's background, and parts of the tree that differ because the project has no ascendancy, mastery
  or jewel nodes.
- Tooltip lines of node kinds the project has no screen for (masteries, jewel sockets).
- A frame from a client in another language: only layout and sizes are taken from it.
