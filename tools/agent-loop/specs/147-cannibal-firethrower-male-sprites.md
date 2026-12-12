---
id: 147-cannibal-firethrower-male-sprites
title: Sprites for the fire-throwing male Cannibal of The Coast, with his club and torch
todo_item: M06 Cannibals
completes_item: no
reference: 147-cannibal-firethrower-male-sprites.md
scenarios: cannibal_firethrower_male_facings, cannibal_firethrower_male_in_zone, cannibal_male_facings, cannibal_fireeater_in_zone
---

# Goal
Fourth slice of M06. The Coast's cannibal packs also hold the "ThrowFire" Cannibals, which throw burning driftwood
(T:monstervarieties r2967 `CannibalMaleThrowFire`, r2931 `CannibalFemaleThrowFire`; reference F1). They use the same
model, texture and `.ao` as the plain male and female Cannibals, but stand in the `.act`'s **torch stance**
(`Stance` = `stance3`) and carry a torch in the off hand (`Weapon2_ItemVisualIdentityKeys` `ScavengerThrowTorch`).
Before they can fight, they need their own sheets. This slice makes the art of the **male** fire-thrower only (r2967):
spec 141's male body, the club in his right hand, the torch in his left, with the torch stance's idle, walk, attack,
flinch and throw clips and the death clip. His numbers, AI, the thrown fire and burning ground are later M06 slices,
and so is the female fire-thrower (r2931). This slice also takes one backlog line about the shared capture code (Scope 6).

# Scope
1. **Game files.** Everything is already in `C:\Projects\poe-extract\out\m05_cannibal\` (specs 141 and 143): the
   male's `male_cannibal.ao`, `malecannibal.act`, `male_cannibal.sm`, `rig_101b0b2d.smd`, `rig.ast`, `rig.amd` and
   their JSON, the material `malemergecnmalemerge_specs.mat` and its colour texture
   (`tex/art/textures/monsters/cannibals/malemerge_colour.png`), the club (spec 141's files) and the torch (spec 143's
   files: `scavthrowtourch.ao`, `scavthrowtourch.fmt` + `.fmt.json`, `woodburncns.mat`,
   `tex/art/textures/environment/beach/woodburn_colour_dxt1.png`). Extract anything else the export needs into the
   same folder, PoE closed, never into the game folder. Write every path read in `notes.txt`.
2. **Which body.** The same four parts as spec 141's male: `arms02Shape`, `legs02Shape`, `skirt02Shape`,
   `torso02Shape` (`smd_to_gltf.py --parts`). r2967 names the same `Male_Cannibal.ao` as r2964 (reference F1), so the
   fire-thrower looks like the plain male apart from the torch and the stance.
3. **Two held items.** As spec 143 did (`smd_to_gltf.py --attach` given twice): the club (`CannibalClub.fmt`, part
   `club`) on `R_Weapon` and the torch (`scavthrowtourch.fmt`, part `torch`) on `L_Weapon`, each with its own texture
   (`--part-texture`). Same `--mirror` and `--alpha-clip 0.5` as specs 141, 142 and 143.
4. **Export and render** with `C:\Projects\poe-extract\scripts` and the settings and light of spec 141: 8 directions
   (rows in `Facing` order, DOWN first), camera 45° above the ground, **80 px per metre** (ModelSizeMultiplier 100, no
   scale line in the `.ao`), `--step 3`. Clips: the torch stance (`stance3`) of `malecannibal.act` (reference F2):
   `idle` = `idle_torch_01` (Idle), `walk` = `walk_torch_01` (Run), `attack` = `attack_torch_01` (the first of
   Melee), `flinch` = `flinch_torch_01` (TakeHit), `throw` = `throw_torch` (Throw); `death` = `soul_suck` (stance3
   does not set Death, so the default stance's first Death clip plays). `idle` and `walk` loop; the four others play
   once, each whole.
5. **Files.** `resources/poe/cannibal/cannibal_firethrower_male_<anim>.png` + `.properties` for `idle`, `walk`,
   `attack`, `flinch`, `death`, `throw`, with the keys of `resources/poe/cannibal/cannibal_male_walk.properties`. The
   existing `cannibal_male_*`, `cannibal_female_*` and `cannibal_fireeater_*` files are not changed.
6. **Capture code.** A new `test/scenarios/Spec147CannibalFireThrowerSprites.java` holds only this kind's values and
   its two `register` lines, like `Spec143CannibalFireEaterSprites.java`; the scenarios are the shared ones of
   `CannibalSpriteCaptures`. **Backlog (spec 143, claude-code): "Kind is a 16-field record built positionally in each
   Spec file; a small builder would make the Spec141/142/143 values easier to read."** Add a small builder (one named
   step per field, or a few grouped steps) to `CannibalSpriteCaptures.Kind` and build the `Kind` of `Spec141…`,
   `Spec142…`, `Spec143…` and `Spec147…` with it. The kinds' values do not change. No `Monster` subclass, no
   `Cannibal.Variety`, no AI, no pack spawning.

# Out of scope
- The female fire-thrower (r2931; its stance3 clips are the female rig's): the next slice.
- The fire-thrower's numbers, its `Cannibal.Variety`, the thrown fire (`ScavengerThrowFire`, T:projectiles r568
  `ScavengerFireMortar`) and the burning ground (`ScavengerThrowFireGround`), packs: later M06 slices.
- The torch's flame, embers and glow (the material's `GlowAdd` emissive texture) and any light it casts (BACKLOG 143
  claude-look "add the torch's flame and glow"): with the fire slices. The torch is its wooden mesh and colour texture.
- `attack_torch_02`, `attack_torch_03`, `attack_torch_left_01`, `run` (stance2), `soul_suck1`, `soul_suck2`,
  `taunt*`, the walk stance's slow-down (`StanceScavengerWalkMale`).
- The death's black soul effect, blood particles and decals, weapon trails.
- Comparing his look with the real game: **no reference found** (reference "Pictures"). The slice is checked against
  the game files and against spec 141's male.
- The other body-part choices of T:monstersegments r28, and which skirt `male_cannibal.ao` really shows (reference F4).
- BACKLOG 143 claude-code "openSand falls through a list of CAST_PLACES": this kind has no looping cast sheet, so its
  scenarios do not use that path.

# Acceptance criteria
- **AC1** Source: `cannibal_firethrower_male_facings` logs the extract root and its source; the row (**r2967**,
  `Metadata/Monsters/Cannibal/CannibalMaleThrowFire`), its ModelSizeMultiplier (**100**), `Stance` (**stance3**),
  `Weapon1_ItemVisualIdentityKeys` (`CannibalMace_`) and `Weapon2_ItemVisualIdentityKeys` (`ScavengerThrowTorch`,
  whose `AOFile2` is `scavthrowtourch.ao`); the `.ao` (`Male_Cannibal.ao`), `.act` (`MaleCannibal.act`), `.sm`,
  `.smd`, skeleton, `.mat`, body and torch texture paths and the club's and torch's files read; the parts exported
  (exactly `arms02Shape`, `legs02Shape`, `skirt02Shape`, `torso02Shape`, `club`, `torch`, read from the glTF's mesh
  names), each held item's bone (`club` `R_Weapon`, `torch` `L_Weapon`) and the torch's triangle count (**90**); for
  each of the six sheets the clip used, its `rig.amd` length in ms (idle_torch_01 **3000**, walk_torch_01 **1000**,
  attack_torch_01 **1333**, flinch_torch_01 **666**, soul_suck **1833**, throw_torch **1166**), its `--step` (3) and
  the pixels per metre (**80**, within 0.5).
- **AC2** Sheets: `resources/poe/cannibal/` holds 6 `cannibal_firethrower_male_*` sheets, each a PNG and a
  `.properties`. `notes.txt` logs for each: PNG width and height, frame size, frame count, `updatesPerFrame`,
  `looping`, whether PNG height = 8 × frameHeight (true for all 6), and the anchor. Frame counts: idle **25 to 35**,
  walk **8 to 14**, attack **11 to 17**, flinch **5 to 10**, death **15 to 23**, throw **9 to 16** (reference "Limits
  worked out"). `updatesPerFrame` **6** for all six. Idle and walk `looping=true`, the four others `looping=false`.
- **AC3** The picture: `cannibal_firethrower_male_facings.png` shows, on a plain dark background with a ground line
  per row: row 1 the plain male Cannibal (`cannibal_male_walk`, frame 0), row 2 the fire-thrower (first walk frame in
  each facing, DOWN first, labelled), row 3 the fire-thrower's attack frame nearest the clip's contact (766 ms of
  1333: frame index = round(0.575 × (frameCount − 1)), logged) in the eight facings, labelled. In rows 2 and 3 the
  club is in one hand and the torch in the other (the reviewer reads it in the picture).
- **AC4** Colour: `notes.txt` logs, as spec 141 does, the colour texture's mean r,g,b and brightness over its painted
  pixels, its count of pixels with alpha below 128, the 8 fire-thrower walk-frame-0 figures' opaque pixels' mean
  r,g,b and brightness, and the ratio "render brightness / texture brightness": **0.40 to 0.90**. Mean r minus mean b
  of those figures: **at least 12** (the male's texture; spec 141's male logged 20.9). Share of their opaque pixels
  that are flat light grey (max − min channel ≤ 10 and min channel ≥ 110): **at most 3 %**.
- **AC5** Size: `notes.txt` logs, for the fire-thrower, the plain male (`cannibal_male_*`) and the Drowned
  (`zombie_walk1`), the opaque width and height of the tallest walk frame over all facings, and for the fire-thrower
  and the plain male the tallest **idle** frame over all facings. Ratios: fire-thrower walk / male walk **0.90 to
  1.60**; fire-thrower walk / Drowned **0.90 to 1.60**; fire-thrower idle / male idle **0.90 to 1.60** (same mesh at
  the same scale; the torch may be held above the head: reference "Limits worked out").
- **AC6** In the zone: `cannibal_firethrower_male_in_zone.png` in The Twilight Strand shows the Marauder, a plain male
  Cannibal (walk sheet, LEFT), a fire-thrower on his walk sheet (LEFT) and a second fire-thrower held on the AC3
  attack frame (RIGHT), each 200 to 450 px from the player (anchor to anchor, logged), no overlap between their
  opaque boxes (logged). `notes.txt` logs each sprite's opaque height and, read on walk frame 0 in the LEFT facing of
  each sheet (frame index logged), the fire-thrower's height over the plain male's: **0.90 to 1.60**.
- **AC7** Playback and speed: for the walking fire-thrower of AC6, `notes.txt` logs the frame shown at the start, the
  middle and the end of the attack, flinch, throw and death (start 0, end = frameCount − 1), then the frame shown for
  30 more updates after each end (the last frame). `cannibal_firethrower_male_death.png` shows him on his last death
  frame; that frame's opaque pixel count is at least **30 %** of his first walk frame's in the same facing (both
  logged). 16 fire-throwers next to the Marauder for 300 updates, 8 on walk and 8 on idle (one per facing each):
  average frame time under **16.7 ms**, no frame over **50 ms**; switching one to another sheet on the game thread
  takes at most **50 ms** (all logged).
- **AC8** Builder (Scope 6): `Spec141CannibalSprites.java`, `Spec142FemaleCannibalSprites.java`,
  `Spec143CannibalFireEaterSprites.java` and `Spec147CannibalFireThrowerSprites.java` build their `Kind` with the
  builder; none calls the record's 16-argument constructor (a reviewer reads the files). `cannibal_male_facings` and
  `cannibal_fireeater_in_zone`, replayed for this spec, log the same lines as at the base commit, word for word apart
  from frame times, ms timings and the extract root's path.

# Capture scenarios (registered from `Spec147CannibalFireThrowerSprites`, run by `CannibalSpriteCaptures`)
- `cannibal_firethrower_male_facings` (new): no zone needed. Plain dark background; the three rows of AC3; shoot
  `cannibal_firethrower_male_facings.png`; log AC1, AC2, AC4 and AC5 (sheet measures from the PNG sheets, game files
  from the extract root, parts from the exported glTF); stop.
- `cannibal_firethrower_male_in_zone` (new): wait for The Twilight Strand. Place the Marauder, the plain male and the
  two fire-throwers on open sand as AC6 says (clear of weeds and driftwood); shoot
  `cannibal_firethrower_male_in_zone.png`; then the 16 fire-throwers of AC7's speed check; then play the walking one's
  attack, flinch, throw and death for AC7 and shoot `cannibal_firethrower_male_death.png` on the death's last frame.
  Stop.
- `cannibal_male_facings` (spec 141) and `cannibal_fireeater_in_zone` (spec 143), existing: replayed for AC8.

# Allowed differences
- The fire-thrower wears spec 141's body parts (the game picks one per group: Out of scope).
- The torch is an unlit stick: no flame, embers, glow or light (Out of scope). No lighting, normal or specular maps.
- Club and torch are fixed to `R_Weapon` / `L_Weapon` at the bones' rest pose, the model mirrored as for the male
  (reference F3: which hand holds which is read from the bone names and the Fire-eater's `.ao`, not from a table). The
  torch stays in his hand through the whole `throw_torch` sheet (the thrown driftwood is a later slice's projectile).
- The death sheet is `soul_suck` without its soul, blood or decals.
- He stands on The Twilight Strand's sand in the captures (The Coast has no map yet).
- Sprite size follows the project's 80 px per metre (TODO R1, **unverified** against the real camera).
- Frame counts other than the reference's estimate, as long as AC2's ranges hold; sheet labels and figure order may
  differ from specs 141 and 143.
