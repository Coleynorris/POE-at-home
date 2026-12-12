---
id: 146-cannibal-rock-throw
title: The male and female Cannibals throw a rock at the player before they close in
todo_item: M06 Cannibals
completes_item: no
reference: 146-cannibal-rock-throw.md
scenarios: cannibal_throw_stats, cannibal_throw
---

# Goal
Third slice of M06. The male and female Cannibals (T:monstervarieties r2964 `CannibalMale`, r2924 `CannibalFemale`)
get their second skill, `ScavengerThrow` (T:grantedeffects r803): while they walk in, once the player is close
enough, they stop, play their `throw` sheet (specs 141 and 142) and throw a rock at him, then walk on and fight in
melee as spec 144 made them. The rock is a monster projectile like the Sand Spitter's spit: it flies straight,
is stopped by terrain, and on reaching the player it is an attack of the Cannibal (accuracy against evasion) that
deals 40 % less than his melee hit. The Cannibal Fire-eater does not throw (his row has no `ScavengerThrow`). The
"ThrowFire" kinds, the Fire-eater's fire and the packs stay later slices.

# Scope
1. **When a Cannibal throws** (`src/Exile/actors/Cannibal.java`, varieties MALE and FEMALE only). In its fight
   (override `fight`), when the target is farther than its `attackReach`, at most its **throw distance** (364 px,
   Scope 2), with a clear line (`PathFinder.isClear` from its feet to the target's) and its attack rest is over, it
   faces the target and starts a throw: the ATTACK state on the sheet `poe/cannibal/cannibal_<male|female>_throw`
   (switch the ATTACK sheet per attack with `useSheet` in `chooseAttack`, as `Hillock` does; the melee swing keeps
   `cannibal_<sex>_attack`). A throw starts the same attack rest as a swing (the table's 1995 ms, 120 updates for a
   normal one), and plays at `attackAnimationRate()` as the swing does. In every other case it does what it does
   now (`Monster.fight`: swing in reach, else walk closer). The Fire-eater never throws.
2. **The numbers** (reference "Worked out"), as named constants in `Cannibal` with a comment giving their source:
   - throw distance = 70 % of the `Monster`'s notice range 520 px = **364 px**
     (T:grantedeffectstatsets r810 `spell_maximum_action_distance_+%` −30; the base distance is the project's
     choice, **unverified**);
   - rock speed = T:projectiles r13 `Scavenger` ProjectileSpeed 1000 × 1.50 (r810 `base_projectile_speed_+%` +50)
     × the project's Fireball scale 13 / 1040 px per update per unit (`SkillEffects.PROJECTILE_SPEED` against
     T:projectiles r0 ProjectileSpeed 1040) = **18.75 px per update**;
   - rock range = 1.2 × the throw distance = **436.8 px** (the Sand Spitter's rule, `SHOT_RANGE_SHARE`);
   - release moment = the `throw` clip's `contact` over its length: male 433 / 1166 = **0.371**, female 466 / 1166
     = **0.400** (rig.amd, reference F4);
   - rock damage = the Cannibal's melee roll × **0.60** (r810 `physical_damage_+%` −40): the roll in the table's
     range, × the rarity's damage factor, × 0.60, then kept to a tenth (`MonsterStats.roundHit`), once. A public
     method of `Cannibal` returns one such roll (named e.g. `rollThrowHit()`).
3. **The rock.** At the release moment the rock leaves 22 px in front of the Cannibal's feet toward where the
   target stands then, and goes into the zone through `releaseShots` (as `SandSpitter` does). It hits only the
   player's side (`CollisionRules.Side.MONSTER`), ends on rock, a cliff or the map's edge, and on reaching the
   player rolls the Cannibal's accuracy against his evasion: a miss does nothing; a hit is `rollThrowHit()` through
   the player's armour and stun, shows its number, and is recorded in `SkillEffects`' `MonsterShot` (shooter, hit,
   damage, life lost) as the spit's is. A totem in the way takes it as it takes a spit. The shot carries its own hit
   (the spit keeps `rollHit()`), so `SkillEffects` and `Monster` each grow by at most about 60 lines
   (`docs/STRUCTURE.md`); put what is more in a class of its own.
4. **Its look** (placeholder, no game art): a grey-brown stone, the size of the spit's ball (`SAND_SIZE`) at the
   spit's flight height with the same shadow under it, drawn where monster shots are drawn. The spit's look does not
   change.
5. **What a scenario reads**: `Cannibal` returns how many rocks it has thrown (e.g. `getThrowsMade()`), and whether
   its current or last attack is a throw. No `last…`/`force…` field for scenarios elsewhere.
6. **Sheet check (BACKLOG 144, claude-code: "a future slice should add a check that Cannibal sheets exist as
   resource files")**: a check in `test/unit/UnitTests.java` that every sheet each `Cannibal.Variety` uses (the five
   state sheets, and the `throw` sheet of MALE and FEMALE) exists as `resources/<sheet>.properties` and
   `resources/<sheet>.png`; `cannibal_throw_stats` logs the same (AC1).
7. **Old scenarios.** Spec 144's `cannibal_fight` places its Cannibals 470 px away, so they now throw on their way
   in. That scenario must still run to its end without an exception; its notes may change where a throw comes in,
   and it may be adapted (e.g. to count melee swings only, or to start inside its Cannibals' throw distance), but
   never with a switch in the game that turns the throw off (`docs/STRUCTURE.md`, "Not allowed"). Spec 145's
   `fireeater_fight` does not change (the Fire-eater does not throw).
8. **Scenarios** go in `test/scenarios/Spec146CannibalRockThrow.java`, registered as the others, reusing spec 134's /
   spec 144's helpers by calling them and copying no measuring code.

# Out of scope
- The "ThrowFire" kinds (r2967, r2931) and their `ScavengerThrowFire` / `ScavengerThrowFireGround` (burning driftwood
  and fire on the ground), the Fire-eater's breath and spray and the torch flame (BACKLOG 143 and 145 lines).
- The real rock model and its impact (`scavenger_rock/rig.ao`, clips `rock_travel` / `rock_explode`) and comparing
  the throw's or the rock's look with the real game: **no reference found** (reference "Pictures"). The rock is the
  placeholder of Scope 4.
- `ScavengerThrow`'s CastTime 1500 ms: the throw uses the monster's attack time (AttackSpeed 1995), as the swing.
- The taunt (`EASCannibalTaunt`), `MeleeAtAnimationSpeed`, the walk stance's slow-down (BACKLOG 144), the "Resists
  Chaos" line, the Cannibal packs (`AreaInstance`, `AreaPacks`, `PackMonsters` are not changed).
- A rock that curves or arcs: it flies straight at the spit's height.

# Acceptance criteria
- **AC1** Constants and sheets: `cannibal_throw_stats` logs, for a normal level 2 male and female Cannibal: throw
  distance **364.0** (±0.1), rock speed **18.75** (±0.01) px per update, rock range **436.8** (±0.1), release moment
  male **0.371** / female **0.400** (±0.001), damage factor **0.60**, the throw sheet's name
  (`cannibal_male_throw` / `cannibal_female_throw`), frame count **12** and length **72** updates. For a Fire-eater it
  logs that he does not throw. For each of the three varieties it logs every sheet it uses with `.properties` and
  `.png` found (all **true**; 6 sheets each for male and female, 5 for the Fire-eater); the unit test of Scope 6
  passes (the loop's unit-test run).
- **AC2** Rock hits at level 2: per sex, `notes.txt` logs the base rock hit **3.34** and the normal range
  **2.67-4.00** (each ±0.02). Then it rolls 200 rock hits of a normal level 2 Cannibal of each sex
  (`rollThrowHit()`, physical part) and logs per sex: smallest **at least 2.6**, largest **at most 4.1**, mean
  **3.20 to 3.47**.
- **AC3** The male's throw: in `cannibal_throw`, one normal level 2 male Cannibal starts 450 to 500 px from the
  standing Marauder on open sand with a clear line (`PathFinder.isClear` logged true) and comes for him. `notes.txt`
  logs: the distance at the throw's start (**350 to 364**); the sheet shown (`cannibal_male_throw`); the updates from
  the throw's start to the rock's release (**24 to 31**); the rock's distance per update over its first 5 updates
  (**18.0 to 19.5** each); the updates from release to the rock's end (**14 to 20**) and that it ended on the
  Marauder (hit or miss, not terrain). `cannibal_throw_male.png` shows him on his throw sheet and
  `cannibal_rock.png`, 8 updates after the release, shows the stone between him and the Marauder.
- **AC4** After the throw, the same male walks in and swings: `notes.txt` logs the first melee swing's sheet
  (`cannibal_male_attack`), its distance at start (**at most 104.4**) and the updates from the throw's start to that
  swing's start (**118 to 127**). Over the next 260 updates, with the Marauder still standing in reach, it logs
  `getThrowsMade()` still **1** and exactly **2** more swings, both on `cannibal_male_attack`.
- **AC5** The female, the same way (a new placement, 450 to 500 px, clear line logged): distance at the throw's start
  **350 to 364**; sheet `cannibal_female_throw`; release **26 to 33** updates after the throw's start; rock steps
  **18.0 to 19.5**; rock end **14 to 20** updates after release, on the Marauder; then her first melee swing on
  `cannibal_female_attack` at a distance **at most 52.2**, **118 to 127** updates after the throw's start.
- **AC6** The hits: for both rocks of AC3 and AC5 `notes.txt` logs the Marauder's evasion, the Cannibal's accuracy
  (**15**), the chance to hit, hit or miss, and for a hit the damage before armour (`MonsterShot`) and the life lost.
  At least one of the two rocks hits, and every hit's damage is **2.6 to 4.1**.
- **AC7** Speed: 8 Cannibals (4 male, 4 female, normal, level 2) placed on open sand 150 to 450 px from the Marauder
  chase, throw and swing for 300 updates, his life refilled each update. `notes.txt` logs the rocks thrown in all
  (**at least 1**), the average frame time (**under 16.7 ms**) and the slowest frame (**at most 50 ms**).

# Capture scenarios (add them in `test/scenarios/Spec146CannibalRockThrow.java` and register them in `ScenarioRegistry`)
- `cannibal_throw_stats` (new): wait for The Twilight Strand. Build (not place) a normal level 2 male, female and
  Fire-eater, log AC1's constants and sheet checks and AC2's hits and 200 rolls per sex. Shoot
  `cannibal_throw_stats.png`. Stop.
- `cannibal_throw` (new): wait for The Twilight Strand. The Marauder stands still, his life refilled each update.
  Place a normal level 2 male Cannibal 450 to 500 px from him on open sand with a clear line (clear of weeds and
  driftwood); log AC3 and AC4 (and the male's AC6 line), shooting `cannibal_throw_male.png` during the throw and
  `cannibal_rock.png` 8 updates after the release (mouse on the Cannibal); remove him. Do the same with a female
  (AC5, her AC6 line; `cannibal_throw_female.png` during her throw). Then place 8 Cannibals for AC7 and log the
  frame times. Stop.

# Allowed differences
- The Cannibals stand on The Twilight Strand at The Coast's level 2; the HUD may read "Monster level: 1".
- The rock is a placeholder stone ball with a shadow (no game model, no impact effect), flying straight at the
  spit's height; it leaves 22 px in front of the feet, not from the hand's exact position.
- The throw distance (70 % of the 520 px notice range), the projectile-speed scale (13 px per update for 1040) and
  8.7 px per unit are the project's rules, **unverified** (reference F6, F7).
- A Cannibal throws at most once each attack rest; in practice once on the way in, then it fights in melee. It
  throws again only if the player gets out of reach (and within 364 px) when its rest is over.
- The throw uses the swing's attack time (1995 ms), not `ScavengerThrow`'s CastTime.
- Spec 144's `cannibal_fight` notes may change where the Cannibals now throw on their way in (Scope 7).
- In AC7 the 8 Cannibals may stand on one band of sand and overlap.
