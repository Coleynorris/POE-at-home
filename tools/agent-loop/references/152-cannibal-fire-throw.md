# Reference: the fire-throwing Cannibals' lobbed burning wood (`ScavengerThrowFire`)

Each fact is **verified** (game data on this PC, looked up with `lookup.py` by the planner on 2026-12-12, or the
project's own files) or **unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`). This slice is
about the throw's numbers and behaviour; its look is a placeholder (no real picture, "Pictures" below).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:grantedeffects r2278 `ScavengerThrowFire`: ActiveSkill **`monster_mortar_attack`**, CastTime 1000, StatSet1 `ScavengerThrowFire`. r2279 `ScavengerThrowFireGround`: ActiveSkill `monster_cast_ground_effect` (the burning ground: next slice). r803 `ScavengerThrow` (the plain kinds' rock, spec 146): `monster_projectile_weapon`, CastTime 1500 | verified | `lookup.py grantedeffects "Id=^ScavengerThrow"` |
| F2 | T:grantedeffectstatsets r2287 `ScavengerThrowFire`: implicit `is_area_damage`, `base_is_projectile`, `projectile_uses_contact_position`, `triggered_skill_use_animation_event`, `use_scaled_contact_offset`; constant `skill_physical_damage_%_to_convert_to_fire` **75**, `projectile_minimum_range` **15**, `main_hand_base_maximum_attack_distance` **70**. No damage modifier (the rock's r810 has `physical_damage_+%` −40; this one has none), so the hit is the monster's melee hit, 75 % of it turned to fire | verified | `lookup.py grantedeffectstatsets "Id=^ScavengerThrow"` |
| F3 | T:grantedeffectstatsetsperlevel r20744 (`ScavengerThrowFire`, gem level 1): no values. r20745 (`ScavengerThrowFireGround`, level 1): `base_fire_damage_to_deal_per_minute` 673, `base_skill_effect_duration` 4000, `active_skill_area_of_effect_radius_+%_final` −50 (for the next slice) | verified | `lookup.py grantedeffectstatsetsperlevel "StatSet=^(ScavengerThrowFire\|ScavengerThrowFireGround\|ScavengerThrow)$"` |
| F4 | T:projectiles r568 `Metadata/Projectiles/ScavengerFireMortar`: AOFiles `.../scav_driftwoodthrow/driftwood_mortar.ao`, loop `projectile`, no impact animation, **ProjectileSpeed 500**, **UseTargetLocation true**. (r39 `ScavengerFire`, `scav_driftwoodthrow`, ProjectileSpeed 1000, also UseTargetLocation; r13 `Scavenger` is the rock.) The skill names no projectile row: r2278 → r568 is by the name and the "mortar" ActiveSkill **(unverified)** | verified (rows); link unverified | `lookup.py projectiles "Id=(?i)scaveng"` |
| F5 | The throw clip `throw_torch` (torch stance `stance3`, `Throw = "throw_torch"`): male `rig.amd` **1166 ms**, `contact` and `torch_fire` at **566**; female `rig.amd` **1166 ms**, `contact` and `torch_fire` at **599** | verified | `out\m05_cannibal\json\art\models\monsters\cannibals\{male,female}\rig.amd.json` (searched `"throw_torch"`); male also reference 147 F2 |
| F6 | The project's throw sheets (specs 147, 150): `resources/poe/cannibal/cannibal_firethrower_male_throw` and `..._female_throw`, **12 frames × 6 updates = 72 updates**, `looping=false` | verified | the two `.properties` files |
| F7 | The fire-throwers (spec 151): T:monstervarieties r2967 / r2931, `GrantedEffectsKeys` `MeleeAtAnimationSpeed`, `ScavengerThrowFire`, `ScavengerThrowFireGround`, `MeleeAtAnimationSpeed2`, `EASCannibalTaunt`; AttackSpeed 1995, MovementSpeed 38, reach 12 / 6 units; level 2 hit 5.56 ± 20 % (DamageSpread 20), accuracy 15 | verified | `lookup.py monstervarieties "Id=Cannibal/Cannibal(Male\|Female)ThrowFire$" --cols Id,GrantedEffectsKeys,AttackSpeed,MovementSpeed,MaximumAttackDistance,DamageMultiplier`; `lookup.py monstertypes "Id=^Cannibal(Male\|Female)$" --cols Id,DamageSpread,Accuracy` (r1174, r1175); `lookup.py defaultmonsterstats DisplayLevel==2` (r1); reference 151 |
| F8 | The project: 8.7 px per unit (`Player.PIXELS_PER_UNIT`, TODO R1, unverified); projectile speed scale 13 px per update for T:projectiles r0 Fireball's 1040 (`SkillEffects.PROJECTILE_SPEED`, used by spec 146's rock, unverified); monster shots fly at `FLIGHT_HEIGHT` 55 px; `SkillEffects.addBurst(x, y, radius)` is the placeholder fire burst (14 updates); `Monster.fight` walks closer while the attack rest runs; notice range 520 px | verified (code) | `src/Exile/actors/Player.java` l.66; `src/Exile/effects/SkillEffects.java` l.54, 58, 978; `src/Exile/actors/Monster.java` l.50, 355-366 |
| F9 | No table gives the mortar's impact radius (r2287 has no radius stat; the ground's −50 % final applies to a base not in the rows read). **Decision (planner, 2026-12-12, unverified):** 10 units = 87 px, near Molten Strike's 9-unit balls (`MoltenEffects.BALL_RADIUS`) | decision | `lookup.py grantedeffectstatsets "Id=^ScavengerThrow"` (no radius stat) |
| F10 | No table gives the lob's height. **Decision (planner, unverified):** it leaves at the shots' 55 px and lands on the ground, lifted by an arc of 120 px at mid-flight | decision | — |

## Pictures
No real picture of a fire-thrower throwing, or of the burning wood in the air or landing, was found:
- `video-frames.py search "path of exile coast cannibal throws burning wood fire ground act 1"` (this session):
  philosophy talks, audiobooks and a D&D video, nothing of PoE.
- Frames saved by earlier specs and opened again this session: `tools/agent-loop/runs/.web-cache/video/Aa77oOxjd2I/10-36-2/f007.jpg`
  (The Coast's sand, fire on the ground and falling fire streaks, but they are the player's own skills around
  skeletons, not a Cannibal's throw). Reference 151 lists the other Cannibal frames: no torch-carrier can be told apart.

So the look of the throw, the wood and the landing is out of scope ("no reference found"): a placeholder, judged only
against the spec. In the captures: the fire-thrower on his `throw` sheet, then a short brown stick with an orange
flame at one end, high over the sand between him and the Marauder with a shadow under it, then an orange fire burst
about 174 px across on the Marauder.

## Worked out (the criteria's numbers)
- **Throw distance** (AC1): 70 units × 8.7 = **609.0 px**. **Minimum** 15 units × 8.7 = **130.5 px**. A fire-thrower
  only throws from at least 130.5 px, so the landing point (the target's spot) is never nearer than the minimum.
  Since it notices the player at 520 px, in practice it throws from where it notices him.
- **Speed** (AC1, AC4): 500 × 13 / 1040 = **6.25 px per update** along the ground; limits 6.2-6.3.
- **Impact radius** (AC1): 10 × 8.7 = **87.0 px** (F9).
- **Release moment** (AC1, AC4, AC5): male 566 / 1166 = 0.4854 → **0.485**; on the 72-update sheet at rate 1 the first
  update ≥ 34.95 is **35** (limits 32-39). Female 599 / 1166 = 0.5137 → **0.514**; first update ≥ 36.99 is **37**
  (limits 34-41).
- **Flight time** (AC4, AC5): placed 300 to 330 px from the standing Marauder; it throws on its first fight update
  (rested, in notice range, ≥ 130.5 px), so it stands 300-330 px off; the wood leaves 22 px toward him and lands on
  his feet: 278-308 px / 6.25 = 44.5-49.3 → **45-50** updates; limits **42-53**.
- **Lift** (AC1, AC6): at a share t of the flight, 55 × (1 − t) + 4 × 120 × t × (1 − t); at t = 0.5: 27.5 + 120 =
  **147.5 px**. The logged update nearest the middle is within 1/45 of t = 0.5, where the lift changes by
  55 px per unit of t: ± 1.2 px; limits **140-155**.
- **Hit at level 2** (AC2): melee roll 5.56 × (1 ± 0.20) = 4.448-6.672, kept to a tenth: 4.4-6.7 (limits 4.3-6.8);
  fire 75 %: 3.34-5.00 (base 4.17), physical 25 %: 1.11-1.67 (base 1.39). Mean of 200: spread 2.224 / √12 = 0.642,
  the mean's 0.045; 5.33-5.79 (about ± 5 of those). The fire share of every roll is 0.75 (limits 0.749-0.751, the
  split is not rounded).
- **Life lost** (AC5): physical after armour (armour / (armour + 5 × raw), Player's rule) plus fire × (1 − fire
  resistance / 100). Whatever the Marauder's armour, the loss is between fire × (1 − res / 100) and that plus the
  physical part; ± 0.05 for rounding.
- **First swing after the throw** (AC4, AC5): the throw starts the 120-update rest (1995 ms × 60 / 1000 = 119.7 →
  120). After the 72-update throw the male walks (330 − 104.4) / 7.19 = 31.4 → 32 updates (in reach at update 104),
  the female (330 − 52.2) / 7.19 = 38.6 → 39 (at 111): both wait for the rest, so the first swing starts **120/121**
  updates after the throw's start; limits **114-127** (as spec 146).
- **Frame time** (AC7): spec 146 ran 8 Cannibals throwing rocks, spec 151 8 fire-throwers, both under 16.7 ms.

## Search queries used
- `video-frames.py search "path of exile coast cannibal throws burning wood fire ground act 1"` (nothing about PoE).
