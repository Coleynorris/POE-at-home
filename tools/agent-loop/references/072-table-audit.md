# Reference: where each number in the game comes from (S04, table audit)

This item has no PoE 1 look to copy: it checks numbers. The "reference" is the game's own data tables (dumped
from the local PoE 1 install, see `tools/agent-loop/GAME_DATA.md`) and the rule in TODO.md that **the game data
beats the wiki**. Statuses: **verified** (table and row looked at), **unverified** (not in the tables).

## How the tables are read
- Dumped tables: `C:\Projects\poe-extract\out\tables\data\<table>.datc64.json` (one array of rows, `_row` = the
  row index) or `.csv` for a few older ones (`characters`, `defaultmonsterstats`, `experiencelevels`, `stats`,
  `passiveskills`, `ascendancy`, passive mastery tables). `lookup.py` reads both:
  `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`.
- Values of `defaultmonsterstats` come as strings in the CSV/JSON ("4.99"): compare as numbers.
- Tables not dumped (use `lookup.py --dump <table>` only if a group needs it, read-only): none are needed for the
  groups in the spec; `soundeffects`, `impactsounddata`, `footstepaudio`, `goldbasetypeprices`,
  `goldpricefromitemlevel`, `goldmodprices`, `music`, `npctalk`, `quest*` were dumped by earlier items.

## Where each group's numbers come from (rows checked while writing this spec)
| Group | Table and rows | Status |
|-------|----------------|--------|
| monster_level | `defaultmonsterstats` rows 0–12 (DisplayLevel 1–13): Damage, MonsterLife, Experience, Evasion, Accuracy, Armour. Level 1 row: damage 4.99, evasion 67, accuracy 14, life 22, XP 20, armour 16 | verified (r0 printed with `lookup.py defaultmonsterstats DisplayLevel==1`) |
| monster_kind | `monstervarieties` (Drowned `ZombieDrownedStrand1` r1219: life 108, damage 90, XP 90, attack 2400 ms; Hillock r1193; Sand Spitter r508), `monstertypes` r97 (spread 30) | verified (TODO.md B01, B07, C02, which quote these rows) |
| rarity | `mods` Ids `MonsterMagic1/2/5`, `MonsterRare1/2/5`, `MonsterUnique1/2/5` (r4120–4124): life ×2.48 / ×4.90 / ×7.98, XP ×3.5 / ×8.5 / ×5.5, damage ×1.30 / ×1.50 / ×1.70; `rarity` r1 (Magic: 1–2 mods) and r2 (Rare: 4–6 mods) | verified (TODO.md R1, 001 reference F3–F5b) |
| monster_mod | `mods` rows of the ten level-1 monster modifiers (001 reference F8): Fecund `maximum_life_+%` 40, weight 8000, etc. | verified |
| player_class | `characters` r0–6 (Marauder: life 38, mana 34, Str 32, Dex 14, Int 14, damage 2–8, 833 ms) | verified (TODO.md B03) |
| experience | `experiencelevels` rows 1–13 (525, 1 760, 3 781, 7 184, 12 186, 19 324, 29 377, 43 181, 61 693, 85 990, 117 506, 157 384, 207 736 for levels 2–14); `itemexperienceperlevel` (GemProgression1: 0, 70, 378, 1 932, 8 599, 34 646 for gem levels 1–6) | verified (TODO.md R1, `gem_levels.txt`) |
| flask | `flasks` r0–2, r15–17, r38; `componentcharges`. Small Life: 70 life, 3.0 s (`RecoveryTime` 30), 21 charges, 7 per use. Medium Life r1: 150, 3.5 s (35), 28, 8. Large Life 250 / 3.5 / 30 / 9. Small Mana 50 / 3.0 / 24 / 6. Medium Mana 70 / 3.5 / 30 / 7. Large Mana 90 / 4.0 / 35 / 8. Quicksilver 40 % movement speed, 6.0 s, 60 charges, 30 per use. `RecoveryTime` is in tenths of a second | verified (`lookup.py flasks --limit 2` printed r0, r1) |
| flask_charges | normal 1, magic 3.5, rare 6, unique 11 charges per kill: wiki W:Flask only | **unverified** in the tables (no table found in B08): an exception, not a pass |
| item_base | `baseitemtypes` (DropLevel, size, implicit mods, tags), `weapontypes` (Driftwood Club r173: 6–8 damage, 690 ms, critical 5 %, range 11), `armourtypes`, `shieldtypes`, `componentattributerequirements` | verified (TODO.md B03; `item_bases.txt` header names its source rows; the file already has a check against the tables from item 029) |
| item_mod | `mods` (`Domain` ITEM) | verified in the earlier items 047/048 |
| currency | `currencyitems` (Scroll of Wisdom r2: stack 40), `stackables` | verified (TODO.md C03) |
| gem | `skillgems` (percent of each attribute), `grantedeffectsperlevel` (e.g. Heavy Strike level 1: 7 mana, r13218), `grantedeffectstatsetsperlevel` (stat values) | verified for the rows quoted in TODO.md C04–F13; the **attribute requirement per gem level is not in the tables** (`gem_requirements.txt` says it is a project guess): an exception |
| quest | `quest` r0–8, `queststates` r0–72 (journal texts), `questrewards` (TODO.md R5) | verified |
| npc_talk | `npctalk` rows named in `npc_talk.txt` (Tarkleigh's menu r?, Nessa r?, Bestel r?; Dying Exile r174–176), `npctextaudio` texts | verified for the rows quoted in TODO.md C04, D02 |
| vendor | `goldpricefromitemlevel` r0–12, column `unknown_0` (the file `gold_prices.txt` notes the schema names no column) | **unverified** reading: the project's rule "a normal base costs the value of its DropLevel" is an exception; the table values themselves are checked |
| music_sfx | `music` r4–19 (`SoundFile`, `BankFile` `Music1.bank`), `soundeffects` r9, r10, r12, r13, r27, r30, `impactsounddata` r0 (`CritFlesh`), `footstepaudio` r0–2 | verified (specs 070, 071; `music.txt` and `sfx.txt` name their rows) |
| area | `worldareas` r5 (Twilight Strand `1_1_1`, level 1, no waypoint), r4 (Lioneye's Watch `1_1_town`, town, waypoint) | verified (TODO.md R4) |
| passive | `passiveskills` (CSV) | verified in D17; count of nodes, edges and stats of a seeded sample |

## What is NOT a table value (must be an exception, never a pass)
- Flask charges per rarity (W:Flask).
- Gold price rule (item level to price) and the gold column reading (`goldpricefromitemlevel.unknown_0`).
- Gem attribute requirement size per level (project guess in `gem_requirements.txt`).
- The pixel scale of 1 game unit = 8.7 px and the Drowned's present speed in px/s (TODO.md R1, UNVERIFIED).
- Hillock's "20 % faster" sword phase, the 1 s invulnerability, the boss-bar shape (user's play and screenshots).
- Projectile speeds (900 px/s Sand Spitter spit, UNVERIFIED), the effect volume curve of S03, music cross-fade 2 s.
- Test items, the testing kit, the `test_room` map.
Any other value that fails to match is a defect to fix, not an exception.

## What to look for in the results (there are no reference pictures)
- Every line of `table_audit.txt` has a table name and a row index, so a reviewer can run `lookup.py` for any line
  and see the same value.
- `exceptions` stays short and every reason names an earlier item; if it holds more than about 60 lines, reviewers
  should ask whether a table value is being skipped.
- The self-test line proves the audit fails when it should.
- `checked` is a count of individual values (not groups), so it should be in the thousands: quests (73 states),
  item bases (about 170 lines × 15 fields) and gem levels alone give more than 2 500.

## Search queries (only needed to settle an exception against the wiki, not to build the audit)
- `poewiki Flask charges gained on kill rarity` (W:Flask)
- `poewiki Monster experience rarity magic rare` (W:Experience)
- `poewiki Monster life by level` (W:Monster_level)
- `poewiki Gem level requirements attribute` (for the unverified attribute formula)

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
