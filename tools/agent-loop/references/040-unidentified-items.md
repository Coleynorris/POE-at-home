# Reference: unidentified items and the Scroll of Wisdom (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified** (with why). Tables are dumped under
`C:\Projects\poe-extract\out\tables\data` (see `tools/agent-loop/GAME_DATA.md`). The game data wins over the
wiki. The wiki page is `https://www.poewiki.net/wiki/Identification` (and the Scroll of Wisdom page,
`https://www.poewiki.net/wiki/Scroll_of_Wisdom`); neither was fetched while writing this file, so the
wiki-sourced rows below are **unverified** until a reviewer opens them.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Scroll of Wisdom: `Action` `identify`, stack 40, description "Identifies an item", directions "Right click this item then left click an unidentified item to apply it." | verified | `lookup.py currencyitems Action=identify` (T:currencyitems r2) |
| F2 | The project's `resources/currency.txt` already has this text for `CurrencyIdentification` | verified | `resources/currency.txt` line for Scroll of Wisdom |
| F3 | An unidentified item's tooltip shows its base type as the name (magic items lose the prefix and suffix words, rares lose the generated name), no explicit modifiers, and the line "Unidentified" in red at the bottom. Implicit modifiers and base properties (damage, armour, requirements, sockets) stay visible | **unverified** (from play and the wiki page Identification; check in a screenshot) | W:Identification |
| F4 | Identifying reveals the item's name and all its modifiers, which were fixed when the item dropped (identifying does not reroll) | **unverified**, from play; the game's design is that the modifiers exist from the start | W:Identification |
| F5 | The modifiers of an unidentified equipped item do not apply until it is identified | **unverified** (wiki statement remembered, not re-read); the spec requires it, a reviewer can check it on the wiki page | W:Identification |
| F6 | Which drops are unidentified: rare items and unique items drop unidentified. For magic items the chance is **unverified**; the spec uses "always". Normal items, currency, gems and flasks have nothing to identify. Items made by currency orbs, bought from vendors and given as quest rewards are identified | **unverified** | W:Identification |
| F7 | The vendor pays more for an unidentified item than for the same item identified (D07 uses it) | **unverified** | W:Vendor_recipe_system |
| F8 | Scroll of Wisdom is used like the orbs: right click it, then left click the item (the use mode of spec 018) | verified (F1 directions; the project's use mode exists) | T:currencyitems r2 |
| F9 | Where unidentified items come from here: only `ItemGenerator.random()`, the path chests and ground drops already use (60 % normal, 30 % magic, 10 % rare) | verified (code) | `src/Exile/ItemGenerator.java` `random()` |

## What to look for in reference pictures
- The tooltip of an unidentified rare: one header line with the base name, a red "Unidentified" at the
  bottom, no blue modifier lines; compare with the same item identified (two header lines, modifier lines).
- The colour of the header and of the red text, and whether the base properties stay above.
- The ground label of an unidentified rare: base name in yellow.
- The cursor while the scroll is in use mode (the scroll's icon follows the mouse).

## Search queries for gameplay screenshots
- `path of exile unidentified item tooltip`
- `path of exile unidentified rare item red "Unidentified"`
- `path of exile scroll of wisdom identify item`
- `poe 1 identify rare before after tooltip`
- `path of exile act 1 unidentified helmet drop label`
- YouTube: "Path of Exile league start Twilight Strand scroll of wisdom".

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
