---
id: 132-savage-crab-sprites
title: Sprites for the Savage Crab of The Coast in its three sizes
todo_item: M02 [ART] Crabs: Savage Crab (three sizes) and the four small crabs
completes_item: yes
reference: 132-savage-crab-sprites.md
scenarios: savage_crab_facings, savage_crab_in_zone
---

# Goal
The last slice of M02 (specs 129 and 130 made the four small crabs; spec 128, the same slice, was blocked by the
lint before any attempt). The Coast's crab packs (`Act1-CoastCrabs`) are mostly **Savage Crabs**, in three sizes:
small (T:monstervarieties r4607 `CrabParasiteSmallCoast_`, ModelSizeMultiplier 60), medium (r4614
`CrabParasiteMediumCoast`, 80) and large (r4621 `CrabParasiteLargeCoast`, 110). All three use one mesh, one rig and
one set of clips (reference F3-F5), so this slice renders that model three times, each at its own scale, into
idle, walk, attack, flinch and death sheets seen from 8 directions, with the pipeline of specs 037, 129 and 130.
Only art, shown in captures; the crabs' behaviour and numbers are M03.

# Scope
1. **Models.** The planner extracted the three `.ao`, both `.act`, `rig.amd`, `crabminusparasite.sm`,
   `rig_cb2f6b37.smd`, `rig.ast` and `crabparasitecns.mat` to `C:\Projects\poe-extract\out\m02_savagecrab\`
   (reference F3-F5). Extract the colour texture `Art/Textures/Monsters/CrabParasite/CrabParasite_colour_DXT1.dds`
   into the same folder (not into the game folder; PoE closed). Write every path read in `notes.txt`.
2. **Export and render** with `C:\Projects\poe-extract\scripts` (`smd_to_gltf.py`, `ast_tracks.py`,
   `make_sprites.py`, `render_frames.py`; `trim_sheet.py` if needed) with the settings and light specs 129 and 130
   used: 8 directions (rows in `Facing` order, DOWN first), camera 45° above the ground. One render per size at
   `--pixels-per-metre` 48 (small), 64 (medium), 88 (large) = 80 × ModelSizeMultiplier / 100 (no scale in the
   `.ao` files). Clips: `idle` = `idle`, `walk` = `run` (both loop), `attack` = `attack`, `flinch` = `flinch`,
   `death` = `death` (play once). `--step 3` for all sheets but `death`, which uses `--step 6` (its clip is
   2666 ms; this keeps the largest sheet small).
3. **Files.** `resources/poe/savagecrab/savagecrab_<size>_<anim>.png` + `.properties` (`small`, `medium`,
   `large`; `idle`, `walk`, `attack`, `flinch`, `death`), with the keys of
   `resources/poe/kelpcrab/kelpcrab_walk.properties`, the anchor as `render_frames.py` sets it. Each size gets its
   own rendered sheets (no scaling in Java).
4. **Scenarios** in `test/scenarios/Spec132SavageCrabSprites.java`, registered in `ScenarioRegistry` as the others.
   Reuse `CrabSpriteCaptures` (specs 129, 130); extend it where it only knows pairs of crabs so it takes the three
   sizes. No `Monster` subclass, no AI, no pack spawning.
5. **BACKLOG line (spec 129, claude-code):** "The facings scenario reads the extracted game files through a
   hard-coded C:/Projects/poe-extract path in test code; make the root configurable if the project moves." Read the
   root from a system property `exile.poeExtract` (default `C:/Projects/poe-extract`), used by every crab capture,
   and log the root used and where it came from.

# Out of scope
- The crabs' life, damage, speed, attack, collision size, spawning and packs (M03); The Coast itself (Z02-MAP).
- The `death1`, `death2`, `death3` and `eat_01` clips; the parasite, Harbinger, Bleached, Enraptured, Bestiary,
  Royale and Delve variants (reference F6).
- The four small crabs' sheets (specs 129, 130) stay as they are; the BACKLOG lines about a brighter light for dark
  shells and the Coconut Crab's large death sheet are not taken (they touch those sheets).
- Comparing the crabs' look or size on screen with the real game: **no reference found** (reference F9: the
  only Coast video found would not download, the wikis refuse automated fetches). The look comes from the game's
  own model and texture.
- Any change to existing sheets (Drowned, Sand Spitter, Hillock, the four small crabs, NPCs, players).

# Acceptance criteria
- **AC1** Source: `savage_crab_facings` logs the extract root used and its source (default or `exile.poeExtract`);
  per size the row (r4607 / r4614 / r4621), its ModelSizeMultiplier (60 / 80 / 110), the `.ao` and `.act` read, the
  mesh (`.sm`, `.smd`), skeleton, `.mat` and texture paths, "no scale in the .ao", the clip used for each of the five
  sheets with its `rig.amd` length in ms (idle 2000, run 700, attack 1000, flinch 500, death 2666), the `--step`
  used per sheet, and the `--pixels-per-metre` used: 48, 64 and 88, each within 0.5.
- **AC2** Sheets: `resources/poe/savagecrab/` holds 15 sheets (3 sizes × 5), each a PNG and a `.properties` file.
  `notes.txt` logs for each of the 15: PNG width and height, frame size, frame count, `updatesPerFrame`, `looping`,
  whether PNG height = 8 × frameHeight (true for all 15), and the anchor. Frame counts: walk at least 5, attack at
  least 6, death at least 8, flinch at least 3, idle at least 1 (reference "Limits worked out"). Walk and idle
  `looping=true`; attack, flinch and death `looping=false`.
- **AC3** Colour: `savage_crab_facings.png` shows three rows (small, medium, large), eight figures each, the first
  walk frame in each facing (DOWN first, labelled), drawn at the sheets' own size on a plain dark background with a
  ground line per row. `notes.txt` logs, as spec 130's "AC3 colour" lines do: the colour texture's mean r,g,b and
  brightness (painted pixels), the 24 figures' opaque pixels' (alpha ≥ 128) mean r,g,b and brightness per size, and
  per size the ratio "render brightness / texture brightness": **between 0.40 and 0.90 for all three**. Per figure
  it logs the share of opaque pixels that are near white, grey or black (all three channels within 12 of each
  other, and all below 40 or all above 215): **at most 75 %** for each of the 24; and whether the anchor point lies
  inside the figure's opaque box (true for all 24).
- **AC4** Sizes: `notes.txt` logs per size the opaque width and height (px) of the widest and of the tallest walk
  frame over all facings. The widest is **74.9 to 226.5 px (small), 99.9 to 302.0 px (medium), 137.4 to 415.3 px
  (large)**. The ratios medium / small and large / small of both the widest width and the tallest height are
  logged and lie within 10 % of 1.333 and 1.833 (one mesh rendered at 64/48 and 88/48: reference "Limits worked
  out").
- **AC5** `savage_crab_in_zone.png`: in The Twilight Strand, the Marauder, a Drowned (its own sheet) and one crab of
  each size (walk sheet, all three in the LEFT facing) placed around the player, each 200 to 450 px from the player
  (anchor to anchor, logged), no overlap between their opaque boxes (logged). `notes.txt` logs each sprite's opaque
  height and each crab's height over the Drowned's: **small 0.25-1.29, medium 0.33-1.71, large 0.46-2.36**, and
  small < medium < large in height (logged true).
- **AC6** Once-only sheets: for the medium crab, `notes.txt` logs the frame shown at the start, the middle and the
  end of the attack and of the death (start 0, end = frameCount - 1, the middle between them), then the frame shown
  for 30 more updates after the end (the last frame, logged). `savage_crab_death.png` shows the medium crab on its
  last death frame: its opaque pixel count, counted on that sheet frame, is at least 30 % of its first walk frame's
  in the same facing (both logged: still drawn, not vanished).
- **AC7** Speed: 24 crabs (8 per size, one per facing, walk sheet, animating in place) next to the Marauder for 300
  updates: average frame time under 16.7 ms, no frame over 50 ms (both logged); switching one crab to another sheet
  on the game thread takes at most 50 ms (logged per switch; sheets loaded before or off the game thread).

# Capture scenarios (add them in `test/scenarios/Spec132SavageCrabSprites.java` and register them in `ScenarioRegistry`)
- `savage_crab_facings` (new): no zone needed. Plain dark background; three rows of eight first walk frames as the
  third criterion says; shoot `savage_crab_facings.png`; log the first four criteria; stop.
- `savage_crab_in_zone` (new): wait for The Twilight Strand. Place the Marauder, a Drowned and the three crabs as the
  fifth criterion says (clear of weeds and driftwood, as spec 130 did); shoot `savage_crab_in_zone.png`; then the 24
  crabs for the speed criterion; then play the medium crab's attack and death and shoot `savage_crab_death.png` on
  the death's last frame. Stop.

# Allowed differences
- No lighting, normal or specular maps: the shell may look flatter and darker than in the game (the shared light
  keeps about 0.6-0.8 of a texture's brightness, as for the four small crabs).
- Sprite size follows the project's 80 px per metre (TODO R1, **unverified** against the real camera), scaled by the
  table's ModelSizeMultiplier.
- The death sheet keeps 1 frame out of 6 (Scope 2), so it plays less smoothly than the others.
- A frame count other than the reference's estimate, as long as the second criterion's minima hold.
- The figure order and labels of the facings picture may differ from specs 129 and 130.
- Crabs in the zone are tinted with the zone's light, as the other monsters are.
