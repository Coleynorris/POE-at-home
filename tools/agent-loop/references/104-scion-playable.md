# Reference: the Scion in PoE 1 (start kit, Spectral Throw, Prismatic Burst Support)

Status of each fact: **verified** (read from the game's tables on this PC) or **unverified**. Game data wins over the
wiki (`tools/agent-loop/GAME_DATA.md`). Lookups:
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`. `_row` cannot be used
as a filter; use the `Id` columns shown below. The wiki pages "Spectral_Throw" and "Prismatic_Burst_Support" were **not
read** for this reference, so nothing here is taken from the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Scion is `Metadata/Characters/StrDexInt/StrDexInt`: life 38, mana 34, Strength 20, Dexterity 20, Intelligence 20, unarmed **2–6**, 833 ms, reach 8, `CharacterSize` 2, `TraitDescription` "Traits: Strength, Dexterity, Intelligence", `Description` starts "A Scion is perfection in mind, body, and grace." | verified | T:characters r2 (`lookup.py characters Name==Scion`) |
| F2 | `StartWeapons = [507]`: **Rusted Sword** (`OneHandSword1`, 1×3 cells). Weapon stats: physical **4–9**, speed **645 ms**, critical 5.00 % (`Critical` 500), range 11 | verified | T:baseitemtypes r507; T:weapontypes r119 (`lookup.py weapontypes BaseItemTypesKey=OneHandSword1`, first row) |
| F3 | `StartSkillGem = 209`: **Spectral Throw** (`SkillGemThrownWeapon`, `GemColour` 2 = green, Strength 40 % / Dexterity 60 %, variants `SpectralThrow`, `SpectralThrowAltX`, `SpectralThrowAltY`). `StartSupportGem = 735`: **Prismatic Burst Support** (`SupportGemPrismaticBurst`, `GemColour` 3 = blue, Dexterity 40 % / Intelligence 60 %). So the sockets are one green and one blue; the game's start sockets are random (**unverified** for this class) | verified (gems); sockets **unverified** | T:characters r2; T:skillgems r209 and r735 |
| F4 | Spectral Throw (T:grantedeffects r2881 `SpectralThrow`, attribute Dexterity, cast time 1000; active skill `spectral_throw` T:activeskills r367): "Throws a spectral copy of your melee weapon. It flies out and then returns to you, in a spinning attack that damages enemies in its path." Types: Attack, RangedAttack, Projectile, ProjectilesFromUser; action `ThrownWeaponProjectile`. **Weapon restriction**: Claw, Dagger, One Hand Sword, Thrusting One Hand Sword, One Hand Axe, One Hand Mace, Sceptre, Staff, Two Hand Sword, Two Hand Axe, Two Hand Mace, Warstaff, Rune Dagger (no bow, wand, unarmed). Implicit stat `base_is_projectile` | verified | `lookup.py activeskills Id==spectral_throw`; `lookup.py grantedeffects Id==SpectralThrow` |
| F5 | Level 1 numbers: player level 1, cost multiplier 100, **mana cost 5** (`CostAmounts [5]`), `AttackSpeedMultiplier` **+20** (read with the table's sign, as Holy Strike's +15 in spec 103), `BaseMultiplier` / `DamageEffectiveness` **0** at level 1 (260 at level 2). Constant stat (T:grantedeffectstatsets r2889): `spectral_throw_forget_hit_list_time_override` **225** (ms; the thrown weapon forgets the monsters it hit after that time, so the return pass can hit them again). The **flight distance, speed and exact return rule are not in the dumped tables**: the spec uses 500 px out, 18 px per update (the Burning Arrow figure of spec 100), back at the same speed. The `projectiles` table rows named `SpectralThrow*` (r99–103) are micro-transaction and Fairgraves variants with `ProjectileSpeed` 1000 and `CollisionRadius` 2, not the plain gem's; use them only as a hint. The project reads `BaseMultiplier` as 100 % + N/100 % (spec 028), so **0 → 100 %** | numbers verified; range, speed, return rule and reading **unverified** | T:grantedeffectsperlevel r27124 (`GrantedEffect==SpectralThrow Level==1`); T:grantedeffectstatsetsperlevel r26961 (`StatSet==SpectralThrow`); T:grantedeffectstatsets r2889; T:projectiles r99–103 |
| F6 | Prismatic Burst Support (T:grantedeffects r12766 `SupportPrismaticBurst`): support, attribute Intelligence, letter **J**, allowed type **Attack**, excluded Triggered, RemoteMined, Trapped, DisallowTriggerSupports; text "Supports attacks, causing them to trigger the Prismatic Burst spell. Cannot support triggered attacks or attacks used by things other than you. Cannot modify the skills of minions." Level 1: cost multiplier **130** (T:grantedeffectsperlevel r76148), constant stat `trigger_prismatic_burst_on_hit_%_chance` **100** (T:grantedeffectstatsets r12707), no per-level stats at level 1 (r75442) | verified | `lookup.py grantedeffects Id==SupportPrismaticBurst` |
| F6b | The spell it triggers, **Prismatic Burst** (T:grantedeffects r12767 `PrismaticBurst`, active skill r1827): "Chooses an element at random and deals damage of that type in an area. Having higher strength makes it more likely to choose fire, higher dexterity makes it more likely to choose cold, and higher intelligence makes it more likely to choose lightning." Types: Spell, Area, AreaSpell, Damage, Fire, Cold, Lightning, RandomElement, Triggerable, Triggered, InbuiltTrigger, Cooldown. Implicit stats `triggered_prismatic_burst`, `is_area_damage`, `prismatic_burst_unchosen_type_damage_-100%_final`. Level 1 (T:grantedeffectsperlevel r76188): **cooldown 800 ms**, 1 stored use, cost multiplier 100, no mana cost listed. Level 1 damage (T:grantedeffectstatsetsperlevel r75482 `BaseResolvedValues`): cold **3–5**, fire **3–5**, lightning **1–7**; `SpellCritChance` 500 (5.00 %); per-level extras `active_skill_base_radius_+` 0 and `base_cooldown_speed_+%` 0. The **base radius, where the burst appears and the exact weights of the element choice are not in the dumped tables** (a total weighting proportional to Strength / Dexterity / Intelligence is the simplest reading of the description) | numbers verified; radius, place and weighting **unverified** | `lookup.py activeskills Id==prismatic_burst`; T:grantedeffectsperlevel r76188; T:grantedeffectstatsetsperlevel r75482 |
| F7 | Game art for the throw: the gem's own effect file was **not located** (the `projectiles` rows for Spectral Throw are skins; `miscanimated` holds `PrismaticRain*` rows, which belong to Prismatic Rain, not to this support). The spec lets the implementer search `projectiles`, `miscanimated`, `grantedeffects` `Animation` for the plain gem and the burst; where nothing is found it draws the weapon's item picture, spinning, and a coloured flash, and says so. Do not use `PrismaticRain*` | not found | `lookup.py projectiles Id=Spectral`; `lookup.py miscanimated Id=Prismatic` |
| F8 | Animations of the class folder `art/models/characters/adventurer/` were **not listed** for this reference: list them with `ast_tracks.py` (spec 099 / 100 did the same for the hunter). The expected throw name contains `throw`; the game plays a weapon-throw animation for the skill. If none exists the plain `attack1_unarmed` is used and logged | **unverified** | `ast_tracks.py` |
| F9 | Her place on the tree: the node of class `SCION`, node **58833**, at (3.4, 6.8) in `resources/tree/passive_tree.txt` (the line with `START` and `SCION`; the group id 480 is not a position). That is the very centre of the whole tree, so the tree opens on the middle. `PassiveTree.getStart` already looks one up per class; `PassiveTreeScreen` maps her to `strdexint`; her start node image is `SkillTreeBackground` `Art/2DArt/UIImages/InGame/Classes/StrDexInt/PassiveSkillScreenStartNodeBackground` | verified (file) | `resources/tree/passive_tree.txt`; T:characters r2 |
| F10 | The Hungry Corpse drops the class gem and the Large Chest holds the support for every class. Scion unlocked from the start is a project decision (no Act 3 rescue) | wiki; decision | W:The_Twilight_Strand_(Act_1); TODO G13 |
| F11 | The thrown weapon is the second projectile type of the build after the Fireball and Burning Arrow (spec 100); the returning flight and the 225 ms hit-memory are new. The hit-memory per monster is a small map of monster to time | build | `src/Exile/SkillEffects.java` |

## Worked numbers for the limits in the spec
- **Attack time** (AC7): 645 / (1 + 20/100) = 537.5 ms. The limit "within 40 ms of 537.5" is about 7 % room for tick rounding
  (the update length is 16.7 ms: two ticks of error at most).
- **One hit's damage** (AC8): sword 4–9 × 1.00 = 4–9 before armour. The Drowned's armour at level 1 is 16 (R1 table,
  scaled by its `monstertypes` Armour percentage), so the log, not a fixed number, is the check.
- **Flight** (AC7, AC14): 500 px at 18 px per update = 27.8 updates out and the same back = about 56 updates = 0.93 s at 60
  updates per second. With one use every 537.5 ms at most two throws are in the air at once (0.93 / 0.5375 = 1.7). The
  limit of 4 gives 100 % room.
- **Hit memory** (AC8): 225 ms = 13.5 updates; the gap between two hits on one monster is measured in the log and must be
  ≥ 225 ms. A monster 200 px out is passed on the way out at update 11 and on the way back at update 45, a gap of 34 updates
  = 567 ms, far above 225 ms.
- **Element share** (AC9): with equal weights each element has p = 1/3; for n = 600, σ = √(p(1−p)/n) = 0.0192, three σ =
  0.058, so the limit 0.26–0.40 (±0.07) leaves about 20 % room beyond three σ. At 40 / 10 / 10 proportional weights give fire
  0.667; the limit "above 0.55" is the direction, kept loose because the weighting is unverified.
- **Burst damage** (AC9): cold 3–5, fire 3–5, lightning 1–7 per level 1, lowered by the resistance row (T:monsterresistances;
  the Drowned's rows are logged and are 0 if the monster type has none); after resistance the damage is never above 7 and
  never below 0.
- **Cooldown** (AC9): 800 ms = 48 updates; the test hits at 300 ms (no burst) and 900 ms (a burst), each with 100 ms of room
  from the 800 ms edge.
- **Burst flashes** (AC14): one burst per 800 ms at most, a flash of under 1 s, so at most 2 at once; the limit of 10 is
  five times that.
- **Height ratio** (AC4): same 80 px per metre as the other classes; `CharacterSize` is 2 for her (as for the Ranger,
  Duelist, Shadow and Templar). The mesh height was **not measured**: allowed 0.85–1.15.
- **Frame time** (AC14): same 16.7 ms average and 50 ms single-frame limits as specs 083, 099–103. Spectral Throw adds one
  or two small projectiles; the burst a flash; no particles are required.

## What to look for in reference pictures
- **Her body**: a light-armoured, ornate figure in the game; ours is the bare mesh, so compare height and proportions only.
- **The Spectral Throw tooltip**: green gem, tags "Attack, Projectile, ..." (the table lists Attack, RangedAttack, Projectile),
  level 1, mana cost 5, "Throws a spectral copy of your melee weapon...". Compare the layout with the Heavy Strike tooltip.
- **A thrown weapon in flight**: a ghostly, spinning copy of the weapon that flies out, turns and comes back along its path.
- **Prismatic Burst on a monster**: a short burst of fire (red), cold (blue) or lightning (yellow) at the monster; the
  Prismatic Burst Support tooltip lists "Supported Skills ... Trigger Prismatic Burst".
- **Her start on the tree**: the very middle of the tree; compare W:Passive_skill_tree.

## Search queries for gameplay screenshots
- `path of exile scion twilight strand start rusted sword spectral throw`
- `path of exile scion character creation screen`
- `path of exile spectral throw gem level 1 tooltip`
- `path of exile prismatic burst support`
- `path of exile passive tree scion start`
- `poewiki Spectral Throw`, `poewiki Prismatic Burst Support`, `poewiki Scion`, `poewiki Rusted Sword`
- YouTube: "Path of Exile Scion start Twilight Strand Spectral Throw" with
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`.
