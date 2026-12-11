# Reference: the Drowned of The Coast

Status: **verified** (game data table, looked up with `lookup.py` on 2026-12-11 by the planner) or **unverified**.
Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`). This slice is numbers only: no look is compared
with the real game, so no real picture is named (the sprite is the Strand Drowned's, F1).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Coast's Drowned: T:monstervarieties r1207 `Metadata/Monsters/ZombieDismember/ZombieDrowned1`, Name "Drowned", MonsterTypesKey `Zombie`, LifeMultiplier **108**, DamageMultiplier **180**, ExperienceMultiplier **90**, AttackSpeed **2400**, MovementSpeed 8, MaximumAttackDistance 8, MinimumAttackDistance 6, AOFiles `Metadata/Monsters/ZombieDismember/Zombie.ao`, ModelSizeMultiplier 100, ObjectSize 3. r1209 `ZombieDrowned2` and r1211 `ZombieDrowned3`: the same values in every one of these columns | verified | `lookup.py monstervarieties Id=ZombieDrowned --cols Id,Name,MonsterTypesKey,LifeMultiplier,DamageMultiplier,ExperienceMultiplier,AttackSpeed,MovementSpeed,MaximumAttackDistance,MinimumAttackDistance,AOFiles,ModelSizeMultiplier,ObjectSize` |
| F2 | The Strand's Drowned for comparison: r1219 `ZombieDrownedStrand1`, Name "Drowned", type `ZombieStrand`, the same values as F1 except DamageMultiplier **90**; the same `Zombie.ao` (so the same sprite sheets) | verified | same lookup |
| F3 | Types: T:monstertypes r91 `Zombie`: Accuracy 100, Armour 0, Evasion 0, DamageSpread **30**, Resistances `Cold1`, BaseDamageIgnoresAttackSpeed **true**. r97 `ZombieStrand`: the same, BaseDamageIgnoresAttackSpeed false | verified | `lookup.py monstertypes Id==Zombie`, `Id==ZombieStrand` |
| F4 | What BaseDamageIgnoresAttackSpeed does in the game is not in the tables. It may be why the Coast's DamageMultiplier is twice the Strand's for the same attack time. Not used: the hit is the table's 180 % | **unverified** | - |
| F5 | Pack: T:monsterpacks r3 `Act1-ZombieDrowned`, WorldAreasKeys `1_1_2`, `1_1_2a`, MinCount **3**, MaxCount **4**, unknown_2 [100, 50] (one value per area, read as spawn weight: **unverified**), Grounds the beach / shallow water ground types (not used: the project has no ground types). Members: T:monsterpackentries r4996-r4998, `ZombieDrowned1/2/3`, weight 33 each | verified | `lookup.py monsterpacks Id==Act1-ZombieDrowned`; `lookup.py monsterpackentries MonsterPacksKey==Act1-ZombieDrowned` |
| F6 | The Strand's pack for comparison: T:monsterpacks r0 `Act1-ZombieDrownedStrand`, `1_1_1` only, MinCount 1, MaxCount 3; members r4983-r4988 (`ZombieDrownedStrand1-3` weight 20, `ZombieDrownedStrandWake1-3` weight 15) | verified | `lookup.py monsterpacks Id==Act1-ZombieDrownedStrand`; `lookup.py monsterpackentries MonsterPacksKey==Act1-ZombieDrownedStrand` |
| F7 | Areas: T:worldareas r6 `1_1_2` "The Coast", AreaLevel **2**; The Tidal Island `1_1_2a` level **3** (`resources/areas/act1.areas`, from T:worldareas r7; TODO R4) | verified (r6 looked up); r7 from the project's area file | `lookup.py worldareas Id==1_1_2 --cols Id,Name,AreaLevel,MonsterPacksKeys` |
| F8 | Level rows (T:defaultmonsterstats, already in `resources/monster_stats.txt`, TODO R1): level 1 Damage 4.99, Life 22, Experience 20, Accuracy 14; level 2 Damage **5.56**, Life **26**, Experience **20**, Accuracy **15**, Armour 23; level 3 Damage **6.16**, Life **31** | verified (project file, from the table) | `resources/monster_stats.txt` lines 6-8 |
| F9 | Rarity rules (project file `resources/monster_mods.txt`, from T:mods `MonsterMagic1/2/5/9`, `MonsterRare1/2/5/9`): magic life +148 % final, experience +250 %, damage +30 % final, attack speed +20 % and damage -20 % final; rare 390 / 750 / 50 / 33 | verified (project file) | `resources/monster_mods.txt` lines 12-13 |

## What to look for
- Nothing new on screen: a Coast Drowned looks like the Strand's (same model, F1/F2) and its plate reads
  "Drowned" (the table's Name for both rows). Only the numbers and the pack sizes differ.

## Worked out (the criteria's numbers)
Code: `MonsterStats` (life rounded with `Math.round`, experience `Math.round(Experience[L] × percent / 100)`,
damage factor = (1 + damage %) × (1 − attack speed %), attack time = AttackSpeed / (1 + attack speed %),
updates = round(ms / 1000 × 60)).

- **Life, level 2** (AC2, AC5): 26 × 1.08 = 28.08 → **28**; magic 28.08 × 2.48 = 69.64 → **70**; rare 28.08 × 4.90 =
  137.59 → **138**. Strand Drowned level 1: 22 × 1.08 = 23.76 → **24** (B01). Level 3 (AC7): 31 × 1.08 = 33.48 → **33**.
- **Experience, level 2** (AC2): 20 × 0.90 = **18**; magic 20 × 0.90 × 3.5 = **63**; rare 20 × 0.90 × 8.5 = **153**.
- **Attack time** (AC2): normal 2400 ms = 144 updates; magic 2400 / 1.20 = **2000** ms = 120 updates; rare 2400 / 1.33
  = 1804.5 → **1805** ms (±1 for rounding) = 108.3 → **108** updates.
- **Accuracy / armour** (AC2): 15 × 100 % = **15**; armour 23 × 0 % = **0**.
- **Hit, level 2** (AC3): base 5.56 × 1.80 = **10.008**; ±30 %: 7.0056 to 13.0104 → **7.01-13.01**. Magic factor 1.30 × 0.80
  = 1.04: 7.2858 to 13.5308 → **7.29-13.53**. Rare factor 1.50 × 0.67 = 1.005: 7.0406 to 13.0755 → **7.04-13.08**.
  Strand at level 2: 5.56 × 0.90 = **5.004**; ratio 10.008 / 5.004 = **2.000** (limit 1.99-2.01: only rounding).
  Level 3 (AC7): 6.16 × 1.80 = **11.088** → 11.09.
- **Rolled hits** (AC4): `Monster.rollHit()` draws uniformly in [7.0056, 13.0104] (normal: factor 1) and keeps a tenth:
  every roll is 7.0 to 13.0. Mean 10.008; a uniform draw's spread is 6.005 / √12 = 1.73, so the mean of 200 rolls has
  a standard deviation of 1.73 / √200 = 0.12. The limit 9.4-10.6 is about ±5 standard deviations: a wrong range (the
  Strand's 3.5-6.5 at level 2, mean 5.0) or a missing damage factor lands far outside.
- **Pack sizes** (AC6, AC7): planned size = MinCount + random(0 .. MaxCount − MinCount), +1 for a rare-led pack (the
  project's rule since spec 001): Coast 3-4 (rare-led 4-5), Strand 1-3 (rare-led 2-4). With 22 packs an instance and
  about 75 % normal (17 % magic, 8 % rare-led: `AreaInstance`), 5 instances hold about 80 normal packs: both 3 and 4
  occur with near certainty (chance that all are one size ≈ 2 × 0.5⁸⁰).
- **Placed = planned** (AC6): a member is placed in a ring 50-95 px from the pack's centre, at least 50 px from the
  others, 40 tries each (`AreaInstance.freeSpotNear`). A ring of mean radius about 72 px is about 450 px around: room
  for 8 members 50 px apart, so 3 more members fit unless the centre is against a wall. 90 % leaves room for packs
  that touch cliffs on the Strand's map.
- **Sand Spitter share** (AC7): weights 100 / 50 (TODO C02) → 1/3 of the packs. Over 5 × 22 = 110 packs the share has a
  standard deviation of √(0.333 × 0.667 / 110) = 4.5 %: 15-50 % is about 4 standard deviations each way.
- **Strand unchanged** (AC8): the Strand still draws the same numbers in the same order (size: one `nextInt(3)`;
  spitters: one `nextInt(150)` only for `1_1_1`), so the same seed gives the same packs as on the base build.
