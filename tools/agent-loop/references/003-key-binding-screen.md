# Reference: key bindings and the options panel (PoE 1)

Status of each fact: **verified** (with source) or **unverified**. Game files first, poewiki second.
Key binding is client UI, so little of it is in the data tables; the rest comes from gameplay
and the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | PoE 1 has 8 skill slots on the bar: left, middle and right mouse buttons, plus Q W E R T by default. Flasks are 1–5 | known default layout; **unverified** here (no wiki fetch done) | https://www.poewiki.net/wiki/Controls |
| F2 | Keys are changed in the Options window (Esc → Options), in a list of actions each with a key box: click the box, press the new key. Exact tab and label names | **unverified**. Check screenshots | gameplay screenshots |
| F3 | Binding a key already used by another action: exact PoE behaviour | **unverified**. This spec chooses: swap when the other action is a skill slot, refuse when it is a fixed game function | decision of this spec |
| F4 | Panel art in the game files (`Art/2DArt/UIImages/Common/…`): `PanelTitleBar` 970×124, `PanelFrameBottom` 937×46, `PanelFrameTop` 937×46, `PanelBottom` 970×316, `PanelTitleBarOverhang` 970×11, `ButtonBackground` 269×73, `ButtonBackgroundTwo` 579×69, `ButtonBackgroundThree` 897×91, `IconOptionsPanel` 113×60, `ButtonCloseNormal/Hover` 41×41 | verified | `cut_ui_piece.py --find "Panel|Button|Options"` (atlas index `out/ui/uiimages1.txt`) |
| F5 | Pieces already in the project: `resources/poe/ui/inventory` (PanelTitleBar, PanelFrameBottom, PanelFiller, PanelBottom), `resources/poe/ui/common` (ButtonClose*); windows draw them at `Window.SCALE` 0.625 | verified (code) | `src/Exile/Window.java` |
| F6 | `SkillBar` already has `setKey`, `getKey`, `getKeyName`, `getKeys`; `ExileGame` hands `getKeys()` to the game pad once at start, so rebinding needs that list refreshed | verified (code) | `src/Exile/SkillBar.java`, `src/Exile/ExileGame.java:41` |

## What to look for in reference pictures
- How a key-binding row looks (label left, a dark key box right, highlighted while waiting).
- The options window frame (title, tabs, close button position).
- The text shown while waiting for a key and when a key is already used.
- How the HUD skill slot shows the key letter (small, in a corner of the slot).

## Search queries for gameplay screenshots
- `path of exile options keybindings screen`
- `path of exile 1 skill hotkeys change Q W E R T`
- `path of exile ui options tab keybindings screenshot`
- `poewiki controls default keybindings`

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
