---
id: 033-quest-reward-window
title: Quest reward window where the player picks one of the offered gems
todo_item: D04 Quest reward window: pick one item
reference: 033-quest-reward-window.md
scenarios: reward_window_logic, reward_window_panel
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Tarkleigh's "Hillock Reward" row (T:npctalk r25, category QuestReward, offer `a1q1`) only reads its flags today and
shows "Not yet". Make a QuestReward row open a reward window that lists the items the quest offers to the
character's class, shows a tooltip when one is hovered, and lets the player take exactly one: the item goes into
the inventory, the offer's "taken" flag is set for good, and the quest journal moves on to "Quest Complete".

# Scope
1. **Data file.** A new `resources/quest_rewards.txt` (same writing rules as `npc_talk.txt`: header with the
   `lookup.py` commands used, every line ends with ` # T:<table> r<row>`). Copy, for every reward offer of the nine
   Act 1 quests, from T:questrewardoffers (`Id`, `QuestFlag` = the flag set when taken) and T:questrewards (rows
   with `RewardOffer` equal to the offer id: `Characters`, `Reward` base item id, `RewardLevel`, `RewardStack`).
   Offers: `a1q1` (all classes r0–35, Marauder r13–15), `a1q5` (r535–537 and all classes), `a1q5b` (r550–552),
   `a1q4` (r47–50), `a1q4b` (r73), `a1q2b` (gems only: r95–99; the body-armour rows are league content, left out),
   `a1q2` (r158–161), `a1q3` (r209–215), `a1q6`, `a1q7`, `a1q8`, `a1q9` (the book rows, as the TODO's rule R5
   lists them). Rows for other classes are kept in the file; the window shows only the rows whose `Characters`
   includes the Marauder (`Metadata/Characters/Str/Str`) or is empty.
2. **`QuestRewards` class.** `QuestRewards.get().offer(id)` returns the offer; `offer.itemsFor(characterClass)`
   returns the offered items in table order; `offer.takenFlag()` the flag. Map each base item id to a game item
   when the game has it: the skill-gem ids `SkillGemGroundSlam`, `SkillGemMoltenStrike`, `SkillGemShieldCrush`
   (and Heavy Strike, Fireball, the built supports) map to the existing `GemType`; any other base item (a flask
   base, a support or gem not built yet, a Book of Skill) is listed with its table name and marked **not built**:
   shown greyed out, with a tooltip that says so, and refusing the click.
3. **`QuestRewardWindow` panel** built on the D01 kit (`UiPanel`, `UiControl`): the game's
   `GenericRewardBackground` picture (UI atlas 848×392, drawn at the same 68 % as the NPC panel, centred on the
   screen horizontally, top at about y = 150), a title line (the quest's name from T:quest, 28 px or more), and
   one item cell per offered item laid out in a row, each with the item's icon (gem icon in its colour) and name.
   Hover shows the item's tooltip (for a gem, the same gem tooltip the inventory uses, at level 1). Click on an
   available item takes it. Escape or a click on a "Close" button closes the window without taking anything.
   A click used by the window never moves the player.
4. **Taking.** A click on an available item: add it to the inventory (the first free place; if the inventory is
   full, refuse with a log line and keep the offer open), set the offer's taken flag on the character's
   `QuestFlags`, close the window. After the flag is set, the QuestReward row disappears from the NPC list (its
   `QuestFlag2` already contains the taken flag) and the offer can never be opened again: opening it by any path
   logs "refused: already taken" and shows nothing.
5. **Wire into the NPC panel.** In `NpcTalkPanel.choose`, a row of category QuestReward that carries an offer id
   opens the `QuestRewardWindow` for that offer (instead of the "Not yet" speech) after setting its flags as now.
   The NPC list closes while the window is open. Other categories are unchanged.
6. **Journal text.** With `a1q1-QuestRewardTaken` set (and `a1q1-KilledHillock`, `Visited-1_town`), the quest
   journal / tracker shows the text of T:queststates r0 ("Quest Complete…": copy it from the table, do not retype
   it) for `a1q1`.
7. **Debug hook for scenarios:** open an offer's window by id, read the list of items it shows (name, available
   or not built), and take item *n*, without going through the NPC panel.

# Out of scope
- The reward items of the other quests being built (flasks, the other gems and supports, Books of Skill, the
  passive points they give): they are listed and greyed out. Flask and book items are shown by name only.
- The vendor's shop and sell windows (D07, D11), NPC sprites and town placement (M01, Z01-NPC).
- Setting the quest flags that open the other offers (only the debug hook sets them for now).
- Saving the taken flags to disk (S01), sound, and a second reward window shown in the same visit (`a1q5b`,
  `a1q4b`): they work through the same code and are only logged in the data check.

# Acceptance criteria
- **AC1** `notes.txt` of `reward_window_logic` logs the data load: for each offer id above the number of rows
  loaded and the table rows used; `a1q1` has 36 rows in all, 3 of them for the Marauder (Ground Slam r13, Molten
  Strike r14, Shield Crush r15); `a1q5`, `a1q4` and `a1q2` give the TODO's row ranges for the Marauder; the
  taken flag of each offer (`a1q1-QuestRewardTaken`, `a1q5-QuestRewardTaken`, `a1q5-QuestReward2Taken`, …) equals
  the table.
- **AC2** The log lists the items shown for `a1q1` for the Marauder: "Ground Slam, Molten Strike, Shield Crush",
  all three available (built), and for the Marauder's `a1q5` the three flask/offered items marked "not built"
  with the reason.
- **AC3** `reward_window_logic` takes Molten Strike from `a1q1`: the log shows the inventory gem count before and
  after (+1, the gem is Molten Strike level 1), the flag `a1q1-QuestRewardTaken` before (unset) and after (set),
  and the QuestReward row "Hillock Reward" present in Tarkleigh's visible options before and absent after.
- **AC4** A second take on the same offer logs "second take refused = true", the inventory gem count is
  unchanged and no flag is added or lost. Taking from a full inventory logs "inventory full: refused, offer
  still open = true" and leaves the flag unset.
- **AC5** Taking a "not built" item logs "not built: refused" and leaves the offer open.
- **AC6** With the three flags of the journal (`Visited-1_town`, `a1q1-KilledHillock`, `a1q1-QuestRewardTaken`)
  the logged journal text for `a1q1` equals T:queststates r0 word for word (before the take it is the "talk to
  Tarkleigh" text, r3, as C06 logs).
- **AC7** `reward_window_open.png`: the window opened by clicking "Hillock Reward" in Tarkleigh's list, through
  the real click path: the reward background centred, the title, three gem cells (Ground Slam, Molten Strike,
  Shield Crush) with icon and name, all text 28 px or more. `reward_window_tooltip.png`: the cursor on Ground
  Slam, its tooltip showing its name, tags and level 1 values. `reward_window_taken.png`: the window closed and the
  inventory open with the chosen gem in it (the player standing next to Tarkleigh; the NPC list no longer shows
  "Hillock Reward").
- **AC8** `reward_window_notbuilt.png`: the window for `a1q5` shows greyed cells and a tooltip that says the item
  is not built yet.
- **AC9** A click inside the window never starts a player move (the log shows the player position equal before and
  after the click on a cell), and a click outside it while it is open does nothing but is not swallowed after it
  closes.
- **AC10** Speed: the average frame time over 300 updates with the window open stays under 16.7 ms and no
  frame goes over 50 ms. Earlier scenarios (NPC talk, dialogue flags, Dying Exile, quest journal, chests, gem
  scenarios) still run to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `reward_window_logic`: no screenshots. Load the data (AC1), list the items for the Marauder (AC2), take Molten
  Strike through the debug hook (AC3), second take and full-inventory cases (AC4), the not-built case (AC5), the
  journal text (AC6), log frame times with the window open (AC10).
- `reward_window_panel`: new game in town with `Visited-1_town` and `a1q1-KilledHillock` set; open Tarkleigh's
  panel through the real click path, click "Hillock Reward", shoot `reward_window_open.png`; hover Ground Slam,
  shoot `reward_window_tooltip.png`; click Ground Slam, open the inventory, shoot `reward_window_taken.png`
  (AC7). Then open the `a1q5` offer through the debug hook and shoot `reward_window_notbuilt.png` (AC8); log the
  player position before and after the click (AC9).

# Allowed differences
- The window's exact top position and scale (no table gives them; the TODO marks them unverified) as long as it is
  centred, uses the game's reward background and nothing in it is cut off.
- The title text and the "Close" button wording (the table has none: `RewardWindowTitle` is empty for the offers
  checked).
- Gem icons may be the project's existing gem icons, not the game's item art.
- Whether the real game also lets the player close the window with Escape (unverified); keep it.
