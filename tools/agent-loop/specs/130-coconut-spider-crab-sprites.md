---
id: 130-coconut-spider-crab-sprites
title: Sprites for the Coconut Crab and the Spider Crab of The Coast
todo_item: M02 [ART] Crabs: Savage Crab (three sizes) and the four small crabs
completes_item: no
reference: 130-coconut-spider-crab-sprites.md
scenarios: coconut_spider_crab_facings, coconut_spider_crab_in_zone
---

# Goal
A slice of M02. The Coast's crab pack (`Act1-CoastCrabs`, T:monsterpackentries r4990-r4995) mixes the Savage Crab
with four small crabs. Spec 129 made the Kelp Crab and the Shore Crab. This slice takes the other two: the
**Coconut Crab** (T:monstervarieties r6588 `CrabCoconutCoast`, `CrabCoconut.ao`) and the **Spider Crab** (r6589
`CrabSpiderCoast`, `CrabSpider.ao`). Each has its own mesh and rig (reference F4), so each gets its own animation
sheets, made from the game's model with the pipeline that made the Sand Spitter's (spec 037) and the Kelp and Shore
Crabs' (spec 129): idle, walk, attack, flinch and death, each seen from 8 directions. Only art, shown in captures;
the crabs' behaviour and numbers are M03. The Savage Crab (spec 128, blocked by the lint) stays the last slice of
M02.

# Scope
1. **Models.** The planner already extracted the `.ao`, `.act`, `rig.amd` and `.sm` files to
   `C:\Projects\poe-extract\out\m02_smallcrabs\` (reference F4-F6). Extract what is still missing into the same
   folder (not into the game folder; PoE closed): for the Coconut Crab `art/models/pet/crab-coconut/rig_b1317d78.smd`,
   `rig.ast` and the textures its `.mat` names (`Art/Textures/Pet/Crabs/CoconutcrabcsCoconutcrab_nomaln.mat`); for
   the Spider Crab `art/models/pet/crab-spider/rig_13616337.smd`, `rig.ast` and the textures of
   `Art/Textures/Pet/Crabs/SpidercrabcsSpidercrab_nomaln.mat`. Write every path read in `notes.txt`.
2. **Export and render** with `C:\Projects\poe-extract\scripts` (`smd_to_gltf.py`, `ast_tracks.py`,
   `make_sprites.py`, `render_frames.py`; `trim_sheet.py` if needed), with the settings spec 129 used for the Kelp and
   Shore Crabs (the Sand Spitter's): 8 directions (rows in `Facing` order, DOWN first), camera 45° above the ground,
   `--step 3`, `--pixels-per-metre 80` (ModelSizeMultiplier 100 for both, no scale in either `.ao`: reference F1,
   F4). Clips from the `.act` (reference F6): `idle` = `idle_01`, `walk` = `run_01` (both loop), `attack` =
   `attack_01`, `flinch` = `flinch_01`, `death` = `death_01` (play once).
3. **Files.** `resources/poe/coconutcrab/coconutcrab_<anim>.png` + `.properties` and
   `resources/poe/spidercrab/spidercrab_<anim>.png` + `.properties` (`idle`, `walk`, `attack`, `flinch`, `death`),
   with the keys of `resources/poe/kelpcrab/kelpcrab_walk.properties` (`frameWidth`, `frameHeight`, `frameCount`,
   `anchorX`, `anchorY`, `updatesPerFrame`, `looping`), the anchor as `render_frames.py` sets it.
4. **Scenarios** in `test/scenarios/Spec130CoconutSpiderCrabSprites.java`, registered in `ScenarioRegistry` as the
   others. Reuse the measuring and loading code of `Spec129KelpShoreCrabSprites` (move shared parts into a small
   helper if both need them); no `Monster` subclass, no AI, no pack spawning.

# Out of scope
- The crabs' life, damage, speed, attack, collision size, spawning and packs (M03); The Coast itself (Z02-MAP).
- The Savage Crab (r4607, r4614, r4621): the last slice of M02. The Kelp and Shore Crabs' sheets stay as spec 129
  made them.
- BACKLOG lines of spec 129 about a lighter light for dark shells ("Optional: the Shore Crab sheets are dark ... a
  brighter shared light for all small crabs", and claude-look's "a slightly lighter Shore Crab render"): not taken.
  All four small crabs keep one shared light so they match each other; changing it would re-render spec 129's
  sheets, a third and fourth render in one session (Size rule).
- The `taunt_01`, `emerge_01`, `emerge_attack_01`, `double_hit_01`, `slam_01`, `run_02`, `happy` and `idle_relax`
  clips and the emerge effects the `.act` names; row r6590 `CrabCoconutEmerge`.
- Bleached, bestiary, rainbow and league variants (reference F3).
- Comparing the crabs' look or size on screen with the real game: **no reference found** (reference F9: video
  downloads stall this night; the cached Coast footage shows no readable crab). The look comes from the game's own
  model and texture.
- Any change to existing sheets (Drowned, Sand Spitter, Hillock, Kelp Crab, Shore Crab, NPCs, players).

# Acceptance criteria
- **AC1** Source: `coconut_spider_crab_facings` logs, per crab, the row (r6588 / r6589), its ModelSizeMultiplier (100),
  the `.ao` and `.act` read, the mesh (`.sm` and `.smd`), skeleton and texture paths, "no scale in the .ao", the clip
  used for each of the five sheets with its `.amd` length in ms, and the `--pixels-per-metre` used: 80 within 0.5 for
  both.
- **AC2** Sheets: `resources/poe/coconutcrab/` and `resources/poe/spidercrab/` hold 5 sheets each, each a PNG and a
  `.properties` file. `notes.txt` logs for each of the 10: frame size, frame count, `updatesPerFrame`, `looping`,
  whether PNG height = 8 × frameHeight (true for all 10), and the anchor. Frame counts: walk, attack and death at least
  6, flinch at least 3, idle at least 1. Walk and idle `looping=true`; attack, flinch and death `looping=false`.
- **AC3** Colour: `coconut_spider_crab_facings.png` shows two rows (Coconut Crab, Spider Crab), eight figures each, the
  first walk frame in each facing (DOWN first, labelled), drawn at the game's scale on a plain dark background with a
  ground line per row. `notes.txt` logs per crab, as spec 129's "AC3 colour" lines do: the colour texture's mean
  r,g,b and brightness (painted pixels, white gutters left out), the 8 figures' opaque pixels' (alpha ≥ 128) mean r,g,b
  and brightness, and their ratio "render brightness / texture brightness": **between 0.40 and 0.90 for both crabs**
  (spec 129 measured 0.60 and 0.61 with the same light: reference "Limits worked out"). Per figure it logs the share of
  opaque pixels that are near white, grey or black (all three channels within 12 of each other, and all below 40 or
  all above 215): **at most 75 %** for each of the 16; and whether the anchor point lies inside the figure's opaque box
  (true for all 16).
- **AC4** Shape: `notes.txt` logs per crab the opaque width and height (px) of the widest and of the tallest walk frame
  over all facings. The widest is **49.3 to 173.5 px for the Coconut Crab** and **74.9 to 244.3 px for the Spider
  Crab** (each mesh's bounding box × 0.8 px per unit: reference "Limits worked out"). Both widths are logged side by
  side (no order between them is required: spec 129's two crabs came out 85 and 80 px though their meshes differ by
  two thirds).
- **AC5** `coconut_spider_crab_in_zone.png`: in The Twilight Strand, the Marauder, a Drowned (its own sheet) and one
  crab of each kind (walk sheet, facing the player) in a row 200 to 350 px from the player (distances logged), no
  overlap between their opaque boxes (logged). `notes.txt` logs each sprite's opaque height; each crab's is between
  **0.30 and 1.60 times the Drowned's** (reference "Limits worked out": about 0.5-0.65 for the Coconut Crab and
  0.75-1.0 for the Spider Crab expected).
- **AC6** Once-only sheets: for the Spider Crab, `notes.txt` logs the frame shown at the start, the middle and the end
  of the attack and of the death (start 0, end = frameCount - 1, the middle between them), then the frame shown for 30
  more updates after the end (the last frame, logged). `coconut_spider_crab_death.png` shows the Spider Crab on its
  last death frame: its opaque pixel count is at least 30 % of its first walk frame's in the same facing (logged:
  still drawn, not vanished).
- **AC7** Speed: 16 crabs (8 per kind, one per facing, walk sheet, animating in place) next to the Marauder for 300
  updates: average frame time under 16.7 ms, no frame over 50 ms (both logged); switching one crab to another sheet on
  the game thread takes at most 50 ms (logged per switch; sheets loaded before or off the game thread).

# Capture scenarios (add them in `test/scenarios/Spec130CoconutSpiderCrabSprites.java` and register them in `ScenarioRegistry`)
- `coconut_spider_crab_facings` (new): no zone needed. Plain dark background; two rows of eight first walk frames as in
  the third criterion; shoot `coconut_spider_crab_facings.png`; log the first four criteria; stop.
- `coconut_spider_crab_in_zone` (new): wait for The Twilight Strand. Place the Marauder, a Drowned and the two crabs as
  in the fifth criterion; shoot `coconut_spider_crab_in_zone.png`; then the 16 crabs for the speed criterion; then play
  the Spider Crab's attack and death and shoot `coconut_spider_crab_death.png` on the death's last frame. Stop.

# Allowed differences
- No lighting, normal or specular maps: the shells may look flatter and darker than in the game (the shared light keeps
  about 0.6 of a texture's brightness, as for the Kelp and Shore Crabs).
- Sprite size follows the project's 80 px per metre (TODO R1, **unverified** against the real camera).
- The figure order and labels of the facings picture may differ from spec 129's.
- A frame count other than the reference's estimate (length / 100 ms), as long as AC2's minima hold (the `.ast` may
  hold a clip shorter or longer than the `.amd` says).
- Crabs in the zone are tinted with the zone's light, as the other monsters are.
