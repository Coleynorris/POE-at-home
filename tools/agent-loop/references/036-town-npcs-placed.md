# Reference: Nessa, Tarkleigh and Bestel in Lioneye's Watch (PoE 1)

Status per row: **verified** (game data on this PC, or the user's screenshot) or **unverified**. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The town's NPC rows: Tarkleigh r0 (`Metadata/NPC/Act1/Tarkleigh`, gender M, shop set `A1_Weapons`), Nessa r1 (F), Bestel r2 (M); the Doorman r3 and Captain Fairgraves r4 are other NPCs | verified | `lookup.py npcs Id==Metadata/NPC/Act1/Tarkleigh` (T:npcs r0); r1, r2 as listed in the TODO (M01) |
| F2 | Tarkleigh is the quest giver and finisher of "Enemy at the Gate" (`a1q1`), sells weapons; Nessa is the vendor of the town's first gems and finishes "Mercy Mission"; Bestel gives and finishes "Mercy Mission"'s second half and offers "Gamble for Items" and "Respecialisation" | verified for the rows, roles from the quest table and T:npctalk | TODO R5; T:npctalk r77, r79; T:quest r0-8 |
| F3 | The overlay's marks for this item: Nessa (2440, 333), Bestel (2749, 435), Tarkleigh (3440, 740) in world pixels (the traced map's coordinates), already moved to open ground; stash (2109, 589); waypoint (2509, 2000) | verified (project file) | `resources/maps/lioneyes_watch.properties`; `C:\Projects\poe-extract\captures\1_1_town\overlay_1.png` |
| F4 | In play Nessa and Bestel stand near each other on the plateau and Tarkleigh on raised ground near the gate to The Coast | **unverified** (from play; no table has positions) | W:Lioneye's_Watch, W:Tarkleigh |
| F5 | Clicking an NPC walks to them and opens a list of options under the name; the quest option is marked and comes first | verified for the data, **unverified** for layout | T:npctalk (`Category`: QuestReward, Quests, Gossip, BuyItems, SellItems); D02 spec |
| F6 | After Hillock dies, entering the town sets the state "talk to Tarkleigh" (T:queststates r3, flag `Visited-1_town`); taking his reward sets `a1q1-QuestRewardTaken` and the journal reads "Quest Complete" (r0). The Marauder's choices: Ground Slam, Molten Strike, Shield Crush | verified | `lookup.py queststates`; T:questrewards r13-15 |
| F7 | Skills cannot be used in town; clicking an NPC still talks | **unverified** in writing (from play) | W:Town |

## What to look for in reference pictures
- Three distinct people: Nessa (woman, light clothes), Tarkleigh (a man in armour with a bow), Bestel (an older
  man, plain clothes). Names appear above their heads when hovered.
- Nessa and Bestel close, Tarkleigh a little apart towards the gate to The Coast.
- The NPC list: name at the top, then the options in rows, quest options first, "Goodbye" last.
- After the reward is taken, the quest line in the tracker is gone or complete.

## Search queries for gameplay screenshots
- `path of exile lioneye's watch nessa bestel tarkleigh`
- `path of exile act 1 tarkleigh quest reward ground slam molten strike shield crush`
- `poewiki Tarkleigh`
- `path of exile enemy at the gate hillock reward screen`
- `path of exile lioneye's watch town npcs positions map`
