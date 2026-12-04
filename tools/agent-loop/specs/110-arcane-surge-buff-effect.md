---
id: 110-arcane-surge-buff-effect
title: Play Arcane Surge's buff effect on the player from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 110-arcane-surge-buff-effect.md
scenarios: arcane_surge_effect, arcane_surge_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Seventeenth slice of F20 (done: 088 to 097, 105 to 109; 100 gave Burning Arrow its own art). The Witch's **Arcane Surge
Support** (spec 098, G08) gives the player a 4 s buff (more spell damage, 20 % cast speed, 30 % mana regeneration) and
shows only the buff icon: spec 098 says "the buff's picture on the character is not drawn". The game gives the buff a body
effect: `T:buffdefinitions` r895 `arcane_surge` -> `T:buffvisuals` r744 `arcane_surge`, `EPKFiles1` =
`Metadata/Effects/Spells/monsters_effects/aura/support_gem_buff/arcane_surge/arcane_surge.epk`. This slice exports that
file with `export_particles.py` (spec 085) and plays its flat emitters with `ParticlePlayer` (spec 087) on the player for
as long as the buff lasts, through the buff player `BuffArt` (spec 093, `BuffArt.get(skill)`, `startBuff`), the way Steelskin
and Fortify are played.

What is left of F20 after this slice: Spectral Throw (a 3D model, `[ART]`), Ignite's generic `Ignited.epk` (Burning Arrow
already plays its own burn, spec 100), the supports without a look. Not this spec.

# Scope
1. **Export.** `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py metadata/effects/spells/monsters_effects/aura/support_gem_buff/arcane_surge/arcane_surge.epk resources/poe/skills/arcane_surge/arcane_surge_particles.txt`
   (read the script's usage first, and how spec 093 called it for `fortifybuff.epk`; PoE closed; lower-case game paths; do
   not run the data tool's raw `translate` by hand). `--note` lines name the table rows (buffdefinitions r895, buffvisuals
   r744). Commit the text file and its PNG textures (and mesh / material files if `BuffArt` needs them for a flat model, as
   for Fortify). Anything the script cannot read goes in as `unread`; no hand-written numbers. `notes.txt` logs the folder
   listing, emitters, trails, meshes, and every `visited` and `unread` line.
2. **Play it.** Add Arcane Surge as one more skill of `BuffArt` (its buff file list, the `startBuff` path of spec 093; no new
   class unless `BuffArt` cannot take it, in which case say why). The play is **attached to the player** (follows its feet
   each update; if an emitter names a bone group the project has no skeleton for, use the player's feet and log it). The
   existing `BuffArt.setShown` switch turns it off for the "effect off" picture; warm-up draw at loading. Mesh, distortion
   and trail parts the player cannot draw are listed (count, names), not played. No number from the file is copied into
   Java: sizes, times, colours, blends, speeds and gravity come from the file, scaled only by
   `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When it plays.** From the update `Player.startArcaneSurge` takes (the mana threshold is reached) until the buff ends
   (4 s) or the player dies; the emitters stop emitting at that update, the live particles finish their lives. A buff that is
   **renewed** while it lasts (the threshold is reached again) restarts the time and does **not** start a second play (one
   play, logged). Emitters with `emitter_duration` shorter than 4 s are read as the file says, as in spec 093.
4. **Size against the player.** `notes.txt` logs the largest extent of the lit pixels around the player's feet in pixels next
   to the player's drawn height and the ratio. Nothing is resized; a mismatch is a finding.
5. **The old look.** The buff icon and the numbers stay. If the file gives nothing drawable, `notes.txt` says what was found,
   the pictures are reported not applicable, and nothing else changes.
6. **Gameplay does not change.** Threshold, duration, cast speed, mana regeneration, spell damage and tooltips stay as in
   spec 098. The effect adds no actor and no collision.
7. **Draw order.** As spec 087 and 093: flat emitters under the creatures, `FaceCamera` ones over them.

# Out of scope
- Spectral Throw, Ignite's generic file, Momentum, Lifetap, Ancestral Call, Faster Attacks, Ruthless, Added Fire Damage (no
  effect file of its own was found).
- Sounds, the buff icon art, rendering 3D parts to sprites, changing any number, other classes' look.

# Acceptance criteria
- **AC1** `arcane_surge_particles.txt` exists; its `visited` lines name every `.epk`, `.pet`, `.trl`, `.mat` reached and every
  texture they name exists as a PNG beside it. `notes.txt` logs the counts, what is played and what is not (reason each),
  and the table rows that picked the file.
- **AC2** For each played emitter `notes.txt` logs file, index, texture, blend, lifetime, count (`rate x emitter duration`) or
  "continuous", size at 0 and 1, alpha at 0 and 1, and `start` line. No emitter plays that the file does not name.
- **AC3** Timing as the file says: for each played non-continuous emitter, the logged mean age at death is within 1 update
  (17 ms) of its `lifetime` (or the clamp-corrected mean when `lifetime_variance` is set, as in spec 087). After the buff
  ends the last particle is gone within `longest lifetime + 2 updates`.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world unit
  constant) and what was removed (expected: nothing). The size log of scope 4 is present.
- **AC5** Pictures on the Strand (the Witch, one Drowned in reach, fixed seed, Fireball linked to Arcane Surge as spec 098's
  `g08_arcane_surge_cast`): `surge_effect_a` = the update the buff takes, `_b` = 1 s later, `_c` = 3.5 s later,
  `_end` = `longest lifetime + 2 updates` after the buff ends, `_no_effect` = effect off at `_b`. Lit-pixel counts around the
  player are logged, so a vanished effect is a number (> 0 at `_b` and `_c`; 0 at `_end`).
- **AC6** Gameplay unchanged: with the same seed, effect on and off, the log gives the same mana spent until the buff, the same
  buff time (4.0 s +- 0.1), the same cast time with the buff, the same Fireball damage with and without it and the same
  mana after 5 s. A renewal logs 1 play. After the buff ends and the effect finishes, the live particle count is 0.
- **AC7** The play starts on the update the buff starts, with its logged centre within 2 px of the player's feet; 10 samples
  while the player walks follow its feet within 2 px; it stops emitting on the update the buff ends and on the player's death.
- **AC8** Determinism: two runs with the same seed give the same particle positions 300 ms after the buff starts (32 of 32
  sampled equal).
- **AC9** Speed, in `arcane_surge_effect_frame_time`: the Witch with the buff up and five Drowned in reach, for 300 updates:
  the average frame time stays under 16.7 ms and no frame goes over 50 ms. Peak live particles are logged next to the bound
  the implementer works out from the exported file (sum over played emitters of `rate x (min(emitter duration, 4 s) +
  lifetime)`, or `rate x lifetime` for a continuous one) and stay under 1.5 times that bound; new `BufferedImage`s created
  while drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: `g08_arcane_surge_numbers`, `g08_arcane_surge_cast`,
  `g08_arcane_surge_frame_time`, `steelskin_use`, `vigilant_strike_use`, `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `arcane_surge_effect`: as AC5; sets up the Witch and the buff, shoots the pictures, runs once more with the effect off, and
  logs AC1 to AC4 and AC6 to AC8.
- `arcane_surge_effect_frame_time`: AC9; one screenshot with the buff up.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, where on the body the particles attach (feet used where no skeleton
  bone exists) are **unverified**.
- If the file's emitters are only trails, meshes or distortions the player cannot draw, `notes.txt` says what was found and the
  pictures are reported not applicable; the icon and numbers stay.
