---
id: 096-melee-splash-particle-effect
title: Play Melee Splash's area effect from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 096-melee-splash-particle-effect.md
scenarios: melee_splash_effect, melee_splash_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Eighth slice of F20 (spec 088 Decoy Totem, 089 Molten Strike, 090 Leap Slam, 091 Shield Charge, 092 warcries, 093
Steelskin and Fortify, 095 Shield Crush; 094 Vitality's aura is blocked, do not redo it here). Vigilant Strike has no
effect of its own beyond Fortify (done in 093: its `GrantedEffect` row r5087 has no effect file, only the `HeavyStrike`
animation), so the next skill part left is the **Melee Splash support**. Its rules work (spec 057): each monster a
supported strike hits splashes the monsters around it for 60 % of the damage. What is drawn for the splash is
`SkillEffects.SplashRing` (a pale disc with a bright rim that lasts `SPLASH_UPDATES` = 16 updates; the code's own
comment calls it a placeholder). The game's effect is `miscanimated` r3368 `MeleeSplash` ->
`Metadata/Effects/Spells/supports/melee_splash/melee_splash.ao` (EffectCategory 2, `unknown_0` 200: meaning
**unverified**). This slice exports that file with `export_particles.py` (spec 085) and plays its flat emitters with
the existing `ParticlePlayer` (spec 087) at each struck monster's feet in place of the placeholder ring. The rules,
the radius and the damage do not change.

# Scope
1. **Export.** Run `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py <start file> <out file>` (read
   the script's usage first; PoE closed; the game's paths are lower-case in the file list):
   `resources/poe/skills/melee_splash/melee_splash_particles.txt` from `melee_splash.ao`. First list the folder
   `metadata/effects/spells/supports/melee_splash/` with the data tool and log what is there (the planner could not
   run the tool, so the file names are **unverified**). If the `.ao` is missing or names no emitter, say so in
   `notes.txt`, keep the placeholder ring, and finish the slice by reporting exactly that (see Allowed differences).
   Commit the text file and its PNG textures. If `export_particles.py` fails on a feature (an `.epk` field, a curve
   type, a graph), list it as `unread`; do not hand-write numbers. `notes.txt` logs how many emitters, trails and
   meshes the file holds and every `visited` and `unread` line.
2. **Play it.** Reuse `ParticleFile` and `ParticlePlayer`. Follow the pattern of `ShieldCrushArt` / `WarcryArt` /
   `BuffArt` (a small class that loads the file, gives each emitter a part, exposes `start`, has a `setShown` switch
   for the "effect off" picture and a warm-up draw at loading). A line the reader skips is either added to the reader
   in a generic way or listed in `notes.txt` as not played, with the reason. Mesh and distortion emitters are not
   played; they are listed (count and names). No number from the file is copied into Java: sizes, times, colours,
   blends, speeds and gravity come from the file, scaled only by `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **Where and when it plays.** One play per splash, started on the update the splash hits happen (the update
   `ZoneScene` calls `addSplashRing` today), centred on the **struck monster's feet** (the splash's centre in spec 057,
   not the player), `XYLock` emitters flat on the ground. If a swing splashes several monsters (each main target
   splashes its neighbours), each splash centre gets its own play; plays are independent. The play's start lines are
   decided as in spec 095 and logged per emitter (part, the `start` line that decided it; the reading is
   **unverified**).
4. **Size against the rule.** The game's picture has its own size; the project's splash radius is spec 057's guess
   (90 px at level 1, +3 % per level step up to 103.5 px at level 6). `notes.txt` logs, for splash levels 1 and 6, the
   distance from the centre at which the lit pixels of the effect end (the farthest lit pixel at the moment of the
   largest extent) next to the rule's radius, and their ratio. The radius is **not** resized to match and the picture
   is **not** scaled to it; a mismatch is listed as a finding, not fixed here.
5. **The old ring goes away.** `SplashRing`, `addSplashRing`'s drawing and `SPLASH_UPDATES` are removed from the
   picture; `countSplashRings` is replaced by the live play count. If the file gives nothing flat to draw, the ring
   stays and `notes.txt` says why.
6. **Gameplay does not change.** Which monsters are splashed, the radius, the 60 % damage, hit chances, mana and the
   Ancestral Call interplay stay as in spec 057. The effect adds no actor and no collision.
7. **Draw order.** Flat emitters under the creatures, `FaceCamera` ones over them, as in spec 087.
8. **Sizes logged.** Log the largest size in pixels of the biggest emitter next to the Drowned's drawn height and the
   ratio. The picture is not resized to match.

# Out of scope
- Added Fire Damage, Flamewood (still to do in F20, their effects may be none: check in a later slice) and Vitality's
  aura (spec 094, blocked); the other skills already done.
- Changing any Melee Splash number or rule; sounds; lighting; rendering 3D parts into sprites; Lifetap.

# Acceptance criteria
- **AC1** `melee_splash_particles.txt` exists (or `notes.txt` says exactly why not, see Allowed differences); its
  `visited` lines name every `.ao`, `.epk`, `.pet`, `.trl` and `.mat` reached from `melee_splash.ao`, and every
  texture they name exists as a PNG beside it. `notes.txt` logs the folder listing, the emitter, trail and mesh
  counts, the ones played, the ones not played (reason each), and the file lines the code does not use (by name).
- **AC2** For each played emitter `notes.txt` logs file, source, index, texture, blend, lifetime,
  `rate x emitter_duration` (particle count) or "continuous", size at 0 and 1, alpha at 0 and 1, and its `start`
  line. No emitter is played that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is within
  1 update (17 ms) of its `lifetime` (or of the clamp-corrected mean when `lifetime_variance` is set, as in spec
  087). The last particle of a play is gone within `longest lifetime + 2 updates` after its start.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world unit
  constant) and the constants of the old ring that were removed. The size log of scope 8 and the size-against-rule
  log of scope 4 are present.
- **AC5** Screenshots on the Strand sand, the Marauder with a Driftwood Club, Melee Splash linked to Heavy Strike at
  level 1, one Drowned struck at 120 px and two more within the splash radius of it, fixed seed:
  `melee_splash_a` / `_b` / `_c` / `_d` = 0 ms, 150 ms, 400 ms and 1 s after the strike. One more,
  `melee_splash_no_effect`, with the effect off at 150 ms, shows only the monsters and the hit numbers. Lit-pixel
  counts of the effect around the struck monster at each moment are logged, so a vanished effect is a number (0 at
  1 s + the longest lifetime is expected; an effect that is not lit at 150 ms fails).
- **AC6** Gameplay is unchanged: with the same seed the log shows the same splashed monsters, the same damage (each
  splash hit 60 % of the strike's), the same mana and the same hit updates with the effect on and off, as spec 057's
  `melee_splash_use` logs them. After the last effect ends, the live particle count is 0.
- **AC7** A strike that splashes two monsters shows two plays in the log, each started on the update of the hit and
  centred on its own struck monster's feet (the logged centre differs from the player's position); the live play
  count is logged.
- **AC8** Determinism: two runs with the same seed give the same particle positions 300 ms after the strike (32 of 32
  sampled equal).
- **AC9** Speed, in `melee_splash_effect_frame_time`: three Melee Splash strikes in the same update on three groups of
  monsters (six splashes), 300 updates; the average frame time stays under 16.7 ms, no frame over 50 ms; peak live
  particles logged and under 600; new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: those of specs 057, 087, 088, 089, 090, 091, 092, 093 and
  095 and `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `melee_splash_effect`: as above. Sets up spec 057's `melee_splash_use` (Heavy Strike with Melee Splash, a target and
  two neighbours), shoots the AC5 pictures, runs once more with the effect off for `melee_splash_no_effect`, and logs
  AC1 to AC4 and AC6 to AC8 (the headless parts need no screen).
- `melee_splash_effect_frame_time`: AC9; one screenshot with the splashes under way.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, and the reading of when each emitter starts are
  **unverified**.
- The picture's size may differ from the project's radius; it is logged (scope 4), not fixed.
- If the folder is empty, the `.ao` names no emitter, or the file holds only trails, meshes or distortions the player
  can't draw, `notes.txt` says exactly what was found and what it would look like; the slice is then done with the
  placeholder ring kept and AC2, AC3, AC5 (effect pictures), AC7 and AC8 reported as not applicable.
