---
id: 117-vendor-sell-window-look
title: Give the vendor sell window the header and grid border of the real game
todo_item: QA06 Every panel: inventory, character panel, passive tree, stash, vendors, world panel, quest
completes_item: no
reference: 117-vendor-sell-window-look.md
scenarios: qa_vendor_sell_look, qa_vendor_price_line
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA06 goes one or two panels per spec. Specs 081 (inventory) and 116 (the vendor Purchase window) are done.
This is the **third slice: the vendor Sell window**, which spec 116 only measured ("UNVERIFIED, no frame").
`tools/agent-loop/BACKLOG.md` (section 116) lists what is still wrong; this spec takes those lines:
the Sell window "still shows the old look" (teal "Buy | Sell" tabs and the vendor's name in the top bar,
while the Purchase window has a plaque), the missing thin grid border, the price line of the vendor
tooltip, and two small clean-ups of the Purchase window.

`VendorSell` (the game's own 1048×1084 picture, drawn at 0.672) already holds the real window's frame:
a teal top bar with no text, two plaque slots ("Items to Sell", "Vendor's Offer"), two dark fields and
the bottom plates. So the **art itself is the reference** for the boxes; frames of the real game are
only needed for the header text and the price line.

# Scope
1. **Header.** Remove the "Buy" and "Sell" tabs (`buyTab`, `sellTab`, the `BuySell…Tab…` pieces) and the
   vendor's name from the top bar of `VendorSellPanel` (the Buy tab was inert until D11 anyway: the
   Purchase window is opened from the vendor's own list). Put a header plaque like the Purchase window's
   (`VendorHeaderGeneric` 601×123, the same piece, scale and text style as `VendorBuyPanel`) centred on the
   top bar, with the text "Sell". Look first for a 1080p frame of the real Sell window
   (`video-frames.py`, queries in the reference) and use its header text if it differs; log the video id
   and time, or "none found" (**UNVERIFIED**, "Sell" is then the guess).
2. **Fields from the art.** The scenario scans `resources/poe/ui/npc/VendorSell.png` itself (the two near-black
   fields, the two plaque slots) and logs the boxes it finds next to the constants of `VendorSellPanel`
   (`FIELD_LEFT…LOWER_BOTTOM`, `PLAQUE_*`, `PLATE_*`); fix any constant that is more than 2 atlas px away.
3. **Grid border.** Try the game's `12x5_InventoryBorderTop|Bottom|Left|Right` pieces
   (`cut_ui_piece.py --find "12x5_InventoryBorder"`: 936×15, 936×15, 17×420, 17×420) around the Sell
   window's 12×5 bag-sized grid, as the inventory panel's bag grid does if it already uses them (look at
   `InventoryPanel` first and reuse its code). Keep them only if they sit flush with the cells; otherwise
   leave the grid as it is and log why. The Purchase window's 12×11 grid has no piece of its size: it
   stays as it is.
4. **Price line.** Look for a frame of a vendor item's tooltip (`video-frames.py`, queries in the reference).
   If one shows the price line, make ours match (wording, colour, coin picture if there is one: name the
   atlas piece, found with `cut_ui_piece.py --find`). If none is found, change nothing and log
   **UNVERIFIED**.
5. **Purchase window clean-ups** (BACKLOG, 116): `VendorBuyPanel.draw` draws the per-cell backings
   (one `drawRectangle` per covered cell, `isRed(item)` every frame) once per stock change into a cached
   image; the notes of spec 116's AC6 difference 12 (gold discs = sockets) say "probably" instead of stating
   it as fact.
6. **Side-by-side image**: `qa_vendor_sell_look_compare.png`, ours left; right: the frame if one was found,
   otherwise the Purchase window crop with the caption "UNVERIFIED: no frame of the Sell window".

# Out of scope
- The other panels of QA06 (character panel, passive tree, stash, world panel, journal, Escape menu,
  speech panels): later slices.
- What the Sell window does (offers, prices, Accept rules), the stock, the window's screen position.
- The Purchase window's grid border and its font (no piece / no Fontin; BACKLOG "differs from the game").
- The search box not working, the Inventory / Cosmetics tabs, party list and Shop button.
- Other BACKLOG lines (`QuestTracker` wrap bug, Nessa's first talk, "Monster level" in town).

# Acceptance criteria
- **AC1** `qa_vendor_sell_look` logs the header: the list of widgets in the top bar. No tab and no vendor
  name remain (count of tabs = 0, name drawn = false). The plaque's size is within 8 % of the Purchase
  window's plaque (246 × 47 px at 1080p, `Spec116VendorWindowsVsRealGame` `QaVendor.PLAQUE`), its centre
  within 10 px of the window's horizontal centre, its text "Sell" (or the frame's text, source logged).
- **AC2** The log gives the video id and time of the frame used for the header, or "none found
  (UNVERIFIED)".
- **AC3** For each of the two fields and the two plaque slots the log gives the box scanned from
  `VendorSell.png` (atlas px) and the box of the constant; each edge differs by at most 2 atlas px
  after the fix (the old and new value of any constant moved are logged).
- **AC4** Grid border: the log says "used" or "not used" for the `12x5_InventoryBorder` pieces. When used,
  it logs each piece's drawn box and the gap to the nearest cell edge (at most 2 px), and the RGB at the
  middle of the top border, which differs from the field's near-black by at least 20 in some channel.
  When not used, it logs the reason, which a reviewer can check against the cell positions logged.
- **AC5** Cell size of the Sell grid logged next to 53.1 px (the real vendor's, spec 116 reference F4);
  within 1 px.
- **AC6** `qa_vendor_price_line` hovers a stocked item in the Purchase window and logs the tooltip's last line
  (text, RGB, whether a coin piece is drawn and its name). With a frame: text and colour within 25 per
  channel of the frame's, the coin present if the frame has one. Without: the line "price line: UNVERIFIED,
  no frame found" and the video queries tried.
- **AC7** The Purchase window's backings are drawn from a cached image: `qa_vendor_price_line` logs the
  number of times the backing image was rebuilt over 300 updates with the window open (must be 1, or 2 if
  the stock changed once), and `notes.txt` of `qa_vendor_buy_window` still logs spec 116's grid RGB values
  unchanged within 5 per channel.
- **AC8** Spec 116's difference 12 text now contains "probably" (a reviewer greps the scenario source).
- **AC9** `qa_vendor_sell_look_compare.png` exists, ours left, caption in `notes.txt` (frame or UNVERIFIED).
- **AC10** Speed: over 300 updates with the Sell window open the average frame time stays under 16.7 ms and
  no frame goes over 50 ms, opening included; the same with the Purchase window and a tooltip showing.

# Capture scenarios (new, in `test/scenarios/Spec117VendorSellWindowLook.java`, registered in `ScenarioRegistry`)
Built on `VendorSellScript` and the helpers of `Spec116VendorWindowsVsRealGame` (`QaVendor`, `QaHud`).
- `qa_vendor_sell_look`: a new game, the player next to Tarkleigh, "Sell Items" clicked, three items in the
  bag (as `qa_vendor_sell_window` does); shoot the full screen and the window crop; log AC1 to AC5, AC9, AC10.
- `qa_vendor_price_line`: "Purchase Items" opened, the mouse on a 2×3 item, then 300 updates; shoot the
  tooltip; log AC6, AC7, AC10.

# Allowed differences
- The window's screen position (docked at the left on purpose) and the world behind it.
- Dialog font instead of Fontin (text widths differ by a few px).
- "Sell" as header text when no frame was found (logged UNVERIFIED).
- Our items' pictures and the stock's contents.
