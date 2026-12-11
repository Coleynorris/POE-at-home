# What the loop needs from you

Rewritten by the loop (2026-12-11 04:43). Nothing here stops the loop by itself: it works on what it can and
comes back to an item when its line in TODO.md changes. An empty section means nothing is waiting.

## The loop itself
- Nothing: it is running, or it stopped for a reason shown by `status.ps1`.

## Features blocked for good (the automatic retry also failed, or the spec could not be fixed)
- `128-savage-crab-sprites`: spec lint: acceptance criteria numbered twice: AC3. Fix its spec in `specs/` and run the loop with `-Retry 128-savage-crab-sprites`, or leave it.

## TODO items the planner could not start (skipped until their text in TODO.md changes)
- None.

## TODO items marked [USER] (only you can do them)
- U01 [USER] Check on screen: the Hillock fight (size on screen, speed, damage, when he pulls the sword, the boss bar)
- U02 [USER] Check on screen: level up, XP bar, points button, the tree screen (look, zoom steps, dragging, allocating, refunding)

## Open decisions in TODO.md
- How to capture layouts from the game: screenshots of the fully explored map overlay → Python script turns them into a walkable grid (propose...
- How to capture objects (chests, trees, rocks, decorations): screen-record a full run → script stitches frames into one top-down image of the...
- Alternative source for maps and objects (proposed): read the installed game's data files offline (`.arm` / `.tgt` / `.tgr` via a community e...
- Whether to use ExileApi + ExileApiMcp (`get_map_image`) to export the walkable grid: works technically, but it reads game memory, which GGG ...
- Character sprites (player classes, monsters): pre-render 3D models to 8-direction sprite sheets (Mixamo + Blender script), or free sprite se...
- Object art from the game's own models (proposed): extract a model + texture from the game files → `.obj` + PNG → Blender → render to 2D spri...
- Visual style: own 2D sprites placed where PoE's objects are, or the stitched game image itself as the map background
- Save format for character data
- OD9 Zones without a layout. Only The Twilight Strand has a map. D6/D16 need one overlay screenshot per
- OD12 The end of the act. In the real game the exit of Merveil's Lair leads to The Southern Forest
- OD13 Wiki or installed version when they differ. Examples: the Marauder's first quest gems (table:

Waived criteria and spec problems of accepted features are in `spec-issues.md`; they need no action unless you disagree.
