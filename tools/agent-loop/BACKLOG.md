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

## 123-passive-tree-screen-vs-real-game (2026-12-10)
- [ ] fix (claude-code): The tooltip compare image still sets a 363 px popup next to a 735 px one because the texts differ; hover a node with a longer text if the image is reused.
- [ ] fix (claude-code): Add the Skills title, Apply Points and Cancel when a pending-points rule exists.
- [ ] differs from the game (claude-code): No 'Skills' title piece and no Apply/Cancel buttons.
- [ ] differs from the game (claude-code): No 'Requirements not met' line and no flavour text.
- [ ] differs from the game (claude-code): The 'Needs N points (you have M)' footer and the 'Right click to unallocate' wording are project text; the game unallocates with a left click.
- [ ] differs from the game (claude-code): The popup body is a drawn dark fill (no atlas piece found).
- [ ] differs from the game (claude-code): The help line at the bottom is not in the game.
- [ ] differs from the game (claude-code): Dialog font instead of Fontin (allowed).
- [ ] fix (claude-data): Notable and keystone popups still end with the project's 'Needs N points (you have M)' footer. Find the game's footer for a node out of reach from a frame and use it.
- [ ] fix (claude-data): The footer 'Right click to unallocate' is a project string (the game's r154 'Click to unallocate' with 'Right ' added, because the game refunds with a left click and the project with a right click). If a later spec lets a left click refund, go back to the plain game string.
- [ ] differs from the game (claude-data): The footer for an allocated node reads 'Right click to unallocate'. The game's r154 reads 'Click to unallocate', because the game refunds with a left click. The project refunds with the right click.
- [ ] differs from the game (claude-data): The 'Needs N points (you have M)' footer on notable and keystone popups is a project string, not the game's.
- [ ] differs from the game (claude-data): The 'Skills' title, the search box and the Apply Points / Cancel buttons are left out.
- [ ] differs from the game (claude-data): 'Requirements not met' and the keystone flavour lines are missing.
- [ ] differs from the game (claude-data): The project's help line at the bottom is not in the real game.
- [ ] differs from the game (claude-data): No real frame of a hovered allocated node was found, so the footer's look for the unallocate case is UNVERIFIED.
- [ ] differs from the game (claude-data): Frame-to-icon ratios were read by eye (about 0.05 error).
- [ ] differs from the game (claude-data): The start-class numbers' colours and positions come from a single frame.
- [ ] fix (claude-look): Stat line order in the popup: the real frame shows '+16 to maximum Life' before '16% increased Melee Physical Damage' (the passiveskills stat order); ours shows them the other way round (qa_tree_look_allocated.png). Check the order of the stats against the passiveskills row.
- [ ] fix (claude-look): Popups for nodes that cannot be reached show the project string 'Needs N points (you have M)' in grey. The real game shows red 'Requirements not met'-style text instead; the real game takes nothing until Apply Points is pressed.
- [ ] fix (claude-look): The help line at the bottom is drawn under the node icons, and a node covers part of the text at the bottom edge of qa_tree_look_keystone.png. Draw the help line on top.
- [ ] fix (claude-look): The footer 'Right click to unallocate' is a project wording (the game unallocates with a left click). Consider making a left click on a taken node unallocate it, as the real game does, in a later spec.
- [ ] differs from the game (claude-look): The real screen has a 'Skills' title piece, a search box and Apply Points / Cancel buttons; ours has none (left out, spec does not require them).
- [ ] differs from the game (claude-look): The real popup shows 'Requirements not met' in red and flavour lines in italics; ours does not.
- [ ] differs from the game (claude-look): The popup body is a drawn dark fill (no atlas piece found), and the real popup is wider because its text is longer.
- [ ] differs from the game (claude-look): The project's help line at the bottom does not exist in the real game.
- [ ] differs from the game (claude-look): The footer for an allocated node reads 'Right click to unallocate' because the project refunds with the right click; the real game says 'Click to unallocate' and uses a left click.
- [ ] differs from the game (claude-look): Dialog font instead of Fontin, and the stat lines are a little smaller than the real ones.
- [ ] differs from the game (claude-look): The real tree is shown at a higher zoom than our start zoom.

## 125-map-exit-and-waypoint-icons (2026-12-10)
- [ ] fix (claude-code): MapMarks.entriesMade() and OverlayMap.getMarkEntriesMade() exist only for the AC7 scenario; the scenario could count objects another way, or the hook could stay documented as a test hook, to keep game classes free of scenario counters.
- [ ] fix (claude-code): The AC7 'icon images loaded or scaled = 0' note compares image identity before and after. It would still say true if the icons were reloaded and cached. A stronger check is a load counter in MapMarks, or noting that the images are static final.
- [ ] fix (claude-code): The minimap waypoint and the two town doors are never in one minimap frame (the doors are 104 tiles apart, the panel shows 67). No minimap shot shows the waypoint with a door; _before shows only the waypoint. Consider a shot of the waypoint with the nearer door if one fits.
- [ ] differs from the game (claude-code): Every exit uses the arch icon, and the waypoint uses WorldPanelWaypointIcon rather than the blue ring with a figure (listed under Allowed differences).
- [ ] differs from the game (claude-code): The door arch is a 15 x 22 crop of a 2560 x 1440 frame, so it is slightly blurry, with a traced outline for transparency (allowed).
- [ ] differs from the game (claude-code): The minimap soft edge fades only the part of an icon near the edge. Icons are kept if their centre is inside the limit, as the old diamond was.
- [ ] differs from the game (claude-data): The real game draws the beach-end town exit as a small orange X and the waypoint as a blue ring with a figure; this build draws the arch for every exit and the atlas WorldPanelWaypointIcon (allowed by the spec).
- [ ] differs from the game (claude-data): Exit tiles are now painted as ground instead of gold on the explored map (not asked by the spec, but consistent with no gold mark remaining).
- [ ] fix (claude-look): Draw the door arch from the sharper source, or mildly smooth its edge, so it looks less blocky in the zoom.
- [ ] fix (claude-look): The minimap waypoint icon is covered by the player's white dot and the yellow marker when the player stands beside it (qa_map_icons_town_before.png, about 1778,134). Consider drawing the waypoint under the player marker or offsetting it.
- [ ] differs from the game (claude-look): The real map draws the beach exit with a small orange X; this build draws the arch for all exits (allowed).
- [ ] differs from the game (claude-look): The waypoint is the world-panel blue icon, not the real map's small ring with a figure (allowed).
- [ ] differs from the game (claude-look): The door arch is slightly blurry because it was cropped from a 2560x1440 frame (allowed).
- [ ] differs from the game (claude-look): The player's white dot sits on top of the waypoint icon on the minimap when the player is next to it.
- [ ] differs from the game (claude-look): The real minimap shows NPC names and the project does not (allowed).

## 124-melee-skill-effects-vs-real-game (2026-12-10)
- [ ] fix (claude-code): Spec 124's AC6 should say that Molten Strike's balls' damage on the struck monster is excluded when scope 5 moves the landing range; also keep the molten_strike_effect baseline value in step.
- [ ] fix (claude-code): UnitTests.meleeEffectTiming still partly repeats constants' formulas (landing scales, mean distance). The jump check is a real behaviour test; add one that spawns balls with a seeded GameRandom and checks every distance falls in BALL_MIN..BALL_MAX.
- [ ] differs from the game (claude-code): Molten Strike's balls land 17.5-32.5 units away, using the wiki's 15-unit spread centred on the video's 25-unit mean. The wiki says 5-20.
- [ ] differs from the game (claude-code): Molten Strike's ball has no comet tail and its colours are paler (no additive HDR). Its landing is lit longer (717 ms vs about 450 ms).
- [ ] differs from the game (claude-code): Leap Slam's landing size comes from one dark Act 2 frame (0.7-1.0 heights). The take-off dust is unverified.
- [ ] differs from the game (claude-code): Shield Crush's wave sizes (about 3.65 x 5 heights) have no video value.
- [ ] differs from the game (claude-code): No screen shake or distortion.
- [ ] fix (claude-data): Leap Slam landing size was read from one dark Act 2 clip, where the burst may be partly blood. Re-check it on a clearer clip when one is found.
- [ ] fix (claude-data): Molten Strike ball: draw a glowing head and a comet tail (0.5-0.75 heights) if a texture for it turns up.
- [ ] differs from the game (claude-data): Molten Strike ball has no glowing head or comet tail, and the landing glow lasts longer (717 ms) than the video's roughly 450 ms.
- [ ] differs from the game (claude-data): Molten Strike balls no longer hit the struck monster (the old 5-20 unit range did; the video suggests they land about 1.8 heights away). The wiki's 15-unit spread is kept; its 5-20 unit range was never verified against the game data.
- [ ] differs from the game (claude-data): Leap Slam landing size comes from one frame of Act 2 footage (0.7-1.0 heights, maybe part blood).
- [ ] differs from the game (claude-data): Shield Crush wave sizes (3.6 heights long, 5 wide) were not checked against any video because the player is hidden in the only footage found.
- [ ] differs from the game (claude-data): Leap Slam take-off dust was not seen on the footage; ours plays rig.ao at the feet.
- [ ] differs from the game (claude-data): No camera shake or distortion.
- [ ] fix (claude-look): Leap Slam: qa_skill_leap_slam_c.jpg (+600 ms, about 200 ms after landing) shows only a tiny white spark of about 40 px at the feet. The real landing is a clearly visible 0.7-1.0 height burst. Add a shot at the landing frame, and check that the landing at LANDING_SCREEN_SCALE 0.33 is still visible on screen at the moment it lands.
- [ ] fix (claude-look): Molten Strike: the landing rings (qa_skill_molten_strike_c) are thin and pale pink-red; the real ones are thick, bright orange flames with a yellow molten pool. Raise the ring's brightness or its additive alpha, even if Java2D cannot match HDR.
- [ ] fix (claude-look): Shield Crush: the far-end white burst in qa_skill_shield_crush_c is a large, fully blown-out disc of about 70 px, much brighter than the video's burst. Lower its alpha.
- [ ] fix (claude-look): Find a Shield Crush clip with the player visible, so the AC4 sizes can be measured instead of marked UNVERIFIED.
- [ ] differs from the game (claude-look): Molten Strike landing rings are paler and thinner than the game's fiery orange rings with a yellow pool (the notes list this as 'not fixable').
- [ ] differs from the game (claude-look): Molten Strike balls draw as a small rock with sparks, not a glowing comet head (left out in the notes).
- [ ] differs from the game (claude-look): Leap Slam: the red streaks behind the body in the air are not drawn, and the landing burst is much fainter.
- [ ] differs from the game (claude-look): Shield Crush: the far-end burst is oversized and blown out; the smoke is pale where the game's is brown.
- [ ] differs from the game (claude-look): No camera shake or distortion.

## 127-shield-charge-effect-vs-real-game (2026-12-11)
- [ ] fix (claude-code): The streaks (shield_charge_start.pet #1 at START_STREAK_SCALE 3) measure 2.28 H on lit pixels but are very faint in qa_skill_shield_charge_b (the compare's row 1 shows little behind the dome, where the video has bright red streaks). Consider more alpha or gain for that emitter only if the look reviewer asks.
- [ ] fix (claude-code): Remove the dead tuning knobs START_DOME_SCALE / DOME_SCALE / WIDE_DOME_SCALE / FAST_DOME_SCALE (all 1.0) and the unused DOME_UP_WITHOUT_RIG branch.
- [ ] fix (claude-code): Wrap the over-long comment lines added in ShieldChargeArt.java (header comment) and UnitTests.java (shieldChargeDome comment) to the file's line width.
- [ ] fix (claude-code): Canvas.halfLayer/halfPixels are static and shared: note the single-draw-thread assumption beside the fields.
- [ ] differs from the game (claude-code): The dome is a flat picture of the mesh seen from its side with an edge-shading rule, not a lit 3D shell; its brightness is solid and striped compared with the real shell's flame texture.
- [ ] differs from the game (claude-code): The red streaks behind the dome are much fainter than the video's bright red streaks.
- [ ] differs from the game (claude-code): No ghost shield (f020), no distortions, no shockwave trails.
- [ ] differs from the game (claude-code): The end part uses shared display scales END_SCREEN_SCALE 0.8 and END_LIFE_SCALE 0.6, not file values; the shockwave.mat graph reading is unverified.
- [ ] differs from the game (claude-code): The dome's axis orientation is deduced from rotation_lock Velocity, stretch and the video frames, not from a file line.
- [ ] fix (claude-data): START_STREAK_SCALE 3 enlarges the whole streak emitter (width as well as length) to reach the video's 2.17 H; if a closer look is wanted, scale only the length (the stretch) and keep the file's width.
- [ ] fix (claude-data): Verify the graph reading of shockwave.mat (LuminanceAlpha, HeightFade, DarkenTex gain 1.35) against the real game's look when a closer reference of the dome exists.
- [ ] fix (claude-data): The dome's orientation (axis along the dash, seen from its side) is inferred from rotation_lock Velocity and stretch, not stated in the file; re-check if the exact mesh orientation is ever extracted.
- [ ] differs from the game (claude-data): The dome is a flat picture of the mesh seen from its side, not a lit 3D shell; its brightness, rim highlight and exact colour differ from the real game.
- [ ] differs from the game (claude-data): The dome's orientation and the see-through rule (1 - |n_y|) are a drawing rule, and the shockwave.mat graph reading is unverified.
- [ ] differs from the game (claude-data): The red ghost shield left for about 0.2 s after the charge (ghost_shield.epk / shield_fade.epk), the distortion emitters (shimmer, shockwave_base_distortion, fat_shimmer) and the shockwave.trl trails are not drawn.
- [ ] differs from the game (claude-data): END_SCREEN_SCALE 0.8 and END_LIFE_SCALE 0.6 are display fits against the video, not the file's values; the end part is smaller and shorter than the particle file says.
- [ ] differs from the game (claude-data): START_STREAK_SCALE 3 enlarges the streak emitter (width and length) over the file's size to match the video's streak length; the dash's meshes are cut at the dash's end instead of living their 0.3-1 s lifetimes.
- [ ] differs from the game (claude-data): The dome is drawn at half resolution to meet the frame time budget.
- [ ] differs from the game (claude-data): The dust looks as the file gives it, on the Strand's sand rather than the dark prison floor.
- [ ] fix (claude-look): The streaks behind the dome in qa_skill_shield_charge_b (area x 70-720, y 225-490) are a wide, faint pink band, not the thin red lines of f012 and f014. Narrow and brighten them, for example a thinner, longer streak emitter scale.
- [ ] fix (claude-look): The impact flash in _c is a round starburst, but the real f018 flash is a directional flame with red wisps spreading forward. Stretch it along the charge direction.
- [ ] fix (claude-look): The dome shows faint vertical banding from the muddle texture. Soften it if there is time.
- [ ] differs from the game (claude-look): The real dome is a lit 3D shell with many fine red streaks; ours is a flat picture with faint vertical banding, which is allowed.
- [ ] differs from the game (claude-look): The streaks behind are a wide faint wash, not thin red lines.
- [ ] differs from the game (claude-look): The impact flash is a round starburst; the real one is a directional flame with red wisps spreading forward.
- [ ] differs from the game (claude-look): The red ghost shield after the impact (f020) is missing, which is out of scope.
- [ ] differs from the game (claude-look): The distortion bend and the trails are missing, which is out of scope.
- [ ] differs from the game (claude-look): The dust is larger and browner on the sand, which is allowed.
- [ ] differs from the game (claude-look): The player's shield is not drawn in the hand, which is allowed.

## 129-kelp-shore-crab-sprites (2026-12-11)
- [ ] fix (claude-code): The facings scenario reads the extracted game files through a hard-coded C:/Projects/poe-extract path in test code; make the root configurable if the project moves.
- [ ] fix (claude-code): Optional: the Shore Crab sheets are dark (about 44,39,33 mean); a brighter shared light for all small crabs could be considered in a later art pass.
- [ ] differs from the game (claude-code): No lighting, normal or specular maps (allowed): the Shore Crab's dark brown shell reads dark next to the Kelp Crab.
- [ ] differs from the game (claude-code): Size and look are not compared with the real game (no reference picture exists, reference F9).
- [ ] differs from the game (claude-data): No lighting, normal or specular maps, so the crab shells look flatter. The shared studio light keeps about 0.6 of the texture's brightness, so the Shore Crab's dark-brown shell reads very dark (43 % of its pixels count as near black).
- [ ] differs from the game (claude-data): Crabs in the zone are tinted with the zone's ambient light, as other monsters are.
- [ ] differs from the game (claude-data): Sprite scale follows 80 px per metre (unverified against the real camera).
- [ ] differs from the game (claude-data): Crabs stand 200 px (Shore) and 295 px (Kelp) from the player instead of exactly 250 px.
- [ ] fix (claude-look): Optional: a slightly lighter Shore Crab render (e.g. a lighter studio light for dark textures) would make its shell read less like a silhouette in the dark zone.
- [ ] differs from the game (claude-look): Shore Crab renders darker than its own texture (about 0.61 of its brightness) and shows less of the lighter leg banding than the real wiki picture; it still reads as the real dark spider-like crab.
- [ ] differs from the game (claude-look): No lighting, normal or specular maps, as the spec allows.
- [ ] differs from the game (claude-look): No real picture of the Kelp Crab was compared (only the Shore Crab's wiki picture), so the Kelp Crab's colour and size are judged from its own texture.

## 130-coconut-spider-crab-sprites (2026-12-11)
- [ ] fix (claude-code): The Coconut Crab death sheet is 4816 x 2104 px (frames 344 x 263), about 40 MB decoded, far larger than the other sheets, because the game's death_01 flips the crab high above its feet. Consider trimming the frames or keeping the sheet lazy-loaded when the crab becomes a real Monster in M03.
- [ ] fix (claude-code): AC6's pixel-count check reads the plain sheet frame instead of counting pixels in the shot; a count taken from the shot would also prove the draw path.
- [ ] differs from the game (claude-code): No real-game picture was available (reference F9), so the Coconut Crab's very dark blue texture (brightness ratio 0.78) and the sizes are not compared with the real game.
- [ ] differs from the game (claude-code): No lighting, normal or specular maps, as the spec allows.
- [ ] differs from the game (claude-data): Coconut Crab death_01 sheet frames are very large (344x263) because the clip lifts the crab high; it is the game's own clip.
- [ ] differs from the game (claude-data): Shells are flatter and darker than in the game (no lighting or normal maps), as the spec allows.
- [ ] differs from the game (claude-data): Sprite scale of 80 px per metre is unverified against the real camera; no real crab picture was found.
- [ ] fix (claude-look): Optional: the Spider Crab's death last frame is thin and dark in the zone tint (coconut_spider_crab_death.jpg, right of the Drowned). The legs are curled and the body is small, so it is easy to miss. A slightly brighter shared light would help, as the BACKLOG of spec 129 already suggests.
- [ ] differs from the game (claude-look): No normal or specular maps, so the shells are flatter and darker than on the wiki pictures. The spec allows this.
- [ ] differs from the game (claude-look): The Coconut Crab's claws are small and not very visible at 80 px per metre in the zone. The wiki picture shows pale claws.
- [ ] differs from the game (claude-look): The Spider Crab's dead frame is faint in the zone's dark tint, thin legs only.
- [ ] differs from the game (claude-look): The real size on screen is unverified against the game's camera (TODO R1).

## 131-coast-drowned (2026-12-11)
- [ ] fix (claude-code): Add a unit test or scenario check pinning a few of the 1_1_1 pack kinds, sizes and centres for a fixed seed as literals, so AC8 stays protected after later AreaInstance changes.
- [ ] fix (claude-code): resources/test/table_snapshot.txt: the scenario still reports a mismatch at line 7983 (gem;ARCANE_SURGE). This was already the case before this change, so regenerate the snapshot when export_table_snapshot.py can run.
- [ ] differs from the game (claude-code): A Coast instance holds Drowned packs only (no crabs, Gravel Eaters or cannibals), as the spec allows.
- [ ] differs from the game (claude-code): The pack weights 100/50 for 1_1_2 and 1_1_2a are stored in AreaPacks but unused, because there is no second pack kind there (reference F5, unverified).
- [ ] differs from the game (claude-code): Evasion stays 67 for both kinds (spec).
- [ ] differs from the game (claude-code): BaseDamageIgnoresAttackSpeed is not modelled (spec, reference F4).
- [ ] fix (claude-data): tools/export_table_snapshot.py could not be run; the 13 hand-written monster_kind lines were checked only through the Java table_snapshot_export (identical for monster_kind). Run the Python script once when allowed.
- [ ] differs from the game (claude-data): The Coast and Tidal Island packs stand on the Twilight Strand map (the Coast has no map yet).
- [ ] differs from the game (claude-data): The 1_1_2a Drowned weight of 50 comes from unknown_2 [100, 50], which is unverified. It is unused, since no other pack is generated.
- [ ] differs from the game (claude-data): The Coast's Drowned has the same evasion 67 as the Strand's (out of scope in the spec).
- [ ] differs from the game (claude-data): The three Coast varieties are merged into one kind, and the Strand Wake variants are not modelled.
- [ ] differs from the game (claude-data): The hand-written snapshot lines were checked by the Java export only; the committed snapshot differs from the export at line 7983 (gem;ARCANE_SURGE), older than this change.
- [ ] fix (claude-look): Optional: draw a hover highlight on the hovered monster, so a screenshot shows which monster the plate belongs to without the notes.
- [ ] differs from the game (claude-look): The Coast Drowned shares the Strand's Drowned sprite (Zombie.ao); the spec allows it, and the real game uses the same Zombie.ao.
- [ ] differs from the game (claude-look): The kind key 'Drowned of the Coast' is the project's own name and shows only in notes.
- [ ] differs from the game (claude-look): The plate's frame and the HUD text overlays (the 'Click: move / attack' help text, 'Life: 66/66') are the project's own, as before this change.
- [ ] differs from the game (claude-look): A Coast pack's Drowned stand on the Strand's map in the scenarios, since the Coast has no map yet (the spec allows it).

## 132-savage-crab-sprites (2026-12-11)
- [ ] fix (claude-code): Make the zone scenario's placement actually arc 'around' the player once the Strand's open ground allows it (today all three crabs are on one horizontal line through the player).
- [ ] fix (claude-code): The facings scenarios' extract-root reading was only checked with the default; add a note or check for the exile.poeExtract path.
- [ ] differs from the game (claude-code): Sprite size and brightness are not compared with real game footage (reference F9: none found); the look comes from the game's own model and texture, rendered without normal or specular maps.
- [ ] differs from the game (claude-code): The death sheet keeps 1 frame in 6, so it plays less smoothly than the other sheets.
- [ ] fix (claude-data): Put the crabs on an arc around the player once The Coast's wider ground exists, instead of one line through the player.
- [ ] differs from the game (claude-data): Name: all three rows are named 'Savage Crab' as in the game, and the game's other crab rows are not included.
- [ ] differs from the game (claude-data): No lighting, normal or specular maps, so the shell is darker than in the game (brightness ratio 0.75-0.76).
- [ ] differs from the game (claude-data): Sprite size follows 80 px per metre x ModelSizeMultiplier (TODO R1, unverified against the real camera). No real picture of the Savage Crab was found.
- [ ] differs from the game (claude-data): The death sheet keeps 1 frame in 6 (14 frames over 2666 ms), so it plays less smoothly.
- [ ] differs from the game (claude-data): The large crab is not a member of the Act1-CoastCrabs pack in the game data (reference F2); it is only rendered here, and its spawning is M03.
- [ ] fix (claude-look): Place the crabs on an arc around the player rather than on one line when The Twilight Strand has room, as the spec's 'around the player' suggests (savage_crab_in_zone.jpg).
- [ ] differs from the game (claude-look): The sprites are darker and flatter than the wiki render (no normal or specular maps, shared light): allowed by the spec.
- [ ] differs from the game (claude-look): The crabs stand on one line through the player instead of around it, because the Strand's open sand is a narrow band (implementer's summary).
- [ ] differs from the game (claude-look): The death sheet keeps 1 frame in 6, so it plays less smoothly: allowed by the spec.
- [ ] differs from the game (claude-look): The legs show a slightly paler banding in the wiki picture than in the render at this size.

## 134-kelp-shore-crab-monsters (2026-12-11)
- [ ] fix (claude-code): Run tools/export_table_snapshot.py once to confirm resources/test/table_snapshot.txt matches what the Python exporter writes (the crab lines were copied from the Java export by hand).
- [ ] fix (claude-code): Test-only reflection on ActorSprite's private SHEETS/sheet fields in Spec134KelpShoreCrabMonsters.shownSheet breaks if those are renamed; consider a shared ScenarioSupport helper if more scenarios need it.
- [ ] differs from the game (claude-code): Crabs keep the Drowned's body radius and spacing; MeleeAtAnimationSpeed not applied; walking speed scale (7 x 29 / 37) and 8.7 px per unit are unverified project rules.
- [ ] differs from the game (claude-code): Crabs are placed on The Twilight Strand at level 2; no Coast map or Act1-CoastCrabs packs yet.
- [ ] differs from the game (claude-data): Walking speed and px-per-unit scale are the project's unverified rules; MeleeAtAnimationSpeed granted effect not used.
- [ ] differs from the game (claude-data): Crabs use the Drowned's body radius/spacing (ObjectSize 3 not applied); crabs shown on The Twilight Strand, not The Coast.
- [ ] differs from the game (claude-data): Attack sheet is 66 updates while the clip is 1000 ms; no real Coast footage found to compare look or speed.
- [ ] fix (claude-look): Optional: the Shore Crab sheet is very dark against the dark Strand sand, so the crab is hard to see in the walk shot (art belongs to spec 129).
- [ ] fix (claude-look): Optional: the Marauder is level 1 and the crabs level 2 while the HUD says 'Monster level: 1'; show the real monster level once The Coast has its own map.
- [ ] differs from the game (claude-look): The crabs stand on The Twilight Strand at level 2 (the HUD says Monster level: 1) because The Coast has no map yet (allowed by the spec).
- [ ] differs from the game (claude-look): The Shore Crab is very dark and low-contrast on the Strand sand (spec 129 art, allowed).
- [ ] differs from the game (claude-look): No real footage of a Kelp Crab was found, so only the Shore Crab was compared against a real PoE 1 picture (a still wiki photo).
- [ ] differs from the game (claude-look): The walk sheet's legs may slide because its frame rate is not tied to the speed (allowed).

## 133-savage-crab-monster (2026-12-11)
- [ ] fix (claude-code): SavageCrab.BLOW_MARGIN duplicates CoastCrab.BLOW_MARGIN (25 px) and the setup in both constructors is nearly identical; a shared constant or helper in Monster would remove the duplication (not required by this spec).
- [ ] differs from the game (claude-code): Crabs use the Drowned's body radius and spacing, not ObjectSize 2/4/4, so a crowd of 9 only partly reaches the player (6 of 9 landed a blow).
- [ ] differs from the game (claude-code): Walking speed, reach (8.7 px per unit) and the 25 px blow margin are project rules, unverified against the real game; BaseDamageIgnoresAttackSpeed is not used.
- [ ] differs from the game (claude-code): No real-game picture or video was found, so look and animation are not compared with PoE 1.
- [ ] fix (claude-data): When The Coast has a map, place the crabs there (Act1-CoastCrabs, T:monsterpacks r2) instead of the Twilight Strand test setup.
- [ ] differs from the game (claude-data): Crabs are shown on The Twilight Strand at The Coast's level 2 because The Coast has no map yet.
- [ ] differs from the game (claude-data): The walking speed scale (MovementSpeed / 37 of 7 px) and 8.7 px per unit are the project's unverified rules; the large crab walks faster than the Marauder.
- [ ] differs from the game (claude-data): Attack sheet lasts 66 updates against the table's 60 (1005 ms), so swings start 66 apart.
- [ ] differs from the game (claude-data): BaseDamageIgnoresAttackSpeed is not used; body size stays the Drowned's; no real picture or video comparison was found.
- [ ] fix (claude-look): When the Coast gets a map, check the crab's size on screen against the real game (ModelSizeMultiplier 60 / 80 / 110).
- [ ] fix (claude-look): Crabs in a pack stack almost on top of each other (savage_crab_crowd.png); a larger body radius (ObjectSize 2 / 4 / 4) would spread them.
- [ ] differs from the game (claude-look): The sprites are darker and less saturated than the wiki render because of the scene lighting (allowed, no lighting maps).
- [ ] differs from the game (claude-look): Crabs stand in The Twilight Strand's sand, not The Coast, which has no map yet (allowed).
- [ ] differs from the game (claude-look): No real PoE 1 footage of the crabs walking or swinging was compared, so speed and swing feel are unchecked.
- [ ] differs from the game (claude-look): The crabs' body radius stays the Drowned's, so a pack stacks tighter than in the real game.

## 135-coconut-spider-crab-monsters (2026-12-11)
- [ ] fix (claude-code): Spec135 logs 'life the Marauder lost' and 'rolled hit' from the same player.getLastHitLifeLost() value (Spec135CoconutSpiderCrabMonsters fight, swing blow note), so it proves nothing about the crab's own roll; read the rolled hit from the crab (e.g. a rolled-hit getter) if one exists.
- [ ] fix (claude-code): UnitTests.coastCrabs: the Kelp/Shore/Coconut/Spider tag check uses a boolean spiderTags array; a plain expected-tag-set array per crab would read more clearly.
- [ ] differs from the game (claude-code): The Coconut Crab's death plays 7 frames of 200 ms instead of 14 of 100 ms (allowed by the spec); frame is 343x261 after the crop.
- [ ] differs from the game (claude-code): Walking speed, reach scale (8.7 px per unit) and speed scale (MovementSpeed/37) are the project's unverified rules.
- [ ] differs from the game (claude-code): Crabs keep the Drowned's body radius; MeleeAtAnimationSpeed is not used.
- [ ] differs from the game (claude-data): Speed scale (7 x MovementSpeed / 37) and 8.7 px per unit are the project's unverified rules, not table values.
- [ ] differs from the game (claude-data): Coconut Crab death sheet is 7 frames of 200 ms (every second frame kept, 343x261 crop) instead of 14 of 100 ms; last pose is the clip's frame 12.
- [ ] differs from the game (claude-data): The crabs keep the Drowned's body radius (ObjectSize 3 not applied); granted effect MeleeAtAnimationSpeed is not used.
- [ ] differs from the game (claude-data): The crabs are shown on The Twilight Strand at level 2 (The Coast has no map yet); the HUD says Monster level: 1.
- [ ] differs from the game (claude-data): The Coconut Crab's shell is very dark blue and nearly lost against the dark sand (art, no lighting maps).
- [ ] differs from the game (claude-look): The Coconut Crab shell is very dark blue and small on screen; the real one is lighter blue-violet (spec 130's art, listed in the spec's allowed differences).
- [ ] differs from the game (claude-look): The Spider Crab is pink and thin and was not compared with a real picture; the reference found no PoE footage of the Coast crabs.
- [ ] differs from the game (claude-look): The crabs sit on The Twilight Strand's sand with the HUD saying 'Monster level: 1' (the spec allows it).
- [ ] differs from the game (claude-look): The Coconut Crab's death plays 7 frames of 200 ms instead of 14 of 100 ms, so it looks a little steppier (the spec allows it).
- [ ] differs from the game (claude-look): Crabs of the crowd stack on one spot (the spec allows it).

## 136-coast-crab-packs (2026-12-11)
- [ ] fix (claude-code): src/Engine/ImageLoader.java createCompatibleImage: the headless ARGB fallback is engine code changed for the unit tests; if STRUCTURE.md prefers, keep it but note it in the structure doc.
- [ ] fix (claude-code): AreaInstance.spawnPack: the extra is skipped when a member found no room although the roll still counts it in plannedSize/extras (2 of 91 in the capture); consider logging this as accepted behaviour or rolling the extra even when members are short.
- [ ] differs from the game (claude-code): Pack weight 100 of Act1-CoastCrabs read as the weight in both areas (unverified, reference F3).
- [ ] differs from the game (claude-code): Each member's kind is rolled independently, so a pack mixes crab kinds (unverified reading of monsterpackentries).
- [ ] differs from the game (claude-code): The large crab is placed only when all rolled members found room; plannedSize still counts it.
- [ ] differs from the game (claude-code): Large crab in a rare-led or normal pack is normal, in a magic pack magic (rule unverified).
- [ ] differs from the game (claude-code): No real-game picture exists for crab pack make-up (reference F7).
- [ ] fix (claude-data): Add a short code comment or unit pin that the large Savage Crab's rarity in a normal or rare-led pack follows the project's unverified rule (see spec Allowed differences).
- [ ] fix (claude-data): When The Coast's real map exists (Z02-MAP), recheck whether the crab pack's unknown_2 [100] is its weight in both areas and whether members mix kinds.
- [ ] differs from the game (claude-data): The crab pack's weight 100 is read as its weight in both areas, and each member's kind is rolled on its own (both unverified in the reference).
- [ ] differs from the game (claude-data): Coast and Tidal Island instances hold only Drowned and crab packs: no Gravel Eater, water elemental or cannibal packs yet.
- [ ] differs from the game (claude-data): The large crab's rarity follows the project's own rule, not a verified game rule.
- [ ] differs from the game (claude-data): Pack Grounds, unknown_3 and PackFormation are not read.
- [ ] differs from the game (claude-look): The pack stands on the Twilight Strand's dark sand under a 'Monster level: 1' HUD, allowed by the spec; the real Coast has wet beach ground.
- [ ] differs from the game (claude-look): Crabs are drawn at close spacing with the large one near-overlapping small ones; allowed by the spec.
- [ ] differs from the game (claude-look): Only one wiki still of a single Savage Crab was compared; no real footage of a mixed crab pack was found (reference F7), so the pack's make-up is not compared with the real game.
- [ ] differs from the game (claude-look): The rare crab's name plate and rarity colour are not visible in the shot (the hovered one is the normal large crab).

## 137-gravel-eater-sprites (2026-12-11)
- [ ] fix (claude-code): Emerge frames 0-2 still hold 0-5 stray opaque pixels per facing (leg tips at the ground line); a small alpha threshold in make_sprites.py's cut would make the hidden state exactly empty for the next slice.
- [ ] fix (claude-code): The emerge sheet is untrimmed (172x156 against about 110x104 for the others); the next slice can trim it with a margin if memory matters (8 x 11 frames).
- [ ] fix (claude-code): Spec137GravelEaterSprites.java is a 723-line file. Fine for test code, but later slices should extend it rather than copy it.
- [ ] differs from the game (claude-code): No lighting or specular, so the shell is flatter and darker than in the game (render/texture brightness 0.76).
- [ ] differs from the game (claude-code): No sand burst, dust or waves when it rises (out of scope in the spec).
- [ ] differs from the game (claude-code): The ground cut is made by a second mask pass (flat black plane, white model) multiplied into the alpha, not Blender's holdout shader: the workbench renderer ignored the holdout. The result is the same (what is under the ground is transparent). The spec's wording says 'holdout shader', so this is a deviation in method only.
- [ ] differs from the game (claude-code): Emerge frames 3-4 show a few detached fragments above the ground line (leg tips and plates breaking the plane), which is plausible for the clip without particles.
- [ ] differs from the game (claude-code): No real-game reference footage exists for the look or the speed of the rise (spec 'no reference found').
- [ ] fix (claude-data): Emerge frames 3-4 show a few detached specks of leg tips above the ground line (picture row 3); a cosmetic artefact of the mask pass, not worth failing.
- [ ] differs from the game (claude-data): No sand burst, dust or waves on emerge (out of scope, allowed).
- [ ] differs from the game (claude-data): Emerge sheet is untrimmed (172 x 156) so no opaque pixel touches the frame edge.
- [ ] differs from the game (claude-data): Death sheet keeps the first 2400 ms of a 15866 ms clip, as the Strand spitter's does.
- [ ] differs from the game (claude-data): No real footage was found to compare the look or the rise speed; the look comes from the game's own mesh and texture.
- [ ] fix (claude-look): Emerge frames 3 and 4 show a few detached leg-tip and body fragments floating near the ground line (row 3 of gravel_eater_facings.png); the jump from about 4 opaque px (frame 2) to about 530 px (frame 3) makes the rise pop in. A finer step or earlier frames of the clip would smooth it.
- [ ] differs from the game (claude-look): No sand burst, dust or waves on emerge (out of scope); the body simply comes up through the ground line.
- [ ] differs from the game (claude-look): The build's render is flatter and darker than the wiki picture (no lighting or normal maps; allowed).
- [ ] differs from the game (claude-look): A few stray fragments appear in the early emerge frames, and the rise pops in between frames 2 and 3.
- [ ] differs from the game (claude-look): No real gameplay footage was compared (reference found none); only the wiki still was.

## 139-gravel-eater-monster (2026-12-11)
- [ ] fix (claude-code): Spec139GravelEaterMonster.java: the 'hidden on the update before' value in the wake note comes from a flag that is only ever set true, so it would read true even if the check were wrong. Compute it from the previous update's instance.getHiddenMonsters().contains(eater).
- [ ] fix (claude-code): GravelEater.canBeStunned() false during SPECIAL is an unrequested but harmless choice, in line with Hillock; note it in the spec if it should stay.
- [ ] differs from the game (claude-code): Wake distance 435 px (MaximumAttackDistance) is the project's unverified rule (reference F5).
- [ ] differs from the game (claude-code): No sand particles or dust when it rises, and no burrow back into the sand.
- [ ] differs from the game (claude-code): A hidden monster is not drawn at all; the real one is the emerge clip held on frame 0.
- [ ] differs from the game (claude-code): Gravel Eaters wake one by one, not as a pack.
- [ ] fix (claude-data): The Marauder stops 404 px from the Gravel Eater instead of exactly 400; harmless, but the scenario could aim the move order 4 px closer.
- [ ] differs from the game (claude-data): The wake distance (435 px = MaximumAttackDistance) is the project's own rule; the real trigger is not in any file that was read (reference F5, unverified).
- [ ] differs from the game (claude-data): No sand burst, dust or waves when it rises (sand_emerge_*.pet), no burrow or other emerge clips; the Gravel Eater walks at the Strand spitter's speed, not its own MovementSpeed 20, and does not use BaseDamageIgnoresAttackSpeed.
- [ ] differs from the game (claude-data): A hit during the rise cannot stun it (canBeStunned false in SPECIAL); the implementer's choice, not backed by a game file.
- [ ] differs from the game (claude-data): The Gravel Eater stands on The Twilight Strand's map at level 2 until The Coast has a map.
- [ ] fix (claude-look): Add the emerge sand burst / dust (sand_emerge_waves.pet, sand_emerge_dust.pet) so the rise reads as coming out of the ground; today the body just appears and unfolds on bare sand.
- [ ] fix (claude-look): Consider a soft shadow or darker disturbed-sand decal at the hidden spot so players can notice it; right now nothing marks it.
- [ ] differs from the game (claude-look): No sand burst or dust particles when the Gravel Eater rises (out of scope in the spec).
- [ ] differs from the game (claude-look): The creature is small on the screen and the sac reads as a red blob; the real one shows a bumpy red cluster, with finer detail and cracked-earth lighting.
- [ ] differs from the game (claude-look): The wake distance and rise timing are the project's own rule (unverified, no real footage compared).
- [ ] differs from the game (claude-look): Level 2 Gravel Eater stands on The Twilight Strand with HUD 'Monster level: 1' (allowed).

## 140-gravel-eater-packs (2026-12-11)
- [ ] fix (claude-code): Spec140GravelEaterPacks.java: CLEAR_MARGIN is copied from Spec139GravelEaterMonster because spec 139's file had to stay untouched; make the constant package-visible once spec 139's file may change, and call it instead of the copy.
- [ ] differs from the game (claude-code): Each Gravel Eater of a pack wakes on its own distance (435 px) instead of the whole pack waking together (BACKLOG 464, allowed by the spec).
- [ ] differs from the game (claude-code): The Act1-SandspitterEmerge weight 100 is the project's reading of unknown_2 as a spawn weight (unverified, reference F3).
- [ ] differs from the game (claude-code): A pack's make-up, spacing and rise are not compared with the real game: no reference frames exist.
- [ ] differs from the game (claude-data): Reading unknown_2 [100] as the Coast spawn weight is unverified, so the one-third Gravel Eater share is the project's reading, not a confirmed game value.
- [ ] differs from the game (claude-data): Each pack member wakes on its own at 435 px instead of the whole pack waking together; what wakes a pack in the real game is unknown.
- [ ] differs from the game (claude-data): The first pack member is placed at the pack's centre (0.0 px) rather than 50-95 px from it; real pack spacing is unknown.
- [ ] differs from the game (claude-data): Coast instances still have no cannibals, placed packs or water elementals.
- [ ] differs from the game (claude-look): Whole pack rises by individual wake distance (spec 139 rule, unverified); in the real game pack behaviour was not compared (no reference frames).
- [ ] differs from the game (claude-look): The screenshots only checked three gameplay pictures at this size; sprite was compared to one wiki picture, not to real gameplay footage.
- [ ] differs from the game (claude-look): HUD reads 'Monster level: 1' on the Strand's map while eaters are level 2 (allowed).

## 141-male-cannibal-sprites (2026-12-11)
- [ ] fix (claude-code): The walking Cannibal's AC6 height is read on whatever walk frame is showing at the shot (frame 5), so it can differ from the sheet's tallest frame; compare the same frame or the sheet maximum if this ever gets tight.
- [ ] fix (claude-code): The scenario sets the held attack frame through a 'held' state in CrabFigure; fine for test code, but keep it in test/ only.
- [ ] differs from the game (claude-code): Every male Cannibal uses the same four body parts (spec allows it).
- [ ] differs from the game (claude-code): The right-hand mirroring is deduced from the R_ bone names, not from a table; the reference video frames were too blurry to confirm.
- [ ] differs from the game (claude-code): Flat lighting, no specular or normal maps.
- [ ] differs from the game (claude-code): Death sheet is soul_suck without the black soul effect.
- [ ] fix (claude-data): Optional, later slice: add the other body-part choices (arms03/04, legs03/04, pants03/skirt04, torso03/04) so the packs look varied as in the game.
- [ ] differs from the game (claude-data): Every male Cannibal wears the same four body parts (arms02, legs02, skirt02, torso02); the game picks one of three per group.
- [ ] differs from the game (claude-data): No normal or specular lighting, so skin and club are flatter and darker than in the game.
- [ ] differs from the game (claude-data): Death sheet is soul_suck without the black soul effect, blood or decals.
- [ ] differs from the game (claude-data): The --mirror export option is deduced from the R_ bone names, not stated by any table; it looks correct in the picture (club in his right hand).
- [ ] fix (claude-look): Add lighting and normal maps later so the skin and club get depth; they look slightly flat and dark.
- [ ] differs from the game (claude-look): No dynamic lighting, normal or specular maps: skin and club look flatter and darker than the game's.
- [ ] differs from the game (claude-look): Every male Cannibal has the same four body parts.
- [ ] differs from the game (claude-look): Death is soul_suck without the black soul effect, blood or decals.
- [ ] differs from the game (claude-look): The real game's V3 frame is too blurry to confirm which hand holds the club; the right-hand choice comes from the bone name R_Weapon (--mirror), which is a deduction.

## 142-female-cannibal-sprites (2026-12-11)
- [ ] fix (claude-code): Spec141CannibalSprites.InZone logs the hard-coded text 'AC8 while the 7 sheets loaded'; derive the count from the paths list so a Kind with a different number of sheets stays correct.
- [ ] fix (claude-code): Kind/Compare live in Spec141CannibalSprites together with the male's values; when the Fire-eater slice arrives, move Facings/InZone/Kind/Compare to a neutral CannibalSpriteCaptures file so the 'Spec141' name stops implying male only.
- [ ] differs from the game (claude-code): Every female wears the same four body parts (the game picks one per group).
- [ ] differs from the game (claude-code): Dagger fixed at R_Weapon's rest pose; no lighting, normal or specular maps; no soul effect on the death.
- [ ] differs from the game (claude-data): All female Cannibals wear the same body parts (arms03/legs03/skirt03/torso03); the game picks one per group.
- [ ] differs from the game (claude-data): The dagger is fixed at R_Weapon's rest pose; flat lighting (render about 0.51 of the texture's brightness).
- [ ] differs from the game (claude-data): Death sheet is soul_suck without the black soul effect, blood or decals.
- [ ] differs from the game (claude-data): Rendered female is about 114 px tall against the male's 132 px, as the meshes (159.3 vs 184.1 units) say; the real camera zoom is not verified (TODO R1).
- [ ] differs from the game (claude-look): The sprites render darker and flatter than the real game (about 0.5 of the texture brightness): allowed by the spec (no lighting or specular maps).
- [ ] differs from the game (claude-look): The dagger is fixed to R_Weapon at the rest pose, so it may sit slightly differently in the hand than in the game: allowed.
- [ ] differs from the game (claude-look): Death is soul_suck without the black soul or blood: allowed.
- [ ] differs from the game (claude-look): Every female wears the same body parts, while the real game varies them: allowed.

## 143-cannibal-fire-eater-sprites (2026-12-11)
- [ ] fix (claude-code): Update the spec 143 reference: AC5 walk ratios assumed the torch changes the top little, but run_torch holds it above the head in the UP facings; the walk limits should be about 1.40..1.70 for male and 1.40..1.75 for the Drowned.
- [ ] fix (claude-code): CannibalSpriteCaptures.InZone.openSand falls through a list of CAST_PLACES by catching IllegalStateException: a spot for the cast figure could be chosen once and logged to make the capture more predictable.
- [ ] fix (claude-code): Kind is a 16-field record built positionally in each Spec file; a small builder would make the Spec141/142/143 values easier to read.
- [ ] differs from the game (claude-code): The torch is an unlit stick with no flame, glow or light (spec out of scope).
- [ ] differs from the game (claude-code): The breath sheet is the channel pose only with no fire.
- [ ] differs from the game (claude-code): Every Fire-eater wears arms03/legs03/pants03/torso03; the game picks one part per group at random.
- [ ] differs from the game (claude-code): Hand choice (club R_Weapon, torch L_Weapon) is deduced from the .ao's sound bones, not read from a game table.
- [ ] fix (claude-data): Repair AC5's walk ratios in the spec (run_torch carries the torch overhead: 208 px tall, ratio about 1.58 against the male's walk) or measure the walk height without the held torch.
- [ ] differs from the game (claude-data): The torch has no flame or glow and the breath sheet has no fire (out of scope, M06).
- [ ] differs from the game (claude-data): Every Fire-eater wears the same body parts (the game picks one per group).
- [ ] differs from the game (claude-data): The torch is a plain grey wooden stick without its emissive embers.
- [ ] fix (claude-look): Spec 143 AC5: raise the walk/male and walk/Drowned limits (or measure the body without the held torch), since the raised torch in run_torch adds about 57 px.
- [ ] fix (claude-look): Later (M06): add the torch's flame and glow; the real Fire-eater carries a burning torch.
- [ ] differs from the game (claude-look): The torch is an unlit pale-grey stick with no flame, glow or light (allowed; the real one burns).
- [ ] differs from the game (claude-look): No normal or specular maps, so skin and cloth are flatter and darker than in the game (allowed).
- [ ] differs from the game (claude-look): The breath sheet is a pose with no fire (allowed).
- [ ] differs from the game (claude-look): In run_torch the torch is carried high above the head; this follows the game clip but reads taller than the body.

## 144-cannibal-monsters (2026-12-11)
- [ ] fix (claude-code): cannibal_stats and the unit test check the same numbers the data produce; a future slice should add a check that Cannibal sheets exist as resource files (spec 141/142 properties) so a renamed sheet fails a unit test, not only a capture.
- [ ] differs from the game (claude-code): No walk stance slow-down (-58 % / -52 %), no ScavengerThrow, no taunt, no MeleeAtAnimationSpeed (all out of scope).
- [ ] differs from the game (claude-code): Cannibals are not spawned in normal play yet (no packs); they exist only as a class and in scenarios.
- [ ] differs from the game (claude-code): The attack1 clip's contact moment is hardcoded in the Sex enum (766/699 of 1333 ms) rather than read from a data file.
- [ ] differs from the game (claude-data): No walk stance slow-down (StanceScavengerWalkMale -58 %, Female -52 %), so Cannibals always move at full speed 7.19 px per update.
- [ ] differs from the game (claude-data): No ScavengerThrow ranged attack, no taunt, and MeleeAtAnimationSpeed is not modelled; they are only melee.
- [ ] differs from the game (claude-data): Cannibals appear on The Twilight Strand at The Coast's level 2, and no packs spawn them yet.
- [ ] differs from the game (claude-data): Walking speed scale (x38/37) and 8.7 px per unit are the project's unverified rules.
- [ ] fix (claude-look): When the Cannibal Fire-eater / hover plate slice comes, add the 'Resists Chaos' line under the plate name (the real game shows it, reference V3).
- [ ] differs from the game (claude-look): The real plate shows a 'Resists Chaos' subtitle; the build's plate has the name only (explicitly out of scope).
- [ ] differs from the game (claude-look): The build's plate is larger than the real one and has no red outline on the hovered monster.
- [ ] differs from the game (claude-look): The real game's lighting, shadows and the torch glow are missing (later slices).
- [ ] differs from the game (claude-look): The Cannibals walk at full speed, legs may slide (allowed).
- [ ] differs from the game (claude-look): The crowd stands in one tight band, so bodies overlap (allowed).

## 145-cannibal-fire-eater-monster (2026-12-11)
- [ ] fix (claude-code): resources/test/table_snapshot.txt: the 14 Fire-eater lines were hand-inserted; regenerate the committed snapshot with the Python export when allowed so ordering matches generator output.
- [ ] differs from the game (claude-code): No fire breath, fire spray or torch flame (later M06 slices).
- [ ] differs from the game (claude-code): Speed scale (MovementSpeed/37 of 7 px) and 8.7 px per unit are the project's unverified rules.
- [ ] differs from the game (claude-code): No 'Resists Chaos' line under the plate name.
- [ ] differs from the game (claude-data): No fire breath (GTCannibalFlameBreathe), no fire spray (MonsterFlameRedCannibal) and no torch flame: out of scope, later M06 slice.
- [ ] differs from the game (claude-data): The Fire-eater is shown in The Twilight Strand at level 2; in the real game he appears only in The Coast pack 1_1_2-cannibalfire (weight 4).
- [ ] differs from the game (claude-data): No 'Resists Chaos' line under the plate name; no real picture of the Fire-eater was found to compare his look.
- [ ] differs from the game (claude-data): Walk and speed scale (MovementSpeed/37 x 7 px, 8.7 px per unit) are the project's unverified rules.
- [ ] fix (claude-look): Later slice: add the torch's flame and glow and the fire breath, as the spec already says; the Fire-eater currently carries only an unlit torch/stick.
- [ ] differs from the game (claude-look): No real picture of the Fire-eater himself was found (the wiki page fetch timed out); the look was compared with the wiki's generic Cannibals picture only.
- [ ] differs from the game (claude-look): The torch is unlit and has no flame or glow; no fire breath or fire spray (out of scope).
- [ ] differs from the game (claude-look): The Fire-eater's body looks darker/greyer than the cannibals in the wiki picture; lighting is the project's own.
- [ ] differs from the game (claude-look): The 'Monster level: 1' HUD text and missing 'Resists Chaos' plate line are allowed by the spec.

## 146-cannibal-rock-throw (2026-12-11)
- [ ] fix (claude-code): Cannibal.fight throws every time the rest is over while the player is out of reach and within 364 px, so a held-off crowd member throws repeatedly (14 rocks in 300 updates); this matches the spec's allowed differences, but PoE would likely weigh it with a cooldown if it looks too frequent in play.
- [ ] differs from the game (claude-code): The rock is a placeholder stone ball (no rock model, no impact effect), it leaves 22 px in front of the feet.
- [ ] differs from the game (claude-code): The 364 px throw distance, the 13/1040 projectile scale and the Scavenger projectile link are project choices (unverified).
- [ ] differs from the game (claude-code): The throw uses the swing's attack time (1995 ms), not ScavengerThrow's CastTime 1500 ms.
- [ ] fix (claude-data): Replace the hard-coded 1000, 0.50, 1040 and 520 in Cannibal's constants by reads of the projectiles/grantedeffectstatsets rows if the project ever loads them at run time.
- [ ] differs from the game (claude-data): Throw distance base (520 px notice range) and the projectile-speed scale 13/1040 are project choices, unverified.
- [ ] differs from the game (claude-data): The throw uses the swing's attack time (1995 ms), not ScavengerThrow's CastTime 1500 ms.
- [ ] differs from the game (claude-data): The rock is a placeholder stone, no scavenger_rock model or impact effect; ScavengerThrow's link to the Scavenger projectile row is by name only.
- [ ] fix (claude-look): Check that the rock reads as a grey-brown stone: in cannibal_rock.png the ball looks tan with a cream highlight, close to the Sand Spitter's spit, although MonsterShotLook.STONE is (95,86,76)/(150,138,122) in code. If it is the scene lighting, darken STONE a little so a player can tell a rock from a spit.
- [ ] fix (claude-look): A later slice should replace the placeholder ball with the real scavenger_rock model and its rock_travel / rock_explode effect once a reference picture exists.
- [ ] differs from the game (claude-look): No real PoE 1 picture of a Cannibal throwing or of the scavenger rock was found (the reference says none exists), so the throw and the rock were not compared with the real game. The fidelity is judged from the existing Cannibal art and the numbers.
- [ ] differs from the game (claude-look): The rock is a placeholder ball with a shadow, not the real scavenger_rock model and its impact effect (allowed).
- [ ] differs from the game (claude-look): The stone's colour reads tan, near the spit's, rather than grey-brown.
- [ ] differs from the game (claude-look): In the 8-Cannibal crowd the figures overlap on one spot (allowed).

## 147-cannibal-firethrower-male-sprites (2026-12-11)
- [ ] fix (claude-code): The torch comparison needs the extra render cannibal_firethrower_male_notorch_* under C:/Projects/poe-extract/out/m05_cannibal/sprites, which is outside the repo. Without it Bare.load returns null and the counts are 0 (the note says 'found: false'). Document how to regenerate that render, or fail the scenario loudly when it is missing.
- [ ] fix (claude-code): Bare.itemPixels (CannibalSpriteCaptures.java ~line 734) loops over every pixel with getRGB per facing and frame. It is capture-only and runs off the game thread, so this is fine, but a bulk getRGB per frame would be cheaper.
- [ ] fix (claude-code): The 'Stance stance3' text in the AC1 row line is still hard-coded in Spec147 rather than read from the table (from the previous review).
- [ ] differs from the game (claude-code): The torch is an unlit, neutral grey-blue stick (the game's woodburn colour texture) with no flame, embers or glow; allowed by the spec.
- [ ] differs from the game (claude-code): The fire-thrower wears spec 141's body parts, so the skirt choice is unverified (reference F4).
- [ ] differs from the game (claude-code): Club on R_Weapon and torch on L_Weapon at the rest pose for all clips, including the throw.
- [ ] differs from the game (claude-code): In several facings the torch is small (33-80 px): it is held upright and points at the camera in the clip.
- [ ] fix (claude-data): When the fire slices come, add the torch's flame, embers and glow (the material's GlowAdd emissive texture); the plain grey-blue wood is the game's albedo but the real torch burns.
- [ ] fix (claude-data): Fire-thrower walk frame 0 is almost the same as the plain male's in DOWN and DOWN_RIGHT (the torch is only 39..80 px); check the torch pose against the real game's walk_torch_01 when a picture is found.
- [ ] differs from the game (claude-data): The torch is an unlit stick with no flame, glow or light (out of scope); its colour is the game's grey-blue charred wood texture, so it does not read as a burning torch.
- [ ] differs from the game (claude-data): The fire-thrower wears spec 141's four body parts, including skirt02Shape, which male_cannibal.ao hides (reference F4); it is unknown which the game shows.
- [ ] differs from the game (claude-data): Club on R_Weapon and torch on L_Weapon come from the .ao's sound bones, not from a table.
- [ ] differs from the game (claude-data): The death has no soul, blood or decals.
- [ ] differs from the game (claude-data): No real picture of the fire-thrower was found, so the look is unverified against the game.
- [ ] differs from the game (claude-look): No flame, glow or embers on the torch (spec allows; the real torch burns).
- [ ] differs from the game (claude-look): The torch reads small and dark at game scale and is only a few pixels in DOWN, UP and DOWN_RIGHT walk frames.
- [ ] differs from the game (claude-look): Body and skirt choice are spec 141's.
- [ ] differs from the game (claude-look): Sprites are darker and less saturated than the real game's lighting (project lighting, outside this spec).
- [ ] differs from the game (claude-look): No real picture of the fire-throwing male himself was found; the comparison is with the Fire-eater's torch.

## 148-coast-map (2026-12-12)
- [ ] fix (claude-code): ZoneScene.useWaypoint prints 'Waypoint of ... activated' with System.out.println on every first activation; route it through the project's logging convention or drop it.
- [ ] fix (claude-code): The coast_map_build tool scenario is registered next to the real scenarios; fold it into the tools list or document it so it is not counted as a test.
- [ ] differs from the game (claude-code): The Coast uses the Strand's beach look, light and decoration; the real Coast's own .env is not extracted and no reference frame exists.
- [ ] differs from the game (claude-code): StrandLookPlacer was not run, since it centres its palisade and weeds on the mean of all E tiles, which is a point in the middle of the zone for three exits; this follows the spec's 'if it applies'.
- [ ] differs from the game (claude-code): Waypoint travellers arrive where they left the area, not at the waypoint (F11, out of scope).
- [ ] differs from the game (claude-code): The two cannibal placed packs and Fire Fury are missing (out of scope).
- [ ] fix (claude-data): The waypoint tile is walkable but the notes log 'open ground for the body = false' for it; move waypoint= a tile or two onto wider ground so the stone's footprint is clear of rock edges.
- [ ] differs from the game (claude-data): The Coast keeps the Strand's beach look, light and decoration pieces, and StrandLookPlacer was not run (no reference for its own look).
- [ ] differs from the game (claude-data): The cannibals' placed packs and Fire Fury are missing (out of scope, M06/B10).
- [ ] differs from the game (claude-data): A waypoint traveller arrives where he left the area, not at the waypoint (reference F11).
- [ ] differs from the game (claude-data): The Mud Flats and Tidal Island exits stay '(not built yet)'.
- [ ] differs from the game (claude-data): The extra Spec148CoastMap scenario coast_map_build and the two developer tools MapDoorStamp and ClearAroundMarks are added beyond the spec.
- [ ] fix (claude-look): The decoration is sparse and uniform (planks and debris on bare sand, very few rocks or weeds). A later pass could add the Coast's own rocks and weeds, as StrandLookPlacer does for the Strand.
- [ ] fix (claude-look): No screenshot shows the exit's own drawing: in coast_exit_mudflats.png the exit is off-screen above the player and only the hover label shows. A shot that frames the exit would let a reviewer judge the default exit art.
- [ ] differs from the game (claude-look): No gameplay frame of The Coast could be fetched (the planner's two video attempts failed and I did not retry). The only real picture is the user's overlay screenshot, shown in the overview. The ground colour, light and decoration density are the Strand's, as the spec allows.
- [ ] differs from the game (claude-look): Cliff faces show stretched vertical texture streaks, as already on the Strand.
- [ ] differs from the game (claude-look): The waypoint stone is the project's blue ring plate, not PoE 1's tall waypoint monolith, as in town.
- [ ] differs from the game (claude-look): The Tab map draws only small revealed patches near the player, as spec 125 built it.

## 150-cannibal-firethrower-female-sprites (2026-12-12)
- [ ] fix (claude-code): The MISSING no-item render branch (CannibalSpriteCaptures Without.noteMissing) was never executed in a capture because both renders exist; add a check that makes it fire once.
- [ ] fix (claude-code): Notes label lines with older specs' AC numbers (AC3 torch, AC4 colour, AC5 size, AC6/AC7 zone and playback); make the shared labels follow each spec's numbering.
- [ ] differs from the game (claude-code): Torch is an unlit grey-blue stick with no flame or glow; the hands (dagger R_Weapon, torch L_Weapon) are deduced from sound bones and unverified.
- [ ] differs from the game (claude-code): Plain female's body parts are used; the game picks one part per group.
- [ ] differs from the game (claude-code): The facings picture's cells are 196 px wide when rows 4 and 5 are drawn, which also widens the male's picture (capture only).
- [ ] differs from the game (claude-code): Sprite scale is the project's 80 px per metre, about 0.55x the real footage on screen (TODO R1, unverified).
- [ ] fix (claude-data): The MISSING no-item render: path is not exercised by any run (both renders exist); add a scenario or unit check that triggers it once.
- [ ] differs from the game (claude-data): No torch flame, embers, glow or light; the torch is an unlit grey-blue stick (spec out of scope).
- [ ] differs from the game (claude-data): Hands (dagger on R_Weapon, torch on L_Weapon) are deduced from the .ao sound bones, not a table.
- [ ] differs from the game (claude-data): Death sheet is soul_suck without soul, blood or decals.
- [ ] differs from the game (claude-data): Her body parts are spec 142's 03 parts; the game picks one per group.
- [ ] differs from the game (claude-data): No real picture of her holding the torch was found; the implementer's footage comparison covers only her pack's women, and shows our figure about 0.55x the real ones' on-screen size (project scale, TODO R1).
- [ ] fix (claude-look): Find real PoE 1 footage of the fire-throwing female Cannibal holding her torch and compare the torch (size, grip, how it sits in her left hand) when the fire slices add the flame.
- [ ] fix (claude-look): Check the project's 80 px per metre against the real camera (TODO R1): in the real-vs-ours comparison picture our figure is about 0.55x the real one's on-screen size.
- [ ] differs from the game (claude-look): The torch is an unlit dark grey-blue stick with no flame, glow or light (allowed by the spec); the real fire-thrower's torch burns.
- [ ] differs from the game (claude-look): Dagger and torch are fixed at the bones' rest pose, so they do not follow the hands' grip in the real animations.
- [ ] differs from the game (claude-look): She wears spec 142's 03 body parts rather than the game's random choice.
- [ ] differs from the game (claude-look): The death sheet is soul_suck without its black soul effect, blood or decals.
- [ ] differs from the game (claude-look): Sprites are about half the on-screen size of the real game's figures in the comparison picture (project-wide 80 px per metre, TODO R1), and the real skin is warmer under the beach light.

## 151-cannibal-firethrower-monsters (2026-12-12)
- [ ] fix (claude-code): Add the 209 generator lines that earlier specs never put in the snapshot (202 gem lines for ARCANE_SURGE, BURNING_ARROW, CHANCE_TO_POISON, DOUBLE_STRIKE, HALLOW, HOLY_STRIKE, PRISMATIC_BURST, SPECTRAL_THROW, VIPER_STRIKE, and 7 music_sfx lines) and settle the 6 audit mismatches they bring (PRISMATIC_BURST GemTags, five music/sfx lines) in the specs that own those gems and sounds, so the committed snapshot equals the exporter's full output.
- [ ] differs from the game (claude-code): The fire-throwers only swing: no ScavengerThrowFire lob, no burning ground, no flame on the torch (next M06 slices).
- [ ] differs from the game (claude-code): MinimumAttackDistance (4) is not modelled.
- [ ] differs from the game (claude-code): No 'Resists Chaos' line under the plate.
- [ ] differs from the game (claude-code): The look and the swing are not compared with the real game (no reference found).
- [ ] fix (claude-data): The 209 lines the generator emits that the committed snapshot lacks (202 gem lines, 7 music_sfx lines; 6 audit mismatches) still need adding by the specs that own those gems and sounds.
- [ ] differs from the game (claude-data): No thrown burning driftwood, burning ground or torch flame (ScavengerThrowFire / ScavengerThrowFireGround are the next slices).
- [ ] differs from the game (claude-data): No 'Resists Chaos' line under the plate; MinimumAttackDistance 4 is not a field.
- [ ] differs from the game (claude-data): The pixel scale 8.7 px per unit and the MovementSpeed/37 speed scale remain UNVERIFIED project rules.
- [ ] fix (claude-look): Add the fire-thrower's flame and glow on the torch when the next M06 slices land (it still reads as an unlit stick in the shots, as the spec allows).
- [ ] fix (claude-look): Add the 'Resists Chaos' line under the plate name when a chaos resistance for Cannibals is found.
- [ ] differs from the game (claude-look): The plate is larger than the real game's and has no 'Resists Chaos' line (the spec allows it).
- [ ] differs from the game (claude-look): The torch is unlit, with no flame or glow (out of scope).
- [ ] differs from the game (claude-look): The HUD reads 'Monster level: 1' while the fire-throwers are level 2 (allowed).
- [ ] differs from the game (claude-look): The Cannibals are about the size of the Marauder here; no real picture shows a torch-carrier, so their look was judged only against the spec and the earlier sprite specs.
- [ ] differs from the game (claude-look): The 8 fire-throwers overlap in a pile (allowed).

## 153-cannibal-fire-eater-breath (2026-12-12)
- [ ] fix (claude-code): Spec 145's fireeater_fight 8-Fire-eater crowd averaged about 19 ms per frame in attempt 1 because all 8 breathe at once. If packs of Fire-eaters must hold 60 fps, draw the fire-spray particles more cheaply (fewer or cached emitters) or cap simultaneous breaths.
- [ ] fix (claude-code): BreathEffects keeps the newest 16 releases and hits, and the hitsMade/volleysReleased counters, only for the scenarios. They are bounded, but they could move to a scenario-side listener if the STRUCTURE.md rule against scenario state in game classes is applied strictly.
- [ ] fix (claude-code): The unit test checks rollBreathHit only for a normal Fire-eater. Add a magic/rare case to cover the rarity factor.
- [ ] differs from the game (claude-code): The breath distance, 20 degree fan, 95 px mouth height, one hit per volley and the projectile link to TotemFireSpray are the project's unverified decisions (reference F6, F7, F12).
- [ ] differs from the game (claude-code): The flames fly level at 95 px from the first update (no rise from the mouth bone). The Fire-eater's torch flame is still not drawn.
- [ ] differs from the game (claude-code): The breath is not applied to totems and does not ignite the player.
- [ ] fix (claude-data): Spec 145's fireeater_fight 8-Fire-eater crowd averages about 19 ms per frame (over 16.7) because all 8 breathe at once; consider cheaper particle rendering for crowds of breathers.
- [ ] fix (claude-data): Reference F12's mouth height of 95 px was read by eye from the sheet and is unverified; check it against the real game's breath footage when a frame of the Coast's Fire-eater is found.
- [ ] differs from the game (claude-data): The volley hits at most once (project decision; the real flames pierce and each could hit).
- [ ] differs from the game (claude-data): Breath distance 130 px, the 20 degree fan, the 95 px mouth height, the link to the TotemFireSpray projectile and the F6 damage formula are project decisions, unverified; DamageMultiplier is applied to the spell.
- [ ] differs from the game (claude-data): The flame's own skill_repeat_count is not applied a second time; no ignite, no torch flame; the flames fly level at 95 px with no rise from the mouth bone.
- [ ] differs from the game (claude-data): The breath has no fallback look when the fire-spray art fails to load.
- [ ] fix (claude-look): In fireeater_breath.png the four flames merge into one dense dark-smoke blob. Real footage (V1) shows separate bright streaks. This could be improved later, for example with a wider fan or less dominant smoke, if the planner agrees that the particle numbers may be changed.
- [ ] differs from the game (claude-look): Flames merge into one dense cloud with heavy dark smoke at close range. Real streaks read as separate lines of yellow sparks (allowed: fewer and smaller flames than V1/V2).
- [ ] differs from the game (claude-look): Flames fly 95 world px up (114 screen px), above the head, not out of the mouth bone (allowed).
- [ ] differs from the game (claude-look): HUD reads 'Monster level: 1' (allowed).

## 154-tidal-island-map (2026-12-12)
- [ ] fix (claude-code): Spec 154's AC7 should say 'from P down the neck towards the island's west side' or start the 300 updates nearer the island, so the criterion can be met literally.
- [ ] differs from the game (claude-code): The island is drawn as the project's solid rock; three rocks east of it are holes where the overlay shows about four small outlines.
- [ ] differs from the game (claude-code): The default exit has no art: only the hover label marks it (spec 075 default).
- [ ] differs from the game (claude-code): The exit's radius is 3 tiles (12 tiles) instead of The Coast's 5, so the door is a small spot.
- [ ] fix (claude-data): Reword the AC7 spec so the 300-update walk starts nearer the island or only heads toward its west side.
- [ ] differs from the game (claude-data): Tide Striders (Act1-WaterElementalTidalCoast), the island's cannibals, Hailrake, the medicine chest and the placed packs are missing (out of scope, M06/M08/B11).
- [ ] differs from the game (claude-data): The island uses the Strand's beach ground, light and decoration; the game has its own 1_1_2a.env, the grassy mound, a wreck and a whale skeleton.
- [ ] differs from the game (claude-data): The exit has no art of its own, only the default exit label.
- [ ] differs from the game (claude-data): The exit radius is 3 (12 tiles) instead of the Coast's 5, to keep the centre within 6 tiles of the door icon.
- [ ] fix (claude-look): Reword AC7 of the spec so the 300-update walk goes from P down the neck toward the island's west side, or starts nearer the island, so the criterion can be met literally.
- [ ] fix (claude-look): Give the island's exit a drawn object (exitArt) in a later spec so the door can be seen without hovering, as the Strand's gate is.
- [ ] differs from the game (claude-look): The island's ground is the Strand's night beach and the island is a rock block, not the game's grassy mound with shrubs, wreck and whale skeleton (allowed, out of scope).
- [ ] differs from the game (claude-look): The exit has no drawn art, only the hover label; the minimap and Tab map use the small orange door mark.
- [ ] differs from the game (claude-look): The Tab map shows only small explored patches over the world view, as the project's overlay map does everywhere.
- [ ] differs from the game (claude-look): The water edge and the island's outline are smoother than the game's rocky edge, and there is no cliff band outside the outline.
