---
id: 151-cannibal-firethrower-monsters
title: The fire-throwing male and female Cannibals of The Coast fight in melee with their own numbers
todo_item: M06 Cannibals
completes_item: no
reference: 151-cannibal-firethrower-monsters.md
scenarios: firethrower_stats, firethrower_fight, table_audit
---

# Goal
Sixth slice of M06. Specs 147 and 150 made the sheets of the two fire-throwing Cannibals (T:monstervarieties r2967
`CannibalMaleThrowFire` and r2931 `CannibalFemaleThrowFire`). This slice makes them real monsters, the way spec 144
made the plain male and female: their own table lines and tags, their own sheets
(`resources/poe/cannibal/cannibal_firethrower_<male|female>_*`), walking speed, reach, blow moment and a plain melee
swing. The game calls both "Cannibal" (reference F1). They are shown in The Twilight Strand at The Coast's level (2).
They do **not** throw rocks (their rows have no `ScavengerThrow`, reference F1). Their own skill, the lobbed burning
driftwood (`ScavengerThrowFire`) and the burning ground it leaves (`ScavengerThrowFireGround`), are the next M06
slices. The slice also takes one backlog line about the table snapshot (Scope 4).

# Scope
1. **Data.** Two new `kind` lines in `resources/monster_stats.txt`, after the `Cannibal Fire-eater` line, with a
   comment above them naming the rows (r2967, r2931; types r1174, r1175) and saying MinimumAttackDistance (4) is not
   a field:
   - key `Cannibal fire-thrower (male)`, variety `CannibalMaleThrowFire`, life 100, damage 100, experience 100,
     attack 1995, movement 38, reach 12, type `CannibalMale`, spread 20, accuracy 100, armour 0, evasion 15, shown
     name `Cannibal`;
   - key `Cannibal fire-thrower (female)`, variety `CannibalFemaleThrowFire`, the same but reach 6 and type
     `CannibalFemale`.
   Every existing line stays as it is.
2. **Tags.** Two `monster` lines in `resources/monster_mods.txt`, after the Fire-eater's, with a comment naming the
   row, each with its row's 16 TagsKeys in the file's comma form (reference F2). So a magic or rare fire-thrower rolls
   its modifiers with its own tags (`MonsterModifiers.tagsOf`).
3. **The monsters.** Two new constants of `Cannibal.Variety` (`src/Exile/actors/Cannibal.java`), e.g.
   `FIRE_THROWER_MALE` and `FIRE_THROWER_FEMALE`:
   - kinds of Scope 1;
   - sheets `poe/cannibal/cannibal_firethrower_<male|female>_<idle|walk|attack|flinch|death>` (the `throw` sheet is
     not used yet);
   - blow moment = `attack_torch_01`'s contact over its length: male 766 / 1333 = **0.575**, female 699 / 1333 =
     **0.524** (reference F3);
   - no rock throw: `throwsRocks()` is false for both, so `fight` is the `Monster`'s (swing in reach, else walk
     closer).
   Everything else comes from the class as it is (`useStats`, evasion from `MonsterStats.evasion()`,
   `useMovementAndReach`, the `Monster`'s notice range, chasing, rest, stun, ailments, death, drops). `getName()` and
   the plate read "Cannibal". MALE, FEMALE and FIRE_EATER do not change. Spec 146's unit test (every sheet of every
   `Cannibal.Variety` exists as `.properties` and `.png`) now also covers the two new varieties; it must pass.
4. **Table snapshot.** Add the two kind names to the tag list of both `tools/export_table_snapshot.py` (about line
   122) and `src/Exile/tools/TableSnapshotExport.java` (about line 267; its comment says to change both together).
   **Backlog (spec 145, claude-code): "resources/test/table_snapshot.txt: the 14 Fire-eater lines were hand-inserted;
   regenerate the committed snapshot with the Python export when allowed so ordering matches generator output."**
   Regenerate the whole `resources/test/table_snapshot.txt` with the exporter (the Python script, or the
   `table_snapshot_export` scenario that runs its Java port); do not insert lines by hand. `TableAudit` checks the new
   lines like the others.
5. **Scenarios** go in `test/scenarios/Spec151CannibalFireThrowerMonsters.java`, registered as the others, reusing
   the helpers of `Spec134KelpShoreCrabMonsters` / `Spec144CannibalMonsters` (`logKinds`, `logTags`, `logLevelTwo`,
   `logHits`, `logRolls`, `MonsterFight`) by calling them, and copying no measuring code.

# Out of scope
- `ScavengerThrowFire` (the lobbed driftwood, T:projectiles r568, 75 % of the hit turned to fire),
  `ScavengerThrowFireGround` (burning ground), the `throw` sheet, the torch's flame and glow (BACKLOG 143 / 145 / 150
  claude-look lines): the next M06 slices. The torch stays the unlit stick of specs 147 and 150.
- `MeleeAtAnimationSpeed`, `MeleeAtAnimationSpeed2` (the off-hand swing `attack_torch_left_01`), the other two
  `attack_torch` clips, the taunt, the walk stance's slow-down.
- Cannibal packs in an instance (`1_1_2-cannibalfire`, `1_1_2-bosspack`; reference F5). `AreaInstance`, `AreaPacks`
  and `PackMonsters` are not changed.
- The "Resists Chaos" line under the plate's name (no table gives the Cannibals a chaos resistance: T:monstertypes
  r1174 and r1175 `MonsterResistancesKey` null).
- Comparing their look, walk or swing with the real game: **no reference found** (reference "Pictures"). Only the
  plate's name is compared (reference V1).

# Acceptance criteria
- **AC1** Data: `firethrower_stats` logs the two parsed kinds (key, variety, life, damage, experience, attack,
  movement, reach, type, spread, accuracy, armour, evasion, shown name); they must equal Scope 1's values. It logs the
  tags `MonsterModifiers.tagsOf` returns for each (the 16 of reference F2, each list in full), and the kinds
  `Cannibal (male)` (`CannibalMale` 100 / 100 / 100 / 1995 / 38 / 12) and `Cannibal Fire-eater`
  (`CannibalMaleChampion` 144 / 120 / 120 / 1995 / 44 / 12) unchanged. It also logs the lines of
  `resources/test/table_snapshot.txt` whose key is one of the two new kinds (**14 per kind**: Name, Variety, the 6
  table fields, MonsterTypesKey, the 4 type fields, TagsKeys; rows r2967 / r2931 and r1174 / r1175).
- **AC2** Snapshot and audit: the replayed `table_audit` logs `table audit: ... mismatches 0` and `AC2 monster_kind:
  ... mismatches 0`, and no `not ok:` line naming `fire-thrower`. In `git diff` of `table_snapshot.txt` against the
  base commit, every removed line is added back unchanged elsewhere (moved only), and the added lines that are not
  moved ones are exactly the 28 lines of AC1.
- **AC3** Level 2 numbers before modifiers (`MonsterStats` of each kind at level 2), logged per kind and rarity
  (normal / magic / rare). Both: maximum life **26 / 64 / 127**; experience **20 / 70 / 170**; attack time
  **120 / 100 / 90** updates; accuracy **15**; armour **0**; evasion **12.9** (±0.05). Hits: base **5.56** and normal
  range **4.45-6.67** (±0.02); 200 rolled hits (`rollHit()`, physical part) per kind: smallest **at least 4.3**,
  largest **at most 6.8**, mean **5.33 to 5.79**.
- **AC4** The objects: for a normal level 2 fire-thrower of each sex, `notes.txt` logs `getName()` (**"Cannibal"**),
  the kind key, the walk and attack sheets' names (`cannibal_firethrower_male_walk` / `..._attack`, the female's
  likewise), speed **7.19** px per update (±0.01), `attackReach` male **104.4** / female **52.2** and `hitReach`
  **129.4** / **77.2** (±0.1), `hitMoment` **0.575** / **0.524** (±0.001), evasion **12.9**, armour **0**, and
  `throwsRocks()` **false**. The same line for a normal level 2 plain male Cannibal still reads sheet
  `cannibal_male_walk`, `hitMoment` 0.575 and `throwsRocks()` true.
- **AC5** Walking: in `firethrower_fight`, each sex in turn (alone, normal, level 2) starts 450 to 500 px from the
  Marauder on open sand with a clear line (`PathFinder.isClear` logged true) and comes for him. `notes.txt` logs the
  distance walked per update over the 20 updates that start at its 3rd update in the WALK state (21 positions logged):
  **6.5 to 7.9** px per update each, and the sheet shown in those updates (its own walk sheet). It logs the number of
  rocks thrown (`getThrowsMade()`) from placement to its first swing: **0**. `firethrower_walk.png` shows the female
  fire-thrower walking toward the Marauder.
- **AC6** Attacking: the same fire-thrower then swings three times; the Marauder's life is refilled each update
  (logged). Per swing `notes.txt` logs: distance at the swing's start (at most its `attackReach`); updates from the
  swing's start to its blow: male **45 to 53**, female **41 to 49**; updates between two swing starts **114 to 127**;
  the sheet shown (its own `..._attack`); the blow's rolled hit, within AC3's 4.3-6.8. `firethrower_attack.png` shows
  the male fire-thrower mid-swing next to the Marauder, with the mouse on him and the plate at the top of the screen
  reading **"Cannibal"** (reference V1).
- **AC7** Death: the scenario then kills each fire-thrower with hits of the player's damage path. Per sex `notes.txt`
  logs the state DEATH, the death sheet shown (its own `..._death`), the frame shown 30 updates after the death
  sheet's end (its last frame: male **18**, female **17**), and the experience the level 1 Marauder gained (**20**
  each). `firethrower_dead.png` shows the dead male on his last death frame, still drawn.
- **AC8** Speed: 8 fire-throwers (4 of each sex, normal, level 2) chase and swing at the Marauder for 300 updates,
  his life refilled. `notes.txt` logs the average frame time (**under 16.7 ms**) and the slowest frame (**at most
  50 ms**).

# Capture scenarios (add the new ones in `test/scenarios/Spec151CannibalFireThrowerMonsters.java` and register them in `ScenarioRegistry`)
- `firethrower_stats` (new): wait for The Twilight Strand (for the game's resources). Log AC1, AC3 and AC4 from
  `MonsterStats`, `MonsterModifiers.tagsOf`, `table_snapshot.txt` and one fire-thrower of each sex and one plain male
  Cannibal built at level 2 (not placed). Shoot `firethrower_stats.png`. Stop.
- `firethrower_fight` (new): spec 134's `MonsterFight` with the prefix `firethrower`. Wait for The Twilight Strand.
  The Marauder stands still, his life refilled each update. For each sex in turn (male, then female): place a normal
  level 2 fire-thrower 450 to 500 px from him on open sand with a clear line (clear of weeds and driftwood); let it
  walk in and swing three times and log AC5 and AC6; shoot `firethrower_walk.png` during the female's walk and
  `firethrower_attack.png` during the male's second swing (mouse on him); kill it, log AC7, and shoot
  `firethrower_dead.png` for the male. Then place 8 fire-throwers on open sand 150 to 450 px from him and log AC8.
  Stop.
- `table_audit` (spec 072), existing: replayed for AC2.

# Allowed differences
- The fire-throwers stand on The Twilight Strand's map at The Coast's level 2; the HUD may read "Monster level: 1".
- They only swing their club or dagger: no thrown fire, no burning ground, no rock, and the torch has no flame (Out of
  scope). A fire-thrower that cannot reach the player just keeps walking toward him.
- They move at full MovementSpeed (7.19 px per update) on the `walk_torch_01` sheet; the legs may slide.
- The attack sheet lasts 84 updates (14 frames × 6) while the clip is 1333 ms; the blow comes at the clip's contact
  share of the sheet; two swings start 1995 ms (120 updates) apart.
- The walking-speed scale (MovementSpeed / 37 of the player's 7 px per update) and 8.7 px per unit are the project's
  rules, **unverified** (TODO R1).
- Every fire-thrower of a sex wears the same body parts; no lighting or normal maps; the death shows no soul effect
  (specs 147, 150).
- The plate has the name only, no "Resists Chaos" line (reference V1 shows one; Out of scope).
- The 8 fire-throwers of AC8 may stand on one band of sand, not in a ring, and overlap.
