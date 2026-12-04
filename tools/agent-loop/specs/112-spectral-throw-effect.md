---
id: 112-spectral-throw-effect
title: Play Spectral Throw's weapon trail, wind and impact from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 112-spectral-throw-effect.md
scenarios: spectral_throw_effect, spectral_throw_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Nineteenth slice of F20 (done: 088 to 097, 105 to 111). Spectral Throw (spec 104) throws a spectral copy of the weapon that
flies out and back. Today `SpectralThrow.java` draws the weapon's item picture, spinning, tinted pale blue with a glow and two
fainter copies behind it; its comment says "no game effect file was found for the plain gem". The game files do have one: the
folder `metadata/effects/spells/spectral_weapon_throw/` (`rig.ao`, `spectralweaponthrow_impact.ao`, `pet/wind_blast.pet`),
`metadata/particles/spectral_weapon_throw/` (`cyl.pet`, `mid.pet`, `mid_mini_impact.pet`, `weapon_throw_small_mid.pet`,
`weapon_effects/small_weapon.epk`, `large_weapon.epk` and their `.pet` / `.mat`) and the textures in
`art/particles/spectral_weapon_throw/` (wind spiral, wind gust, weapon overlay, runes, flash, light gradient). Names with
`fairgraves_`, `kitava_red`, `blacksmithgolem`, `breach` or `zana` in the path belong to monsters or other characters and are not
used. This slice exports that effect with `export_particles.py` (spec 085) and plays its flat and camera-facing emitters with
`ParticlePlayer` (spec 087), **attached to each thrown weapon** while it flies, with the impact played where it touches a
monster.

What is left of F20 after this slice: the supports that have no look of their own (Momentum, Lifetap, Ancestral Call, Faster
Attacks, Ruthless, Added Fire Damage, Multiple Projectiles); the game has no effect file for them
(`metadata/particles/supports/` holds only the aurafy and arrow-rain looks). Not this spec.

# Scope
1. **Export.** `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py --note "<rows>" metadata/effects/spells/spectral_weapon_throw/rig.ao metadata/effects/spells/spectral_weapon_throw/spectralweaponthrow_impact.ao resources/poe/skills/spectral_throw/spectral_throw_particles.txt`
   (read the script's usage and how specs 109 to 111 called it; PoE closed; lower-case game paths). `--note` lines name the table
   rows: `grantedeffects` r2881 (`SpectralThrow`), `activeskills` r367 (`spectral_throw`, action type `ThrownWeaponProjectile`,
   `GrantedEffect` `ThrownWeapon`, `SkillTotemId` row 24). The tables name no `.ao`, so the link from the skill to this folder is
   its name only (**unverified**): `notes.txt` says so, and says whether `metadata/effects/spells/spectral_spinning_weapon/rig.ao`
   (a second candidate) was read and why it was or was not used. The `.mesh` / `.sm` models the effect names
   (`art/models/effects/spectral_weapon_throw/`, `spectral_weapon_throw_impacts/main/`) are **not** rendered here: they are
   listed. Commit the text file and its PNGs. Anything the script cannot read goes in as `unread`; no hand-written numbers.
   `notes.txt` logs the folder listing, emitters, trails, meshes, and every `visited` and `unread` line.
2. **Play it.** A new `SpectralThrowArt` (the pattern of `HallowingFlameArt` / `ArcaneSurgeArt`-style classes: load once, warm-up
   draw, `ParticlePlayer` for each play) gives each `SpectralThrow` one play that starts the update the weapon leaves the player
   and **follows the weapon's ground point** each update (an emitter that names a bone group the project has no skeleton for uses
   the weapon's point and is logged). The emitters of the effect file's flight parts (the `rig.ao` entries: the weapon epk, the
   wind and the trail) play while it is out **and** on its way back, as one play, until it vanishes at the player. Mesh,
   distortion and trail parts the player cannot draw are listed (count, names), not played. No number from the file is copied
   into Java: sizes, times, colours, blends, speeds and gravity come from the file, scaled only by
   `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **The impact.** `spectralweaponthrow_impact.ao` plays once at a monster's feet on each hit that lands (not on a miss, not
   again for the same monster inside the 225 ms forget time of spec 104, so a monster crossed on the way out and back plays
   twice at most). Logged: the file's start time and bone group for each emitter.
4. **The old look.** The weapon's picture, its spin and the pale blue tint stay (the game's weapon is a 3D model the project does
   not render here). The two trailing copies and the blue glow are **removed if** the game's trail and overlay emitters are played
   (they stand in for the same thing); if the export gives no drawable emitter, nothing is removed and `notes.txt` says what was
   found. `notes.txt` lists what was removed. The glow and tint constants are removed with them.
5. **Several weapons.** With Multiple Projectiles (or any support that throws more than one weapon, spec 104) each weapon has its
   own play; the plays do not share state. A weapon that leaves the map (turn at rock, spec 104) keeps its play until it
   vanishes.
6. **Size against the weapon.** `notes.txt` logs the largest extent of the lit pixels around a thrown weapon, in pixels, next to
   the weapon picture's drawn size (`PICTURE_SIZE`, 84) and the ratio. Nothing is resized; a mismatch is a finding.
7. **Gameplay does not change.** Range 500 px, speed 18 px an update, hit radius, damage, forget time 225 ms, mana cost, the hit
   rolls and the way back are those of spec 104. The effect adds no actor and no collision.
8. **Draw order.** Flat emitters under the creatures, `FaceCamera` ones over them, as in spec 087; the weapon picture stays over
   the characters as it is today.

# Out of scope
- Rendering `spectral_weapon_throw.sm` or the impact model to sprites (`[ART]`), dual-wield throws, the `Alt` gem variants,
  the monsters' versions (Fairgraves, Kitava, Blacksmith Golem, Breach), the shield-throw effects under
  `spectral_shield_throw/`.
- Sounds, the buff icon art, changing any number or the item picture.
- The supports with no look of their own.

# Acceptance criteria
- **AC1** `spectral_throw_particles.txt` exists; its `visited` lines name every `.ao`, `.epk`, `.pet`, `.trl`, `.mat` reached and
  every texture they name exists as a PNG beside it. `notes.txt` logs the counts, what is played and what is not (reason each),
  the table rows given in scope 1, and whether the folder name was the only link (it is expected to be).
- **AC2** For each played emitter `notes.txt` logs file, index, texture, blend, lifetime, count (`rate x emitter duration`) or
  "continuous", size at 0 and 1, alpha at 0 and 1, and `start` line. No emitter plays that the file does not name.
- **AC3** Timing as the file says: for each played non-continuous emitter, the logged mean age at death is within 1 update
  (17 ms) of its `lifetime` (or the clamp-corrected mean when `lifetime_variance` is set, as in spec 087). After the weapon
  vanishes at the player the last particle is gone within `longest lifetime + 2 updates`.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world unit constant)
  and what was removed (scope 4; the glow, tint and trail constants if they went). The size log of scope 6 is present.
- **AC5** Pictures on the Strand (the Scion with the Rusted Sword, spec 104's `g13_spectral_throw` set-up, one Drowned 350 px
  away on the line, fixed seed): `spectral_throw_effect_a` = 100 ms after the throw, `_b` = when the weapon is at its farthest
  point (the update it turns), `_c` = 100 ms after it passes the Drowned on the way back, `_impact` = 100 ms after the first hit,
  `_end` = `longest lifetime + 2 updates` after it vanished at the player, `_no_effect` = effect off at `_a`'s moment. Lit-pixel
  counts around the weapon are logged, so a vanished effect is a number (> 0 at `_a` and `_b`; 0 at `_end`).
- **AC6** Gameplay unchanged: with the same seed, effect on and off, the log gives the same number of throws, hits and misses,
  the same hit update for the Drowned, the same Drowned life after the throw has returned, the same mana, the same time of flight
  (out + back updates, 500 px at 18 px an update: 28 + 28 = 56 updates give or take one) and the same position at the turn. A
  monster crossed on the way out and back logs at most two impact plays. After the weapon vanishes and the effect finishes, the
  live particle count of this effect is 0.
- **AC7** The flight play starts on the update of the throw, with its logged centre within 2 px of the weapon's ground point; 10
  samples along the flight (out and back) follow it within 2 px; it stops emitting on the update the weapon vanishes. Each
  impact play's centre is within 2 px of the monster's feet.
- **AC8** Determinism: two runs with the same seed give the same particle positions 300 ms after the throw (32 of 32 sampled
  equal).
- **AC9** Speed, in `spectral_throw_effect_frame_time`: three weapons thrown at once (Multiple Projectiles or three throws
  in a row, as `g13_spectral_throw` does it) with six Drowned in their way, for 300 updates: the average frame time stays under
  16.7 ms and no frame goes over 50 ms. Peak live particles of this effect are logged next to the bound the implementer works
  out from the exported file (per flight play: sum over played emitters of `rate x (min(emitter duration, flight seconds) +
  lifetime)`, or `rate x lifetime` for a continuous one; flight is 56 updates, about 0.93 s; plus per impact play the
  same sum over its emitters; the numbers of plays at once come from the scenario; the arithmetic is written in `notes.txt`)
  and stay under 1.5 times that bound; new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: `g13_spectral_throw`, `g13_scion_strand`, `prismatic_burst_effect`,
  `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `spectral_throw_effect`: as AC5; sets up the Scion, the Rusted Sword and the Drowned as `g13_spectral_throw` does, shoots the
  pictures, runs once more with the effect off, and logs AC1 to AC4 and AC6 to AC8.
- `spectral_throw_effect_frame_time`: AC9; one screenshot with the three weapons in the air.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The link from the gem to this effect folder (by name only), the world-unit scale, the `lifetime_variance` reading, where on the
  weapon the particles attach (the point on the ground is used where no skeleton bone exists), and whether the game spins its
  particles with the weapon are **unverified**.
- The weapon itself stays the project's spinning item picture, not the game's 3D model.
- If the file's emitters are only trails, meshes or distortions the player cannot draw, `notes.txt` says what was found and the
  pictures are reported not applicable; the numbers and the old look stay.
