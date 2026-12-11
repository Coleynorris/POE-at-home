# Reference: the crab packs of The Coast and The Tidal Island

Status: **verified** (game data table, looked up with `lookup.py` on 2026-12-11 by the planner, or the project's own
files) or **unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`). This slice is about which
monsters an instance makes; nothing is compared with a real picture (F7).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monsterpacks r2 `Act1-CoastCrabs`: WorldAreasKeys `1_1_2`, `1_1_2a`; MinCount **2**, MaxCount **4**; BossMonsterSpawnChance **80**, BossMonsterCount **1**, BossMonster_MonsterVarietiesKeys `Metadata/Monsters/CrabParasite/CrabParasiteLargeCoast` (r4621, the large Savage Crab); unknown_2 **[100]**; unknown_3 100; Grounds none; PackFormation null | verified | `lookup.py monsterpacks Id==Act1-CoastCrabs` |
| F2 | T:monsterpackentries for `Act1-CoastCrabs`: r4990 `CrabParasiteSmallCoast_` weight **50**, r4991 `CrabParasiteMediumCoast` **20**, r4992 `CrabKelpCoast` **10**, r4993 `CrabNimbleCoast` (Shore Crab) **10**, r4994 `CrabCoconutCoast` **10**, r4995 `CrabSpiderCoast` **10** (total 110). The large crab (r4621) is not an entry, only the pack's boss monster. That each member is rolled on its own from the entries (so a pack mixes kinds) is the project's reading: **unverified** | verified (rows) / **unverified** (reading) | `lookup.py monsterpackentries MonsterPacksKey==Act1-CoastCrabs` |
| F3 | The areas' other packs, T:monsterpacks: r3 `Act1-ZombieDrowned` (`1_1_2`, `1_1_2a`) 3-4, unknown_2 **[100, 50]** (spec 131 read one weight per area: Coast 100, Tidal Island 50); r4 `Act1-SandspitterEmerge` (`1_1_2`) [100]; r6 `Act1-WaterElementalTidalCoast`, r8 `Act1-Cannibal` (`1_1_2a`) [100]; placed r635-r638 [0]. The crab pack's single value 100 is read as its weight in both areas: **unverified**. With only the Drowned and the crabs made: Coast crab share 100 / 200 = 50 %, Tidal Island 100 / 150 = 66.7 % | verified (rows) / **unverified** (reading) | `lookup.py monsterpacks WorldAreasKeys==1_1_2 --cols Id,MinCount,MaxCount,unknown_2,unknown_3,BossMonsterSpawnChance`, same for `1_1_2a` |
| F4 | Fields not read: `Grounds` (r3 lists `BeachOceanShallowWet` and other beach grounds: probably where the pack may stand, **unverified**), `unknown_3` (100 for r2, 0 for the others: meaning unknown), `PackFormation` (null), `NecropolisPack` (league content) | verified (values) | F1, F3 |
| F5 | TagsKeys, T:monstervarieties: r4607 `CrabParasiteSmallCoast_` (12): `beast, crustacean_beast, extra_extra_small_height, hard_armour, is_unarmed, melee, not_int, not_str, physical_affinity, puncturing_weapon, red_blood, slow_movement`. r4614 `CrabParasiteMediumCoast` (13): `beast, crustacean_beast, extra_extra_small_height, hard_armour, is_unarmed, large_model, medium_movement, melee, not_int, not_str, physical_affinity, puncturing_weapon, red_blood`. r4621 `CrabParasiteLargeCoast` (13): `beast, crustacean_beast, extra_small_height, fast_movement, hard_armour, is_unarmed, large_model, melee, not_dex, not_int, physical_affinity, puncturing_weapon, red_blood`. All three Name "Savage Crab"; ModelSizeMultiplier **60 / 80 / 110** (`--cols Id,ModelSizeMultiplier`). Today `monster_mods.txt` has no line for them, so `MonsterModifiers.tagsOf("Savage Crab")` is empty | verified | `lookup.py monstervarieties "Id=CrabParasite.*Coast" --cols Id,Name,TagsKeys`; `resources/monster_mods.txt` lines 17-27 |
| F6 | Areas: T:worldareas r6 `1_1_2` The Coast, AreaLevel **2**; r7 `1_1_2a` The Tidal Island, AreaLevel **3**. The Strand's packs: r0 `Act1-ZombieDrownedStrand` 1-3 [100], r1 `Act1-SandspitterStrand` 1-3 [50], both `1_1_1` only, no boss monster | verified | `lookup.py worldareas "Id=^1_1_2a?$"`; `lookup.py monsterpacks "Id=^Act1-(ZombieDrownedStrand\|SandspitterStrand)$"` |
| F7 | Real pictures: **none found**. `video-frames.py search "path of exile act 1 the coast walkthrough crabs"` (this session) listed `N485Oh__DvI` "Path of Exile - The Big Crab! - Ep 5", but `frames` failed (YouTube timeout, ffmpeg error); references 134 F6 and 135 F6 found no Coast crab footage either. So a pack's make-up and look are not compared with the real game | verified (tried) | this session |
| F8 | Code today: `AreaPacks` (record: drowned kind, min, max, drownedWeight, spitterWeight; `1_1_2` 100 / 0, `1_1_2a` 50 / 0); `AreaInstance.spawnMonsters` rolls `random.nextInt(drownedWeight + spitterWeight) < spitterWeight` only when the area has spitters, then `spawnPack` rolls the size `min + nextInt(max - min + 1)` (+1 rare-led) and per member `nextLong()` (seed), `MonsterModifiers.give` (rarity), a facing. `MonsterModifiers.give` takes the tags of `monster.getTypeName()` (the shown name). `PACK_COUNT` 22, magic share 0.17 (4 packs), rare-led 0.08 (2 packs) | verified (code) | `src/Exile/world/AreaPacks.java`, `src/Exile/world/AreaInstance.java` lines 129-193, `src/Exile/actors/MonsterModifiers.java` lines 48-67 |
| F9 | Level 3 row (T:defaultmonsterstats r2, `resources/monster_stats.txt`): Life **31**. Savage Crab small LifeMultiplier 55, large 120 (`monster_stats.txt` lines 63, 65) | verified (project files) | `resources/monster_stats.txt` |

## What to look for
- In `coast_crab_pack.png`: three or more crabs close together on the Strand's sand, one of them clearly larger
  (the large Savage Crab, ModelSizeMultiplier 110 against 60 / 80 for small / medium), the mouse on it and the plate
  reading "Savage Crab". The crab kinds can differ within the pack.
- In `notes.txt`: the counts and shares below.

## Worked out (the criteria's numbers)
- **Packs per instance**: 22 spots (`PACK_COUNT`), each one pack: 4 magic, 2 rare-led, 16 normal (F8). 10 Coast
  instances ≈ 220 packs.
- **Crab share, Coast** (AC1): weight 100 of 100 + 100 = 50 %. Over 220 packs σ = √(0.5 × 0.5 / 220) = 3.4 %; limit
  38-62 % is about ±3.6 σ.
- **Crab share, Tidal Island** (AC6): 100 / 150 = 66.7 %. Over 5 × 22 = 110 packs σ = √(0.667 × 0.333 / 110) = 4.5 %;
  limit 50-83 % is about ±3.7 σ.
- **Large crab** (AC2): 80 %; over about 110 crab packs σ = √(0.8 × 0.2 / 110) = 3.8 %; limit 65-95 % ≈ ±3.9 σ.
- **Members' kinds** (AC3): weights 50 / 20 / 10 / 10 / 10 / 10 of 110: small **45.5 %**, medium **18.2 %**, each small
  crab **9.1 %**. Members rolled from the entries: about 110 packs × (3 on average + 2 / 22 rares) ≈ 340. σ: small
  √(0.455 × 0.545 / 340) = 2.7 % → 36-55 % (±3.5 σ); medium 2.1 % → 12-25 % (±3.2 σ); each small crab 1.56 % →
  4-15 % (±3.3 σ).
- **Sizes** (AC2): rolled 2-4, +1 for the rare-led pack's rare = 3-5, +0/1 large: planned size 2 to 6.
- **Placed** (AC2): a member's spot is 50-95 px from the centre and 50 px from the others (F8), 40 tries each; spec 131
  had ≥ 90 % for 3-5 Drowned; up to 6 crabs is tighter, so the limit is 85 %.
- **Rarity** (AC4): about 4 / 22 = 18 % of crab packs magic and 2 / 22 = 9 % rare-led, by the shuffled list.
- **Level 3 life** (AC6): small 31 × 0.55 = 17.05 → **17**; large 31 × 1.20 = 37.2 → **37**.
- **Tags** (AC5): 12 / 13 / 13 from F5; the Drowned line has 9 (`monster_mods.txt` line 17), used for both Drowned
  kinds because neither kind key `Drowned of the Coast` has its own line (fallback to the shown name "Drowned").
- **The Strand** (AC7): two pack kinds, so one `nextInt(150)` per spot as today; one entry per pack kind and no extra
  monster, so no new draw: the same instance for the same seed.
- **AC8 shot**: pack radius 95 px, so a pack fits easily in 200 px of its centre; the Marauder 300-450 px away keeps
  the whole pack within the 1920 × 1080 view (half-width 960, half-height 540).
