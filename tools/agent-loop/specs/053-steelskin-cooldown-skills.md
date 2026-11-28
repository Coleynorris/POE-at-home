---
id: 053-steelskin-cooldown-skills
title: Skills can have a cooldown with a sweep on the skill bar, and Steelskin absorbs damage
todo_item: F06 Skills with a cooldown, and Steelskin
reference: 053-steelskin-cooldown-skills.md
scenarios: steelskin_numbers, steelskin_use
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Two things the game does not have yet. (1) **Skills with a cooldown**: after a use the skill cannot be used again for
a time, and its icon on the skill bar shows a dark clockwise sweep that shrinks until the skill is ready. (2) **Steelskin**,
the Marauder's reward gem from "Breaking Some Eggs" (`GemType.STEELSKIN`): a guard skill that, for a short time,
absorbs part of the damage the player takes, up to a limit, and is then used up. Items F07, F08 and F13 reuse the
cooldown part, so build it as a general feature of skills, not as a Steelskin special case.

# Scope
1. **Cooldown on skills.** Add a per-level `Cooldown` (ms) and a cooldown group to the gem level data
   (`resources/gem_levels.txt`, `GemLevels`). A skill with a cooldown time `> 0` uses one `Engine.Cooldown` held by the
   player per skill (do not write a new timer class). While the cooldown runs, using the skill does nothing: no mana
   spent, no animation, and a short message "Skill is on cooldown" in the same place as the existing refusal lines
   ("Requires a Shield" and "Not enough mana"). Skills with `Cooldown` 0 behave as before. Steelskin's recharge does not
   run while its buff is up (see 3).
2. **The sweep.** A skill-bar slot whose skill is on cooldown draws a dark translucent clockwise sweep over its
   icon: full cover just after the use, none when ready (cover = remaining / total). When it becomes ready the
   slot flashes once (about 6 updates). Check the slot size and the HUD scale in `SkillBar`; do not move the bar. The remaining time in
   seconds with one decimal ("2.4") is shown on the slot while it runs, in the project's text size rules (at least 28 px is for panels, here use the
   existing small HUD font and keep it readable).
3. **Steelskin.** Gem `STEELSKIN("Steelskin", RED, ...)`, tags Spell, Buff, Instant, Duration, Guard, Cooldown (F1, F2),
   no cast time (instant: the player does not stop or play a swing; it can be used while walking), strength (red) gem,
   mana cost and absorb limit by gem level from F3. Use: spend the mana, start the cooldown (3.0 s), and give
   the player a guard buff that lasts 1.5 s. While it is up, **70 %** of each hit of damage the player takes
   (physical and elemental alike: F4) is absorbed, but the total absorbed over the buff's life is limited to the gem level's
   absorb limit (54 at level 1). The rest of each hit goes through the normal path (armour, life). When the limit is reached or
   the 1.5 s run out, the buff ends. **The cooldown does not recover while the guard buff is up** (F2: `display_this_skill_cooldown_does_not_recover_during_buff`),
   so the 3.0 s starts counting at the end of the buff. A new use while the buff is up is refused as "on cooldown".
4. **Where it enters the damage path.** Absorbing is done once, in the one place where the player's damage after
   armour is applied to life (`Player.takeDamage` or the code before it: find it; do not add a second path), and shows a
   floating number for the absorbed part in a distinct colour (blue-grey) beside the normal red one if any life was lost.
5. **The buff icon.** The guard shows in the buff icons at the top left (the existing `Buff` class) with the game's
   icon `Art/2DArt/BuffIcons/QuickGuard.dds` (cut it with the scripts of GAME_DATA.md into `resources/poe/`; if it cannot be
   found use the gem's own item icon and say so), and the time left under it.
6. **Obtaining it.** The gem is already a reward in `resources/quest_rewards.txt` (T:questrewards r48). Check that the reward
   window gives a working gem with the right icon, level 1, and that it can be socketed and put on the skill bar like the other
   active gems. The gem requires player level 4 (F3): below it the existing "level requirement" refusal applies.
7. **Tooltip.** The gem's tooltip shows: Cooldown Time `3.00 sec`, Cost `4 Mana`, "Absorbs 70% of damage taken, up to 54", Lasts 1.50
   seconds (**wording unverified**, F5), the player level requirement; and the level 4 values (6 mana, limit 109)
   after the gem is raised. Reuse the existing tooltip lines; do not rebuild the tooltip.

# Out of scope
- Other guard skills and the "shares a cooldown with other Guard skills" rule beyond storing the cooldown group number (10)
  in the data: only one guard skill exists now.
- Stored uses above 1 (the `Cooldown` class supports them, but no gem in this item needs them).
- The bleeding immunity line of Steelskin (F2) (nothing applies bleeding to the player yet).
- Cooldown recovery stats from items or the tree, and cooldown on supports.
- Real art for the guard effect around the player (a plain tinted ring or nothing is enough: F17 does effect art).

# Acceptance criteria
- **AC1** `steelskin_numbers` logs, for gem levels 1 to 4, one line each with: mana cost, cooldown ms, absorb limit, player
  level requirement, "equal = true". Expected: 4 / 3000 / 54 / 4; 5 / 3000 / 66 / 6; 5 / 3000 / 86 / 9; 6 / 3000 / 109 / 12 (F3).
  It also logs the buff duration 1500 ms and the absorbed share 70.
- **AC2** `notes.txt` logs a guard test with the level 1 gem: a hit of 20 damage (after armour) taken while the guard is up
  takes the player's life down by 6 (30 % of 20) and the guard's remaining absorb limit from 54 to 40 (14 absorbed);
  a second hit of 100 damage: absorbed 40 (the rest of the limit, not 70), life lost 60, and "guard ended = true".
  A hit taken 60 updates after the use with no more than the limit: absorbed share 70 %. A hit taken after the guard has ended: no absorb.
- **AC3** `notes.txt` logs the cooldown with fake time (updates ticked by the scenario): use at update 0 (mana spent = 4, "used = true"),
  a second use at update 30 is refused ("used = false", mana unchanged, message "Skill is on cooldown"). The buff lasts 90 updates (1.5 s)
  and, because the cooldown does not recover during the buff, the skill is ready only 90 + 180 = 270 updates after the use (±2):
  logs "ready at update N" with N within 268 to 272, "used at 271 = true".
- **AC4** Other skills are not changed: Heavy Strike, Ground Slam, Shield Crush and Fireball logged as `cooldown = 0`, used twice in a row
  with the existing result and no "on cooldown" message.
- **AC5** `steelskin_use_ready.png` and `steelskin_use_active.png`: the skill bar with Steelskin in a slot, ready (no sweep), and 60 updates after
  the use: the slot shows a dark sweep clockwise that has not covered the whole icon with the seconds remaining; the buff icon at the top left
  shows Steelskin's picture with "1" under it (1.5 s rounded up as the buff icons do); a ring or tint around the player is optional.
- **AC6** `steelskin_use_cooldown.png`: 120 updates after the use (the buff has ended, 30 updates of the 180 ran): the sweep on the slot is
  `1 − 30/180` ≈ 83 % covered and shows about "2.5" seconds; the buff icon is gone. The notes log the sweep fraction used for drawing (0.83 ± 0.03).
- **AC7** `steelskin_hit.png`: a Drowned hits the player while the guard is up: the floating number of the absorbed part shows in its own colour
  next to the life damage (or alone when everything is absorbed). The notes log the Drowned's hit, absorbed part, and life lost.
- **AC8** `steelskin_tooltip.png` (level 1) and `steelskin_tooltip_l4.png` show the lines of Scope 7 with the right numbers (4 and 54, 6 and 109).
- **AC9** `notes.txt` logs "level too low" (the gem used by a player of level 3): refused, no mana spent. The same player at level 4: used.
- **AC10** Speed: during `steelskin_use` the average frame time over 300 updates stays under 16.7 ms and no frame takes more than 50 ms while the skill is
  used 5 times in a row (waiting out each cooldown) with 8 Drowned around.
- **AC11** Earlier scenarios (at least `cooldown_unit`, `cooldown_in_game` and the Heavy Strike, Ground Slam and Shield Crush ones) still run and end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `steelskin_numbers`: no world screenshot needed for the logs. Build the gem at levels 1 to 4, log AC1; do the guard test of AC2 on a
  `Player` directly; the cooldown timing of AC3 by ticking updates; the other skills of AC4; the level check of AC9. Then open the inventory with the gem hovered
  and shoot `steelskin_tooltip`, raise it to level 4 and shoot `steelskin_tooltip_l4`.
- `steelskin_use`: in The Twilight Strand, Marauder at level 4 or more with Steelskin on the skill bar and Heavy Strike next to it. Shoot
  `steelskin_use_ready`; use the skill; 60 updates later shoot `steelskin_use_active`; then put a Drowned in reach, let it hit once and shoot `steelskin_hit` right
  after the hit; wait until update 120 after the use and shoot `steelskin_use_cooldown`. Log the numbers named in AC5 to AC7. Then do the speed run of AC10.

# Allowed differences
- The sweep's exact look (colour, opacity, the flash) and the "Skill is on cooldown" wording are the project's; PoE shows a clock-style sweep on the icon and plays a sound (no sound exists yet: S03).
- The guard has no special effect art on the character.
- Whether the absorb limit's table value is applied per use or per hit is **unverified** (reference F4): this spec applies it to the total over one use.
