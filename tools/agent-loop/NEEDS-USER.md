# What the loop needs from you

Rewritten by the loop (2026-12-11 06:43). Nothing here stops the loop by itself: it works on what it can and
comes back to an item when its line in TODO.md changes. An empty section means nothing is waiting.

## The loop itself
- Nothing: it is running, or it stopped for a reason shown by `status.ps1`.

## Features blocked for good (the automatic retry also failed, or the spec could not be fixed)
- `128-savage-crab-sprites`: spec lint: acceptance criteria numbered twice: AC3. Fix its spec in `specs/` and run the loop with `-Retry 128-savage-crab-sprites`, or leave it.

## TODO items the planner could not start (skipped until their text in TODO.md changes)
- `QA07`: every remaining slice (Fireball next, then Steelskin, the warcry, Vitality, Decoy Totem, the supports, the other classes' start gems) is a comparison with real gameplay frames, and no video can be downloaded this night: `video-frames.py search` works, but `video-frames.py frames qbyLBt0UQzg 30 90 5` and `... 40 70 5` (a 3.30 Witch leveling video that casts Fireball) both failed in this run: yt-dlp exits with an error whose text holds a cp1252 "’" (byte 0x92), which crashes the script's own error report (`got.stderr` is None: UnicodeDecodeError in video-frames.py line 89), likely YouTube's "Sign in to confirm you’re not a bot". The two planning runs before this one hit the same with `Bkk6SQg6i-g`. The cache holds no Fireball footage and no usable frames of the other skills. Unblock: make downloads work again (update yt-dlp: `winget upgrade yt-dlp.yt-dlp`, or give it browser cookies with `--cookies-from-browser`), and let video-frames.py decode yt-dlp's stderr with `errors="replace"` so the real error shows; or put a few real screenshots of Fireball in flight and on impact in C:\Projects\poe-extract.
- `Z02-MAP`: needs Z02-CAP, the user's full-screen overlay screenshot of The Coast (not done); G14 is also still open. Unblock: the user captures the Coast overlay (Z02-CAP).
- `M02`: the only slice left is the Savage Crab (three sizes), and it is spec 128-savage-crab-sprites, blocked in state.json by the lint ("acceptance criteria numbered twice: AC3"). The Kelp, Shore, Coconut and Spider Crabs are done (specs 129, 130). Unblock: renumber spec 128's duplicate AC3 (the spec's own text, nothing else) and set it back from blocked, or let the planner write a fresh Savage Crab spec in its place.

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
