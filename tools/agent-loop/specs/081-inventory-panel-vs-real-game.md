---
id: 081-inventory-panel-vs-real-game
title: Match the inventory panel and item tooltips to the real game
todo_item: QA06 Every panel: inventory, character panel, passive tree, stash, vendors, world panel, quest
reference: 081-inventory-panel-vs-real-game.md
scenarios: qa_inventory_empty, qa_inventory_kit, qa_inventory_tooltips
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA06 lists a dozen panels; one session cannot compare them all. This is the **first slice: the
inventory panel (I) and the item tooltips**. Put our inventory next to the real one and fix what a
player would notice: the panel's size and place, the title bar, the equipment area's slots
(position, size, faint slot silhouettes), the five flask slots, the gold counter, the 12×5 bag grid
(cell size, line colour, the dark cell background), item pictures, socket art, and the tooltip of
a normal, a magic and a rare item.

The real picture is `C:\Projects\poe-extract\inventory.png` (2560×1440, a new character in the
Twilight Strand with the inventory open: a Driftwood Club-like sword in the main hand, two life
flasks and one mana flask, 49 gold, a Scroll of Wisdom stack and a few items in the bag). Scale ×0.75
to 1920×1080 before measuring. It shows the "Inventory / Cosmetics" tab strip and weapon-swap
"I / II" buttons that this project does not have: list them as "left out", do not add them.

# Scope
1. **Reference frames.** `inventory.png` first. For tooltips of a magic and a rare item and for sockets
   with links, find 1080p-or-better frames with `video-frames.py` (queries in the reference file);
   log the video id and time in `notes.txt`.
2. **Measure and compare per element**, ours (1920×1080 capture) against the reference scaled to
   1920×1080: the whole panel box, title bar, main-hand slot, off-hand slot, helmet, body armour,
   amulet, both rings, gloves, boots, belt, the five flask slots, the gold counter (coin and number),
   the bag grid box and its first and last cell, the close button.
3. **Fix the fixable differences**: positions, sizes, art (use the game's own UI pieces with
   `cut_ui_piece.py`, never drawn shapes), the number font and colour, the grid line colour, what
   the empty slots show (the game draws faint silhouettes of the item type). State which constant moved
   and by how much.
4. **Item tooltips.** Compare ours with the frames: header art per rarity, name font and colour,
   the separators, line spacing, the colour of modifier lines (blue), requirements line, width of the
   box, where the box sits relative to the cursor and how it stays inside the screen.
5. **Side-by-side images** per scenario: ours left, the reference right (each 1920×1080 or the same
   crop of both), captioned with the source.

# Out of scope
- The other panels of QA06 (character, tree, stash, vendors, world panel, journal, Escape menu, speech
  panels): later slices.
- Adding the Cosmetics tab, weapon-swap buttons, or anything the project lacks.
- Changing what the panel does (drag, drop, equip rules): look and position only.
- The world behind the panel and the HUD (QA02, QA05).

# Acceptance criteria
- **AC1** Layout: `notes.txt` logs, for each element of Scope 2, our box (x, y, w, h at 1920×1080) and the
  reference's box measured the same way (say how: by eye from the scaled picture, ±3 px). Every centre
  is within 10 px of the reference's and every width and height within 8 %. A larger gap is either fixed
  or listed in AC6 as "not fixable" with the reason.
- **AC2** Art: `notes.txt` names the UI atlas piece used for each element of AC1 and the piece the real
  game uses (same, or why it differs). `qa_inventory_empty.png` has no drawn rectangle or circle where
  the game has a UI piece.
- **AC3** Grid: our bag grid has 12 columns × 5 rows; `notes.txt` logs the cell size in pixels (ours and
  the reference's, within 1 px) and the number of cells; the dark cell background and line colour
  are logged as RGB for both, within 20 per channel.
- **AC4** With items: `qa_inventory_kit.png` shows the real starting kit (weapon equipped, flasks in
  slots 1, 2 and 5, a Scroll of Wisdom stack, a two-socket linked item and one gem in the bag, a gold
  amount of 49). The stack count's font, size and corner are logged against the reference's. The gold
  number sits within 8 px of the reference's place relative to its coin.
- **AC5** Tooltips: `qa_inventory_tooltips.png` shows three tooltips (normal, magic, rare) hovered over
  items in the bag. `notes.txt` logs per tooltip: box width and height, header height, name colour (RGB),
  modifier colour (RGB), and the frame's values, with colours within 25 per channel and widths within
  10 %. The box never leaves the screen (log the four edges for a tooltip on an item in the bottom-right
  cell).
- **AC6** Differences: `notes.txt` lists at least 8 numbered differences found (where, what a player
  would see, "fixed", "not fixable: reason" or "left out: reason"); each "fixed" shows in this build's
  screenshots or logged values.
- **AC7** Compare images: `qa_inventory_<scenario>_compare.png` exist for the three scenarios. A
  scenario with no usable frame says **UNVERIFIED** and is judged by AC1 to AC5.
- **AC8** Behaviour unchanged: the earlier scenarios `inventory_panel`, `equipment_slots`,
  `unidentified_items`, `vendor_sell`, `stash_panel`, `character_panel_stats` and `death_screen` end
  without an exception (use the names that exist in `CaptureScenarios.java`).
- **AC9** Speed: the average frame time over 300 updates with the inventory open and a tooltip showing
  stays under 16.7 ms, and no frame goes over 50 ms.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `qa_inventory_empty`: new character in the Strand, inventory open, nothing equipped or carried;
  shoot the full screen and the panel crop; log AC1, AC2, AC3.
- `qa_inventory_kit`: the real starting kit plus the extra items of AC4; shoot; log AC4.
- `qa_inventory_tooltips`: put a normal, a magic and a rare item in the bag, hover each in turn (and one
  in the last cell); shoot each; log AC5. The last scenario writes the difference list (AC6) from a table
  in its code, and all three write their `_compare.png` (AC7) and the speed numbers (AC9).

# Allowed differences
- The real picture is 2560×1440; scaling by 0.75 moves a measured edge by 1 to 2 px.
- The world behind the panel is darker and bluer in the real picture.
- Item pictures of items our game does not have may differ; compare the panel, not the item art.
- The Inventory/Cosmetics tabs, the "I / II" swap buttons, the minimap, the Shop and Menu buttons,
  and the party list at the left are "left out".
