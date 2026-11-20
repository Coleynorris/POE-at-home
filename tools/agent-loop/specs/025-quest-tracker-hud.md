---
id: 025-quest-tracker-hud
title: A quest tracker on the right of the HUD and a banner when a quest objective changes
todo_item: C07 Quest tracker on the HUD
reference: 025-quest-tracker-hud.md
scenarios: quest_tracker_hillock, quest_tracker_many
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Show the player's active quests on the HUD, as the real game does: on the right of the screen, under the
minimap, each quest with a message line (the `Message` of its current state). When a quest's state changes the
entry flashes, and a banner shows the new objective in the middle of the screen for a few seconds. It is built
on the quest flags and the quest log of C06 (`QuestFlags`, `QuestLog`); it adds no new quest data.

# Scope
1. **Tracker model** (a class such as `QuestTracker`, kept by the game session next to the `QuestFlags`):
   - every update it compares `QuestFlags.getChanges()` with the last value it saw; on a change it works out,
     for each quest of the quest log (`QuestLog.get()`), the current state, and compares the state's `Order`
     with the one it remembered for that quest. A quest whose state changed is "updated": it gets a flash of
     1.5 s and, if the new state's `Message` is not empty, a banner request. The first look when the tracker is
     created only remembers the states and raises nothing, so loading a game or entering a zone never shows
     a banner for old news;
   - the tracker lists the quests with a current state, **except** when the state's `Message` is empty (the
     table's states r1, "Talk to Tarkleigh", has no message: the quest then shows only its name and no
     second line, see item 3) and except completed quests (`isComplete`), which leave the tracker;
   - order: Normal quests first, then Optional, each group in table order (as the journal of C06).
2. **Drawing** (in the HUD, drawn after the minimap, before the windows). The tracker has its own switch: use
   the existing key-binding screen if it lists a "toggle quest tracker" action, otherwise a fixed key **K**,
   and say which in the summary:
   - the right edge of the text is at x = 1894 (the minimap's right edge, `1920 - Minimap.MARGIN`), the first
     quest's name line at y ≈ 300 (below the minimap's bottom at y = 256), 28 px text or larger as the Phase 1
     rule says. Quest name in gold-white, right aligned; under it the objective message in light grey, right
     aligned, wrapped to at most 360 px wide (long messages such as "Find the Medicine Chest on the Tidal
     Island" take two lines); 12 px between two quests;
   - a small glow behind a quest that was just updated: the UI piece `QuestTrackerGlow` (49×49 atlas pixels,
     drawn at 62.5 %, about 31 px) on the left of the name line, fading out over the 1.5 s of the flash;
   - the tracker never covers the minimap (no pixel of the tracker above y = 270) and never goes lower than
     y = 760 (so it does not reach the flasks or the chat): beyond that, the quests that do not fit are
     dropped from the end of the list.
3. **A quest with an empty message** (r1: Enemy at the Gate once the player is in town but has not talked to
   Tarkleigh) is shown with its name only. The real game shows the text of the state in the journal; the
   tracker shows the name. **Unverified** in the real game: say so in the log.
4. **Banner.** On a banner request: the UI piece `QuestMessageBackgroundHalf` (583×107 in the table; the atlas
   piece is 584×108) centred at x = 960, top at y ≈ 150, drawn at 100 % of the atlas size (it is a big
   centre-screen piece; **unverified** scale), fading in over 0.3 s, held to 4 s, fading out over 0.5 s. On it,
   two centred lines: the quest name (gold) and the `Message` (white). A second request during a banner is
   queued and shown after the first (at most 3 queued; the oldest is dropped beyond that). The banner is
   drawn over the world and under the windows and the death screen.
5. **Flag changes that already exist** are enough for the two scenarios: `a1q1-SeenHillock` (set when the
   player comes within 1400 px of Hillock), `a1q1-KilledHillock` (his death), `Visited-1_town`,
   `a1q1-QuestRewardTaken` (debug call). Nothing new sets flags.
6. **Test hooks.** The scenario can ask the tracker for: the list of lines it would draw (quest id, name,
   message), the number of banners shown and queued, the flash time left of a quest, and the banner text now
   shown.

# Out of scope
- The `QuestTrackerButton…` pieces (a button that pins or hides one quest; the real tracker has one: a
  later polish item), the `QuestUpdateButton…` pieces (journal call-outs), quest sounds, the pins on the map,
  saving which quests are hidden, the world panel (D08), the tracker for the other quests' flags (set by
  later items; this item only needs them to show once they are set, which the second scenario tests by
  setting flags directly).
- Anything about the tutorial states (still treated as set, as in C06).

# Acceptance criteria
- **AC1** `quest_tracker_hillock` logs, for a new game before Hillock is seen: `tracker lines = 0`,
  `banners shown = 0`.
- **AC2** After the player is put within 1400 px of Hillock and a few updates have run, the log shows
  `tracker lines = 1`: `a1q1 | Enemy at the Gate | Kill Hillock`, `banners shown = 1`, banner text
  `Enemy at the Gate` / `Kill Hillock`, and `flash left > 0` for a1q1. Screenshot `quest_tracker_1.png` shows
  the tracker on the right, under the minimap, with "Enemy at the Gate" and below it "Kill Hillock", and the
  banner in the middle of the screen with the same two lines; the minimap is fully visible and uncovered.
- **AC3** After Hillock dies, the log shows the message `Enter town for your reward` (state `Order 3`),
  `banners shown = 2`; `quest_tracker_2.png` shows the new line in the tracker and the banner with it.
- **AC4** After `Visited-1_town` is set (state `Order 1`, empty message) the log shows the tracker line
  `a1q1 | Enemy at the Gate | (no message)`, with no second line in `quest_tracker_3.png`, and
  `banners shown` unchanged (an empty message raises no banner). After `a1q1-QuestRewardTaken` is set (state
  `Order 0`, complete) the log shows `tracker lines = 0` and `quest_tracker_4.png` shows no tracker.
- **AC5** Banner timing: the log gives the banner's alpha at 0.15 s (rising, between 0.1 and 0.9), at 2 s
  (1.0) and at 4.5 s (0.0, gone), and states that a banner requested during another one waited (`queued = 1`)
  and then showed (`banners shown` goes up when it starts, not when it is requested).
- **AC6** No banner for old news: after the scenario creates a **new** tracker on a flag set that already has
  `a1q1-KilledHillock` set (a loaded game), the log shows `banners shown = 0` and `tracker lines = 1` with
  `Enter town for your reward`. The same holds after leaving and re-entering the zone through the instance
  cache (`banners shown` unchanged).
- **AC7** `quest_tracker_many` sets the flags of four quests at once (`a1q1-SeenHillock`,
  `a1q5-ReceivedQuest` → "Talk to Bestel" (a1q5 r34), `a1q4-SeenGlyphWall` → "Investigate the Mud Flats for
  a way to lower the water" (a1q4 r26, Order 6, long enough to wrap), `a1q8-SeenNecromancer` → "Kill the
  Necromancer and his minions" (a1q8 r59, Order 5, Optional)) and logs the four lines in order (Normal quests first, then the Optional one);
  `quest_tracker_5.png` shows them stacked, right aligned with a common right edge at x = 1894 (± 2 px), no
  text overlap, no pixel of the tracker above y = 270 or below y = 760, and one multi-line message wrapped
  within 360 px. The log gives the tracker's top and bottom pixel rows.
- **AC8** The tracker's switch key hides it and shows it again: `tracker visible = false` then `true` in the
  log; hidden, `quest_tracker_6.png` shows no tracker while the minimap still shows.
- **AC9** All text of the tracker and banner is 28 px or larger (logged: the font sizes used). The glow uses
  the game's `QuestTrackerGlow` and the banner the game's `QuestMessageBackgroundHalf` (logged: the resource
  names loaded).
- **AC10** Speed: the average frame time over 300 updates with four tracker lines and a banner on screen
  stays under 16.7 ms, and no frame goes over 50 ms while the banner fades in. Earlier scenarios (quest flags
  and journal, exile scene, NPC talk, chests, death screen, minimap) still run to the end without an
  exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `quest_tracker_hillock`: new game on The Twilight Strand. Log AC1; put the player 1300 px from Hillock,
  run updates, shoot `quest_tracker_1` (AC2); kill Hillock through the real damage path, shoot
  `quest_tracker_2` (AC3); set `Visited-1_town`, shoot `quest_tracker_3`; set `a1q1-QuestRewardTaken`, shoot
  `quest_tracker_4` (AC4); log the banner timings by stepping the clock (AC5), the loaded-game case and the
  zone re-entry (AC6), the key toggle with `quest_tracker_6` (AC8), the font sizes and resource names (AC9) and
  the frame times (AC10).
- `quest_tracker_many`: AC7, shot `quest_tracker_5`.

# Allowed differences
- Exact positions, within 20 px of the numbers above (all of them **unverified** against the real window),
  and the glow's size and colour; the banner's scale if the full-size piece looks clearly too big on screen
  (say what was used).
- The key that hides the tracker.
- Quest name colour and the grey of the message, as long as both read well on the world behind them.
