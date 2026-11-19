---
id: 009-monster-life-bars
title: Hurt or hovered monsters show a small life bar over their head
todo_item: B05 Life bars over monsters
reference: 009-monster-life-bars.md
scenarios: life_bars
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
In PoE 1 a monster that has taken damage, or that is under the cursor, shows a small red
life bar over its head. Add it with the game's own art, in the world (it follows the
monster and is hidden by nothing but the HUD). The name plate at the top of the screen
(already built) stays as it is.

# Scope
1. **Cut the art.** `MiniHealthBarBackground` and `MiniHealthBarFillEnemy` (UI atlas, plain
   copies, not `4K/`) into `resources/poe/ui/hud` with `cut_ui_piece.py`. The atlas rectangle
   is 108×13 pixels for the background and 7×13 for the fill (the `--find` list prints them
   as 109×14 and 8×14 because it counts the end pixel; use the real cut sizes).
2. **Draw the bar** for every living, visible monster that is either **hurt** (life below
   maximum) or **hovered** (the same test as the name plate, `monsterAt`). The background
   is drawn centred horizontally over the monster's feet position, above the top of its
   sprite; the fill is the fill piece stretched to `life / maximum life` of the
   background's inner width and clipped to it, drawn from the left. The bar is drawn at
   the size of the pieces (HUD art is scaled at 62.5 % in this project: use the same
   factor as the other HUD art so the bar looks like the game's, about 68 × 8 px).
3. **Full-life monsters** that are not hovered show no bar. A dead monster shows none.
   Hillock keeps his boss bar and also gets the mini bar like any other monster only while
   hurt or hovered **and** the boss bar is not showing (no double bar).
4. **Where it sits.** The bar's bottom edge is 10 px above the highest opaque pixel row of
   the monster's current sprite frame, or a fixed height per monster type if that value is
   not at hand (the Drowned: a fixed height taken from its sprite sheet's frame height).
   It is drawn in world drawing order after all actors, so no monster covers another's
   bar, and before the HUD.
5. Monsters of every rarity use the same bar (the rarity shows in the name plate).

# Out of scope
- Energy shield, ward, ally and mana bar variants; the big bar of rare and unique
  monsters; debuff icons over monsters; resistance icons.
- A bar over the player or over minions (the player has the life orb).
- Changing the name plate or the boss bar.

# Acceptance criteria
- **AC1** `life_bars.png`: three Drowned side by side about 150 px apart, all in view: the
  left one untouched shows **no** bar; the middle one at half life shows a bar whose red
  part covers the left half; the right one, untouched but hovered by the mouse, shows a
  full bar and the name plate at the top of the screen.
- **AC2** The bar is made of the game's pieces (`MiniHealthBarBackground`,
  `MiniHealthBarFillEnemy`): a dark frame with a red fill, not a plain rectangle drawn in
  code. If a piece cannot be cut, the summary says which and why.
- **AC3** The bar is centred over the monster and above its head, not on its feet or its
  body, in all three cases (checked on the screenshot).
- **AC4** `notes.txt` logs, for each of the three monsters: life / maximum life, "bar shown
  = true/false", and the fill width in pixels. Fill widths: 0 for none, then proportional
  to life (half life gives half of the full width, within 1 px).
- **AC5** A second shot `life_bars_dead.png` after the middle monster is killed: no bar
  over its corpse; the hovered one still has its bar. `notes.txt` logs "bar shown = false"
  for the dead monster.
- **AC6** With life at 1 point of 24 the bar still shows at least 1 px of fill (never an
  empty bar over a living monster); notes log the fill width for this case.
- **AC7** When the unique Hillock is within boss-bar range and the boss bar shows, no mini
  bar is drawn over him (`notes.txt`: "hillock mini bar = false"); with him out of range
  and hurt, one is.
- **AC8** Earlier scenarios still run without a new exception, and the name plate, boss bar,
  HUD and ground labels look the same as before in their screenshots. Average frame time
  in `life_bars` is not worse than other scenarios by more than 1 ms.

# Capture scenarios (add to `src/Exile/CaptureScenarios.java`)
- `life_bars`: wait for the zone; place three normal Drowned 150 px apart, about 300 px
  from the player, in view and idle (they must not attack or walk). Set the middle one's
  life to half. Move the mouse onto the right one, wait ~10 updates, log the AC4 lines,
  shoot `life_bars`. Kill the middle one, wait ~10 updates, shoot `life_bars_dead`, log.
  Set the right one's life to 1 and log its fill width (AC6). Place Hillock hurt: log
  "hillock mini bar" once with him in boss-bar range and once out of it (AC7). Stop.

# Allowed differences
- The bar's exact height above the head may differ by a few pixels from the game.
- Full-life monsters that are not hovered show no bar (the game's behaviour for this is
  **unverified**, see the reference).
- The font and the name plate are the project's.
