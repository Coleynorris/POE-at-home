# Reference: the Savage Crab as a monster (three sizes)

Status: **verified** (game data table, looked up with `lookup.py` on 2026-12-11 by the planner, or the project's
own files) or **unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`). This slice is numbers
and behaviour. The look is spec 132's sheets. No real picture or video was found (F7), so nothing is compared with
the real game.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monstervarieties, all Name "Savage Crab", AttackSpeed **1005**, MinimumAttackDistance 4: r4607 `Metadata/Monsters/CrabParasite/CrabParasiteSmallCoast_`, type `CrabParasiteSmallCoast`, LifeMultiplier **55**, DamageMultiplier **70**, ExperienceMultiplier **50**, MovementSpeed **25**, MaximumAttackDistance **8**, ObjectSize 2, ModelSizeMultiplier 60; r4614 `CrabParasiteMediumCoast`, **83 / 158 / 75**, speed **34**, reach **11**, ObjectSize 4, ModelSize 80; r4621 `CrabParasiteLargeCoast`, **120 / 216 / 120**, speed **47**, reach **15**, ObjectSize 4, ModelSize 110 | verified | `lookup.py monstervarieties "Id=CrabParasite(Small\|Medium\|Large)Coast" --cols Id,Name,MonsterTypesKey,LifeMultiplier,DamageMultiplier,ExperienceMultiplier,AttackSpeed,MovementSpeed,MaximumAttackDistance,MinimumAttackDistance,ObjectSize,ModelSizeMultiplier` |
| F2 | T:monstertypes r1560 `CrabParasiteSmallCoast`: Accuracy 100, Armour **0**, Evasion **50**, DamageSpread **20**, BaseDamageIgnoresAttackSpeed true, no MonsterResistancesKey; r1564 `CrabParasiteMediumCoast`: the same; r1568 `CrabParasiteLargeCoast`: Accuracy 100, Armour **50**, Evasion **0**, spread 20, true, none. What BaseDamageIgnoresAttackSpeed does is not in the tables: not used (**unverified**) | verified | `lookup.py monstertypes "Id=CrabParasite(Small\|Medium\|Large)Coast" --cols Id,Accuracy,Armour,Evasion,DamageSpread,BaseDamageIgnoresAttackSpeed,MonsterResistancesKey` |
| F3 | Pack (next slice, for context): T:monsterpacks r2 `Act1-CoastCrabs`, areas `1_1_2`, `1_1_2a`, MinCount 2, MaxCount 4, BossMonsterSpawnChance **80**, BossMonsterCount 1, boss `CrabParasiteLargeCoast`; entries T:monsterpackentries r4990 small weight 50, r4991 medium 20, r4992-r4995 Kelp, Shore, Coconut, Spider 10 each | verified | `lookup.py monsterpacks "Id==Act1-CoastCrabs"`; `lookup.py monsterpackentries "MonsterPacksKey==Act1-CoastCrabs" --cols MonsterVarietiesKey,Weight` |
| F4 | Clips (all three sizes, one rig): `attack` 1000 ms, event `contact` at **366** ms; `run` 700 ms; `death` 2666 ms | verified | reference 132 F5 (`rig.amd`) |
| F5 | Sheets (spec 132): every size's `attack` 11 frames × 6 updates = **66 updates**; `walk` 7 × 6; `death` 14 × 12 = 168 updates, `looping=false` | verified | `resources/poe/savagecrab/*.properties` |
| F6 | Level 2 row (T:defaultmonsterstats r1, in `resources/monster_stats.txt` line 7): Damage **5.56**, Life **26**, Experience **20**, Evasion **86**, Accuracy **15**, Armour **23**. Rarity rules (`resources/monster_mods.txt`): magic life ×2.48, experience ×3.5, attack speed +20 %, damage ×1.30 × 0.80; rare life ×4.90, experience ×8.5, attack speed +33 % | verified (project files, from the tables) | reference 131 F8, F9 |
| F7 | Real pictures: **none found**. `video-frames.py search "path of exile act 1 the coast crabs gameplay"` lists `CSHQVGw9qFE`, `SLdOs13v7nk` and others; `video-frames.py frames uxxlZP_ED0g 0 70 5` (the 1:10 Coast / Savage Crab video of reference 132 F9) failed again: "ffmpeg exited with code 143" | verified (tried) | this session |
| F8 | Project rules: walking speed `Player.BASE_SPEED` (7 px per update) × MovementSpeed / `BASE_SPEED_UNITS` (37) (`Creature.WALK_SPEED`; the scale is **unverified**); 8.7 px per unit (`Player.PIXELS_PER_UNIT`, **unverified**); the Drowned's reach 70 px, blow reach 95; experience penalty only beyond 3 + level / 16 levels (`Experience`) | verified (code) | `Creature.java` lines 24-28, `Player.java` lines 44-66, `Monster.java` lines 52-54, `Experience.java` lines 9-29 |

## What to look for
- In the pictures: the crab of its own size (spec 132's sheets) walking toward the Marauder, swinging next to him
  with a plate reading "Savage Crab", and lying dead on its last death frame.
- In `notes.txt`: the numbers below.

## Worked out (the criteria's numbers)
Code: `MonsterStats` (life `Math.round`, experience `Math.round(Experience[L] × percent / 100)`, attack updates
`round(ms / 1000 × 60)`, armour / evasion = level value × type percent / 100, not rounded).

- **Life, level 2** (AC2): small 26 × 0.55 = 14.3 → **14**; × 2.48 = 35.46 → **35**; × 4.90 = 70.07 → **70**.
  Medium 26 × 0.83 = 21.58 → **22**; 53.52 → **54**; 105.74 → **106**. Large 26 × 1.20 = 31.2 → **31**; 77.38 →
  **77**; 152.88 → **153**.
- **Experience, level 2** (AC2): small 20 × 0.50 = **10**, × 3.5 = **35**, × 8.5 = **85**. Medium 20 × 0.75 = **15**,
  52.5 → **53**, 127.5 → **128** (exact halves: ±1). Large 20 × 1.20 = **24**, **84**, **204**.
- **Attack time** (AC2): 1005 ms = 60.3 → **60** updates; magic 1005 / 1.20 = 837.5 ms = 50.25 → **50**; rare
  1005 / 1.33 = 755.6 ms = 45.3 → **45**.
- **Accuracy, armour, evasion** (AC2, AC4): accuracy 15 × 100 % = **15**; armour 23 × 50 % = **11.5** (large), 0
  else; evasion 86 × 50 % = **43** (small, medium), 0 (large).
- **Hits** (AC3): base 5.56 × 0.70 = **3.892**, ±20 % = 3.114-4.670; 5.56 × 1.58 = **8.785**, 7.028-10.542; 5.56 ×
  2.16 = **12.010**, 9.608-14.412. Rolled medium hits are kept to a tenth: 7.0 to 10.5; mean 8.785, the spread of one
  uniform roll 3.514 / √12 = 1.01, of the mean of 200 rolls 1.01 / √200 = 0.072: 8.4-9.2 is about ±5 of those.
- **Speed** (AC4, AC5): 7 × 25 / 37 = **4.730**, 7 × 34 / 37 = **6.432**, 7 × 47 / 37 = **8.892** px per update.
  Measured over 20 updates on open sand with a clear line: the step is the full speed while the distance left is
  more than reach + speed (largest case, large crab from 450 px: after 23 updates 450 - 23 × 8.9 = 245 px > 131 +
  9). Limits about ±10 % (gliding along a pebble or a rounding of the start update).
- **Reach** (AC4, AC6): 8 × 8.7 = **69.6**, 11 × 8.7 = **95.7**, 15 × 8.7 = **130.5** px; blow reach + 25: **94.6,
  120.7, 155.5** (the Drowned's 70 / 95).
- **Blow moment** (AC4, AC6): 366 / 1000 = **0.366**; `getStateProgress` = updates × rate / 66, so the blow is on the
  first update with updates ≥ 24.2: update **25**. Limit 20-32 allows another reading of the first update.
- **Between swings** (AC6): the rest is 60 updates but the swing lasts 66 (F5) and a monster in its ATTACK state
  can't start another: 66 or 67. Limit 60-70.
- **Death** (AC7): 14 frames, last index **13**; experience with no penalty: level 1 against level 2 differs by 1,
  under the safe 3 + 1 / 16 = 3: **10 / 15 / 24**.
- **Frame time** (AC8): spec 132 drew 24 crab sprites up to 227 px wide at well under 16.7 ms (spec 130: 16 crabs
  7.47 ms average); 9 crabs with path finding for 3 Drowned-like monsters each is less than a Strand instance's ~45
  monsters.

## Search queries used
- `video-frames.py search "path of exile act 1 the coast crabs gameplay"` (F7); `video-frames.py frames uxxlZP_ED0g
  0 70 5`: failed (ffmpeg 143).
