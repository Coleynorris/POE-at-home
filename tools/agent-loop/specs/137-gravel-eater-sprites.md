---
id: 137-gravel-eater-sprites
title: Sprites for the Gravel Eater of The Coast, with its rise out of the sand
todo_item: M04 Coast Drowned and Gravel Eaters
completes_item: no
reference: 137-gravel-eater-sprites.md
scenarios: gravel_eater_facings, gravel_eater_in_zone
---

# Goal
Second slice of M04 (spec 131 made the Coast's Drowned). The Coast's other M04 monster is the **Gravel Eater**
(T:monstervarieties r531 `Metadata/Monsters/SandSpitterEmerge/SandSpitterEmergeStandard`, pack
`Act1-SandspitterEmerge`, T:monsterpacks r4). It lies hidden in the sand and rises out of it when the player comes
near. Its model is the Strand's Sand Spitter mesh and rig (the same `rig_8aace235.smd`, `rig.ast`, `rig.amd`) with
another texture (`sandspitter3_colour.dds`, a grey stone shell) and one more clip, `emerge` (1000 ms): reference
F1-F5. This slice only makes the art: its idle, walk, attack, flinch and death sheets, and an **emerge** sheet in
which the body below the ground is cut away, so its first frame is the hidden monster and its last the monster
standing. The Gravel Eater's numbers, hiding, waking, spitting and packs are the next slice of M04.

# Scope
1. **Game files.** The planner extracted to `C:\Projects\poe-extract\out\m04_graveleater\`: `sandspitter3.ao`
   (`metadata/monsters/sandspitters/`), `sandspitter3.act` and `sandspitteremerge.ot`
   (`metadata/monsters/sandspitteremerge/`), `rig.amd`, `sandspitter3.sm` and `sandspitter1.sm`
   (`art/models/monsters/sandspitter/`), and the colour texture as PNG
   (`tex/art/textures/monsters/sandspitter3_colour.png`). Extract what else the export needs (the
   `sandspitter3csandspitter2ns.mat`; `rig_8aace235.smd` and `rig.ast` are already in
   `C:\Projects\poe-extract\out\sandspitter\`) into the same `m04_graveleater` folder, PoE closed, never into the game
   folder. Write every path read in `notes.txt`.
2. **Export and render** with `C:\Projects\poe-extract\scripts` (`smd_to_gltf.py`, `ast_tracks.py`,
   `make_sprites.py`, `render_frames.py`; `trim_sheet.py` if needed) with the settings and light the Strand's Sand
   Spitter used (spec 037): 8 directions (rows in `Facing` order, DOWN first), camera 45° above the ground, 80 px per
   metre (ModelSizeMultiplier 100, no scale line in the `.ao`), `--step 3`. The glTF carries the Gravel Eater's
   texture (`sandspitter3_colour`), not the Strand's. Clips (the `.act`'s names): `idle` = `idle`, `walk` = `run` (both
   loop), `attack` = `attack1` (SpellProjectile), `flinch` = `flinch`, `death` = `death`, `emerge` = `emerge` (play
   once). The `death` clip is 15 866 ms: keep its first 2 400 ms (24 frames), as the Strand's `sandspitter_death`
   sheet does.
3. **The ground cut.** Add an option to `make_sprites.py` / `render_frames.py` (name chosen by the implementer) that
   puts a holdout plane (Blender's holdout shader: it hides what is behind it and leaves the pixels transparent) at
   the model's ground height, the height its feet stand on in `idle`, large enough to cover every frame. Use it for
   the `emerge` sheet only. The emerge sheet keeps the anchor the other sheets get (the feet point of the ground at
   the monster's spot), so the monster rises at its own spot. The scripts' usage text describes the option.
4. **Files.** `resources/poe/graveleater/graveleater_<anim>.png` + `.properties` for `idle`, `walk`, `attack`,
   `flinch`, `death`, `emerge`, with the keys of `resources/poe/sandspitter/sandspitter_walk.properties`.
   `emerge` is `looping=false`. The Strand's `resources/poe/sandspitter/` sheets stay as they are.
5. **Scenarios** in `test/scenarios/Spec137GravelEaterSprites.java`, registered in `ScenarioRegistry` as the
   others. Reuse what `CrabSpriteCaptures` offers (sheet measures, figures, the root from `exile.poeExtract`) where it
   fits; extend it rather than copy it. No `Monster` subclass, no AI, no hiding logic, no pack spawning.

# Out of scope
- The Gravel Eater's life, damage, reach (50), speed, spit, hiding, waking distance, untargetable state and packs
  (M04's next slice), and its notes-only kind key.
- The clips `emerge_02`, `burrow`, `attack2`, `spray`, `spellbuff`, `taunt`, `strafe`, `death2`-`death5`.
- The emerge's sand particles (`sand_emerge_waves.pet`, `sand_emerge_dust.pet`) and the death dust and blood decals.
- The other Gravel Eater rows (r503, r530, r532, r533) and the Bestiary, boss and cold/lightning spitters.
- Any change to existing sheets (the Strand's Sand Spitter, crabs, Drowned, players, NPCs).
- Comparing the Gravel Eater's look, size on screen or the speed of its rise with the real game: **no reference
  found** (reference "Frames": both Coast videos found failed to download). Its look comes from the game's own mesh
  and texture; its size is measured against the project's own Sand Spitter (AC4, AC6).

# Acceptance criteria
- **AC1** Source: `gravel_eater_facings` logs the extract root and its source (default or `exile.poeExtract`); the
  row (r531), its ModelSizeMultiplier (100); the `.ao`, `.act`, `.sm`, `.smd`, skeleton, `.mat` and texture paths
  read; that `sandspitter3.sm` and `sandspitter1.sm` name the same `.smd` (`rig_8aace235.smd`) and the same bounding
  box (true); for each of the six sheets the clip used, its `rig.amd` length in ms (idle 1000, run 583, attack1
  1000, flinch 1000, death 15866, emerge 1000), the milliseconds kept (death 2400, the others the whole clip), the
  `--step` (3) and the pixels per metre (80, within 0.5); and whether the ground cut was used (emerge only: true for
  emerge, false for the five others).
- **AC2** Sheets: `resources/poe/graveleater/` holds 6 sheets, each a PNG and a `.properties` file. `notes.txt` logs
  for each: PNG width and height, frame size, frame count, `updatesPerFrame`, `looping`, whether PNG height = 8 ×
  frameHeight (true for all 6), and the anchor. Frame counts: idle **6 to 12**, walk **4 to 8**, attack **6 to 12**,
  flinch **6 to 12**, death **23 to 25**, emerge **6 to 12** (reference "Limits worked out"). Idle and walk
  `looping=true`, the four others `looping=false`.
- **AC3** Colour: `gravel_eater_facings.png` shows, on a plain dark background with a ground line per row: row 1 the
  Strand's Sand Spitter, row 2 the Gravel Eater, eight figures each (the first walk frame in each facing, DOWN first,
  labelled), and row 3 every frame of the Gravel Eater's emerge sheet in the LEFT facing, in order, numbered.
  `notes.txt` logs the colour texture's mean r,g,b and brightness over its painted pixels (a pixel is painted unless
  all three channels are 8 or below), the Gravel Eater figures' opaque pixels' (alpha ≥ 128) mean r,g,b and
  brightness, and the ratio "render brightness / texture brightness": **0.40 to 0.90**. It logs the same means for
  the 8 Sand Spitter figures and the difference per channel between the two rows: at least one channel differs by
  **8 or more** (the two textures differ: reference F3).
- **AC4** Same body: `notes.txt` logs, for the Gravel Eater and for the Strand's Sand Spitter, the opaque width and
  height of the widest and of the tallest walk frame over all facings, and the ratios Gravel Eater / Sand Spitter of
  the two: **0.90 to 1.10** for both (one mesh, one rig, one scale: reference F2).
- **AC5** The rise: for each of the 8 facings of the emerge sheet `notes.txt` logs the opaque pixel count of every
  frame, of the first idle frame of the same facing, and the opaque box (relative to the anchor) of the last emerge
  frame and of the first idle frame. In every facing: the first emerge frame's count is **at most 25 %** of the last
  emerge frame's; the last emerge frame's count is **0.60 to 1.60** times the first idle frame's; the bottom edge and
  the horizontal centre of the last emerge frame's box are within **20 px** of the first idle frame's. No emerge frame
  is cropped by its frame: the count of opaque pixels on the outer row and column of every emerge frame, logged per
  facing, is **0**.
- **AC6** In the zone: `gravel_eater_in_zone.png` in The Twilight Strand shows the Marauder, a Strand Sand Spitter
  and a Gravel Eater (both walk sheet, LEFT facing) and a second Gravel Eater on the **last** frame of its emerge
  sheet (LEFT facing), each 200 to 450 px from the player (anchor to anchor, logged), on one line through the player,
  no overlap between their opaque boxes (logged). `notes.txt` logs each sprite's opaque height and the Gravel Eater's
  height over the Sand Spitter's: **0.90 to 1.10**. `gravel_eater_hidden.png`, the same scene one shot earlier, shows
  the second Gravel Eater on the **first** frame of its emerge sheet; `notes.txt` logs its opaque pixel count in that
  frame and in the last one (the first at most 25 % of the last, as AC5).
- **AC7** Once-only sheets: for the walking Gravel Eater of AC6, `notes.txt` logs the frame shown at the start, the
  middle and the end of the emerge, the attack and the death (start 0, end = frameCount - 1, the middle between
  them), then the frame shown for 30 more updates after each end (the last frame, logged). `gravel_eater_death.png`
  shows it on its last death frame; that frame's opaque pixel count (counted on the sheet frame) is at least 30 % of
  its first walk frame's in the same facing (both logged).
- **AC8** Speed: 16 Gravel Eaters next to the Marauder for 300 updates, 8 on the walk sheet (one per facing) and 8
  playing the emerge sheet over and over (one per facing, restarted when it ends): average frame time under
  **16.7 ms**, no frame over **50 ms** (both logged); switching one Gravel Eater to another sheet on the game thread
  takes at most **50 ms** (logged per switch; sheets loaded before or off the game thread).

# Capture scenarios (add them in `test/scenarios/Spec137GravelEaterSprites.java` and register them in `ScenarioRegistry`)
- `gravel_eater_facings` (new): no zone needed. Plain dark background; the three rows of AC3; shoot
  `gravel_eater_facings.png`; log AC1 to AC5 (the sheet measures read from the PNG sheets, the game files from the
  extract root); stop.
- `gravel_eater_in_zone` (new): wait for The Twilight Strand. Place the Marauder, the Sand Spitter and the two Gravel
  Eaters on open sand as AC6 says (clear of weeds and driftwood, as specs 130 and 132 did); hold the second Gravel
  Eater on its first emerge frame and shoot `gravel_eater_hidden.png`; let its emerge play to the end and shoot
  `gravel_eater_in_zone.png`; then the 16 Gravel Eaters of AC8; then play the walking one's emerge, attack and death
  for AC7 and shoot `gravel_eater_death.png` on the death's last frame. Stop.

# Allowed differences
- No lighting, normal or specular maps: the shell may look flatter and darker than in the game (the shared light
  keeps about 0.6 of a texture's brightness, as for the Sand Spitter and the crabs).
- No sand burst, dust or waves when it rises (out of scope): the body simply comes up through the ground line.
- The death sheet ends after 2 400 ms of a 15 866 ms clip, as the Strand's Sand Spitter's does.
- The Gravel Eater stands on The Twilight Strand's sand in the captures (The Coast has no map yet).
- Sprite size follows the project's 80 px per metre (TODO R1, **unverified** against the real camera).
- A frame count other than the reference's estimate, as long as AC2's ranges hold.
- Sheet labels and figure order in the facings picture may differ from specs 037 and 132.
