# Reference: quest flags and the journal (PoE 1, Act 1)

Status per row: **verified** (game data on this PC) or **unverified**. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Act 1 has nine quests: a1q1 Enemy at the Gate (r0), a1q5 Mercy Mission (r1), a1q4 Breaking Some Eggs (r2), a1q8 A Dirty Job (r3), a1q7 The Dweller of the Deep (r4), a1q2 The Caged Brute (r5), a1q6 The Marooned Mariner (r6), a1q3 The Siren's Cadence (r7), a1q9 The Way Forward (r8) | verified | `lookup.py quest` (T:quest r0–8) |
| F2 | `Type` is `Normal` for a1q1, a1q5, a1q4, a1q2, a1q3, a1q9 and `Optional` for a1q8, a1q7, a1q6. Mercy Mission (a1q5, r1) is `Normal` in the table although the wiki calls it optional | verified (table); wiki difference noted, the table wins | T:quest r1; W:Mercy_Mission |
| F3 | Journal states are T:queststates r0–72 (a1q1 r0–4, a1q2 r5–11, a1q3 r12–19, a1q4 r20–28, a1q5 r29–34, a1q6 r35–47, a1q7 and a1q8 r48–64, a1q9 r65–72). Columns: `Quest`, `Order`, `FlagsPresent`, `FlagsMissing`, `Text`, `Message` | verified | `lookup.py queststates Quest=a1q --cols Quest,Order,FlagsPresent,FlagsMissing,Message` (the tool stops at 50 rows: use `--limit 100`) |
| F4 | The state shown is the one with the lowest `Order` whose `FlagsPresent` are all set and `FlagsMissing` all unset. Rows are stored sorted by `Order` inside a quest, and a1q3 r16/r17 and r14/r15 show that a more specific state has a lower `Order` than the general one | verified for the data layout; **the rule "lowest Order that fits" is unverified** (inferred from the table, not read from the game's code) | T:queststates r12–19 |
| F5 | a1q1 states: r0 `Order 0` present [`a1q1-QuestRewardTaken`], message "Quest Complete"; r1 `Order 1` present [`a1q1-KilledHillock`, `Visited-1_town`], no message; r2 `Order 2` present [`a1q1-KilledHillock`], missing [`CompletedPassivePointTutorial`, `CompletedAllTutorials`]; r3 `Order 3` present [`a1q1-KilledHillock`], message "Enter town for your reward"; r4 `Order 4` present [`a1q1-SeenHillock`], message "Kill Hillock" | verified | T:queststates r0–4 |
| F6 | Texts of a1q1: r0 "Quest Complete - You have killed Hillock and received a reward from Tarkleigh."; r1 "You have killed Hillock, the zombie attacking the town. Talk to Tarkleigh for a reward."; r2 "You have killed Hillock, the zombie attacking the town and levelled up. Open the Passive Skill Screen and spend a Passive Skill Point to upgrade your character."; r3 "You have killed Hillock, the zombie attacking the town. Enter through the gate for a reward."; r4 "A large zombie called Hillock is attacking the town. Kill him to gain access." | verified | `lookup.py queststates Quest==a1q1 --cols Order,Text` |
| F7 | Flag ids exist in T:questflags: `a1q1-KilledHillock` r0, `a1q1-SeenHillock` r1, `a1q1-QuestRewardTaken` r2, `a1q1-QuestRewardSeen` r12 | verified | `lookup.py questflags Id=a1q1` |
| F8 | `Visited-<area id>` flags (for example `Visited-1_town`, `Visited-1_7`, `Visited-2_1`) are used in states. The ids follow the area's short id (the first area of Act 1 is `1_1`, the town `1_town`), not the full `WorldAreas` id (`1_1_town`). The mapping from `WorldAreas` ids to these short ids is **unverified**: the spec asks only for `1_1_town` → `Visited-1_town` | partly verified | T:queststates r1, r9, r13, r18 |
| F9 | Rows r45–r47 (a1q6) test flags of Act 3 (`a3q13-HaveDecanter`, `a3q13-HavePlum`): copy as they are, they never match in an Act 1 game | verified | T:queststates r45–47 |
| F10 | `CompletedPassivePointTutorial` / `CompletedAllTutorials` stop the passive-point state (r2) from showing once the player has seen the tutorial | verified (flag use); **unverified** that the real game has them set at this point | T:queststates r2 |
| F11 | The real game shows the quest list in the Quest tab of the world panel (hotkey `U` opens the character/quest panel group in the default bindings; the exact key is **unverified**) | **unverified** | gameplay, W:Quest |

## What to look for in reference pictures
- The journal / quest tab: a list of quest names at the left with a short description text for the selected
  quest, completed quests marked.
- The text of Enemy at the Gate on the beach before Hillock: the "A large zombie called Hillock…" sentence.
- The quest tracker on the right ("Kill Hillock") belongs to C07, not here.

## Search queries for gameplay screenshots
- `path of exile quest journal act 1 enemy at the gate kill hillock`
- `path of exile 3.x quest tab "Enemy at the Gate" text`
- `poewiki Enemy at the Gate quest hillock reward`
- `path of exile quest list panel world panel act 1 quests`
