---
id: 092-warcry-particle-effect
title: Play Enduring Cry and Intimidating Cry's cast effects from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 092-warcry-particle-effect.md
scenarios: warcry_effect, warcry_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Fifth slice of F20 (spec 088 Decoy Totem, 089 Molten Strike, 090 Leap Slam, 091 Shield Charge): the two
**warcries**, Enduring Cry and Intimidating Cry. Their rules work (spec 060) and at the end of the cast
`SkillEffects.addWarcryRing` draws a placeholder disc with a rim, tinted by hand ("placeholder look until F17").
The game names a real effect for each: `miscanimated` r12 `EnduringCryEffect` ->
`Metadata/Effects/Spells/warcries/enduring_cry/enduring_cry.ao`, and r1873 `IntimidatingCry` ->
`Metadata/Effects/Spells/warcries/intimidating_cry/intimidating_cry.ao`. This slice exports both with
`export_particles.py` (spec 085), plays their flat emitters with the existing `ParticlePlayer` (spec 087) at the
end of the cast, and removes the placeholder ring's hand-tuned colours and fade. Steelskin, Vigilant Strike, Shield
Crush, Vitality and the supports stay later slices.

# Scope
1. **Export.** Run `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py <start file>
   resources/poe/skills/<skill>/<skill>_particles.txt` (read the script's usage first; PoE closed) once per
   warcry: `resources/poe/skills/enduringcry/enduringcry_particles.txt` from `enduring_cry.ao` and
   `resources/poe/skills/intimidatingcry/intimidatingcry_particles.txt` from `intimidating_cry.ao`. Commit the
   text files and their PNG textures. If a file names a sibling effect (a shared `warcry_new` or `warcries`
   emitter), the script follows it; the `visited` lines show it. If `export_particles.py` fails on a feature,
   list it as `unread`, as for Heavy Strike; do not hand-write numbers. `notes.txt` logs, for each warcry, how
   many emitters, trails and meshes the file holds.
2. **Play it.** Reuse `ParticleFile` and `ParticlePlayer`. Follow the pattern of `ShieldChargeArt` /
   `LeapSlamArt` (a small `<Skill>Art` class that loads the file, gives each emitter a part, exposes `start`, and
   has a `setShown` switch for the "effect off" picture). A line the reader skips is either added to the reader in a
   generic way or listed in `notes.txt` as not played, with its reason. Mesh emitters are not played; they are
   listed (count and names). No number from the file is copied into Java: sizes, times, colours, blends, speeds,
   gravity come from the file, scaled only by `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When it plays.** One part, **cast**: it starts at the player's feet at the update where `finishCast` lets
   the warcry out (the same update the placeholder ring is added) and plays to the end of its emitters. Emitters
   whose `start` line names an animation the player does not have (a charge-up before the cry, an attach to a
   hand bone) are given to the cast part too, with their `start` time, and the log says so (**unverified**
   reading). Anything that follows the player after the cast (an aura) is listed, not played. Log, per emitter,
   the part and the `start` line that decided it.
4. **The placeholder goes.** `SkillEffects.addWarcryRing` and the ring's hand colours (warm for Enduring Cry, red
   for Intimidating Cry in `ZoneScene`) are no longer used when the effect is shown. When the file for a warcry
   holds no flat emitter, the old ring is kept for that warcry and `notes.txt` says exactly why. The switch
   `setShown(false)` brings the ring back (that is the `warcry_no_effect` picture).
5. **Gameplay does not change.** Cast time, radius, taunt time, monster power, buffs, endurance charges, the
   empowered attacks and mana cost stay as in spec 060. If the file's own timing or size differs from the cast
   (800 ms) or the radius (348 px), the project's stays and `notes.txt` says by how much they differ.
6. **Draw order.** Flat (`XYLock`) emitters under the creatures, `FaceCamera` ones over them, as in spec 087.
7. **Sizes logged.** For each warcry, log the largest size in pixels of its biggest flat emitter next to
   `Warcry.RADIUS` and the difference. The picture is not resized to match.

# Out of scope
- The other skills of F20, Fireball, Heavy Strike, Ground Slam, Molten Strike, Leap Slam, Shield Charge, Decoy
  Totem.
- Changing a warcry's numbers or rules; sounds; the buff icons; the game's lighting.
- Rendering 3D parts of the effects into sprites (listed only).

# Acceptance criteria
- **AC1** Both `*_particles.txt` files exist; their `visited` lines name every `.ao`, `.epk`, `.pet`, `.trl` and
  `.mat` reached from the start file, and every texture they name exists as a PNG beside them. `notes.txt` logs the
  emitter, trail and mesh counts per warcry, the ones played, the ones not played (reason each), and the file lines
  the code does not use (by name).
- **AC2** For each played emitter `notes.txt` logs warcry, source, index, texture, blend, lifetime,
  `rate x emitter_duration` (particle count), size at 0 and 1, alpha at 0 and 1, its `start` line, and its part. No
  emitter is played that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is within
  1 update (17 ms) of its `lifetime` (or of the clamp-corrected mean when `lifetime_variance` is set, stated as in
  spec 087). The cast part's length in updates is logged and equals the longest `start time + emitter_duration +
  lifetime` of its emitters, within 2 updates.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world
  unit constant) and the ring colours and fade that were removed. The size log of scope 7 is present.
- **AC5** Screenshots on the Strand sand, the Marauder with both warcries (as spec 060's `warcry_use` sets up), four
  Drowned inside the radius, fixed seed. Per warcry: `<cry>_cast_a` / `_b` / `_c` / `_d` (+0, +150, +400, +900 ms
  after the cast ends), with `<cry>` = `enduring` / `intimidating`. One more, `warcry_no_effect`, with the effect
  switched off, shows the old ring. Lit-pixel counts of the effect at each moment are logged, so a vanished effect is
  a number (0 at +900 ms is fine when the file's effect is over by then; the log says which).
- **AC6** Gameplay is unchanged: with the same seed the log shows, for each warcry, the same taunted monsters,
  taunt time, power counted, endurance charges or movement speed, empowered attacks and the player's mana as with the
  effect off. After the last effect ends, the live particle count is 0.
- **AC7** Determinism: two casts with the same seed give the same particle positions 150 ms after the cast (32 of
  32 sampled equal).
- **AC8** Speed, in `warcry_effect_frame_time`: both warcries cast on the same update (two records, effect only, no
  extra gameplay), 300 updates; the average frame time stays under 16.7 ms, no frame over 50 ms; peak live
  particles logged and under 600; new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC9** Earlier scenarios still run without an exception: those of specs 060, 087, 088, 089, 090 and 091 and
  `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `warcry_effect`: as above. Casts Enduring Cry, shoots `enduring_cast_a` to `_d`, casts Intimidating Cry, shoots
  `intimidating_cast_a` to `_d`, runs both once more with the effect off for `warcry_no_effect`, and logs AC1 to
  AC4, AC6 and AC7 (the headless parts for AC3 and AC7 need no screen).
- `warcry_effect_frame_time`: AC8; one screenshot at +300 ms.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading and which emitters count as the cast are **unverified**.
- The picture's size may differ from the project's warcry radius (logged, scope 7).
- If a file holds only trails or meshes the player can't draw, that part is listed in `notes.txt` with what was
  found and what it would look like, and the old ring stays for that warcry; the slice is done when the other
  warcry plays or `notes.txt` says exactly that neither has a flat emitter.
