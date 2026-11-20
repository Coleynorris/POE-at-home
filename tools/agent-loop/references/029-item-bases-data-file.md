# Reference: item bases, their numbers and the tooltip (PoE 1)

Status of each fact: **verified** (game table and row, read from the local install with `lookup.py` on
2026-11-20) or **unverified**. The game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A base item has a name, an item class, a size in cells, a drop level, implicit modifiers, tags and a visual identity. Driftwood Club: class One Hand Mace, 1x3, `DropLevel` 1, implicit `StunThresholdReductionImplicitMace1` (stat `base_stun_threshold_reduction_+%`, 10 to 10), no tags | verified | T:baseitemtypes r561; T:mods r3182 |
| F2 | Weapon numbers live in a separate table: Driftwood Club `DamageMin` 6, `DamageMax` 8, `Speed` 690 ms (1000/690 = 1.45 attacks per second), `Critical` 500 (= 5.00 %), `RangeMax` 11 | verified | T:weapontypes r173 (look it up by `BaseItemTypesKey`, not `_row`: `_row==173` finds nothing in `lookup.py`'s column syntax) |
| F3 | Armour numbers are a range, rolled once when the item is created. Plate Vest: `ArmourMin` 19, `ArmourMax` 27, evasion 0, energy shield 0, `IncreasedMovementSpeed` -3; 2x3, `DropLevel` 1, tag `str_armour` | verified (table). **Unverified**: that the roll is uniform (wiki W:Armour describes "ranges"; not a distribution) | T:armourtypes r194 (`BaseItemTypesKey` `Metadata/Items/Armours/BodyArmours/BodyStr1`); T:baseitemtypes r1109 |
| F4 | Shields share T:armourtypes and add `Block` from T:shieldtypes. Splintered Tower Shield (`ShieldStr1`): armour 9 to 12, `IncreasedMovementSpeed` -3 (as in the table: the wiki shows shields with no movement penalty, so apply nothing and show it only if the table says so), block 24 %, 2x4, `DropLevel` 1 | verified (table values). **Unverified**: whether the game shows the -3 % on a shield | T:baseitemtypes r915; T:armourtypes r0; T:shieldtypes r0 |
| F5 | Attribute requirements: Driftwood Club Str 14, Dex 0, Int 0; Splintered Tower Shield Str 11 | verified | T:componentattributerequirements r657 and r0 (`ReqStr`, `ReqDex`, `ReqInt`) |
| F6 | Counts of bases with `DropLevel` 1 to 13 (2026-11-19): 14 helmets, 13 body armours, 13 gloves, 13 boots, 13 shields, 8 belts, 12 rings, 10 quivers, 47 weapons of 15 classes; the 57 "amulets" are mostly talismans (keep real amulets only) | counts taken from the TODO; **unverified** by this reference: the agent counts again from the table and logs both | TODO.md E01 |
| F7 | The tooltip shows "Requires Level N, X Str, Y Dex, Z Int". In the real game the requirement level of an item comes from its base's requirement level, which for most items equals the `DropLevel`; the dumped `baseitemtypes` has `DropLevel` but no other level column | **unverified** (the equality). Use `DropLevel` and say so | W:Item_level; gameplay pictures |
| F8 | Weapon tooltip, in order: name, class, "Physical Damage: A-B", "Critical Strike Chance: X%", "Attacks per Second: Y", "Weapon Range: R", implicits, "Requires ...". Body armour tooltip: "Armour: N" (blue when modified), implicits, "Requires ...". Shield adds "Chance to Block: B%" | verified from gameplay for the order. **Unverified**: the exact decimals (two for attacks per second and critical chance) | gameplay pictures; W:Item |
| F9 | Item classes of the weapons: One Hand Sword, Thrusting One Hand Sword, One Hand Axe, One Hand Mace, Dagger, Claw, Sceptre, Wand, Bow, Staff, Warstaff, Two Hand Sword, Two Hand Axe, Two Hand Mace, and Fishing Rod or Rune Dagger (the 15th: the agent checks which have bases of drop level 1 to 13 and lists them) | **unverified** (class list written from memory; the agent reads the real class `Id`s from T:itemclasses) | T:itemclasses |

## What to look for in reference pictures
- The weapon tooltip: the order of its lines, the numbers of a Driftwood Club (6-8, 5.00%, 1.45) and a
  Rusted Sword; whether "Weapon Range" is shown.
- The armour tooltip: "Armour" value of a Plate Vest (19 to 27), the requirement line below the implicits, a
  shield's "Chance to Block".
- That unmet requirements are red (not part of this item).

## Search queries for gameplay screenshots
- `path of exile driftwood club tooltip`
- `path of exile plate vest item tooltip armour`
- `path of exile splintered tower shield chance to block tooltip`
- `poewiki Driftwood Club`, `poewiki Plate Vest`
