# Reference: projectile collision (PoE 1)

Status: **verified** (game table and row) or **unverified** (why). Game data beats the wiki.

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A projectile (Fireball, arrows, spits) flies over water, shallow ground and low debris, and is stopped by walls, cliffs and tall objects ("projectile-blocking terrain"). Deep gaps and rivers do not stop it | wiki wording; no per-tile table found | https://www.poewiki.net/wiki/Projectile |
| F2 | A projectile that is not piercing ends on the first enemy it touches. Piercing is a separate mechanic (Pierce support, some skills); not in this slice | wiki | https://www.poewiki.net/wiki/Projectile |
| F3 | Player projectiles do not hit the player or minions/allies; monster projectiles do not hit other monsters. Projectiles from the player pass through allies | wiki / play, **unverified** in writing | https://www.poewiki.net/wiki/Projectile |
| F4 | Fireball: a projectile spell, 0.8 s cast, projectile speed about 1400 units per second (wiki lists "projectile speed"); the code uses 13 px per update and a 1100 px range, which is a project value | **unverified** (project value) | https://www.poewiki.net/wiki/Fireball |
| F5 | The tag `projectile` on a skill gem (Fireball: spell, projectile, fire) is what makes the rules above apply | verified | T:skillgems (look up `Fireball` with `lookup.py skillgems`) and `GemType.FIREBALL` |
| F6 | Which Twilight Strand tiles stop a projectile (rock, cliff) and which do not (water strips) is project data: the `~` and `#` tiles of `resources/maps/twilight_strand.map`. The real game's layers are in the room/tile files (`.tgm`), not converted | **unverified** vs the real game | project map |
| F7 | Creature vs creature blocking in PoE 1: monsters collide with each other (they crowd the player), the player can walk through nothing solid; not in this slice | wiki / play, **unverified** | https://www.poewiki.net/wiki/Monster |

## What to look for in reference pictures
- A Fireball crossing a stream or the shoreline on the beach without bursting.
- A Fireball bursting on a cliff face or a wall (the burst is at the wall, not in the air before it).
- Several monsters in a line: only the first is hit (unless piercing).
- Own-side projectiles passing the player's position without a hit.

## Search queries
- `path of exile fireball over water projectile passes gameplay`
- `path of exile projectile blocked by wall cliff terrain`
- `poe twilight strand fireball drowned shoreline`
- `path of exile projectile pierce first enemy hit wiki`
