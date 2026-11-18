# Reference: monster rarity, modifiers, packs and the target name plate (PoE 1)

Status of each fact: **verified** (with the game table and row it came from) or
**unverified** (with why it couldn't be found). The tables were dumped from the local
PoE 1 install on 2026-11-18 with `poe_data_tools` (see `tools/agent-loop/GAME_DATA.md`);
the JSON files are in `C:\Projects\poe-extract\out\tables\data\<table>.datc64.json`.
**The game data wins** over the wiki. The reviewers check the values against the same files.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Monsters have four rarities: Normal, Magic, Rare, Unique | verified | `Rarity` rows 0–3 (`Id` Normal/Magic/Rare/Unique) |
| F2 | Rarity colours in the game data (ARGB): Normal `0xffffffff` (#FFFFFF), Magic `0xff4040ff` (#4040FF), Rare `0xffffff30` (#FFFF30), Unique `0xffd09040` (#D09040). This project's `Exile.Rarity` uses the item text colours (magic #8888FF, rare #FFFF77, normal #C8C8C8) | table values verified. **Unverified** which of the two sets the name plate text uses: the `Rarity` row colours may be for frames/beams, not text. Check screenshots; if unsure, keep `Exile.Rarity` and say so | `Rarity.Color` |
| F3 | Number of modifiers: Magic `MinMods 1`, `MaxMods 2` (at most 1 prefix + 1 suffix). Rare `MinMods 4`, `MaxMods 6` (at most 3 prefixes + 3 suffixes) | verified (table). **Unverified**: whether all 4–6 are shown on the plate. Act 1 has only 4 prefixes and 6 suffixes that can roll (F8), so at level 1 a rare gets 4–6 of those 10 | `Rarity` rows 1 (Magic) and 2 (Rare): `MinMods`, `MaxMods`, `MaxPrefix`, `MaxSuffix` |
| F4 | Life from rarity: Magic **+148% final** (×2.48), Rare **+390% final** (×4.90), Unique +698% final (×7.98) | verified | `Mods` rows `MonsterMagic2`, `MonsterRare2`, `MonsterUnique2`: stat `monster_life_+%_final_from_rarity` |
| F4b | Rares also have a per-level life value: `RareMonsterLifeScalingPerLevel` level 1 → `Life` 33 (level 2 → 34, …, level 100 → 100) | value verified. **Unverified** how it applies (likely +33% more life for a rare at level 1, on top of F4; the table has no description). Use F4 alone and note this in the summary | `raremonsterlifescalingperlevel` row 0 |
| F5 | Experience from rarity: Magic **+250%** (×3.5), Rare **+750%** (×8.5), Unique +450% | verified | `Mods` `MonsterMagic1` / `MonsterRare1` / `MonsterUnique1`: stat `monster_slain_experience_+%` |
| F5b | Other rarity bonuses (all on every magic/rare monster, not shown as modifiers): damage +30% / +50% final (`monster_rarity_damage_+%_final`, `MonsterMagic5`/`MonsterRare5`); movement speed +10% / +25% (`base_movement_velocity_+%`, `MonsterMagic8`/`MonsterRare8`); attack and cast speed +20% / +33% with damage −20% / −33% final (`monster_rarity_attack_cast_speed_+%_and_damage_-%_final`, `MonsterMagic9`/`MonsterRare9`); rare size +10% (`base_actor_scale_+%`, `MonsterRare10`) | verified | `Mods` rows named |
| F6 | Rare names: a word from wordlist `MONSTER_PREFIX` (capitalised, e.g. "Grave") **joined with no space** to a word from `MONSTER_SUFFIX` (lowercase, e.g. "gnaw"): "Gravegnaw", "Rotbite", "Gloomshamble". Words are picked by the monster's tags (`SpawnWeight_Tags`); Drowned have the tag `zombie`: 54 prefixes and 61 suffixes. The monster type ("Drowned") shows under the name | verified (word lists and joining: suffixes have no leading space). **Unverified**: whether rare monsters also use `MONSTER_TITLE` (" the Hungry", leading space). Assume not | `Words` rows with `Wordlist` = MONSTER_PREFIX / MONSTER_SUFFIX / MONSTER_TITLE; `MonsterVarieties` `ZombieDrownedStrand1`.`TagsKeys` |
| F7 | Hovering a monster shows a name plate at the **top centre** of the screen: the name in rarity colour, a life bar under it, and for magic/rare the modifier list under the bar. Bosses get the bigger ornate bar instead | verified from gameplay (layout); check exact spacing in screenshots | gameplay screenshots |
| F7b | Name plate art (1080p atlas, `InGame/16.dds`): `EntityFrame{Normal,Magic,Rare,Unique}Left` 78×108, `…Middle` 124×108, `…Right` 78×108, `…Repeat` 54×108 (stretch Repeat on both sides of Middle). Life bar fill: `EntityLifeBar` 16×45 (`InGame/17.dds`); in-world bars: `MiniHealthBarBackground` 108×14, `MiniHealthBarFillEnemy` 8×14. Not yet in `resources/poe`; cut them with `cut_ui_piece.py` (GAME_DATA.md) | verified (atlas index `out/ui/uiimages1.txt`; the rare frame was cut and checked by eye) | `uiimages1.txt` |
| F8 | Monster modifiers that can roll at area level 1 (`Mods`, domain MONSTER, `Level` 1, weight on `default`). Name is the `Mods.Name` affix text: prefixes **Fecund** (`maximum_life_+%` 40, weight 8000), **Carapaced** (`base_additional_physical_damage_reduction_%` 50, 5000; not on `not_str` monsters), **Blurred** (`evasion_rating_+%` 100, 5000; not on `not_dex`), **Resplendent** (40% of life added as energy shield, `energy_shield_delay_-%` 150, 5000; not on `not_int`). Suffixes **of Flames** / **of Rime** / **of Electricity** (50% of physical damage added as fire / cold / lightning, plus exposure −25 on hit; 5000 each; one element excludes the others' affinities), **of the Magma** / **of the Ice** / **of the Tempest** (+75% fire / cold / lightning resistance and shorter ignite / chill+freeze / shock on self; 5000 each) | verified (table). **Unverified**: whether the plate shows the affix name ("of Flames") or a description ("Extra Fire Damage"). Check gameplay screenshots | `Mods` rows `MonsterModIncreasedLife`, `MonsterModPhysicalDamageReduction`, `MonsterModIncreasedEvasionRating`, `MonsterModFasterStartOfEnergyShield`, `MonsterModExtraFireDamage`, `MonsterModExtraColdDamage`, `MonsterModExtraLightningDamage`, `MonsterModResistantToFire`, `MonsterModResistantToCold`, `MonsterModResistantToLightning` |
| F9 | There is no "Hasted" at level 1. The speed modifier is **Quick** (`MonsterModAttackCastMovementSpeed`, level 6: movement +40%, attack +30%, cast +30%); "of Haste" (level 6) is an aura. For AC6 at level 1, use a level-1 modifier whose effect can be logged (e.g. Fecund: max life +40%), or the rarity's own movement bonus (F5b) | verified | `Mods` `MonsterModAttackCastMovementSpeed`, `MonsterModSpeedAura` |
| F10 | Twilight Strand packs (`MonsterPacks` with `WorldAreasKeys` = `1_1_1`): `Act1-ZombieDrownedStrand`, 1–3 monsters (`MinCount`/`MaxCount`), weight 100 (`unknown_2`), entries `ZombieDrownedStrand1/2/3` (weight 20 each) and `ZombieDrownedStrandWake1/2/3` (15 each); `Act1-SandspitterStrand`, 1–3 Sand Spitters, weight 50. Neither has a boss monster | verified (counts, entries). `unknown_2` read as the pack's spawn weight: **unverified** (the column has no name in the schema) | `MonsterPacks`, `MonsterPackEntries` |
| F10b | How often a pack is magic or rare-led, and how a rare's escort is built | **unverified**: no table found with these chances (`MonsterPacks`, `MonsterPackCounts`, `PackSizes`, `PackFrequencyNames` checked; `PackFrequencyNames` is for Necropolis). Fallback: per pack 75% normal, 17% magic (whole pack magic), 8% rare-led (one rare + the pack's normal monsters). Log the fallback in the summary | — |
| F11 | Normal Drowned at area level 1: `DefaultMonsterStats` level 1 gives life 22, experience 20, damage 4.99; `ZombieDrownedStrand1` has `LifeMultiplier` 108, `DamageMultiplier` 90, `ExperienceMultiplier` 90, `AttackSpeed` 2400 ms. The project uses 22 life, 3–6 damage, 90% experience (`src/Exile/Monster.java`): its life does not apply the ×1.08. Leave it unless the spec asks | verified | `defaultmonsterstats.csv` row 1, `MonsterVarieties` `ZombieDrownedStrand1` |

## What to look for in reference pictures
- Where the name plate sits (top centre, how far from the top edge, its width compared to
  the screen), the font size of the name compared to the modifier lines, the colour of
  each line, and whether the modifiers are one per line.
- Whether modifier lines read like "of Flames" (affix names) or like "Extra Fire Damage".
- The life bar: its thickness, colour (red), background, and frame or ornament.
- A rare monster's plate: name line, then type line (e.g. "Drowned"), then bar, then mods.
- How packs look on the ground: how close the monsters stand, and how many there are.

## Search queries for gameplay screenshots
- `path of exile rare monster name plate screenshot`
- `path of exile hover monster name life bar top of screen`
- `poe 1 magic monster modifiers screenshot`
- `path of exile twilight strand rare zombie`
- `reddit pathofexile rare monster mods ui`
- YouTube: "Path of Exile act 1 league start" (pause on a hovered rare).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
