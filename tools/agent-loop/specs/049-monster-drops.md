---
id: 049-monster-drops
title: Monsters drop items and currency by their rarity and the area level, and act bosses always drop a rare
todo_item: E04 What monsters drop
reference: 049-monster-drops.md
scenarios: monster_drops_values, monster_drops_pictures, monster_drops_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
`ZoneScene.rewardKill` still uses the old guess: every non-boss monster drops one random item 40 % of the time
(`Monster.dropChance`), whatever its rarity, a quarter of the drops are gems, and a unique drops 4 random items.
After this item a kill rolls a **drop** the way the game's tables say where they say anything: the monster's
rarity multiplies the number of drops, the **item level** of what drops comes from the area level and the
monster's rarity, a base can only drop if its `DropLevel` is at most the item level, currency drops too, no
random gem drops in Act 1, and an act boss always drops at least one rare item.

# Scope
1. **Drop rolls** (reference F1–F4). A new small class (e.g. `MonsterDrops`, with a seeded `Random`) answers
   "what does this kill drop?" for a monster's rarity, area level and whether it is a boss. `rewardKill` calls it
   instead of the 40 % line and drops the returned items where it does today (spread around the feet).
   - Number of drops: the base chance of one drop is **16 %** (reference F1, unverified); the monster's
     *item quantity* bonus multiplies it: normal ×1, magic ×7 (`MonsterMagic3` +600 %), rare ×18 (`MonsterRare3`
     +1700 %). A result above 1 is whole drops plus a chance for the remainder (7 × 0.16 = 1.12 → one drop and a
     12 % chance of a second; 18 × 0.16 = 2.88 → two drops and an 88 % chance of a third). The numbers are in a
     data file under `resources/` with the table row named in a comment, not typed in Java.
   - **Item level** of a drop = the monster's `getLevel()` (the area level; The Twilight Strand is 1) plus the
     rarity's *drop higher level gear*: normal +0, magic +1 (`MonsterMagic10`), rare +2 (`MonsterRare11`), unique
     +2 (`MonsterUnique9`). It is passed to `ItemGenerator.make(base, rarity, itemLevel)` (E02 already rolls
     modifiers by item level). The generator's own area level stops being the item level of monster drops.
   - **Item rarity**: the drop's rarity split is 60 % normal, 30 % magic, 10 % rare for a normal monster
     (kept from today, unverified); the monster's *item rarity* bonus pushes it up: magic +200 % (`MonsterMagic4`),
     rare and unique +1000 % (`MonsterRare4`, `MonsterUnique4`). The agent applies the bonus as a multiplier on the
     magic and rare weights only (normal weight 60 stays), renormalises, and states the result in the summary:
     magic monster 60 / 90 / 30 → 33 % / 50 % / 17 %; rare monster 60 / 90 / 100 → 24 % / 36 % / 40 %.
     (The game's real formula is unknown: unverified.)
   - **Currency**: of the drops, **one in five is currency** (unverified), picked from the currency whose
     `DropLevel` is at most the item level, by weight: Scroll of Wisdom 40, Portal Scroll 10 (drop level 2),
     Orb of Transmutation 20, Orb of Augmentation 15, Orb of Alteration 10 (level 2), Orb of Alchemy 3
     (level 2), Orb of Scouring 1 (level 12). The weights are guesses (unverified); the `DropLevel`s are table
     values (reference F5). A currency drop is a stack of 1.
   - **Gems**: no random gem drops from monsters (unverified, from the plan: gems come from quests and
     vendors). `ItemGenerator.random()` keeps its `GEM_CHANCE` for chests and barrels (C05), which are not
     changed by this item.
   - **Base level limit**: a gear base drops only if its `DropLevel` (`BaseData.dropLevel`) is at most the item
     level. The 14 bases the project had before E01 stay droppable from item level 1 (they have `DropLevel` 1 to 3
     in `ItemBase`; the agent logs any whose table `DropLevel` is above what it was treated as).
2. **Bosses.** A unique monster (Hillock) drops what a unique's bonus gives it **and** always at least one rare
   item (`unique_monster_guarantee_one_rare`, reference F6): its drops are the normal roll with the unique's
   quantity (×29.5: `MonsterUnique3` +2850 %, → 4.7 drops) plus, if none of them came out rare, the first one is
   made rare. The old fixed `BOSS_DROPS = 4` goes away. Item level = monster level + 2.
3. **Test hook and numbers.** The drop class takes its `Random` from the caller, so a scenario can run 5 000 kills
   from a seed without a scene: `roll(rarity, areaLevel, boss)` returns the items. The tunable numbers (16 %,
   the quantity and rarity bonuses, the currency share and weights, the level bonuses) are read from a data file
   under `resources/`, e.g. `monster_drops.txt`, with a comment line naming the table row for each.
4. **The scene stays as it is** otherwise: the dropped items are `GroundItem`s on the ground with their labels,
   a magic or rare drop comes unidentified (the drop path, D06), `Monster.dropChance` is removed or ignored
   (a monster with `dropChance = 0`, such as the Hungry Corpse, still drops nothing: keep a "drops nothing"
   flag), and flask charges, experience and quest flags are untouched.

# Out of scope
Unique items; quality, sockets and links changes (sockets stay as `ItemGenerator.addSockets` makes them);
item quantity or rarity from the player's gear or from area mods; league drops; gem drops from monsters; chest
and barrel drops (C05); a rare monster's escort or minion drops; shards and fragments; drops from monsters in
other areas than the Strand; picking the drops up (already done); changing the label art; saving.

# Acceptance criteria
- **AC1** `monster_drops_values` logs, for 5 000 simulated kills of a normal monster at area level 1 from a
  fixed seed: the drop rate (items per kill) = 0.16 ± 0.02, with the expected value next to it, and the logged
  `equal = true` where within tolerance.
- **AC2** `monster_drops_values` logs the same for 5 000 magic kills (expected 1.12 ± 0.1 items per kill) and
  5 000 rare kills (expected 2.88 ± 0.15 items per kill), and the item level of the drops: all 1 at level 1 for
  normal, all 2 for magic, all 3 for rare (`item level = area level + bonus, all = true`).
- **AC3** `monster_drops_values` logs, at area level 1 and at area level 10, for 5 000 normal kills each: the
  rarity split of the gear drops (expected 60 / 30 / 10 % ± 4 points), the currency share of all drops
  (expected 20 % ± 3 points) and **`no base above the item level = true`** (the largest `DropLevel` seen is at
  most the item level; at level 1 no Orb of Scouring, Orb of Alchemy or Portal Scroll appears, at level 10 no
  Orb of Scouring; at area level 12 the notes log that an Orb of Scouring can appear, 1 in 5 000 kills is not
  required).
- **AC4** `monster_drops_values` logs the rarity split of the gear drops of 5 000 magic kills (expected
  33 / 50 / 17 % ± 4 points) and of 5 000 rare kills (24 / 36 / 40 % ± 4 points), and that the rarer monsters'
  drops are the more often magic or rare (`magic monster better than normal = true`).
- **AC5** `monster_drops_values` logs that no drop of a monster is a gem (`gems among 15 000 monster drops = 0`)
  while `ItemGenerator.random()` (the chest path) still returns gems at about 25 % (`chest gem share = 0.2x`,
  between 0.20 and 0.30).
- **AC6** `monster_drops_values` logs that Hillock (unique, level 1) dropped at least one rare item in each of
  200 kills (`kills with a rare = 200 of 200`), the average number of his drops (expected 4.7 ± 0.4) and the item
  level of each (3).
- **AC7** `monster_drops_values` logs that a monster with the "drops nothing" flag (the Hungry Corpse) drops
  nothing over 1 000 kills (`hungry corpse drops = 0`), and that a real kill of a monster through
  `ZoneScene.rewardKill` (the scenario kills one Drowned with a forced roll of 1.0, then one with 0.0) creates
  ground items in the instance only on the roll that succeeds (`ground items after: 0 then 1`), proving the
  scene uses the new class.
- **AC8** `monster_drops_pictures.png`: after killing three monsters in a row next to the player (a normal one
  with the roll forced to a drop, a magic one and a rare one), the ground shows the labels of the drops, spread
  around where each fell, with the rare monster's labels coloured by their rarity (blue, yellow, white) and the
  currency labels readable (e.g. "Scroll of Wisdom"). `notes.txt` lists each drop with its name, rarity and item
  level next to the label picture.
- **AC9** Speed: `monster_drops_frame_time` kills 40 monsters (a mix of rarities) inside 10 updates and logs
  the time of the drop rolls (all together under 100 ms), then runs 300 updates with the labels on the ground: the
  average frame time stays under 16.7 ms and no frame is over 50 ms; the slowest frame is logged. Earlier scenarios
  (flask charges, modifier tiers, local modifiers, chests, starting kit, vendor, stash, Hillock's numbers) still end
  without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `monster_drops_values`: no picture. Runs the simulations of AC1–AC7 from seeds, logs each result with the
  expected value, a tolerance and `equal = true/false`, then does the two forced kills of AC7; stop.
- `monster_drops_pictures`: in The Twilight Strand, place a normal, a magic and a rare Drowned 120 px from the
  player in a row, kill them in turn with the roll forced, wait ~10 updates, shoot `monster_drops_pictures`, log
  the drops; stop.
- `monster_drops_frame_time`: AC9; stop.

# Allowed differences
- The 16 %, the rarity bonus formula, the currency share and weights are the **unverified guesses** listed above;
  a reviewer who finds a better source in a real-game picture or the wiki may accept other values if the summary
  names them, as long as the ratios between normal, magic and rare monsters stay near the table's (×7 and ×18
  quantity, item level +1 and +2).
- Exact whole-number rounding of the remainder rule, as long as the averages of AC1/AC2 hold.
- Where in the circle around the feet the items land, and the names of the new class, file and methods.
- The label picture of currency and the exact colours of the labels (the project's).
