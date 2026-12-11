---
id: 136-coast-crab-packs
title: The Coast and The Tidal Island get their crab packs, with a large Savage Crab in most
todo_item: M03 Coast crabs
completes_item: yes
reference: 136-coast-crab-packs.md
scenarios: coast_crab_packs, monster_packs
---

# Goal
M03's last slice. The six crabs of The Coast exist as monsters (specs 133, 134, 135), but no instance makes them:
a Coast instance holds Drowned packs only (spec 131). The game's pack `Act1-CoastCrabs` (T:monsterpacks r2, areas
`1_1_2` and `1_1_2a`) is 2 to 4 crabs, each picked by the weights of T:monsterpackentries r4990-r4995 (small Savage
Crab 50, medium 20, Kelp, Shore, Coconut, Spider Crab 10 each), plus, in 80 % of the packs, one large Savage Crab
(`BossMonsterSpawnChance` 80, `BossMonsterCount` 1, `BossMonster_MonsterVarietiesKeys` r4621). This slice makes
The Coast and The Tidal Island roll crab packs beside their Drowned packs, by the packs' weights. The Coast has no
map yet (Z02-MAP), so the scenario builds the instances on The Twilight Strand's map, as spec 131 did.

Open BACKLOG lines that go with this slice:
- BACKLOG 390 (claude-data, fix): "When The Coast has a map, place the crabs there (Act1-CoastCrabs, T:monsterpacks
  r2) instead of the Twilight Strand test setup." Taken for the packs (Scope 3); the map itself stays Z02-MAP.
- BACKLOG 338 (claude-code, differs): "The pack weights 100/50 for 1_1_2 and 1_1_2a are stored in AreaPacks but
  unused, because there is no second pack kind there." They are used now (Scope 2, 3).
- BACKLOG 335 (claude-code, fix): "Add a unit test ... pinning a few of the 1_1_1 pack kinds, sizes and centres for
  a fixed seed as literals, so AC8 stays protected after later AreaInstance changes." (Scope 6.)

# Scope
1. **Pack kinds as data.** `AreaPacks` describes an area as a list of pack kinds, each with: the game's pack `Id`,
   its weight, MinCount, MaxCount, its entries (a kind key of `monster_stats.txt` with a weight each) and its extra
   monster (a kind key, a chance in %, a count; none for most). The areas:
   - `1_1_1`: `Act1-ZombieDrownedStrand` (r0) weight 100, 1-3, one entry `Drowned`; `Act1-SandspitterStrand` (r1)
     weight 50, 1-3, one entry `Sand Spitter`.
   - `1_1_2` (level 2): `Act1-ZombieDrowned` (r3) weight **100**, 3-4, one entry `Drowned of the Coast`;
     `Act1-CoastCrabs` (r2) weight **100**, 2-4, entries `Savage Crab (small)` 50, `Savage Crab (medium)` 20,
     `Kelp Crab` 10, `Shore Crab` 10, `Coconut Crab` 10, `Spider Crab` 10; extra `Savage Crab (large)`, 80 %, 1.
   - `1_1_2a` (level 3): the same two packs, the Drowned's weight **50**, the crabs' **100** (reference F3).
   - any other area: as today (the Strand's Drowned 1-3, no spitters).
   Comments name the rows. The data may stay in code (as `AreaPacks` is today) or move to a resource file: the
   implementer's choice, in one place.
2. **Which pack.** For each pack spot, `AreaInstance` picks the pack kind by the area's weights; an area with one
   pack kind draws nothing for it. For `1_1_1` the draws stay the same calls in the same order with the same
   outcomes as today (`random.nextInt(150)`, below 50 = Sand Spitters), so every Strand instance is the same as before
   for the same seed.
3. **What is in a pack.** Its size is rolled as today (MinCount to MaxCount, a rare-led pack's rare on top). Each
   member's kind is picked by the entries' weights; a pack kind with one entry draws nothing for it (so the Strand's
   and the Drowned packs' draws don't change). Then, for a pack kind with an extra monster, one roll (`nextInt(100) <
   80`) decides whether the large Savage Crab is added after the others, at a free spot near the centre as the others.
   Rarity as today: all members of a magic pack magic (the large crab too); in a rare-led pack the first member is
   the rare, the others and the large crab normal. A crab member is built as its class: `SavageCrab` with its size,
   `CoastCrab` with its crab; the Drowned kinds as `Monster`; `Sand Spitter` as `SandSpitter`. Put that kind-key to
   object step in one place (a small factory; name chosen by the implementer).
4. **What a pack records.** `MonsterPack` also keeps the game's pack `Id` and the number of extra monsters rolled
   (0 or 1). `describe()` and `monsterKind()` stay as they are (the Strand's notes must not change; for a mixed crab
   pack `monsterKind()` is its first member's).
5. **The Savage Crab's own tags.** Three `monster` lines in `resources/monster_mods.txt`, keyed `Savage Crab
   (small)`, `Savage Crab (medium)`, `Savage Crab (large)`, with the TagsKeys of r4607, r4614, r4621 (reference F5),
   each with a comment naming its row. `MonsterModifiers.give` takes the tags of the monster's kind key
   (`getKind().name()`) when `monster_mods.txt` has a line for it, else of `getTypeName()` as today (so the Drowned,
   the Coast's Drowned, the Sand Spitter and the four small crabs keep the tags they have now). That choice is one
   public method of `MonsterModifiers` taking a `Monster` (name chosen by the implementer), which `give` calls and
   AC5 logs. `TableSnapshotExport`'s
   list of kinds with a tag line gets the three keys, and `resources/test/table_snapshot.txt` the three `monster_kind
   ... TagsKeys` lines in the form of the Kelp Crab's.
6. **Unit test** (BACKLOG 335) in the project's `UnitTests`: for one fixed seed, an instance of `1_1_1` built as the
   game builds it; its first three packs' kind (NORMAL / MAGIC / RARE_LED), `monsterKind()`, planned size and centre
   (rounded) are compared with literals copied from the base commit's build. A second test: `AreaPacks` of `1_1_2`
   and `1_1_2a` hold the numbers of Scope 1.
7. **Scenario** `coast_crab_packs` in `test/scenarios/Spec136CoastCrabPacks.java`, registered in `ScenarioRegistry`
   as the others.

# Out of scope
- The Coast's and The Tidal Island's maps (Z02-MAP, Z03-MAP), travelling there; how many packs an area gets
  (`PACK_COUNT` stays 22 everywhere).
- The areas' other packs: `Act1-SandspitterEmerge` (the Gravel Eater, M04), `Act1-WaterElementalTidalCoast` (M08),
  `Act1-Cannibal` (M06), the placed packs r635-r638. Until those come, a Coast or Tidal Island instance holds
  Drowned and crab packs only.
- The pack's `Grounds` (the Drowned pack lists wet beach grounds), `unknown_3` (100 for the crab pack) and
  `PackFormation`: not read (reference F4).
- The crabs' body size (ObjectSize): `BODY_RADIUS`, `PACK_SPACING`, `PACK_RADIUS` stay as they are; a pack with a
  large crab may stand tight.
- The crabs' numbers, sheets, speeds and attacks (specs 133-135): unchanged.
- Comparing a crab pack's make-up or look with the real game: **no reference found** (reference F7).
- BACKLOG 403 (the rolled hit read from the crab in Spec135) and the other crab lines about art and lighting.

# Acceptance criteria
- **AC1** Coast packs: `coast_crab_packs` builds **10** instances of an area with id `1_1_2`, level 2, on The
  Twilight Strand's map (seeds logged), and logs each pack (pack `Id`, kind, planned size, extra rolled, placed
  size, each member's kind key, rarity and level). Over the 10, logged as counts and shares: crab packs
  (`Act1-CoastCrabs`) **38 % to 62 %** of all packs (expected 50 %), the rest `Act1-ZombieDrowned`; no Sand Spitter
  (**0**); every member's level **2** (others **0**); every Drowned pack's members all `Drowned of the Coast` and
  every crab pack's members all crab kind keys (mismatches **0**).
- **AC2** Crab pack sizes: over AC1's crab packs, planned size minus extra is **2 to 4** for normal and magic packs and
  **3 to 5** for rare-led ones (outside: **0**); the extra is 0 or 1 and the share of crab packs with extra 1 is
  **65 % to 95 %** (expected 80 %); at least **85 %** of crab packs have placed size = planned size (share logged).
- **AC3** Crab kinds: over AC1's crab packs, the members that are not the extra (all logged as counts): `Savage
  Crab (small)` **36 % to 55 %** (expected 45.5 %), `(medium)` **12 % to 25 %** (18.2 %), each of `Kelp Crab`,
  `Shore Crab`, `Coconut Crab`, `Spider Crab` **4 % to 15 %** (9.1 %), `Savage Crab (large)` **0**; every extra is
  `Savage Crab (large)` (others **0**). The objects' classes are logged: each Savage size a `SavageCrab` of that
  size, each small crab a `CoastCrab` of that crab (mismatches **0**).
- **AC4** Rarity in crab packs: over AC1's crab packs, mismatches logged as **0** for: every member of a magic pack
  (the large crab too) MAGIC; in a rare-led pack the first member RARE with a rare name (its `getName()` differs from
  its shown kind name) and not a large crab, every other member (the large crab too) NORMAL; every member of a normal
  pack NORMAL. Counts of magic and rare crab packs logged (expected about 17 % and 8 % of the crab packs).
- **AC5** Tags: `notes.txt` logs `MonsterModifiers.tagsOf` for `Savage Crab (small)` (**12** tags, with
  `slow_movement` and `not_str`), `(medium)` (**13**, with `large_model` and `medium_movement`) and `(large)`
  (**13**, with `fast_movement` and `not_dex`), as reference F5; and the tag set `MonsterModifiers.give` uses for a
  built normal level 2 crab of each Savage size (equal to its size's line: mismatches **0**) and for a Strand
  `Drowned` and a `Drowned of the Coast` (both the `Drowned` line's 9 tags, as today). A reviewer reads the three
  new `TagsKeys` lines of `table_snapshot.txt` and of `monster_mods.txt` against reference F5.
- **AC6** The Tidal Island: the same scenario builds **5** instances of `1_1_2a`, level 3, on the Strand's map, and
  logs: crab packs **50 % to 83 %** of all packs (expected 66.7 %), every member's level **3**, every Drowned pack
  all `Drowned of the Coast`, no Sand Spitter (**0**), and a normal small Savage Crab's maximum life **17** and a
  normal large one's **37** (from a built level 3 crab: 31 × 0.55 = 17.05, 31 × 1.20 = 37.2).
- **AC7** The Strand unchanged: the old scenario `monster_packs`, run on this build, logs the same `pack ...` and
  `packs: ...` lines as on the base commit's build (same packs, kinds, sizes, names, modifiers and spots, same
  order; the reviewer compares the two `notes.txt`). `coast_crab_packs` also builds 5 instances of `1_1_1` (level 1)
  and logs: no crab (**0**), every pack `Act1-ZombieDrownedStrand` or `Act1-SandspitterStrand`, extra **0** for all.
  The unit tests of Scope 6 pass. Their `1_1_1` literals are what `new AreaInstance(area, seed).getPacks()` gives
  on the base commit (that constructor and `getPacks()` exist there unchanged): a reviewer can run the same lines on
  the base build and compare.
- **AC8** A pack on screen: `coast_crab_pack.png`. The scenario takes, from one built `1_1_2` instance, a crab pack
  that has its large Savage Crab and at least 3 members placed; adds its members to the shown Strand instance at their
  own spots (the instance was built on the same map) with notice range 0 so they stay put; puts the Marauder on open
  sand 300 to 450 px from the pack's centre with the whole pack on screen; points the mouse at the large crab. The
  picture shows at least 3 crabs within 200 px of the pack's centre, one clearly larger than the others, and the
  plate at the top of the screen reading **"Savage Crab"**. `notes.txt` logs each shown member's kind key, rarity,
  spot and distance to the centre, the Marauder's spot, and the hovered monster's kind key (`Savage Crab (large)`).

# Capture scenarios (add them in `test/scenarios/Spec136CoastCrabPacks.java` and register them in `ScenarioRegistry`)
- `coast_crab_packs` (new): wait for The Twilight Strand (for its map and the game's resources). Build the instances
  of AC1 (10 × `1_1_2`), AC6 (5 × `1_1_2a`) and AC7 (5 × `1_1_1`), each an `AreaDefinition` with the area's id and
  level and the map `twilight_strand` (as `coast_drowned_packs` does), log the packs and the counts of AC1-AC4, AC6,
  AC7. Log AC5 from `MonsterModifiers` and built crabs. Then set up AC8's picture and shoot `coast_crab_pack.png`.
  Stop.
- `monster_packs` (existing, `Spec001MagicRareMonsters`): played unchanged for AC7.

# Allowed differences
- The Coast and Tidal Island packs stand on The Twilight Strand's map; the HUD may say "Monster level: 1" in AC8's
  picture while the crabs are level 2.
- An instance of `1_1_2` or `1_1_2a` holds Drowned and crab packs only (no Gravel Eaters, cannibals or water
  elementals yet). `coast_drowned_packs` (spec 131) now logs crab members in its Coast and Tidal Island counts of
  "others": its spec-131 count of 0 no longer holds, by design.
- The crab pack's weight 100 is read as the weight in both its areas (its `unknown_2` holds one value for two areas;
  **unverified**, reference F3); the Drowned's 100 / 50 as before.
- Each member's kind is rolled on its own by the entries' weights, so a pack mixes crab kinds (**unverified** reading
  of `monsterpackentries`, reference F2).
- The large crab of a magic pack is magic, of a rare-led or normal pack normal (the game's rule is **unverified**).
- Crabs of a pack keep the Drowned's body radius and spacing; the large crab may overlap a small one.
- The kind keys `Savage Crab (small)` etc. are the project's own (the game names all three "Savage Crab"); they show
  only in `notes.txt` and data files.
