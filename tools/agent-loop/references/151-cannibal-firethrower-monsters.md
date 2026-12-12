# Reference: the fire-throwing Cannibals as monsters (numbers, tags, melee)

Each fact is **verified** (game data on this PC, looked up with `lookup.py` by the planner on 2026-12-12, or the
project's own files) or **unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`). This slice is
about numbers and behaviour; their look is the sheets of specs 147 and 150.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monstervarieties r2967 `Metadata/Monsters/Cannibal/CannibalMaleThrowFire` and r2931 `.../CannibalFemaleThrowFire`: Name **"Cannibal"** (both), LifeMultiplier **100**, DamageMultiplier **100**, ExperienceMultiplier **100**, AttackSpeed **1995**, MovementSpeed **38**, MaximumAttackDistance **12** (male) / **6** (female), MinimumAttackDistance 4, ModelSizeMultiplier 100, MonsterTypesKey `CannibalMale` / `CannibalFemale`; GrantedEffectsKeys `MeleeAtAnimationSpeed`, `ScavengerThrowFire`, `ScavengerThrowFireGround`, `MeleeAtAnimationSpeed2`, `EASCannibalTaunt`: **no `ScavengerThrow`** (the plain r2964 / r2924 have it). Same numbers as the plain male and female | verified | `lookup.py monstervarieties "Id=Cannibal/Cannibal(Male\|Female)(ThrowFire)?$" --cols Id,Name,GrantedEffectsKeys,MaximumAttackDistance,MinimumAttackDistance,AttackSpeed,LifeMultiplier,DamageMultiplier,ExperienceMultiplier,MovementSpeed,MonsterTypesKey,ModelSizeMultiplier` |
| F2 | TagsKeys (16 each). r2967: `bludgeoning_weapon, cannot_be_monolith, fast_movement, fire_affinity, has_one_hand_mace, has_one_handed_melee, human, humanoid, light_armour, medium_height, melee, not_int, not_str, physical_affinity, ranged, red_blood`. r2931: `cannot_be_monolith, fast_movement, fire_affinity, has_dagger, has_one_handed_melee, human, humanoid, light_armour, medium_height, melee, not_int, not_str, physical_affinity, ranged, red_blood, slashing_weapon`. (The plain kinds' 14, plus `cannot_be_monolith` and `fire_affinity`.) | verified | `lookup.py monstervarieties "Id=Cannibal/Cannibal(Male\|Female)(ThrowFire)?$" --cols Id,TagsKeys,ObjectSize,BaseMonsterTypeIndex,ExperienceMultiplier` |
| F3 | Their attack clip (torch stance `stance3`, `Melee` first clip `attack_torch_01`): male `rig.amd` 1333 ms, `contact` at **766**; female 1333 ms, `contact` at **699**. The sheets (specs 147, 150): attack 14 frames × 6 = 84 updates for both; death 19 frames (male), 18 (female); walk 8 frames (female) | verified (reference 147 F2, 150 F2; `resources/poe/cannibal/cannibal_firethrower_*_{attack,death,walk}.properties`) | the files named |
| F4 | T:monstertypes r1174 `CannibalMale` and r1175 `CannibalFemale`: DamageSpread **20**, Accuracy **100**, Armour **0**, Evasion **15**, MonsterResistancesKey null | verified | `lookup.py monstertypes "Id=^Cannibal(Male\|Female)$" --cols Id,DamageSpread,Accuracy,Armour,Evasion,MonsterResistancesKey` |
| F5 | Where they appear: T:monsterpackentries r2 / r5 (`1_1_2-cannibalfire`, weight 8 each), r7 / r8 (`1_1_2-bosspack`, 20 each), r12 / r13 (`1_1_2a-cannibalfire`, 50 each); the rest are league / atlas packs (left out) | verified | `lookup.py monsterpackentries "MonsterVarietiesKey=Cannibal(Male\|Female)ThrowFire$" --cols MonsterPacksKey,Weight,MonsterVarietiesKey` |
| F6 | Level 2 (T:defaultmonsterstats r1): Damage **5.56**, Evasion 86, Accuracy **15**, MonsterLife **26**, Experience **20**, Armour 23. Rarity factors: TODO R1 (life ×2.48 / ×4.90, experience ×3.5 / ×8.5) | verified | `lookup.py defaultmonsterstats DisplayLevel==2 --cols DisplayLevel,Damage,Evasion,Accuracy,MonsterLife,Experience,Armour` |
| F7 | For the next slices: `ScavengerThrowFire` T:grantedeffects r2278 (`monster_mortar_attack`, CastTime 1000), statset r2287: `skill_physical_damage_%_to_convert_to_fire` 75, `projectile_minimum_range` 15, `main_hand_base_maximum_attack_distance` 70, `is_area_damage`; `ScavengerThrowFireGround` r2279 (`monster_cast_ground_effect`), statset-per-level r20745: `base_fire_damage_to_deal_per_minute` 673 (gem level 1), duration 4000 ms, radius −50 % final; T:projectiles r568 `ScavengerFireMortar` (ProjectileSpeed 500, UseTargetLocation) | verified (rows; the projectile link by name **unverified**) | `lookup.py grantedeffects`, `grantedeffectstatsets`, `grantedeffectstatsetsperlevel "StatSet=^(ScavengerThrowFire\|ScavengerThrowFireGround)$"`, `projectiles "Id=(?i)scaveng"` |
| F8 | The project: `Monster.useMovementAndReach` gives speed `Player.BASE_SPEED` × MovementSpeed / `BASE_SPEED_UNITS` (7 × 38 / 37), `attackReach` = reach × 8.7, `hitReach` = `attackReach` + 25; the table snapshot is written by `TableSnapshotExport` / `tools/export_table_snapshot.py` from `monster_stats.txt`'s `kind` lines in file order (14 lines per kind with tags) | verified (code) | `src/Exile/actors/Monster.java` lines 224-229; `src/Exile/tools/TableSnapshotExport.java` lines 225-270 |

## Pictures
- **V1** The name plate: `tools/agent-loop/runs/.web-cache/video/flkf3ziI3A8/96-124-2/f006.jpg` (opened this
  session; PoE 1, The Coast's sand at night): the plate at the top centre reads **"Cannibal"** on a red life bar, with
  "Resists Chaos" under it. Every Cannibal kind shows this name (F1), so the fire-thrower's plate is compared with it.
- No real picture shows a fire-thrower apart from the other Cannibals: the frames already saved by specs 141-150
  (`flkf3ziI3A8/96-124-2/f004.jpg`, `f006.jpg`, `f008.jpg`; `Aa77oOxjd2I/10-36-2/f001.jpg` ...) show Cannibals too small
  to tell a torch-carrier. This session's search found nothing (below). So the look, walk and swing are out of scope
  ("no reference found").

In the captures: specs 147's and 150's figures (club or dagger in the right hand, an unlit grey-blue torch in the
left) walking up to the Marauder and swinging, then lying dead on their last `soul_suck` frame.

## Worked out (the criteria's numbers)
- **Life** (AC3): 26 × 1.00 = **26**; × 2.48 = 64.48 → **64**; × 4.90 = 127.4 → **127** (as spec 144's plain kinds).
- **Experience** (AC3, AC7): 20 × 1.00 = **20**; × 3.5 = **70**; × 8.5 = **170**. Level 1 Marauder against level 2:
  no penalty, so **20** per kill.
- **Attack time** (AC3): 1995 × 60 / 1000 = 119.7 → **120** updates; magic 1995 / 1.20 → 99.75 → **100**; rare
  1995 / 1.33 → **90**.
- **Accuracy, armour, evasion** (AC3, AC4): 15 × 100 % = **15**; 23 × 0 % = **0**; 86 × 15 % = **12.9**.
- **Hits** (AC3, AC6): 5.56 × 1.00 = **5.56**, ±20 % = **4.448-6.672**; kept to a tenth: 4.4-6.7, limits 4.3-6.8.
  Mean of 200: one roll's spread 2.224 / √12 = 0.642, the mean's 0.045; 5.33-5.79 is about ±5 of those.
- **Speed** (AC4, AC5): 7 × 38 / 37 = **7.189** px per update. From 450 px, after 23 updates it is at 450 − 165 =
  285 px, still more than the reach + one step, so all 20 steps are full; limits 6.5-7.9 (±10 %).
- **Reach** (AC4): 12 × 8.7 = **104.4**, 6 × 8.7 = **52.2**; + 25 → **129.4**, **77.2**.
- **Blow** (AC4, AC6): male 766 / 1333 = 0.5746 → **0.575**; on the 84-update sheet at rate 1 the first update ≥
  48.27 is **49** (limits 45-53). Female 699 / 1333 = 0.5244 → **0.524**; first update ≥ 44.05 is **45** (41-49).
- **Between swings** (AC6): the 84-update swing ends before the 120-update rest, so **120/121**; limits 114-127.
- **Death** (AC7): male 19 frames → last index **18**; female 18 frames → **17**.
- **No rock** (AC5): `throwsRocks()` is false (no `ScavengerThrow`, F1), so `getThrowsMade()` stays **0**.
- **Snapshot lines** (AC1, AC2): per kind Name, Variety, LifeMultiplier, DamageMultiplier, ExperienceMultiplier,
  AttackSpeed, MovementSpeed, MaximumAttackDistance, MonsterTypesKey (9 from `monstervarieties`), DamageSpread,
  Accuracy, Armour, Evasion (4 from `monstertypes`), TagsKeys (1) = **14**; two kinds = **28** (as the Fire-eater's 14
  in the snapshot today).
- **Frame time** (AC8): spec 144 drew 8 plain Cannibals and spec 150 16 fire-throwers on these sheets (frames up to
  308 × 225) under 16.7 ms on this PC.

## Search queries used
- `video-frames.py search "path of exile coast cannibals torch fire act 1 walkthrough"` (this session): one unrelated
  audiobook (`SLUldV8eksg`), nothing to download.
