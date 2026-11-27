---
id: 043-town-portal
title: Portal Scroll opens a town portal and a matching portal back
todo_item: D09 Portal Scroll and the town portal
reference: 043-town-portal.md
scenarios: portal_cast, portal_travel, portal_refused
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Right-clicking a **Portal Scroll** in the inventory casts the game's Portal spell: after a short cast a blue portal
opens beside the player and one scroll is used up. Walking into it leads to the area's town and a twin portal there
leads back to the exact spot where the player stood. The portal can't be opened where the area forbids it (The
Twilight Strand has the area mod `MapNoPortals`) and it closes when its maker goes back through it from the town
side, or when its instance expires (D13).

# Scope
1. **Use of the scroll.** In `InventoryPanel.rightPress` the Portal Scroll branch (today it only prints "no use
   yet") asks the game to start the cast. Right-clicking a Portal Scroll with the inventory closed is not needed.
   The cast is refused (no scroll used, one console line and a short red message "You cannot use portals here",
   wording **unverified**) when the current area has `MapNoPortals`, when the current area is a town (the game
   forbids it too: **unverified**, see the reference F4), or when a cast is already running.
2. **Cast.** The player stands still while casting for **2.5 s** (`grantedeffects` `Portal`, `CastTime` 2500, row
   773). Moving, attacking or taking damage that stuns does not cancel it in this slice (**unverified**; say so);
   a new move order given during the cast is queued until it ends, as for other skills. A blue cast
   effect (a simple circle or flame at the feet is enough) shows while casting. The scroll is taken from the stack
   when the portal appears, not at the start of the cast.
3. **The portal.** A `TownPortal` actor is placed about 60 px from the player (to the side facing the cursor,
   not inside a wall: reuse the walkable-position helper used for ground items). It is drawn as a vertical
   blue oval (game art if a piece or sprite can be cut: look with `cut_ui_piece.py --find "(?i)portal"`; otherwise
   a drawn oval with a glow and a slow pulse, and the summary says why) with the owner's character name or class
   shown on hover ("Portal", plus "Town" under it: wording **unverified**). Hovering shows the pointer as
   clickable and the area name in the exit label style of C08 ("Lioneye's Watch").
4. **Travel.** A left click on a portal walks to it (as an exit click does) and then enters the target area through
   `ExileGame.enter` (loading screen of C08, instance cache of D13). From an area the target is the **town of the
   area's act** (`ParentTown_WorldAreasKey`, here `1_1_town`); the player arrives next to the **twin portal** in
   the town. The twin is created when the first portal opens (one twin per portal) and lives in the town instance.
   Clicking the twin in the town goes back to the area where the first portal stands, next to that portal.
   If the target instance has expired and was rebuilt, the portal's twin is placed again there.
5. **Closing.** Only one portal per player exists at a time (as in the game): opening a second one closes the
   first and its twin. A portal also closes when the player uses the twin from the town side and arrives back
   (so a portal is a return trip, not permanent: **unverified**, reference F5; the capture only needs "portal gone
   after return = true"), and when the area instance holding it expires or is dropped from the cache. A closed
   portal vanishes from the world and from clicks, and its twin vanishes with it.
6. **Where it is not allowed.** The area data gets a flag `noPortals`, read from `MapNoPortals` of
   `worldareas.ModsKeys` (`1_1_1` has it; the town has none, since the town forbids it by being a town). The
   flag lives in `resources/areas/act1.areas` / `AreaDefinition` next to the other area data, with a comment naming
   the table and row (worldareas r5).
7. **Test hooks:** the player's portal (area ids, positions, open or closed); the cast progress; the scroll count;
   a way to start the cast without the inventory (the same call the right click makes); the message shown after a
   refusal.

# Out of scope
- The Portal skill as a spell gem, flasks of other kinds, portal charges or a maximum number of uses (unverified).
- Portal sounds, the "<name> has joined" messages, party play and other players' portals.
- Portal use from Merveil's Lair and later areas (no maps yet): the logic must work for any area whose `ParentTown`
  has a map; the capture proves it with the test map used by C08 as a stand-in area.
- Saving an open portal to the JSON save (S01).
- Town portal button next to the flasks, key bindings for the scroll.

# Acceptance criteria
- **AC1** `portal_cast.png`: the player in the stand-in area (not the Strand, not the town) with the inventory
  open on the right and 7 Portal Scrolls, a cast in progress after the right click: the cast effect is visible at
  the player's feet, and `notes.txt` logs "cast time = 2500 ms" (taken from the data row, not typed twice) and
  "scroll count while casting = 7".
- **AC2** `portal_cast_done.png` (same scenario, after the cast): the portal oval stands beside the player within
  100 px of them, on a walkable spot, and a label "Lioneye's Watch" shows when the mouse is on it. `notes.txt`
  logs the scroll count 6, the portal's position and "portal open = true".
- **AC3** `portal_travel.png`: after a click on the portal the loading screen shows the town's picture, then the
  town with the player within 150 px of the twin portal; `notes.txt` logs the area ids before and after
  (`<stand-in id>` then `1_1_town`), "twin portal in town = true" and the twin's distance to the player.
- **AC4** Going back: a click on the twin in the town loads the stand-in area again; the player stands within 150 px
  of the first portal; `notes.txt` logs "returned to <id> = true", and "same instance = true" (D13: within 10
  minutes), and "portal gone after return = true" (both portals closed, 0 portals in the world).
- **AC5** Refusals, `portal_refused.png` and notes: in The Twilight Strand (`1_1_1`) the cast is not started: the
  scroll count stays at 7, no portal exists, the message line is shown (screenshot) and `notes.txt` logs "refused
  in 1_1_1 = true". The same in Lioneye's Watch: "refused in town = true". A second right click during a running
  cast logs "second cast refused = true" and the count after both is 6, not 5.
- **AC6** One portal at a time: two completed casts in a row leave one portal in the world (the first closed, with
  its twin) and the scroll count down by 2; `notes.txt` logs "portals open = 1".
- **AC7** Expiry: after the instance cache drops the area holding the portal (fake clock as in the D13 test) the
  twin in the town is gone and a click on nothing cannot travel; `notes.txt` logs "twin gone after expiry = true".
- **AC8** Earlier scenarios still run without an exception (the inventory, orb-use and identify scenarios, the
  vendor and world panel, the zone exit scenarios); the right-click on an orb still starts orb use and a right
  click on a Scroll of Wisdom still identifies.
- **AC9** Speed: with a portal open in view, the average frame time over 300 updates stays under 16.7 ms and no
  frame takes over 50 ms in the update where the portal appears or where the area loads.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `portal_cast`: new game with 7 Portal Scrolls in the inventory, travel to the stand-in area (the test map of
  C08, so the area id is a non-town, non-Strand id), open the inventory, right-click a Portal Scroll, shoot
  `portal_cast` 30 updates in (mid-cast), log the cast time and the count, wait for the cast to end, shoot
  `portal_cast_done` with the mouse on the portal, log the count, the portal and its label.
- `portal_travel`: continue from the opened portal: click it, log the loading picture, the new area, the twin and
  its distance; shoot `portal_travel` after the load; click the twin, log the return (AC4), the instance identity,
  the portals still open.
- `portal_refused`: in The Twilight Strand then in the town, try to use a scroll and log the results (AC5); shoot
  `portal_refused` in the Strand with the message visible; then run the two-casts check (AC6) in the stand-in area
  and the expiry check (AC7); then the 300-update timing of AC9 with a portal on screen.

# Allowed differences
- The portal's look may be a drawn oval if no game art can be cut or rendered; it must be blue, vertical, roughly
  1.5 times the player's height and glow or pulse.
- The cast effect and the refusal wording are the project's own.
- The cast time may be rounded to whole updates; the number logged is the table's 2500 ms.
- The player's arrival spot beside the twin may differ by up to 150 px from the game's.
- The font is the project's font, not PoE's Fontin.
