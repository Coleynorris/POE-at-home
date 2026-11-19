---
id: 007-monster-values-from-tables
title: Monster life, damage, experience and attack time come from the game tables by area level
todo_item: B01 Monster values come from the game tables, by area level
reference: 007-monster-values-from-tables.md
scenarios: monster_values
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Today the Drowned's numbers are typed into `Monster` by hand (22 life, 3–6 damage, 50-update
attack cooldown, 90 % experience). Replace them with the game's own numbers: a data file
holds, per monster kind, the multipliers of `MonsterVarieties` and `MonsterTypes`, and a
level table (`DefaultMonsterStats`). A monster built for an area level gets its life, hit
damage, experience and attack time from them (rule R1 of TODO.md). **The Twilight Strand
looks the same**; only the numbers change.

# Scope
1. **Data files under `resources/`** (not typed in Java), each with a comment naming the
   source table and row:
   - the level table: for levels 1–13, the columns `Damage`, `MonsterLife`, `Experience`,
     `Evasion`, `Accuracy`, `Armour` of `DefaultMonsterStats` (reference F1);
   - the monster kinds: for `ZombieDrownedStrand1` (T:monstervarieties r1219) the columns
     `LifeMultiplier` 108, `DamageMultiplier` 90, `ExperienceMultiplier` 90, `AttackSpeed`
     2400, `MovementSpeed` 8, `MaximumAttackDistance` 8, and from its type `ZombieStrand`
     (T:monstertypes r97) `DamageSpread` 30, `Accuracy` 100, `Armour` 0, `Evasion` 0.
2. **A loader and one formula point.** One class (for example `MonsterStats`) reads both
   files and answers for a (kind, area level, rarity): maximum life, hit damage range, attack
   time in updates, experience. Rarity factors are the ones already in the code
   (magic/rare bonuses of spec 001); the unique factors (x7.98 life, x1.70 damage, x5.5
   experience) are stored in the data but only used by B07, not here.
3. **`Monster` uses it.** The hand-typed life (22), damage (3–6), experience percent (90) and
   the attack cooldown become values taken from `MonsterStats`. `AreaInstance` passes the
   area's level (`AreaDefinition` level; the Twilight Strand is 1) when it builds monsters.
   Hit damage is rolled uniformly in ±`DamageSpread` % around the mean.
4. **Experience** a kill gives = `Experience[L]` x `ExperienceMultiplier`/100 x rarity
   bonus, replacing the 90 % constant. The player's experience bar keeps working.
5. Movement speed and reach are **not** changed in this item (their unit is unverified,
   reference F8); keep today's values but store the table numbers in the data file.

# Out of scope
- Hillock and any unique (B07), Sand Spitters and other kinds (C02), armour/evasion use in
  combat and hit chance (B02), life bars over heads (B05), monsters of other areas (Phase Z).
- Changing modifiers or pack logic of spec 001.

# Acceptance criteria
- **AC1** `notes.txt` logs, for a normal Drowned built at level 1: maximum life 24
  (22 x 1.08 = 23.76, rounded), hit range 3.1 to 5.8 (4.99 x 0.90 = 4.49, ± 30 %), attack
  time 2400 ms, experience 20 x 0.90 = 18.
- **AC2** `notes.txt` logs a magic and a rare Drowned at level 1 with life 59 and 116
  (23.76 x 2.48 = 58.9; 23.76 x 4.90 = 116.4) before any modifier, and their experience as
  18 x 3.5 = 63 and 18 x 8.5 = 153 (use the rarity factors of spec 001 only if they equal
  these; otherwise log both and say which the code uses).
- **AC3** `notes.txt` logs the same Drowned built at level 5: life 42 x 1.08 = 45 (45.36),
  hit mean 7.5 x 0.90 = 6.75, experience 51 x 0.90 = 46.
- **AC4** Over 1 000 rolled hits of a level 1 Drowned the lowest is ≥ 3.1 and the highest
  ≤ 5.8, and the mean is within 0.1 of 4.49; logged.
- **AC5** The data files contain levels 1–13 of the level table; a logged check prints each
  row's values and "equal to table = true" (compared with the numbers in the reference).
- **AC6** No hand-typed life, damage, experience or attack-time constant for the Drowned
  remains in `Monster.java` (grep-able); `MonsterStats` is the only place that reads them.
- **AC7** `monster_values.png`: the Twilight Strand with a hovered Drowned; its name plate
  shows its life bar, HUD present, nothing else changed, no exceptions in the log.
- **AC8** Earlier scenarios (`target_*`, `monster_packs`, `safe_changes`) still run; their
  life numbers change to the new table values and the summary says so.

# Capture scenarios (add to `src/Exile/CaptureScenarios.java`)
- `monster_values`: wait for the zone; build (outside the zone's list, or in a scratch
  instance) a normal, magic and rare Drowned at level 1 and a normal one at level 5; log
  their life, hit range, attack time and experience; roll 1 000 hits and log min/max/mean;
  log the level-table check; then place a normal Drowned 250 px from the player, hover it,
  shoot `monster_values`, stop.

# Allowed differences
- Rounding of life to a whole number (the game shows whole numbers); hit damage may stay
  fractional internally.
- Movement speed and reach keep today's pixel values (unit scale unverified).
- Rare monster life may still carry modifier multipliers on top; AC2 is checked before them.
