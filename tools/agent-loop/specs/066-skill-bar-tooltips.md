---
id: 066-skill-bar-tooltips
title: Skill bar tooltips show the skill's description and the numbers of the skill as supported
todo_item: G04 Skill tooltips on the skill bar
reference: 066-skill-bar-tooltips.md
scenarios: skill_tooltip_heavy_strike, skill_tooltip_numbers, skill_tooltip_frame_time
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Hovering a skill slot of the skill bar shows a box like the gem's tooltip, but with the numbers
of the skill as the player has it now (weapon and linked supports applied). `ItemTooltip.drawSkill`
already draws the tags line, level, requirements, cost, speed, damage and the support lines. What
is missing is the **description** (the game's own text under the numbers, as the gem's tooltip
has for most skills), a check that every skill the player can bind shows all the parts the TODO
lists, and a clear separation of the "skill as supported" numbers from the gem's base numbers.

# Scope
1. **Description line(s).** Every skill tooltip of the skill bar ends its white lines (before the
   blue support lines) with the skill's description from the game: `T:activeskills` `Description`
   (rows in the reference), wrapped to lines of at most about 68 characters like the gem
   tooltips (`GemType.wrapped`). Skills whose gem tooltip already ends with a description
   constant (Decoy Totem, Shield Charge, Leap Slam, Vitality, Enduring Cry, Intimidating Cry)
   must not show it twice. For the others (Heavy Strike, Ground Slam, Molten Strike, Vigilant
   Strike, Steelskin, Shield Crush, Fireball) add the description text to `GemType` as a
   constant or data value, copied from the table row named in the reference.
2. **Same description in the gem tooltip.** The gem's own tooltip (`GemType.describe`) shows the
   same description for those skills, so both tooltips agree.
3. **All parts present.** For every skill type the player can have in scope, the bar tooltip
   has: the name in the header, the tags line, the level, the requirements line, the cost
   (or mana reserved for an aura), the attack or cast time, the damage line (not for totems,
   auras, warcries), the description, and the support lines under the separator. Where a part is
   already there, leave it.
4. **Numbers as supported.** The cost, speed and damage shown are the ones of `Skill.computeStats`
   (the weapon in hand, each linked support applied), as today. The cost with Ruthless linked
   to Heavy Strike at level 1 reads `7 x 1.2 = 8.4` shown as 8 (rounding as `SkillStats.costText`
   already does).
5. **Placement.** The box stays inside the screen, left of the mouse, and does not hide the
   slot it describes beyond what exists today.

# Out of scope
- Flask and buff tooltips, the passive tree, new skills or new supports.
- Changing any skill's numbers. This item adds text only.
- Tooltips for the skills' keybind edit screen.

# Acceptance criteria
- **AC1** `skill_tooltip_heavy_strike.png`: Heavy Strike in slot 1 with Ruthless Support linked,
  mouse on the slot. The box shows, top to bottom: header "Heavy Strike", the tags line
  (Attack, Melee, Strike), "Level: 1", a "Requires ..." line, "Cost: 8 Mana", "Attacks per
  Second: N.NN", "Damage: A-B", the description "Attacks enemies with a forceful blow. Requires
  a Mace, Sceptre, Axe, Sword or Staff." (T:activeskills r189), then a separator and the blue
  lines "Supported by: Ruthless Support" and "Ruthless Blow in 3 uses".
- **AC2** `notes.txt` of `skill_tooltip_heavy_strike` logs the shown mana cost (`cost shown = 8`),
  the cost without Ruthless (7), the attacks per second with and without Ruthless, the damage
  range shown, and the full list of tooltip lines in order.
- **AC3** `skill_tooltip_numbers` logs, for each of Heavy Strike, Ground Slam, Molten Strike,
  Vigilant Strike, Shield Crush, Shield Charge, Leap Slam, Steelskin, Decoy Totem, Vitality,
  Enduring Cry, Intimidating Cry and Fireball (one skill at a time on the bar, level 1): the lines
  of its bar tooltip and, per skill, `description present = true`, `description lines = N`,
  `duplicate description = false`, and `matches table row = true` (the text, joined, equals the
  `Description` of the row named in the reference).
- **AC4** For the same skills `notes.txt` logs `gem tooltip description == bar tooltip description
  = true`.
- **AC5** Changing the weapon changes the shown damage: in the same scenario, Heavy Strike's damage
  line with the unarmed Marauder and with the Driftwood Club differ, and both equal the
  damage `Skill.computeStats` gives (logged side by side, `equal = true`).
- **AC6** One screenshot of a tall tooltip (Warcry or Shield Charge, with the description wrapped
  on three lines or more) shows the box fully inside the 1920x1080 screen and no text running
  out of the frame; the logged box rectangle is inside the screen.
- **AC7** Speed: the average frame time over 300 updates while the mouse rests on a skill slot
  stays under 16.7 ms and no frame is over 50 ms (logged: average, slowest).
- **AC8** Earlier scenarios (the gem tooltip ones, `splash_lifetap_tooltip`, `flamewood_tooltip`,
  the inventory ones) still run to their end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `skill_tooltip_heavy_strike`: new character in The Twilight Strand, Marauder with the club,
  Heavy Strike and Ruthless Support socketed and linked; wait for the zone; move the mouse onto
  slot 1; wait ~10 updates; shoot `skill_tooltip_heavy_strike.png`; log AC2; then unlink Ruthless,
  log the cost (7) and the attacks per second again; stop.
- `skill_tooltip_numbers`: for each skill in AC3, give the player that gem (testing kit),
  bind it to slot 1, build the tooltip lines without drawing (or draw and read the lines),
  log AC3 and AC4; swap the weapon for AC5; for AC6 hover Shield Charge (or a warcry) and
  shoot `skill_tooltip_tall.png`, log the box rectangle; stop.
- `skill_tooltip_frame_time`: with the Heavy Strike setup, rest the mouse on the slot, run 300
  updates, log the average and slowest frame; stop.

# Allowed differences
- Description wording for skills the tables only give a short text for is the table's text, not
  the wiki's longer text.
- Line spacing, font and box art are the project's (the same as the gem tooltip).
- Whether the real game prints the description above or below the stat lines is **unverified**
  (see the reference); keep the project's gem tooltip order.
