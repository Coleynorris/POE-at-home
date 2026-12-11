# Reference: the Kelp Crab and the Shore Crab as monsters

Status: **verified** (game data table or file, looked up with `lookup.py` or read on 2026-12-11 by the planner, or
the project's own files) or **unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`). This
slice is numbers and behaviour. The look is spec 129's sheets. No real picture or video was found (F6), so nothing is
compared with the real game.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monstervarieties r6586 `Metadata/Monsters/CrabMonsters/CrabKelpCoast`, Name "Kelp Crab", type `CrabKelpCoast`, LifeMultiplier **85**, DamageMultiplier **60**, ExperienceMultiplier **50**, AttackSpeed **1500**, MovementSpeed **29**, MaximumAttackDistance **8**, MinimumAttackDistance 6, ObjectSize 3, ModelSizeMultiplier 100, AO `CrabKelp.ao`. r6587 `.../CrabNimbleCoast`, Name "Shore Crab", type `CrabNimbleCoast`, **78 / 65 / 50**, AttackSpeed **1500**, MovementSpeed **29**, MaximumAttackDistance **7**, MinimumAttackDistance 6, ObjectSize 3, ModelSize 100, AO `CrabNimble.ao`. (r6580, r6581, r7468 are other Kelp Crab rows, not the Coast's.) | verified | `lookup.py monstervarieties "Name=(Kelp\|Shore) Crab" --cols Id,Name,MonsterTypesKey,LifeMultiplier,DamageMultiplier,ExperienceMultiplier,AttackSpeed,MovementSpeed,MaximumAttackDistance,MinimumAttackDistance,ObjectSize,ModelSizeMultiplier,AOFiles` |
| F2 | T:monstertypes r1575 `CrabKelpCoast` and r1577 `CrabNimbleCoast`: Accuracy 100, Armour **50**, Evasion **0**, DamageSpread **20**, BaseDamageIgnoresAttackSpeed false, no MonsterResistancesKey. Both varieties' GrantedEffectsKeys: `MeleeAtAnimationSpeed` (what it changes is not in these tables: not used, **unverified**) | verified | `lookup.py monstertypes "Id=^Crab(KelpCoast\|NimbleCoast)$" --cols Id,Accuracy,Armour,Evasion,DamageSpread,BaseDamageIgnoresAttackSpeed,MonsterResistancesKey`; `lookup.py monstervarieties "Id=CrabMonsters/Crab(KelpCoast\|NimbleCoast)$" --cols Id,TagsKeys,GrantedEffectsKeys` |
| F3 | TagsKeys, the same for both rows: `beast, crustacean_beast, extra_extra_small_height, hard_armour, is_unarmed, medium_movement, melee, not_dex, not_int, physical_affinity, puncturing_weapon, red_blood` (12) | verified | same lookup as F2 |
| F4 | Clips (`rig.amd`, extracted to `C:\Projects\poe-extract\out\m02_smallcrabs\art\models\pet\`): Kelp (`crab-kelp`) `attack_01` once 1000 ms, event `contact` at **600** ms; `death_01` 1300 ms; `run_01` 1000 ms. Shore (`crab-nimble`) `attack_01` once 1000 ms, `contact` at **433** ms; `death_01` 1200 ms; `run_01` 800 ms | verified | the two `rig.amd` files (UTF-16 text, read this session) |
| F5 | Sheets (spec 129): Kelp `attack` 11 frames × 6 updates = **66 updates**, `walk` 10 × 6, `death` **14** frames × 6, `looping=false`; Shore `attack` 11 × 6 = **66**, `walk` 8 × 6, `death` **13** × 6, `looping=false` | verified | `resources/poe/kelpcrab/*.properties`, `resources/poe/shorecrab/*.properties` |
| F6 | Real pictures: **none found**. `video-frames.py search "path of exile the coast kelp crab"` (this session) returned no Coast footage (a 3.29 Hailrake video and unrelated videos); earlier downloads of Coast videos failed (reference 133 F7: ffmpeg exit 143; reference 129 F9). The wiki has a Shore Crab picture (BACKLOG 129, claude-look) but this slice compares no look | verified (tried) | this session |
| F7 | Pack (later slice, for context): T:monsterpackentries r4992 Kelp and r4993 Shore, weight 10 each, in `Act1-CoastCrabs` (r4990 small Savage Crab 50, r4991 medium 20, r4994 Coconut 10, r4995 Spider 10) | verified | `lookup.py monsterpackentries "MonsterPacksKey==Act1-CoastCrabs" --cols MonsterVarietiesKey,Weight` |
| F8 | Level 2 row (T:defaultmonsterstats r1, `resources/monster_stats.txt` line 7): Damage **5.56**, Life **26**, Experience **20**, Evasion 86, Accuracy **15**, Armour **23**. Rarity rules (`resources/monster_mods.txt` lines 12-13): magic life +148 % final (×2.48), experience +250 % (×3.5), attack speed +20 %; rare life +390 % (×4.90), experience +750 % (×8.5), attack speed +33 % | verified (project files, from the tables) | the two files |
| F9 | Project rules: walking speed `Player.BASE_SPEED` (7 px per update) × MovementSpeed / `BASE_SPEED_UNITS` (37) (`Creature.WALK_SPEED`; the scale is **unverified**); 8.7 px per unit (`Player.PIXELS_PER_UNIT`, **unverified**); the Drowned's reach 70 px, blow reach 95; the blow lands on the first update with `getStateProgress()` (updates × rate / sheet duration) ≥ `hitMoment`; a new swing starts only after `attackRestUpdates()` = attack time / attack speed and only out of the ATTACK state | verified (code) | `Creature.java` lines 24-28 and 324-326, `Player.java` lines 47-66, `Monster.java` lines 52-56, 230-238, 355-364, 903-905 |

## What to look for
- In the pictures: the crab of its own kind (spec 129's sheets) walking toward the Marauder, swinging next to him
  with a plate reading "Kelp Crab", and the Shore Crab lying dead on its last death frame.
- In `notes.txt`: the numbers below.

## Worked out (the criteria's numbers)
Code: `MonsterStats` (life `Math.round(base × factor)`, experience `Math.round(Experience[L] × percent / 100)`,
attack updates `round(ms / attack speed / 1000 × 60)`, armour / evasion = level value × type percent / 100, not
rounded).

- **Life, level 2** (AC2): Kelp 26 × 0.85 = 22.1 → **22**; × 2.48 = 54.81 → **55**; × 4.90 = 108.29 → **108**. Shore
  26 × 0.78 = 20.28 → **20**; × 2.48 = 50.29 → **50**; × 4.90 = 99.37 → **99**.
- **Experience, level 2** (AC2): both 20 × 0.50 = **10**, × 3.5 = **35**, × 8.5 = **85**.
- **Attack time** (AC2): 1500 ms = **90** updates; magic 1500 / 1.20 = 1250 ms = **75**; rare 1500 / 1.33 = 1127.8 ms
  = 67.67 → **68**.
- **Accuracy, armour, evasion** (AC2, AC4): accuracy 15 × 100 % = **15**; armour 23 × 50 % = **11.5**; evasion 86 ×
  0 % = **0**.
- **Hits** (AC3): Kelp 5.56 × 0.60 = **3.336**, ±20 % = 2.669-4.003; Shore 5.56 × 0.65 = **3.614**, 2.891-4.337.
  Rolled hits are kept to a tenth: Kelp 2.7-4.0, Shore 2.9-4.3 (limits 2.6-4.1 and 2.8-4.4 leave a tenth for the
  rounding). Mean of 200 uniform rolls: Kelp width 1.334, spread 1.334 / √12 = 0.385, of the mean 0.385 / √200 = 0.027;
  3.20-3.47 is about ±5 of those around 3.336. Shore width 1.446, 0.417, 0.030; 3.47-3.76 around 3.614.
- **Speed** (AC4, AC5): 7 × 29 / 37 = **5.486** px per update for both. Over 20 updates from the 3rd WALK update the
  step is the full speed while the distance left is more than reach + speed: from 450 px, after 23 updates 450 − 23 ×
  5.49 = 324 px > 69.6 + 5.5. Limits 4.9-6.1 (about ±10 %: gliding along a pebble or a rounding of the start update).
- **Reach** (AC4, AC6): Kelp 8 × 8.7 = **69.6**, Shore 7 × 8.7 = **60.9** px; blow reach + 25: **94.6**, **85.9**.
- **Blow moment** (AC4, AC6): Kelp 600 / 1000 = **0.600**, Shore 433 / 1000 = **0.433**. A normal crab plays the
  attack sheet at rate 1 (`attackAnimationRate` = attack speed 1), so the progress is updates / 66: Kelp blow on the
  first update ≥ 39.6, update **40**; Shore ≥ 28.6, update **29**. Limits Kelp 36-44, Shore 25-33 (±4 for another
  reading of the first update); they don't overlap, so the log shows each crab uses its own moment.
- **Between swings** (AC6): rest 90 updates; the swing (66) is over before the rest, so 90 (or 91 with the tick
  order). Limit 85-97.
- **Death** (AC7): Kelp 14 frames, last index **13**; Shore 13 frames, last index **12**. Experience with no penalty:
  level 1 against level 2 differs by 1, within the safe 3 + 1 / 16 = 3 levels (`Experience`): **10** each.
- **Frame time** (AC8): spec 130 drew 16 crab sprites at 7.47 ms average; 8 crabs, each with one path search every
  half second as a Drowned, are fewer than a Strand instance's ~45 monsters. 16.7 ms is one frame at 60 updates.

## Search queries used
- `video-frames.py search "path of exile the coast kelp crab"` (F6): no Coast footage in the results.
