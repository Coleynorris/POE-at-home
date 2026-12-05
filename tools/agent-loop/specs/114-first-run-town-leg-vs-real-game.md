---
id: 114-first-run-town-leg-vs-real-game
title: Compare the walk from the gate to Nessa's first talk in Lioneye's Watch with a real run
todo_item: QA08 The first ten minutes as one run: from waking on the beach to talking to Nessa, compared
completes_item: yes
reference: 114-first-run-town-leg-vs-real-game.md
scenarios: first_run_town
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Second and last slice of QA08: **the town leg of the first run**, from the moment the
character arrives in Lioneye's Watch through the Strand's gate to the moment Nessa's first
talk (her "Introduction") has been read. The beach leg was done in spec 113 and is not redone.
The scripted run of this build goes on from the gate into the town with the same code paths,
shots are taken at the arrival, every 20 s of run time and at the end of Nessa's talk, and each
is put next to a frame of one real run at the same time since arriving. A real video that
shows the arrival and Nessa's talk is a different video from the beach one (`X2ePDOD67mo`
stops on the loading screen: its last frame is the end card, 600-720 s), so this slice uses a
second video and says so. The slice also closes the item: `notes.txt` gives the whole run's
time (beach + town) for both runs.

# Scope
1. **Scripted run.** A scenario `first_run_town` plays the whole first run: the beach leg
   exactly as `first_run_strand` does (same class `FirstRunStrand` code and seed 113, so the
   beach is the one already compared; do not shoot or compare the beach again), then the
   town leg:
   - arrives in Lioneye's Watch by the gate's own exit path (no teleport);
   - walks to Nessa with a held button and clicks, as a player does, and clicks her
     (`Npc` click path, `NpcTalkPanel`); reads her lines (`READ_UPDATES` as in 113) with the
     panel's own "continue" clicks until her "Introduction" talk is over, then closes the panel;
   - touches nothing else (no vendor, no stash, no Tarkleigh); this is the end of the run.
   The run clock goes on from the beach (updates since waking ÷ 60) and a second clock,
   "town time", starts at the first update after the loading screen. The run ends when Nessa's
   talk is closed, or after 120 s of town time, whichever comes first (the timeout fails AC1).
2. **Shots.** `first_run_town_arrive.png` at town time 0 (the first drawn frame after the
   load), `first_run_town_t<run seconds>.png` at every multiple of 20 s of run time that falls
   inside the town leg, and `first_run_town_talk.png` with Nessa's panel open on her text.
   `notes.txt` has one line per shot: run time, town time, player position, number of NPCs in
   view by name, the nearest NPC's distance in player heights, monsters in view (must be 0),
   life and mana, flask charges, the music file playing and the last sound effect played.
3. **Reference run.** Find **one** real PoE 1 video (any class, base game, 1080p or better,
   no cuts) that shows the arrival in Lioneye's Watch after the Twilight Strand and the first
   click on Nessa, with `python -X utf8 tools/agent-loop/video-frames.py search "<query>"`
   (queries in the reference). Town time 0 is the first frame after the loading screen where
   the character is in the town. Take frames at town time 0, 5, 10, 15, … s up to Nessa's
   talk, with `frames <id> <start> <end> [every]`. Note the video id and each frame's video
   time. A video that is cut or sped up is not usable; note why each skipped one was skipped.
   The video need not be the beach one; it is marked as a second video in `notes.txt`.
4. **What is compared, per pair.** NPCs in view by name and where they stand relative to the
   player in player heights (so the camera zoom cancels); the arrival place (the beach end,
   the ramp, the torch on the palisade); the path to Nessa (turns, how far); whether anything
   else is in view (monsters: none in the real town, none in ours); the Nessa panel's layout
   and text. Look differences (ground, light, buildings, sprites, panels) are listed and
   left to QA03 / QA06.
5. **Pace marks.** Log town time for: loading screen over, Nessa first in view, Nessa within
   click range, her panel opened, her text finished, panel closed; and the whole run's time
   at each (beach time from spec 113's "gate passed" + town time). The video's town times for
   the same marks next to them; the video's beach total is spec 113's video's 575 s
   ("gate passed" mark, X2ePDOD67mo), and the sum is written as "whole run: ours X s, video Y s".
6. **Town rules at arrival** (each logged before/after the first update in town):
   - all flask charges refilled to full (W:Town; TODO B08);
   - the quest flag `Visited-1_town` set, and `a1q1-KilledHillock` still set, with the journal
     line of `a1q1` now "talk to Tarkleigh" (T:queststates r3, TODO C06 / C07) and the tracker
     showing it;
   - the area-name banner "Lioneye's Watch" (spec 064) shown;
   - the music changes from `Act1_TwilightStrand` to `Act1_Encampment` (T:music r5, spec 070)
     with no silence over 2 s and ends cross-fading within about 2 s (S02 note).
7. **Nessa's talk.** The text shown is the table's: `NessaIntro2` for the Marauder (T:npctextaudio
   r1), word for word; the options shown in her window match the build's data for a new
   character (`resources/npc_talk.txt` rows r0 Introduction; r4 / r5 / r9 hidden until their
   flags). Her lines' audio (`Audio/Dialogue/NPC/Nessa/Ne01d.ogg`) are played if the build
   has the speech sound path (spec 071); log "voice played = true/false" and, if false, why
   (**unverified** whether the file can be unpacked; do not fake it).
8. **Cues.** Log each music change and each distinct sound effect id played in the town leg
   with its town time. The video's cues are noted from what is audible or visible, else marked
   **unverified**.
9. **Fix what differs.** A difference that is a number or a rule of this build and can be fixed
   from the game's data is fixed with the table row named in a code comment (for example the
   arrival point, a missing refill, a missing banner or cue). Art, light and effects only listed.
10. **Side-by-side images.** For each shot with a real frame,
    `first_run_town_<name>_compare.png`: ours on the left, the real frame on the right (1920×1080
    each, a 3840×1080 file), captioned with run time, town time, the video id and the video time.
    Also `first_run_town_overview.png`, a contact sheet of every pair at a quarter of the size.

# Out of scope
- The beach leg (spec 113) and everything before the gate; its shots are not repeated.
- Talking to Tarkleigh or Bestel, the quest reward window, vendors, the stash, the waypoint,
  The Coast exit.
- Look comparisons of the town (QA03), panels (QA06) and sounds/music files themselves (S02,
  S03). Listed as differences only.
- Death and resurrection: a death in the beach leg or the town ends the run and fails AC1.

# Acceptance criteria
- **AC1** The run completes: `notes.txt` ends with "first_run_town: Nessa's talk closed = true"
  at a town time under 120 s, "player died = false", "exceptions = 0", and "reached town = true"
  (the beach leg, as spec 113's AC1 line) at a run time under 900 s.
- **AC2** Shots: `first_run_town_arrive.png` and `first_run_town_talk.png` exist, and one
  `first_run_town_t<s>.png` for every multiple of 20 s of run time inside the town leg (if the
  leg is under 20 s long none is expected and `notes.txt` says so). Each has the log line of
  Scope 2 with all its fields; the logged run time of a periodic shot is within 0.1 s of the
  multiple; monsters in view = 0 on every line.
- **AC3** Pace: the marks of Scope 5 are logged in order and in seconds, for both runs where
  the video shows them (the others **unverified** and left out of the ratio). Our town time
  from "loading screen over" to "panel opened" is between 6 s and 90 s, and between 0.3 and
  3.0 times the video's value for the same stretch. The whole-run line gives both totals,
  ours between 120 s and 900 s.
- **AC4** Arrival rules: the log lines of Scope 6 show flasks refilled to full, `Visited-1_town`
  set, the `a1q1` journal text "talk to Tarkleigh" (word for word from T:queststates r3), the
  banner shown on the arrival shot, and the music change to `Act1_Encampment` with no silence
  gap longer than 2 s.
- **AC5** Nessa's talk: the logged text equals T:npctextaudio r1 `NessaIntro2` word for word;
  `first_run_town_talk.png` shows her panel with that text; the options list is logged; the voice
  line is logged as in Scope 7.
- **AC6** Compare images: every `_compare.png` and the overview exist and open, each caption names
  the run time, town time, video id and video time. At least 4 pairs are real (not
  **unverified**); a town time with no usable video frame is written as **unverified**.
- **AC7** Layout: in `notes.txt`, for the arrival shot and the shot with Nessa nearest, our NPC
  count in view and the nearest NPC's distance in player heights next to the video's; and the
  walking distance from the arrival to Nessa in px (expect about 2 300 px as the crow flies:
  the spawn (1040, 2160) and Nessa's mark (2440, 333) of `lioneyes_watch.properties`; the walk
  logged is 2 300 to 4 000 px) next to the video's estimate in player heights. Each shows
  "same" or "differs: what".
- **AC8** Differences: `notes.txt` lists at least 4 numbered differences found, each with where
  and what a player sees and "fixed", "not fixable: reason" or "left out: reason (belongs to
  QA0x)". Every "fixed" one shows in this build's logged values or in the shots.
- **AC9** Earlier scenarios still run without an exception: `first_run_strand`, `town_look_*`
  (the names the town scenarios of specs 035, 036 and 078 have in `CaptureScenarios`),
  `dying_exile`, `hillock_fight`.
- **AC10** Speed: over the town leg the average frame time stays under 16.7 ms and no frame goes
  over 50 ms, except the frames that load the town (the loading screen is excluded and said
  so). Logged as average, 95th percentile and slowest frame. The beach leg keeps spec 113's
  limits.

# Capture scenarios (add to `src/Exile/CaptureScenarios.java`)
- `first_run_town`: the whole scripted run as in Scope 1 with seed 113, the beach leg without
  shots or compare images of its own (a one-line summary only: reached town at run time X s),
  then the shots, log lines and compare images of Scope 2–10, the numbered differences, the speed
  line and the whole-run line.

# Allowed differences
- The scripted player walks straight and reads fast; the video's player stops, looks at the
  shops and reads slowly. AC3's 0.3–3.0 allows for it.
- The video's character, gear, UI scale, patch version and side bars differ; NPC positions, the
  arrival place and the walk are compared, not the player's build.
- The town's art, light, ground and buildings, the panels' look and the music and voice files'
  sound are other QA items (QA03, QA06, S02, S03); listed, not fixed here.
- An older patch's town can have a slightly different layout of tents or lamps; NPC order
  and rough distances are compared, not exact pixels.
