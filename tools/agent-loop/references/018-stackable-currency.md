# Reference: stackable currency and how it is used (PoE 1)

Status: **verified** (game table and row) or **unverified**. The table is
`C:\Projects\poe-extract\out\tables\data\currencyitems.datc64.json`. `lookup.py currencyitems` prints
an empty `_row` for this table, so find an item by its `BaseItemTypesKey` Id; the row numbers below are
the position in the file (as listed in TODO.md). The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Stack sizes: Scroll of Wisdom 40, Portal Scroll 40, Orb of Transmutation 40, Orb of Augmentation 30, Orb of Alteration 20, Orb of Alchemy 20, Orb of Scouring 30, Scroll Fragment 5, Transmutation Shard 20 | verified | T:currencyitems `StackSize`: `CurrencyIdentification` r2, `CurrencyPortal` r17, `CurrencyUpgradeToMagic` r9, `CurrencyAddModToMagic` r12, `CurrencyRerollMagic` r13, `CurrencyUpgradeToRare` r10, `CurrencyConvertToNormal` r14, `CurrencyIdentificationShard` r32, `CurrencyUpgradeToMagicShard` r33 |
| F2 | Texts to use in tooltips. Wisdom: "Identifies an item" / "Right click this item then left click an unidentified item to apply it." Transmutation: "Upgrades a normal item to a magic item" / "Right click this item then left click a normal item to apply it." Augmentation: "Augments a magic item with a new random modifier" / "Right click this item then left click a magic item to apply it. Magic items can have up to two random modifiers." Alteration: "Reforges a magic item with new random modifiers" / "Right click this item then left click a magic item to apply it." Alchemy: "Upgrades a normal item to a rare item" / "Right click this item then left click a normal item to apply it." Scouring: "Removes all modifiers from an item" / "Right click this item then left click on a magic or rare item to apply it." Scroll Fragment: directions "A stack of 5 fragments becomes a Scroll of Wisdom." Transmutation Shard: "A stack of 20 shards becomes an Orb of Transmutation." | verified | same rows, `Description` and `Directions` |
| F3 | Use: right click the currency, then left click the target item; the cursor carries the orb until it is used or cancelled | use sequence verified (directions text); how it is cancelled (second right click / Escape) **unverified** | T:currencyitems `Directions`; W:Currency |
| F4 | A stack shows its count at the top-left of its cell; the tooltip has a "Stack Size: n/max" line | **unverified** exact wording and position: check gameplay pictures | gameplay screenshots |
| F5 | Shift + left click on a stack opens an amount box to split it | **unverified** (from play; W:Inventory). The spec uses a one-item split instead | W:Inventory |
| F6 | A magic item has 1–2 modifiers, at most 1 prefix and 1 suffix; a rare has 4–6 (at most 3 + 3) | verified | T:rarity rows 1 and 2 (`MinMods`, `MaxMods`, `MaxPrefix`, `MaxSuffix`) |
| F7 | Augmentation adds a modifier to a magic item that has one (a magic item with two cannot take it); Alteration rerolls all modifiers of a magic item; Scouring turns a magic or rare item normal | verified (descriptions) | T:currencyitems rows in F1 |
| F8 | 5 Scroll Fragments become 1 Scroll of Wisdom; 20 Transmutation Shards become 1 Orb of Transmutation | verified | T:currencyitems r32, r33 `Directions` |
| F9 | Quality currencies (Blacksmith's Whetstone r11, Armourer's Scrap r0): maximum quality 20 %. Not part of this item | verified | T:currencyitems |

## What to look for in reference pictures
- The stack count: which corner, colour and size compared to the cell.
- The currency tooltip: title colour, line order (stack size, description, separator, directions).
- The cursor while an orb is in use: the orb icon follows the mouse.
- A magic item before and after an orb: the name and the blue modifier lines.

## Search queries for gameplay screenshots
- `path of exile currency stack inventory tooltip stack size`
- `path of exile orb of transmutation tooltip right click use`
- `path of exile scroll fragment tooltip 5 fragments`
- `poe 1 shift click split stack currency`
- `path of exile orb of alteration use on magic item`
