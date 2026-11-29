---
id: 065-escape-menu
title: Escape closes the open panel, or opens a menu with Resume, Options and Exit
todo_item: G03 Escape menu
reference: 065-escape-menu.md
scenarios: escape_menu_open, escape_menu_options, escape_menu_panels, escape_menu_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Escape works as in PoE 1. With a panel open, it closes that panel. With nothing open, it opens a small menu in
the middle of the screen: **Resume**, **Options**, **Exit to character selection**, **Exit game**. The game never
pauses while the menu is open. Today Escape with no key binding screen open (or any of the other panels listed in
`ZoneScene.takeEscape`) **quits the game at once**, and it does not close the inventory, the character panel or
the passive tree at all.

# Scope
1. **A class `EscapeMenu`** (in `src/Exile`, a `Window` like the other panels, built on the D01 UI kit:
   `UiPanel` / `UiButton` / `UiControl`): `open()`, `close()`, `isOpen()`, `update()`, `draw(Canvas)`, and test
   hooks for the buttons (their labels, boxes, whether each is enabled, the number of exit requests).
2. **Look.** A stone panel centred on the screen (centre within 6 px of x = 960, y = 540), a gold-edged title
   "Menu" (**unverified** title text), and four stacked buttons made of the game's `ButtonGeneric…` pieces, same
   width, labels at least 28 px: "Resume", "Options", "Exit to Character Selection", "Exit Game". The panel
   must not cover the whole screen: the world stays visible around it and keeps running. A dim layer over the
   world is allowed but not required.
3. **What Escape does**, checked in this order on each new press (once per press, not while held):
   1. a currency orb in use stops (existing behaviour);
   2. any open panel closes, one per press: the escape menu itself, the sell, buy and stash windows, the talk
      panel, the key binding screen, the world panel, the UI kit test panel (all existing), and now also the
      **passive tree, the character panel and the inventory** (in that order, the inventory last);
   3. nothing open: the escape menu opens.
   The game no longer quits on Escape. While the player is dead (the death panel is up) Escape does nothing.
4. **Buttons.**
   - Resume: closes the menu.
   - Options: closes the menu and opens the existing key binding screen (`KeyBindingPanel`). Escape then closes
     that screen (the existing rule), and a second Escape opens the menu again.
   - Exit to Character Selection: **greyed out and not clickable** until the title screen exists (TODO G05),
     like "Resurrect in Town" was before the town. Its tooltip or label shows nothing else; hovering it does
     nothing.
   - Exit Game: stops the game (`ExileGame.stop()`), after writing a log line "exit requested" to the notes in
     capture runs. Nothing is saved yet (the save is item S01).
5. **Never paused.** While the menu is open, `update()` of the zone keeps running: monsters move and attack,
   projectiles fly, the player can still be hurt (no pause as in the real game). Keyboard skill keys and the mouse
   in the world still work except where the menu covers them: a click on the menu never moves the player (same rule
   as the other panels); a click outside the menu, in the world, is a normal world click and the menu stays open.
6. **Layers.** Drawn with the other windows, over the world, the HUD and the overlay map and under nothing except
   the loading screen. The area banner and the quest banner may show under it.
7. **Capture hooks.** Whether the menu is open, the labels and the boxes of its buttons, whether the zone's
   update counter keeps rising, and a way to press Escape from a scenario (the existing key helpers).

# Out of scope
- Saving on exit (S01), the title screen and character list (G05: the second button stays disabled), the real
  game's other entries (Support, Report a Bug, Log Out to login screen, sound and video options windows), a
  confirmation dialog, sound, and any change to the key binding screen itself.
- Closing the menu with a click outside it (the real game does not).

# Acceptance criteria
- **AC1** `escape_menu_open`, screenshot `escape_menu`: in The Twilight Strand with nothing open, one Escape press
  opens the menu. The screenshot shows a panel centred on the screen (centre within 6 px of x = 960, within 40 px
  of y = 540) with the title and four buttons in the order Resume, Options, Exit to Character Selection, Exit
  Game, all labels readable at 28 px or more and none cut off, the buttons made of the game's button art, the
  third drawn greyed out, the world and the HUD still visible around the panel. `notes.txt` logs the four labels,
  their boxes (no two overlap, all inside the panel) and each button's enabled flag (true, true, false, true).
- **AC2** The game is not paused and does not quit: `notes.txt` logs the zone update counter 120 updates apart while
  the menu stays open (it rises by 120 ± 2), that a Drowned placed 300 px away walks toward the player in that time
  (its distance shrinks by at least 40 px), and "game stopped = false".
- **AC3** Escape closes what is open, one thing per press. In `escape_menu_panels`, with the inventory open, one
  Escape closes it and does not open the menu (log "inventory open before/after = true/false, menu open = false");
  the same for the character panel and the passive tree (each opened alone), the key binding screen, the world
  panel in town, and a vendor window. A press when nothing is open then opens the menu (log "menu open = true"),
  and one more press closes it again. The game is still running at the end ("game stopped = false").
- **AC4** Escape with the inventory, the character panel and a talk panel all open closes them in the order of
  scope 3.2 over successive presses (the log lists the order), then the next press opens the menu.
- **AC5** `escape_menu_options`, screenshot `escape_menu_options`: clicking Options closes the menu and shows the
  key binding screen (the screenshot shows the panel with the title "Key Bindings" and the five rows; the menu is
  gone). `notes.txt` logs "menu open = false, key bindings open = true". Escape closes the key binding screen
  (log "key bindings open = false, menu open = false"), and the next Escape opens the menu again (log "menu open =
  true").
- **AC6** Resume closes the menu: logged "menu open = false" after a click on Resume; the player did not move
  (position unchanged) and no skill fired (mana unchanged). A click on the greyed-out third button changes nothing
  (menu still open, no exit request logged). A click on empty ground outside the menu while it is open starts a
  normal world move (log the player's target) and the menu stays open.
- **AC7** Exit Game: the last step of `escape_menu_options` clicks Exit Game; `notes.txt` has the line "exit
  requested" and the capture run ends normally (the run's last line is the usual end-of-capture line, the process
  exit code is 0).
- **AC8** While the player is dead, Escape does nothing: with the death panel up, one press leaves "menu open =
  false" and the death panel still shown (log both).
- **AC9** Speed: `escape_menu_frame_time` opens the menu and walks 300 updates with it open: the average frame time
  stays under 16.7 ms and no frame is over 50 ms; the average and the slowest are logged.
- **AC10** Earlier scenarios still run: `keybind_open`, `world_panel_open` (or the nearest existing world-panel
  scenario) and `area_banner_strand` end without an exception. Scenarios that used Escape to quit or to close a
  panel are updated if needed so they still end.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `escape_menu_open`: new game, wait for the Strand. Place a Drowned about 300 px from the player (idle until
  then, as the name-plate scenarios do) and log its distance. Press Escape (the existing `pressKey` helpers),
  wait 5 updates, shoot `escape_menu`, log AC1. Log the update counter, wait 120 updates, log it again and the
  Drowned's distance (AC2). Press Escape again and log that the menu closed; press Escape once more with the
  death-panel case (kill the player the way the death-screen scenario does) and log AC8; stop.
- `escape_menu_panels`: AC3 and AC4. Open each panel in turn with its own key or helper (I, C, P, O, the world
  panel in town through the waypoint helper, a vendor window through the talk helper), press Escape, log the
  states; then the three-panels order test; then one Escape for the menu and one to close it; stop.
- `escape_menu_options`: open the menu, click Options with the mouse helpers, wait 5 updates, shoot
  `escape_menu_options`, log AC5; Escape, Escape; open the menu; click Resume and log AC6 (position and mana
  before and after); open the menu again, click the greyed-out button and an empty ground point outside the menu,
  log them; click Exit Game last and log "exit requested" (AC7). The scenario must end by that click.
- `escape_menu_frame_time`: AC9; stop.

# Allowed differences
- The real menu's exact art, layout, button names and extra entries are not matched (**unverified**, see the
  reference); this project's panel from the UI kit with four buttons is fine if it reads as the game's menu.
- The font is the project's font, not Fontin.
- "Exit to Character Selection" does nothing for now (greyed out until G05).
