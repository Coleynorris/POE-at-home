# Reference: the Templar in PoE 1 (start kit, Holy Strike, Hallow Support, Holy Armament, Hallowing Flame)

Status of each fact: **verified** (read from the game's tables on this PC) or **unverified**. Game data wins over the
wiki (`tools/agent-loop/GAME_DATA.md`). Lookups:
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`. `_row` cannot be used
as a filter; use the `Id` columns shown below. The wiki pages "Holy_Strike" and "Hallow_Support" were **not found** on the
cached Fandom copy (`web-cache.py page`), so nothing here is taken from the wiki except where marked.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Templar is `Metadata/Characters/StrInt/StrInt`: life 38, mana 34, Strength 23, Dexterity 14, Intelligence 23, unarmed **2–6**, 833 ms, reach 8, `TraitDescription` "Traits: Strength, Intelligence", `Description` starts "You swore, sinew and soul, to serve God and the Order of the Templar." | verified | T:characters r6 (`lookup.py characters Name==Templar`) |
| F2 | `StartWeapons = [589]`: **Driftwood Sceptre** (`Sceptre1`, 1×3 cells, drop level 1). Weapon stats: physical 8–11, speed 833 ms, critical 7.00 % (`Critical` 700), range 11 | verified | T:baseitemtypes r589; T:weapontypes r201 (`lookup.py weapontypes BaseItemTypesKey=Sceptre1`) |
| F3 | `StartSkillGem = 744`: **Holy Strike** (`SkillGemHolyStrike`, `GemColour` 1 = red, Strength 60 % / Intelligence 40 %). `StartSupportGem = 854`: **Hallow Support** (`SupportGemHallow`, red, Strength 60 % / Intelligence 40 %). Both red, so two red sockets is the project's simplification; the game's start sockets are random (**unverified** for this class) | verified (gems); sockets **unverified** | T:characters r6; T:skillgems r744 and r854 |
| F4 | Holy Strike's effect (T:grantedeffects r11443 `HolyStrike`): attribute Strength, cast time 1000, active skill `holy_strike` (T:activeskills r1606). Types: CreatesMinion, Minion, Attack, MeleeSingleTarget, Melee, Multistrikeable, Lightning, Duration, MinionsAreUndamagable. **Weapon restriction**: One Hand Mace, Two Hand Mace, Staff, Warstaff, Sceptre (no unarmed, no sword). Description "Infuse your weapon with holy energy and swing. Successfully hitting an enemy will summon forth a copy of your Main Hand weapon as a Holy Armament. These Holy Armaments are undamageable minions, and will attack the enemies you target with Holy Strike. Requires a Mace, Sceptre or Staff." Gem tags: strength, grants_active_skill, minion, attack, melee, strike, lightning, duration | verified | `lookup.py activeskills Id==holy_strike`; `lookup.py gemeffects Id==HolyStrike` |
| F4b | Level 1 numbers: player level 1, cost multiplier 100, **mana cost 6** (`CostAmounts [6]`), `AttackSpeedMultiplier` **+15** (Heavy Strike's row r13218 holds −15, the build already applies the sign as stored), `BaseMultiplier` / `DamageEffectiveness` **5530**. Constant stats (T:grantedeffectstatsets r11402): `base_skill_effect_duration` **10000** ms, `skill_physical_damage_%_to_convert_to_lightning` **50**, `base_from_skill_shock_art_variation` 2. Implicit stats: `visual_hit_effect_elemental_is_holy`, `holy_strike_animates_owners_main_hand_weapon`, `console_skill_dont_chase`. Per-level extra stats (r76322 `AdditionalStats` / `AdditionalStatsValues`): `minion_melee_range_+` **12**, `base_holy_strike_maximum_number_of_animated_weapons` **2**, `active_skill_minion_damage_+%_final` **−60**. The project reads `BaseMultiplier` as 100 % + N/100 % (Heavy Strike 12430 → 224.3 %; Viper Strike 5530 → 155.3 %), so **155.3 %** here; whether that reading is the game's is **unverified** | numbers verified; reading **unverified** | T:grantedeffectsperlevel r76988 (`GrantedEffect==HolyStrike Level==1`); T:grantedeffectstatsetsperlevel r76322 (`StatSet==HolyStrike`); T:grantedeffectstatsets r11402 |
| F5 | Hallow Support (T:grantedeffects r13080 `SupportHallow`): support, attribute Strength, letter ★, allowed type **Melee**, excluded SummonsTotem, RemoteMined, OtherThingUsesSkill, Trapped; text "Supports melee attacks you use yourself. Does not modify skills used by minions." (`IgnoreMinionTypes` true). Level 1: cost multiplier **110** (T:grantedeffectsperlevel r80961, no attack speed change), implicit stat `support_hallow_inflict_hallowing_flame_on_melee_hit`, constant `hallowing_flame_duration_ms` **6000** (T:grantedeffectstatsets r13016), per-level `hallowing_flame_magnitude_+%` **0** at level 1 (r80257, so the flame's own size is a base value kept elsewhere and **not found in the dumped tables**) | verified; the size **unverified** | T:grantedeffects r13080; T:grantedeffectstatsets r13016; T:grantedeffectstatsetsperlevel r80257 |
| F5b | **Hallowing Flame** is a debuff (T:buffdefinitions r2705 `hallowing_flame_debuff`, name "Hallowing Flame", shows a count): "The next attack hit against you will gain a portion of physical damage as extra fire." Its stat is `self_attack_physical_damage_%_to_add_as_fire`; it is cancelled on death. **How big the portion is** is not in the dumped tables (a search of every dumped table for the stat name found it only in the stats and buff tables): the spec uses **30 %** and says so; **unverified**, check against a video of the Templar's Hallow Support tooltip | wording verified; size **unverified** | T:buffdefinitions r2705; `grep` of `C:\Projects\poe-extract\out\tables\data` |
| F6 | How the flame looks in the game: the buff has its own visual (`BuffVisuals` `hallowing_flame_debuff_visual`); expect an orange-gold flame on the monster. The project may use a tint or small icon | buff visual id verified; look **unverified** | T:buffdefinitions r2705 |
| F7 | The Holy Armament in the game is a summoned minion with a copy of the weapon's model, holy-lit; it is undamageable (`MinionsAreUndamagable` type). The project draws the sceptre's ground picture with a glow instead | game behaviour from the description; art **unverified** | T:activeskills r1606 |
| F8 | One attack sheet (`attack1_unarmed`) is used for the swing: the game plays a weapon swing, ours a bare-handed one | project simplification | spec 101 Allowed differences |
| F9 | Her place on the tree: the node of class `TEMPLAR`, node **61525**, at (−2837, −1629) in `resources/tree/passive_tree.txt` (line with `START` and `TEMPLAR`), near the right and lower middle of the whole tree (between the Marauder and the Shadow; compare W:Passive_skill_tree). `PassiveTree.getStart` already looks one up per class; `PassiveTreeScreen` maps her to `strint` | verified (file); position on the picture **unverified** | `resources/tree/passive_tree.txt` |
| F10 | The Hungry Corpse drops the class gem and the Large Chest holds the support for every class | wiki | W:The_Twilight_Strand_(Act_1) |
| F11 | In the build, a minion-like timed actor already exists only as `Totem` (Decoy Totem, spec 055) and `DecoyTotemArt`; there is no minion code. The armament is the first actor that attacks monsters | build | `src/Exile/Totem.java` |

## Worked numbers for the limits in the spec
- **Attack time** (AC7): 833 / (1 + 15/100) = 724.3 ms; limit "within 20 ms of 724" is about 3 % room for tick rounding.
  If the build's code reads the +15 as an *increase to attack speed*, this is the figure; a reading as 833 × 1.15 = 958 ms
  would be wrong by the table's sign convention (Heavy Strike −15 is 833 / 0.85 = 980 ms).
- **One hit's damage** (AC8): sceptre 8–11 × 1.553 = 12.42 to 17.08 before conversion; 50 % physical (6.21–8.54), 50 %
  lightning (6.21–8.54). The Drowned's armour at level 1 is 16 (R1 table, scaled by its `monstertypes` Armour percentage),
  so the log, not a fixed number, is the check. The Marauder's Driftwood Club 6–8 × 1.553 = 9.32 to 12.42.
- **Armament's hit** (AC9): −60 % final means × 0.40: 12.42 × 0.4 = 4.97 to 17.08 × 0.4 = 6.83 before conversion.
- **Armament's lifetime and cadence** (AC9): 10 s from `base_skill_effect_duration` 10000; attack interval 724 ms (the
  player's, **unverified**); at most 10 / 0.724 = 13.8 swings each. Limit ±0.2 s on the lifetime (12 updates at 60 per second)
  and ±40 ms on the interval (about 5 %).
- **Armament count** (AC15): 2 by the table; a limit of 4 gives 100 % room for a summon and a removal falling in one update.
- **Flame** (AC10): 6000 ms from the table; checks at 5.8 s and 6.3 s leave 0.2 s and 0.3 s of room. The extra fire is
  30 % × the physical part after armour (the spec's figure, **unverified**).
- **Height ratio** (AC4): same 80 px per metre as the other classes; `CharacterSize` is 2 for her (as for the Ranger,
  Duelist and Shadow). The mesh height was **not measured**: allowed 0.85–1.15.
- **Frame time** (AC15): same 16.7 ms average and 50 ms single-frame limits as specs 083, 099–102. Holy Strike adds one
  hit per use and two small actors; the flame is a tint, no particles. The Decoy Totem scenario (spec 055) is the cost
  model for one extra actor.

## What to look for in reference pictures
- **Her body**: a heavily armoured priestly figure in the game; ours is the bare mesh, so compare height and proportions
  only.
- **The Holy Strike tooltip**: red gem, tags "Attack, Melee, Strike, Lightning, Duration, Minion", level 1, mana cost 6,
  "Base duration 10.00 seconds", "50 % of Physical Damage Converted to Lightning Damage", "Maximum 2 Holy Armaments".
  Compare the layout with the Heavy Strike tooltip.
- **A Holy Armament**: a floating, glowing copy of the weapon that swings at the target. Compare only the idea.
- **Hallowing Flame on a monster**: a flame icon on the monster's life bar / body; the next hit shows extra fire damage.
- **Her start on the tree**: lower right of the tree; compare W:Passive_skill_tree.

## Search queries for gameplay screenshots
- `path of exile templar twilight strand start driftwood sceptre holy strike`
- `path of exile templar character creation screen`
- `path of exile holy strike holy armament sceptre`
- `path of exile hallow support hallowing flame`
- `path of exile passive tree templar start`
- `poewiki Holy Strike`, `poewiki Hallow Support`, `poewiki Hallowing Flame`, `poewiki Driftwood Sceptre`
- YouTube: "Path of Exile Templar start Twilight Strand Holy Strike" with
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`.
