---
id: 036-town-npcs-placed
title: Nessa, Tarkleigh and Bestel stand in Lioneye's Watch and can be talked to
todo_item: Z01-NPC Nessa, Tarkleigh and Bestel stand in town and can be talked to
reference: 036-town-npcs-placed.md
scenarios: town_npcs_placed, town_npc_talk, town_enemy_at_the_gate
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The three people of the town are in Lioneye's Watch, at the places the overlay screenshot marked
(`npc.nessa`, `npc.bestel`, `npc.tarkleigh` in `resources/maps/lioneyes_watch.properties`), drawn with their own
sprites (M01), named when hovered, and a click walks the player to them and opens their talk list (D02, D03).
The whole first quest of the game works from end to end: kill Hillock, walk into the town, take the reward from
Tarkleigh (D04), and the journal reads "Quest Complete".

# Scope
1. **Place the NPCs from the map's marks.** When a zone is built (`ZoneScene.placeNpcs`), besides the existing
   `npcs` property (offsets from the spawn, used by the Strand for the Dying Exile), read the keys
   `npc.<name>=<x>,<y>` of the map's `.properties` (world pixels, absolute) and make an `Npc` for each, with the
   game's id: `npc.nessa` -> `Metadata/NPC/Act1/Nessa`, `npc.tarkleigh` -> `Metadata/NPC/Act1/Tarkleigh`,
   `npc.bestel` -> `Metadata/NPC/Act1/Bestel` (T:npcs r1, r0, r2). Reuse `openGroundNear` so each stands on open
   ground with room for the body, and log how far each was moved (0 is the normal case: the marks were already
   nudged to open ground). `npc.*` keys for an NPC the game has no id for are ignored with a log line, not an error.
   The Strand's Dying Exile and every other map are unchanged.
2. **They are part of the instance.** The NPCs belong to the zone instance (as the Exile does): coming back to
   the town within the cache time shows the same three NPCs, and none is made twice (`npcs.size() == 3` after a
   second visit). They are drawn depth-sorted with the player, with name labels, with the M01 sprites (no
   placeholder, no brown tint: `usesPlaceholder() == false`).
3. **Talking.** Hover brightens the label and a click walks the player into talking range and opens the NPC
   list (existing `startTalk` / `NpcTalkPanel`; do not rewrite them). In town, with skills off (Z01-MAP), a click
   on an NPC must still walk and talk, and must not cast. Walking to an NPC must stop at talking range, not
   inside the sprite; the path must reach each of the three from the arrival point (log `reachable = true`).
4. **Who says what.** Check in a scenario that each NPC's list is the one from the data (`NpcTalk`, T:npctalk
   rows for that NPC): Tarkleigh's first list shows "Introduction" and not the "Hillock Reward" row until
   Hillock is dead and the town is visited; Nessa's and Bestel's lists open without an exception and are not
   empty. (The content of the lists belongs to D03; here only that the right NPC's list opens.)
5. **The quest run.** `Visited-1_town` is set on arrival (Z01-MAP already does it), `a1q1-SeenHillock` /
   `a1q1-KilledHillock` by the Strand (C06). After the player arrives in the town with Hillock dead, Tarkleigh's
   list gets the reward row; choosing it opens the reward window (D04); taking Molten Strike (or any available
   gem) sets `a1q1-QuestRewardTaken` and the journal text becomes that of T:queststates r0.
6. **Nothing else changes.** No new NPC art, no shop windows (D07, D10, D11 are later), no stash, no waypoint
   panel, no quest items from other NPCs.
7. **Scenarios** `town_npcs_placed`, `town_npc_talk`, `town_enemy_at_the_gate` in
   `src/Exile/CaptureScenarios.java`.

# Out of scope
- Shops, gambling, respec, "Purchase Items" / "Sell Items" windows (D06-D11 and later): their rows may be in the
  list, they are not made to work here.
- Walking around, gestures, speech sound, the Dying Exile, Captain Fairgraves, the Doorman.
- Moving the marks, changing the town's map, adding decorations around the NPCs.
- Quest rewards other than `a1q1`.

# Acceptance criteria
- **AC1** `notes.txt` of `town_npcs_placed` logs, for each of Nessa, Tarkleigh and Bestel: id, name, mark position,
  placed position, distance moved (at most 100 px), `walkable = true`, `usesPlaceholder = false`; and
  `npcs in town = 3`, `npcs in strand = 1` (the Dying Exile only).
- **AC2** `town_npcs_placed.png`: the camera on the town's NPC area shows Nessa and Bestel close together
  (`distance Nessa-Bestel` logged, under 400 px, as in the overlay) and, in a second shot
  `town_npcs_tarkleigh.png`, Tarkleigh apart from them. Each NPC is drawn with its own figure (a woman for Nessa,
  two different men for Tarkleigh and Bestel), standing on the ground, feet not in rock or water, each with its
  name label above the head and the label not overlapping the sprite.
- **AC3** `town_npc_talk.png` and notes: with the mouse over Tarkleigh, the label is brighter (log: hovered = the
  NPC's name); a simulated click on him from 600 px away makes the player walk and then opens the list. Logged:
  the distance when the list opens (at most the talking range of `ZoneScene.TALK_RANGE`), `talk panel open = true`,
  `npc = Tarkleigh`, and the visible option names. The screenshot shows the NPC list with his name, the player
  next to him.
- **AC4** The same for Nessa and Bestel (two more shots, `town_npc_talk_nessa.png`, `town_npc_talk_bestel.png`,
  or one picture each in the notes): the list opens with the right name on it and at least one option.
- **AC5** Town rules still hold while talking: with a skill bound and the mouse over an NPC, the click does not
  cast (`skill use in town = refused`, mana unchanged) and does open the list. A click on open ground still moves
  the player (`moved = true`).
- **AC6** `town_enemy_at_the_gate` logs, in order, with the flag set and the journal text for `a1q1` after each
  step: Hillock seen (in the Strand), Hillock killed, entering the town through the exit, talking to Tarkleigh
  ("Hillock Reward" absent before the town visit, present after), opening the reward window, taking one gem
  (inventory gem count +1), the flag `a1q1-QuestRewardTaken` set, and the final journal text equal to T:queststates
  r0 word for word. Final line: `enemy at the gate = complete`.
- **AC7** `town_enemy_at_the_gate.png` (shot at the reward window or just after taking the gem, in town) and
  `town_enemy_at_the_gate_journal.png` (journal panel or tracker showing "Quest Complete"). The HUD is intact in
  both.
- **AC8** Returning to the town (leave through the Coast exit "not built yet" does not leave; use the cache test of
  the existing scenarios: Strand -> town -> test room or Strand's back door is closed, so re-enter by the debug
  hook as `town_rules` does) logs `same instance = true` and `npcs in town = 3` (no doubles), and the three NPCs
  keep their positions.
- **AC9** Speed: with the three NPCs on screen, the average frame time over 300 updates stays under 16.7 ms and no
  frame is over 50 ms; building the town with its NPCs causes no game-thread frame over 100 ms (logged).
- **AC10** Earlier scenarios (at least `npc_menu`, `npc_sprites_in_zone`, `dying_exile`, `town_arrival`,
  `town_rules`, `reward_window_panel`, `zone_exit_travel`) still end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `town_npcs_placed`: load the town (as `town_arrival` does), log AC1 values, put the camera on Nessa and Bestel
  and shoot `town_npcs_placed.png`, then on Tarkleigh and shoot `town_npcs_tarkleigh.png`; log the frame-time
  statistics of 300 updates with the three on screen (AC9); stop.
- `town_npc_talk`: in the town, for each of Tarkleigh, Nessa, Bestel in turn: place the player about 600 px away
  on open ground, move the mouse onto the NPC (log the hover), click, wait until the list opens (at most 600
  updates), log AC3 values and shoot `town_npc_talk.png` (Tarkleigh) and the other two; close with Escape. Then
  do the AC5 cast-and-click test; stop.
- `town_enemy_at_the_gate`: start in the Strand; move the player within 1400 px of Hillock (flag seen), kill him
  (as `zone_exit_travel` does), take the exit to the town, log each AC6 step, talk to Tarkleigh and open the
  reward, take a gem, shoot AC7's two pictures, log the final lines; stop.

# Allowed differences
- The NPCs' positions come from the traced overlay's marks and may differ from the game by a few tiles; Tarkleigh's
  "raised ground" is not reproduced (the town has no heights).
- Idle loops only; the people do not turn to the player.
- The lists' texts are those of D03; wording and ordering follow the table, not the wiki.
- The town has no decorations around the NPCs (stalls, fires) and no town lighting.
