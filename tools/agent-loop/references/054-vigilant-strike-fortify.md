# Reference: Vigilant Strike and Fortify (PoE 1)

Status of each fact: **verified** (with the game table and row) or **unverified**. Tables are read with
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value>` (see `tools/agent-loop/GAME_DATA.md`;
`_row` is not a filter column: select by `Id` / `GrantedEffect` / `StatSet`). **The game data wins** over the wiki.
The gem is a reward of "Breaking Some Eggs" (`a1q4`, `questrewards` r45, r49, r54, r69 by class).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The gem is a strength (red) gem. Effect `VigilantStrike`, active skill `vigilant_strike`, cast time 1000 ms, animation `HeavyStrike`, allowed support types Melee + Attack. Skill types: Attack, Buff, Melee, Multistrikeable, MeleeSingleTarget, ThresholdJewelArea, Cooldown. Description: "Attacks enemies with a powerful melee strike which grants Fortification, reducing damage you take from hits. The cooldown can be bypassed by expending an Endurance Charge. Requires a Melee Weapon." Icon `Art/2DArt/SkillIcons/VigilantStrike.dds` | verified | `skillgems` r280; `grantedeffects` r5087 (`Id` VigilantStrike; r5086 is `VigilantStrikeMercenary`, r5088–5089 are unused alt variants: ignore); `activeskills` `Id` vigilant_strike (`Description`, `ActiveSkillTypes`, `Icon_DDSFile`) |
| F2 | Per gem level (level: player level, mana, cooldown, stored uses, cooldown group, attack speed): 1: 4, 7, 4000 ms, 1, 36, −15 %; 2: 6, 7, same; 3: 9, 7; 4: 12, 7; 5: 16, 8; 6: 20, 8; 7: 24, 8; 8: 28, 9. Attack time and crit are not changed by the gem | verified | `grantedeffectsperlevel` r38752 and the rows after it (`GrantedEffect` VigilantStrike: `Level`, `PlayerLevelReq`, `CostAmounts`, `Cooldown`, `StoredUses`, `CooldownGroup`, `AttackSpeedMultiplier`) |
| F3 | Damage: "damage effectiveness" (the weapon damage multiplier, ×100) per gem level: 1: 19020 (190.2 %); 2: 20430 (204.3 %); 3: 21970 (219.7 %); 4: 23570 (235.7 %). It is read as a percentage of the weapon's damage ×1/100: **the reading is unverified** (the column is called `BaseMultiplier` / `DamageEffectiveness`; Heavy Strike's row for the same column can be compared: if its level 1 value is 14000 or so the same reading holds there) | values verified; reading **unverified** | `grantedeffectstatsetsperlevel` r38526–r38529 (`StatSet` VigilantStrike: `GemLevel`, `BaseMultiplier`, `DamageEffectiveness`) |
| F4 | The skill's constant stat: `gain_fortify_on_melee_hit_ms` = 8000 (Fortify lasts 8 s from a melee hit by this skill). No implicit stats | verified | `grantedeffectstatsets` r5094 (`Id` VigilantStrike: `ConstantStats`, `ConstantStatsValues`) |
| F5 | Fortify the buff: name "Fortify", description "You take less damage when hit", stat `fortify_damage_taken_when_hit_+%_final`, condition stat `has_fortify`, shown as a buff icon (visual `fortify`). **The amount is not in the tables read here**: the wiki says 20 % less damage taken from hits (a "more"-type, final multiplier) and that Fortify from several sources does not stack (the duration is refreshed). The wording of the gem tooltip lines ("Grants Fortify for 8 seconds", "Cooldown Time: 4.00 sec") is **unverified** | name, stat, description verified; amount **unverified** (wiki) | `buffdefinitions` r407 (`Id` fortify: `Name`, `Description`, `GrantedStats`, `ConditionStats`, `BuffVisualsKey`); W:Fortify |
| F6 | Cooldown: using the skill starts a 4.0 s cooldown (1 stored use), shared with the other skills of cooldown group 36 (Crushing Fist has the same group). `CooldownNotRecoverDuringActive` is false for this effect, so the cooldown runs while Fortify is up. The Endurance Charge bypass is out of scope | verified | `grantedeffectsperlevel` r38752 (`CooldownGroup` 36); `grantedeffects` r5087 (`CooldownNotRecoverDuringActive`) |
| F7 | Crushing Fist (left for a later item): effect r12875, cast 1000 ms, level 1: player level 4, mana 8, cooldown 4000, group 36, attack speed −30 %, damage effectiveness 90390 (903.9 %); implicit stats `global_always_hit`, `is_area_damage`, `skill_cannot_be_stunned_before_contact_point`; constants `retaliation_base_use_window_duration_ms` 2000 and `active_skill_ailment_damage_+%_final` −60; description "Retaliate against a blocked hit…". It needs a block system first | verified (for the later item) | `grantedeffectsperlevel` (`GrantedEffect` CrushingFist); `grantedeffectstatsets` r12812; `activeskills` `Id` crushing_fist |
| F8 | The gem is a reward of "Breaking Some Eggs" with Decoy Totem, Steelskin and Crushing Fist, and already exists in `resources/quest_rewards.txt` (the row names Vigilant Strike as `Gems/SkillGemVigilantStrike`, T:baseitemtypes r1931) | verified | `questrewards` r45–r50; `resources/quest_rewards.txt` |

## What to look for in reference pictures
- The Fortify buff icon at the top left of the screen with its timer, and the character's look while Fortified (a gold-white glow around the feet and a light halo).
- Vigilant Strike on the skill bar with the cooldown sweep right after a use, and the small number of seconds on it.
- The gem's tooltip: its stat lines (cost, cooldown time, attack speed, "Deals 190% of Base Damage", "Grants Fortify") and the colour of the title (red = strength gem).
- The strike itself: a single overhead swing like Heavy Strike's (the same animation `HeavyStrike`).

## Search queries for gameplay screenshots
- `path of exile vigilant strike gem tooltip level 1`
- `path of exile fortify buff icon`
- `poe 1 marauder act 1 vigilant strike fortify cooldown`
- `poewiki Vigilant_Strike` and `poewiki Fortify`
- `video-frames.py search "path of exile marauder vigilant strike fortify act 1"` (GAME_DATA.md) for stills of the use

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
