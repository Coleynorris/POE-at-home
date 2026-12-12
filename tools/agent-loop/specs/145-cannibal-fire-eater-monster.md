---
id: 145-cannibal-fire-eater-monster
title: The Cannibal Fire-eater of The Coast fights in melee with his own numbers
todo_item: M06 Cannibals
completes_item: no
reference: 145-cannibal-fire-eater-monster.md
scenarios: fireeater_stats, fireeater_fight
---

# Goal
Second slice of M06. The Cannibal Fire-eater (T:monstervarieties r2992 `CannibalMaleChampion`, type
T:monstertypes r1183 `CannibalChampion`) becomes a real monster, the way spec 144 made the male and female
Cannibals: his own table numbers, his own sheets (spec 143, `resources/poe/cannibal/cannibal_fireeater_*`), his own
walking speed, reach and blow moment, and a plain melee attack. The game calls him "Cannibal Fire-eater"
(reference F1). He is shown in The Twilight Strand at The Coast's level (2), because The Coast has no map yet
(Z02-MAP). His fire breath (`GTCannibalFlameBreathe`), his fire spray (`MonsterFlameRedCannibal`), the torch's flame,
the thrown weapon of the other Cannibals and the Cannibal packs are later slices of M06.

# Scope
1. **Data.** One new `kind` line in `resources/monster_stats.txt`, after the two Cannibal lines. Key
   `Cannibal Fire-eater`, variety `CannibalMaleChampion`, life 144, damage 120, experience 120, attack 1995,
   movement 44, reach 12, type `CannibalChampion`, spread 20, accuracy 100, armour 0, evasion 15, shown name
   `Cannibal Fire-eater` (reference F1, F2). A comment above it names the rows (r2992; r1183) and says that
   MinimumAttackDistance (4) is not a field. Every existing line stays as it is.
2. **Tags.** One `monster` line in `resources/monster_mods.txt`, after the two Cannibal lines, key
   `Cannibal Fire-eater`, with the row's 15 TagsKeys (reference F3) in the file's comma form and a comment naming
   the row. So a magic or rare Fire-eater rolls its modifiers with his own tags (`MonsterModifiers.tagsOf`).
3. **The monster.** The Fire-eater is a `Cannibal` (`src/Exile/actors/Cannibal.java`): add a third constant
   `FIRE_EATER` to its enum (`Sex`; it may be renamed to a better word for "which Cannibal", together with its uses
   in `test/scenarios/Spec144CannibalMonsters.java`, if nothing else changes). Its values:
   - kind `Cannibal Fire-eater`;
   - sheets `poe/cannibal/cannibal_fireeater_<idle|walk|attack|flinch|death>` (the `breath` sheet is not used yet);
   - blow moment = the `attack_torch_01` clip's contact over its length, 766 / 1333 = **0.575** (reference F4).
   Everything else comes from the class as it is: `useStats`, evasion from `MonsterStats.evasion()`,
   `useMovementAndReach` (speed = `Player.BASE_SPEED` × 44 / `Player.BASE_SPEED_UNITS`, `attackReach` = 12 ×
   `Player.PIXELS_PER_UNIT`, `hitReach` = `attackReach` + 25), and the `Monster`'s notice range, chasing, rest
   between swings, stun, ailments, death, drops, body radius and spacing. `getName()` and the name plate read
   "Cannibal Fire-eater" (the shown name of Scope 1). The male and female Cannibals do not change.
4. `TableSnapshotExport` (its list of kind names, about line 266) and `TableAudit`, if they check `kind` lines
   against the tables, check the new line too (r2992 and r1183).
5. **Scenarios** go in `test/scenarios/Spec145CannibalFireEaterMonster.java`, registered as the others. They reuse
   the helpers of `Spec134KelpShoreCrabMonsters` (`logKinds`, `logTags`, `logLevelTwo`, `logHits`, `logRolls`,
   `MonsterFight`) by calling them, as `Spec144CannibalMonsters` does, and copy no measuring code.

# Out of scope
- The fire breath `GTCannibalFlameBreathe`, the fire spray `MonsterFlameRedCannibal` (a projectile skill), the
  `breath` sheet, the torch's flame and glow (BACKLOG 143, claude-look "Later (M06): add the torch's flame and
  glow"): they belong to the breath slice. The torch stays the unlit stick of spec 143.
- `MeleeAtAnimationSpeed` (what it changes is not in the tables), the taunt, and the other two `attack_torch` clips:
  the swing plays its sheet at the normal rate and two swings start the table's 1995 ms apart.
- The male and female Cannibals' thrown weapon (`ScavengerThrow`), the "ThrowFire" kinds (r2967, r2931), Fire Fury
  (B10).
- Cannibal packs in an instance (`1_1_2-cannibalfire`, where the Fire-eater has weight 4 of 100). `AreaInstance`,
  `AreaPacks` and `PackMonsters` are not changed.
- The "Resists Chaos" line under the plate name (BACKLOG 144, claude-look): no table gives the Cannibals a chaos
  resistance (T:monstertypes r1174, r1175, r1183: `MonsterResistancesKey` null), so where the real line comes from
  is unknown.
- Comparing his look, walk or swing with the real game: **no reference found** (reference "Pictures"). His look is
  spec 143's sheets; this slice checks numbers, behaviour and the plate's text from the table.

# Acceptance criteria
- **AC1** Data: `fireeater_stats` logs the parsed kind `Cannibal Fire-eater` (key, variety, life, damage,
  experience, attack, movement, reach, type, spread, accuracy, armour, evasion, shown name). They must equal Scope
  1's values. It also logs the tags `MonsterModifiers.tagsOf("Cannibal Fire-eater")` returns, the 15 of reference F3
  in full, and the kinds `Cannibal (male)` (`CannibalMale` 100 / 100 / 100 / 1995 / 38 / 12) and `Drowned`
  (`ZombieDrownedStrand1` 108 / 90 / 90 / 2400) unchanged. A reviewer also checks the new lines in
  `monster_stats.txt` and `monster_mods.txt`.
- **AC2** Level 2 numbers before modifiers (`MonsterStats` of the kind at level 2), logged per rarity (normal /
  magic / rare): maximum life **37 / 93 / 183**; experience **24 / 84 / 204**; attack time **120 / 100 / 90**
  updates; accuracy **15**; armour **0**; evasion **12.9** (±0.05). See reference "Worked out".
- **AC3** Hits at level 2: `notes.txt` logs the base hit **6.67** and the normal range **5.34-8.01** (each ±0.02).
  Then it rolls 200 hits of a normal level 2 Fire-eater (`rollHit()`, physical part) and logs: smallest **at least
  5.2**, largest **at most 8.1**, mean **6.40 to 6.94**.
- **AC4** The object: for a normal level 2 Fire-eater, `notes.txt` logs `getName()` (**"Cannibal Fire-eater"**), the
  kind key, the walk and attack sheets' names (`cannibal_fireeater_walk`, `cannibal_fireeater_attack`), the speed
  **8.32** px per update (±0.01), `attackReach` **104.4** and `hitReach` **129.4** (±0.1), `hitMoment` **0.575**
  (±0.001), evasion **12.9** and armour **0**. The same line for a normal level 2 male Cannibal still reads speed
  7.19, `attackReach` 104.4, `hitMoment` 0.575 and sheet `cannibal_male_walk`.
- **AC5** Walking: in `fireeater_fight`, one Fire-eater (alone, normal, level 2) starts 450 to 500 px from the
  Marauder on open sand with a clear line to him (`PathFinder.isClear` logged true) and comes for him. `notes.txt`
  logs the distance walked per update over the 20 updates that start at his 3rd update in the WALK state (21
  positions logged): **7.5 to 9.2** px per update each, and the sheet shown in those updates
  (`cannibal_fireeater_walk`). `fireeater_walk.png` shows him walking toward the Marauder.
- **AC6** Attacking: the same Fire-eater then swings three times. The Marauder's life is refilled each update
  (logged), so he never dies. `notes.txt` logs per swing: the distance at the swing's start (at most 104.4); the
  updates from the swing's start to its blow (**45 to 53**); the updates between two swing starts (**114 to 127**);
  the sheet shown (`cannibal_fireeater_attack`); the blow's rolled hit, within AC3's 5.2-8.1.
  `fireeater_attack.png` shows him mid-swing next to the Marauder, with the mouse on him and the plate at the top of
  the screen reading **"Cannibal Fire-eater"**.
- **AC7** Death: the scenario then kills him with hits of the player's damage path. `notes.txt` logs the state
  DEATH, the death sheet shown (`cannibal_fireeater_death`), the frame shown 30 updates after the death sheet's
  end (its last frame, **18**), and the experience the level 1 Marauder gained (**24**).
  `fireeater_dead.png` shows him dead on his last death frame, still drawn.
- **AC8** Speed: 8 Fire-eaters (normal, level 2) chase and swing at the Marauder for 300 updates, with his life
  refilled. `notes.txt` logs the average frame time (**under 16.7 ms**) and the slowest frame (**at most 50 ms**).

# Capture scenarios (add them in `test/scenarios/Spec145CannibalFireEaterMonster.java` and register them in `ScenarioRegistry`)
- `fireeater_stats` (new): wait for The Twilight Strand (for the game's resources). Log the data, level 2, hit and
  object numbers of AC1 to AC4 from `MonsterStats`, `MonsterModifiers.tagsOf`, one Fire-eater and one male
  Cannibal built at level 2 (not placed). Shoot `fireeater_stats.png`. Stop.
- `fireeater_fight` (new): spec 134's `MonsterFight` with the prefix `fireeater` and one kind. Wait for The
  Twilight Strand. The Marauder stands still, his life refilled each update. Place a normal level 2 Fire-eater 450
  to 500 px from him on open sand, with a clear line (clear of weeds and driftwood); let him walk in and swing three
  times and log the numbers; shoot `fireeater_walk.png` during the walk and `fireeater_attack.png` during the second
  swing (mouse on him); kill him, log his death and shoot `fireeater_dead.png`. Then place 8 Fire-eaters on open
  sand 150 to 450 px from him and log the frame times. Stop.

# Allowed differences
- The Fire-eater stands on The Twilight Strand's map at The Coast's level 2. The HUD may read "Monster level: 1".
- He only swings his club: no fire breath, no fire spray, and the torch has no flame (Out of scope).
- He moves at his full MovementSpeed (8.32 px per update, faster than the Marauder's 7) on the `walk` sheet
  (`run_torch`, which carries the torch above his head, spec 143); the legs may slide on the ground.
- The attack sheet lasts 84 updates (14 frames × 6) while the clip is 1333 ms. The blow comes at the clip's
  contact share of the sheet, and two swings start 1995 ms (120 updates) apart.
- The walking-speed scale (MovementSpeed / 37 of the player's 7 px per update) and the 8.7 px per unit are the
  project's rules, **unverified** (TODO R1).
- Every Fire-eater wears the same body parts; no lighting or normal maps; the death shows no soul effect (spec 143).
- The plate has the name only (no "Resists Chaos" line), as for the other Cannibals.
- The 8 Fire-eaters of the speed check may stand on one band of sand, not in a ring (the Strand's open sand is
  narrow), and overlap.
