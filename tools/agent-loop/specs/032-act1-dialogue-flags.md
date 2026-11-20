---
id: 032-act1-dialogue-flags
title: Act 1 dialogue comes from the game's table and each option shows or hides by quest flags
todo_item: D03 Act 1 dialogue data and the flags that show or hide each option
reference: 032-act1-dialogue-flags.md
scenarios: dialogue_flags_options, dialogue_flags_panel
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Today `resources/npc_talk.txt` holds only Tarkleigh's and the Dying Exile's options, typed in by hand, and every
option always shows. Make the whole Act 1 dialogue of the town NPCs (Nessa, Tarkleigh, Bestel) and of Captain
Fairgraves and the Dying Exile come from the game's `npctalk` table, with the flag columns that decide when an
option is visible and what it sets when it is read. The talk panel then lists only the options whose flags fit
the character's `QuestFlags`, and reading an option sets its flags, as in the game (Tarkleigh's "Introduction"
sets `TarkleighIntroduced`, which unlocks the other NPCs' gossip about him).

# Scope
1. **Data file.** Extend `resources/npc_talk.txt` (same writing rules and comment style as today: the header
   names the `lookup.py` commands used, every line ends with ` # T:<table> r<row>`). Copy, in table order:
   - T:npcs for Nessa r1, Tarkleigh r0, Bestel r2, Captain Fairgraves and the Dying Exile r6 (names);
   - T:npctalk r0–22 (Nessa), r23–57 (Tarkleigh), r58–79 (Bestel), r164–172 (Captain Fairgraves), r173–176
     (Dying Exile). The existing `option` lines change shape: each now also carries `QuestFlag1` (flags that
     must all be set), `QuestFlag2` (flags of which none may be set), `QuestFlag3` (flags set when the option is
     read), `QuestFlag4`, `QuestFlag5`, the `Category`, the list of text keys (several keys = several
     paragraphs or one per class), and the offer id of `QuestRewardOffersKey` (or `-`). Keep the file's
     fields split by ` | ` and a flag list written as comma-separated ids, or `-` for none.
   - T:npctextaudio rows used by those options (r0–67 and r145–156 by the TODO; take only the keys the rows
     above reference). Several texts per row are one per class: the file keeps the `Characters` value next to
     each text and the game picks the Marauder's (`Metadata/Characters/Str/Str`) or the text with no class.
     Texts word for word, line breaks as `\n`.
   Rows of the Dying Exile (T:npctalk r174 "_no_weapon_", r175 "_have_weapon1_", r176) keep the hidden titles
   they have today; `DyingExileScene` must keep working unchanged in what it shows.
2. **Flag test.** `NpcTalk.Option` gains the flag lists. A method `optionsOf(npcId, flags)` (flags = the
   character's `QuestFlags`) returns the options in the game's order (category rank, then table order, as now)
   whose `QuestFlag1` flags are all set and whose `QuestFlag2` flags are all unset. `optionsOf(npcId)` without
   flags keeps working for old callers (all options), or its callers are moved to the new one.
3. **Reading an option.** When the player picks an option, its `QuestFlag3` flags are set (and `QuestFlag4`,
   when the reference file shows it has the same effect; see the reference, "What the flag columns mean").
   Reading an option with no text key and no offer does nothing more. Two rows of the same title (for
   example Tarkleigh's two "Introduction" rows r23 / r24) are never both visible: the flags decide.
4. **The talk panel uses it.** `NpcTalkPanel` asks for the visible options with the live flags, so the list
   changes after an option has set a flag, and an option that sets its own hiding flag disappears the next time
   the list is drawn (as the game does for one-shot options). The Marauder's text is shown.
5. **Debug hook for scenarios:** a way to set and clear flags on the running game's `QuestFlags` and to ask
   for the visible option titles of an NPC, without opening the panel.
6. **Class texts.** A helper `NpcTalk.textFor(key, characterClass)` returns the text for the class (Marauder
   now), falling back to the text with no class. Log which text it picked.

# Out of scope
- Quest rewards and the reward window (D04: a QuestReward option still lists, with its offer id kept in the data
  and nothing happening when it is picked beyond setting its flags), the shop and sell windows (D07, D11),
  NPC sprites and their placement in town (M01, Z01-NPC), voice lines (`NPCTextAudio.Audio`), Acts 2 and up,
  league NPCs, the other classes' art.
- Setting the quest flags themselves: only the debug hook and the existing Hillock flags set them for now.
- Saving flags to disk (S01).

# Acceptance criteria
- **AC1** `notes.txt` of `dialogue_flags_options` logs the data load: for each of the five NPCs the number of
  options loaded and the row range, equal to the table: Nessa 23 (r0–22), Tarkleigh 35 (r23–57), Bestel 22
  (r58–79), Captain Fairgraves 9 (r164–172), Dying Exile 4 (r173–176), and the number of texts loaded.
- **AC2** For the flag set **A = new character in town** (only `Visited-1_town` set, nothing else), the log
  lists the visible option titles, in the game's order, of Nessa, Tarkleigh and Bestel. They equal the result
  of applying `QuestFlag1` (all set) and `QuestFlag2` (none set) of the table rows by hand: Tarkleigh shows one
  "Introduction" (r23, hidden by `a1q1-QuestRewardTaken`) and not the r24 one; no "Brutus" option shows for
  any of them (needs `Visited-1_7`).
- **AC3** For flag set **B = `Visited-1_town`, `a1q1-KilledHillock`, then `a1q1-QuestRewardTaken`** the log
  shows Tarkleigh's "Hillock Reward" (r25, QuestReward) first while only `a1q1-KilledHillock` is set, and gone
  once `a1q1-QuestRewardTaken` is set, while "Introduction" now resolves to r24. Reading r23 sets
  `TarkleighIntroduced` (logged before and after).
- **AC4** For flag set **C = A + `a1q5-ReceivedQuest`** the log shows Nessa's and Bestel's visible options
  with the Mercy Mission rows that fit (rows 1, 2 and the Bestel ones whose flags fit), and for **D = A +
  `Visited-1_7`, `a1q2-ReceivedQuest`** then **+ `a1q2-KilledBrutus`** shows Nessa's "Brutus" r10 and r12,
  Tarkleigh's r26 and r27, and Bestel's r66 appearing and disappearing exactly as their flags say. Each of
  these rows is logged as `r<row> <title> present [..] missing [..] -> visible = true/false`.
- **AC5** The Marauder's text for Tarkleigh's "Introduction" (key `TarkleighIntroduction`) equals the text of
  T:npctextaudio r21 word for word; Nessa's introduction (keys `NessaIntro1`…`NessaIntro7`) logs which of the
  seven texts is the Marauder's and that the picked text equals the table's Marauder row; a key with no class
  specific text logs the fallback used. Every text key referenced by a loaded option has a text (`missing
  keys = 0`).
- **AC6** Reading an option sets its flags: the log shows the flag set before and after reading Nessa's
  "Introduction" (r0, `NessaIntroduced`), Tarkleigh's r23 (`TarkleighIntroduced`) and Bestel's r58
  (`BestelIntroduced`), and that a second read does not add or lose any flag.
- **AC7** `dialogue_tarkleigh_1.png`: Tarkleigh's panel in set **A**: the list shows the visible options only
  (Introduction, then the trade rows by category order, "Goodbye" last). `dialogue_tarkleigh_2.png`: after
  `a1q1-KilledHillock`: the gold-marked "Hillock Reward" row is first. `dialogue_tarkleigh_3.png`: after
  `a1q1-QuestRewardTaken`: the reward row is gone and "Introduction" shows the r24 text in the speech panel.
  All text 28 px or more, as the NPC panel already is.
- **AC8** `DyingExileScene` still plays its three texts: a log line says the exile's first text with and
  without a weapon equals T:npctextaudio r156 / r154, and the old Dying Exile scenario still runs to the end.
- **AC9** Speed: the average frame time over 300 updates with the Tarkleigh panel open and options being
  re-evaluated every update stays under 16.7 ms and no frame goes over 50 ms. Earlier scenarios (NPC talk,
  Dying Exile, quest journal, chests, quest tracker) still run to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `dialogue_flags_options`: no screenshots. Load the data (AC1), set flag sets A, B, C, D in turn on a fresh
  `QuestFlags` and log the visible titles and the per-row lines (AC2–AC4), log the text checks (AC5), read the
  three introductions through the real read path and log the flags (AC6), play the Dying Exile check (AC8).
- `dialogue_flags_panel`: open Tarkleigh's panel through the real click path in set A and shoot
  `dialogue_tarkleigh_1.png`; set `a1q1-KilledHillock`, reopen, shoot `_2`; set `a1q1-QuestRewardTaken`, reopen,
  click "Introduction", shoot `_3` (AC7); log the frame times (AC9).

# Allowed differences
- The exact order of two options of the same category follows the table's row order, not the game's own
  unseen sort, when the table gives no other hint.
- Where the table gives no text (the reward rows, trade rows), the panel shows what it shows today.
- The meaning of `QuestFlag4` and `QuestFlag5` may stay a documented guess (see the reference) as long as the
  logged behaviour matches AC3 and AC6.
