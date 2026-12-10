# Reference: the vendor Sell window and the vendor price line (PoE 1)

Status: **verified** (game file or measured from a real picture) or **unverified**. Game data wins over the
wiki (`tools/agent-loop/GAME_DATA.md`). Continues `116-vendor-windows-vs-real-game.md` (Purchase window).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The game's picture of the Sell window is the UI atlas piece `VendorSell`, 1048×1084 (`Art/2DArt/UIImages/InGame/VendorSell`, page `InGame/2.dds`). Looking at it: a teal top bar with **no text**, an upper plaque slot and a lower plaque slot, two near-black fields, two plates at the bottom. So the real window has no drawn "Buy / Sell" tabs in the bar. | verified (piece size and look) | `cut_ui_piece.py --find "Vendor"`; `resources/poe/ui/npc/VendorSell.png` |
| F2 | The Purchase window's header is a separate plaque piece `VendorHeaderGeneric` 601×123 (the `Heist`, `Scourge`, `Expedition` versions are league art: not used), text "Purchase" on it (spec 116 F3, picture `tarkleigh_shop.png`). | verified for Purchase | `cut_ui_piece.py --find "VendorHeader"`; `C:\Projects\poe-extract\tarkleigh_shop.png` |
| F3 | The Sell window's own header text: the real game very probably puts a plaque like the Purchase one over the bar. The text ("Sell") and whether the plaque is the same piece are **unverified** until a frame is found. | **unverified** | needs video frames |
| F4 | The grid pieces for a 12×5 bag: `12x5_InventoryBorderTop` 936×15, `…Bottom` 936×15, `…Left` 17×420, `…Right` 17×420 (also `12x6_…` 845×9 / 10×444 for 12×6). 936 = 12 × 78 and 420 = 5 × 84 atlas px, close to the inventory's cell (78 atlas px wide at 0.68 = 53 px). | verified (sizes) | `cut_ui_piece.py --find "12x5_InventoryBorder"` |
| F5 | Real vendor grid cell: about 53.1 px at 1080p (70.6 px at 2560×1440 ×0.75), 12 columns, 11 rows in the Purchase window. | measured by eye | `tarkleigh_shop.png` (spec 116 F4) |
| F6 | The Purchase window's gold discs over the items are *probably* the items' socket display; not checked on a frame. | **unverified** | `tarkleigh_shop.png` |
| F7 | The vendor item tooltip's price line (wording, colour, coin picture): **not on this PC**. A 3.25+ gold vendor shows a gold price; the exact line is unverified. | **unverified** | needs video frames |

## What to look for in reference pictures
- The Sell window's top bar: is there a plaque, what does it say, is the vendor's name shown anywhere.
- The thin border around the grid in the Sell window and whether its corners are rounded.
- The tooltip's bottom line: text, colour, a coin icon beside the number.

## Search queries for gameplay frames
- `path of exile sell items to vendor window 1080p` (3.25 or later)
- `path of exile act 1 Tarkleigh sell vendor recipe`
- `path of exile vendor item tooltip price gold`
- `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` then `frames <id> <start> <end> [every]`.
  Spec 116's search found nothing usable; try other words and also footage of the Sell window with "Vendor's
  Offer" visible. Write the video id and the time of every frame used into `notes.txt`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
