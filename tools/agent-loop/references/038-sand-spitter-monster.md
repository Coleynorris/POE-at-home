# Reference: the Sand Spitter's behaviour in The Twilight Strand (PoE 1)

Status per row: **verified** (game data on this PC) or **unverified**. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Sand Spitter (Twilight Strand): `Metadata/Monsters/SandSpitters/SandSpitter12`, `LifeMultiplier` 70, `DamageMultiplier` 120, `ExperienceMultiplier` 65, `AttackSpeed` 990 ms, `MovementSpeed` 20, `MinimumAttackDistance` 6, `MaximumAttackDistance` 30, `MinAgroRange` 50, `MaxAgroRange` 65 | verified | `lookup.py monstervarieties Id==Metadata/Monsters/SandSpitters/SandSpitter12` (T:monstervarieties r508) |
| F2 | Tags: beast, insect, ranged, very_slow_movement, extra_extra_small_height, hard_armour, physical_affinity, red_blood | verified | same row, `TagsKeys` |
| F3 | Type `SandSpitterTwilightStrand`: `DamageSpread` 20, `Accuracy` 100, `Armour` 0, `Evasion` 0, resistances row `Lightning1` | verified | `lookup.py monstertypes Id==SandSpitterTwilightStrand` (T:monstertypes r40) |
| F4 | Skills of the row: `MMASandSpitterProjectile` (its active skill is `monster_mortar_attack`, "like Monster Projectile but has an impact effect", cast time 1000 ms), `EASSandSpitterTaunt`, `MonsterWaitVeryShortWithCooldown`. Only the projectile is built here | verified | T:grantedeffects r623 (`GrantedEffectsKeys` of r508), T:activeskills r537 |
| F5 | The projectile's stats: area damage, projectile spread radius 3, minimum range 50, melee range +15; its AI file is `Metadata/Monsters/SandSpitters/SandSpitter.ais` | verified (values), **unverified** (what they mean on screen) | T:grantedeffectstatsets r629 (`MMASandSpitterProjectile`) |
| F6 | Level 1 numbers by rule R1: life 22 × 0.70 = 15.4, hit mean 4.99 × 1.20 = 5.99, spread ± 20 % → 4.8 to 7.2, experience 20 × 0.65 = 13. Magic life ×2.48, rare ×4.90 | verified (formula and table rows) | T:defaultmonsterstats row 0, TODO rule R1; mods `MonsterMagic2` / `MonsterRare2` |
| F7 | Pack in the Strand: `Act1-SandspitterStrand`, 1 to 3 monsters, weight 50 (`unknown_2` = [50]) next to `Act1-ZombieDrownedStrand`, 1 to 3, weight 100. Expected share of spitter packs ≈ 50 / 150 = 33 % | verified (weights read from an unnamed column: **unverified** that it is the spawn weight) | T:monsterpacks r1 and r0 |
| F8 | The unit scale (1 unit ≈ 8.7 px) gives the band 6 to 30 units ≈ 52 to 261 px | **unverified** scale | TODO rule R1 |
| F9 | Behaviour in play: the spitter stays back, rears and spits a ball of sand that flies in a line (or arcs) toward where the player stood; it can be dodged by moving; it does not melee. Projectile speed is not in the tables: use about 900 px/s | **unverified** | poewiki.net `Sand_Spitter`; gameplay videos |
| F10 | Marauder level 1 has 38 life + 12 per level and Drowned/spitter hits are ~5; the spitter's hit chance against the player follows R2 (accuracy 14 at level 1 vs the player's evasion) | verified (formula), see TODO R2 | T:defaultmonsterstats |

## What to look for in reference pictures
- Spitters standing apart from the player at a clear range, never in melee contact.
- A ball (sand, light brown) in flight and the creature's body pulled back for the throw.
- Packs of one to three on the beach, mixed with Drowned packs elsewhere; one pack kind per group,
  not mixed in one group.
- Damage numbers over the player small (about 5) at level 1.

## Search queries for gameplay screenshots
- `path of exile twilight strand sand spitter spitting gameplay`
- `poe 1 act 1 sand spitter projectile`
- `path of exile sand spitter wiki`
- `poewiki Twilight Strand monsters Drowned Sand Spitter`
