# Reference: Flamewood Support (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. Tables read from the local install
(`tools/agent-loop/GAME_DATA.md`). Game data beats the wiki. Wiki page: W:Flamewood_Support. Row numbers are `_row`
as printed by `lookup.py` unless a column is named; the stat set rows were found with `lookup.py
grantedeffectstatsetsperlevel "AdditionalStats=infernal_bolt"`.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Flamewood Support is a red (Strength) support gem, drop level 8, one of the five Marauder rewards of The Caged Brute (Nessa, finding the prison; TODO R5 r99). Requirement split 60 % Strength / 40 % Intelligence, `GemColour` 1 (red), experience type `GemProgression8` | verified | T:baseitemtypes r2399 (`Metadata/Items/Gems/SupportGemFlamewood`, `DropLevel` 8); T:skillgems r751; T:questrewards r99 |
| F2 | Effect `SupportFlamewood` (T:grantedeffects r12638): support, `AllowedActiveSkillTypes` = `SummonsTotem` (skills that summon a totem: Decoy Totem here; not totem-able skills such as Leap Slam, Vitality), `ExcludedActiveSkillTypes` = `DisallowTriggerSupports`, `CastTime` 1000, icon `Art/2DArt/SkillIcons/GenericSupportEffectRed.dds`. Description: "Supports skills which summon totems. Cannot modify the skills of minions." | verified | T:grantedeffects r12638 |
| F3 | Gem tags: strength, support, totem, grants_active_skill, spell, area, fire, projectile, trigger | verified | T:gemeffects `SupportFlamewood` `GemTags` |
| F4 | Per level (T:grantedeffectsperlevel `SupportFlamewood` from r77276): `CostMultiplier` **140** at every level; player level needed for gem levels 1 to 6: **8, 10, 13, 17, 21, 25** (then 29, 33, 37, 40...). The gem's own stat set is empty except the implicit stat `support_flamewood_totems_trigger_infernal_bolt_when_hit` (T:grantedeffectstatsets r12585); the numbers come from the granted skill below | verified | T:grantedeffectsperlevel, T:grantedeffectstatsets r12585 |
| F5 | The granted skill is `AvengingFlame` (T:grantedeffects, active skill `avenging_flame`, "Avenging Flame", the stat names say "infernal_bolt"; T:activeskills: "Launches a fiery projectile high into the air, to drop on a target and deal area damage where it lands."). Implicit stats: `base_is_projectile`, `is_area_damage`, `base_skill_is_totemified`, `infernal_bolt_triggered_when_totem_with_this_skill_hit_by_enemy`, `infernal_bolt_cannot_be_triggered` (it cannot trigger itself), `do_not_predict_totem_life`. `CastTime` 1000. Cooldown **1000 ms** at gem level 1 (T:grantedeffectsperlevel `AvengingFlame` r78981..., `CostMultiplier` 100). So: when an enemy hits a totem that has the support, the totem launches the bolt at it. **Unverified:** that the target is the attacker's position at launch (the tables only say it drops "on a target"; the wiki says the bolt targets the enemy that hit the totem), and the flight time (about 0.5 s is a guess; not in the tables) | tables verified; target and flight time **unverified** | T:grantedeffects `AvengingFlame`, T:grantedeffectstatsets r12716, T:activeskills `avenging_flame`, W:Flamewood_Support |
| F6 | Damage: `infernal_bolt_base_fire_damage_%_maximum_life` = **80, 83, 86, 89, 92, 95** (%) for gem levels 1 to 6 (then 98, 101, 104, 107, 110, 113 for 7 to 12): the bolt does that share of the **totem's maximum life** as fire damage (`DamageEffectiveness` 0, `BaseMultiplier` 0: the damage is not a normal skill damage). Area radius: constant `active_skill_base_area_of_effect_radius` 13 (units), plus an additional radius value 0, 0, 0, 1, 1, 1 (units) at levels 1 to 6 (then 1, 2, 2, 2, 2, 3 ...). **Unverified:** whether it triggers when the hit that kills the totem lands; whether "maximum life" includes the totem's life bonuses (assume yes: the totem's maximum life as the build has it); the px size of a unit (TODO R1 scale 8.7 px per unit) | numbers verified (T:grantedeffectstatsetsperlevel `AvengingFlame` r78313 to r78318, first value of `AdditionalStatsValues`; second value for the radius; T:grantedeffectstatsets r12716 `ConstantStatsValues` [13]); behaviours **unverified** | rows named |
| F7 | Totem life used for the numbers: the Decoy Totem's (spec 055: `defaultmonsterstats.Life` at the totem's level x 1.20 x (1 + totem life bonus %)). A level 4 player: 36 x 1.20 = 43; the bolt at gem level 1 does 80 % of 43 = 34.4 fire damage to every monster in the area, enough to kill a level 1 to 4 Drowned (life 24 to 36) in one bolt | derived from verified rows | spec 055 AC2, `defaultmonsterstats` |
| F8 | Only Decoy Totem in this build summons a totem, so the gem is tested with it. In the real game it also supports Searing Bond, Holy Flame Totem, etc. (out of scope) | game behaviour | W:Flamewood_Support |

## What to look for in reference pictures
- The gem's tooltip: name, red frame, "Level N", the cost multiplier, the tags (Support, Totem, Spell, Area, Fire,
  Projectile, Trigger) and the lines about Avenging Flame (damage as a % of the totem's life, the cooldown).
- A totem being hit by monsters while a fire projectile arcs up from the totem and lands on one of them with a round fire
  burst; monsters inside the burst lose life at the same time; the burst does not hurt the player.
- The bolts coming about once per second at most, not once per hit.

## Search queries for gameplay screenshots
- `path of exile flamewood support gem tooltip`
- `path of exile flamewood support totem infernal bolt`
- `path of exile avenging flame totem fire bolt`
- `path of exile caged brute nessa gem reward flamewood`
- YouTube: "Path of Exile Flamewood Support Decoy Totem", "Flamewood Support totem fire damage".

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
