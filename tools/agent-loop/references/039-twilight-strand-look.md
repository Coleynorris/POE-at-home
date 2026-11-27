# Reference: how The Twilight Strand looks (PoE 1)

Status per row: **verified** (game data or files on this PC) or **unverified**. Game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Twilight Strand is `1_1_1`, row 5 of `worldareas`, `AreaLevel` 1, loading picture `Act1.dds` | verified | `lookup.py worldareas Id==1_1_1` (T:worldareas r5) |
| F2 | The beach is a narrow strip of sand between the sea and cliffs/rock walls; shallow water on the shore side, wreck pieces (planks, hull parts, driftwood) washed up on the sand, small stones, weeds | verified from the game files that exist (decoration models) | `C:\Projects\poe-extract\models\doodads` (`beach_driftwood*`, `plank_doodads*`, `kyrenia_hull_damaged`, `newbeach_stones*`, `beach_weeds*`); W:The_Twilight_Strand_(Act_1) |
| F3 | Weed models available: `beach_weeds2`, `beach_weeds3`, `beach_weedbig2`, `beach_weedbig3`. Rock models: `beach_largerocks_proj_rock12`, `newbeach_stones1, 4, 5, 6, 8, 9, 10, 11, 12, 14, 15` | verified (files exist) | `C:\Projects\poe-extract\models\doodads` |
| F4 | The project's sprites: 80 px per metre, camera 45° above the ground, 6 angles per decoration (000, 060 … 300), anchor and foot data in `sprites.txt` | verified | `resources/poe/doodads/beach/sprites.txt`, TODO Decorations (D15) |
| F5 | Placements come from the game's room files (`.arm`): hand-made arrangements near the spawn (`washed_up3`), the exit (`town_entrance_exclude`) and cliffs, plus a light scatter of loose debris with the game's weights | verified | TODO "Decorations (D15)"; `place_doodads.py` |
| F6 | Cliffs in the game are the high ground edges: the top is a lit plateau, the sea-facing/viewer-facing side is a dark vertical wall, darker the higher the cliff | **unverified** in numbers (the height field sits in `.tgm` tile meshes the tool does not convert); from play | W:The_Twilight_Strand_(Act_1) pictures |
| F7 | Weeds in the game are green/yellow-green with dark shading near the root, cut out with alpha (a leaf shape), not a solid block | **unverified** (from play and pictures) | wiki pictures of the Strand |
| F8 | Collision is by the map grid (`.` floor, `#` rock, `~` water); decorations do not change it | verified (project) | D12, `ZoneMap` |

## What to look for in reference pictures
- The sand strip with the cliff wall on one side: the **top** of the cliff is a lighter flat colour,
  the **wall** under it is dark and runs along the edge; the higher the cliff, the taller the wall.
- Weeds: green leaf clumps, on the dune edge and at the cliff foot; none in the middle of open sand.
- Inner rocks and wreck: a rock or a hull piece standing on sand (it has a base on the ground and a
  shadow side), not a flat patch of grey painted into the ground.
- Colours: sand beige, rock grey-brown, weeds green; nothing pure white.
- Scale: a rock or a plank pile is about as big as the player or a Drowned; weeds reach about the player's knees.

## Search queries for gameplay screenshots
- `path of exile the twilight strand beach cliffs`
- `path of exile twilight strand wreck rocks weeds screenshot`
- `poewiki The Twilight Strand`
- `path of exile act 1 start beach driftwood cliff wall`
- `path of exile twilight strand hillock gate cliffs`
