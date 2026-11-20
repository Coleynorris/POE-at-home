# Reference: Chance to Bleed, Momentum and Ancestral Call supports (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. Tables read from the local install
(`tools/agent-loop/GAME_DATA.md`). Game data beats the wiki. Wiki pages: W:Chance_to_Bleed_Support,
W:Momentum_Support, W:Ancestral_Call_Support, W:Bleeding.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The three gems are the second reward of Mercy Mission (`a1q5b`): 1 of Chance to Bleed, Momentum, Ancestral Call Support (Marauder rows r550–552) | verified | T:questrewards r550–552 (TODO R5) |
| F2 | **Chance to Bleed Support**: effect `SupportChanceToBleed` (T:grantedeffects r6972), Strength (red), supports `Attack` skills, icon `GenericSupportEffectRed.dds`, cast time 1000. Per level: PlayerLevelReq 1, 2, 4, 7, 11, 16 (levels 1–6; 7+: 20, 24 …), CostMultiplier 120 at every level (T:grantedeffectsperlevel r48564 onwards). Stat `support_chance_to_bleed_bleeding_damage_+%_final` 10, 11, 12, 13, 14, 15 (levels 1–6) (T:grantedeffectstatsetsperlevel r48314 onwards, column `AdditionalStatsValues`). Constant stat `bleed_on_hit_with_attacks_%` = 25 (T:grantedeffectstatsets r6976) | verified | rows named |
| F3 | **Momentum Support**: effect `SupportMomentum` (r8770), Dexterity (green), supports `Attack` skills that are not triggered (excluded `Triggered`; adds `Duration`, `Buff` types), icon `GenericSupportEffectGreen.dds`. Level rows from r51170: PlayerLevelReq 1, 2, 4, 7, 11, 16; CostMultiplier 110. Stats per level (T:grantedeffectstatsetsperlevel from r50779): `support_momentum_attack_speed_+%_per_stack` 15, 15, 15, 15, 16, 16; `support_momentum_max_stacks` 3; `support_momentum_stack_while_channelling_base_ms` 700, 690, 680, 670, 660, 650. Constants (T:grantedeffectstatsets r8758): `support_momentum_base_buff_duration_ms` 1500, `count_as_momentum_+_if_not_channelled` 1, `support_momentum_movement_speed_+%_per_stack_removed` 15 | verified | rows named |
| F4 | **Ancestral Call Support**: effect `SupportAncestralCall` (r9351), Strength (red), supports `MeleeSingleTarget` skills, excludes `InbuiltTrigger`, `Triggered`, `Vaal`; description "Supports melee strike skills, causing them to also strike at extra targets simultaneously. The extra targets must be a minimum distance from the user." Level rows from r53084: PlayerLevelReq 4, 6, 9, 12, 16, 20; CostMultiplier 130. Stat `support_spirit_strike_damage_+%_final` −19, −18, −17, −16, −15, −14 (T:grantedeffectstatsetsperlevel from r52671). Constant `melee_attack_number_of_spirit_strikes` = 2 (T:grantedeffectstatsets r9335) | verified | rows named |
| F5 | **Bleeding**: physical damage over time, "higher while you are moving" (buff text for the player; the monster version is the same rule). Base values from the wiki: the bleed does 70 % of the hit's physical damage per second for 5 s, +200 % (= ×3) while the target moves; only the strongest bleed on a target counts (no stacking); not reduced by armour; chance to bleed is rolled per hit; "more bleeding damage" multiplies the bleed's damage. Not found in the dumped rows read so far: `buffdefinitions` ids `bleeding`, `bleeding_moving` exist (text only) and `stats` has `bleed_on_hit_base_duration`; look in `gameconstants` and `stats` before using the wiki's numbers and note both if they differ | text verified (T:buffdefinitions `bleeding`: "You are Bleeding, causing you to take Physical Damage over time. The Damage will be higher while you are moving."); numbers **unverified** | T:buffdefinitions; W:Bleeding |
| F6 | **Momentum behaviour**: each use of the supported attack adds a stack (max 3), each stack lasts the buff duration and gives the % attack speed; when stacks run out the player gains movement speed per stack removed. Exactly which attacks get the attack speed, whether a stack's time renews all stacks or its own, and how long the movement speed lasts are not in the rows read (the stat names are) | stats verified, behaviour **unverified** | T:grantedeffectstatsets r8758; W:Momentum_Support |
| F7 | **Ancestral Call behaviour**: extra strikes hit other monsters near the player at the same moment as the main strike; "minimum distance from the user" is in the description, the distances (range, minimum) and the choice of targets are not in the rows read | description verified, numbers **unverified** | T:grantedeffects r9351 `SupportDescription`; W:Ancestral_Call_Support |
| F8 | Mana rule: the supported skill's cost is multiplied by the support's `CostMultiplier` (several supports multiply together, as Ruthless 120 % and Added Fire Damage already do in the build), rounded for display by the build's existing rule | existing rule | `GemType.getManaCost`, TODO C05 |

## What to look for in reference pictures
- Bleeding: the red dripping/blood-drop effect on the monster, the red damage numbers over time, and the damage
  ticking faster while the monster walks.
- Momentum: the buff icon at the top left with a stack count and the faster swing at 3 stacks.
- Ancestral Call: three monsters struck in one swing, the extra strikes showing a pale spirit copy of the strike
  on each extra target.
- The gem tooltips (support gems show the level, the cost multiplier line, the effect lines).

## Search queries for gameplay screenshots
- `path of exile chance to bleed support gem tooltip`
- `path of exile bleeding monster effect moving damage`
- `path of exile momentum support gem buff icon stacks`
- `path of exile ancestral call support heavy strike extra targets`
- `path of exile mercy mission reward gems nessa`
- YouTube: "Path of Exile Marauder Heavy Strike Ancestral Call Act 1" and "Momentum Support Act 1 Heavy Strike".

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
