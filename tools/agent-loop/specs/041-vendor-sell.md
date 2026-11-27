---
id: 041-vendor-sell
title: Selling items to a vendor for shards and fragments
todo_item: D07 Selling to a vendor
reference: 041-vendor-sell.md
scenarios: vendor_sell_window, vendor_sell_accept
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
In PoE 1 the "Sell Items" option of a vendor opens a window on the left of the screen with the inventory on
the right. The player drops items into the window, the vendor's offer appears under them, and "Accept" trades
the items for the offer. Today `NpcTalkPanel.choose` answers every trade option with the `NOT_YET` text. This
item makes **Sell Items** work for Nessa, Tarkleigh and Bestel, paid in the barter currency the TODO names
(Scroll Fragments, Transmutation Shards, Alteration Shards). Buying (D11) and gold are not part of it.

# Scope
1. **Open it.** Choosing the `SellItems` option in the talk list (`NpcTalk.Category.SellItems`) closes the
   list, opens a `VendorSellPanel` docked to the left edge (x = 0, y = 0) and opens the inventory panel on the
   right at the same time. The panel is built from UI:`VendorSell` (1048×1084, cut with `cut_ui_piece.py`) at
   68 %, with the vendor's name in the title. Closing it (Escape, the X, or walking away) closes the inventory
   too and gives back every item still in the upper part to the bag.
2. **Upper part (the offered items).** A grid of cells (12 columns × 5 rows of the inventory's cell size; the
   exact place on the picture is **unverified**, place it by eye from the picture and the reference). Clicking
   an item in the inventory while the panel is open picks it up as usual; clicking on the upper grid puts it
   down there if it fits (same placement rules as the inventory grid, items keep their size); clicking an
   offered item picks it up again; Ctrl + click on an inventory item sends it to the upper grid, Ctrl + click on
   an offered item sends it back to the bag. Equipped items cannot be offered (the click picks them up as it
   does today, and a drop on the grid is refused).
3. **Sellable items.** Weapons, armour (including shields) and jewellery of any rarity. Currency, gems, flasks
   and quest items are refused by the grid (they snap back to where they were, and a line is logged).
4. **The offer (lower part).** Under the grid the panel shows what the vendor gives, as item icons with a
   count, recomputed every time the upper grid changes. Rule used here (the amounts are the project's, see the
   reference: **unverified**):

   | Item | Gives |
   |------|-------|
   | normal | 1 Scroll Fragment |
   | magic, identified | 1 Transmutation Shard |
   | rare, identified | 1 Alteration Shard |
   | magic or rare, **unidentified** (D06) | 2 of the same shard (twice as much) |

   The offer is the sum over the items of the upper grid. An empty grid shows an empty offer.
5. **Accept.** An "Accept" button (UI kit button, D01) below the offer is greyed out while the offer is empty.
   Clicking it removes the offered items, adds the offer to the bag (stacking on existing stacks, and a full
   stack of fragments or shards turns into its scroll or orb as `Inventory` already does), and clears the grid.
   If the bag has no room for the offer the click changes nothing and the panel shows a red "No room in your
   inventory" line.
6. **Click rules.** A click used by the panel never moves the player (D01). The panel works with the real mouse
   path (`rightPress` / left press), not only through direct calls.
7. **Tabs.** The header shows the two tabs UI:`BuySellTabActiveLeft/Right` and `BuySellTabInactive…` (83×61):
   "Sell" active, "Buy" inactive and disabled (it does nothing until D11).

# Out of scope
- Buying (D11), gold and gold prices, the gamble and respec options, the "Identify Items" option.
- The vendor recipes (selling several items for a gem, a Chromatic Orb and so on); only the rule above.
- Saving anything (S01); selling to NPCs other than the three of the town.
- The exact amounts of the real game's barter table (the reference says why they are the project's own).

# Acceptance criteria
- **AC1** `vendor_sell_window.png`: after choosing "Sell Items" from Tarkleigh's list, a stone panel is docked
  to the left edge using the `VendorSell` art, titled "Tarkleigh", with the "Sell" tab active and the
  inventory open on the right; nothing overlaps the other. The talk list is gone.
- **AC2** `vendor_sell_window.png`: a normal Rusted Sword and a magic helmet sit in the upper grid, and the
  offer under them shows one Scroll Fragment icon and one Transmutation Shard icon, each with its count.
- **AC3** `notes.txt` of `vendor_sell_window`: for each of the eight cases of the table (normal; magic and rare
  identified; magic and rare unidentified; a stack-less mix of three items; an empty grid) the offer is logged
  as `offer = {Scroll Fragment: a, Transmutation Shard: b, Alteration Shard: c}` and equals the rule; the
  empty grid logs `offer = {}` and `accept enabled = false`.
- **AC4** `notes.txt` of `vendor_sell_window`: a Scroll of Wisdom, a Life Flask and a gem dropped on the grid are
  refused (`refused = true` three times) and are still in the bag afterwards; an equipped item dropped on the
  grid is refused too.
- **AC5** `notes.txt` of `vendor_sell_window`: Ctrl + click sends an inventory item to the grid and back
  (`bag items 10 -> 9 -> 10`, `grid items 0 -> 1 -> 0`); closing the panel with two items on the grid returns
  both (`bag items = 10`).
- **AC6** `vendor_sell_accept.png` taken after Accept: the upper grid is empty, the offer is empty, the
  inventory on the right shows the new stacks. `notes.txt` of `vendor_sell_accept` logs the inventory before
  and after: the offered items gone, the fragments and shards added to the existing stacks
  (`fragments 4 -> 5` turning into 1 Scroll of Wisdom with 0 fragments left, `transmutation shards 19 -> 20`
  turning into 1 Orb of Transmutation; both use the existing full-stack rule), and the count of items in the
  bag matching `before - sold + gained`.
- **AC7** `notes.txt` of `vendor_sell_accept`: with a full bag (no free cell for a new stack) and an offer that
  needs one, Accept changes nothing (`accept refused = true`, bag unchanged, grid unchanged) and
  `vendor_sell_accept_full.png` shows the red "No room in your inventory" line.
- **AC8** `notes.txt`: a click on the panel's buttons and cells, and on the inventory beside it, never starts a
  walk (`player moved = false` for each of five clicks). The "Buy" tab does nothing (`buy tab inert = true`).
- **AC9** Speed: with both panels open and 10 offered items, the average frame time over 300 updates stays
  under 16.7 ms and no frame goes over 50 ms while the panel opens. Earlier scenarios (npc talk, inventory,
  currency, unidentified items) still run without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `vendor_sell_window`: in Lioneye's Watch with Tarkleigh; open his list, shoot nothing, choose "Sell Items"
  through the real click path; give the player a bag of 10 mixed items (normal, magic and rare, identified and
  not, a Scroll of Wisdom, a flask, a gem) and an equipped helmet; put a Rusted Sword and a magic helmet on the
  grid through clicks; shoot `vendor_sell_window.png`; log AC3 to AC5 and AC8 (offers for each case,
  refusals, Ctrl + click, closing) and the frame times of AC9.
- `vendor_sell_accept`: the same panel with 4 Scroll Fragments and 19 Transmutation Shards in the bag; offer a
  normal and a magic item; click Accept; shoot `vendor_sell_accept.png`; log AC6. Then fill the bag and repeat
  with an offer that needs a free cell, shoot `vendor_sell_accept_full.png` and log AC7.

# Allowed differences
- The amounts of fragments and shards are the project's own rule, not the real game's barter table.
- The installed game pays in gold (OD10); this item uses the TODO's shard rule on purpose and gold arrives
  with D11.
- The position of the upper grid and the Accept button on the panel picture may differ by a few pixels from the
  real window; the font is the project's.
- Items and numbers on the grid, the names and the modifiers come from the project's own lists.
