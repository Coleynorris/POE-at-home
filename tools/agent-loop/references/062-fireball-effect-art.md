# Reference: the Fireball's effect art in PoE 1

Status of each fact: **verified** (game file or table row) or **unverified**. Game data wins over the wiki
(`tools/agent-loop/GAME_DATA.md`). Files were checked against the list of the installed game's files
(`C:\Projects\poe-extract\out\all_files.txt`) on 2026-11-28; none of these effect files has been unpacked yet, so
**how they unpack is unverified** and is the first thing to find out.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Fireball is the skill gem `Fireball`: `grantedeffects` `Id` Fireball, cast time 750 ms, active skill `fireball`, tags Projectile, Spell, Area, Fire, icon `Art/2DArt/SkillIcons/iconfireball.dds` (already in `resources/poe/skills/fireball.png`) | verified | T:grantedeffects r0, T:activeskills r84 (`lookup.py grantedeffects Id==Fireball`) |
| F2 | The stat set has no art; the effect is chosen by the engine from the skill's animation/effect data, not by a column of the dumped tables. Which `.ao` is used is therefore **unverified**; the candidates below are the spell effect folder named after the skill | unverified | T:grantedeffectstatsets r0 |
| F3 | Spell effect files: `Metadata/Effects/Spells/fireball/rig.ao` (the projectile's effect rig), `rig_newdistortion.ao`, `fireball_new2.ao`, `fireballexplosion_aoe.ao`, `explode_largeaoe.ao`, `explode_new2.ao`; golden (MTX) variants under `.../fireball/golden/` (ignore) | files exist; which one is the base game's look is **unverified** (try `rig.ao` for flight and `fireballexplosion_aoe.ao` / `explode_new2.ao` for the burst) | `all_files.txt` lines 1989310 to 1989318 |
| F4 | Particle files: `Metadata/Particles/fireball_new2/{center.pet, fire.trl, splode.pet, splode_circ.pet, point.pet, point_impact.pet}`, `fireball_new/{base_trail.trl, fireball_loop.pet, fireball_aoe.pet, fireball_explosion.pet, fireball_explosion_smoke.pet}`, `fireball/{fireball.pet, fireball_explosion.pet, fireball_trails.pet}` (older), and the single parts `fireballstillball.pet`, `fireball_idle_*`, `fireball_explosion_*` (`core`, `flame_core`, `spikes`, `smoke`, `satellites`) | files exist; which set the current game uses is **unverified** (`_new2` looks newest by name) | `all_files.txt` lines 1874405 to 1874416, 1890865 to 1890880 |
| F5 | `.pet` = particle emitter, `.trl` = trail; each names the material or texture it draws (`Art/Particles/*.mat` / `.dds`, e.g. `Art/Particles/fireball_smoke_idle.dds` exists). `poe_data_tools` may convert them to JSON (as it did for `.ao`/`.ddt` in `out\json`); the particle textures are DDS and convert to PNG like the UI atlas pages | exists; format and the tool's support are **unverified** (the task is to test it) | `all_files.txt` line 2169517 to 2169519; `C:\Projects\poe-extract\out\json` (holds `.ddt`/`.ao` JSON already) |
| F6 | The Fireball is a projectile: it flies in a straight line and explodes on the first monster or wall, damaging foes in a radius | verified (data), and as in the build | T:activeskills r84 `ActiveSkillTypes` (Projectile, Area), W:Fireball |
| F7 | Look in the game: a bright orange-yellow ball with a long flame tail and smoke, an explosion with a flash, a ring and rising smoke lasting well under a second. Head about half a Drowned's height (this project already uses 60 px) | from the wiki picture and play; exact times and sizes **unverified** | W:Fireball |
| F8 | Fireball's own numbers (not changed here): speed 13 px per update, range 1100 px in the build; gem level 1 mana cost and damage in `gem_levels.txt` | build values | `SkillEffects.java` constants, `resources/gem_levels.txt` |

## What to look for in reference pictures
- The head: a white-yellow core with an orange halo, slightly stretched along the flight, not a perfect circle.
- The tail: a flame or smoke streak behind the head, longer than the head, fading to transparent, aimed along the flight.
- The explosion: a bright flash, an expanding orange ring/sphere, a few sparks or spikes, smoke rising, over about half a
  second, and about the width of the area of effect (several Drowned wide).
- That the blending is additive (the fire glows brighter on dark ground, no dark outline or box around it).
- On the beach (The Twilight Strand): sand and water colours behind the fire, so the glow is judged on a dark-to-mid
  background.

## Search queries for gameplay screenshots
- `path of exile fireball skill gem screenshot`
- `path of exile fireball explosion twilight strand`
- `poewiki Fireball` (the skill page's picture)
- `path of exile act 1 witch fireball gameplay`
- YouTube: "Path of Exile Fireball Witch league start Twilight Strand" (pause on the ball in flight and on the burst).
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]` and write down the id and time of
  each frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
