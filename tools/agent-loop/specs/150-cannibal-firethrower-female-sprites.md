---
id: 150-cannibal-firethrower-female-sprites
title: Sprites for the fire-throwing female Cannibal of The Coast, with her dagger and torch
todo_item: M06 Cannibals
completes_item: no
reference: 150-cannibal-firethrower-female-sprites.md
scenarios: cannibal_firethrower_female_facings, cannibal_firethrower_female_in_zone, cannibal_firethrower_male_facings
---

# Goal
Fifth slice of M06. Spec 147 made the sheets of the **male** fire-throwing Cannibal (T:monstervarieties r2967); this
slice makes the same for the **female** one, T:monstervarieties r2931 `Metadata/Monsters/Cannibal/CannibalFemaleThrowFire`
(reference F1). She uses the plain female Cannibal's model, texture and `.ao` (r2924, spec 142), stands in the
`.act`'s **torch stance** (`Stance` = `stance3`) and carries her dagger in the right hand and a torch in the left
(`Weapon1_ItemVisualIdentityKeys` `Dagger1`, `Weapon2_ItemVisualIdentityKeys` `ScavengerThrowTorch`). This slice makes
her idle, walk, attack, flinch, throw and death sheets only. Her numbers, AI, the thrown fire and the burning ground are
later M06 slices. It also takes one backlog line about the capture code (Scope 6).

# Scope
1. **Game files.** Everything is already in `C:\Projects\poe-extract\out\m05_cannibal\` (specs 142, 143, 147): the
   female's `metadata/monsters/cannibal/female_cannibal.ao`, `femalecannibal.act`,
   `art/models/monsters/cannibals/female/female_cannibal.sm`, `rig_c4833359.smd`, `rig.ast`, `rig.amd` and their JSON
   under `json/art/models/monsters/cannibals/female/`, the material `femalemergecnfemalemerge_specs.mat` and its colour
   texture (`tex/art/textures/monsters/cannibals/femalemerge_colour.png`), the dagger (spec 142's files:
   `dagger1held.ao`, `dagger1.sm`, `rig_b13a384e.smd`, `shardglasscns.mat`, `shardglass_colour.png`) and the torch
   (spec 143's files: `scavthrowtourch.ao`, `scavthrowtourch.fmt` + `.fmt.json`, `woodburncns.mat`,
   `tex/art/textures/environment/beach/woodburn_colour_dxt1.png`). Extract anything else into the same folder, PoE
   closed, never into the game folder. Write every path read in `notes.txt`.
2. **Which body.** Spec 142's four female parts: `arms03Shape`, `legs03Shape`, `skirt03Shape`, `torso03Shape`
   (`smd_to_gltf.py --parts`). r2931 names the same `Female_Cannibal.ao` as r2924 (reference F1).
3. **Two held items** (`smd_to_gltf.py --attach` given twice, as specs 143 and 147): the dagger (`rig_b13a384e.smd`,
   part `dagger`) on `R_Weapon` and the torch (`scavthrowtourch.fmt`, part `torch`) on `L_Weapon`, each with its own
   texture (`--part-texture`). Same `--mirror` and `--alpha-clip 0.5` as spec 142.
4. **Export and render** with `C:\Projects\poe-extract\scripts` and the settings and light of specs 142 and 147: 8
   directions (rows in `Facing` order, DOWN first), camera 45° above the ground, **80 px per metre** (ModelSizeMultiplier
   100), `--step 3`. Clips of `femalecannibal.act`'s `stance3` (reference F2): `idle` = `idle_torch_01` (Idle), `walk` =
   `walk_torch_01` (Run), `attack` = `attack_torch_01` (the first of Melee), `flinch` = `flinch_torch_01` (TakeHit),
   `throw` = `throw_torch` (Throw); `death` = `soul_suck` (stance3 sets no Death, so the default stance's first Death clip
   plays). `idle` and `walk` loop; the four others play once, each whole. Also render `walk_torch_01` and
   `attack_torch_01` **without the torch** (same export, dagger only) to
   `C:\Projects\poe-extract\out\m05_cannibal\sprites\cannibal_firethrower_female_notorch_<clip>.png` + `.properties`, as
   spec 147 did for the male, so the captures can find the torch's pixels.
5. **Files.** `resources/poe/cannibal/cannibal_firethrower_female_<anim>.png` + `.properties` for `idle`, `walk`,
   `attack`, `flinch`, `death`, `throw`, with the keys of `resources/poe/cannibal/cannibal_female_walk.properties`. No
   other file under `resources/poe/` changes.
6. **Capture code.** A new `test/scenarios/Spec150CannibalFireThrowerFemaleSprites.java` holds only her values and her
   two `register` lines, built with `Kind.of(...)` like `Spec147CannibalFireThrowerSprites.java` (with `.without("torch",
   ...)` naming the no-torch renders of Scope 4); the scenarios are the shared ones of `CannibalSpriteCaptures`.
   **Backlog (spec 147, claude-code): "The torch comparison needs the extra render
   cannibal_firethrower_male_notorch_* ... outside the repo. Without it Bare.load returns null and the counts are 0 (the
   note says 'found: false'). Document how to regenerate that render, or fail the scenario loudly when it is
   missing."** Do both: (a) a comment in `Spec147…` and in `Spec150…` gives the commands (scripts and arguments) that
   make that kind's no-torch renders; (b) when a no-item render is missing, `CannibalSpriteCaptures` writes a line
   starting `MISSING no-item render:` with the path and that kind's regenerate text, instead of only zero counts. When
   the render is found, the existing lines stay word for word the same. No `Monster` subclass, no `Cannibal.Variety`, no
   AI, no pack spawning.

# Out of scope
- Her numbers, her `Cannibal.Variety`, the thrown fire (`ScavengerThrowFire`, T:projectiles r568 `ScavengerFireMortar`),
  the burning ground (`ScavengerThrowFireGround`), packs: later M06 slices.
- The torch's flame, embers, glow (the material's `GlowAdd`) and light: with the fire slices. The torch is its wooden
  mesh and its grey-blue charred colour texture.
- `attack_torch_02`, `attack_torch_03`, `attack_torch_left_01`, `run_torch`, `run` (stance2), `soul_suck1`,
  `soul_suck2`, `taunt*`, the walk stance's slow-down (`StanceScavengerWalkFemale`).
- The death's black soul effect, blood particles and decals, weapon trails.
- The other body-part choices of T:monstersegments r25 `CannibalFemale`.
- Comparing her look with the real game: **no reference found** (reference "Pictures"). The slice is checked against
  the game files and against spec 142's female.
- BACKLOG 147 "the 'Stance stance3' text in the AC1 row line is hard-coded": her row line is written the same way.

# Acceptance criteria
- **AC1** Source: `cannibal_firethrower_female_facings` logs the extract root; the row (**r2931**,
  `Metadata/Monsters/Cannibal/CannibalFemaleThrowFire`), its ModelSizeMultiplier (**100**), `Stance` (**stance3**),
  `MonsterSegmentsKey` (`CannibalFemale`), `Weapon1_ItemVisualIdentityKeys` (`Dagger1`, `AOFile2` `Dagger1Held.ao`) and
  `Weapon2_ItemVisualIdentityKeys` (`ScavengerThrowTorch`, `AOFile2` `scavthrowtourch.ao`); the `.ao`
  (`Female_Cannibal.ao`), `.act` (`FemaleCannibal.act`), `.sm`, `.smd`, skeleton, `.mat`, body texture and the dagger's
  and torch's files read, all found; the parts exported (exactly `arms03Shape`, `legs03Shape`, `skirt03Shape`,
  `torso03Shape`, `dagger`, `torch`, read from the glTF's mesh names), each held item's bone (`dagger` `R_Weapon`,
  `torch` `L_Weapon`) and triangle count (dagger **29**, torch **90**); for each of the six sheets the clip used, its
  female `rig.amd` length in ms (idle_torch_01 **2866**, walk_torch_01 **800**, attack_torch_01 **1333**, flinch_torch_01
  **666**, soul_suck **1766**, throw_torch **1166**), its `--step` (3) and the pixels per metre (**80**, within 0.5).
- **AC2** Sheets: `resources/poe/cannibal/` holds 6 `cannibal_firethrower_female_*` sheets, each a PNG and a
  `.properties`. `notes.txt` logs for each: PNG width and height, frame size, frame count, `updatesPerFrame`, `looping`,
  whether PNG height = 8 × frameHeight (true for all 6), and the anchor. Frame counts: idle **22 to 34**, walk **6 to
  12**, attack **11 to 17**, flinch **5 to 10**, death **14 to 22**, throw **9 to 16** (reference "Limits worked out").
  `updatesPerFrame` **6** for all six. Idle and walk `looping=true`, the four others `looping=false`.
- **AC3** The picture: `cannibal_firethrower_female_facings.png` shows, on a plain dark background with a ground line per
  row: row 1 the plain female Cannibal (`cannibal_female_walk`, frame 0), row 2 the female fire-thrower (first walk frame
  in each facing, DOWN first, labelled), row 3 her attack frame nearest the clip's contact (699 ms of 1333: frame index =
  round(0.524 × (frameCount − 1)), logged), and rows 4 and 5 = rows 2 and 3 with the torch's visible pixels painted
  orange, each facing labelled with its count (as spec 147's picture).
- **AC4** The torch is there: `notes.txt` logs, for walk frame 0 and for the AC3 attack frame, the torch's visible
  pixels per facing (the sheet against the no-torch render of Scope 4, `found: true` for both renders). In each of the
  two frames, at least **6 of the 8** facings have **15 or more** torch pixels (reference "Limits worked out": the male
  logged 33 to 162 on walk frame 0 and 93 to 167 on the attack frame). No `MISSING no-item render:` line in her notes.
- **AC5** Colour: `notes.txt` logs the body colour texture's mean r,g,b and brightness over its painted pixels, its
  count of pixels with alpha below 128, the 8 fire-thrower walk-frame-0 figures' opaque pixels' mean r,g,b and
  brightness, and the ratio "render brightness / texture brightness": **0.40 to 0.90**. Mean r minus mean b of those
  figures: **at least 12** (spec 142's female logged 16.9). Share of their opaque pixels that are flat light grey (max −
  min channel ≤ 10 and min channel ≥ 110): **at most 3 %**.
- **AC6** Size: `notes.txt` logs, for the female fire-thrower, the plain female (`cannibal_female_*`) and the Drowned
  (`zombie_walk1`), the opaque width and height of the tallest walk frame over all facings, and for the fire-thrower and
  the plain female the tallest **idle** frame. Ratios: fire-thrower walk / female walk **0.90 to 1.60**; fire-thrower
  walk / Drowned **0.75 to 1.40**; fire-thrower idle / female idle **0.90 to 1.60** (same mesh and scale; the torch may
  stand above the head: reference "Limits worked out").
- **AC7** In the zone: `cannibal_firethrower_female_in_zone.png` in The Twilight Strand shows the Marauder, a plain
  female Cannibal (walk sheet, LEFT), a female fire-thrower on her walk sheet (LEFT) and a second one held on the AC3
  attack frame (RIGHT), each 200 to 450 px from the player (anchor to anchor, logged), no overlap between their opaque
  boxes (logged). Read on walk frame 0 in the LEFT facing of each sheet (frame index logged), the fire-thrower's opaque
  height over the plain female's: **0.90 to 1.60**.
- **AC8** Playback and speed: for the walking fire-thrower of AC7, `notes.txt` logs the frame shown at the start, middle
  and end of the attack, flinch, throw and death (start 0, end = frameCount − 1), then the frame shown for 30 more
  updates after each end (the last frame). `cannibal_firethrower_female_death.png` shows her on her last death frame; its
  opaque pixel count is at least **30 %** of her first walk frame's in the same facing (both logged). 16 fire-throwers
  next to the Marauder for 300 updates, 8 on walk and 8 on idle (one per facing each): average frame time under
  **16.7 ms**, no frame over **50 ms**; switching one to another sheet on the game thread takes at most **50 ms** (all
  logged). `cannibal_firethrower_male_facings`, replayed for this spec, logs the same lines as at the base commit, word
  for word apart from frame times, ms timings and the extract root's path, and no `MISSING` line.

# Capture scenarios (registered from `Spec150CannibalFireThrowerFemaleSprites`, run by `CannibalSpriteCaptures`)
- `cannibal_firethrower_female_facings` (new): no zone needed. Plain dark background; the five rows of AC3; shoot
  `cannibal_firethrower_female_facings.png`; log AC1, AC2, AC4, AC5 and AC6 (sheet measures from the PNG sheets, game
  files from the extract root, parts from the exported glTF); stop.
- `cannibal_firethrower_female_in_zone` (new): wait for The Twilight Strand. Place the Marauder, the plain female and the
  two fire-throwers on open sand as AC7 says (clear of weeds and driftwood); shoot
  `cannibal_firethrower_female_in_zone.png`; then the 16 fire-throwers of AC8's speed check; then play the walking one's
  attack, flinch, throw and death and shoot `cannibal_firethrower_female_death.png` on the death's last frame. Stop.
- `cannibal_firethrower_male_facings` (spec 147), existing: replayed for AC8's last sentence.

# Allowed differences
- She wears spec 142's body parts (the game picks one per group: Out of scope).
- The torch is an unlit grey-blue charred stick: no flame, embers, glow or light (Out of scope). No lighting, normal or
  specular maps.
- Dagger and torch are fixed to `R_Weapon` / `L_Weapon` at the bones' rest pose, the model mirrored as for spec 142's
  female (reference F3: the hands are read from the `.ao`'s sound bones, not from a table). The torch stays in her hand
  through the whole `throw_torch` sheet (the thrown driftwood is a later slice's projectile).
- The death sheet is `soul_suck` without its soul, blood or decals.
- She stands on The Twilight Strand's sand in the captures.
- Sprite size follows the project's 80 px per metre (TODO R1, **unverified** against the real camera).
- Frame counts other than the reference's estimate, as long as AC2's ranges hold; labels and figure order may differ
  from specs 142 and 147.
