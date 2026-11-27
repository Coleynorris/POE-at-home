---
id: 047-modifier-tiers-by-item-level
title: Magic and rare items roll modifiers from the game's mod table, limited by item level and base tags
todo_item: E02 Modifier tiers by item level, from the game's mod table
reference: 047-modifier-tiers-by-item-level.md
scenarios: mod_tiers_rolls, mod_tiers_tooltips, mod_tiers_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Today `ItemGenerator` rolls from 12 hand-typed affixes (always the lowest tier, ignoring the item's level and
the base's tags). After this item a data file made from `T:mods` holds every item prefix and suffix of level 13
or less with its real name, tier values, level and spawn weights; an item has an **item level**; and a magic or
rare item rolls only modifiers whose level is at most its item level, whose spawn weight on its base is above 0,
picked by weight, with 1–2 modifiers on magic (at most 1 prefix + 1 suffix) and 4–6 on rare (at most 3 + 3)
(`T:rarity` r1, r2). Nothing about local-modifier maths (E03), drop chances (E04) or requirements (E05).

# Scope
1. **The export script.** `tools/export_item_mods.py` (next to `tools/export_item_bases.py`; reads the JSON tables
   in `C:\Projects\poe-extract\out\tables\data\` directly or through `lookup.py`'s code). It writes
   `resources/item_mods.txt`, one line per modifier, with a comment header naming the tables. Keep the rows of
   `T:mods` with `Domain` = `ITEM`, `GenerationType` = `PREFIX` or `SUFFIX`, `Level` ≤ 13, and not
   `IsEssenceOnlyModifier`. Columns: `Id`, `Name`, `Level`, prefix/suffix, `Families` (the mod group: two
   modifiers of one family never share an item), each of `StatsKey1..` with `Stat1Min..Max` (up to the used
   stats), and the spawn weights as parallel lists (`SpawnWeight_TagsKeys` ids with `SpawnWeight_Values`, in the
   table's order). The file is committed; the script is run once by the agent (say the command in the summary).
2. **Item level.** `Item` gets an `itemLevel` (default 1). `ItemGenerator.make(base, rarity, itemLevel)` is the
   new full form (`make(base, rarity)` stays and uses level 1, so older callers and scenarios keep working);
   `random()` uses the current area's level (The Twilight Strand 1, the town 1) — nothing else about drops
   changes. The generator's rolls use the item level to filter modifiers.
3. **The rolling rule.** For a base, take its tags (`T:baseitemtypes` `TagsKeys`, plus the item class's tags if
   the data says so — see reference F4) and, for each modifier, find its spawn weight: **the first tag in the
   modifier's `SpawnWeight_TagsKeys` list that the base has gives the weight** (the list ends with `default`).
   Weight 0 or no match = cannot roll. A modifier can roll only when its `Level` ≤ the item level. Pick by weight,
   one modifier at a time, without a second modifier of the same family and within the prefix/suffix limits of
   the rarity; if nothing is left to pick, stop with fewer modifiers (log it). Magic gets 1–2, rare 4–6, each count
   equally likely (as the code does today).
4. **Values.** A rolled modifier's value is uniform between its `Stat1Min` and `Stat1Max` (and the same for each
   further stat). The item stores the modifier id, the rolled values and the item level, so the tooltip and the
   stats read from them. Modifiers whose stat the game does not yet use (see item 6) are kept and shown but have
   no effect, and the summary lists them by stat id with the count.
5. **Names.** A magic item's name is the prefix name in front and the suffix name behind the base name (as
   today). A rare item's name is two words from `T:words` (see reference F6): the first from `ITEM_PREFIX`, the
   second from `ITEM_SUFFIX` (check the real list names in the table), weighted by the words' spawn weights
   against the base's tags, in a data file `resources/item_words.txt` written by the same export script. Remove
   the hand-typed `RARE_FIRST` list.
6. **Tooltip.** An item tooltip shows each modifier line with its rolled value. Text comes from a small table in
   the export script from stat id to line template (for example `additional_strength` → "+# to Strength",
   `base_maximum_life` → "+# to maximum Life"); the agent covers every stat used by the kept modifiers, and a
   stat with no template falls back to its id with the value (counted and listed in the summary). The tooltip
   also shows "Item Level: N" for magic and rare items.
7. **Effects.** The modifiers that map to a `Stat` the game already has (maximum life and mana, strength,
   dexterity, intelligence, resistances, movement speed, attack speed, accuracy, physical damage, armour,
   evasion, energy shield...) change the player's stats when worn, as the old 12 did. The agent lists which
   stats are covered; stats not in `Stat` stay text-only.
8. **Test hooks.** Roll N items of a base and an item level (seeded); the list of modifiers of an item with
   level, family and prefix/suffix; the number of modifiers in the file by prefix/suffix and level.

# Out of scope
- Local modifier maths and the blue values on weapons/armour (E03), item quality, drop rate/rarity/currency
  chances and the item-level bonus of magic/rare monsters (E04), equip requirements (E05), crafting orbs'
  behaviour beyond calling the same roller (Transmutation/Alchemy/Alteration/Augmentation keep working through
  `make`/the new roller at item level 1 unless the old code passed none: say which), influence, crafted,
  essence and unique modifiers, modifiers above level 13, saving the new fields (S01), new item pictures.

# Acceptance criteria
- **AC1** `mod_tiers_rolls` logs the file's count of modifiers by prefix and suffix, and the count from
  `T:mods` (Domain ITEM, level ≤ 13, not essence-only) for each, with `equal = true`. The TODO's 443 is logged
  next to it; any difference is explained in the summary.
- **AC2** `mod_tiers_rolls` logs, for 2 000 seeded rolls each of a magic and a rare Plate Vest at item level 1
  and at item level 13: the highest `Level` among the modifiers seen is ≤ the item level
  (`max level seen = N <= item level`), the number of modifiers with spawn weight 0 on the base is 0
  (`weight-0 seen = 0`), and the number of modifier pairs sharing a family on one item is 0.
- **AC3** `mod_tiers_rolls` logs the modifier count spread: for magic, the share with 1 and with 2 modifiers
  (each between 40 % and 60 % over 2 000 rolls) and no item with more than 1 prefix or 1 suffix; for rare, the
  counts of 4, 5 and 6 (each between 25 % and 42 %) and no item with more than 3 prefixes or 3 suffixes.
  Items that got fewer modifiers than asked (nothing left to pick) are counted and logged.
- **AC4** `mod_tiers_rolls` logs that modifiers of a higher tier appear only with a higher item level: for the
  Plate Vest, the number of distinct modifiers seen at level 1 and at level 13 (level 13 is larger), and for
  `IncreasedLife1` and the first tier above it (names and levels looked up by the agent) the counts at each item
  level (the higher tier: 0 at the level below its `Level`, above 0 at level 13 if its `Level` ≤ 13).
- **AC5** `mod_tiers_rolls` logs the weighting: for item level 13 magic helmets, 5 000 rolls of the first
  modifier; the share of two modifiers of the same table weights is within ±3 points of weight ÷ total weight
  (the agent picks one pair and logs weights, expected and measured share).
- **AC6** `mod_tiers_rolls` logs that a roll never leaves the table's range: for every rolled value of 2 000 items
  `Stat1Min ≤ value ≤ Stat1Max` of its modifier (`out of range = 0`), and that the minimum and maximum of one
  modifier seen over 5 000 rolls are equal to the table's ends (or within 1).
- **AC7** `mod_tiers_rolls` logs ten sample item names (five magic, five rare, each with its modifier names and
  item level): magic names are prefix + base + suffix as in the game ("Healthy Plate Vest of the Brute" style),
  rare names are two words with no hyphen and no hand-typed word (`RARE_FIRST` is gone).
- **AC8** `mod_tiers_rolls` logs that a worn magic helmet with a life modifier of rolled value V raises the
  player's maximum life by V (`life before = X, after = X + V`), and that a modifier on the "text-only" list
  changes no stat.
- **AC9** `mod_tiers_tooltips_magic.png` shows a magic Plate Vest tooltip at item level 13 with its real modifier
  names in the header, modifier lines with rolled values and "Item Level: 13"; `mod_tiers_tooltips_rare.png`
  shows a rare one with a two-word name, the base name under it, four to six modifier lines (prefixes first)
  and "Item Level: 13". `notes.txt` logs the tooltip lines of both.
- **AC10** The data file is what is read: `mod_tiers_rolls` logs that after changing the loaded `Level` of one
  modifier to 99 in the test (an override hook, put back after) 2 000 rolls at item level 13 never contain it
  (`data driven = true`).
- **AC11** Speed: `mod_tiers_frame_time` rolls 200 rare items at item level 13 inside one update and logs the
  time (under 100 ms), and then opens the inventory with 40 magic/rare items and moves the cursor over each for
  300 updates: the average frame time stays under 16.7 ms and no frame is over 50 ms; the slowest frame is
  logged. The two data files load in under 300 ms (logged). Earlier scenarios (identify, vendor, stash, quest
  books, starting kit, damage path) still end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `mod_tiers_rolls`: no picture. Logs AC1 to AC8 and AC10 with a fixed random seed; stop.
- `mod_tiers_tooltips`: open the inventory, put a magic and a rare Plate Vest (item level 13, made through the new
  roller with a seed; identified) in the bag, hover each in turn and shoot the two pictures of AC9; log the
  tooltip lines; stop.
- `mod_tiers_frame_time`: AC11; stop.

# Allowed differences
- The exact wording of a modifier line and its number format (for example "+# to maximum Life") may differ
  slightly from the game's; every stat the data uses has some readable line.
- The file formats and the names of the loader classes.
- Stats the game cannot use yet are text-only (listed in the summary).
- Rare words may be fewer than the game's if a tag has few entries; the picking rule stays by weight.
- Differences of a few points in the shares of AC3 and AC5 caused by random variation.
