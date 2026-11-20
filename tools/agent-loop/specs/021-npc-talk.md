---
id: 021-npc-talk
title: NPC talk: click an NPC, walk to them, pick from an option list and read their speech
todo_item: D02 NPC talk: name plate, option list and speech text
reference: 021-npc-talk.md
scenarios: npc_menu, npc_speech, npc_walk_talk
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Town NPCs, the Dying Exile (C04), quest givers and vendors are all reached the same way in PoE 1: you click
the NPC, the character walks up to them, and a list of options opens under their name. Picking an option
shows the NPC's words in a speech panel; "Goodbye" or Escape closes everything. Build that talk window on top
of the UI kit (D01: `UiPanel`, `UiButton`, `UiList`, `UiText`) so that C04 and the town items can use it.

# Scope
1. **NPC actor** (`Npc`, in `src/Exile`): a standing, clickable actor with an id (`Metadata/NPC/Act1/...`
   from T:npcs), a display name, a position and a click radius. The test places NPCs in The Twilight Strand
   (in code or in the area's `.properties`). There is no NPC art yet: draw a placeholder (the Marauder idle
   sheet, or a plain figure) with the **name in a white label over the head**; the label is brighter while the
   mouse is over the NPC.
2. **Click path**: a left click on an NPC (inside its click radius) makes the player walk to within talk range
   (about 150 px; **UNVERIFIED**) and then opens the talk window. If the player is already in range it opens
   at once. A click elsewhere while walking to the NPC cancels the talk. A click on an NPC never also attacks
   or moves past the NPC. Moving more than about 400 px away from the NPC closes the window.
3. **Option list window** (`NpcTalkPanel`; pieces cut with `cut_ui_piece.py` into `resources/poe/ui/npc/`,
   the plain non-4K ones): the NPC's name at the top (gold, centred), then one row per option on
   `NPCMenuBar` (396×71 atlas px), or `NPCMenuBarWide` (642×71) when a label is long, rows separated by
   `NPCDivider` (257×4). The list is centred at x = 960 with its top at about y = 150. Row looks: normal,
   hover (brighter), pressed. Text at least 28 px high (Phase 1 rule). Order, as in the game: **QuestReward**
   options first, then **Quests**, then **Gossip**, then the trade options (**BuyItems**, **SellItems**,
   **IdentifyItems**), and "Goodbye" last; inside a category the table order. QuestReward and Quests rows carry
   a gold marker before the label (any clear mark; say which in the summary).
4. **Speech window**: picking a gossip or quest option replaces the list by a speech panel: the option's title
   on `NPCSpeechBar` (751×71), the text (T:npctextaudio `Text`) wrapped on the `NPCTextFade` (688×64) backing
   inside a `UiList` + `UiText`, so a long text scrolls with the wheel; under it a "Continue" button (back to
   the list) and a "Goodbye" button (closes). Paragraph breaks of the table (`\r\n\r\n`) keep their blank
   line. Escape closes the speech panel and the list in one press.
5. **Data**: `resources/npc_talk.txt` (UTF-8), a comment naming the table and row on each line: NPC id, option
   title, `Category`, text key (T:npctextaudio `Id`). No flags (visibility is D03: this item lists every option
   of the file). Test content, looked up with `lookup.py` (T:npctalk rows by `NPCKey` and `DialogueOption`):
   - Tarkleigh (T:npcs r0): `Hillock Reward` (QuestReward, `TarkleighHillockReward`, T:npctextaudio r20),
     `Brutus` (Quests, `TarkleighBrutusQuest`, r22), `Introduction` (Gossip, `TarkleighIntroduction`, r21),
     `Lioneye's Watch` (Gossip, `TarkleighOnTown`, r24), `Purchase Items` (BuyItems), `Sell Items`
     (SellItems). The trade options show a plain "Not yet" speech until the vendor items exist.
   - the Dying Exile (T:npcs, find his row; talk rows T:npctalk r173–176, texts T:npctextaudio r154–156):
     `Introduction` with the text of r154, no trade options.
   The game must not read the game's files at run time.
6. **UI rules**: while the talk window is open a click on it is consumed (D01 hit-testing, never also walks);
   the world keeps updating behind it; it is drawn above the world and HUD; opening the inventory or character
   panel closes it.

# Out of scope
- Flags, quest states and which options show when (D03, C06); giving quest rewards; shop, gamble, identify
  and respec windows; NPC voices and portraits; real NPC sprites and the town; NPCs that walk; the speech cut
  short by a monster (C04); gamepad.

# Acceptance criteria
- **AC1** `npc_menu.png`: the player stands near Tarkleigh (placeholder with the label "Tarkleigh" over his
  head), the list is open, rows from the top: `Hillock Reward` (marked), `Brutus` (marked), `Introduction`,
  `Lioneye's Watch`, `Purchase Items`, `Sell Items`, `Goodbye`; "Tarkleigh" is shown at the top of the window;
  the list is centred within 40 px of x = 960 and its top is between y = 100 and y = 220; the rows use the
  game's menu-bar art with dividers; all text at least 28 px high and not cut off.
- **AC2** `notes.txt` of `npc_menu` logs `option k: <title> category=<Category> marked=<bool>` for each row in
  drawn order, and `categories ordered = true`.
- **AC3** `npc_menu.png` shows `Introduction` in hover look (the real mouse put on it); `notes.txt` logs
  `row Introduction look=HOVER` and `look=NORMAL` for the others.
- **AC4** `npc_speech.png`: after clicking `Introduction`, the speech panel shows the title "Introduction" and
  the text of T:npctextaudio r21 word for word, wrapped inside the panel, with "Continue" and "Goodbye"
  buttons. `notes.txt` logs `speech text equals table = true`, the number of lines and the widest line in px
  (≤ the block width).
- **AC5** `npc_speech` also opens `Hillock Reward` (r20) and logs `paragraphs = 2`; and logs `first visible`
  before and after 3 wheel steps on a text that needs scrolling (greater after), or "fits" if none does.
- **AC6** `notes.txt` of `npc_walk_talk`, each case with the player position before and after:
  (1) a click on the NPC from 600 px: `talk window open = false` right after the click, then `true` once the
  player is within 150 px, with the distance logged (≤ 150) and the walk stopped; (2) a click from 80 px
  opens it in the same update; (3) a click inside the open window logs `consumed = true`, `player moved =
  false`; (4) the player moved 450 px away closes it; (5) a click on empty ground while walking toward the
  NPC cancels the talk (`open = false` at arrival); (6) Escape closes the speech panel and the list at once;
  (7) "Goodbye" closes it. A second NPC (the Dying Exile) opens his own list (`Introduction`, `Goodbye`).
- **AC7** `npc_walk_talk` logs `attacks started = 0` for the clicks on NPCs, and that opening the inventory
  while the talk window is open gives `talk window open = false`, `inventory open = true`.
- **AC8** Speed: with the option list open and with the speech panel open, the average frame time over 300
  updates stays under 16.7 ms and no frame goes over 50 ms; scaled menu pictures are cached. Earlier scenarios
  (ui_kit_*, death screen, inventory, starting kit, attack by clicking) still run to the end without an
  exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `npc_menu`: Tarkleigh about 300 px from the player; click him through the real click path, let the player
  walk up, put the real mouse on `Introduction`, shoot `npc_menu.png`, log AC2, AC3 and frame times.
- `npc_speech`: click `Introduction`, shoot `npc_speech.png`, log AC4; `Continue`, then `Hillock Reward`, log
  AC5 and frame times.
- `npc_walk_talk`: the seven cases of AC6 and the checks of AC7.

# Allowed differences
- The placeholder look and label font, the quest marker, the scale of the menu pictures (62.5 % or 68 %),
  positions within the ranges above, the rows' text colours.
- The Dying Exile's text may be any of T:npctextaudio r154–156; say which in the summary.
