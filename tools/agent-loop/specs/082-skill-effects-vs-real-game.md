---
id: 082-skill-effects-vs-real-game
title: Match Heavy Strike and Ground Slam effects to the real game
todo_item: QA07 Skill and support effects: every gem the player can use in scope, on hit and while casting
reference: 082-skill-effects-vs-real-game.md
scenarios: qa_skill_heavy_strike, qa_skill_ground_slam, qa_skill_frame_time
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA07 covers every gem the player can use; one session cannot compare them all. This is the **first
slice: the two melee attacks a new Marauder gets on the Twilight Strand, Heavy Strike (the class gem
dropped by the Hungry Corpse) and Ground Slam (the "Enemy at the Gate" reward)**. Put our swing,
the hit and the slam next to the real game's and fix what a player would notice: the swing's
timing against the hit, what appears on the monster when it is hit, what appears on the ground
when Ground Slam lands (shape, size, colour, how long it lasts, the dust and debris), and whether a
drawn placeholder can be replaced by the game's own texture.

Today Ground Slam draws a flash on its wedge and Heavy Strike draws nothing beyond the swing and the
damage number. Fireball (spec 062) and Shield Crush's waves are **not** part of this slice.

# Scope
1. **Reference frames.** Find real PoE 1 footage (1080p or better, same overhead camera) of a
   Marauder or any melee character using Heavy Strike and Ground Slam on the Twilight Strand or
   in Act 1. Use `video-frames.py` as the reference file explains; write the video id and time
   of every frame used in `notes.txt`. Take at least 6 frames per skill: wind-up, the hit frame,
   +100 ms, +250 ms, +500 ms, and gone.
2. **Heavy Strike.** Compare: the swing (which animation sheet, how many updates, the update on
   which the damage lands against the frame where the weapon is down in the video), the impact
   on a Drowned (flash, sparks, blood or none), the hit sound's cue (only log which sound event
   fires, S03), the target's reaction (flinch only on a stun, R2), and the +30 % damage / 15 %
   slower attack numbers of the gem (do not change the numbers; log them next to the table rows
   in the reference file F2). Add what the game shows and we lack, if the game's files give the
   texture; otherwise list it as a difference.
3. **Ground Slam.** Compare: the slam animation and the update the wave starts on, the shape of
   the effect on the ground (cone or wedge, length in pixels and in units, width), its colour,
   dust and debris, duration, what happens to monsters inside it (damage falling with distance:
   the description says closer enemies take more damage), and the stun. Our wedge is drawn with
   flat shapes: replace it with the game's own dust, shock-wave and debris textures cut from the
   game's files as spec 062 did (notes: `C:\Projects\poe-extract\fireball_effect_notes.md`; the
   Ground Slam particle files named in the reference file F4). Where a texture cannot be
   unpacked, keep a drawn shape, say which and why. No hand-drawn picture is called the game's.
4. **Fix the fixable differences**: art, size, timing and position of the effects only. State
   which constant or file changed and by how much. Gem numbers (damage, area, mana, cast time) do
   not change.
5. **Side-by-side images** per scenario: ours left, the real frame right, same crop, captioned
   with the video id and time.

# Out of scope
- Every other gem and support (Molten Strike, Shield Crush, Leap Slam, Steelskin, warcries, Vitality,
  Fireball, Decoy Totem, supports): later slices of QA07.
- Changing damage, area, speed, mana, stun numbers or targeting.
- The sounds themselves (S03), the HUD (QA05), the monsters' look (QA04).
- Weapon models in the player's hand (no weapon sheets exist).

# Acceptance criteria
- **AC1** Reference: `notes.txt` lists, per skill, the video id and the time of each frame used (at
  least 6 per skill). A skill with no usable frame says **UNVERIFIED** and is judged by AC2 to AC6.
- **AC2** Heavy Strike timing: `qa_skill_heavy_strike` logs the number of updates the swing takes,
  the update the damage lands on, the frame index shown on that update and the video's hit
  frame's fraction of its swing (time of hit divided by time of the swing). Ours is within 15
  percentage points of the video's. The gem's numbers are logged next to the table values and equal.
- **AC3** Heavy Strike impact: `qa_skill_heavy_strike_hit.png` shows the Drowned on the hit frame
  and `qa_skill_heavy_strike_hit_b.png` 150 ms later. `notes.txt` lists what the video shows at
  the same moments (flash, sparks, blood, none) and what ours shows; each difference is "fixed"
  (visible in our two screenshots) or "not fixable: reason".
- **AC4** Ground Slam shape: `qa_skill_ground_slam` logs the effect's length, width and angle in
  pixels at 1920×1080 and the same measured on the video frame (by eye, ±5 %), with the length in
  units (px divided by `Player.PIXELS_PER_UNIT`). Ours is within 20 % in length and width.
- **AC5** Ground Slam art: `qa_skill_ground_slam_a/b/c.png` at +0 ms, +250 ms and +600 ms after the
  slam show effect art cut from the game's textures (at least the dust or shock wave) instead of
  flat shapes; `notes.txt` names each texture file used and the game file it came from, or says
  "kept drawn shape: <part>, <reason>". The effect is gone by +1500 ms (log "slam effect playing at
  +1500 ms = false"). No black or white rectangle shows around any picture.
- **AC6** Behaviour: `notes.txt` logs that Ground Slam's damage per Drowned at 3 distances (near,
  middle, far in the wedge), its stun and its hit count are the same as before this item (log the
  values read from the earlier `ground_slam_use` scenario beside them), and that Heavy Strike's hit
  range and damage are the same as before.
- **AC7** Differences: `notes.txt` lists at least 6 numbered differences found (skill, where, what a
  player would see, "fixed", "not fixable: reason" or "left out: reason"); each "fixed" shows in
  this build's screenshots or logged values.
- **AC8** Compare images: `qa_skill_heavy_strike_compare.png` and `qa_skill_ground_slam_compare.png`
  exist, ours beside the reference frames.
- **AC9** Earlier scenarios `ground_slam_use`, `ground_slam_numbers`, `skill_tooltip_heavy_strike`,
  `molten_strike_use`, `fireball_art_flight` and `shield_crush_use` (use the names that exist in
  `CaptureScenarios.java`) end without an exception.
- **AC10** Speed: `qa_skill_frame_time` uses Ground Slam every 40 updates against ten Drowned for
  300 updates: the average frame time stays under 16.7 ms and no frame goes over 50 ms. The
  pictures are loaded once (log the count of effect pictures before and after: equal).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `qa_skill_heavy_strike`: new Marauder in the Strand with the Driftwood Club and a level 1 Heavy
  Strike in the active slot (testing kit as the earlier skill scenarios), one idle Drowned within
  reach. Swing; shoot the wind-up, hit frame (`_hit`) and +150 ms (`_hit_b`); log AC2, AC3, AC6;
  write the compare image.
- `qa_skill_ground_slam`: Ground Slam in the active slot, three Drowned in the wedge at near,
  middle and far distances. Use it; shoot `_a`, `_b`, `_c`; log AC4, AC5, AC6 (and the +1500 ms
  check); write the compare image; write the difference list (AC7) from a table in the code.
- `qa_skill_frame_time`: AC10; log average and slowest frame.

# Allowed differences
- The game builds both effects from many particles and 3D meshes; a few layers made from the same
  textures that read the same in side-by-side screenshots are enough.
- Colours, glow strength and exact particle counts can differ.
- Effect timings the tables do not give (durations of the dust, debris): use the video's and log them.
- The player's weapon is not drawn in the hand, so the swing shows the arm only.
- Screen distortion (heat or shock-wave ripple) and camera shake: "left out", listed.
