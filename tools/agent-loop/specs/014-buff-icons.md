---
id: 014-buff-icons
title: Buff icons at the top left, and the Quicksilver Flask's movement speed
todo_item: B09 Buff icons at the top left
reference: 014-buff-icons.md
scenarios: buff_icons, buff_speed
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Drinking the Quicksilver Flask must do what it says: +40 % increased movement speed for 6.00 s.
While the effect runs, an icon with the time left under it shows at the top left of the screen,
as in PoE 1. The icon list is a general one (a timed effect on the player = one icon), so later
effects (guard skills, auras, curses, chill) only have to add an entry.

# Scope
1. **Timed effects on the player.** A small buff list in `Player` (name, icon picture, `harmful`
   flag, updates left, and the stat change it gives). `Player.useFlask` (the `TODO B09` comment)
   starts a buff for a utility flask: the flask base gives its buff value (40) and duration
   (6.00 s = the base's recovery seconds). The buff lasts exactly that long, then its stat change
   is removed. Dying removes the buffs (`CancelOnDeath`, reference F1).
2. **Movement speed.** While the buff runs, `Stat.MOVEMENT_SPEED` is raised by 40 points through
   the existing `Stats` modifier path (increased, so +40 % of the base), and `Player.getSpeed()`
   reflects it. Drinking again while it runs is already refused by the recovery lock; do not
   change that.
3. **The icons.** A HUD part draws one icon per buff at the top left: the game's `Buff` frame
   (`Debuff` for a harmful buff) at 62.5 %, the effect's picture inside it, the time left in whole
   seconds (rounded up) below the frame, in the project's font (at least 28 px is the project
   rule; if the number would not fit under the frame, put it on the frame's lower part and say so
   in the summary). First icon at about (10, 10), the next ones to the right with a gap of about
   6 px. An icon is removed when its time is up.
4. **Pictures.** Cut `Buff` and `Debuff` (98×96 in the atlas) into `resources/poe/ui/hud` with
   `cut_ui_piece.py`. The Quicksilver picture is the flask's inventory picture
   (`Art/2DItems/Flasks/sprint.dds`, already in `resources/poe/items` from B08) scaled to fit
   inside the frame. If the real `BuffNumber` (84×28) background is easy to cut, use it behind
   the number.
5. **Not here:** the other buff sources (guard skills, auras, curses, chill), tooltips on the
   icons, stacking rules.

# Out of scope
- Any other timed effect, an icon tooltip, real Debuff content (the red frame only has to exist
  and be drawable through a test entry added by the scenario), and changes to flask charges, the
  recovery lock or town refills.

# Acceptance criteria
- **AC1** `buff_icons_2s.png`, taken 2.0 s (120 updates) after drinking the Quicksilver Flask:
  exactly one icon at the top left, in the game's `Buff` frame, the flask picture inside it, and
  the number "4" under it (6.00 − 2.00 = 4.00 s left, shown as 4).
- **AC2** `notes.txt` logs the player's movement speed (the Movement Speed stat in % and
  `getSpeed()` in px per update) before drinking, 1 s after drinking and after the buff ends: the
  during value is 1.40 × the before value within 1 %, the after value equals the before value exactly.
- **AC3** `notes.txt` logs the buff's lifetime: the number of updates between drinking and the
  icon list becoming empty is 360 ± 2 (6.00 s at 60 updates per second).
- **AC4** `buff_icons_end.png`, taken after the buff has ended: no icon at the top left.
- **AC5** The distance walked in 60 updates in a straight line on open ground is logged before,
  during and after the buff: during/before = 1.40 ± 0.04 and after/before = 1.00 ± 0.02.
- **AC6** The shown number goes down with time: the log lists it at 0.5 s, 2.0 s and 5.5 s after
  drinking: 6, 4, 1 (time left, rounded up).
- **AC7** `buff_icons_two.png`: with the Quicksilver buff plus a test harmful entry added by the
  scenario, two icons side by side, the second in the red `Debuff` frame, neither covered, and no
  icon overlaps the minimap, the flask bar or the zone name text.
- **AC8** Dying (life set to 0) while the buff runs removes the icon and the speed bonus: the log
  shows `buffs after death = 0` and the movement speed back at the base value.
- **AC9** The average frame time over 300 updates with an icon shown stays under 16.7 ms and no
  frame goes over 50 ms. Earlier scenarios (flask_charges, flask_list, the death screen) still run
  to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `buff_icons`: wait for the zone. Put a Quicksilver Flask with full charges (60) in flask slot 3,
  log the movement speed, drink it, log at 0.5 s, 1 s, 2 s (shoot `buff_icons_2s`), 5.5 s, and
  6.0 s + 2 updates (shoot `buff_icons_end`, log the speed and the buff count). Count the updates
  until the icon list is empty (AC3). Then drink again (refill the charges), add the test harmful
  entry, shoot `buff_icons_two`. Then set the life to 0 and log the buffs and speed (AC8). Record
  the frame times of the 300 updates in which an icon is shown (AC9). Stop.
- `buff_speed`: wait for the zone on open ground and clear the monsters. Order the player to walk
  in a straight line for 60 updates and log the distance; drink the Quicksilver Flask and walk 60
  updates again, log; wait for the buff to end, walk 60 updates a third time, log (AC5). Stop.

# Allowed differences
- Icon position and gap are estimates (no table gives UI layout): within about 40 px of the real
  game's top-left corner is fine. The reviewers judge it against gameplay pictures.
- The number font is the project's, not PoE's; the time may be drawn on the frame's lower part
  instead of below it if the 28 px minimum would not fit under it.
- The Quicksilver buff uses the flask's inventory picture; the game's own buff icon art is not
  required.
- Walking distances vary by a few percent with the start of the walk.
