# Reference: the inventory panel and item tooltips of PoE 1

Status: **verified** (game file or measured from a real picture) or **unverified**. Game data wins
over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Real picture: `C:\Projects\poe-extract\inventory.png`, 2560×1440; scale ×0.75 for 1920×1080. Shows a new character with the inventory open on the right, full height. | verified | file on this PC |
| F2 | In that picture (displayed at 2000 px wide, ×1.28 to original, ×0.96 to 1080p), the panel spans x about 1310–2000 of 2000 (so about 1258–1920 at 1080p), full height; title "INVENTORY" in gold small caps on an ornate gold header, "INVENTORY" and "COSMETICS" tabs either side, a round gold close button at the top right. By eye, ±8 px | unverified | measured by eye |
| F3 | Equipment area: main hand tall slot at the left, off hand tall at the right, helmet top centre, body armour tall centre, amulet small right of the helmet, two small ring slots, gloves bottom left, boots bottom right, belt a wide short slot under the body armour; faint silhouettes of the item type inside empty slots; five flask slots in a row at the bottom of the equipment area (two red, one blue in the picture) | verified (layout) / unverified (pixels) | picture F1 |
| F4 | Gold: a coin icon and the number ("49") in the strip at the lower left of the equipment area | verified | picture F1 |
| F5 | Bag grid: 12 columns × 5 rows of square cells with a dark background and thin darker lines, under the equipment area; stack counts at the cell's top left (small white digits; "3" at the right end in the picture) | verified | picture F1; Inventory size W:Inventory |
| F6 | The project draws side panels at 68 % (`INVENTORY_SCALE`, panel height = screen height); UI pieces: `InventoryPanelUpperBackground`, `InventorySquare`, `12x5_InventoryBorder*`, `PanelTitleBar`, `PanelFrameBottom`, `ButtonCloseNormal`, `MarketIconGold` (check sizes with `cut_ui_piece.py --find "Inventory|PanelTitle|Gold"`) | verified (names from earlier work) | `C:\Projects\poe-extract\out\ui\uiimages1.txt` |
| F7 | Tooltip colours: name white (normal `#C8C8C8`), blue (magic `#8888FF`), yellow (rare `#FFFF77`); modifier lines blue `#8888FF`; requirement values white; the box is dark with a header picture per rarity and separators | unverified (check against frames) | W:Item_rarity; frames |
| F8 | The tooltip appears beside the cursor and is moved so that it stays on screen | unverified | gameplay |
| F9 | Not in this project: Cosmetics tab, weapon-swap buttons "I / II", the HUD Shop and Menu buttons | verified | picture F1 |

## What to look for in reference pictures
- Panel edges and header ornament; where the equipment slots sit relative to the panel's top.
- Empty-slot silhouettes (faint, grey-blue), the slot frame colour, the gap between slots.
- Flask slots: narrow tall cells with a bottle in them; the gold strip's coin.
- Bag cells: size (about 47 px at 1080p for the real panel, **unverified**), line colour, background.
- Tooltips: header art, name font (Fontin small caps), blue modifiers, grey requirement lines, box width.
- Ignore the world, the minimap, the party list and the chat.

## Search queries for gameplay screenshots
- `path of exile inventory panel 1080p gameplay act 1`
- `path of exile item tooltip magic rare 1080p`
- `poewiki Inventory`, `poewiki User_interface`
- then `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` and
  `frames <id> <start> <end> [every]`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
