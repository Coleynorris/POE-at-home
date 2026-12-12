# Reference: the Cannibals' thrown rock (`ScavengerThrow`)

Each fact is **verified** or **unverified**. Verified means it comes from a game data table or file, looked up with
`lookup.py` or read by the planner on 2026-12-11, or from the project's own files. Game data wins over the wiki
(`tools/agent-loop/GAME_DATA.md`). This slice is about behaviour and numbers; the rock's look is a placeholder.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monstervarieties r2964 `CannibalMale` and r2924 `CannibalFemale`: GrantedEffectsKeys `MeleeAtAnimationSpeed`, **`ScavengerThrow`**, `EASCannibalTaunt`; AttackSpeed 1995; MaximumAttackDistance 12 (male) / 6 (female); MinimumAttackDistance 4; MovementSpeed 38. The "ThrowFire" kinds r2967 / r2931 have `ScavengerThrowFire` + `ScavengerThrowFireGround` instead. The Fire-eater r2992 has `MeleeAtAnimationSpeed`, `MonsterFlameRedCannibal`, `GTCannibalFlameBreathe`: no `ScavengerThrow` | verified | `lookup.py monstervarieties "Id=Cannibal/Cannibal(Male\|Female)(ThrowFire)?$" --cols Id,Name,GrantedEffectsKeys,MaximumAttackDistance,MinimumAttackDistance,AttackSpeed,...`; `lookup.py monstervarieties "Id=Cannibal/CannibalMaleChampion$" --cols Id,GrantedEffectsKeys` |
| F2 | T:grantedeffects r803 `ScavengerThrow`: ActiveSkill `monster_projectile_weapon`, CastTime 1500, StatSet1 `ScavengerThrow`. T:activeskills r112 `monster_projectile_weapon`: types `Attack`, `RangedAttack`, `Projectile`, `ProjectilesFromUser`; targets ground or enemy. T:grantedeffectsperlevel r7203: level 1, Cooldown **0** | verified | `lookup.py grantedeffects "Id=Scavenger"`; `lookup.py activeskills Id==monster_projectile_weapon`; `lookup.py grantedeffectsperlevel GrantedEffect==ScavengerThrow` |
| F3 | T:grantedeffectstatsets r810 `ScavengerThrow`: implicit `base_is_projectile`, `projectile_uses_contact_position`, `use_scaled_contact_offset`; constant `physical_damage_+%` **−40**, `spell_maximum_action_distance_+%` **−30**, `base_projectile_speed_+%` **+50** | verified | `lookup.py grantedeffectstatsets Id==ScavengerThrow` |
| F4 | The `throw` clip: `MaleCannibal.act` / `FemaleCannibal.act` `Throw = "throw"`. Male `rig.amd`: `throw` 1166 ms, `contact` at **433**; female `rig.amd`: `throw` 1166 ms, `contact` at **466** (both also have a `torch_fire` event at the same time, used by the torch kinds) | verified | `C:\Projects\poe-extract\out\m05_cannibal\metadata\monsters\cannibal\malecannibal.act`, `femalecannibal.act`; `...\json\art\models\monsters\cannibals\male\rig.amd.json` and `...\female\rig.amd.json` (grep `"throw"`) |
| F5 | The project's throw sheets (specs 141, 142): `cannibal_male_throw` and `cannibal_female_throw`, 12 frames × 6 updates = **72 updates**, not looping | verified | `resources/poe/cannibal/cannibal_{male,female}_throw.properties` |
| F6 | The rock: T:projectiles r13 `Metadata/Projectiles/Scavenger`, AOFiles `Metadata/Effects/Spells/monsters_effects/scavenger_rock/rig.ao`, loop `rock_travel`, impact `rock_explode`, ProjectileSpeed **1000**, CollisionRadius 2. (r39 `ScavengerFire`, `scav_driftwoodthrow`, is the ThrowFire kinds'.) `ScavengerThrow` names no projectile row: the link r803 → r13 is by the name **(unverified)** | verified (row); link unverified | `lookup.py projectiles "Id=(?i)(scaveng\|cannibal)"` |
| F7 | The project's projectile scale: `SkillEffects.PROJECTILE_SPEED` = 13 px per update is the Fireball's, whose row T:projectiles r0 `Metadata/Projectiles/Fireball` has ProjectileSpeed **1040**. So 1 ProjectileSpeed point = 13 / 1040 = 0.0125 px per update (**unverified** scale, as spec 100's arrow notes) | verified (row and code); scale unverified | `lookup.py projectiles "Id=^Metadata/Projectiles/(Fireball\|Scavenger)$"`; `src/Exile/effects/SkillEffects.java` line 53 |
| F8 | No table gives a monster's base "maximum action distance", so the −30 % of F3 has nothing to apply to. **Decision (planner, 2026-12-11, unverified):** the base is the `Monster`'s notice range, 520 px (`Monster.java` line 50); the throw distance is 70 % of it | decision | `lookup.py gameconstants "Id=(?i)(distance\|range\|projectile)"` found only `PassiveTreeJewelDistanceMultiplier` |
| F9 | How the project fires a monster's projectile: `SandSpitter.landBlow` keeps the shot, `releaseShots` puts it in with `SkillEffects.addProjectileNow(x, y, angle, shooter, speed, range)`; on reaching the player (within `PROJECTILE_HIT` 34 px) `hitPlayerWith` rolls `shooter.rollsToHit(player)`, then `shooter.rollHit()`, and records a `MonsterShot`. The spit flies `SHOT_RANGE_SHARE` 1.2 × its attack distance | verified (code) | `src/Exile/actors/SandSpitter.java`; `src/Exile/effects/SkillEffects.java` lines 55, 757-760, 1112-1164 |
| F10 | Level 2 (T:defaultmonsterstats r1): Damage **5.56**, Accuracy **15**; the Cannibals' DamageSpread 20 %, Accuracy 100 % (reference 144 F2, F7). The Marauder: `Player.BASE_EVASION` 15 + `EVASION_PER_LEVEL` 3 | verified | `lookup.py defaultmonsterstats DisplayLevel==2 --cols DisplayLevel,Damage,Accuracy` → r1; reference 144; `src/Exile/actors/Player.java` lines 57-58 |
| F11 | Chance to hit = clamp(1.25 × accuracy / (accuracy + (evasion / 5)^0.9), 5 %, 100 %) (TODO R2, W:Accuracy) | verified (wiki rule, already in `Defences`) | TODO.md R2 |

## Pictures
No real picture of a Cannibal throwing was found this session. `video-frames.py frames flkf3ziI3A8 98 112 0.5`
(the "Mercy Mission & Cannibals" video spec 141 used) failed to download (the script exited with an error, as the
spec 145 planner's tries did), and `video-frames.py search "path of exile act 1 the coast cannibals throw"` returned
nothing about PoE. The frames already saved, `tools/agent-loop/runs/.web-cache/video/flkf3ziI3A8/96-124-2/f004.jpg`
(t = 102 s) and `f006.jpg` (t = 106 s), opened this session, show Cannibals on The Coast's sand (in f006 the plate
"Cannibal" / "Resists Chaos" and a Cannibal walking at ≈ (700, 150)) but no rock in the air: 2 s between frames is
too far apart for a throw. So the throw's and the rock's look are out of scope ("no reference found"); the slice is
checked by its logged numbers.

In the captures: the male (and the female) on the throw sheet, then a grey-brown stone with its shadow between the
Cannibal and the Marauder.

## Worked out (the criteria's numbers)
- **Throw distance** (AC1, AC3, AC5): 520 × (1 − 0.30) = **364.0 px** (= 41.8 units at 8.7 px).
- **Rock speed** (AC1, AC3): 1000 × 1.50 × 13 / 1040 = **18.75 px per update** (1125 px a second). Limits 18.0-19.5
  are about ±4 %.
- **Rock range** (AC1): 1.2 × 364 = **436.8 px**, more than the 364 px it ever has to fly.
- **Release moments** (AC1): male 433 / 1166 = 0.3714 → **0.371**; female 466 / 1166 = 0.3997 → **0.400**. On the
  72-update sheet at rate 1 the release comes on the first update whose progress reaches it: male 0.3714 × 72 =
  26.7 → update **27** (limits 24-31); female 0.3997 × 72 = 28.8 → update **29** (limits 26-33). Same counting as
  spec 145 (its blow on update 49 of 84).
- **Distance at the throw's start** (AC3, AC5): the Cannibal walks in at 7 × 38 / 37 = 7.19 px per update (reference
  144), so the first update at or under 364 px finds it between 364 − 7.19 = 356.8 and 364; limits **350-364**.
  Starting 450-500 px away it notices the Marauder at once (520 px).
- **Rock's flight** (AC3, AC5): it leaves 22 px in front of the feet, so 335-342 px from the Marauder, and hits
  within 34 px of his feet: (335 − 34) / 18.75 = 16.0 to (342 − 34) / 18.75 = 16.4 updates, so update **16-17**;
  limits 14-20.
- **Throw start to first melee swing** (AC4, AC5): the throw starts the 120-update rest (1995 ms × 60 / 1000 = 119.7
  → 120). Male: 72 updates of throw + (364 − 104.4) / 7.19 = 36.1 updates of walking = 108 < 120, so the swing waits
  for the rest: update **120** (121 with the tick order, as spec 145's 120/121). Female: 72 + (364 − 52.2) / 7.19 =
  72 + 43.4 = 115.4 < 120, the same **120/121**. Limits 118-127.
- **Swings after** (AC4): one every 120 or 121 updates, so in the 260 updates after the first swing exactly **2**
  (at +120/121 and +240/242); a third would need 360.
- **Rock hit** (AC2): 5.56 × 0.60 = 3.336 → **3.34**; ± 20 % = 2.669-4.003 → **2.67-4.00**. Rolls kept to a tenth fall
  in 2.7-4.0; limits 2.6 and 4.1 leave a tenth. Mean of 200: width 1.334, one roll's spread 1.334 / √12 = 0.385, the
  mean's 0.385 / √200 = 0.027; 3.20-3.47 is about ±5 of those around 3.34. A melee roll (4.4-6.7, spec 144) cannot
  fall in 2.6-4.1, so AC6 tells the rock's hit from a melee one.
- **Chance to hit** (AC6): a level 1 Marauder with no evasion gear has 15 + 3 = 18 evasion: 1.25 × 15 / (15 +
  (18 / 5)^0.9) = 18.75 / (15 + 3.17) = 1.03 → **100 %**. It stays 100 % up to about 21.7 evasion, and is still about
  82 % at 50, so at least one of two rocks hits.
- **Frame time** (AC7): spec 144 had 8 fighting Cannibals under 16.7 ms; up to 8 placeholder stones (two ovals each)
  add nothing measurable.

## Search queries used
- `video-frames.py search "path of exile act 1 the coast cannibals throw"` (nothing about PoE).
- `video-frames.py frames flkf3ziI3A8 98 112 0.5` (download failed).
