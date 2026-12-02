---
id: 095-shield-crush-particle-effect
title: Play Shield Crush's swipe and waves from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 095-shield-crush-particle-effect.md
scenarios: shield_crush_effect, shield_crush_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Seventh slice of F20 (spec 088 Decoy Totem, 089 Molten Strike, 090 Leap Slam, 091 Shield Charge, 092 warcries, 093
Steelskin and Fortify; 094 Vitality's aura is blocked, do not redo it here). Shield Crush's rules work (spec 030):
three waves leave the player, 0.15 s apart, and each hurts the monsters inside its band. What is drawn for them is
`SkillEffects.Wave` (a pale arc that grows outward over 6 updates and fades over 18, sized by the spec's guesses
`WAVE_REACH` 90 / 150 / 210 px). The game's own effect is in `Metadata/Effects/Spells/shield_waves/`:
`miscanimated` r5703 `ShieldWaveSwipe` -> `shield_waves/shield_swipe.ao` (the swipe of the shield, with its own
`shield_swipe.epk`) and r5698 `ShieldWaveCone` -> `shield_waves/wave.ao` (one wave; EffectCategory 4, `unknown_0` 350).
Their emitters are `pet/shield_swipe/midline.pet` and `pet/wave/{grd_fwdline, grd_move_midline,
grd_move_side_fwdline, end_fwdline}.pet`. The fire variants (`fire_wave.ao`, `fire_shield_swipe.ao`, rows r5699 and
r5704) belong to the `shield_crush_alt_x` skill and are not used. This slice exports the two physical effect files with
`export_particles.py` (spec 085) and plays their flat emitters with the existing `ParticlePlayer` (spec 087) for the
swipe and for each of the three waves, in place of the hand-made arc. The rules, the band geometry and the damage
do not change.

# Scope
1. **Export.** Run `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py <start file>... <out file>`
   (read the script's usage first; PoE closed; the game's paths are lower-case in the file list):
   `resources/poe/skills/shield_crush/shield_crush_particles.txt` from `shield_swipe.ao` **and** `wave.ao` (two start
   files, one out file). Do not export `fire_shield_swipe.ao` or `fire_wave.ao`: list them in `notes.txt` as left
   out (fire variants of `shield_crush_alt_x`, T:activeskills r1748). Commit the text file and its PNG textures. If
   `export_particles.py` fails on a feature (an `.epk` field, a curve type, a graph), list it as `unread`, as for
   Heavy Strike and the warcries; do not hand-write numbers. `notes.txt` logs how many emitters, trails and meshes
   the file holds and every `visited` and `unread` line.
2. **Play it.** Reuse `ParticleFile` and `ParticlePlayer`. Follow the pattern of `WarcryArt` / `ShieldChargeArt`
   (a small class that loads the file, gives each emitter a part, exposes `start`, has a `setShown` switch for the
   "effect off" picture and a warm-up draw at loading). A line the reader skips is either added to the reader in a
   generic way or listed in `notes.txt` as not played, with the reason. Mesh and distortion emitters (the `.mat`
   names `zoom_distort_r` and `swipe_distort_r` suggest distortions: **unverified**) are not played; they are
   listed (count and names). No number from the file is copied into Java: sizes, times, colours, blends, speeds,
   gravity and the locks to the bone come from the file, scaled only by `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **Parts and when they play.** Two parts, decided from the emitters' source file and each block's `start` line, and
   logged per emitter (part and the `start` line that decided it; the reading is **unverified**):
   - **swipe**: the emitters of `shield_swipe.ao` / `shield_swipe.epk`. They start on the update the skill is used
     (the update `SkillEffects.sendWaves` is called) at the player, facing the aimed angle.
   - **wave**: the emitters of `wave.ao`. One play per wave, starting on the update that wave's hit happens
     (wave 1 at the use, wave 2 and wave 3 `WAVE_GAP_UPDATES` later, as `sendWaves` orders them), at the player's
     position at the use, facing the aimed angle. The three plays are independent.
   A `start` line that names an animation or a bone group the player does not have is given to the swipe part
   (wave part for `wave.ao`) with its `start` time, and the log says so.
4. **The old arc goes away.** The hand-made drawing of `Wave` (its grow and fade) is removed from the picture; the
   particles replace it. `Wave` keeps its band, its angle and its hit list: they are the damage rules, not a look.
   The three waves' reaches (`WAVE_REACH`, `WAVE_INNER`, `WAVE_ANGLE_DEGREES`) are the spec 030 guesses and stay.
   `notes.txt` logs, per wave, the distance from the player at which the lit pixels of the wave effect end (the
   farthest lit pixel along the aim line at +150 ms after its start) next to that wave's `reach`, and their ratio,
   so the reviewers can see whether the game's picture and the project's band agree; the band is **not** resized
   to match, and a mismatch is listed as a finding, not fixed here.
5. **Gameplay does not change.** Damage, mana, hit chances, which monsters each wave hits, the 0.15 s gap, the shield
   requirement and the "Requires a shield" message stay as in spec 030. The effect is drawn only; it adds no actor
   and no collision. With no shield, no effect plays (nothing is used).
6. **Draw order.** Flat (`XYLock`) emitters under the creatures, `FaceCamera` ones over them, as in spec 087.
7. **Sizes logged.** Log the largest size in pixels of the biggest emitter of each part next to the player's drawn
   height (`Player` sprite frame height) and their ratio. The picture is not resized to match.

# Out of scope
- The other skills of F20: Fireball, Heavy Strike, Ground Slam, Molten Strike, Leap Slam, Shield Charge, Warcries,
  Steelskin, Fortify and the Decoy Totem (done); Vitality's aura (spec 094, blocked); Melee Splash, Added Fire
  Damage and Flamewood (still to do).
- Changing any number or rule of Shield Crush; the fire variant; sounds; the game's lighting; rendering 3D parts into
  sprites; the shield's own swing animation on the player's sprite.

# Acceptance criteria
- **AC1** `shield_crush_particles.txt` exists; its `visited` lines name every `.ao`, `.epk`, `.pet`, `.trl` and `.mat`
  reached from the two start files, and every texture they name exists as a PNG beside it. `notes.txt` logs the
  emitter, trail and mesh counts, the ones played, the ones not played (reason each), the fire files left out, and the
  file lines the code does not use (by name).
- **AC2** For each played emitter `notes.txt` logs file, source, index, texture, blend, lifetime,
  `rate x emitter_duration` (particle count) or "continuous", size at 0 and 1, alpha at 0 and 1, its `start` line,
  and its part (swipe or wave). No emitter is played that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is within
  1 update (17 ms) of its `lifetime` (or of the clamp-corrected mean when `lifetime_variance` is set, stated as in
  spec 087). The last particle of a use is gone within `longest lifetime + 2 updates` after the last wave's start.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world
  unit constant) and the constants of the old arc drawing that were removed (`WAVE_GROW_UPDATES`, `WAVE_UPDATES`).
  The size log of scope 7 and the reach log of scope 4 are present.
- **AC5** Screenshots on the Strand sand, the Marauder with a Splintered Tower Shield, three Drowned in the waves'
  bands, fixed seed, aimed to the right: `shield_crush_a` / `_b` / `_c` / `_d` / `_e` = 0 ms, 150 ms, 300 ms, 600 ms
  and 1 s after the use. One more, `shield_crush_no_effect`, with the effect off at 150 ms, shows only the
  Marauder and the hit numbers. Lit-pixel counts of the effect around the player at each moment are logged, so a
  vanished effect is a number (0 at 1 s + the longest lifetime is expected; an effect that is not lit while a wave
  plays fails).
- **AC6** Gameplay is unchanged: with the same seed the log shows the same damage, the same monsters hit by each
  wave (as spec 030's `shield_crush_use` logs them), the same mana and the same hit updates with the effect on and
  off. After the last effect ends, the live particle count is 0.
- **AC7** Three uses in a row (one every 400 ms) show three swipe plays and nine wave plays in the log, each
  started on the update of its own hit; the live play count after each is logged.
- **AC8** Determinism: two runs with the same seed give the same particle positions 300 ms after the use (32 of 32
  sampled equal).
- **AC9** Speed, in `shield_crush_effect_frame_time`: three Shield Crushes at once (three uses in the same update,
  aimed in three directions), 300 updates; the average frame time stays under 16.7 ms, no frame over 50 ms; peak
  live particles logged and under 600; new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: those of specs 030, 087, 088, 089, 090, 091, 092 and
  093 and `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `shield_crush_effect`: as above. Uses Shield Crush as spec 030's `shield_crush_use` sets it up (the shield worn,
  three Drowned in the bands), shoots the AC5 pictures, runs once more with the effect off for
  `shield_crush_no_effect`, and logs AC1 to AC4, AC6, AC7 and AC8 (the headless parts need no screen).
- `shield_crush_effect_frame_time`: AC9; one screenshot with the three crushes under way.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, the reading of which emitter belongs to the swipe or a wave
  and when it starts are **unverified**.
- The picture's reach may differ from the project's band (spec 030's guesses); it is logged (scope 4), not fixed.
- If the files hold only trails, meshes or distortions the player can't draw, that part is listed in `notes.txt` with
  what was found and what it would look like; the slice is done when one part plays or `notes.txt` says exactly
  that no file has a flat emitter.
