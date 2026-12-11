---
id: 133-savage-crab-monster
title: The Savage Crab of The Coast fights with its own numbers in three sizes
todo_item: M03 Coast crabs
completes_item: no
reference: 133-savage-crab-monster.md
scenarios: savage_crab_stats, savage_crab_fight
---

# Goal
First slice of M03. The Savage Crab (T:monstervarieties r4607 small, r4614 medium, r4621 large; types
T:monstertypes r1560, r1564, r1568) becomes a real monster: its own table numbers per size, its own sprite sheets
(spec 132, `resources/poe/savagecrab/`), its own walking speed, reach and blow moment, a plain melee attack. It is
shown in The Twilight Strand at The Coast's level (2): The Coast has no map yet (Z02-MAP). The next slices of M03
are the four small crabs (Kelp, Shore, Coconut, Spider) as monsters, then the `Act1-CoastCrabs` packs in
`AreaInstance`; neither is part of this spec.

# Scope
1. **Data.** Three new `kind` lines in `resources/monster_stats.txt`, keys `Savage Crab (small)`, `Savage Crab
   (medium)`, `Savage Crab (large)`, each with the shown name `Savage Crab` as last field, and the values of
   reference F1/F2:
   - small: `CrabParasiteSmallCoast_`, life 55, damage 70, experience 50, attack 1005, movement 25, reach 8, type
     `CrabParasiteSmallCoast`, spread 20, accuracy 100, armour 0, evasion 50;
   - medium: `CrabParasiteMediumCoast`, 83, 158, 75, 1005, 34, 11, `CrabParasiteMediumCoast`, 20, 100, 0, 50;
   - large: `CrabParasiteLargeCoast`, 120, 216, 120, 1005, 47, 15, `CrabParasiteLargeCoast`, 20, 100, 50, 0.
   A comment above them names the rows (r4607, r4614, r4621; r1560, r1564, r1568). Every existing line stays
   as it is.
2. **A `SavageCrab` monster** (`src/Exile/actors/SavageCrab.java`, a `Monster` subclass as `SandSpitter` is), built with
   a size (small, medium, large) and the area's level:
   - its numbers from its kind line (`useStats`), so its rarity bonuses (`becomeRarity`) use the same kind;
   - its sheets `poe/savagecrab/savagecrab_<size>_<idle|walk|attack|flinch|death>`;
   - its walking speed `Player.BASE_SPEED × MovementSpeed / Player.BASE_SPEED_UNITS` (the rule of
     `Creature.WALK_SPEED`), set in its constructor (before any rarity, so a magic crab's +movement applies on top);
   - `attackReach = MaximumAttackDistance × Player.PIXELS_PER_UNIT`, `hitReach = attackReach + 25` (the Drowned's
     70 / 95);
   - `hitMoment = 0.366` (the attack clip's `contact` at 366 of 1000 ms, reference F4);
   - its evasion `MonsterStats.evasion()` (as `SandSpitter`), its armour already from `useStats`;
   - name plate / `getName()` "Savage Crab" for all three sizes.
   Everything else (notice range, chasing, rest between swings, stun, ailments, death, drops) is the `Monster`'s.
3. If `TableAudit` / `TableSnapshotExport` check every `kind` line against the tables, the three new lines are
   checked too (no new failure in their output).
4. **Scenarios** in `test/scenarios/Spec133SavageCrabMonster.java`, registered in `ScenarioRegistry` as the others.

# Out of scope
- The four small crabs as monsters (Kelp r6586, Shore r6587, Coconut r6588, Spider r6589): M03's next slice.
- Crab packs in an instance (`Act1-CoastCrabs`, T:monsterpacks r2: 2-4, 80 % one large crab): M03's last slice.
  `AreaInstance` and `AreaPacks` are not changed: a Coast instance still holds Drowned packs only.
- The crabs' body size (ObjectSize 2 / 4 / 4): `BODY_RADIUS` and `spacing` stay the Drowned's.
- `BaseDamageIgnoresAttackSpeed` (true for the three types): its effect is not known (reference F2); not used.
- New sprite sheets or changes to the 15 Savage Crab sheets (spec 132).
- Comparing the crabs' look, walking speed or attack with the real game: **no reference found** (reference F7:
  the Coast videos found would not download, ffmpeg killed again on 2026-12-11).

# Acceptance criteria
- **AC1** Data: `savage_crab_stats` logs the three parsed kinds (key, variety, life, damage, experience, attack,
  movement, reach, type, spread, accuracy, armour, evasion, shown name), equal to Scope 1's numbers, and the
  `Drowned` and `Drowned of the Coast` kinds unchanged (`ZombieDrownedStrand1` 108 / 90 / 90 / 2400 and
  `ZombieDrowned1` 108 / 180 / 90 / 2400). A reviewer checks the three lines in `monster_stats.txt` too.
- **AC2** Level 2 numbers, before modifiers (`MonsterStats` of each kind, level 2), logged per size and rarity
  (normal / magic / rare): maximum life small **14 / 35 / 70**, medium **22 / 54 / 106**, large **31 / 77 / 153**;
  experience small **10 / 35 / 85**, medium **15 / 53 / 128** (±1 for the .5 rounding), large **24 / 84 / 204**;
  attack time **60 / 50 / 45 updates** for all three; accuracy **15**; armour small and medium **0**, large
  **11.5**; evasion small and medium **43**, large **0** (reference "Worked out").
- **AC3** Hits at level 2: `notes.txt` logs per size the base hit and the normal range (2 decimals): small **3.89**,
  **3.11-4.67**; medium **8.78**, **7.03-10.54**; large **12.01**, **9.61-14.41** (each ±0.02). Then 200 hits rolled
  by a normal level 2 medium crab (`rollHit()`, physical part): smallest **at least 7.0**, largest **at most 10.5**,
  mean **8.4 to 9.2** (all logged).
- **AC4** The crab objects: for a normal level 2 crab of each size `notes.txt` logs `getName()` (**"Savage Crab"**
  for all three), the kind key, the walk sheet's name (its own size's), the speed in px per update **4.73 / 6.43 /
  8.89** (±0.01), `attackReach` **69.6 / 95.7 / 130.5** and `hitReach` **94.6 / 120.7 / 155.5** (±0.1), `hitMoment`
  **0.366**, evasion **43 / 43 / 0** and armour **0 / 0 / 11.5**.
- **AC5** Walking: in `savage_crab_fight`, each size in turn (alone, normal, level 2) starts 450 to 500 px from the
  Marauder on open sand with a clear line to him (`PathFinder.isClear` logged true) and comes for him. `notes.txt`
  logs, over 20 updates from its 3rd update in the WALK state, the distance walked per update: small **4.3-5.2**,
  medium **5.8-7.1**, large **8.0-9.8** px, and the sheet shown in those updates (its own size's walk sheet).
  `savage_crab_walk.png` shows the medium crab walking toward the Marauder.
- **AC6** Attacking: the same crab then swings three times. `notes.txt` logs per swing the distance at its start
  (at most `attackReach`, per size), the updates from its start to its blow (**20 to 32**: reference "Worked
  out"), the updates between two swing starts (**60 to 70**), the sheet shown (its own size's attack sheet), and
  the blow's rolled hit (within AC3's range for its size, rounded to a tenth). The Marauder's life is refilled each
  update (logged) so he never dies. `savage_crab_attack.png` shows the large crab mid-swing next to the Marauder,
  the mouse on it and its plate reading **"Savage Crab"** at the top of the screen.
- **AC7** Death: the scenario then kills each crab with hits of the player's damage path. `notes.txt` logs per
  size: the state DEATH, the death sheet shown (its own size's), the frame shown 30 updates after the death sheet's
  end (its last frame, 13), and the experience the level 1 Marauder gained: **10 / 15 / 24** (no penalty: the
  levels differ by 1). `savage_crab_dead.png` shows the dead medium crab on its last death frame, still drawn.
- **AC8** Speed: 9 crabs (3 per size, normal, level 2) chasing and swinging at the Marauder for 300 updates:
  `notes.txt` logs the average frame time (**under 16.7 ms**) and the slowest frame (**at most 50 ms**).

# Capture scenarios (add them in `test/scenarios/Spec133SavageCrabMonster.java` and register them in `ScenarioRegistry`)
- `savage_crab_stats` (new): wait for The Twilight Strand (for the game's resources). Log the first four criteria
  from `MonsterStats` and from crabs built at level 2 (one per size, not placed). Stop.
- `savage_crab_fight` (new): wait for The Twilight Strand. The Marauder stands still with his life refilled each
  update. For each size in turn (small, medium, large): place a normal level 2 crab 450 to 500 px from him on open
  sand with a clear line, let it walk in and swing three times, log AC5 and AC6, shoot `savage_crab_walk.png`
  during the medium crab's walk and `savage_crab_attack.png` during the large crab's second swing (mouse on it),
  then kill it and log AC7 (shoot `savage_crab_dead.png` for the medium one). Then place 9 crabs around him for
  AC8. Stop.

# Allowed differences
- The crabs stand on The Twilight Strand's map at The Coast's level 2 (The Coast has no map yet).
- The attack sheet lasts 66 updates (11 frames × 6: 1.1 s) while the table's attack time is 1005 ms (60
  updates), so two swings start 66 or 67 updates apart, within AC6's 60-70.
- The walking speed follows the project's rule (MovementSpeed / 37 of the player's 7 px per update, **unverified**
  scale): the large crab (47) walks faster than the Marauder (37).
- The walk sheet's legs may slide on the ground: its frame rate is the sheet's, not tied to the speed.
- The crabs keep the Drowned's body radius and spacing; no lighting, normal or specular maps (spec 132).
