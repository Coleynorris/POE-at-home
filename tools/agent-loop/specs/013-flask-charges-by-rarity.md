---
id: 013-flask-charges-by-rarity
title: Flasks fill by monster rarity (1, 3.5, 6, 11 charges), and the Act 1 flask list with the Quicksilver Flask
todo_item: B08 Flask charges by monster rarity and the Act 1 flask list
reference: 013-flask-charges-by-rarity.md
scenarios: flask_charges, flask_list
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Today every kill gives every flask a flat 3 whole charges (`ZoneScene.FLASK_CHARGES_PER_KILL`,
`Player.gainFlaskCharges(int)`, `Item.charges` is an `int`), and only two flask bases exist
(Small Life, Small Mana). In PoE 1 a kill gives every flask a number of charges that depends on the
monster's rarity, parts of a charge are kept but not shown, and the Act 1 flasks are the three
sizes of life and mana flask plus the Quicksilver Flask. Make the charges and the flask list match.

# Scope
1. **Charges by rarity.** A kill adds to every equipped flask: 1 charge for a normal monster,
   3.5 for a magic one, 6 for a rare one, 11 for a unique one (Hillock) (reference F1). The
   amount comes from a small table in code or a data file under `resources/`, keyed by `Rarity`,
   not an `if` chain at the kill. Remove the flat `FLASK_CHARGES_PER_KILL = 3`.
2. **Parts of a charge are kept.** `Item` holds charges as a `double` (capped at the flask's
   maximum). The whole number shown (tooltip "Currently has N Charges", the liquid level) is the
   floor of it. Spending a drink takes `chargesPerUse` exactly. Two magic kills (3.5 + 3.5) give 7
   whole charges.
3. **The flask list** as `ItemBase` entries with the numbers of reference F2 (name, life or mana
   per use, recovery seconds, maximum charges, charges per use): Small, Medium and Large Life Flask;
   Small, Medium and Large Mana Flask; Quicksilver Flask. Quicksilver has no life or mana: it
   shows "40% increased Movement Speed" and "Lasts 6.00 Seconds" in its tooltip, and drinking it
   spends its 30 charges and starts its 6 s recovery lock. **The movement-speed effect itself is
   TODO B09** (leave a comment where it goes); do not add it here.
4. **Pictures.** Medium/Large Life and Mana flasks need an inventory picture and a liquid/empty
   pair for the HUD like the small ones in `resources/poe/items`. Cut the real art
   (`ItemVisualIdentity` → `DDSFile`, reference F3) with the tools of `GAME_DATA.md`; the Quicksilver
   picture is `Art/2DItems/Flasks/sprint.dds`. For a base whose liquid/empty layers can't be made, reuse
   the small flask's pair and say so in the summary.
5. **Tooltip.** The flask tooltip (`ItemTooltip`) shows life/mana per use, the recovery time with two
   decimals ("Recovers 70 Life over 3.00 Seconds"), "Consumes N of M Charges on use", and the
   whole-number charges.
6. **Not here:** charges refilled in town (no town yet; leave a TODO comment in the right place), flask
   drops, flask modifiers.

# Out of scope
- The Quicksilver speed effect and the buff icon (B09), the starting kit (C03: the capture puts the
  Quicksilver Flask in slot 3 by itself), gaining charges from other sources, flask modifiers and quality.

# Acceptance criteria
- **AC1** `notes.txt` logs a table of the seven flasks with the values of reference F2 and
  `equal = true` for each field against the game's values (copied into the log from the code, next to
  the table values written in the scenario).
- **AC2** `notes.txt` logs the charges of an empty flask after one kill of each kind: normal 1, magic 3.5,
  rare 6, unique 11 (the exact value, one decimal), and the shown whole number (1, 3, 6, 11).
- **AC3** Parts are kept: after two magic kills the log shows 7.0 exact and 7 shown; after the flask
  is drunk the exact charges drop by exactly `chargesPerUse` (e.g. 21 → 14 for the Small Life Flask).
- **AC4** Charges never exceed the maximum: a full Small Life Flask (21) after a rare kill logs 21.
- **AC5** The kills in AC2 go through the real kill path of the scene (`ZoneScene.damage`) with monsters
  of each rarity (the unique is Hillock), not a direct call to `addCharges`.
- **AC6** `flask_list.png`: the HUD with a Quicksilver Flask in slot 3, the five slots visible, and the
  flask tooltip of the Quicksilver Flask open (name, "Recovers" line absent, 40% movement speed, 6.00 seconds,
  "Consumes 30 of 60 Charges on use", "Currently has N Charges") with the text readable.
- **AC7** `flask_list_inventory.png`: the inventory shows the Medium and Large life flasks and the
  Medium and Large mana flasks, each in 1×2 cells with its own picture (or the small flask's, said in
  the summary).
- **AC8** Drinking the Quicksilver Flask logs charges before/after (60 → 30), that it cannot be drunk again
  while its 6.00 s recovery runs (a second try logs `drunk = false`), and that life and mana are unchanged.
- **AC9** The earlier flask behaviour holds: drinking the Small Life Flask still gives 70 life over 3.00 s
  (the old `flask:` lines in `notes.txt` keep their numbers) and the liquid in the HUD flask drops and
  rises with the charges.
- **AC10** The average frame time over 300 updates with the tooltip open stays under 16.7 ms and no frame
  goes over 50 ms. Earlier scenarios still run to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `flask_charges`: wait for the zone. Set flask 1 (Small Life) to 0 charges and flask 3 to a Quicksilver
  Flask at 0 charges. Kill, through the scene's damage path, one normal Drowned, then log charges; empty
  again, one magic, log; empty, one rare, log; empty, Hillock, log (AC2, AC5). Then two magic kills in a
  row (AC3). Then fill flask 1 to 21 and kill a rare (AC4). Drink flask 1 and log 21 → 14 (AC3).
- `flask_list`: log the table of the seven flasks (AC1). Put the Quicksilver Flask in slot 3 with
  full charges, drink it twice (AC8), then open its tooltip by hovering the slot, wait ~10 updates, and
  shoot `flask_list`, keeping the frame-time sample of AC10 while the tooltip is open. Open the inventory with the
  four extra flasks placed in it and shoot `flask_list_inventory`. Stop.

# Allowed differences
- Fonts and tooltip frame art are the project's, not PoE's.
- Medium/Large pictures may be the small flask's if the real art can't be cut (say so).
- The charge amounts are not taken from a game table (reference F1 is from the wiki); a small
  mismatch in the way the wiki words it does not matter as long as the four numbers above hold.
