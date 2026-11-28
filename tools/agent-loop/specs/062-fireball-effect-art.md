---
id: 062-fireball-effect-art
title: Fireball flies and bursts with the game's own effect pictures
todo_item: F17 [ART] Skill effect art from the game
reference: 062-fireball-effect-art.md
scenarios: fireball_art_files, fireball_art_flight, fireball_art_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
F17 asks for the game's own effect pictures instead of plain shapes. It is too big for one session (four skills, and
nobody knows yet how the game's effect files unpack), so this spec is **the first slice: Fireball only**, the test
case the TODO names ("test on Fireball first and report"). When it is done, a Fireball in flight looks like PoE's
(a glowing fire ball with a flame trail) and bursts with PoE's explosion picture on impact, both made from textures
taken from the installed game's files. The way the files unpack is written down for the next slices (Ground Slam,
Heavy Strike, Molten Strike), which stay as they are.

# Scope
1. **Find and unpack the effect files** (read-only, PoE closed, GAME_DATA.md rules). Start from the files named in
   the reference (`Metadata/Effects/Spells/fireball/*.ao`, `Metadata/Particles/fireball*/*.pet|.trl`, the textures
   they name under `Art/Particles/`). Use `poe_data_tools.exe` to extract the ones needed into
   `C:\Projects\poe-extract\out` (not into the repo), and the existing dump of textures to PNG as the scripts do for the UI
   atlas. Write what worked in a short note `C:\Projects\poe-extract\fireball_effect_notes.md` (outside the repo):
   which file names the projectile effect, which names the explosion, which textures each particle uses, how the
   tool unpacked them, what did not unpack. This note is the answer to the TODO's "report".
2. **A script** `C:\Projects\poe-extract\scripts\export_effect_art.py` (outside the repo, prints its usage when run
   without arguments) that turns the chosen textures into the PNG files below. It may crop, tint nothing, and join
   frames of a flip-book texture into one strip. It does not need Blender.
3. **The art in the repo** under `resources/poe/skills/fireball/` (D10): at least (a) one picture for the ball's head
   (a soft bright flame sprite, or a frame strip of one), (b) one for the flame trail or tail (a streak or a strip),
   (c) one for the explosion: a flip-book strip of 6 or more frames, or, if the explosion in the files is only
   particles of simple textures (a core glow, spikes, smoke), one picture per layer with the layers' sizes and
   fade times written in a small text file `resources/poe/skills/fireball/fireball_effect.txt`, each line naming
   the game texture it came from. Every picture has a transparent or additive-black background that blends cleanly
   (no black squares over the ground).
4. **Draw it.** `SkillEffects` draws the player's Fireball projectile with the head and trail pictures (head at the
   projectile's position at `FLIGHT_HEIGHT`, trail behind it along the flight line, the pictures turned to the flight
   direction), additively blended or with the picture's own alpha, so it glows on the dark beach. When the Fireball
   hits a monster, a wall, or ends, the explosion plays once at that point, lasting about 0.4 to 0.6 s (the real time
   is **unverified**; say what you used), sized to roughly the Fireball's area of effect already in the build (log
   the pixel size). Fireball's numbers, speed, range, collision, damage and area do not change. A Fireball fired by a
   Totem or another skill that makes the same projectile looks the same. Monster projectiles (Sand Spitter) and the
   other skills keep their present looks.
5. **Fallback, and a report.** If one of the three pictures cannot be made from the files (for example the particle
   system's textures cannot be found or unpack to garbage), keep the placeholder shape for that part, still ship the
   ones that worked, and say in the summary and in `fireball_art_files` which part is missing and why. Do not fake
   the game's art with pictures drawn by hand and call them the game's: a hand-drawn part is allowed only as the
   named fallback and is listed as such.
6. **Test hooks.** Which art the last Fireball used (the file names, or "placeholder"), whether the explosion is playing,
   its frame or layer count and drawn size in pixels, the number of effect pictures loaded.

# Out of scope
- Ground Slam, Heavy Strike, Molten Strike and every other skill's art (next slices of F17: do not start them);
  monster projectiles; buff, aura and warcry effects; the totem and Flamewood's bolt.
- Particle systems: the game spawns hundreds of small particles with curves; do **not** rebuild that. A few layers
  drawn from the textures are enough.
- Sound (S03), light cast on the ground by the ball, screen shake, the ignite look on burning monsters.
- Rendering the 3D effect meshes with Blender (use textures only; if the projectile is only a mesh, take the fallback).
- Changing damage, area, speed, cast time or mana cost of Fireball.

# Acceptance criteria
- **AC1** `fireball_art_files` logs: the number of PNG files under `resources/poe/skills/fireball/`, the size of
  each, and for each the game file it came from (path in the game's files) and the part (head / trail / explosion). At
  least the head and the explosion come from game textures; the notes file exists and the summary says where.
  `notes.txt` also logs "all art loaded = true" and the count of effect pictures held by the game.
- **AC2** `fireball_art_flight` (`fireball_flight.png`): a Fireball in flight, about 250 px from the player, towards a
  Drowned about 600 px away: the ball's head and trail are the game's pictures, clearly more than a plain two-circle
  glow (visible flame shape or streak), turned along the flight direction, with no black or white rectangle around
  them, and drawn at roughly half a Drowned's height (the existing 60 px head size, within 30 %). `notes.txt` logs
  "art = <file names>", the position, the angle and the drawn size.
- **AC3** `fireball_art_flight` (`fireball_impact_a.png`, `fireball_impact_b.png`): two shots of the explosion on the
  Drowned, the first about 80 ms after the hit and the second about 250 ms after: the explosion is the game's picture,
  centred on the hit point, different in the two shots (it grows or fades), and it is gone 1 s after the hit
  (`notes.txt`: "explosion playing at +1000 ms = false"). The log has its drawn size (within 30 % of the Fireball's
  area-of-effect diameter in pixels, the number is logged) and its duration.
- **AC4** `fireball_art_flight` also logs that the gameplay did not change: the Drowned's life lost (the same as the
  value a Fireball of the same gem level did before this item, logged by the earlier fireball scenarios: say which
  and give both), the projectile speed 13 px per update and range 1100 px, "stopped by terrain" still logged for a
  Fireball fired into a cliff with the explosion at the cliff, and no hit on the player when fired through the
  player's own position.
- **AC5** Placeholder look elsewhere: a Sand Spitter's spit and a Molten Strike magma ball are drawn as before
  (log "other projectiles use placeholder art = true" and take no new screenshot).
- **AC6** Speed: `fireball_art_frame_time` fires 20 Fireballs (one per 15 updates) at ten Drowned for 300 updates: the
  average frame time stays under 16.7 ms and no frame is over 50 ms; the slowest frame is logged. The pictures are
  loaded once and scaled and rotated through the engine's cached transforms or small precomputed sets, not
  re-created each frame (log the number of loaded effect pictures: it does not grow during the run).
- **AC7** Earlier scenarios that fire Fireball (those the existing `CaptureScenarios` entries around its Fireball
  uses, such as the link-rule and `gem_xp` ones) still end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `fireball_art_files`: no zone needed beyond a new game. Load the art as the game does, log AC1, stop. No picture.
- `fireball_art_flight`: wait for the zone; give the player a level 1 Fireball in the active slot (testing kit
  as in the earlier Fireball scenarios), one idle Drowned 600 px away in view; fire; shoot `fireball_flight` when the
  ball is about 250 px from the player, log AC2, shoot `fireball_impact_a` and `fireball_impact_b` after the hit (80 ms
  and 250 ms), keep running to +1000 ms and log; then the cliff and the self-hit cases of AC4; log AC5; stop.
- `fireball_art_frame_time`: AC6; log average and slowest frame; stop.

# Allowed differences
- The game builds the Fireball from a 3D mesh and hundreds of particles; here a head picture, a trail picture and a
  short explosion built from the game's textures are enough. Colours, glow strength and exact trail length can
  differ from the pictures as long as it reads as the same fire ball in side-by-side screenshots.
- The explosion duration and size (the tables give neither): about 0.4 to 0.6 s and about the area of effect, logged.
- The head and trail may be drawn in screen space (not perspective-corrected) like the other effects.
- A part that cannot be made from the files may keep the placeholder (scope 5), if reported.
