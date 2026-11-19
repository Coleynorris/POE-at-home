---
id: 008-player-base-values
title: Player base life, mana, attributes and unarmed damage come from the game tables
todo_item: B03 Player base values checked against the tables
reference: 008-player-base-values.md
scenarios: player_base_values
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The player's starting numbers are typed in by hand and some are wrong (unarmed damage is
2–6; the table says 2–8 for the Marauder). Put the table values for the seven classes in a
data file, make the code read them, and prove with logged values that the code equals the
table. **No screen changes** except the numbers the character panel already shows.

# Scope
1. **A data file under `resources/`** (comment naming the source table and rows) with, per
   class (T:characters r0–r6): `BaseMaxLife`, `BaseMaxMana`, `BaseStrength`, `BaseDexterity`,
   `BaseIntelligence`, `MinDamage`, `MaxDamage`, `WeaponSpeed` (ms), `MaxAttackDistance`.
2. **`CharacterClass` / `Player` read it.** Remove the hand-typed strength/dex/int in
   `CharacterClass`, `BASE_LIFE` and `BASE_MANA` in `Player`, the two copies of the unarmed
   damage (`UNARMED_MIN/MAX` in `ActiveSkill`, `UNARMED_MIN_DAMAGE/MAX_DAMAGE` in `Player`)
   and the unarmed speed (`UNARMED_SPEED` 1.2): all come from the class row. Unarmed attacks
   per second = 1000 / `WeaponSpeed`.
3. **Driftwood Club** (`ItemBase`): damage 6–8, 690 ms (1000 / 690 = 1.449 attacks per
   second), critical chance 5 %, reach 11 (T:weapontypes r173; `Critical` 500 = 5.00 %).
   Fix the code values where they differ. The implicit "10 % reduced enemy stun threshold"
   stays as it is if it already exists; otherwise leave it for E01.
4. **Mana regeneration** stays 1.75 %/s unless the agent confirms the wiki value (1.8 %/s,
   **unverified**) from W:Mana; log which one is used and why.

# Out of scope
- Evasion, resistances, per-level life/mana, hit chance and armour (B02).
- Sprites for other classes; the class selection screen (G05).
- Reach in pixels (unit scale unverified, see B04).

# Acceptance criteria
- **AC1** `notes.txt` has one line per class (all seven) with the code's life, mana, strength,
  dexterity, intelligence, min/max damage, attack time and reach next to the table values,
  and `equal = true` on each.
- **AC2** Marauder unarmed: logs damage 2–8 and attack time 833 ms (1.20 attacks per second).
- **AC3** With a Driftwood Club equipped: logs damage 6–8, attack time 690 ms, critical 5 %,
  reach 11.
- **AC4** Witch, Ranger and Shadow log unarmed 2–5; Scion, Duelist and Templar 2–6.
- **AC5** No hand-typed unarmed damage or class attribute constants remain in
  `CharacterClass.java`, `Player.java` or `ActiveSkill.java` (grep-able).
- **AC6** `player_base_values.png`: the character panel of a new Marauder shows Strength 32,
  Dexterity 14, Intelligence 14, life 66, mana 47; no exceptions in the log. (Correction,
  2026-11-19: the panel shows totals, as the real game does. Life 66 = base 38 + 12 for
  level 1 + 16 from 32 Strength; mana 47 = base 34 + 6 for level 1 + 7 from 14 Intelligence.
  The table's 38 and 34 are the base values, logged in notes.txt, not what the panel shows. Don't
  change the panel or the orbs to 38 / 34.)
- **AC7** Earlier scenarios still run without a new exception; the summary says whether any
  logged damage number changed because unarmed maximum went from 6 to 8.

# Capture scenarios (add to `src/Exile/CaptureScenarios.java`)
- `player_base_values`: for each `CharacterClass` build a `Player` and log the AC1 line; for
  the Marauder log the unarmed damage range and attack time, equip a Driftwood Club and log
  AC3, roll 1 000 unarmed hits and log min/max (≥ 2, ≤ 8); open the character panel on the
  Marauder, shoot `player_base_values`, stop.

# Allowed differences
- Attack time may be logged as 833 ms or as 1.20 attacks per second (rounding of 1000/833).
- Mana regeneration 1.75 or 1.8 %/s, as long as the choice is logged and justified.
