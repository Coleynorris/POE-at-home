---
id: 107-prismatic-burst-effects
title: Play Prismatic Burst's fire, cold and lightning bursts from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 107-prismatic-burst-effects.md
scenarios: prismatic_burst_effect, prismatic_burst_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Fourteenth slice of F20 (done: 088 to 097, 105, 106; 100 gave Burning Arrow its own art). The Scion's **Prismatic Burst**
(spec 104) is the spell Prismatic Burst Support triggers on a hit. Today `PrismaticBurst.Flash` draws hand-made coloured
discs, and spec 104 said "no game effect file found". The planner found one: `T:miscanimated` r7144 `PrismaticBurstFire`
-> `metadata/effects/spells/elemental_burst/fire_burst.ao`, r7145 `PrismaticBurstLightning` -> `lightning_burst.ao`,
r7146 `PrismaticBurstCold` -> `cold_burst.ao` (the folder holds exactly these three files). This slice exports them with
`export_particles.py` (spec 085) and plays their flat emitters with `ParticlePlayer` (spec 087) in place of the hand-made flash.

**Spectral Throw stays out**: `T:grantedeffects` r2881 has no animation, `T:projectiles` has only microtransaction,
Fairgraves, Zana and monster rows (r99 to r124, r583), and `spectral_spinning_weapon/rig.ao` (T:miscanimated r1865
`SpectralSpinningWeaponAttach`) is an attach effect with a 3D model, `[ART]` work for a later spec. Rules, damage,
radius, cooldown, the element choice do not change.

# Scope
1. **Export.** `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py <the three .ao paths> resources/poe/skills/prismatic_burst/prismatic_burst_particles.txt`
   (read the script's usage first; PoE closed; lower-case game paths). One file with all three, each emitter tagged by
   its source `.ao`. `--note` lines name the table rows. Commit the text file and its PNG textures. Anything the script
   cannot read goes in as `unread`; no hand-written numbers. Do not run the data tool's raw `translate` on an `.ao`
   by hand: it follows every referenced file and runs for minutes. `notes.txt` logs emitters, trails, meshes, every
   `visited` and `unread` line, per element.
2. **Play it.** A class `PrismaticBurstArt` after `HolyStrikeArt` / `FlamewoodArt`: loads the file, one part per emitter
   grouped by element, `start(element, x, y)`, a `setShown` switch for the "effect off" picture, a warm-up draw at
   loading. Mesh, distortion and trail parts the player cannot draw are listed (count, names), not played. No number
   from the file is copied into Java: sizes, times, colours, blends, speeds, gravity come from the file, scaled only by
   `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When it plays.** On the update `ZoneScene.triggerPrismaticBurst` places a burst, at the hit monster's feet, using the
   chosen element's group only. Oriented as the file says (log if it uses a direction). Each emitter logs file, `start`
   line and where it plays. Whether the file's size matches the burst's radius is **unverified**: scope 4.
4. **Size against the rule.** `notes.txt` logs, per element, the distance from the centre at which the lit pixels end
   (largest extent) next to the burst's radius in pixels (`PrismaticBurst.radius` at the gem level) and the ratio. Nothing
   is resized; a mismatch is a finding. The damage area stays the burst's radius.
5. **The old look goes away.** `PrismaticBurst.Flash` and its colours (`disc`, `rim`, `glow`, `core`, `FLASH_UPDATES`) are
   removed when the file gives drawable emitters for that element. If one element's file gives nothing drawable, that
   element keeps the old flash and `notes.txt` says why. The element's `getColour()` stays (used by damage numbers).
6. **Gameplay does not change.** Element choice, damage, resists, the 800 ms cooldown, no mana, the trigger rules and the
   tooltip text of spec 104 stay. The effect adds no actor and no collision.
7. **Draw order.** Flat emitters under the creatures, `FaceCamera` ones over them, as in spec 087.

# Out of scope
- Spectral Throw's flying weapon, Arcane Surge, Chance to Bleed / Poison, Hallow, Momentum, other supports' looks.
- Sounds, rendering 3D parts to sprites, changing any number, `PrismaticRain*` rows (another skill).

# Acceptance criteria
- **AC1** `prismatic_burst_particles.txt` exists; its `visited` lines name every `.ao`, `.pet`, `.trl`, `.mat` reached and
  every texture they name exists as a PNG beside it. `notes.txt` logs the folder listing (3 files), counts per element,
  what is played and what is not (reason each), and the rows that picked each file.
- **AC2** For each played emitter `notes.txt` logs element, file, index, texture, blend, lifetime, count (`rate x emitter
  duration`) or "continuous", size at 0 and 1, alpha at 0 and 1, `start` line. No emitter plays that the file does not name.
- **AC3** Timing as the file says: for each non-continuous played emitter, the logged mean age at death is within 1 update
  (17 ms) of its `lifetime` (or the clamp-corrected mean when `lifetime_variance` is set, as in spec 087). The last
  particle of a burst is gone within `longest lifetime + 2 updates` of its start.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world unit
  constant) and what was removed (scope 5). The size logs of scope 4 are present for all three elements.
- **AC5** Pictures on the Strand (the Scion with Spectral Throw + Prismatic Burst linked, one Drowned, fixed seed, as spec
  104's `g13_burst`), one per element, forced by the scenario: `prismatic_burst_effect_fire_a` / `_cold_a` /
  `_lightning_a` = the update the burst starts, `_b` = 250 ms later, `_c` = 600 ms later; `prismatic_burst_effect_no_effect`
  = effect off. Lit-pixel counts around the monster are logged, so a vanished effect is a number (> 0 at `_a` and `_b` for
  each element; 0 after `longest lifetime + 2 updates`). The three elements' pictures differ in dominant colour (the
  logged mean hue of the lit pixels: fire in red-orange, cold in blue, lightning in yellow-white, as the files give
  them: logged, not forced).
- **AC6** Gameplay unchanged: with the same seed, effect on and off, the log gives the same elements chosen, the same
  damage numbers, the same cooldown behaviour (a hit 300 ms after a burst triggers none, 900 ms after triggers one) and the
  same mana as spec 104's `g13_burst` log. A missed hit logs 0 plays. After the last effect ends the live particle count is 0.
- **AC7** The play starts on the trigger update with its logged centre within 2 px of the hit monster's feet; the burst of a
  second monster hit 900 ms later starts its own play there (two plays alive at once logged).
- **AC8** Determinism: two runs with the same seed give the same particle positions 300 ms after the start (32 of 32
  sampled equal).
- **AC9** Speed, in `prismatic_burst_effect_frame_time`: the Scion attacking five standing Drowned with Prismatic Burst
  linked, for 300 updates (a burst per 800 ms at most): the average frame time stays under 16.7 ms and no frame goes over
  50 ms. Peak live particles are logged next to the bound the implementer works out from the exported files (the
  largest element's sum over played emitters of `rate x (emitter duration + lifetime)` times the number of bursts alive at
  once, which is `ceil(longest lifetime / 800 ms) + 1`), shown in `notes.txt`, and stay under 1.5 times that bound; new
  `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: those of specs 104, 087 to 097, 100, 105, 106 and
  `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `prismatic_burst_effect`: as AC5; sets up spec 104's `g13_burst`, forces each element in turn, shoots the pictures, runs
  once with the effect off, and logs AC1 to AC4 and AC6 to AC8.
- `prismatic_burst_effect_frame_time`: AC9; one screenshot with a burst in the air.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading and the match between the file's size and the burst's radius are
  **unverified**.
- If an element's emitters are only trails, meshes or distortions the player can't draw, `notes.txt` says what was found;
  that element keeps its old flash and its effect pictures are reported not applicable (the other elements still pass).
