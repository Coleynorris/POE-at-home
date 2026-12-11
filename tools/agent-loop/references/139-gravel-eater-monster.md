# Reference: the Gravel Eater of The Coast (PoE 1) as a monster: hidden, rising, spitting

Status per row: **verified** (game data on this PC, read in this planning session, 2026-12-11) or **unverified**.
The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Coast's Gravel Eater: T:monstervarieties r531 `Metadata/Monsters/SandSpitterEmerge/SandSpitterEmergeStandard`, Name "Gravel Eater", `LifeMultiplier` 70, `DamageMultiplier` 120, `ExperienceMultiplier` 65, `AttackSpeed` 990, `MovementSpeed` 20, `MaximumAttackDistance` **50**, `MinimumAttackDistance` 6, `ObjectSize` 2, `MonsterTypesKey` `SandSpitterEmergeCoast`, `AISFile` `Metadata/Monsters/SandSpitters/SandSpitter.ais` (the Strand spitter's), `GrantedEffectsKeys` `MMASandSpitterProjectile`, `EASSandSpitterTaunt`, `MonsterWaitVeryShortWithCooldown` (the Strand spitter's three). Tags: `beast, cannot_be_monolith, extra_extra_small_height, hard_armour, hidden_monster, insect, is_unarmed, physical_affinity, ranged, red_blood, very_slow_movement` | verified | `lookup.py monstervarieties Id==Metadata/Monsters/SandSpitterEmerge/SandSpitterEmergeStandard` (`_row` 531) and `lookup.py monstervarieties "Name=^Gravel Eater$"` |
| F2 | The Strand's Sand Spitter (the project's `SandSpitter`), T:monstervarieties r508 `SandSpitter12`: 70 / 120 / 65 / 990 / 20, `MaximumAttackDistance` 30, `MinimumAttackDistance` 6, type `SandSpitterTwilightStrand`, the same AIS file and skills. So the Gravel Eater's only differing number is its maximum attack distance (50 against 30). Types: T:monstertypes r37 `SandSpitterEmergeCoast` and r40 `SandSpitterTwilightStrand` both Accuracy 100, Armour 0, Evasion 0, DamageSpread 20, Resistances `Lightning1`, `BaseDamageIgnoresAttackSpeed` true | verified | `lookup.py monstervarieties Id==Metadata/Monsters/SandSpitters/SandSpitter12`; `lookup.py monstertypes Id==SandSpitterEmergeCoast` (r37), `Id==SandSpitterTwilightStrand` (r40) |
| F3 | Its model file `sandspitter3.ao`: `attack1`'s `contact` event at **0.3745** s (0.37451800704), the same as the Strand spitter's `sandspitter1.ao` (the project's `SandSpitter.CONTACT_SECONDS`); the spit particle `sandspit.pet` at 0.416 s; `emerge` plays `sand_emerge_waves.pet` and `sand_emerge_dust.pet` at 0 s | verified | `C:\Projects\poe-extract\out\m04_graveleater\metadata\monsters\sandspitters\sandspitter3.ao` (AnimationController and ParticleEffects blocks) |
| F4 | Its object type `sandspitteremerge.ot` extends `Metadata/Monsters/SandSpitters/SandSpitter`; client `Transitionable`: `create_untransitioned = { PlayAnimation( emerge ); PauseAnimation(); }`, `create_transitioned = { EnableTargetable(); }`, `on_transition = { EnableTargetable(); }`; `Targetable { targetable = false }`. So it is made hidden (emerge held on its first frame), cannot be targeted, and becomes targetable **when the transition (the rise) starts** | verified (file) | `C:\Projects\poe-extract\out\m04_graveleater\metadata\monsters\sandspitteremerge\sandspitteremerge.ot` |
| F5 | **What wakes it, and at what distance, is not in any file read.** The trigger lives in the server-side AI (`SandSpitter.ais`) or the parent object type, which could not be read in this session (the data tool's direct call needs the user's approval in this loop). The spec decides: it wakes when the player's feet come within its `MaximumAttackDistance` (50 units = 435 px at the project's 8.7 px per unit), each monster on its own | **unverified** (project rule) | none |
| F6 | Sheets (spec 137, `resources/poe/graveleater/*.properties`): idle 10 frames, walk 6, attack 11, flinch 11, death 24, emerge **11**, all `updatesPerFrame=6`; emerge `looping=false`, frame 172 × 156 | verified (repo files) | `resources/poe/graveleater/graveleater_*.properties` |
| F7 | The pack, for the next slice: T:monsterpacks r4 `Act1-SandspitterEmerge`, `WorldAreasKeys` `1_1_2` only, `MinCount` 3, `MaxCount` 4 | verified | `lookup.py monsterpacks Id==Act1-SandspitterEmerge` |
| F8 | Level 2 (The Coast, T:worldareas r6): T:defaultmonsterstats r1: Damage 5.56, MonsterLife 26, Experience 20, Accuracy 15, Evasion 86, Armour 23. Rarity: T:mods r4098 `MonsterMagic2` life +148 % final (×2.48), r4109 `MonsterRare2` +390 % (×4.90), r4097 `MonsterMagic1` experience +250 % (×3.5), r4108 `MonsterRare1` +750 % (×8.5) | verified | `lookup.py defaultmonsterstats DisplayLevel==2`; `lookup.py mods Id==MonsterMagic2` (and `MonsterRare2`, `MonsterMagic1`, `MonsterRare1`) |

## Worked out (the criteria's numbers)
- **Life** (AC2): 26 × 70 / 100 = 18.2 → **18**; magic 18.2 × 2.48 = 45.14 → **45**; rare 18.2 × 4.90 = 89.18 → **89**
  (`MonsterStats.maximumLife` rounds; spec 133 checked the same rule: small crab rare 26 × 0.55 × 4.9 = 70.07 → 70).
- **Experience** (AC2, AC7): 20 × 65 / 100 = **13**; magic 20 × 65 × 3.5 / 100 = 45.5 → **46**; rare 20 × 65 × 8.5 /
  100 = 110.5 → **111** (`Math.round`, ±1 allowed for the .5). A level 1 Marauder killing a level 2 monster takes no
  penalty (levels 1 apart; spec 133 AC7), so **13**.
- **Hits** (AC2): base 5.56 × 120 / 100 = **6.672**; ±20 % (DamageSpread 20): 5.3376 to 8.0064 → **5.34 to 8.01**.
  Rolled hits are rounded to a tenth (`MonsterStats`, `Math.round(hit * 10) / 10.0`), so the smallest can read 5.3 and
  the largest 8.0. Mean of 200 uniform rolls: 6.67, standard error 2.67 / √12 / √200 ≈ 0.055; 6.35-7.00 is about
  ±5.5 standard errors.
- **Attack time** (AC2): 990 ms × 60 / 1000 = 59.4 → **59** updates. Accuracy at level 2: 15 × 100 % = **15**;
  armour and evasion 0 (type r37: 0 %).
- **Distances** (AC3): minimum 6 × 8.7 = **52.2** px for both; maximum 50 × 8.7 = **435.0** (Gravel Eater), 30 × 8.7
  = **261.0** (Strand); shot range 1.2 × maximum = **522.0** / **313.2** px. `hitMoment` 0.3745 / 1.1 = **0.3405**.
- **Wake** (AC5): the Marauder walks 7 px an update (`Player.BASE_SPEED`) straight at the hidden monster from 600 px;
  it wakes on the first update at most 435 px away, so the logged distance is in (428, 435]; the limit 425-435 leaves
  room for a rounding of the step.
- **Rise** (AC5): 11 frames × 6 updates = **66** updates at rate 1; limit 60-72. Frame 4-6 of the rise is about 24-36
  updates after the wake.
- **First spit** (AC6): after the rise it stands at about 400 px, inside its band (52.2-435) with a clear line, so it
  starts its attack at once. The attack sheet (11 × 6 = 66 updates) plays at rate max(1, 66 / 59) ≈ 1.12
  (`SandSpitter.attackAnimationRate`), so it lasts about 59 updates and the ball leaves at 0.3405 × 59 ≈ 20 updates:
  limit **35**. Between spits: the rest (59 updates) and the clip (about 59) run together, so 59-60 updates; limit
  **55-70**. A Strand spitter at 400 px is beyond its 261 px and walks in to its walk-in point (241 px) before
  spitting, so its first spit comes from **at most 261** px.
- **Speed** (AC8): spec 038's crowd of 10 spitters and spec 133's 9 crabs held 16.7 ms on this PC; 8 woken spitters
  plus 8 hidden ones (one distance test each per update, never drawn) are not more.

## What to look for in reference pictures
No real picture was found (see "Frames"), so nothing is compared with the real game. What a reviewer can expect from
the game's files alone: before the wake, nothing but sand where it lies (F4: held on the first emerge frame, under
the ground); during the rise, the body coming up through the ground line at its own spot within about a second
(spec 137's emerge sheet); then the Strand spitter's band-and-spit behaviour from further away (F1, F2).

## Frames
**No reference frames.** On 2026-12-11 `video-frames.py search "path of exile gravel eater emerge coast"` found no
PoE video; `search "path of exile act 1 the coast walkthrough"` listed PoE 1 Coast walkthroughs (`wxJE3cH01js` "Path
of Exile Noob Walkthrough - The Coast" 9:15, `YQRlujJt5-Q`, `TxfpPUZxn8Y`, `i9qjnjRYd-w`). `frames wxJE3cH01js 30 300 6`
stalled at 1 MB (`clip.mp4.part` unchanged for 3 minutes) and was stopped, as spec 137's downloads of `uxxlZP_ED0g`
and `gUJIWaT1Ihw` were. So the spec compares nothing with the real game; the wake distance, the look and the speed
of the rise are under "Out of scope" as **no reference found**. A later slice or QA can try these ids again.
