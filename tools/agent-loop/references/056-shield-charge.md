# Reference: Shield Charge (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. Tables are read with
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value>` (`tools/agent-loop/GAME_DATA.md`).
**The game data wins** over the wiki (W:Shield_Charge, https://www.poewiki.net/wiki/Shield_Charge). Shield Charge is a reward of
"Breaking Some Eggs" part two (`a1q4b`, T:questrewards r73 for the Marauder).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Strength (red) attack gem. Effect `ShieldCharge`, active skill `shield_charge`, cast time 1000 ms (not used by the player's attack), `IsManuallyCasted` true. Skill types: Attack, RequiresShield, Melee, Area, Movement, Travel, Physical. Weapon restriction: item class Shield. Targets: ground, enemy. Icon `Art/2DArt/SkillIcons/iconshieldcharge.dds`. Experience type `GemProgression4` | verified | T:grantedeffects r216; T:activeskills r16; T:skillgems r16 |
| F2 | Description: "Charges at a targeted location or enemy, pushing away enemies in your path and repeatedly dealing off-hand damage in a small area in front of you. You deal damage in a larger area when you reach the target. The further you travel, the more damage you deal, and the greater your chance of stunning enemies." | verified | T:activeskills r16 `Description` |
| F3 | Constants: `shield_charge_damage_+%_maximum` 100 (damage rises by up to +100 % at maximum range) and `shield_charge_scaling_stun_threshold_reduction_+%_at_maximum_range` 75 (the target's stun threshold falls by up to 75 % at maximum range). The linear scaling with distance is the project's reading of "the further you travel": **unverified** shape. Implicit stats: `ignores_proximity_shield`, `is_area_damage`, `attack_is_melee_override`, `shield_charge_attack_time_+30%_if_no_charge` | constants verified; scaling shape **unverified** | T:grantedeffectstatsets r216 (`ConstantStats`, `ConstantStatsValues` [75, 100], `ImplicitStats`) |
| F4 | The real skill hits repeatedly in a small area in front of the player while charging and pushes monsters out of its way; the project gives each monster one hit per dash (a simplification) | description verified; the one-hit rule is a project choice | T:activeskills r16; W:Shield_Charge |
| F5 | Maximum charge distance: the stat `shield_charge_extra_distance` exists, but no base distance is in the rows read. The wiki gives a maximum range around 6 to 7 metres. Project choice: 60 units × 8.7 px ≈ 520 px (the scale of R1 in TODO.md) | **unverified** | T:stats r465 (`shield_charge_extra_distance`); W:Shield_Charge |
| F6 | Gem levels 1–6 (gem level: player level, mana, off-hand local added physical damage, shield bonus per 15 armour, `base_movement_velocity_+%`): 1: 4, 6, 9–13, 3–5, +90 %; 2: 6, 6, 11–16, 3–5, +91 %; 3: 9, 6, 13–20, 4–6, +92 %; 4: 12, 6, 17–25, 4–7, +93 %; 5: 16, 7, 22–33, 5–7, +94 %; 6: 20, 7, 28–42, 5–7, +95 %. Stored uses 0, cooldown 0, cooldown group 36, attack speed multiplier 0, `AttackTime` 500 ms, `AttackCritChance` 500 (5 %), `BaseEffectiveness` 2.05 | verified | T:grantedeffectsperlevel r2562–r2567 (`GrantedEffect` ShieldCharge); T:grantedeffectstatsetsperlevel r2540–r2545 (`BaseResolvedValues`, `AdditionalStatsValues`); T:grantedeffectstatsets r216 |
| F7 | The shield's armour adds damage as in Shield Crush: each full 15 points of the shield's armour and evasion adds the per-15 amount (floor rounding and which local modifiers count are **unverified**, as in Shield Crush). The Splintered Tower Shield (9–12 armour in `resources/item_bases.txt`) gives 0 | numbers verified; rule **unverified** | T:grantedeffectstatsetsperlevel r2540–r2545; `references/030-shield-crush.md` F5–F8 |
| F8 | Related stats not used in this spec: `shield_charge_stun_duration_+%_maximum`, `shield_charge_knockback_distance_+%_maximum`, `shield_charge_end_slide_distance`, `shield_charge_continue_past_target`, `shield_charge_remove_stun_and_knockback` (monster/other variants) | verified exist; unused | T:stats r466, r472, r473, r627, r1189 |
| F9 | Quest reward: Breaking Some Eggs (`a1q4`) first gives Decoy Totem / Steelskin / Vigilant Strike / Crushing Fist (r47–50), then `a1q4b` gives Shield Charge (r73 for the Marauder; r70–81 for all classes). Item name from T:baseitemtypes r1660 | verified | T:questrewards r73; `resources/quest_rewards.txt` lines 109–117 |
| F10 | Shield Charge travels at a much higher speed than walking: the movement bonus of F6 is the game's own number for the charge; the base walking speed is the project's. No cooldown; the player cannot do other things during the charge | bonus verified; "cannot act" **unverified** | T:grantedeffectstatsetsperlevel (`base_movement_velocity_+%`) |

## What to look for in reference pictures
- The character running forward very fast with the shield held out in front, a streak or dust behind, the screen center following.
- Enemies shoved to the sides and thrown back, a stun star over some of them; a slam ring at the end point.
- The gem tooltip: red gem, "Attack, Melee, Area, Movement, Travel, Physical", cost, requirements, added damage lines, movement speed bonus.
- How far the charge goes on screen: about a third to half of the screen width (to check F5).

## Search queries for gameplay screenshots
- `path of exile shield charge gem tooltip`
- `path of exile shield charge marauder act 1`
- `poe 1 shield charge gameplay act 1 Breaking Some Eggs reward`
- `poewiki Shield_Charge`
- `video-frames.py search "path of exile shield charge marauder"` (GAME_DATA.md) for stills of a charge

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
