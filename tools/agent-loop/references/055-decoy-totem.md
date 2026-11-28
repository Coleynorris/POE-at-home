# Reference: Totems and Decoy Totem (PoE 1)

Status of each fact: **verified** (with the game table and row) or **unverified**. Tables are read with
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value>` (see `tools/agent-loop/GAME_DATA.md`;
`_row` is not a filter column: select by `Id` / `GrantedEffect` / `StatSet`). **The game data wins** over the wiki.
The gem is a reward of "Breaking Some Eggs" (`a1q4`) with Steelskin, Vigilant Strike and Crushing Fist.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Decoy Totem is a strength (red) spell gem. Effect `DecoyTotem`, active skill `decoy_totem`, cast time 1000 ms, `IsManuallyCasted` true, target type `ANYWHERE_SELF_TARGET`. Skill types: Spell, Trappable, Mineable, Area, SummonsTotem, Multicastable, AreaSpell, Cooldown. Description: "Summons a totem that taunts nearby monsters to attack it." Icon `Art/2DArt/SkillIcons/taunttotem.dds`. Action type `TotemTaunt` | verified | `grantedeffects` r2197 (`Id` DecoyTotem); `activeskills` r281 (`Id` decoy_totem) |
| F2 | Per gem level (level: player level, mana, cooldown, stored uses, cooldown group, totem life bonus): 1: 4, 9, 4000 ms, 1, 36, +0 %; 2: 6, 10, same, +4 %; 3: 9, 10, same, +8 %; 4: 12, 12, same, +12 %; 5: 16, 14; 6: 20, 17; 7: 24, 18; 8: 28, 19. No attack speed change, no reservation. `CooldownNotRecoverDuringActive` is false | verified | `grantedeffectsperlevel` r20118–r20125 (`GrantedEffect` DecoyTotem); `grantedeffectstatsetsperlevel` r19961–r19964 (`StatSet` DecoyTotem, `totem_life_+%` in `AdditionalStats`) |
| F3 | The skill's constants: `base_totem_duration` 8000 (ms) and `base_totem_range` 60. Implicit stats: `base_skill_is_totemified`, `base_deal_no_damage` (the totem deals no damage), `totems_cannot_evade` (hits on it always land), `totem_ignores_cooldown`, `is_totem`. **How a totem's life is worked out is not in these rows**: the totem is a monster (`Metadata/Monsters/Totems/TauntTotem`, `LifeMultiplier` 120) and its life comes from the default monster life of a level × 1.20 × (1 + `totem_life_+%`). **Which level** (the player's level, or the gem's) is **unverified** (the wiki says a totem's life depends on the level of the skill gem's requirements / character level: check W:Totem and W:Decoy_Totem). | constants and flags verified; life rule **unverified** | `grantedeffectstatsets` r2206 (`Id` DecoyTotem: `ImplicitStats`, `ConstantStats`, `ConstantStatsValues` [8000, 60]); `monstervarieties` r2344 (`Id` Metadata/Monsters/Totems/TauntTotem: `LifeMultiplier` 120); `defaultmonsterstats` (see R1 table in TODO.md: level 4 = 36 life, level 10 = 78) |
| F4 | Totem range 60 and the project's scale: 1 unit ≈ 8.7 px (R1 of TODO.md) gives about 520 px. The scale is **unverified** (the game's range unit may not be the same as monster reach units; in play the Decoy Totem lands about one screen-third away: check on gameplay pictures) | **unverified** | `grantedeffectstatsets` r2206; TODO.md R1 |
| F5 | The taunt: nearby monsters are forced to attack the totem. Radius in the game depends on `decoy_totem_radius_+%` (an input stat of the skill → `base_skill_area_of_effect_+%`) and the skill's base area. The base radius is **not in the rows read** (the wiki gives about 3.5 to 4 metres: **unverified**). The taunted monsters also get the buff `taunted` ("You deal less damage to enemies which have not taunted you", for a player; for a monster targeting the totem it is just a forced target): not part of this spec | radius **unverified**; stat names verified | `activeskills` r281 (`Input_StatKeys`, `Output_StatKeys`); `buffdefinitions` r408 (`Id` taunted) |
| F6 | A player has one totem by default (a new one replaces the oldest when the limit is reached), and a totem is a monster-like object with life, no energy shield, with resistances. This is the wiki's reading; the number of allowed totems is a stat (`number_of_additional_totems_allowed` is in the buff `totemtest`, so the base is not an additional stat). The replacing rule is **unverified** in the tables | **unverified** (wiki) | W:Totem; `buffdefinitions` r205 (`totemtest`) |
| F7 | The Decoy Totem is placed at the cursor: the player casts "Totem Placement Speed"-affected summoning (about 0.6 s with a base totem placement time; the gem's cast time column here is 1000 ms) and the totem arrives after the cast; if the cursor is out of range the player first moves in range. The simple version here (stand still, place at range limit) is a project choice | cast time verified; behaviour **unverified** | `grantedeffects` r2197 (`CastTime`); W:Totem |
| F8 | Monsters that are taunted attack the totem with their normal skills; ranged monsters shoot it. When the totem dies they go back to the player | **unverified** (wiki / play) | W:Decoy_Totem |
| F9 | Decoy Totem is a reward of "Breaking Some Eggs" (`a1q4`) for every class, with Steelskin, Vigilant Strike and Crushing Fist (T:questrewards r47–50 for the Marauder; the first three are already given by the reward window) | verified | `questrewards` r47–r50; `resources/quest_rewards.txt` |

## What to look for in reference pictures
- The totem itself: a short wooden pole with a carved face (the game's "taunt totem" model) standing on the ground, bigger than a
  monster's head, with its name plate "Totem" and a red life bar over it when hurt.
- Monsters standing around the totem and swinging at it instead of the player, while the player stands apart.
- The skill's gem tooltip: red gem, stat lines for Cost, Cooldown Time, Cast Time, Totem Duration, Totem Placement Range, "+x% to Totem Life".
- The skill bar slot with the clockwise cooldown sweep after use (as for Steelskin).

## Search queries for gameplay screenshots
- `path of exile decoy totem gem tooltip`
- `path of exile decoy totem act 1 marauder`
- `poe 1 decoy totem taunt monsters attack totem`
- `poewiki Decoy_Totem` and `poewiki Totem`
- `video-frames.py search "path of exile decoy totem act 1"` (GAME_DATA.md) for stills of the use

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
