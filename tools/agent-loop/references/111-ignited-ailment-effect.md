# Reference: the Ignited look on a monster (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the wiki.
The contents of `Ignited.epk` were not read when this was written (the planner only listed table rows). The implementer's
export (`ignited_particles.txt`) is the source for every emitter number, so no particle-count limit was worked out in
advance: AC9 asks for the bound from the exported file and sets the limit at 1.5 times it. The time limits (16.7 ms
average, 50 ms worst frame) are those of specs 105 to 110, which passed with similar effects.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The ailment `ignited` uses buff visual `ignited` | verified | T:buffdefinitions `Id==ignited` (`BuffVisualsKey` = BuffVisuals `ignited`) |
| F2 | `ignited` `EPKFiles1` = `Metadata/Effects/StatusAilments/Ignited.epk`, the same again, then `Metadata/Effects/StatusAilments/monsters/large_monsters/Ignited.epk` (three entries: the size ladder, in the order small / mid / large is **unverified**) | verified (names) | T:buffvisuals `Id==ignited` (`lookup.py buffvisuals Id==ignited`) |
| F3 | `ignited` `EPKFiles2` = `Metadata/Effects/Spells/supports/aurafy/fire.epk` (twice) and `.../large_fire.epk`: the skin look; not used here | verified (names) | T:buffvisuals `Id==ignited` |
| F4 | Variants `ignited_white`, `ignited_blue`, `ignited_stygian`, `ignited_corsair`, `ignited_blackflame` are microtransaction or league looks: ignore them | verified | T:buffvisuals |
| F5 | `lookup.py buffvisuals` prints `_row` null; spec 109 gives r2 for `ignited`, taken from an earlier read, to be re-checked by the implementer | unverified | spec 109 |
| F6 | The project's ignite: 90 % of the igniting hit's fire damage per second for 4 s, strongest ignite stays, no stacking (wiki 3.19, the table has only the buff's text) | unverified (rules already in the game, spec 100) | `Monster.IGNITE_SHARE_PER_SECOND`; W:Ignite |
| F7 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md; spec 087 |
| F8 | Look in play, from memory: flames licking up the monster's body with a few embers and smoke, orange-red; the monster's skin glows (that part is `EPKFiles2`, not played here) | **unverified** | W:Ignite picture or video |
| F9 | Burning Arrow's own burn (the arrow stuck in the monster) is a different effect and stays | verified | spec 100, `BurningArrowArt` BURN |

## What to look for in reference pictures
- Flames on a burning monster: colour (orange / red), height against the monster, whether the fire follows it when it walks.
- Embers or smoke rising; how the look ends (fades or stops at once) when the ignite runs out.
- Whether the monster's skin also glows (not played here; do not fail the look for it).

## Search queries for gameplay screenshots
- `path of exile ignite monster burning gameplay` / `path of exile burning arrow ignite effect`
- `poewiki Ignite`
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile ignite burning monster gameplay"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
