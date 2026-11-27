---
id: 037-sand-spitter-sprites
title: Sprites for the Sand Spitter, the crab-like monster of the Twilight Strand
todo_item: C01 [ART] Sand Spitter sprite sheets
reference: 037-sand-spitter-sprites.md
scenarios: sand_spitter_facings, sand_spitter_in_zone
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The Sand Spitter of The Twilight Strand has its own animation sheets, made from the game's model
with the same pipeline as the Drowned, Hillock and the town NPCs (OD5, OD6): idle, walk, attack
(the spit), flinch and death, each seen from 8 directions. This only adds art and shows it; the
monster's behaviour is item C02.

# Scope
1. **Find the model.** `Metadata/Monsters/SandSpitters/SandSpitter12` (T:monstervarieties r508,
   `MonsterTypesKey` `SandSpitterTwilightStrand`, `ModelSizeMultiplier` 100) lists
   `Metadata/Monsters/SandSpitters/SandSpitter1.ao`. Read that `.ao` (extract it into a new folder
   under `C:\Projects\poe-extract\out`, not into the game folder) to get the model
   (`art/models/monsters/sandspitter/sandspitter1.sm`, to be confirmed), skeleton
   (`rig.ast` / `rig.amd` or one of the `rig_*.smd`), textures and the animation names (its `.act`
   file `sandspitter1.act` lists them). Write the paths in the summary. If the mesh holds several
   variants of a part, keep one of each (as for the zombie). Do not use the `Slow`, cold, lightning,
   boss or Bestiary variants.
2. **Export and render.** With the scripts in `C:\Projects\poe-extract\scripts` (`smd_to_gltf.py`,
   `ast_tracks.py`, `make_sprites.py`, `render_frames.py`; `trim_sheet.py` if needed): one glTF with
   the right texture, then these sheets, 8 directions (rows in `Facing` order, DOWN first), 80 px
   per metre, camera 45° above the ground, 1 frame kept out of 3 (the settings of the zombie):
   `idle`, `walk` (looping), `attack` (the spit, plays once), `flinch`, `death` (play once). Use the
   closest clip of the `.act` for each name (`idle`, `walk1`, `attack1`, `flinch`, `death`...) and
   say which clip was used.
3. **Files.** `resources/poe/sandspitter/sandspitter_<anim>.png` + `.properties` with the same keys
   as `resources/poe/zombie/zombie_walk1.properties` (`frameWidth`, `frameHeight`, `frameCount`,
   `anchorX`, `anchorY`, `updatesPerFrame`, `looping`). The feet (the point where the legs meet the
   ground) sit at the anchor.
4. **Scenarios.** Add `sand_spitter_facings` and `sand_spitter_in_zone` to
   `src/Exile/CaptureScenarios.java`. Loading code for the capture may be written in the scenario or
   in a small helper; no `Monster` subclass, no AI and no projectile are added.

# Out of scope
- The Sand Spitter's behaviour, life, damage, projectile and spawning (C02).
- The other spitter variants (cold, lightning, boss, Bestiary, parasite, leech) and other monsters.
- A new look for the Drowned or any change to existing sheets.

# Acceptance criteria
- **AC1** `sand_spitter_facings.png`: eight figures in a row, the first frame of the walk sheet
  in each of the eight facings (DOWN first, then round the compass), labelled with the facing; every
  figure is complete (body, legs/claws, no missing or stretched part), textured (not white, grey or
  black) and has its feet on the ground line; the eight are the same creature seen from eight sides.
- **AC2** The creature reads as the crab-like Sand Spitter of the reference (a low, wide body with
  legs and claws, sand-coloured shell), not as a human or a zombie.
- **AC3** `resources/poe/sandspitter/` holds the five sheets, each a PNG and a `.properties` file;
  `notes.txt` logs for each: frame size, frame count (idle, walk at least 6; attack at least 8; flinch
  at least 3; death at least 8), `updatesPerFrame`, `looping`, PNG height = 8 × frameHeight, and the
  anchor. Walk and idle have `looping=true`; attack, flinch and death `looping=false`.
- **AC4** `sand_spitter_in_zone.png`: in The Twilight Strand, a Sand Spitter (walk sheet, facing the
  player) stands next to a Drowned and the Marauder. `notes.txt` logs each sprite's opaque height in
  px; the Sand Spitter's is between 0.3 and 1.1 times the Drowned's (the creature is low).
- **AC5** Sequence picture or log: `notes.txt` logs, for the attack sheet, the frame index at the start,
  the middle and the end of the animation, showing it plays forward once and ends on its last frame;
  the same for death (the last frame stays on screen: one more screenshot, `sand_spitter_death.png`,
  shows the creature lying or collapsed, still complete).
- **AC6** Speed: with the five sheets loaded and 8 Sand Spitters drawn (not moving) next to the
  Marauder, the average frame time over 300 updates stays under 16.7 ms and no frame takes over
  50 ms; loading a sheet does not take more than 50 ms on the game thread in one frame (logged).
- **AC7** Earlier scenarios (`npc_sprites_in_zone`, `npc_menu`, and one with the Drowned) still run
  to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `sand_spitter_facings`: no zone needed. Plain dark background; draw the first frame of each of the
  8 rows of the walk sheet side by side at the game's scale, labelled with the facing; shoot
  `sand_spitter_facings.png`; log the properties of the five sheets and the opaque height; stop.
- `sand_spitter_in_zone`: wait for the Twilight Strand. Put the Marauder, a Drowned and a Sand
  Spitter in a row about 250 px from the player. Shoot `sand_spitter_in_zone.png`. Then draw eight
  Sand Spitters (one per facing) for 300 updates and log the frame-time statistics, then play the
  attack and death sheets on one of them, logging the frame indexes of AC5, and shoot
  `sand_spitter_death.png` on the last frame. Stop.

# Allowed differences
- No lighting, normal or specular maps: the shell may look flatter than in the game.
- A different clip name for idle / walk / attack is fine when the `.act` has no exact match.
- Sprite size and camera follow the project's settings (80 px per metre), not PoE's real camera.
- Sheet and file names, and the exact figure order of the facing picture, may differ.
