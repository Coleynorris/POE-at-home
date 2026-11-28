# Reference: Enduring Cry and Intimidating Cry, warcries (PoE 1)

Status: **verified** (game table and row) or **unverified**. Tables are read with
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value>` (`tools/agent-loop/GAME_DATA.md`). The game data wins
over the wiki (W:Enduring_Cry https://www.poewiki.net/wiki/Enduring_Cry; W:Intimidating_Cry https://www.poewiki.net/wiki/Intimidating_Cry;
W:Warcry https://www.poewiki.net/wiki/Warcry; W:Endurance_charge https://www.poewiki.net/wiki/Endurance_charge). Row numbers are the
`_row` the lookup prints (some tables print `null`; the row numbers below are the ones in `TODO.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Enduring Cry: Strength (red) gem, active skill `enduring_cry`, cast time 800 ms. Description: "Performs a warcry, taunting all nearby enemies to attack the user and granting a buff to the user and nearby allies. The user and allied players also gain endurance charges." Icon `Art/2DArt/SkillIcons/WarCryEnduring.dds`. Types: Buff, Area, Duration, Warcry, Cooldown. Target: self | verified | T:activeskills r20 (`Id` enduring_cry); T:grantedeffects r268 (`Id` EnduringCry, `CastTime` 800) |
| F2 | Intimidating Cry: Strength gem, active skill `intimidating_cry`, cast time 800 ms. Description: "Performs a warcry, taunting nearby enemies to attack the user and exerting subsequent attacks. The user and nearby allies gain a buff that grants movement speed." Icon `Art/2DArt/SkillIcons/WarCryIntimidating.dds`. Types: Area, Buff, Duration, Warcry, Cooldown, Physical | verified | T:activeskills r1278; T:grantedeffects r9692 |
| F3 | Gem items `Metadata/Items/Gems/SkillGemEnduringCry` (name "Enduring Cry") and `…SkillGemIntimidatingCry`; the "Royale" copy of Enduring Cry is not used. Both are in the Marauder's reward list of "The Caged Brute" (`a1q2`) | verified | T:baseitemtypes r1661 and r2137; T:skillgems r17 and r487 (`ItemExperienceType` GemProgression10, Strength 100 %); `resources/quest_rewards.txt` (T:questrewards r160, r161) |
| F4 | Gem levels 1..6, both skills: player level 10, 13, 17, 21, 25, 29; mana cost 13, 13, 14, 14, 15, 15; `Cooldown` 8000 ms; `StoredUses` 1; `CostMultiplier` 100; no reservation | verified | T:grantedeffectsperlevel `GrantedEffect` EnduringCry (first row r2876) and IntimidatingCry (r9692's level rows; first level row r53891 in TODO) |
| F5 | Per-level extra stats (same for both): `warcry_speed_+%` 0, 2, 4, 6, 8, 10; `base_skill_effect_duration` 2500, 2500, 2600, 2600, 2700, 2700 ms | verified | T:grantedeffectstatsetsperlevel `StatSet` EnduringCry r2854..2859; IntimidatingCry r53357..53362 |
| F6 | Enduring Cry constant stats: `endurance_charge_granted_per_X_monster_power_during_endurance_warcry` = 5; `enduring_cry_life_regeneration_rate_per_minute_%_per_5_power_up_to_cap` = 120 (so 120 per minute = 2 % of life per second per 5 power). Implicit: deals no attack / spell / secondary damage; `warcry_count_power_from_enemies` (power is counted from enemies) | verified (values); reading as "% of maximum life" **unverified** | T:grantedeffectstatsets r268 (`EnduringCry`) |
| F7 | Intimidating Cry constant stats: `intimidating_cry_movement_speed_+%_per_5_power_up_to_cap` = 3; `skill_empowers_next_x_melee_attacks` = 2. Implicit: `intimidating_cry_empowerd_attacks_deal_double_damage_display`, `enemies_taunted_by_your_warcies_are_intimidated` | verified | T:grantedeffectstatsets r9676 (`IntimidatingCry`) |
| F8 | The "up to cap" values (the maximum power counted) are not in the rows read. The wiki gives the caps: **unverified here**, the spec uses 20 power for Enduring Cry's regeneration and 25 for Intimidating Cry's speed | **unverified** | W:Enduring_Cry, W:Intimidating_Cry |
| F9 | Monster power for warcries: normal 1, magic 2, rare 10, unique 20. The monster power values are in the game data under another table than the dumped ones (not found) | **unverified** | W:Warcry |
| F10 | Warcry radius about 40 units; taunt about 3 s (the taunt statistics `taunt_duration_+%` exist in `stats` but the base value is not in the rows read); the buff icons last the `base_skill_effect_duration` above | **unverified** | W:Warcry; gameplay |
| F11 | Endurance charges: maximum 3 by default, each lasts 10 s, 4 % additional physical damage reduction and 4 % elemental resistances each; gaining one refreshes the timer | **unverified** here (wiki) | W:Endurance_charge |
| F12 | Intimidate: the target takes 10 % increased physical damage from attacks (wiki); the empowered attacks of Intimidating Cry deal double damage and are "exerted" | wiki; **unverified** here | W:Intimidate; W:Intimidating_Cry |
| F13 | Warcries taunt in an area around the user and have no hit; they can be used while moving? In the real game the warcry cast stops the character for the 800 ms cast | **unverified** | gameplay |
| F14 | Tooltip wording ("Cooldown Time 8.00 sec", "Cast Time 0.80 sec", "Duration 2.50 sec") and the order of lines | **unverified** | W:Enduring_Cry; gameplay screenshot |

## What to look for in reference pictures
- The ring or shout effect on the ground at the end of the cast, its size against the character (about as wide as a screen's third) and
  whether monsters show a taunt marker.
- The buff icons at the top left after a warcry: the endurance charge icon with the count, the warcry buff with its time.
- The tooltip of each gem: mana cost, cooldown, cast time, duration, requirement.
- The monsters' behaviour: all taunted monsters in the radius walking to the player, also a monster that was busy with a totem.

## Search queries for gameplay screenshots
- `path of exile enduring cry endurance charges buff icons screenshot`
- `poe 1 intimidating cry gem tooltip level 1`
- `path of exile warcry taunt radius screenshot`
- `path of exile enduring cry life regeneration buff tooltip`
- YouTube: "Path of Exile Enduring Cry Marauder act 1 gem" (pause on the top left icons just after the cast).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
