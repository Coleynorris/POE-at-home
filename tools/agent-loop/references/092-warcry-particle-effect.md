# Reference: Enduring Cry and Intimidating Cry effects (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the
wiki. The contents of the effect files were not read when this was written: the implementer's exports
(`enduringcry_particles.txt`, `intimidatingcry_particles.txt`) are the source for every emitter number.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Enduring Cry's effect file is `Metadata/Effects/Spells/warcries/enduring_cry/enduring_cry.ao` (effect category 4) | verified | T:miscanimated r12 `EnduringCryEffect` |
| F2 | Intimidating Cry's effect file is `Metadata/Effects/Spells/warcries/intimidating_cry/intimidating_cry.ao` (effect category 4) | verified | T:miscanimated r1873 `IntimidatingCry` |
| F3 | Granted effects: `EnduringCry` T:grantedeffects r268 (active skill `enduring_cry`), cast time 800 ms; Intimidating Cry in the same table (see spec 060's reference) | verified | T:grantedeffects r268 |
| F4 | The project's cast (800 ms), radius (40 units = 348 px), taunt time (3 s) and power table come from spec 060 and are partly wiki values | radius and taunt time **unverified** | `Warcry.java`, `references/060-warcries.md` |
| F5 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F6 | `lifetime_variance` is read as a share of the lifetime | **unverified** | spec 087 reference |
| F7 | Look in play: a shout ring or shockwave spreads out from the character on the ground, with a burst of light or dust at the feet; Enduring Cry is warm (orange / yellow), Intimidating Cry is darker and redder. The project's current tints (warm and red) are a guess from this | **unverified** | W:Enduring_Cry, W:Intimidating_Cry pictures |
| F8 | Whether either file names a sibling shared effect (a common warcry ring) is not known until the export runs | **unverified** | the `visited` lines |

## What to look for in reference pictures
- The shape at the cast: a ring that grows from the feet, a flash, dust, rising particles; how big it gets in
  character heights (which cancels the zoom), and how long it stays (under about a second?).
- The colour of each cry and whether the two share a shape.
- Whether anything stays on the character after the cast (an aura or glow): listed, not played here.
- Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile enduring cry skill effect marauder`
- `path of exile intimidating cry skill effect`
- `path of exile warcry gameplay act 1 marauder`
- `poewiki Enduring_Cry`, `poewiki Intimidating_Cry` (the skill pages' pictures)
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile enduring cry marauder"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
