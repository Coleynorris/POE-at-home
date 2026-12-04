---
id: 108-hallowing-flame-effect
title: Play Hallowing Flame's burning orbs on a flamed monster from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 108-hallowing-flame-effect.md
scenarios: hallowing_flame_effect, hallowing_flame_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Fifteenth slice of F20 (done: 088 to 097, 105, 106, 107; 100 gave Burning Arrow its own art). The Templar's **Hallow
Support** (spec 103) makes a hit inflict **Hallowing Flame** on the monster for 6 s. Today the flame shows only as a small
icon next to the monster's life bar (`Hud.drawHallowingFlameMark`); the monster's body shows nothing. The game gives it a
visual: `T:buffvisuals` r2344 `hallowing_flame_debuff_visual` has `BuffVisualOrbs` = `HallowingFlame`
(`T:buffvisualorbs` r204, type `Charge`, art `HallowingFlameOrb`), and `T:miscanimated` r7997 `HallowingFlameOrb` ->
`metadata/effects/spells/supports/hallowing_flame/holy_flame_charge.ao` (the folder holds only this file). This slice exports
that file with `export_particles.py` (spec 085) and plays its flat emitters with `ParticlePlayer` (spec 087) on the flamed
monster for as long as the flame lasts, as the orb effect of a "charge" buff (flames that sit on or circle the body).

**Spectral Throw stays out** (its attach effect is a 3D model, `[ART]` for a later spec, spec 107's finding). Rules,
damage, the 6 s time, the 30 % extra fire, the one-hit consumption stay as in spec 103.

# Scope
1. **Export.** `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py metadata/effects/spells/supports/hallowing_flame/holy_flame_charge.ao resources/poe/skills/hallowing_flame/hallowing_flame_particles.txt`
   (read the script's usage first; PoE closed; lower-case game paths). `--note` lines name the table rows (buffvisuals
   r2344, buffvisualorbs r204, miscanimated r7997). Commit the text file and its PNG textures. Anything the script cannot
   read goes in as `unread`; no hand-written numbers. Do not run the data tool's raw `translate` on the `.ao` by hand
   (it follows every referenced file and runs for minutes). `notes.txt` logs the folder listing (1 file), emitters,
   trails, meshes, every `visited` and `unread` line.
2. **Play it.** A class `HallowingFlameArt` after `HolyStrikeArt` / `PrismaticBurstArt`: loads the file, one part per
   emitter, a play that is **attached to a monster** (follows its feet each update; the orb's `start` / `attach` lines say
   which bone group: if the group is a body part the project has no skeleton for, use the monster's feet and say so),
   a `setShown` switch for the "effect off" picture, a warm-up draw at loading. Mesh, distortion and trail parts the
   player cannot draw are listed (count, names), not played. No number from the file is copied into Java: sizes, times,
   colours, blends, speeds and gravity come from the file, scaled only by `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When it plays.** From the update `Monster.inflictHallowingFlame` is called until the flame ends (6 s, consumed by the
   next hit, or the monster dies); the emitters stop emitting at that update and the live particles finish their lives
   (as in specs 105 to 107). A second inflicting hit while the flame lasts renews the time and **does not** start a second
   play (one play per monster, logged). Each emitter logs file, `start` line and where it plays. Whether the `.ao` is a
   looping "charge" effect (long `emitter_duration` or continuous) or a one-shot is read from the file and logged.
4. **Size against the monster.** `notes.txt` logs the largest extent of the lit pixels around the Drowned's feet in
   pixels next to the Drowned's drawn height and the ratio. Nothing is resized; a mismatch is a finding.
5. **The old look.** The icon beside the life bar (`Hud.drawHallowingFlameMark`) **stays** (the game also shows the buff
   icon); only if the game file gives drawable emitters is the effect drawn on the body in addition. If the file gives
   nothing drawable, `notes.txt` says what was found, the effect pictures are reported not applicable, and nothing else
   changes.
6. **Gameplay does not change.** Flame time, extra fire, consumption rules, the armament not inflicting it, mana,
   tooltips stay as in spec 103. The effect adds no actor and no collision.
7. **Draw order.** Flat emitters under the creatures, `FaceCamera` ones over them, as in spec 087.

# Out of scope
- Spectral Throw, Prismatic Burst, Arcane Surge, Holy Strike's own effect (spec 106), Chance to Bleed / Poison, other
  supports' looks.
- Sounds, rendering 3D parts to sprites, changing any number, the buff icon art.

# Acceptance criteria
- **AC1** `hallowing_flame_particles.txt` exists; its `visited` lines name every `.ao`, `.pet`, `.trl`, `.mat` reached and
  every texture they name exists as a PNG beside it. `notes.txt` logs the folder listing (1 file), counts, what is played
  and what is not (reason each), and the rows that picked the file.
- **AC2** For each played emitter `notes.txt` logs file, index, texture, blend, lifetime, count (`rate x emitter
  duration`) or "continuous", size at 0 and 1, alpha at 0 and 1, `start` line. No emitter plays that the file does not name.
- **AC3** Timing as the file says: for each played non-continuous emitter, the logged mean age at death is within 1 update
  (17 ms) of its `lifetime` (or the clamp-corrected mean when `lifetime_variance` is set, as in spec 087). After the flame
  ends the last particle is gone within `longest lifetime + 2 updates`.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world unit
  constant) and what was removed (expected: nothing). The size log of scope 4 is present.
- **AC5** Pictures on the Strand (the Templar with Hallow Support linked to Holy Strike, one Drowned in reach, fixed seed, as
  spec 103's `g12_hallowing_flame`): `hallowing_flame_effect_a` = the update the flame is inflicted, `_b` = 250 ms later,
  `_c` = 3 s later (still flamed), `_d` = `longest lifetime + 2 updates` after the flame is consumed by the next hit,
  `hallowing_flame_effect_no_effect` = effect off at `_b`. Lit-pixel counts around the monster are logged, so a vanished
  effect is a number (> 0 at `_b` and `_c`; 0 at `_d`).
- **AC6** Gameplay unchanged: with the same seed, effect on and off, the log gives the same flame times (6 s +- 0.2), the
  same extra fire of the next hit, the same damage numbers and the same mana as spec 103's AC10 log. A missed hit logs 0
  plays. A flame renewed twice logs 1 play. After the flame ends and the effect finishes, the live particle count is 0.
- **AC7** The play starts on the update the flame is inflicted with its logged centre within 2 px of the monster's feet;
  10 samples while the monster is walking follow its feet within 2 px; the play stops emitting on the update the flame is
  consumed, ends by itself at 6 s, and on the monster's death.
- **AC8** Determinism: two runs with the same seed give the same particle positions 300 ms after the flame starts (32 of 32
  sampled equal).
- **AC9** Speed, in `hallowing_flame_effect_frame_time`: the Templar with Hallow linked inflicting the flame on five
  standing Drowned at once, for 300 updates (all five flamed): the average frame time stays under 16.7 ms and no frame goes
  over 50 ms. Peak live particles are logged next to the bound the implementer works out from the exported file (sum over
  played emitters of `rate x (min(emitter duration, 6 s) + lifetime)`, or `rate x lifetime` for a continuous one, times 5
  monsters), shown in `notes.txt`, and stay under 1.5 times that bound; new `BufferedImage`s created while drawing: 0 per
  frame after the first.
- **AC10** Earlier scenarios still run without an exception: those of specs 103, 087 to 097, 100, 105 to 107 and
  `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `hallowing_flame_effect`: as AC5; sets up spec 103's `g12_hallowing_flame`, shoots the pictures, runs once more with the
  effect off, and logs AC1 to AC4 and AC6 to AC8.
- `hallowing_flame_effect_frame_time`: AC9; one screenshot with five flamed monsters.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, where on the body the orbs attach (feet used where no skeleton
  bone exists) and the `Charge` orb behaviour (the game's orbs may circle; flat emitters only here) are **unverified**.
- If the file's emitters are only trails, meshes or distortions the player cannot draw, `notes.txt` says what was found
  and the effect pictures are reported not applicable; the icon stays.
