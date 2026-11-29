---
id: 068-passive-tree-link-art
title: Passive tree links drawn with the game's line art, and attribute bubbles in the class start
todo_item: G06 Passive tree: link line art and class start art
reference: 068-passive-tree-link-art.md
scenarios: tree_links_zoom_far, tree_links_zoom_near, tree_bubbles, tree_bubbles_plus10, tree_links_speed
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
On the passive tree screen (P), the links between nodes are drawn with the game's own line
pictures instead of plain coloured lines, in the three states of the game (not taken, can be
taken, taken). The start medallion of the player's class is already drawn
(`StartNode_<attributes>`); in its middle, three small coloured bubbles (red, green, blue) show
the character's current Strength, Dexterity and Intelligence, and change when gear or passives
change them.

# Scope
1. **Link art.** `PassiveTreeScreen.drawLink` (and `drawHoveredPath`) draw each link with the
   game's pictures. The pieces `LineNormal`, `LineIntermediate`, `LineActive` (64×43) are
   already in `resources/poe/ui/tree`, so use them for straight links (the piece is tiled or
   stretched along the link's length, rotated to the link's angle, scaled with the zoom).
   For links between two nodes of the same group and ring (today `canvas.drawArcOutline`),
   use the game's curve pictures `PassiveSkillScreenCurvesNormal`, `…Intermediate`,
   `…Active` (886×886 each, reference F3) cut with `cut_ui_piece.py` into
   `resources/poe/ui/tree`, **or**, if the implementer finds the arcs cannot be placed
   correctly in one session, keep the arc outline in the three colours below and say so in the
   summary (straight-link art is then the required part).
2. **Three states, as in the game.** A link between two taken nodes = Active; a link from a
   taken node to a node that can be taken now (the node's neighbour) = Intermediate; every
   other link = Normal. This replaces the colour constants `LINK_TAKEN`, `LINK_REACHABLE`,
   `LINK_NORMAL`. The path to the hovered node (`LINK_PATH`, blue) keeps its blue look; use the
   `…Blue` pieces (`PassiveSkillScreenLineIntermediateBlue` 64×43, `…NormalBlue`,
   `…ActiveBlue`) or tint, and say which.
3. **Links stay under the nodes.** Draw order stays: group backgrounds, start medallions, links,
   nodes. No link is drawn over a node frame or icon.
4. **Class start art.** Keep the medallion of the player's class (`StartNode_str` for the
   Marauder) and `StartNodeBackgroundInactive` for the other six starts. Check that the
   Marauder's medallion is drawn at the same place and scale as the class's start node at both
   zoom steps (no shift, links leave from under it).
5. **Attribute bubbles.** In the middle of the player's own start node, draw three bubbles:
   red = Strength, green = Dexterity, blue = Intelligence, each with its current total as a
   number (the same totals as the character panel, items and passives included). Bubbles are
   drawn with the game's art if the atlas has pieces for them (search with
   `cut_ui_piece.py --find` before drawing anything: "Strength", "Dexterity", "Intelligence",
   "Attribute", "Orb", "Bubble"; the search for this spec found none under "PassiveSkillScreen",
   reference F6). If none exist, draw simple coloured discs and say so in the summary. They
   scale with the zoom and are not drawn on the six inactive starts. They refresh when the
   tree is open and a node is taken or refunded.
6. **No new rules.** Allocation, refund, hover path, tooltips, dragging and zoom behave as
   before.

# Out of scope
- Masteries, ascendancy links, jewel radius circles, the alternative (Alt/Blue) tree skins,
  the "points left" bar, other classes' start art beyond what already exists.
- Animations on the links.
- Changing the tree data or the node frames.

# Acceptance criteria
- **AC1** `tree_links_zoom_far.png` (zoom step 3 = 0.14, camera centred on the Marauder's
  start, nothing taken beyond the start): the links around the start are drawn with the line
  pictures (a textured, grey-brown strand with a slight bevel, not a flat single-colour
  line), and no link is a plain flat-coloured line any more.
- **AC2** `tree_links_zoom_near.png` (zoom step 5 = 0.28, same centre, three nodes taken in a
  row from the start): the three taken links are bright (Active), the links from the last taken
  node to its untaken neighbours are the Intermediate look, the other links are Normal; all
  three looks are visible in the one picture and clearly different from each other.
- **AC3** The links of the three states are told apart in `notes.txt` too: for the shot,
  log the number of links drawn per state (active, intermediate, normal) inside the view. The
  active count equals the number of links between two taken nodes in the view (3 in AC2's
  setup, plus any link to the start if the start counts as taken: say how it is counted), and
  the intermediate count equals the number of links from a taken node to an untaken node.
- **AC4** Straight links are straight and join the node centres: in AC2's picture, a link
  between two nodes starts and ends under the node frames, with no gap and no overshoot
  visible past the frames. Links inside a ring (arcs) follow the ring, as the old arc did (or
  are the old outline in the three state colours, if the summary says the curve art was not
  used).
- **AC5** `tree_bubbles.png` (zoom step 5, Marauder, nothing taken, default gear): three
  bubbles, red / green / blue, are drawn in the middle of the start medallion, each with a
  number. `notes.txt` logs the three numbers shown and the character panel's Strength,
  Dexterity and Intelligence read from the same player; they are equal (`equal = true`).
- **AC6** `tree_bubbles_plus10.png`: after taking a node whose stat is "+10 to Strength" (the
  tree has several, e.g. `PassiveSkills` rows 426, 428, 429, all named "Strength", `Stat1Value`
  10; the scenario picks one next to the start or takes the path to it) the red bubble reads
  10 higher than in AC5 and the green and blue numbers are unchanged. `notes.txt` logs the
  Strength before and after (the difference is 10) and `equal = true` against the character
  panel after.
- **AC7** The bubbles move with the tree when it is dragged and scale with the zoom: in
  `tree_links_zoom_far.png` (bubbles drawn as well) they are smaller than in the zoom-near
  picture, and still centred on the medallion. They are not drawn over the node frames, the
  tooltips or the "points left" bar.
- **AC8** The six inactive start nodes (view with the camera on another class's start) show
  `StartNodeBackgroundInactive` and no bubbles. Logged as `bubbles drawn on inactive start =
  false`.
- **AC9** Speed: in `tree_links_speed`, the camera sits on the start at zoom step 5, the tree
  is open and 300 updates are run with the camera dragged back and forth across 400 px. The
  average frame time stays under 16.7 ms and no frame is over 50 ms; logged as average, p95
  and slowest.
- **AC10** Earlier scenarios (the tree and inventory shots of the minimap and the HUD
  scenarios, the key-opening scenario with `ac6_tree`) still end without an exception, and the
  tree's node frames, tooltips and points bar look the same as before.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `tree_links_zoom_far`: start a new Marauder with default kit, wait for the zone, open the
  tree with P, set zoom step 3 and centre on the start node, wait ~10 updates, shoot
  `tree_links_zoom_far`, log the counts of AC3 and the bubble numbers, close the tree.
- `tree_links_zoom_near`: same, zoom step 5; give the player three passive points, take three
  nodes in a row from the start with the tree's own allocation code, wait ~10 updates, shoot
  `tree_links_zoom_near`, log the counts of AC3.
- `tree_bubbles`: zoom step 5 on the start with nothing taken, shoot `tree_bubbles`; log the
  bubble numbers and the character panel's values (AC5). Then another zoom step and the
  camera on an inactive start, shoot `tree_bubbles_inactive`, log AC8.
- `tree_bubbles_plus10`: give one point, take a "+10 Strength" node next to the start (or
  the path to one, giving the points it needs), shoot `tree_bubbles_plus10`, log Strength
  before/after and the panel value.
- `tree_links_speed`: AC9. Logs the three timings and "exceptions = 0".

# Allowed differences
- The bubbles' position and size inside the medallion are **unverified** against the real game
  (reference F5); keep them inside the medallion's central circle, readable and not touching
  the links.
- Link thickness may differ from the game by a few pixels at the lowest zoom steps.
- The font is the project's font, not PoE's Fontin.
- The arcs may use the outline instead of the curve pictures (see Scope 1) as long as the
  summary says so.
