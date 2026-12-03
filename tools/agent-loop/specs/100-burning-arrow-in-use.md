---
id: 100-burning-arrow-in-use
title: Let the Ranger fire Burning Arrow from her bow, with its fire arrow, ignite and bow rule
todo_item: G09 [ART] The Ranger playable (user, 2026-12-03)
completes_item: yes
reference: 100-burning-arrow-in-use.md
scenarios: g09b_burning_arrow, g09b_burning_arrow_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Second and last slice of G09 (slice 1, spec 099, made the Ranger a character with her Crude Bow, the Burning Arrow
gem and Momentum Support; the gem has no effect yet: `GemType.hasEffect()` is false for it and `ZoneScene` answers
"not built yet"). After this slice the Ranger can **equip the Crude Bow, press the Burning Arrow key and shoot**: a
bow-shot animation, a burning arrow that flies to the target, fire damage, a 25 % chance to ignite, the bow
requirement ("an unarmed Ranger cannot use it"), and Momentum Support linked to it. Nothing else changes.

# Scope
1. **Bow-shot sheet [ART].** One new sheet for the Ranger, `ranger_attack_bow` (.png and .properties, same format and
   settings as her other sheets: 8 directions, 80 px per metre, 1 frame out of 3, camera 45°) in
   `resources/poe/ranger/`. List the animation names of `art/models/characters/hunter/rig.ast` with `ast_tracks.py`
   (reference F8) and pick the bow-attack one (expected name contains `bow` and `attack`); if there is none, use
   `attack1_unarmed` and log "fallback". Log the names considered. The bow itself is not drawn in her hand (as in
   spec 099).
2. **The arrow's art.** Export the game's own effect with
   `export_particles.py` (spec 085; read its usage first): `metadata/effects/spells/firearrow/rig.ao` (T:miscanimated
   r111 `BurningArrow`), the muzzle flash `metadata/effects/spells/base_arrow_surges/fire/fire_flash.ao` (r3661
   `BurningArrowMuzzleFlash`) and the burn on the target `metadata/effects/spells/firearrow_02/burning_debuff.ao`
   (r3633 `BurningArrowAttachedArrow`) into `resources/poe/skills/burningarrow/burningarrow_particles.txt` with its PNG
   textures, `--note` lines naming the table rows. Play them with `ParticlePlayer` following `FlamewoodArt` /
   `ShieldChargeArt` (spec 097 Scope 2): the arrow's emitters follow the arrow, the flash plays at the bow on release,
   the burn plays on a monster while it is ignited. A line the reader skips, or an emitter that is a mesh or a
   distortion, is listed in `notes.txt` and not played. No number from the file is copied into Java. If the `.ao` is
   not found, say so and draw a plain orange streak (logged as a fallback, not as the game's art).
3. **The skill.** In `GemType`, `hasEffect()` is true for Burning Arrow (remove the "not built yet" branch in
   `ZoneScene.useSkillFromBar` for it, and the `lastUseRefusedUnbuilt` path only if nothing else uses it).
   Using it: the Ranger turns toward the cursor, plays `ranger_attack_bow`, and on the update of release spends the
   mana and launches **one arrow** (a projectile of the existing kind, `SkillEffects`; collision layer rules of spec
   017: it stops at walls and cliffs, flies over water, hits the first monster it touches, passes the player).
   Numbers, all read from the tables and logged next to the row:
   - mana cost 8 at level 1 (T:grantedeffectsperlevel r18238; the project's `gem_levels.txt` already holds it);
   - attack time = the bow's `Speed` / (1 + `AttackSpeedMultiplier`/100): 714 ms / 0.70 = 1020 ms at level 1
     (T:weapontypes r229 Bow1; −30 % from r18238), with Momentum Support's own bonus unchanged from spec 031;
   - damage of one arrow = the bow's physical damage 5–13 (r229) scaled the way the build already scales
     Heavy Strike's `BaseMultiplier` (spec 019/028 readings; Burning Arrow's is 18000 at gem level 1,
     T:grantedeffectstatsetsperlevel r18081, so the same reading gives 100 % + 180 % = 280 %; **unverified**), then
     **100 % converted to fire** (`skill_physical_damage_%_to_convert_to_fire`, T:grantedeffectstatsets r2065), then
     reduced by the target's fire resistance (T:monsterresistances; log the Drowned's value);
   - it can miss (accuracy against evasion, rule R2 of the TODO) like any attack; a miss shows no number and the arrow
     flies on;
   - arrow speed and range: **unverified**, take 18 px per update and 1100 px (the Fireball's range), say so.
4. **Ignite.** Each hit rolls `base_chance_to_ignite_%` = 25 % (T:grantedeffectstatsets r2065). A successful roll sets
   the monster on fire: damage per second = 90 % of the hit's fire damage, for 4 s (W:Ignite, base values;
   **unverified**, the reference says how to check), shown as the monster's floating numbers (orange) summed once a
   second as the bleed's are (`Monster`, spec 031), and the burn effect of Scope 2 plays on it. No stacking: the
   strongest ignite stays and a weaker one is ignored (as for the bleed). Write it as a second damage-over-time kind
   next to the bleed (a small shared helper if that is simpler), not as a Ranger rule. A monster killed by the ignite
   gives its experience and drops as usual.
5. **The bow rule.** Burning Arrow needs a bow in the weapon slot (T:activeskills r254 `WeaponRestriction_ItemClassesKeys`
   = Bow). Without one nothing is spent or played and the line in the middle of the screen says why, through the same
   `unmetWeaponLine` path as the Shield Crush / Ground Slam rules; the text is a generic "Requires a Bow" built from the
   item class, not a Ranger string. The Marauder's and Witch's skills do not change.
6. **Support and tooltip.** Momentum Support linked to Burning Arrow is accepted and costs 8 × 1.10 = 8.8 (the rounding
   rule of spec 023/099). The skill-bar tooltip of Burning Arrow (spec 099) now also shows the damage line of Scope 3.
7. **Class values stay.** Nothing changes for the Marauder or the Witch, for what a bow does on a plain click (log
   what it does, as in spec 099 AC7), or for any other gem.

# Out of scope
- Drawing the bow in her hand, other arrow skills, arrow pierce, fork or chain, the Vaal version, the arrow stuck in the
  ground (`burning_arrow_stuck.ao`) and the bounce (`burning_arrow_bounce.ao`): listed in `notes.txt` as not played.
- Ignite from other sources, ignite on the player, burning ground, ailment immunity, fire resistance on the player.
- Changing Momentum Support's own behaviour (spec 099 F6 notes the mismatch with the table; it stays).
- The other four classes (G10 to G13).

# Acceptance criteria
- **AC1** `g09b_burning_arrow_unarmed.png`: the Ranger **without a bow** presses the key with a Drowned 300 px away: the
  middle-of-screen line reads "Requires a Bow" (or the generic wording of the other weapon rules, quoted in
  `notes.txt`), no arrow in the air. `notes.txt` logs mana before and after (equal) and the number of arrows
  launched (0).
- **AC2** `g09b_burning_arrow_shot.png`: with the Crude Bow equipped and Burning Arrow in the weapon-linked gem sockets
  (Momentum Support linked), the Ranger faces a Drowned 400 px away mid-shot: the bow-shot frame is shown and a burning
  arrow with its game-art flame is in the air between her and the Drowned. `g09b_burning_arrow_muzzle.png` shows the
  flash at the bow on the update of release. `notes.txt` logs the sheet's animation name (or the logged fallback), frame
  size and frame count, and the update of release.
- **AC3** `notes.txt` logs, for the first arrow: mana spent = 8.8 (8 × 1.10, `equal = true`; 8 when the support is not
  linked), the attack time of one shot with and without the support next to 1020 ms (without the support: within 20 ms
  of 1020), the arrow's start position, speed 18 px per update and range, and the number of arrows in the air at
  release (1).
- **AC4** `notes.txt` logs damage over 1 000 simulated hits of Burning Arrow on a level 1 Drowned, forced to hit:
  every hit is a fire hit (physical part 0), the smallest and largest values equal the formula of Scope 3 (with
  `equal = true` for the bow's 5–13 and the factor used) after the Drowned's fire resistance (logged), and the
  measured miss share of 1 000 normal shots is within 3 points of the R2 formula's miss share (accuracy vs the
  Drowned's evasion 67 at level 1).
- **AC5** Ignite: over the 1 000 forced hits the measured ignite share is within 5 points of 25 %. One ignite is
  followed on a Drowned with life large enough not to die (a rare Drowned at level 5, life about 42 × 1.08 × 4.90 = 222, more than the largest possible hit plus its ignite, 36.4 + 131 = 167): `notes.txt`
  logs the hit's fire damage, the ignite's damage per second (90 % of it, `equal = true`), the total taken over the
  4 s (within 5 % of 3.6 × the hit; note: tick rounding) and that the ignite ends after 4 s ± 0.2 s.
  `g09b_burning_arrow_ignited.png` shows the Drowned on fire (burn effect and an orange number); a second picture, 5 s
  later, shows it gone. A second, weaker ignite during the first leaves the first running (logged:
  `weaker ignite ignored = true`); a stronger one replaces it.
- **AC6** A Drowned killed by the ignite alone: `notes.txt` logs that its experience was given once and that it
  stopped burning.
- **AC7** Collision (spec 017): an arrow fired across shallow water reaches and hits a target on the far side (hit
  logged); an arrow fired into a cliff logs "stopped by terrain" with no hit; the player is not hit by her own arrow.
  Flight to a 400 px target takes 400 / 18 ≈ 22 updates ± 3 (logged).
- **AC8** The Marauder and the Witch are unchanged: a new Marauder's Heavy Strike and a new Witch's Fireball use
  (mana, damage of one hit on the fixed target) log the same values as in specs 099 AC10 and 083.
  `GemType.hasEffect()` is true for all seven classes' start gems that exist.
- **AC9** Earlier scenarios (`g09_ranger_*`, `g07_witch_*`, `marauder_*`, `hungry_corpse*`, `chest*`, `save_*`,
  `passive_tree_*`, `flamewood_effect`, `molten_strike_effect`; the exact names are in `CaptureScenarios.java`) end
  without an exception.
- **AC10** Speed: `g09b_burning_arrow_frame_time` plays 300 updates in the Strand with the Ranger shooting Burning Arrow
  continuously at five Drowned, three of them burning at the same time: the average frame time stays under 16.7 ms and no
  frame goes over 50 ms. The sheets and the particle file are loaded once (counts before and after equal). The largest
  number of live particles is logged, no limit.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `g09b_burning_arrow`: a new Ranger on the Strand with the testing kit's Crude Bow (not equipped) and the gem socketed;
  press the key: AC1 shot; equip the bow; one Drowned at 400 px: AC2 shots; log AC3 and AC4 (a seeded random, 1 000
  simulated hits with the project's damage path, not 1 000 real arrows); AC5 on a rare Drowned (shoot with a seed
  that ignites, or call the ignite with the real roll forced) and the 5-second picture; AC6; AC7 (three set-ups, a map
  with shallow water and a cliff as in spec 017's scenario); AC8 (a new Marauder and a new Witch in the same run).
- `g09b_burning_arrow_frame_time`: AC10.

# Allowed differences
- The bow is not drawn in her hand; the arrow starts at her hand position, not at a bow bone.
- Arrow speed and range are the build's, not the game's (the tables hold none).
- The damage factor (280 %) follows the build's reading of `BaseMultiplier`, which is **unverified**.
- Ignite's 90 % per second for 4 s comes from the wiki and is **unverified**.
- Parts of the effect the reader cannot play (meshes, distortions) are missing, as in specs 087 to 097.
- If `rig.ast` holds no bow-shot animation, the unarmed attack stands in for it (logged).
