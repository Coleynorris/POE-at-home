---
id: 019-real-starting-kit
title: A new character starts with 3 Scrolls of Wisdom, flasks in slots 1, 2 and 5, no weapon, and a Driftwood Club on the ground
todo_item: C03 The real starting kit
reference: 019-real-starting-kit.md
scenarios: starting_kit_new_game, starting_kit_pickup, starting_kit_testing
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
A new PoE 1 character wakes on the beach with almost nothing: 3 Scrolls of Wisdom in the bag, a Small Life
Flask in flask slots 1 and 2, a Small Mana Flask in slot 5, no weapon and no gem. The class weapon lies on
the ground next to the start, with two linked sockets. Today `StartingKit.give` hands over a Driftwood
Club with two gems in it, three flasks, a Plate Vest and five gems. That becomes a testing kit behind a
key, and the real kit becomes the default.

# Scope
1. **The real kit.** `StartingKit` gets two parts:
   - `give(player)` (called by `ExileGame.initialize`): 3 Scrolls of Wisdom as one stack in the bag (the
     stack model of D05, `ItemBase.SCROLL_OF_WISDOM`, stack size 40), Small Life Flask in `FLASK_1` and
     `FLASK_2`, Small Mana Flask in `FLASK_5`; `FLASK_3` and `FLASK_4` empty; main hand empty; nothing else
     in the bag, no gems anywhere. The flasks start full of charges (as today).
   - `groundItems(player)` / a spawn step in `ZoneScene`: only when the zone is the first area of a new
     game (The Twilight Strand, `1_1_1`) and only the first time (the instance cache keeps it after that;
     a second visit must not add a second club): a Driftwood Club on the ground within 300 px of the
     spawn point (`map.getSpawnX/Y`), with **two linked red sockets**, both empty. The ground label shows
     its name like other ground items and it is picked up by the existing click-to-pick-up.
2. **Unarmed play.** With no weapon and no gem the player can still move and attack unarmed (B03/B04: 2–8
   damage, 833 ms), and the skill bar shows no skill gem without an exception. Equipping the club from
   the ground makes the attack use the club's values (6–8 damage, 690 ms) as today.
3. **The testing kit.** The old content (club with Heavy Strike + Added Fire Damage, three flasks, Plate
   Vest with four sockets, the five gems) moves to `StartingKit.giveTesting(player)`, run by a key
   (pick a key not used in `ExileGamePad`, add it to the key list in the debug help if there is one). It
   adds items on top of what the player has; pressing it twice does not duplicate the equipped club (it
   puts the second club in the bag).
4. **Capture compatibility.** Existing scenarios that rely on the old kit (equipped club, gems, vest) must
   still work: give them the testing kit at their start (one line in the scenario set-up, or a base
   class helper) rather than changing what they check. Say which scenarios needed this in the summary.
5. Heavy Strike is not given here: it is dropped by the Hungry Corpse (C04). Nothing is added for the
   corpse in this item.

# Out of scope
- The Dying Exile and the Hungry Corpse (C04); the Large Chest and Ruthless Support (C05); the character
  class choice; saving the kit (S01); a loading of the kit from a data file; new art (the Driftwood Club
  and the flask pictures already exist).

# Acceptance criteria
- **AC1** `starting_kit_new_game.png`: the first picture of a new game with the inventory open shows one
  stack of Scrolls of Wisdom with the count "3" in one cell, flasks in slots 1, 2 and 5 (life, life,
  mana), slots 3 and 4 empty, the weapon slot empty, and nothing else in the bag.
- **AC2** `notes.txt` of `starting_kit_new_game`: a line listing the equipment (`FLASK_1=Small Life Flask`,
  `FLASK_2=Small Life Flask`, `FLASK_3=empty`, `FLASK_4=empty`, `FLASK_5=Small Mana Flask`,
  `MAIN_HAND=empty`), the bag (`bag = [Scroll of Wisdom x3]`, one item), `gems anywhere = 0`, and the
  player's attack with bare hands: damage range 2–8 and 833 ms (equal to B03's values).
- **AC3** `starting_kit_new_game.png` (second frame, `starting_kit_ground.png`, inventory closed): the
  Driftwood Club lies on the ground with its name label, and `notes.txt` logs its distance from the
  player's feet: `distance = N px` with N ≤ 300 (and > 0), plus `ground items = 1`.
- **AC4** `notes.txt` of `starting_kit_pickup`: the club on the ground has `sockets = 2`, colours RED RED,
  `linked = true`, both gems null; after a click on it (the real click path) the player walks to it, the
  ground list is empty (`ground items = 0`), and the club is in the bag or on the cursor as the existing
  pick-up does (log which). Equipping it into `MAIN_HAND` logs the attack range 6–8 and 690 ms.
- **AC5** `notes.txt` of `starting_kit_pickup`: leaving the Strand for the test room and coming back within
  10 minutes (the D13 cache) logs `ground items = 0` after the club was picked up, and `ground items = 1`
  when it had not been picked up (two runs of the same step); a second new `ZoneScene` for the same
  instance never adds a second club.
- **AC6** `notes.txt` and `starting_kit_testing.png` of `starting_kit_testing`: after the testing key the
  equipment has the club with Heavy Strike and Added Fire Damage socketed and linked, `FLASK_3` filled, a
  Plate Vest with 4 sockets and five gems in the bag; pressing the key twice logs one equipped club and
  one in the bag (`equipped clubs = 1, bag clubs = 1`).
- **AC7** Speed: the average frame time over 300 updates in `starting_kit_new_game` stays under 16.7 ms
  and no frame goes over 50 ms. Earlier scenarios (inventory, flasks, socketing, currency, death screen,
  attack by clicking) still run to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `starting_kit_new_game`: no testing kit; open the inventory, shoot `starting_kit_new_game.png`; log AC2;
  close the inventory, shoot `starting_kit_ground.png` and log AC3; log frame times for AC7.
- `starting_kit_pickup`: log the ground club's sockets; click it through the real click path and log AC4;
  travel to the test room and back through the cache for AC5 (the second run leaves the club on the
  ground).
- `starting_kit_testing`: press the testing key once, shoot `starting_kit_testing.png` with the inventory
  open, log AC6, press it again and log the counts.

# Allowed differences
- The exact place of the club on the ground (any spot within 300 px of the spawn, not inside rock or
  water) and the name label's look (the existing one).
- The testing key can be any free key.
- The spawn position of the start is today's; PoE 1 puts the club roughly next to the waking character
  (reference: **unverified** exact offset).
