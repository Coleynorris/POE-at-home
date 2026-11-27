# Reference: local modifiers and quality on weapons and armour (PoE 1)

Status of each fact: **verified** (with the game table and row it came from) or **unverified**.
Tables are in `C:\Projects\poe-extract\out\tables\data\` (read them with `lookup.py`, see
`tools/agent-loop/GAME_DATA.md`). **The game data wins** over the wiki. The wiki pages named here
(`https://www.poewiki.net/wiki/<Page>`) were not opened while writing this file: everything taken
from them is marked **unverified**, and the reviewers check it against gameplay pictures.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A *local* modifier changes the item that carries it, not the character. Its stat id starts with `local_` and the stat row has `IsLocal` = true. Examples: `local_minimum_added_physical_damage` (stats r32), `local_maximum_added_physical_damage`, `local_physical_damage_+%`, `local_attack_speed_+%`, `local_critical_strike_chance_+%`, `local_base_physical_damage_reduction_rating`, `local_base_evasion_rating`, `local_energy_shield`, `local_physical_damage_reduction_rating_+%`. The same effect without `local_` in the id (for example a global `physical_damage_+%`) works on the whole character | verified (r32 `IsLocal` true; its `main_hand_local_…` / `off_hand_local_…` copies r793, r815 are `IsLocal` false). The wiki's wording (W:Modifiers#Local_modifiers) is unverified | `Stats` |
| F2 | Weapon physical damage: (base min–max + local added physical) × (1 + (sum of local `physical_damage_+%` + quality) / 100). Flat added first, then the increases, all increases and the quality **added together** into one multiplier | **unverified** (W:Damage, W:Quality, W:Item_level not read). Matches the TODO's own order "(base + added) × (1 + increased + quality)" | TODO E03; W:Weapon |
| F3 | Attacks per second of a weapon = 1000 / its `Speed` ms, × (1 + sum of local `attack_speed_+%` / 100). The game shows two decimals. Driftwood Club: `Speed` 690 ms → 1.449 → "1.45" before modifiers; with +10 % → 1.594 → "1.59" | base value verified (`WeaponTypes` r173: `Speed` 690, `DamageMin` 6, `DamageMax` 8, `Critical` 500, `RangeMax` 11); the formula **unverified** (W:Attack_speed) | `WeaponTypes` r173 |
| F4 | Weapon critical strike chance = base `Critical` / 100 % × (1 + sum of local `critical_strike_chance_+%` / 100). Driftwood Club 500 → "5.00%"; +20 % → "6.00%" | base verified (r173); formula **unverified** (W:Critical_strike_chance) | `WeaponTypes` r173 |
| F5 | Armour piece: (base roll + sum of local flat) × (1 + (sum of local increased + quality) / 100), separately for armour, evasion and energy shield. A combined stat (`local_armour_and_energy_shield_+%`) is an increase for both pieces; on a base with 0 of one of them it changes nothing there. Plate Vest has armour 19–27 (and no evasion or energy shield) | rolls verified (`ArmourTypes` for Plate Vest: `BaseItemTypes` r1109, armour 19–27, movement speed −3 %, requirement 12 Str); formula **unverified** (W:Armour, W:Item_quality) | `ArmourTypes`, `BaseItemTypes` r1109; the combined local stats exist in `Stats` and are used by `Mods` `LocalIncreasedArmourAndEnergyShield1` (r2.. in item_mods.txt: "Infixed", level 3, 15–26) |
| F6 | Added elemental damage on a weapon (`local_minimum_added_fire_damage` …) is shown on its own "Elemental Damage" line and is **not** raised by the physical damage increases or by quality | **unverified** (W:Elemental_damage) | `Mods` `LocalAddedFireDamage1` ("Heated", level 1: min 1–2, max 3–4) |
| F7 | Quality: 0–20 % for any item (the maximum can be raised by special modifiers: out of scope). On a weapon each point of quality adds 1 % increased physical damage; on armour each point adds 1 % to armour, evasion and energy shield. The weapon quality does nothing if the stat `local_quality_does_not_increase_physical_damage` is present | the stat's existence verified (`Mods` r23761 `HarvestAlternateWeaponQualityLocalMeleeWeaponRange_`); 1 %/point and the 20 % limit **unverified** (W:Quality). No table dumped here holds the per-class quality stats | W:Quality |
| F8 | Tooltip: weapon lines in the order class line, "Quality: +N%" (blue), "Physical Damage: a-b", "Elemental Damage: a-b", "Critical Strike Chance: x.xx%", "Attacks per Second: x.xx", "Weapon Range: n". For armour: "Quality: +N%", "Armour: n", "Evasion Rating: n", "Energy Shield: n". A value changed by modifiers or quality is drawn in blue ("augmented"), an unchanged one in white; the modifier lines themselves are blue too. Whole numbers for damage and defences, two decimals for speed and critical chance | **unverified** from text; check pictures. The present project draws modifier lines in the tooltip's blue already | gameplay screenshots |
| F9 | An unidentified item shows its base's own numbers only and no modifier lines (the quality line can show) | **unverified** in detail (the quality line on an unidentified item); the base-only rule was already built in E-phase work | gameplay |
| F10 | Local modifiers and Shield Crush / shield-based skills use the item's final armour and evasion (already done through `getLocalArmourAndEvasion()`) | built; the PoE rule is **unverified** (W:Shield_Crush says it counts "armour and evasion on shield") | existing code |

## Worked numbers for the capture (all follow F2–F5; they are the expected values)
- Driftwood Club 6–8 + "Adds 2 to 4 Physical Damage" + "20% increased Physical Damage": (8–12) × 1.2 = **9.6–14.4**; at quality 20: (8–12) × 1.4 = **11.2–16.8**.
- Driftwood Club plain, quality 10: 6–8 × 1.1 = 6.6–8.8; quality 20: 7.2–9.6.
- Driftwood Club +10 % local attack speed: 1000/690 × 1.1 = **1.594**; +20 % local critical: 5.00 × 1.2 = **6.00 %**.
- Plate Vest base 23, +10 flat armour, +20 % increased: 33 × 1.2 = **39.6**; at quality 20: 33 × 1.4 = **46.2**.
- Range limits of the real rolls: `LocalAddedPhysicalDamage1` "Glinting" (level 2): min 1, max 2–3; `LocalIncreasedPhysicalDamagePercent1` "Heavy" (level 1): 40–49 %; `LocalIncreasedAttackSpeed1` "of Skill": 5–7 %. The spec's 20 % and +2–4 values are set through the test hook to give round numbers.

## What to look for in reference pictures
- A weapon tooltip with changed numbers: whether the changed number (or the whole line) is blue, and whether the
  white base range stays visible next to it (PoE shows only the final number).
- Where the "Quality: +20%" line sits (under the item class line, above "Physical Damage") and its colour.
- The "Elemental Damage" line next to "Physical Damage" on a weapon with added fire, cold or lightning.
- An armour tooltip whose Armour number is blue, and one with a base-only number in white.
- Rounded numbers: whether the displayed attacks per second has two decimals.

## Search queries for gameplay screenshots
- `path of exile weapon tooltip augmented physical damage blue`
- `path of exile item tooltip quality +20% physical damage`
- `path of exile body armour tooltip armour blue increased armour quality`
- `poe 1 twilight strand driftwood club tooltip`
- `poewiki item quality weapon physical damage per 1%`
- YouTube: "Path of Exile act 1 gear check" (pause on a hovered weapon).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
