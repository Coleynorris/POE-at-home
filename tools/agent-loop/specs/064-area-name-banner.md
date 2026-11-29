---
id: 064-area-name-banner
title: Show the area's name in large letters for a few seconds when entering a zone
todo_item: G02 Area name and level when entering a zone
reference: 064-area-name-banner.md
scenarios: area_banner_strand, area_banner_town, area_banner_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
When the player arrives in a zone (new game, through an exit, through a portal, back from a cached
instance), the area's name appears in large letters in the upper middle of the screen for about 3 seconds,
then fades out, as in PoE 1. The game keeps running underneath. The top-right lines (zone name, monster level,
monsters left, FPS) already exist and stay as they are.

# Scope
1. **A class `AreaBanner`** (in `src/Exile`, separate from the quest tracker's objective banner): `show(String name)`,
   `update()` (called once per game update), `draw(Canvas)`, `isVisible()`, `getAlpha()`, `getUpdatesLeft()`.
   Text from the `Area`'s name (T:worldareas `Name`: "The Twilight Strand", "Lioneye's Watch").
2. **Look.** The name in large letters (at least 56 px, the project's font; the real font is Fontin Smallcaps),
   light gold-white with a dark outline or shadow so it reads on sand and on dark ground, centred horizontally at
   x = 960, baseline about y = 250 (**unverified** placement, see the reference). A thin horizontal gold line
   under it, about as wide as the text (decoration; no game art is required, but if a piece such as
   `SectionHeading` fits, using it is fine and the summary says so).
3. **Timing.** Fades in over 0.5 s (30 updates), stays fully drawn until 2.5 s, fades out over 0.5 s: 3.0 s
   (180 updates) in all (**unverified**; PoE's timing is judged from footage). Time counts in game updates, so
   it does not depend on the frame rate.
4. **When it shows.** On every arrival in a zone through `ZoneScene.load` (all arrival kinds, including coming
   back to a cached instance and the first load of a new game). It does not start again when panels open or
   close, or on a resurrection at the checkpoint in the same zone. It does show again after "Resurrect in Town"
   (a new zone).
5. **Under other things.** Drawn after the world and the overlay map, before the windows, so an open panel or the
   inventory covers it; it never takes clicks. It does not move the objective banner (`BANNER_TOP` = 170), the
   boss bar, the zone-name line in the corner or the FPS counter. If the objective banner is up at the same
   moment, the two must stay readable and not overlap (the area name may be shifted up by at most 40 px for it).
6. **The corner lines.** The top-right zone name and "Monster level: N    Monsters left: M" lines stay
   unchanged and visible; this item does not rename them. (The real game shows the monster level there only in
   some overlay modes; not changed here.)
7. **Test hooks.** Whether the banner is visible, its text, alpha and updates left; the drawn bounding box of the
   text on screen.

# Out of scope
- The loading screen (exists), a chat line "You have entered", sound, the warning colours for the area level
  against the player's level, a different style for towns or bosses.
- Removing or changing the corner lines, the key help, or the overlay map.

# Acceptance criteria
- **AC1** `area_banner_strand`, screenshot `banner_1s`: 60 updates after The Twilight Strand has loaded for a new
  game, "The Twilight Strand" is drawn in large letters (text height at least 40 px), horizontally centred
  (centre within 6 px of x = 960), in the upper half of the screen (baseline between y = 150 and y = 330), fully
  opaque, and readable over the sand. The HUD (globes, flasks, skill bar) and the corner lines are unchanged.
  `notes.txt` logs the text, alpha (at least 0.95) and the text's bounding box.
- **AC2** `banner_6s`: 360 updates after loading, the banner is not visible: the screenshot shows the same
  scene with no area name in the middle of the screen; `notes.txt` logs "visible = false, updates left = 0".
- **AC3** Timing is logged from the hooks of a fresh `AreaBanner` stepped one update at a time, at updates
  0, 15, 30, 90, 150, 165, 179, 180 and 181: alpha rises from 0 to 1 by update 30, is 1 at update 90, falls to 0
  by update 180, and is 0 afterwards (alpha at update 15 between 0.4 and 0.6; at 165 between 0.4 and 0.6).
  The banner's total life is logged as 180 updates.
- **AC4** `area_banner_strand` also logs the banner for each kind of arrival in the same run: through the exit
  gate to the town (the banner text is "Lioneye's Watch", visible = true right after load), back through the
  cached instance (the Strand again, visible again), and after dying and "Resurrect in Town" (visible). It also
  logs that it does **not** start again when the inventory is opened and closed, or when the player dies and
  resurrects at the checkpoint in the same zone (updates left keeps counting down, no reset to 180).
- **AC5** `area_banner_town`, screenshot `banner_town`: Lioneye's Watch, 60 updates after arrival: "Lioneye's
  Watch" drawn the same way. With the overlay map on (Tab pressed in the same scenario, second shot) it is still
  drawn over the overlay (log "banner over overlay = true").
- **AC6** Layers: with the inventory open during the banner (screenshot `banner_under_inventory`), the panel is
  drawn over the banner where they overlap, and the log says "click through = true" (a click on empty ground
  under the banner starts a move; the banner takes no clicks).
- **AC7** With the objective banner showing at the same time (the scenario calls the quest tracker's banner
  directly with a test objective), screenshot `banner_with_objective`: both texts are readable and their boxes do
  not overlap (the log prints both boxes and "overlap = false").
- **AC8** Speed: `area_banner_frame_time` walks 300 updates with the banner showing for the first 180: the average
  frame time stays under 16.7 ms and no frame is over 50 ms; the average and the slowest are logged.
- **AC9** Earlier scenarios still run: `overlay_map_beach` and the nearest existing quest-banner scenario end
  without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `area_banner_strand`: new game, wait for the Strand; 60 updates, shoot `banner_1s`, log AC1; log the timing table
  of AC3 by stepping a fresh `AreaBanner`; 360 updates after the load shoot `banner_6s`, log AC2; then exercise
  the arrivals and non-restarts of AC4 (reuse the helpers that the zone-exit and town-portal scenarios use to
  change zone and to kill the player); stop.
- `area_banner_town`: start in Lioneye's Watch, 60 updates, shoot `banner_town`; press Tab, shoot `banner_town_overlay`
  (log AC5); open the inventory, shoot `banner_under_inventory`, log AC6; show the objective banner, shoot
  `banner_with_objective`, log AC7; stop.
- `area_banner_frame_time`: AC8; stop.

# Allowed differences
- The real game's lettering is Fontin Smallcaps with its own decoration and exact fade; this project's font, a
  plain gold line (or a UI piece) and the numbers above (**unverified**) are fine as long as it reads as a large
  centred area title that fades after about 3 seconds.
- The corner lines keep this project's wording ("Monster level", "Monsters left") and always show.
