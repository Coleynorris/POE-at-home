# Reference: Holy Strike's effects (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the wiki.
The contents of the effect files were not read when this was written (the planner listed the folder and the table
rows only): the implementer's export (`holy_strike_particles.txt`) is the source for every emitter number. Because of
that no particle-count limit could be worked out in advance: AC9 asks the implementer to compute the bound from the
exported file and set the limit at 1.5 times it.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Holy Strike's granted effect `HolyStrike` has `Animation` `Melee` and active skill `holy_strike`; the table names no effect file for the strike | verified | T:grantedeffects r11443 |
| F2 | `HolyStrikeWeaponSubstitute` -> `metadata/effects/spells/holy_strike/holy_mace.ao`, EffectCategory 4 | verified (row); that it is the armament's weapon: **unverified** (name only) | T:miscanimated r7995 |
| F3 | `HolyStrikeRefresh` -> `metadata/effects/spells/holy_strike/holy_mace_refresh.ao` | verified (row); when it plays: **unverified** | T:miscanimated r7994 |
| F4 | The folder `metadata/effects/spells/holy_strike/` holds: `holy_mace`, `holy_mace_refresh`, `holystrike_cl_unarmed`, `holystrike_onehand`, `holystrike_twohand`, `holystrike_staff`, `holystrike_staff_off` (`.ao`) | verified | data tool `list "metadata/effects/spells/holy_strike/*"` |
| F5 | The sceptre is a one-hand weapon, so `holystrike_onehand.ao` is taken for its strike (the slot's name, as Heavy Strike's `heavy_strike_onehand.epk`) | **unverified** | GAME_DATA.md, Particle effect files |
| F6 | Sirus variants (`HolyStrikeRefreshSirius` r8054, `HolyStrikeWeaponSubstituteSirius` r8055) are microtransaction art | verified (rows) | T:miscanimated |
| F7 | The armament: the player's main-hand weapon copy, 10 s (`base_skill_effect_duration` 10000), summoned on a hit; spec 103 draws the item picture with a hand-made glow | verified (spec 103's data) | T:grantedeffectstatsets r11402; spec 103 |
| F8 | Spectral Throw has no plain row in `miscanimated` or `projectiles` (only microtransaction, Fairgraves, Zana, monster copies: T:projectiles r99 to r124, r583); it is left for a later spec | verified (lookups) | T:miscanimated, T:projectiles |
| F9 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md; spec 087 |
| F10 | Look in play, from memory: Holy Strike is a melee strike with a golden-white flash and a summoned ghostly weapon of the same type that stands near the target and attacks it; a refresh flash when it is renewed | **unverified** | W:Holy_Strike picture or video |

## What to look for in reference pictures
- The strike: one flash or slash on the target, its colour (gold or white), its size against the monster's body.
- The armament: its glow, whether it has a trail or ground mark, how it looks as it appears and fades.
- Sizes in character heights (cancels the zoom). Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile holy strike gameplay templar` / `path of exile holy strike holy armaments hierophant`
- `poewiki Holy_Strike` (the page picture)
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile holy strike gameplay"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
