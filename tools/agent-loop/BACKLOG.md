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

## 117-vendor-sell-window-look (2026-12-09)
- [ ] fix (claude-code): qa_vendor_price_line: 'coin piece drawn = false' is a hard-coded string (Spec117VendorSellWindowLook.writePriceLine), not measured; if a coin piece is ever added the note will still say false. Derive it from the tooltip code or the shot.
- [ ] fix (claude-code): AC4's 'why not' reasoning is about overlap with the field and frame, not the spec's 'flush with the cells' test (they are flush by construction); the decision is sound, but log the measured gap if the spec is kept.
- [ ] differs from the game (claude-code): The real Sell window labels the upper field "<Vendor>'s Offer" and the lower one "Your Offer" (ours: "Items to Sell" / "Vendor's Offer", other way round), shows the vendor's offer as a 12x5 grid (ours: plain black field), has a Cancel button on the right plate, and shows 'Place your items here to offer them to the vendor' when the grid is empty.
- [ ] differs from the game (claude-code): Grid ring: the real window shows a 1 px grey line; ours relies on VendorSell's own line, with the 12x5_InventoryBorder pieces not used.
- [ ] differs from the game (claude-code): Vendor price line unverified (no frame found): 'Cost: N Gold', text only, white.
- [ ] differs from the game (claude-code): Title colour on our plaque rgb(240,227,175) vs real rgb(218,217,200).
- [ ] fix (claude-data): Backlog: the real Sell window labels the upper field "<Vendor>'s Offer" (the log read "Nessa's Offer") and the lower field "Your Offer". Ours reads "Items to Sell" on top and "Vendor's Offer" below.
- [ ] fix (claude-data): Backlog: the real vendor's offer is a 12x5 grid, there is a Cancel button on the right plate, and an empty offer grid shows "Place your items here to offer them to the vendor".
- [ ] fix (claude-data): Find a real frame of the vendor item tooltip's price line (wording, colour, coin) to settle F7.
- [ ] differs from the game (claude-data): The upper and lower field labels are 'Items to Sell' and 'Vendor's Offer'. The real game has "<Vendor>'s Offer" on top and 'Your Offer' below, and the order is the other way round.
- [ ] differs from the game (claude-data): The vendor's offer is not a 12x5 grid. There is no Cancel button and no 'Place your items here...' hint.
- [ ] differs from the game (claude-data): The header text colour rgb(240,227,175) differs from the real frame's rgb(218,217,200). Both come from the shared Purchase plaque style, so this is a look matter.
- [ ] differs from the game (claude-data): The grid has no 12x5_InventoryBorder pieces. The real window has a thin 1 px grey line, which is already in VendorSell's art.
- [ ] differs from the game (claude-data): The price line is 'Cost: 38 Gold' in plain text with no coin piece. The real line is unverified (no frame found).
- [ ] differs from the game (claude-data): The price counts only the base's DropLevel (GoldPrices.java comment), without the modifiers' gold value.
- [ ] fix (claude-look): Show a 12x5 cell grid in the lower 'Vendor's Offer' field. It is plain black in qa_vendor_sell_look.png, while the real window shows a grid in both fields.
- [ ] fix (claude-look): Swap the labels to match the real game: the upper plaque is '<Vendor>'s Offer' and the lower is 'Your Offer'. Ours reads 'Items to Sell' over the upper field and 'Vendor's Offer' over the lower.
- [ ] fix (claude-look): Draw the Accept and Cancel buttons in the orange small-capitals style of the real game. Ours is a grey 'Accept' and an empty black plate where Cancel should be.
- [ ] differs from the game (claude-look): The lower 'Vendor's Offer' field has no cell grid; the real game draws a 12x5 grid in both fields.
- [ ] differs from the game (claude-look): Field labels are swapped or worded differently from the real game ('Items to Sell' / 'Vendor's Offer' against '<Vendor>'s Offer' / 'Your Offer').
- [ ] differs from the game (claude-look): Accept is grey and Cancel is missing; the real buttons are orange, with both visible.
- [ ] differs from the game (claude-look): The empty-offer hint 'Place your items here to offer them to the vendor' is missing.
- [ ] differs from the game (claude-look): The header text uses the dialog font and a slightly warmer colour: rgb(240,227,175) against the frame's rgb(218,217,200).
- [ ] differs from the game (claude-look): The price line has no coin picture and is unverified against a real frame.

## 118-vendor-sell-window-offers (2026-12-09)
- [ ] fix (claude-code): Enabled Accept shares Cancel's orange; confirm against a real frame with an offer when one is found.
- [ ] fix (claude-code): The sell cell (53.08) differs from the bag cell (53.29) by 0.2 px, so an item dragged between bag and grid changes size very slightly; harmless, but both could share one cell size if the Purchase window is later made to match.
- [ ] differs from the game (claude-code): On the real empty window CANCEL is orange (enabled); ours is grey until an item is offered, as the spec asks.
- [ ] differs from the game (claude-code): Letters are bold Dialog, not Fontin, and narrower (ACCEPT 44 px against 57, hint 426 against 456).
- [ ] differs from the game (claude-code): The cell lines of InventorySquare are fainter than the real window's.
- [ ] differs from the game (claude-code): The vendor's grid shows the project's fragments and shards, not gold.
- [ ] differs from the game (claude-code): What the real Cancel does (also close the window) is unverified; ours keeps the window open.
- [ ] fix (claude-data): Cancel is greyed with an empty grid by spec, but the real frame shows CANCEL orange (enabled) with nothing offered; consider following the real game in a later spec.
- [ ] fix (claude-data): The enabled ACCEPT colour reuses Cancel's orange; it is UNVERIFIED and should be checked when a real frame with an offer is found.
- [ ] fix (claude-data): The InventorySquare cell lines are fainter than the real window's brown-gold lines.
- [ ] differs from the game (claude-data): Cancel is disabled while the grid is empty; in the real frame it is orange and enabled with nothing offered (set by the spec).
- [ ] differs from the game (claude-data): What the real Cancel does (also closes the window or not) is UNVERIFIED; ours keeps the window open.
- [ ] differs from the game (claude-data): The enabled Accept colour is UNVERIFIED (Cancel's orange is used).
- [ ] differs from the game (claude-data): The header 'SELL' colour rgb(240,227,175) differs from the real rgb(221,217,186) by up to 19 per channel; it is shared with the Purchase window.
- [ ] differs from the game (claude-data): Letters are bold Dialog, narrower than Fontin (ACCEPT 44 against 57 px, hint 426 against 456 px); letter height 11/13 against the real 10/13.
- [ ] differs from the game (claude-data): The vendor's offer shows the project's fragments and shards instead of gold.
- [ ] differs from the game (claude-data): The scenario talks to Tarkleigh, so the plaque reads 'Tarkleigh's Offer' instead of 'Nessa's Offer'.
- [ ] differs from the game (claude-data): The cell lines are fainter than the real window's.
- [ ] fix (claude-look): Make the plaque and button text larger and slightly warmer (the real plaque letters read bigger and more orange-gold than ours).
- [ ] fix (claude-look): Make the InventorySquare cell lines in the Sell window a little stronger, to match the real brown-gold grid lines.
- [ ] fix (claude-look): Re-check the Cancel and Accept enabled looks if a real frame with an offer is found.
- [ ] differs from the game (claude-look): Plaque and button letters are smaller and a bit dimmer than the real ones (Dialog font, allowed).
- [ ] differs from the game (claude-look): The cell lines of the bag's InventorySquare art are fainter than the real grid's.
- [ ] differs from the game (claude-look): The real Cancel is orange (enabled) even with an empty offer, while ours is grey until an item is offered (as the spec asks).
- [ ] differs from the game (claude-look): The hint is bold white, a little narrower than the real one (426 against 456 px).
- [ ] differs from the game (claude-look): No mouse cursor in the real frame is expected in ours.

## 119-character-panel-vs-real-game (2026-12-09)
- [ ] fix (claude-code): Add a unit check or scenario note for the tab positions. Today they only get checked through the pixel measurement in qa_charpanel_look.
- [ ] fix (claude-code): Find a real frame of the Offence tab and check its line list and order. It is UNVERIFIED now.
- [ ] differs from the game (claude-code): Life and Mana are still listed at the end of the Defence tab. The real panel shows them in the header only. This is kept because charpanel_values reads them there.
- [ ] differs from the game (claude-code): Tabs Misc and Charges, 7 Defence lines, the skill row, the portrait and the area icon are left out. The project has no values for them.
- [ ] differs from the game (claude-code): The Offence tab's lines and order are UNVERIFIED because no frame was found.
- [ ] differs from the game (claude-code): Dialog font stands in for Fontin, so some letter widths differ.
- [ ] fix (claude-data): Life and Mana are still listed as the last two lines of the Defence tab; the real panel shows them only in the header. Move them off the list once charpanel_values can read them from the header.
- [ ] fix (claude-data): Find a frame of the Offence tab to verify its labels and order (UNVERIFIED).
- [ ] differs from the game (claude-data): Life and Mana lines are kept at the end of the Defence tab; the real panel has them only in the header.
- [ ] differs from the game (claude-data): Misc and Charges tabs and 7 Defence lines (Energy Shield, regeneration, block, stun recovery, movement speed) are left out: the project has no values for them.
- [ ] differs from the game (claude-data): Skill picker row, portrait and the area-line icon are left out.
- [ ] differs from the game (claude-data): The Offence tab's labels and order are unverified against a real frame.
- [ ] fix (claude-look): Show Life and Mana only in the header and not at the end of the Defence list, as in the real game (needs charpanel_values to read them from the header).
- [ ] fix (claude-look): Fill the empty teal band between the sheet and the tabs (y 337-450) with a skill picker or something else, so the panel does not look unfinished.
- [ ] differs from the game (claude-look): The band for the skill picker between the sheet and the tabs is empty.
- [ ] differs from the game (claude-look): The portrait box is empty.
- [ ] differs from the game (claude-look): Misc and Charges tabs are missing; 7 Defence lines are missing (no values in the project).
- [ ] differs from the game (claude-look): Life and Mana are repeated at the end of the Defence list.
- [ ] differs from the game (claude-look): Dialog font instead of Fontin: letter widths differ by a few px.
- [ ] differs from the game (claude-look): No area icon before the area name.
- [ ] differs from the game (claude-look): The Offence tab was not compared with a real frame.

## 120-stash-and-escape-menu-vs-real-game (2026-12-10)
- [ ] fix (claude-code): Spec 065's escape_menu_open scenario still logs stale or now-false checks: 'label 28 px' (the labels are now 13 px bold capitals) and 'within 6 px of y 540 = false' (menu centre is now y 371). It is only logged, not asserted, so the smoke set stays green, but update those expectations to the new layout (test/scenarios Spec065EscapeMenu).
- [ ] fix (claude-code): AC6 difference 3 in Spec120StashAndMenuVsRealGame.STASH_DIFFERENCES says TAB_TEXT_SIZE 18 (was 24); the constant is 15 (StashPanel.java). Correct the text.
- [ ] fix (claude-code): Add a UnitTests check for the new layout numbers (EscapeMenu HEIGHT = 200 and 4 buttons inside the panel; StashPanel.WIDTH 662, grid inside HEIGHT) so a later constant change is caught without a capture run.
- [ ] fix (claude-code): Stash tab digit is 5 px wide against the frame's 3 px (notes AC1 tab name line); a lighter weight or a smaller bold size would match the real digit better.
- [ ] differs from the game (claude-code): The Escape menu has 4 buttons, not 6 (no Microtransaction Shop, no Exit to Log In Screen), so it is 200 px high, not 280, and the last two buttons sit two slots higher than on the real menu.
- [ ] differs from the game (claude-code): The menu frame is the LoadingScreenBorder pieces over the stash backing; which piece the real menu uses is unverified.
- [ ] differs from the game (claude-code): The stash grid frame line is brown (the tab colour) and drawn as a 2 px rectangle, because the atlas has no piece for it. The reference frame shows a premium green tab colour, which is not supported.
- [ ] differs from the game (claude-code): The stash has one tab: no tab bar arrows, drop-down list, folder or settings buttons, or Highlight Items line.
- [ ] differs from the game (claude-code): The stash backing's gold inset rim shows around the tab row (AC6 row 7).
- [ ] differs from the game (claude-code): Dialog bold stands in for Fontin, so the digit and letter widths differ by a few px.
- [ ] differs from the game (claude-code): Measurements were read by eye on crops, and the menu frame is a 720p still scaled x1.5.
- [ ] fix (claude-data): The summary says TAB_TEXT_SIZE is 15, while notes line 451 says 18. Make the two agree.
- [ ] fix (claude-data): If the Microtransaction Shop and Exit to Log In Screen buttons ever get screens, add them in the real order (clientstrings r546, r547) so the menu height becomes 280.
- [ ] differs from the game (claude-data): The menu has 4 of the real 6 buttons (no Microtransaction Shop, no Exit to Log In Screen), so it is 200 px high instead of 280, and Exit to Character Selection and Exit Path of Exile sit two slots higher than in the real menu.
- [ ] differs from the game (claude-data): The stash has one tab and no tab bar arrows, drop-down list, folder or settings buttons, or Highlight Items search line.
- [ ] differs from the game (claude-data): The grid frame line is brown (the uncoloured tab's colour), where the reference frame showed a premium green.
- [ ] differs from the game (claude-data): The menu frame uses LoadingScreenBorder pieces, because the atlas names no Escape menu piece. The real piece is unverified.
- [ ] differs from the game (claude-data): The menu reference frame is 720p scaled to 1080p, so the label heights are only approximate.
- [ ] fix (claude-look): Stash backing: the gold inset rim of StashTabBackingPieceTop shows as a gold rectangle around the tab row (y 95-125) in qa_stash_look.png. The real window shows plain dark ground there. Crop or cover it if the real window hides it under its tab bar.
- [ ] fix (claude-look): Menu: when a shop or log-in screen is added, add the two missing buttons so the menu reaches the real 280 px height.
- [ ] differs from the game (claude-look): The stash has one tab and none of the real bar's arrows, folder or settings buttons, or the search line.
- [ ] differs from the game (claude-look): The grid frame line is brown; the real one takes the tab colour (green on the frame, a premium feature).
- [ ] differs from the game (claude-look): The menu has 4 buttons instead of 6 and so is 200 px high instead of 280, and its vertical centre is at y 371 instead of about 411.
- [ ] differs from the game (claude-look): The menu frame uses the LoadingScreenBorder pieces as the closest look; the real piece is unknown.
- [ ] differs from the game (claude-look): The stash backing's gold inset rim is visible around the tab row.
- [ ] differs from the game (claude-look): The font is Dialog instead of Fontin.

## 121-world-panel-vs-real-game (2026-12-10)
- [ ] fix (claude-code): The quest text still uses the kit's 28 px size on 3 lines (the frame has 24 / 19 px); a second text size in UiList would remove the scrollbar for 3-line quest texts.
- [ ] fix (claude-code): The Upper Prison, Flooded Depths and Cavern of Anger pins still sit at by-eye places (UNVERIFIED); re-read them when a frame shows them.
- [ ] differs from the game (claude-code): Only the Part 1 and Act 1 tabs are drawn; the other parts and acts, the map's legend and filter buttons and the red bar under the strip are left out.
- [ ] differs from the game (claude-code): The hover popup has no area picture, flavour line or pointer; its box stays the project's tooltip box.
- [ ] differs from the game (claude-code): The Upper Prison pin has no ring on the real frame; ours keeps one at a by-eye place.
- [ ] differs from the game (claude-code): The quest strip order is the journal's order, not the frame's scrolled order.
- [ ] differs from the game (claude-code): Quest text is 28 px Dialog on 3 lines with a scrollbar, not the frame's 24 / 19 px Fontin.
- [ ] fix (claude-data): Check the Upper Prison, Flooded Depths and Cavern of Anger pin positions on a frame that shows them (still marked UNVERIFIED in act1_pins.txt).
- [ ] fix (claude-data): Show the real popup's picture and flavour line when a popup frame can be measured.
- [ ] differs from the game (claude-data): The text box's quest text is 28 px, not the game's 19-24 px. The box is now 136 px against the game's 147 (-7.5 %), with a scrollbar for a longer text.
- [ ] differs from the game (claude-data): The hover label has no area picture, flavour line or pointer.
- [ ] differs from the game (claude-data): The Part 2, Epilogue and Act 2-5 tabs, the map legend and filter buttons, and the red bar under the strip are left out.
- [ ] differs from the game (claude-data): The Upper Prison, Flooded Depths and Cavern of Anger pins are placed by eye.
- [ ] differs from the game (claude-data): The strip lists quests in the journal's order, while the frame's strip is scrolled to a later position.
- [ ] differs from the game (claude-data): The tab rows sit on the stash's backing instead of the game's teal band.
- [ ] fix (claude-look): Add a second, smaller text size to UiList (about 24 px name and 19 px body) so the quest text shows two whole lines in the box like the real panel. Ours now shows three lines of 28 px and the body is cut mid-sentence ('Talk to Tarkleigh for a') behind a scrollbar.
- [ ] fix (claude-look): Draw the dark teal band behind the Part/Act tab rows if a piece for it can be found. Ours shows plain black behind the two tabs.
- [ ] fix (claude-look): Show the other tabs (Part 2, Epilogue, Act 2-5), at least greyed out, so the tab row looks like the real panel.
- [ ] fix (claude-look): Check whether revealed but unvisited pins use the '?' icon or the plain dark ring in the real game. The real frame shows plain rings where ours shows '?'.
- [ ] differs from the game (claude-look): Text is 28 px, so the quest text box shows three lines with a scrollbar and the body is cut, where the real box shows a name and two full lines at 19 px.
- [ ] differs from the game (claude-look): Only the Part 1 and Act 1 tabs exist, and they sit on black instead of the teal band.
- [ ] differs from the game (claude-look): The hover popup has no area picture, no flavour line and no pointer.
- [ ] differs from the game (claude-look): The real map's info and filter buttons are missing, and so is the red bar under the strip.
- [ ] differs from the game (claude-look): The strip shows only the quest frames that exist, and the real one shows seven.
- [ ] differs from the game (claude-look): Revealed pins show a '?' icon where the real frame shows plain dark rings (not confirmed for unvisited areas).
- [ ] differs from the game (claude-look): The Upper Prison, Flooded Depths and Cavern of Anger pins are placed by eye (UNVERIFIED).

## 122-npc-talk-window-vs-real-game (2026-12-10)
- [ ] fix (claude-code): UnitTests.npcTalkRows hard-codes the same row tops the constants produce, so it only guards against accidental change. Add a case with a wide-label NPC or a one-group list to cover groupOf and dividerBounds.
- [ ] fix (claude-code): UiText.METRICS uses fully qualified java.util.Map/HashMap; import them instead.
- [ ] fix (claude-code): qa_npc_look_speech.png shows 'FPS 3' in the HUD. The implementer's explanation (the scenario's own file writes) was not checked. Confirm the capture is not hiding a real stall at speech open.
- [ ] differs from the game (claude-code): Talks already heard are not drawn grey (the project keeps no heard-state).
- [ ] differs from the game (claude-code): The speech text starts at its first line and scrolls with the wheel and the kit's scrollbar. The game scrolls it with the voice and has no scrollbar.
- [ ] differs from the game (claude-code): The hover and pressed looks of the rows are unverified (no frame shows the mouse on a row).
- [ ] differs from the game (claude-code): Fontin is replaced by Dialog, so text widths differ by a few px.
- [ ] differs from the game (claude-code): The list layout comes from a Portuguese Nessa frame, and the wording and colours from Tarkleigh's English frames.
- [ ] differs from the game (claude-code): The Dying Exile's single Goodbye speech row has an unverified look.
- [ ] fix (claude-data): Record which talks a character has heard and draw heard talks grey (frame: 'Lioneye's Watch' rgb(127,120,123)).
- [ ] fix (claude-data): Verify the hovered-row look and the wide-bar variant when a frame shows them.
- [ ] differs from the game (claude-data): Talks already heard are not drawn grey in the option list (the project does not record heard talks).
- [ ] differs from the game (claude-data): Speech text starts at its first line and scrolls with the wheel and a scrollbar; the real text rises by itself with the voice and has no scrollbar.
- [ ] differs from the game (claude-data): Hovered and pressed look of a row is unverified: no frame shows the mouse on a row.
- [ ] differs from the game (claude-data): The Dying Exile's speech keeps a single Goodbye row; its real look is unverified.
- [ ] differs from the game (claude-data): List layout comes from a Portuguese Nessa frame; no English Nessa list frame was found.
- [ ] differs from the game (claude-data): Dialog font stands in for Fontin; the speech text block is left-aligned instead of centred (within 10 px).
- [ ] differs from the game (claude-data): Tarkleigh's speech 'Introduction' text is the Hillock reward text from the data table; that is the existing talk logic, outside this spec.
- [ ] fix (claude-look): Draw talks already heard in grey (about rgb 127,120,123) as the real list does, once the project records heard talks.
- [ ] fix (claude-look): Check the hover and pressed look of the rows against a real frame when one is found.
- [ ] fix (claude-look): The FPS counter showed 3 in qa_npc_look_speech.png, caused by the capture scenario's file writes; keep an eye on it.
- [ ] differs from the game (claude-look): Dialog font instead of Fontin (allowed).
- [ ] differs from the game (claude-look): Talks already heard are not drawn grey.
- [ ] differs from the game (claude-look): A long speech has a scrollbar and wheel scrolling; the real one scrolls with the voice and has no scrollbar.
- [ ] differs from the game (claude-look): The speech text is left-aligned; the real block is centred (within 10 px).
- [ ] differs from the game (claude-look): Our body has a thin bronze rim (the project's own, reference F7).
- [ ] differs from the game (claude-look): The hover look is a white label; the real one is unverified.
