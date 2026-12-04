# Reference: Arcane Surge's buff look on the player (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the wiki.
The contents of `arcane_surge.epk` were not read when this was written (the planner only listed table rows). The
implementer's export (`arcane_surge_particles.txt`) is the source for every emitter number, so no particle-count limit
was worked out in advance: AC9 asks for the bound from the exported file and sets the limit at 1.5 times it. The time
limits (16.7 ms average, 50 ms worst frame) are those of specs 105 to 109, which passed with similar effects.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The buff `arcane_surge` (name "Arcane Surge") uses visual `arcane_surge` | verified | T:buffdefinitions r895 (`BuffVisualsKey`) |
| F2 | `arcane_surge` `EPKFiles1` = `Metadata/Effects/Spells/monsters_effects/aura/support_gem_buff/arcane_surge/arcane_surge.epk` (one entry, no size ladder), `EPKFiles2` empty | verified | T:buffvisuals r744 |
| F3 | `arcane_surge_mana_spent` (r914) has the `invisible` visual: the counter shows nothing | verified | T:buffdefinitions r914 |
| F4 | Constant stats `[4000, 20, 30]`: duration 4000 ms, 20 % cast speed, 30 % mana regeneration | verified | T:grantedeffectstatsets r8759 `SupportArcaneSurge` |
| F5 | The folder name `monsters_effects/aura/support_gem_buff` is where the game keeps support-gem buff looks; that it is attached to the character's body rather than the ground is **unverified** (read `start` / `attach` lines in the export) | unverified | the exported file |
| F6 | Other `buffvisuals` rows with "arcane" in the id (r343, r507, r514, r1158, r1234, r1633, r1860, r2415) are microtransaction looks: ignore them | verified (rows) | T:buffvisuals |
| F7 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md; spec 087 |
| F8 | Look in play, from memory: a blue-white glow and rising sparks around the character while the buff is up | **unverified** | W:Arcane_Surge_Support picture or video |
| F9 | The icon, the numbers and the rules already exist (spec 098); only the body effect is added | verified | spec 098 |

## What to look for in reference pictures
- The colour (blue / white), whether it is a ground ring, a body glow, rising sparks or all three.
- Size against the character's height; whether it follows the character while moving.
- How it begins and fades (the game's buff effects usually ramp in and out).

## Search queries for gameplay screenshots
- `path of exile arcane surge support gameplay witch` / `path of exile arcane surge buff effect`
- `poewiki Arcane_Surge_Support`
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile arcane surge support gameplay"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
