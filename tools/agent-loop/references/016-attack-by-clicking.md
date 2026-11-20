# Reference: attacking by clicking (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. The game data wins over
the wiki. Tables are in `C:\Projects\poe-extract\out\tables\data` (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | An unarmed Marauder's reach is 8 game units, hits for 2–8 every 833 ms | verified | `characters` r0 (`Id` Metadata/Characters/Str/Str): `MaxAttackDistance` 8, `MinDamage` 2, `MaxDamage` 8, `WeaponSpeed` 833 |
| F2 | Driftwood Club: reach (`RangeMax`) 11 units, 6–8 damage, 690 ms | verified | `weapontypes` r173 (`BaseItemTypesKey` Metadata/Items/Weapons/OneHandWeapons/OneHandMaces/OneHandMace1); `baseitemtypes` r561 |
| F3 | The Drowned's own reach is 8 units, movement speed 8 | verified | `monstervarieties` r1207 `ZombieDrowned1`: `MaximumAttackDistance` 8, `MovementSpeed` 8 |
| F4 | One unit is about 8.7 px in this project (the Drowned's 8 units = the 70 px reach already in `Monster`); the real unit-to-screen scale is not in the tables | **unverified** scale (TODO rule R1). Results: 8 × 8.7 = 69.6 px; 11 × 8.7 = 95.7 px |
| F5 | Left click on a monster: the character walks into the skill's reach and uses the skill bound to the left button, then keeps attacking while the button is held, even if the cursor leaves the monster. Releasing stops after the current use. Left click on the ground just moves | from play; wiki mentions it only in passing (https://www.poewiki.net/wiki/Controls) — **unverified in writing** |
| F6 | "Move only" and "stand still" keys: holding Shift ("Stand Still" in the default key bindings, `Shift`) makes a click use the skill toward the cursor without moving; this is how players attack without walking to a monster | from play, **unverified in writing** (poewiki Controls page lists the default key set; check it) |
| F7 | Ranged skills fire from where the character stands as soon as the target is in line of sight, without walking up | from play, **unverified** (and out of scope here) |
| F8 | Clicking an item label walks to it and picks it up; clicking a window never moves the character (already implemented) | verified in this project |

## What to look for in reference pictures / videos
- A click on a monster far away: the character turns and runs straight toward it and does not
  stop before the weapon can reach (the distance when the first swing starts, in body lengths:
  a club swing starts about one character length from the monster).
- Holding the button with the cursor off the monster: the character keeps swinging at the same
  monster and does not walk toward the cursor.
- Holding Shift: the character swings in place toward the cursor at any distance and never walks.
- Whether the first swing starts on arrival or a moment later (here: when in reach, as soon as the
  swing is ready).

## Search queries for gameplay screenshots / videos
- `path of exile left click attack monster walk into range`
- `path of exile stand still shift attack`
- `path of exile act 1 marauder heavy strike twilight strand` (YouTube; watch the first fight with
  the Drowned)
- `poewiki Controls default key bindings`
- `path of exile attack in place shift key`

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
