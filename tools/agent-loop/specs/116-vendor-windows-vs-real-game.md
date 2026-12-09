---
id: 116-vendor-windows-vs-real-game
title: Match the vendor purchase and sell windows to the real game
todo_item: QA06 Every panel: inventory, character panel, passive tree, stash, vendors, world panel, quest
completes_item: no
reference: 116-vendor-windows-vs-real-game.md
scenarios: qa_vendor_buy_window, qa_vendor_buy_hover, qa_vendor_sell_window
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
QA06 is done one or two panels per spec (spec 081 did the inventory). This is the **second slice: the
vendors' windows** (Tarkleigh's "Purchase" window and the "Sell" window). The one real picture of a
vendor window on this PC is `C:\Projects\poe-extract\tarkleigh_shop.png` (2560×1440, scale ×0.75 to
1920×1080); it shows the Purchase window with its stock. Put our window next to it and fix what a
player would notice: the window's size, the header plaque, the "Select Items To Buy" line, the three
tabs, the grid (cells, lines, the red and blue cell backgrounds, the empty cells), the "Highlight
Items" plate and search box, the close button, and the item hover.

The project docks the vendor window at the left edge of the screen on purpose (`VendorSellPanel`,
TODO's choice, reference F7 of spec 045); **the window's place on screen is not compared**, only its
size and the layout *inside* it.

# Scope
1. **Reference.** `tarkleigh_shop.png` for the Purchase window. For the Sell window and for a
   vendor item's hover tooltip with its price, find 1080p-or-better frames with `video-frames.py`
   (queries in the reference file); log the video id and time in `notes.txt`. A window with no usable
   frame is marked **UNVERIFIED** and judged by the numbers of the Purchase window it shares art with.
2. **Measure and compare per element**, ours (1920×1080 capture) against the reference scaled to
   1920×1080, each as a box relative to the window's top-left corner: the whole window, the header
   plaque ("Purchase"), the "Select Items To Buy" line, the three tabs, the grid box, the first and
   last cell, one 2×3 item's box, the "Highlight Items" plate, the search box, the close button.
3. **Fix the fixable differences**: positions inside the window, sizes, the art (the game's own UI
   pieces, cut with `cut_ui_piece.py`, never drawn shapes), text size and colour, the cell colours.
   State which constant moved (in `VendorBuyPanel` / `VendorSellPanel`) and by how much.
4. **The grid.** Count the real grid's columns and rows from the picture and compare with
   `VendorStock.COLUMNS` × `VendorStock.ROWS` (12 × 12 today). If the real grid has fewer rows, show only
   those rows and make the stock fit them (a stock change is allowed only for this).
5. **Hover.** Hovering a stocked item shows the item tooltip with its price (spec 045 AC); compare its
   box, price line and coin with the frame.
6. **Side-by-side images**: ours left, the reference right (the same crop of both), captioned.

# Out of scope
- The other panels of QA06 (character panel, passive tree, stash, world panel, journal, Escape menu,
  speech panels): later slices.
- The window's screen position, the minimap, the HUD and the world behind (QA02, QA05).
- What the window does (prices, stock, buying rules): look only, except Scope 4's row count.
- The window's tabs "-2-" and "-3-" having stock: they are drawn, not filled.
- Backlog lines of `tools/agent-loop/BACKLOG.md` are about the town's first-run look and `QuestTracker`: none
  belongs to the vendor panels.

# Acceptance criteria
- **AC1** `notes.txt` of `qa_vendor_buy_window` logs, for each element of Scope 2, our box and the
  reference's box (x, y, w, h relative to the window's top-left at 1920×1080; say how it was measured:
  by eye from the scaled picture, ±3 px). Each centre is within 10 px of the reference's and each width
  and height within 8 %; a larger gap is fixed or listed in AC6 as "not fixable" with the reason.
- **AC2** The window as a whole: the reference's box is about 691 × 718 px (it spans x 375–1297 and
  y 233–1190 of the 2560×1440 picture, ×0.75; the reference file works this out). Ours is within 8 %
  in both sizes (logged).
- **AC3** Grid: `notes.txt` logs our cell size, the real cell size (about 70 px at 2560×1440 = 52.7 px
  at 1080p, measured from the picture; both within 1 px of each other after the fix, or the gap listed
  in AC6), our columns × rows and the real ones, and the RGB of a "can use" cell, a "cannot use" cell and
  an empty cell for both (within 20 per channel).
- **AC4** Art: `notes.txt` names the UI atlas piece used for each element of AC1 and the piece the real
  game uses (same, or why it differs). `qa_vendor_buy_window.png` has no drawn rectangle or circle
  where the game has a UI piece, except the search box and cell backgrounds, which the notes name.
- **AC5** Text: for "Purchase", "Select Items To Buy", "-1-", "Highlight Items" and the sample text of
  the search box `notes.txt` logs our font size (px) and colour (RGB) and the reference's (cap height
  measured from the picture); sizes within 15 %, colours within 25 per channel.
- **AC6** `notes.txt` lists at least 8 numbered differences found (where, what a player would see,
  "fixed", "not fixable: reason" or "left out: reason"); each "fixed" shows in this build's screenshots
  or logged values (the constant, old and new value).
- **AC7** `qa_vendor_buy_hover` hovers a stocked item (a 2×3 body armour, and one in the grid's last
  occupied row) and logs the tooltip's box (w, h), the price line's text and colour (RGB) and whether a
  coin picture is drawn, next to the frame's values; widths within 10 %, colours within 25 per
  channel. The tooltip stays inside the screen (log its four edges). No frame found: **UNVERIFIED**,
  judged on the logged values only.
- **AC8** `qa_vendor_sell_window` logs the same table as AC1 for the Sell window (window, the two
  "Sell" / "Your offer" areas or the plaques the game has, the grid, the accept button, the close
  button) against the frame found; centres within 10 px, sizes within 8 %. Without a frame, only the
  numbers shared with the Purchase window (AC2, AC3) are checked and the notes say UNVERIFIED.
- **AC9** Compare images: `qa_vendor_buy_window_compare.png`, `qa_vendor_buy_hover_compare.png` and
  `qa_vendor_sell_window_compare.png` exist, ours left, the reference right; a scenario with no frame
  says **UNVERIFIED** on the image's caption in `notes.txt`.
- **AC10** Speed: the average frame time over 300 updates with the Purchase window open and a tooltip
  showing stays under 16.7 ms, and no frame goes over 50 ms in the capture, opening included.

# Capture scenarios (new, in `test/scenarios/Spec116VendorWindowsVsRealGame.java`, registered in `ScenarioRegistry`)
Built on the helpers of `Spec045VendorBuy` (`VendorBuyScript`, `openBuyWindow`) and `Spec041VendorSell`.
- `qa_vendor_buy_window`: a new game in Lioneye's Watch, the player next to Tarkleigh, "Purchase Items"
  clicked; shoot the full screen and the window crop; log AC1 to AC5, AC10, and the difference list
  (AC6, from a table in the scenario's code).
- `qa_vendor_buy_hover`: the same, then the mouse is placed on a body armour and on an item of the last
  occupied row in turn; shoot each; log AC7.
- `qa_vendor_sell_window`: Tarkleigh's "Sell Items" window with three items in the bag; shoot; log AC8.
  All three write their `_compare.png` (AC9).

# Allowed differences
- The real picture is 2560×1440; scaling by ×0.75 moves a measured edge by 1 to 2 px.
- The window's screen position (docked at the left on purpose), the world behind it, and the HUD.
- The stock's items: our game has fewer item pictures than the real vendor; compare the window, not
  the pictures. The real picture shows the "Inventory / Cosmetics" tabs, the party list and the Shop
  button, which this project does not have ("left out").
- Cell colours may differ by the 20 per channel of AC3 (the picture is a compressed capture with a
  dark overlay).
