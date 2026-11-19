---
id: 010-ground-pieces-off-thread
title: New ground pieces are painted on a background thread, so walking does not hitch
todo_item: A03 Paint new ground pieces off the game thread
reference: 010-ground-pieces-off-thread.md
scenarios: ground_walk
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Today `Terrain.piece()` paints a missing 256 px ground piece on the game thread, which costs
8-10 ms for one piece (TODO A03). Walking along the beach then shows a hitch each time the
camera needs a new piece. Move that painting to a background thread. A piece that is wanted
but not ready yet is drawn as the terrain picture's flat colour (no black hole, no wait),
and the real piece replaces it as soon as it is ready. Nothing else about the ground changes:
the ready pieces look the same, pixel for pixel, as the ones painted today.

This is an engine feature. No PoE 1 behaviour is involved (see the reference).

# Scope
1. **Background painting** in `src/Exile/Terrain.java`. `piece(column, row)` called from
   `draw()` never paints. It returns the stored piece if there is one; otherwise it queues
   the piece once (no duplicate jobs for the same piece) and returns a **placeholder**.
   One daemon worker thread (single-thread executor, named e.g. `terrain-painter`) paints
   the queued pieces with the existing `paint()` code, and stores them in the same
   `MAX_PIECES` least-recently-used map. Access to the map stays thread safe.
2. **Placeholder.** A 256 px opaque image of one flat colour: the average colour of the
   terrain picture's pixels that cover that piece, or, simpler, of the whole zone's terrain
   picture run through the same `colourAt` formula at the piece's centre. It must be cheap
   (well under 1 ms) and is built on the game thread or at load, never by the full paint.
   The placeholder is never stored in the piece map, so it cannot hide a finished piece.
3. **Pieces ahead.** `paintAhead` (one piece per frame outside the screen) now only queues
   the pieces just outside the screen, in the order it uses today, so that most pieces are
   ready before they are needed. Queued pieces that leave the wanted area before the worker
   starts them may be dropped, but a piece the current frame draws is never dropped.
4. **`prepareAround`** (called while the zone loads, behind the loading screen) keeps
   painting synchronously: it paints the pieces itself and returns when they are all stored,
   so the first frames of a zone have no placeholder.
5. **Stop with the zone.** `Terrain.release(mapName)` (zone cache drop) also stops the
   worker's pending jobs for that terrain so no thread keeps painting a dropped zone. The
   worker is a daemon thread; closing the game must not hang on it.
6. **Instrumentation for the scenario.** Add small package-private counters the scenario
   can read: pieces painted on the worker, pieces painted on the calling (game) thread,
   placeholder pieces drawn since the last reset, and the length of the queue.
7. **Frame-time numbers.** The game already measures `game.getLastFrameMillis()` (update +
   draw of the previous frame, see `zone_start` and `minimap_explored`). The new scenario
   needs a p95 and a maximum from the list of those values: add a small helper next to the
   existing frame-time notes rather than a new timing system.

# Out of scope
- Changing how the ground looks, the textures, the light, or the 256 px piece size.
- Painting with several threads, the GPU, or caching pieces to disk.
- Making `isSand` or the path finder asynchronous (they read the terrain picture, not pieces).
- Other per-frame costs (monsters, minimap, HUD).
- Any other `Terrain` behaviour: `LOADED`, `release`, `loadedCount`.

# Acceptance criteria
- **AC1** `ground_walk.png`, taken while the player is walking along the beach (the walk
  of AC3, in the middle of it): the ground is complete, with sand, rock and water as in
  `zone_start.png`, and **no black or empty hole** anywhere in the 1920×1080 picture. A flat
  colour piece is allowed only if it is a plain colour near its surroundings, not black
  (see Allowed differences).
- **AC2** Pixel equality: for three pieces (one sand, one with rock, one with water) the
  scenario waits until the background worker has stored them, paints the same piece again
  with the synchronous `paint()` path, and logs "piece c,r identical = true" for each (all
  256×256 pixels equal).
- **AC3** `notes.txt` from the walking scenario logs: the number of frames, the average frame
  time, the **p95** frame time and the **slowest** frame, over a walk that crosses the whole
  beach (start to Hillock's gate, at the normal speed, with the terrain cache emptied
  at the start so every piece has to be painted once). Targets: **p95 ≤ 4 ms and no frame
  over 16 ms**. If the machine cannot reach the p95 target because of things other than the
  ground (monsters, minimap), the scenario removes the monsters first, as `minimap_explored`
  does, and logs a second line with the same numbers measured with the old synchronous
  painting switched on (a static test switch, off by default), so the two can be compared.
- **AC4** `notes.txt` logs "pieces painted on the game thread during the walk = 0" (the
  synchronous `prepareAround` before the walk is not counted) and "pieces painted on the
  worker = N" with N at least 20 (the whole beach is more than that).
- **AC5** `notes.txt` logs the number of placeholder pieces that were **drawn** during the
  walk, and the number of those drawn in the last 30 frames of the walk. The first may be
  more than 0 (the walk is faster than the worker for a moment); a log line states how many
  frames in a row the longest run of placeholders lasted, and it is under 60 frames
  (1 second at 60 updates per second). If it is not, `PIECES_AHEAD_PER_FRAME` is raised until
  it is, and the final value is logged.
- **AC6** A second shot `ground_walk_start.png`, taken at the first frame after the terrain
  cache is emptied and the camera is moved 600 px west of the player, shows the flat colour
  placeholder where pieces are missing and logs how many, and a third `ground_walk_ready.png`
  shot 2 seconds later shows the same view with real pieces (the log says "placeholders
  left = 0"). Comparing the two shows the ground filling in, not a black screen.
- **AC7** The cache still holds: with `MAX_PIECES` 160, after the walk `notes.txt` logs the
  number of stored pieces (≤ 160), and walking back to the start does not leave a black
  frame (log "black pixels in the last shot = 0": count pixels equal to pure black in
  `ground_walk.png`'s sand and water areas; the scenario may sample a 20×20 grid of screen points
  instead of every pixel).
- **AC8** `Terrain.release` for a zone stops the worker's pending jobs: a log line "queue
  after release = 0" and "painted after release = 0" for 500 ms after the release.
- **AC9** The old scenarios (`zone_start`, `free_zone_resources`, `minimap_explored`,
  `life_bars`, `safe_changes`) still run without a new exception, and their screenshots look
  the same as before; the average frame time of `zone_start` is not worse by more than 1 ms.
- **AC10** The game still closes on its own at the end of a scenario (no live non-daemon
  thread): the scenario run ends within its usual time.

# Capture scenarios (add to `src/Exile/CaptureScenarios.java`)
- `ground_walk`: wait for the zone; remove the non-unique monsters; empty the terrain's piece
  map (a package-private `Terrain.clearPieces()` helper, also usable for the cache test) and
  reset the counters; walk to Hillock's gate along the path the `minimap_explored` scenario
  uses (`wayToExit` / `followWay`), recording `getLastFrameMillis()` for every update after
  the first 5. About half way, request `ground_walk`. At the end log AC3, AC4, AC5, AC7.
  Then: for AC2 pick three pieces by position, wait for them, and compare to a synchronous
  paint. For AC6 move the camera 600 px away from the stored pieces, empty the map, request
  `ground_walk_start` on the next frame, log the placeholder count, wait 2 s, request
  `ground_walk_ready`, log "placeholders left". For AC8 call `release` for the zone and log
  the queue and the painted count 500 ms later (use a throw-away `Terrain` for this, not the
  one the zone uses). Stop.

# Allowed differences
- A placeholder piece is the terrain picture's flat colour; it may look flatter than the real
  piece for a few frames while the worker catches up.
- The exact numbers of AC3 depend on the machine; the targets are the TODO's, and the
  scenario logs both the measured values and "p95 within 4 ms = true/false". If the machine
  is slower, report the old synchronous value from the same run so the improvement is clear.
- The order in which the worker paints queued pieces may differ from the old code.
