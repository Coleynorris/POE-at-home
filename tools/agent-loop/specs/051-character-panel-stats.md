---
id: 051-character-panel-stats
title: The character panel shows offence and defence tabs with the full stat lists
todo_item: E06 Character panel with the full stat lists
reference: 051-character-panel-stats.md
scenarios: charpanel_values, charpanel_pictures, charpanel_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
`CharacterPanel` (key C) today shows the class, level, life, mana and the three attributes, and nothing else ("every
other stat stays internal"). After this item the panel has **two tabs under the attribute sheet, Offence and
Defence**, as in the game. Offence lists what the main attack does: damage per second, damage per use, chance to hit,
attacks per second, critical strike chance and multiplier, accuracy. Defence lists life, mana, armour with its
estimated physical damage reduction, evasion with its estimated chance to evade, and the four resistances with their
maximum. Every number is read from `Stats` / `Player` (no new rules), formatted the way the game does, and the scenario
logs each shown value next to the value in `Stats`.

# Scope
1. **Tab names and stat names from the game's tables** (reference F1, F2). Dump `characterpaneltabs` and
   `characterpanelstats` (already done on 2026-11-27: `lookup.py --dump characterpanelstats characterpaneltabs`; the
   agent re-dumps if missing). A small data file under `resources/` (e.g. `character_panel.txt`, one line per row:
   the tab, the table `Id`, the shown label, the format, the table row in a comment) lists the lines the panel shows,
   in order; the Java code does not hold the labels. The labels are the table's `Text` of the rows named in reference
   F3 (e.g. "Damage per Second", "Attacks per Second", "Armour", "Evasion Rating", "Fire Resistance").
2. **Two tabs.** A tab strip under the sheet header with "Offence" and "Defence" (the table's own tab names, rows 0
   and 1 of `characterpaneltabs`); the selected tab is drawn lit, the other dim; a click on a tab selects it, hover
   highlights it. Defence is shown when the panel opens (reference F2: the game opens on the last tab used; the
   default is **unverified**, an allowed difference). A click on a tab never moves the player (the panel already
   swallows clicks inside it). The tab strip uses the UI kit's pieces or the game's tab pieces (reference F6), with
   text at least 28 px high on the 1920×1080 screen.
3. **Offence tab lines**, in this order (reference F3): *Damage per Second*, *Damage per Use*, *Main Hand Chance to
   Hit*, *Attacks per Second*, *Main Hand Physical Damage* (min–max of one hit), *Main Hand Accuracy Rating*, *Main
   Hand Critical Strike Chance*, *Main Hand Critical Strike Multiplier*. The main skill is the skill on the first
   skill-bar slot (Heavy Strike when its gem is socketed) or the basic attack when there is none. Formulas
   (reference F4; the numbers are the project's, not new ones):
   - *Damage per Use* = average of the hit's min–max after the skill's damage multiplier and all `Stats`, times the
     critical factor `1 + chance × (multiplier − 1)`; the chance and multiplier are the player's real ones
     (`Stat.CRITICAL_STRIKE_CHANCE`, `Stat.CRITICAL_STRIKE_MULTIPLIER`, the weapon's critical chance, base multiplier
     150 %).
   - *Attacks per Second* = `Player.getAttacksPerSecond()` times the skill's attack speed change (the code in
     `ActiveSkill` line ~49 already does it).
   - *Damage per Second* = *Damage per Use* × *Attacks per Second* (hit chance is not part of it, reference F4).
   - *Chance to Hit* = `Defences.chanceToHit(player accuracy, evasion of a monster of the area level)` as a percent
     with no decimals, 5 % at least and 100 % at most; the monster is the level table's (R1: level L evasion). The
     area is the current zone's level (the Strand: 1); the scenario sets it.
   - Accuracy = the player's accuracy from `Stats`.
   All shown with the formats of reference F5: DPS and per-use with one decimal, attacks per second with two,
   percentages with no decimals except the critical chance (two decimals: "5.00%"), multiplier "+150%".
4. **Defence tab lines**, in this order: *Life*, *Mana*, *Armour*, *Estimated Physical Damage reduction*, *Evasion
   Rating*, *Estimated chance to Evade Attacks*, *Fire Resistance*, *Cold Resistance*, *Lightning Resistance*, *Chaos
   Resistance* (reference F3).
   - Life and mana are "current / maximum" as now, or the maximum alone (reference F5: the game shows the maximum);
     the agent says which.
   - Armour and evasion are `Player.getArmour()` / `getEvasion()`.
   - *Estimated Physical Damage reduction* = `Defences.armourReduction(armour, hit)` as a percent, where `hit` is the
     average physical damage of one hit of a normal monster of the area level (R1 level table `Damage` column ×
     the Drowned's 90 %, so 4.49 at level 1; reference F4 says the game uses an estimate of this kind, **unverified**
     which hit), capped at 90 %. With 0 armour it shows "0%".
   - *Estimated chance to Evade Attacks* = `1 − chanceToHit(monster accuracy of the area level, evasion)` as a
     percent, with the 5 % floor on the monster's chance to hit giving at most 95 %.
   - Resistances show the current value as a percent (a negative value in red, a value above the maximum in blue,
     reference F7) and, when it differs from 75, the maximum in brackets: "30% (75%)". The maximum is
     `Stat.MAXIMUM_*_RESISTANCE`. Act 1 characters start at 0 % in this project (the game's penalty is out of scope).
   - Colours: the resistance names use their element colours (fire red, cold blue, lightning yellow, chaos pink/
     purple); every other label is the normal text colour. The exact colours are free.
5. **The panel's size.** The panel grows downward to hold the longest tab (Defence, 10 lines at 28 px: the agent
   picks the line height, at least 34 px) and stays on the 1920×1080 screen when opened at its default place next to
   the inventory (the inventory panel and the world panel stay usable; the character panel opens on the left as now).
   The attribute sheet, the title bar, the close button and dragging by the title bar keep working. The
   tabs are drawn from pictures built once at construction (no per-frame image building).
6. **Live values.** The lines are recomputed every time the panel is drawn from the current `Stats` (cheap: no
   allocation of more than the strings); levelling up, equipping a weapon, putting on armour or drinking a flask
   changes the lines on the next frame.
7. **Test hooks.** For scenarios: open the panel on a given tab, read each line's label and shown text (a list of
   `(label, text)` pairs), set the area level used for the monster estimates, give the player a level, a weapon,
   body armour, resistances (a hook that adds a flat resistance modifier), and click a tab by coordinates.

# Out of scope
The Summary, Misc and Charges tabs and the rows for energy shield, ward, spells, off hand, block, suppression, stun,
ailments, minions and leech (not in Act 1's reach; the table rows are named in the reference so a later item can add
them); the "evasive monsters" hit chance; a hover tooltip on each line explaining the stat (the game has one: out
of scope); the resistance penalty by act; a scroll bar (the lists fit); a gamepad layout; saving the selected tab.

# Acceptance criteria
- **AC1** `charpanel_values` logs the data file's line list for each tab with its table row (`characterpanelstats`
  `Id`) and the table's `Text`, `equal = true` for every line (the shown label equals the table's `Text`), and the two
  tab names equal `characterpaneltabs` rows 0 and 1 (`Offence`, `Defence`). Offence has 8 lines, Defence has 10.
- **AC2** `charpanel_values` builds a level 5 Marauder (level set by the hook, Strength 32 / Dexterity 14 /
  Intelligence 14 plus whatever `Stats` gives at level 5) with the Driftwood Club (6–8 damage, 690 ms, critical 5 %,
  T:weapontypes r173) and Heavy Strike as the main skill, and logs, for every Offence line, `shown = "…"` next to the
  `Stats` / `Player` value it was built from and `equal = true`: *Attacks per Second* shows
  `1000 / 690 × (1 + Heavy Strike's attack speed change)` to two decimals (for the plain attack 1.45; Heavy Strike's
  −15 % gives 1.23, spec 028 / T:grantedeffectsperlevel r13218), *Critical Strike Chance* "5.00%" (plus any `Stats`
  bonus), *Critical Strike Multiplier* "+150%", the damage range equal to `getAttackMinDamage()`–`getAttackMaxDamage()`
  after the skill's multiplier (the scenario logs both).
- **AC3** `charpanel_values` logs the arithmetic of *Damage per Use* and *Damage per Second* for that player in one
  line each (`average hit × (1 + crit chance × (multiplier − 1))`, then `× attacks per second`), and the shown values
  equal the logged arithmetic to the shown decimal (`equal = true`). For the club at critical 5 % and multiplier 150 %
  with no other bonus the crit factor is 1.025; the scenario also logs the DPS with the weapon removed (the unarmed
  2–8 at 833 ms, T:characters r0, spec 008) and it is lower than with the club or equal only if the numbers say so (the
  agent logs both and `equal = true` against its own arithmetic).
- **AC4** `charpanel_values` logs *Chance to Hit* for the same player against a level 1 monster (R1 table: evasion 67)
  and a level 5 monster (evasion 144): the shown percent equals `round(100 × Defences.chanceToHit(accuracy,
  monster evasion))`, `equal = true`, the level 5 value lower than or equal to the level 1 value, and both in 5–100.
- **AC5** `charpanel_values` logs the Defence lines for the same player in a plain state and with a Plate Vest worn
  (armour 19–27 at its roll, T:armourtypes, base r1109 of `baseitemtypes`; the scenario sets the roll to 27 through
  the test hook or logs the actual roll): *Armour* shown equals `Player.getArmour()`; *Estimated Physical Damage
  reduction* shown equals `round(100 × armour / (armour + 5 × hit))` with the level 1 hit 4.49: for armour 27 that
  is 27 / (27 + 22.45) = 54.6 → "55%" (`equal = true`; the formula is spec 015's `Defences.armourReduction`); with no
  armour it shows "0%". The Plate Vest's −3 % movement speed is not a Defence line.
- **AC6** `charpanel_values` logs *Evasion Rating* shown equals `Player.getEvasion()` and *Estimated chance to Evade
  Attacks* equals `round(100 × (1 − Defences.chanceToHit(14, evasion)))` for a level 1 monster (accuracy 14, R1), and
  for a level 5 monster (accuracy 17); `equal = true`, never above 95.
- **AC7** `charpanel_values` logs the four resistance lines: all "0%" at the start; after the hook adds +30 % fire,
  +45 % cold, −20 % lightning and +80 % chaos, the shown values are "30%", "45%", "-20%" (flagged red:
  `red = true`) and `75%` for chaos shown as "75% (80%)"-style text only if the project's `Stats` keeps the uncapped
  value, otherwise the capped value; the agent logs what `Stats` keeps and what is shown, and the shown text equals
  the logged value (`equal = true`). The maximum (75) is read from `Stat.MAXIMUM_*_RESISTANCE`.
- **AC8** `charpanel_values` logs live updating: the lines are read, the player gains a level (Life, Mana, Accuracy,
  Evasion change), the club is equipped (Damage, DPS, APS change), a Plate Vest is put on (Armour and the reduction
  change) and the lines are read again after each step: the shown text changed in each case and equals the `Stats`
  value (`changed = true`, `equal = true`).
- **AC9** `charpanel_values` logs the tab handling: a click on the Offence tab (coordinates from the hook) selects it
  (`selected = Offence`), a click on the Defence tab selects it back, the player's position is unchanged by both clicks
  (`moved = false`), a click on the panel's title bar drag still moves the panel (`dragged = true`), and the close
  button still closes it (`open = false`).
- **AC10** `charpanel_pictures_offence.png` shows the panel open on the Offence tab for the level 5 Marauder with the
  Driftwood Club in the main hand and Heavy Strike on the skill bar: the sheet header (class "Marauder", "Level 5", the
  three attribute orbs) still draws as before, the tab strip shows Offence lit, and the eight lines show their labels
  at the left and values at the right in a readable column (text at least 28 px high); no line overlaps another or
  leaves the panel; the whole panel is inside the 1920×1080 frame. `charpanel_pictures_defence.png` shows the same
  panel on the Defence tab with the Plate Vest worn: ten lines, the four resistance names in their colours, the
  values equal to the AC5/AC6/AC7 values (`notes.txt` logs each picture's line texts).
- **AC11** `charpanel_pictures_resist.png` shows the Defence tab with the AC7 resistances: "-20%" for lightning in
  red, the others as logged. The inventory panel opened next to it is not covered and remains usable (the scenario
  logs `inventory open = true`, `overlap = false`).
- **AC12** Speed: `charpanel_frame_time` opens the panel and draws 300 updates with the tab switching every 30
  updates and the stats changing every 10 updates (equip, unequip, level gain): the average frame time stays under
  16.7 ms, no frame is over 50 ms, and the slowest frame is logged. Earlier scenarios (inventory, equip requirements,
  local modifiers, vendor buy and sell, stash, quest reward, key binding screen, the world panel) still end without
  an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `charpanel_values`: no picture. In The Twilight Strand, builds the players and items of AC1–AC8 through the hooks,
  logs every shown line next to its source value with `equal = true/false`, runs the tab and drag clicks of AC9;
  stop.
- `charpanel_pictures`: in The Twilight Strand with a level 5 Marauder: equip the club and socket Heavy Strike (the
  starting-kit helpers used by earlier scenarios), open the panel on Offence and shoot `charpanel_pictures_offence`,
  wear the Plate Vest and click the Defence tab and shoot `charpanel_pictures_defence`, add the resistances, open
  the inventory next to the panel and shoot `charpanel_pictures_resist`; log the line texts of each shot; stop.
- `charpanel_frame_time`: AC12; stop.

# Allowed differences
- The panel's exact size, the position of the tab strip, the line height, the tab art (the game's own tab pieces or the
  UI kit's buttons), colours, and fonts (the project's font, not Fontin).
- Which hit the armour estimate uses (reference F4 is **unverified**), as long as the formula is spec 015's and the
  numbers are logged; the exact accuracy bonus per level and Dexterity (the code's, from spec 008 and R2).
- Life and mana as "current / maximum" or as the maximum alone.
- The tab opened by default, and the panel not remembering its tab between openings.
- The names of the new classes, fields and the data file's format.
