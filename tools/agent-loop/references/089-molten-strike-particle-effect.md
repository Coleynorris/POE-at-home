# Reference: Molten Strike's effects (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the
wiki. The contents of the `.pet` files are not read yet: the implementer's export (`moltenstrike_particles.txt`)
is the source for every emitter number.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Molten Strike is the active skill `molten_strike` (T:activeskills r453); granted effect `MoltenStrike` (T:grantedeffects r3765). It is an attack that hits in melee, then launches balls of magma from the struck enemy; each ball does area damage where it lands | verified | T:activeskills r453 (description), T:grantedeffects r3765 |
| F2 | The ball projectile is `Metadata/Projectiles/MoltenStrikeChunk`, effect file `metadata/effects/spells/molten_strike/chunks.ao`, loop animation `projectile`, projectile speed 750 | verified | T:projectiles r107 |
| F3 | The strike's melee hit effect is `MoltenStrikeMeleeImpact` = `metadata/effects/spells/molten_strike/heavy_molten_strike_hit.ao` | verified (name); that the Marauder's one-hand mace plays it: **unverified** | T:miscanimated r374 |
| F4 | The ball's landing is `MoltenStrikeProjectileImpact` = `moltenchunk_impact.ao`; `MoltenStrikeProjectileImpactScaled` = `moltenimpact.ao` (both in the `molten_strike` folder). Which one the skill plays, and when the "Scaled" one is used (taken here as a wider area), is **unverified** | files verified; use **unverified** | T:miscanimated r375, r376 |
| F5 | The ball count, the 270 degree arc, the 5 to 20 unit landing distance and the 9 unit burst radius already in the project come from the wiki, not the tables | unverified against data | W:Molten_Strike; `SkillEffects.java` comments |
| F6 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F7 | `lifetime_variance` is read as a share of the lifetime | **unverified** | spec 087 reference F10 |
| F8 | Look in play: the hit gives a bright orange-red flash with sparks at the struck enemy; the balls are glowing molten rocks with a smoky fiery trail that fly out in an arc; each landing is a fiery burst with a short-lived glow and smoke, and ember sparks. Exact shapes, sizes and times | **unverified** (from play and wiki pictures only) | W:Molten_Strike |
| F9 | The `MoltenStrikeFleshChunk` (r215) and mortar variants (r119, r129, r141, r146) are other skills' or monsters' balls: not this slice | verified | T:projectiles |

## What to look for in reference pictures
- The hit: whether a flash shows on the enemy at the moment of impact, its size against the enemy's height
  (measure in enemy heights, which cancels the zoom), how long it lasts (under about half a second?).
- The balls: a bright core with a trail behind it; how many show at once; whether they rotate; the colour
  (orange, white-yellow core, dark red edge); how high the arc goes against the character's height.
- The landing: a flat ring or splash on the ground, a column of sparks or embers, smoke; how long it stays; its
  size against the character (about the 9 unit damage radius?).
- Colour is additive and warm; shapes and times are the point, not exact colour.

## Search queries for gameplay screenshots
- `path of exile molten strike skill effect marauder`
- `path of exile molten strike gameplay act 1 mace`
- `poewiki Molten_Strike` (the skill page's pictures)
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile molten strike marauder act 1"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
