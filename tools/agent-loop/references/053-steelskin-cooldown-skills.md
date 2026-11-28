# Reference: skill cooldowns and Steelskin (PoE 1)

Status of each fact: **verified** (with the game table and row) or **unverified**. Tables are read with
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value>` (see `tools/agent-loop/GAME_DATA.md`).
**The game data wins** over the wiki. The gem is the reward of "Breaking Some Eggs" (`a1q4`, `questrewards` r48).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The gem: strength (red) gem `SkillGemSteelskin`, effect `QuickGuard`, active skill `steelskin`, cast time 0 (instant), `IsManuallyCasted`. Description: "Applies a buff which can take some of the damage from hits for you before being depleted. Shares a cooldown with other Guard skills." Skill types: Spell, Buff, Instant, Duration, Triggerable, Guard, Cooldown. Icon `Art/2DArt/BuffIcons/QuickGuard.dds` | verified | `skillgems` r395; `grantedeffects` r10973 (`Id` QuickGuard); `activeskills` r1491 (`Id` steelskin, `Description`, `ActiveSkillTypes`, `Icon_DDSFile`) |
| F2 | Constant stats: `quick_guard_damage_absorbed_%` = 70 and `base_skill_effect_duration` = 1500 (ms). Implicit stats: `base_deal_no_damage`, `display_this_skill_cooldown_does_not_recover_during_buff` (the cooldown does not run while the buff is up), `display_skill_buff_grants_bleeding_immunity`. Input stats of the skill include `quick_guard_additional_physical_damage_reduction_%` (comes from other sources, not the gem alone) | verified | `grantedeffectstatsets` r10932 (`Id` QuickGuard); `activeskills` r1491 `Input_StatKeys` |
| F3 | Per gem level (level: player level, mana, cooldown, stored uses, absorb limit): 1: 4, 4, 3000 ms, 1, 54; 2: 6, 5, 3000, 1, 66; 3: 9, 5, 3000, 1, 86; 4: 12, 6, 3000, 1, 109; 5: 16, 7, 3000, 1, ?; 6: 20, 7. `CooldownGroup` 10 (the guard group) on all. No attack speed change | cost, cooldown, group, player level verified; the absorb limit is `BaseResolvedValues[0]` of the stat set row: 54, 66, 86, 109 for levels 1–4, **read as `quick_guard_damage_absorb_limit`; the reading is unverified** | `grantedeffectsperlevel` r61260–r61263 (`Level`, `PlayerLevelReq`, `CostAmounts`, `Cooldown`, `StoredUses`, `CooldownGroup`); `grantedeffectstatsetsperlevel` r60629–r60632 (`BaseResolvedValues`, `FloatStats` = `quick_guard_damage_absorb_limit`) |
| F4 | How the guard works in play: 70 % of the damage of each hit is taken by the guard instead of the player, until the guard has absorbed its limit or its 1.5 s are over; the rest of the hit is taken normally. Which damage types it takes (all types in the game's Steelskin) and whether the limit is per use (here) are **unverified** here; check the wiki page text | stat values verified; behaviour **unverified** | W:Steelskin; `grantedeffectstatsets` r10932 |
| F5 | Tooltip wording: skill gem lines in PoE read "Cooldown Time: 3.00 sec", "Cost: 4 Mana", "Lasts 1.50 seconds", "Damage Absorbed: 70%" style lines; the exact words and order are **unverified**, check a gem picture | **unverified** | W:Steelskin; reference pictures |
| F6 | Cooldown rule: using the skill starts a cooldown; it can't be used again until it ends. For Steelskin the cooldown does not recover while the buff is on, so the total wait from the use is buff + cooldown (1.5 + 3.0 s). Stored uses = 1 | verified for the numbers, from F2/F3 | `grantedeffectsperlevel` r61260 (`Cooldown`, `StoredUses`); `grantedeffects` r10973 `CooldownNotRecoverDuringActive` (false in the row: **the flag is false, but the implicit stat in F2 says it does not recover; follow the stat, say so**) |
| F7 | Skill bar: a skill on cooldown shows a dark clockwise sweep over its icon that shrinks as the cooldown runs out; the remaining time is shown as a number on the icon for cooldowns longer than a short time; a skill that becomes ready flashes. (From play; the details are **unverified** in writing) | **unverified** | reference pictures and videos |
| F8 | The gem is a reward of "Breaking Some Eggs" (with Decoy Totem, Vigilant Strike, Crushing Fist) and already exists in the project's reward data | verified | `questrewards` r47–50, r48; `resources/quest_rewards.txt` |

## What to look for in reference pictures
- A skill bar with a skill on cooldown: the shape of the sweep (clockwise wipe from the top, dark and translucent), whether a number is
  shown, and the flash when ready.
- The Steelskin buff icon at the top left with a timer, and the Marauder with the guard on (a blue-grey aura is typical).
- The floating or on-screen feedback when damage is absorbed, and the gem tooltip (wording of the cooldown, duration and the absorb lines).

## Search queries for gameplay screenshots
- `path of exile steelskin gem tooltip level 1`
- `path of exile steelskin guard skill buff icon`
- `poe 1 marauder act 1 steelskin cooldown skill bar`
- `poewiki Steelskin` (W:Steelskin) and `poewiki Guard_skill`
- `video-frames.py search "path of exile marauder steelskin act 1"` (GAME_DATA.md) for stills of the use

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
