---
id: 034-town-npc-sprites
title: Sprites for the town people Nessa, Tarkleigh and Bestel
todo_item: M01 [ART] Town NPC sprites: Nessa, Tarkleigh, Bestel
reference: 034-town-npc-sprites.md
scenarios: npc_sprites_facings, npc_sprites_in_zone
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Nessa, Tarkleigh and Bestel are drawn with their own models from the game files instead of the
Marauder placeholder `Npc` uses today. Each has one idle animation seen from 8 directions, made with
the same pipeline as the Drowned, Hillock and the Marauder (OD5, OD6: PoE's own models, rendered in
Blender).

# Scope
1. **Find the models.** The three NPCs are `Metadata/NPC/Act1/Nessa` (T:npcs r1, gender F),
   `Metadata/NPC/Act1/Tarkleigh` (r0, M) and `Metadata/NPC/Act1/Bestel` (r2, M). Each has an
   `.ao` file next to its `.ot` (`metadata/npc/act1/nessa.ao`, `tarkleigh.ao`, `bestel.ao`; listed
   with `poe_data_tools.exe ... list "metadata/npc/act1/*"`). Read the `.ao` (extract it into a new
   folder under `C:\Projects\poe-extract\out`, not into the game folder) to get the model (`.sm`
   / `.smd`), skeleton, textures and the idle animation. Note the paths in the summary.
2. **Export and render.** With the scripts in `C:\Projects\poe-extract\scripts` (`smd_to_gltf.py`,
   `ast_tracks.py`, `make_sprites.py`, `render_frames.py`; `trim_sheet.py` if needed): one glTF
   per NPC with the right texture, then one idle sheet per NPC, 8 directions (rows in `Facing`
   order, DOWN first), looping, 80 px per metre, camera 45° above the ground, 1 frame kept out of 3
   (the settings of the zombie and the Marauder). Keep one variant of each body part if the mesh
   holds several, as for the zombie. If a model carries a weapon or prop that is separate in the
   file (Tarkleigh's bow `tarkleighbow.ao`), leave it out unless it is a part of the same mesh.
3. **Files.** `resources/poe/npc/<name>_idle.png` + `.properties` (same keys as
   `resources/poe/hillock/hillock_idle_unarmed.properties`: `frameWidth`, `frameHeight`,
   `frameCount`, `anchorX`, `anchorY`, `updatesPerFrame`, `looping=true`), for `nessa`,
   `tarkleigh`, `bestel`. The feet sit at the anchor.
4. **Use in the game.** `Npc` (`src/Exile/Npc.java`) picks the sheet from its id (the last part of
   the T:npcs `Id`) and draws it instead of the Marauder placeholder; an id with no sheet (the
   Dying Exile, who lies down) keeps the placeholder. The brown placeholder tint is not applied to
   a real sheet. The name label, hover brightening, click area and talk window do not change.
   The click area is checked against the new sprite's height (a click on the head still counts).
5. **Scenarios.** Add `npc_sprites_facings` and `npc_sprites_in_zone` to
   `src/Exile/CaptureScenarios.java` (see below).

# Out of scope
- Walk, talk or gesture animations; the other Act 1 NPCs (Captain Fairgraves, the Dying Exile, the
  wounded prisoners, the doorman); the town map itself (Z01-MAP) and placing the NPCs in it (Z01-NPC).
- Changing the dialogue, shops or quest code.
- The other 6 classes' sprites.

# Acceptance criteria
- **AC1** `npc_sprites_facings.png`: three rows (Nessa, Tarkleigh, Bestel), eight figures each,
  one per facing, in the order DOWN, then turning one way round the compass; every figure is
  complete (head, both arms, legs; no missing or stretched limb), textured (not white, grey or
  black), standing with its feet on the ground, and the figures of one row are the same person
  from eight sides.
- **AC2** The three NPCs are recognisable as three different people: Nessa reads as a woman, the
  other two as men with different clothes/hair (Tarkleigh in armour, as in the reference).
- **AC3** `resources/poe/npc/` holds `nessa_idle`, `tarkleigh_idle` and `bestel_idle`, each a PNG
  and a `.properties` file; `notes.txt` logs for each sheet: frame size, frame count (at least 6),
  `updatesPerFrame`, 8 rows (PNG height = 8 × frameHeight), and the anchor.
- **AC4** Sizes are consistent with the other figures: in `npc_sprites_in_zone.png` an NPC stands
  next to the Marauder and a Drowned; `notes.txt` logs each sprite's opaque height in px, and
  the three NPCs are drawn at the same scale as the Marauder (80 px per metre, the game's model heights;
  corrected 2026-11-20: their idle heights may then be 0.85 to 1.30 times the Marauder's crouched idle, since
  the models are as tall as his but he crouches) (the Marauder
  is a large muscular man, so Bestel and Tarkleigh may be a little taller or shorter; Nessa not
  more than 1.0).
- **AC5** `npc_sprites_in_zone.png`: the three NPCs in a row in the Twilight Strand, near the
  player, each with its name label over its head, not overlapping the sprite's head; each plays
  its idle loop (`notes.txt` logs the frame index at update 0 and at update 30, different for each
  NPC) and none shows the brown placeholder tint.
- **AC6** Click and hover still work: `notes.txt` logs a simulated click on each NPC's head (the
  top of the sprite) and on its feet: both open the talk window for that NPC ("hit = true"); a
  click 150 px away hits nothing. The Dying Exile in `DyingExileScene` still draws lying down with
  the placeholder (screenshot of the existing scene, or a log "exile uses placeholder = true").
- **AC7** Speed: with the three NPCs on screen, the average frame time over 300 updates stays
  under 16.7 ms and no frame takes over 50 ms; loading the three sheets does not run on the game
  thread for longer than 50 ms in one frame (logged, like the zone's other sheets).
- **AC8** Earlier scenarios (`npc_menu`, `dying_exile`, and the quest-talk ones) still run to the
  end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `npc_sprites_facings`: no zone needed. Draw a plain dark background; for each of the three sheets
  draw its 8 rows' first frame (or the animation's frame 0 of each facing) side by side at the
  game's scale, labelled with the facing; shoot `npc_sprites_facings.png`; log each sheet's
  properties and opaque height; stop.
- `npc_sprites_in_zone`: wait for the Twilight Strand. Place Nessa, Tarkleigh and Bestel about
  250 px from the player in a row (reuse the helpers used by the `NpcMenu` scenario), the player
  facing them, a Drowned next to them for scale. Log the frame index at update 0 and update 30,
  the sprite heights, and the frame-time statistics over 300 updates. Shoot
  `npc_sprites_in_zone.png`. Then simulate the head, feet and far clicks of AC6 and log the result.
  Stop.

# Allowed differences
- The NPCs are not animated beyond their idle loop and show no lighting from the town.
- Sprite size and camera follow the project's settings (80 px per metre), not PoE's real camera.
- Hair, cloth and metal textures may look flatter than in the game (no normal or specular maps).
- A single idle animation may be the closest the model has to "standing" (any `idle` / `stand`
  clip of the `.ao` is fine).
- The sheets' file names and the exact figure order in the facing picture may differ.
