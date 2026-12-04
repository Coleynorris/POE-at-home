---
id: 111-ignited-ailment-effect
title: Play the burning look on an ignited monster from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 111-ignited-ailment-effect.md
scenarios: ignited_effect, ignited_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Eighteenth slice of F20 (done: 088 to 097, 105 to 110; 100 gave Burning Arrow its own art; 109 gave bleed and poison their
looks through `AilmentArt`). Spec 109 left the **ignite** out: "the generic `Ignited.epk` (`T:buffvisuals` r2) is left to a
later slice". Today an ignited monster (`Monster.ignite`, Burning Arrow's chance to ignite, spec 100) shows only Burning
Arrow's own `burning_debuff.ao` (the arrow stuck in the monster, `SkillEffects.updateBurns`) and the orange floating numbers.
The game gives the ignite its own body effect through `T:buffdefinitions` `ignited` -> `T:buffvisuals` `ignited`
(`EPKFiles1` = `Metadata/Effects/StatusAilments/Ignited.epk` for small monsters, then a second copy and
`monsters/large_monsters/Ignited.epk`; `EPKFiles2` = `Metadata/Effects/Spells/supports/aurafy/fire.epk`, which belongs to the
"aurafy" look on the monster's skin and is **not** exported here). This slice exports `Ignited.epk` with
`export_particles.py` (spec 085) and plays its flat emitters with `ParticlePlayer` (spec 087) on an ignited monster for as
long as the ignite burns, the way spec 109 plays bleed and poison, through `AilmentArt`.

What is left of F20 after this slice: Spectral Throw (a 3D model, `[ART]`), the supports with no look of their own
(Momentum, Lifetap, Ancestral Call, Faster Attacks, Ruthless, Added Fire Damage, Multiple Projectiles). Not this spec.

# Scope
1. **Export.** `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py --note "<rows>" metadata/effects/statusailments/ignited.epk resources/poe/skills/ignited/ignited_particles.txt`
   (read the script's usage first, and how spec 109 called it for `poisoned_02.epk`; PoE closed; lower-case game paths; do not
   run the data tool's raw `translate` by hand). `--note` lines name the table rows (`buffdefinitions` `ignited` r0 per
   `Monster.java`'s comment; `buffvisuals` `ignited`, r2 per spec 109; the lookup prints no `_row` for `buffvisuals`, so say
   which number was used and how it was found). Use the **small** monsters' file (the first entry of `EPKFiles1`); the size
   ladder and `EPKFiles2` are logged by name, not exported. Commit the text file and its PNGs. Anything the script cannot read
   goes in as `unread`; no hand-written numbers. `notes.txt` logs the folder listing, emitters, trails, meshes, and every
   `visited` and `unread` line.
2. **Play it.** Add the ignite as a third ailment of `AilmentArt` (its load, `setShown`, warm-up draw and attach-to-feet
   code of spec 109; no new class unless `AilmentArt` cannot take it, in which case say why). One play per ignited monster,
   **attached to the monster** (follows its feet each update; an emitter that names a bone group the project has no skeleton
   for uses the feet and is logged). Mesh, distortion and trail parts the player cannot draw are listed (count, names), not
   played. No number from the file is copied into Java: sizes, times, colours, blends, speeds and gravity come from the file,
   scaled only by `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **When it plays.** From the update `Monster.ignite` takes (an ignite refused as weaker than the burning one starts
   nothing; a **stronger** one that replaces it restarts the time and does **not** start a second play: one play per monster,
   logged) until the ignite ends (`Monster.IGNITE_SECONDS`, 4 s) or the monster dies; the emitters stop emitting at that
   update, the live particles finish their lives. A one-shot file starts again while the ignite burns, as spec 109 reads it
   (cycle length from the file, logged, **unverified**).
4. **Next to Burning Arrow's burn.** Both play together on a monster ignited by Burning Arrow (the arrow stuck in it, and the
   generic flames); `notes.txt` logs both plays' counts. A monster ignited by anything else would play only the generic one
   (the project has no other source yet; do not add one).
5. **Size against the monster.** `notes.txt` logs the largest extent of the lit pixels around the Drowned's feet in pixels
   next to the Drowned's drawn height and the ratio. Nothing is resized; a mismatch is a finding.
6. **The old look.** The floating ignite numbers and Burning Arrow's own burn stay. If the file gives nothing drawable,
   `notes.txt` says what was found, the pictures are reported not applicable, and nothing else changes.
7. **Gameplay does not change.** Ignite share (90 % per second), time, resistance, stacking rule, damage numbers and tooltips
   stay as in spec 100. The effect adds no actor and no collision.
8. **Draw order.** Flat emitters under the creatures, `FaceCamera` ones over them, as in spec 087.

# Out of scope
- `EPKFiles2` (`aurafy/fire.epk`), the `mid` / `large` size entries, the white / blue / stygian / blackflame / corsair
  variants (microtransaction looks), the ignite-immunity visuals.
- Spectral Throw, Momentum, Lifetap, Ancestral Call, Faster Attacks, Ruthless, Added Fire Damage, Multiple Projectiles.
- Chill, shock, freeze, stun looks; sounds; rendering 3D parts to sprites; changing any number; the buff icon art.

# Acceptance criteria
- **AC1** `ignited_particles.txt` exists; its `visited` lines name every `.epk`, `.pet`, `.trl`, `.mat` reached and every
  texture they name exists as a PNG beside it. `notes.txt` logs the counts, what is played and what is not (reason each), and
  the table rows that picked the file.
- **AC2** For each played emitter `notes.txt` logs file, index, texture, blend, lifetime, count (`rate x emitter duration`) or
  "continuous", size at 0 and 1, alpha at 0 and 1, and `start` line. No emitter plays that the file does not name.
- **AC3** Timing as the file says: for each played non-continuous emitter, the logged mean age at death is within 1 update
  (17 ms) of its `lifetime` (or the clamp-corrected mean when `lifetime_variance` is set, as in spec 087). After the ignite
  ends the last particle is gone within `longest lifetime + 2 updates`.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world unit
  constant) and what was removed (expected: nothing). The size log of scope 5 is present.
- **AC5** Pictures on the Strand (the Ranger, one Drowned in reach, fixed seed, Burning Arrow with the ignite forced by
  `forceIgniteRolls` as spec 100's `g09b_burning_arrow` does): `ignited_effect_a` = the update the ignite takes, `_b` = 1 s
  later, `_c` = 3.5 s later, `_end` = `longest lifetime + 2 updates` after the ignite ends, `_no_effect` = effect off at `_b`
  (Burning Arrow's own burn stays on in that picture). Lit-pixel counts around the monster are logged, so a vanished effect
  is a number (> 0 at `_b` and `_c`; 0 at `_end`).
- **AC6** Gameplay unchanged: with the same seed, effect on and off, the log gives the same ignite damage per second (before
  and after fire resistance), the same ignite time (4.0 s +- 0.1), the same total burn damage, the same monster life after 5 s
  and the same mana. A weaker ignite refused while one burns logs 0 plays; a stronger one replacing it logs 1 play in
  total. After the ignite ends and the effect finishes, the live particle count of this effect is 0.
- **AC7** The play starts on the update the ignite starts, with its logged centre within 2 px of the monster's feet; 10
  samples while the monster walks follow its feet within 2 px; it stops emitting on the update the ignite ends and on the
  monster's death.
- **AC8** Determinism: two runs with the same seed give the same particle positions 300 ms after the ignite starts (32 of 32
  sampled equal).
- **AC9** Speed, in `ignited_effect_frame_time`: ten Drowned standing, each ignited, for 300 updates: the average frame time
  stays under 16.7 ms and no frame goes over 50 ms. Peak live particles of this effect are logged next to the bound the
  implementer works out from the exported file (per play: sum over played emitters of `rate x (min(emitter duration, 4 s) +
  lifetime)`, or `rate x lifetime` for a continuous one; times 10 plays; the arithmetic is written in `notes.txt`) and stay
  under 1.5 times that bound; new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: `g09b_burning_arrow`, `ailment_effects`,
  `hallowing_flame_effect`, `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `ignited_effect`: as AC5; sets up the Ranger, the Drowned and the forced ignite, shoots the pictures, runs once more with
  the effect off, and logs AC1 to AC4 and AC6 to AC8.
- `ignited_effect_frame_time`: AC9; one screenshot with the ten monsters.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, the looping of a one-shot file, which size entry of `EPKFiles1` fits
  the Drowned, where on the body the particles attach (feet used where no skeleton bone exists) are **unverified**.
- If the file's emitters are only trails, meshes or distortions the player cannot draw, `notes.txt` says what was found and
  the pictures are reported not applicable; the numbers and Burning Arrow's burn stay.
