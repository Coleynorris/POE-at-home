# Reference: the fire-throwing female Cannibal (PoE 1, Act 1), her torch stance, dagger and torch

Each fact is **verified** (game data on this PC, looked up with `lookup.py` or read by the planner on 2026-12-12, or the
project's own files and logged notes) or **unverified**. Game data wins over the wiki. Files are under
`C:\Projects\poe-extract\out\m05_cannibal\` (written `...`).

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monstervarieties r2931 `Metadata/Monsters/Cannibal/CannibalFemaleThrowFire`: Name "Cannibal", **`Stance` `stance3`**, ModelSizeMultiplier **100**, `AOFiles` **`Metadata/Monsters/Cannibal/Female_Cannibal.ao`**, `ACTFiles` `Metadata/Monsters/Cannibal/FemaleCannibal.act` (both the plain female's, r2924), `MonsterTypesKey` `CannibalFemale`, `MonsterSegmentsKey` `CannibalFemale`, `Weapon1_ItemVisualIdentityKeys` **`Dagger1`**, `Weapon2_ItemVisualIdentityKeys` **`ScavengerThrowTorch`**. r2924 has `Stance` "" and no Weapon2. The male fire-thrower r2967 is the same with `Male_Cannibal.ao` and `CannibalMace_` | verified | `lookup.py monstervarieties "Id=Cannibal/Cannibal(Male\|Female)(ThrowFire)?$" --cols Id,Name,Stance,ModelSizeMultiplier,AOFiles,ACTFiles,Weapon1_ItemVisualIdentityKeys,Weapon2_ItemVisualIdentityKeys,MonsterTypesKey,MonsterSegmentsKey` |
| F2 | `femalecannibal.act` line 23 on, `stance stance3`: `Idle = "idle_torch_01"`, `TakeHit = "flinch_torch_01"`, `Run = "walk_torch_01"`, `Melee = "attack_torch_01,attack_torch_02,attack_torch_03"`, `OffMelee = "attack_torch_left_01"`, `Throw = "throw_torch"`; no Death, so the default stance's `Death = "soul_suck, soul_suck1, soul_suck2"` (line 10) applies. Female `rig.amd` lengths (ms): idle_torch_01 **2866** (loop), walk_torch_01 **800** (loop), attack_torch_01 **1333** (once, `contact` at **699**), flinch_torch_01 **666** (once), throw_torch **1166** (once, `contact` and `torch_fire` at **599**), soul_suck **1766** (once). All six clips are in the female `rig.ast.json`, which also has the bones `L_Weapon` and `R_Weapon` | verified | `...\metadata\monsters\cannibal\femalecannibal.act`; `...\json\art\models\monsters\cannibals\female\rig.amd.json` and `rig.ast.json` (searched for each clip and bone name) |
| F3 | The held items: T:itemvisualidentity r7793 `Dagger1`, `AOFile2` `Metadata/Items/Weapons/OneHandWeapons/Daggers/Basetypes/Dagger1/Dagger1Held.ao` (spec 142: `rig_b13a384e.smd`, 87 indices = **29 triangles**); r10000 `ScavengerThrowTorch`, `AOFile2` `Metadata/Items/Weapons/OneHandWeapons/throw/monster/scavthrowtourch.ao` (`scavthrowtourch.fmt`, **90 triangles**, 62.1 units long; reference 147 F3). Hands: `female_cannibal.ao` plays `attack_torch_01`'s one-hand swing sound on `R_wrist` (line 770) and `throw_torch`'s throw sound on **`L_Weapon`** (line 1388), so dagger on `R_Weapon`, torch on `L_Weapon`: a deduction, **unverified** against a table | verified (rows, sound bones); hands unverified | `lookup.py itemvisualidentity "Id=^(ScavengerThrowTorch\|Dagger1)$" --cols Id,AOFile,AOFile2`; `...\metadata\monsters\cannibal\female_cannibal.ao` |
| F4 | T:monstersegments r25 `CannibalFemale`: `arms01Shape,arms02Shape,arms03Shape ! legs01Shape,legs02Shape,legs03Shape ! skirt01Shape,skirt03Shape ! torso01Shape,torso02Shape,torso03Shape !`; `female_cannibal.ao` line 599 hides the 01 and 02 parts, so `arms03Shape`, `legs03Shape`, `skirt03Shape`, `torso03Shape` (spec 142's) are the ones shown | verified | `lookup.py monstersegments Id==CannibalFemale`; the `.ao` |
| F5 | Where she appears: T:monsterpackentries r5 (`1_1_2-cannibalfire`, weight 8), r8 (`1_1_2-bosspack`, Fire Fury's pack, weight 20), r12 (`1_1_2a-cannibalfire`, weight 50); other rows are league/atlas packs (left out) | verified | `lookup.py monsterpackentries "MonsterVarietiesKey=CannibalFemaleThrowFire$" --cols MonsterPacksKey,Weight,MonsterVarietiesKey` |
| F6 | Spec 142's female, logged (`runs/20261211-171144-142-female-cannibal-sprites/attempt-1/screenshots/notes.txt`): tallest walk frame 46 × **114** px, male 63 × 132, Drowned 49 × **133**; frame counts idle 29 (2866 ms), walk 8 (800 ms), attack 14, flinch 7, death 18, throw 12; walk figures' r − b **16.9**, render / texture brightness **0.510** | verified (logged) | the notes file named |
| F7 | Spec 147's male fire-thrower, logged (`runs/20261211-213935-147-cannibal-firethrower-male-sprites/attempt-2/screenshots/notes.txt`): torch visible pixels on walk frame 0 DOWN 80, DOWN_LEFT 149, LEFT 162, UP_LEFT 142, UP 33, UP_RIGHT 126, RIGHT 78, DOWN_RIGHT 39; on attack frame 7: 93 to 167; tallest walk 141 px (1.068 × the male), tallest idle 152 px (1.160 × 131); r − b 20.1 (male 20.9); the torch's pixels mean r,g,b 83.7, 82.2, 85.2 (grey-blue, the game's `woodburn_colour_dxt1`) | verified (logged) | the notes file named |

## Limits worked out
- Frame counts (AC2): a 30 per second clip at `--step 3` keeps floor(N/3) or floor(N/3)+1 frames (F6: 2866 ms → 29).
  idle_torch_01 2866 → 86 → 28-29; walk_torch_01 800 → 24 → 8-9; attack_torch_01 1333 → 40 → 13-14; flinch_torch_01 666
  → 20 → 6-7; soul_suck 1766 → 53 → 17-18; throw_torch 1166 → 35 → 11-12. Spec 142's ranges with room hold: 22-34,
  6-12, 11-17, 5-10, 14-22, 9-16. `updatesPerFrame` = 2 × step = 6.
- Contact frame (AC3): 699 / 1333 = 0.524; 14 frames → round(0.524 × 13) = round(6.82) = 7; 13 frames → round(6.29) = 6.
- Pixels per metre (AC1): 80 × 100 / 100 = 80.
- Torch pixels (AC4): the torch is the same 62.1-unit mesh at the same 80 px per metre as on the male (about 50 px long).
  The male showed 33 to 162 px per facing on walk frame 0 and 93 to 167 on the attack frame (F7); the slimmer female
  body hides it less, not more. A limit of 15 px in at least 6 of 8 facings leaves more than 50 % room under the male's
  smallest (33) and allows two facings where it points at the camera.
- Size (AC6, AC7): same mesh (159.3 units) at the same scale as the plain female, so the body alone gives 1.00. The male
  fire-thrower's torch stance made 1.07 (walk) and 1.16 (idle) (F7). The worst case, the 50 px torch fully over the head,
  gives (114 + 50) / 114 = 1.44 against the female walk and 164 / 133 = 1.23 against the Drowned; the lowest is the body
  alone: 114 / 133 = 0.86 against the Drowned. Limits: 0.90-1.60 against the female (walk, idle, in-zone frame 0 LEFT),
  0.75-1.40 against the Drowned.
- Colour (AC5): same body texture as spec 142 (r − b 16.9, ratio 0.510). The grey torch lowered the male's r − b by 0.8
  (F7); the female's is expected near 16, limit at least 12. Brightness ratio 0.40-0.90 as spec 142.
- Death (AC8): spec 142's female passed "last death frame at least 30 % of walk frame 0" with the same clip and body.
- Speed (AC8): specs 142 and 147 drew 16 figures of this size under 16.7 ms on this PC.

## Pictures
No real picture of a fire-throwing female Cannibal was found, so comparing her look with the game is out of scope
("no reference found"). Spec 147 searched (`video-frames.py search "path of exile the coast fire fury cannibals act 1"`)
and opened `tools/agent-loop/runs/.web-cache/video/flkf3ziI3A8/96-124-2/f006.jpg`, `f008.jpg` and
`.../Aa77oOxjd2I/10-36-2/f001.jpg`, `f004.jpg`, `f007.jpg`, `f012.jpg`: Cannibals on The Coast's sand and a Tidal Island
cannibal pack, too small to tell a torch-carrier apart. This session's search is listed below.

In the captures: spec 142's slim, pale, blood-painted woman with long dark hair and a red-brown fringed skirt, the short
dagger in one hand and a short grey-blue charred wooden torch in the other (the game's own `woodburn_colour_dxt1`
texture; no flame); her idle, walk and attack poses differ from the plain female's.

## Search queries used
- `video-frames.py search "path of exile act 1 the coast cannibal torch fire throw"` (this session): two unrelated
  non-PoE videos (`FxPu-plDZKU`, `SoHhTNgyhXQ`), nothing to download.
