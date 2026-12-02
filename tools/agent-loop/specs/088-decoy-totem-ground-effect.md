---
id: 088-decoy-totem-ground-effect
title: Play the Decoy Totem's circle and line from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
reference: 088-decoy-totem-ground-effect.md
scenarios: decoy_totem_effect, decoy_totem_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
First slice of F20: the Decoy Totem only. F18 gave the totem its own model but left the skill's ground
effect out (`Totem.java` draws no circle and no line). The effect file `metadata/effects/spells/warcry_new/decoytotem.ao`
names `decoytotem_circ.pet` (the circle) and `decoytotem_midline.pet` (the line). This slice exports them
to text with `export_particles.py` (spec 085), plays them with the existing `ParticlePlayer` (spec 087)
when a totem is placed, and keeps them on the ground under the totem while it stands. The other skills of
F20 (Molten Strike, Leap Slam, Shield Charge, the cries, Steelskin, Vigilant Strike, Shield Crush,
Vitality, the supports) are later slices.

# Scope
1. **Export.** Run `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py
   metadata/effects/spells/warcry_new/decoytotem.ao resources/poe/skills/decoy_totem/decoy_totem_particles.txt`
   (read the script's usage first; PoE closed). The result and its textures (PNG) are committed. If the
   `.ao` is not found, or names no `.pet`, search the `warcry_new` folder and the totem's `.aoc`
   (T:monstervarieties r2344) for the file the skill plays, and write the path found in the file's
   `note` lines and in `notes.txt` (**unverified** which effect the skill plays, as GAME_DATA.md says for
   the other skills).
2. **Play it.** Reuse `ParticleFile` and `ParticlePlayer` unchanged where they already read the file. If
   this effect uses a line the reader skips (a curve type, a trail), either add it to the reader
   (generic, not specific to the totem) or list it in `notes.txt` as not played. Do not copy numbers into
   Java: sizes, times, colours and blends come from the file, scaled only by the one world-unit constant
   (`ParticlePlayer.PX_PER_WORLD_UNIT`).
3. **When.** The effect starts when the Decoy Totem is placed (at the totem's feet, the moment its rise
   starts) and, if the file's emitters are looping or long (`emitter_duration` / `lifetime`), stays for
   as long as the file says and no longer, ending with the totem's sink. A one-shot effect plays once; do
   not loop it to fill the totem's life unless the file says so. The totem's life, time limit, taunt
   radius (`Totem.TAUNT_RADIUS`) and sprites do not change.
4. **Draw order.** Flat (`XYLock`) emitters under the creatures, as `GroundSlamArt` does; `FaceCamera`
   ones over them.
5. **Radius check.** Log the largest size of the circle emitter (file units × the constant, in pixels)
   next to `Totem.TAUNT_RADIUS`. The picture is not resized to match the taunt radius: both numbers are
   logged and the difference said (the game's art need not equal the gameplay radius).

# Out of scope
- The other skills of F20, the Fireball and Heavy Strike players, distortion and 3D mesh emitters
  (listed in `notes.txt` as not played, with their count).
- Changing the totem's life, duration, taunt or sprites.
- Matching the game's lighting.

# Acceptance criteria
- **AC1** `resources/poe/skills/decoy_totem/decoy_totem_particles.txt` exists, lists its `visited` files
  (the `.ao`, `decoytotem_circ.pet`, `decoytotem_midline.pet` or the files found instead) and every texture
  it names exists as a PNG beside it. `notes.txt` logs the emitters read, which are played, which are
  not (reason each), and the count of file lines not used, by name.
- **AC2** For each played emitter `notes.txt` logs source, index, texture, blend, lifetime,
  `rate × emitter_duration` = particle count, size at 0 and 1, alpha at 0 and 1, and the start time from
  its `start` line. No emitter is played that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is
  within 1 update (17 ms) of its `lifetime` (or of the clamp-corrected mean when `lifetime_variance` is
  set, with the reading stated as in spec 087). The effect's total length in updates is logged and equals
  the longest `start time + emitter_duration + lifetime` of its emitters, within 2 updates.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the new code adds (expected: none beyond
  the world-unit constant) and the pixel size of the circle at +0 and at its largest.
- **AC5** Screenshots (`totem_effect_a` … `d`) at +0, +150, +500 ms and 2 s after the totem is placed
  next to the Marauder on the Strand sand show the circle and the line on the ground under and round the
  totem, under the totem sprite and the Marauder's feet; and one (`totem_effect_none`) of the same totem
  with the effect switched off for comparison. Lit pixel counts of the effect at each moment are logged,
  so a vanished effect is a number (the 2 s count may be 0 if the file's effect is over by then; the log
  says which).
- **AC6** The totem sinks and is removed as before: the log shows the effect's particle count 0 after the
  totem is gone, and `Totem` life, taunt radius and time limit logged equal to their values in spec 084's
  scenario output (quote both).
- **AC7** Determinism: two placements with the same seed give the same particle positions at +150 ms (32 of
  32 sampled equal).
- **AC8** Speed, in `decoy_totem_effect_frame_time`: two totems placed on the same update, 300 updates; the
  average frame time stays under 16.7 ms, no frame over 50 ms; peak live particles logged and under 200;
  new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC9** Earlier scenarios still run without an exception: the scenarios of specs 055, 084, 085,
  `particle_player_ground_slam`, `ground_slam_use`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `decoy_totem_effect`: the Strand, the Marauder with Decoy Totem as spec 084's scenario sets it up, one
  Drowned 300 px away, fixed seed. Places the totem, shoots `totem_effect_a` … `d` at the moments of AC5,
  then `totem_effect_none` with the effect off, logs AC1 to AC4, AC6 and AC7 (the headless runs for AC3
  and AC7 need no screen).
- `decoy_totem_effect_frame_time`: AC8; one screenshot at +300 ms.

# Allowed differences
- Java2D's blends are not the game's; colour strength may differ.
- The world-unit scale and the `lifetime_variance` reading are **unverified**.
- The circle's pixel size may differ from `Totem.TAUNT_RADIUS` (logged, AC4 / scope 5).
- If the file holds only trails or meshes that the player can't draw, the slice is still done when
  `notes.txt` says exactly what was found and not played, and what the circle and line would be; in that
  case AC5 compares against the "none" picture and says no flat effect exists in the file.
