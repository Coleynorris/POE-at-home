# Reference: the Coconut Crab and the Spider Crab as monsters

Status: **verified** (game data table or file, looked up with `lookup.py` or read on 2026-12-11 by the planner, or
the project's own files) or **unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`). This
slice is numbers and behaviour. The look is spec 130's sheets. No real picture or video was found (F6), so nothing is
compared with the real game.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monstervarieties r6588 `Metadata/Monsters/CrabMonsters/CrabCoconutCoast`, Name "Coconut Crab", type `CrabCoconutCoast`, LifeMultiplier **90**, DamageMultiplier **50**, ExperienceMultiplier **50**, AttackSpeed **1500**, MovementSpeed **29**, MaximumAttackDistance **8**, MinimumAttackDistance 6, ObjectSize 3, ModelSizeMultiplier 100, AO `CrabCoconut.ao`. r6589 `.../CrabSpiderCoast`, Name "Spider Crab", type `CrabSpiderCoast`, **83 / 75 / 50**, AttackSpeed **1500**, MovementSpeed **26**, MaximumAttackDistance **11**, MinimumAttackDistance 6, ObjectSize 3, ModelSize 100, AO `CrabSpider.ao`. Not the Coast's: r6578 `CrabCoconut` and r6584 `CrabSpider` (100 / 100 / 100, movement 28 / 29), r6579 / r6585 Bleached, r6590 `CrabCoconutEmerge`, r6796 bestiary, r7467 / r7470 Delve, r8202 / r8206 Blight, r10816-r10818 Deepwater. Note: the TODO line gives no MovementSpeed for these two; the table's 26 for the Spider Crab is used | verified | `lookup.py monstervarieties "Name=(Coconut\|Spider) Crab" --cols Id,Name,MonsterTypesKey,LifeMultiplier,DamageMultiplier,ExperienceMultiplier,AttackSpeed,MovementSpeed,MaximumAttackDistance,MinimumAttackDistance,ObjectSize,ModelSizeMultiplier,AOFiles` |
| F2 | T:monstertypes r1572 `CrabCoconutCoast` and r1579 `CrabSpiderCoast`: Accuracy 100, Armour **50**, Evasion **0**, DamageSpread **20**, BaseDamageIgnoresAttackSpeed false, no MonsterResistancesKey. Both varieties' GrantedEffectsKeys: `MeleeAtAnimationSpeed` (not used, **unverified** what it changes) | verified | `lookup.py monstertypes "Id=^Crab(CoconutCoast\|SpiderCoast)$" --cols Id,Accuracy,Armour,Evasion,DamageSpread,BaseDamageIgnoresAttackSpeed,MonsterResistancesKey` |
| F3 | TagsKeys. r6588 Coconut: `beast, crustacean_beast, extra_extra_small_height, hard_armour, is_unarmed, medium_movement, melee, not_dex, not_int, physical_affinity, puncturing_weapon, red_blood` (12, the Kelp Crab's). r6589 Spider: `beast, crustacean_beast, extra_small_height, hard_armour, is_unarmed, melee, not_dex, not_int, physical_affinity, puncturing_weapon, red_blood, slow_movement` (12) | verified | `lookup.py monstervarieties "Id=CrabMonsters/Crab(CoconutCoast\|SpiderCoast)$" --cols Id,TagsKeys,GrantedEffectsKeys` |
| F4 | Clips (`rig.amd`, `C:\Projects\poe-extract\out\m02_smallcrabs\art\models\pet\`): Coconut (`crab-coconut`) `attack_01` once **1000** ms, event `contact` at **500** ms; `death_01` once 1300 ms; `run_01` loop 1000 ms. Spider (`crab-spider`) `attack_01` once **1000** ms, `contact` at **466** ms; `death_01` once 1333 ms; `run_01` loop 2000 ms | verified | the two `rig.amd` files (UTF-16 text, read this session) |
| F5 | Sheets (spec 130, `.properties` read this session): Coconut `attack` 128×110, 11 frames × 6 = **66 updates**; `walk` 92×92, 10 × 6; `death` **344×263, 14 frames × 6**, anchor 172,144, looping false (PNG 4816 × 2104). Spider `attack` 210×192, 11 × 6 = **66**; `walk` 193×154, 20 × 6; `death` 287×247, **14** × 6, looping false | verified | `resources/poe/coconutcrab/*.properties`, `resources/poe/spidercrab/*.properties` |
| F6 | Real pictures: **none found**. `video-frames.py search "path of exile act 1 the coast coconut crab spider crab"` (this session) returned two unrelated non-PoE videos; reference 134 F6 and 130 F9 found no Coast crab footage either | verified (tried) | this session |
| F7 | Pack (later slice): T:monsterpackentries `Act1-CoastCrabs` r4990 small Savage Crab 50, r4991 medium 20, r4992 Kelp 10, r4993 Shore 10, **r4994 Coconut 10, r4995 Spider 10**. r6590 `CrabCoconutEmerge` is not in it | verified | `lookup.py monsterpackentries "MonsterPacksKey==Act1-CoastCrabs" --cols MonsterVarietiesKey,Weight` |
| F8 | Level 2 row (`resources/monster_stats.txt` line 7, from T:defaultmonsterstats r1): Damage **5.56**, Life **26**, Experience **20**, Evasion 86, Accuracy **15**, Armour **23**. Rarity rules as reference 134 F8: magic life ×2.48, experience ×3.5, attack speed +20 %; rare ×4.90, ×8.5, +33 % | verified (project files) | `resources/monster_stats.txt`, `resources/monster_mods.txt` |
| F9 | Project rules (reference 134 F9): speed `Player.BASE_SPEED` 7 × MovementSpeed / 37 (**unverified** scale); 8.7 px per unit (**unverified**); blow reach + 25 px; blow on the first update with progress ≥ `hitMoment`; rest between swings = attack time / attack speed. `CoastCrab` and `SavageCrab` each declare `BLOW_MARGIN = 25` and set speed / reach / hitReach / hitMoment the same way (BACKLOG 133) | verified (code) | `src/Exile/actors/CoastCrab.java` lines 48-65, `SavageCrab.java` lines 41-58 |
| F10 | `trim_sheet.py --keep-every N` keeps frames 0, N, 2N, ..., shows each N times longer (`updatesPerFrame` × N) and crops every frame to the box the kept frames use | verified (script) | `C:\Projects\poe-extract\scripts\trim_sheet.py` lines 1-40 |

## What to look for
- In the pictures: the crab of its own kind (spec 130's sheets) walking toward the Marauder (Spider Crab), swinging
  next to him with a plate reading "Coconut Crab", and the Coconut Crab lying dead on its last death frame.
- In `notes.txt`: the numbers below.

## Worked out (the criteria's numbers)
Code: `MonsterStats` (life `Math.round(base × factor)`, experience `Math.round(Experience[L] × percent / 100)`,
attack updates `round(ms / attack speed / 1000 × 60)`, armour / evasion = level value × type percent / 100).

- **Life, level 2** (AC2): Coconut 26 × 0.90 = 23.4 → **23**; × 2.48 = 58.03 → **58**; × 4.90 = 114.66 → **115**.
  Spider 26 × 0.83 = 21.58 → **22**; × 2.48 = 53.52 → **54**; × 4.90 = 105.74 → **106**.
- **Experience** (AC2): both 20 × 0.50 = **10**, × 3.5 = **35**, × 8.5 = **85**.
- **Attack time** (AC2): 1500 ms = **90** updates; magic 1250 ms = **75**; rare 1127.8 ms = 67.67 → **68**.
- **Accuracy, armour, evasion**: 15 × 100 % = **15**; 23 × 50 % = **11.5**; 86 × 0 % = **0**.
- **Hits** (AC3): Coconut 5.56 × 0.50 = **2.78**, ±20 % = 2.224-3.336; Spider 5.56 × 0.75 = **4.17**, 3.336-5.004.
  Kept to a tenth: Coconut 2.2-3.3, Spider 3.3-5.0; limits 2.1-3.4 and 3.2-5.1 leave a tenth for rounding. Mean of
  200 uniform rolls: Coconut width 1.112, σ 1.112 / √12 = 0.321, of the mean 0.321 / √200 = 0.023; 2.67-2.89 is
  about ±5 of those around 2.78. Spider width 1.668, σ 0.482, of the mean 0.034; 4.00-4.34 is ±5 around 4.17.
- **Speed** (AC4, AC5): Coconut 7 × 29 / 37 = **5.486**; Spider 7 × 26 / 37 = **4.919** px per update. From 450 px
  the Spider Crab after 23 updates is 450 − 23 × 4.92 = 337 px away, more than its reach 95.7 + 4.9, so the 20 logged
  steps are full steps (Coconut: 324 > 75.1). Limits about ±10 %: Coconut 4.9-6.1, Spider 4.4-5.4.
- **Reach** (AC4): Coconut 8 × 8.7 = **69.6**, + 25 = **94.6**; Spider 11 × 8.7 = **95.7**, + 25 = **120.7**.
- **Unchanged crabs** (AC4, Scope 3; values of specs 133/134): Kelp 7 × 29 / 37 = 5.486, 69.6 / 94.6, 0.600; Shore
  5.486, 7 × 8.7 = 60.9 / 85.9, 0.433; Savage small 7 × 25 / 37 = 4.730, 69.6 / 94.6; medium 7 × 34 / 37 = 6.432,
  95.7 / 120.7; large 7 × 47 / 37 = 8.892, 15 × 8.7 = 130.5 / 155.5; Savage moment 366 / 1000 = 0.366.
- **Blow moment** (AC4, AC6): Coconut 500 / 1000 = **0.500**, Spider 466 / 1000 = **0.466**. Rate 1, attack sheet 66
  updates: Coconut blow on the first update ≥ 33.0, update **33**; Spider ≥ 30.76, update **31**. Limits ±3
  (Coconut 30-36, Spider 28-34) for another reading of the first update; they overlap (the clips differ by 34 ms),
  so AC4's logged `hitMoment` is what tells the two apart.
- **Between swings** (AC6): rest 90 updates; the swing (66) ends before it, so 90 or 91. Limit 85-97.
- **Coconut death sheet** (AC7): now 14 frames × 344 = 4816 × 8 × 263 = 2104 px; 4816 × 2104 × 4 = 40 532 224 bytes
  = **40.5 MB** decoded. With `--keep-every 2`: frames 0, 2, 4, 6, 8, 10, 12 = **7**, `updatesPerFrame` 6 × 2 =
  **12**, so 7 × 12 = **84** updates, as 14 × 6 before. The crop box of the kept frames is at most the old frame, so
  the PNG is at most 7 × 344 = 2408 × 2104 px = 20 265 472 bytes = **20.3 MB**. Last frame index **6** (the clip's old
  frame 12). Spider death 14 × 6 = **84** updates, last index **13**.
- **Experience on death** (AC7): level 1 against level 2 differs by 1, within the no-penalty band: **10** each.
- **Frame time** (AC8): spec 134 had 8 crabs of the same kind of work under 16.7 ms; the Spider Crab's walk sheet
  (3860 × 1232 px) is loaded once and shared.

## Search queries used
- `video-frames.py search "path of exile act 1 the coast coconut crab spider crab"` (F6): no PoE footage.
