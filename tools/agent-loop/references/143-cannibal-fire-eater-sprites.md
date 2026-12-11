# Reference: the Cannibal Fire-eater (PoE 1, Act 1), his model, body parts, club and torch

Status per row: **verified** (game data on this PC, read in this planning session, 2026-12-11) or **unverified**.
The game data wins over the wiki. All files are under `C:\Projects\poe-extract\out\m05_cannibal\` (written `...`).

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Fire-eater is `Metadata/Monsters/Cannibal/CannibalMaleChampion`, Name "Cannibal Fire-eater", type `CannibalChampion` (T:monstertypes r1183), `ModelSizeMultiplier` **115**, `ObjectSize` 3, `AOFiles` `Metadata/Monsters/Cannibal/CannibalMaleChampion.ao`, `ACTFiles` `Metadata/Monsters/Cannibal/MaleCannibalChampion.act`, `MonsterSegmentsKey` `CannibalMale`, `Weapon1_ItemVisualIdentityKeys` `CannibalMace_`, `Weapon2_ItemVisualIdentityKeys` `ScavengerThrowTorch`, `MainHand_ItemClassesKey` One Hand Mace; tags include `has_one_hand_mace`, `fire_affinity`, `caster`, `medium_height`. (For M06: Life 144, Damage 120, Experience 120, AttackSpeed 1995, MovementSpeed 44, MaximumAttackDistance 12, skills `MeleeAtAnimationSpeed`, `MonsterFlameRedCannibal`, `GTCannibalFlameBreathe`, AI `CannibalFireBreather.ais`.) r2994 `CannibalMaleChampionLedge` is the same model for The Ledge. The male Cannibal is r2964 (ModelSizeMultiplier 100), the Drowned r1207 (100) | verified | `lookup.py monstervarieties "Name=Fire-eater"` → r2992, r2994 (and r8281, Blight: league, not used); `lookup.py monstervarieties Id==Metadata/Monsters/Cannibal/CannibalMale` → r2964; `lookup.py monstervarieties Id==Metadata/Monsters/ZombieDismember/ZombieDrowned1` → r1207; `lookup.py monstertypes Id==CannibalChampion` → r1183 |
| F2 | `CannibalMaleChampion.ao`: `metadata = "Art/Models/MONSTERS/Cannibals/male/Rig.amd"`, `skeleton = ".../male/Rig.ast"`, `skin = ".../male/male_cannibal02.sm"` with **no** `hide_segments` and no scale line. `male_cannibal02.sm`: `SkinnedMeshData ".../male/Rig_101b0b2d.smd"` (the male's mesh, 16 parts), one material `Art/Textures/Monsters/Cannibals/malemergeRecolourcmalemergenmalemerge_specs.mat`, `BoundingBox -65.7646 -17.9208 -183.357 65.7646 17.9208 0.787993` (184.1 units tall, the male's) | verified | `...\metadata\monsters\cannibal\cannibalmalechampion.ao` (`AnimationController`, `ClientAnimationController`, `SkinMesh`); `...\art\models\monsters\cannibals\male\male_cannibal02.sm` against `male_cannibal.sm` |
| F3 | The material's colour texture is `Art/Textures/Monsters/Cannibals/malemergeRecolour_colour.dds` (BC7), graph `ForceAlphaTestWithShadow` (transparent texels cut), normal/spec maps shared with the male. Dumped as PNG (1024×1024, `...\tex\art\textures\monsters\cannibals\malemergerecolour_colour.png`; small copy `tools/agent-loop/runs/.small/malemergerecolour_colour-09fc7115a8.jpg` opened): the same layout as the male's texture with paler grey skin streaked orange, red runes and blood, **dark teal-green** loincloths and hair, black cords; light grey (≈ 140,130,128) between the islands; a few islands (a head with white hair, a chest) sit on **cyan**, which reads as the colour of cut-out (transparent) texels | verified (file); look and colours read by eye from the small copy (**unverified** numbers) | `...\art\textures\monsters\cannibals\malemergerecolourcmalemergenmalemerge_specs.mat` |
| F4 | The torch: T:itemvisualidentity r10000 `ScavengerThrowTorch`, `AOFile2` `Metadata/Items/Weapons/OneHandWeapons/throw/monster/scavthrowtourch.ao` → `fixed_mesh` `Art/Models/Items/Weapons/OneHandWeapons/throw/monsters/scavthrowtourch.fmt` (a fixed mesh, like the club), bbox −3.7..4.8 × −6.3..6.4 × −47.6..14.5 (62.1 units long), one shape of 270 indices = **90 triangles**, 84 vertices (`lod_extents [[90,84]]`), material `Art/Textures/Environment/beach/woodburncns.mat`: colour `woodburn_colour_DXT1.dds`, graphs `ForceAlphaTestWithShadow`, `DielectricSpecGloss` and `GlowAdd` (emissive `woodburn_emissiove_DXT1.dds`, ×5: the glowing embers, left out). The club is spec 141's: T:itemvisualidentity r14873 `CannibalMace_`, `CannibalClub.fmt` | verified | `lookup.py itemvisualidentity Id==ScavengerThrowTorch` → r10000; `lookup.py itemvisualidentity Id==CannibalMace_` → r14873; `...\metadata\items\weapons\onehandweapons\throw\monster\scavthrowtourch.ao`; `...\json\art\models\items\weapons\onehandweapons\throw\monsters\scavthrowtourch.fmt.json`; `...\art\textures\environment\beach\woodburncns.mat` |
| F5 | Hands: the male skeleton (`json\...\male\rig.ast.json`) has `R_Weapon`, `L_Weapon` and `FXJoint`. In `CannibalMaleChampion.ao` the attack sounds use `R_Weapon` (attack1-3, attack_torch_02), the throws' use `L_Weapon`, `attack_torch_left_01`'s swing uses `L_hand`, bone groups `rweaponbuff` (R_Weapon R_hand) and `lweaponbuff` (L_Weapon L_hand): the club (Weapon1, main hand) goes on `R_Weapon`, the torch (Weapon2) on `L_Weapon` | verified (file); the hand choice is a deduction | `...\cannibalmalechampion.ao` `SoundEvents`, `BoneGroups` |
| F6 | `MaleCannibalChampion.act` (one stance): `Idle = "idle"`, `Melee = "attack_torch_01,attack_torch_02,attack_torch_03"`, `TakeHit = "flinch"`, `Run = "run_torch"`, `Death = "soul_suck, soul_suck1, soul_suck2"` with `black_soul_small.ao`, `SpellProjectile = "channel"`, `SpellProjectileFire = "channel"`, `CastFast = "channel"`, `HeavyStrike = "channel_01_morph"`, `Throw = "throw"`, `Taunt = "taunt,taunt2,taunt3"`; `movement_speed 413`. The male `rig.amd` lengths (ms): idle 3000 (loop), run_torch 633 (loop), attack_torch_01 1333 (contact 766), flinch 666, soul_suck 1833, channel **333** (type "once", contact at 33; the `.ao`'s channel events repeat every 66 ms, so the game plays it over and over while breathing fire). All six clips are in `rig.ast.json` | verified (file); that the game loops `channel` during the breath is a deduction | `...\metadata\monsters\cannibal\malecannibalchampion.act`; `...\json\art\models\monsters\cannibals\male\rig.amd.json`; `rig.ast.json` |
| F7 | T:monstersegments r28 `CannibalMale`: `arms02Shape,arms03Shape,arms04Shape ! legs02Shape,legs03Shape,legs04Shape ! skirt02Shape,pants03Shape,skirt04Shape ! torso02Shape,torso03Shape,torso04Shape !`. Spec 141's male took the first of each group (the male `.ao` hides the rest); the Fire-eater's `.ao` hides nothing, so the game picks per group: the spec takes the second (`arms03`, `legs03`, `pants03`, `torso03`) | verified (table); per-monster random pick **unverified** | `lookup.py monstersegments Id==CannibalMale` → r28 |

## Limits worked out
- Frame counts (AC2): `render_frames.py` keeps `range(first, last + 1, step)` of a 30 per second clip; spec 141's
  male idle (90 frames) gave 30, so floor(N/step) and floor(N/step)+1 are both possible. idle 3000 → 90 → 30-31;
  run_torch 633 → 19 → 6-7; attack_torch_01 1333 → 40 → 13-14; flinch 666 → 20 → 6-7; soul_suck 1833 → 55 → 18-19;
  channel 333 → 10, `--step 1` → 10-11. Ranges with room: 25-35, 4-10, 11-17, 5-10, 15-23, 8-14.
  `updatesPerFrame` = 2 × step (`render_frames.py` line 229): 6, and 2 for breath.
- Contact frame (AC3): 766 / 1333 = 0.575; round(0.575 × 13) = 7 for 14 frames, round(0.575 × 12) = 7 for 13.
- Pixels per metre (AC1): 80 × 115 / 100 = 92 (the check in `CrabSpriteCaptures` line 738).
- Size (AC5, AC6): same mesh, 184.1 units, at 115 against the male's 100: idle against idle (same clip, same
  mesh) = 1.15; the torch (62 units, held at hand height) and the club change the top little: limit 1.05-1.27. Walk
  against walk compares `run_torch` with the male's `walk`: a run leans forward, so the ratio may fall under 1.15:
  0.90-1.40. Against the Drowned (181.5 units): 211.7 / 181.5 = 1.17, the Drowned shambles bent (spec 141 allowed the
  male up to 1.35 for 1.01): 0.90-1.55.
- Colour (AC4): the shared render keeps about 0.5-0.6 of a texture's brightness (spec 142 measured 0.51; specs 129,
  132, 137, 141 within 0.40-0.90). The male texture's pink skin (≈ 220,170,150) gives r − b ≈ 70 in the texture; the
  recolour's grey skin with orange streaks (≈ 170,150,140) gives ≈ 30 and its teal cloth (≈ 40,70,65) ≈ −25, where
  the male's brown/black cloth is ≈ 0 to +20. Rendered at about 0.5, the Fire-eater's mean r − b should sit about 10
  to 20 under the male's: limit "at least 5 lower". **Unverified**: read by eye from the small copies, no image tool
  was allowed in this session. Cyan cut-out texels (≈ 60,230,240) would render ≈ (30,115,120): b − r and g − r ≈ 85,
  far over 60, while the teal cloth renders ≈ (20,35,32): under 20; limit 1 %.
- Torch triangles (AC1): 270 indices / 3 = 90.
- Speed (AC7): specs 132, 137, 141 and 142 drew 16-24 figures of this size under 16.7 ms on this PC; the Fire-eater
  is 15 % larger and has 90 more triangles at export only (sprites cost the same per pixel).

## What to look for in reference pictures
- A Cannibal taller and broader than the others in his pack, with darker, grey-blue painted skin and dark cloth,
  a club in one hand and a short torch in the other, breathing a cone of fire from his mouth (the fire is Out of
  scope here).
- Body parts vary per monster (Out of scope).

## Frames
See the section below, written after the frames were saved.
