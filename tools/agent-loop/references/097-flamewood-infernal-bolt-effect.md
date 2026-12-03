# Reference: Flamewood Support's Infernal Bolt effect (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the
wiki. The contents of the four effect files were not read when this was written: the implementer's export
(`flamewood_particles.txt`) is the source for every emitter number.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Flamewood is the support gem `SupportFlamewood` ("Flamewood Support", letter f, strength), supports `SummonsTotem` skills; it has no animation and no `ActiveSkill` | verified | T:grantedeffects r12638 |
| F2 | Its one stat is `support_flamewood_totems_trigger_infernal_bolt_when_hit`; the bolt is the granted effect `AvengingFlame` (spec 061) | verified | T:grantedeffectstatsets r12585 |
| F3 | The bolt's effects are four rows: `InfernalBoltSurge` r7204 -> `.../totems/flamewood/surge_cast.ao`, `InfernalBoltAura` r7205 -> `fire_aura.ao`, `InfernalBoltProjectile` r7206 -> `fire_mortar.ao`, `InfernalBoltImpact` r7207 -> `fire_mortar_impact.ao` (all under `Metadata/Effects/Spells/monsters_effects/totems/Flamewood/`) | verified (paths); which plays when **unverified** | T:miscanimated r7204 to r7207 |
| F4 | Added Fire Damage has no effect of its own: `SupportAddedFireDamage` has `Animation` null, `ActiveSkill` null, no stat in its stat set, and no `miscanimated` row names it | verified | T:grantedeffects r641, T:grantedeffectstatsets r647, `lookup.py miscanimated` |
| F5 | The bolt is lobbed high and lands on the attacker's position at the moment it leaves; the build uses a 500 ms flight (not in the tables) | flight time **unverified** | spec 061 reference F5; W:Flamewood_Support |
| F6 | The bolt's area: 13 units base, +0/0/0/1/1/1 by gem level; 1 unit = 8.7 px (the project's scale) | values verified; scale **unverified** | spec 061; T:grantedeffectstatsets r12716 |
| F7 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F8 | `lifetime_variance` is read as a share of the lifetime | **unverified** | spec 087 reference |
| F9 | Look in play, from memory: a fireball arcs up and over from the totem, lands with a burst of fire and a fiery ground ring where the enemy stood; a flash at the totem when it fires | **unverified** | W:Flamewood_Support picture or video |
| F10 | The `Surge` / `Aura` / `Projectile` / `Impact` names suggest cast flash on the totem, an aura, the flying shot and the landing, in that order; whether the aura stays on the totem or marks the ground is not known | **unverified** | names only |

## What to look for in reference pictures
- The bolt's path: a high arc from the totem, or a straight lob; how long it flies; its trail.
- The landing: a fire burst standing up, a flat ring on the ground, or both; how long the ground burns.
- Its radius in character heights (which cancels the zoom), against the monsters it burns.
- A flash or glow on the totem when it fires. Whether it shows only when the totem is hit.
- Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile flamewood support totem gameplay`
- `path of exile infernal bolt totem decoy totem flamewood`
- `poewiki Flamewood_Support` (the page's picture)
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile flamewood support totem"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
