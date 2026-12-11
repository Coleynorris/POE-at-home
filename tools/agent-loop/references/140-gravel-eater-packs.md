# Reference: the Gravel Eater packs of The Coast (PoE 1)

Status per row: **verified** (game data on this PC, looked up with `lookup.py` in this planning session, 2026-12-11,
or the project's own files) or **unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`). This
slice is about which monsters an instance makes and how they lie hidden; nothing is compared with a real picture
("Frames").

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monsterpacks r4 `Act1-SandspitterEmerge`: WorldAreasKeys **`1_1_2` only**; MinCount **3**, MaxCount **4**; BossMonsterSpawnChance 0, BossMonsterCount 0, no boss monster; unknown_2 **[100]**; Grounds none; Tags none; MinLevel 0, MaxLevel 100; unknown_3 0; PackFormation null; NecropolisPack `Sandspitter` (league content, not read) | verified | `lookup.py monsterpacks Id==Act1-SandspitterEmerge` |
| F2 | T:monsterpackentries r5000 (`Monster4962`): MonsterPacksKey `Act1-SandspitterEmerge`, Weight **100**, MonsterVarietiesKey `Metadata/Monsters/SandSpitterEmerge/SandSpitterEmergeStandard` (T:monstervarieties r531, the Gravel Eater; reference 139 F1). It is the pack's only entry | verified | `lookup.py monsterpackentries MonsterPacksKey==Act1-SandspitterEmerge` |
| F3 | The Coast's packs (T:monsterpacks, WorldAreasKeys `1_1_2`): r2 `Act1-CoastCrabs` 2-4 [100] (BossMonsterSpawnChance 80); r3 `Act1-ZombieDrowned` 3-4 [100, 50] (Coast 100, Tidal Island 50, as spec 131 read it); r4 `Act1-SandspitterEmerge` 3-4 [100]; r637 `1_1_2-cannibalfire` 2-4 [0] and r638 `1_1_2-bosspack` 6-8 [0] (weight 0: placed at fixed spots, not this slice). Reading `unknown_2` as the spawn weight is the project's reading since spec 131: **unverified** | verified (rows) / **unverified** (reading) | `lookup.py monsterpacks WorldAreasKeys==1_1_2 --cols Id,MinCount,MaxCount,unknown_2,BossMonsterSpawnChance` |
| F4 | Areas: T:worldareas r6 `1_1_2` The Coast, AreaLevel **2**; r7 `1_1_2a` The Tidal Island, AreaLevel **3** (r4 does not list `1_1_2a`, so the Tidal Island gets no Gravel Eaters) | verified | `lookup.py worldareas "Id=^1_1_2a?$" --cols Id,Name,AreaLevel` |
| F5 | Level 2 numbers: T:defaultmonsterstats r1 (DisplayLevel 2) MonsterLife **26**, Experience 20, Damage 5.56; T:mods r4098 `MonsterMagic2` Stat1Min **148** (life +148 %, ×2.48), r4109 `MonsterRare2` **390** (×4.90). Gravel Eater LifeMultiplier 70 (`resources/monster_stats.txt`, kind `Gravel Eater`, spec 139) | verified | `lookup.py defaultmonsterstats DisplayLevel==2`; `lookup.py mods "Id=^Monster(Magic\|Rare)2$" --cols Id,Stat1Min` |
| F6 | Code today: `AreaPacks` lists `1_1_2` as crabs (100) then Drowned (100); `AreaPacks.pick` draws `nextInt(total weight)` only when an area has more than one pack kind; `Pack.pickKind` draws nothing for one entry. `AreaInstance.spawnPack` rolls the size `min + nextInt(max - min + 1)` (+1 rare-led), each member's spot (`freeSpotNear`: 50-95 px from the centre, 50 px apart, 40 tries), its rarity, and builds it with `PackMonsters.make` (`Gravel Eater` → `GravelEater`) in `spawnMember`, which adds it with `addMonsterNow`. `addHiddenMonsterNow` and `wakeHiddenMonsters` exist (spec 139); `ZoneScene` calls the wake check each update before the monsters think. `PACK_COUNT` 22 (4 magic, 2 rare-led, 16 normal) | verified (code) | `src/Exile/world/AreaPacks.java`, `src/Exile/world/AreaInstance.java` lines 141-215 and 285-310, `src/Exile/actors/PackMonsters.java`, `src/Exile/world/ZoneScene.java` line 564 |
| F7 | Wake rule (spec 139, reference 139 F5): a hidden Gravel Eater wakes when the player's feet come within its `MaximumAttackDistance`, 50 × 8.7 = **435 px**, each monster on its own; the rise is its emerge sheet, 11 frames × 6 updates = 66 updates; it is targetable from the rise's first frame. What really wakes a pack in the game is not in any file read | verified (code) / **unverified** (game rule) | `src/Exile/actors/GravelEater.java`; reference 139 F4, F5 |
| F8 | The Marauder walks **7 px** per update (`Player.BASE_SPEED` 7.0) | verified (code) | `src/Exile/actors/Player.java` line 47 |

## Worked out (the criteria's numbers)
- **Shares** (AC2): three pack kinds of weight 100 each: **33.3 %** each. 10 instances × 22 spots ≈ 220 packs (fewer
  if a map runs out of spots: logged); σ = √(0.333 × 0.667 / 220) = 3.2 %; limit 22-45 % is about ±3.5 σ.
- **Sizes** (AC3): 3-4 rolled, +1 for a rare-led pack's rare: **3-4** normal and magic, **4-5** rare-led; no extra (F1).
  Placed = planned: spec 131 held ≥ 90 % for its 3-5 Drowned with the same spacing; limit **85 %**.
- **Rarity counts** (AC3): about 4 / 22 magic and 2 / 22 rare-led of the ≈ 73 Gravel Eater packs: about 13 magic and
  7 rare-led, so each rarity has members to read the life from.
- **Life** (AC3): 26 × 0.70 = 18.2 → **18**; magic 18.2 × 2.48 = 45.1 → **45**; rare 18.2 × 4.90 = 89.2 → **89** (spec
  139 AC2, accepted).
- **Hidden** (AC6): pack members are 50-95 px from the centre; the Marauder 650 px from the centre is at least
  650 - 95 = **555 px** from each, over 435: none wakes before he walks.
- **Wakes** (AC7): walking 7 px per update straight at the centre, each member wakes on the first update within 435 px:
  its logged distance is in (428, 435]; limit **425-435**. The nearest possible member (95 px toward him) wakes when
  he is 435 + 95 = 530 px from the centre, the farthest (95 px beyond) when he is 435 - 95 = 340 px from it:
  190 px / 7 = 27.1 updates apart at most; limit **30**. At the stop (300 px from the centre) every member is at most
  300 + 95 = 395 px away, under 428, so every one woke during a full step: hidden count **0**.
- **Rising picture** (AC7): 24 updates after the last wake, the last member is on emerge frame 24 / 6 = **4**; the
  first woke at most 27 updates earlier, so it is at most 51 updates into its 66-update rise, frame 8: all in SPECIAL,
  frames **3-9** with ±1 room. Frame 3 and up show the body above the ground (spec 137: frame 2 holds only a few
  stray pixels, frame 3 about 530 opaque px).
- **No spit while walking**: the first member wakes when he is at most 530 px from the centre; the walk to 300 px
  takes at most 230 / 7 ≈ 33 updates, less than the 60-update rise, so no spit reaches him while he walks.
- **Fight** (AC8): after the rise each member is 205-395 px from him, inside its band 52.2-435 px with a clear line,
  so it spits without walking: first ball about 20 updates after the rise (spec 139 AC6 held "at most 35"; limit
  **40**), then one every 59-60 updates (spec 139: 55-70). In 150 updates after the last rise: 40 + 70 = 110 < 150, so
  every member spits **at least 2** times.
- **Speed** (AC8): spec 139's 8 hidden + 8 awake Gravel Eaters held under 16.7 ms on this PC; a pack of 3-5 is less.
- **Other areas** (AC5): `1_1_2a` and `1_1_1` keep their pack lists, so their draws and instances stay the same for the
  same seed; the Strand's `monster_packs` lines and the `strandPacks` unit literals do not change.

## What to look for in pictures
- `gravel_eater_pack_hidden.png`: only the Strand's sand (and the Marauder) at the pack's spots; no body, no plate.
- `gravel_eater_pack_rising.png`: 3 or 4 Gravel Eaters coming up through the ground line within 100 px of one spot,
  at different stages of the same rise (the first ones higher out of the sand).
- `gravel_eater_pack_fight.png`: the risen pack standing apart from the Marauder, at least one spit ball between them.
No real picture was found to compare these with (below).

## Frames
**No reference frames.** On 2026-12-11 `video-frames.py search "path of exile act 1 the coast gravel eater"` listed
`uxxlZP_ED0g` "Path Of Exile XBOX ONE Templar The Coast Act 1 Part 1 Savage Crab Gravel Eater" (1:10) and
`gUJIWaT1Ihw` (3:03, same series). `frames uxxlZP_ED0g 0 70 5` stalled again (`clip.mp4.part` at 48 bytes after more
than 5 minutes) and was stopped, as in specs 137 and 139. So a pack's make-up, spacing and rise are not compared with
the real game (spec: Out of scope, "no reference found"). A later QA item can try these ids again.
