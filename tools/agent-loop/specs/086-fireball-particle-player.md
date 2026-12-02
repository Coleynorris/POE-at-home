---
id: 086-fireball-particle-player
title: Play the Fireball from the game's particle data with one particle player
todo_item: F19 Skill effects played from the game's particle data: Fireball, Heavy Strike, Ground Slam (user, 2026-12-01)
reference: 086-fireball-particle-player.md
scenarios: particle_player_fireball_flight, particle_player_fireball_impact, particle_player_frame_time
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
F19 asks for one Java particle player that reads the exported `*_particles.txt` files (T02, spec 085) and plays every emitter as the file says,
for Fireball, Heavy Strike and Ground Slam. That is too much for one run. This is the **first slice: the
player itself, and the Fireball played through it** (in flight and on impact). Heavy Strike and Ground
Slam are the next slices; they only add their own start times and mapping, because the player is shared.
Today `FireballArt` uses the game's textures but moves, sizes and colours them with the numbers tuned by
eye in `resources/poe/skills/fireball/fireball_effect.txt` (the glow factor, the "held near full" alpha, the
life stretched to 30 updates). After this item the Fireball's motion comes from `fireball_particles.txt`.

# Scope
1. **Reader.** A class `ParticleFile` (in `src/Exile`) parses `resources/poe/skills/<skill>/<skill>_particles.txt`
   (format: `tools/agent-loop/GAME_DATA.md`, "Particle effect files") into emitter and trail records:
   texture, `frames`, `blend`, `lifetime`, `lifetime_variance`, `infinite`, `emitter_duration` /
   `emitter_duration_max`, `rate`, `speed`, `speed_variance`, `speed_up`, `spread`, `gravity`, `size`,
   `size_variance`, `rotation_speed`, `stretch`, `opacity`, `colour` / `alpha` curves (key points
   `time value [interpolation]`), `tint`, `start`, `unread ...` and `raw ...`. Unknown keys are kept, not
   dropped, and counted. A curve is sampled by linear or smooth interpolation (`Smooth` = smoothstep between
   its two key points, **unverified** shape, see the reference).
2. **Player.** A class `ParticlePlayer` (in `src/Exile`) plays a list of emitters from a start time
   at a world position and a direction: it spawns particles by `rate` (or the `emitter_duration` burst),
   gives each one its lifetime, speed and cone from the file (with the `*_variance` spread, a fixed random
   seed per play so two runs match), moves it (`speed` along its direction, `speed_up` upward on the
   screen's height axis, `gravity`), and draws it at the size, colour, alpha and flip-book frame the curves
   give at its age. Blending: `AdditiveBlend` is drawn additively; `AlphaBlend` and `AlphaTest` are drawn with
   the picture's alpha (AlphaTest also drops pixels under alpha 0.5). Trails (`.trl`) are drawn as a strip
   behind the moving head, its width, colour and alpha from the file. One scale constant turns the game's size units into pixels
   (see Allowed differences), one more turns speeds; both are logged. The player reuses the loaded PNGs
   (loaded once) and draws with plain `Graphics2D` / `drawImage`; no per-frame allocation of images.
3. **Fireball through the player.** `SkillEffects` plays the Fireball from `fireball_particles.txt`:
   - in flight (`start ... fireball ...`): `point.pet` emitters 1 and 2 (`sparkling_dxt5`,
     `fire_bits_2x2_dxt5`) at the head, and the two trails of `fire.trl` (`fire_bits_trail_dxt5`,
     `aoe_trail_dxt5`) behind it, turned to the flight direction;
   - on impact (`fireball_explode` and `explode_new2.ao`): `point_impact.pet` emitters 1 and 2 (flash
     `geodite_flash_dxt5`, smoke `channel_smoke_02_dxt5`), `splode.pet` (ring `aoe_ring_dxt5`),
     `splode_circ.pet` emitters 0 and 2 (shock wave `shockwave_dxt5`, `sparkling_dxt5`). The ring and the
     shock wave lie flat on the ground (ellipse, as the old layer `ground`), the others face the camera.
   - the particle emitters are started where the Fireball ends, as today (`addBurst`), and last their
     own lifetimes: no "life stretched to 30 updates", no `glow`, no hand-held alpha.
4. **Unplayable parts are listed.** The three distortion emitters (`poison_shimmer`, `distortion_gradiant`,
   `shockwave_base_distortion`) and the one mesh emitter (`fire_scroll_bc7`) are not drawn; `notes.txt` lists
   them with the file's own `unread` text (the "player can't do yet" list the TODO asks for).
5. **Old numbers removed.** `fireball_effect.txt`'s `glow=`, `updates=`, `spread=`, `rise=`, `count=` and
   hand-set `size=` / `alpha=` curves for the explosion layers are no longer read by the Fireball; the file keeps
   only what the player does not take from the particle file (the turned head/trail pictures can go too if the
   player draws them). `FireballArt` keeps the area-of-effect diameter, the picture loading and the test hooks the
   earlier scenarios use. Say in the summary which lines of `fireball_effect.txt` were removed.
6. **No change to the skill's numbers.** Damage, area, speed, range, mana, cast time, projectile
   collision and the hit are untouched.

# Out of scope
- Heavy Strike's and Ground Slam's effects (next slices of F19), the other skills (F20).
- Distortion emitters (heat ripple), 3D mesh emitters, lighting the ground, camera shake.
- Changing any other skill's art or the textures already exported.
- Making the particle files smaller or changing the exporter (`export_particles.py`).

# Acceptance criteria
- **AC1** Reader: `particle_player_fireball_impact` logs, for `fireball_particles.txt`, the count of emitters
  (11), trails (2), `raw` lines, `unread` lines and keys the reader did not know (`unknown keys = n`; a
  number, with their names). Emitters + trails read equals the file's `count emitters` + `count trails`.
- **AC2** Played emitters: `notes.txt` lists each emitter or trail the Fireball plays, its source file and
  index, texture, blend, lifetime, rate, start time and the phase it plays in (flight or impact) with the
  values read, and lists each one it does not draw with the reason (4 of them: 3 distortion, 1 mesh).
  The 5 flat ones in the impact (flash, smoke, ring, shock wave, sparkling) and the 4 in flight (2 emitters,
  2 trails) are all "played = true"; 9 played + 4 not drawn = the 13 of AC1.
- **AC3** Values against the file: for the flame (`point.pet` index 2) the notes log lifetime, size at birth
  and at end (23.5 → 73.2 units) and rate (about 43 per second) as read, and the same measured in the run:
  a particle's age at death within 1 update of 0.5 s, and the number born in the first second within 15 % of the
  rate. For the flash (index 1): lifetime 0.15 s, size 409.5 → 129. For the ring (`splode.pet`): lifetime 0.22 s,
  size 20.8 → 555.5. Each measured value is logged next to the read one with "equal within tolerance = true".
- **AC4** `fireball_flight_a.png` (Fireball in flight toward the right, 300 px from the player) shows a
  flame head with sparks and a fire streak behind it, turned to the flight direction, in the game's orange
  and white; no black or white rectangle around any particle. The streak is longer than the head and thins
  to a point.
- **AC5** `fireball_impact_a.png` (+60 ms after the burst) shows the flash and the flame, `fireball_impact_ring.png`
  (+133 ms) shows the ring near the area's edge, `fireball_impact_b.png` (+250 ms) shows the smoke clearly (the
  ring has died by then: its lifetime is 0.22 s), and `fireball_impact_c.png` (+700 ms)
  shows only the last of the smoke. The effect is gone by +1000 ms: `notes.txt` logs "fireball particles
  alive at +1000 ms = 0". The ring's width at its biggest is logged next to the area diameter
  (`FireballArt.AREA_DIAMETER`) and is within 30 % of it.
- **AC6** Same run, same picture: two plays of the Fireball impact with the same start produce identical
  particle counts at +100 ms and +250 ms (logged; "deterministic = true").
- **AC7** Old numbers gone: `notes.txt` logs that the Fireball explosion layers no longer read `glow`, `updates`,
  `spread`, `rise` or `count` from `fireball_effect.txt` (the number of those keys still read = 0), and which
  scale constants remain (size and speed), with their values.
- **AC8** Behaviour unchanged: the Fireball's damage, area diameter, flight speed and the update it ends on are
  logged and equal to what `fireball_art_flight` / `fireball_flight` log today (the earlier values are quoted
  in the notes).
- **AC9** Speed: `particle_player_frame_time` plays a Fireball every 30 updates against ten Drowned for 300
  updates, with the Fireball impact on screen: the average frame time stays under 16.7 ms and no frame goes
  over 50 ms. It logs the peak number of live particles (under 600) and the count of loaded effect pictures
  before and after (equal).
- **AC10** Earlier scenarios `fireball_art_files`, `fireball_art_flight`, `fireball_flight`,
  `fireball_impact_a` / `_b` (use the names in `CaptureScenarios.java`), `ground_slam_use`,
  `molten_strike_use` and `t02_particle_files` end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `particle_player_fireball_flight`: a new Marauder in the Strand with a level 1 Fireball in the active slot,
  nothing else near. Fire toward the right. Shoot `fireball_flight_a` when the head is 300 px from the player
  and `fireball_flight_b` 8 updates later; log the played flight emitters (AC2) and the first-second count (AC3).
- `particle_player_fireball_impact`: a Drowned 400 px to the right, idle. Fire. Shoot `fireball_impact_a`, `_b`,
  `_c` at +60, +250 and +700 ms after the burst begins; log AC1, AC2, AC3, AC5, AC6 (play the impact twice for
  the determinism check), AC7, AC8.
- `particle_player_frame_time`: AC9; log average and slowest frame, peak live particles and pictures held.

# Allowed differences
- The size and speed scale constants that turn the game's units into pixels may be chosen so the ring's lit
  edge reaches the area's diameter, as in spec 062 (one number each, logged): the game's own unit scale is
  **unverified**. Nothing else may be tuned by eye.
- Particles drawn as flat pictures (the game draws some on 3D planes with lighting).
- The distortion emitters and the mesh emitter are left out and listed (AC2).
- Exact particle counts and random placement differ from the game's; the rates and lifetimes do not.
- The additive look on the sand may differ in strength from the game's lit ground, as the game adds the fire's
  light to the floor; the player uses the blend the file names and nothing stronger.

## Retry notes (user, 2026-12-01): read before anything else
Why it was blocked: claude-code passed attempts 2 and 3. claude-data and claude-look failed every attempt on
the same two looks, and attempt 3 **only added measurements and changed nothing on screen**. Don't do that again:
change what is drawn.
1. **The particle player now exists on main** (spec 087, Ground Slam, accepted; `ParticlePlayer.java`,
   `ParticleFile.java`). This retry's old code was written before it, so expect conflicts: keep main's player and
   move the Fireball onto it. Don't keep two players. Ground Slam must still look and log as spec 087 left it.
2. **No flame head in flight (AC4).** Ours is a thin 110 px orange lance with specks behind it. The real Fireball
   reads as a bright yellow-white core with an orange body about half a Drowned tall, and a streak that thins to a
   point. Find out why the head emitter (`point.pet`, `fire_bits_2x2_dxt5`, size 23.5 → 73.2 units) comes out
   tiny and faint: check the units-to-pixels scale used for size, the additive blending and the material's
   brightness, and whether the `.ao` also attaches a mesh or a sprite core to the projectile (F17's
   `fireball_head.png` drew a readable head: compare with it). Crop the head out of your screenshot at 4x zoom
   and look at it before you finish.
3. **The ring at +250 ms (AC5) was a spec mistake**: `splode.pet` gives the ring a 0.22 s lifetime, so it is
   always gone at +250 ms. AC5 is changed below: the ring is shot at +133 ms; +250 ms shows the smoke, which
   must be clearly visible (grey-brown, not a faint smudge).
Reviewers: judge AC5 as written below, not as in the earlier attempts.
