# Reference: the fire-throwing male Cannibal (PoE 1, Act 1), his torch stance, club and torch

Each fact is **verified** (game data on this PC, looked up with `lookup.py` or read by the planner on 2026-12-11, or
the project's own files) or **unverified**. Game data wins over the wiki. Files are under
`C:\Projects\poe-extract\out\m05_cannibal\` (written `...`).

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monstervarieties r2967 `Metadata/Monsters/Cannibal/CannibalMaleThrowFire`: Name "Cannibal", `MonsterTypesKey` `CannibalMale` (as r2964), `BaseMonsterTypeIndex` `Metadata/Monsters/Cannibal/CannibalFireThrower`, **`Stance` `stance3`**, ModelSizeMultiplier **100**, ObjectSize 3, `AOFiles` **`Metadata/Monsters/Cannibal/Male_Cannibal.ao`** and `ACTFiles` `Metadata/Monsters/Cannibal/MaleCannibal.act` (the plain male's, r2964), `Weapon1_ItemVisualIdentityKeys` `CannibalMace_`, **`Weapon2_ItemVisualIdentityKeys` `ScavengerThrowTorch`**, MainHand One Hand Mace, OffHand Unarmed; `GrantedEffectsKeys` `MeleeAtAnimationSpeed`, `ScavengerThrowFire`, `ScavengerThrowFireGround`, `MeleeAtAnimationSpeed2`, `EASCannibalTaunt`; Life/Damage/Experience 100, AttackSpeed 1995, MovementSpeed 38, MaximumAttackDistance 12; tags include `fire_affinity`. r2964 (plain male) has `Stance` "" and no Weapon2. The female fire-thrower r2931 is the same with `Female_Cannibal.ao`, `Dagger1` and `ScavengerThrowTorch` | verified | `lookup.py monstervarieties "Id=CannibalMaleThrowFire$"`; `lookup.py monstervarieties "Id=Cannibal/Cannibal(Male\|Female)(ThrowFire)?$" --cols Id,Stance,ModelSizeMultiplier,AOFiles,Weapon1_ItemVisualIdentityKeys,Weapon2_ItemVisualIdentityKeys,BaseMonsterTypeIndex,MonsterTypesKey` |
| F2 | `malecannibal.act`, `stance stance3`: `Idle = "idle_torch_01"`, `TakeHit = "flinch_torch_01"`, `Run = "walk_torch_01"`, `Melee = "attack_torch_01,attack_torch_02,attack_torch_03"`, `OffMelee = "attack_torch_left_01"`, `Throw = "throw_torch"`; it sets no Death, so the default stance's `Death = "soul_suck, soul_suck1, soul_suck2"` applies. The male `rig.amd` lengths (ms): idle_torch_01 **3000** (loop), walk_torch_01 **1000** (loop), attack_torch_01 **1333** (once, `contact` at **766**), flinch_torch_01 **666** (once), throw_torch **1166** (once, `contact` and `torch_fire` at **566**), soul_suck **1833** (once). All six clips are in `rig.ast.json` | verified | `...\metadata\monsters\cannibal\malecannibal.act`; `...\json\art\models\monsters\cannibals\male\rig.amd.json` and `rig.ast.json` (searched for each clip name) |
| F3 | The torch: T:itemvisualidentity r10000 `ScavengerThrowTorch`, `AOFile2` `Metadata/Items/Weapons/OneHandWeapons/throw/monster/scavthrowtourch.ao` → `scavthrowtourch.fmt`, 270 indices = **90 triangles**, 62.1 units long, material `woodburncns.mat` (reference 143 F4). The club: r14873 `CannibalMace_`, `AOFile2` `Art/Models/Items/Weapons/Monsters/CannibalClub/CannibalClub.fmt`. Club on `R_Weapon`, torch on `L_Weapon`: spec 143's deduction from the Fire-eater's `.ao` (attack sounds on `R_Weapon`, throws' on `L_Weapon`), **unverified** for this `.ao` | verified (rows); hands unverified | `lookup.py itemvisualidentity "Id=^(ScavengerThrowTorch\|CannibalMace_)$" --cols Id,AOFile,AOFile2`; reference 143 F4, F5 |
| F4 | T:monstersegments r28 `CannibalMale`: `arms02Shape,arms03Shape,arms04Shape ! legs02Shape,legs03Shape,legs04Shape ! skirt02Shape,pants03Shape,skirt04Shape ! torso02Shape,torso03Shape,torso04Shape !`. `male_cannibal.ao`'s `hide_segments` = `arms01Shape,arms03Shape,arms04Shape,legs01Shape,legs03Shape,legs04Shape,pants03Shape,skirt02Shape,skirt04Shape,torso01Shape,torso03Shape,torso04Shape`: it hides `skirt02Shape` too, while spec 141 exported `skirt02Shape`. Which skirt the game shows is **unverified**; this slice keeps spec 141's four parts so both males look alike | verified (files); the skirt unverified | `lookup.py monstersegments Id==CannibalMale` → r28; `...\metadata\monsters\cannibal\male_cannibal.ao` line 478 |
| F5 | Where they appear: T:monsterpackentries r2 / r5 (`1_1_2-cannibalfire`, weight 8 each), r7 / r8 (`1_1_2-bosspack`, Fire Fury's pack, weight 20 each), r12 / r13 (`1_1_2a-cannibalfire`, weight 50 each) | verified | `lookup.py monsterpackentries "MonsterVarietiesKey=Cannibal(Male\|Female)ThrowFire$" --cols MonsterPacksKey,Weight,MonsterVarietiesKey` |
| F6 | For later slices: `ScavengerThrowFire` = T:grantedeffects r2278 (ActiveSkill `monster_mortar_attack`, CastTime 1000), statset r2287: `skill_physical_damage_%_to_convert_to_fire` 75, `projectile_minimum_range` 15, `main_hand_base_maximum_attack_distance` 70, `is_area_damage`; `ScavengerThrowFireGround` = r2279 (`monster_cast_ground_effect`), statset-per-level r20745: `base_fire_damage_to_deal_per_minute` 673 at gem level 1, `base_skill_effect_duration` 4000, `active_skill_area_of_effect_radius_+%_final` −50. T:projectiles r568 `ScavengerFireMortar` (ProjectileSpeed 500, UseTargetLocation) is the likely projectile (link by name, **unverified**) | verified (rows) | `lookup.py grantedeffects`, `grantedeffectstatsets`, `grantedeffectstatsetsperlevel "StatSet=^(ScavengerThrowFire\|ScavengerThrowFireGround)$"`, `projectiles "Id=(?i)scavenger"` |
| F7 | Spec 141's male, logged at the base of spec 143 (`runs/20261211-180830-143-cannibal-fire-eater-sprites/attempt-1/screenshots/notes.txt`): tallest walk frame 63 × **132** px, tallest idle frame 46 × **131** px, Drowned walk 49 × **133** px; walk figures' mean r,g,b 68.0, 51.8, 47.1 (r − b **20.9**), render / texture brightness 0.611. The Fire-eater (same mesh at 115) on `run_torch` held the torch over his head: tallest walk 208 px | verified (logged values) | the notes file named |

## Limits worked out
- Frame counts (AC2): a 30 per second clip at `--step 3` keeps floor(N/3) or floor(N/3)+1 frames (spec 141: idle 90 →
  30, walk 30 → 10, throw 35 → 12). idle_torch_01 3000 → 90 → 30-31; walk_torch_01 1000 → 30 → 10-11;
  attack_torch_01 1333 → 40 → 13-14; flinch_torch_01 666 → 20 → 6-7; soul_suck 1833 → 55 → 18-19; throw_torch 1166 →
  35 → 11-12. Ranges with room: 25-35, 8-14, 11-17, 5-10, 15-23, 9-16. `updatesPerFrame` = 2 × step = 6.
- Contact frame (AC3): 766 / 1333 = 0.575; for 14 frames round(0.575 × 13) = 7, for 13 frames round(0.575 × 12) = 7.
- Pixels per metre (AC1): 80 × 100 / 100 = 80.
- Size (AC5, AC6): same mesh (184.1 units) at the same scale as the plain male, so the body alone gives 1.00. The torch
  is 62.1 units = 50 px at 80 px per metre. If the torch stance holds it over the head as `run_torch` does (F7: 208 px
  at 115 → 181 px at 100), the tallest frame is about 132 + 50 = 182 px: 182 / 132 = **1.38** against the male's walk,
  182 / 133 = 1.37 against the Drowned, 182 / 131 = 1.39 against the male's idle. If it is held low, about 1.00.
  Limits 0.90-1.60 hold both cases with room. The AC6 check is read on walk frame 0 LEFT for both sheets (spec 141's
  issue: compare the same frame).
- Colour (AC4): same body texture as spec 141 (r − b 20.9 logged); the torch's brown wood adds a few pixels with r > b.
  Limits 0.40-0.90 brightness ratio and r − b at least 12, as spec 141's.
- Death (AC7): spec 141's male passed "last death frame at least 30 % of walk frame 0"; same clip and body.
- Speed (AC7): specs 141 and 143 drew 16 figures of this size under 16.7 ms on this PC.

## Pictures
No real picture of a fire-throwing Cannibal was found this session, so the look is out of scope ("no reference
found"). Tried: `video-frames.py search "path of exile the coast fire fury cannibals act 1"` (found `flkf3ziI3A8`,
`PvCYdNQvPbg`, `Aa77oOxjd2I`); `video-frames.py frames PvCYdNQvPbg 40 120 8` failed (the script crashed reading
yt-dlp's output, as for specs 141 and 146). Frames already saved and opened this session:
`tools/agent-loop/runs/.web-cache/video/flkf3ziI3A8/96-124-2/f006.jpg` and `f008.jpg` (Cannibals on The Coast's
sand, plate "Cannibal" / "Resists Chaos"; no torch can be told apart at that size), `.../Aa77oOxjd2I/10-36-2/f001.jpg`,
`f004.jpg`, `f007.jpg`, `f012.jpg` (Hillock, a dark Coast frame, burning ground near skeletons, a Tidal Island cannibal
pack: no torch-carrier can be told apart). The body's look was compared with real frames in spec 141 (its reference
V1-V3).

In the captures: a pale, blood-painted man in a dark loincloth (spec 141's male) with the club in one hand and a short
dark wooden torch in the other; on the walk, idle and attack sheets the torch pose differs from the plain male's.

## Search queries used
- `video-frames.py search "path of exile the coast fire fury cannibals act 1"`.
- `video-frames.py frames PvCYdNQvPbg 40 120 8` (download failed).
