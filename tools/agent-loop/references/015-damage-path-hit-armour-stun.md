# Reference: hit chance, armour and stun (PoE 1)

Status: **verified** (game table and row) or **unverified** (why). Game data beats the wiki.

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Chance to hit = 1.25 x accuracy / (accuracy + (evasion / 5)^0.9), at least 5 %, at most 100 %. Worked: 14 vs 15 -> 104.9 % clamped to 100 %; 14 vs 67 -> 71.9 %; 14 vs 200 -> 42.0 %; accuracy 1 vs evasion 5000 -> 0.25 % clamped to 5 %. Attacker's accuracy, defender's evasion | formula from the wiki (not in the tables); equals the code already in `Monster.chanceToBeHit` | https://www.poewiki.net/wiki/Accuracy |
| F1b | Level 1 monster: Accuracy 14, Evasion 67, Armour 16, damage 4.99, life 22. Level 2: 15 / 86 / 23 | verified | T:defaultmonsterstats r0, r1 (`lookup.py defaultmonsterstats DisplayLevel==1`) |
| F1c | The Drowned of the Strand uses type `ZombieStrand`: `Accuracy` 100, `Armour` 0, `Evasion` 0, `DamageSpread` 30. Read as "% of the level's value": accuracy 14, armour 0. The code keeps the full level evasion 67 for the Drowned, so the type's 0 evasion is not read as a percentage there | table values verified; the percentage reading is **unverified** | T:monstertypes r97 |
| F1d | Player: +2 accuracy per level; base evasion in the code is 15 at level 1 | **unverified** (real base not looked up) | `Player.java` |
| F2 | Armour reduces physical damage taken by armour / (armour + 5 x raw damage). 27 armour vs a 10 hit: 27/77 = 35.06 %, so 6.49 life lost. The wiki states a 90 % cap; no cap is used here | formula from the wiki; the cap is **unverified** | https://www.poewiki.net/wiki/Armour |
| F2b | Armour does not apply to elemental damage; resistances do (already in `Player.takeHit`) | wiki | same page |
| F3 | Stun: chance = 200 x damage / maximum life (100 % at half the life); 20 % or less never stuns; melee physical counts x1.25; stun lasts 350 ms. Damage is after mitigation | wiki; the 20 % rule and 350 ms are TODO rule R2's reading, **unverified** in the tables; x1.25 left out of this spec | https://www.poewiki.net/wiki/Stun |
| F3b | Driftwood Club implicit `StunThresholdReductionImplicitMace1` (`base_stun_threshold_reduction_+%` 10) lowers the target's threshold; not used here | verified | T:mods r3182 |
| F4 | A missed monster attack shows no text in PoE 1; the life orb does not change and the character does not flinch | **unverified**, from play memory | gameplay video |

## What to look for in reference pictures
- A monster swing that misses: no life lost on the orb, no flinch pose on the player.
- A stunned monster: hit-reaction pose, its swing interrupted.
- The character panel's armour and evasion lines at level 1, to judge plausible values.

## Search queries
- `path of exile accuracy evasion hit chance formula wiki`
- `path of exile armour physical damage reduction formula`
- `path of exile stun chance 200 damage maximum life`
- `poe twilight strand drowned attack miss evade gameplay`
