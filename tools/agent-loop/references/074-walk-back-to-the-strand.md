# Reference: walking from Lioneye's Watch back to The Twilight Strand (PoE 1)

Status of each fact: **verified** (with the table and row) or **unverified**. **The game data
wins** over the wiki; note the wiki value when they differ (GAME_DATA.md, OD13).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Lioneye's Watch (`1_1_town`) is a town with a waypoint and is the parent town of The Twilight Strand (`1_1_1`). The Strand's connection list holds exactly `1_1_town`, and the town's list is read as holding the Strand and The Coast (`1_1_2`) | Strand side verified: `worldareas` r5 `Connections_WorldAreasKeys` = [`1_1_town`], `ParentTown_WorldAreasKey` = `1_1_town`; r4 `IsTown` true, `HasWaypoint` true. The town's own `Connections` printed null in the dump, so its list is **unverified** in the table (the project's `resources/areas/act1.areas` has `1_1_1,1_1_2`) | `lookup.py worldareas Id==1_1_town`, `Id==1_1_1` |
| F2 | The Strand has the area mod `MapNoPortals` (portals cannot be opened inside it). This does not stop walking back from the town | verified (mod) | `worldareas` r5 `ModsKeys` = [`MapNoPortals`] |
| F3 | Where the player arrives in the Strand when coming from the town, and whether the real game lets the player take that road at all (the older reading was "the Strand cannot be entered again from the town") | **unverified**: no table gives an arrival point; the user's playtest of this build (2026-11-29) asks for the road to exist, and the table lists the connection. The spec follows the table and the user | TODO C08 / C11 |
| F4 | Zone instances are kept: the last 5 areas, each for 10 minutes after the player leaves it, towns never reset | project decision D13 | TODO Decisions |
| F5 | Hillock's death sets the quest flag `a1q1-KilledHillock`, which opens the gate to the town | project data (`twilight_strand.properties`, `exitLock.1_1_town`); flag from `queststates` r1 | `lookup.py queststates` |
| F6 | The loading screen of the town is `LionEyesWatch.dds`, of the Strand `Act1.dds` | verified | `worldareas` `LoadingScreens` r4 / r5 |

## What to look for in reference pictures
- Gameplay frames of the Strand's end: the gate and the ground just before it, where a
  player coming back would stand.
- The town's beach exit: how it looks and whether the cursor shows the area's name.
- Wiki text on whether the Strand can be re-entered (W:The_Twilight_Strand_(Act_1),
  W:Lioneye's_Watch). The reviewers compare with the table, not only the wiki.

## Search queries for gameplay screenshots
- `path of exile lioneye's watch beach exit twilight strand`
- `path of exile go back to twilight strand from town`
- `poe 1 twilight strand gate to lioneye's watch screenshot`
- YouTube: "Path of Exile Act 1 Twilight Strand to Lioneye's Watch" (the town's arrival).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
