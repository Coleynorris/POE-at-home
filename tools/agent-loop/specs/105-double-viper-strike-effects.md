---
id: 105-double-viper-strike-effects
title: Play Double Strike's slashes and Viper Strike's poison strike from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 105-double-viper-strike-effects.md
scenarios: double_strike_effect, viper_strike_effect, strike_effects_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Twelfth slice of F20 (done: 088 Decoy Totem, 089 Molten Strike, 090 Leap Slam, 091 Shield Charge, 092 warcries,
093 Steelskin and Fortify, 094 Vitality, 095 Shield Crush, 096 Melee Splash, 097 Flamewood; 100 gave Burning Arrow
its own art). The three listed skills with no effect file (Vigilant Strike, Added Fire Damage) were checked in
specs 096 and 097: nothing to do. What is left are the skills of the new classes (specs 099 to 104), which hit with
no effect of the game's. This slice does the two **melee strikes of the Duelist and the Shadow**:

- **Double Strike** (spec 101): the game's `miscanimated` rows `DoubleStrikeImpact1` r2269 -> `metadata/effects/spells/double_strike_02/doubleslash_01.ao`
  and `DoubleStrikeImpact2` r2270 -> `doubleslash_02.ao`, and, against a bleeding target,
  `DoubleStrikeImpactAgainstBleeding1` r2271 -> `bleedslash_01.ao` and `...Bleeding2` r2272 -> `bleedslash_02.ao`
  (the first and the second strike each have their own file; **unverified** that 1 = first strike).
- **Viper Strike** (spec 102): `ViperStrikeEffect` r28 -> `metadata/effects/spells/viper_strike/rig.ao`, and
  `ViperStrikeOrb` r27 -> `metadata/effects/spells/orbs/rig_poisonstrikes.ao` (the orbs of poison stacks: **unverified**
  that they belong to the strike's hit; read the file). `ViperStrikeEffectQuiet` r2615 (`rig_quiet.ao`) is the quiet
  copy: log it, do not play it.

Holy Strike, Spectral Throw, Hallow, Arcane Surge, Prismatic Burst, Chance to Bleed / Poison have no slice here
(left for the next specs). T:grantedeffects shows `Animation` null for Double Strike r280 and Viper Strike r1096, so the
table does not name these files: the picking is by `miscanimated` ids and is **unverified**; the implementer logs it.

This slice exports the files with `export_particles.py` (spec 085) and plays their flat emitters with the existing
`ParticlePlayer` (spec 087) as the hit effect. Rules, damage, bleed, poison, timing of the hits do not change.

# Scope
1. **Export.** Two files, one per skill:
   `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py <.ao paths> resources/poe/skills/double_strike/double_strike_particles.txt`
   (the four `double_strike_02` files) and
   `resources/poe/skills/viper_strike/viper_strike_particles.txt` (`rig.ao` and `rig_poisonstrikes.ao`). Read the
   script's usage first; PoE closed; the game's paths are lower-case in the file list. First list the folders
   `metadata/effects/spells/double_strike_02/` and `metadata/effects/spells/viper_strike/` with the data tool and log
   what is there; export the files that exist and say which are missing. Add `--note` lines with the table rows that
   picked each file. Commit the text files and their PNG textures. A feature the script cannot read goes in as
   `unread`; no hand-written numbers. `notes.txt` logs per file: emitters, trails, meshes, every `visited` and
   `unread` line.
2. **Play them.** Follow the pattern of `HeavyStrikeArt` / `MeleeSplashArt` / `ShieldCrushArt` (a small class that
   loads the file, one part per emitter, `start`, a `setShown` switch for the "effect off" picture, a warm-up draw at
   loading): `DoubleStrikeArt` and `ViperStrikeArt`. Lines the reader skips are either added in a generic way or listed
   as not played with the reason; mesh and distortion emitters are not played, they are listed (count, names). No
   number from the file is copied into Java: sizes, times, colours, blends, speeds and gravity come from the file,
   scaled only by `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When each file plays.**
   - Double Strike: file 1 at the **first** strike's hit, file 2 at the **second** (150 ms later, spec 101), each
     at the struck monster's position, oriented along the player-to-monster direction **if** the emitters use a
     direction (log it; **unverified**). The bleeding files play instead of the plain ones when the struck monster is
     bleeding at that moment (the build knows: spec 031). A strike that misses plays nothing, as today.
   - Viper Strike: `rig.ao` at the struck monster at the hit; `rig_poisonstrikes.ao` where its name and `start` lines
     put it (the hit, or when the poison starts ticking): decided from the file, logged with the reason (**unverified**).
     A miss plays nothing. The 4 s poison duration and the poison ticks are unchanged.
   Each played emitter logs file, `start` line and where it plays.
4. **Size against the rule.** `notes.txt` logs, for each skill, the distance from the monster's feet at which the lit
   pixels of the effect end (largest extent) next to the weapon's reach in pixels (Rusted Sword and Glass Shank:
   reach 11 units x `Player.PIXELS_PER_UNIT`, spec 101/102) and the ratio. Nothing is resized to match; a mismatch is a
   finding. The largest emitter size in pixels is logged next to the Drowned's drawn height and the ratio.
5. **The old look goes away.** If the hit of these two skills is today drawn by a generic slash or flash shared with
   other skills, it stays for them; for these two skills the generic hit picture is not drawn when the game's effect
   plays (say in `notes.txt` what was removed). If a file gives nothing drawable for a skill, that skill keeps its
   present look and `notes.txt` says why.
6. **Gameplay does not change.** Hit times, the 150 ms gap, damage, bleed and poison chances, mana, tooltips stay as in
   specs 101 and 102. The effect adds no actor and no collision.
7. **Draw order.** Flat emitters under the creatures, `FaceCamera` ones over them, as in spec 087.

# Out of scope
- Holy Strike, Spectral Throw, Hallow, Arcane Surge, Prismatic Burst, Chance to Bleed / Poison supports, Burning
  Arrow (done by 100), the ignite or bleed drawings on monsters, sounds (`DoubleStrikeSoundEffect` r161 is only a sound).
- Rendering 3D parts into sprites; changing any skill number; the weapon swing sprite.
- Dual-wield (the second hand's separate effect), Vaal Double Strike, microtransaction (`Microtransactions/...`) files.

# Acceptance criteria
- **AC1** Both text files exist; their `visited` lines name every `.ao`, `.epk`, `.pet`, `.trl`, `.mat` reached, and
  every texture they name exists as a PNG beside it. `notes.txt` logs the two folder listings, the counts, what is
  played and what is not (reason each), the unused file lines by name, and the rows that picked each file.
- **AC2** For each played emitter `notes.txt` logs file, index, texture, blend, lifetime, `rate x emitter_duration`
  (count) or "continuous", size at 0 and 1, alpha at 0 and 1, `start` line and the moment it plays. No emitter plays
  that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is within 1
  update (17 ms) of its `lifetime` (or the clamp-corrected mean when `lifetime_variance` is set, as in spec 087). The
  last particle of a play is gone within `longest lifetime + 2 updates` after the hit.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world unit
  constant) and what was removed (scope 5). The size logs of scope 4 are present.
- **AC5** Double Strike pictures on the Strand (a Duelist with the Rusted Sword, level 1 Double Strike, one Drowned
  40 px inside reach, fixed seed): `double_strike_effect_a` = the update the first strike hits, `_b` = the update the
  second hits (150 ms later), `_c` = 300 ms after the second, `_d` = the same with the Drowned bleeding (bleeding
  files), `double_strike_effect_no_effect` = the effect off at the first hit. Lit-pixel counts of the effect around the
  monster are logged for each (a vanished effect is a number: > 0 at the hit, 0 after `longest lifetime + 2 updates`).
- **AC6** Viper Strike pictures (a Shadow with the Glass Shank, level 1 Viper Strike, one Drowned inside reach, fixed
  seed): `viper_strike_effect_a` = the update the hit lands, `_b` = 250 ms later, `_c` = 1 s later (the poison ticking),
  `_d` = 4.5 s later (poison over), `viper_strike_effect_no_effect` = effect off at the hit. Lit-pixel counts logged.
- **AC7** Gameplay is unchanged: with the same seed, effect on and off, the log gives the same hit updates, the same
  damage numbers per hit (Double Strike's two hits each with its roll), the same bleed and poison results and the same
  mana as specs 101 and 102's `g10_double_strike` and `g11_viper_strike` log. A missed strike logs 0 plays. After the
  last effect ends the live particle count is 0.
- **AC8** The effect follows the rules' moments: Double Strike's two plays start 9 updates apart (150 ms at 60 updates a
  second) at the monster's position (logged centre within 2 px of the monster's feet); Viper Strike's play starts on the
  hit update. A skill used with no weapon (nothing happens, spec 101/102) logs 0 plays.
- **AC9** Determinism: two runs with the same seed give the same particle positions 300 ms after the hit (32 of 32
  sampled equal), for each skill.
- **AC10** Speed, in `strike_effects_frame_time`: the Duelist using Double Strike on ten Drowned for 300 updates, then
  the Shadow using Viper Strike on ten for 300 updates: the average frame time stays under 16.7 ms in each, no frame
  over 50 ms; peak live particles are logged next to the bound computed from the exported files (sum over played
  emitters of `rate x min(lifetime, ...)` for the plays alive at once, shown in `notes.txt`) and stay under 1.5 times that
  bound; new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC11** Earlier scenarios still run without an exception: those of specs 101, 102, 087 to 097, 100 and
  `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `double_strike_effect`: as AC5; sets up spec 101's `g10_double_strike`, shoots the pictures, runs once more with the
  effect off, and logs AC1 to AC4, AC7 to AC9 for Double Strike.
- `viper_strike_effect`: as AC6, from spec 102's `g11_viper_strike`; logs the same ACs for Viper Strike.
- `strike_effects_frame_time`: AC10; one screenshot with both skills' effects under way is not required, one of the
  Duelist's is enough.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, which file is which strike, and when each emitter starts are
  **unverified**.
- The picture's size may differ from the weapon's reach; it is logged (scope 4), not fixed.
- If a folder is empty or its files hold only trails, meshes or distortions the player can't draw, `notes.txt` says what
  was found and what it would look like; that skill is then done with its present look kept and its effect pictures
  reported as not applicable (the other skill still has to pass).
