---
id: 080-hud-vs-real-game
title: Match the HUD's globes, flasks, skill bar, XP bar and ground labels to the real game
todo_item: QA05 The HUD: life and mana globes, flasks, skill bar, XP bar, minimap, buff icons, ground labels
reference: 080-hud-vs-real-game.md
scenarios: qa_hud_full, qa_hud_states, qa_hud_buffs_minimap, qa_hud_labels
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA05: put our full HUD next to the real one and fix what a player would notice: where the two
globes, the flask slots, the skill slots and the XP bar sit and how big they are, which art they
use, the key letters under them, the minimap and quest tracker in the top right corner, the buff
icons at the top left, and the labels of items and currency lying on the ground (colour, font,
size, spacing). The HUD was built piece by piece (`Hud.java`: specs 002, 014, 020, 025, 027,
066) and never compared as a whole with the game.

The real picture on this PC is `C:\Projects\poe-extract\HUD screenshot.png` (2560×1440, a new
Marauder-like character in the Twilight Strand at the point "Enter town for your reward"). Scale it
to 1920×1080 (×0.75) before measuring. It also shows things this project does not have (a Shop
button, an "i" button, a party list at the left, three small buttons at the far left, a Menu
button under the frame): they are listed in the differences as "left out", not added.

# Scope
1. **Reference frames.** Use `HUD screenshot.png` first (it is the real game at 1440p).
   For the ground labels, buffs, a full XP bar and flasks with charges, find 1080p-or-better
   PoE 1 frames with `video-frames.py` (reference file lists queries) and log the video id and time.
2. **Measure and compare, per element,** its centre or box, size, and art, in our 1920×1080
   capture and in the reference scaled to 1920×1080: the left frame (`MainLeft`) and right
   frame (`MainRight`), life globe, mana globe (and the empty look, the filled look and the
   half-filled liquid line), the five flask slots (frame, liquid, key digits 1 to 5), the five
   skill slots of the bottom row plus the second row (Q W E R T) with their key letters, the
   XP bar along the bottom, the minimap square and its frame, the quest tracker under it, the
   buff icons at the top left.
3. **Fix the differences** that are fixable: positions and sizes (the constants at the top of
   `Hud.java`), art pieces (use the game's own UI pieces with `cut_ui_piece.py`, never
   drawn shapes), key letter font, size, colour and place, text colours. If a size
   changes, say which constant moved and by how much.
4. **Ground labels.** Items and currency on the ground: compare our label (`ZoneScene`,
   `LABEL_SIZE` 22, `LABEL_BACK` black at 200 alpha) with the game's: font size, background
   alpha and edge, text colour per rarity (white normal, blue `#8888FF` magic, yellow `#FFFF77`
   rare, brown `#AF6025` unique, teal currency `#AA9E82` as listed in the reference file; check
   them against the frames), gem labels, height above the item, stacking spacing when labels
   overlap, and the highlight when hovered.
5. **Side-by-side images.** For each scenario, ours on the left and the reference on the right
   (each 1920×1080, or a crop of the same region of both), captioned with the source.

# Out of scope
- The panels (QA06), skill effects (QA07), monster name plates and life bars, boss bar (QA04
  later slice), the Strand's ground and light (QA02), sounds.
- Adding the real game's Shop button, "i" button, Menu button, party list, social buttons and
  chat: list them under differences as "left out".
- Changing what the HUD does (cooldown sweeps, mana-short blue, aura-reserved globes, the
  level-up buttons): only look and position.

# Acceptance criteria
- **AC1** Layout: `notes.txt` logs, for each of these elements, our box (x, y, width, height at
  1920×1080) and the reference's box measured the same way: left frame, right frame, life
  globe, mana globe, flask slot 1 and slot 5, skill slot 1 (first of the bottom row) and the last
  of the second row, XP bar, minimap frame, quest tracker's first line. Every centre is within
  12 px of the reference's, and every width and height within 10 % (the reference's value is
  read by eye from the scaled picture; log how). A larger gap is listed in AC6 as "not fixable"
  with the reason, or fixed.
- **AC2** Art: `notes.txt` names the UI atlas piece used for each element in AC1 and the piece
  the real game uses (same name or the reason it differs). No HUD element in
  `qa_hud_full.png` is a drawn rectangle or circle where the game has a UI piece.
- **AC3** States: `qa_hud_states.png` shows life at 100 %, 50 % and 0 % and mana likewise
  (three shots), flasks full, half-charged and empty, and a skill with too little mana. `notes.txt`
  logs the liquid's top edge in pixels for each life/mana level; for 50 % it lies within 8 px of the
  globe's vertical middle of the reference picture's globe (measure the real globe from a frame
  where it is half full, or say **UNVERIFIED**), and the globe is empty (no liquid pixel) at 0 %.
- **AC4** Key letters: `notes.txt` logs the text, font size and colour of the flask digits 1 to 5
  and of the skill keys (Q, W, E, R, T and the mouse buttons), and the reference's. Digits sit under
  their flask slot, letters under their skill slot, as in the reference (positions within 10 px).
- **AC5** Top right and top left: `qa_hud_buffs_minimap.png` shows the minimap, the quest
  tracker under it, and two buff icons (one flask buff with its seconds, one debuff). The
  minimap's box and the tracker's first line are within 12 px of the reference's. The tracker does
  not cover the minimap. Buff icon size and spacing are logged against the reference
  frame (**UNVERIFIED** where no frame shows a buff).
- **AC6** Ground labels: `qa_hud_labels.png` shows at least eight labels at once: a normal, a
  magic, a rare, a unique item, a currency stack, a gem, a quest item and a Scroll of Wisdom,
  some close enough to overlap. `notes.txt` logs each label's text colour (RGB) and the
  reference colour for its kind, font size, background alpha, and the pixels between a label and
  the item it names. Colours are within 25 per channel of the game's; labels never overlap each
  other in the shot.
- **AC7** Differences: `notes.txt` lists at least 8 numbered differences found (where, what a
  player would see, "fixed", "not fixable: reason" or "left out: reason"). Each "fixed" is
  visible in this build's screenshots or logged values.
- **AC8** Compare images: `qa_hud_<scenario>_compare.png` exist for the four scenarios (ours left,
  the real frame right, caption with the source). A scenario with no usable frame says
  **UNVERIFIED** and is judged by AC1 to AC6.
- **AC9** Behaviour unchanged: the earlier scenarios `minimap_start`, `buff_icons`, `flask_charges`,
  `flask_list`, `gem_xp_numbers`, `monster_drops_pictures` and `death_screen` end without an
  exception.
- **AC10** Speed: the average frame time over 300 updates of `qa_hud_labels` (eight labels and
  all HUD parts drawn) stays under 16.7 ms and no frame goes over 50 ms.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `qa_hud_full`: the Strand at the start position with the real starting kit (flasks 1, 2 and 5, one
  bound skill), XP bar partly full, a quest in the tracker; shoot the full screen; log AC1 and AC2.
- `qa_hud_states`: the same player, set life/mana to 100 %, 50 %, 0 %, flasks full/half/empty and a
  skill that costs more mana than the player has; shoot each state's bottom strip; log AC3 and AC4.
- `qa_hud_buffs_minimap`: drink a flask (buff) and apply bleed (debuff); shoot the top corners; log
  AC5.
- `qa_hud_labels`: drop the items and currency of AC6 within 400 px of the player; shoot; log AC6
  and AC10. The last scenario writes the difference list (AC7) from a table in its code, and all
  four write their `_compare.png` (AC8).

# Allowed differences
- The real picture is darker and tinted blue by the Strand's lighting; compare the HUD only, not
  the world behind it.
- The real game's resolution is 2560×1440, ours 1920×1080: scaling by 0.75 can move a measured edge
  by 1 to 2 px.
- Elements the project does not have (Shop, "i", Menu, party list, social buttons, chat, the
  small "L9" player list) are "left out".
- Portrait art of the real frame (the statue figures beside the globes) is the same art
  as our `MainLeft`/`MainRight`; the globes' swirl animation is not reproduced.
