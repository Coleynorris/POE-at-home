# Reference: the male Cannibal (PoE 1, Act 1), his model, body parts and club

Status per row: **verified** (game data on this PC, read in this planning session, 2026-12-11) or **unverified**.
The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The male Cannibal is `Metadata/Monsters/Cannibal/CannibalMale`, Name "Cannibal", type `CannibalMale`, `ModelSizeMultiplier` 100, `ObjectSize` 3, `AOFiles` `Metadata/Monsters/Cannibal/Male_Cannibal.ao`, `ACTFiles` `Metadata/Monsters/Cannibal/MaleCannibal.act`, `MonsterSegmentsKey` `CannibalMale`, `Weapon1_ItemVisualIdentityKeys` `CannibalMace_`, `MainHand_ItemClassesKey` One Hand Mace; tags include `has_one_hand_mace`, `human`, `medium_height`. (For M06: Life/Damage/Experience 100, AttackSpeed 1995, MovementSpeed 38, MaximumAttackDistance 12, skills `MeleeAtAnimationSpeed`, `ScavengerThrow`, `EASCannibalTaunt`, stance mod `StanceScavengerWalkMale___` = `stance_movement_speed_+%_final` −58, T:mods r6490.) The "ThrowFire" kind r2967 uses the same `.ao` | verified | `lookup.py monstervarieties Id==Metadata/Monsters/Cannibal/CannibalMale` → T:monstervarieties r2964; `lookup.py monstervarieties Name=Cannibal` |
| F2 | `Male_Cannibal.ao`: `metadata = "Art/Models/MONSTERS/Cannibals/male/Rig.amd"`, `skeleton = ".../male/Rig.ast"`, `skin = ".../male/male_cannibal.sm"` with `hide_segments` of 12 parts; no scale line; no attached item. `male_cannibal.sm`: `SkinnedMeshData ".../male/Rig_101b0b2d.smd"`, one material `Art/Textures/Monsters/Cannibals/malemergecnmalemerge_specs.mat` (16 parts), `BoundingBox -65.7646 -17.9208 -183.357 65.7646 17.9208 0.787993` (184.1 units tall) | verified | `C:\Projects\poe-extract\out\m05_cannibal\metadata\monsters\cannibal\male_cannibal.ao` (`AnimationController`, `ClientAnimationController`, `SkinMesh`); `...\art\models\monsters\cannibals\male\male_cannibal.sm` |
| F3 | The mesh's 16 parts (`rig_101b0b2d.smd.json`): arms01-04, legs01-04, pants01, pants03, skirt02, skirt04, torso01-04 (`…Shape`). T:monstersegments r28 `CannibalMale`: `arms02Shape,arms03Shape,arms04Shape ! legs02Shape,legs03Shape,legs04Shape ! skirt02Shape,pants03Shape,skirt04Shape ! torso02Shape,torso03Shape,torso04Shape !`: one choice per group, so each Cannibal shows four parts. The `01` parts and `pants01` are the boss look (r29 `CannibalMaleBoss`). The spec takes the first of each group | verified (table, names); that the game picks at random per monster is **unverified** (inferred from the "!" groups and the varied looks in V1) | `lookup.py --dump monstersegments`; `lookup.py monstersegments Id=Cannibal` → r28, r29 |
| F4 | The material names the colour texture `Art/Textures/Monsters/Cannibals/malemerge_colour.dds` (BC7) and the graph `ForceAlphaTestWithShadow` (transparent texels are cut). Dumped as PNG (1024×1024): pale skin with red painted runes and blood, black hair, black and brown loincloths with long fringes, faces; light grey between the islands | verified (file); look read from the PNG | `...\out\m05_cannibal\art\textures\monsters\cannibals\malemergecnmalemerge_specs.mat`; `...\tex\art\textures\monsters\cannibals\malemerge_colour.png` |
| F5 | The club: T:itemvisualidentity r14873 `CannibalMace_`, `AOFile2` `Art/Models/Items/Weapons/Monsters/CannibalClub/CannibalClub.fmt` (a fixed mesh, not skinned), bbox −5.6..6.1 × −5.0..5.1 × −69.4..15.2 (84.6 units long), material `.../CannibalClub/Textures/CannibalClubc.mat`, colour `cannibalclub_colour_dxt5.dds`: bloody brown wood with a wrapped head. The skeleton has `R_Weapon` and `L_Weapon` bones; the `.ao`'s attack sounds and trails use `R_Weapon` | verified | `lookup.py itemvisualidentity Id==CannibalMace_`; `...\json\art\models\items\weapons\monsters\cannibalclub\cannibalclub.fmt.json`; `rig.ast.json` bone list |
| F6 | `MaleCannibal.act` default stance: `Idle = "idle"`, `Melee = "attack1,attack2,attack3"`, `TakeHit = "flinch"`, `Run = "walk,walk1"`, `Death = "soul_suck, soul_suck1, soul_suck2"` with effect `black_soul_small.ao`, `Throw = "throw"`; stance2 `Run = "run"`; stance3 = the torch clips. `rig.amd` lengths (ms): idle 3000 (loop), walk 1000 (loop), attack1 1333 (contact 766), flinch 666, soul_suck 1833, throw 1166 (contact 433), death 2000. `rig.ast.json`: these clips at 30 frames per second except `soul_suck*` and `SoulLarge_suck` at 120; `ast_tracks.py` turns keys into seconds, and `render_frames.py` samples at 30 per second, so the rate does not change the frame count | verified | `...\metadata\monsters\cannibal\malecannibal.act`; `...\art\models\monsters\cannibals\male\rig.amd`; `rig.ast.json`; `ast_tracks.py` line 73-79; `render_frames.py` line 36, 91 |
| F7 | The Drowned the size is compared with: `Zombie.ao` → `ZombieDismember.sm`, `BoundingBox -67.9668 -18.3176 -181.364 67.9662 16.7003 0.185333` (181.5 units tall), ModelSizeMultiplier 100 (T:monstervarieties r1207) | verified | `...\out\m05_cannibal\compare\...\zombiedismember.sm`; `lookup.py monstervarieties Name==Drowned` |

## Limits worked out
- Frame counts (AC2): `render_frames.py` keeps frames `range(first, last + 1, step)`, so a clip of N frames at 30
  per second gives floor(N / 3) + 1: idle 3000 ms → 90 → 31; walk 1000 → 30 → 11; attack1 1333 → 40 → 14; flinch
  666 → 20 → 7; soul_suck 1833 → 55 → 19; throw 1166 → 35 → 12. Ranges with room: 25-35, 8-14, 11-17, 5-10, 15-23,
  9-16.
- Contact frame (AC3): 766 / 1333 = 0.575 of the attack; frame index round(0.575 × (frameCount − 1)) = 7 for 14 frames.
- Size (AC5, AC6): 184.1 / 181.5 = 1.01, same ModelSizeMultiplier and px per metre. The Drowned shambles bent and the
  club may rise above the Cannibal's head, so the limit is 0.80 to 1.35.
- Colour (AC4): the shared render keeps about 0.6 of a texture's brightness (specs 129, 132, 137 within 0.40-0.90).
  Pale skin ≈ (220, 170, 150) in the PNG → about (132, 102, 90) rendered: r − b ≈ 40; black hair and loincloth pull
  it down, so the limit is 12. The texture's light grey between islands, if drawn, renders near (130, 130, 130),
  flat: "max − min ≤ 10, min ≥ 110" catches it; skin (r − b ≈ 40), wood (brown) and black cloth fall outside. 3 %
  leaves room for grey highlights. The texture's alpha count was **not** measured in this session (no image tool
  allowed): Scope 4 makes the transparent texels count either way.
- Speed (AC8): specs 132 and 137 drew 16-24 figures of this size under 16.7 ms on this PC.

## What to look for in reference pictures
- A lean, pale, blood-smeared man, about the player's height, with a dark loincloth, running bent forward with a club
  raised or held low in one hand (V2: club raised at the top of the screen; V1: two walking at the top).
- Many look slightly different (V1, V3): body parts vary (Out of scope here).
- Dead Cannibals lie flat with their weapons beside them (frame `60-240-15\f006.jpg`, t = 135 s).

## Frames
Video `flkf3ziI3A8` ("Path of Exile : Mercy Mission & Cannibals ( Templar Gameplay ) Act 1", 22:05, PoE 1, 1280×720),
saved with `video-frames.py frames`:
- **V1** t = 100 s: `tools/agent-loop/runs/.web-cache/video/flkf3ziI3A8/96-124-2/f003.jpg`: Cannibals walking at the
  top (≈ 650, 60) and a group fighting the player near the centre.
- **V2** t = 104 s: `.../96-124-2/f005.jpg`: a Cannibal at the top (≈ 710, 85) with his club raised.
- **V3** t = 120 s: `.../60-240-15/f005.jpg`: a hovered Cannibal (name plate "Cannibal", "Resists Chaos"), red
  outline, at ≈ (535, 200).
Video `PvCYdNQvPbg` (Act 1 bosses) failed to download (yt-dlp error) on 2026-12-11.
