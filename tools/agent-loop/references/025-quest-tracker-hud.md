# Reference: the quest tracker and the objective banner (PoE 1)

Status per row: **verified** (game data on this PC) or **unverified**. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The tracker shows, per active quest, the quest name and the current state's `Message`. a1q1 messages: Order 4 "Kill Hillock", Order 3 "Enter town for your reward", Order 1 no message, Order 0 "Quest Complete" | verified (data) | `lookup.py queststates Quest==a1q1 --cols Order,Message` (T:queststates r0–4) |
| F2 | Some states have an empty `Message` (a1q1 r1 and r2, a1q5 r30 and r32, a1q4 r22, a1q8 r55, r56, r62, r63). What the real tracker shows for them (name only, or the quest hidden) is **unverified**; the spec shows the name only | unverified | T:queststates |
| F3 | A state with `Message` "Quest Complete" (Order 0) is the finished quest; the real tracker drops completed quests (**unverified** in the installed game: from play, a finished quest disappears from the right side list) | unverified | T:queststates r0, r29, r54; W:Quest |
| F4 | T:quest has `TrackerGroup` (null for a1q1) and `QuestFlag` columns that may order or hide quests in the tracker; what they do is not known | unverified | `lookup.py quest Id==a1q1` |
| F5 | UI pieces: `QuestTrackerGlow` 49×49, `QuestMessageBackgroundHalf` 584×108 (table text of TODO says 583×107), `QuestTrackerButtonNormal/Hover/Pressed` 37×37 (not used here), `QuestUpdateButtonNormal/Hover` 86×83 (not used here); the plain (non-`4K`, non-`Console`) copies are the 1080p ones | verified | `cut_ui_piece.py --find "QuestTracker|QuestMessage|QuestUpdate"` |
| F6 | Place: the real tracker sits at the right edge of the screen below the minimap, names above their objective lines, right aligned. Banner: centred in the upper-middle of the screen for a few seconds when an objective changes. Exact positions, size and timings are **unverified** (the numbers 1894, 300, 150, 4 s are the plan's guesses) | unverified | gameplay; W:Quest |
| F7 | Minimap in this project: 250 px wide, right margin 26, top 6, so it ends at y = 256 and its right edge is x = 1894 | verified (project code) | `Minimap.SIZE`, `MARGIN`, `TOP` |
| F8 | The tracker updates when flags change, with no message at loading time: loading a character shows the tracker with no banner (from play; **unverified**) | unverified | gameplay |
| F9 | The banner shows for each objective change, one after the other if several come together (queue behaviour **unverified**) | unverified | gameplay |
| F10 | Messages used in the scenarios: a1q5 r34 Order 5 "Talk to Bestel"; a1q4 r26 Order 6 "Investigate the Mud Flats for a way to lower the water"; a1q8 r59 Order 5 "Kill the Necromancer and his minions". a1q5 `Type` is `Normal`, a1q8 `Optional`, a1q4 `Normal` | verified | `lookup.py queststates Quest==a1q5/a1q4/a1q8`, `lookup.py quest` |

## What to look for in reference pictures
- The right side of the screen under the minimap: a short list, quest name on top of each entry in gold or
  white, the objective under it in smaller grey text, all right aligned.
- A banner in the upper middle of the screen on an update, a dark wide plate with the quest name and the
  new objective.
- A faint glow beside an entry that just changed.
- That the minimap is not covered, and that the tracker stays clear of the flasks and the chat.

## Search queries for gameplay screenshots
- `path of exile quest tracker right side minimap "Kill Hillock"`
- `path of exile act 1 twilight strand screenshot quest objective Enemy at the Gate`
- `path of exile new quest objective banner top of screen`
- `poewiki Quest tracker hud`
