---
id: 109-bleed-poison-ailment-effects
title: Play the bleeding and poisoned looks on a monster from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 109-bleed-poison-ailment-effects.md
scenarios: ailment_effects, ailment_effects_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Sixteenth slice of F20 (done: 088 to 097, 105 to 108; 100 gave Burning Arrow its own art, burn included). What is left of
F20 is the looks of the **damage-over-time ailments** that supports and skills put on a monster. The project has the
rules (bleed: spec 031 `Monster.bleed`; poison: spec 105 `Monster.poison`, stacks) and today shows them only as a small
mark (`Hud.drawBleedMark`) and floating numbers; the monster's body shows nothing. The game gives each ailment a body
effect through `T:buffdefinitions` -> `T:buffvisuals`:
- **Bleeding**: `T:buffdefinitions` r140 `bleeding` -> `BuffVisualsKey` `puncture` (`T:buffvisuals` r145,
  `EPKFiles1` = `metadata/effects/spells/rupturing_strike/epk/standing.epk` for small monsters, `mid_standing.epk`,
  `large_standing.epk`), and r141 `bleeding_moving` -> `puncture_moving` (r146, `.../epk/walking.epk`, `mid_walking.epk`,
  `large_walking.epk`). The game switches the picture when the bleeding monster moves (the same rule that triples the damage).
- **Poison**: `T:buffdefinitions` r10 `poison` -> `T:buffvisuals` r11 `poison`, `EPKFiles1` =
  `metadata/effects/statusailments/poisoned_02.epk` (and a `monsters/mid_monsters/` and `monsters/large_monsters/` copy).

This slice exports those `.epk` files with `export_particles.py` (spec 085) and plays their flat emitters with
`ParticlePlayer` (spec 087) on a bleeding or poisoned monster for as long as the ailment lasts. **Ignite stays out**:
Burning Arrow's burn (spec 100) is already played from the game's data; the generic `Ignited.epk` (`T:buffvisuals` r2) is
left to a later slice. Spectral Throw (a 3D attach) and the supports without a look (Momentum, Lifetap, Ancestral Call,
Faster Attacks) stay out too.

# Scope
1. **Export.** Three out files, so each play has its own: `resources/poe/skills/bleed/bleed_particles.txt` from
   `.../rupturing_strike/epk/standing.epk` and `.../walking.epk` (two start files in one out file; the file marks which
   emitter comes from which), `resources/poe/skills/poison/poison_particles.txt` from `.../statusailments/poisoned_02.epk`.
   Use the **small** monsters' file (the first entry of `EPKFiles1`) because the Drowned, the Sand Spitter and the player's
   other targets in scope are small; the size ladder (`mid_`, `large_`) is logged by name, not exported. Read the script's
   usage first; PoE closed; lower-case game paths; no raw `translate` of an `.ao` by hand. `--note` lines name the table
   rows (buffdefinitions r140 / r141 / r10; buffvisuals r145 / r146 / r11). Commit the text files and their PNGs. Anything
   the script cannot read goes in as `unread`; no hand-written numbers. `notes.txt` logs each start file's `visited` and
   `unread` lines, emitter, trail and mesh counts, and which of `EPKFiles1` entry is which size (as far as the table says;
   otherwise **unverified**).
2. **Play them.** A class `AilmentArt` (one place for both ailments, after `HallowingFlameArt`): loads the two files, one
   play per ailment per monster **attached to the monster** (follows its feet each update; if an emitter names a bone
   group the project has no skeleton for, use the monster's feet and log it, as in spec 108), a `setShown` switch for the
   "effect off" picture, a warm-up draw at loading. Mesh, distortion and trail parts the player cannot draw are listed
   (count, names), not played. No number from a file is copied into Java: sizes, times, colours, blends, speeds and gravity
   come from the file, scaled only by `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When each plays.**
   - Bleed: from the update `Monster.bleed` takes (a weaker bleed that is ignored starts nothing) until the bleed ends, the
     monster dies, or it is replaced. The standing play runs while the monster stands, the walking play while
     `Monster.isMovingNow()` is true; switching stops the first play's emitters (live particles finish their lives) and
     starts the other. Not both emitting at once.
   - Poison: from the update the first poison stack is added until the last stack ends or the monster dies. A second or
     third stack **does not** start a second play (one poison play per monster, logged).
   - A looping or one-shot file is read as the file says (`emitter_duration`, `start`, `end=`), as in spec 108; a one-shot
     file starts again while the ailment lasts (the cycle length from the file, logged, **unverified** reading).
   - The emitters stop emitting at the end update, the live particles finish their lives.
4. **Size against the monster.** `notes.txt` logs, for each ailment, the largest extent of the lit pixels around the
   Drowned's feet in pixels next to the Drowned's drawn height and the ratio. Nothing is resized; a mismatch is a finding.
5. **The old look.** `Hud.drawBleedMark` and the floating numbers **stay** (the game also shows the buff icon and the
   numbers). If a file gives nothing drawable for an ailment, `notes.txt` says what was found, that ailment's pictures are
   reported not applicable, and nothing else changes.
6. **Gameplay does not change.** Bleed share, time, moving multiplier, poison share, stacking, mana, damage numbers and
   tooltips stay as in specs 031 and 105. The effect adds no actor and no collision.
7. **Draw order.** Flat emitters under the creatures, `FaceCamera` ones over them, as in spec 087.

# Out of scope
- Ignite (the generic `Ignited.epk`), Hallowing Flame, Burning Arrow, chill, shock, freeze, stun looks.
- Spectral Throw, Momentum, Lifetap, Ancestral Call, Faster Attacks, Multiple Projectiles, Increased Area, Ruthless.
- The mid and large monster variants, sounds, rendering 3D parts to sprites, changing any number, the buff icon art.

# Acceptance criteria
- **AC1** `bleed_particles.txt` and `poison_particles.txt` exist; each one's `visited` lines name every `.epk`, `.pet`,
  `.trl`, `.mat` reached and every texture they name exists as a PNG beside it. `notes.txt` logs the counts, what is played
  and what is not (reason each), and the table rows that picked the files.
- **AC2** For each played emitter `notes.txt` logs file, index, texture, blend, lifetime, count (`rate x emitter duration`)
  or "continuous", size at 0 and 1, alpha at 0 and 1, `start` line, and which ailment / posture (bleed standing, bleed
  walking, poison) it belongs to. No emitter plays that the files do not name.
- **AC3** Timing as the file says: for each played non-continuous emitter, the logged mean age at death is within 1 update
  (17 ms) of its `lifetime` (or the clamp-corrected mean when `lifetime_variance` is set, as in spec 087). After an ailment
  ends the last particle is gone within `longest lifetime + 2 updates`.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world unit
  constant) and what was removed (expected: nothing). The size log of scope 4 is present for both ailments.
- **AC5** Pictures on the Strand (the Marauder, Drowned in reach, fixed seed; bleed set up as spec 031's `bleed_use`, poison
  as spec 105's `g11_viper_strike`): `ailment_bleed_a` = the update the bleed takes (standing monster), `_b` = 1 s later,
  `ailment_bleed_walk` = 1 s after the monster starts walking, `ailment_bleed_end` = `longest lifetime + 2 updates` after the
  bleed ends; `ailment_poison_a` = the update of the first stack, `_b` = 1 s later with 3 stacks, `_end` = `longest lifetime
  + 2 updates` after the last stack ends; `ailment_no_effect` = effect off at `ailment_bleed_b`. Lit-pixel counts around the
  monster are logged, so a vanished effect is a number (> 0 at the `_b` and `_walk` shots; 0 at the `_end` ones).
- **AC6** Gameplay unchanged: with the same seed, effect on and off, the log gives the same bleed damage per second
  (standing and walking), the same bleed and poison times (5 s and the skill's, +- 0.2), the same poison stack count and
  damage per second, the same monster life after 5 s and the same mana. A bleed refused as weaker logs 0 plays; three poison
  stacks log 1 play. After both ailments end and the effect finishes, the live particle count is 0.
- **AC7** Each play starts on the update its ailment starts, with its logged centre within 2 px of the monster's feet; 10
  samples while the monster walks follow its feet within 2 px; the bleed's play switches between standing and walking
  within 1 update of `isMovingNow()` changing (logged for two switches); the play stops emitting on the update the ailment
  ends and on the monster's death.
- **AC8** Determinism: two runs with the same seed give the same particle positions 300 ms after each ailment starts (32 of
  32 sampled equal, per ailment).
- **AC9** Speed, in `ailment_effects_frame_time`: five Drowned standing, each bleeding, and five more each poisoned with
  three stacks (ten plays at once), for 300 updates: the average frame time stays under 16.7 ms and no frame goes over 50
  ms. Peak live particles are logged next to the bound the implementer works out from the exported files (per play: sum
  over played emitters of `rate x (min(emitter duration, ailment time) + lifetime)`, or `rate x lifetime` for a continuous
  one; times 10 plays), shown in `notes.txt`, and stay under 1.5 times that bound; new `BufferedImage`s created while
  drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: `bleed_use`, `attack_supports_numbers`, `g11_viper_strike`,
  `g11_shadow_frame_time`, `g09b_burning_arrow`, `hallowing_flame_effect`, `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `ailment_effects`: as AC5; sets up the bleed and the poison, shoots the pictures, runs once more with the effect off, and
  logs AC1 to AC4 and AC6 to AC8.
- `ailment_effects_frame_time`: AC9; one screenshot with the ten monsters.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, the looping of a one-shot file, which size entry of `EPKFiles1` fits
  the Drowned, where on the body the particles attach (feet used where no skeleton bone exists) are **unverified**.
- If a file's emitters are only trails, meshes or distortions the player cannot draw, `notes.txt` says what was found and
  that ailment's pictures are reported not applicable; the mark and numbers stay.
