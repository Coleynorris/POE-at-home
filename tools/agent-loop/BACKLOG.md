# Backlog (findings of accepted features that did not fail them; the planner reads this)

The loop appends a section per accepted feature: the reviewers' `fixes` and `differences_from_game`.
Tick a line when a later spec takes care of it. Lines carried over by hand from the review of 2026-12-08:

## 114-first-run-town-leg-vs-real-game (2026-12-04, copied from its verdicts)
- [ ] fix (claude-code): a line-wrap bug in `QuestTracker`.
- [ ] differs from the game: Nessa opens an option list instead of her introduction on the first talk.
- [ ] differs from the game: "Monster level: 13" is shown in town (hidden in normal play since the F3 toggle; still wrong when shown).

## 116-vendor-windows-vs-real-game (2026-12-09)
- [ ] fix (claude-code): VendorBuyPanel.draw (about line 390): the per-cell backing loop calls canvas.drawRectangle once per covered cell and isRed(item) every frame. It is cheap at 24 items, but the backings could be baked into the frame once per stock change.
- [ ] fix (claude-code): AC6 difference 12 states that the gold discs in the real picture are the items' sockets. The reference marks this as unverified, so word it as 'probably' or check it on a frame.
- [ ] fix (claude-code): Look for a 1080p frame of the Sell window and of a vendor item's tooltip price line (coin picture?) again with video-frames.py. AC7 and AC8 remain UNVERIFIED.
- [ ] differs from the game (claude-code): The grid's thin rounded gold border is not drawn: no atlas piece was found.
- [ ] differs from the game (claude-code): The font is Java's Dialog, not Fontin; 'Purchase' is about 7 px narrower than the real one.
- [ ] differs from the game (claude-code): The hover price line is plain white 'Cost: N Gold' with no coin picture. The real game's line is unverified.
- [ ] differs from the game (claude-code): The Sell window's own plaques, grid and Accept button were not compared with the real game (no frame); only the scale and the close button were changed.
- [ ] differs from the game (claude-code): The search box is a drawn black field with a rim, and the search is not functional (as before).
- [ ] fix (claude-data): Find a real frame of a vendor item tooltip: the price line shows 'Cost: 38 Gold' in plain white text with no coin picture. Make it match the real game when a frame exists.
- [ ] fix (claude-data): Find a real frame of the Sell window and compare its two plaques, grid and Accept button; they are only logged today.
- [ ] fix (claude-data): Draw the thin rounded gold border of the grid when an atlas piece for it is found.
- [ ] differs from the game (claude-data): The vendor tooltip price line reads 'Cost: 38 Gold' in white with no coin picture. The real game's wording and coin are unverified.
- [ ] differs from the game (claude-data): The grid's thin rounded gold border is missing because no atlas piece was found.
- [ ] differs from the game (claude-data): The Fontin font is replaced by Dialog, and 'Purchase' is about 7 px narrower than the real one.
- [ ] differs from the game (claude-data): The Sell window's own layout is not verified against a real frame.
- [ ] differs from the game (claude-data): The Inventory/Cosmetics tabs, the party list and the Shop button are not in the project (allowed by the spec).
- [ ] fix (claude-look): Sell window (VendorSellPanel) still shows the old look: teal 'Buy | Sell' tabs plus a 'Tarkleigh' title, black 'Vendor's Offer' field and an unlabelled black box beside Accept. The Purchase window has a 'Purchase' plaque and -1- -2- -3- tabs, so once a real Sell frame is found this window should get the same plaque, tabs, grid frame and bottom plate.
- [ ] fix (claude-look): Find a 1080p+ PoE 1 frame of the vendor item tooltip with its price and check whether the real game draws a gold coin next to the price ('Cost: 38 Gold' is plain text here).
- [ ] fix (claude-look): The grid's thin rounded gold border is missing: find the atlas piece for it.
- [ ] fix (claude-look): Our stock leaves empty cells between items; the real vendor packs the items from the top-left.
- [ ] differs from the game (claude-look): No Fontin: Dialog stands in, so 'Purchase' is about 7 px narrower than the real one.
- [ ] differs from the game (claude-look): The grid's thin gold rounded border is missing (AC6 difference 11).
- [ ] differs from the game (claude-look): The stock has empty cells between items and different item pictures; the real window packs the items.
- [ ] differs from the game (claude-look): The real Purchase window has Inventory/Cosmetics tabs, a party list and a Shop button, which this project does not have (allowed).
- [ ] differs from the game (claude-look): Tooltip price line is plain white text with no coin picture; the real one is unverified.
- [ ] differs from the game (claude-look): The Sell window keeps the old teal Buy/Sell tab header; its real look is unverified.
