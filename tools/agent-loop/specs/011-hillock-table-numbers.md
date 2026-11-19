---
id: 011-hillock-table-numbers
title: Hillock's life, damage, experience and attack time come from the game tables, and the sword pull-out refills his life
todo_item: B07 Hillock's numbers from the table
reference: 011-hillock-table-numbers.md
scenarios: hillock_values
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Hillock still has hand-typed numbers (160 life, 5–9 damage, a 1.65 s attack made from
animation lengths, an "estimated" unique bonus). Give him the numbers of his table row
through `MonsterStats` (spec 007), and make the sword phase work as in the game: at half
life he is invulnerable for about one second while he pulls the sword out, and his life
(and boss bar) goes back to 100 %.

# Scope
1. **Data.** Add a `kind` line for Hillock to `resources/monster_stats.txt`
   (T:monstervarieties r1193 `ZombieBossHillockNormal`: life 180, damage 101, experience 150,
   attack 1650 ms, speed 16, reach 10; type `ZombieBossNormal`: read its `DamageSpread`,
   `Accuracy`, `Armour`, `Evasion` from T:monstertypes). The `unique` line already holds the
   bonuses (+698 % life final, +450 % experience, +70 % damage final).
2. **`MonsterStats`** answers for (Hillock, area level, unique): maximum life, hit range,
   experience, attack time. Use the unique bonus here (stored, unused, by spec 007).
3. **`Hillock`** takes those values: no `160`, `5`, `9` or experience constant left in
   `Hillock.java`. At level 1: life 22 × 1.80 × 7.98 = 316 (315.9), mean hit
   4.99 × 1.01 × 1.70 = 8.57 ± spread, experience 20 × 1.5 × 5.5 = 165.
4. **Attack time.** His attack takes 1650 ms from the start of one swing to the next (today
   built from `REST_AFTER_SWING` + animation length): make the rest after a swing so the
   total is 1650 ms. In the sword form the attacks are 20 % faster (1320 ms; the tables
   have no value, **unverified**, say so in the summary).
5. **Sword phase.** When his life first falls to 50 % or less he starts the extract
   (already there; the animation is 3000 ms, `CastTime` of T:grantedeffects r2632). Add:
   he takes **no damage** (hits do nothing, no number) for about 1 s from the moment he
   starts it; when the extract animation ends his life is set to maximum and the boss bar
   fills back to 100 %. It happens once per life.
6. Unchanged: his sprites, reach in pixels, speed in pixels, name plate and boss bar art,
   and the experience award path of spec 007.

# Out of scope
- The death screen and Hillock healing when the player dies (B06), and any other unique
  monster.
- Movement speed and reach units (still unverified, see spec 007).
- New art or animation for the extract.
- Armour, evasion, hit chance (B02).

# Acceptance criteria
- **AC1** `notes.txt` logs a Hillock built at level 1: maximum life 316, hit range (mean
  8.57, minimum and maximum from the spread), experience 165, attack time 1650 ms.
- **AC2** `notes.txt` logs the same Hillock built at level 3 (life 31 × 1.8 × 7.98 = 445,
  mean hit 6.16 × 1.01 × 1.70 = 10.58), proving the level table is used.
- **AC3** Over 1 000 rolled hits of the level 1 Hillock, min ≥ the low end, max ≤ the high
  end, and the mean within 0.15 of 8.57; logged.
- **AC4** `Hillock.java` has no hand-typed life, damage or experience number (grep-able:
  `160`, `minDamage = 5`, `maxDamage = 9`, `EXPERIENCE_PERCENT`).
- **AC5** Measured over 6 swings before and 6 after the sword: the average time from one
  swing start to the next is 1650 ms ± 100 ms before, about 1320 ms ± 100 ms after; logged.
- **AC6** `notes.txt` logs the sword phase: life when the extract starts (≤ 50 % of 316),
  "damage taken during the first second of the extract = 0" after the scenario hits him
  3 times in it, "hits ignored = 3", and life right after the extract = 316 (100 %).
- **AC7** Three boss-bar screenshots: `hillock_before.png` (about 55 % life, bar at that
  share), `hillock_extract.png` (during the extract, pulling animation, no damage number),
  `hillock_after.png` (extract over, bar full, he holds the sword). The bar art, name and
  position are as before.
- **AC8** The extract happens once: after it, bringing him below 50 % again does not start
  a second one (logged: "extracts = 1").
- **AC9** Earlier scenarios (`target_*`, `monster_values`, `ground_walk`, `life_bars`) still
  run without a new exception; a kill of Hillock gives 165 experience (logged).

# Capture scenarios (add to `src/Exile/CaptureScenarios.java`)
- `hillock_values`: wait for the zone; build a level 1 and a level 3 Hillock outside the
  zone's list and log AC1–AC3, roll the 1 000 hits. Then place a Hillock 300 px from the
  player in view, set his life to 55 %, shoot `hillock_before`. Let him swing 6 times at the
  (invulnerable, stationary) player and log the intervals. Lower his life to 45 % (starts
  the extract), wait ~15 updates, hit him 3 times with test damage, log AC6, shoot
  `hillock_extract`. When the extract ends log life and shoot `hillock_after`. Let him
  swing 6 more times (log intervals). Lower his life below 50 % again and log "extracts".
  Kill him, log the experience, stop.

# Allowed differences
- Rounding of life to whole numbers (315.9 shows as 316).
- The invulnerable time may be 1 s ± 0.3 s; the refill may happen at the end of the extract
  animation or at its moment of contact, as long as the screenshot after shows a full bar.
- The 20 % faster sword attacks are an assumption (**unverified**).
- His sprite size differs from the game's by a few pixels.
