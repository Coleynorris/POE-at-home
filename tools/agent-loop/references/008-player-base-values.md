# Reference: player base values

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Marauder: BaseMaxLife 38, BaseMaxMana 34, Str 32, Dex 14, Int 14, MinDamage 2, MaxDamage 8, WeaponSpeed 833 ms, MaxAttackDistance 8 | verified | T:characters r0 (`lookup.py characters`) |
| F2 | Witch r1: Str 14 Dex 14 Int 32, damage 2–5; Scion r2: 20/20/20, 2–6; Ranger r3: 14/32/14, 2–5; Duelist r4: 23/23/14, 2–6; Shadow r5: 14/23/23, 2–5; Templar r6: 23/14/23, 2–6. All: life 38, mana 34, 833 ms, reach 8 | verified | T:characters r1–r6 |
| F3 | Driftwood Club: damage 6–8, Speed 690 ms, Critical 500 (5.00 %), RangeMax 11; implicit `StunThresholdReductionImplicitMace1` = `base_stun_threshold_reduction_+%` 10 | verified | T:weapontypes r173, T:baseitemtypes r561, T:mods r3182 |
| F4 | Attacks per second = 1000 / Speed: 833 ms → 1.20, 690 ms → 1.449 | arithmetic | F1, F3 |
| F5 | Current code differs: unarmed 2–6 (Marauder table 2–8); Driftwood Club 1.45/s is fine | verified (code) | `Player.java`, `ActiveSkill.java`, `ItemBase.java` |
| F6 | Mana regeneration 1.8 % of maximum mana per second (code has 1.75) | **unverified** | https://www.poewiki.net/wiki/Mana |
| F7 | Reach 8 / 11 in pixels (unit scale) | **unverified** | TODO.md R1 |

## What to look for in reference pictures
Only the character panel: a level 1 Marauder shows Strength 32, Dexterity 14, Intelligence 14,
Life 66, Mana 47 (full orbs 66/66 and 47/47): the panel and orbs show totals, base 38 / 34 plus the
level 1 bonus (+12 life, +6 mana) and the attribute bonuses (+16 life from 32 Str, +7 mana from 14 Int).

## Search queries
- `path of exile marauder level 1 character screen strength 32`
- `poewiki Marauder starting attributes life mana`
