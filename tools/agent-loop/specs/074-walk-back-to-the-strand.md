---
id: 074-walk-back-to-the-strand
title: Walk back from Lioneye's Watch to The Twilight Strand
todo_item: C11 Walk back from Lioneye's Watch to The Twilight Strand (playtest bug, user 2026-11-29)
reference: 074-walk-back-to-the-strand.md
scenarios: strand_town_round_trip
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
A player who walks into Lioneye's Watch can walk back to The Twilight Strand through the
town's beach exit. Today the town's map marks that exit "no return" (a wiki reading that the
game tables contradict), so the exit refuses clicks ("You cannot go back there") and the
player has only a dead end in the town: The Coast has no map yet. After this feature the
round trip Strand → town → Strand → town works, the Strand's instance is kept (D13), and
Hillock stays dead with his gate open.

# Scope
1. **Remove the no-return mark.** Delete `exitNoReturn.1_1_1=true` from
   `resources/maps/lioneyes_watch.properties` (and from `resources/maps/test_room.properties`,
   which copies it) and correct the comment above `exits=` there: the way back to the Strand
   is open, the game tables list it (reference F1). Keep the `exitNoReturn` machinery in
   `ZoneMap` / `ZoneScene` (it is a general feature; the town's Coast exit and others may use
   it later), but nothing in Act 1 data uses it after this change.
2. **Arrival at the Strand's gate.** The Strand map gets `entrance.1_1_town=<column,row>`: an
   open floor tile right beside the gate's `E` tiles, on the side of the beach (not on an `E`
   tile, so the player does not stand on the exit), so a player coming from town appears at
   the gate, looking back into the beach. Choose the tile from the map grid and say in the
   properties comment how it was chosen.
3. **Same instance, same state.** Leaving the town for the Strand within 10 minutes gives
   the Strand's kept instance (D13: the player came from it), with Hillock still dead, the
   gate still open (`a1q1-KilledHillock` still set), his loot and the chests as left. A first
   visit from a new game is not changed.
4. **Notes on the wiki.** Fetch W:Lioneye's_Watch and W:The_Twilight_Strand_(Act_1) through
   `tools/agent-loop/web-cache.py` and write in the summary what they say about going back.
   If they contradict the table, keep the table (game data wins) and log
   "wiki disagrees: <quote>" in the notes.
5. **Older scenarios.** Scenarios that asserted the no-return result (the exit capture
   scenarios, the overlay-map scenario and the area-banner scenario; search `CaptureScenarios`
   for `no return`) keep running without an exception; where they only logged the old
   refusal, make the note say what happens now (open, travels). Do not delete them.

# Out of scope
- Drawing the exits in the world (C10), the town waypoint (C12), The Coast map, quest
  rewards from going back, changing the Strand's `MapNoPortals` mod (portals stay refused in
  the Strand; a portal back from the town is not part of this).

# Acceptance criteria
- **AC1** `strand_to_town.png`: the player stands in Lioneye's Watch next to the beach exit;
  hovering the exit shows its label "The Twilight Strand" with no "(not built yet)" or "cannot
  go back" text.
- **AC2** `town_to_strand.png`: after clicking that exit the loading screen runs and the
  player stands at the Strand's gate (within 160 px of the centre of the gate's `E` tiles, not
  on them), Hillock's body/loot area is behind him, no monster in his reach.
- **AC3** `strand_back_in_town.png`: walking back through the gate loads Lioneye's Watch again
  and the player stands at the town's beach spawn.
- **AC4** `notes.txt` logs the area id before and after each of the four moves (Strand → town
  → Strand → town) and "exit open (town → Strand) = true", `exitClosedReason == null`.
- **AC5** `notes.txt` logs "same instance = true" for the Strand on return (the instance
  object is the one the player left) and "gate open on return = true" (the gate's
  `exitClosedReason` is null and `a1q1-KilledHillock` is set), and "Hillock alive = false".
- **AC6** `notes.txt` logs that a click on the town's Coast exit still gives the "(not built
  yet)" refusal (no change there).
- **AC7** `notes.txt` logs the wiki finding and, if it disagrees with the table, the
  "wiki disagrees" line (Scope 4).
- **AC8** Earlier scenarios still run: the exit, overlay-map and area-banner scenarios end
  without an exception.
- **AC9** Speed: the average frame time over 300 updates after each arrival stays under
  16.7 ms and no frame is over 100 ms except the load frames themselves (log the slowest
  frame outside the 30 updates after each load).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `strand_town_round_trip`: start a new game in the Strand; kill Hillock (as the existing
  exit scenarios do); walk through the gate into the town; note the areas; hover the beach exit
  and shoot `strand_to_town`; click it, wait for the Strand to load, shoot `town_to_strand`,
  log the notes of AC4–AC5; walk back through the gate, wait for the town, shoot
  `strand_back_in_town`; click the Coast exit and log AC6; log the frame times of AC9; stop.

# Allowed differences
- The exact arrival tile at the gate (the real game's position is unknown; reference F3).
- The loading screen is the one already built (Act 1 picture), no extra art.
- The hover label wording is the project's existing exit label.
