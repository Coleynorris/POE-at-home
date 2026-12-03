# Reference: Arcane Surge Support's buff (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. Tables read from the local install
(`tools/agent-loop/GAME_DATA.md`). Game data beats the wiki. Wiki page: W:Arcane_Surge_Support (not read by the
planner; its numbers are the ones below if it agrees). Row numbers are `_row` as printed by `lookup.py`.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | **Arcane Surge Support** is the Witch's start support gem (`StartSupportGem` 342), Intelligence (blue), `SupportGemArcaneSurge` | verified | T:characters r1, T:skillgems r342 |
| F2 | Effect row `SupportArcaneSurge`: `IsSupport` true, `AllowedActiveSkillTypes` = `Spell` only, `AddedActiveSkillTypes` = `Duration`, excluded: `Trapped`, `RemoteMined`, `SummonsTotem`, `HasReservation`, `ReservationBecomesCost`; `CastTime` 1000. Description: "Each supported spell will track how much mana you spend on it, granting a buff when the total mana spent reaches a threshold. Cannot support skills used by totems, traps, mines or skills with a reservation." | verified | T:grantedeffects r8771 (`lookup.py grantedeffects Id==SupportArcaneSurge`) |
| F3 | Constant stats `[4000, 20, 30]` = `support_arcane_surge_base_duration_ms` (4 s), `support_arcane_surge_cast_speed_+%` (**+20 % increased cast speed**), `support_arcane_surge_mana_regeneration_rate_+%` (**+30 % increased mana regeneration rate**) | verified | T:grantedeffectstatsets r8759 `ConstantStatsValues` (`lookup.py grantedeffectstatsets Id==SupportArcaneSurge`) |
| F4 | Per level (already copied into `resources/gem_levels.txt`, lines `support ARCANE_SURGE`): `support_arcane_surge_spell_damage_+%_final_while_you_have_arcane_surge` = **14 %** more at gem level 1 (14, 14, 15, 17, 18, 18 for levels 1–6) and `support_arcane_surge_gain_buff_on_mana_use_threshold` = **15** at level 1 (15, 16, 17, 19, 22, 26 for levels 1–6). Player level needed: 1, 2, 4, 7, 11, 16 | verified (the file's own comment names the rows) | T:grantedeffectstatsetsperlevel r50819–r50824; `resources/gem_levels.txt` lines 376–383 |
| F5 | Mana cost multiplier **130 %** at every level, so level 1 Fireball: 5 × 1.30 = **6.5** mana per cast | verified | T:grantedeffectsperlevel r51210–r51215 (as GemType's comment says); Fireball's 5 mana is `GemType.FIREBALL` |
| F6 | Buff `arcane_surge`: name "Arcane Surge", description "You have increased Cast Speed and have increased Mana Regeneration rate.", visible (not `Invisible`). A second, invisible buff `arcane_surge_mana_spent` (`Id2` ArcaneSurgeManaSpent) is the game's own counter of the mana spent: the count is real, kept per supported spell in the game; this build keeps one total on the player | verified | T:buffdefinitions r895 and r914 |
| F7 | Buff icon: `Art/2DArt/BuffIcons/ArcaneSurge.dds`; its look effect `Metadata/Effects/Spells/monsters_effects/aura/support_gem_buff/arcane_surge/arcane_surge.epk` (not used in this item) | verified | T:buffvisuals r744 `arcane_surge` |
| F8 | Fireball at gem level 1: mana 5, cast time **0.75 s**, fire damage 9 to 14 (already in the build). With the buff: cast time 0.75 ÷ (1 + 0.20) = **0.625 s**; damage 9 × 1.14 = **10.26** to 14 × 1.14 = **15.96** | verified (Fireball numbers from `gem_levels.txt` and `GemType.FIREBALL`); the sums are arithmetic | `resources/gem_levels.txt` line 90 |
| F9 | Mana regeneration: the build's base is 1.75 % of the maximum per second (`Player.MANA_REGENERATION`; the wiki's 1.8 % is B03's unverified note). +30 % increased: 1.75 × 1.30 = **2.275** % per second; for the Witch's 34 mana that is 0.595 → 0.7735 mana per second | arithmetic from verified numbers | F3, `Player` |
| F10 | Counting at level 1 with Fireball: casts cost 6.5 each: after cast 1 total 6.5, after cast 2 total 13.0 (below 15), after cast 3 total 19.5 ≥ 15 → buff, 4.5 carried. The count reaches the threshold on cast 3 whether the cost is counted as 6.5, rounded to 7 (21 ≥ 15 on cast 3 too: 14 after cast 2, below 15) or shown as 6 (12 after cast 2, 18 after cast 3), so the test is not sensitive to the rounding | arithmetic | F4, F5 |
| F11 | Behaviour in play (wiki, from memory of the gem): the buff is gained after the threshold is spent on supported spells, lasts 4 s; the more spell damage applies to the supported spells only; the cast speed and mana regeneration apply to the character. Whether the cast that reaches the threshold is itself buffed, whether the carried-over rest is kept and whether a further cast renews the time: **unverified** (the spec fixes a reading and the reviewers accept it) | **unverified** | W:Arcane_Surge_Support |

## What to look for in reference pictures
- The buff icon at the top left of the screen (a small blue, swirl-like icon) with the seconds left under it,
  next to the flask buffs; it disappears after 4 s without a new threshold.
- The Witch's Fireballs leave her hand faster while it is on (the cast time falls from 0.75 to 0.625 s); the
  buffed hits show larger numbers (14 % more); the blue mana globe refills a little faster.
- The gem's tooltip (spec 083): "Gain Arcane Surge after Spending a total of 15 Mana", "Arcane Surge grants 14 %
  more Spell Damage", "lasts 4 seconds", "20 % increased Cast Speed", "30 % increased Mana Regeneration rate".

## Search queries for gameplay screenshots
- `path of exile arcane surge buff icon`
- `path of exile arcane surge support gem tooltip level 1`
- `poewiki Arcane Surge Support`
- `path of exile witch fireball arcane surge twilight strand`
- YouTube: "Path of Exile Witch start Fireball Arcane Surge Support Act 1" with
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
