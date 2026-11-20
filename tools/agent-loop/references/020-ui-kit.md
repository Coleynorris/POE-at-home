# Reference: the shared UI parts of PoE 1 (panel, button, scrollbar, text)

Status per row: **verified** (game data / the atlas index on this PC) or **unverified**. Sizes below are atlas
pixels read with `cut_ui_piece.py --find`; the project draws HUD art at 62.5 % and side panels at 68 %
(TODO "How to read this plan"). The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Generic button pieces: `ButtonGenericNormalLeft` 32×58, `…NormalMiddle` 32×58, `…NormalRight` 31×58; the same three for `Hover` and `Pressed`. (TODO lists 31×57; the atlas says 32×58.) | verified | `cut_ui_piece.py --find "ButtonGeneric"` (atlas `Art/2DArt/UIImages/Common`); pieces already in `resources/poe/ui/hud/` |
| F2 | Window title bar: `WindowTitlebarLeft` 125×64, `WindowTitlebarMiddle` 100×64, `WindowTitlebarRight` 125×64, plus `WindowTitlebarCenterpiece` 300×148 (the ornament in the middle of big windows) | verified | `cut_ui_piece.py --find "WindowTitlebar"` |
| F3 | Scrollbar pieces: `ScrollbarTrack` 47×51, `ScrollbarUp` 47×28, `ScrollbarDown` 47×26, `ScrollbarThumbTop` 47×25, `ScrollbarThumbMiddle` 47×10, `ScrollbarThumbBottom` 47×25; a slimmer set `CompactScrollbarUp/Down/End` 27×24 | verified | `cut_ui_piece.py --find "Scroll"` |
| F4 | Golden close button (`ButtonClose` normal / hover) already in `resources/poe/ui/common/` | verified | repo |
| F5 | Button behaviour: three looks (normal, hover, pressed); the click counts on release over the same button; a disabled button is drawn greyed and ignores clicks | from play, **unverified** in writing | W:User_interface (generic), a gameplay picture |
| F6 | A click on any UI panel is not passed to the world: the character does not walk when you click a window, its empty parts included | from play, **unverified** in writing | gameplay |
| F7 | Scrollbars: wheel scrolls a few lines per notch (3 is typical; **unverified**), the thumb length is proportional to visible ÷ total, arrows scroll one line, the thumb can be dragged | **unverified** | gameplay (stash tab list, vendor, quest log) |
| F8 | Text in PoE windows is Fontin SmallCaps / Fontin Regular, light stone-grey or gold for titles and buttons; this project's rule is ≥ 28 px high text on 1920×1080 (not the real size) | project rule | TODO Phase 1 |

## What to look for in reference pictures
- A window with a title bar: the left and right gold ends, the dark stone middle repeating, the title in gold
  small caps centred, the close button at a corner.
- A generic button (e.g. "Resurrect in Town", the vendor's "Accept"): gold-edged dark plate, label centred in
  gold; hover brighter, pressed darker and a pixel lower.
- A scrollbar: dark track, small up and down arrows at the ends, a gold-edged thumb with a ridged middle.
- Compare with `C:\Projects\poe-extract\inventory.png` and `C:\Projects\poe-extract\tarkleigh_shop.png` (the
  shop has a scrolling area and title bar).

## Search queries for gameplay screenshots
- `path of exile window title bar close button ui screenshot`
- `path of exile generic button hover pressed ui`
- `path of exile scrollbar quest log vendor screenshot`
- `poe 1 options menu ui screenshot 1920x1080`
