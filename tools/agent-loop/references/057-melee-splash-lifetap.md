# Reference: Melee Splash and Lifetap supports (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. Tables read from the local install
(`tools/agent-loop/GAME_DATA.md`). Game data beats the wiki. Wiki pages: W:Melee_Splash_Support, W:Lifetap_Support.
Row numbers are `_row` as printed by `lookup.py`.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Both gems are Strength (red) supports. Both are sold by Nessa in Act 1 (drop level 8). Melee Splash is the first reward row of The Caged Brute (`a1q2b`, Nessa, finding the prison); Lifetap is one of the same five (TODO R5: Faster Attacks, Melee Splash, Added Fire Damage, Lifetap, Flamewood) | verified (names, drop level); reward rows from TODO R5 | T:baseitemtypes `Metadata/Items/Gems/SupportGemMeleeSplash` and `…SupportGemLifetap`, `DropLevel` 8 |
| F2 | **Melee Splash Support**: effect `SupportMeleeSplash` (T:grantedeffects r2614), `Attribute` STRENGTH, `AllowedActiveSkillTypes` = `MeleeSingleTarget` (our Strike tag: Heavy Strike, Molten Strike, Vigilant Strike; not Ground Slam or Shield Crush), `AddedActiveSkillTypes` = `Area` (the supported strike becomes an area skill), icon `Art/2DArt/SkillIcons/GenericSupportEffectRed.dds`, `CastTime` 1000. Description: "Supports melee strike skills, causing their melee strike to deal splash damage around each target hit." | verified | T:grantedeffects r2614 |
| F3 | Melee Splash per level (T:grantedeffectsperlevel from r24823, `CostMultiplier` 130 at every level): player level needed 8, 10, 13, 17, 21, 25 for gem levels 1–6 (then 29, 33, 37, 40 …). Stat `melee_splash_area_of_effect_+%_final` (T:grantedeffectstatsetsperlevel from r24664, `AdditionalStatsValues`): 0, 3, 6, 9, 12, 15 for levels 1–6 (then 18, 21, 24, 27, 30, 33 …). Constant stat `support_melee_splash_damage_+%_final_for_splash` = **−40** (T:grantedeffectstatsets r2623, `ConstantStatsValues`): the splash does 40 % less damage than the hit | verified | rows named |
| F4 | Melee Splash behaviour: the strike hits its target as usual (full damage), and the monsters around the target are hit by a splash for 60 % of the damage; the splash has an area (radius) that the "area of effect" % scales. **Radius of the splash is not in the rows read** (the base area comes from the skill's own area stat, which a single-target strike does not have). Wiki: the splash is a circle around each target hit; the target itself is not hit twice | behaviour from the wiki, radius **unverified** | W:Melee_Splash_Support |
| F5 | **Lifetap Support**: effect `SupportLifetap` (T:grantedeffects r12274), STRENGTH, `AllowedActiveSkillTypes` empty = any skill, `ExcludedActiveSkillTypes` = `Blessing`, `AddedActiveSkillTypes` = `Duration`, icon `GenericSupportEffectRed.dds`, `CastTime` 1000. Description: "Supports any non-blessing skill. Minions cannot gain the Lifetap buff." Implicit stats: `base_skill_cost_life_instead_of_mana` (the skill is paid with life, not mana) and `quality_display_lifetap_is_gem` | verified | T:grantedeffects r12274; T:grantedeffectstatsets r12223 |
| F6 | Lifetap per level (T:grantedeffectsperlevel from r70523, `CostMultiplier` **300** at every level): player level 8, 10, 13, 17, 21, 25 for gem levels 1–6 (then 29, 33, 37 …). Stats (T:grantedeffectstatsetsperlevel from r69785, `AdditionalStatsValues` = [damage, threshold]): `support_lifetap_damage_+%_final_while_buffed` 10, 10, 11, 11, 12, 12 (levels 1–6; 13, 13, 14, 14, 15, 15 for 7–12); `support_lifetap_spent_life_threshold` 23, 27, 31, 37, 44, 51 (levels 1–6; 57, 64, 71, 75, 89, 103 for 7–12). Constant `support_base_lifetap_buff_duration` = **4000** ms (T:grantedeffectstatsets r12223) | verified | rows named |
| F7 | **Lifetap behaviour**: the supported skill costs life instead of mana, and the cost is the mana cost × the multiplier (3.0): Heavy Strike 7 × 3.0 = 21 life, Ground Slam 6 × 3.0 = 18. The player gains the **Lifetap** buff for 4 s when the life spent by supported skills adds up to the threshold (23 at level 1, so the first use of a 21-life skill does not give it, the second does; the running total then starts again). While buffed the supported skills deal `…_damage_+%_final_while_buffed` % more damage (10 % at level 1). The buff (T:buffdefinitions r1853 `lifetap_buff`, name "Lifetap", description "Your flasks recover increased amounts of life.", stat `flask_life_to_recover_+%`) also raises the life that flasks give; the **size of that flask bonus is not in the rows read**: **unverified**. The buff's hidden counter is `lifetap_life_spent` (T:buffdefinitions r1852, invisible). A skill cannot be used when the player has less life than its life cost (the wiki: a skill that costs life can't be used with life at or below the cost; **unverified** whether equal is allowed) | costs, threshold, duration, damage verified; the rest from the wiki, **unverified** | T:buffdefinitions r1852 and r1853; W:Lifetap_Support |
| F8 | Mana rule: other supports multiply with the 300 % (several supports multiply together as the build already does); the displayed cost shows "Cost: N Life" in place of "Cost: N Mana" | rule from the existing build; the wording is the wiki's | `GemType.getManaCost`; W:Lifetap_Support |
| F9 | Player level needed to socket both: 8 (the Marauder reaches it near the Coast / Mud Flats; the testing kit overrides the level as it does for Added Fire Damage) | verified | rows of F3 and F6 |

## What to look for in reference pictures
- Lifetap: the tooltip says "Cost: N Life" (not Mana) and lists the damage and threshold lines; the mana globe is
  not used by the skill and the life globe drops on every use; a "Lifetap" buff icon with a timer appears at the
  top left once enough life has been spent.
- Melee Splash: a strike that also damages monsters standing around its target (a ring of damage numbers on
  neighbours, each smaller than the target's number); the splash targets show 60 % of the main hit's damage.
- The two gem tooltips: name, colour frame, level, cost line, the effect lines.

## Search queries for gameplay screenshots
- `path of exile lifetap support gem tooltip`
- `path of exile lifetap buff icon life cost`
- `path of exile melee splash support heavy strike area`
- `path of exile melee splash support gem tooltip`
- `path of exile caged brute reward nessa gems`
- YouTube: "Path of Exile Marauder Heavy Strike Melee Splash Act 1", "Lifetap Support Act 1 Heavy Strike".

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
