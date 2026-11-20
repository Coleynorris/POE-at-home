---
id: 012-death-screen
title: Death screen: a panel offers to resurrect at the checkpoint, and the player comes back with full life and the boss healed
todo_item: B06 Death screen and resurrection
reference: 012-death-screen.md
scenarios: death_screen, death_checkpoint, death_boss_heal
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Today the player lies dead for 3 s and then pops back at the zone spawn (`Player.isReadyToRespawn`,
`ZoneScene` ~line 199). In PoE 1 death shows a panel and waits for a choice. Build that panel, the
"Resurrect at Checkpoint" action, and the boss heal on the player's death. No experience is lost
in Acts 1 to 5.

# Scope
1. **Death state.** When the player dies the world keeps running and drawing, darkened (a black
   layer at about 50 % opacity over the world, not over the HUD). The automatic respawn after
   3 s is removed. Clicks on the panel never move the player or attack.
2. **Panel** at the top centre (reference F2): a stone frame about x 795–1125, y 209–363 on
   1920×1080, title "You have died!" in dim gold, then two stacked buttons, "RESURRECT IN TOWN"
   (top) and "RESURRECT AT CHECKPOINT" (bottom), gold small caps. Buttons are built from
   the game's `ButtonGeneric{Normal,Hover,Pressed}{Left,Middle,Right}` pieces (cut with
   `cut_ui_piece.py` into `resources/poe/ui/hud`), with a normal and a hover look. If the panel
   frame has no atlas piece (reference F8), draw a dark stone-coloured rectangle with a gold
   border and say so in the summary.
3. **Resurrect in Town** is shown greyed out and does nothing (the town does not exist yet;
   Z01-MAP will connect it). A click on it is ignored and logged.
4. **Resurrect at Checkpoint.** The player is placed at the checkpoint with full life and
   mana, flasks keep their charges, experience unchanged. The checkpoint is where the player
   entered the zone (the map spawn tile, `map.getSpawnX/Y`). Hillock's door is not a checkpoint
   yet (no door exists): leave a comment where it would go. Monsters stay where they are.
5. **Boss heals.** When the player dies, every living unique boss in the zone (Hillock) goes
   back to full life; if he was in the sword form at that moment he stays in it (do not
   restart the extract). The boss bar shows the full bar.
6. **Chat line.** A white line "<character name> has been slain." at about x 60, y 588 (game
   pixels), drawn while the panel shows. Use the character's name field if there is one, else
   "Exile".
7. **Experience.** Nothing is subtracted on death.

# Out of scope
- Leading to the town, the town itself, dying in towns, the death penalty of later acts,
  boss doors as checkpoints, hardcore, a scrolling chat log.
- Death sound or music.

# Acceptance criteria
- **AC1** `death_screen.png`: right after the player's death the panel shows at the top centre
  with the title "You have died!" and two buttons in the order town, checkpoint; the town button
  is greyed; the world behind is visibly darker than before; the body lies on the ground (death
  animation finished); the life orb is empty and the HUD is still drawn.
- **AC2** `death_screen_hover.png`: the mouse is over "Resurrect at Checkpoint": that button
  uses the hover look and the other keeps the normal look.
- **AC3** The chat line "<name> has been slain." is visible at the left, in white.
- **AC4** The panel stays up with no automatic respawn: `notes.txt` logs `dead after 10 s = true`
  and `panel still open = true` after 10 s of waiting.
- **AC5** `death_checkpoint.png`: after the click the panel is gone, the player stands at the
  entrance tile with a standing animation and the life orb is full; `notes.txt` logs life and
  mana before death, at death (0 life) and after (max), distance from the spawn point (≤ 5 px),
  and experience before and after (equal, "xp lost = 0").
- **AC6** Clicks while the panel is up: `notes.txt` logs "town click ignored = true" and that
  clicks on the panel moved the player 0 px and started no attack.
- **AC7** `death_boss_heal`: the player fights Hillock until he is at 50 % life or less, then
  dies; `notes.txt` logs Hillock's life at the moment of death (< maximum) and after it
  (= maximum), and `death_boss_heal.png` shows the full boss bar.
- **AC8** Older scenarios still run without a new exception and the average frame time is not
  worse by more than 1 ms.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `death_screen`: wait for the zone, log life, mana and experience, kill the player (set life to
  0 through the real damage path), wait until the death animation has ended, shoot
  `death_screen`; put the mouse on the checkpoint button, wait ~5 updates, shoot
  `death_screen_hover`; wait 10 s, log the two AC4 values; click the town button and log AC6.
- `death_checkpoint`: as above, move the player 600 px from the spawn first, then click the
  checkpoint button, wait ~10 updates, shoot `death_checkpoint`, log the AC5 values.
- `death_boss_heal`: put the player 300 px from Hillock, bring Hillock to 50 % life, kill the
  player, log Hillock's life, shoot `death_boss_heal`, click the checkpoint button, log his life
  again, stop.

# Allowed differences
- The font is the project's, not Fontin; the panel may be drawn from simple pieces if no atlas
  frame fits (say so).
- Panel position within about 30 px of the reference; the darkening strength within a wide range
  as long as it is clearly visible.
- The body's and the checkpoint's exact position (no real checkpoints yet).
