# Reference: the male and female Cannibals as monsters

Each fact is **verified** or **unverified**. Verified means it comes from a game data table or file, looked up with
`lookup.py` or read by the planner on 2026-12-11, or from the project's own files. Game data wins over the wiki
(`tools/agent-loop/GAME_DATA.md`). This slice is about numbers and behaviour; the look comes from the sheets of
specs 141 and 142. The real pictures (V1 to V3) are for the name plate and the general look only.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monstervarieties r2964 `Metadata/Monsters/Cannibal/CannibalMale`, Name "Cannibal", type `CannibalMale`. LifeMultiplier **100**, DamageMultiplier **100**, ExperienceMultiplier **100**, AttackSpeed **1995**, MovementSpeed **38**, MaximumAttackDistance **12**, MinimumAttackDistance 4, ObjectSize 3, ModelSizeMultiplier 100. GrantedEffectsKeys `MeleeAtAnimationSpeed`, `ScavengerThrow`, `EASCannibalTaunt`. r2924 `.../CannibalFemale`, Name "Cannibal", type `CannibalFemale`: the same numbers except MaximumAttackDistance **6**, with the same skills. (r2967 `CannibalMaleThrowFire` and r2931 `CannibalFemaleThrowFire` have the same numbers with `ScavengerThrowFire`: later slices) | verified | `lookup.py monstervarieties "Id=Cannibal/Cannibal(Male\|MaleThrowFire\|MaleChampion)$" --cols ...`; `lookup.py monstervarieties "Id=Cannibal" --cols ... --limit 40` |
| F2 | T:monstertypes r1174 `CannibalMale` and r1175 `CannibalFemale`: Accuracy 100, Armour **0**, Evasion **15**, DamageSpread **20**, BaseDamageIgnoresAttackSpeed false, no MonsterResistancesKey | verified | `lookup.py monstertypes "Id=^Cannibal" --cols Id,Accuracy,Armour,Evasion,DamageSpread,BaseDamageIgnoresAttackSpeed,MonsterResistancesKey` |
| F3 | TagsKeys. Male r2964: `bludgeoning_weapon, fast_movement, has_one_hand_mace, has_one_handed_melee, human, humanoid, light_armour, medium_height, melee, not_int, not_str, physical_affinity, ranged, red_blood` (14). Female r2924: `fast_movement, has_dagger, has_one_handed_melee, human, humanoid, light_armour, medium_height, melee, not_int, not_str, physical_affinity, ranged, red_blood, slashing_weapon` (14) | verified | same lookups as F1 (`--cols Id,TagsKeys`) |
| F4 | Clips (`rig.amd.json` under `C:\Projects\poe-extract\out\m05_cannibal\json\art\models\monsters\cannibals\`). Male `attack1`: once, **1333** ms, `contact` at **766**. Female `attack1`: once, **1333** ms, `contact` at **699**. Both `.act` files list `Melee = "attack1,attack2,attack3"`; the sheets of specs 141 and 142 use attack1 | verified | `male\rig.amd.json`, `female\rig.amd.json` (read this session); references 141 F6, 142 F7 |
| F5 | Walk stance: T:mods r6490 `StanceScavengerWalkMale___` and r6489 `StanceScavengerWalkFemale_`, `stance_movement_speed_+%_final` **−58** / **−52**. When the game uses this stance (before or after noticing the player) is **unverified**, so it is not used | verified (rows); use **unverified** | `lookup.py mods "Id=^StanceScavengerWalk(Male\|Female)" --cols Id,StatsKey1,Stat1Min,Stat1Max` |
| F6 | Sheets (specs 141 and 142). Male: `attack` 14 frames × 6 = **84 updates**, `walk` 10 × 6 looping, `death` **19** frames, not looping. Female: `attack` 14 × 6 = **84**, `walk` 8 × 6 looping, `death` **18** frames, not looping | verified | `resources/poe/cannibal/cannibal_{male,female}_{attack,walk,death}.properties` |
| F7 | Level 2 row (T:defaultmonsterstats r1, `resources/monster_stats.txt` line 7): Damage **5.56**, Life **26**, Experience **20**, Evasion **86**, Accuracy **15**, Armour 23. Rarity rules (`resources/monster_mods.txt` lines 12-13): magic life ×2.48, experience +250 %, attack speed +20 %; rare life ×4.90, experience +750 %, attack speed +33 % | verified | `lookup.py defaultmonsterstats DisplayLevel==2`; the two project files |
| F8 | Project rules: walking speed = `Player.BASE_SPEED` (7) × MovementSpeed / `BASE_SPEED_UNITS` (37) (**unverified** scale); 8.7 px per unit (`Player.PIXELS_PER_UNIT`, **unverified**); `hitReach` = `attackReach` + `BLOW_MARGIN` 25 (`Monster.java` line 219, 224-229); evasion = level evasion × type % / 100 (`MonsterStats.java` line 175-176); attack updates = round(ms / speed / 1000 × 60) (line 191); life `Math.round` (line 110); body radius 12 (`Monster.java` line 76), so a female can close in to 52.2 px | verified (code) | the files named |

## What to look for in reference pictures
- **V1** (`tools/agent-loop/runs/.web-cache/video/flkf3ziI3A8/96-124-2/f003.jpg`, t = 100 s) and **V2** (same folder,
  `f005.jpg`, t = 104 s; V2 opened this session, V1 described by reference 141): lean, pale Cannibals with dark loincloths on The Coast's sand. In V2
  one walks at the top of the screen (≈ 710, 85) with his club raised. They come at the player in a group.
- **V3** (`tools/agent-loop/runs/.web-cache/video/flkf3ziI3A8/60-240-15/f005.jpg`, t = 120 s; opened this session): a
  hovered Cannibal with a red outline at ≈ (535, 200). The plate at the top of the screen reads **"Cannibal"** with
  "Resists Chaos" under it. The project's plate is checked for the name only, and the subtitle is not part of this
  slice.
- In the captures: the female walking toward the Marauder, the male swinging next to him with the plate reading
  "Cannibal", and the dead male on his last death frame.

Video `flkf3ziI3A8` is "Path of Exile : Mercy Mission & Cannibals ( Templar Gameplay ) Act 1" (PoE 1, 1280×720),
saved by the spec 141 planner with `video-frames.py frames`.

## Worked out (the criteria's numbers)
- **Life, level 2** (AC2): 26 × 1.00 = **26**; × 2.48 = 64.48 → **64**; × 4.90 = 127.4 → **127** (both sexes).
- **Experience** (AC2): 20 × 1.00 = **20**; × 3.5 = **70**; × 8.5 = **170**.
- **Attack time** (AC2): 1995 ms × 60 / 1000 = 119.7 → **120** updates. Magic: 1995 / 1.20 = 1662.5 ms → 99.75 →
  **100**. Rare: 1995 / 1.33 = 1500.0 ms → **90**.
- **Accuracy, armour, evasion** (AC2, AC4): 15 × 100 % = **15**; 23 × 0 % = **0**; 86 × 15 % = **12.9**.
- **Hits** (AC3): 5.56 × 1.00 = **5.56**, ±20 % = **4.448-6.672**. Rolled hits are kept to a tenth (`MonsterStats`
  line 160), so they fall in 4.4-6.7; the limits 4.3 and 6.8 leave a tenth for the rounding. Mean of 200 uniform
  rolls: the width is 2.224, so one roll's spread is 2.224 / √12 = 0.642 and the mean's is 0.642 / √200 = 0.045.
  5.33-5.79 is about ±5 of those around 5.56.
- **Speed** (AC4, AC5): 7 × 38 / 37 = **7.189** px per update for both. From 450 px, after 23 updates the Cannibal is
  at 450 − 23 × 7.19 = 285 px, still more than the male's reach + one step (104.4 + 7.2), so all 20 measured steps are
  full steps. Limits 6.5-7.9 are about ±10 %.
- **Reach** (AC4, AC6): male 12 × 8.7 = **104.4** px, female 6 × 8.7 = **52.2**; blow reach + 25: **129.4**,
  **77.2**.
- **Blow moment** (AC4, AC6): male 766 / 1333 = **0.5746**, female 699 / 1333 = **0.5244**. A normal Cannibal plays
  the attack sheet at rate 1, so the progress is updates / 84. The male's blow comes on the first update ≥ 48.27, which
  is update **49**; the female's on the first update ≥ 44.05, update **45**. The limits (male 45-53, female 41-49)
  allow ±4 for another reading of the first update.
- **Between swings** (AC6): the rest is 120 updates, and the swing (84) is over before it ends, so swings start 120
  (or 121 with the tick order) updates apart. The limit 114-127 leaves about 5 % of room.
- **Death** (AC7): male 19 frames, so the last index is **18**; female 18 frames, last index **17**. Experience with no
  penalty: level 1 against level 2 differ by 1 level, inside the safe range (`Experience`), so the Marauder gains
  **20** each.
- **Frame time** (AC8): spec 134 drew 8 crabs chasing under 16.7 ms. The Cannibal sheets have larger frames (up to
  272 × 221), and spec 143 drew 16 Fire-eaters (frames up to 312 × 255) under 16.7 ms. 16.7 ms is one frame at 60
  updates per second.

## Search queries used
- None new: the frames of video `flkf3ziI3A8` saved for spec 141 show Cannibals on The Coast and their plate (V1 to
  V3); two of them were opened again this session.
