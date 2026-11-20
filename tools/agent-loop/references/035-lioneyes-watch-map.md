# Reference: Lioneye's Watch, the Act 1 town (PoE 1)

Status per row: **verified** (game data on this PC, or the user's screenshot) or **unverified**. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Lioneye's Watch is `1_1_town`, row 4 of `worldareas`: `IsTown` true, `HasWaypoint` true, `Act` 1, `AreaLevel` 13, loading picture `LionEyesWatch.dds`, no area mods | verified | `lookup.py worldareas Id==1_1_town` (T:worldareas r4) |
| F2 | It connects to The Twilight Strand (`1_1_1`) and The Coast (`1_1_2`). The `Connections` column of r4 prints empty in the dump; the links come from the topology and the project's area file | verified (project file) | `resources/areas/act1.areas`; R4 of TODO.md |
| F3 | Town music: `Act1_Encampment`, file `Audio/Music/Act1_Encampment/Act1_Encampment.ogg`, name "Lioneye's Watch (A1)", categories Act1 and Town | verified | `lookup.py music Id=Encampment` (T:music r5) |
| F4 | The NPCs of this item's marks: Tarkleigh r0, Nessa r1, Bestel r2 (T:npcs, `Metadata/NPC/Act1/...`). The Doorman r3 and Captain Fairgraves r4 are other rows, not placed here | verified | `lookup.py npcs Id=Act1` |
| F5 | The layout source is the overlay screenshot, 2560x1440: the town is a long island running from lower left to upper right; the light outline is the walkable area the game drew. Labels in the 2000-wide view (multiply by 1.28): "Nessa" about (1058, 353), "Bestel" (1088, 367), "Tarkleigh" (1159, 385); the waypoint symbol near (1065, 485); orange marks near (1120, 363) and (998, 547). What each orange mark means is **unverified** (read from the picture, no legend) | picture verified, reading of the marks **unverified** | `C:\Projects\poe-extract\captures\1_1_town\overlay_1.png`; a second picture of the town: `C:\Projects\poe-extract\lioneyes_watch.png` |
| F6 | Skills cannot be used in town and there are no monsters | **unverified** in writing (from play) | W:Lioneye's_Watch, W:Town |
| F7 | Entering a town refills all flasks (also in TODO B08). Full life and mana on entry is the project's rule, **unverified** in the game | flasks verified from the wiki, life/mana **unverified** | W:Town, W:Flask |
| F8 | Towns never reset in the project's instance cache | verified (project) | TODO D13, `InstanceCache` |
| F9 | Arriving from The Twilight Strand sets the flag `Visited-1_town`, which "Enemy at the Gate" uses ("Enter town for your reward", then Tarkleigh) | verified | T:queststates r2-3; `QuestFlags` |
| F10 | From play: the player arrives at the beach end after the Strand's gate and walks up into the camp; the stash chest, the waypoint, Nessa and Bestel are on the plateau, Tarkleigh on raised ground near the gate to The Coast. Positions of stash and waypoint are not in the tables | **unverified** | W:Lioneye's_Watch |

## What to look for in reference pictures
- The silhouette of the camp on the overlay: long, diagonal, rocky edge, water all round. The map must look
  like that, not like a rectangle.
- The arrival: a sandy start at one end, a path going up into the camp.
- Open ground around the NPCs: Nessa and Bestel close together, Tarkleigh a little apart.
- No monsters and no life bars; clicking with a skill does nothing.
- The waypoint: a glowing stone ring on the ground.

## Search queries for gameplay screenshots
- `path of exile lioneye's watch town overview`
- `path of exile lioneye's watch map layout waypoint stash nessa bestel tarkleigh`
- `poewiki Lioneye's Watch`
- `path of exile act 1 town overlay map lioneye's watch`
