---
id: 128-savage-crab-sprites
title: Sprites for the Savage Crab of The Coast in its three sizes
todo_item: M02 [ART] Crabs: Savage Crab (three sizes) and the four small crabs
completes_item: no
reference: 128-savage-crab-sprites.md
scenarios: savage_crab_facings, savage_crab_in_zone
---

# Goal
First slice of M02. The Coast's crab packs (`Act1-CoastCrabs`, TODO R4) are Savage Crabs in three sizes:
small (T:monstervarieties r4607 `CrabParasiteSmallCoast_`), medium (r4614 `CrabParasiteMediumCoast`) and large
(r4621 `CrabParasiteLargeCoast`). This slice gives them their own animation sheets, made from the game's model
with the pipeline that made the Drowned's, Hillock's and the Sand Spitter's (spec 037): idle, walk, attack,
flinch and death, each seen from 8 directions, at each size's own scale. Only art, shown in captures; the crabs'
behaviour and numbers are M03, the four small crabs (Kelp, Shore, Coconut, Spider) the next slice of M02.

# Scope
1. **Find the models.** Extract the three `.ao` files the rows name into a new folder under
   `C:\Projects\poe-extract\out` (not into the game folder): small `Metadata/Monsters/CrabParasite/CrabNoParasite/
   CrabNoParasite.ao`, medium `.../CrabNoParasiteMedium.ao`, large `.../CrabNoParasiteLarge.ao`; their `.act`
   files are `CrabNoParasite.act` (small and medium) and `CrabNoParasiteLarge.act` (large). Read from them the
   mesh (expected under `art/models/monsters/crabparasite/`: `crabminusparasite.sm` or `crabminusparasite02.sm`,
   **unverified**), the skeleton (`rig.ast` / `rig.amd` / a `rig_*.smd` there), the textures, any scale the `.ao`
   sets, and the animation clips. Write the paths in `notes.txt` (AC1). No parasite, Harbinger, Bleached,
   Enraptured, Bestiary or Royale variant (reference F2).
2. **Export and render** with `C:\Projects\poe-extract\scripts` (`smd_to_gltf.py`, `ast_tracks.py`,
   `make_sprites.py`, `render_frames.py`; `trim_sheet.py` if needed), with the Sand Spitter's settings: 8
   directions (rows in `Facing` order, DOWN first), camera 45° above the ground, 1 frame kept out of 3. **Scale:**
   each size is rendered at `--pixels-per-metre` = 80 × its row's `ModelSizeMultiplier` / 100 (small 48, medium
   64, large 88; reference F3), times any scale its `.ao` sets (logged; 1 when none). Sheets: `idle`, `walk`
   (looping), `attack` (plays once), `flinch`, `death` (play once), from the closest clip of the `.act` (say which).
3. **Files.** `resources/poe/savagecrab/savagecrab_<size>_<anim>.png` + `.properties` (`small`, `medium`,
   `large`), with the keys of `resources/poe/sandspitter/sandspitter_walk.properties` (`frameWidth`,
   `frameHeight`, `frameCount`, `anchorX`, `anchorY`, `updatesPerFrame`, `looping`). The feet (where the legs meet
   the ground) sit at the anchor. When two sizes use the same mesh, they still get their own sheets (rendered at
   their own scale, not scaled in Java).
4. **Scenarios** in `test/scenarios/Spec128SavageCrabSprites.java`, registered as the others. Loading code for
   the capture may live in the scenario or a small helper; no `Monster` subclass, no AI, no pack spawning.

# Out of scope
- The crabs' life, damage, speed, attack, collision size (`ObjectSize`), spawning and packs (M03); The Coast
  itself (Z02-MAP).
- The four small crabs, Kelp, Shore, Coconut and Spider Crab (T:monstervarieties r6586-r6589, their own
  `Metadata/Monsters/CrabMonsters/*.ao`): the next slice of M02.
- Comparing the crabs' look or size on screen with the real game: **no reference found**. YouTube downloads
  failed on 2026-12-11, and the cached Coast frames (`EQYAeIBkVTA` 60-240-5 f010-f013) are too dark and small
  to read a crab (reference F6). The look comes from the game's own model and textures.
- Any change to existing sheets (Drowned, Sand Spitter, Hillock, NPCs, players).

# Acceptance criteria
- **AC1** Source: `savage_crab_facings` logs, per size, the row (r4607 / r4614 / r4621), its `ModelSizeMultiplier`
  (60 / 80 / 110), the `.ao` and `.act` read, the mesh, skeleton and texture paths found, the `.ao`'s own scale
  (or "none"), the clip used for each of the five sheets, and the `--pixels-per-metre` used. The px per metre
  equals 80 × multiplier / 100 × the `.ao` scale, within 0.5.
- **AC2** Sheets: `resources/poe/savagecrab/` holds 15 sheets (3 sizes × 5), each a PNG and a `.properties`
  file. `notes.txt` logs for each: frame size, frame count, `updatesPerFrame`, `looping`, PNG height =
  8 × frameHeight (true for all 15), and the anchor. Frame counts: walk at least 6, attack at least 6, death at
  least 6, flinch at least 3, idle at least 1. Walk and idle `looping=true`; attack, flinch, death `looping=false`.
- **AC3** `savage_crab_facings.png`: three rows (small, medium, large), eight figures each, the first walk frame
  in each facing (DOWN first, labelled), drawn at the game's scale on a plain dark background with a ground line
  per row. `notes.txt` logs per figure the share of its opaque pixels (alpha ≥ 128) that are near white, grey or
  black (all channels within 12 of each other and below 40 or above 215): at most 30 % for every figure
  (textured, not a blank mesh), and whether the anchor point lies inside the figure's opaque box (true for every
  figure: the anchor is the model's ground origin, under its body; reference "Limits worked out").
- **AC4** Sizes: `notes.txt` logs per size the opaque height and width (px, the tallest and widest frame of the
  walk sheet in any facing). small < medium < large in both. When AC1 shows the three sizes use the same mesh,
  the height ratios medium / small and large / small are within 10 % of 80 / 60 = 1.33 and 110 / 60 = 1.83 (the
  multipliers' ratios; reference F4); when the meshes differ, the ratios are logged beside 1.33 and 1.83 only.
- **AC5** `savage_crab_in_zone.png`: in The Twilight Strand, the Marauder, a Drowned (its own sheet) and one crab
  of each size (walk sheet, facing the player) in a row about 250 px from the player, no overlap between their
  opaque boxes (logged). `notes.txt` logs each sprite's opaque height; the large crab's is between 0.3 and 1.2
  times the Drowned's (reference F5).
- **AC6** Once-only sheets: for the medium crab, `notes.txt` logs the frame shown at the start, the middle and the
  end of the attack and of the death (start 0, end = frameCount - 1, the middle between them; then it stays on the
  last frame for 30 more updates: logged). `savage_crab_death.png` shows the medium crab on its last death frame:
  its opaque pixel count is at least 30 % of its first walk frame's (still drawn, not vanished).
- **AC7** Speed: 24 crabs (8 per size, one per facing, walk sheet, animating in place) next to the Marauder for
  300 updates: average frame time under 16.7 ms, no frame over 50 ms; switching one crab to another sheet on the
  game thread takes at most 50 ms (logged per switch, sheets loaded before or off the game thread).

# Capture scenarios (add them in `test/scenarios/Spec128SavageCrabSprites.java` and register them in `ScenarioRegistry`)
- `savage_crab_facings` (new): no zone needed. Plain dark background; three rows of eight first walk frames as in
  AC3; shoot `savage_crab_facings.png`; log AC1, AC2, AC3 and AC4; stop.
- `savage_crab_in_zone` (new): wait for The Twilight Strand. Place the Marauder, a Drowned and the three crabs as
  in AC5; shoot `savage_crab_in_zone.png`; then the 24 crabs for AC7; then play the medium crab's attack and death
  (AC6) and shoot `savage_crab_death.png` on the death's last frame. Stop.

# Allowed differences
- No lighting, normal or specular maps: the shell may look flatter than in the game.
- A different clip name for idle / walk / attack when the `.act` has no exact match (logged, AC1). The Coast rows'
  base type is `CrabNoParasiteNoIdle`: if the `.act` has no idle clip, the idle sheet is the walk clip's first
  frame held (one frame, `looping=true`), logged as such.
- Sprite size follows the project's 80 px per metre (TODO R1, **unverified** against the real camera), scaled by
  the table's multiplier.
- The figure order and labels of the facings picture may differ from the Sand Spitter's.
