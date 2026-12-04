# Reference: Double Strike's and Viper Strike's effects (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the wiki.
The contents of the effect files were not read when this was written (the planner did not run the data tool's file
listing): the implementer's exports (`double_strike_particles.txt`, `viper_strike_particles.txt`) are the source for
every emitter number. Because of that, no particle-count limit could be worked out in advance: AC10 asks the implementer
to compute the bound from the exported files and set the limit at 1.5 times it.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Double Strike's granted effect has no animation of its own (`Animation` null) and active skill `double_strike` | verified | T:grantedeffects r280 |
| F2 | Double Strike impact effects: `DoubleStrikeImpact1` -> `metadata/effects/spells/double_strike_02/doubleslash_01.ao`, `DoubleStrikeImpact2` -> `doubleslash_02.ao`, EffectCategory 4 | verified (rows); that 1 and 2 are the first and second strike **unverified** | T:miscanimated r2269, r2270 |
| F3 | Against a bleeding target: `DoubleStrikeImpactAgainstBleeding1` -> `bleedslash_01.ao`, `...Bleeding2` -> `bleedslash_02.ao` (same folder) | verified (rows); use **unverified** | T:miscanimated r2271, r2272 |
| F4 | `DoubleStrikeSoundEffect` -> `metadata/effects/impact_sounds/DoubleStrike_impact.ao` is a sound; not played here | verified | T:miscanimated r161 |
| F5 | Double Strike's two hits are 150 ms apart in the build; the game's gap is not in the tables | **unverified** (spec 101) | spec 101 Scope 4 |
| F6 | Viper Strike: granted effect `ViperStrike`, `Animation` null, active skill `viper_strike` | verified | T:grantedeffects r1096 |
| F7 | Viper Strike effects: `ViperStrikeEffect` -> `metadata/effects/spells/viper_strike/rig.ao` (r28); `ViperStrikeOrb` -> `metadata/effects/spells/orbs/rig_poisonstrikes.ao` (r27); `ViperStrikeEffectQuiet` -> `rig_quiet.ao` (r2615) | verified (rows); which one plays when, and whether the orb file is the strike's, **unverified** | T:miscanimated r27, r28, r2615 |
| F8 | Microtransaction and league variants (`Microtransactions/...`, `LeagueHarvest/...`, `Vaal...`) exist for both skills; not used | verified | T:miscanimated r363, r2474 to r2478, r4429 |
| F9 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F10 | Look in play, from memory: Double Strike shows a quick curved slash flash at the target on each strike (a second, mirrored one on the second hit; reddish against a bleeding target). Viper Strike shows a green poison burst or fang flash at the target and green droplets/orbs while stacks tick | **unverified** | W:Double_Strike, W:Viper_Strike pictures or videos |
| F11 | Weapons' reach: Rusted Sword and Glass Shank range 11 units (T:weapontypes r119 for the sword; the dagger row is the one spec 102 read) | verified for the sword; dagger **unverified** here | spec 101, spec 102 |

## What to look for in reference pictures
- Double Strike: one slash shape per hit, its length against the monster's body, the second slash's side or angle
  against the first, and whether it is red against a bleeding monster.
- Viper Strike: where the green appears (on the monster, on the weapon, around the player) and for how long; whether
  orbs or a mark stay on the monster while poison ticks.
- Sizes in character heights (cancels the zoom). Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile double strike gameplay duelist` / `path of exile double strike slayer slash effect`
- `path of exile viper strike gameplay shadow assassin poison`
- `poewiki Double_Strike`, `poewiki Viper_Strike` (the page picture)
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile double strike gameplay"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
