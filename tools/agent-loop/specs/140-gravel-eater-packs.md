---
id: 140-gravel-eater-packs
title: The Coast gets its Gravel Eater packs, hidden in the sand until the player comes near
todo_item: M04 Coast Drowned and Gravel Eaters
completes_item: yes
reference: 140-gravel-eater-packs.md
scenarios: gravel_eater_packs, monster_packs, gravel_eater_wake
---

# Goal
M04's fourth and last slice. Spec 131 made the Coast's Drowned, spec 137 the Gravel Eater's sheets, and spec 139 the
Gravel Eater as a monster that lies hidden, rises when the player comes near and spits from 435 px. But no instance
makes Gravel Eaters yet: a Coast instance holds Drowned and crab packs only. The game's pack `Act1-SandspitterEmerge`
(T:monsterpacks r4, The Coast `1_1_2` only, 3 to 4 monsters, weight `unknown_2` [100]) holds one kind, the Gravel
Eater (T:monsterpackentries r5000, weight 100; reference F1, F2). This slice adds it to The Coast's pack kinds beside the crabs
(r2, [100]) and the Drowned (r3, [100] for the Coast), so about a third of the Coast's packs are Gravel Eaters. Each one is
placed **hidden** (`AreaInstance.addHiddenMonsterNow`, spec 139) and wakes on its own when the player comes within
435 px. The Coast has no map yet (Z02-MAP), so the scenario builds the instances on The Twilight Strand's map, as
specs 131 and 136 did.

Open BACKLOG lines taken in this slice:
- BACKLOG 337 and 430 (claude-code / claude-data, differs): "A Coast instance holds Drowned packs only (no crabs, Gravel
  Eaters or cannibals)" / "Coast and Tidal Island instances hold only Drowned and crab packs: no Gravel Eater, water
  elemental or cannibal packs yet". The Gravel Eater part is fixed here (Scope 1-3); cannibals (M06) and water
  elementals (M08) stay for their items.
- BACKLOG 459 (claude-code, fix): "Spec139GravelEaterMonster.java: the 'hidden on the update before' value in the
  wake note comes from a flag that is only ever set true ... Compute it from the previous update's
  instance.getHiddenMonsters().contains(eater)." (Scope 5.)

# Scope
1. **The pack kind.** `AreaPacks` gets the pack `Act1-SandspitterEmerge`: weight **100**, MinCount **3**, MaxCount
   **4**, one entry `Gravel Eater` (`GravelEater.KIND`) of weight 100, no extra monster; a comment names T:monsterpacks
   r4 and T:monsterpackentries r5000. The `1_1_2` list becomes, in this order: `Act1-CoastCrabs` (100),
   `Act1-ZombieDrowned` (100), `Act1-SandspitterEmerge` (100), so the first two keep their places. `1_1_2a` (the
   Tidal Island: r4 does not list it), `1_1_1` and every other area stay exactly as they are. Update the class's
   comment that says Gravel Eaters are not made yet.
2. **Hidden when built.** When `AreaInstance` places a pack member that is a `GravelEater`, it goes into the instance
   hidden (`addHiddenMonsterNow`), not into `getMonsters()`; every other member is placed as today. That choice is
   made in one place (`spawnMember` or the step it calls). The member still counts in its pack (`MonsterPack.members()`,
   `plannedSize()`), still takes part in the spacing of `freeSpotNear`, and gets its rarity, modifiers, ambient light
   and facing as any member. Pack spots, sizes, draws and rarities are rolled exactly as today; only the pick among
   three pack kinds (one `nextInt(300)` per spot in `1_1_2`, instead of `nextInt(200)`) changes the Coast's draws.
3. **Nothing else sees them.** No other change is needed for a hidden member: it is woken by the existing
   `ZoneScene` / `AreaInstance.wakeHiddenMonsters` (spec 139), one by one, at 435 px. `isNearBoss`,
   `countLivingMonsters` and the minimap keep reading `getMonsters()` only.
4. **Unit tests** in `UnitTests`: the `coastPackKinds` test now expects **three** pack kinds for `1_1_2` (the third
   checked as Scope 1: id, weight 100, 3-4, one entry `Gravel Eater`, no extra) and still **two** for `1_1_2a`;
   `PackMonsters.make("Gravel Eater", ...)` builds a `GravelEater`. The `strandPacks` test and its literals are not
   changed and still pass.
5. **Spec 139's wake note** (BACKLOG 459): in `Spec139GravelEaterMonster.java`, the "hidden on the update before"
   value of the AC5 wake line is the value of `instance.getHiddenMonsters().contains(eater)` read on the previous
   update (kept from that update), not a flag that is only ever set to true. Nothing else in that file changes.
6. **Scenario** `gravel_eater_packs` in `test/scenarios/Spec140GravelEaterPacks.java`, registered in
   `ScenarioRegistry` as the others. It reuses `ScenarioSupport`'s, `Spec136CoastCrabPacks`' and
   `Spec139GravelEaterMonster`'s helpers by calling them (make them package-visible if needed) instead of copying
   their code (BACKLOG 441's advice).
7. Before changing code, play `monster_packs` on the base commit and keep the folder:
   `powershell -NoProfile -File tools/agent-loop/smoke.ps1 -Scenarios "monster_packs" -OutDir <run>/baseline`, then
   after the change the same with `-OutDir <run>/after -Baseline <run>/baseline`. Keep both outputs in the attempt's
   folder.

# Out of scope
- The Coast's map (Z02-MAP) and travelling there; how many packs an area gets (`PACK_COUNT` stays 22).
- The Coast's other packs: cannibals (`Act1-Cannibal`, M06), the placed packs r637 `1_1_2-cannibalfire` and r638
  `1_1_2-bosspack` (weight 0: fixed spots, B10), water elementals (M08, Tidal Island).
- Waking a whole pack when one member wakes (BACKLOG 464): each member wakes on its own distance, as in spec 139.
- The pack's `Grounds` (none for r4), `PackFormation` (null), `unknown_3` and its other unread fields.
- Anything of the Gravel Eater itself: numbers, sheets, wake distance, rise, spit (spec 139); the stray pixels and
  pop-in of its emerge sheet, a mark on the hidden spot, the sand burst on rising (BACKLOG 439, 452, 470, 471).
- The crab packs' extra placed only when every member found room (BACKLOG 421), the crabs' body radius (396, 400).
- Comparing a Gravel Eater pack's make-up, spacing or rising with the real game: **no reference found** (reference
  "Frames").

# Acceptance criteria
- **AC1** Pack kinds: `gravel_eater_packs` logs `AreaPacks.of(..)` for `1_1_2`, `1_1_2a` and `1_1_1` (each pack kind's
  id, weight, min, max, entries with weights, extra). `1_1_2`: **3** kinds, in order `Act1-CoastCrabs` 100 2-4 (its six
  crab entries and the large Savage Crab extra 80 % × 1, as spec 136), `Act1-ZombieDrowned` 100 3-4 `Drowned of the
  Coast`, `Act1-SandspitterEmerge` **100 3-4**, one entry **`Gravel Eater` 100**, extra **none**. `1_1_2a`: **2** kinds
  (crabs 100, Drowned **50**), no `Act1-SandspitterEmerge`. `1_1_1`: `Act1-SandspitterStrand` 50 and
  `Act1-ZombieDrownedStrand` 100, as today. The unit tests of Scope 4 pass (the run's output in the attempt's folder).
- **AC2** Coast shares: the scenario builds **10** instances of `1_1_2`, level 2, on The Twilight Strand's map (seeds
  logged) and logs each pack (id, kind, planned size, extra, placed size, each member's kind key, class, rarity, level
  and whether it is hidden). Over the 10, logged as counts and shares of all packs: `Act1-SandspitterEmerge`,
  `Act1-CoastCrabs` and `Act1-ZombieDrowned` **each 22 % to 45 %** (expected 33.3 % each), other ids **0**. Every
  member of a Gravel Eater pack has kind key `Gravel Eater` and class `GravelEater` and no member of another pack does
  (mismatches **0**); no `Sand Spitter` kind key anywhere (**0**); every member's level **2** (others **0**).
- **AC3** Gravel Eater pack sizes and rarity: over AC2's Gravel Eater packs, planned size **3 to 4** for normal and
  magic packs and **4 to 5** for rare-led ones (outside: **0**), extra **0** for all, and placed size = planned size
  for at least **85 %** of them (share logged). Rarity mismatches **0** for: every member of a magic pack MAGIC; in a
  rare-led pack the first member RARE and the others NORMAL; every member of a normal pack NORMAL (counts of magic and
  rare-led Gravel Eater packs logged). Maximum life read from members: normal **18**, magic **45**, rare **89** (one of
  each logged, before any hit).
- **AC4** Hidden when built: for each of AC2's instances `notes.txt` logs the number of Gravel Eater members placed,
  `getHiddenMonsters().size()` (equal: mismatches **0**), and over all 10: Gravel Eater members that are not in
  `getHiddenMonsters()` **0**, Gravel Eater members in `getMonsters()` **0**, other members (crabs, Drowned) not in
  `getMonsters()` **0** or in `getHiddenMonsters()` **0**, hidden members whose state is not IDLE **0**.
- **AC5** Other areas unchanged: the scenario also builds **5** instances of `1_1_2a` (level 3) and **5** of `1_1_1`
  (level 1) on the Strand's map and logs, over each set: Gravel Eater members **0**, hidden monsters **0**,
  `Act1-SandspitterEmerge` packs **0**. The old scenario `monster_packs`, played on this build, logs the same `pack ...`
  and `packs: ...` lines as on the base commit's build (Scope 7: both `notes.txt` are in the attempt's folder and the
  reviewer compares those lines; the `-Baseline` run exits 0 with no `DIFF` line on them). `gravel_eater_wake` (spec 139) on this build still logs its AC5 wake line with "hidden on
  the update before true", and `Spec139GravelEaterMonster.java` computes that value as Scope 5 says (a reviewer reads
  the diff: the only change in that file).
- **AC6** A pack lying hidden: from one built `1_1_2` instance the scenario takes a **normal** Gravel Eater pack with
  at least **3** members placed (further seeds tried until one is found; seed and pack logged) and adds its members
  to the shown Strand instance with `addHiddenMonsterNow` at their own spots. The Marauder stands on open sand
  **650 px** from the pack's centre with a clear line to it (`PathFinder.isClear`, logged true). For **60** updates
  `notes.txt` logs: hidden count = the members' count, none in `getMonsters()`, `ZoneScene.monsterAt` at each member's
  feet **null**, each member's distance to the Marauder (all **over 435**). `gravel_eater_pack_hidden.png` is shot then
  with the mouse on the centre: plain sand at the members' spots (none of them drawn), no plate at the top.
- **AC7** The pack rises: the Marauder walks straight at the centre, with a move order to the point **300 px** from it.
  `notes.txt` logs, for each member, the update it woke and its distance to the Marauder then (**425 to 435 px**), and
  that it was in `getHiddenMonsters()` on the update before (read on that update); the updates between the first and the
  last wake (**at most 30**); the hidden count when the walk ends (**0**). `gravel_eater_pack_rising.png` is shot
  **24 updates after the last wake**: every member is in state **SPECIAL** with sheet `graveleater_emerge`, its frame
  logged (**3 to 9**), and the picture shows that many bodies coming up out of the sand within 100 px of the centre. No
  member fires a shot before its own rise ends (shots during SPECIAL logged: **0**).
- **AC8** The pack fights, and speed: the Marauder then stands still (his life refilled every update, logged). For
  **150** updates after the last member's rise ends, `notes.txt` logs for each member: updates from the end of its rise
  to its first spit (**at most 40**), its spit count (**at least 2**), the updates between its spits (**55 to 70**), and
  its distance to the Marauder at each spit (**52.2 to 435**). `gravel_eater_pack_fight.png` shows the risen members with
  at least one spit in flight between them and the Marauder (the shot's position logged). Over every update from the
  move order to the end of the 150 (walk, rise and fight), the average frame time is **under 16.7 ms** and the
  slowest frame **at most 50 ms** (both logged).

# Capture scenarios (add them in `test/scenarios/Spec140GravelEaterPacks.java` and register them in `ScenarioRegistry`)
- `gravel_eater_packs` (new): wait for The Twilight Strand (for its map and the game's resources). Log AC1. Build the
  instances of AC2 (10 × `1_1_2`), AC5 (5 × `1_1_2a`, 5 × `1_1_1`), each an `AreaDefinition` with the area's id and
  level and the map `twilight_strand` (as `coast_crab_packs` does), log the packs and the counts of AC2-AC5. Then set up
  AC6 (open sand around the Marauder's spot may be cleared with `paintGroundAround`, as specs 136 and 139 did), shoot
  `gravel_eater_pack_hidden.png`; give AC7's move order, log the wakes, shoot `gravel_eater_pack_rising.png`; log
  AC8's spits and timings, shoot `gravel_eater_pack_fight.png`. Stop.
- `monster_packs` (existing, `Spec001MagicRareMonsters`): played unchanged on this build and on the base commit's
  build for AC5.
- `gravel_eater_wake` (existing, spec 139; only its wake note changes, Scope 5): for AC5.

# Allowed differences
- The Coast's packs stand on The Twilight Strand's map; the HUD may read "Monster level: 1" while the Gravel Eaters are
  level 2.
- The weight of `Act1-SandspitterEmerge` is its single `unknown_2` value 100, read as its spawn weight in The Coast, as
  the crabs' and the Drowned's (**unverified** reading, reference F3).
- Each member of a pack wakes on its own when the player comes within its 435 px (spec 139's **unverified** rule), so a
  pack rises over up to about 28 updates, not all at once.
- A Coast instance holds Drowned, crab and Gravel Eater packs only (no cannibals or placed packs yet). The old
  scenarios `coast_drowned_packs` (spec 131) and `coast_crab_packs` (spec 136) now count Gravel Eater packs in their
  `1_1_2` numbers: their Coast crab share (expected 50 % there) is about 33 %, and they log Gravel Eater members as
  "other" ids or spitters. That is by design; their `1_1_2a` and `1_1_1` numbers are unchanged.
- A Coast instance for the same seed is not the one it was before this spec (the pack pick draws from 300, not 200).
- A hidden Gravel Eater draws nothing (spec 139's allowed difference).
