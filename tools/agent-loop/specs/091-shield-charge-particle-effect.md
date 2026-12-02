---
id: 091-shield-charge-particle-effect
title: Play Shield Charge's dash, impact and ground kick-up from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 091-shield-charge-particle-effect.md
scenarios: shield_charge_effect, shield_charge_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Fourth slice of F20 (spec 088 Decoy Totem, 089 Molten Strike, 090 Leap Slam): **Shield Charge**. The dash
itself (spec 056: `Dash`, distance, damage scaling, push, stun) works, but the player sees no effect of its
own along it or at its end. No `miscanimated` row names Shield Charge's effect (`lookup.py miscanimated Id~=harge`
finds nothing), but the game's files hold the folders `metadata/effects/spells/shield_charge/` (`rig.ao`),
`shield_charge_002/` (`shield_charge/shield_charge.ao`, `shockwave_charge/shockwave_charge.ao`, `impact/impact.ao`)
and `shield_charge_003/` (`shield_charge.ao`, `shield_impact.ao`, `impact_aoe.ao`, `circle_aoe.ao`, `kickup.ao`,
`charge_dash.epk`, `ghost_shield.epk`, `shield_hit_flash.epk`, `shield_fade.epk`, `shield_fade_in.epk`). This
slice exports them with `export_particles.py` (spec 085), plays their flat emitters with the existing
`ParticlePlayer` (spec 087) along the dash and at its end, and keeps the numbers out of Java. The cries,
Steelskin, Vigilant Strike, Shield Crush, Vitality and the supports stay later slices.

# Scope
1. **Choose the version, then export.** The three folders are three generations of the same skill; no table says
   which the installed game plays (**unverified**). Use `shield_charge_003` (the highest number, the newest) as
   the start files: `shield_charge.ao`, `shield_impact.ao`, `impact_aoe.ao`, `circle_aoe.ao`, `kickup.ao` (the
   script follows what they name, `.epk` included). Run `python -X utf8
   C:/Projects/poe-extract/scripts/export_particles.py <those files> resources/poe/skills/shieldcharge/shieldcharge_particles.txt`
   (read the script's usage first; PoE closed). Commit the text file and its PNG textures. `note` lines say how
   the folder was chosen. `notes.txt` logs what `shield_charge/rig.ao` and `shield_charge_002` hold (file names
   only, counted, not exported) and why 003 was taken. If `export_particles.py` fails on an `.epk` feature, list
   it as `unread` as for Heavy Strike, do not hand-write numbers.
2. **Play it.** Reuse `ParticleFile` and `ParticlePlayer`. A line the reader skips (a curve type, a trail) is
   either added to the reader in a generic way, or listed in `notes.txt` as not played with its reason. 3D mesh
   emitters (the ghost shield is likely a model) are not played; they are listed (count and names). No number
   from the file is copied into Java: sizes, times, colours, blends, speeds, gravity come from the file, scaled
   only by `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When each part plays.** Each emitter's `start` line says its animation and moment. Give each emitter one of
   three parts: **dash** (follows the player's feet, from the first update of the dash to its last; emitters the
   file starts with the effect, `charge_dash`, `kickup`), **end** (at the player's final position when the dash
   ends: `shield_impact`, `impact_aoe`, `circle_aoe`, `shield_hit_flash`), or **not played**. Log, per emitter,
   the part and the `start` line that decided it. If the file does not separate them, play everything at the
   dash's start and say so (**unverified** reading). Loops stop when the dash ends; their last particles live
   out their lifetime.
4. **Gameplay does not change.** Dash length, speed, damage, push, stun, hit rule, mana cost and shield
   requirement stay as in spec 056. If the file's own timing differs from the project's dash time, the project's
   stays and `notes.txt` says by how much they differ.
5. **Draw order.** Flat (`XYLock`) emitters under the creatures, `FaceCamera` ones over them, as in spec 087.
6. **Sizes logged.** Log the largest size, in pixels, of the biggest flat emitter in the end part next to the
   charge's end-area radius in the project (read it from the code, units and px) and the difference. The picture
   is not resized to match.

# Out of scope
- The other skills of F20, Fireball, Heavy Strike, Leap Slam, Molten Strike, Decoy Totem.
- Changing Shield Charge's numbers or rules; sounds (`shield_charge_impact_audio.ao`); the game's lighting.
- Rendering the ghost shield or other 3D parts into sprites (listed only).

# Acceptance criteria
- **AC1** `resources/poe/skills/shieldcharge/shieldcharge_particles.txt` exists, its `visited` lines name every
  `.ao`, `.epk`, `.pet`, `.trl` and `.mat` reached from the start files, and every texture it names exists as a
  PNG beside it. `notes.txt` logs the emitter and trail counts read, the ones played, the ones not played (reason
  each), the file lines the code does not use (by name) and the contents of the other two folders (scope 1).
- **AC2** For each played emitter `notes.txt` logs source, index, texture, blend, lifetime,
  `rate × emitter_duration` (particle count), size at 0 and 1, alpha at 0 and 1, its `start` line, and the part
  it was given. No emitter is played that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is
  within 1 update (17 ms) of its `lifetime` (or of the clamp-corrected mean when `lifetime_variance` is set,
  stated as in spec 087). For the end part, its length in updates is logged and equals the longest
  `start time + emitter_duration + lifetime` of its emitters, within 2 updates.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the
  world-unit constant). The size log of scope 6 is present.
- **AC5** Screenshots on the Strand sand, the Marauder with a Splintered Tower Shield and Shield Charge (as spec
  056's `shield_charge_use` sets up), one Drowned in the path, fixed seed, dash of about 300 px:
  `charge_start` (+100 ms into the dash), `charge_mid` (half way), `charge_end_a` / `_b` / `_c` (+0, +150, +500 ms
  after the dash ends). One more, `charge_no_effect`, with the effect switched off, shows the old look. Lit-pixel
  counts of the effect at each moment are logged, so a vanished effect is a number (0 at +500 ms is fine when the
  file's effect is over by then; the log says which).
- **AC6** Gameplay is unchanged: with the same seed the log shows the same end position (equal to the value with
  the effect off), the same number of dash updates, the same monsters hit and pushed, the same damage and the
  Drowned's life after the charge. After the last effect ends, the live particle count is 0.
- **AC7** Determinism: two dashes with the same seed give the same particle positions 150 ms after the dash ends
  (32 of 32 sampled equal).
- **AC8** Speed, in `shield_charge_effect_frame_time`: three dashes started on the same update (three records,
  effect only, no extra gameplay), 300 updates; the average frame time stays under 16.7 ms, no frame over 50 ms;
  peak live particles logged and under 600; new `BufferedImage`s created while drawing: 0 per frame after the
  first.
- **AC9** Earlier scenarios still run without an exception: those of specs 056, 087, 088, 089 and 090 and
  `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `shield_charge_effect`: as above: Strand, Marauder with shield and Shield Charge, one Drowned in the path,
  fixed seed. Dashes once, shoots the AC5 pictures at their moments, runs a second time with the effect off for
  `charge_no_effect`, and logs AC1 to AC4, AC6 and AC7 (the headless parts for AC3 and AC7 need no screen).
- `shield_charge_effect_frame_time`: AC8; one screenshot at +300 ms.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, the choice of `shield_charge_003` and which animation is
  the dash or the end are **unverified**.
- The end picture's size may differ from the project's end radius (logged, scope 6).
- If the files hold only trails or meshes the player can't draw, that part is listed in `notes.txt` with what was
  found and what it would look like; the slice is done when the other parts play. If there is no flat emitter at
  all, the slice is still done when `notes.txt` says exactly that and the old look is kept.
