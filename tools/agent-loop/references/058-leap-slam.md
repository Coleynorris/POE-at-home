# Reference: Leap Slam (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. Tables are read with
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value>` (`tools/agent-loop/GAME_DATA.md`).
**The game data wins** over the wiki (W:Leap_Slam, https://www.poewiki.net/wiki/Leap_Slam). Leap Slam is a reward of "The Caged Brute"
(`a1q2`, given by Tarkleigh after Brutus; T:questrewards r158 for the Marauder, listed in `resources/quest_rewards.txt`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Strength (red) attack gem. Effect `LeapSlam`, active skill `leap_slam`, cast time 1400 ms, manually cast. Skill types: Attack, Area, Melee, Movement, Travel, Slam, Totemable. Targets: ground, enemy. Weapon restriction (item classes): One Hand Sword, Thrusting One Hand Sword, One Hand Axe, One Hand Mace, Sceptre, Staff, Two Hand Sword, Two Hand Axe, Two Hand Mace, Warstaff. Icon `Art/2DArt/SkillIcons/iconleapslam.dds` | verified | T:grantedeffects r113; T:activeskills r24 (`Id` leap_slam) |
| F2 | Description: "Jump through the air, damaging and knocking back enemies with your weapon where you land. Enemies you would land on are pushed out of the way. Requires an Axe, Mace, Sceptre, Sword or Staff." | verified | T:activeskills r24 `Description` |
| F3 | Implicit stats: `is_area_damage`, `always_stun_enemies_that_are_on_full_life`, `leap_slam_always_knockback_within_range`. Constants: `additional_weapon_base_attack_time_ms` 550 and `active_skill_base_area_of_effect_radius` 15 (units). Input stats the gem's supports can change: `leap_slam_attack_speed_+%`, `leap_slam_damage_+%`, `leap_slam_radius_+%` | verified | T:grantedeffectstatsets r113 (`ImplicitStats`, `ConstantStats`, `ConstantStatsValues` [550, 15]); T:activeskills r24 `Input_StatKeys` |
| F4 | A minimum jump distance stat exists (`leap_slam_minimum_distance`) and "cannot die during action" (`leap_slam_cannot_die_during_action`) and "no epk" stats exist, but their values are not in the rows read. The project's 70 px minimum is a choice | existence verified; values **unverified** | T:stats r11812, r14415, r14403 |
| F5 | Jump distance and duration: the rows read give no maximum distance or time. The wiki and play show a jump that crosses most of the screen in under a second, with the character high in the air. Project choice: maximum 60 units × 8.7 px ≈ 520 px (as Shield Charge, TODO R1 scale), fixed duration 0.5 s | **unverified** | W:Leap_Slam; check on gameplay video |
| F6 | The real skill makes the character untouchable while in the air (`leap_slam_cannot_die_during_action` suggests damage cannot kill during the action): the project makes the player not hit by melee attacks while in the air | **unverified** reading | T:stats r14415; gameplay |
| F7 | Gem levels 1–6 (gem level: player level, mana, `BaseMultiplier`/`DamageEffectiveness`, `stun_duration_+%_vs_enemies_that_are_on_full_life`): 1: 10, 6, 3640, +20; 2: 13, 6, 4250, +21; 3: 17, 7, 4920, +22; 4: 21, 7, 5620, +23; 5: 25, 7, 6340, +24; 6: 29, 7, 7100, +25. Cooldown 0, stored uses 0, `AttackSpeedMultiplier` 0, `AttackTime` 0, `AttackCritChance` 0 | verified | T:grantedeffectsperlevel r1592–r1597 (`GrantedEffect` LeapSlam: `PlayerLevelReq`, `CostAmounts`); T:grantedeffectstatsetsperlevel r1576–r1581 (`StatSet` LeapSlam: `BaseMultiplier`, `AdditionalStatsValues`) |
| F8 | `BaseMultiplier` is read as 1/100 %, so 3640 = 364 % of the weapon's damage (as spec 052 reads Ground Slam's 3230 = 132.3 %). The wiki's level 1 value should be compared: **unverified** that 364 % is what the game shows | reading **unverified** | `references/052-ground-slam-rows.md` F2; W:Leap_Slam |
| F9 | The slam always stuns enemies on full life; the level's extra value is a % increase of that stun's duration | verified (stat names and values) | T:grantedeffectstatsets r113; T:grantedeffectstatsetsperlevel r1576+ |
| F10 | Leap Slam level 10 player level requirement is higher than the Act 1 end (level 12–13 at the end of the act, TODO R1 XP table): a Marauder can use it from player level 10 | verified | T:grantedeffectsperlevel r1592 |

## What to look for in reference pictures
- The character's height above the ground at the middle of the jump, and whether the ground shadow stays down.
- The landing: a dust or shockwave ring, enemies thrown outward from the landing point, the radius compared with the character's size.
- Whether monsters on the path are passed over (they are) or pushed.
- The skill-bar icon and the tooltip lines (cost, attack time, effectiveness, area, stun).

## Search queries for gameplay screenshots
- `path of exile leap slam marauder screenshot`
- `poe 1 leap slam in the air`
- `path of exile leap slam tooltip gem level 1`
- YouTube: "Path of Exile leap slam act 1 marauder" (pause at the top of the jump and at the landing).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
