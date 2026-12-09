# Reference: the vendor windows of PoE 1 (Purchase and Sell)

Status: **verified** (game file or measured from a real picture) or **unverified**. Game data wins over
the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Real picture: `C:\Projects\poe-extract\tarkleigh_shop.png`, 2560×1440 (scale ×0.75 for 1920×1080): Tarkleigh's Purchase window open, the inventory open at the right. | verified | file on this PC |
| F2 | The Purchase window spans about x 375–1297, y 233–1190 of the picture (read by eye on the picture; ±8 px), i.e. 922 × 957 px, so about **691 × 718 px at 1080p**. Ours: `VendorBuy` UI piece 1055×1098 drawn at 0.68 (`PICTURE_SCALE`) = 717 × 747, +3.8 % and +4.0 %: inside the 8 % limit. | by eye (unverified pixels); piece size verified | picture F1; `cut_ui_piece.py --find "VendorBuy"` (`VendorBuy` 1055×1098) |
| F3 | Layout in the picture (2560 px scale, by eye): header plaque "PURCHASE" centred at the top (x 703–970, y 240–290) with laurel ornaments each side and a round close button at the right (x ≈ 1268, y ≈ 266); line "Select Items To Buy" in dim gold at x 410–632, y ≈ 328; three small tabs "-1-" "-2-" "-3-" (x 727–950, y 311–344, the first lit); the grid below (x 413–1260, y 347–1122); at the bottom an ornate plate with an "i" icon, "Highlight Items" and a search box with an "x" (x 520–1165, y 1135–1190). | by eye (unverified pixels) | picture F1 |
| F4 | The grid: cells about 70 px wide at 2560×1440 (a 2-cell-wide item such as a staff or body armour is about 140 px), so about **52.7 px at 1080p**; 12 columns (847 px ÷ 70.6 = 12.0). Rows: 775 px ÷ 70.6 = about 11, to be counted again by the implementer on the full-size picture. The project's stock grid is 12 × 12 (`VendorStock.COLUMNS` / `ROWS`). | columns verified; rows **unverified** (count again) | picture F1 |
| F5 | Cell backgrounds: a stocked item has a dark navy cell when the character can use it and a dark red (maroon) one when requirements are not met; empty cells are near black with a faint diamond pattern. The project's `CAN_USE` is RGB (18, 24, 66) and `CANNOT_USE` (84, 16, 16): the implementer samples the real picture's pixels and logs them. | colours by eye (unverified RGB) | picture F1; `VendorBuyPanel` constants |
| F6 | Each item shows its picture over the cells it covers and a pair of gold-ringed "price" buttons (two round discs joined by a diamond) over it: this is the picture's "unaffordable / purchase" overlay on the items in this capture. **Unverified** what the discs mean; the project need not copy them. | unverified | picture F1 |
| F7 | Art pieces known for the window: `VendorBuy` 1055×1098, `VendorSell` 1048×1084, `VendorHeaderGeneric` 601×123 (`VendorHeaderHeist`, `…Scourge`, `…Expedition` are league versions: not used), tab pieces `BuySellTab{Active,Inactive}{Left,Middle,Right}` 83×61 (spec 045 reference F8). | verified | `cut_ui_piece.py --find "VendorBuy"`; spec 045 reference |
| F8 | Sell window: **no real picture of it on this PC.** In the game it has two grids (the vendor's "items you offer" and the player's inventory is separate) and a "Sell" confirm; the layout must be read from video frames. | unverified | needs video frames |
| F9 | The tooltip of a vendor item shows a price line with a coin icon ("Price: 36 [coin]" style) at its bottom. | **unverified**; read from a frame | gameplay |

## What to look for in reference pictures
- The plaque, the laurel ornaments and the close button: their sizes relative to the window.
- The grid's top-left corner relative to the window's, the cell size, the thin lines between cells, how
  pale the blue and red cells are, the faint diamond pattern in empty cells.
- The bottom plate: the "i" icon, the text, the search box and its "x".
- On a hover: the tooltip's width, its price line and where it sits next to the cursor.

## Search queries for gameplay screenshots
- `path of exile vendor purchase items window gold price` (3.25 or later: the gold vendors)
- `path of exile act 1 Tarkleigh shop weapons`
- `path of exile vendor sell window offer items`
- `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` then `frames <id> <start> <end> [every]`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
