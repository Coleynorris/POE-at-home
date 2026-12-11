---
id: 127-shield-charge-effect-vs-real-game
title: Match Shield Charge's effect to the real game: the shield dome during the dash and the end burst
todo_item: QA07 Skill and support effects: every gem the player can use in scope, on hit and while casting
completes_item: no
reference: 127-shield-charge-effect-vs-real-game.md
scenarios: qa_skill_shield_charge, qa_skill_charge_frame_time
---

# Goal
Third slice of QA07 (spec 082: Heavy Strike and Ground Slam; spec 124: Molten Strike, Leap Slam and Shield
Crush). This one takes **Shield Charge** alone. Spec 091 plays its dust and end burst from the game's particle
file, but the most visible part of the real dash is missing: in the real game the character runs inside a
**glowing orange-red shield dome** with red streaks trailing behind it (reference F7, frames
`cmK_dLvMswc` 1223.0 to 1223.5 s). In the file that dome is five **mesh emitters** on
`shieldbarrier.fmt` (reference F3), which spec 091 listed as "not drawn". The project already draws mesh
emitters seen from above for Shield Crush (`ShieldCrushArt.painter`, `MeshPicture`, `ParticlePlayer.addMesh`).
This slice draws the dome the same way, then puts our frames next to the real ones and fixes size, place and
duration of the dome and of the end burst. Steelskin, the warcries, Vitality, Fireball, Decoy Totem, the supports
and the other classes' gems stay later slices.

# Scope
1. **Keep the files the dome needs** beside `resources/poe/skills/shieldcharge/shieldcharge_particles.txt`: the
   mesh translation `shieldbarrier.fmt.json` (made with the data tool's `translate` the way
   `resources/poe/skills/shield_crush/60_cone.fmt.json` was; the raw `shieldbarrier.fmt` is already in
   `C:\Projects\poe-extract\out\t02\shieldcharge_amd\art\models\effects\shield_charge_003\`), and
   `shockwave.mat` with its graph file if `GameMaterial.load` needs them (as `ShieldCrushArt` keeps
   `grd_cone_scratch.mat` / `.fxgraph`). PoE closed while the tool runs.
2. **Draw the dome.** In `ShieldChargeArt`, give the five `shockwave.mat` mesh emitters on `shieldbarrier.fmt`
   (`shield_charge_start.pet` #0 and #1, `shield_charge.pet` #0, #2 and #3: reference F3) a
   `ParticlePlayer.MeshPainter` and add them with `Phase.addMesh`, as `ShieldCrushArt.painter` does. Colour from
   the file's tint (35, 7.5, 5) and alpha curves, additive as the file's `AdditiveBlend` (drawn the way the
   project already draws additive emitters); the see-through from `muddle_double.png` and the mesh's shape. The
   graph nodes read are listed in a comment and in `notes.txt` (unverified reading, as spec 095's).
   `shield_charge.pet` #1 (`shimmer.mat`, a bend of the picture) stays not drawn, with that reason. The dome is
   drawn **over** the creatures (`onGround` false), as the real one covers the character.
3. **Place it.** Each mesh is placed on the first bone of its `bone` line (`aux_midcircle`) through `EffectRig`
   when the rig files of `shield_charge.ao` can be kept and read (as `ShieldCrushArt.placeOnRig`); where they
   cannot, the meshes sit at one hand-set offset from the feet (a named constant, logged as hand-set) chosen to
   meet AC3. The dome turns with the charge's direction and follows the feet with the dash part.
4. **Fix the fixable differences** against the video (AC3, AC4): size, place, start and duration of the drawn
   emitters only. Allowed means: one display scale per drawn emitter (a named constant each, logged with its
   value, like spec 124's `LANDING_SCREEN_SCALE`), the placement offset of scope 3, stopping the dash part's mesh
   emitters when the dash ends (their particles fade out within 200 ms instead of living their whole lifetime),
   and one time scale for the end part's lifetimes. Every change is logged in `notes.txt` with its old and new
   value.
5. **Gameplay does not change**: dash length, speed, hits, push, slam radius, damage, stun, mana and the shield
   requirement stay as spec 056 made them.
6. **Compare images**: ours beside the real frame, same crop size in character heights, captioned with the
   video id and time (as spec 124's `..._compare.png`).

# Out of scope
- Every other gem and support (later QA07 slices). Heavy Strike, Ground Slam, Molten Strike, Leap Slam and Shield
  Crush (specs 082 and 124) and their open backlog lines.
- The red ghost shield left for about 0.2 s where the charge ended (frame 1223.9 s, reference F8): it comes from
  `ghost_shield.epk` / `shield_fade.epk`, which spec 091 did not export; listed as a difference only.
- Distortion emitters (`shimmer.mat`, `shockwave_base_distortion`, `fat_shimmer`), the two `shockwave.trl` trails,
  `circle_midline.pet` #0 (a `ring3.fmt` mesh of the end part), camera shake, sounds (S03).
- The dust (`kickup_dust`, `travel_dust`, `impact_dust`): its look stays as the file gives it; only the end part's
  time scale of scope 4 may touch `impact_dust`'s lifetime.
- The other generations of the effect (`shield_charge/`, `shield_charge_002/`) and the microtransaction versions
  (reference F2).

# Acceptance criteria
- **AC1** Reference: `notes.txt` lists the frames used (video `cmK_dLvMswc`, folder
  `runs/.web-cache/video/cmK_dLvMswc/1222-1224-0.1/`, frame file and time; at least f010, f012, f014, f016, f018,
  f019, f020, f023) and the values read on them, each in the video character's own heights H (H read on f010,
  logged in px): the dome's width across the charge direction (f012, f014, f016: mean), the red streaks' length
  behind the dome (f012, f014: mean), the end burst's width (f018), and the time from the impact frame (f018) to
  the first frame with no Shield Charge effect except the ghost shield (expected f020: +0.2 s). The reference gives
  the planner's own reading (F7); the implementer's reading may differ from it by at most 20 %.
- **AC2** The dome is drawn: `qa_skill_shield_charge` logs, for the dash part at half way, the drawn mesh emitters
  by name (the five of scope 2: 5 = true), the dash play's lit pixels drawn alone with and without the mesh
  emitters (counted as `shield_charge_effect` counts lit pixels), and the mean colour of the mesh emitters' lit
  pixels drawn alone: red at least 1.5 × green, and green at least blue (the file's tint 35, 7.5, 5 is
  orange-red). Pictures made by `ParticlePlayer` while drawing after the first charge: 0 (its `imagesMade`
  counter, logged before and after).
- **AC3** Size and place, read on the play drawn alone at half way, in our character's height H (130 px, logged
  as measured on our sprite): the dome's width across the charge direction is within 30 % of the video's (AC1);
  the streaks' length behind the dome along the charge direction is within 35 % of the video's; the centre of the
  dome's lit box lies within 0.6 H of the point H / 2 above the feet. Each value is logged beside the video's.
- **AC4** Timing: the mesh emitters' lit pixels are above 0 at +100 ms into the dash and on the dash's last
  update, and at most 10 % of their half-way count at +200 ms after the dash ends (the real dome is gone on the
  impact frame f018). The end part's widest lit width in its first 200 ms is within 30 % of the video's end burst
  width (AC1). The end part's lit pixels at +500 ms after the dash ends are at most 15 % of their highest count
  (the real burst is gone by f023, +0.5 s; spec 091 logged 3,905 of 15,415 = 25 % there). All logged per moment.
- **AC5** Screenshots on the Strand: `qa_skill_shield_charge_a.png` (+100 ms into the dash), `_b` (half way),
  `_c` (+0 ms after the dash ends), `_d` (+250 ms), `_e` (+600 ms), and `qa_skill_shield_charge_compare.png`
  (`_b` beside f014, `_c` beside f018, `_e` beside f023, captioned). The orange dome shows round the Marauder in
  `_b`; no black or white rectangle shows round any picture. `Shield Charge effect playing at +2000 ms = false`
  is logged.
- **AC6** Behaviour unchanged: `qa_skill_shield_charge` logs the end point, the dash updates, the monsters hit and
  pushed with their damage, and the Drowned's place and life after, beside `shield_charge_effect`'s values in the
  same setup (same seed; spec 091 logged: end (1952, 8456), 300 px in 23 updates, damage 15.5231, life 384.4769 of
  400, pushed to (1802, 8522)); every pair is equal.
- **AC7** Differences: `notes.txt` lists at least 6 numbered differences found (where, what a player would see,
  then "fixed: <constant or file, old -> new>", "not fixable: reason" or "left out: reason"), from a table in the
  scenario's code as spec 124 did; each "fixed" names the logged line or screenshot that shows it. The ghost
  shield, the distortions and the trails are among them as "left out".
- **AC8** Speed: `qa_skill_charge_frame_time` charges 300 px every 40 updates, back and forth, past ten Drowned
  for 300 updates: the average frame time stays under 16.7 ms, no frame goes over 50 ms, live particles peak at
  most 599 (the shared budget `SkillEffects.CHARGE_PARTICLE_BUDGET`; skipped particles logged), and pictures made
  by `ParticlePlayer` while drawing: 0. One screenshot at +300 ms.

# Capture scenarios (add them in `test/scenarios/Spec127ShieldChargeEffectVsRealGame.java` and register them in `ScenarioRegistry`)
- `qa_skill_shield_charge` (new): set up as `shield_charge_effect` (spec 091): a new Marauder on the Strand sand
  with the Splintered Tower Shield and Shield Charge, one Drowned in the path, fixed seed, a 300 px dash. Charge
  once; shoot `_a` to `_e` at their moments; draw the dash and end plays alone for the lit-pixel counts; log AC1
  to AC4, AC6 and AC7; write the compare image.
- `qa_skill_charge_frame_time` (new): AC8.

# Allowed differences
- Java2D has no additive blend or HDR glow; the dome's brightness and exact colour can differ (AC2 checks only
  the hue order).
- The dome is a flat picture of the mesh seen from above, not a 3D shell lit by the scene; the graph reading of
  `shockwave.mat` is **unverified**.
- The reference footage is the dark Lower Prison with another character and armour; ours is the Strand.
- The dust looks as the file gives it (larger and browner than on the dark prison floor of the video).
- The ghost shield, distortions and trails are not drawn (Out of scope).
- The player's shield is not drawn in the hand.
