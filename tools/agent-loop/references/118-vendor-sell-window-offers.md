# Reference: inside the vendor Sell window (PoE 1)

Status: **verified** (measured from a real picture) or **unverified**. Continues
`117-vendor-sell-window-look.md` (header, fields) and `116-vendor-windows-vs-real-game.md`.
The only real picture of the Sell window is a video frame; there is no data-table row for UI layout
(`GAME_DATA.md`), so every position below is read from the frame.

## Source frames (all native 1920 × 1080)
- YouTube `CmH2xLSFf9w`, still `tools/agent-loop/runs/.web-cache/video/CmH2xLSFf9w/0-180-10/f004.png`
  (0:30, header) and `f008.png` (1:10, the empty window with the hint). If the cache is gone:
  `python -X utf8 tools/agent-loop/video-frames.py frames CmH2xLSFf9w 0 180 10`.
- YouTube `tlYXcrKsvSQ` at 0:28: an older look (coin medallion over the plaque), says "Sell". Not used for the
  layout.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The window's upper plaque reads "`<Vendor>`'s Offer" ("Nessa's Offer"), the lower "Your Offer". The upper field is therefore what the vendor gives, the lower is where the player puts items. | verified (read on the frame) | `f008.png` |
| F2 | Both fields are grids of 12 columns × 5 rows of dark cells with thin brown-gold lines. Upper grid about x 308-945, y 265-527; lower about x 308-945, y 572-835 (the lower field spans y 572-838). Pitch about 53 px (637 / 12 = 53.1; 5 rows ≈ 265 px). Matches spec 116's vendor cell of 53.1 px. | verified (measured by eye on the frame, ±2 px) | `f008.png` |
| F3 | An empty lower grid shows "PLACE YOUR ITEMS HERE TO OFFER THEM TO THE VENDOR" (small capitals, off-white, about 18 px high letters) centred in it: centre x about 627, y about 704. | verified | `f008.png` |
| F4 | Bottom plates: "ACCEPT" on the left (x 332-480, y 850-886), "CANCEL" on the right (x 772-924, y 850-886). Cancel's letters are orange, Accept's grey (nothing offered yet, so disabled). Small capitals. | verified (look, positions ±2 px); the colour values are for the implementer to read from the frame | `f008.png` |
| F5 | What Cancel does (empties the offer and closes the window, or only empties it) | **unverified** | no frame |
| F6 | Header plaque "SELL" (small capitals), centre x 627 against the window's 626; letters rgb(218,217,200) as read in spec 117. | verified | `f004.png`, spec 117 notes |
| F7 | The window's own art `VendorSell` (1048 × 1084 atlas px) has two plaque slots and two fields of equal height (rows 139-535 and 594-991 = 396 and 397 atlas px = 266 and 267 px at 0.672), i.e. 5 cells of 53 px each. So the 12 × 5 grid fits either field. | verified | `resources/poe/ui/npc/VendorSell.png`; spec 117 AC3 scan |
| F8 | Real game's trade rule (gold, vendor recipes) is not this project's (fragments and shards, spec 041): the vendor's offer grid shows the project's stacks. | project rule | spec 041 |
| F9 | The Inventory/Cosmetics tabs, party list and Shop button around the window are not in the project. | allowed difference | `f008.png` |

No table is cited: nothing here comes from `lookup.py` (UI layout is not in the tables; the 12 × 5 border
pieces and `VendorSell` sizes come from `cut_ui_piece.py --find`, spec 117's reference F1 and F4).

## What to look for in reference pictures
- Which field is the vendor's and which is the player's (upper = vendor's).
- The cells: do both fields draw the same cell art, are the lines visible.
- The hint's position and when it disappears (when the first item lies on the grid: **unverified**, assumed).
- Letter colours of ACCEPT / CANCEL when enabled (a frame with an item on the grid would show Accept in the
  same orange: **unverified**).

## Search queries for gameplay frames (to settle F5 and the enabled Accept look)
- `path of exile sell items to vendor window 1080p`
- `path of exile act 1 Nessa sell items to vendor offer`
- `path of exile vendor recipe sell items cancel button`
- `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` then `frames <id> <start> <end> [every]`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- YouTube `CmH2xLSFf9w` 0:30 and 1:10 (spec 117 review).
