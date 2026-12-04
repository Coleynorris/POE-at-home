# Reference: the Shadow in PoE 1 (start kit, Viper Strike, Chance to Poison, poison)

Status of each fact: **verified** (read from the game's tables on this PC) or **unverified**. Game data wins over the
wiki (`tools/agent-loop/GAME_DATA.md`). Lookups:
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`. `_row` cannot be used
as a filter; use the `Id` columns shown below.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Shadow is `Metadata/Characters/DexInt/DexInt`: life 38, mana 34, Strength 14, Dexterity 23, Intelligence 23, unarmed **2–5**, 833 ms, reach 8, `TraitDescription` "Traits: Dexterity, Intelligence", `Description` starts "You were born with quickness of body and sharpness of mind." | verified | T:characters r5 (`lookup.py characters Name==Shadow`) |
| F2 | `StartWeapons = [418]`: **Glass Shank** (`Dagger1`, 1×3 cells, drop level 1). Weapon stats: physical 6–10, speed 667 ms, critical 8.00 % (`Critical` 800), range 10 | verified | T:baseitemtypes r418; T:weapontypes r30 (`lookup.py weapontypes BaseItemTypesKey=Dagger1`, first row) |
| F3 | `StartSkillGem = 80`: **Viper Strike** (`SkillGemViperStrike`, `GemColour` 2 = green, Dexterity 100 %). `StartSupportGem = 330`: **Chance to Poison Support** (`SupportChanceToPoison`, letter O, attribute Dexterity: green). Both green, so two green sockets is the project's simplification; the game's start sockets are random (**unverified** for this class) | verified (gems); sockets **unverified** | T:characters r5; T:skillgems r80; T:grantedeffects r6974 |
| F4 | Viper Strike's effect (T:grantedeffects r1096 `ViperStrike`): attribute Dexterity, cast time 1000, active skill `viper_strike` (T:activeskills r149). Types: Attack, Duration, Multistrikeable, Melee, MeleeSingleTarget, Chaos. **Weapon restriction**: Claw, Dagger, One Hand Sword, Thrusting One Hand Sword, Two Hand Sword, Rune Dagger (no unarmed). Description "Hits enemies, converting some of your physical damage to chaos damage and inflicting poison which will be affected by modifiers to skill duration. If dual wielding, will strike with both weapons. Requires a claw, dagger or sword." | verified | `lookup.py activeskills Id==viper_strike` |
| F4b | Level 1 numbers: player level 1, cost multiplier 100, **mana cost 6**, attack speed multiplier 0 (no change). Per-level statset: `BaseMultiplier` **5530**, `DamageEffectiveness` 5530, critical 0. Constant stats (T:grantedeffectstatsets r1103): `skill_physical_damage_%_to_convert_to_chaos` **60**, `base_chance_to_poison_on_hit_%` **60**, `base_skill_effect_duration` **4000** ms, `viper_strike_dual_wield_damage_+%_final` −20, `viper_strike_dual_wield_attack_speed_+%_final` −30 (the last two only when dual wielding: out of scope). Implicit stats: `poison_duration_is_skill_duration`, `skill_double_hits_when_dual_wielding`, `visual_hit_effect_chaos_is_green`. The project reads `BaseMultiplier` as 100 % + N/100 % (Heavy Strike 12430 → 224.3 %; Double Strike 4380 → 143.8 %), so **155.3 %** here; whether that reading is the game's is **unverified** (check W:Viper_Strike) | numbers verified; reading **unverified** | T:grantedeffectsperlevel r10095 (`GrantedEffect==ViperStrike Level==1`); T:grantedeffectstatsetsperlevel r9972 (`StatSet==ViperStrike`); T:grantedeffectstatsets r1103 |
| F5 | Poison (rules not in the tables; the stats only say "poison"): a hit with a poison chance that rolls it adds a stack of **20 % of the hit's physical + chaos damage per second** for the skill's duration (base 2 s for a skill with no duration stat); **stacks have no limit and add up**; poison is chaos damage over time, lowered by chaos resistance. A support's chance adds to the skill's own (`base_chance_to_poison_on_hit_%` is a plain additive stat). Chance over 100 % is capped for a single hit. None of this is in the dumped tables (`gameconstants`, `stats` have no rate): **unverified**, take W:Poison and compare with a video | wiki; **unverified** | W:Poison; T:stats `base_chance_to_poison_on_hit_%` r3428 |
| F5b | Chance to Poison Support level 1: cost multiplier **120** (6 × 1.20 = 7.2, shown 7 as for Ruthless, spec 023); constant stat `base_chance_to_poison_on_hit_%` **40**; added chaos damage **1 to 2** (statset `SupportChanceToPoison`, `BaseResolvedValues [1, 2]`, float stats `global_minimum_added_chaos_damage` / `_maximum_` 0.8 and 1.5 before rounding). Allowed types: Damage, Attack | verified | T:grantedeffectsperlevel r48614; T:grantedeffectstatsets r6978; T:grantedeffectstatsetsperlevel r48364; T:grantedeffects r6974 |
| F6 | How poison looks in the game: a green-tinted body, a green poison icon on the monster's life bar, green damage numbers for the ticks. The project may use a tint and green numbers only | wiki / play; **unverified** here | W:Poison |
| F7 | Model: `art/models/characters/trickster/trickster.sm`; textures `art/textures/characters/trickster/trickster_colour_dxt1.dds` (with `_normal_`, `_metal_`, `_sss_`), plus other sets (`nameless_colour.dds`, `tricksterpalid.dds`) that belong to other meshes: do not use. Animation file names and whether `trickster.sm` is the bare body were **not checked**: read them with `ast_tracks.py` and compare with a render | file list verified (`C:\Projects\poe-extract\out\all_files.txt` lines 2168528-2168547, 2904690 on); names **unverified** | all_files.txt |
| F8 | One attack sheet (`attack1_unarmed`) is used for the stab: the game plays a dagger stab, ours a bare-handed swing | project simplification | spec 101 Allowed differences |
| F9 | His place on the tree: the node of class `SHADOW`, at the bottom of the whole tree (between the Ranger and the Witch). `PassiveTree.getStart` already looks one up per class | node **to be read** from `resources/tree/passive_tree.txt` | W:Passive_skill_tree |
| F10 | The Hungry Corpse drops the class gem and the Large Chest holds the support for every class | wiki | W:The_Twilight_Strand_(Act_1) |
| F11 | Bleed in the build: 70 % of the hit's physical damage per second for 5 s, strongest only (`Monster.BLEED_SHARE_PER_SECOND`, spec 031); ignite is fire damage over time, strongest only. Poison is the first stacking one | build | `src/Exile/Monster.java` |

## Worked numbers for the limits in the spec
- **Attack time** (AC7): the dagger's 667 ms, no skill change. Limit "within 20 ms of 667" is 3 % room for tick rounding.
- **One hit's damage** (AC8): dagger 6–10 × 1.553 = 9.32 to 15.53 before conversion; 40 % physical (3.73–6.21), 60 % chaos
  (5.59–9.32). With the support, +1–2 chaos. The Drowned's armour at level 1 is 16 (R1 table, scaled by its `monstertypes`
  Armour percentage), so the log, not a fixed number, is the check.
- **Poison per stack** (AC8): 20 % of the hit dealt per second for 4 s = 80 % of the hit in total. Limit: total life lost
  within 5 % of 80 % (the project's tick rounding and the 60 FPS step: 4 s = 240 updates, no rounding loss expected).
- **Poison share** (AC8): 60 % alone; with 1 000 landed hits the standard error is √(0.6 × 0.4 / 1000) = 1.5 points, so ±5
  is 3.3 standard errors. With the support 60 + 40 = 100 % (exact).
- **Stack count** (AC14): Viper Strike at 667 ms per use gives 4000 / 667 = 6 stacks alive per monster at 100 % chance;
  × 5 monsters = 30 stacks. The limit of 60 is 100 % above that (about 50 % room is the minimum; the extra is for
  support chance rounding and the ground spawns).
- **Height ratio** (AC4): same 80 px per metre as the other classes; `CharacterSize` is 2 for him (as for the Ranger and
  Duelist). The mesh height was **not measured**: allowed 0.85–1.15.
- **Frame time** (AC14): same 16.7 ms average and 50 ms single-frame limits as specs 083, 099, 100 and 101. Viper Strike
  adds one hit per use and a number per second per poisoned monster, no particles.

## What to look for in reference pictures
- **His body**: a lean, hooded figure in the game; ours is the bare mesh, so compare height and proportions only.
- **The Viper Strike tooltip**: green gem, tags "Attack, Melee, Duration, Chaos" (check the exact list on W:Viper_Strike),
  level 1, mana cost 6, "Chance to Poison on Hit 60 %", "Base duration 4.00 seconds", "60 % of Physical Damage Converted
  to Chaos Damage". Compare the layout with the Heavy Strike tooltip.
- **Poison on a monster**: green tint on the body, green numbers, several stacks add up (the number grows with each hit).
- **His start on the tree**: bottom, left of the Ranger; compare W:Passive_skill_tree.

## Search queries for gameplay screenshots
- `path of exile shadow twilight strand start glass shank viper strike`
- `path of exile shadow character creation screen`
- `path of exile poison stacks green monster viper strike`
- `path of exile passive tree shadow start bottom`
- `poewiki Viper Strike`, `poewiki Poison`, `poewiki Glass Shank`, `poewiki Chance to Poison Support`
- YouTube: "Path of Exile Shadow league start Twilight Strand Viper Strike" with
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`.
