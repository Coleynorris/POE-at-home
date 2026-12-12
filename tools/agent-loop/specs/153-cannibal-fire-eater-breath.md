---
id: 153-cannibal-fire-eater-breath
title: The Cannibal Fire-eater breathes fire at the player, drawn with the game's own fire-spray particles
todo_item: M06 Cannibals
completes_item: no
reference: 153-cannibal-fire-eater-breath.md
scenarios: fireeater_breath_stats, fireeater_breath
---

# Goal
Eighth slice of M06. Spec 145 made the Cannibal Fire-eater (T:monstervarieties r2992) fight in melee only. This slice
gives him his breath (`GTCannibalFlameBreathe` with `MonsterFlameRedCannibal`, reference F1-F4): once the player is
within 130 px and the breath's 2 s cooldown is over, he stops, plays his `breath` sheet (spec 143) and spits three
volleys of four flames at him, a fire spell that cannot be evaded. The flames are drawn with the game's own particles
(the fire spray's `firespray.ao`, reference F7-F8), not a placeholder, and are compared with real footage of the breath
(reference V1, V2). Between breaths he swings as before.
Backlog lines this slice answers (the breath part only; the torch flame stays open): spec 145 claude-code "No fire
breath, fire spray or torch flame (later M06 slices)", spec 145 claude-data "No fire breath (GTCannibalFlameBreathe),
no fire spray (MonsterFlameRedCannibal) and no torch flame: out of scope, later M06 slice", spec 145 claude-look "Later
slice: add the torch's flame and glow and the fire breath, as the spec already says".

# Scope
1. **When he breathes** (`src/Exile/actors/Cannibal.java`, FIRE_EATER only). In his fight, when his target is the
   player (not a totem), the distance is at most the **breath distance** (130.0 px), the line from his feet to the
   player's is clear (`PathFinder.isClear`), no swing of his is going on and his **breath cooldown** is over (120
   updates since his last breath started; over at the start), he faces the player and starts a breath: he stands still
   on `poe/cannibal/cannibal_fireeater_breath` (looping, 20 updates per loop) for **3 casts of 20 updates** (60
   updates), then goes back to his fight. The breath does not start or reset his attack rest; a swing does not start
   during a breath. In every other case he does what he does now (`Monster.fight`). MALE and FEMALE keep their rock
   throw and the fire-throwers their melee exactly as now. A new `Variety` method (e.g. `breathes()`) is true for
   FIRE_EATER only, and its `allSheets()` now includes the breath sheet (spec 146's sheet unit test then checks it).
2. **The numbers** (reference "Worked out"), named constants with a comment giving the source row:
   breath distance = 520 × (1 − 0.75) = **130.0** px (r2391 `spell_maximum_action_distance_+%` −75, the notice-range
   rule of spec 146); flame range = 1.2 × 130 = **156.0** px; flame speed = T:projectiles r53 ProjectileSpeed 750 × 13 /
   1040 = **9.375** px per update; cast = r10566 CastTime 330 ms → **20** updates; volleys per breath = 1 + r10548
   `skill_repeat_count` 2 = **3**; flames per volley = 1 + r2391 `number_of_additional_projectiles` 3 = **4**, at
   **−10°, −3.33°, +3.33°, +10°** from the aim; release on update **2** of each cast (the `channel` clip's contact
   33 / 333 of 20 updates); cooldown = r59053 Cooldown 2000 ms → **120** updates; mouth height **95** px.
3. **The flames.** At each release a volley of 4 flames leaves 22 px in front of his feet, aimed at the player's feet
   at that moment, each flying straight along the ground at 9.375 px per update for at most 156 px, drawn 95 px above
   its ground point. They are monster shots (`SkillEffects.addMonsterShotNow` or a variant of it): stopped by terrain,
   hitting the player within 34 px. A volley hits the player **at most once** (its first flame to reach him; the
   others fly on through him). The breath is a **spell**: no accuracy roll (a hit always lands when a flame reaches
   him), so the monster-shot path gets a way to skip `rollsToHit` for it. A hit is his breath hit (Scope 4) through the
   player's resistances (`Player.takeHit`) and shows its number as the rock's does. `SkillEffects` returns, for
   scenarios, each breath hit: shooter, damage before defences (fire), life lost, and whether the accuracy was rolled.
4. **The hit.** A public method of `Cannibal` (e.g. `rollBreathHit()`) returns one hit: fire only (physical 0), rolled
   uniformly between the level's minimum and maximum of reference F6 (level 2: 2 and 4) × DamageMultiplier 1.20 × the
   rarity's damage factor, kept to a tenth once (`MonsterStats.roundHit`). The level's minimum and maximum come from
   F6's formula with named constants (3.885209, 0.360246, 1.4, 0.037, 0.3, 0.6; rows T:gameconstants r11, r12,
   T:grantedeffectstatsets r2391, T:grantedeffectstatsetsperlevel r22186). A check in `test/unit/UnitTests.java`: for
   a normal level 2 Fire-eater, 100 breath hits are all fire, within 2.4-4.8; and F6's formula gives 2 / 4 at level 3.
5. **The look, from the game's files.** Run `export_particles.py --skill fire_spray --note "T:projectiles r53
   TotemFireSpray (planner's choice, reference F7)" metadata/effects/spells/totems/spells/firespray.ao
   resources/poe/skills/fire_spray/fire_spray_particles.txt` (it writes the textures next to it). A new class in
   `Exile.effects` (e.g. `FireSprayArt extends ParticleArt`, as `BurningArrowArt`) plays the emitters of animation
   `firespray_shoot` on each flame while it flies, at the flame's screen point (95 px up), turned to its direction, at
   `ParticlePlayer.PX_PER_WORLD_UNIT`, with the material gains and the scene light as `FireballArt` does; the
   distortion emitter is not drawn. When the flame ends, its particles finish their lives where they are. Every number
   of the particles comes from the file. `SkillEffects` and `Monster` grow by at most about 60 lines each
   (`docs/STRUCTURE.md`).
6. **What a scenario reads**: `Cannibal` returns how many breaths it has started (e.g. `getBreathsMade()`) and whether
   it is breathing; the flames in the air (ground point, direction, screen point, volley), the releases (update, aim)
   and the breath hits; the fire-spray art returns its emitters drawn / not drawn, the textures loaded, and the live
   particles of each flame and in all.
7. **Old scenarios.** Spec 145's `fireeater_fight` now sees a breath before the first swing. It must still run to its
   end without an exception; its notes may change where a breath comes in and it may be adapted (e.g. to measure the
   swings after the breath), never with a switch that turns the breath off. `cannibal_throw`, `cannibal_throw_stats`,
   `firethrower_fight` and `cannibal_fight` do not change.
8. **Scenarios** go in `test/scenarios/Spec153CannibalFireEaterBreath.java`, registered as the others, reusing spec
   134's / 145's / 146's helpers (`MonsterFight`, `logLevelTwo`, `logHits`, ...) by calling them, and copying no
   measuring code.

# Out of scope
- The torch's flame and glow (BACKLOG 143 / 145 / 147 / 150 / 151 claude-look lines), the fire-throwers'
  `ScavengerThrowFire` and `ScavengerThrowFireGround` (spec 152, blocked): later M06 slices.
- The fire spray's own `skill_repeat_count` applied a second time, igniting the player, the breath against totems,
  added elemental damage from his modifiers on the breath, magic and rare cast speed, the real mouth bone's position,
  the Ledge's `CannibalMaleChampionLedge`, packs.
- The `.ais` AI file's own rules (not extracted): the breath distance and the alternation are the project's (Scope 1-2).

# Acceptance criteria
- **AC1** Constants and sheets: `fireeater_breath_stats` logs, for a normal level 2 Fire-eater: breath distance
  **130.0** and flame range **156.0** (±0.1), flame speed **9.375** (±0.001) px per update, updates per cast **20**,
  volleys **3**, flames per volley **4** with offsets **−10.0, −3.33, 3.33, 10.0** degrees (±0.05), release update
  **2**, cooldown **120** updates, mouth height **95**; the breath sheet's name `cannibal_fireeater_breath`, frame count
  **10**, updates per frame **2**, looping **true**; `breathes()` **true**; and every sheet of `allSheets()` with
  `.properties` and `.png` found (**6**, all **true**). For a plain male, a plain female and both fire-throwers it logs
  `breathes()` **false** and their sheet counts unchanged (male and female **6**, fire-throwers **5**).
- **AC2** Hits at level 2: `notes.txt` logs E(2) **6.164** (±0.001), the minimum **2** and maximum **4**, E(3) with
  minimum **2** and maximum **4** (the row's BaseResolvedValues [2, 4]), the hit range **2.4-4.8**, and 200 rolled
  `rollBreathHit()`s of a normal level 2 Fire-eater: physical **0** in every roll, fire smallest **at least 2.35**,
  largest **at most 4.85**, mean **3.35 to 3.85**. The unit test of Scope 4 passes (the loop's unit-test run).
- **AC3** The art: `notes.txt` logs the header counts of `resources/poe/skills/fire_spray/fire_spray_particles.txt`
  (emitters **11**, trails **0**, distortion **1**, textures found **11**), its `from` line (`firespray.ao`), the
  fire-spray art's emitters drawn **10** and not drawn **1** (the distortion, with its reason), the textures of the 10
  drawn emitters all loaded (**10 of 10**, none missing), and the most live particles one flame had during the AC4 breath (**1 to 165**).
- **AC4** The breath: in `fireeater_breath`, one normal level 2 Fire-eater starts 450 to 500 px from the standing
  Marauder (his life refilled each update) on open sand with a clear line (`PathFinder.isClear` logged true) and walks
  in. `notes.txt` logs: the distance at the breath's start (**121 to 130.1**); the sheet shown during it
  (`cannibal_fireeater_breath`) and that he did not move (feet moved **at most 0.5** px over the breath); the updates
  of the three releases after the breath's start (**1-4, 21-24, 41-44**); per volley 4 flames, each one's direction
  minus the aim (within ±0.1° of Scope 2's offsets); one flame's distance along the ground per update over its first 5
  updates (**9.3 to 9.45** each); the breath's length (**58 to 62** updates).
- **AC5** The hits: per volley of the AC4 breath `notes.txt` logs whether it hit the Marauder, the update of the hit
  after its release (**5 to 12**), that no accuracy was rolled (**false**), the fire damage before defences (**2.4 to
  4.8**, physical **0**), the Marauder's fire resistance and the life lost, which is fire × (1 − resistance / 100)
  ± 0.05. The breath hits him **3** times (one per volley, never two from one volley).
- **AC6** Breath and swing: after the AC4 breath, `notes.txt` logs his first swing: on `cannibal_fireeater_attack`, at
  a distance **at most 104.5**, **60 to 70** updates after the breath's start, its rolled hit within spec 145's
  **5.3 to 8.0**; then his second breath: **140 to 156** updates after the first one's start, at a distance at most 130,
  on the breath sheet; then his next swing, on the attack sheet, after that breath ended. `getBreathsMade()` is **1**
  at the first swing and **2** at the next.
- **AC7** Pictures: `fireeater_breath.png`, 6 updates after the second volley's release of the AC4 breath, with the
  mouse on him, shows the Fire-eater on his breath sheet facing the Marauder and orange-yellow flames with bright
  white-yellow cores and sparks between his head and the Marauder (compare with V1); `notes.txt` logs the camera's
  zoom and the screen points of the flames in the air in that update, each between his feet's and the Marauder's x
  (±40 px) and 95 world px × the logged zoom (±15) screen px above its ground point's screen y (at The Twilight
  Strand's zoom 1.200: **99 to 129** px). `fireeater_breath_hit.png`, on the update of the first hit, shows the flames
  on the Marauder and the damage number over him; the plate at the top reads **"Cannibal Fire-eater"**.
- **AC8** Speed: 2 Fire-eaters (normal, level 2) placed on open sand 150 to 450 px from the Marauder chase, breathe and
  swing for 300 updates, his life refilled each update. `notes.txt` logs the breaths started (**at least 2**), the
  breath hits (**at least 3**), the most live fire-spray particles at once (**at most 4000**), the average frame time
  (**under 16.7 ms**) and the slowest frame (**at most 50 ms**).

# Capture scenarios (add them in `test/scenarios/Spec153CannibalFireEaterBreath.java` and register them in `ScenarioRegistry`)
- `fireeater_breath_stats` (new): wait for The Twilight Strand. Build (not place) a normal level 2 Fire-eater, a plain
  male, a plain female and a fire-thrower of each sex; log AC1, AC2 and AC3's file and art lines. Shoot
  `fireeater_breath_stats.png`. Stop.
- `fireeater_breath` (new): wait for The Twilight Strand. The Marauder stands still, his life refilled each update.
  Place a normal level 2 Fire-eater 450 to 500 px from him on open sand with a clear line (clear of weeds and
  driftwood); log AC4, AC5 and AC6 and AC3's live-particle line, shooting `fireeater_breath.png` and
  `fireeater_breath_hit.png` (AC7) during the first breath; after his swing following the second breath, remove him.
  Then place the 2 Fire-eaters of AC8 and log it. Stop.

# Allowed differences
- The Fire-eater stands on The Twilight Strand at The Coast's level 2; the HUD may read "Monster level: 1".
- Fewer and smaller flames than in V1 / V2: those are a player's buffed spectres (reference "Pictures").
- The breath distance (130 px, the notice-range rule), the 20° fan, the 95 px mouth height, one hit per volley, the
  projectile link to `TotemFireSpray`, F6's damage formula, and DamageMultiplier applied to the spell are the
  project's decisions, **unverified** (reference F6, F7, F12); 8.7 px per unit and the projectile-speed scale too.
- The flames fly level at 95 px from the start (no rise from the mouth bone); the breath sheet's head may sit a little
  off the flames' start in some facings.
- The torch stays an unlit stick (Out of scope); the breath clip is the looping `channel` sheet of spec 143.
- He alternates breath and swing as Scope 1 sets out; in AC8 the 2 Fire-eaters may stand on one band of sand and
  overlap.
- Spec 145's `fireeater_fight` notes may change where the breath comes in (Scope 7).

## Spec changes
- 2026-12-12: AC7: flames "80 to 110 px above its ground point's screen y" -> "95 world px × the logged camera zoom (±15) screen px above it (99 to 129 at zoom 1.200)", with the zoom now logged. Why: AC1, Scope 2/3 and reference F12 fix the mouth height at 95 world px and the zone's camera zoom is 1.200, so the flames sit 95 × 1.2 = 114 screen px up, outside 80-110; the band now follows the 95 px height, keeping the old ±15 px room.
