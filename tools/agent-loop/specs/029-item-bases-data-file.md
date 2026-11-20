---
id: 029-item-bases-data-file
title: Item bases of Act 1 are read from a data file made from the game's tables, with real damage, armour and requirements
todo_item: E01 All Act 1 item bases with their real numbers
reference: 029-item-bases-data-file.md
scenarios: item_bases_numbers, item_bases_tooltips, item_bases_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
First slice of E01, taken because F03 (Shield Crush) needs real shield bases and the next steps (E02 modifiers, E04
drops, E05 requirements) need every base with its numbers. Today `ItemBase` holds 11 hand-typed gear bases (three
weapons, no numbers on armour). After this item a data file `resources/item_bases.txt`, written by a small export
script from the dumped tables, holds every Act 1 gear base (`DropLevel` 1 to 13) of the classes below with its
real numbers, a loader gives them to the game, and tooltips show them. Nothing about drops, modifiers or new art.

# Scope
1. **The export script.** `tools/export_item_bases.py` (in the repo's `tools` folder; it may call
   `C:/Projects/poe-extract/scripts/lookup.py`'s code or read the JSON tables in
   `C:\Projects\poe-extract\out\tables\data\` directly). It writes `resources/item_bases.txt`, one line per base,
   with a comment header naming the tables. The data file is committed; the script is run once by the agent
   (say the command in the summary). Item classes kept (T:baseitemtypes `ItemClassesKey`): One Hand Sword,
   Thrusting One Hand Sword, One Hand Axe, One Hand Mace, Dagger, Claw, Sceptre, Wand, Bow, Staff, Warstaff,
   Two Hand Sword, Two Hand Axe, Two Hand Mace (the 15th weapon class of the TODO's count: whichever remaining
   weapon class has `DropLevel` 1 to 13 bases; list the 15 in the summary), Body Armour, Helmet, Gloves, Boots,
   Shield, Belt, Ring, Amulet, Quiver. Keep only bases with `DropLevel` between 1 and 13. Amulets: drop the
   talismans (class `Amulet` rows whose `Id` contains `Talisman`).
2. **Columns per line** (name the table of each in the file header):
   - from T:baseitemtypes: `Id`, `Name`, class, `Width`, `Height`, `DropLevel`, implicit mod ids
     (`Implicit_ModsKeys`), `TagsKeys`, visual identity id;
   - weapons, T:weapontypes (by `BaseItemTypesKey`): `DamageMin`, `DamageMax`, `Speed` ms, `Critical` (/100 %),
     `RangeMax`;
   - armour, T:armourtypes: `ArmourMin/Max`, `EvasionMin/Max`, `EnergyShieldMin/Max`, `IncreasedMovementSpeed`;
   - shields, T:shieldtypes: `Block`;
   - requirements, T:componentattributerequirements: `ReqStr`, `ReqDex`, `ReqInt`.
   Implicit modifiers are listed by id only; their text and effect are not applied in this item.
3. **The loader.** A class (name free, e.g. `BaseData`) reads the file once at start, finds a base by `Id` or
   name, and answers the numbers above. `ItemBase` keeps its enum (art, gems, flasks, currency) but the 11 gear
   bases take their numbers from the loader instead of the typed ones: the Driftwood Club, Rusted Sword and
   Driftwood Maul damage, speed, critical and reach, and the new armour, block and requirement values of the
   Plate Vest, Splintered Tower Shield, Iron Hat, Iron Gauntlets, Iron Greaves. The sizes (cells) of those 11 equal
   the file's `Width`/`Height`. Bases of the file with no enum entry exist as data only (not droppable yet; no
   picture is needed; no drop table is changed).
4. **Armour numbers on items.** An item of a base with armour rolls its armour once, uniformly between
   `ArmourMin` and `ArmourMax` of its base when it is created (the real game does this; say in the summary how
   the value is stored on the `Item`). Evasion and energy shield the same way. The Plate Vest rolls 19 to 27.
   Wearing the item adds its armour to the player's armour (this may already exist: only make it use the item's
   rolled value and log it). Movement speed `IncreasedMovementSpeed` of body armours and shields is shown in the
   tooltip only; applying it to the player is out of scope.
5. **Tooltips.** The item tooltip (existing one) shows, from the data: for weapons "Physical Damage: A-B",
   "Critical Strike Chance: X%", "Attacks per Second: Y" (1000 / Speed, two decimals), "Weapon Range: R"; for
   armour pieces "Armour: N" (the rolled value), "Evasion Rating", "Energy Shield" when not zero; for shields
   also "Chance to Block: B%"; and a "Requires Level L, N Str, N Dex, N Int" line (only the non-zero attributes;
   the level is the base's `DropLevel`... see reference F7: the requirement level is **unverified**, show the
   `DropLevel` and say so in the summary). Nothing red yet (E05).
6. **Test hooks.** Count of bases per item class in the file next to the count from the table; the full record of
   a base by name; the item tooltip lines of an item.

# Out of scope
- Pictures for bases without one (Scope item 3 says data only), drops of the new bases (E04), modifiers (E02, E03),
  requirement checks and red text (E05), applying movement speed penalties, applying implicit modifiers,
  attribute requirements of gems, weapon types the player cannot use, quality, unique items, flask bases.

# Acceptance criteria
- **AC1** `item_bases_numbers` logs, for each kept item class, the number of bases in `resources/item_bases.txt`
  and the number counted from T:baseitemtypes with `DropLevel` 1 to 13 for the same class (talismans removed
  from amulets), with "equal = true" for each; and the total. The TODO's counts (14 helmets, 13 body armours,
  13 gloves, 13 boots, 13 shields, 8 belts, 12 rings, 10 quivers, 47 weapons of 15 classes) are logged next to
  the file's counts; any difference is logged and explained in the summary (the TODO counts were made on
  2026-11-19 and may include the talismans or a league base).
- **AC2** `item_bases_numbers` logs five sample bases with every column of Scope item 2, equal to the table:
  Driftwood Club (weapon: 6-8, 690 ms, critical 5.00 %, reach 11, Str 14, implicit
  `StunThresholdReductionImplicitMace1`; T:baseitemtypes r561, T:weapontypes r173, T:componentattributerequirements
  r657); Plate Vest (armour 19-27, movement speed -3, 2x3, T:baseitemtypes r1109, T:armourtypes r194);
  Splintered Tower Shield (armour 9-12, block 24, 2x4, Str 11, T:baseitemtypes r915, T:armourtypes r0,
  T:shieldtypes r0); one evasion body armour and one energy shield body armour of `DropLevel` 1 (their rows are
  looked up by the agent; name the rows). "equal = true" for each.
- **AC3** `item_bases_numbers` logs that the existing enum bases agree with the file: for each of the 11 gear
  bases and the three weapons, `ItemBase`'s damage, speed, critical, reach and size equal the file's values
  ("mismatches = 0").
- **AC4** `item_bases_numbers` creates 1 000 Plate Vests and logs the minimum, maximum and mean rolled armour: the
  minimum is 19 or 20, the maximum 26 or 27 and the mean within 1 of 23; no value outside 19 to 27. Equipping a
  vest of rolled armour 25 raises the player's armour by 25 (log before and after; a level 1 Marauder has the
  other sources logged too).
- **AC5** `item_bases_tooltips.png` shows the Driftwood Club tooltip with "Physical Damage: 6-8", "Critical Strike
  Chance: 5.00%", "Attacks per Second: 1.45" and "Weapon Range: 11"; `item_bases_tooltips_b.png` the Plate Vest
  tooltip with its rolled armour; `item_bases_tooltips_c.png` the Splintered Tower Shield tooltip with armour,
  "Chance to Block: 24%" and a requirement line with 11 Str. `notes.txt` logs the tooltip lines of the three.
- **AC6** The tooltip lines of AC5 are read from the loader, not typed: `notes.txt` logs that after changing the
  club's loaded damage to 20-30 in the test (an override hook, put back after) the tooltip line reads
  "Physical Damage: 20-30" (proof that it is data driven).
- **AC7** Speed: `item_bases_frame_time` opens the inventory with 40 gear items of the 11 enum bases in the bag and
  moves the cursor over each for 300 updates: the average frame time stays under 16.7 ms and no frame is over
  50 ms; the slowest frame is logged. The file loads in under 200 ms (logged).
- **AC8** The older scenarios (starting kit, inventory, equipment, damage path, attack by clicking, flasks, gem
  levels) still end without an exception, and the Driftwood Club still gives 6-8 damage at 690 ms in the attack
  scenarios (logged by `item_bases_numbers`).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `item_bases_numbers`: new game with the testing kit; log AC1 to AC4 and AC6; stop. No picture.
- `item_bases_tooltips`: open the inventory, put a club, a Plate Vest and a Splintered Tower Shield in the bag,
  point at each in turn and shoot the three pictures of AC5; log the tooltip lines; stop.
- `item_bases_frame_time`: AC7; stop.

# Allowed differences
- The requirement line's level: the `DropLevel` is used where the real "Requires Level" is not in the tables
  (reference F7, unverified). The wording of tooltip lines may differ slightly from the game's.
- The file's format (any simple text format, as `resources/currency.txt` is), and the name and place of the loader.
- Counts that differ from the TODO's by the talismans or league bases, if explained.
- The sample evasion and energy shield bases may be any two `DropLevel` 1 bodies.
