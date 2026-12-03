---
id: 097-flamewood-infernal-bolt-effect
title: Play Flamewood's fire bolt effects from the game's particle data
todo_item: F20 The other skills' effects from the game's particle data (user, 2026-12-01)
completes_item: no
reference: 097-flamewood-infernal-bolt-effect.md
scenarios: flamewood_effect, flamewood_effect_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Ninth slice of F20 (done: 088 Decoy Totem, 089 Molten Strike, 090 Leap Slam, 091 Shield Charge, 092 warcries, 093
Steelskin and Fortify, 095 Shield Crush, 096 Melee Splash; 094 Vitality's aura is blocked, do not redo it here).
Vigilant Strike has no effect of its own (spec 096 reference F9). **Added Fire Damage has none either**: T:grantedeffects
r641 `SupportAddedFireDamage` has `Animation` null and `ActiveSkill` null, its stat set r647 has no stat, and no
`miscanimated` row names it (checked by the planner with `lookup.py`; the implementer re-checks and logs it, then
leaves it as it is). What is left is the **Flamewood Support** (spec 061): a supported Decoy Totem hit by a monster throws
an Avenging Flame (the game's "Infernal Bolt") that lands on the attacker. Today it is drawn by hand in
`SkillEffects.drawFlame` (a trail of circles, a glow, a radial-gradient ball, constants `FLAME_*`, `TRAIL_STEPS`,
`FLAME_ARC_HEIGHT`, `FLAME_LAUNCH_HEIGHT`) and the landing by `FlameRing` (a ring that lasts `FLAME_RING_UPDATES`).
The game's files are four `miscanimated` rows (T:miscanimated r7204 to r7207), all under
`metadata/effects/spells/monsters_effects/totems/flamewood/`:
`InfernalBoltSurge` -> `surge_cast.ao`, `InfernalBoltAura` -> `fire_aura.ao`, `InfernalBoltProjectile` ->
`fire_mortar.ao`, `InfernalBoltImpact` -> `fire_mortar_impact.ao`. This slice exports them with `export_particles.py`
(spec 085) and plays their flat emitters with the existing `ParticlePlayer` (spec 087) in place of the hand drawing.
The rules (trigger, cooldown, damage, radius, who is burned) do not change.

# Scope
1. **Export.** `python -X utf8 C:/Projects/poe-extract/scripts/export_particles.py <the four .ao paths> resources/poe/skills/flamewood/flamewood_particles.txt`
   (read the script's usage first; PoE closed; the game's paths are lower-case in the file list). First list the
   folder `metadata/effects/spells/monsters_effects/totems/flamewood/` with the data tool and log what is there; if
   one of the four `.ao` files is missing, export the others and say so. Add `--note` lines saying which table rows
   picked the files. Commit the text file and its PNG textures. A feature the script cannot read goes in as `unread`;
   no hand-written numbers. `notes.txt` logs how many emitters, trails and meshes the file holds and every `visited`
   and `unread` line.
2. **Play it.** Reuse `ParticleFile` and `ParticlePlayer`; follow the pattern of `ShieldCrushArt` / `WarcryArt` /
   `BuffArt` (a small class that loads the file, one part per emitter, `start`, a `setShown` switch for the "effect
   off" picture, a warm-up draw at loading). A line the reader skips is either added in a generic way or listed in
   `notes.txt` as not played with the reason. Mesh and distortion emitters are not played; they are listed (count,
   names). No number from the file is copied into Java: sizes, times, colours, blends, speeds and gravity come from the
   file, scaled only by `ParticlePlayer.PX_PER_WORLD_UNIT`.
3. **Which file plays when.** Decided from the `.ao` names and the `start` lines, and logged per emitter (file, `start`
   line, where it plays): the surge (`surge_cast.ao`) at the **totem's feet** on the update the bolt is triggered; the
   projectile (`fire_mortar.ao`) **moving** from the totem to the landing point for the flight time the build already
   has (500 ms, spec 061; the game's value is not in the tables) with its emitters following the bolt's position; the
   impact (`fire_mortar_impact.ao`) at the **landing point** on the update the bolt lands; the aura (`fire_aura.ao`)
   wherever its name and `start` lines put it (on the totem while it is flamewood, or on the burned ground: say which
   and why in `notes.txt`; the reading is **unverified**). A file with only meshes, trails or distortions the player
   can't draw is listed, and the part it would have played keeps a plain drawing only if nothing else shows that
   moment (say so).
4. **The arc.** The flight path (from over the totem's head, a high arc down to the landing point) stays the build's
   (`AvengingFlame.at`); only what is drawn along it changes. The arc's constants stay and `notes.txt` says they are
   the build's, not the game's.
5. **Size against the rule.** `notes.txt` logs the distance from the landing point at which the lit pixels of the
   impact effect end (at the largest extent) next to the rule's radius (113 px at level 1, 122 px at level 4) and their
   ratio. The radius is **not** resized and the picture is **not** scaled to it; a mismatch is a finding.
6. **The old drawing goes away.** `drawFlame`'s circles and gradient, `FLAME_SIZE`, `FLAME_GLOW_SIZE`, `FLAME_COLOURS`,
   `FLAME_STOPS`, `TRAIL_STEPS` (if nothing else uses it), `FlameRing` and `FLAME_RING_UPDATES` are removed from the
   picture, and `notes.txt` lists the removed constants. If the file gives nothing drawable for the bolt or the
   landing, that part keeps its old drawing and `notes.txt` says why.
7. **Gameplay does not change.** Trigger rule, 1000 ms cooldown, the damage (% of the totem's maximum life), the
   radius, who is burned, the mana cost and the tooltip stay as in spec 061. The effect adds no actor and no collision.
8. **Draw order.** Flat emitters under the creatures, `FaceCamera` ones over them, as in spec 087; the airborne bolt is
   over everything, as the old ball was.
9. **Sizes logged.** The largest emitter size in pixels next to the Decoy Totem's drawn height and the ratio. Not
   resized to match.

# Out of scope
- Added Fire Damage (no effect in the data, see Goal), Vitality's aura (spec 094, blocked) and the skills already done.
- Changing any Flamewood number or rule; the totem's own sprite (spec 084); sounds; lighting; rendering 3D parts
  into sprites; burning (ignite) on the monsters.

# Acceptance criteria
- **AC1** `flamewood_particles.txt` exists; its `visited` lines name every `.ao`, `.epk`, `.pet`, `.trl` and `.mat`
  reached from the four files, and every texture they name exists as a PNG beside it. `notes.txt` logs the folder
  listing, the emitter, trail and mesh counts, the ones played, the ones not played (reason each), the file lines the
  code does not use (by name), and the Added Fire Damage re-check (row, `Animation`, `ActiveSkill`, no
  `miscanimated` row).
- **AC2** For each played emitter `notes.txt` logs file, source, index, texture, blend, lifetime, `rate x
  emitter_duration` (particle count) or "continuous", size at 0 and 1, alpha at 0 and 1, its `start` line, and which
  of the four moments (surge, flight, impact, aura) plays it. No emitter is played that the file does not name.
- **AC3** Timing as the file says: for each played emitter the logged mean age at death of its particles is within 1
  update (17 ms) of its `lifetime` (or of the clamp-corrected mean when `lifetime_variance` is set, as in spec 087).
  The last particle of a play is gone within `longest lifetime + 2 updates` after the bolt landed.
- **AC4** No hand-made numbers: `notes.txt` lists every constant the change adds (expected: none beyond the world unit
  constant) and every constant of the old drawing that was removed. The size log of scope 9 and the size-against-rule
  log of scope 5 are present.
- **AC5** Screenshots on the Strand sand, as spec 061's `flamewood_use` (level 1 Flamewood linked to a level 1 Decoy
  Totem, the player at level 4, two Drowned 40 px apart at 60 px and 100 px from the totem, fixed seed):
  `flamewood_effect_a` = the update the first bolt is triggered (surge on the totem), `_b` = the bolt in flight halfway
  (250 ms later), `_c` = the update it lands (impact), `_d` = 400 ms after landing, `_e` = 1 s after landing. One
  more, `flamewood_effect_no_effect`, with the effect off at the halfway-flight moment, shows only the totem, the
  monsters and the bolt-free ground. Lit-pixel counts of the effect around the totem (a, e), along the bolt (b) and
  around the landing point (c, d, e) are logged, so a vanished effect is a number (0 at 1 s + the longest lifetime is
  expected; an effect that is not lit at its moment fails).
- **AC6** Gameplay is unchanged: with the same seed the log shows the same trigger update, the same bolt count, the
  same landing point, the same radius (113 px), the same burned monsters with the same damage (80 % x 43 = 34.4 each)
  and the same mana, with the effect on and off, as spec 061's `flamewood_use` logs them. After the last effect ends
  the live particle count is 0.
- **AC7** The effect follows the rule's moments: the surge starts on the trigger update (logged centre = the totem's
  feet), the impact starts on the landing update (logged centre = the bolt's landing point, which differs from the
  totem's feet), and between them the flight emitters' logged centre moves along the arc (3 samples differ from each
  other and from both ends). A totem without the gem logs 0 plays while the same Drowned hit it.
- **AC8** Determinism: two runs with the same seed give the same particle positions 300 ms after the landing (32 of 32
  sampled equal).
- **AC9** Speed, in `flamewood_effect_frame_time`: a Flamewood totem with ten Drowned taunted around it (as spec 061's
  `flamewood_frame_time`), 300 updates: the average frame time stays under 16.7 ms, no frame over 50 ms; peak live
  particles logged and under 600; new `BufferedImage`s created while drawing: 0 per frame after the first.
- **AC10** Earlier scenarios still run without an exception: those of specs 061, 055, 087, 088, 089, 090, 091, 092,
  093, 095 and 096 and `particle_player_ground_slam`.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `flamewood_effect`: as AC5. Sets up spec 061's `flamewood_use`, shoots the pictures, runs once more with the effect
  off for `flamewood_effect_no_effect`, and logs AC1 to AC4 and AC6 to AC8 (the headless parts need no screen).
- `flamewood_effect_frame_time`: AC9; one screenshot with bolts under way.

# Allowed differences
- Java2D blends are not the game's; colour strength may differ.
- The world-unit scale, the `lifetime_variance` reading, the flight time (500 ms, not in the tables) and the reading of
  when each emitter starts are **unverified**.
- The picture's size may differ from the 113 px radius; it is logged (scope 5), not fixed.
- If the folder is empty, or the four files hold only trails, meshes or distortions the player can't draw, `notes.txt`
  says exactly what was found and what it would look like; the slice is then done with the old drawing kept and AC2,
  AC3, AC5 (effect pictures), AC7 and AC8 reported as not applicable.
