---
id: 131-coast-drowned
title: The Drowned of The Coast, with their own numbers and packs
todo_item: M04 Coast Drowned and Gravel Eaters
completes_item: no
reference: 131-coast-drowned.md
scenarios: coast_drowned_stats, coast_drowned_packs, monster_packs
---

# Goal
First slice of M04. The Coast and The Tidal Island have their own Drowned: T:monstervarieties r1207
`ZombieDrowned1` (r1209 `ZombieDrowned2` and r1211 `ZombieDrowned3` have the same numbers), type `Zombie`
(T:monstertypes r91). They use the same model as the Strand's Drowned (`Zombie.ao`) but hit twice as hard:
`DamageMultiplier` 180 against the Strand's 90 (r1219). They come in packs of 3 to 4 (T:monsterpacks r3
`Act1-ZombieDrowned`, areas `1_1_2` and `1_1_2a`) instead of the Strand's 1 to 3 (r0). This slice adds that kind
with its table numbers, lets a monster be made of a kind other than the Strand's Drowned, and makes an instance of
The Coast or The Tidal Island fill its Drowned packs with it. The Coast has no map yet (Z02-MAP waits for the
user), so the scenarios use The Twilight Strand's map for an area with The Coast's id and level. The second
slice of M04 (the Gravel Eater, which needs an emerge animation) is not part of this spec.

# Scope
1. **Data.** A new `kind` line in `resources/monster_stats.txt` with the key `Drowned of the Coast` and the
   values of r1207 and r91: `ZombieDrowned1`, life 108, damage 180, experience 90, attack 2400 ms, movement 8,
   reach 8, type `Zombie`, spread 30, accuracy 100, armour 0, evasion 0. Its comment names r1207, r1209, r1211
   (identical numbers, pack weights 33 each: T:monsterpackentries r4996-r4998) and r91. The Strand's `Drowned`
   line stays as it is.
2. **A monster of another kind.** `Monster` can be built with a kind key (today it always uses `"Drowned"`,
   `Monster.KIND`): its life, hit range, attack time, experience, accuracy and armour come from that kind, and its
   rarity bonuses (`Monster` around line 842, `MonsterStats.of(getTypeName(), ...)`) use the same kind, not the
   Strand's. Its name (name plate, `getName()` for a normal or magic one) is the table's `Name`, **"Drowned"**,
   for both kinds. The existing constructors keep making the Strand's Drowned.
3. **Packs by area.** In `AreaInstance`, an instance of `1_1_2` or `1_1_2a` makes its Drowned packs of the
   Coast's kind, at the area's level, with 3 to 4 monsters (MinCount 3, MaxCount 4; a rare-led pack still gets its
   rare on top, as today), and no Sand Spitter packs. `1_1_1` keeps everything it does today: Strand Drowned, 1 to
   3 per pack, Sand Spitter packs by the weights 100 / 50, and the same random draws in the same order, so its
   instances are the same as before for the same seed. Put the per-area pack numbers in one small place (a table
   in code or a data file, the implementer's choice), not in more `if`s spread over `spawnMonsters`.
4. If `TableAudit` / `TableSnapshotExport` check every `kind` line against the tables, the new line is checked
   too (no new failure in their output).
5. **Scenarios** in `test/scenarios/Spec131CoastDrowned.java`, registered in `ScenarioRegistry` as the others.

# Out of scope
- The Gravel Eater (r531) and its emerge animation: M04's next slice.
- The Coast's other packs (crabs M03, Gravel Eaters, cannibals M06, `Act1-SandspitterEmerge`), the placed packs
  (`1_1_2-cannibalfire`, `1_1_2-bosspack`), the Tidal Island's other packs, and how many packs an area gets
  (`PACK_COUNT` stays 22 for every area). Until those come, a Coast instance holds Drowned packs only.
- The Coast's and the Tidal Island's maps (Z02-MAP, Z03-MAP); travelling there.
- What `BaseDamageIgnoresAttackSpeed` (true for `Zombie`, false for `ZombieStrand`) changes in the game: not
  known (reference F4), not used. The hit is the table's 180 %.
- Evasion: `Monster.evasion` stays 67 for both kinds, as today (the R1 reading of `monstertypes.Evasion` is
  unverified and not part of this slice). Movement speed and reach stay as the Strand's Drowned's (same values, 8
  and 8).
- The Drowned's sprite and animations: the same sheets as the Strand's (same `Zombie.ao`, reference F1).
  Comparing the look with the real game: not needed, nothing visual changes. Any criterion about the look is out
  of scope (no reference picture searched for that reason).
- The `Hellscape`, `Expedition`, `Wake`, `Poison` (Unstable Drowned) and Delve rows: league or other content.

# Acceptance criteria
- **AC1** Data: `coast_drowned_stats` logs the parsed `Drowned of the Coast` kind: variety `ZombieDrowned1`, life
  108, damage 180, experience 90, attack 2400, movement 8, reach 8, type `Zombie`, spread 30, accuracy 100, armour
  0, evasion 0, all equal to these numbers; and the Strand's `Drowned` kind: `ZombieDrownedStrand1`, 108, 90, 90,
  2400, 8, 8, `ZombieStrand`, 30, 100, 0, 0 (unchanged). A reviewer checks the line in `monster_stats.txt` too.
- **AC2** Level 2 numbers, before modifiers (`MonsterStats` of the kind, level 2): `notes.txt` logs per rarity
  (normal / magic / rare) maximum life **28 / 70 / 138**, experience **18 / 63 / 153**, attack time **2400 / 2000 /
  1805 ms** (±1 ms) and **144 / 120 / 108 updates**, accuracy **15**, armour **0** (reference "Worked out").
- **AC3** Hit range at level 2: `notes.txt` logs per rarity the base hit, the range before rarity and after the
  rarity's damage factor (2 decimals): normal **7.01-13.01** (base 10.01), magic **7.29-13.53**, rare
  **7.04-13.08** (each end ±0.02). It also logs the Strand Drowned's base hit at level 2 (**5.00**) and the ratio
  Coast / Strand: **between 1.99 and 2.01**.
- **AC4** Rolled hits: 200 hits rolled by a normal level 2 Coast Drowned made by the new constructor (its own
  `rollHit()`, physical part): `notes.txt` logs the smallest, the largest and the mean: smallest **at least 7.0**,
  largest **at most 13.0**, mean **9.4 to 10.6** (expected 10.0: reference "Worked out").
- **AC5** Name plate: `coast_drowned_plate.png`, in The Twilight Strand, shows a normal level 2 Coast Drowned with
  the mouse on it, its plate reading **"Drowned"** at the top of the screen, a Strand Drowned (level 1) 150 to 300
  px beside it. `notes.txt` logs for both: `getName()` ("Drowned" for both), the kind key, the variety id and the
  maximum life (**28** and **24**).
- **AC6** Coast packs: `coast_drowned_packs` builds 5 instances (seeds logged) of an area with id `1_1_2`, level 2,
  on The Twilight Strand's map, and logs each pack (kind, planned size, placed size, each member's kind key,
  variety and level). Over the 5: every member is `Drowned of the Coast` of level 2 (count of others logged: **0**),
  no Sand Spitter (**0**); every normal and magic pack's planned size is **3 or 4** and every rare-led pack's **4
  or 5**; both 3 and 4 occur among the normal packs (counts logged); at least **90 %** of all packs have placed
  size = planned size (share logged).
- **AC7** The other two areas: the same scenario builds 1 instance of `1_1_2a` (level 3, the Strand's map) and
  logs: every member `Drowned of the Coast` of level 3, a normal one's maximum life **33** and base hit **11.09**
  (±0.02), planned sizes as in AC6. It builds 5 instances of `1_1_1` (level 1, same 5 seeds) and logs: every
  Drowned of the `Drowned` (Strand) kind, planned sizes 1 to 3 (rare-led 2 to 4), Sand Spitter packs **15 % to 50
  %** of all packs (expected 33 %: reference "Worked out").
- **AC8** The Strand unchanged: the old scenario `monster_packs`, run on this build, logs the same `pack ...` and
  `packs: ...` lines as on the base commit's build (same packs, kinds, sizes, names, modifiers and spots, in the
  same order; the reviewer compares the two `notes.txt`).

# Capture scenarios (add them in `test/scenarios/Spec131CoastDrowned.java` and register them in `ScenarioRegistry`)
- `coast_drowned_stats` (new): wait for The Twilight Strand. Log AC1 to AC4 (from `MonsterStats` and from a
  Coast Drowned and a Strand Drowned built at level 2). Then place a normal level 2 Coast Drowned about 300 px
  right of the player and a level 1 Strand Drowned 150 to 300 px beside it, both with notice range 0 (they stay
  put), point the mouse at the Coast Drowned, shoot `coast_drowned_plate.png` and log AC5. Stop.
- `coast_drowned_packs` (new): wait for The Twilight Strand (for its map and the game's resources). Build the
  instances of AC6 and AC7 (an `AreaDefinition` with the area's id and level and the map `twilight_strand`), log
  the packs and the counts. No screenshot needed beyond the scenario's last frame. Stop.
- `monster_packs` (existing, `Spec001MagicRareMonsters`): played unchanged for AC8.

# Allowed differences
- A Coast instance has Drowned packs only, and they stand on The Twilight Strand's map in the scenarios.
- The three Coast varieties (r1207, r1209, r1211) are one kind here: their numbers and model are the same.
- A magic or rare Coast Drowned's life on its plate or in pack lines includes its modifiers; AC2's numbers are
  before modifiers.
- The kind key `Drowned of the Coast` is the project's own name (the game calls both "Drowned"); it shows only in
  `notes.txt`, never on screen.
