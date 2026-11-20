---
id: 020-ui-kit
title: A shared UI kit: panel, buttons, scrolling list, wrapped text and click hit-testing
todo_item: D01 UI kit: panel, button, scroll list, text block, hit-testing
reference: 020-ui-kit.md
scenarios: ui_kit_panel, ui_kit_clicks, ui_kit_scroll
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Every later window (NPC talk D02, vendor, quest journal, options) needs the same parts. Today each panel
draws its own buttons (`DeathPanel` builds a button from the `ButtonGeneric*` pieces, `KeyBindingPanel` and
`InventoryPanel` have their own click code). Build one small kit on top of the existing `Window`: a stone
panel with a gold title bar, a generic button with normal / hover / pressed looks, a scrolling list, a
wrapped text block, and one hit-test path that says which control took a click, so a click used by a panel
never also moves the player.

# Scope
1. **Kit classes** in `src/Exile` (names free, e.g. `UiPanel`, `UiButton`, `UiList`, `UiText`), all drawn
   with the game's pieces already in `resources/poe/ui/` where they exist, and new pieces cut with
   `cut_ui_piece.py` into `resources/poe/ui/common/` where they do not:
   - **Panel**: extends or wraps `Window`; stone background, a gold title bar as real PoE windows have
     (gold ornaments at the ends, the title on the raised gold plaque), the title text centred on it in
     gold, the existing golden close button. Use the game's piece that looks like that: `PanelTitleBar`
     (or `WindowTitlebarLeft/Middle/Right` plus `WindowTitlebarCenterpiece` if they give the same look).
     (Corrected 2026-11-19: the plain `WindowTitlebar` pieces alone draw a steel-teal bar, not the
     real windows' gold one.)
   - **Button**: any width ≥ left + right pieces; `ButtonGeneric{Normal,Hover,Pressed}{Left,Middle,Right}`
     (32×58 / 32×58 / 31×58 atlas px; Middle tiled), a label centred in it, a disabled look (the Normal
     pieces with the label greyed, as the "Resurrect in Town" button of B06 does). Looks: normal; hover
     while the mouse is over it; pressed while the left button is held on it. A click is delivered on release
     over the same button, with a callback or an id the panel reads.
   - **Scroll list**: a clipped area of text lines (or rows), a scrollbar made from `ScrollbarTrack`
     (47×51), `ScrollbarUp` / `ScrollbarDown` (47×28 / 47×26) and `ScrollbarThumbTop/Middle/Bottom`
     (47×25 / 47×10 / 47×25); mouse wheel, dragging the thumb and clicking the arrows all scroll; the thumb
     size follows visible ÷ total lines. The scroll offset never goes below 0 or past the end.
   - **Text block**: wraps a paragraph to a width in pixels (word wrap, long words split), left aligned,
     with a line height; used by the list and standalone.
   - **Hit-testing**: one method on the panel (`Control hit(x, y)` or similar) that returns the topmost
     control under a point, or the panel itself, or nothing. The game scene asks the open panels before it
     treats a left click as "walk / attack": if a panel contains the point, the click is consumed, even if
     it lands on empty stone.
2. **Text size**: every text in the kit is at least 28 px high on the 1920×1080 canvas (Phase 1 rule); say
   in the summary which font is used (the one the inventory and death screen already use).
3. **Test panel**: a debug panel `UiKitTestPanel` that shows the kit: a title "Test panel", three buttons
   ("Normal", "Hover", "Pressed" - the second and third are put in their look by the scenario through
   the real mouse position and the real held state, not by a draw flag), a scroll list with 30 numbered
   lines ("Line 1" … "Line 30") and a wrapped paragraph of at least 60 words. Opened by a key (pick a key
   not used in `ExileGamePad`; add it to the debug help if there is one) and by the scenarios.
4. **Existing panels stay as they are.** Moving `DeathPanel`, `InventoryPanel` etc. onto the kit is not
   part of this item; but `DeathPanel` may reuse the kit's button class if it is a pure swap with the same
   picture (say so in the summary). The click-consumption rule of point 1 applies to the new panel and to the
   existing panels without changing how they behave today.

# Out of scope
- NPC menus (D02), dialogue data (D03), the vendor, the quest journal, the options screen; text input
  fields, drop-downs, check boxes, tooltips; keyboard focus / tab order; new art beyond the pieces named
  above; gamepad support.

# Acceptance criteria
- **AC1** `ui_kit_panel.png`: the test panel is open at about the screen centre. It shows a gold-edged title
  bar as in the real game (the gold `PanelTitleBar`, or equivalent game pieces) with "Test panel" centred and the golden close button; three
  buttons in a row, the "Normal" one in its normal look, the "Hover" one in the hover look (brighter) and
  the "Pressed" one in the pressed look (darker / inset); a list showing the first lines "Line 1" … with a
  scrollbar on its right side (track, up and down arrows, thumb); and the wrapped paragraph with no line
  wider than the panel. All text is readable at full size and at least 28 px high.
- **AC2** `notes.txt` of `ui_kit_panel` logs the look of each button as read from the button objects after
  the scenario moved the real mouse and held the real button: `button Normal look=NORMAL`,
  `button Hover look=HOVER`, `button Pressed look=PRESSED`; the text block logs `lines = N` and
  `max line width = W px` with W ≤ the block width given; the font height logged is ≥ 28.
- **AC3** `notes.txt` of `ui_kit_clicks`: five simulated clicks through the real click path of the scene
  (the one that starts a walk), each logged as `click k at (x, y) -> <what>`: (1) on the "Normal" button
  -> `button Normal`, and its callback count goes from 0 to 1; (2) on the title bar -> `title` (and the
  panel starts a drag if movable, logged); (3) on the list text -> `list`; (4) on empty stone of the panel
  -> `panel`; (5) on the ground outside the panel -> `none (world)`. For clicks 1-4 the player's walk
  target is unchanged and `player moved = false`; for click 5 the player gets a walk target. A press on a
  button and a release away from it does **not** fire the callback (logged `cancelled release`).
- **AC4** `ui_kit_scroll.png` and `notes.txt` of `ui_kit_scroll`: after 5 wheel steps down over the list the
  first visible line is the one logged (`first visible = k` with k > 1, and the screenshot shows
  "Line k" at the top of the list); the thumb has moved down; after 100 steps down the last line "Line 30"
  is visible, `first visible` equals `30 - visible + 1` (no blank space past the end); after 100 steps up
  `first visible = 1`. Dragging the thumb to the middle of the track gives a `first visible` within 1 of
  half way, and a click on the down arrow moves it by one line. The thumb height is logged and is smaller
  than the track, in proportion `visible ÷ 30` (within 10 %).
- **AC5** `notes.txt` of `ui_kit_clicks` also logs that the existing panels keep consuming clicks: with the
  inventory open, a click on an inventory cell logs `consumed = true` and `player moved = false` (as
  before).
- **AC6** Speed: the average frame time over 300 updates with the test panel open and scrolling stays under
  16.7 ms and no frame goes over 50 ms. Scaled button and title pictures are cached, not re-scaled each
  frame. Earlier scenarios (inventory, death screen, key bindings, starting kit, attack by clicking) still
  run to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `ui_kit_panel`: open the test panel; move the real mouse over the "Hover" button, and hold the left button
  on the "Pressed" button with a second mouse state if one pointer cannot do both (take two shots and crop
  logic is not needed: the scenario may set the look of the buttons through two scripted mouse frames
  and shoot after each, `ui_kit_panel.png` showing the hover and `ui_kit_panel_pressed.png` the pressed);
  log AC2 and frame times for AC6.
- `ui_kit_clicks`: open the panel, send the five clicks of AC3 through the real click path, log the walk
  target and the player position before and after each; repeat the cancelled-release check; open the
  inventory and click a cell for AC5.
- `ui_kit_scroll`: scroll with the wheel, the thumb drag and the arrow click as in AC4; shoot
  `ui_kit_scroll.png` after the 5 wheel steps and log the numbers.

# Allowed differences
- Exact sizes, spacing and the test panel's position; the panel may be drawn at the project's 68 % side
  panel scale; the font (any readable one the game already uses).
- The stone background may reuse `PanelFiller` / the inventory's pieces if no better one is found.
- The scrollbar may use the `Compact` pieces (27×24) if the 47-px bar looks too wide at the panel's scale;
  say which in the summary.
