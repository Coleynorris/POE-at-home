# Reference: Prismatic Burst's effects (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the wiki.
The contents of the three effect files were not read when this was written (the planner listed the folder and the table
rows; a raw `translate` of an `.ao` ran for minutes and was stopped). The implementer's export
(`prismatic_burst_particles.txt`) is the source for every emitter number, so no particle-count limit was worked out in
advance: AC9 asks for the bound from the exported file and sets the limit at 1.5 times it. The time limits (16.7 ms
average, 50 ms worst frame) are absolute and are the ones of specs 105 and 106, which passed with similar effects.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | `PrismaticBurstFire` -> `metadata/effects/spells/elemental_burst/fire_burst.ao` | verified | T:miscanimated r7144 |
| F2 | `PrismaticBurstLightning` -> `.../elemental_burst/lightning_burst.ao` | verified | T:miscanimated r7145 |
| F3 | `PrismaticBurstCold` -> `.../elemental_burst/cold_burst.ao` | verified | T:miscanimated r7146 |
| F4 | The folder `metadata/effects/spells/elemental_burst/` holds exactly those three `.ao` files | verified | data tool `list` |
| F5 | The spell is `PrismaticBurst`, T:grantedeffects r12767, active skill `prismatic_burst`; the support is r12766 | verified | T:grantedeffects |
| F6 | The `PrismaticRain*` rows (r5629 to r5650) are another skill (Prismatic Rain / arrows); not used | verified (names) | T:miscanimated |
| F7 | Spectral Throw has no plain effect row (only microtransaction, Fairgraves, Zana and monster copies: T:projectiles r99 to r124, r583; T:miscanimated r285 to r291); `SpectralSpinningWeaponAttach` r1865 -> `spectral_spinning_weapon/rig.ao` with an `.ot`, a 3D attach: left for a later spec | verified (lookups); what r1865 looks like: **unverified** | T:miscanimated, T:projectiles |
| F8 | The files are taken per chosen element; which emitters are flat on the ground and which face the camera is in the export | format verified; content **unverified** | GAME_DATA.md, Particle effect files |
| F9 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md; spec 087 |
| F10 | Look in play, from memory: a short elemental explosion at the struck monster in the element's colour (fire orange, cold blue-white, lightning white-yellow with sparks); under a second | **unverified** | W:Prismatic_Burst picture or video |

## What to look for in reference pictures
- The burst's shape on the ground and over the body, its colour per element, its size in monster heights.
- Whether it lasts under a second and what is left behind (smoke, sparks). Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile prismatic burst support gameplay` / `path of exile prismatic burst scion`
- `poewiki Prismatic_Burst_Support`
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile prismatic burst support"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
