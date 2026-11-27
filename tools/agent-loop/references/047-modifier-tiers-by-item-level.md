# Reference: item modifier tiers, item level and spawn weights (PoE 1)

Status of each fact: **verified** (game table and row, read from the local install with `lookup.py` on
2026-11-27) or **unverified**. The game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Modifier counts: Magic 1 to 2 modifiers, at most 1 prefix and 1 suffix; Rare 4 to 6, at most 3 prefixes and 3 suffixes; Normal and Unique 0 (`MinMods`, `MaxMods`, `MaxPrefix`, `MaxSuffix`). Colours: magic `0xff4040ff` (blue), rare `0xffffff30` (yellow) | verified | T:rarity r1 (Magic), r2 (Rare), r0, r3 |
| F2 | Item modifiers are `mods` rows with `Domain` `ITEM` and `GenerationType` `PREFIX` or `SUFFIX`. Each has `Name` (the affix word, e.g. "of the Brute"), `Level` (the minimum item level), `Families` (the group: one modifier per family on an item), up to 8 stats with `Stat<N>Min`/`Stat<N>Max`, `IsEssenceOnlyModifier`, and the spawn weights below. Example: `Strength1` r0, "of the Brute", suffix, level 1, `additional_strength` 8 to 12, family `Strength` | verified | T:mods r0 |
| F3 | Spawn weights are two parallel lists on the mod: `SpawnWeight_TagsKeys` (tag ids) and `SpawnWeight_Values`. The game goes through the list in order; **the first tag the item has gives the weight**, and a weight of 0 means the modifier cannot appear on items with that tag. The list ends with `default`. `Strength1`: tags `ring, amulet, belt, str_armour, str_dex_armour, str_int_armour, str_dex_int_armour, sword, mace, sceptre, staff, axe, default` with weights `1000, 1000, 1000, 1000, 500, 500, 333, 500, 1000, 500, 500, 500, 0`: so it rolls on a Plate Vest (`str_armour`, 1000) and not on a helmet of another kind with no listed tag (`default` 0). `IncreasedLife1` r330: tags `fishing_rod, weapon, default` with `0, 0, 1000`: it rolls on everything except weapons and fishing rods. The first-match rule is the wiki's description (W:Modifiers, "spawn weight"); **unverified** in the engine's own code but consistent with these rows | verified (rows); rule from the wiki | T:mods r0, r330; W:Modifiers |
| F4 | A base's tags come from `T:baseitemtypes` `TagsKeys` (Plate Vest r1109 `Id` `Metadata/Items/Armours/BodyArmours/BodyStr1`: only `str_armour`, drop level 1, class "Body Armour"). The class's own tags (for example `body_armour`, `armour`) may also count in the game, which would be inherited from `T:itemclasses`/the metadata; the dumped base row lists only `str_armour`. **Unverified**: whether class tags are added. The agent looks at `T:itemclasses` and the `Metadata/Items/...` parents; if it cannot tell, it uses the base's `TagsKeys` plus `default`, and says so | verified (base row); class tags **unverified** | T:baseitemtypes r1109; T:itemclasses |
| F5 | Item level gates tiers: a modifier can appear only when `Level` ≤ the item's level. In the game a dropped item's level is the area level (plus bonuses from magic/rare monsters: E04). Higher tiers of the same stat are separate rows with higher `Level` and larger numbers: `IncreasedLife1` r330 "Healthy" level 5, +10 to +24 (as dumped; the wiki's current table may differ, **note both in the summary**), the next row `IncreasedLife2` "Sanguine" level 11, +25 to +39. Numbers are rolled uniformly in the range (the wiki says "random value within the range"; **uniform is unverified**) | verified (rows); distribution **unverified** | T:mods r330 and the row named `IncreasedLife2`; W:Item_level; W:Modifiers |
| F6 | Rare item names are two words: one from word list `ITEM_PREFIX` and one from `ITEM_SUFFIX` (T:words; the lists use `SpawnWeight_Tags`/`SpawnWeight_Values` the same way as mods; `default` weight 0 as in F3). Example row: `ITEM_PREFIX` r0 "Dire" (tags include `armour`, `weapon`, `amulet`...), r2 "Iron" (tags `urban`, `dungeon`, `mountain`...). The area tags (`beach`, `cave`, `dungeon`...) are in the same list: the agent uses the base's tags (`armour`, `weapon`, `ring`, `amulet`, `belt`, `quiver`) and treats the area tags as unused. Whether the suffix word list name is exactly `ITEM_SUFFIX` is **unverified**: the agent reads the real names from the table (`lookup.py words --limit`) | row verified; suffix list name **unverified** | T:words r0, r2 |
| F7 | Magic names: the prefix `Name` is put before the base name and the suffix `Name` after it ("Healthy Plate Vest of the Brute"). Rare names: "<word1> <word2>" on the first line, the base name on the second | verified from gameplay for the layout; the exact modifier tier names are in `T:mods.Name` | W:Magic_item; W:Rare_item; gameplay pictures |
| F8 | The tooltip of a magic or rare item shows, after the base's own lines and the implicit, the modifier lines (prefixes first as in the game's display order is by internal order, not strictly prefix first: **unverified**; the code keeps prefixes first) and, at the bottom, "Item Level: N" in the current game | line order and the "Item Level" line **unverified** | gameplay pictures |
| F9 | The old plan said rare items have 3 to 4 modifiers; the table says 4 to 6 (F1). The old code's `MaxPrefix`/`MaxSuffix` use is right | verified | T:rarity r2 |
| F10 | Count to expect: the TODO counted 443 `ITEM` prefix/suffix rows with `Level` ≤ 13 on 2026-11-19 (before removing those that never fit a base). The agent counts again and logs both. Essence-only rows are removed here (`IsEssenceOnlyModifier`); the TODO's count may include them | TODO count; the agent's own count is the check | TODO.md E02; T:mods |

## What to look for in reference pictures
- A magic item: one or two modifier lines in blue-grey text, the name in blue with the affix words around the
  base name ("Healthy Plate Vest").
- A rare item: a two-word yellow name, the base type under it, four to six modifier lines, "Item Level: N".
- Whether prefix lines are listed before suffix lines on real tooltips (F8).
- At item level 1 only the first tier of each modifier shows up (small numbers); a level 13 item may show a
  higher tier or modifiers with `Level` between 2 and 13.

## Search queries for gameplay screenshots
- `path of exile magic body armour tooltip item level` and `path of exile rare plate vest tooltip`
- `path of exile act 1 rare chest armour tooltip modifiers`
- `poewiki Modifiers spawn weight` and `poewiki Item level`
- `poewiki Rare item name prefix suffix words`
- `poewiki Strength modifier tiers of the Brute`
