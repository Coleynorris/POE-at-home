---
id: 142-female-cannibal-sprites
title: Sprites for the female Cannibal of The Coast, with her dagger
todo_item: M05 [ART] Cannibals (male, female, Fire-eater)
completes_item: no
reference: 142-female-cannibal-sprites.md
scenarios: cannibal_female_facings, cannibal_female_in_zone
---

# Goal
Second slice of M05 (the first, spec 141, made the male Cannibal). This slice makes the art of the **female
Cannibal** only (T:monstervarieties r2924 `Metadata/Monsters/Cannibal/CannibalFemale`, Name "Cannibal",
ModelSizeMultiplier 100): a slim, pale, blood-painted woman with long dark hair and a red-brown fringed skirt,
holding a short dagger (reference F1-F6, frames V1-V2). It makes her idle, walk, attack, flinch, death and throw
sheets from the game's own mesh, rig, texture and dagger model, with the export settings of spec 141. Her numbers,
AI, thrown weapon and packs are M06; the Cannibal Fire-eater is the last slice of M05.

# Scope
1. **Game files.** The planner extracted to `C:\Projects\poe-extract\out\m05_cannibal\` (next to spec 141's male
   files): `metadata/monsters/cannibal/female_cannibal.ao`, `femalecannibal.act`;
   `art/models/monsters/cannibals/female/female_cannibal.sm`, `rig_c4833359.smd`, `rig.ast`, `rig.amd` and their JSON
   (`json/art/models/monsters/cannibals/female/rig_c4833359.smd.json`, `rig.ast.json`, `rig.amd.json`); the material
   `art/textures/monsters/cannibals/femalemergecnfemalemerge_specs.mat` and its colour texture as PNG
   (`tex/art/textures/monsters/cannibals/femalemerge_colour.png`); the dagger
   `metadata/items/weapons/onehandweapons/daggers/basetypes/dagger1/dagger1held.ao`,
   `art/models/items/weapons/onehandweapons/daggers/basetypes/dagger1/dagger1.sm`, `rig_b13a384e.smd` (+
   `json/.../dagger1/rig_b13a384e.smd.json`), its material `art/textures/items/weapon/daggers/shardglasscns.mat` and
   colour texture (`tex/art/textures/items/weapon/daggers/shardglass_colour.png`). Extract anything else the export
   needs into the same folder, PoE closed, never into the game folder. Write every path read in `notes.txt`.
   (`rig_035eee13.smd` in the same folder is another model, `CannibalFemaleProphecy`'s: not used.)
2. **Which body.** `female_cannibal.sm` names `rig_c4833359.smd` (12 parts). Export these four only:
   `arms03Shape`, `legs03Shape`, `skirt03Shape`, `torso03Shape` (`smd_to_gltf.py --parts`): the parts that
   `female_cannibal.ao`'s `hide_segments` leaves visible, one of each group of T:monstersegments r25
   `CannibalFemale` (reference F3). One look for every female Cannibal in this slice.
3. **The dagger.** Attach `rig_b13a384e.smd` with `smd_to_gltf.py --attach` (the `.smd` case that already exists) to
   the bone `R_Weapon`, with its own texture (`--part-texture`), part name `dagger`. Same `--mirror` and
   `--alpha-clip 0.5` as spec 141's male export (the body material is `ForceAlphaTestWithShadow` too, F4).
4. **Export and render** with `C:\Projects\poe-extract\scripts` (`smd_to_gltf.py`, `ast_tracks.py`,
   `make_sprites.py`, `render_frames.py`; `trim_sheet.py` if needed) and the settings and light of spec 141:
   8 directions (rows in `Facing` order, DOWN first), camera 45° above the ground, 80 px per metre
   (ModelSizeMultiplier 100, no scale line in the `.ao`), `--step 3`. Clips (`femalecannibal.act`'s default stance):
   `idle` = `idle`, `walk` = `walk` (both loop), `attack` = `attack1`, `flinch` = `flinch`, `death` = `soul_suck`
   (the `.act`'s first Death clip), `throw` = `throw` (the four last play once, each whole).
5. **Files.** `resources/poe/cannibal/cannibal_female_<anim>.png` + `.properties` for `idle`, `walk`, `attack`,
   `flinch`, `death`, `throw`, with the keys of `resources/poe/cannibal/cannibal_male_walk.properties`.
6. **Scenarios, shared with spec 141, not copied.** `test/scenarios/Spec141CannibalSprites.java` holds the male's two
   scenarios (583 lines). Make its `Facings` and `InZone` take the kind of Cannibal (sheet prefix, row, `.ao`, `.act`,
   mesh, parts, weapon, clip lengths, contact time, limits) as a parameter, and register the female scenarios from that
   shared code; a new file only holds the female's values (a `Spec142…` file, or a small kind table next to the shared
   code). `cannibal_male_facings` and `cannibal_male_in_zone` keep their names and still log the same keys with the
   same values, except the in-zone height ratio that Scope 7 changes (its value and the frame it is read on). Reuse `CrabSpriteCaptures`. No `Monster` subclass, no AI, no pack spawning.
7. **Backlog (spec 141, claude-code):** "The walking Cannibal's AC6 height is read on whatever walk frame is showing at
   the shot". In the shared in-zone scenario, every height ratio is read on the same named frame for both figures
   (AC6), in both the male and the female scenario.

# Out of scope
- The Cannibal Fire-eater (r2992): the last slice of M05.
- The other body-part choices of T:monstersegments r25 (the game picks one per group: arms01-03, legs01-03,
  skirt01/03, torso01-03), and the boss and Prophecy looks (r26, r27, `rig_035eee13.smd`).
- The torch and staff stances (`*_torch*`, `*_staff*` clips), `walk1`, `run`, `attack2`, `attack3`, `death`,
  `death2`, `death3`, `soul_suck1`, `soul_suck2`, `taunt*`, `spellcast_*`, `channel`, `SoulLarge_suck`.
- The death's black soul effect (`black_soul_small.ao`), the chest/blood particles, blood decals and weapon trails.
- Her life, damage, speed, reach, the thrown weapon (`ScavengerThrow`), packs (M06).
- Any change to existing sheets (male Cannibal, Drowned, crabs, Gravel Eater, Sand Spitter, players, NPCs) and to
  the export scripts' behaviour for them.
- A size or speed measured against the real game: no criterion uses the video's pixels (its camera zoom is not
  known); the frames are for the look only.

# Acceptance criteria
- **AC1** Source: `cannibal_female_facings` logs the extract root and its source (default or `exile.poeExtract`); the
  row (r2924), its ModelSizeMultiplier (100), `MonsterSegmentsKey` (`CannibalFemale`) and
  `Weapon1_ItemVisualIdentityKeys` (`Dagger1`, whose `AOFile2` is `Dagger1Held.ao`); the `.ao`, `.act`, `.sm`,
  `.smd`, skeleton, `.mat`, both texture paths and the dagger's `.ao`, `.sm` and `.smd` read; the body parts exported
  (exactly `arms03Shape`, `legs03Shape`, `skirt03Shape`, `torso03Shape`, `dagger`, read from the glTF's mesh names),
  the dagger's triangle count (**29**, the `.smd.json`'s 87 indices / 3) and bone (`R_Weapon`); for each of the six
  sheets the clip used, its `rig.amd` length in ms (idle 2866, walk 800, attack1 1333, flinch 666, soul_suck 1766,
  throw 1166), the `--step` (3) and the pixels per metre (80, within 0.5).
- **AC2** Sheets: `resources/poe/cannibal/` holds 6 `cannibal_female_*` sheets, each a PNG and a `.properties` file.
  `notes.txt` logs for each: PNG width and height, frame size, frame count, `updatesPerFrame`, `looping`, whether PNG
  height = 8 × frameHeight (true for all 6), and the anchor. Frame counts: idle **22 to 34**, walk **6 to 12**,
  attack **11 to 17**, flinch **5 to 10**, death **14 to 22**, throw **9 to 16** (reference "Limits worked out").
  Idle and walk `looping=true`, the four others `looping=false`.
- **AC3** The picture: `cannibal_female_facings.png` shows, on a plain dark background with a ground line per row:
  row 1 the male Cannibal (`resources/poe/cannibal/cannibal_male_walk`), row 2 the female Cannibal, eight figures each
  (the first walk frame in each facing, DOWN first, labelled), and row 3 the female's attack frame nearest the clip's
  contact (699 ms of 1333: frame index = round(0.524 × (frameCount − 1)), logged) in the eight facings, labelled. The
  dagger is drawn in her hand in rows 2 and 3 (the reviewer reads it in the picture).
- **AC4** Colour: `notes.txt` logs the colour texture's mean r,g,b and brightness over its painted pixels (alpha ≥ 128
  and not all three channels 8 or below), its count of pixels with alpha below 128, the 8 female walk figures' opaque
  pixels' (alpha ≥ 128) mean r,g,b and brightness, and the ratio "render brightness / texture brightness":
  **0.40 to 0.90**. Mean r minus mean b of the figures: **at least 12** (pale pink painted skin, red-brown skirt,
  reference F4). Share of the figures' opaque pixels that are flat light grey (max − min channel ≤ 10 and min
  channel ≥ 110): **at most 3 %** (no texture gutter drawn).
- **AC5** Size: `notes.txt` logs, for the female Cannibal, the male Cannibal and the Drowned
  (`resources/poe/zombie/zombie_walk1`), the opaque width and height of the tallest walk frame over all facings, and
  the ratios of the heights: female / Drowned **0.70 to 1.25**, female / male **0.65 to 1.05** (meshes 159.3, 181.5
  and 184.1 units tall, all ModelSizeMultiplier 100: reference "Limits worked out").
- **AC6** In the zone: `cannibal_female_in_zone.png` in The Twilight Strand shows the Marauder, a male Cannibal (walk
  sheet, LEFT facing), a female Cannibal on her walk sheet (LEFT facing) and a second female held on the AC3 attack
  frame (RIGHT facing), each 200 to 450 px from the player (anchor to anchor, logged), on one line through the player,
  no overlap between their opaque boxes (logged). `notes.txt` logs each sprite's opaque height and, read on **walk
  frame 0 in the LEFT facing of each sheet** (Scope 7, logged with the frame index), the female's height over the
  male's: **0.65 to 1.05**. `cannibal_male_in_zone` logs its Cannibal / Drowned ratio the same way (frame 0, LEFT),
  still within its own 0.80 to 1.35.
- **AC7** Once-only sheets: for the walking female of AC6, `notes.txt` logs the frame shown at the start, the middle
  and the end of the attack, flinch, throw and death (start 0, end = frameCount − 1, the middle between them), then the
  frame shown for 30 more updates after each end (the last frame, logged). `cannibal_female_death.png` shows her on her
  last death frame; that frame's opaque pixel count (counted on the sheet frame) is at least **30 %** of her first walk
  frame's in the same facing (both logged).
- **AC8** Speed: 16 female Cannibals next to the Marauder for 300 updates, 8 on the walk sheet and 8 on the idle sheet
  (one per facing each): average frame time under **16.7 ms**, no frame over **50 ms** (both logged); switching one
  female to another sheet on the game thread takes at most **50 ms** (logged per switch; sheets loaded before or off
  the game thread).

# Capture scenarios (registered in `ScenarioRegistry` from the code shared with spec 141, Scope 6)
- `cannibal_female_facings` (new): no zone needed. Plain dark background; the three rows of AC3; shoot
  `cannibal_female_facings.png`; log AC1, AC2, AC4 and AC5 (sheet measures read from the PNG sheets, game files from
  the extract root, parts from the exported glTF); stop.
- `cannibal_female_in_zone` (new): wait for The Twilight Strand. Place the Marauder, the male Cannibal and the two
  females on open sand as AC6 says (clear of weeds and driftwood, as spec 141 did); shoot
  `cannibal_female_in_zone.png`; then the 16 females of AC8; then play the walking female's attack, flinch, throw and
  death for AC7 and shoot `cannibal_female_death.png` on the death's last frame. Stop.
- `cannibal_male_facings`, `cannibal_male_in_zone` (existing, spec 141): now run from the shared code; the AC6 change
  above is the only change in their notes.

# Allowed differences
- Every female Cannibal wears the same body parts (the game picks one per group: Out of scope).
- No lighting, normal or specular maps: skin and dagger may look flatter and darker than in the game (the shared
  light keeps about 0.6 of a texture's brightness).
- The dagger is fixed to `R_Weapon` at the bone's rest pose, and the model is mirrored (`--mirror`) as for the male:
  the right hand is read from the bone names and the `.ao`'s attack sounds on `R_Weapon`, not from a table.
- The death sheet is `soul_suck` without its black soul, blood or decals; it is the only death the slice renders.
- The Cannibals stand on The Twilight Strand's sand in the captures (The Coast has no map yet).
- Sprite size follows the project's 80 px per metre (TODO R1, **unverified** against the real camera).
- Frame counts other than the reference's estimate, as long as AC2's ranges hold; sheet labels and figure order may
  differ from spec 141.
