---
id: 144-cannibal-monsters
title: The male and female Cannibals of The Coast fight in melee with their own numbers
todo_item: M06 Cannibals
completes_item: no
reference: 144-cannibal-monsters.md
scenarios: cannibal_stats, cannibal_fight
---

# Goal
First slice of M06. The male Cannibal (T:monstervarieties r2964 `CannibalMale`, type T:monstertypes r1174) and
the female Cannibal (r2924 `CannibalFemale`, type r1175) become real monsters. They get their own table numbers,
their own sprite sheets (specs 141 and 142, `resources/poe/cannibal/cannibal_male_*`, `cannibal_female_*`), their
own walking speed, reach and blow moment, and a plain melee attack. The game calls both "Cannibal" (reference V3).
They are shown in The Twilight Strand at The Coast's level (2), because The Coast has no map yet (Z02-MAP). The
thrown weapon (`ScavengerThrow`), the "ThrowFire" kinds, the Cannibal Fire-eater and the Cannibal packs are later
slices of M06.

# Scope
1. **Data.** Two new `kind` lines in `resources/monster_stats.txt`, after the Savage Crab's. Their keys are
   `Cannibal (male)` and `Cannibal (female)`, and their last field (shown name) is `Cannibal`, as the Savage Crab's
   lines have one. Values (reference F1, F2):
   - `Cannibal (male)`: variety `CannibalMale`, life 100, damage 100, experience 100, attack 1995, movement 38,
     reach 12, type `CannibalMale`, spread 20, accuracy 100, armour 0, evasion 15, shown name `Cannibal`;
   - `Cannibal (female)`: `CannibalFemale`, 100, 100, 100, 1995, 38, 6, `CannibalFemale`, 20, 100, 0, 15,
     `Cannibal`.
   A comment above them names the rows (r2964, r2924; r1174, r1175) and says that MinimumAttackDistance (4) is not a
   field. Every existing line stays as it is.
2. **Tags.** Two `monster` lines in `resources/monster_mods.txt`, after the Savage Crab's. Their keys are
   `Cannibal (male)` and `Cannibal (female)`, each with its row's 14 TagsKeys (reference F3) in the file's comma
   form and a comment naming the row. So a magic or rare Cannibal rolls its modifiers with its own tags
   (`MonsterModifiers.tagsOf`).
3. **A `Cannibal` monster** (`src/Exile/actors/Cannibal.java`), a `Monster` subclass as `SavageCrab` and
   `CoastCrab` are. It is built with a sex (an enum with MALE and FEMALE; the Fire-eater can be added later) and the
   area's level:
   - its numbers come from its kind line (`useStats`) and its evasion from `MonsterStats.evasion()` (12.9 at level 2),
     as `CoastCrab` does;
   - its sheets are `poe/cannibal/cannibal_male_<idle|walk|attack|flinch|death>` or
     `poe/cannibal/cannibal_female_<...>`. The `throw` sheets are not used yet;
   - `useMovementAndReach(stats, hitMoment)` gives speed = `Player.BASE_SPEED × 38 / Player.BASE_SPEED_UNITS`,
     `attackReach` = MaximumAttackDistance × `Player.PIXELS_PER_UNIT` and `hitReach` = `attackReach` + 25;
   - `hitMoment` = the `attack1` clip's `contact` over its length: male 766 / 1333 = **0.575**, female 699 / 1333 =
     **0.524** (reference F4);
   - `getTypeName()` and the name plate read "Cannibal" for both (the shown name of Scope 1).
   Everything else is the `Monster`'s: notice range, chasing, rest between swings, stun, ailments, death, drops,
   body radius and spacing.
4. If `TableAudit` / `TableSnapshotExport` check every `kind` line against the tables, they check the two new
   lines too (rows r2964 / r2924 and r1174 / r1175).
5. **Scenarios** go in `test/scenarios/Spec144CannibalMonsters.java` and are registered as the others. They reuse the
   helpers of `Spec134KelpShoreCrabMonsters` / `ScenarioSupport` by calling them (make them package-visible if
   needed) and copy no measuring code.

# Out of scope
- The thrown weapon `ScavengerThrow` and the `throw` sheets, the taunt `EASCannibalTaunt`, and
  `MeleeAtAnimationSpeed` (what it changes is not in the tables): the swing plays its sheet at the normal rate, and
  two swings start the table's 1995 ms apart.
- The "ThrowFire" kinds (r2967, r2931), the Cannibal Fire-eater (r2992) with his flame breath, torch flame and glow
  (BACKLOG 143, claude-look "Later (M06): add the torch's flame and glow"), and Fire Fury (B10).
- Cannibal packs in an instance (`1_1_2-cannibalfire`, `Act1-Cannibal`). `AreaInstance` and `AreaPacks` are not
  changed, and `PackMonsters.make` builds no Cannibal yet.
- The walk stance's slow-down (`StanceScavengerWalkMale___` −58 %, `StanceScavengerWalkFemale_` −52 %, reference
  F5): a Cannibal always moves at its full MovementSpeed.
- The other body-part choices, lighting, normal maps, and the death's soul effect: the sheets of specs 141 and 142
  are used as they are, and their open BACKLOG lines are art, not this slice.
- Measuring walking speed, swing timing or the size on screen against the real game. The video frames are too far
  apart (2 s or 15 s) and too small for that. Only the name plate and the look are compared (reference V1 to V3).

# Acceptance criteria
- **AC1** Data: `cannibal_stats` logs the two parsed kinds (key, variety, life, damage, experience, attack,
  movement, reach, type, spread, accuracy, armour, evasion, shown name). They must equal Scope 1's numbers, with
  shown name "Cannibal" for both. It also logs the tags `MonsterModifiers.tagsOf` returns for each (the 14 of
  reference F3, each list in full), and that the `Drowned` and `Kelp Crab` kinds are unchanged (`ZombieDrownedStrand1`
  108 / 90 / 90 / 2400 and `CrabKelpCoast` 85 / 60 / 50 / 1500). A reviewer checks the new lines in
  `monster_stats.txt` and `monster_mods.txt` too.
- **AC2** Level 2 numbers before modifiers (`MonsterStats` of each kind at level 2), logged per sex and rarity
  (normal / magic / rare). Both sexes: maximum life **26 / 64 / 127**; experience **20 / 70 / 170**; attack time
  **120 / 100 / 90** updates; accuracy **15**; armour **0**; evasion **12.9** (±0.05). See reference "Worked out".
- **AC3** Hits at level 2: `notes.txt` logs per sex the base hit **5.56** and the normal range **4.45-6.67** (each
  ±0.02). Then it rolls 200 hits for a normal level 2 Cannibal of each sex (`rollHit()`, physical part) and logs per
  sex: smallest **at least 4.3**, largest **at most 6.8**, mean **5.33 to 5.79**.
- **AC4** The Cannibal objects: for a normal level 2 Cannibal of each sex, `notes.txt` logs:
  - `getName()` (**"Cannibal"** for both) and the kind key (`Cannibal (male)` / `Cannibal (female)`);
  - the walk and attack sheets' names (its own sex's);
  - its speed in px per update: **7.19** for both (±0.01);
  - `attackReach`: male **104.4**, female **52.2**; `hitReach`: **129.4**, **77.2** (±0.1);
  - `hitMoment`: **0.575** and **0.524** (±0.001);
  - evasion **12.9** and armour **0**.
- **AC5** Walking: in `cannibal_fight`, each sex in turn (alone, normal, level 2) starts 450 to 500 px from the
  Marauder on open sand, with a clear line to him (`PathFinder.isClear` logged true), and comes for him. `notes.txt`
  logs the distance walked per update over the 20 updates that start at its 3rd update in the WALK state (21 positions
  logged; **6.5 to 7.9** px per update for both sexes), and the sheet shown in those updates (its own sex's walk
  sheet). `cannibal_walk.png` shows the female walking toward the Marauder.
- **AC6** Attacking: the same Cannibal then swings three times. The Marauder's life is refilled each update (logged),
  so he never dies. `notes.txt` logs per swing:
  - the distance at the swing's start: at most its `attackReach`;
  - the updates from the swing's start to its blow: male **45 to 53**, female **41 to 49** (reference "Worked out");
  - the updates between two swing starts: **114 to 127**;
  - the sheet shown (its own sex's attack sheet);
  - the blow's rolled hit, within AC3's 4.3-6.8.
  `cannibal_attack.png` shows the male mid-swing next to the Marauder, with the mouse on him and the plate at the top
  of the screen reading **"Cannibal"** (as in reference V3).
- **AC7** Death: the scenario then kills each Cannibal with hits of the player's damage path. `notes.txt` logs per
  sex:
  - the state DEATH;
  - the death sheet shown (its own sex's);
  - the frame shown 30 updates after the death sheet's end: its last frame, male **18**, female **17**;
  - the experience the level 1 Marauder gained: **20** each (no penalty: the levels differ by 1).
  `cannibal_dead.png` shows the dead male on his last death frame, still drawn.
- **AC8** Speed: 8 Cannibals (4 of each sex, normal, level 2) chase and swing at the Marauder for 300 updates, with
  his life refilled. `notes.txt` logs the average frame time (**under 16.7 ms**) and the slowest frame (**at most
  50 ms**).

# Capture scenarios (add them in `test/scenarios/Spec144CannibalMonsters.java` and register them in `ScenarioRegistry`)
- `cannibal_stats` (new): wait for The Twilight Strand (for the game's resources). Log the data, level 2, hit and
  object numbers of AC1 to AC4, from `MonsterStats`, `MonsterModifiers.tagsOf` and one Cannibal of each sex built at
  level 2 (not placed). Stop.
- `cannibal_fight` (new): wait for The Twilight Strand. The Marauder stands still, with his life refilled each update.
  For each sex in turn (male, then female):
  - place a normal level 2 Cannibal 450 to 500 px from him on open sand, with a clear line (clear of weeds and
    driftwood, as specs 134 and 141 did);
  - let it walk in and swing three times, and log the walking and attacking numbers;
  - shoot `cannibal_walk.png` during the female's walk, and `cannibal_attack.png` during the male's second swing
    (mouse on him);
  - kill it and log its death, and shoot `cannibal_dead.png` for the male.
  Then place 8 Cannibals on open sand 150 to 450 px from him and log the frame times. Stop.

# Allowed differences
- The Cannibals stand on The Twilight Strand's map at The Coast's level 2 (The Coast has no map yet). The HUD may
  read "Monster level: 1".
- They move at their full MovementSpeed (7.19 px per update, a little faster than the Marauder's 7) on the `walk`
  sheet: there is no walk stance slow-down (Out of scope), and the legs may slide on the ground.
- The attack sheet lasts 84 updates (14 frames × 6) while the clip is 1333 ms. The blow comes at the clip's contact
  share of the sheet, and two swings start 1995 ms (120 updates) apart.
- The walking-speed scale (MovementSpeed / 37 of the player's 7 px per update) and the 8.7 px per unit are the
  project's rules, **unverified** (TODO R1).
- Every male wears the same body parts, and so does every female; the club and dagger are unlit; the death shows no
  soul effect (specs 141 and 142).
- The 8 Cannibals of the speed check may stand on one band of sand, not in a ring (the Strand's open sand is narrow).
