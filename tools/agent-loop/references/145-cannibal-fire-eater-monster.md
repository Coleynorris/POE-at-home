# Reference: the Cannibal Fire-eater as a monster (melee only)

Each fact is **verified** or **unverified**. Verified means it comes from a game data table or file, looked up with
`lookup.py` or read by the planner on 2026-12-11, or from the project's own files. Game data wins over the wiki
(`tools/agent-loop/GAME_DATA.md`). This slice is about numbers and behaviour; the look is spec 143's sheets.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monstervarieties r2992 `Metadata/Monsters/Cannibal/CannibalMaleChampion`, Name **"Cannibal Fire-eater"**, type `CannibalChampion`. LifeMultiplier **144**, DamageMultiplier **120**, ExperienceMultiplier **120**, AttackSpeed **1995**, MovementSpeed **44**, MaximumAttackDistance **12**, MinimumAttackDistance 4, ObjectSize 3. GrantedEffectsKeys `MeleeAtAnimationSpeed`, `MonsterFlameRedCannibal`, `GTCannibalFlameBreathe`. Weapon1 `CannibalMace_` (club), Weapon2 `ScavengerThrowTorch` (torch) | verified | `lookup.py monstervarieties "Id=Cannibal/CannibalMaleChampion$" --cols Id,Name,MonsterTypesKey,LifeMultiplier,DamageMultiplier,ExperienceMultiplier,AttackSpeed,MovementSpeed,MaximumAttackDistance,MinimumAttackDistance,GrantedEffectsKeys,TagsKeys,...` |
| F2 | T:monstertypes r1183 `CannibalChampion`: Accuracy 100, Armour **0**, Evasion **15**, DamageSpread **20**, MonsterResistancesKey null (as r1174 `CannibalMale` and r1175 `CannibalFemale`) | verified | `lookup.py monstertypes "Id=^Cannibal" --cols Id,Accuracy,Armour,Evasion,DamageSpread,MonsterResistancesKey` |
| F3 | TagsKeys of r2992 (15): `bludgeoning_weapon, caster, fast_movement, fire_affinity, has_one_hand_mace, has_one_handed_melee, human, humanoid, light_armour, medium_height, melee, not_int, not_str, physical_affinity, red_blood` | verified | same lookup as F1 |
| F4 | `MaleCannibalChampion.act`: `Melee = "attack_torch_01,attack_torch_02,attack_torch_03"`, `Run = "run_torch"`, `Death = "soul_suck, ..."`. Male `rig.amd`: `attack_torch_01` **1333** ms, `contact` at **766** | verified (reference 143 F6, read from the files on 2026-12-11) | `C:\Projects\poe-extract\out\m05_cannibal\metadata\monsters\cannibal\malecannibalchampion.act`; `...\json\art\models\monsters\cannibals\male\rig.amd.json` |
| F5 | Sheets (spec 143): `cannibal_fireeater_attack` 14 frames × 6 = **84 updates**, not looping; `walk` (run_torch) 7 × 6, looping; `death` **19** frames, not looping; `idle` 30, `flinch` 7, `breath` 10 × 2 (not used here) | verified | `resources/poe/cannibal/cannibal_fireeater_*.properties` |
| F6 | The other skills, for later slices: T:grantedeffects r10566 `GTCannibalFlameBreathe` (CastTime 330, `geometry_trigger`, stat set r10548 `skill_repeat_count` 2); r2382 `MonsterFlameRedCannibal` (CastTime 333, `totem_fire_spray_triggerable`, stat set r2391: projectile, always pierce, 3 more projectiles, `skill_repeat_count` 2, `spell_maximum_action_distance_+%` −75) | verified | `lookup.py grantedeffects Id==MonsterFlameRedCannibal`; `lookup.py grantedeffects "Id=^(...GTCannibalFlameBreathe...)$"`; `lookup.py grantedeffectstatsets "Id=^(GTCannibalFlameBreathe\|MonsterFlameRedCannibal)$"` |
| F7 | Where he appears on The Coast: T:monsterpackentries r6, pack `1_1_2-cannibalfire`, Weight **4** (the others: male 40, female 40, the two ThrowFire kinds 8 each); not in `1_1_2-bosspack` (r7-r10) | verified | `lookup.py monsterpackentries MonsterPacksKey==1_1_2-cannibalfire`; `... MonsterPacksKey==1_1_2-bosspack` |
| F8 | Level 2 row (T:defaultmonsterstats r1): Damage **5.56**, Life **26**, Experience **20**, Evasion **86**, Accuracy **15**, Armour 23. Rarity rules (`resources/monster_mods.txt`): magic life ×2.48, experience +250 %, attack speed +20 %; rare life ×4.90, experience +750 %, attack speed +33 % | verified | reference 144 F7; the project file |
| F9 | Project rules: speed = `Player.BASE_SPEED` (7) × MovementSpeed / `BASE_SPEED_UNITS` (37) (**unverified** scale); 8.7 px per unit (`Player.PIXELS_PER_UNIT`, **unverified**); `hitReach` = `attackReach` + 25; life `Math.round(baseLife × lifeFactor)` (`MonsterStats.java` line 103-111); experience `Math.round(Experience[L] × percent / 100)` (line 205-206); hit range = base hit ± DamageSpread % (line 122-141), rolls kept to a tenth (line 159-160) | verified (code) | the files named |

## Pictures
No real picture of a Cannibal Fire-eater was found this session. The Fire-eater is rare on The Coast (F7: weight 4
of 100 in one placed pack). `video-frames.py search` found Fire Fury videos (`cLt2k3h7HLY`) and Fire-eater spectre
videos (`R3b2yFT4RSE` and others), but `video-frames.py frames cLt2k3h7HLY 0 40 4` did not finish in 5 minutes (it
left only a partial `clip.mp4.part`, as an earlier try had), and the `R3b2yFT4RSE` folder is empty. So the look,
walk and swing are not compared with the real game (spec: Out of scope, "no reference found"). The plate's text
"Cannibal Fire-eater" comes from the table's Name (F1); spec 144's frame V3 (video `flkf3ziI3A8`,
`tools/agent-loop/runs/.web-cache/video/flkf3ziI3A8/60-240-15/f005.jpg`, t = 120 s) shows how a Cannibal's plate
looks at the top of the screen.

In the captures: the Fire-eater (spec 143's sheets: grey-blue skin, teal cloth, a club in the right hand, a raised
torch in the left) walking toward the Marauder, swinging next to him with the plate reading "Cannibal Fire-eater",
and dead on his last death frame.

## Worked out (the criteria's numbers)
- **Life, level 2** (AC2): 26 × 1.44 = 37.44 → **37**; × 2.48 = 92.85 → **93**; × 4.90 = 183.46 → **183**.
- **Experience** (AC2, AC7): 20 × 1.20 = **24**; × 3.5 = **84**; × 8.5 = **204**. A level 1 Marauder against a
  level 2 monster is inside the safe range (`Experience`, as spec 144 AC7), so he gains **24**.
- **Attack time** (AC2): 1995 ms × 60 / 1000 = 119.7 → **120** updates; magic 1995 / 1.20 = 1662.5 ms → 99.75 →
  **100**; rare 1995 / 1.33 = 1500 ms → **90** (the same as spec 144).
- **Accuracy, armour, evasion** (AC2, AC4): 15 × 100 % = **15**; 23 × 0 % = **0**; 86 × 15 % = **12.9**.
- **Hits** (AC3): 5.56 × 1.20 = 6.672 → **6.67**; ±20 % = 5.3376-8.0064 → **5.34-8.01**. Rolls kept to a tenth fall
  in 5.3-8.0; the limits 5.2 and 8.1 leave a tenth for the rounding. Mean of 200 uniform rolls: width 2.669, one
  roll's spread 2.669 / √12 = 0.770, the mean's 0.770 / √200 = 0.054; 6.40-6.94 is about ±5 of those around 6.67.
- **Speed** (AC4, AC5): 7 × 44 / 37 = **8.324** px per update (the male: 7 × 38 / 37 = 7.189). From 450 px, after
  23 updates he is at 450 − 23 × 8.32 = 258.6 px, still more than his reach + one step (104.4 + 8.3), so the 20
  measured steps are full steps. Limits 7.5-9.2 are about ±10 %.
- **Reach** (AC4, AC6): 12 × 8.7 = **104.4** px; blow reach + 25 = **129.4**.
- **Blow moment** (AC4, AC6): 766 / 1333 = **0.5746**. The attack sheet is 84 updates at rate 1, so the blow comes
  on the first update ≥ 0.5746 × 84 = 48.27, update **49**; limits 45-53.
- **Between swings** (AC6): the rest is 120 updates and the swing (84) ends before it, so 120 (or 121 with the tick
  order); limits 114-127.
- **Death** (AC7): 19 frames, last index **18**.
- **Frame time** (AC8): spec 143 drew 16 Fire-eater figures (frames up to 312 × 255) under 16.7 ms and spec 144 had
  8 fighting Cannibals under 16.7 ms; 8 Fire-eaters fighting are the same load.

## Search queries used
- `video-frames.py search "path of exile cannibal fire-eater coast act 1"` (nothing useful),
  `"path of exile the coast fire fury"`, `"\"Fire-eater\" path of exile"`, `"path of exile the ledge act 1 kuduku"`.
