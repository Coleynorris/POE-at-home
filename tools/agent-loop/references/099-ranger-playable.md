# Reference: the Ranger in PoE 1 (start kit, gems, place on the tree)

Status of each fact: **verified** (read from the game's tables on this PC) or **unverified**. Game data wins
over the wiki (`tools/agent-loop/GAME_DATA.md`). Lookups:
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`. Note that
`_row` cannot be used as a filter and some tables print `_row: null`; use the `Id` columns shown below.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Ranger is `Metadata/Characters/Dex/Dex`: life 38, mana 34, Strength 14, Dexterity 32, Intelligence 14, unarmed 2–5, 833 ms, `TraitDescription` "Traits: Dexterity, Ranged"; her `Description` starts "Swift and silent you stole the bounty of others." | verified | T:characters r3 (`lookup.py characters Name==Ranger`); the project's `resources/character_classes.txt` already holds the numbers |
| F2 | Start weapon `StartWeapons = [617]`: **Crude Bow** (`Metadata/Items/Weapons/TwoHandWeapons/Bows/Bow1`, class Bow, drop level 1, 2×3 cells). The Royale copy `Bow1Royale` is unrelated | verified | T:baseitemtypes (`Name=Crude`) |
| F3 | Start skill gem `StartSkillGem = 139`: **Burning Arrow** (`SkillGemBurningArrow`, gem colour 2 = green, Dexterity). Start support gem `StartSupportGem = 341`: **Momentum Support** (the project's `gem_requirements.txt` records r341 as `SupportGemOnslaught`, named Momentum Support; unchanged since spec 031) | verified | T:characters r3, T:skillgems (`BaseItemTypesKey=Burning`) |
| F4 | Burning Arrow's effect `BurningArrow`: not a support, `Attribute` DEXTERITY, `CastTime` 1000, animation `Puncture`, active skill `burning_arrow`, stat set `BurningArrow` (grantedeffects `_row` 2057). Its implicit stat is `skill_can_fire_arrows` (it needs a bow) | verified | T:grantedeffects Id==BurningArrow |
| F5 | Level 1 numbers: player level 1, cost multiplier 100, **mana cost 8** (`CostAmounts [8]`), **attack speed −30 %** (`AttackSpeedMultiplier -30`); constant stats `base_chance_to_ignite_%` = **25** and `skill_physical_damage_%_to_convert_to_fire` = **100**. Level 1 per-level statset: `BaseMultiplier` 18000, `DamageEffectiveness` 18000, `AttackCritChance` 0 (the project reads these as "1/100 of a percent above the base" for Heavy Strike: 12430 = 224.3 %, per `gem_levels.txt`; whether 18000 reads the same way for Burning Arrow is **unverified**: this slice only logs the raw numbers, slice 2 decides) | verified numbers; reading **unverified** | T:grantedeffectsperlevel `_row` 18238; T:grantedeffectstatsets `_row` 2065; T:grantedeffectstatsetsperlevel (`StatSet==BurningArrow GemLevel==1`) |
| F6 | Momentum Support level 1: cost multiplier 110 (so 8 × 1.10 = 8.8 mana for the pair, the rounding rule as for Ruthless: see spec 023/031); the table's own stats are +15 % attack speed per stack, 3 stacks max, a stack per 700 ms of channelling. The project's built version uses its own constants (1.5 s, +15 % movement per stack, spec 031) and is **not changed here** | verified numbers; the mismatch with the built version is noted, not fixed | T:grantedeffectsperlevel `GrantedEffect==SupportMomentum Level==1` (`_row` 51170); T:grantedeffectstatsetsperlevel `StatSet==SupportMomentum` |
| F7 | Her place on the tree: the node of class `RANGER` (bottom right of the whole tree). `PassiveTree.getStart` already finds a start node per class; the test is that all seven are distinct and each matches the table's tree position | node **to be read** from `resources/tree/passive_tree.txt`; layout from the wiki | W:Passive_skill_tree |
| F8 | Model: `art/models/characters/hunter/hunter.sm`, texture `art/textures/characters/hunter/ranger_colour_dxt1.dds`, skeleton and animations in `hunter/rig.ast` (and `mastereffects.ast`). The folder is `hunter` but the sheets are named `ranger` (the class name). Whether `rig.ast` holds `idle_unarmed`, `run_unarmed`, `attack1_unarmed`, `flinch_unarmed` and `death` under those names, as the Marauder's and Witch's did, was **not checked** (the file list only names the container); read the names with `ast_tracks.py` | file list verified; animation names **unverified** | `C:\Projects\poe-extract\out\all_files.txt` lines 2904783–2904806, 2168632 |
| F9 | The Hungry Corpse drops the class gem and the Large Chest holds the support gem, for every class | wiki | W:The_Twilight_Strand_(Act_1) |
| F10 | In the game a bow needs both hands; wearing one clears the shield slot. The Crude Bow's own damage and speed come from `weapontypes` for `Bow1` (not looked up here: the spec only asks the implementer to log them) | game rule from the wiki; numbers **unverified** | W:Bow, W:Crude_Bow |
| F11 | In the game the start weapon's sockets are random; two linked green sockets is the project's simplification (as the Witch's two blue) | **unverified** | W:Crude_Bow |

## Worked numbers for the limits in the spec
- Height ratio (AC4): the three classes share the 80 px per metre setting and the table's `CharacterSize`
  field is 2 for the Ranger; the Witch's ratio was accepted within 10 %. The spec allows 0.85–1.15, about 50 %
  more room than the Witch's limit, because the Ranger's mesh height was **not measured**.
- Frame time (AC12): the same 16.7 ms average and 50 ms single-frame limits as spec 083; this scenario adds no
  new drawing (unarmed attacks only).
- Burning Arrow tooltip numbers (AC6) are exact table values: 8, −30, 25, 100.
- Mana with Momentum: 8 × 1.10 = 8.8; the project's rounding rule for the cost applies (Ruthless was
  7 × 1.2 = 8.4 shown as 8).

## What to look for in reference pictures
- **Her body**: lean, a hood and braided hair in the game; ours is the bare mesh with the colour texture,
  so compare height and proportions only.
- **The Burning Arrow tooltip**: gem name, green colour, "Attack, Projectile, Fire" tags (check the exact
  tag list at W:Burning_Arrow), level 1, mana cost 8, "Attack Speed: 70 % ..." line (the table's −30 %),
  "Chance to Ignite 25 %", "100 % of Physical Damage Converted to Fire Damage". Compare the layout with the
  existing Heavy Strike tooltip.
- **Her start on the tree**: bottom right; compare W:Passive_skill_tree.

## Search queries for gameplay screenshots
- `path of exile ranger twilight strand start crude bow burning arrow`
- `path of exile ranger character creation screen`
- `path of exile passive tree ranger start bottom right`
- `poewiki Burning Arrow`, `poewiki Crude Bow`, `poewiki Momentum Support`
- YouTube: "Path of Exile Ranger league start Twilight Strand Burning Arrow" with
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`.
