---
id: 024-quest-states-journal
title: Quests keep flags and a journal shows the text of the state that fits, starting with Enemy at the Gate
todo_item: C06 Quest states and the journal, with "Enemy at the Gate"
reference: 024-quest-states-journal.md
scenarios: quest_flags_hillock, quest_journal_panel
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Give the game a quest system built on flags, as the real game has: a quest is a list of states, each state has
flags that must be set and flags that must be missing, and the journal shows the text of the first state
whose flags fit. Copy all nine Act 1 quests' states from the game's table into a data file, wire the flags of
"Enemy at the Gate" to what happens on The Twilight Strand (Hillock is seen, Hillock is killed), and show the
quest list in a plain journal panel opened with the key U.

# Scope
1. **Flag set.** A `QuestFlags` class (a set of flag ids as strings) per character: `set`, `has`, `clear`,
   and a change counter so other code (the tracker of C07) can see that something changed. It is saved with
   the area instances of the game session (not to disk: S01 does that later). Flags set once stay set.
2. **State data file** `resources/quests.txt` (plain text, written like `resources/npc_talk.txt`: header
   comment saying it is copied from the game's tables with the `lookup.py` commands used). It holds the quest
   list T:quest r0–8 (`Id`, `Name`, `Type` Normal / Optional) and **all** T:queststates rows r0–72 in table
   order (quest id, `Order`, `FlagsPresent`, `FlagsMissing`, `Text`, `Message`). Texts word for word, newlines
   in a text written as `\n`. Rows r45–r47 list flags of Act 3 (`a3q13-…`): copy them as they are.
3. **Quest logic** (`Quest` / `QuestLog` or similar): for a quest, `currentState(flags)` returns the state with
   the lowest `Order` whose `FlagsPresent` are all set and whose `FlagsMissing` are all unset; none → the
   quest is not started (not shown). `isComplete` = the state at `Order` 0 is the one shown.
   **Two flags are treated as always set in this build** and logged as such: `CompletedPassivePointTutorial`
   and `CompletedAllTutorials` (tutorials are not in the plan), so the table's tutorial state for
   `a1q1` (r2) never wins.
4. **Flags set by The Twilight Strand** (only these; every other flag is set by a later item):
   - `a1q1-SeenHillock`: set the first time the player is within **1400 px** of a living Hillock (a check in
     the zone's update, once per second is enough);
   - `a1q1-KilledHillock`: set when Hillock dies;
   - `Visited-1_town`: set by the zone loader when the player arrives in the area `1_1_town` (the area does
     not exist yet: provide the method `QuestFlags.visited(areaId)` that sets `Visited-<areaId>` and call it
     from the zone loader for every area entered, so C08 and Z01 need no change);
   - `a1q1-QuestRewardTaken`: not set by any game event yet (Tarkleigh's reward is D03/Q-items); a debug call
     sets it for the scenario.
5. **Journal panel** on the key **U** (toggle; Escape closes; the key goes through the key-binding screen like
   the others if that screen lists actions, otherwise a fixed key is fine). Built with the UI kit (D01): a
   `UiPanel` with the title "Quest Journal", a `UiList` of the quests that have a current state (Normal quests
   first, then Optional ones; inside each group in table order), the name in white and "(Optional)" appended
   for optional quests, completed quests with a "Quest Complete" suffix in gold. Selecting a quest shows
   its current state's `Text` wrapped in a text block under or beside the list. Text at least 28 px. A click
   on the panel never moves the player. Only quests with a fitting state are listed: at the start of a new
   game the list is empty and shows "No active quests".
6. **Test hooks.** A way for a scenario to set and clear flags, to ask for the current state of a quest, and
   to open the journal panel.

# Out of scope
- The quest tracker on the HUD and the banner (C07), quest rewards and reward screens (D03 and the Q items),
  the flags of the other eight quests (they are only data for now), map pins (`MapPinsKeys`, `MapPinsTexts`),
  quest sound effects, the quest icons (`Icon_DDSFile`), saving flags to disk (S01), the tutorial states.
- Nothing about `Visited-…` for areas other than through the generic method above.

# Acceptance criteria
- **AC1** `notes.txt` of `quest_flags_hillock` logs the data file load: `quests = 9`, `states = 73`, and for
  `a1q1` the five states in order with their `Order`, flags present and flags missing, equal to T:queststates
  r0–4 (written next to the table row: `r0 Order 0 present [a1q1-QuestRewardTaken]`, …).
- **AC2** The same log has, for a new game, `a1q1 state = none` (not started), then after the player is
  placed 1500 px from Hillock `flag SeenHillock = false`, after moving to 1300 px `flag SeenHillock = true`
  with state `Order 4` and the shown text exactly
  `A large zombie called Hillock is attacking the town. Kill him to gain access.` and message `Kill Hillock`.
- **AC3** After Hillock is killed in the scenario, `notes.txt` logs `flag KilledHillock = true`, state
  `Order 3`, text exactly `You have killed Hillock, the zombie attacking the town. Enter through the gate for
  a reward.` and message `Enter town for your reward` (the tutorial state r2 does not show; the log names the
  two tutorial flags as "treated as set").
- **AC4** `notes.txt` logs, after the flag `Visited-1_town` is set (through the generic `visited` path; the
  flag id is the one in T:queststates r1, see the reference file), state `Order 1`, text exactly
  `You have killed Hillock, the zombie attacking the town. Talk to Tarkleigh for a reward.`; after
  `a1q1-QuestRewardTaken` is set, state `Order 0`, text exactly
  `Quest Complete - You have killed Hillock and received a reward from Tarkleigh.` and `isComplete = true`.
  Clearing every flag again gives `state = none`.
- **AC5** For each of the other eight quests the log gives one line with the number of states loaded and the
  row range, which must equal the table: a1q1 5 (r0–4), a1q2 7 (r5–11), a1q3 8 (r12–19), a1q4 9 (r20–28),
  a1q5 6 (r29–34), a1q6 13 (r35–47), a1q9 8 (r65–72); a1q7 and a1q8 together r48–64 (17 rows), each count
  logged and the sum of all nine = 73. One more check: with only `a1q3-SeenMerveil` set, the state is
  `Order 5` ("Kill Merveil"), and with `a1q3-SeenMerveil` and `a1q3-QuestRewardTaken` set it is `Order 4`
  (first fitting state wins, not the most specific).
- **AC6** `quest_journal_1.png`: the new game with U pressed: the panel "Quest Journal" with "No active
  quests". `quest_journal_2.png`: after Hillock is seen: one line "Enemy at the Gate" selected and the text
  "A large zombie called Hillock is attacking the town. Kill him to gain access." wrapped in the panel, all
  text readable (28 px or more). `quest_journal_3.png`: after Hillock's death and the town flag, with the
  second text; and a fourth shot `quest_journal_4.png` with a1q1 complete (gold "Quest Complete") and a second
  quest listed after setting `a1q5-ReceivedQuest` ("Mercy Mission", state `Order 5`, message "Talk to
  Bestel"). The "(Optional)" suffix follows T:quest `Type`: the table says `Normal` for a1q5 (r1), so no
  suffix is shown for it; the log states the type read from the table for each quest.
- **AC7** `notes.txt` logs that a click inside the open journal panel did not give a move order to the player
  (`player target unchanged = true`), and that U toggles it open and closed (`open = true`, `open = false`).
- **AC8** Speed: the average frame time over 300 updates with the journal open and the flag check running
  stays under 16.7 ms and no frame goes over 50 ms. Earlier scenarios (exile scene, NPC talk, Dying Exile,
  chests, death screen, attack by clicking) still run to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `quest_flags_hillock`: new game on The Twilight Strand. Log the data load (AC1, AC5), place the player at
  1500 px then 1300 px from Hillock and run a few updates (AC2), kill Hillock through the real damage path
  (AC3), call the visit and reward flags (AC4), clear the flags, and check the first-fit rule (AC5 last
  lines).
- `quest_journal_panel`: open the journal with the real key event; shoot the four pictures of AC6 between the
  flag changes; click inside the panel and log AC7; log the frame times (AC8).

# Allowed differences
- Panel size, position and colours, as long as it is made from the UI-kit parts and the text is legible; a
  plain list is expected until the world panel of D08 exists.
- The order of quests inside the list, and the wording "No active quests".
- The key U may be bound differently if the key-binding screen already has a journal action; say which in the
  summary.
- The `Visited-…` id: use the id the table uses (the reference file lists `Visited-1_town` for the town).
