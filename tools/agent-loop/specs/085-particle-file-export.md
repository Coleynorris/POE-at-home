---
id: 085-particle-file-export
title: Export the game's particle effect files to plain text for the skill effects
todo_item: T02 Read the game's particle effect files (`.pet`, `.trl`, `.ao` / `.epk`) (user, 2026-12-01)
reference: 085-particle-file-export.md
scenarios: t02_particle_files
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Every skill effect in PoE 1 is a set of particle emitters (`.pet`), trails (`.trl`) and models, tied
together by the skill's effect file (`.ao`, or `.epk` for the newer ones). F19 and F20 will play these
in the game instead of numbers tuned by eye. This item is the first step: a script that reads those
files from the installed game and writes one plain text file per skill that the Java code can read.
No Java player is written here, and nothing changes on screen.

# Scope
1. **Script** `C:\Projects\poe-extract\scripts\export_particles.py <effect file> <out file>`, where the
   effect file is a game path (`metadata/effects/spells/groundslam/rig.ao`, a `.epk`, or a single `.pet`
   / `.trl`). It uses `poe_data_tools.exe translate` (GAME_DATA.md; it already turns `.ao`, `.pet` and
   `.trl` into JSON, see `C:\Projects\poe-extract\fireball_effect_notes.md`) into a scratch folder under
   `C:\Projects\poe-extract\out\t02`, follows every `.pet` / `.trl` / `.ao` the effect names (the
   `.ao` and `.epk` chain, to a depth that ends: log a visited-file list so a loop cannot repeat), reads the
   `.mat` files with `extract` for the texture names and tints, and dumps the textures to PNG with
   `dump-art` (as `export_effect_art.py` does).
2. **Output format** (plain text, UTF-8, one `key value` pair per line, written down in
   `tools/agent-loop/GAME_DATA.md` under a new "Particle effect files" paragraph, with a 10-line
   example). It holds, per emitter: its source file and index, texture path (and flip-book columns ×
   rows), blending, count / rate, lifetime, speed, direction / spread, gravity, size, rotation, and
   colour and alpha over life as key points `time value`; per trail the same where the file has them;
   and, from the `.ao` / `.epk`, each emitter's start time, bone or point and the animation it belongs to.
   A field the script does not understand is kept in the output by its raw name and raw value
   (`raw <name> <value>`), never dropped.
3. **Three effects exported** into the repo, one file per skill:
   `resources/poe/skills/groundslam/groundslam_particles.txt` (from
   `metadata/effects/spells/groundslam/rig.ao`, the files its `.pet` lines name such as
   `metadata/particles/groundslam.pet`, `groundslammiddle.pet`, `ground_slam_shocksmoke.pet`; also
   `ground_slam_new/groundslam_impact.ao` if the table links it: say which one the skill row uses),
   `resources/poe/skills/fireball/fireball_particles.txt` (from
   `metadata/effects/spells/fireball/fireball_new2.ao`, `explode_new2.ao`),
   `resources/poe/skills/heavystrike/heavystrike_particles.txt` (from the `.ao` / `.epk` the Heavy Strike
   row uses: find it through `metadata/effects/spells/heavy_strike_02/` — `heavy_strike_hit.ao`,
   `heavy_strike_onehand.epk`, `heavy_strike_twohand.epk` — and log which one a Marauder with a
   Driftwood Club plays; if it cannot be settled from the tables, export `heavy_strike_onehand.epk` and
   `heavy_strike_hit.ao` and say it is **unverified**). The textures they name go to
   `resources/poe/skills/<skill>/` as PNG (the Fireball's already there are not changed).
4. **Raw lines next to values.** For each emitter the script can print (`--trace`) the raw file lines the
   values came from; the scenario's notes use it (AC3).
5. **Unreadable parts are listed**, not hidden: emitters drawn on 3D meshes, `.epk` features the script
   does not read, curve types it does not know. The count of each is logged.

# Out of scope
- Playing the particles in Java (F19), the other skills (F20), rendering effect meshes with Blender.
- Changing any existing effect picture or the eye-tuned numbers in `GroundSlamArt` and the others.
- Dumping all 40,000 `.pet` files: only what the three effects name.

# Acceptance criteria
- **AC1** `notes.txt` logs, for each of the three skills, the effect file it started from, the list of
  files visited (each `.ao` / `.epk` / `.pet` / `.trl` / `.mat`) and the output file's path and line
  count. Ground Slam, Fireball and Heavy Strike each show at least 2 emitters.
- **AC2** `notes.txt` logs the number of emitters and trails per output file and, per emitter, texture,
  blending, lifetime, size at start and end, colour at start and end, start time. No emitter has an empty
  texture unless the log says it is a mesh or distortion emitter.
- **AC3** For at least 4 emitters (one from each skill, one of them `groundslam.pet`), `notes.txt` shows
  the values read next to the raw file lines they came from (the `--trace` output).
- **AC4** The Fireball output matches what `fireball_notes` and `resources/poe/skills/fireball/fireball_effect.txt`
  already hold, within rounding: the flame emitter lifetime about 0.5 s, size 23 → 73, about 43 per
  second; the flash 0.15 s, size 409 → 129; the ring 0.22 s, 21 → 555. `notes.txt` logs each pair
  (new value, old value, equal within 5 % = true/false); a difference is explained.
- **AC5** Unknown or unread fields: `notes.txt` logs the count of `raw` lines per output file and the
  count of skipped mesh emitters. None of the three files is made only of `raw` lines.
- **AC6** The textures the emitters name exist as PNG next to the output: `notes.txt` logs, per skill,
  the number of texture paths named and the number found on disk (equal).
- **AC7** GAME_DATA.md has the "Particle effect files" paragraph; `notes.txt` logs its line range and that
  the example in it parses with the script's own reader (`format example parses = true`).
- **AC8** The format is readable from Java: scenario `t02_particle_files` reads the three output files
  with a few-line text reader and logs the emitter count per file (equal to AC2). No exception.
- **AC9** Earlier scenarios still run without an exception (at least `fireball_effect`-type, `ground_slam_*`
  and `heavy_strike_*` ones that exist in `CaptureScenarios.java`); the game's pictures are not
  expected to change.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `t02_particle_files`: no world needed. Run nothing external. Read the three `*_particles.txt` files
  from `resources/poe/skills/`, count their `emitter` and `trail` blocks and their `raw` lines, log the
  AC1 to AC8 numbers that the repo side can know (file line counts, emitter counts, textures present),
  and paste the script's `--trace` output for the four emitters of AC3 (produced by running the script
  before the scenario and saved to `resources/poe/skills/particle_trace.txt`) into `notes.txt`. No
  screenshot is needed; shoot `t02_particle_files` as a plain page listing the three files and their
  emitter counts, so the reviewers have a picture of the result.

# Allowed differences
- The exact text layout of the format, as long as GAME_DATA.md documents it and the Java reader parses it.
- Emitters on 3D meshes and distortion emitters may be listed without a texture.
- Heavy Strike's `.ao` / `.epk` choice may be marked unverified if the tables do not settle it.
