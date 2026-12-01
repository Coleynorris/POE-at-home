---
id: 084-decoy-totem-game-model
title: Decoy Totem uses the game's own totem model and animations
todo_item: F18 [ART] The Decoy Totem's own model from the game files (user, 2026-12-01)
reference: 084-decoy-totem-game-model.md
scenarios: f18_totem_sheets, f18_totem_life_cycle, f18_totem_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The Decoy Totem (spec 055, `Totem.java`) is drawn today with a wooden pole the project painted itself.
The game's totem is a 3D model that rises out of the ground when placed, idles, and sinks back when its
time runs out or it dies. This item replaces the painted pole with that model: find it through the
totem monster's files, render it to 8-direction sprite sheets with the Blender pipeline already used for
Hillock, the Marauder and the Sand Spitter, and play the rise, idle and sink animations in the game.
Life, time limit, taunt and placement stay exactly as they are.

# Scope
1. **Find the model and log it.** Start from T:monstervarieties r2344
   `Metadata/Monsters/Totems/TauntTotem`, `AOFiles` = `Metadata/Monsters/Totems/generic_totem/red.ao`
   (checked). Follow the `.ao` (and any `.aoc` / `.ot` it names; `metadata/monsters/totems/totembase.ot`
   and `totem.ot` are in the file list) to the mesh and rig. The file list
   (`C:\Projects\poe-extract\out\all_files.txt`) holds `art/models/effects/totems/generic_totem/red/`
   with `totem_red_effect.sm`, `rig_692cfc67.smd`, `rig.ast` and `rig.amd`: this is the likely model
   (**unverified** until the `.ao` is read). Write the chain actually found (every path, in order) and the
   animation names found in the `.ast` into `notes.txt`, and add a short "Totems" paragraph with them to
   `tools/agent-loop/GAME_DATA.md`. If `red.ao` points to something else, use that and say so.
2. **[ART] Sprite sheets.** With `smd_to_gltf.py`, `ast_tracks.py`, `make_sprites.py` and
   `render_frames.py` (GAME_DATA.md), render each animation the rig has that matters for a placed totem:
   the one that rises out of the ground (spawn / emerge / birth, whatever it is called), idle, and the
   one that sinks or dies. If the rig has no rise or sink animation, say so and make that part in code
   (see 4). Same camera and scale as the monsters (8 directions, 80 px per metre, 45° camera, 1 frame
   out of 3), texture packed. Hide duplicate mesh variants as was done for the zombie. Output in
   `resources/poe/totem/` as `totem_rise`, `totem_idle`, `totem_sink` (`.png` + `.properties`, same
   fields as `resources/poe/hillock/*.properties`). Keep the scripts' call lines in the summary. If the
   mesh needs a different body-part filter or the effect model has a glow part that renders as a flat
   slab, hide it and log it.
3. **Play them.** `Totem` draws the sheets in place of `picture` (the painted pole): rise once at the
   start of its life, idle looping, sink once for its last 0.5 s of time or after its life reaches 0 (the
   fade of spec 055 is replaced by the sink; the totem counts as dead and stops being a target at the
   moment its life reaches 0 or its time ends, as now, even while the sink plays; monsters stop attacking
   it then). The totem's facing is a fixed one (DOWN, the front view) unless the game's sheets show it
   turning: the totem does not turn to monsters. The feet sit on the totem's `feetX/feetY` as the painted
   one's did. Depth sorting, name plate "Totem", the small life bar and the click/hover area follow the
   new sprite's size.
4. **Size.** Use the model's real size by the pipeline's scale. The totem's `ModelSizeMultiplier` is 100
   (T:monstervarieties r2344) and its tags include `large_model` and `small_height` (the row says
   tall in model terms but low in height class: **unverified** what this means for its look). Measure its
   frame height and the Marauder's and log the ratio (`totem_vs_marauder_height_ratio`); compare with
   the real game's picture or video (reference F6) and note the match. No hand-set scale: if the ratio
   looks wrong against the pictures, say so in the notes and fix the render scale, not the code.
5. **Old drawing removed.** The painted pole code in `Totem.java` goes away. A debug key or scenario
   flag may keep it for the before/after screenshots only if it costs no code in the normal path;
   otherwise the "before" picture is taken from git (the previous build) and named in the summary.
6. **Memory.** Sheets are loaded once and shared by every totem; dropping a totem releases nothing it
   shares (spec 006 mechanism, if it applies to the sheet cache).

# Out of scope
- The ground effects of the skill (`decoytotem.ao`, `decoytotem_circ.pet`, `decoytotem_midline.pet`):
  item F20. The cast effect and the taunt ring are not drawn here.
- Flamewood's Avenging Flame look, the Grinning Totem (M16) and other totems.
- Changing life, time limit, placement range, taunt radius, cooldown or tooltip of spec 055.
- Coloured variants (`blue.ao`, `green.ao`): only `red.ao` is used by the Decoy Totem.
- Sound.

# Acceptance criteria
- **AC1** `f18_totem_sheets.png`: the idle sheet's eight facings in a row, with the rise and sink sheets
  on the facing DOWN below it (the frames spread out so the motion shows), no stretched or missing
  part, the feet on one ground line, on a plain background. `notes.txt` logs, for the three sheets,
  frame size, frame count, anchor (feet) and `updatesPerFrame`, and the model/animation chain of
  Scope 1 (every path), marking each path found or "not found".
- **AC2** `f18_totem_life_cycle_rise.png`, `f18_totem_life_cycle_idle.png`, `f18_totem_life_cycle_sink.png`:
  in The Twilight Strand, the Marauder beside a totem placed 250 px away: the rise at about its middle
  (the totem part-way out of the sand), standing, and the sink at about its middle, all with the name
  plate "Totem" and, in the idle shot after a Drowned hit, a small life bar. The totem looks like the
  game's model, not the old painted pole. `notes.txt` logs the update counts at which each shot was taken
  relative to the placing (rise from update 0, idle, sink start).
- **AC3** `f18_totem_life_cycle_before.png` (the old pole) next to `f18_totem_life_cycle_idle.png` (the new
  model) at the same spot and camera, as before/after, as long as Scope 5 allows it (else the summary
  says where the before picture comes from).
- **AC4** Size: `notes.txt` logs the totem's frame height, the Marauder's idle frame height and
  `totem_vs_marauder_height_ratio`, and the ratio the reference pictures show (reference F6, measured by
  the implementer from at least one real picture or video frame, the source named). The two ratios are
  within 25 % of each other, or the notes explain the gap.
- **AC5** Behaviour unchanged: `notes.txt` logs, with the same set-up as spec 055 AC5 to AC7 (four
  Drowned and one Sand Spitter), the totem's life before/after, the taunted monsters, the totem's death
  (monsters back on the player within 30 updates) and expiry at 8.0 s ±0.1 s: all as spec 055 logs.
  Hillock's `life_cycle` equivalents are not needed. The sink starts at 7.5 s ±0.1 s for an expiring
  totem and at the update its life reaches 0 for a killed one, and the totem is no longer a valid target
  from that update (`valid target during sink = false`).
- **AC6** Two totems up (spec 055 allows one at a time per player: a new one removes the old one; here the
  scenario places one, waits for the cooldown, and places the next while the old one is sinking) both draw
  correctly in one shot `f18_totem_two.png`: one rising or idle, one sinking. `notes.txt` logs "totems
  drawn = 2".
- **AC7** Speed (`f18_totem_frame_time`): with two totems up (one idle, one sinking) and 8 Drowned around
  them, the average frame time over 300 updates stays under 16.7 ms and no frame goes over 50 ms. The
  totem sheets are loaded once: the loaded sheet count before and after placing five totems is the same
  (log both).
- **AC8** Earlier scenarios (`decoy_totem_numbers`, `decoy_totem_use`, the `flamewood_*` ones that use
  the totem, `steelskin_*`, `cooldown_*`, the Sand Spitter and monster-drop ones; use the names that
  exist in `CaptureScenarios.java`) end without an exception, and the Decoy Totem's old tooltip and
  numbers logs are unchanged.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `f18_totem_sheets`: no world needed. Load the three sheets, the Marauder's idle sheet and Hillock's idle
  for scale, draw them on a plain background, shoot `f18_totem_sheets`, log AC1 and AC4.
- `f18_totem_life_cycle`: The Twilight Strand, the Marauder at level 4 or more with Decoy Totem; four
  Drowned and one Sand Spitter as in `decoy_totem_use`. Use the skill at a cursor 250 px away. Shoot the
  rise at its middle, the idle after a Drowned hit, then wait for expiry and shoot the sink at its middle;
  repeat once with the totem killed by the Drowned and log the sink start. Take the before picture
  (Scope 5). Place a second totem after the cooldown while the first sinks and shoot `f18_totem_two`.
  Log AC2, AC3, AC5, AC6.
- `f18_totem_frame_time`: AC7.

# Allowed differences
- The facing of the sheet shown (front view) and a missing rise or sink animation done as a code
  slide into the ground, if the rig has none (said in the notes).
- The model's colour, texture detail and any glow part: whatever the pipeline gives, as for Hillock.
- The timing of the rise (its length is the animation's) and of the sink inside the last 0.5 s (a longer
  animation may be sped up to 0.5 s; log the factor).
- The totem's height ratio within 25 % of the real picture's (AC4), since the camera is not the game's
  exactly (spec 079).
