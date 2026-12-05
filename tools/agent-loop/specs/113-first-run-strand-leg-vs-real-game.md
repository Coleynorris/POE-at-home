---
id: 113-first-run-strand-leg-vs-real-game
title: Compare a scripted run along The Twilight Strand with a real run, every 20 seconds
todo_item: QA08 The first ten minutes as one run: from waking on the beach to talking to Nessa, compared
completes_item: no
reference: 113-first-run-strand-leg-vs-real-game.md
scenarios: first_run_strand
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
First slice of QA08: **the beach leg of the first run**, from the character waking on The
Twilight Strand to the moment they step through the gate into Lioneye's Watch. One scripted
run of this build is played in one capture scenario, a frame is shot every 20 s of run time,
and each frame is put next to a frame of one real full run of the same beach at the same
run time. What is compared: how many monsters stand in view and how far apart, what drops,
the pace (how long the leg takes) and the cues the build plays (music and sounds). Every
difference a player would notice is listed, and each one that can be fixed is fixed.

The town leg (walking up to Nessa and talking to her, the town's music and sounds, and the
total ten-minute run time) is the **next slice** of QA08 and is not touched here.

# Scope
1. **Scripted run.** A scenario `first_run_strand` plays the beach the way a new player does,
   with the game's own code paths (no teleporting the player, no editing life or damage):
   - starts on a new Marauder with the real starting kit (no weapon, `startsWithTestingKit`
     false);
   - walks to the Dying Exile and clicks him, reads his lines (`DyingExileScene`), kills the
     Hungry Corpse that rises, picks up the Driftwood Club and the Heavy Strike gem, equips
     them (as the inventory panel's own calls do) and socket the gem;
   - walks along the beach, opens the Large Chest and picks up the Ruthless Support, and
     fights every monster that comes within 600 px of the route with left clicks on it
     (`B04` click-to-attack), drinking nothing;
   - fights Hillock, then walks through the opened gate.
   The route and the click targets are chosen by the scenario's code from the live game
   state (nearest living monster in range, then the next waypoint of the route); the run's
   random seed is fixed so the run repeats. The run ends when the player enters the town, or
   after 900 s of run time (54 000 updates), whichever comes first; the timeout is logged as
   a failure of AC1.
2. **Run clock.** Run time = updates since the character woke ÷ 60. Frames are shot at run
   times 0, 20, 40, … s up to the end (`first_run_strand_t<seconds>.png`). `notes.txt` has
   one line per shot: run time, player position, life, monsters alive in view (within the
   1920×1080 screen), the nearest monster's distance, the number of ground items and their
   labels, the music file playing, and the last sound effect played.
3. **Reference run.** Find **one** full real PoE 1 run of the beach (any melee class, base
   game, no map mods, 1080p or better, from waking to the town gate) with
   `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` (queries in the
   reference file) and take frames at the same run times 0, 20, 40, … s. Run time 0 is the
   first frame where the character can be moved. Use one video id for all frames; note it
   and each frame's time in the video. A frame at a run time the video does not reach is
   left out and said so. A video that cuts or speeds up the run is not usable; try the next
   one and note why it was skipped.
4. **Counts and spacing.** For every shot of both runs count the monsters on screen by type
   (Drowned, Sand Spitter, others) and measure the distance from the character to the nearest
   one in the character's own heights (so the camera zoom cancels). Our values come from the
   game state; the video's from the frame by eye, written as a rounded number.
5. **Pack check against the tables.** Over the leg our build must spawn what the tables say
   the Strand holds: the packs `Act1-ZombieDrownedStrand` (1–3 monsters, weight 100) and
   `Act1-SandspitterStrand` (1–3, weight 50) of `monsterpacks` for `1_1_1`, plus Hillock. Log
   the number of packs of each kind, their sizes and the length of the walk (px) so
   "monsters per 1000 px of beach" can be compared with the video's count.
6. **Drops.** Log what lay on the ground at each shot and what was picked up over the whole
   leg (item kinds and rarities), and compare it with what the video's run picked up (kinds
   only: the video's exact items are luck).
7. **Pace.** Log the run time at these marks: the Dying Exile's death, Heavy Strike picked
   up, the Large Chest opened, first Sand Spitter killed, Hillock first seen, Hillock dead,
   gate passed. Put the video's times for the same marks next to them. A scripted run does not
   dawdle or read, so it can be faster than a human's; the limit in AC4 allows for it.
8. **Cues.** Log each music change (file and run time) and each distinct sound effect id
   played with its first run time (the `SoundEffects` / `Music` calls the build already
   makes). The video's cues are noted by ear from its audio track description and the frames
   where an effect is visible (Hillock's sword pull, the gate opening, the chest opening);
   anything not checkable from the video is marked **unverified**, not guessed.
9. **Fix what differs.** Each difference that is a number of this build (pack count, pack
   spacing, drop rate, a cue that is missing or plays at the wrong moment) and can be fixed
   from the game's own data is fixed, with the table row named in a code comment. Differences
   of art, light or effects belong to other QA items and are only listed.
10. **Side-by-side images.** For each shot, `first_run_strand_t<seconds>_compare.png`: ours on
   the left, the real frame on the right (1920×1080 each, 3840×1080 file), captioned with the
   run time, the video id and the video time. Also `first_run_strand_overview.png`: a contact
   sheet of every pair at one-quarter size.

# Out of scope
- The town leg: walking to Nessa, her talk, the town's look, music and sounds, and the
  ten-minute total (next slice of QA08).
- Re-doing the look comparisons of QA01–QA07 (ground, light, sprites, HUD, effects). A
  difference of that kind is listed, not fixed.
- Magic and rare monster packs on the beach: the tables give the Strand's packs normal
  rarity at area level 1, so none are expected; log how many appear (must match the build's
  existing rule, unchanged).
- Death and resurrection. The scripted run is not allowed to die; a death ends the run and
  fails AC1.

# Acceptance criteria
- **AC1** The run completes: `notes.txt` ends the scenario with "first_run_strand: reached
  town = true" at a run time under 900 s, with "player died = false" and "exceptions = 0".
  Shots exist for every 20 s step up to the end, each named by its run time.
- **AC2** Shot log: every shot has the line of item 2 with all its fields, and the run times
  of the shots are 0, 20, 40, … exactly (a shot is taken at the first update at or after
  that time; the logged run time is within 0.1 s of the multiple).
- **AC3** Packs: `notes.txt` lists the packs the leg spawned: for `Act1-ZombieDrownedStrand`
  and `Act1-SandspitterStrand` the count of packs and each pack's size, every size inside
  1–3, and at least one pack of each kind. It also logs the beach length walked (px), the
  monsters per 1000 px, and the video's count over the same stretch (counted from its
  frames, rounded). Ours is within a factor of 2 of the video's.
- **AC4** Pace: the marks of item 7 are logged for both runs, in order and in seconds.
  Ours at "gate passed" is between 60 s and 480 s; and between 0.4 and 2.0 times the
  video's value. A mark the video does not show is **unverified** and left out of the ratio.
- **AC5** Drops: the logged pick-ups include the Driftwood Club, the Heavy Strike gem and
  the Ruthless Support gem, and at least one more item or currency from a monster or
  barrel; every dropped item is one the build's drop code (spec 049) can make at area
  level 1 (kind and rarity are in its table). The video's pick-up kinds are listed next to
  them.
- **AC6** Music and sound cues: `notes.txt` lists the music file playing at each shot (the
  Strand's track throughout the leg, no silence gap longer than 2 s other than the load) and
  the first run time of each sound effect id played. At least these cues are present at
  sensible moments: a hit sound on the first monster hit, the chest opening, Hillock's
  extract, and the gate opening ("You finally got the biggun!" line, spec 026). Each cue
  the video shows or lets us hear is marked "same" or "differs: what"; the rest
  **unverified**.
- **AC7** Compare images: every `_compare.png` and the overview exist and open; each caption
  names the run time, the video id and the video time. A run time with no usable video frame
  is written as **unverified** in `notes.txt` and is judged by AC1–AC6 only; at least 8 pairs
  must be real (not unverified).
- **AC8** Differences: `notes.txt` lists at least 5 numbered differences found (where on the
  beach, what a player would see, and "fixed" or "not fixable: reason" or "left out: reason
  (belongs to QA0x)"). Each "fixed" one shows in this build's logged values or shots.
- **AC9** Earlier scenarios still run: `zone_start`, `target_normal`, `monster_packs`,
  `attack_click`, `hillock_fight`, `death_screen`, `strand_look_start` and `dying_exile`
  (or the names of the scenarios of specs 022, 011 and 077 as they exist in
  `CaptureScenarios`) end without an exception.
- **AC10** Speed: over the whole scripted run the average frame time stays under 16.7 ms
  and no frame goes over 50 ms, except frames that load a zone (the gate's loading screen is
  excluded and said so). Counted in the same capture, logged as average, 95th percentile
  and slowest frame.

# Capture scenarios (add to `src/Exile/CaptureScenarios.java`)
- `first_run_strand`: one scripted run as in Scope item 1 on a new Marauder at The Twilight
  Strand with the real starting kit, a fixed random seed, frames every 20 s of run time up
  to the town, all `notes.txt` lines of items 2–8 and the compare images of item 10. The
  scenario adds the run clock to every logged line. At the end it writes the numbered
  differences from a table in its code (AC8) and the speed line (AC10).

# Allowed differences
- The scripted player never misplays: it is faster and straighter than a human and does not
  read the Dying Exile's text for as long as a person would (AC4's limits allow for it). It
  does not pick up every item on the ground either; log which it leaves.
- The real run's character class, gear, passive points and UI scale differ; compare monsters,
  drops, pace and cues, not the player's build.
- Monster placement on the beach is this project's own layout (overlay screenshot, D16), so
  the monsters are not at the same exact spots as in a real run; counts and spacing are
  compared, not positions.
- Colour grading, depth of field, particle effects, blood and weather in the video are not
  reproduced (QA02–QA07 cover the look).
- Footage from another patch can show a different pack count by one or two monsters; the
  factor of 2 in AC3 allows for it.
