---
id: 143-cannibal-fire-eater-sprites
title: Sprites for the Cannibal Fire-eater of The Coast, with his club and torch
todo_item: M05 [ART] Cannibals (male, female, Fire-eater)
completes_item: yes
reference: 143-cannibal-fire-eater-sprites.md
scenarios: cannibal_fireeater_facings, cannibal_fireeater_in_zone, cannibal_male_facings, cannibal_female_in_zone
---

# Goal
Last slice of M05 (spec 141 made the male Cannibal, spec 142 the female). This slice makes the art of the
**Cannibal Fire-eater** only (T:monstervarieties r2992 `Metadata/Monsters/Cannibal/CannibalMaleChampion`, Name
"Cannibal Fire-eater", ModelSizeMultiplier **115**): the male Cannibal's mesh and rig with its own recoloured texture
(grey-blue skin, dark teal cloth), the male's club in his right hand and a torch in his left (reference F1-F6). It makes
his idle, run, attack, flinch, death and flame-breath sheets from the game's own files, with the export settings of
specs 141 and 142. His numbers, AI, flame breath effect and packs are M06.

# Scope
1. **Game files.** The planner extracted to `C:\Projects\poe-extract\out\m05_cannibal\` (next to the male's and
   female's files): `metadata/monsters/cannibal/cannibalmalechampion.ao`, `malecannibalchampion.act`;
   `art/models/monsters/cannibals/male/male_cannibal02.sm` (it names spec 141's `rig_101b0b2d.smd`; the male's
   `rig.ast`, `rig.amd` and their JSON are already there); the material
   `art/textures/monsters/cannibals/malemergerecolourcmalemergenmalemerge_specs.mat` and its colour texture as PNG
   (`tex/art/textures/monsters/cannibals/malemergerecolour_colour.png`); the torch
   `metadata/items/weapons/onehandweapons/throw/monster/scavthrowtourch.ao`,
   `art/models/items/weapons/onehandweapons/throw/monsters/scavthrowtourch.fmt` (+
   `json/.../throw/monsters/scavthrowtourch.fmt.json`), its material `art/textures/environment/beach/woodburncns.mat`
   and colour texture (`tex/art/textures/environment/beach/woodburn_colour_dxt1.png`). The club is spec 141's files.
   Extract anything else the export needs into the same folder, PoE closed, never into the game folder. Write every
   path read in `notes.txt`.
2. **Which body.** `cannibalmalechampion.ao` has no `hide_segments`: the game picks one part per group of
   T:monstersegments r28 `CannibalMale`. Export the **second** choice of each group: `arms03Shape`, `legs03Shape`,
   `pants03Shape`, `torso03Shape` (`smd_to_gltf.py --parts`), so that he does not wear the male's parts
   (`arms02Shape`, `legs02Shape`, `skirt02Shape`, `torso02Shape`). One look for every Fire-eater.
3. **Two held items.** Make `smd_to_gltf.py --attach` accept being given more than once (one part per `--attach`,
   in order); one `--attach` keeps producing the same output as now. Attach the club (spec 141's
   `CannibalClub.fmt`, part `club`) to `R_Weapon` and the torch (`scavthrowtourch.fmt`, part `torch`) to `L_Weapon`,
   each with its own texture (`--part-texture`). Same `--mirror` and `--alpha-clip 0.5` as specs 141 and 142.
4. **Export and render** with `C:\Projects\poe-extract\scripts` and the settings and light of spec 141: 8 directions
   (rows in `Facing` order, DOWN first), camera 45° above the ground, **92 px per metre** (80 × ModelSizeMultiplier
   115 / 100; no scale line in the `.ao`). Clips (`malecannibalchampion.act`'s stance): `idle` = `idle` (Idle),
   `walk` = `run_torch` (Run), `attack` = `attack_torch_01` (the first of Melee), `flinch` = `flinch` (TakeHit),
   `death` = `soul_suck` (the first Death clip), `breath` = `channel` (SpellProjectileFire / CastFast: the flame
   breath's pose). `--step 3` for all but `breath`, which uses `--step 1` (the clip is 333 ms). `idle`, `walk` and
   `breath` loop; `attack`, `flinch`, `death` play once, each whole.
5. **Files.** `resources/poe/cannibal/cannibal_fireeater_<anim>.png` + `.properties` for `idle`, `walk`, `attack`,
   `flinch`, `death`, `breath`, with the keys of `resources/poe/cannibal/cannibal_male_walk.properties`.
6. **Shared capture code, one neutral file (backlog, spec 142, claude-code: "Kind/Compare live in
   Spec141CannibalSprites ... move Facings/InZone/Kind/Compare to a neutral CannibalSpriteCaptures file").** Move
   `Facings`, `InZone`, `Kind` and `Compare` out of `test/scenarios/Spec141CannibalSprites.java` into
   `test/scenarios/CannibalSpriteCaptures.java`; `Spec141…`, `Spec142…` and a new `Spec143…` file hold only each
   kind's values and its two `register` lines. A `Kind` names a list of held items (each: part name, bone, files,
   wanted triangle count) and its once-only sheets come from its clip table (no sheet name such as `throw` written in
   the shared code). Reuse `CrabSpriteCaptures`. No `Monster` subclass, no AI, no pack spawning.
7. **Backlog (spec 142, claude-code):** "Spec141CannibalSprites.InZone logs the hard-coded text 'AC8 while the 7
   sheets loaded'; derive the count from the paths list". The count is computed from the list of sheets loaded (it
   stays 7 for the male and the female scenario).

# Out of scope
- The flame breath's fire (`GTCannibalFlameBreathe`, `MonsterFlameRedCannibal`), the torch's flame and glow (the
  torch material's `GlowAdd` emissive texture), and any light the torch casts: M06 or later. The torch is drawn as its
  wooden mesh with its colour texture only.
- The other part choices of r28 (the game picks one per group per monster), and the `01` boss parts.
- `idle_torch_01`, `walk`, `walk_torch_01`, `run`, `attack_torch_02`, `attack_torch_03`, `attack_torch_left_01`,
  `throw`, `throw_torch`, `death*`, `soul_suck1`, `soul_suck2`, `taunt*`, `spellcast_*`, `channel_01_morph`.
- The death's black soul effect, the chest/blood particles, blood decals and weapon trails.
- His life, damage, speed, reach, skills, packs (M06); the `_gold` torch.
- Any change to existing sheets (male and female Cannibals, Drowned, crabs, Gravel Eater, Sand Spitter, players,
  NPCs): they are not re-rendered.
- A size or speed measured against the real game: no criterion uses the video's pixels; the frames are for the look.

# Acceptance criteria
- **AC1** Source: `cannibal_fireeater_facings` logs the extract root and its source; the row (r2992), its
  ModelSizeMultiplier (115), `MonsterSegmentsKey` (`CannibalMale`), `Weapon1_ItemVisualIdentityKeys`
  (`CannibalMace_`) and `Weapon2_ItemVisualIdentityKeys` (`ScavengerThrowTorch`, whose `AOFile2` is
  `scavthrowtourch.ao`); the `.ao`, `.act`, `.sm` (`male_cannibal02.sm`), `.smd`, skeleton, `.mat`
  (`malemergeRecolour…`), both body/torch texture paths, the club's and the torch's files read; the parts exported
  (exactly `arms03Shape`, `legs03Shape`, `pants03Shape`, `torso03Shape`, `club`, `torch`, read from the glTF's mesh
  names), each held item's bone (`club` `R_Weapon`, `torch` `L_Weapon`) and the torch's triangle count (**90**, the
  `.fmt.json`'s 270 indices / 3); for each of the six sheets the clip used, its `rig.amd` length in ms (idle 3000,
  run_torch 633, attack_torch_01 1333, flinch 666, soul_suck 1833, channel 333), its `--step` (3, or 1 for breath)
  and the pixels per metre (**92**, within 0.5).
- **AC2** Sheets: `resources/poe/cannibal/` holds 6 `cannibal_fireeater_*` sheets, each a PNG and a `.properties`.
  `notes.txt` logs for each: PNG width and height, frame size, frame count, `updatesPerFrame`, `looping`, whether
  PNG height = 8 × frameHeight (true for all 6), and the anchor. Frame counts: idle **25 to 35**, walk **4 to 10**,
  attack **11 to 17**, flinch **5 to 10**, death **15 to 23**, breath **8 to 14** (reference "Limits worked out").
  `updatesPerFrame` 6 for the five `--step 3` sheets and 2 for breath. Idle, walk and breath `looping=true`, the
  three others `looping=false`.
- **AC3** The picture: `cannibal_fireeater_facings.png` shows, on a plain dark background with a ground line per
  row: row 1 the male Cannibal (`cannibal_male_walk`), row 2 the Fire-eater (first walk frame in each facing, DOWN
  first, labelled), row 3 the Fire-eater's attack frame nearest the clip's contact (766 ms of 1333: frame index =
  round(0.575 × (frameCount − 1)), logged) in the eight facings, labelled. In rows 2 and 3 the club is in one hand
  and the torch in the other (the reviewer reads it in the picture).
- **AC4** Colour: `notes.txt` logs, as specs 141 and 142 do, the colour texture's mean r,g,b and brightness over its
  painted pixels, its count of pixels with alpha below 128, the 8 Fire-eater walk-frame-0 figures' opaque pixels'
  mean r,g,b and brightness, and the ratio "render brightness / texture brightness": **0.40 to 0.90**. It also logs
  the same figures' mean (r − b) for the male (`cannibal_male_walk`, frame 0, 8 facings) and for the Fire-eater:
  the Fire-eater's is lower by **at least 5** (grey-blue skin and teal cloth against the male's pink skin and brown
  cloth, reference F3). Share of the Fire-eater figures' opaque pixels that are flat light grey (max − min channel
  ≤ 10 and min channel ≥ 110): **at most 3 %**; share that is cyan (b − r ≥ 60 and g − r ≥ 60, the colour behind the
  texture's cut areas): **at most 1 %**.
- **AC5** Size: `notes.txt` logs, for the Fire-eater, the male Cannibal and the Drowned (`zombie_walk1`), the opaque
  width and height of the tallest walk frame over all facings, and for the Fire-eater and the male the tallest
  **idle** frame over all facings. Ratios: Fire-eater idle / male idle **1.05 to 1.27** (the same mesh and clip at 115
  against 100); Fire-eater walk / male walk **0.90 to 1.40**; Fire-eater walk / Drowned **0.90 to 1.55** (reference
  "Limits worked out").
- **AC6** In the zone: `cannibal_fireeater_in_zone.png` in The Twilight Strand shows the Marauder, a male Cannibal
  (walk sheet, LEFT), a Fire-eater on his walk sheet (LEFT), a second Fire-eater held on the AC3 attack frame (RIGHT)
  and a third on breath frame 0 (DOWN), each 200 to 450 px from the player (anchor to anchor, logged), no overlap
  between their opaque boxes (logged). `notes.txt` logs each sprite's opaque height and, read on walk frame 0 in the
  LEFT facing of each sheet (frame index logged), the Fire-eater's height over the male's: **0.90 to 1.40**.
- **AC7** Playback: for the walking Fire-eater of AC6, `notes.txt` logs the frame shown at the start, the middle and
  the end of attack, flinch and death (start 0, end = frameCount − 1), then the frame shown for 30 more updates after
  each end (the last frame); and, on the breath sheet for 3 × frameCount × updatesPerFrame updates, the frames shown (they
  wrap from frameCount − 1 back to 0 at least twice: logged count). `cannibal_fireeater_death.png` shows him on his
  last death frame; that frame's opaque pixel count is at least **30 %** of his first walk frame's in the same
  facing (both logged). Speed: 16 Fire-eaters next to the Marauder for 300 updates, 8 on walk and 8 on breath (one
  per facing each): average frame time under **16.7 ms**, no frame over **50 ms**; switching one to another sheet on
  the game thread takes at most **50 ms** (all logged).
- **AC8** Shared code: `CannibalSpriteCaptures.java` holds `Facings`, `InZone`, `Kind` and `Compare`;
  `Spec141CannibalSprites.java`, `Spec142FemaleCannibalSprites.java` and `Spec143…java` hold no class that implements
  `CaptureScenario` (a reviewer reads the files). `cannibal_male_facings` and `cannibal_female_in_zone` (replayed for
  this spec) log the same lines as at the base commit, word for word apart from frame times, ms timings and the
  extract root's path: the same AC1-AC5 values for the male, and for the female the same distances, heights, ratio,
  frames and the "AC8 while the 7 sheets loaded" count of 7.

# Capture scenarios (registered from `CannibalSpriteCaptures`, Scope 6)
- `cannibal_fireeater_facings` (new): no zone needed. Plain dark background; the three rows of AC3; shoot
  `cannibal_fireeater_facings.png`; log AC1, AC2, AC4 and AC5 (sheet measures from the PNG sheets, game files from the
  extract root, parts from the exported glTF); stop.
- `cannibal_fireeater_in_zone` (new): wait for The Twilight Strand. Place the Marauder, the male Cannibal and the
  three Fire-eaters on open sand as AC6 says (clear of weeds and driftwood, as specs 141 and 142 did); shoot
  `cannibal_fireeater_in_zone.png`; then the 16 Fire-eaters of AC7's speed check; then play the walking one's attack,
  flinch, death and the breath loop for AC7 and shoot `cannibal_fireeater_death.png` on the death's last frame. Stop.
- `cannibal_male_facings`, `cannibal_female_in_zone` (existing, specs 141 and 142): now run from the shared file;
  AC8 says what stays the same.

# Allowed differences
- Every Fire-eater wears the same body parts (`arms03`, `legs03`, `pants03`, `torso03`; the game picks one per
  group: Out of scope).
- The torch is an unlit stick: no flame, glow or light (Out of scope). No lighting, normal or specular maps: skin,
  club and torch may look flatter and darker than in the game.
- Club and torch are fixed to `R_Weapon` / `L_Weapon` at the bones' rest pose, the model mirrored (`--mirror`) as
  for the male: which hand holds which is read from the bone names, the `.ao`'s attack sounds on `R_Weapon` and the
  throw's on `L_Weapon` (reference F5), not from a table.
- The breath sheet is the `channel` pose only, with no fire; the death sheet is `soul_suck` without its soul, blood
  or decals.
- The Fire-eaters stand on The Twilight Strand's sand in the captures (The Coast has no map yet).
- Sprite size follows the project's 80 px per metre × ModelSizeMultiplier (TODO R1, **unverified** against the real
  camera).
- Frame counts other than the reference's estimate, as long as AC2's ranges hold; sheet labels and figure order may
  differ from specs 141 and 142.
