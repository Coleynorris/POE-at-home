---
id: 093-steelskin-fortify-buff-effect
title: Play Steelskin's and Fortify's buff effects from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 093-steelskin-fortify-buff-effect.md
scenarios: buff_effect, buff_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Sixth slice of F20 (spec 088 Decoy Totem, 089 Molten Strike, 090 Leap Slam, 091 Shield Charge, 092 warcries):
the looks of two **buffs on the player**, Steelskin's guard (spec 053) and Vigilant Strike's Fortify (spec 054).
Both rules work and both show a buff icon, but nothing is drawn on the character while they are up. The game
names the effect files in `buffvisuals`: r1069 `quick_guard` (Steelskin's buff) ->
`Metadata/Effects/Spells/maneuver_mechanics/Iron_Skin.epk`, and r423 `fortify` ->
`Metadata/Effects/Spells/fortify/buff/fortifybuff.epk`. The Fortify hit flash is `miscanimated` r572 `FortifyHit`
-> `Metadata/Effects/Spells/fortify/hit/hit_fortify.ao`. This slice exports them with `export_particles.py`
(spec 085) and plays their flat emitters with the existing `ParticlePlayer` (spec 087) on the player while the buff
is up. Vitality's aura, Shield Crush and the supports stay later slices.

# Scope
1. **Export.** Run `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py <start file>... <out file>`
   (read the script's usage first; PoE closed; the game's paths are lower-case in the file list):
   - `resources/poe/skills/steelskin/steelskin_particles.txt` from `Iron_Skin.epk`;
   - `resources/poe/skills/fortify/fortify_particles.txt` from `fortifybuff.epk` **and** `hit_fortify.ao` (two start
     files, one out file). Do not export `fortify/surge/*` or `fortify/onhit/*`: they are the weapon's and the
     attacker's effects; list them in `notes.txt` as left out, with the reason (not named by `buffvisuals` r423).
   Commit the text files and their PNG textures. If `export_particles.py` fails on a feature (an `.epk` field,
   a curve type), list it as `unread`, as for Heavy Strike and the warcries; do not hand-write numbers.
   `notes.txt` logs, per file, how many emitters, trails and meshes it holds, and every `visited` and `unread` line.
2. **Play it.** Reuse `ParticleFile` and `ParticlePlayer`. Follow the pattern of `WarcryArt` / `ShieldChargeArt`
   (a small class that loads the file, gives each emitter a part, exposes `start`, has a `setShown` switch for the
   "effect off" picture and a warm-up draw at loading). A line the reader skips is either added to the reader in
   a generic way or listed in `notes.txt` as not played, with the reason. Mesh and distortion emitters are not
   played; they are listed (count and names). No number from the file is copied into Java: sizes, times,
   colours, blends, speeds, gravity, locks to the bone come from the file, scaled only by
   `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **Parts and when they play.** Two kinds, decided from each block's `start` line and logged per emitter (part and
   the `start` line that decided it; the reading is **unverified**):
   - **buff**: emitters of the buff files (`Iron_Skin.epk`, `fortifybuff.epk`). They start at the update the buff is
     gained (`Player.addBuff` of Steelskin's guard / of the Fortify buff) and stay on the player (they follow it, as the
     file's lock to the bone says) for as long as the buff is up. An emitter the file makes loop (an
     `emitter_duration` of 0 or a loop flag the exporter writes) keeps emitting; one that does not is played
     once, at the start, and the log says which is which. At the update the buff ends (time out, replaced, or
     removed), emission stops and particles still alive finish their life.
   - **hit**: the emitters of `hit_fortify.ao`. They start at the player's position on the update a hit is taken
     while Fortify is up (the update `Player` applies Fortify's reduced damage; spec 054 logs it) and play out.
   A `start` line that names an animation or a bone group the player does not have is given to the buff part
   (hit part for `hit_fortify.ao`) with its `start` time, and the log says so.
4. **A renewed buff.** A Fortify gained while one is up (spec 054: it replaces, it does not stack) does not start a
   second set of emitters: the one up goes on. Steelskin used again after its cooldown starts a new one.
   `notes.txt` logs the number of live buff plays after each case.
5. **Gameplay does not change.** Steelskin's absorb share and duration, its cooldown, Fortify's duration and damage
   multiplier, mana costs and the buff icons stay as in specs 053 and 054. The effect is drawn only; it adds
   no actor and no collision.
6. **Draw order.** Flat (`XYLock`) emitters under the creatures, `FaceCamera` ones over them, as in spec 087.
7. **Sizes logged.** For each buff file, log the largest size in pixels of its biggest emitter next to the
   player's drawn height (`Player` sprite frame height) and their ratio. The picture is not resized to match.

# Out of scope
- The other skills of F20: Fireball, Heavy Strike, Ground Slam, Molten Strike, Leap Slam, Shield Charge, Warcries,
  Decoy Totem (done), and still to do: Shield Crush, Vitality's aura, Melee Splash, Added Fire Damage, Flamewood.
- Steelskin's and Vigilant Strike's skill-use effects (a cast flash, the weapon effect of `fortify/surge/*`), if the
  game has any: they are listed, not played. Steelskin's `maneuver_mechanics/quickguardaudio.ao` is sound only.
- Changing any number or rule of either skill; sounds; buff icons; the game's lighting; rendering 3D parts into sprites.

# Acceptance criteria
- **AC1** `steelskin_particles.txt` and `fortify_particles.txt` exist; their `visited` lines name every `.ao`, `.epk`,
  `.pet`, `.trl` and `.mat` reached from the start files, and every texture they name exists as a PNG beside them.
  `notes.txt` logs the emitter, trail and mesh counts per file, the ones played, the ones not played (reason each),
  the `fortify/surge` and `fortify/onhit` files left out, and the file lines the code does not use (by name).
- **AC2** For each played emitter `notes.txt` logs file, source, index, texture, blend, lifetime,
  `rate x emitter_duration` (particle count) or "continuous", size at 0 and 1, alpha at 0 and 1, its `start` line,
  and its part (buff or hit). No emitter is played that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is within
  1 update (17 ms) of its `lifetime` (or of the clamp-corrected mean when `lifetime_variance` is set, stated as in
  spec 087). After the buff ends, the last particle is gone within `longest lifetime + 2 updates`.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world
  unit constant). The size log of scope 7 is present.
- **AC5** Screenshots on the Strand sand, the Marauder, two Drowned near her, fixed seed.
  Steelskin: `steelskin_buff_a` / `_b` / `_c` / `_d` = 150 ms, 1 s, mid-duration, and 300 ms after the buff ends
  (as spec 053's `steelskin_use` sets up). Fortify: `fortify_buff_a` / `_b` / `_c` = 150 ms after Vigilant Strike's
  hit, 1 s, 300 ms after the end; `fortify_hit_a` / `_b` = 0 and 150 ms after a Drowned's hit lands while fortified.
  One more, `buff_no_effect`, with both effects off and both buffs up, shows the player with only the icons. Lit-pixel
  counts of each effect around the player at each moment are logged, so a vanished effect is a number (0 after the
  end is expected; a buff effect that is not lit while the buff is up fails).
- **AC6** Gameplay is unchanged: with the same seed the log shows, for each skill, the same absorbed or reduced
  damage on the same hits, the same buff end update, cooldown and mana as with the effect off. After the last
  effect ends, the live particle count is 0.
- **AC7** Renewal (scope 4): a second Fortify while one is up leaves one live buff play; Steelskin used after its
  cooldown shows a new play; both counts are logged.
- **AC8** Determinism: two runs with the same seed give the same particle positions 1 s after the buff starts
  (32 of 32 sampled equal).
- **AC9** Speed, in `buff_effect_frame_time`: both buffs up at once plus a Fortify hit flash, 300 updates; the
  average frame time stays under 16.7 ms, no frame over 50 ms; peak live particles logged and under 600; new
  `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: those of specs 053, 054, 087, 088, 089, 090, 091 and
  092 and `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `buff_effect`: as above. Uses Steelskin and Vigilant Strike as `steelskin_use` and `vigilant_strike_use` set them
  up, shoots the AC5 pictures, runs once more with the effects off for `buff_no_effect`, and logs AC1 to AC4, AC6,
  AC7 and AC8 (the headless parts need no screen).
- `buff_effect_frame_time`: AC9; one screenshot with both buffs up.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, the loop reading of scope 3 and which emitters count as
  buff or hit are **unverified**.
- The picture's size may differ from the player's body (logged, scope 7).
- If a file holds only trails, meshes or distortions the player can't draw, that part is listed in `notes.txt` with
  what was found and what it would look like; the slice is done when one buff plays or `notes.txt` says exactly
  that no file has a flat emitter.
