---
id: 075-zone-exits-in-world
title: Draw the zone exits in the world
todo_item: C10 [ART] Zone exits drawn in the world (playtest bug, user 2026-11-29)
reference: 075-zone-exits-in-world.md
scenarios: exit_art_strand_closed, exit_art_strand_open, exit_art_town
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
In the real game every area transition is an object standing in the world, so the player
sees where to go without hovering. Today an exit in this build is a set of invisible `E`
tiles (a label on hover, a diamond on the overlay map: spec 026), so a player has to hunt for
it. After this feature three exits are drawn on the ground: the gate at the end of The
Twilight Strand (closed while Hillock lives, open after), and in Lioneye's Watch the beach
exit and the path up to The Coast. The art comes from the game's own files.

# Scope
1. **Find the art.** In the extracted files (`C:\Projects\poe-extract\out\all_files.txt`, the
   `out\json\metadata\terrain\...` and `out\art\...` folders) find the transition object of
   each of the three exits (reference F2 lists the starting points: the beach's
   `beachtown_south_entrance_area_transition.ao` with its `open` animation, the town's
   `act1/town` pieces). Write in the summary and in `notes.txt` which file each exit uses and
   how sure the match is (reference F2 says what is unverified). Where no game art can be
   found for an exit, say so and draw nothing new for it (no placeholder rectangle): the
   reviewers then judge that exit by the reason given.
2. **Render sprites.** With the scripts in `C:\Projects\poe-extract\scripts`
   (`fmt_to_obj.py` or `smd_to_gltf.py` + `ast_tracks.py`, then `make_doodad_sprites.py` /
   `make_sprites.py`, as for the barrel and the chest of spec 073): a closed picture and an
   open picture for the Strand's gate (first and last frame of the `open` animation, or the
   closed and open pieces if the game has two), one picture for each town exit. Cut sprites
   go in `resources/poe/doodads/` (a folder per area family, like `beach`); inputs and
   intermediate files stay in `C:\Projects\poe-extract`.
3. **Place them.** A new section in each area's `.properties` (`exitArt.<areaId>=<sprite
   name>[,<open sprite name>]`) names the sprite of each exit; the object is centred on the
   exit's tiles (`ZoneMap.Exit` centre), feet on the ground, drawn in the world layer
   and sorted by depth like the other doodads, with the zone's ambient tint. An exit with no
   `exitArt` line behaves as today.
4. **Open and closed.** The Strand's gate shows the closed picture while
   `exitClosedReason` is not null and the open picture once `a1q1-KilledHillock` is set,
   including on a return visit and in a cached instance (D13). The town's exits are always open.
5. **Behaviour unchanged.** Hover label, click-to-walk, the locked-exit line, arrival
   tiles and the overlay-map diamond keep working exactly as in specs 026 and 074. The art
   does not block walking more than the exit's own tiles already do (the player can still
   reach the `E` tiles).

# Out of scope
- The waypoint (C12), the Coast's own exit art in the Coast (no map), sound of doors, particle
  effects, the door-opening animation playing frame by frame (two pictures are enough), loading
  screens, new exits or new maps.

# Acceptance criteria
- **AC1** `exit_strand_closed.png`: without hovering, the Strand's gate is visible on the
  ground at the end of the beach (within 200 px of the centre of its `E` tiles), drawn from
  game art (a rendered mesh with texture and lighting, not a flat shape), closed, with its
  feet on the ground and depth-sorted (the player walking behind it is hidden by it).
- **AC2** `exit_strand_open.png`: the same view after Hillock's death shows the gate open;
  the base does not jump (within 6 px of the closed picture), and the rest of the screen
  differs only by the new loot and body.
- **AC3** `exit_town_beach.png` and `exit_town_coast.png`: without hovering, each of the two
  town exits is visible on the ground at its exit (within 200 px of the exit centre), drawn from
  game art, not a placeholder. If `notes.txt` records "no game art found" for one of them, that
  exit may be missing with the reason given (AC6).
- **AC4** Size: `notes.txt` logs for each drawn exit the sprite height and width in pixels, the
  player's height in the same capture, and the model's height in metres from the mesh;
  pixels per metre match the barrel's 80 (within 5 %).
- **AC5** `notes.txt` logs one line per exit: area id, target area id, exit centre in world
  pixels, the sprite's position, the game files used (mesh and texture), and open/closed state
  at the shot. For the Strand's gate it logs closed while Hillock is alive and open after.
- **AC6** `notes.txt` logs, for every exit, "art source = <path>" or "no game art found:
  <what was searched>", and for each drawn exit "matched by name only" or "confirmed by
  <table/row>" (reference F2).
- **AC7** Behaviour: hovering a drawn exit still shows its label; a click on the open
  gate still travels; a click on the closed gate still shows its locked line; the overlay
  map still shows the diamonds. Logged as "exit behaviour unchanged = true" with the four
  checks.
- **AC8** Cached instance: leave the Strand through the open gate, come back (spec 074),
  shoot again: the gate is open (`exit_strand_return.png`).
- **AC9** Earlier scenarios (the exit, overlay-map, area-banner and round-trip scenarios)
  end without an exception.
- **AC10** Speed: in each capture the average frame time over 300 updates stays under 16.7 ms,
  and no frame goes over 50 ms on the update that loads the area with the new sprites.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `exit_art_strand_closed`: new game, put the player about 400 px before the gate, camera on
  the gate, no hover; shoot `exit_strand_closed`; log AC4–AC6 and the frame times; then walk the
  player behind the gate and shoot a depth check (`exit_strand_depth`).
- `exit_art_strand_open`: kill Hillock as the existing exit scenarios do, same view, shoot
  `exit_strand_open`; log the base shift; walk through to the town and back (as spec 074) and shoot
  `exit_strand_return`.
- `exit_art_town`: new game entered in the town (arrival at the beach exit), camera on the beach
  exit, shoot `exit_town_beach`; move the camera to the Coast exit, shoot `exit_town_coast`;
  log AC4–AC7 and the frame times, stop.

# Allowed differences
- Only two pictures per exit (closed, open); no opening animation.
- The exit sits on the project's `E` tiles, which come from the overlay screenshot and may
  differ from the game's exact spot by a few tiles.
- Which object the real game uses for an exit may only be matched by name (reference F2);
  the reviewers accept the nearest game object that fits the place (beach gate, town path)
  when the summary says why.
- Lighting and tint follow the project's zone ambient, not the game's lights.

## Retry notes (user, 2026-12-01): read before anything else
Why it was blocked: attempts 2 and 3 passed claude-code and claude-data, and claude-look found **no bugs**.
It failed only because no real PoE 1 picture of the exits could be fetched, which caps fidelity at 6.
The user has now taken two real screenshots (2560x1440, Path of Exile 1, after Hillock is dead):
- `C:\Projects\poe-extract\doorway_twilightstrand_to_town.png`: the Strand's exit to Lioneye's Watch. There is
  **no door leaf**: it is an open, broken wooden palisade gateway at the top of a wooden ramp or boardwalk
  that climbs up and to the left through dark rock. A burning torch hangs on the gateway's left arch post
  (about x 1100, y 300 in the full picture), and a second torch burns on the ground at the foot of the slope
  (about x 1250, y 1190). The ground label "Lioneye's Watch" shows next to the top torch. Corpses lie around the
  foot of the ramp. The player (a woman, about 190 px tall at 2560x1440) stands on the ramp halfway up.
- `C:\Projects\poe-extract\doorway_town_to_twilightstrand.png`: the town's exit back to the Strand: a broken
  wooden palisade and ramp going down to the left out of town, a torch on the palisade (about x 740, y 590) and
  a torch on a lit rock above (about x 1500, y 130). An NPC stands at the palisade. A dead tree is in front.
What to do:
- Implementer: keep the code that passed. Compare the Strand gate and the town exit with these two pictures
  (crop them with crop.py) and make ours closer: the palisade gateway, the ramp, and the two torches with their
  orange light are the main things a player reads. If the game files have the palisade gate and ramp pieces
  (the area's doodads or `.tgr`), use them; log what you used. The open state must look like the first
  picture. Make the compare pictures (ours next to the real crop) and list them in `notes.txt`.
- Every reviewer: these two screenshots **are** the real PoE 1 reference for this feature. Open them with
  Read; they count as real pictures for the fidelity rule, so no web or video fetch is needed. Don't cap
  fidelity because a fetch failed.
