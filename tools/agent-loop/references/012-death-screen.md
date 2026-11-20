# Reference: death screen, resurrection and boss heal (PoE 1)

**verified** = from the installed game's files (`tools/agent-loop/GAME_DATA.md`) or the user's
own screenshot on this PC; **unverified** = not found. The game data wins over the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | On death the screen darkens and a panel offers "Resurrect at Checkpoint" and "Resurrect in Town"; the world keeps drawing | verified (user's screenshot) | `C:\Projects\poe-extract\death_screen.png` (2560×1440) |
| F2 | Layout scaled to 1920×1080: panel at the top centre, about x 795–1125, y 209–363, skull-framed; title "You have died!" in dim gold; two stacked gold small-caps buttons, "RESURRECT IN TOWN" on top, "RESURRECT AT CHECKPOINT" below. The body lies on the ground, the life orb is empty, the chat area at the left shows "<name> has been slain." in white at about x 60, y 588. The HUD stays visible | verified by eye on that screenshot (positions approximate) | same file |
| F3 | No experience is lost on death in Acts 1 to 5 (the penalty starts in later acts) | wiki; **unverified** in the data | https://www.poewiki.net/wiki/Experience (section Death) |
| F4 | A checkpoint is the last zone entrance or boss door the player passed; resurrecting there puts the player at that spot with full life | wiki; **unverified** in the data | https://www.poewiki.net/wiki/Checkpoint |
| F5 | "Resurrect in Town" stays greyed in this project until a town exists | project decision (TODO B06) | TODO.md |
| F6 | Act bosses heal when the player dies: mod `BossHealOnPlayerDeath` (stat `heal_aura_owner_%_max_life_on_death`; the table's `Stat1Min` is 0, so the amount comes from elsewhere). The wiki and the user's TODO say he heals to full | row verified; the amount is **unverified** in the data | `mods` r4167 (`lookup.py mods Id==BossHealOnPlayerDeath`) |
| F7 | Generic button art: `ButtonGenericNormal{Left,Middle,Right}` 32×58, 32×58, 31×58; Hover and Pressed variants exist, but the atlas listing gives odd page numbers for them: cut one and check by eye | verified (atlas index) | `cut_ui_piece.py --find "ButtonGeneric"` |
| F8 | The death panel's own frame and skull ornament | **unverified**: `--find "Death|Died|Resurrect"` found no matching piece. Try `Respawn`, `Skull`, `Defeat`, `Dead` before falling back to a drawn panel | `cut_ui_piece.py --find` |
| F9 | Text size of the title versus the button text | **unverified** | screenshot |

## What to look for in reference pictures
- The darkening of the world (how strong; the HUD is not dimmed).
- The panel's width compared to the screen, the gap between the two buttons, the colour of the
  title versus the button text, and how a disabled button looks.
- The chat line colour and position.
- After resurrecting: where the character stands (at the zone entrance), standing, orb full.
- A boss's bar after the player died: full again.

## Search queries for gameplay screenshots
- `path of exile you have died resurrect at checkpoint screenshot`
- `poe 1 death screen resurrect in town`
- `path of exile hillock boss bar player died heals`
- `reddit pathofexile boss heals when you die`
- YouTube: "Path of Exile act 1 Hillock death" (pause on the panel).

## Found references (reviewers add URLs here)
- (none yet)
