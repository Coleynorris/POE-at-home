---
id: 087-ground-slam-particle-player
title: Play Ground Slam's dust, wave and ring from the game's particle data
todo_item: F19 Skill effects played from the game's particle data: Fireball, Heavy Strike, Ground Slam (user, 2026-12-01)
reference: 087-ground-slam-particle-player.md
scenarios: particle_player_ground_slam, particle_player_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
First slice of F19. Today `GroundSlamArt` draws Ground Slam's wave, dust ring, dust burst and specks
with numbers copied into the Java file and bent by eye (`EFFECT_SCALE`, `DUST_LIFE_SCALE`, `DUST_HOLD`,
`DUST_GAIN`, the 8 puffs instead of 22…). The game's own emitter data for them is now exported (spec
085) in `resources/poe/skills/groundslam/groundslam_particles.txt`. This item adds a small, generic
**particle player** (a reader for that text format and a player that plays an emitter as the file says)
and makes it draw Ground Slam's four flat emitters. The Fireball and Heavy Strike come in later slices
and reuse the player. A first try at the Fireball (spec 086) was rejected because the game's glowing head is a 3D mesh;
Ground Slam's dust, wave and ring are flat pictures, so this slice has no such gap.

# Scope
1. **`ParticleFile`** (new, `src/Exile/`): reads one `*_particles.txt` (format: GAME_DATA.md "Particle
   effect files") into emitters: source, index, texture, blend, type, the 7-point curves (`rate`, `speed`,
   `speed_up`, `size`, `alpha`, `colour`, `rotation_speed`, `stretch`, `gravity`), the single-value
   fields (`lifetime`, `lifetime_variance`, `size_variance`, `speed_variance`, `spread`, `emit_scale`,
   `emitter_duration`, `tint`, `flip_x`, `flip_y`, `rotation_lock`, `face`) and the `start` lines. Lines it
   does not use are counted by name, never fatal. It is not specific to one skill.
2. **`ParticlePlayer`** (new, `src/Exile/`): starts an effect at a point and a direction, ages it per
   update (1/60 s), and draws every live particle with its curves at its age share (0 to 1 over its
   lifetime): position from `speed` / `speed_up` (along and up the ground) and `gravity`, size, alpha ×
   `emit_alpha`, colour × `tint`, `stretch` along the flight when `rotation_lock` is `Velocity`, flat on the
   ground when `face` is `XYLock`, `spread` as the cone half-angle round the aim, `flip_x` / `flip_y` as random
   mirroring, `blend` as additive or alpha. Particles per emitter = `rate` × `emitter_duration`, rounded to the
   nearest whole number, at least 1, all born at the start time. Draw order: ground emitters under the
   creatures, `FaceCamera` ones over them, as `GroundSlamArt` does now.
3. **One scale.** The file's sizes, speeds and distances are in the game's world units. The player has one
   documented constant for world units to pixels (the one `GroundSlamArt.PX_PER_WORLD_UNIT` already holds,
   `Player.PIXELS_PER_UNIT / 10.87`, **unverified**), and nothing else bends the numbers: no per-effect
   lifetime stretch, hold curve or opacity factor. A material intensity per texture is allowed (the
   `tint` line, and a `gain` line like the one spec 086 added to the Fireball file) when the file
   states it and it is logged.
4. **Ground Slam played from the file**: the effect the skill plays is `ground_slam_02/groundslam_impact.ao`
   (T:miscanimated r367, said in `GroundSlamArt`); its flat emitters are `wave.pet #0` (flash2, additive),
   `ground_slam.pet #3` (Dirt_Charge, alpha, stretched along the flight), `#4` (dust_particles,
   luminance as alpha, alpha-test) and `ground_slam_dust_ring.pet #0` (Dirt_Charge laid flat, pushed out
   all round). The older `rig.ao` emitters (`groundslam.pet`, `shockwave_*`, `groundslammiddle*`) belong
   to the old effect and are **not** played; `notes.txt` says so. Start times: all four at 0 (their
   `start 0 animate …` lines), the impact point is `IMPACT_AHEAD` in front of the feet as now.
5. **Left as they are**: the rock spines and the dust thrown along them (`Particle_burst.pet`: not in the
   exported file) stay `GroundSlamArt`'s own drawing, and so does the damage wedge. Meshes (`#0` `#1`
   `#2` `#5`: the warp spheres, the shock-wave curtain, the debris rocks) and distortion
   emitters are listed in `notes.txt` as not played, with their count.
6. **Numbers that go away from `GroundSlamArt`**: `DUST_LIFE_SCALE`, `RING_LIFE_SCALE`, `DUST_HOLD`,
   `RING_PUFFS`, `BURST_PUFFS`, `SPECK_SHEETS` and the speed / size arrays now in the file
   (`DUST_SPEED`, `SPECK_*`, `WAVE_*`, `BURST_*`, `RING_*`). `WAVE_COLOUR` / `WAVE_OPACITY` (the wave in
   lit-dust colour) and `DUST_TINT` / `DUST_GAIN` (the dust's brown, taken from the video) may stay **only
   if** `notes.txt` lists each one as an eye-tuned colour, with the video frame it came from, and
   the file's own `tint` (2, 1.2547, 0.5714 for the wave; 0.1739, 0.1242, 0.0994 for the specks) is still
   read and logged next to it. If dropping one makes the slam unreadable on the sand, say so rather than
   keep a hidden factor.
7. Scenario `ground_slam_use` and the damage, wedge, stun and cooldown code are not changed.

# Out of scope
- The Fireball, Heavy Strike, other skills (later slices / F20), rendering effect meshes, distortion.
- Changing what Ground Slam hits, damages or stuns.
- Matching the game's lighting of the dust (the game lights particles from the scene; Java2D cannot).

# Acceptance criteria
- **AC1** `ParticleFile` reads `groundslam_particles.txt`: `notes.txt` logs emitters read (18), emitters
  played (4), emitters not played with the reason each (mesh 4, distortion 3, old effect 7 = their
  indexes and sources) and the count of file lines it did not use, by name. `read = counted` is logged
  true.
- **AC2** For each of the 4 played emitters `notes.txt` logs source, index, texture, blend, lifetime,
  `rate × emitter_duration` = particle count, size at 0 and 1, alpha at 0 and 1, speed at 0 and 1. Counts:
  wave 1, dust 11, specks 5, ring 22 (rounded from 0.63 / 11.25 / 4.61 / 21.75), 39 in all;
  the log shows the live count at +0 ms equal to them.
- **AC3** Lifetimes measured over 100 slams (the scenario runs the player headless): the mean age at death of
  each emitter's particles is within 1 update (17 ms) of the file's `lifetime` (0.2, 0.32, 0.5, 0.5 s), or
  of the clamp-corrected mean when `lifetime_variance` is set (0.2 on the dust and ring, 0.3 on the specks;
  read as a share of the lifetime, **unverified**: `GroundSlamArt` read it that way; the log states the
  reading and the spread it gives). Sizes at birth and death measured on live particles equal the
  curves within 5 %.
- **AC4** No leftover eye numbers: `notes.txt` lists the constants removed (item 6) and, for each
  one kept, its name, value and why. The sizes drawn come only from the file times the one world-unit
  constant (logged with the pixel size of one dust puff at +0 and +100 ms, e.g. dust 133.8 units →
  that × the constant).
- **AC5** Screenshots at +0, +67, +150, +250 and +600 ms of a slam at a Drowned on the Strand (as
  `ground_slam_use`) show: the wave's rays flash forward (+0 to +150), a thick dust cone thrown forward that
  has grown past the Drowned by +150 ms, the flat dust ring round the impact, specks over the creatures,
  and the spines as now; the dust is mostly gone by +600 ms (its file life is 0.32 to 0.5 s; a faint
  haze may remain). The picture must read as the same kind of effect as the earlier build's pictures
  (`ground_slam_use.png` of spec 082, kept in `tools/agent-loop/runs/…082…`): this slice is judged on
  the numbers being the game's, not on matching the video better than before. Pixel-count lines in
  `notes.txt`: lit pixels of the effect at each moment (so a vanished effect is a number).
- **AC6** Determinism: two slams with the same seed give the same particle positions at +100 ms (logged
  32 of 32 sampled particles equal, as spec 086's check did).
- **AC7** The damage path is unchanged: `ground_slam_use` still logs the same wedge radius, damage range
  and the stun results as in spec 082 (quote them).
- **AC8** Speed, measured in `particle_player_frame_time`: three Ground Slams started on the same update
  and played to the end, 300 updates; average frame time under 16.7 ms, no frame over 50 ms; peak live
  particles logged and under 400; the number of images created while drawing is 0 per frame after the
  first (prepared pictures, not rebuilt each frame; log the count of new `BufferedImage`s per frame).
- **AC9** Earlier scenarios still run without an exception: `ground_slam_use`, `ground_slam_numbers`,
  `fireball_art_flight`, `heavy_strike_use`, `t02_particle_files`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `particle_player_ground_slam`: the Strand, the Marauder with Ground Slam and an unarmed or club hit
  as `ground_slam_use` sets it up, one Drowned about 220 px ahead, fixed seed. Logs AC1 to AC4, AC6 and
  AC7 (the headless runs for AC3 / AC6 need no screen). Shoots the slam at +0, +67, +150, +250 and +600
  ms (named `slam_a` … `slam_e`), then once more with the effect drawn alone on the sand (no creatures) at
  +150 ms, for the reviewers to see the shapes.
- `particle_player_frame_time`: three slams at once as described in AC8; one screenshot at +100 ms; logs
  frames, average, slowest, peak live particles and images created per frame.

# Allowed differences
- No distortion ripple, no 3D shock-wave curtain, no flying rock meshes: the spines stay the project's
  drawing.
- Java2D's additive and alpha blends are not the game's; colours may differ in strength. The wave
  and dust may keep the two eye-tuned colours of item 6 if logged.
- The world-unit scale and the `lifetime_variance` reading are **unverified**.
- The particle count rounding (nearest whole, at least 1) is a choice; the game's own emission may
  spread a fractional rate over the emitter's duration.
