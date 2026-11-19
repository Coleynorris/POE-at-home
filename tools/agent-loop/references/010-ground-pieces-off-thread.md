# Reference: painting ground pieces on a background thread

An engine feature with no visible PoE 1 behaviour and no game-data table. In the real game the
ground comes from tile meshes that load while you walk; the player never sees a missing tile.
The project's own ground is painted in 256 px pieces from a small terrain picture
(`src/Exile/Terrain.java`). So there is no table row to quote.

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A piece is 256×256 px, painted per pixel by `colourAt` (bilinear read of the terrain picture, texture mix, light, ambient tint). `PIECE_SIZE` 256, `MAX_PIECES` 160, `PIECES_AHEAD_PER_FRAME` 1 | verified (code) | `src/Exile/Terrain.java:26-28`, `colourAt` ~182 |
| F2 | `draw()` calls `piece()` for every visible piece; a missing one is painted on the calling thread inside `synchronized piece()`; `paintAhead` paints one piece per frame just outside the screen | verified (code) | `Terrain.java:95-122`, `156-164` |
| F3 | `prepareAround(x, y)` paints the pieces around the start during loading, from `ZoneScene` | verified (code) | `Terrain.java:142`, `ZoneScene.java:163` |
| F4 | Painting one piece on the game thread costs 8-10 ms (the TODO's measure on the dev laptop) | from the TODO, **unverified** here: the scenario re-measures it | TODO.md A03 |
| F5 | Targets: p95 frame time while walking the whole beach ≤ 4 ms and no frame over 16 ms | TODO's | TODO.md A03 |
| F6 | `ExileGame.getLastFrameMillis()` (update + draw of the previous frame) is what the existing scenarios use for frame times | verified (code) | `ExileGame.java:36`, `CaptureScenarios.java:49`, `829` |
| F7 | `Terrain.release(mapName)` drops a zone's `Terrain` (and with it the pieces) when the instance cache drops it | verified (code) | `Terrain.java:64`, spec 006 |
| F8 | The pieces and the terrain arrays are read by `isSand` and `colourAt` only; `terrain`, `sand`, `rockFace`, `rockTop`, `water` are final and never written after construction, so a worker can read them without a lock | verified (code) | `Terrain.java:38-48` |
| F9 | `ImageLoader.createCompatibleImage` and `BufferedImage.setRGB` are safe to use off the game thread (no Swing component is touched), but the finished image must be published through the synchronised map | general Java knowledge, **unverified** for this engine's `ImageLoader` | `Engine/ImageLoader.java` (read it) |
| F10 | A daemon thread does not keep the JVM alive; an executor made with a daemon `ThreadFactory` follows that | general Java knowledge | Java SE docs, `java.util.concurrent.Executors`, `Thread.setDaemon` |

## What to look for in screenshots
- `ground_walk.png`: the ground complete, no black rectangles, no visible seams at 256 px
  borders (a flat-colour piece next to a real one would show a square patch).
- `ground_walk_start.png` / `ground_walk_ready.png`: the first shows flat colour squares where
  pieces are missing (plain, not black); the second is the same view fully painted. Compare
  with `zone_start.png`: sand, rock edge and water look the same as before the change.
- There is no PoE picture to match. Do not look for gameplay screenshots.

The proof for the frame time is in `notes.txt`: average, p95 and slowest frame, the
game-thread vs worker counts, the longest placeholder run, and the pixel-equality lines.

## Search queries (not needed for gameplay; for the Java part)
- `java BufferedImage paint on background thread single thread executor daemon`
- `java game loop placeholder texture while async loading`
- `java percentile p95 from list of frame times`
