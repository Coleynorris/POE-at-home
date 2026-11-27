---
id: 045-vendor-buy
title: Buying weapons and armour from Tarkleigh with gold
todo_item: D11 Buying from a vendor (paid in gold, OD10)
reference: 045-vendor-buy.md
scenarios: vendor_buy_window, vendor_buy_purchase
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
In PoE 1 the "Purchase Items" option of a vendor opens a window on the left of the screen, with the inventory
on the right. The window shows the vendor's stock as a grid of items; hovering one shows its price in gold, and
a click buys it if the player can pay. Today `NpcTalkPanel.choose` answers every trade option except "Sell
Items" with the `NOT_YET` text, and the game has no gold at all. This item adds **gold** to the player and makes
**Purchase Items** work for **Tarkleigh** (the weapons and armour shop `A1_Weapons`). It is the first slice of
D11: Nessa's and Bestel's stock, several tabs and the search box come later.

# Scope
1. **Gold.** A gold count on the player (an `int`, starts at 0 in a new game; a testing key or scenario can set
   it). The inventory panel shows it under the equipment: a coin icon and the number (the user's screenshot
   `tarkleigh_shop.png` shows a coin and "70" there). The coin icon is a UI piece: find it with
   `cut_ui_piece.py --find "Gold|Coin"`; if none is found, draw a small gold disc and say so in the summary.
   The number uses thousands separators from 1 000 up ("1,250"). Gold is not an item: it takes no cell.
2. **Open it.** Choosing the `BuyItems` option in the talk list closes the list, opens a `VendorBuyPanel`
   docked to the left edge (x = 0, y = 0) and opens the inventory panel on the right at the same time, as
   `VendorSellPanel` does. The panel is built from UI:`VendorBuy` (1055×1098, cut with `cut_ui_piece.py`) at
   68 %, with the vendor's name in the title. Closing it (Escape, the X, or walking away) closes the inventory
   too. Reuse what `VendorSellPanel` has (docking, close cross, tab pieces, click path) rather than copying it.
   Only Tarkleigh gets this panel; the other two vendors still answer `NOT_YET`.
3. **The stock.** A grid of 12 columns × 12 rows of the inventory's cell size, items placed left to right and
   top to bottom in their own sizes, all of **normal** rarity, built once per character and kept while the
   game runs (the same stock every time the panel opens). The pieces of the stock are the Act 1 bases of
   `BaseData` (E01) whose class is a weapon, a shield, a body armour, helmet, glove or boot (no jewellery, no
   quivers, no flasks, no gems: those are Nessa's), with `DropLevel` at most **the player's level + 2**
   (**unverified** rule: the real shop rolls its stock per character and level). The list is shuffled with a
   seed taken from the character, then cut at 24 items. A row at the bottom of the panel shows the line
   "Select Items To Buy" under the title, as in the real window; a "-1-" tab sits at the top of the grid,
   alone (the real game has three).
4. **The price.** Each stocked item shows its price in gold in its tooltip, on a line "Cost: 36 Gold" under the
   item text, in the same style as the other tooltip lines. Rule (**unverified**, see the reference): price =
   `goldpricefromitemlevel` row for the item's `DropLevel`, column `unknown_0` (item level 1 → 36, 5 → 46,
   13 → 68). The real tables do not give a clean per-base price: `goldbasetypeprices` holds four unrelated
   rows and `goldmodprices` could not be dumped, so this is the project's rule. Put the 13 rows in a data file
   under `resources/` with a comment naming the table.
5. **Colours of cells.** A cell is **blue** when the player meets the item's requirements (level and attributes,
   E05 is not done: use only the item's required level from `BaseData`, and ignore attributes); **red** when the
   player's level is below it. A red item can still be bought if the player has the gold.
6. **Buy.** A left click on a stocked item, with enough gold, takes the price from the gold count and puts the
   item **in the player's cursor hand** (the same way picking an item from the inventory does), so the player
   places it where they like. The stock keeps the item (the real shop never runs out of its stock). With too
   little gold the click does nothing but show a red line "Not enough gold" in the panel for two seconds and
   changes no number. Ctrl + click buys and sends the item straight to the first free place of the bag; a
   full bag refuses it with the same red "No room in your inventory" line the sell panel uses (no gold taken).
   A click used by the panel never moves the player (D01). The real mouse path is used.
7. **Highlight Items.** A "Highlight Items" label and an empty search box are drawn at the bottom of the panel
   as in the real window; the box is inert in this item (it only has to be drawn).

# Out of scope
- Nessa's and Bestel's stock, the second and third tabs, the working search box, magic or rare stock.
- Selling for gold: `VendorSellPanel` keeps the shard rule of D07 (the sell panel's "Buy" tab stays inert).
- Gold drops from monsters (E04), gold from quests, the gamble and respec options, attribute requirements (E05).
- Saving the gold (S01).

# Acceptance criteria
- **AC1** `vendor_buy_window.png`: after choosing "Purchase Items" from Tarkleigh's list, a stone panel is
  docked to the left edge using the `VendorBuy` art, titled "Tarkleigh" (the header `VendorHeaderGeneric` or
  the same title treatment as the sell panel), with "Select Items To Buy", one "-1-" tab, a grid of items, and
  "Highlight Items" at the bottom; the inventory is open on the right and nothing overlaps. The talk list is
  gone.
- **AC2** `vendor_buy_window.png`: at least 12 items are visible in the grid, some on blue and at least one on
  red cells (the player is level 1 and the stock reaches `DropLevel` 3); the gold count under the equipment
  reads "500".
- **AC3** `vendor_buy_hover.png`: the cursor is on a stocked Driftwood Club (or the first Rusted Sword when the
  club is not stocked); the tooltip shows the item's real numbers (E01) and a line "Cost: 36 Gold".
- **AC4** `notes.txt` of `vendor_buy_window`: the stock logs its item count (24), its class list, the highest
  `DropLevel` (equal to level + 2 = 3) and "all normal = true"; for six stocked items of different levels the
  price is logged next to the table row it comes from (`DropLevel 1 -> 36`, `3 -> 40`, ...), each equal to
  `goldpricefromitemlevel` column `unknown_0`.
- **AC5** `notes.txt` of `vendor_buy_purchase`: with 500 gold a click on a 36-gold item gives
  `gold 500 -> 464`, `cursor item = <name>`, `stock count 24 -> 24`; placing the cursor item in the bag gives
  `bag items n -> n+1`.
- **AC6** `notes.txt` of `vendor_buy_purchase`: with 30 gold the same click is refused:
  `gold 30 -> 30`, `cursor item = none`, `refused = not enough gold`, and `vendor_buy_poor.png` shows the red
  "Not enough gold" line.
- **AC7** `notes.txt` of `vendor_buy_purchase`: Ctrl + click with 500 gold buys and puts the item in the bag
  (`bag items n -> n+1`, `gold 500 -> 464`); with a full bag the same Ctrl + click is refused
  (`refused = no room`, gold unchanged) and `vendor_buy_full.png` shows the "No room in your inventory" line.
- **AC8** `notes.txt`: the gold count survives a zone change (enter the Strand's test exit and come back:
  same number), is shown with thousands separators (`1250 -> "1,250"` logged from the drawing code), and the
  other vendors' "Purchase Items" still answer `NOT_YET` (`nessa buy = Not yet`).
- **AC9** `notes.txt`: a click on a cell, on the tab, on the close cross and on the inventory beside the panel
  never starts a walk (`player moved = false` for each of five clicks).
- **AC10** Speed: with both panels open and the stock drawn, the average frame time over 300 updates stays
  under 16.7 ms and no frame goes over 50 ms while the panel opens. Earlier scenarios (npc talk, inventory,
  vendor sell, stash, currency) still run without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `vendor_buy_window`: in Lioneye's Watch with Tarkleigh, level 1, 500 gold; open his list and choose
  "Purchase Items" through the real click path; shoot `vendor_buy_window.png`; move the mouse on the first
  Driftwood Club or Rusted Sword and shoot `vendor_buy_hover.png`; log AC4, the clicks of AC9, the gold of AC8
  (formatting and zone change) and the frame times of AC10.
- `vendor_buy_purchase`: the same panel; buy one item by a normal click (AC5), try again with 30 gold and shoot
  `vendor_buy_poor.png` (AC6), then Ctrl + click with 500 gold (AC7), fill the bag with 60 cells' worth of
  items and Ctrl + click again, shoot `vendor_buy_full.png`.

# Allowed differences
- The stock, its order and the 24-item size are the project's own (the real shop rolls its own); only Act 1
  bases that exist in `BaseData` appear.
- Prices follow the project's rule above, not the real game's (the real mod-based price is not in the tables
  that could be read). The numbers may differ from the real shop.
- Positions of the grid, the tab and the search box on the panel picture may differ by a few pixels from the
  real window; the font is the project's.
- Cell colours use only the level requirement (attributes come with E05).
