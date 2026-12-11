# Reference: the female Cannibal (PoE 1, Act 1), her model, body parts and dagger

Status per row: **verified** (game data on this PC, read in this planning session, 2026-12-11) or **unverified**.
The game data wins over the wiki. All files are under `C:\Projects\poe-extract\out\m05_cannibal\` (written `...`).

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The female Cannibal is `Metadata/Monsters/Cannibal/CannibalFemale`, Name "Cannibal", type `CannibalFemale`, `ModelSizeMultiplier` 100, `ObjectSize` 3, `AOFiles` `Metadata/Monsters/Cannibal/Female_Cannibal.ao`, `ACTFiles` `Metadata/Monsters/Cannibal/FemaleCannibal.act`, `MonsterSegmentsKey` `CannibalFemale`, `Weapon1_ItemVisualIdentityKeys` `Dagger1`, `MainHand_ItemClassesKey` Dagger; tags include `has_dagger`, `human`, `medium_height`, `fast_movement`. (For M06: Life/Damage/Experience 100, AttackSpeed 1995, MovementSpeed 38, MaximumAttackDistance 6, skills `MeleeAtAnimationSpeed`, `ScavengerThrow`, `EASCannibalTaunt`, stance mod `StanceScavengerWalkFemale_` = `stance_movement_speed_+%_final` −52, T:mods r6489.) The male (spec 141) is r2964, also ModelSizeMultiplier 100 | verified | `lookup.py monstervarieties Id==Metadata/Monsters/Cannibal/CannibalFemale` → T:monstervarieties r2924; `lookup.py monstervarieties Id==Metadata/Monsters/Cannibal/CannibalMale` → r2964; `lookup.py mods Id==StanceScavengerWalkFemale_` → r6489 |
| F2 | `Female_Cannibal.ao`: `metadata = "Art/Models/MONSTERS/Cannibals/female/Rig.amd"`, `skeleton = ".../female/Rig.ast"`, `skin = ".../female/female_cannibal.sm"` with `hide_segments = "arms01Shape,arms02Shape,legs01Shape,legs02Shape,skirt01Shape,skirt02Shape,torso01Shape,torso02Shape"`; no scale line; no attached item. `female_cannibal.sm`: `SkinnedMeshData ".../female/Rig_c4833359.smd"`, one material `Art/Textures/Monsters/Cannibals/femalemergecnfemalemerge_specs.mat` (12 parts), `BoundingBox -57.7607 -12.2932 -159.255 57.7558 13.0962 0.598456` (159.9 units from −159.3 to +0.6; 159.3 above the feet) | verified | `...\metadata\monsters\cannibal\female_cannibal.ao` (`AnimationController`, `ClientAnimationController`, `SkinMesh`); `...\art\models\monsters\cannibals\female\female_cannibal.sm` |
| F3 | `rig_c4833359.smd.json` parts: arms01-03, legs01-03, skirt01-03, torso01-03 (`…Shape`). T:monstersegments r25 `CannibalFemale`: `arms01Shape,arms02Shape,arms03Shape ! legs01Shape,legs02Shape,legs03Shape ! skirt01Shape,skirt03Shape ! torso01Shape,torso02Shape,torso03Shape !`; r26 `CannibalFemaleBoss`: `arms03Shape ! legs03Shape ! skirt02Shape ! torso03Shape !`; r27 `CannibalFemaleProphecy` adds `belt_meshShape`, `mask_meshShape`, `mask_mesh1Shape` (those are only in `rig_035eee13.smd`, not used). The `.ao`'s `hide_segments` leaves exactly `arms03Shape`, `legs03Shape`, `skirt03Shape`, `torso03Shape` visible, each a member of r25's groups: the spec takes these | verified (table, names, hide list); that the game picks one per group at random per monster is **unverified** (inferred from the "!" groups, as for the male) | `lookup.py monstersegments Id=CannibalFemale` → r25, r26, r27; grep of `"name":"…Shape"` in both `.smd.json` |
| F4 | The material names the colour texture `Art/Textures/Monsters/Cannibals/femalemerge_colour.dds` (BC7) and the graph `ForceAlphaTestWithShadow` (transparent texels are cut), like the male's. Dumped as PNG (1024×1024, `...\tex\art\textures\monsters\cannibals\femalemerge_colour.png`; small copy `tools/agent-loop/runs/.small/femalemerge_colour-1e90791f45.jpg` opened): pale pink skin with red painted runes and blood, three painted faces, black and dark red hair/fringes, a dark brown and a red patterned skirt with fringes, black cords wrapped round the body; light grey (≈ 200,200,200) between the islands | verified (file); look read from the PNG | `...\art\textures\monsters\cannibals\femalemergecnfemalemerge_specs.mat` |
| F5 | The dagger: T:itemvisualidentity r7793 `Dagger1`, `AOFile2` `Metadata/Items/Weapons/OneHandWeapons/Daggers/Basetypes/Dagger1/Dagger1Held.ao` → skin `Art/Models/Items/Weapons/OneHandWeapons/Daggers/Basetypes/Dagger1/Dagger1.sm` → `rig_b13a384e.smd` (a small skinned item with its own `rig.ast`), material `Art/Textures/Items/weapon/daggers/shardglasscns.mat` (opaque, `overriden_blend_mode` Opaque), colour `shardglass_colour.dds` (DXT1). BoundingBox −5.9..2.6 × −2.4..3.3 × −41.8..12.1 (53.9 units long). First LOD: 57 vertices, 87 indices = **29 triangles** (`lod_extents [[29,57]]`) | verified | `lookup.py itemvisualidentity Id==Dagger1` → r7793; `...\metadata\items\weapons\onehandweapons\daggers\basetypes\dagger1\dagger1held.ao`; `...\art\models\items\weapons\onehandweapons\daggers\basetypes\dagger1\dagger1.sm`; `...\json\...\dagger1\rig_b13a384e.smd.json` |
| F6 | The female skeleton (`json\...\female\rig.ast.json`) has `R_Weapon`, `L_Weapon`, `R_wrist`, `root`. The `.ao`'s attack1-3 sound and trail events use `R_Weapon` (bone group `rweaponbuff`), the throw's use `L_Weapon`: the dagger is held in the right hand and the thrown weapon leaves the left | verified (file); the hand choice is a deduction | `...\female_cannibal.ao` `SoundEvents`, `TrailsEffects`, `BoneGroups` |
| F7 | `FemaleCannibal.act` default stance: `Idle = "idle"`, `Melee = "attack1,attack2,attack3"`, `TakeHit = "flinch"`, `Run = "walk,walk1"`, `Death = "soul_suck, soul_suck1, soul_suck2"` with effect `black_soul_small.ao`, `Throw = "throw"`; stance2 `Run = "run"`; stance3 = torch clips. Female `rig.amd` lengths (ms): idle 2866 (loop), walk 800 (loop), attack1 1333 (contact 699), flinch 666, soul_suck 1766, throw 1166 (contact 466), death 1666. These differ from the male's (idle 3000, walk 1000, soul_suck 1833) | verified | `...\metadata\monsters\cannibal\femalecannibal.act`; `...\json\art\models\monsters\cannibals\female\rig.amd.json` |
| F8 | The Drowned compared with: `ZombieDismember.sm` BoundingBox height 181.5 units, ModelSizeMultiplier 100 (T:monstervarieties r1207 `ZombieDrowned1`); the male Cannibal's `male_cannibal.sm` 184.1 units (spec 141 reference F2) | verified | `lookup.py monstervarieties Name==Drowned` → r1207; `...\compare\art\models\monsters\zombiedismember\zombiedismember.sm` |

## Limits worked out
- Frame counts (AC2): `render_frames.py` keeps every 3rd frame of a 30 per second clip, about N/3 (+1): the male's
  idle (3000 ms, 90 frames) gave 30, not the 31 spec 141 predicted, so both floor(N/3) and floor(N/3)+1 are possible.
  idle 2866 → 86 → 28-29; walk 800 → 24 → 8-9; attack1 1333 → 40 → 13-14; flinch 666 → 20 → 6-7; soul_suck 1766 →
  53 → 17-18; throw 1166 → 35 → 11-12. Ranges with room: 22-34, 6-12, 11-17, 5-10, 14-22, 9-16.
- Contact frame (AC3): 699 / 1333 = 0.524; frame index round(0.524 × (14 − 1)) = 7 for 14 frames, 6 for 13.
- Size (AC5, AC6): female / Drowned = 159.3 / 181.5 = 0.88; female / male = 159.3 / 184.1 = 0.87 (same
  ModelSizeMultiplier and px per metre). The Drowned shambles bent (renders shorter than its mesh, as spec 141 allowed
  up to 1.35 for the male), and the male's club may rise above his head: limits 0.70-1.25 and 0.65-1.05.
- Colour (AC4): the shared render keeps about 0.6 of a texture's brightness (specs 129, 132, 137, 141 within
  0.40-0.90). Pale pink skin ≈ (225, 175, 160) in the PNG → about (135, 105, 96) rendered: r − b ≈ 40; red skirt
  raises it, black cords and hair pull it down: limit 12. The light grey between islands, if drawn, renders flat:
  "max − min ≤ 10, min ≥ 110" catches it; 3 % leaves room for grey highlights. The texture's alpha count was **not**
  measured in this session (no image tool allowed); `--alpha-clip 0.5` cuts the transparent texels either way.
- Dagger triangles (AC1): 87 indices / 3 = 29 in the first LOD.
- Speed (AC8): specs 132, 137 and 141 drew 16-24 figures of this size under 16.7 ms on this PC.

## What to look for in reference pictures
- Slimmer and a little shorter than the male Cannibals beside her, pale skin, long dark hair, a red-brown skirt with
  fringes, a short pale blade held low in one hand, walking upright in a crouch (V1, V2).
- Packs mix men and women (V1: the group at the top). Body parts vary per monster (Out of scope).
- Dead Cannibals lie flat (V1, at ≈ (735, 480)).

## Frames
Video `Aa77oOxjd2I` ("Path of Exile - Cruel - Act 1 - All Bosses & Mini Bosses", 4:53, PoE 1), saved with
`video-frames.py frames`; the cannibals there are the Tidal Island's pack around Hailrake (same monster rows):
- **V1** t = 32 s: `tools/agent-loop/runs/.web-cache/video/Aa77oOxjd2I/10-36-2/f012.jpg`: a slim long-haired
  Cannibal with a short pale blade in her lowered hand at ≈ (730, 620), another at ≈ (950, 770); a pack at the top
  left fighting the player's frost and fire.
- **V2** t = 30 s: `.../Aa77oOxjd2I/20-100-10/f002.jpg`: the same fight; a long-haired Cannibal with a blade at
  ≈ (740, 510).
The figures are small (about 100 px tall in a 1568×882 frame): which of them are female, and the hand holding the
dagger, are read from hair and build: **unverified**. Video `flkf3ziI3A8` (spec 141's) shows cannibal packs too, but
its frames (`96-124-2/f003.jpg`) are too dark to tell the women from the men.
