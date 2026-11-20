---
id: 026-zone-exits
title: Zone exits take the player to the next area through a loading screen with the area's picture
todo_item: C08 Zone exits: walk into the next zone, arrive at the matching entrance
reference: 026-zone-exits.md
scenarios: zone_exit_gate, zone_exit_hover, zone_exit_travel
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Walking out of a zone works as in the game: the exit shows the name of the area behind it when the mouse is on it,
a click walks the character there, the loading screen shows the picture of the area being entered, and the player
arrives at the entrance that leads back. The gate of The Twilight Strand stays closed until Hillock is dead, and
the Strand cannot be entered again from the town. Only The Twilight Strand has a real map, so a small test map
stands in for Lioneye's Watch until the town is built.

# Scope
1. **Exit data in the map's `.properties`.** Today a map has one anonymous `E` cluster and the HUD says
   "Exit to <first connection> (not built yet)". Add keys (names are the implementer's; say them in the summary):
   - the exit's target area id: Strand `1_1_1` -> `1_1_town`;
   - the arrival point **in the target**: each map lists its entrances by the area id they come from (the test
     map has `from 1_1_1` at its spawn `P`); an exit whose target map has no entrance for the area you come from
     uses the target's `P`;
   - an optional lock: the Strand's exit needs the quest flag `a1q1-KilledHillock` (C06's `QuestFlags`);
   - an optional "no return": the test map's exit to The Twilight Strand does not work (the Strand is entered once
     in the real game, reference F4). `resources/areas/act1.areas` stays the source of area names and levels; set
     `map=test_room` for `1_1_town` there (Lioneye's Watch uses the test map until Z01-MAP replaces it; say so in
     the log text, not on screen).
2. **Hover label.** With the mouse over an exit tile (or within 40 px of the exit cluster), draw the target's name
   (from the area file) in a small dark label next to the cursor, in the style of the ground-item labels (28 px
   text or larger). An exit whose target has no map yet shows the name, then "(not built yet)". This label
   replaces the old bottom line "Exit to ..." (keep the test hook `getLastExitPromptBox` working, or move it and
   update the scenarios that use it, the minimap ones included).
3. **Click to leave.** A left click on a hovered, open exit walks the player to the exit (the click-to-move and
   pathfinding already there) and, on reaching an `E` tile, goes to the target area through `ExileGame.enter` (so
   the instance cache of D13 decides between a kept and a new instance). Standing on an exit tile without
   clicking loads nothing. A click on a closed exit (lock not met, no return, or no map) does not move the player
   and shows one line of text for 2 s in the middle of the screen: "The gate is closed" (Strand gate),
   "You cannot go back there" (no return), "(not built yet)" (no map). Wording **unverified** (reference F4, F5).
4. **Loading screen with a picture.** `LoadingScene` gets a picture: T:worldareas `LoadingScreens` of the area
   being entered (`Act1.dds` for the Strand and the other Act 1 areas, `LionEyesWatch.dds` for the town,
   reference F2). Extract the pictures with the PoE data tool if they are not on disk, convert to PNG, put them in
   `resources/poe/ui/loading/`, and draw the picture cover-fitted to 1920x1080 with the text "Travelling to <area
   name>" over a dark band at the bottom. If a picture cannot be extracted, keep the black screen and say so in the
   summary and in `notes.txt` ("loading picture = none"). The loading screen shows for at least 30 updates (0.5 s),
   longer only if the zone needs it.
5. **Arrival.** The player appears on the arrival point (feet on walkable ground), the camera on the player.
6. **The Strand's gate.** While Hillock is alive the exit is closed (item 3). When he dies the flag is set (C06
   does it), the exit opens, and the gatekeeper's line "You finally got the biggun!" shows at the top middle of
   the screen for 4 s (wiki, **unverified**: not in T:npctextaudio; say so in the log).
7. **Test map `resources/maps/test_room.map`** (+ `.properties`): about 60x40 tiles of floor, a spawn `P`, one `E`
   cluster at the left edge leading to `1_1_1` (marked no-return) and one at the right edge leading to `1_1_2`
   (no map). Use the existing beach ground set; no new art is needed.
8. **Test hooks:** current area id; the label text now shown; whether an exit is open and why not; the loading
   screen's picture name and how many updates it was shown.

# Out of scope
- The real town and every other zone's map (Z.. items), waypoints and the world panel (D08), portals, the Act 2
  exit of The Cavern of Anger, the "area name appears on entering" banner, music and sounds, saving the area,
  a loading progress bar.
- Arrival points other than the one for the area you came from.

# Acceptance criteria
- **AC1** `zone_exit_hover.png`: in The Twilight Strand with Hillock dead, the mouse over the exit shows a label
  "Lioneye's Watch". `notes.txt` logs `exit label = Lioneye's Watch` and `exit open = true`. With the mouse moved
  off the exit it logs `exit label = (none)`.
- **AC2** With Hillock alive, hovering the Strand exit shows the same name and the log says
  `exit open = false (locked: a1q1-KilledHillock)`.
- **AC3** `zone_exit_travel`: a click on the open exit logs the area id before (`1_1_1`) and after (`1_1_town`).
  `zone_exit_loading.png`, taken during the transition, shows the Lioneye's Watch picture full screen with "Travelling
  to Lioneye's Watch" (or the log says `loading picture = none` and the screen is black with the text). The log gives
  the updates the loading screen was shown (>= 30) and the picture's name.
- **AC4** `zone_exit_arrived.png` shows the player at the test map's `from 1_1_1` entrance; the log gives his feet
  position and `walkable = true`; the camera is on him and the HUD is intact.
- **AC5** `zone_exit_gate` logs `gate locked while Hillock alive = true`: a click on the closed exit leaves the player
  where he was (`moved = false`, area id unchanged) and `zone_exit_gate.png` shows "The gate is closed". After Hillock is
  killed the log shows `gate locked = false`, `zone_exit_gate_open.png` shows the gatekeeper's line, and a new click
  brings the player closer (log the distance to the exit before and after).
- **AC6** In the test map: a click on the left exit shows "You cannot go back there", the area stays `1_1_town`
  (`no return = true`); a click on the right exit shows "(not built yet)" and the area stays. Then
  `game.travelTo("1_1_1")` gives **the same instance** of the Strand: same pack list and same Hillock state as
  before leaving (`same instance = true`); with the fake clock past 10 minutes it gives a new one
  (`same instance = false`).
- **AC7** Speed: the average frame time over 300 updates after arrival stays under 16.7 ms and no frame while
  hovering or clicking an exit is over 50 ms (the transition itself is not measured).
- **AC8** Earlier scenarios (at least `minimap_explored`, a Hillock fight scenario and an inventory one) still end
  without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `zone_exit_gate`: start in the Strand, put the player near the gate with Hillock alive, hover the exit, shoot the
  label, log the lock; click, log `moved = false`, shoot the closed-gate line; kill Hillock, wait, shoot the
  shout; click, log the distance before and after; stop.
- `zone_exit_hover`: Hillock dead, player 300 px from the exit; hover the exit, shoot, move the mouse away, log the
  label; stop.
- `zone_exit_travel`: Hillock dead, click the exit, shoot during the loading screen, wait for the test map, shoot the
  arrival, click both of the test map's exits and log the lines, `travelTo("1_1_1")`, log the instance checks (fake
  clock for the 10-minute case), log the frame times; stop.

# Allowed differences
- The loading picture is the one from the game files, but the crop, the text style and the dark band are the
  project's.
- The exit label looks like a ground label, not the game's exact tooltip (position and font differ).
- Closed-exit and shout wording follow the reference where verified and the plan otherwise.
- The test map's look is plain; the town is not what is checked.
