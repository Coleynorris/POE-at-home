---
id: 048-local-modifiers-and-quality
title: Local modifiers and quality change a weapon's or armour piece's own numbers and show in blue
todo_item: E03 Local modifiers and item quality
reference: 048-local-modifiers-and-quality.md
scenarios: local_mods_values, local_mods_tooltips, local_mods_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Since E02 an item can carry the game's real modifiers, but `ItemStats` still treats the `local_…` ones as
global stats of the player ("Local weapon and armour stats count as global ones for now"). After this item a
modifier whose stat id starts with `local_` changes **only the numbers of the item that carries it**: the
weapon's damage, attack speed and critical chance, and the armour piece's armour, evasion and energy shield.
The tooltip shows the changed values in blue (the game's "augmented" colour), and an item has a **quality**
(0–20 %) that adds 1 % physical damage (weapons) or 1 % armour / evasion / energy shield (armour) per point.
The weapon's changed damage and speed are what the player really hits with.

# Scope
1. **Which stats are local.** The set of stat ids handled as local is read from `resources/item_mods.txt`:
   every stat whose id starts with `local_` (T:stats `IsLocal` = true for them; the agent checks that the ones
   used by the kept modifiers all are, and logs any that are not). The stats the item maths covers:
   - weapon: `local_minimum_added_physical_damage`, `local_maximum_added_physical_damage`,
     `local_physical_damage_+%`, `local_attack_speed_+%`, `local_critical_strike_chance_+%`; the added fire /
     cold / lightning pairs (`local_minimum_added_fire_damage` …) are kept as separate elemental damage
     (summed with no increases, shown on their own line, see 4);
   - armour: `local_base_physical_damage_reduction_rating`, `local_base_evasion_rating`, `local_energy_shield`
     (flat), `local_physical_damage_reduction_rating_+%`, `local_evasion_rating_+%`, `local_energy_shield_+%`,
     and the combined `…_and_…_+%` ones (`ItemStats` already lists them).
   Every other `local_…` stat (accuracy, leech, penetration, socketed gem levels, …) stays as `ItemStats` has it
   today: global effect or text only. The summary lists which it is for each.
2. **No double counting.** A covered local stat no longer goes through `Item.modifiersFrom` as a player
   modifier. The item's own armour, evasion and energy shield that `modifiersFrom` adds to the player become the
   item's **final** values (after its local modifiers and quality), added once. `getLocalArmourAndEvasion()`
   (Shield Crush) reads the same final values.
3. **The maths** (reference F2, F3, F4):
   - physical damage min and max = (base + sum of local added physical) × (1 + (sum of local `physical_damage_+%`
     + quality) / 100), each rounded to a whole number for display (kept as decimals inside);
   - attacks per second = 1000 / base speed × (1 + sum of local `attack_speed_+%` / 100), shown with two
     decimals; the weapon's attack time in the game is 1000 / that;
   - critical strike chance = base critical (T:weapontypes `Critical` / 100 %) × (1 + sum of local
     `critical_strike_chance_+%` / 100), shown with two decimals;
   - armour, evasion, energy shield = (base roll + sum of local flat) × (1 + (sum of local increased + quality) / 100),
     rounded to a whole number; the combined `…_+%` stats add to each of the pieces they name.
   Quality is stored on the item (`quality`, 0–20, default 0; test hook `setQuality`), is **not** saved (S01) and
   is not given by any drop in this item. It adds to the same "increased" total, so quality 20 with 20 %
   increased physical damage is ×1.4, not ×1.2 × 1.2.
4. **Tooltip.** For a weapon the lines are "Physical Damage: min-max", then "Elemental Damage: min-max" (only when
   the item has added fire / cold / lightning, each part in its element colour is allowed but not required),
   "Critical Strike Chance: x.xx%", "Attacks per Second: x.xx", "Weapon Range". A number that differs from the
   base is drawn in **blue** (the colour the tooltip already uses for modifier lines); an unchanged number stays
   white. The same for "Armour", "Evasion Rating" and "Energy Shield" on armour. When quality is above 0 a first
   line "Quality: +N%" is shown in blue after the item class line and the name. An unidentified item (E-phase
   `isIdentified()` false) shows the base numbers only, as it hides its modifiers; the quality line is shown.
5. **The player really uses them.** The damage and attack speed the player's basic attack reads from the worn
   weapon (`ItemBase.getDamageMin/Max`, `getSpeed` used by `Player`/`Stats`) come from the item's final values, so
   a worn Driftwood Club with +2–4 physical damage and 20 % increased physical damage hits for 9.6–14.4. The
   agent finds where those are read and routes them through the item; a weapon with no local modifiers must give
   exactly the numbers it gives today (the earlier scenarios' notes stay the same).
6. **Test hooks.** Build an item from a base with chosen modifiers and rolled values (no randomness) and a
   quality; read its final damage, attacks per second, critical chance, armour, evasion and energy shield, and the
   tooltip lines with a flag per line saying whether it was drawn blue.

# Out of scope
Quality from currency (Whetstone, Armourer's Scrap, Gemcutter's Prism) and quality on flasks and gems; quality
from drops (E04); the "does not increase" quality variants; maximum quality modifiers; accuracy, leech and
penetration locals; requirements (E05); the character panel (E06) and its damage per second; showing the
weapon's DPS line; saving the quality (S01); new item pictures.

# Acceptance criteria
- **AC1** `local_mods_values` builds a Driftwood Club (base 6–8, 690 ms; T:weapontypes r173) with one modifier
  line "Adds 2 to 4 Physical Damage" (`LocalAddedPhysicalDamage1` at rolled values 2 and 4 — the agent sets the
  values directly; if the table's range cannot give them it logs the nearest legal values and uses those in
  AC1's numbers) and a second with "20% increased Physical Damage" (`LocalIncreasedPhysicalDamagePercent1` has
  range 40–49: the test sets 20 through the hook and logs that the value is outside the table's range because it
  is a hook). It logs `physical damage = 9.6-14.4 (shown 10-14)` for quality 0 (expected values:
  (6+2)–(8+4) × 1.2), and with quality 20: `(8-12) × 1.4 = 11.2-16.8 (shown 11-17)`.
- **AC2** `local_mods_values` logs, for the same club with `local_attack_speed_+%` = 10: attacks per second
  `1.45 -> 1.59` (base 1000 / 690 = 1.449; × 1.10 = 1.594) and the critical chance with `local_critical_strike_chance_+%`
  = 20 on base 5.00 % → `6.00 %`.
- **AC3** `local_mods_values` logs a Plate Vest (armour 19–27: use a rolled base of 23, set by the hook) with
  `local_base_physical_damage_reduction_rating` +10 and `local_physical_damage_reduction_rating_+%` +20: armour
  `(23+10) × 1.2 = 39.6 (shown 40)`; with quality 20: `33 × 1.4 = 46.2 (shown 46)`. A body armour with
  `local_armour_and_energy_shield_+%` 20 on base armour 23 and energy shield 0 logs armour 27.6 → 28 and energy
  shield 0 (an increased on a zero stays zero).
- **AC4** `local_mods_values` logs that the item's local numbers are **not** also given to the player: the
  player's `Stat.ARMOUR` with the AC3 vest worn (and identified) is exactly the vest's final armour (40), not
  40 + 10 or 40 + 20 % of anything (`armour stat = 40, final item armour = 40, double counted = false`); the
  player's physical damage multiplier (`Stat.PHYSICAL_DAMAGE`) with the AC1 club worn is unchanged from
  without it (`global physical damage change = 0`).
- **AC5** `local_mods_values` logs that a worn club with the AC1 modifiers makes the player's basic attack hit
  between 9 and 15 over 1 000 seeded hits against an enemy with no armour and no evasion (the observed minimum
  is ≥ 9.6 × 0.99 and the maximum ≤ 14.4 × 1.01 before any global modifier, which are none at that point) and
  that a worn plain club still hits 6–8 (`plain club unchanged = true`).
- **AC6** `local_mods_values` logs that an unidentified copy of the AC1 club reports the base numbers 6–8 in its
  tooltip lines and the same copy once identified reports 10–14 (`unidentified shows base = true`).
- **AC7** `local_mods_values` logs the quality rule alone: a Driftwood Club with quality 0, 10 and 20 and no
  modifiers → 6–8, 6.6–8.8 (shown 7–9), 7.2–9.6 (shown 7–10); and an unrelated modifier (`base_maximum_life`)
  does not change any of the item's own numbers.
- **AC8** `local_mods_values` logs the elemental line: a club with `local_minimum_added_fire_damage` 3 and
  `local_maximum_added_fire_damage` 7 shows `elemental damage = 3-7` and physical damage unchanged at 6–8, and a
  20 % increased physical damage modifier does not change the 3–7.
- **AC9** `local_mods_tooltips_weapon.png` shows the AC1 club's tooltip with quality 20: "Quality: +20%" in blue,
  "Physical Damage" showing the changed numbers in blue, "Attacks per Second" and critical chance in blue where
  AC2's modifiers are on, and "Weapon Range" in white; `local_mods_tooltips_armour.png` shows the AC3 vest with
  its armour in blue and evasion and energy shield (zero, absent) not shown. `notes.txt` logs each tooltip line
  with `blue = true/false`, and a third logged tooltip of the same club with no modifiers and quality 0 has
  `blue = false` on every number line.
- **AC10** Speed: `local_mods_frame_time` computes the final numbers of 5 000 items with random modifiers
  (item level 13 magic and rare weapons and armour, E02's roller) inside one update and logs the time (under
  150 ms), then opens the inventory with 40 such items and moves the cursor over each for 300 updates: the
  average frame time stays under 16.7 ms and no frame is over 50 ms; the slowest frame is logged. Earlier
  scenarios (mod tiers, identify, vendor, stash, starting kit, damage path, shield crush) still end without an
  exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `local_mods_values`: no picture. Builds the items of AC1–AC8 through the test hooks and logs every number,
  with the formula's expected value next to it and `equal = true` where they match (tolerance 0.01); stop.
- `local_mods_tooltips`: open the inventory, put the AC1 club (identified, quality 20), the AC3 vest and a plain
  club in the bag, hover each in turn and shoot the two pictures of AC9; log the tooltip lines with their colour
  flags; stop.
- `local_mods_frame_time`: AC10; stop.

# Allowed differences
- The exact blue (use the game's augmented-value blue if the project has none; the existing modifier-line blue
  is accepted) and the exact wording and order of the lines.
- Rounding for display (whole numbers for damage and armour, two decimals for speed and critical chance) may
  differ by one in the last digit from the game's; the logged unrounded values are what AC1–AC3 are judged on.
- The file formats and the names of the new methods and fields.
- Whether a `local_` stat outside scope item 1 has no effect or keeps its old global effect, as long as the
  summary lists it.
