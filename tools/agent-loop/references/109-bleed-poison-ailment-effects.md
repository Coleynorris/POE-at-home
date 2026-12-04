# Reference: bleeding and poison looks on a monster (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the wiki.
The contents of the `.epk` files were not read when this was written (the planner only listed table rows). The
implementer's exports (`bleed_particles.txt`, `poison_particles.txt`) are the source for every emitter number, so no
particle-count limit was worked out in advance: AC9 asks for the bound from the exported files and sets the limit at 1.5
times it. The time limits (16.7 ms average, 50 ms worst frame) are absolute and are those of specs 105 to 108, which passed
with similar effects.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Bleeding's buff `bleeding` uses visual `puncture`; `bleeding_moving` uses `puncture_moving` | verified | T:buffdefinitions r140 / r141 (`BuffVisualsKey`) |
| F2 | `puncture` `EPKFiles1`: `metadata/effects/spells/rupturing_strike/epk/standing.epk` (listed twice), `mid_standing.epk`, `large_standing.epk`; `puncture_moving`: `walking.epk` (twice), `mid_walking.epk`, `large_walking.epk` | verified | T:buffvisuals r145 / r146 |
| F3 | That the first entry is the small-monster file and the later ones mid / large is the table's order and the folder names | order verified; reading as size classes **unverified** | T:buffvisuals r145 |
| F4 | Poison's buff `poison` uses visual `poison`: `EPKFiles1` = `metadata/effects/statusailments/poisoned_02.epk` (twice), `monsters/mid_monsters/poisoned_02.epk`, `monsters/large_monsters/poisoned_02.epk`; `EPKFiles2` = `NoEffect.epk` | verified | T:buffdefinitions r10; T:buffvisuals r11 |
| F5 | Ignite's `ignited` visual is `statusailments/Ignited.epk` (r2): left to a later slice; Burning Arrow's burn is spec 100's `burning_debuff.ao` | verified | T:buffvisuals r2; spec 100 |
| F6 | The rules stay as built: bleed 70 % of the hit's physical damage per second for 5 s, tripled while the monster moves (specs 031); poison 20 % per second per stack, base 2 s, stacks without limit (spec 105) | unverified wiki values, already in the code | W:Bleeding, W:Poison |
| F7 | Look in play, from memory: bleeding = dark red drops / a red mist dripping from the body, heavier while the monster walks; poison = green bubbles and drifting green smoke on the body | **unverified** | W:Bleeding, W:Poison, picture or video |
| F8 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md; spec 087 |
| F9 | Whether each file loops while the ailment lasts or is a one-shot, and which bone it attaches to | **unverified**: read in the export (`start`, `attach`, `emitter_duration`) | the exported files |

## What to look for in reference pictures
- Bleeding: the colour (deep red), where it comes from (the body, the feet), that a **walking** bleeding monster looks
  different (more) from a standing one.
- Poison: the green colour, bubbles or smoke, how many bubbles per second, whether they rise above the head.
- Size against the monster's height; whether the effect stays on the body or trails behind a walking monster.

## Search queries for gameplay screenshots
- `path of exile bleeding monster gameplay` / `path of exile poisoned monster stacks`
- `poewiki Bleeding`, `poewiki Poison`
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile viper strike poison gameplay"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
