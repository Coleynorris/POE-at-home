---
id: 077-strand-look-vs-real-game
title: Match The Twilight Strand's ground, water, cliffs, decorations, light and zoom to the real game
todo_item: QA02 The Twilight Strand: ground, water, cliffs, decorations, darkness and light, camera zoom
reference: 077-strand-look-vs-real-game.md
scenarios: strand_look_start, strand_look_exile, strand_look_chest, strand_look_hillock, strand_look_exit
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Capture The Twilight Strand at five fixed spots, put each shot next to a still frame of
the same spot in real PoE 1 gameplay, list every difference a player would notice, and
fix each one that can be fixed. The areas to judge are the ground, the water and shore,
the cliffs, the decorations (rocks, wreck pieces, weeds, barrels), the darkness and light
of the beach, and the camera zoom (how much of the beach fits on a 1920×1080 screen
and how big the player is on it).

# Scope
1. **Five spots, one scenario each.** The spots, along the beach, are: the start (where
   the character wakes), the Dying Exile, the Large Chest, Hillock's ground, and the
   town gate (exit). Each scenario puts the player at the spot, the camera centred as in
   normal play, no panels open, the mouse away from any object, and shoots.
2. **Reference frames.** For each spot, find a frame of the same place in PoE 1 gameplay
   with `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` then
   `frames <id> <start> <end> [every]` (queries in the reference file). Use full-screen,
   1080p-or-better, unmodified-UI footage of the base game (no map-overlay mods, no
   other league's content). If no frame of a spot can be found, say which one and why in
   `notes.txt`; the spot is then judged from the wiki pictures (`web-cache.py`) and
   marked **unverified**.
3. **Difference list.** In `notes.txt`, for each spot, write the video id and time of the
   frame used and a numbered list of differences in these six areas: ground colour and
   texture, water and shoreline (colour, transparency, foam, wet sand), cliffs (height,
   top and side shading, texture), decorations (kind, density, size, colour), light and
   darkness (overall brightness, tint, how the player's surroundings differ from the
   far edges), camera zoom (player height in pixels, tiles/objects visible across the
   screen width). Each difference is marked "fixed" or "not fixable: <reason>".
4. **Fixes.** Fix the differences that can be fixed in the files that own them:
   `resources/maps/twilight_strand.properties` (`ambient`, `groundSet`, `objectSet`,
   `terrainScaleX/Y`), the ground/terrain painter, the cliff shading, the doodad sprite
   scripts in `C:\Projects\poe-extract\scripts` (`make_doodad_sprites.py`) and the
   `.objects` placement, and the camera scale. Game files first: ground and water
   textures and doodad models come from the game's own art, not from drawn shapes
   (`export_doodads.py` / `make_doodad_sprites.py`, as for `barrel1old`). A drawn
   placeholder that stands in for a game texture or model is itself a difference.
5. **Camera zoom.** Measure the player's on-screen height in the real frames (feet to top
   of head, in pixels at 1920×1080, scaled if the video is another size) and in our
   shots, and set our zoom so the two agree within 10 %. If the zoom is changed, the
   sprites' pixel density, the HUD and the click-to-move maths must stay correct
   (clicks still land where the cursor is).

# Out of scope
- Monsters, the HUD, panels, items and skill effects (QA04–QA07), the town (QA03).
- New decorations that do not appear in the real zone; adding the zone's other layouts
  (the real game picks one of three beach graphs; we keep our single layout, D3/D6).
- Music, sound, and the exact per-pixel shape of the beach.

# Acceptance criteria
- **AC1** `strand_look_start.png`, `strand_look_exile.png`, `strand_look_chest.png`,
  `strand_look_hillock.png` and `strand_look_exit.png` exist, each taken at its spot with
  no panel open, and `notes.txt` names for each the real-game video id and time (or states
  that none was found and the spot is marked unverified).
- **AC2** `notes.txt` has, per spot, a numbered list of differences covering the six areas
  (ground, water, cliffs, decorations, light, zoom), each marked fixed or not fixable with
  a reason. At least 5 spots × the six areas = 30 lines (an area with no difference says
  "no difference seen").
- **AC3** Ground and water: after the fixes, the ground in every shot is painted from the
  game's own beach textures (no flat-colour fill, no visible tile repetition grid at normal
  view), and the shore line shows the wet-sand/foam look the real frame shows. `notes.txt`
  names the texture files used.
- **AC4** Cliffs and decorations: cliffs show a lit top and a darker side, and every
  decoration kind that appears in the real frames of that spot (rocks, wreck timbers,
  weeds, barrels, driftwood) also appears in ours at a similar density (count per screen
  within a factor of 2, logged), drawn from the game's models.
- **AC5** Light: `notes.txt` logs the average colour (R, G, B, 0–255) of the whole frame and
  of a 200×200 square around the player for each of our five shots and for each reference
  frame. Each channel of the whole-frame average is within 15 of the reference's, or the
  note says why not (e.g. the video's own colour grading).
- **AC6** Zoom: `notes.txt` logs the player's height in pixels in our shot and in the
  reference frame; they agree within 10 %. It also logs the world width in pixels visible
  across the 1920 px screen in ours and in the reference (estimated from a known object).
  A click on the ground still moves the player to the clicked point: the scenario logs the
  click position and the distance from the player's feet to it after arrival (≤ 12 px).
- **AC7** Each of the five shots is placed next to its reference frame in a side-by-side
  PNG saved with the capture (`strand_look_<spot>_compare.png`), the reference on the
  right, both at 1920×1080 or both scaled to the same size.
- **AC8** Earlier scenarios still run: `zone_start`, `ground_walk`, `large_chest_open`,
  `barrel_break`, `exile_no_weapon`, `zone_exit_gate` and `strand_town_round_trip` end
  without an exception.
- **AC9** Speed: in a 300-update walk along the beach, the average frame time stays under
  16.7 ms and no frame goes over 50 ms (the ground pieces are still painted off the game
  thread, A03).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `strand_look_start`: new game on The Twilight Strand, player at the spawn, camera on the
  player; wait for the ground pieces to finish painting (no unpainted piece), shoot; log
  the player's height in pixels, the frame's average colours, the number of each
  decoration kind on screen, and the texture files used.
- `strand_look_exile`: same, with the player 150 px from the Dying Exile (his place from
  `twilight_strand.properties`); shoot and log the same values.
- `strand_look_chest`: same, with the player 250 px from the Large Chest, chest in view.
- `strand_look_hillock`: same, with the player 700 px before Hillock's place (`bossX`,
  `bossY`), Hillock in view and idle (he must not move or attack during the shot).
- `strand_look_exit`: same, with the player 300 px from the gate, the gate in view, Hillock
  already dead so the gate is open.
- Each of the five also writes the compare PNG if a reference frame file is given by
  the `EXILE_REFERENCE_DIR` setting (a folder holding `<spot>.png`); without it, it logs
  "reference missing" and only the single shot is written.
- `strand_look_click`: after the start shot, click a ground point 400 px away, wait for
  arrival, log the click point and the arrival distance. Then walk 300 updates along the
  beach and log average, p95 and slowest frame times.

# Allowed differences
- Our single beach layout differs from the video's layout (the real game rotates among
  three graphs); only the look of the same kind of place is compared, not its shape.
- Monsters, the HUD, effects, name plates and ground labels in a video frame are ignored,
  and the shot has none of the HUD that the video has beyond what the project already
  draws.
- Video compression, the player's gear or class, and a video's own colour grading may move
  colours by a few points (the AC5 limit allows 15).
- The font is the project's font; the sprites are rendered at the project's fixed camera
  angle.
- A difference may be left unfixed if it needs something not available (a model that
  can't be exported, a texture that can't be unpacked); it is then written as "not
  fixable" with the reason, never faked.

## Retry notes (user, 2026-12-01): read before anything else
Why it was blocked (attempt 3): claude-data passed. The other two failed on two things only:
1. **AC8 unproven (claude-code).** The run folder had no logs for `zone_start`, `zone_exit_gate` and
   `strand_town_round_trip`, the `regress_walk2` run was missing, and `ground_walk` was killed by capture.ps1's
   default 90 s limit, so it has no completion line. Fix: run every AC8 scenario again on the final build,
   `ground_walk` with a longer limit (`capture.ps1 ... -TimeoutSec 240`), and copy each scenario's log or its
   completion line into this attempt's `screenshots/notes.txt` under an "AC8" heading. Nothing that is only in
   scratch counts.
2. **The Hillock spot (claude-look).** In `strand_look_hillock_compare.png` no palisade is visible (notes count
   palisade=3 "on screen" but they sit at the screen edge or behind the cliff), and the cliff is a dark navy wall
   with a barely lighter top. Fix: place the palisade where the real frame has it, beside the boss ground and in
   view in that shot (log its screen box), with its torches' orange light; and give the cliff a clearly brighter,
   textured top lip over a darker face. Don't change the AC4 counts that now pass at every spot.
Real pictures to compare with, besides the video frames already used: `C:\Projects\poe-extract\doorway_twilightstrand_to_town.png`
(the Strand's palisade, ramp and torches at the town exit; real PoE 1, 2560x1440) and
`C:\Projects\poe-extract\lioneyes_watch.png`. Reviewers: these are real PoE 1 pictures; open them with Read.
