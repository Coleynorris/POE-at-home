---
id: 089-molten-strike-particle-effect
title: Play Molten Strike's hit, magma balls and landing from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 089-molten-strike-particle-effect.md
scenarios: molten_strike_effect, molten_strike_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Second slice of F20 (the first, spec 088, did the Decoy Totem): **Molten Strike**. Today `SkillEffects`
draws the strike's hit as a plain `Burst` and each magma ball as a dark circle with a bright rim, a three-step
trail and a burst on landing, with sizes, colours and times typed in by eye (`MAGMA_SIZE`, `MAGMA_GLOW_SIZE`,
`TRAIL_STEPS`, `MAGMA_GLOW`, `MAGMA_COLOURS`, `BALL_ARC_HEIGHT`). The game's own effect files are named in the
tables: the strike's hit `miscanimated` r374 `MoltenStrikeMeleeImpact` = `heavy_molten_strike_hit.ao`; the ball in
flight `projectiles` r107 `Metadata/Projectiles/MoltenStrikeChunk` = `metadata/effects/spells/molten_strike/chunks.ao`;
the ball's landing `miscanimated` r375 `MoltenStrikeProjectileImpact` = `moltenchunk_impact.ao` (r376
`MoltenStrikeProjectileImpactScaled` = `moltenimpact.ao` is the same landing for a wider area). This slice exports
them (spec 085's script), plays their flat emitters with the existing `ParticlePlayer` (spec 087) and removes the
eye-tuned drawing numbers. Leap Slam, Shield Charge, the cries, Steelskin, Vigilant Strike, Shield Crush,
Vitality and the supports stay later slices.

# Scope
1. **Export.** Run `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py
   metadata/effects/spells/molten_strike/heavy_molten_strike_hit.ao metadata/effects/spells/molten_strike/chunks.ao
   metadata/effects/spells/molten_strike/moltenchunk_impact.ao metadata/effects/spells/molten_strike/moltenimpact.ao
   resources/poe/skills/moltenstrike/moltenstrike_particles.txt` (read the script's usage first; PoE closed). Commit the text
   file and its PNG textures. `note` lines say which table row each start file comes from and which of r375 / r376
   the landing plays (**unverified**: log both, play r375 for a normal-size ball and r376 when the strike's area
   multiplier is above 1; if that reading is wrong in the file, say what was done instead). A start file that is
   missing is searched for in the `molten_strike` folder; the path found goes in the `note` lines and `notes.txt`.
2. **Play it.** Reuse `ParticleFile` and `ParticlePlayer`. A line the reader skips (a curve type, a trail) is
   either added to the reader in a generic way, or listed in `notes.txt` as not played with its reason. 3D mesh
   emitters are not played; they are listed (count and names). No number from the file is copied into Java:
   sizes, times, colours, blends, speeds, gravity come from the file, scaled only by
   `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **The hit.** When Molten Strike's hit lands on a monster, the `heavy_molten_strike_hit` emitters play at the
   monster's feet, facing along the swing, replacing the plain strike `Burst`.
4. **The balls.** Each `MagmaBall` shows the `chunks.ao` emitters following the ball along its arc (the emitters
   ride on the ball's position; the ball's flight time, landing point, count, damage and the 270 degree arc do
   not change). The circle, rim, glow and trail drawing is removed. If the file's own motion differs from the
   existing arc, the existing arc stays (it carries the gameplay) and `notes.txt` says so.
5. **The landing.** When a ball lands, the landing effect plays at the landing point and the existing damage
   burst still hurts monsters as before. The plain landing `Burst` drawing is replaced by the file's effect;
   the burst's damage radius (`BALL_RADIUS`) is unchanged.
6. **Draw order.** Flat (`XYLock`) emitters under the creatures, `FaceCamera` ones over them, as in spec 087.
7. **Sizes logged.** For the landing effect, log the largest size of its biggest flat emitter in pixels next to
   `BALL_RADIUS` (9 units × `Player.PIXELS_PER_UNIT`, about 78 px at area scale 1). The picture is not resized to match; both
   numbers and the difference are logged.

# Out of scope
- The other skills of F20, Fireball (spec 086 is blocked; don't redo it) and Heavy Strike.
- Changing Molten Strike's damage, conversion, ball count, area scaling, arc, flight time or wall checks.
- Distortion and 3D mesh emitters (listed, not played), the game's lighting.

# Acceptance criteria
- **AC1** `resources/poe/skills/moltenstrike/moltenstrike_particles.txt` exists, its `visited` lines name the four
  `.ao` files (or the ones found instead) and every `.pet`, `.trl` and `.mat` they reach, and every texture it names
  exists as a PNG beside it. `notes.txt` logs the emitter and trail counts read, the ones played, the ones not
  played (reason each), and the lines of the file the code does not use, by name.
- **AC2** For each played emitter `notes.txt` logs source, index, texture, blend, lifetime, `rate × emitter_duration`
  (particle count), size at 0 and 1, alpha at 0 and 1, and the start time from its `start` line, grouped under
  hit / flight / landing. No emitter is played that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is within
  1 update (17 ms) of its `lifetime` (or of the clamp-corrected mean when `lifetime_variance` is set, stated as in
  spec 087). The length in updates of the hit effect and of the landing effect is logged and equals the longest
  `start time + emitter_duration + lifetime` of its emitters, within 2 updates.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world-unit
  constant) and lists the constants removed from `SkillEffects` (`MAGMA_SIZE`, `MAGMA_GLOW_SIZE`, `TRAIL_STEPS`,
  `MAGMA_GLOW`, `MAGMA_COLOURS`, or a reason for each kept). The landing size log of scope 7 is present.
- **AC5** Screenshots on the Strand sand, the Marauder with a Driftwood Club and Molten Strike, one Drowned 120 px
  away, fixed seed: `molten_hit` (+0 and +150 ms after the swing lands) shows the file's hit effect at the Drowned's
  feet; `molten_flight` (a ball about half way along its arc) shows the file's ball effect, not the old circle;
  `molten_land_a` / `_b` / `_c` (+0, +150, +500 ms after a ball lands) show the landing effect. One more shot,
  `molten_old_drawing`, with the effect switched off, shows the old look for comparison. Lit-pixel counts of the
  effect at each of these moments are logged, so a vanished effect is a number (a count of 0 at +500 ms is fine
  when the file's effect is over by then; the log says which).
- **AC6** Gameplay is unchanged: with the same seed the log shows the same ball count, the same landing points
  (32 of 32 sampled equal to the values the code gives with the effect off), the same damage dealt to the Drowned,
  and the Drowned's life after the strike. After the last effect ends, the live particle count is 0.
- **AC7** Determinism: two strikes with the same seed give the same particle positions 150 ms after the landing
  (32 of 32 sampled equal).
- **AC8** Speed, in `molten_strike_effect_frame_time`: three strikes in the same update, each with its balls
  (the skill's full ball count), 300 updates; the average frame time stays under 16.7 ms, no frame over 50 ms; peak
  live particles logged and under 600; new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC9** Earlier scenarios still run without an exception: the scenarios of specs 028, 087, 088, and
  `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `molten_strike_effect`: the Strand, the Marauder with the Driftwood Club and a linked Molten Strike (as spec
  028's scenario sets it up), one Drowned 120 px away, fixed seed. Strikes once, shoots the AC5 pictures at their
  moments, then a second run with the effect off for `molten_old_drawing`, and logs AC1 to AC4, AC6 and AC7
  (the headless parts for AC3 and AC7 need no screen).
- `molten_strike_effect_frame_time`: AC8; one screenshot at +300 ms.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading and which landing effect the skill plays are **unverified**.
- The landing picture's size may differ from `BALL_RADIUS` (logged, scope 7).
- If a start file holds only trails or meshes the player can't draw, that part is listed in `notes.txt` with what was
  found and what it would look like; the slice is done when the other parts play. If none of the four files has a
  flat emitter, the slice is still done when `notes.txt` says exactly that and the old drawing is kept; AC5 then
  compares against it.
