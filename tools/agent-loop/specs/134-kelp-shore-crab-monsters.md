---
id: 134-kelp-shore-crab-monsters
title: The Kelp Crab and the Shore Crab of The Coast fight with their own numbers
todo_item: M03 Coast crabs
completes_item: no
reference: 134-kelp-shore-crab-monsters.md
scenarios: kelp_shore_crab_stats, kelp_shore_crab_fight
---

# Goal
A slice of M03. The Kelp Crab (T:monstervarieties r6586, type T:monstertypes r1575) and the Shore Crab (r6587, type
r1577) become real monsters: their own table numbers, their own sprite sheets (spec 129, `resources/poe/kelpcrab/`,
`resources/poe/shorecrab/`), their own walking speed, reach and blow moment, a plain melee attack. They are shown in
The Twilight Strand at The Coast's level (2): The Coast has no map yet (Z02-MAP). The Savage Crab (spec 133, blocked),
the Coconut and Spider Crabs as monsters and the `Act1-CoastCrabs` packs are later slices of M03, not this one.

# Scope
1. **Data.** Two new `kind` lines in `resources/monster_stats.txt` (after the Sand Spitter's), keys `Kelp Crab` and
   `Shore Crab` (the game's own Names, so no shown-name field), with the values of reference F1/F2:
   - `Kelp Crab`: variety `CrabKelpCoast`, life 85, damage 60, experience 50, attack 1500, movement 29, reach 8, type
     `CrabKelpCoast`, spread 20, accuracy 100, armour 50, evasion 0;
   - `Shore Crab`: `CrabNimbleCoast`, 78, 65, 50, 1500, 29, 7, `CrabNimbleCoast`, 20, 100, 50, 0.
   A comment above them names the rows (r6586, r6587; r1575, r1577). Every existing line stays as it is.
2. **Tags.** Two `monster` lines in `resources/monster_mods.txt` (after the Sand Spitter's), `Kelp Crab` and `Shore
   Crab`, each with the row's TagsKeys of reference F3 in the file's comma form, and a comment naming the row, as the
   Drowned's and the Sand Spitter's lines are. So a magic or rare crab rolls its modifiers with its own tags
   (`MonsterModifiers.tagsOf`), e.g. never "Blurred" (`not_dex`).
3. **A `CoastCrab` monster** (`src/Exile/actors/CoastCrab.java`, a `Monster` subclass as `SandSpitter` is), built with
   a crab (an enum or constant with two values now, KELP and SHORE, so the Coconut and Spider Crabs can be added later)
   and the area's level:
   - its numbers from its kind line (`useStats`), so its rarity bonuses (`becomeRarity`) use the same kind;
   - its sheets `poe/kelpcrab/kelpcrab_<idle|walk|attack|flinch|death>` or `poe/shorecrab/shorecrab_<...>`;
   - its walking speed `Player.BASE_SPEED × MovementSpeed / Player.BASE_SPEED_UNITS` (the rule of
     `Creature.WALK_SPEED`), set in its constructor (before any rarity, so a magic crab's +movement applies on top);
   - `attackReach = MaximumAttackDistance × Player.PIXELS_PER_UNIT`, `hitReach = attackReach + 25` (the Drowned's
     70 / 95);
   - `hitMoment` = the attack clip's `contact` over its length: Kelp **0.600**, Shore **0.433** (reference F4);
   - its evasion `MonsterStats.evasion()` (as `SandSpitter`: 0 for both), its armour already from `useStats`;
   - `getTypeName()` and the name plate: "Kelp Crab" / "Shore Crab".
   Everything else (notice range, chasing, rest between swings, stun, ailments, death, drops, body radius, spacing)
   is the `Monster`'s.
4. If `TableAudit` / `TableSnapshotExport` check every `kind` line against the tables, the two new lines are checked
   too (no new failure in their output beyond the old `gem;ARCANE_SURGE` line of BACKLOG 131).
5. **Scenarios** in `test/scenarios/Spec134KelpShoreCrabMonsters.java`, registered in `ScenarioRegistry` as the others.

# Out of scope
- The Savage Crab as a monster (spec 133), the Coconut Crab (r6588) and the Spider Crab (r6589) as monsters: other
  slices of M03. The Coconut Crab's oversized death sheet (BACKLOG 130, first line) goes with its slice.
- Crab packs in an instance (`Act1-CoastCrabs`, T:monsterpacks r2): M03's last slice. `AreaInstance` and `AreaPacks`
  are not changed: a Coast instance still holds Drowned packs only.
- The crabs' body size (ObjectSize 3): `BODY_RADIUS` and `spacing` stay the Drowned's.
- `MeleeAtAnimationSpeed` (their granted effect, reference F2): what it changes is not known; not used. The swing
  plays its sheet at the normal rate and the rest between swings is the table's AttackSpeed.
- The sheets themselves, and the open BACKLOG 129 lines about them: a brighter Shore Crab render ("Optional: the
  Shore Crab sheets are dark", "a slightly lighter Shore Crab render") is art (M02, done), not this slice. The
  BACKLOG 129 line about the hard-coded `C:/Projects/poe-extract` path is already answered by `CrabSpriteCaptures`'
  `exile.poeExtract` property.
- Comparing the crabs' look, walking speed or attack with the real game: **no reference found** (reference F6).

# Acceptance criteria
- **AC1** Data: `kelp_shore_crab_stats` logs the two parsed kinds (key, variety, life, damage, experience, attack,
  movement, reach, type, spread, accuracy, armour, evasion, shown name), equal to Scope 1's numbers with shown names
  "Kelp Crab" / "Shore Crab"; the tags `MonsterModifiers.tagsOf` returns for each (the 12 of reference F3); and the
  `Drowned` and `Sand Spitter` kinds unchanged (`ZombieDrownedStrand1` 108 / 90 / 90 / 2400 and `SandSpitter12`
  70 / 120 / 65 / 990). A reviewer checks the new lines in `monster_stats.txt` and `monster_mods.txt` too.
- **AC2** Level 2 numbers, before modifiers (`MonsterStats` of each kind, level 2), logged per crab and rarity (normal
  / magic / rare): maximum life Kelp **22 / 55 / 108**, Shore **20 / 50 / 99**; experience both **10 / 35 / 85**;
  attack time both **90 / 75 / 68 updates**; accuracy **15**; armour **11.5**; evasion **0** (reference "Worked out").
- **AC3** Hits at level 2: `notes.txt` logs per crab the base hit and the normal range (2 decimals): Kelp **3.34**,
  **2.67-4.00**; Shore **3.61**, **2.89-4.34** (each ±0.02). Then 200 hits rolled by a normal level 2 crab of each kind
  (`rollHit()`, physical part): Kelp smallest **at least 2.6**, largest **at most 4.1**, mean **3.20 to 3.47**; Shore
  smallest **at least 2.8**, largest **at most 4.4**, mean **3.47 to 3.76** (all logged).
- **AC4** The crab objects: for a normal level 2 crab of each kind `notes.txt` logs `getName()` (**"Kelp Crab"**,
  **"Shore Crab"**), the kind key, the walk sheet's name (its own crab's), the speed in px per update **5.49** for
  both (±0.01), `attackReach` Kelp **69.6**, Shore **60.9** and `hitReach` **94.6**, **85.9** (±0.1), `hitMoment`
  **0.600** and **0.433** (±0.001), evasion **0** and armour **11.5**.
- **AC5** Walking: in `kelp_shore_crab_fight`, each crab in turn (alone, normal, level 2) starts 450 to 500 px from
  the Marauder on open sand with a clear line to him (`PathFinder.isClear` logged true) and comes for him. `notes.txt`
  logs, over 20 updates from its 3rd update in the WALK state, the distance walked per update (**4.9 to 6.1** px each,
  both crabs), and the sheet shown in those updates (its own crab's walk sheet). `kelp_shore_crab_walk.png` shows the
  Shore Crab walking toward the Marauder.
- **AC6** Attacking: the same crab then swings three times. `notes.txt` logs per swing the distance at its start (at
  most its `attackReach`), the updates from its start to its blow (Kelp **36 to 44**, Shore **25 to 33**: reference
  "Worked out"), the updates between two swing starts (**85 to 97**), the sheet shown (its own crab's attack sheet),
  and the blow's rolled hit (within its range of the hit criterion above, rounded to a tenth). The Marauder's life is
  refilled each update (logged) so he never dies. `kelp_shore_crab_attack.png` shows the Kelp Crab mid-swing next to
  the Marauder, the mouse on it and its plate reading **"Kelp Crab"** at the top of the screen.
- **AC7** Death: the scenario then kills each crab with hits of the player's damage path. `notes.txt` logs per crab:
  the state DEATH, the death sheet shown (its own crab's), the frame shown 30 updates after the death sheet's end (its
  last frame: Kelp **13**, Shore **12**), and the experience the level 1 Marauder gained: **10** each (no penalty: the
  levels differ by 1). `kelp_shore_crab_dead.png` shows the dead Shore Crab on its last death frame, still drawn.
- **AC8** Speed: 8 crabs (4 of each, normal, level 2) chasing and swinging at the Marauder for 300 updates:
  `notes.txt` logs the average frame time (**under 16.7 ms**) and the slowest frame (**at most 50 ms**).

# Capture scenarios (add them in `test/scenarios/Spec134KelpShoreCrabMonsters.java` and register them in `ScenarioRegistry`)
- `kelp_shore_crab_stats` (new): wait for The Twilight Strand (for the game's resources). Log the data, level 2,
  hit and object numbers from `MonsterStats`, `MonsterModifiers.tagsOf` and crabs built at level 2 (one per kind, not
  placed). Stop.
- `kelp_shore_crab_fight` (new): wait for The Twilight Strand. The Marauder stands still with his life refilled each
  update. For each crab in turn (Kelp, then Shore): place a normal level 2 crab 450 to 500 px from him on open sand
  with a clear line, let it walk in and swing three times, log the walking and attacking numbers, shoot
  `kelp_shore_crab_walk.png` during the Shore Crab's walk and `kelp_shore_crab_attack.png` during the Kelp Crab's
  second swing (mouse on it), then kill it and log its death (shoot `kelp_shore_crab_dead.png` for the Shore Crab).
  Then place 8 crabs on open sand 150 to 450 px from him and log the frame times. Stop.

# Allowed differences
- The crabs stand on The Twilight Strand's map at The Coast's level 2 (The Coast has no map yet).
- The attack sheet lasts 66 updates (11 frames × 6: 1.1 s) while the clip is 1000 ms; the blow comes at the clip's
  contact share of the sheet (0.600 / 0.433), and two swings start the table's 1500 ms (90 updates) apart.
- The walking speed follows the project's rule (MovementSpeed / 37 of the player's 7 px per update, **unverified**
  scale): both crabs (29) walk slower than the Marauder (37).
- The walk sheet's legs may slide on the ground: its frame rate is the sheet's, not tied to the speed.
- The crabs keep the Drowned's body radius and spacing; no lighting, normal or specular maps (spec 129); the Shore
  Crab is dark (its own texture, reference 129 F10).
- The 8 crabs of the speed check may stand on one band of sand, not in a ring (the Strand's open sand is narrow).
