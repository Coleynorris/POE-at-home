# Reference: buying from a vendor with gold (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified** (why not). Tables are the ones dumped
from the local install (`tools/agent-loop/GAME_DATA.md`). **The game data wins** over the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The game pays vendors in gold; Gold is a currency item, stack limit 50 000 | verified | `currencyitems` row 1730 (Gold; see TODO OD10) |
| F2 | Tarkleigh's menu has "Purchase Items" (category `BuyItems`); the option text is the same for every vendor | verified | `npctalk` rows 20, 56, 141, 161, 357 (`DialogueOption` "Purchase Items", `Category` BuyItems) |
| F3 | Tarkleigh's shop is `A1_Weapons` (weapons and armour), Nessa's is `A1_Magic` (flasks, jewellery, caster gear, gems). Each shop has a hard-mode copy `…_HardMode` and a gold copy `…_HardMode_Gold` | verified (names); the stock of a shop is **unverified**: `npcshop` lists only `Id`, `unknown_0` and `TabColours`, no item list | `npcshopsets` row 0 (`A1_Weapons`), `npcshop` rows 0–7 |
| F4 | Stock is rolled per character and changes with the character's level | **unverified** (from play, W:Vendor); the project's rule is "bases with `DropLevel` ≤ player level + 2, 24 items, normal rarity" | — |
| F5 | Gold price per item level for items sold by a vendor: item level 1 → 36, 2 → 38, 3 → 40, 4 → 43, 5 → 46, 6 → 48, 7 → 51, 8 → 53, 9 → 56, 10 → 58, 11 → 62, 12 → 64, 13 → 68 (column `unknown_0`; column `unknown_1` is 20–25 and unexplained) | values verified as table content. **Unverified** that column `unknown_0` is the price of a normal base of that item level: the columns have no names in the schema | `goldpricefromitemlevel` rows 0–12 |
| F6 | `goldbasetypeprices` holds only 4 rows (Sanctum floors, `Cost` 0): it gives no Act 1 base prices. `goldmodprices` could not be dumped ("schema not found"), so the price a modifier adds is unknown | verified (checked 2026-11-27) | `goldbasetypeprices` rows 0–3; `lookup.py --dump goldmodprices` |
| F7 | The real window (user's screenshot `C:\Projects\poe-extract\tarkleigh_shop.png`, 2560×1440; scaled to 1920×1080): a "Purchase" panel left of centre at about x 283–970, y 173–888, the header "Purchase", the line "Select Items To Buy", three tabs "-1-" "-2-" "-3-", a grid of cells 12 wide (red cells = requirements not met, blue = normal), "Highlight Items" and a search box at the bottom; the inventory opens on the right (x 1258–1920) and the gold count (coin icon + number) sits under the equipment | verified from the user's picture. The project docks the panel at the left edge (as `VendorSellPanel`) on purpose: that position is the TODO's choice, not the real game's | screenshot |
| F8 | Art: UI:`VendorBuy` 1055×1098, `VendorSell` 1048×1084, `VendorHeaderGeneric` 601×123, tab pieces `BuySellTab{Active,Inactive}{Left,Middle,Right}` 83×61 (already used by the sell panel) | verified (found with `cut_ui_piece.py --find "VendorBuy"`); the gold coin piece was **not** looked up, search `--find "Gold\|Coin"` | `out/ui/uiimages1.txt` |
| F9 | Clicking a stocked item buys it and puts it on the cursor; Ctrl + click buys it into the bag; a vendor never runs out of an item. Not enough gold: nothing happens (the real game shows a message) | **unverified** (from play; check videos) | W:Vendor |
| F10 | Items the player cannot equip (level or attribute) show their cell in red; the item can still be bought | verified from the screenshot (F7) for the colours; the "can still buy" part from play | screenshot |
| F11 | Gold amounts show with thousands separators in the inventory | **unverified**; check a gameplay picture of the inventory with more than 1 000 gold | — |

## What to look for in reference pictures
- The size and position of the gold count under the equipment, the coin icon, and whether a separator appears.
- The vendor window: where the title sits, the "Select Items To Buy" line, the tab look, how many cells wide
  the grid is (12), the red and blue cell colours and how pale they are.
- The tooltip of a vendor item: where the price line sits and whether the coin icon shows next to the number.
- What happens on a click with not enough gold (red message? sound?).

## Search queries for gameplay screenshots
- `path of exile vendor purchase items window gold price`
- `path of exile act 1 Tarkleigh shop weapons`
- `poe 3.25 gold vendor window red cells requirements`
- `path of exile gold count under equipment inventory`
- `reddit pathofexile vendor gold prices act 1 normal items`
- YouTube: "Path of Exile 3.25 act 1 vendor shopping" (pause on a hovered item).
