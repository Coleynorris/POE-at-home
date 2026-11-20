---
id: 023-chests-barrels-ruthless
title: Chests and barrels can be opened or broken, and the Large Chest holds Ruthless Support
todo_item: C05 Chests and barrels, and the Large Chest with the first support gem
reference: 023-chests-barrels-ruthless.md
scenarios: barrel_break, large_chest_open, ruthless_cost
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Add breakable containers to The Twilight Strand. Barrels break when hit and may drop an item. A Large Chest
half way along the beach opens when clicked (once only) and drops the Marauder's first support gem,
Ruthless Support. Ruthless Support must work when linked: it raises the skill's mana cost, and every third
melee attack is a ruthless blow.

# Scope
1. **A container class** (`Container`, or `Chest` plus `Barrel`): an actor with a name, a state
   `CLOSED / OPEN` (chest) or `INTACT / BROKEN` (barrel), life for barrels, a picture per state, a drop list
   and a clickable area. Built through the same placement path as `Npc` and `Decoration` (the map's `.objects`
   or its properties). A broken barrel or an open chest stays that way when the area comes back from
   `InstanceCache` (D13).
2. **Barrels.** The existing sprite `barrel_damaged_v01_01_120` (`Barrel1old`, T:chests r8, `Id`
   `Metadata/Chests/Barrel1old`, `Name` "Barrel") becomes a real barrel. It blocks movement while intact (its
   footprint is already in `resources/poe/doodads/beach/sprites.txt`), takes a hit from the player's melee
   attack or a projectile through the damage path of B02, **breaks on the first hit**, and is replaced by a
   broken picture (placeholder allowed: a flat debris shape, or the picture darker and squashed; say which)
   that no longer blocks. The drop is one roll of 15 % for one ground item (an item from the existing
   `ItemGenerator` at area level 1, or a Scroll of Wisdom), logged. Every other sprite of the map's
   `.objects` whose name starts with `barrel_` becomes a barrel the same way. Monsters do not attack barrels.
3. **The Large Chest.** T:chests r39, `Id` `Metadata/Chests/CopperChestEpic3`, `Name` "Large Chest". One chest
   is placed about half way along the beach route from the spawn to the exit (between 35 % and 65 % of the
   route's length, on free ground). Placeholder art is allowed (a brown box, closed and open), with a white
   name label "Large Chest" while the mouse is over it, as the NPC label of D02.
4. **Opening.** Clicking a chest uses the click path of B04/D02: walk next to it (within 60 px), then open it
   in place: the open picture shows and its items drop as ground items within 80 px. It cannot be opened
   again (clicking an open chest does nothing, no second drop). The Large Chest drops exactly **one**
   `Ruthless Support` gem (Marauder: T:characters r0 `StartSupportGem` → T:skillgems r340, `GemType.RUTHLESS`,
   red support, level 1); extra random items are allowed if logged.
5. **Ruthless Support in the game.** Add `GemType.RUTHLESS` ("Ruthless Support", `SocketColour.RED`, cost
   multiplier 120 % from T:grantedeffectsperlevel r51130, supports melee attacks: `AllowedActiveSkillTypes`
   MeleeSingleTarget and Slam; excluded Channel, NoRuthless, Triggered, as T:grantedeffects r8769) and a
   `SupportedSkill` subclass for it:
   - mana cost 120 %: Heavy Strike at level 1 costs 7 × 1.2 = 8.4, **shown as 8** (the rounding rule is
     **UNVERIFIED**: use `Math.round`, log the exact and the shown value);
   - a counter per player and linked skill: every third use is a **ruthless blow**. Its numbers (the damage
     multiplier, and the matching effect on bleed and stun) are on the `SupportRuthless` stat rows of
     T:grantedeffectstatsetsperlevel (level 1; look them up with `lookup.py`, `--dump` the table if it is not
     there). Use them and write them in the reference file. If a number is not in the tables, say so in the
     summary and use the wiki value (W:Ruthless_Support) marked **unverified**;
   - the counter resets when the support is unlinked or the player changes skill (log it);
   - a skill the support cannot link to (Fireball) refuses it, as the other supports do.
6. **Pickup.** The dropped gem is picked up with a click like the Heavy Strike gem of C04 and can be socketed
   in the existing UI.
7. **Test hook**: scenarios can place a barrel and a chest next to the player and click them through the real
   click path.

# Out of scope
- Other containers (boulders r20–25, cairns r26–34, urns r86–90, trunks), loot tables beyond the Large Chest,
  other classes' support gems (Marauder only, OD11), the real art and animation of barrels and chests, sounds,
  bleed from Ruthless on monsters (the bleed system may not exist: only log the damage multiplier), locked
  chests, the stash and vendors.

# Acceptance criteria
- **AC1** `barrel_break_1.png` shows an intact barrel with the player 100 px from it; `barrel_break_2.png`
  shows the same spot after one hit: the broken picture. `notes.txt` logs `barrel hits to break = 1`,
  `blocks movement before = true`, `blocks movement after = false`.
- **AC2** `notes.txt` of `barrel_break` logs the drop roll over 200 barrels built and broken in the update
  loop: `items dropped` between 15 and 45 (15 % with a wide margin) and `exceptions = 0`.
- **AC3** `large_chest_open_1.png`: the closed Large Chest with its label "Large Chest" and the player next to
  it. `notes.txt` logs its id `Metadata/Chests/CopperChestEpic3`, its place along the beach route as a share
  (0.35–0.65) and `state = CLOSED`.
- **AC4** `large_chest_open_2.png`: the chest open and a ground label "Ruthless Support" within 80 px.
  `notes.txt` logs `state = OPEN`, `gems dropped = 1`, the gem name, `support = true`, colour red, cost
  multiplier 120.
- **AC5** `notes.txt` logs `chest opened twice = no second drop` (`gems dropped = 1` after a second click).
  After leaving the area and coming back within 10 minutes (fake clock as in the D13 test) the chest is still
  open and `gems dropped = 1`.
- **AC6** `notes.txt` of `ruthless_cost` logs Heavy Strike's mana cost alone `7`, linked with Ruthless
  `8.4 exact, 8 shown`, and `link refused = true` for Ruthless on Fireball.
- **AC7** `notes.txt` of `ruthless_cost` logs, for 9 uses of the linked skill, the uses that were ruthless
  blows (`3, 6, 9`), the damage multiplier used with the table row it came from, and `counter after unlink = 0`.
  `ruthless_cost.png` shows the skill bar or tooltip with the cost shown as 8.
- **AC8** Speed: the average frame time over 300 updates with 20 barrels and the chest in view stays under
  16.7 ms and no frame goes over 50 ms. Earlier scenarios (exile scene, NPC talk, starting kit, attack by
  clicking, death screen) still run to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `barrel_break`: the player 100 px from the beach barrel; shoot `barrel_break_1.png`; attack it with the real
  attack path; shoot `barrel_break_2.png`; then build and break 200 barrels; log AC1, AC2 and frame times.
- `large_chest_open`: new game, the player 150 px from the chest, mouse over it; shoot
  `large_chest_open_1.png`; click it through the real click path; shoot `large_chest_open_2.png`; click it
  again; do the cache round trip; log AC3 to AC5.
- `ruthless_cost`: give the player Heavy Strike and Ruthless Support, log the cost, link and unlink, use the
  skill 9 times on a dummy monster, log AC6 and AC7, shoot `ruthless_cost.png`.

# Allowed differences
- Placeholder art for the chest and the broken barrel, the chest's exact spot within the range above, the label
  font, and the barrel's drop (any item) as long as it is one item at about 15 %.
- A shown cost of 8 (rounded) is expected; 9 is allowed only if the summary names the rule used.
