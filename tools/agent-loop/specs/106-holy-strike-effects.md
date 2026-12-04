---
id: 106-holy-strike-effects
title: Play Holy Strike's hit and its Holy Armament's summon from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 106-holy-strike-effects.md
scenarios: holy_strike_effect, holy_strike_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Thirteenth slice of F20 (done: 088 Decoy Totem, 089 Molten Strike, 090 Leap Slam, 091 Shield Charge, 092 warcries,
093 Steelskin and Fortify, 094 Vitality, 095 Shield Crush, 096 Melee Splash, 097 Flamewood, 105 Double Strike and
Viper Strike; 100 gave Burning Arrow its own art). Vigilant Strike and Added Fire Damage have no effect file (specs 096,
097). What is left are the skills of the new classes (specs 099 to 104). This slice does the **Templar's Holy Strike**
(spec 103): the strike's own effect and the effect of the Holy Armament it summons.

The game's files (found by the planner with `lookup.py` and the data tool's file list):
- `T:miscanimated` r7995 `HolyStrikeWeaponSubstitute` -> `metadata/effects/spells/holy_strike/holy_mace.ao` (the
  armament's weapon), r7994 `HolyStrikeRefresh` -> `holy_mace_refresh.ao` (played when an armament's time is
  renewed or it is summoned again: **unverified**, read the file). The `Sirus` variants (r8054, r8055) are
  microtransaction art: not used.
- The folder `metadata/effects/spells/holy_strike/` holds seven `.ao` files: `holy_mace`, `holy_mace_refresh`,
  `holystrike_cl_unarmed`, `holystrike_onehand`, `holystrike_twohand`, `holystrike_staff`, `holystrike_staff_off`.
  T:grantedeffects r11443 `HolyStrike` has `Animation` `Melee`, active skill `holy_strike`, so the table does not
  name the strike's own file; the sceptre's hit uses `holystrike_onehand.ao` by the slot's name, as Heavy Strike's
  `heavy_strike_onehand.epk` was taken for a one-hand mace: **unverified**, the implementer logs it.

This slice exports them with `export_particles.py` (spec 085) and plays their flat emitters with the existing
`ParticlePlayer` (spec 087). **Spectral Throw has no slice here**: the table has no plain effect row for it (only
microtransaction, Fairgraves, Zana and monster copies, T:projectiles r99 to r124, r583) and its look is a thrown 3D
weapon (rendering it is `[ART]` work); it stays for a later spec. Rules, damage, armament numbers, timing do not change.

# Scope
1. **Export.** `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py <.ao paths> resources/poe/skills/holy_strike/holy_strike_particles.txt`
   for `holystrike_onehand.ao`, `holy_mace.ao` and `holy_mace_refresh.ao`. Read the script's usage first; PoE closed;
   the game's paths are lower-case. First list the folder with the data tool and log what is there; export the files
   that exist and say which are missing. Add `--note` lines with the table rows that picked each file and with "the
   one-hand file is picked by the slot's name (unverified)". Commit the text file and its PNG textures. A feature the
   script cannot read goes in as `unread`; no hand-written numbers. `notes.txt` logs emitters, trails, meshes, every
   `visited` and `unread` line. The other four `.ao` files are not exported; `notes.txt` lists their names and why
   (other weapon types, the unarmed Cleric's variant).
2. **Play it.** A small class `HolyStrikeArt` after the pattern of `HeavyStrikeArt` / `DoubleStrikeArt` /
   `FlamewoodArt` (loads the file, one part per emitter, `start`, a `setShown` switch for the "effect off" picture, a
   warm-up draw at loading). Lines the reader skips are either added in a generic way or listed as not played with the
   reason; mesh and distortion emitters are not played, they are listed (count, names). No number from the file is
   copied into Java: sizes, times, colours, blends, speeds and gravity come from the file, scaled only by
   `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When each file plays** (decided from the `.ao` names and the `start` lines, logged per emitter with the reason;
   readings **unverified**):
   - `holystrike_onehand.ao`: at the struck monster's position (or along the swing, as the file's `start` lines say), on
     the update the player's Holy Strike hit lands. A miss plays nothing, as today. Oriented along the
     player-to-monster direction **if** the emitters use a direction (log it).
   - `holy_mace.ao`: on the **armament**, from the update it is summoned until it fades out, following its position
     (`HolyArmament`'s feet and hover); if the file's emitters are only the weapon's glow (what `HolyArmament` draws
     with its own pale glow today), the hand-made glow is dropped for them. The armament's weapon picture
     (`ItemArt`) stays: the game swaps the player's weapon model, which the project can't render here.
   - `holy_mace_refresh.ao`: at the armament's feet on the update it is summoned (and, if the file's name and `start`
     lines say so, when a hit by the player renews it: say which in `notes.txt`).
   Each played emitter logs file, `start` line and where it plays.
4. **Size against the rule.** `notes.txt` logs the distance from the monster's feet at which the lit pixels of the
   strike's effect end (largest extent) next to the sceptre's reach in pixels (spec 103's value: the Driftwood
   Sceptre's range times `Player.PIXELS_PER_UNIT`) and the ratio; and the largest emitter size in pixels next to the
   Drowned's drawn height and the ratio. Nothing is resized; a mismatch is a finding.
5. **The old look goes away.** `HolyArmament`'s hand-made glow (`GLOW_SPREAD`, `GLOW`, `GROUND_GLOW`) is removed when
   `holy_mace.ao` gives drawable emitters, and the hand-made hit flash of Holy Strike (if one exists today; if the hit
   shows nothing, say so) is not drawn when the game's effect plays. Anything shared with other skills stays for them.
   `notes.txt` lists what was removed. If a file gives nothing drawable, that part keeps its present look and
   `notes.txt` says why.
6. **Gameplay does not change.** Hit time, damage, the number of armaments, their 10 s life, their attacks, Hallow's
   extra fire, mana, tooltips stay as in spec 103. The effect adds no actor and no collision. Armament swings and
   hits do not play the strike file (they are not the player's Holy Strike); say so in `notes.txt`.
7. **Draw order.** Flat emitters under the creatures, `FaceCamera` ones over them, as in spec 087.

# Out of scope
- Spectral Throw, Prismatic Burst, Hallow Support's extra fire look, Arcane Surge and the other supports; Chance to
  Bleed / Poison.
- The other four Holy Strike `.ao` files (staff, two-hand, unarmed), the Sirus art, sounds, rendering 3D parts into
  sprites, changing any skill number, the weapon swing sprite.

# Acceptance criteria
- **AC1** `holy_strike_particles.txt` exists; its `visited` lines name every `.ao`, `.epk`, `.pet`, `.trl`, `.mat`
  reached, and every texture they name exists as a PNG beside it. `notes.txt` logs the folder listing (the seven
  files), the counts, what is played and not (reason each), the unused file lines by name, and the rows that picked
  each file.
- **AC2** For each played emitter `notes.txt` logs file, index, texture, blend, lifetime, `rate x emitter_duration`
  (count) or "continuous", size at 0 and 1, alpha at 0 and 1, `start` line and the moment it plays (strike hit,
  armament standing, armament summon). No emitter plays that the file does not name.
- **AC3** Timing as the file says: for each played emitter that is not continuous, the logged mean age at death of its
  particles is within 1 update (17 ms) of its `lifetime` (or the clamp-corrected mean when `lifetime_variance` is set,
  as in spec 087). The last particle of a strike play is gone within `longest lifetime + 2 updates` after the hit; those
  of an armament within `longest lifetime + 2 updates` after it has finished fading out.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world unit
  constant) and what was removed (scope 5). The size logs of scope 4 are present.
- **AC5** Pictures on the Strand (a Templar with the Driftwood Sceptre, level 1 Holy Strike, one Drowned inside reach,
  fixed seed, as spec 103's `g12_holy_strike`): `holy_strike_effect_a` = the update the hit lands (strike effect and
  armament summoned), `_b` = 250 ms later, `_c` = 1 s later (armament standing), `_d` = after the armament's 10 s
  have ended and it has faded, `holy_strike_effect_no_effect` = the effect off at the hit. Lit-pixel counts of the
  effect around the monster (a, b), around the armament (a, c) are logged, so a vanished effect is a number (> 0 at
  its moment; 0 after `longest lifetime + 2 updates` for the strike; 0 around the armament in `_d`).
- **AC6** Gameplay is unchanged: with the same seed, effect on and off, the log gives the same hit update, the same
  damage numbers, the same armament count and positions, the same armament hits and the same mana as spec 103's
  `g12_holy_strike` log. A missed strike logs 0 strike plays. After the last effect ends the live particle count is 0.
- **AC7** The effect follows the rule's moments: the strike play starts on the hit update (logged centre within 2 px
  of the monster's feet, or as the file's `start` lines place it, logged); the armament's play starts on its summon
  update with its logged centre within 2 px of its feet, and 10 samples over its life follow its position when the
  Templar's Hallow-supported hits summon a second armament elsewhere. A skill used with a weapon class Holy Strike
  does not allow logs 0 plays.
- **AC8** Determinism: two runs with the same seed give the same particle positions 300 ms after the hit (32 of 32
  sampled equal).
- **AC9** Speed, in `holy_strike_effect_frame_time`: the Templar using Holy Strike (key held) on five standing Drowned
  for 300 updates, the armaments up (spec 103's AC15 set-up): the average frame time stays under 16.7 ms, no frame over
  50 ms; peak live particles are logged next to the bound the implementer works out from the exported files (sum over
  played emitters of `rate x min(lifetime, emitter_duration + lifetime)` for the plays alive at once, shown in
  `notes.txt`; the number of armaments alive at once is the gem level's limit from spec 103) and stay under 1.5 times
  that bound; new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: those of specs 103, 087 to 097, 100, 105 and
  `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `holy_strike_effect`: as AC5; sets up spec 103's `g12_holy_strike`, shoots the pictures, runs once more with the
  effect off, and logs AC1 to AC4 and AC6 to AC8.
- `holy_strike_effect_frame_time`: AC9; one screenshot with several armaments standing.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, which file plays the strike, the refresh file's moment and when
  each emitter starts are **unverified**.
- The armament still shows the weapon's own item picture, not the game's swapped weapon model.
- The picture's size may differ from the sceptre's reach; it is logged (scope 4), not fixed.
- If a file's emitters are only trails, meshes or distortions the player can't draw, `notes.txt` says what was found and
  what it would look like; that part is then done with its present look kept and its effect pictures reported as not
  applicable (the other parts still have to pass).
