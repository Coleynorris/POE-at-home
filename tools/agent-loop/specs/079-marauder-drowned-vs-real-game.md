---
id: 079-marauder-drowned-vs-real-game
title: Match the Marauder's and the Drowned's size, speed and attack timing to the real game
todo_item: QA04 The Marauder and the monsters: size on screen, animations, walking and attack speed, hit and
reference: 079-marauder-drowned-vs-real-game.md
scenarios: qa_actors_size, qa_actors_walk, qa_actors_attack, qa_actors_hit_death
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
First slice of QA04: **the Marauder (unarmed and with the Driftwood Club) and the normal Drowned**
only. Compare them with frames of the real game and fix what a player would notice: how big
they are on screen, how fast they walk, how long a swing lasts, and how the hit, flinch and
death animations look and last. Hillock, the Sand Spitter, magic and rare packs, name plates
and life bars are **later slices** of QA04 and are not touched here.

Today: the Marauder's sheets are 132×202 px frames (feet at 66,154) and the Drowned's 104×174
(feet at 52,136), both rendered at 80 px per metre; the player moves at `BASE_SPEED` 4.5 px
per update (270 px/s at 60 updates/s) and the Drowned at its R1 scale (table speed 8). Nobody
has compared these numbers with the real game.

# Scope
1. **Reference frames.** Find real PoE 1 footage of the Twilight Strand with a Marauder (or
   any melee class at the same camera) walking, swinging and killing a Drowned. Use
   `video-frames.py` as the reference file explains. Keep the video id and time of every
   frame used.
2. **Size.** Measure the player's height and the Drowned's height in pixels (head to feet,
   by eye on a frame scaled to 1920×1080; ours from the drawn sprite's non-transparent
   rows). The game's `ModelSizeMultiplier` for the Drowned is 100 (T:monstervarieties r1219)
   so the Drowned and the Marauder keep the ratio the files give; correct the sprites' render
   scale (`make_sprites.py` settings, then re-render the two sheet sets) only if the
   difference is over the allowed limit, and say what changed.
3. **Speed.** Walking speed of the player and the Drowned in px/s, measured in ours from
   positions over a run of updates, and in the video from the distance walked between two
   frames a known time apart, in units of the player's own height so the video's zoom
   cancels. Adjust `Player.BASE_SPEED` and the Drowned's speed (R1: scaled by table
   `MovementSpeed`/8) if they differ by more than the limit; keep the player-to-Drowned ratio
   of the table (the Drowned's 8 against the player's base).
4. **Attack timing.** The Marauder's unarmed swing is 833 ms (T:characters r0
   `WeaponSpeed`) and the Driftwood Club's 690 ms (T:weapontypes r173); the Drowned's is
   2400 ms (T:monstervarieties r1219 `AttackSpeed`). Log how many updates the attack
   animation takes to play and how many updates pass between two swings, for each, and
   compare the time of the visible swing (wind-up to hit frame) with the video. Fix the
   animation's `updatesPerFrame` or the hit frame so that the damage lands when the weapon or
   arm is down, not before or long after.
5. **Hit, flinch and death.** For a hit that does not stun, nothing but the number and the
   hit sound; for a stun, the flinch sheet plays for 350 ms (R2); on death the death sheet
   plays once and the body stays on the last frame. Compare a frame sequence of each with
   the video and list the differences.
6. **Side-by-side images.** Per scenario, ours on the left and the real frame on the right
   (1920×1080 each), captioned with the video id and time.

# Out of scope
- Hillock, the Sand Spitter, the Hungry Corpse, magic and rare monsters and their name plates
  and life bars, skill effects (QA07), the HUD (QA05), sounds, blood and impact particles that
  the game files do not make easy to reproduce (list them under differences instead).
- New monsters, new classes, new animations that do not exist as sheets.

# Acceptance criteria
- **AC1** Size: `notes.txt` logs, for the player standing and the Drowned standing, the
  height in pixels in our screenshot and in the reference frame (frame scaled to 1920×1080).
  The player's height is within 20 % of the frame's (videos differ in resolution and zoom);
  the Drowned-to-player height ratio is within 15 % of the frame's ratio. If a sprite set was
  re-rendered, the new frame size and anchor are logged and the old scenarios still show the
  feet on the ground.
- **AC2** Walking speed: `notes.txt` logs the player's walking speed in px/s over 120
  updates of straight walking and the same speed in player heights per second, and the
  video's value in player heights per second from two frames at least 1 s apart. Ours is
  within 25 % of the video's. The same two lines for the Drowned. The ratio Drowned/player is
  logged next to the table's ratio (8 against the player's base value, both as logged by the
  build).
- **AC3** No foot sliding: over the same 120 updates of walking, `notes.txt` logs the
  distance the player's feet travel per animation cycle and the distance one cycle of the
  walk sheet would cover at the sprite's rendered stride; the two differ by at most 25 %,
  or the walk animation's `updatesPerFrame` is changed until they do (logged old and new).
  Same for the Drowned.
- **AC4** Attack timing: `notes.txt` logs, for the unarmed Marauder, the Marauder with the
  Driftwood Club, and the Drowned: the updates the swing animation lasts, the updates from the
  first frame of the swing to the update that applies damage, and the updates between two
  swings at the table's speed (833 ms, 690 ms and 2400 ms, i.e. 50, 41 or 42, and 144 at 60
  updates/s, rounded to the nearest update). Between-swing values are within 2 updates of
  those. The damage update falls in the second half of the swing animation.
- **AC5** Hit, flinch, death: `notes.txt` logs that a non-stunning hit changes no sprite
  state ("flinch played = false"), a stunning hit plays the flinch sheet for 350 ms ±
  3 updates, the death sheet plays once and stops on its last frame ("death looped = false"),
  for the player and the Drowned each.
- **AC6** Compare images: `qa_actors_<scenario>_compare.png` exist for the four scenarios,
  ours on the left and the real frame on the right, each with a caption naming the video id
  and time (these are in `notes.txt` as well). A scenario with no usable frame says
  **UNVERIFIED** and is judged by AC1 to AC5 only.
- **AC7** Differences: `notes.txt` lists at least 5 numbered differences found (where, what a
  player would see, and "fixed" or "not fixable: reason" or "left out: reason"). Each one
  marked "fixed" is visible as fixed in this build's screenshots or logged values.
- **AC8** Behaviour unchanged: the earlier player and monster scenarios (`target_normal`,
  `attack_by_clicking`, `damage_path`, `hillock_fight`, `death_screen`, `monster_values`) end
  without an exception; the two re-pointed numbers (if any) are the only changes in their
  logs.
- **AC9** Speed: the average frame time over 300 updates of the walking scenario stays under
  16.7 ms and no frame goes over 50 ms.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `qa_actors_size`: the player and one Drowned standing 300 px apart on flat ground, the
  Drowned facing the player; shoot `qa_actors_size.png`; log heights (AC1).
- `qa_actors_walk`: the player walks 120 updates in a straight line, then a Drowned does
  the same; shoot at the start and at the end; log speeds, stride and foot sliding (AC2,
  AC3, AC9).
- `qa_actors_attack`: the player swings unarmed, then with the Driftwood Club, at a Drowned
  that is held still; then a Drowned swings at the player; shoot the middle frame of each
  swing; log the timing lines (AC4).
- `qa_actors_hit_death`: one non-stunning hit, one stunning hit and one killing hit on a
  Drowned, then the same on the player; shoot a frame of each; log the states (AC5). The last
  of the four scenarios writes the difference list (AC7) from a table in its code.
  All four write their `_compare.png` and the frame's video id and time.

# Allowed differences
- The camera, lighting and ground are this project's fixed ones; the real frame's colour
  grading, depth of field and effects (blood, dust, impact flashes, light halo around the
  character) are not reproduced.
- The real game's Marauder wears the starting rags; the sprite is the bare body mesh
  (spec 019 / the class test): clothing differences are not required.
- Footage from newer builds can show a different Drowned skin or body; ignore texture colour
  and compare size, motion and timing only.
- Speed measured from video varies by a few per cent with frame rate and zoom; the limits
  above already allow for it.
