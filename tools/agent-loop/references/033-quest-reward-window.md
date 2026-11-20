# Reference: the quest reward window (PoE 1, Act 1)

Status: **verified** = read from the dumped tables on this PC (`C:\Projects\poe-extract\out\tables\data`,
`tools/agent-loop/GAME_DATA.md`); **unverified** = not found in the tables or not checked against a real picture.
Game data wins over the wiki.

Commands used (read-only):
```
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py questrewardoffers --limit 20
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py questrewards RewardOffer==a1q1 --cols Characters,Reward,RewardLevel,RewardStack --limit 40
python -X utf8 C:/Projects/poe-extract/scripts/cut_ui_piece.py --find "GenericRewardBackground"
```

## The tables
- **T:questrewardoffers** (verified): one row per offer. `Id` (`a1q1`, `a1q5`, `a1q5b`, `a1q4`, `a1q4b`, `a1q8`…),
  `QuestKey`, and `QuestFlag` = the flag set when the player takes the reward: r0 `a1q1` → `a1q1-QuestRewardTaken`;
  r1 `a1q5` → `a1q5-QuestRewardTaken`; r2 `a1q5b` → `a1q5-QuestReward2Taken`; r3 `a1q4` → `a1q4-QuestRewardTaken`;
  r4 `a1q4b` → `a1q4-QuestReward2Taken`; r5 `a1q8` has no `QuestFlag` (a fixed reward, `unknown_2` true).
  `RewardWindowTitle` and `RewardWindowTake` are empty for every row looked at, so the window's wording is not in
  the table (**unverified**; the real game's strings are not in this dump).
- **T:questrewards** (verified): `RewardOffer` (the offer id), `Characters` (list of T:characters ids the row is for,
  empty = every class), `Reward` (T:baseitemtypes id), `RewardLevel` (gem level, 1), `RewardStack` (1).
  `a1q1` rows 0–35, six per class, in the order Int, StrInt, Str, StrDex, Dex, DexInt, StrDexInt:
  - r13 Marauder: `Metadata/Items/Gems/SkillGemGroundSlam`
  - r14 Marauder: `Metadata/Items/Gems/SkillGemMoltenStrike`
  - r15 Marauder: `Metadata/Items/Gems/SkillGemShieldCrush`
  The Marauder is `Metadata/Characters/Str/Str`. Other offers and their Marauder row ranges are in the TODO's rule R5
  (`a1q5` r535–537 then `a1q5b` r550–552; `a1q4` r47–50 then `a1q4b` r73; `a1q2b` r95–99 and `a1q2` r158–161;
  `a1q3` r209–215; the book rows r675, r682, r683, r686 with T:baseitemtypes r1509–1511). Look each up with the
  command above before copying; the TODO's ranges were read on 2026-11-19.
- **Rule for the window** (**unverified** in writing, inferred from the table): the offer shows the rows whose
  `Characters` contains the player's class; the player takes one; taking sets `QuestFlag`. The NPC row's own flags
  (`QuestFlag1` `a1q1-KilledHillock`, `QuestFlag2` `a1q1-QuestRewardTaken`, T:npctalk r25) make the "Hillock
  Reward" row appear after the kill and vanish after the take. See reference 032 for the flag columns.
- **Quest text** (verified): T:queststates r0 is the "Quest Complete" state of `a1q1` (flag `a1q1-QuestRewardTaken`);
  C06 already copies it.

## What the window looks like
- UI piece `Art/2DArt/UIImages/InGame/GenericRewardBackground`, 849×393 in the atlas (the TODO says 848×392), found
  with `cut_ui_piece.py --find` (verified). The project draws side panels at 68 %.
- Layout (**unverified**, from memory of the game): a dark stone panel centred on the screen, a gold title line at
  the top, the offered items in one row below it in item-sized cells (a gem takes one cell), hover shows the same
  tooltip as in the inventory, and a click on an item takes it. Window has a close button. Position of the top edge
  about y = 150: unverified.
- In the real game a reward gem is placed in the inventory directly (a gem is 1×1); if the player's inventory is full
  the item drops to the ground (**unverified**; the spec refuses the take instead, as the simpler rule).
- The wiki: `https://www.poewiki.net/wiki/Enemy_at_the_Gate` (reward list by class) and
  `https://www.poewiki.net/wiki/Quest_rewards` (**unverified**, not read for this spec). The Marauder gets Ground Slam,
  Molten Strike or Shield Crush; the table agrees.

## What to look for in reference pictures
- The reward panel after "Hillock Reward" is clicked: how many items are in the row, where the title sits, the
  cell size, the close button, and how the tooltip is placed.
- The inventory just after the take: the gem lands in the first free cell.
- Tarkleigh's list afterwards: the gold "Hillock Reward" row is gone.
- The journal / quest tracker after the take: "Quest Complete".

## Search queries for gameplay screenshots
- `path of exile tarkleigh hillock reward choose gem window`
- `path of exile enemy at the gate quest reward ground slam molten strike shield crush marauder`
- `poe quest reward window skill gem choice`
- YouTube: "Path of Exile Act 1 Tarkleigh quest reward Marauder" (pause when the window is open).

## Found references
- (none yet)
