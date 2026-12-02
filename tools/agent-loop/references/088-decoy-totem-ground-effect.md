# Reference: the Decoy Totem's ground effect (PoE 1)

Status of each fact: **verified** (checked on this PC, source named) or **unverified**.
The game data wins over the wiki. I could not run the data tool while writing this, so the contents of
the `.pet` files are not read yet: the implementer's export (`decoy_totem_particles.txt`) is the source.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Decoy Totem skill places a totem that taunts nearby monsters; the totem's monster is T:monstervarieties r2344 `Metadata/Monsters/Totems/TauntTotem` | verified (row named in TODO F18) | T:monstervarieties r2344; W:Decoy_Totem |
| F2 | The skill's effect file is `metadata/effects/spells/warcry_new/decoytotem.ao`, with emitters `decoytotem_circ.pet` and `decoytotem_midline.pet` | file names from TODO F18 / F20 notes; whether they are exactly what the skill plays, and their contents: **unverified** until exported | TODO.md F18 |
| F3 | The totem's taunt radius in this project is `Totem.TAUNT_RADIUS` = 30 units × `Player.PIXELS_PER_UNIT` (8.7 px per unit, about 260 px); the real game's radius for the art is not in the tables | project value; scale **unverified** | `Totem.java`; TODO.md R1 |
| F4 | A pet's curves are over the particle's life (0 to 1); sizes and speeds are in world units, `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F5 | In play the totem has a faint ring or glow on the ground where it is placed and a short effect as it appears (Warcry-family effects live in `warcry_new`); exact look, size and duration | **unverified** (from play and wiki pictures only) | W:Decoy_Totem |
| F6 | `lifetime_variance` is read as a share of the lifetime (the project's reading since spec 086) | **unverified** | spec 087 reference F10 |

## What to look for in reference pictures
- The moment the totem is placed: whether a ring, a line or a flash appears on the ground, its size
  against the totem's height (measure in totem heights, which cancels the zoom), and whether it stays or
  fades in under about a second.
- Whether the ring stays while the totem stands (a lasting radius marker) or is a one-shot flash.
- The colour: warm or pale, additive on the ground. The shapes and times are the point, not exact colour.

## Search queries for gameplay screenshots
- `path of exile decoy totem placed ground effect`
- `path of exile decoy totem skill effect marauder act 1`
- `poewiki Decoy_Totem` (the skill page's pictures)
- `tools/agent-loop/video-frames.py search "path of exile decoy totem act 1"`, then `frames <id> <start>
  <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
