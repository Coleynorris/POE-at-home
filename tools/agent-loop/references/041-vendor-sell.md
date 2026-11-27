# Reference: selling to a vendor (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified** (with why). Tables are dumped under
`C:\Projects\poe-extract\out\tables\data` (see `tools/agent-loop/GAME_DATA.md`). The game data wins over the
wiki. Wiki pages: `https://www.poewiki.net/wiki/Vendor` and `https://www.poewiki.net/wiki/Vendor_recipe_system`;
neither was fetched while writing this file, so every wiki-sourced row is **unverified** until a reviewer opens
them.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Every Act 1 vendor has a "Sell Items" option (`SellItems` category) in its talk list: Nessa, Tarkleigh, Bestel | verified | T:npctalk (the project's `NpcTalk.Category.SellItems` rows) |
| F2 | The sell window art is the UI atlas piece `VendorSell`, 1048×1084 atlas pixels; the buy window is `VendorBuy` 1055×1098; the header art `VendorHeaderGeneric` 602×124 | verified | `cut_ui_piece.py --find "Vendor"` |
| F3 | The buy/sell tabs are `BuySellTabActiveLeft`, `…ActiveMiddle`, `…ActiveRight`, `…InactiveLeft`, `…InactiveMiddle`, `…InactiveRight`, each 83×61 | verified | `cut_ui_piece.py --find "BuySell"` |
| F4 | `VendorRarityDisplayMagic/Rare/UniqueTopLeft` and `…BottomRight` (65×66) are the corner frames drawn round an offered item of that rarity | verified (names and size); that they are used on the sell grid is **unverified** | `cut_ui_piece.py --find "Vendor"` |
| F5 | The window opens docked to the left with the inventory on the right, as the buy window does in the user's screenshot | the buy window: verified from `C:\Projects\poe-extract\tarkleigh_shop.png`; the sell window: **unverified** (same layout assumed) | TODO D11 |
| F6 | The installed game has gold: Gold is T:currencyitems r1730 (stack 50 000); gold price tables `goldbasetypeprices` and `goldpricefromitemlevel` are dumped, but their columns are unnamed (`goldpricefromitemlevel`: `ItemLevel`, `unknown_0`, `unknown_1`, e.g. level 1 → 36 and 22, level 12 → 64 and 25), `goldmodprices` has no schema. Which gold price a sold item gives is therefore **unverified** | verified (tables exist and what is in them); the reading is **unverified** | `lookup.py goldpricefromitemlevel`, `goldbasetypeprices` |
| F7 | Barter selling (pre-gold): a normal item sells for Scroll Fragments, a magic one for Transmutation Shards, a rare one for Alteration Shards; an unidentified item gives more | the categories are the TODO's; **the amounts are unverified** (not read from the wiki here) | W:Vendor_recipe_system |
| F8 | The shard and fragment items exist: Scroll Fragment (T:currencyitems r32, five make a Scroll of Wisdom), Transmutation Shard (r33, twenty make an Orb of Transmutation), Alteration Shard (T:baseitemtypes r34) | verified | `lookup.py currencyitems`, `baseitemtypes Name=Shard` |
| F9 | The project's amounts (1 fragment, 1 shard, 2 for unidentified) are a deliberate simplification so the effect is easy to check; they do not claim to be the real values | stated here | spec 041 |
| F10 | Items in the offer area are put there by clicking or Ctrl + click, the offer shows under them and "Accept" completes the trade | **unverified** in detail (from play); check the pictures | W:Vendor |

## What to look for in reference pictures
- The sell window docked left with the inventory on the right; the title with the vendor's name; the two tabs
  (Buy / Sell) at the top; the upper grid; the offer in the lower part with icons and counts; the Accept button.
- The corner frames in the rarity colour on offered magic and rare items.
- What the offer area looks like when empty.

## Search queries for gameplay screenshots
- `path of exile sell items vendor window`
- `path of exile Tarkleigh sell items screenshot`
- `path of exile vendor recipe scroll fragment transmutation shard`
- `poe 1 vendor sell window gold`
- `path of exile Act 1 vendor sell tab`
- YouTube: "Path of Exile Lioneye's Watch selling items Tarkleigh".

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
