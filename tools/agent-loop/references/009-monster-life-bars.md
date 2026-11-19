# Reference: life bars over monsters (PoE 1)

Status of each fact: **verified** (with the game file it came from) or **unverified** (with
why). No game table holds UI behaviour: when the bar shows is gameplay knowledge, judged by
the reviewers from gameplay pictures.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The small bar over a monster is built from two UI atlas pieces: `MiniHealthBarBackground` (frame, `InGame/12.dds`, rectangle 1891,1637 to 1999,1650 = 108×13 pixels; `--find` prints 109×14) and `MiniHealthBarFillEnemy` (red fill, `InGame/7.dds`, 2024,46 to 2031,59 = 7×13). Allies use `MiniHealthBarFillAlly`, energy shield `…FillEnergyShield`, ward `…FillWardActive`: out of scope here. Ignore the `4K/` copies | verified (names and rectangles); **unverified**: how the game places the fill inside the frame (inset), so look at the cut pictures | `C:\Projects\poe-extract\out\ui\uiimages1.txt` lines 3571, 3428; `cut_ui_piece.py --find "MiniHealthBar"` |
| F2 | The bar is centred over the monster, above its head, and moves with it. It is drawn in the world, not in a HUD corner | **unverified** (gameplay knowledge) | https://www.poewiki.net/wiki/Life |
| F3 | A monster that has lost life shows the bar; a monster under the cursor shows it (together with the name plate at the top of the screen) | **unverified**; whether full-life, un-hovered monsters in sight also show a bar (some versions show bars for all monsters in combat, the default option setting is not in the tables) | gameplay videos |
| F4 | The fill shrinks from the right: its width is life / maximum life of the frame's inner width | **unverified** (gameplay knowledge, it matches the name plate's `EntityLifeBar` in this project) | — |
| F5 | The fill is red for hostile monsters, green for allies and minions | verified by piece names (`FillEnemy` / `FillAlly`) | `uiimages1.txt` |
| F6 | HUD art is drawn in this project at 62.5 % of the atlas size, so the bar is about 68×8 px on the 1920×1080 screen | project rule (TODO.md, "How to read this plan") | TODO.md |
| F7 | Existing big bars in this project: the boss bar (`ActBossFrame…`, shown for Hillock in range) and the name plate (`EntityFrame<Rarity>…` + `EntityLifeBar`) in `Hud.java`. The mini bar adds to them without replacing either | verified (repo) | `src/Exile/Hud.java`, `ZoneScene.java` `drawHud` |

## What to look for in reference pictures
- A small dark frame with a red fill over a monster's head, centred on it, a little above
  the top of the sprite.
- The fill's right end moving left as life drops; an empty-looking bar only just before
  death.
- No bar over monsters that were never touched (judge from pictures of a pack before the
  first hit; if the pictures show bars on every monster, say so in the review and relax
  AC1's left-hand monster).
- The bar staying the same size whatever the monster's size (a Hillock-sized zombie gets the
  same small bar).
- The name plate at the top of the screen appearing at the same time as a bar when a
  monster is hovered.

## Search queries for gameplay screenshots
- `path of exile monster health bar above head screenshot`
- `path of exile act 1 twilight strand zombie health bar red`
- `path of exile enemy mini health bar option "show enemy health bars"`
- `path of exile hovering monster name plate top of screen`
