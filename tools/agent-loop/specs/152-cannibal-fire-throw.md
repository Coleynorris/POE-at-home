---
id: 152-cannibal-fire-throw
title: The fire-throwing Cannibals lob burning wood that bursts into fire where the player stood
todo_item: M06 Cannibals
completes_item: no
reference: 152-cannibal-fire-throw.md
scenarios: fire_throw_stats, fire_throw
---

# Goal
Seventh slice of M06. Spec 151 made the fire-throwing male and female Cannibals (T:monstervarieties r2967, r2931)
fight in melee only. This slice gives them their own ranged attack, `ScavengerThrowFire` (T:grantedeffects r2278,
`monster_mortar_attack`): walking in, while the player is out of melee reach, they stop, play their `throw` sheet
(specs 147, 150) and lob a piece of burning wood. It flies in an arc over anything in the way to the spot where the
player stood at the release, and bursts there: an area attack, the Cannibal's own melee hit with 75 % of it turned to
fire, rolled against the player's evasion if he is still within its radius. Then they walk in and fight in melee as
before. The burning ground it leaves (`ScavengerThrowFireGround`) is the next slice.
Backlog lines this slice answers (the lob part only): spec 151 claude-code "The fire-throwers only swing: no
ScavengerThrowFire lob, no burning ground, no flame on the torch (next M06 slices)" and spec 151 claude-data "No
thrown burning driftwood, burning ground or torch flame". The burning ground and the torch flame stay open.

# Scope
1. **When a fire-thrower throws** (`src/Exile/actors/Cannibal.java`, FIRE_THROWER_MALE and FIRE_THROWER_FEMALE only).
   In its fight, when its target is the player (not a totem), the distance is at least the **minimum range**
   (130.5 px) and at most the **throw distance** (609 px), the line from its feet to his is clear
   (`PathFinder.isClear`, as the rock) and its attack rest is over, it faces him and starts a throw: the ATTACK state
   on `poe/cannibal/cannibal_firethrower_<male|female>_throw` (switched per attack as spec 146 does for the rock; the
   melee swing keeps `..._attack`). The throw starts the same attack rest as a swing (1995 ms, 120 updates for a
   normal one) and plays at `attackAnimationRate()`. In every other case it does what it does now (`Monster.fight`).
   MALE and FEMALE keep their rock throw exactly as spec 146 made it; the Fire-eater still never throws.
   `throwsRocks()` stays false for the fire-throwers; a new `Variety` method (e.g. `throwsFire()`) is true for them
   only, and `allSheets()` now includes their `throw` sheet (spec 146's sheet unit test then checks it).
2. **The numbers** (reference "Worked out"), named constants in `Cannibal` (or the new class of Scope 3) with a
   comment giving the source row:
   - throw distance = r2287 `main_hand_base_maximum_attack_distance` 70 units × 8.7 = **609.0 px**;
   - minimum range = r2287 `projectile_minimum_range` 15 units × 8.7 = **130.5 px**;
   - speed along the ground = T:projectiles r568 ProjectileSpeed 500 × 13 / 1040 = **6.25 px per update**;
   - impact radius = **87.0 px** (10 units; the planner's decision, reference F9, unverified);
   - release moment = the `throw_torch` clip's contact over its length: male 566 / 1166 = **0.485**, female 599 / 1166
     = **0.514** (reference F5);
   - fire share = r2287 `skill_physical_damage_%_to_convert_to_fire` **0.75**;
   - lob: leaves at 55 px (the shots' `FLIGHT_HEIGHT`), lands at 0, arc **120 px** (reference F10).
3. **The burning wood** is a new family of effects in its own class in `Exile.effects` (e.g. `FireMortars`), owned by
   `SkillEffects`, which calls its update and draw (`docs/STRUCTURE.md`: `SkillEffects` and `Monster` grow by at most
   about 60 lines). At the release moment it leaves 22 px in front of the Cannibal's feet toward the player and goes
   to the spot where his feet are then (`UseTargetLocation`: it does not follow him), moving 6.25 px per update along
   the ground and landing on the update its distance left is 6.25 px or less, exactly on that spot. Terrain does not
   stop it. On landing: a placeholder fire burst (`SkillEffects.addBurst`) of the impact radius at the spot; if the
   player is alive and his feet are within 87 px of the spot, the Cannibal's accuracy is rolled against his evasion
   (`rollsToHit`, as the rock); a miss does nothing; a hit is the Cannibal's fire-throw hit (Scope 4) through the
   player's armour, resistances and stun (`Player.takeHit`) and shows its number as the rock's does. Totems are not
   hit. The class returns, for scenarios, each landing: thrower, landing point, the player's distance from it, hit or
   miss, the damage before defences (physical and fire) and the life lost (no `last…` field elsewhere).
4. **The hit.** A public method of `Cannibal` (e.g. `rollFireThrowHit()`) returns one hit: the melee roll in the
   table's range × the rarity's damage factor, kept to a tenth once (`MonsterStats.roundHit`); then 25 % of it is
   physical and 75 % fire (not rounded again); the elemental damage its modifiers add is added on the physical part as
   `rollThrowHit` does. A check in `test/unit/UnitTests.java` that a fire-throw hit's fire part is 0.75 of its total
   (and its physical 0.25) for a normal level 2 fire-thrower.
5. **Its look** (placeholder, no game art): a short dark-brown stick (about 26 × 6 px) with an orange-yellow flame (a
   glow about 18 px across) at one end, drawn over the creatures at its lift above its ground point, with the spit's
   shadow on the ground under it. Its lift at a share t of the flight is 55 × (1 − t) + 480 × t × (1 − t) px.
6. **What a scenario reads**: `Cannibal` returns how many fire throws it has made (e.g. `getFireThrowsMade()`) and
   whether its current or last attack is a throw (`isThrowing()`); the class of Scope 3 returns the wood in the air
   (ground point, lift, screen point) and the landings.
7. **Old scenarios.** Spec 151's `firethrower_fight` places fire-throwers 450-500 px away, so they now throw on their
   way in. It must still run to its end without an exception; its notes may change where a throw comes in and it may
   be adapted (e.g. to measure the walk after the throw), never with a switch that turns the throw off.
   `cannibal_throw` and `cannibal_throw_stats` (spec 146) and `fireeater_fight` (spec 145) do not change.
8. **Scenarios** go in `test/scenarios/Spec152CannibalFireThrow.java`, registered as the others, reusing spec 134's /
   146's / 151's helpers by calling them, and copying no measuring code.

# Out of scope
- `ScavengerThrowFireGround` (the burning ground: 673 fire damage per minute at gem level 1, 4 s, reference F3), the
  torch's flame and glow (BACKLOG 143 / 147 / 150 / 151 claude-look lines): the next M06 slices.
- The real driftwood model and its effect (`scav_driftwoodthrow/driftwood_mortar.ao`), and comparing the throw's, the
  wood's or the burst's look with the real game: **no reference found** (reference "Pictures").
- `ScavengerThrowFire`'s CastTime 1000 ms (the throw uses the attack time, 1995 ms, as the rock).
- Igniting the player, hitting totems, the taunt, `MeleeAtAnimationSpeed2`, the walk stance's slow-down, packs.

# Acceptance criteria
- **AC1** Constants and sheets: `fire_throw_stats` logs, for a normal level 2 fire-thrower of each sex: throw distance
  **609.0**, minimum range **130.5**, impact radius **87.0** (each ±0.1), speed **6.25** (±0.01) px per update, arc
  **120**, fire share **0.75**, release moment male **0.485** / female **0.514** (±0.001), `throwsFire()` **true** and
  `throwsRocks()` **false**, the throw sheet's name (`cannibal_firethrower_male_throw` / `..._female_throw`), frame
  count **12** and length **72** updates, and every sheet in `allSheets()` with `.properties` and `.png` found (6
  each, all **true**). For a plain male, a plain female and a Fire-eater it logs `throwsFire()` **false**; the plain
  male's rock constants (throw distance 364.0, rock speed 18.75) unchanged.
- **AC2** Hits at level 2: per sex `notes.txt` logs the base hit **5.56** and range **4.45-6.67** (±0.02), and 200
  rolled `rollFireThrowHit()`s: total smallest **at least 4.3**, largest **at most 6.8**, mean **5.33 to 5.79**; fire
  share of every roll **0.749 to 0.751** (smallest and largest logged); physical part mean **1.33 to 1.45**. The unit
  test of Scope 4 passes (the loop's unit-test run).
- **AC3** The male's throw: in `fire_throw`, one normal level 2 male fire-thrower starts 300 to 330 px from the
  standing Marauder (his life refilled each update) on open sand with a clear line (`PathFinder.isClear` logged
  true). `notes.txt` logs: the distance at the throw's start (**290 to 330**); the sheet shown
  (`cannibal_firethrower_male_throw`); updates from the throw's start to the release (**32 to 39**); the wood's
  distance along the ground per update over its first 5 updates (**6.2 to 6.3** each); updates from release to
  landing (**42 to 53**); the landing point's distance from the Marauder's feet (**at most 1.0** px) and that the
  Marauder was within the 87 px radius.
- **AC4** The female, the same way (a new placement, 300 to 330 px, clear line logged): distance at start **290 to
  330**; sheet `cannibal_firethrower_female_throw`; release **34 to 41** updates after the start; steps **6.2 to
  6.3**; landing **42 to 53** updates after release, at most 1.0 px from his feet. For each sex, after the landing it
  walks in and its first melee swing is on its own `..._attack` sheet at a distance at most its `attackReach` (male
  104.4, female 52.2), **114 to 127** updates after the throw's start, and `getFireThrowsMade()` is **1** at that
  swing.
- **AC5** The landings' hits: for both landings of AC3 and AC4 `notes.txt` logs the Marauder's evasion, armour and
  fire resistance, the Cannibal's accuracy (**15**), the chance to hit, hit or miss, and for a hit the physical and
  fire damage before defences and the life lost. Every hit's total is **4.3 to 6.8** with fire **0.749 to 0.751** of
  it, and its life lost is between fire × (1 − resistance / 100) − 0.05 and that + physical + 0.05.
- **AC6** In flight: `notes.txt` logs, on the update nearest the middle of the male's flight, the wood's lift (**140 to
  155** world px), its screen point and its shadow's screen point (the shadow below the wood on screen by the lift ×
  the camera's zoom `Camera.ZOOM` 1.2, ±2 screen px: 177 for a 147.5 px lift; the zoom is logged).
  `fire_throw_male.png` shows the male on his throw sheet; `fire_throw_flight.png` (that update) shows the brown stick
  with its orange flame at the logged screen point, high above its shadow between him and the Marauder;
  `fire_throw_land.png` (2 updates after the landing) shows the orange fire burst on the Marauder.
- **AC7** Speed: 8 fire-throwers (4 of each sex, normal, level 2) placed on open sand 150 to 450 px from the Marauder
  chase, throw and swing for 300 updates, his life refilled each update. `notes.txt` logs the fire throws in all
  (**at least 4**), the landings, how many hit (**at least 1**), every hit's fire share (**0.749 to 0.751**), the
  average frame time (**under 16.7 ms**) and the slowest frame (**at most 50 ms**).

# Capture scenarios (add them in `test/scenarios/Spec152CannibalFireThrow.java` and register them in `ScenarioRegistry`)
- `fire_throw_stats` (new): wait for The Twilight Strand. Build (not place) a normal level 2 fire-thrower of each sex,
  a plain male, a plain female and a Fire-eater; log AC1 and AC2. Shoot `fire_throw_stats.png`. Stop.
- `fire_throw` (new): wait for The Twilight Strand. The Marauder stands still, his life refilled each update. Place a
  normal level 2 male fire-thrower 300 to 330 px from him on open sand with a clear line (clear of weeds and
  driftwood); log AC3, AC6 and the male's AC4 and AC5 lines, shooting `fire_throw_male.png` during the throw (mouse on
  him), `fire_throw_flight.png` on the update nearest the middle of the flight and `fire_throw_land.png` 2 updates
  after the landing; let him swing once, then remove him. Do the same with a female (AC4, her AC5 line). Then place
  the 8 fire-throwers of AC7 and log it. Stop.

# Allowed differences
- The fire-throwers stand on The Twilight Strand at The Coast's level 2; the HUD may read "Monster level: 1".
- The wood is a placeholder stick with a flame and a shadow; the landing is the project's placeholder fire burst, not
  the game's driftwood model and explosion; no burning ground stays (next slice). It leaves 22 px in front of the feet.
- Impact radius 87 px (10 units), the 120 px arc, the 55 px launch height, the projectile-speed scale (13 px per
  update for 1040) and 8.7 px per unit are the project's choices, **unverified** (reference F8-F10).
- The throw uses the attack time (1995 ms), not the skill's CastTime 1000 ms.
- A fire-thrower throws whenever its rest is over and the player is 130.5-609 px away with a clear line; in practice
  once on the way in, then it fights in melee, and again only if the player gets out of reach.
- Spec 151's `firethrower_fight` notes may change where the fire-throwers now throw (Scope 7).
- In AC7 the 8 fire-throwers may stand on one band of sand and overlap.

## Spec changes
- 2026-12-12: AC6: "the wood's lift (140 to 155 px) ... the shadow below the wood by the lift, ±2 px" -> "the wood's lift (140 to 155 world px) ... the shadow below the wood on screen by the lift × `Camera.ZOOM` 1.2, ±2 screen px (177 for a 147.5 px lift; the zoom is logged)". Why: the lift is in world px while the two points are screen points, and the camera draws the world 1.2 times larger (`src/Engine/Camera.java` l.15), so a correct build's screen gap is 1.2 × the lift, never the lift itself.
