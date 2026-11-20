# Reference: buff icons and the Quicksilver Flask effect (PoE 1)

**verified** = read in the installed game's files (`tools/agent-loop/GAME_DATA.md`); **unverified** = not
found there. Game data wins over the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Quicksilver Flask (`flasks` r38, `BaseItemTypesKey` `Metadata/Items/Flasks/FlaskUtility6`) gives no life or mana: `RecoveryTime` 60 = 6.0 s, buff `flask_utility_sprint`, `BuffStatValues` [40]. The buff (`buffdefinitions` r121): name "Quicksilver Flask", description "You have increased Movement Speed", stat `base_movement_velocity_+%`, `CancelOnDeath` true, `Invisible` false, `ShowCount` false | verified | `lookup.py flasks BaseItemTypesKey=FlaskUtility6`; `lookup.py buffdefinitions Id=flask_utility_sprint` |
| F2 | Charges: 60 maximum, 30 per use (B08) | verified | `lookup.py componentcharges` r38 |
| F3 | `base_movement_velocity_+%` is an *increased* modifier: it adds to the other increased and reduced movement speed modifiers, and the sum multiplies the base speed. With nothing else, +40 % = 1.40 × base | wiki; **unverified** in the data | https://www.poewiki.net/wiki/Movement_speed |
| F4 | UI pieces in the atlas (`uiimages1.txt`): `Buff` 98×96, `Debuff` 98×96, `CurseDebuff` 98×96, `BoonBuff` 98×96, `NoPauseBuffFrame` 98×96, `BuffNumber` 84×28, `BuffTimer` 90×28, `BuffLargeNumber` 90×28, `BuffLargeNumberTimer` 90×56. The TODO's "97×95" is a rounding: the atlas says 98×96 | verified | `cut_ui_piece.py --find "Buff"` (ignore the `4K/` and `Console/` copies) |
| F5 | Where they are drawn: effect icons sit at the top left of the screen in a row to the right, each in a square frame, with the time left in seconds for timed effects; harmful effects (debuffs, curses) are drawn in a red frame. Order: in the order they started. Exact start position and gap are **unverified** (plan: about (10, 10), 6 px gap, at 62.5 % scale) | **unverified** (play memory) | https://www.poewiki.net/wiki/Buff |
| F6 | The time counts down in whole seconds; drinking again while the flask works refreshes it in the real game (this build keeps its recovery lock, so a second drink is refused until the effect ends). Rounding up is assumed | **unverified** | https://www.poewiki.net/wiki/Flask |
| F7 | `buffdefinitions` r121 points to `BuffVisuals` `flask_utility_sprint` for the picture and effect; the plan uses the flask's own inventory picture instead. Not looked up (table not dumped) | **unverified** | `lookup.py --dump buffvisuals`, then `lookup.py buffvisuals Id==flask_utility_sprint` |

## What to look for in reference pictures
- A row of small square icons at the top left of the screen, not covering the minimap or the life orb.
- A number under (or on the lower edge of) a timed icon; a red frame on a harmful one.
- The character running visibly faster after drinking the Quicksilver Flask (+40 % speed: the same walk
  takes about 29 % less time).
- The silver-blue Quicksilver Flask in the flask bar with its liquid dropping by 30 charges.

## Search queries for gameplay screenshots
- `path of exile quicksilver flask buff icon top left`
- `poe 1 buff icons top left corner flask timer`
- `path of exile act 1 quicksilver flask movement speed effect screenshot`
- `poe debuff icon red frame curse top left`

## Found references (reviewers add URLs here)
- (none yet)
