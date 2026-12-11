---
id: 129-kelp-shore-crab-sprites
title: Sprites for the Kelp Crab and the Shore Crab of The Coast
todo_item: M02 [ART] Crabs: Savage Crab (three sizes) and the four small crabs
completes_item: no
reference: 129-kelp-shore-crab-sprites.md
scenarios: kelp_shore_crab_facings, kelp_shore_crab_in_zone
---

# Goal
A slice of M02. The Coast's crab pack (`Act1-CoastCrabs`, T:monsterpackentries r4990-r4995) mixes the Savage Crab
with four small crabs. This slice takes two of them: the **Kelp Crab** (T:monstervarieties r6586,
`CrabKelp.ao`) and the **Shore Crab** (r6587, `CrabNimble.ao`). Each has its own mesh and rig (reference F4), so
each gets its own animation sheets, made from the game's model with the pipeline that made the Sand Spitter's
(spec 037): idle, walk, attack, flinch and death, each seen from 8 directions. Only art, shown in captures; the
crabs' behaviour and numbers are M03. The Savage Crab (spec 128, blocked by the lint) and the Coconut and Spider
Crabs are other slices of M02.

# Scope
1. **Models.** The planner already extracted the `.ao`, `.act`, `rig.amd` and `.sm` files to
   `C:\Projects\poe-extract\out\m02_smallcrabs\` (reference F4-F6). Extract what is still missing into the same
   folder (not into the game folder; PoE closed): for the Kelp Crab `art/models/pet/crab-kelp/rig_4ced6757.smd`,
   `rig.ast` and the textures its `.mat` names (`Art/Textures/Pet/Crabs/KelpcrabcKelpcrab_nomalnKelpcrab_specolars.mat`);
   for the Shore Crab `art/models/pet/crab-nimble/rig_a5c5c2c1.smd`, `rig.ast` and the textures of
   `Art/Textures/Pet/Crabs/NimblespraycrabcNS.mat`. Write every path read in `notes.txt`.
2. **Export and render** with `C:\Projects\poe-extract\scripts` (`smd_to_gltf.py`, `ast_tracks.py`,
   `make_sprites.py`, `render_frames.py`; `trim_sheet.py` if needed), with the Sand Spitter's settings: 8
   directions (rows in `Facing` order, DOWN first), camera 45° above the ground, `--step 3`,
   `--pixels-per-metre 80` (ModelSizeMultiplier 100 for both, no scale in either `.ao`: reference F4, F7). Clips
   from the `.act` (reference F6): `idle` = `idle_01`, `walk` = `run_01` (both loop), `attack` = `attack_01`,
   `flinch` = `flinch_01`, `death` = `death_01` (play once).
3. **Files.** `resources/poe/kelpcrab/kelpcrab_<anim>.png` + `.properties` and
   `resources/poe/shorecrab/shorecrab_<anim>.png` + `.properties` (`idle`, `walk`, `attack`, `flinch`, `death`),
   with the keys of `resources/poe/sandspitter/sandspitter_walk.properties` (`frameWidth`, `frameHeight`,
   `frameCount`, `anchorX`, `anchorY`, `updatesPerFrame`, `looping`), the anchor as `render_frames.py` sets it.
4. **Scenarios** in `test/scenarios/Spec129KelpShoreCrabSprites.java`, registered in `ScenarioRegistry` as the
   others. Loading code for the capture may live in the scenario or a small helper; no `Monster` subclass, no AI,
   no pack spawning.

# Out of scope
- The crabs' life, damage, speed, attack, collision size, spawning and packs (M03); The Coast itself (Z02-MAP).
- The Savage Crab (r4607, r4614, r4621), the Coconut Crab (r6588) and the Spider Crab (r6589): other slices of M02.
- The `taunt_01` and `emerge_01` clips and the emerge effect the `.act` names.
- Bleached, bestiary and league variants (reference F3).
- Comparing the crabs' look or size on screen with the real game: **no reference found** (reference F9: video
  downloads stalled on 2026-12-11; the cached Coast footage shows no readable crab). The look comes from the game's
  own model and texture.
- Any change to existing sheets (Drowned, Sand Spitter, Hillock, NPCs, players).

# Acceptance criteria
- **AC1** Source: `kelp_shore_crab_facings` logs, per crab, the row (r6586 / r6587), its ModelSizeMultiplier (100),
  the `.ao` and `.act` read, the mesh (`.sm` and `.smd`), skeleton and texture paths, "no scale in the .ao", the
  clip used for each of the five sheets with its `.amd` length in ms, and the `--pixels-per-metre` used: 80 within
  0.5 for both.
- **AC2** Sheets: `resources/poe/kelpcrab/` and `resources/poe/shorecrab/` hold 5 sheets each, each a PNG and a
  `.properties` file. `notes.txt` logs for each of the 10: frame size, frame count, `updatesPerFrame`, `looping`,
  whether PNG height = 8 × frameHeight (true for all 10), and the anchor. Frame counts: walk, attack and death at
  least 6, flinch at least 3, idle at least 1. Walk and idle `looping=true`; attack, flinch and death
  `looping=false`.
- **AC3** `kelp_shore_crab_facings.png`: two rows (Kelp Crab, Shore Crab), eight figures each, the first walk frame
  in each facing (DOWN first, labelled), drawn at the game's scale on a plain dark background with a ground line per
  row. `notes.txt` logs per figure the share of its opaque pixels (alpha ≥ 128) that are near white, grey or black
  (all three channels within 12 of each other, and all below 40 or all above 215): at most 30 % for each of the 8
  Kelp Crab figures and at most 75 % for each of the 8 Shore Crab figures (its game texture is a dark brown:
  reference "Limits worked out"); and whether the anchor point lies inside the figure's opaque box (true for all 16).
- **AC4** Shape: `notes.txt` logs per crab the opaque width and height (px) of the widest and of the tallest walk
  frame over all facings. The widest is 44.6 to 134.9 px for the Kelp Crab and 74.8 to 180.5 px for the Shore
  Crab (each mesh's bounding box × 0.8 px per unit: reference "Limits worked out"), and the Shore Crab's widest is
  greater than the Kelp Crab's.
- **AC5** `kelp_shore_crab_in_zone.png`: in The Twilight Strand, the Marauder, a Drowned (its own sheet) and one crab
  of each kind (walk sheet, facing the player) in a row about 250 px from the player, no overlap between their
  opaque boxes (logged). `notes.txt` logs each sprite's opaque height; each crab's is between 0.25 and 1.2 times
  the Drowned's (reference "Limits worked out": about 0.5-0.8 expected).
- **AC6** Once-only sheets: for the Shore Crab, `notes.txt` logs the frame shown at the start, the middle and the
  end of the attack and of the death (start 0, end = frameCount - 1, the middle between them), then the frame shown
  for 30 more updates after the end (the last frame, logged). `kelp_shore_crab_death.png` shows the Shore Crab on
  its last death frame: its opaque pixel count is at least 30 % of its first walk frame's in the same facing
  (logged: still drawn, not vanished).
- **AC7** Speed: 16 crabs (8 per kind, one per facing, walk sheet, animating in place) next to the Marauder for 300
  updates: average frame time under 16.7 ms, no frame over 50 ms (both logged); switching one crab to another sheet
  on the game thread takes at most 50 ms (logged per switch; sheets loaded before or off the game thread).

# Capture scenarios (add them in `test/scenarios/Spec129KelpShoreCrabSprites.java` and register them in `ScenarioRegistry`)
- `kelp_shore_crab_facings` (new): no zone needed. Plain dark background; two rows of eight first walk frames as
  in the third criterion; shoot `kelp_shore_crab_facings.png`; log the first four criteria; stop.
- `kelp_shore_crab_in_zone` (new): wait for The Twilight Strand. Place the Marauder, a Drowned and the two crabs as
  in the fifth criterion; shoot `kelp_shore_crab_in_zone.png`; then the 16 crabs for the speed criterion; then play
  the Shore Crab's attack and death and shoot `kelp_shore_crab_death.png` on the death's last frame. Stop.

# Allowed differences
- No lighting, normal or specular maps: the shells may look flatter than in the game.
- Sprite size follows the project's 80 px per metre (TODO R1, **unverified** against the real camera).
- The figure order and labels of the facings picture may differ from the Sand Spitter's.
- A frame count other than the reference's estimate (length / 100 ms), as long as AC2's minima hold (the `.ast`
  may hold a clip shorter or longer than the `.amd` says).

## Spec changes
- 2026-12-11: AC3: near white/grey/black share "at most 30 % for each of the 16 figures" -> "at most 30 % for each of the 8 Kelp Crab figures, at most 75 % for each of the 8 Shore Crab figures". Why: the Shore Crab's own texture (`Nimblespraycrab_colour.dds`) averages 76,64,48 (brightness 62.8) and Scope 2's shared Sand Spitter render keeps about 0.61 of it, so the render averages 44,39,33, at the 40 "near black" line, and the 8 figures measured 32.1-59.8 % (about 50 % expected); 50 % with about 50 % room is 75 %, still well under the near 100 % of an untextured or black render.
