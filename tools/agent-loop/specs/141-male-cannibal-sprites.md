---
id: 141-male-cannibal-sprites
title: Sprites for the male Cannibal of The Coast, with his club
todo_item: M05 [ART] Cannibals (male, female, Fire-eater)
completes_item: no
reference: 141-male-cannibal-sprites.md
scenarios: cannibal_male_facings, cannibal_male_in_zone
---

# Goal
First slice of M05. The Coast's cannibal packs hold male and female Cannibals and the Cannibal Fire-eater. This
slice makes the art of the **male Cannibal** only (T:monstervarieties r2964 `Metadata/Monsters/Cannibal/CannibalMale`,
Name "Cannibal", ModelSizeMultiplier 100): a pale, blood-painted man in a dark loincloth, carrying a wooden club in
his right hand (reference F1-F6, frames V1-V3). It makes his idle, walk, attack, flinch, death and throw sheets from
the game's own mesh, rig, texture and club model. His numbers, AI, thrown weapon and packs are M06; the female
Cannibal and the Fire-eater are the next slices of M05.

# Scope
1. **Game files.** The planner extracted to `C:\Projects\poe-extract\out\m05_cannibal\`:
   `metadata/monsters/cannibal/male_cannibal.ao`, `malecannibal.act`, `cannibal.ot`;
   `art/models/monsters/cannibals/male/rig_101b0b2d.smd`, `rig.ast`, `rig.amd`, `male_cannibal.sm`;
   their JSON (`json/art/models/monsters/cannibals/male/rig_101b0b2d.smd.json`, `rig.ast.json`, `rig.amd.json`);
   the material `art/textures/monsters/cannibals/malemergecnmalemerge_specs.mat` and its colour texture as PNG
   (`tex/art/textures/monsters/cannibals/malemerge_colour.png`); the club
   `art/models/items/weapons/monsters/cannibalclub/cannibalclub.fmt` (+ `json/.../cannibalclub.fmt.json`), its
   material `.../cannibalclub/textures/cannibalclubc.mat` and its colour texture
   (`tex/art/models/items/weapons/monsters/cannibalclub/textures/cannibalclub_colour_dxt5.png`). Extract anything else
   the export needs into the same folder, PoE closed, never into the game folder. Write every path read in `notes.txt`.
2. **Which body.** The mesh holds 16 body-part variants on top of each other. Export these four only:
   `arms02Shape`, `legs02Shape`, `skirt02Shape`, `torso02Shape` (`smd_to_gltf.py --parts`), the first choice of each
   group of T:monstersegments r28 `CannibalMale` (reference F3). One look for every male Cannibal in this slice.
3. **The club.** `smd_to_gltf.py --attach` reads only `.smd` items today: let it also take a `.fmt` (the reader
   `fmt_to_obj.py` already has) and fix the club to the bone `R_Weapon` as it does for an `.smd` item, with its own
   texture (`--part-texture`). Name the part `club`. The usage text describes the `.fmt` case.
4. **Transparent texels.** The colour texture's transparent pixels (alpha below 128, the material's
   `ForceAlphaTestWithShadow`) must not be drawn: hair strands and the loincloth's fringe are cut by them (reference
   F4). If the render scripts ignore texture alpha, add what makes them honour it (an alpha clip on the material, or a
   mask pass as spec 137 did for the ground cut), with the usage text saying so.
5. **Export and render** with `C:\Projects\poe-extract\scripts` (`smd_to_gltf.py`, `ast_tracks.py`,
   `make_sprites.py`, `render_frames.py`; `trim_sheet.py` if needed), the settings and light of the Strand's Drowned
   and Sand Spitter: 8 directions (rows in `Facing` order, DOWN first), camera 45° above the ground, 80 px per metre
   (ModelSizeMultiplier 100, no scale line in the `.ao`), `--step 3`. Clips (`malecannibal.act`'s default stance):
   `idle` = `idle`, `walk` = `walk` (both loop), `attack` = `attack1`, `flinch` = `flinch`, `death` = `soul_suck`
   (the `.act`'s first Death clip), `throw` = `throw` (the four last play once, each whole).
6. **Files.** `resources/poe/cannibal/cannibal_male_<anim>.png` + `.properties` for `idle`, `walk`, `attack`,
   `flinch`, `death`, `throw`, with the keys of `resources/poe/graveleater/graveleater_walk.properties`.
7. **Scenarios** in `test/scenarios/Spec141CannibalSprites.java`, registered in `ScenarioRegistry` as the others.
   Reuse `CrabSpriteCaptures` (sheet measures, `colourStats`, `frameStats`, the root from `exile.poeExtract`);
   extend it rather than copy it. No `Monster` subclass, no AI, no pack spawning.

# Out of scope
- The female Cannibal (r2924) and the Cannibal Fire-eater (r2992): the next slices of M05.
- The other body-part choices of T:monstersegments r28 (in the game each male Cannibal picks one of three per group).
- The torch stance (`*_torch*` clips), `walk1`, `run`, `attack2`, `attack3`, `death`, `death2`, `death3`,
  `soul_suck1`, `soul_suck2`, `taunt*`, `spellcast_*`, `channel`, `SoulLarge_suck`.
- The death's black soul effect (`black_soul_small.ao`), the chest/blood particles, blood decals and weapon trails.
- His life, damage, speed, reach, the thrown weapon (`ScavengerThrow`), packs (M06), and the "ThrowFire" kinds.
- Any change to existing sheets (Drowned, crabs, Gravel Eater, Sand Spitter, players, NPCs).
- A size or speed measured against the real game: no criterion uses the video's pixels (its camera zoom is not
  known); the frames are for the look only.

# Acceptance criteria
- **AC1** Source: `cannibal_male_facings` logs the extract root and its source (default or `exile.poeExtract`); the
  row (r2964), its ModelSizeMultiplier (100) and `Weapon1_ItemVisualIdentityKeys` (`CannibalMace_`, whose `AOFile2`
  is the club `.fmt`); the `.ao`, `.act`, `.sm`, `.smd`, skeleton, `.mat`, both texture and club paths read; the body
  parts exported (exactly `arms02Shape`, `legs02Shape`, `skirt02Shape`, `torso02Shape`, `club`, read from the
  glTF's mesh names) and the club's triangle count (more than 0) and bone (`R_Weapon`); for each of the six sheets the
  clip used, its `rig.amd` length in ms (idle 3000, walk 1000, attack1 1333, flinch 666, soul_suck 1833, throw 1166),
  the `--step` (3) and the pixels per metre (80, within 0.5).
- **AC2** Sheets: `resources/poe/cannibal/` holds 6 sheets, each a PNG and a `.properties` file. `notes.txt` logs
  for each: PNG width and height, frame size, frame count, `updatesPerFrame`, `looping`, whether PNG height = 8 ×
  frameHeight (true for all 6), and the anchor. Frame counts: idle **25 to 35**, walk **8 to 14**, attack **11 to
  17**, flinch **5 to 10**, death **15 to 23**, throw **9 to 16** (reference "Limits worked out"). Idle and walk
  `looping=true`, the four others `looping=false`.
- **AC3** The picture: `cannibal_male_facings.png` shows, on a plain dark background with a ground line per row: row 1
  the Strand's Drowned (`resources/poe/zombie/zombie_walk1`), row 2 the Cannibal, eight figures each (the first walk
  frame in each facing, DOWN first, labelled), and row 3 the Cannibal's attack frame nearest the clip's contact
  (766 ms of 1333: frame index = round(0.575 × (frameCount − 1)), logged) in the eight facings, labelled. The club is
  drawn in the right hand in rows 2 and 3 (the reviewer reads it in the picture).
- **AC4** Colour: `notes.txt` logs the colour texture's mean r,g,b and brightness over its painted pixels (alpha ≥ 128
  and not all three channels 8 or below), its count of pixels with alpha below 128, the 8 Cannibal walk figures'
  opaque pixels' (alpha ≥ 128) mean r,g,b and brightness, and the ratio "render brightness / texture brightness":
  **0.40 to 0.90**. Mean r minus mean b of the figures: **at least 12** (pale-red painted skin, reference F4). Share of
  the figures' opaque pixels that are flat light grey (max − min channel ≤ 10 and min channel ≥ 110): **at most 3 %**
  (no texture gutter drawn as fringe or hair, Scope 4).
- **AC5** Size: `notes.txt` logs, for the Cannibal and for the Drowned, the opaque width and height of the tallest
  walk frame over all facings, and the ratio Cannibal / Drowned of the heights: **0.80 to 1.35** (meshes 184.1 and
  181.5 units tall, both ModelSizeMultiplier 100: reference "Limits worked out").
- **AC6** In the zone: `cannibal_male_in_zone.png` in The Twilight Strand shows the Marauder, a Drowned (walk sheet,
  LEFT facing), a Cannibal on his walk sheet (LEFT facing) and a second Cannibal held on the AC3 attack frame
  (RIGHT facing), each 200 to 450 px from the player (anchor to anchor, logged), on one line through the player, no
  overlap between their opaque boxes (logged). `notes.txt` logs each sprite's opaque height and the walking
  Cannibal's height over the Drowned's: **0.80 to 1.35**.
- **AC7** Once-only sheets: for the walking Cannibal of AC6, `notes.txt` logs the frame shown at the start, the
  middle and the end of the attack, flinch, throw and death (start 0, end = frameCount − 1, the middle between them),
  then the frame shown for 30 more updates after each end (the last frame, logged). `cannibal_male_death.png` shows
  him on his last death frame; that frame's opaque pixel count (counted on the sheet frame) is at least **30 %** of
  his first walk frame's in the same facing (both logged).
- **AC8** Speed: 16 Cannibals next to the Marauder for 300 updates, 8 on the walk sheet and 8 on the idle sheet (one
  per facing each): average frame time under **16.7 ms**, no frame over **50 ms** (both logged); switching one
  Cannibal to another sheet on the game thread takes at most **50 ms** (logged per switch; sheets loaded before or off
  the game thread).

# Capture scenarios (add them in `test/scenarios/Spec141CannibalSprites.java` and register them in `ScenarioRegistry`)
- `cannibal_male_facings` (new): no zone needed. Plain dark background; the three rows of AC3; shoot
  `cannibal_male_facings.png`; log AC1, AC2, AC4 and AC5 (sheet measures read from the PNG sheets, game files from
  the extract root, parts from the exported glTF); stop.
- `cannibal_male_in_zone` (new): wait for The Twilight Strand. Place the Marauder, the Drowned and the two Cannibals
  on open sand as AC6 says (clear of weeds and driftwood, as specs 130, 132 and 137 did); shoot
  `cannibal_male_in_zone.png`; then the 16 Cannibals of AC8; then play the walking one's attack, flinch, throw and
  death for AC7 and shoot `cannibal_male_death.png` on the death's last frame. Stop.

# Allowed differences
- Every male Cannibal wears the same body parts (the game picks one of three per group: Out of scope).
- No lighting, normal or specular maps: skin and club may look flatter and darker than in the game (the shared light
  keeps about 0.6 of a texture's brightness).
- The club is fixed to `R_Weapon` at the bone's rest pose, as the attach option does for other items.
- The death sheet is `soul_suck` without its black soul, blood or decals; it is the only death the slice renders.
- The Cannibal stands on The Twilight Strand's sand in the captures (The Coast has no map yet).
- Sprite size follows the project's 80 px per metre (TODO R1, **unverified** against the real camera).
- Frame counts other than the reference's estimate, as long as AC2's ranges hold; sheet labels and figure order may
  differ from specs 037, 132 and 137.
