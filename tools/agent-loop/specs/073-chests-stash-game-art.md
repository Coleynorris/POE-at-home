---
id: 073-chests-stash-game-art
title: Draw the Large Chest and the town stash with the game's own models
todo_item: QA01 Chests and the stash with the game's own art
reference: 073-chests-stash-game-art.md
scenarios: chest_art_closed, chest_art_open, stash_art
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The Large Chest on The Twilight Strand and the stash in Lioneye's Watch are drawn
rectangles today (`Container.chestPicture`, a wooden box with copper bands). Replace
them with sprites rendered from the game's own meshes and textures, as was done for the
beach barrel (`Barrel1old`): closed and open for the chest, closed for the stash, from
the game's camera angle and lighting. Then compare each one with a frame of the same
object in real PoE 1 gameplay and fix what a player would notice.

# Scope
1. **Large Chest art.** Find the model of `Metadata/Chests/CopperChests/CopperChestEpic3.ao`
   (T:chests r39 `CopperChestEpic3`, "Large Chest") in the game files: the `.ao` names its
   mesh, texture and opening animation. Export it with the scripts in
   `C:\Projects\poe-extract\scripts` (`fmt_to_obj.py` or `smd_to_gltf.py` + `ast_tracks.py`,
   then `make_sprites.py` or `make_doodad_sprites.py`, as for the barrel). Two pictures: the
   first frame of the open animation (closed) and its last frame (lid open). Cut sprites go
   in `resources/poe/doodads/beach/` (or a sibling folder); the pipeline's input and
   intermediate files stay in `C:\Projects\poe-extract`.
2. **Stash art.** The town stash is the object `Metadata/MiscellaneousObjects/Stash.ot`
   (read the `.ot` and its `.ao` / mesh in the extracted files to find the model; the plan
   had "which model the town uses is unverified"). Render its closed look the same way. If its
   mesh can't be exported, say so in the summary and keep the Large Chest's new art with the
   reason; do not draw a new placeholder.
3. **Use them in `Container`.** `Container.chest(...)` and `Container.stash(...)` load the new
   sprites (with the zone's ambient tint, like the barrel). `chestPicture` and the colour
   constants used only by it are removed. Anchors, ground footprint, the hover label and the
   brighter hovered stash picture are re-fitted to the new sprites; clicking still opens the
   chest (once) and the stash window.
4. **Compare with the real game.** For each of the three looks (chest closed, chest open,
   stash), find a still frame of the same object in PoE 1 gameplay (`video-frames.py`, see
   `tools/agent-loop/GAME_DATA.md`; then the wiki pictures) and list in `notes.txt` the video id
   and time of each. Fix any difference that can be fixed: size on screen relative to the
   player, orientation (which side faces the camera), lid angle when open, lighting and
   colour, ground shadow.

# Out of scope
- Barrels (done), other chest kinds (boulders, urns), particles or light beams on chests,
  the chest-opening sound, new items inside the chest, the stash window.

# Acceptance criteria
- **AC1** `chest_art_closed.png`: the Large Chest on the beach is shown with a mesh and
  texture rendered from the game's model (wood and metal with visible detail and lighting),
  not flat-coloured rectangles. Its feet are on the ground, not floating or sunk.
- **AC2** `chest_art_open.png`: after the click the same chest shows with its lid open, a
  "Ruthless Support" label on the ground beside it, and the sprite does not jump position
  between closed and open (the base stays where it was, within 4 px).
- **AC3** `stash_art.png`: in Lioneye's Watch the stash is drawn from the game's stash model,
  at the `stash=2109,589` mark, not the Large Chest sprite and not a rectangle; with the mouse
  over it the hovered picture and the "Stash" label show.
- **AC4** Size: `notes.txt` logs, for each of the chest and the stash, the sprite height in
  pixels, the player's height in pixels in the same capture, and the model's height in metres
  from the mesh; the ratio of sprite height to model height in metres matches the barrel's
  (80 px per metre at the sprite scale, within 5 %).
- **AC5** Reference: each of the three screenshots is placed next to a frame of the same
  object from real PoE 1 gameplay (the file name or video id and time in `notes.txt`). The
  summary lists each remaining difference seen and whether it was fixed; none that a player
  would notice may be left unlisted.
- **AC6** `notes.txt` logs "placeholder drawing removed = true" (no call to the old
  `chestPicture` remains) and the source file names (mesh and texture paths in the game
  files) for the chest and the stash.
- **AC7** Behaviour is unchanged: `notes.txt` logs "chest opened twice = no second drop"
  and the stash opens its window on click, as in specs 023 and 044; the old scenarios
  (`large_chest_open`, the stash and barrel scenarios) end without an exception.
- **AC8** Speed: in the chest scene the average frame time over 300 updates stays under
  16.7 ms and no frame goes over 50 ms; loading the sprites does not add a visible hitch
  (no frame over 50 ms on the update that creates the chest).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `chest_art_closed`: new game; put the player 200 px from the Large Chest, camera on the
  chest, shoot `chest_art_closed`; log sprite size, model height, player height, sources.
- `chest_art_open`: the same start; click the chest, wait for the drop, shoot
  `chest_art_open`; log the base position before and after, and click a second time to
  log "chest opened twice = no second drop".
- `stash_art`: load Lioneye's Watch with the player next to the stash, shoot once with
  the mouse away and once with the mouse over it (`stash_art.png`, `stash_art_hover.png`);
  log sprite size and sources. Run the frame-time measure for 300 updates with the chest
  in view.

# Allowed differences
- The font of the "Large Chest" and "Stash" labels is the project's font.
- The chest has no glow, particles or sound that the real game plays on opening.
- The sprite is rendered at the project's fixed camera angle and light, not at PoE's exact
  per-zone lighting.
- If one chest's mesh cannot be exported, that item stays as it is and the summary says why;
  the item is then not counted against AC1 to AC5.
