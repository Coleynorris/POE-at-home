---
id: 139-gravel-eater-monster
title: The Gravel Eater of The Coast hides in the sand, rises when the player comes near and spits from further away
todo_item: M04 Coast Drowned and Gravel Eaters
completes_item: no
reference: 139-gravel-eater-monster.md
scenarios: gravel_eater_stats, gravel_eater_wake, sand_spitter_shoots, sand_spitter_packs
---

# Goal
Third slice of M04 (spec 131 made the Coast's Drowned, spec 137 the Gravel Eater's sprite sheets). The **Gravel
Eater** (T:monstervarieties r531 `SandSpitterEmergeStandard`, type T:monstertypes r37 `SandSpitterEmergeCoast`)
becomes a real monster. It is the Strand's Sand Spitter (`SandSpitter`) with three differences, all from the game's
files (reference F1-F4):
- its own numbers (the same as the Strand spitter's row r508 except `MaximumAttackDistance` **50** units, not 30),
  so it keeps its distance and spits from up to 435 px instead of 261 px;
- its own sheets (`resources/poe/graveleater/`, spec 137), with the `emerge` sheet;
- it starts **hidden** in the sand: not drawn, not targetable, not acting. When the player comes within its wake
  distance it rises (plays its `emerge` sheet once, targetable from the first frame, not acting), then fights as a
  Sand Spitter.
It is shown in The Twilight Strand at The Coast's level (2): The Coast has no map yet. Its packs
(`Act1-SandspitterEmerge`, T:monsterpacks r4) are M04's next and last slice.

# Scope
1. **Data.** One new `kind` line in `resources/monster_stats.txt`, key `Gravel Eater`:
   `kind	Gravel Eater	SandSpitterEmergeStandard	70	120	65	990	20	50	SandSpitterEmergeCoast	20	100	0	0`
   (tabs, as the other lines), with a comment above it naming T:monstervarieties r531 and T:monstertypes r37 and
   saying its MinimumAttackDistance (6) is kept by the class, as the Sand Spitter's comment does. Every existing line
   stays as it is. Add `Gravel Eater` to `resources/monster_mods.txt` with r531's tags (reference F1), as the Sand
   Spitter's line there. If `TableAudit` / `TableSnapshotExport` check every kind line against the tables, the new
   line is checked too (rows r531 and r37; no new failure in their output); `resources/test/table_snapshot.txt` gets
   its lines.
2. **A `GravelEater` monster** (`src/Exile/actors/GravelEater.java`). It reuses `SandSpitter`'s fight (band, backing
   away, walking in, spit, release of the shot) instead of copying it: `SandSpitter` gets a protected constructor
   taking the kind key and the sheets, and its distances (minimum 6 units, maximum = the kind's
   `MaximumAttackDistance`, walk-in and back-off points, shot range 1.2 × the maximum) become per-object values
   worked out from its kind by the same formulas as today. The Strand spitter's values and behaviour do not change
   (AC3). The Gravel Eater:
   - numbers from its kind line (`useStats`), evasion `MonsterStats.evasion()` (0), as `SandSpitter`;
   - sheets `poe/graveleater/graveleater_<idle|walk|attack|flinch|death>`, and `graveleater_emerge` as its
     `SPECIAL` sheet (the sixth, `Creature.State.SPECIAL`);
   - `hitMoment` = 0.3745 / 1.1 (its attack1 clip's contact, reference F3: the same as the Strand spitter's);
   - walking speed: the Strand spitter's (`Creature.WALK_SPEED`, not changed by this spec);
   - shot speed 15 px per update, as the Strand spitter's;
   - name plate / `getName()` "Gravel Eater"; `PackMonsters.make("Gravel Eater", ...)` builds one.
3. **Hidden, then rising.** `AreaInstance` keeps hidden monsters apart from `getMonsters()` (for example a second
   list with an add method and a getter; names chosen by the implementer). A hidden monster is not drawn, not hit by
   anything, not hovered (`ZoneScene.monsterAt` returns null over it), shows no plate, is not taunted, does not think
   and fires nothing, because nothing outside the wake check sees it. Each update, before the monsters think,
   `ZoneScene` wakes every hidden Gravel Eater whose distance to the player's feet is at most its **wake distance =
   its MaximumAttackDistance, 50 × 8.7 = 435 px** (reference F5, **unverified** rule): it moves into
   `getMonsters()` and starts its rise in the `SPECIAL` state on frame 0 of its emerge sheet, facing the player. During
   the rise it can be hovered and hit (reference F4: `EnableTargetable` on the transition) but does not act
   (`canAct()` is false in `SPECIAL`); when the emerge sheet ends it goes to `IDLE` and fights from its next update.
   A hidden monster stays hidden in the instance until woken (the instance cache keeps it as it keeps the others).
4. **Scenarios** in `test/scenarios/Spec139GravelEaterMonster.java`, registered in `ScenarioRegistry` as the others.
   BACKLOG line of spec 137 (claude-code, "Spec137GravelEaterSprites.java is a 723-line file ... later slices should
   extend it rather than copy it"): reuse its and `ScenarioSupport`'s helpers by calling them (make them
   package-visible if needed); copy no measuring code out of it.
5. Before changing code, play `sand_spitter_shoots` and `sand_spitter_packs` on the base commit and keep the folder:
   `powershell -NoProfile -File tools/agent-loop/smoke.ps1 -Scenarios "sand_spitter_shoots,sand_spitter_packs" -OutDir <run>/baseline`,
   then after the change the same with `-OutDir <run>/after -Baseline <run>/baseline`. Keep both outputs in the
   attempt's folder.

# Out of scope
- Gravel Eater packs in an instance (`Act1-SandspitterEmerge`, T:monsterpacks r4, 3-4, The Coast only): M04's next
  slice. `AreaPacks` and `AreaInstance.spawnMonsters` are not changed; no pack puts a hidden monster anywhere yet.
- The other emerge clips (`emerge_02`, `burrow`: going back into the sand), `attack2`, `spray`, `taunt`; the emerge's
  sand particles (`sand_emerge_waves.pet`, `sand_emerge_dust.pet`) and death dust and blood decals.
- Waking a whole pack together when one member wakes: each hidden monster wakes on its own distance.
- The Gravel Eater's own `MovementSpeed` (20) as a walking speed, and `BaseDamageIgnoresAttackSpeed`: the Strand
  spitter uses neither; changing that is not this spec.
- Changes to the sheets of spec 137. BACKLOG lines of spec 137 left out on purpose: the 0-5 stray pixels of emerge
  frames 0-2 and the pop-in between frames 2 and 3 (both need a new render; a hidden monster is not drawn at all
  now, so frame 0 shows only for the first 6 updates of the rise); trimming the untrimmed emerge sheet.
- Comparing the look, the size on screen, the wake distance or the speed of the rise with the real game: **no
  reference found** (reference "Frames").

# Acceptance criteria
- **AC1** Data: `gravel_eater_stats` logs the parsed `Gravel Eater` kind (key, variety, life, damage, experience,
  attack, movement, reach, type, spread, accuracy, armour, evasion): **SandSpitterEmergeStandard 70 / 120 / 65 / 990
  / 20 / 50 / SandSpitterEmergeCoast / 20 / 100 / 0 / 0**, and the `Sand Spitter` kind unchanged (**SandSpitter12 70
  / 120 / 65 / 990 / 20 / 30 / SandSpitterTwilightStrand**). A reviewer also reads the line in `monster_stats.txt`.
- **AC2** Level 2 numbers (`MonsterStats` of `Gravel Eater` at level 2, before modifiers), logged per rarity
  (normal / magic / rare): maximum life **18 / 45 / 89**; experience **13 / 46 / 111** (±1 for the .5 rounding);
  attack time **59** updates; accuracy **15**; armour **0**; evasion **0**; base hit **6.67**, normal range **5.34 to
  8.01** (±0.02). Then 200 hits rolled by a normal level 2 Gravel Eater (`rollHit()`, physical part): smallest
  **at least 5.3**, largest **at most 8.05**, mean **6.35 to 7.00** (all logged). Reference "Worked out".
- **AC3** The objects: for a normal level 2 Gravel Eater and a normal level 1 Strand Sand Spitter, `notes.txt` logs
  `getName()` (**"Gravel Eater"** / **"Sand Spitter"**), the kind key, the sheet of each state (the Gravel Eater's
  six `graveleater_` sheets with `graveleater_emerge` for SPECIAL; the spitter's five `sandspitter_` sheets
  unchanged), minimum distance **52.2 / 52.2**, maximum distance **435.0 / 261.0**, shot range **522.0 / 313.2**
  px (±0.1), shot speed **15 / 15**, `hitMoment` **0.3405 / 0.3405** (±0.001), walking speed equal for both (logged,
  `Creature.WALK_SPEED`). And the Strand spitter's behaviour is unchanged: the `-Baseline` run of Scope 5 exits 0,
  prints "ok" for `sand_spitter_shoots` and `sand_spitter_packs` and no `DIFF` line; both outputs are in the
  attempt's folder.
- **AC4** Hidden: in `gravel_eater_wake` a normal level 2 Gravel Eater is placed hidden on open sand **600 px** from
  the standing Marauder, with a clear line between them (`PathFinder.isClear`, logged true). For the next 120
  updates `notes.txt` logs: hidden count 1, whether it is in `getMonsters()` (**false**), `ZoneScene.monsterAt` at
  its feet's screen point (**null**), its life (**18**, unchanged), its shots fired (**0**) and its state (**IDLE**,
  unchanged). `gravel_eater_hidden.png` is shot then with the mouse on its spot: plain sand there, no plate at the
  top of the screen.
- **AC5** Waking and rising: the Marauder then walks straight at it, with a move order to the point **400 px** from
  it, and stops there. `notes.txt` logs the distance between them on the update it woke: **425 to 435 px** (the
  first update within 435 px; the Marauder walks 7 px an update), and that it was hidden on the update before
  (true). From the wake, every update until the rise ends it logs the state (**SPECIAL**), the sheet
  (`graveleater_emerge`), the frame shown (from **0**, never going back, ending on **10**), its facing (toward the
  Marauder) and its shots (**0**). The rise lasts **60 to 72** updates (11 frames × 6, logged); then the state is no
  longer SPECIAL. `gravel_eater_rising.png` is shot on emerge frame **4, 5 or 6** (logged) with the mouse on it:
  `monsterAt` returns it (logged) and the plate at the top reads **"Gravel Eater"**.
- **AC6** Spitting from further: the Marauder stands still at about 400 px (his life refilled each update, logged).
  `notes.txt` logs for the Gravel Eater's first five spits: the distance at each spit (**at most 435**, at least
  52.2), the updates from the end of the rise to the first spit (**at most 35**), the updates between two spits
  (**55 to 70**), and that it did not walk before its first spit (distance moved **under 1 px**). Then a normal level
  2 Strand Sand Spitter is placed awake at **400 px** from the standing Marauder on the same line (the Gravel Eater
  dead or removed first, logged): its distance at its first spit is **at most 261** (it walked in first).
  `gravel_eater_spit.png` shows the Gravel Eater with a spit in flight between it and the Marauder (the shot's
  position logged, between their feet).
- **AC7** Death: the scenario then kills a woken Gravel Eater with hits of the player's damage path. `notes.txt` logs
  the state DEATH, the sheet `graveleater_death`, the frame shown 30 updates after the death sheet's end (its last,
  **23**), and the experience the level 1 Marauder gained: **13** (no penalty: the levels differ by 1).
- **AC8** Speed: 8 hidden Gravel Eaters 600 to 900 px from the standing Marauder and 8 placed awake (straight into
  `getMonsters()`) 200 to 400 px from him, spitting at him (his life refilled), for 300 updates: `notes.txt` logs the average frame time (**under 16.7 ms**), the slowest frame (**at
  most 50 ms**) and that the 8 hidden ones stayed hidden (8 at the end).

# Capture scenarios (add them in `test/scenarios/Spec139GravelEaterMonster.java` and register them in `ScenarioRegistry`)
- `gravel_eater_stats` (new): wait for The Twilight Strand (for the game's resources). Log AC1 to AC3's numbers from
  `MonsterStats` and from a Gravel Eater and a Sand Spitter built at levels 2 and 1 (not placed). Stop.
- `gravel_eater_wake` (new): wait for The Twilight Strand. On open sand (clear of weeds and driftwood, as specs 130
  and 132 did; `paintGroundAround` may clear it), place the Marauder and one hidden level 2 Gravel Eater 600 px from
  him on one line; log AC4 for 120 updates and shoot `gravel_eater_hidden.png` (mouse on its spot); give the move
  order of AC5, log the wake and the rise, shoot `gravel_eater_rising.png`; log AC6's five spits and shoot
  `gravel_eater_spit.png`; kill it for AC7; place the Strand Sand Spitter of AC6; then the 16 Gravel Eaters of AC8.
  Stop.
- `sand_spitter_shoots`, `sand_spitter_packs` (both exist, spec 038; not changed): the Strand spitter's band,
  spits and packs, for AC3's baseline comparison.

# Allowed differences
- The Gravel Eater stands on The Twilight Strand's map at The Coast's level 2 (The Coast has no map yet); the HUD may
  read "Monster level: 1".
- A hidden Gravel Eater draws nothing; the real one is its emerge clip held on its first frame (reference F4), which
  is under the ground (spec 137: 0-5 stray pixels).
- The wake distance (435 px, its MaximumAttackDistance) is the project's rule, **unverified** (reference F5).
- No sand burst, dust or waves when it rises; it walks at the Strand spitter's speed; the spit's speed and look are
  the Strand spitter's (900 px/s, **unverified**, spec 038).
- No lighting, normal or specular maps on its sheets (spec 137).
