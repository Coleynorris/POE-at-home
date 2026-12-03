---
id: 094-vitality-aura-effect
title: Play Vitality's aura effect from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 094-vitality-aura-effect.md
scenarios: aura_effect, aura_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Seventh slice of F20 (specs 088 Decoy Totem, 089 Molten Strike, 090 Leap Slam, 091 Shield Charge, 092 warcries,
093 Steelskin and Fortify): the look of **Vitality's aura on the player**. The rules work (spec 059: reserved mana,
life regeneration, switch on and off, a buff icon) but nothing is drawn on the character while the aura is on.
The game names the files in `buffvisuals` r172 `player_aura_life_regen` (icon `auraregen.dds`, the same icon as
Vitality's skill): `EPKFiles1` `Metadata/Effects/Spells/monsters_effects/aura/affected_player.epk` (the look of a
character that an aura reaches) and `EPKFiles2`
`Metadata/Effects/Spells/monsters_effects/aura/player_auras/life_regen/life_regen.epk` (this aura's own look; the
folder also holds `aura_in.ao`). This slice exports them with `export_particles.py` (spec 085) and plays their flat
emitters with the existing `ParticlePlayer` (spec 087) on the player while the aura is on, following `BuffArt`
(spec 093). Shield Crush, Melee Splash, Added Fire Damage and Flamewood stay later slices.

# Scope
1. **Export.** Run `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py <start file>... <out file>`
   (read the script's usage first; PoE closed; the game's paths are lower-case in the file list):
   `resources/poe/skills/vitality/vitality_particles.txt` from `life_regen.epk` **and** `affected_player.epk` (two
   start files, one out file). Commit the text file and its PNG textures. Do not export the other Vitality files of
   the file list (`microtransactions/.../player_auras/vitality/*` are a paid cosmetic; `vaal_auras/caster/*` and
   `monster_buff/life_regen/*` belong to monsters, `supports/divine_sentinel/*` and `totems/spells/life_regen/*`
   to other skills); list them in `notes.txt` as left out, with the reason. If `export_particles.py` fails on a
   feature, list it as `unread`, as for Heavy Strike and the warcries; do not hand-write numbers. `notes.txt` logs
   how many emitters, trails and meshes the file holds and every `visited` and `unread` line.
2. **Play it.** Reuse `ParticleFile` and `ParticlePlayer`. Prefer extending `BuffArt` with a third skill key
   (`VITALITY`) over copying it; if that makes `BuffArt` unclear, a small `AuraArt` following the same pattern
   (loads the file, gives each emitter a part, `start`, a `setShown` switch, a warm-up draw at loading) is fine.
   Mesh and distortion emitters are not played; they are listed (count and names). A line the reader skips is
   added to the reader in a generic way or listed as not played, with the reason. No number from the file is
   copied into Java: sizes, times, colours, blends, speeds, gravity and locks to the bone come from the file,
   scaled only by `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When it plays.** The emitters start at the update the aura goes on (`Player.switchAuraOn`) and follow the
   player for as long as it is on, as spec 093's buff part does (loop rule: `infinite 1` keeps emitting; an
   `emitter_duration` emitter emits for its time and stops; `scale_duration_to_parent` over the aura's whole time).
   At the update the aura goes off (used again, the player dies, its gem taken out: every path that ends it)
   emission stops and live particles finish their life. Switching off and on again starts a new play; the log
   shows the live play count after each switch (never two at once for one aura). A zone change leaves the aura
   on (spec 059): its effect is playing in the new zone from the first update there; the log says how.
   Each emitter's part (`aura` for `life_regen.epk` and what it attaches, `affected` for `affected_player.epk`
   and what it attaches) and the `start` line that decided it are logged; the reading is **unverified**. A `start`
   line naming an animation or bone group the player does not have is given its part with its start time, and the
   log says so.
4. **Gameplay does not change.** Reservation, cooldown (1200 ms), regeneration, buff icon, and the grey band on the
   mana globe stay as in spec 059. The effect is drawn only; it adds no actor and no collision.
5. **Draw order.** Flat (`XYLock`) emitters under the creatures, `FaceCamera` ones over them, as in spec 087.
6. **Sizes logged.** Log the largest size in pixels of the biggest emitter next to the player's drawn height and
   their ratio. The picture is not resized to match.

# Out of scope
- The other skills of F20 still to do: Shield Crush, Melee Splash, Added Fire Damage, Flamewood. Done: Decoy
  Totem, Molten Strike, Leap Slam, Shield Charge, warcries, Steelskin, Fortify. Vigilant Strike's own hit effect.
- The cast flash of Vitality (any `*_cast` file the game may have for the player; list what is found), the sound
  files, and any effect on allies (there are none in the game here).
- Changing any number or rule of Vitality; the buff icon; the game's lighting; rendering 3D parts into sprites.

# Acceptance criteria
- **AC1** `vitality_particles.txt` exists; its `visited` lines name every `.ao`, `.epk`, `.pet`, `.trl` and `.mat`
  reached from the two start files, and every texture it names exists as a PNG beside it. `notes.txt` logs the
  emitter, trail and mesh counts, the ones played, the ones not played (reason each), the files left out (scope 1)
  with their reasons, and the file lines the code does not use (by name).
- **AC2** For each played emitter `notes.txt` logs file, source, index, texture, blend, lifetime,
  `rate x emitter_duration` (particle count) or "continuous", size at 0 and 1, alpha at 0 and 1, its `start` line,
  and its part. No emitter is played that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is within
  1 update (17 ms) of its `lifetime` (or of the clamp-corrected mean when `lifetime_variance` is set, stated as in
  spec 087). After the aura goes off, the last particle is gone within `longest lifetime + 2 updates`.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world
  unit constant). The size log of scope 6 is present.
- **AC5** Screenshots on the Strand sand, the Marauder with Vitality in a skill slot (as spec 059's `vitality_use`
  sets it up), two Drowned near her, fixed seed: `vitality_effect_a` / `_b` / `_c` / `_d` = 150 ms, 1 s and 3 s
  after the aura goes on, and 300 ms after it goes off. One more, `vitality_no_effect`, with the effect off and the
  aura on, shows the player with only the icon and the mana band. Lit-pixel counts of the effect around the player at
  each moment are logged, so a vanished effect is a number (0 after the end is expected; an effect that is not lit
  while the aura is on fails).
- **AC6** Gameplay is unchanged: with the same seed the log shows the same life, life regeneration per second,
  reserved mana, cooldown end update and refusals as with the effect off. After the last effect ends, the live
  particle count is 0.
- **AC7** Switching: off then on again leaves one live play; the player's death and a zone change are logged as in
  scope 3; the counts are logged.
- **AC8** Determinism: two runs with the same seed give the same particle positions 1 s after the aura goes on
  (32 of 32 sampled equal).
- **AC9** Speed, in `aura_effect_frame_time`: the aura on, the Steelskin and Fortify buffs up and a Ground Slam
  playing, 300 updates; the average frame time stays under 16.7 ms, no frame over 50 ms; peak live particles
  logged and under 700; new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: those of specs 059, 087, 088, 089, 090, 091, 092 and 093
  and `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `aura_effect`: as above. Uses Vitality as `vitality_use` sets it up, shoots the AC5 pictures, runs once more with
  the effect off for `vitality_no_effect`, and logs AC1 to AC4, AC6, AC7 and AC8 (the headless parts need no screen).
- `aura_effect_frame_time`: AC9; one screenshot with the aura and both buffs up.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, the loop reading, and which emitters belong to which part
  are **unverified**.
- The picture's size may differ from the player's body (logged, scope 6).
- The game's aura effect may include a ground ring or 3D parts the player can't draw; those are listed in
  `notes.txt` with what was found. The slice is done when one emitter plays, or `notes.txt` says exactly that no
  file has a flat emitter.
