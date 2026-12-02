---
id: 090-leap-slam-particle-effect
title: Play Leap Slam's takeoff, flight and landing from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 090-leap-slam-particle-effect.md
scenarios: leap_slam_effect, leap_slam_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Third slice of F20 (spec 088 did the Decoy Totem, spec 089 Molten Strike): **Leap Slam**. The jump itself
(spec 058: arc, shadow, landing point, slam radius, knock-back, stun) works, but the player sees no effect
of its own: no dust or flash at takeoff, nothing along the flight, only the plain landing. The game names the
skill's effect file in the tables: `miscanimated` r437 `LeapSlam` = `Metadata/Effects/Spells/leapslam/rig.ao`
(T:miscanimated r437). This slice exports it with `export_particles.py` (spec 085), plays its flat emitters with the
existing `ParticlePlayer` (spec 087) at the takeoff, along the flight and at the landing, and keeps the
numbers out of Java. Shield Charge, the cries, Steelskin, Vigilant Strike, Shield Crush, Vitality and the
supports stay later slices.

# Scope
1. **Export.** Run `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py
   metadata/effects/spells/leapslam/rig.ao resources/poe/skills/leapslam/leapslam_particles.txt` (read the
   script's usage first; PoE closed). Commit the text file and its PNG textures. `note` lines say the
   start file comes from T:miscanimated r437. If `rig.ao` names other `.ao` files for the landing (the
   usual shape of a `rig.ao`), the script follows them; if it misses one, search the `leapslam` folder and
   write the path found in the `note` lines and in `notes.txt`. **Unverified:** that this file is what the
   Marauder's skill plays (no table row says it: log what was found; the row's name is the only link).
2. **Play it.** Reuse `ParticleFile` and `ParticlePlayer`. A line the reader skips (a curve type, a trail)
   is either added to the reader in a generic way, or listed in `notes.txt` as not played with its reason.
   3D mesh emitters are not played; they are listed (count and names). No number from the file is copied
   into Java: sizes, times, colours, blends, speeds, gravity come from the file, scaled only by
   `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When each part plays.** Each emitter's `start` line says its animation and moment (for example the
   file's `start 0 ...` parts at the moment the effect begins, others at an end/landing animation). Map the
   file's animations to the jump this way: parts starting with the effect play at the **takeoff** at the
   player's feet; parts that follow the caster ride on the **player's position** (feet, lifted by
   `player.getLift()` if the file attaches them to the body) during the flight; parts the file times for the
   end of the animation play at the **landing point** when the slam lands (`ZoneScene.landLeap`). Log, per
   emitter, which of the three it was given and why (the start line). If the file does not separate them
   (everything starts at 0), play the whole effect at the takeoff and say so in `notes.txt`
   (**unverified** reading).
4. **Gameplay does not change.** Jump time, arc, landing point, slam radius (`leapRadius`), knock-back,
   stun and damage stay as they are. If the file's own timing differs from the project's 0.5 s jump
   (spec 058), the project's jump stays and `notes.txt` says by how much they differ.
5. **Draw order.** Flat (`XYLock`) emitters under the creatures, `FaceCamera` ones over them, as in spec 087.
6. **Sizes logged.** Log the largest size, in pixels, of the biggest flat emitter at the landing next to the
   slam's radius from `leapRadius` for the gem's level 1 (15 units × `Player.PIXELS_PER_UNIT`, about 131 px).
   The picture is not resized to match; both numbers and the difference are logged.

# Out of scope
- The other skills of F20, Fireball, Heavy Strike.
- Changing Leap Slam's jump, damage, stun, knock-back, mana cost, weapon rule or landing rules.
- Distortion and 3D mesh emitters (listed, not played), the game's lighting, sounds.

# Acceptance criteria
- **AC1** `resources/poe/skills/leapslam/leapslam_particles.txt` exists, its `visited` lines name `rig.ao`
  and every `.ao`, `.pet`, `.trl` and `.mat` reached from it, and every texture it names exists as a PNG
  beside it. `notes.txt` logs the emitter and trail counts read, the ones played, the ones not played
  (reason each), and the file lines the code does not use, by name.
- **AC2** For each played emitter `notes.txt` logs source, index, texture, blend, lifetime,
  `rate × emitter_duration` (particle count), size at 0 and 1, alpha at 0 and 1, its `start` line, and the
  part it was given (takeoff / flight / landing). No emitter is played that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is
  within 1 update (17 ms) of its `lifetime` (or of the clamp-corrected mean when `lifetime_variance` is
  set, stated as in spec 087). For the takeoff part and for the landing part, the length in updates is
  logged and equals the longest `start time + emitter_duration + lifetime` of its emitters, within 2
  updates.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the
  world-unit constant). The landing size log of scope 6 is present.
- **AC5** Screenshots on the Strand sand, the Marauder with a Driftwood Club and Leap Slam, one Drowned
  near the landing point, fixed seed, jump of about 300 px: `leap_takeoff_a` / `_b` (+0 and +150 ms after
  the jump starts) show the takeoff effect at the player's old position; `leap_flight` (half way, the
  player highest) shows the flight effect, if the file has one, else the shot says so in the log;
  `leap_land_a` / `_b` / `_c` (+0, +150, +500 ms after the slam lands) show the landing effect. One more
  shot, `leap_no_effect`, with the effect switched off, shows the old look for comparison. Lit-pixel counts
  of the effect at each of these moments are logged, so a vanished effect is a number (a count of 0 at
  +500 ms is fine when the file's effect is over by then; the log says which).
- **AC6** Gameplay is unchanged: with the same seed the log shows the same landing point (equal to the value
  with the effect off), the same number of jump updates, the same monsters hit and pushed, the same damage
  dealt to the Drowned and its life after the slam. After the last effect ends, the live particle count is 0.
- **AC7** Determinism: two jumps with the same seed give the same particle positions 150 ms after the
  landing (32 of 32 sampled equal).
- **AC8** Speed, in `leap_slam_effect_frame_time`: three jumps started on the same update (three separate
  jump records on the same landing area, effect only, no extra gameplay), 300 updates; the average frame
  time stays under 16.7 ms, no frame over 50 ms; peak live particles logged and under 600; new
  `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC9** Earlier scenarios still run without an exception: the scenarios of specs 058, 087, 088, 089 and
  `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `leap_slam_effect`: the Strand, the Marauder with the Driftwood Club and a linked Leap Slam (as spec
  058's `leap_slam_use` sets it up), one Drowned near the landing point, fixed seed. Jumps once, shoots the
  AC5 pictures at their moments, then a second run with the effect off for `leap_no_effect`, and logs AC1
  to AC4, AC6 and AC7 (the headless parts for AC3 and AC7 need no screen).
- `leap_slam_effect_frame_time`: AC8; one screenshot at +300 ms.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading and which animation of the file is the takeoff or
  the landing are **unverified**.
- The landing picture's size may differ from the slam radius (logged, scope 6).
- If the file holds only trails or meshes the player can't draw, that part is listed in `notes.txt` with
  what was found and what it would look like; the slice is done when the other parts play. If the file has
  no flat emitter at all, the slice is still done when `notes.txt` says exactly that and the old look is
  kept; AC5 then compares against it.
