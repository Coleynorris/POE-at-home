---
id: 016-attack-by-clicking
title: Click a monster to walk into reach and attack it, hold to keep attacking, Shift attacks in place
todo_item: B04 Attack by clicking: move into reach, then attack; Shift attacks in place
reference: 016-attack-by-clicking.md
scenarios: attack_click, attack_hold, attack_shift
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
As in PoE 1, the left mouse button is also the attack button. A click on a monster walks the
character into the weapon's reach and then swings at it. Holding the button keeps attacking the
same monster even if the cursor slides off it ("name lock"). Holding Shift makes a click swing
toward the cursor without moving. Today a left click only moves the player (`ZoneScene.updateMovement`)
and a swing needs Space (`updateAttack`).

# Scope
1. **Reach from the tables.** The melee reach of the player is the weapon's `RangeMax` in game units,
   the unarmed reach is the class's `MaxAttackDistance` (`CharacterClass.getReach()`, Marauder 8;
   `ItemBase.getReach()`, Driftwood Club 11), times 8.7 px per unit (TODO rule R1; unarmed = 70 px, the
   Driftwood Club = 96 px). The reach is measured from the player's feet to the monster's feet.
   The existing swing test (`hitMonsters`, `ATTACK_REACH`) must still land a blow started at this
   reach: raise its range if needed, but never lower it.
2. **Click on a monster.** A new left click (not taken by a window, the death panel, or a ground item
   label) on a living monster's sprite or name plate area sets it as the *attack target*. The player
   walks toward it with the existing movement and path finder and, once its feet are within reach,
   stops, faces it and starts the plain swing (the same swing as Space: no gem, no mana). It keeps
   swinging whenever the swing is ready while the target lives and stays in reach, and walks after
   it again when it moves out of reach.
3. **Hold = name lock.** While the button stays down the target stays locked: moving the cursor off the
   monster does not change the target, and does not make the player walk to the cursor. Releasing the
   button clears the lock; the swing in progress finishes. A press on empty ground still sets the
   walking point exactly as today, and holding there still drags it with the cursor. A press on a
   different monster switches the target to it.
4. **Target ends.** The target is cleared when it dies, when the player dies, when a window takes the
   click, or when a new click lands on empty ground (walk) or on a ground item label (pick up).
5. **Shift.** While Shift is held, a left click or hold swings toward the cursor without walking and
   without a target: the player stands still, faces the cursor and swings each time the swing is ready.
   Shift + click on a monster out of reach swings at the air; a monster within the swing cone is hit as
   with Space.
6. **Space and the skill keys** keep working as they do; they cancel the attack target (they already
   call `aim()`, which clears the walking point).
7. The help text line at the top ("Left click (hold): move ...") says that a click on a monster attacks it
   and Shift holds the player in place.

# Out of scope
- Binding a skill to the left or right mouse button (only the plain swing is used), ranged "fire as soon
  as the target is in sight" (no ranged player skill is bound to a mouse button yet), attacking chests
  and barrels, a "Shift + move" key that moves without attacking.
- A new cursor look or a target outline.
- The Shift key binding screen entry (Shift is fixed).

# Acceptance criteria
- **AC1** `attack_click_start.png` / `attack_click_swing.png`: a Drowned stands 400 px from the player;
  the first shot is taken right after the click (the player walking, not yet swinging), the second at the
  first swing frame (the player in its attack pose, facing the Drowned, near it, not on top of it).
- **AC2** `notes.txt` logs the player-to-monster distance (feet to feet) at the first swing: it is
  at most the reach (unarmed 70 px) and at least 40 px ("started swing at 69.4 px, reach = 70.0,
  in reach = true"). The same is logged with the Driftwood Club equipped (reach 96 px).
- **AC3** Reach values logged next to the table values: unarmed 8 units, Driftwood Club 11 units,
  scale 8.7, results 69.6 and 95.7 px (within 0.5 px), with "equal = true".
- **AC4** `attack_hold`: with the button held, the cursor is moved 300 px away from the Drowned (onto empty
  ground) for 120 updates; `notes.txt` logs "target kept = true", the number of swings during those updates
  (at least 3; corrected 2026-11-19: the club's 690 ms attack fits only 2 swings in 60 updates), and "player walked toward cursor = false" (the player's position moved by less than 20 px
  after the first swing). After the Drowned dies it logs "target cleared = true" and the player stops
  swinging although the button is still held.
- **AC5** Releasing the button clears the lock: the log shows "target after release = none" and no new
  swing starts after the swing in progress ends.
- **AC6** `attack_shift`: Shift held, one click on empty ground 400 px away: `notes.txt` logs
  "moved = false" (position change under 2 px over 60 updates) and at least 2 swings; one screenshot
  (`attack_shift.png`) shows the player in its attack pose facing the cursor, with a Drowned that is
  out of reach untouched (full life). With the Drowned placed inside the swing cone and in reach, the log
  shows its life dropped.
- **AC7** A click on empty ground still walks: a click 300 px away logs the player arriving within
  6 px of it and no swing ("swings = 0"). A click taken by an open window (the inventory) neither walks
  nor sets a target.
- **AC8** Speed: during `attack_hold` the average frame time over 300 updates stays under 16.7 ms and no
  frame goes over 50 ms.
- **AC9** Earlier scenarios (`target_*`, `monster_packs`, `combat_*`, death screen, `life_bars`, flask and
  buff scenarios) still end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `attack_click`: wait for the zone. Place one idle-until-hit Drowned 400 px from the player on open
  ground (use `zone.isOpenGround`). Compute and log AC3. Simulate a click on the Drowned (set the mouse
  position over its sprite and press left, as the other scenarios do), shoot `attack_click_start`, run
  until the first swing, log the distance (AC2), shoot `attack_click_swing`. Release, kill the Drowned
  with a strike, repeat with the Driftwood Club equipped and log AC2 again. Then click empty ground
  300 px away and log AC7.
- `attack_hold`: place a Drowned with plenty of life (set high, not attacking) 150 px from the player,
  press and hold left on it, move the mouse 300 px away, run 120 updates logging swings and positions, then
  kill it and keep the button down 30 more updates (AC4), release (AC5). Log frame times over 300
  updates (AC8).
- `attack_shift`: hold Shift (through the same test key hook the scenarios use for keys), press left on
  empty ground 400 px away, run 60 updates, shoot `attack_shift`, log AC6; then place a Drowned in the
  cone and in reach, run 60 updates, log its life.

# Allowed differences
- Where exactly inside the monster's sprite the click counts (use its feet circle plus its sprite box).
- Reach uses the project's pixel scale (8.7 px per unit, unverified, rule R1), not the game's.
- The walk before the swing uses the project's path finder and speed.
- The swing animation and its timing stay as they are (plain swing, 833 ms unarmed, 690 ms club).
