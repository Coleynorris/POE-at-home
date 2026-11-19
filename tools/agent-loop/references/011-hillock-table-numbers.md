# Reference: Hillock's numbers and the sword phase (PoE 1)

Status of each fact: **verified** (with the table row it came from) or **unverified**.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Hillock = `Metadata/Monsters/ZombieBoss/ZombieBossHillockNormal`: LifeMultiplier 180, DamageMultiplier 101, ExperienceMultiplier 150, AttackSpeed 1650 ms, MovementSpeed 16, MaximumAttackDistance 10, `BossHealthBar` true, `ModsKeys` empty, skills `Melee` and `ZombieBossExtract`, type `ZombieBossNormal` | verified | `lookup.py monstervarieties Id=ZombieBossHillockNormal` (row 1193; row 1194 is the Standalone copy with `BossHealthBar` false) |
| F2 | The extract skill: `CastTime` 3000 ms, active skill `zombie_boss_extract`, stat set `ZombieBossExtract` | verified; **unverified**: what the stat set does (refill, invulnerability). Look in `grantedeffectstatsets` Id `ZombieBossExtract` (dump it if missing) and report what is there | `lookup.py grantedeffects Id=ZombieBossExtract` (row 2632) |
| F3 | Level table (`DefaultMonsterStats`), level 1: Damage 4.99, MonsterLife 22, Experience 20; level 3: 6.16, 31, 25 | verified | `resources/monster_stats.txt` (spec 007), `lookup.py defaultmonsterstats DisplayLevel==1` |
| F4 | Unique bonuses: life ×(1 + 698 %) = 7.98, experience +450 % = ×5.5, damage +70 % final = ×1.70 | verified as data (mods `MonsterUnique2` r4121, `MonsterUnique1` r4120, `MonsterUnique5` r4124). **Unverified**: that an act boss gets them (his `ModsKeys` is empty; the unique rarity supplies them) | `resources/monster_stats.txt` |
| F5 | Results at level 1: life 22 × 1.80 × 7.98 = 316; hit 4.99 × 1.01 × 1.70 = 8.57; experience 20 × 1.5 × 5.5 = 165 | computed from F1, F3, F4 | — |
| F6 | At about half life Hillock pulls the sword out; he is invulnerable for about one second and his boss bar refills to 100 % | user's observation from play (2026-11-19); the exact 50 % threshold is **unverified** | TODO.md B07; https://www.poewiki.net/wiki/Hillock |
| F7 | Sword attacks are faster than the bare-handed ones; the amount is not in the tables | **unverified**; the spec uses 20 % | https://www.poewiki.net/wiki/Hillock |
| F8 | The boss bar: ornate gold frame at the top centre (about x 521-1399, y 14-88 at 1920×1080), dark red fill, name "HILLOCK" in gold small caps; already built | verified (user's screenshot, repo) | `C:\Projects\poe-extract\hillock_bossbar.png`, `src/Exile/Hud.java` |
| F9 | `BossHealOnPlayerDeath` (mods row 4167) belongs to B06, not this item | verified | `lookup.py mods Id=BossHealOnPlayerDeath` |

## What to look for in reference pictures
- Before the sword: the bar partly empty; he has fists and the sword stuck in his shoulder.
- During the extract: he stands bent, pulling the blade; the bar has not moved yet.
- After: the bar is full again and he holds the sword.
- The boss bar stays at the top centre throughout; no damage numbers while he pulls.

## Search queries for gameplay pictures
- "Path of Exile Hillock sword phase health bar refill"
- "Path of Exile Hillock pulls sword out invulnerable"
- "Path of Exile Twilight Strand Hillock boss fight screenshot"
- poewiki.net Hillock
