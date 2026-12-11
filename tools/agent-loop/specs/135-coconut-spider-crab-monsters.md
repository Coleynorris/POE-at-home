---
id: 135-coconut-spider-crab-monsters
title: The Coconut Crab and the Spider Crab of The Coast fight with their own numbers
todo_item: M03 Coast crabs
completes_item: no
reference: 135-coconut-spider-crab-monsters.md
scenarios: coconut_spider_crab_stats, coconut_spider_crab_fight, table_audit
---

# Goal
A slice of M03. The Coconut Crab (T:monstervarieties r6588, type T:monstertypes r1572) and the Spider Crab (r6589,
type r1579) become real monsters, as spec 134 did for the Kelp and Shore Crabs: their own table numbers, their own
sprite sheets (spec 130, `resources/poe/coconutcrab/`, `resources/poe/spidercrab/`), their own walking speed, reach
and blow moment, a plain melee attack. They are shown in The Twilight Strand at The Coast's level (2): The Coast has
no map yet (Z02-MAP). The `Act1-CoastCrabs` packs stay M03's last slice.

Three open BACKLOG lines go with this slice:
- BACKLOG 130 (claude-code, fix): "The Coconut Crab death sheet is 4816 x 2104 px ... about 40 MB decoded ...
  Consider trimming the frames ... when the crab becomes a real Monster in M03." Decided: keep every second frame
  (Scope 4).
- BACKLOG 133 (claude-code, fix): "SavageCrab.BLOW_MARGIN duplicates CoastCrab.BLOW_MARGIN (25 px) and the setup in
  both constructors is nearly identical" (Scope 3).
- BACKLOG 134 (claude-code, fix): "Test-only reflection on ActorSprite's private SHEETS/sheet fields in
  Spec134KelpShoreCrabMonsters.shownSheet ... consider a shared ScenarioSupport helper" (Scope 5).

# Scope
1. **Data.** Two new `kind` lines in `resources/monster_stats.txt`, right after the `Shore Crab` line, keys `Coconut
   Crab` and `Spider Crab` (the game's own Names, so no shown-name field), with the values of reference F1/F2, in the
   column order of the Kelp Crab's line:
   - `Coconut Crab`: variety `CrabCoconutCoast`, life 90, damage 50, experience 50, attack 1500, movement 29, reach 8,
     type `CrabCoconutCoast`, spread 20, accuracy 100, armour 50, evasion 0;
   - `Spider Crab`: `CrabSpiderCoast`, 83, 75, 50, 1500, 26, 11, `CrabSpiderCoast`, 20, 100, 50, 0.
   A comment above them names the rows (r6588, r6589; r1572, r1579). Every existing line stays as it is.
   Two `monster` lines in `resources/monster_mods.txt`, after the `Shore Crab` line, each with the row's TagsKeys of
   reference F3 in the file's comma form and a comment naming the row. The Spider Crab's tags differ from the Kelp
   Crab's (`extra_small_height`, `slow_movement`): copy them from F3, not from the Kelp line.
   In `resources/test/table_snapshot.txt`, after the `Shore Crab` lines: 14 `monster_kind` lines per new kind, the
   same fields and form as the Kelp Crab's (lines 149-162), values and rows from F1-F3.
2. **Two more crabs in `CoastCrab.Crab`**: `COCONUT("Coconut Crab", "poe/coconutcrab/coconutcrab_", 500, 1000)` and
   `SPIDER("Spider Crab", "poe/spidercrab/spidercrab_", 466, 1000)` (contact and clip ms of reference F4), each with a
   comment naming its rows and its `rig.amd`, as KELP and SHORE have. The class comment no longer says the Coconut and
   Spider Crabs come later. Nothing else of `CoastCrab` changes for them: numbers, speed, reach, evasion, name plate
   all come from the kind line as for the Kelp Crab.
3. **One setup for every crab** (BACKLOG 133): a protected method in `Monster` (name chosen by the implementer) that
   takes a `MonsterStats` and a blow moment and sets what both crab constructors set today: the walking speed
   (`Player.BASE_SPEED × movementSpeed / Player.BASE_SPEED_UNITS`), `attackReach` (`attackDistance ×
   Player.PIXELS_PER_UNIT`), `hitReach` (`attackReach + 25`) and `hitMoment`. The 25 px is one constant in `Monster`;
   `CoastCrab` and `SavageCrab` call the method and no longer declare `BLOW_MARGIN`. No number of the Kelp, Shore or
   Savage Crabs changes (AC4 logs them).
4. **The Coconut Crab's death sheet** (BACKLOG 130): run `python -X utf8 C:/Projects/poe-extract/scripts/trim_sheet.py
   resources/poe/coconutcrab/coconutcrab_death --keep-every 2` once (it replaces the PNG and `.properties`: keeps
   frames 0, 2, ..., 12, each shown twice as long, crops to the kept frames' box). Expected (reference "Worked out"):
   7 frames, `updatesPerFrame=12`, frame at most 344 × 263, the death still 84 updates long. No other sheet changes.
5. **`shownSheet` without reflection** (BACKLOG 134): `ActorSprite` keeps the sheet path it was made from and gives
   it with a public getter; `ScenarioSupport.shownSheet(Creature)` returns the shown state's sprite's path (no tint
   suffix). `Spec133SavageCrabMonster` and `Spec134KelpShoreCrabMonsters` use it; the old reflective method is removed
   (no `getDeclaredField` left in either file).
6. **Scenarios** in `test/scenarios/Spec135CoconutSpiderCrabMonsters.java`, registered in `ScenarioRegistry` as the
   others.

# Out of scope
- Crab packs in an instance (`Act1-CoastCrabs`, T:monsterpacks r2): M03's last slice. `AreaInstance` and `AreaPacks`
  are not changed.
- Row r6590 `CrabCoconutEmerge` (the Coconut Crab that comes out of the sand) and the `double_hit_01`, `slam_01`,
  `emerge_*` clips: not in `Act1-CoastCrabs` (reference F7).
- The crabs' body size (ObjectSize 3): `BODY_RADIUS` and spacing stay the Drowned's.
- `MeleeAtAnimationSpeed` (granted effect, reference F2): not used, as in spec 134.
- The other sheets' looks and the BACKLOG lines about dark shells and a lighter light (129, 130 claude-look): art.
- BACKLOG 134 claude-code "Run tools/export_table_snapshot.py once to confirm ..." and BACKLOG 131's `gem;ARCANE_SURGE`
  mismatch: not taken (regenerating the whole snapshot may move lines this slice doesn't own). The snapshot gets the
  28 new lines only.
- Comparing the crabs' look, walking speed or attack with the real game: **no reference found** (reference F6).

# Acceptance criteria
- **AC1** Data: `coconut_spider_crab_stats` logs the two parsed kinds (key, variety, life, damage, experience, attack,
  movement, reach, type, spread, accuracy, armour, evasion, shown name), equal to Scope 1's numbers with shown names
  "Coconut Crab" / "Spider Crab"; the tags `MonsterModifiers.tagsOf` returns for each (the 12 of reference F3, the
  Spider Crab's with `extra_small_height` and `slow_movement`); and the `Kelp Crab` and `Shore Crab` kinds unchanged
  (85 / 60 / 50 / 1500 / 29 / 8 and 78 / 65 / 50 / 1500 / 29 / 7). In `table_audit`'s run, the
  `table_audit.txt` it writes holds an ok line for each of the 28 new snapshot lines (14 per kind), its `notes.txt`
  has no `not ok:` line naming `Coconut Crab` or `Spider Crab`, and any other `not ok:` line is the old
  `gem;ARCANE_SURGE` one (BACKLOG 131).
- **AC2** Level 2 numbers, before modifiers (`MonsterStats` of each kind, level 2), logged per crab and rarity (normal
  / magic / rare): maximum life Coconut **23 / 58 / 115**, Spider **22 / 54 / 106**; experience both **10 / 35 / 85**;
  attack time both **90 / 75 / 68 updates**; accuracy **15**; armour **11.5**; evasion **0** (reference "Worked out").
- **AC3** Hits at level 2: `notes.txt` logs per crab the base hit and the normal range (2 decimals): Coconut **2.78**,
  **2.22-3.34**; Spider **4.17**, **3.34-5.00** (each ±0.02). Then 200 hits rolled by a normal level 2 crab of each
  kind (`rollHit()`, physical part): Coconut smallest **at least 2.1**, largest **at most 3.4**, mean **2.67 to
  2.89**; Spider smallest **at least 3.2**, largest **at most 5.1**, mean **4.00 to 4.34** (all logged).
- **AC4** The crab objects: for a normal level 2 crab of each of the seven crab kinds `notes.txt` logs `getName()`,
  the walk sheet's name, the speed in px per update, `attackReach`, `hitReach` and `hitMoment` (speed and reach ±0.01 /
  ±0.1, moment ±0.001):
  Coconut **"Coconut Crab"**, `poe/coconutcrab/coconutcrab_walk`, **5.49**, **69.6**, **94.6**, **0.500**;
  Spider **"Spider Crab"**, `poe/spidercrab/spidercrab_walk`, **4.92**, **95.7**, **120.7**, **0.466**;
  and unchanged by Scope 3: Kelp 5.49 / 69.6 / 94.6 / 0.600; Shore 5.49 / 60.9 / 85.9 / 0.433; Savage small
  4.73 / 69.6 / 94.6 / 0.366, medium 6.43 / 95.7 / 120.7 / 0.366, large 8.89 / 130.5 / 155.5 / 0.366.
  For the Coconut and Spider Crabs also evasion **0** and armour **11.5**.
- **AC5** Walking: in `coconut_spider_crab_fight`, each crab in turn (alone, normal, level 2) starts 450 to 500 px from
  the Marauder on open sand with a clear line to him (`PathFinder.isClear` logged true) and comes for him. `notes.txt`
  logs, over 20 updates from its 3rd update in the WALK state, the distance walked per update (Coconut **4.9 to 6.1**
  px, Spider **4.4 to 5.4** px each), and the sheet shown in those updates (its own crab's walk sheet, read with
  `ScenarioSupport.shownSheet`). `coconut_spider_crab_walk.png` shows the Spider Crab walking toward the Marauder.
- **AC6** Attacking: the same crab then swings three times. `notes.txt` logs per swing the distance at its start (at
  most its `attackReach`), the updates from its start to its blow (Coconut **30 to 36**, Spider **28 to 34**), the
  updates between two swing starts (**85 to 97**), the sheet shown (its own crab's attack sheet), and the blow's rolled
  hit (within its crab's range of AC3, rounded to a tenth). The Marauder's life is refilled each update (logged) so he
  never dies. `coconut_spider_crab_attack.png` shows the Coconut Crab mid-swing next to the Marauder, the mouse on it
  and its plate reading **"Coconut Crab"** at the top of the screen.
- **AC7** Death and the trimmed sheet: `coconut_spider_crab_stats` logs `coconutcrab_death.properties` (frameCount
  **7**, updatesPerFrame **12**, looping false, frame width at most **344** and height at most **263**), the PNG's
  width and height (width = 7 × frameWidth, height = 8 × frameHeight) and its decoded size width × height × 4 bytes:
  **at most 20.3 MB** (was 40.5 MB). In `coconut_spider_crab_fight` the scenario kills each crab with hits of the
  player's damage path; `notes.txt` logs per crab the state DEATH, the death sheet shown (its own crab's), the updates
  from death to the sheet's end (**84** each, ±1), the frame shown 30 updates after that (its last frame: Coconut
  **6**, Spider **13**) and the experience the level 1 Marauder gained: **10** each. `coconut_spider_crab_dead.png`
  shows the dead Coconut Crab on its last death frame, still drawn.
- **AC8** Speed: 8 crabs (4 Coconut, 4 Spider, normal, level 2) chasing and swinging at the Marauder for 300 updates:
  `notes.txt` logs the average frame time (**under 16.7 ms**) and the slowest frame (**at most 50 ms**). A reviewer
  checks in the code that `CoastCrab` and `SavageCrab` declare no `BLOW_MARGIN` and that neither `Spec133...` nor
  `Spec134...` holds `getDeclaredField`.

# Capture scenarios (add them in `test/scenarios/Spec135CoconutSpiderCrabMonsters.java` and register them in `ScenarioRegistry`)
- `coconut_spider_crab_stats` (new): wait for The Twilight Strand (for the game's resources). Log the data, level 2,
  hit and object numbers from `MonsterStats`, `MonsterModifiers.tagsOf` and crabs built at level 2 (one per kind of
  AC4, not placed), and the Coconut Crab's death sheet numbers (AC7, read from the `.properties` and the PNG). Stop.
- `coconut_spider_crab_fight` (new): wait for The Twilight Strand. The Marauder stands still with his life refilled
  each update. For each crab in turn (Coconut, then Spider): place a normal level 2 crab 450 to 500 px from him on
  open sand with a clear line, let it walk in and swing three times, log the walking and attacking numbers, shoot
  `coconut_spider_crab_walk.png` during the Spider Crab's walk and `coconut_spider_crab_attack.png` during the Coconut
  Crab's second swing (mouse on it), then kill it and log its death (shoot `coconut_spider_crab_dead.png` for the
  Coconut Crab). Then place 8 crabs on open sand 150 to 450 px from him and log the frame times. Stop.
- `table_audit` (existing, spec 072): replayed as it is; its notes show the new kind lines compared.

# Allowed differences
- The crabs stand on The Twilight Strand's map at The Coast's level 2 (The Coast has no map yet; the HUD says
  "Monster level: 1").
- The attack sheet lasts 66 updates (11 frames × 6) while the clip is 1000 ms; the blow comes at the clip's contact
  share of the sheet (0.500 / 0.466), and two swings start the table's 1500 ms (90 updates) apart.
- The walking speed follows the project's rule (MovementSpeed / 37 of the player's 7 px per update, **unverified**
  scale): the Spider Crab (26) walks slower than the Coconut Crab (29), both slower than the Marauder.
- The walk sheet's legs may slide on the ground: its frame rate is the sheet's, not tied to the speed.
- The Coconut Crab's death shows 7 frames of 200 ms instead of 14 of 100 ms (Scope 4); its last pose is the clip's
  frame 12, not 13.
- The crabs keep the Drowned's body radius and spacing (a crowd may stack); no lighting, normal or specular maps
  (spec 130): the Coconut Crab's shell is very dark blue, the dead Spider Crab thin and faint.
- The 8 crabs of the speed check may stand on one band of sand, not in a ring (the Strand's open sand is narrow).
