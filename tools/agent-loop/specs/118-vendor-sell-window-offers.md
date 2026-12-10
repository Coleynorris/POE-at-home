---
id: 118-vendor-sell-window-offers
title: Lay out the vendor sell window like the real one: vendor's offer on top, your offer below, Cancel button
todo_item: QA06 Every panel: inventory, character panel, passive tree, stash, vendors, world panel, quest
completes_item: no
reference: 118-vendor-sell-window-offers.md
scenarios: qa_vendor_sell_offers, vendor_sell_window, vendor_sell_accept
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA06 goes one or two panels per spec. Done: inventory (081), vendor Purchase window (116), vendor Sell
window header and fields (117). This is the **fourth slice: what is inside the vendor Sell window**.
Spec 117's reviewers found a real frame (YouTube `CmH2xLSFf9w`, 0:30 and 1:10; stills
`tools/agent-loop/runs/.web-cache/video/CmH2xLSFf9w/0-180-10/f004.png` and `f008.png`, native 1080p) and
listed the differences in `tools/agent-loop/BACKLOG.md` (section 117). This spec takes all of them that are
about the window's inside:

1. the real window is the other way round: the **upper** field is the vendor's offer (plaque
   "`<Vendor>`'s Offer", e.g. "Nessa's Offer"), the **lower** field is the player's (plaque "Your Offer");
   ours has "Items to Sell" on top and "Vendor's Offer" below;
2. **both** fields are 12 × 5 grids of cells (ours: only the player's grid has cells, the vendor's field is
   plain black);
3. an empty "Your Offer" grid shows "Place your items here to offer them to the vendor";
4. the right plate has a **Cancel** button (ours: an empty plate), and the buttons are small capitals
   ("ACCEPT", "CANCEL"), Cancel in orange when it can be used and Accept grey while there is no offer.

# Scope
1. **Swap the two fields' jobs** in `VendorSellPanel` (`src/Exile/ui/VendorSellPanel.java`):
   - the player's grid (`offered`, 12 × 5, the bag's cells and rules) moves to the **lower** field
     (`LOWER_TOP`…`LOWER_BOTTOM`), centred in it as it is centred in the upper one now
     (`gridOffsetX/Y`, `picture()`, `gridBounds()`, `cellCentre()`, `columnAt/rowAt`, `isOverGrid`);
   - the vendor's offer moves to the **upper** field: the payment stacks fill a 12 × 5 grid of the same
     cells from the top-left, one stack per cell, each with its icon and count as now
     (`drawOffer`, `offerBounds()` now returns the upper field);
   - `picture()` lays the `InventorySquare` cells in **both** fields (same cell size, same centring);
   - the plaques: upper = vendor's name + "'s Offer" (name from `vendorName`; "Vendor's Offer" if empty),
     lower = "Your Offer" (`drawTexts`, `plaqueBounds`'s doc comment, the `upper` argument keeps meaning the
     upper plaque).
   Nothing about what the window *does* changes: rules, prices, Accept, Ctrl + click, closing returns the
   items. Scenarios that click on cells go through `cellCentre`, so they keep working; fix any that read
   the old positions.
2. **Hint.** While `offered` is empty, draw "Place your items here to offer them to the vendor" centred on
   the lower field (the real frame: centre x 627, y 704 on the 1080p still, the window's centre being
   x 626 and the lower field's y 572-838). The hint is not drawn once an item is on the grid.
3. **Cancel.** Add a `UiButton` "Cancel" on the right plate (the mirror of the left plate:
   `FRAME_LEFT + FRAME_RIGHT - PLATE_RIGHT`…`- PLATE_LEFT`, same rows; scan `VendorSell.png` for the plate
   and fix the constants if the scan is more than 2 atlas px away). Its click gives every offered item back
   to the bag (as closing does, `overflow` when the bag is full), empties the grid and leaves the window
   open. Whether the real Cancel also closes the window is **UNVERIFIED** (log it; keep the window open).
   It is enabled only while the grid holds an item.
4. **Button look.** Measure the real frame's button letters (colours of "ACCEPT" and "CANCEL", their height
   and case) and make `UiButton` text for these two buttons match: capital letters, Cancel in the frame's
   orange when enabled, Accept in the frame's grey while disabled and the orange when enabled. If
   `UiButton` is shared, add an option (a colour or small-capitals flag) that only these two use; no other
   panel's button changes.
5. **Plaque text colour.** Measure the frame's plaque letters ("Nessa's Offer" is dimmer, "Your Offer"
   brighter, or equal: log the RGB of each) and the header's "SELL" (spec 117 logged rgb(218,217,200) against
   our rgb(240,227,175)); set `VendorHeader`'s text colour for this window to the frame's if it differs
   by more than 25 per channel. The Purchase window keeps its own (its frame, `tarkleigh_shop.png`, is the
   reference there): the colour is an argument, not a change of the shared default, unless the Purchase
   window's measured colour agrees.
6. **Side-by-side image** `qa_vendor_sell_offers_compare.png`: ours left, `f008.png` of the real frame
   right (the empty window with the hint), and a second pair below with ours holding two items and the
   vendor's offer filled.

# Out of scope
- The price line of the vendor's item tooltip (no frame found in specs 116 and 117; BACKLOG line stays).
- The Purchase window (its grid border, font, search box, empty cells between items).
- The 1 px grey grid ring (VendorSell's own line already is that, spec 117 AC4).
- Fontin (Dialog stands in), the gold price rule (`GoldPrices.java`), the window's screen position.
- The other QA06 panels (character panel, passive tree, stash, world panel, journal, Escape menu, speech
  panels): later slices.
- Other BACKLOG lines (`QuestTracker` wrap bug, Nessa's first talk, "Monster level" in town).

# Acceptance criteria
- **AC1** `qa_vendor_sell_offers` logs the plaques: upper text (must be `<vendor name>'s Offer`, for the
  scenario "Nessa's Offer" if it talks to Nessa, else the vendor's own name) and lower text "Your Offer",
  each with the box of its text and the box of the plaque slot (`plaqueBounds(true|false)`); the text is
  inside its slot and its centre within 6 px of the slot's centre.
- **AC2** The log gives the grid of the player's offer (`gridBounds()`) and the vendor's grid: columns 12,
  rows 5, cell size, and for each the distance of its left, right, top and bottom edge to the field it sits
  in (`offerBounds()` for the upper, the lower field for the player's: scanned boxes of spec 117's AC3).
  Both grids are inside their field (every distance ≥ 0 and ≤ 6 px) and the cell size is within 1 px of
  53.1 (real: 637 px / 12, from `f008.png`).
- **AC3** `qa_vendor_sell_offers` samples the RGB of the centre of cell (0,0), (11,0), (0,4) and (11,4) of
  **each** field in the screenshot; each differs from the plain field's near-black by at most 25 per
  channel in the empty window (the cell art, not the black field, is what is drawn), and the log says the
  `InventorySquare` piece was drawn in both fields: the cell lines (the RGB at a cell's edge) differ from the
  cell centre by at least 6 in some channel in both fields.
- **AC4** Behaviour of the swap, logged as values: with three items offered through `cellCentre` (clicks and
  one Ctrl + click) `getOffered()` holds 3 items, every one has its box inside the **lower** field, the
  offer shown in the upper field equals `describeOffer()`, and each payment stack's cell is in the upper
  field's first cells in order (cell (0,0) first). After Accept the lower grid is empty, the bag holds the
  payment, the upper field is empty again. The old scenarios `vendor_sell_window` and `vendor_sell_accept`
  still give the same notes (counts, offer text, item counts).
- **AC5** Hint: with an empty grid the screenshot has the hint text; the log gives its box and centre
  (within 8 px of the lower field's centre horizontally and vertically) and the count of bright
  (sum of channels > 450) pixels inside the box (> 150). With one item on the grid the count of bright pixels
  in the same box is lower by at least half, and the log says "hint drawn = false".
- **AC6** Cancel: the log gives its box (centre within 6 px of the mirror of the Accept button's centre
  across the window's centre, size within 4 px of Accept's) and its state with an empty grid (disabled) and
  with items (enabled). After a click with three items on the grid: `getOffered()` is empty, the bag holds
  the three items again at free cells (item count of the bag back to the value before the offer), the
  window `isOpen()` is true, and the log says "Cancel: window stays open (real game UNVERIFIED)".
- **AC7** Buttons look: the log gives the real frame's letter colours (read from `f008.png`) and ours, for
  "ACCEPT" (disabled) and "CANCEL" (enabled): each within 40 per channel (brightest 5 % of the letter
  pixels' mean), letters capital (shown label upper case), and letter height within 3 px of the frame's.
- **AC8** Plaque colours: the log gives the frame's RGB for "Nessa's Offer", "Your Offer" and "SELL" and
  ours; ours within 40 per channel of each, or the log says why not for that one.
- **AC9** `qa_vendor_sell_offers_compare.png` exists, ours left; `notes.txt` has its caption naming the video
  id `CmH2xLSFf9w` and times 0:30 / 1:10.
- **AC10** Speed: over 300 updates with the Sell window open, three items offered and the hover on a cell,
  the average frame time stays under 16.7 ms and no frame goes over 50 ms, opening included.

# Capture scenarios (new, in `test/scenarios/Spec118VendorSellWindowOffers.java`, registered in `ScenarioRegistry`)
Built on `VendorSellScript` and the helpers of `Spec117VendorSellWindowLook` (the field scan,
the compare-image code).
- `qa_vendor_sell_offers`: a new game, the player next to Nessa (or Tarkleigh), "Sell Items" clicked, three
  sellable items in the bag (as `qa_vendor_sell_look` does). Shoot 1: the empty window (full screen and the
  window crop). Log AC1, AC2, AC3, AC5 (hint), AC6 (disabled state), AC7, AC8. Then offer three items
  (two by click, one by Ctrl + click), shoot 2, log AC4, AC5 (hint gone), AC6 (enabled state, click on Cancel,
  results), offer them again, run 300 updates and log AC10. Write the compare image (AC9).
Existing scenarios named under `scenarios` (`vendor_sell_window`, `vendor_sell_accept`, from spec 041) are
run by the implementer to check AC4's "same notes".

# Allowed differences
- The window's screen position (docked at the left on purpose) and the world behind it.
- Dialog font instead of Fontin (small capitals approximated by upper case; text widths differ by a few px).
- Our items' pictures; the payment types (Scroll Fragment, shards) are the project's barter, not the real
  gold.
- No gold counter, no vendor-offer-in-gold: the project pays in fragments and shards (spec 041).
