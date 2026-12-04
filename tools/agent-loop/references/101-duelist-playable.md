# Reference: the Duelist in PoE 1 (start kit, Double Strike, place on the tree)

Status of each fact: **verified** (read from the game's tables on this PC) or **unverified**. Game data wins over
the wiki (`tools/agent-loop/GAME_DATA.md`). Lookups:
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`. `_row` cannot be
used as a filter; use the `Id` columns shown below.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Duelist is `Metadata/Characters/StrDex/StrDex`: life 38, mana 34, Strength 23, Dexterity 23, Intelligence 14, unarmed **2–6**, 833 ms, reach 8, `TraitDescription` "Traits: Strength, Dexterity", `Description` starts "You were born to be swift and strong." (the Ranger's unarmed was 2–5: check `character_classes.txt` holds 2–6 for her) | verified | T:characters r4 (`lookup.py characters Name==Duelist`) |
| F2 | `StartWeapons = [507]`: **Rusted Sword** (`OneHandSword1`, class One Hand Sword, drop level 1, 1×3 cells). Weapon stats: physical 4–9, speed 645 ms, critical 5.00 % (`Critical` 500), range 11 | verified | T:baseitemtypes r507; T:weapontypes r119 (`lookup.py weapontypes BaseItemTypesKey=OneHandSword1`, first row) |
| F3 | `StartSkillGem = 18`: **Double Strike** (`SkillGemDoubleStrike`, `GemColour` 2 = green, Dexterity 100 %). `StartSupportGem = 329`: **Chance to Bleed Support** (already in `GemType.CHANCE_TO_BLEED`, `gem_requirements.txt` r329) | verified | T:characters r4; T:skillgems r18 |
| F4 | Double Strike's effect `DoubleStrike` (T:grantedeffects r280): attribute Dexterity, cast time 1000, active skill `double_strike`. Types: Attack, MeleeSingleTarget, Multistrikeable, Melee, Physical. Description "Performs two fast strikes with a melee weapon." **Weapon restriction** (T:activeskills r29): Claw, Dagger, One Hand Sword, Thrusting One Hand Sword, One Hand Axe, One Hand Mace, Sceptre, Staff, Two Hand Sword, Two Hand Axe, Two Hand Mace, Warstaff, Rune Dagger: there is no unarmed entry, so an unarmed character cannot use it | verified | T:activeskills `Id==double_strike` |
| F5 | Level 1 numbers: player level 1, cost multiplier 100, **mana cost 7**, **attack speed −20 %**. Constant stats: `base_skill_number_of_additional_hits` = **1** (the second strike) and `bleed_on_hit_with_attacks_%` = **25**. Per-level statset: `BaseMultiplier` 4380, `DamageEffectiveness` 4380, critical 0. The project reads `BaseMultiplier` as 100 % + N/100 % (Heavy Strike 12430 → 224.3 %, `gem_levels.txt`), which gives **143.8 %** per strike here; whether that reading is the game's is **unverified** (the wiki lists Double Strike's level 1 damage; look it up on W:Double_Strike and note any difference) | numbers verified; reading **unverified** | T:grantedeffectsperlevel r3103 (`GrantedEffect==DoubleStrike Level==1`); T:grantedeffectstatsets r280; T:grantedeffectstatsetsperlevel r3081 |
| F6 | Chance to Bleed Support level 1: cost multiplier **120** (so 7 × 1.20 = 8.4, shown 8 as for Ruthless, spec 023); constant stat `bleed_on_hit_with_attacks_%` 25; level 1 `support_chance_to_bleed_bleeding_damage_+%_final` 10 (the build's spec 031 handles it; not changed here). Support chance and the skill's own chance add (game rule, **unverified** for this pair) | numbers verified; additive rule **unverified** | T:grantedeffectsperlevel r48564; T:grantedeffectstatsets r6976; T:grantedeffectstatsetsperlevel r48314 |
| F7 | Model: `art/models/characters/swordsman/swordsman.sm`, texture `art/textures/characters/swordsman/colour.dds` (also `colour_master.dds`, `rigwald.dds`, `swordsmanenlightened_colour.dds`: those belong to other meshes), skeleton and animations `swordsman/rig.ast` (and `mastereffects.ast`). Also in the folder: `rigwald.sm`, `masterstrdex.sm` (other characters: do not use). The class's sheet name is `duelist`, the folder `swordsman`. Whether `rig.ast` holds `idle_unarmed`, `run_unarmed`, `attack1_unarmed`, `flinch_unarmed`, `death` under those names was **not checked**; read them with `ast_tracks.py`. Which of the colour textures matches `swordsman.sm` is **unverified**: try `colour.dds` first, compare with a picture | file list verified; names and texture **unverified** | `C:\Projects\poe-extract\out\all_files.txt` lines 2168568-2168586, 2904752-2904778 |
| F8 | Her place on the tree: the node of class `DUELIST`, at the bottom of the whole tree (Marauder bottom left, Ranger bottom right). `PassiveTree.getStart` already looks one up per class | node **to be read** from `resources/tree/passive_tree.txt` | W:Passive_skill_tree |
| F9 | The Hungry Corpse drops the class gem and the Large Chest holds the support for every class | wiki | W:The_Twilight_Strand_(Act_1) |
| F10 | Real start sockets are random; one green and one red, linked, is the project's simplification | **unverified** | W:Rusted_Sword |
| F11 | Bleed: 70 % of the hit's physical damage per second for 5 s, strongest only (already in the build, `Monster.BLEED_SHARE_PER_SECOND` 0.70, spec 031) | wiki; build constant | W:Bleeding |

## Worked numbers for the limits in the spec
- **Attack time** (AC7): 645 ms / (1 − 0.20) = 806 ms for the pair of strikes (the game plays the two strikes inside
  one attack time; **unverified** whether the displayed attack time counts both). Limit "within 20 ms of 806" is about
  2.5 % room for tick rounding.
- **Strike gap** (AC7): 150 ms is the project's choice (the tables hold no gap); the limit 150 ± 33 ms is two updates
  at 60 Hz. **Unverified** against the game.
- **One strike's damage** (AC8): sword 4–9 × 1.438 = 5.75 to 12.94 before armour; the Drowned's armour at level 1
  is 16 (R1 table, scaled by its `monstertypes` Armour percentage), so the log, not a fixed number, is the check.
- **Bleed share** (AC8): 25 % alone, 50 % with the support when additive. With 1 000 landed hits the standard error
  at 25 % is √(0.25 × 0.75 / 1000) = 1.4 points, so ±5 points is 3.5 standard errors; at 50 % it is 1.6 points, ±5
  is 3.1 standard errors.
- **Height ratio** (AC4): the same 80 px per metre setting as the other classes; `CharacterSize` is 2 for her, as for
  the Ranger. The mesh height was **not measured**: allowed 0.85–1.15.
- **Frame time** (AC13): same 16.7 ms average and 50 ms single-frame limits as specs 083, 099 and 100. Double Strike
  adds one extra hit per use and a bleed number per second, no particles.

## What to look for in reference pictures
- **Her body**: a broad-shouldered fighter, short hair, in the game with a leather vest; ours is the bare mesh, so
  compare height and proportions only.
- **The Double Strike tooltip**: green gem, tags "Attack, Melee, Physical, Duration" (check the exact list on
  W:Double_Strike), level 1, mana cost 7, "Attack Speed: 80 %" style line (the table's −20 %), "25 % chance to cause
  Bleeding on Hit". Compare the layout with the Heavy Strike tooltip.
- **The two strikes**: in the game the second slash follows right after the first, the second one from the other side;
  our single sheet shows one swing, acceptable (see Allowed differences).
- **Her start on the tree**: bottom, between the Marauder and the Ranger; compare W:Passive_skill_tree.

## Search queries for gameplay screenshots
- `path of exile duelist twilight strand start rusted sword double strike`
- `path of exile duelist character creation screen`
- `path of exile passive tree duelist start bottom`
- `poewiki Double Strike`, `poewiki Rusted Sword`, `poewiki Chance to Bleed Support`
- YouTube: "Path of Exile Duelist league start Twilight Strand Double Strike" with
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`.
