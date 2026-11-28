# Reference: Ground Slam (PoE 1)

Status of each fact: **verified** (with the game table and row) or **unverified**. Tables are read with
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value>` (see `tools/agent-loop/GAME_DATA.md`).
**The game data wins** over the wiki. Level 1 is the gem's level when the Marauder takes it from "Enemy at the Gate".

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The gem: `SkillGemGroundSlam`, effect `GroundSlam`, cast time 1000 ms, Strength gem, active skill `ground_slam`. Per level (level: player level, mana, attack speed): 1: 1, 6, −10 %; 2: 2, 6; 3: 4, 6; 4: 7, 7; 5: 11, 7; 6: 16, 7 (all −10 %). Level 7: player level 20, 8 mana; level 12: 40, 9 mana. No cooldown, no stored uses | verified | `skillgems` r13; `grantedeffects` r9887 (`Id` GroundSlam); `grantedeffectsperlevel` r55846–r55851 (`Level`, `PlayerLevelReq`, `CostAmounts`, `AttackSpeedMultiplier`, `Cooldown` 0) |
| F2 | Damage and extra values per level (`DamageEffectiveness` in 1/100 %: 3230 = 132.3 % of the weapon's damage). The two `AdditionalStats` are `active_skill_base_radius_+` and `groundslam_damage_to_close_targets_+%_final`. Level 1: 3230, radius +0, close +40; 2: 3880, +1, 40; 3: 4580, +1, 41; 4: 5350, +2, 41; 5: 6180, +2, 42; 6: 7100, +3, 42 (level 7: 8030, +3, 43; level 12: 13500, +6, 45). Attack critical chance 0 | verified | `grantedeffectstatsetsperlevel` r55308–r55313 (`StatSet` GroundSlam, `AdditionalStatsValues` = [radius, close bonus]) |
| F3 | "The wave deals more damage to closer enemies": the close-target bonus is a "more" (final) multiplier from `groundslam_damage_to_close_targets_+%_final` | stat and numbers verified; the description text is in `activeskills` r6 (`Description`). **Unverified**: how it falls off with distance. The spec uses linear from the full bonus at the player to 0 at the radius. The wiki (W:Ground_Slam) is said to describe a fall-off of the damage with distance; check the page text and a gameplay video if you can, and note the real rule | `activeskills` r6; `stats` (`groundslam_damage_to_close_targets_+%_final`); W:Ground_Slam |
| F4 | Radius: the stat set adds `active_skill_base_radius_+` 0 to 3 units for levels 1–6 to a base radius that is not in the tables (the base is a skill/animation value). The project already uses 230 px for level 1 (about 26 units at the project's 8.7 px per unit). The wedge's half angle (40° in the project) is not in the tables either: the stat `ground_slam_angle_+%` ("secondary skill specific stat" of `activeskills` r6) only modifies it | extra radius verified; **base radius and angle unverified** | `grantedeffectstatsetsperlevel` r55308–r55313; `activeskills` r6 |
| F5 | Stun: the stat set's constant stat `base_stun_threshold_reduction_+%` = 25 ("increased chance to stun", `ConstantStatsValues` [25]). The skill's implicit stats: `is_area_damage`. Rule R2 of the TODO: stun chance = 200 × damage / max life, melee physical ×1.25, 20 % or less = no stun | stat value verified. **Unverified**: how the reduction enters the formula. The wiki's rule (W:Stun) is that a reduced threshold divides the life the damage is compared with, so a 25 % reduction multiplies the chance by 1 / 0.75; use that and say so | `grantedeffectstatsets` r9871 (`Id` GroundSlam); W:Stun |
| F6 | Weapon restriction: One Hand Mace, Two Hand Mace, Sceptre, Staff, Warstaff, One Hand Axe, Two Hand Axe, or Unarmed. Description line: "Requires an Axe, Mace, Sceptre, Staff or Unarmed." Skill types: Attack, Area, Multistrikeable, Melee, Slam, Totemable (no "Strike": so Ancestral Call, which wants a single-target strike, does not support it) | verified | `activeskills` r6 (`WeaponRestriction_ItemClassesKeys`, `Description`, `ActiveSkillTypes`); `itemclasses` (`Id` One Hand Mace r12, Two Hand Mace r17) |
| F7 | The Marauder's unarmed and Driftwood Club values are in item B03 (club: One Hand Mace, 6–8 damage, 690 ms): both are allowed weapons | verified | `weapontypes` r173; TODO B03 |
| F8 | Quest reward: Ground Slam is one of three choices of "Enemy at the Gate" (with Molten Strike and Shield Crush) | verified | `questrewards` r13 |
| F9 | Real play: the player raises the weapon and slams the ground; a crack / shock wave runs forward in a cone and enemies in it are hurt and often stunned (flinch). The slam is slow (attack speed −10 %). Cone width and length look larger with the gem level | from the skill's description and gameplay memory; **unverified** in pictures | `activeskills` r6 `WebsiteDescription` |

## What to look for in reference pictures
- The shape of the slam in the world: a wide cone or wedge in front of the player, its length compared with the
  player's height, and whether the picture shows a ground crack rather than a plain shape (ours is a plain fading wedge).
- Monsters inside the cone flinching (the stun) after one hit, compared with a plain strike.
- The gem's tooltip: tags (Attack, AoE, Melee, Slam), "Requires" line, mana cost, the lines "Stun threshold" (or "increased
  chance to stun") and the close-target bonus. Check how the wording and order go at gem level 1 and level 4, and whether
  the red "Requires an Axe, Mace, ..." line shows with a wrong weapon.
- The error text when the skill is used with a sword (reference pictures or videos of a Marauder switching weapons).

## Search queries for gameplay screenshots
- `path of exile ground slam gem tooltip level 1`
- `path of exile ground slam damage to close targets`
- `poe 1 act 1 marauder ground slam twilight strand`
- `poewiki Ground Slam` (W:Ground_Slam) for the wording of the stats
- YouTube: "Path of Exile Marauder Ground Slam Act 1" (pause on the cone)
- `video-frames.py search "path of exile marauder ground slam act 1"` (GAME_DATA.md) for stills of the slam

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
