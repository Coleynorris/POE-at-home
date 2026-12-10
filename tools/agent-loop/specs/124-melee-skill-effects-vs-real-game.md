---
id: 124-melee-skill-effects-vs-real-game
title: Match Molten Strike, Leap Slam and Shield Crush effects to the real game
todo_item: QA07 Skill and support effects: every gem the player can use in scope, on hit and while casting
completes_item: no
reference: 124-melee-skill-effects-vs-real-game.md
scenarios: qa_skill_molten_strike, qa_skill_leap_slam, qa_skill_shield_crush, qa_skill_melee_frame_time
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Second slice of QA07 (the first, spec 082, did Heavy Strike and Ground Slam). This one takes three Marauder
melee skills whose effects specs 089, 090 and 095 already play from the game's particle files:
**Molten Strike, Leap Slam and Shield Crush**. Those specs checked the effects against the files; this one puts
our frames next to **real gameplay frames** and fixes what a player would notice: when the effect starts against
the swing, how big it is next to the character, how long it lasts, where it sits (ground or above), and how many
balls, waves or landings show. Steelskin, the warcry, Shield Charge, Vitality, Fireball, Decoy Totem, the
supports and the other classes' gems stay later slices.

# Scope
1. **Reference frames.** Find real PoE 1 footage (1080p or better, overhead camera) of each skill, with
   `tools/agent-loop/video-frames.py` (see the reference file; the cache of spec 082's video `EQYAeIBkVTA`
   in `runs/.web-cache/video/` may already hold a Marauder using one of them). Per skill at least 6 frames:
   wind-up, the hit or take-off frame, +100 ms, +250 ms, +500 ms, gone. Write the video id and time of each
   frame in `notes.txt`.
2. **Molten Strike.** Compare: the update the hit effect starts on against the video's hit frame, the balls
   (how many leave the monster, how far they land: log our landing distances in px and in units
   `px / Player.PIXELS_PER_UNIT`), the ball's size against the character's height, the landing effect's size
   and length of life, the colours of the hit, the ball and the landing.
3. **Leap Slam.** Compare: the take-off (dust at the feet), how long the character is in the air, the arc
   height against the character's height, the landing effect's size and length of life, whether monsters
   are knocked back (log only; the numbers do not change).
4. **Shield Crush.** Compare: the swipe's start against the swing, the three waves (their order, spacing,
   length and width as a fraction of the character's height), the overlap where a monster is hit twice, how
   long the waves last.
5. **Fix the fixable differences**: art placement, size, start time and duration of the effects only. State
   which constant or file changed and by how much. Gem numbers (damage, area, mana, cast time, ball count,
   wave count, jump distance) do not change, with one exception: **Molten Strike's ball landing distance may
   change** (the 5 to 20 units range, for Molten Strike's balls only) so the mean landing distance is within
   20 % of the video's. Log the old and new range in `notes.txt`. Damage, ball count and every other number
   stay as they are, and the earlier scenarios' damage values must still match.
6. **Side-by-side images** per skill: ours left, the real frame right, same crop, captioned with the video id
   and time.

# Out of scope
- Every other gem and support (later slices of QA07), Heavy Strike and Ground Slam (spec 082).
- Changing damage, area, speed, mana, stun, targeting or the skills' flight and jump distances (except
  Molten Strike's ball landing distance, see Scope 5).
- Sounds (S03), the HUD, the monsters' look.
- Distortion, camera shake and 3D mesh emitters (listed as differences, not drawn).

# Acceptance criteria
- **AC1** Reference: `notes.txt` lists per skill the video id and time of each frame used (at least 6 per
  skill). A skill with no usable frame says **UNVERIFIED** and is judged by AC2 to AC6 against the game files
  only.
- **AC2** Molten Strike timing and size: `qa_skill_molten_strike` logs the update the hit effect starts on
  minus the update the damage lands on, the video's same gap in seconds, the number of balls launched against
  a pack of three Drowned, the mean ball landing distance in px and units, and the landing effect's width in
  px divided by the character's height in px. Ours is within 20 % of the value read on the video frame
  (read by eye, ±5 %, logged beside ours). Ball count equals the gem's count in
  `resources/gem_levels.txt` (logged next to it).
- **AC3** Leap Slam: `qa_skill_leap_slam` logs the time in the air in ms, the arc's peak height divided by the
  character's height, the distance jumped in px and units, and the landing effect's width divided by the
  character's height, each with the video's value beside it. Time in the air and arc height are within 25 % of
  the video's; the jump distance is logged only (unchanged from before: log the value from `leap_slam_effect`
  beside it).
- **AC4** Shield Crush: `qa_skill_shield_crush` logs, for each of the three waves, its start update after the
  swing, its length and width in px divided by the character's height, and the video's matching value. Wave
  count is 3 and the order matches the video. Length and width of the biggest wave are within 25 % of the
  video's. A monster standing where two waves overlap is logged with its hit count (2).
- **AC5** Screenshots: for each skill three shots at +0, +250 and +600 ms after the effect starts
  (`qa_skill_molten_strike_a/b/c.png`, `qa_skill_leap_slam_a/b/c.png`, `qa_skill_shield_crush_a/b/c.png`) and a
  compare image (`..._compare.png`, ours beside the reference frames). No black or white rectangle shows
  around any picture. Each skill's effect is gone by +2000 ms (log `<skill> effect playing at +2000 ms = false`).
- **AC6** Behaviour unchanged: `notes.txt` logs per skill the damage dealt to each Drowned, the stun result and
  the hit count, beside the values the earlier scenarios `molten_strike_effect`, `leap_slam_effect` and
  `shield_crush_effect` log in the same setup (same seed); the pairs are equal.
- **AC7** Differences: `notes.txt` lists at least 8 numbered differences found (skill, where, what a player
  would see, "fixed", "not fixable: reason" or "left out: reason"); each "fixed" shows in this build's
  screenshots or logged values (name the line or file).
- **AC8** Speed: `qa_skill_melee_frame_time` uses Molten Strike, Leap Slam and Shield Crush in turn every 40
  updates against ten Drowned for 300 updates: the average frame time stays under 16.7 ms and no frame goes
  over 50 ms; live particles peak under 600 (logged; spec 089 allowed 600 for one skill, three seldom overlap).

# Capture scenarios (add them in `test/scenarios/Spec124MeleeSkillEffectsVsRealGame.java` and register in `ScenarioRegistry`)
- `qa_skill_molten_strike`: new Marauder on the Strand with the Driftwood Club and a level 1 Molten Strike in
  the active slot (set up as `molten_strike_effect`, spec 089), three Drowned within reach, fixed seed. Strike
  once; shoot `_a`, `_b`, `_c`; log AC2, AC5, AC6; write the compare image.
- `qa_skill_leap_slam`: same kit with Leap Slam (as `leap_slam_effect`, spec 090), a target point about 250 px
  away and two Drowned near the landing. Jump; shoot the three pictures; log AC3, AC5, AC6.
- `qa_skill_shield_crush`: the Marauder with a shield and Shield Crush (as `shield_crush_effect`, spec 095),
  Drowned at near, middle and far distances and one in the overlap. Use it; shoot the three pictures; log AC4,
  AC5, AC6; write the compare images and the AC7 list (from a table in the code, as spec 082 did).
- `qa_skill_melee_frame_time`: AC8; one screenshot at +300 ms.

# Allowed differences
- Java2D blends are not the game's; glow strength and exact particle counts can differ.
- Values the files do not give (landing size on screen, duration of dust) are the video's; they are read by
  eye and logged as such.
- The player's weapon and shield are not drawn in the hand, so a swing shows the arm only.
- Screen distortion and camera shake: "left out", listed.
