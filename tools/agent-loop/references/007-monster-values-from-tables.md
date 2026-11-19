# Reference: monster values from the game tables

Everything here is from the installed game's tables (`lookup.py`) unless marked otherwise.

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Level 1 row: Damage 4.99, Evasion 67, Accuracy 14, MonsterLife 22, Experience 20, Armour 16. Level 5: Damage 7.5, Evasion 144, Accuracy 17, MonsterLife 42, Experience 51, Armour 48. Levels 1–13 are in TODO.md rule R1 | verified | T:defaultmonsterstats rows 0–12 (`lookup.py defaultmonsterstats DisplayLevel==1`) |
| F2 | Drowned of the Strand: LifeMultiplier 108, DamageMultiplier 90, ExperienceMultiplier 90, AttackSpeed 2400, MovementSpeed 8, MaximumAttackDistance 8; type `ZombieStrand` | verified | T:monstervarieties r1219 (`ZombieDrownedStrand1`; r1220–1221, 1226–1227 are identical variants) |
| F3 | `ZombieStrand`: Accuracy 100, Armour 0, Evasion 0, DamageSpread 30 | verified | T:monstertypes r97 |
| F4 | Formulas: life = MonsterLife[L] x LifeMultiplier/100 x rarity; hit = Damage[L] x DamageMultiplier/100 x rarity, rolled ± DamageSpread %; experience = Experience[L] x ExperienceMultiplier/100 x rarity. Level 1 Drowned: life 23.76, hit 4.49 (3.14–5.84), experience 18 | tables verified; formula shape from the wiki | TODO.md R1; https://www.poewiki.net/wiki/Monster |
| F5 | Rarity factors: life magic x2.48, rare x4.90, unique x7.98 (`MonsterMagic2`, `MonsterRare2`, `MonsterUnique2`, T:mods r4121); damage x1.30 / x1.50 / x1.70 (`…5`, r4124); experience x5.5 for unique (`MonsterUnique1`, r4120). Magic x3.5 and rare x8.5 experience: **unverified** here (TODO.md lists them; spec 001 uses +250 % / +750 %, which is x3.5 / x8.5) | life, damage, unique experience verified; magic/rare experience **unverified** | T:mods |
| F6 | Spec 001 already applies the magic/rare bonuses in code | verified (code) | `src/Exile/MonsterModifiers.java` |
| F7 | One attack lasts AttackSpeed ms (2400 ms = 144 updates at 60/s). The real swing also depends on the animation; use the table value | table verified; **unverified** against play | T:monstervarieties |
| F8 | Distance units (1 ≈ 8.7 px) and MovementSpeed units | **unverified** | TODO.md R1 |
| F9 | The game shows life as whole numbers | **unverified** | gameplay knowledge |

## What to look for in reference pictures
This is a logic feature; the screenshot only shows the beach still draws as before. In real
gameplay a level 1 Drowned dies to about 2 hits of the unarmed Marauder (2–8), a magic one to
about 6.

## Search queries
- `path of exile twilight strand drowned zombie gameplay`
- `poewiki monster life scaling by level default monster stats`
