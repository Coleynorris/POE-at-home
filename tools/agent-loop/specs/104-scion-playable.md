---
id: 104-scion-playable
title: Make the Scion playable with her own sprites, Rusted Sword, Spectral Throw and Prismatic Burst Support
todo_item: G13 [ART] The Scion playable (user, 2026-12-03)
completes_item: yes
reference: 104-scion-playable.md
scenarios: g13_scion_creation, g13_scion_strand, g13_scion_tree, g13_spectral_throw, g13_scion_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Do for the Scion what specs 083 (Witch), 099 / 100 (Ranger), 101 (Duelist), 102 (Shadow) and 103 (Templar) did: she can be
picked on the creation screen (the last greyed class), wakes on The Twilight Strand with her own body and a **Rusted
Sword** on the ground, takes **Spectral Throw** from the Hungry Corpse and **Prismatic Burst Support** from the Large
Chest, and **both gems work**. Spectral Throw throws a spectral copy of the weapon that flies out and returns, hitting
enemies in its path. Prismatic Burst Support makes the supported attack hits trigger a small random-element area spell.
Class code is class-driven already; she needs her sheets, her table rows, the two gems and the burst. One spec. This is
the last of the seven classes (the Scion is unlocked from the start, no Act 3 rescue).

# Scope
1. **[ART] Scion sprite sheets.** Render idle, run, attack1, flinch and death from
   `art/models/characters/adventurer/` (`adventurer.sm`, its own colour texture in `art/textures/characters/adventurer/`;
   skeleton and animations from the folder's `.ast`, read with `ast_tracks.py`) with the Witch's pipeline and settings
   (spec 083 Scope 2; 8 directions, 80 px per metre, 1 frame out of 3, camera 45°). Output in `resources/poe/adventurer/`
   named `adventurer_idle_unarmed`, `adventurer_run_unarmed`, `adventurer_attack1_unarmed`, `adventurer_flinch_unarmed`,
   `adventurer_death` (.png and .properties), the model folder `adventurer` being what `CharacterClass.SCION` already
   holds. Bare body mesh and own texture only, one of each variant of a part; no class `if`. Log the animation names used
   and any fallback.
   **One extra sheet for the throw**: `adventurer_attack_throw` (same format). List the folder's animation names
   (reference F8); pick a throw / one-hand throwing animation (expected name contains `throw`); if there is none, use
   `attack1_unarmed` and log "fallback". Log the names considered. Spectral Throw plays it, the bare attack plays
   `attack1`.
2. **Selectable.** With the five sheets present `CharacterCreationScreen` lets the player pick her (rule of spec 083, no
   new rule); all seven classes are now selectable.
3. **Start kit.** The **Rusted Sword** (`ItemBase` already holds it for the Duelist, T:baseitemtypes r507
   `OneHandSword1`, one-hand sword 1×3; T:weapontypes r119: physical **4–9**, **645 ms**, critical 5.00 %, range 11) lies
   on the ground by the start with **two linked sockets: one green (Spectral Throw, Dexterity) and one blue (Prismatic
   Burst Support, Intelligence)** (T:skillgems r209 `GemColour` 2, r735 `GemColour` 3; the game's start sockets are random,
   say so; reference F3). `class_start_items.txt` already has `class Scion 507 209 735` and the `weapon 507` line; add the
   two `gem` lines (`gem 209 SPECTRAL_THROW`, `gem 735 PRISMATIC_BURST`). Flasks and scrolls as for every class. Her unarmed
   attack is the table's: **2–6**, 833 ms (T:characters r2; check what `character_classes.txt` and `CharacterClass`
   hold). The Duelist's Rusted Sword values stay as they are.
4. **Spectral Throw (`GemType.SPECTRAL_THROW`).** Green, Strength 40 % / Dexterity 60 % (T:skillgems r209), tags attack /
   ranged (the `ActiveSkillTypes` Attack, RangedAttack, Projectile, ProjectilesFromUser are logged) and projectile,
   requirement `r209 SkillGemThrownWeapon`, effect `SpectralThrow` (T:gemeffects, T:grantedeffects r2881, active skill
   `spectral_throw` T:activeskills r367). It needs a melee weapon of the classes of r367
   `WeaponRestriction_ItemClassesKeys` (claws, daggers, swords, axes, maces, sceptres, staves; **not** bows or wands, no
   shield, no unarmed): with no weapon or with a bow, nothing is spent and the line "Requires a ..." comes from the list
   through `unmetWeaponLine` (the Duelist's rule; no Scion string). Levels in `gem_levels.txt` (T:grantedeffectsperlevel
   `GrantedEffect==SpectralThrow` level 1 `_row` 27124: player level 1, mana cost **5**, cost multiplier 100,
   `AttackSpeedMultiplier` **+20**; T:grantedeffectstatsetsperlevel `StatSet==SpectralThrow` level 1 `_row` 26961:
   `BaseMultiplier` 0). Using it: she turns toward the cursor, plays the throw sheet, attack time = the weapon's speed made
   20 % faster (the sign is the table's, as for Holy Strike's +15): 645 / 1.20 = **537.5 ms** with the Rusted Sword (the
   build's tick rounding applies; the limit is in AC7). **One** projectile per use. Damage per hit = the weapon's physical
   damage (Rusted Sword 4–9) × the factor the build reads for `BaseMultiplier` (spec 028's reading: 100 % + N/100 %, so
   **0 → 100 %**; **unverified**), through the damage path as an attack (accuracy against evasion, armour, a miss shows no
   number and the thrown weapon flies on). The projectile: a spectral copy of the weapon drawn spinning (its ground-item
   picture; log which; a game-art effect where found, reference F7), flies **out 500 px** toward the cursor (or to the
   cursor if nearer) at 18 px per update, then **returns to the player** at the same speed and vanishes when it reaches
   her; it flies over water, stops outward at cliffs and walls (and then returns, the collision rules of spec 017), and
   hits **every** monster it touches (**pierces**; no hit limit). A monster it has hit is **forgotten after 225 ms**
   (`spectral_throw_forget_hit_list_time_override` = 225, T:grantedeffectstatsets r2889), so a monster in the path can be
   hit on the way out and again on the way back; never twice inside 225 ms. Range, speed and the return rule are
   **unverified** (the tables hold none; reference F5): log them. Tooltip at level 1: mana 5, the attack-speed line, the
   description "Throws a spectral copy of your melee weapon. It flies out and then returns to you, in a spinning attack
   that damages enemies in its path." (T:activeskills r367), plus the damage line of the other attack skills.
5. **Prismatic Burst Support (`GemType.PRISMATIC_BURST`).** Blue, Dexterity 40 % / Intelligence 60 % (T:skillgems r735),
   letter **J** (T:grantedeffects r12766 `SupportPrismaticBurst`), supports skills of the **Attack** type, not Triggered /
   RemoteMined / Trapped / DisallowTriggerSupports (the allowed types are logged): it links to Spectral Throw, Heavy
   Strike, Double Strike, Viper Strike, Holy Strike, Molten Strike and Burning Arrow, and does **not** link to Fireball
   (a spell is not an Attack); the build follows the allowed-type list, not a class rule. Level 1: cost multiplier
   **130** (T:grantedeffectsperlevel r76148, so 5 × 1.30 = 6.5; shown by the project's rounding rule of spec 023, logged),
   constant `trigger_prismatic_burst_on_hit_%_chance` = **100** (T:grantedeffectstatsets r12707). Effect: **every hit** of
   the supported attack that the player makes (a miss does not) triggers the spell **Prismatic Burst** (T:grantedeffects
   r12767, T:activeskills r1827: "Chooses an element at random and deals damage of that type in an area. Having higher
   strength makes it more likely to choose fire, higher dexterity makes it more likely to choose cold, and higher
   intelligence makes it more likely to choose lightning."). The burst:
   - appears at the monster that was hit (**unverified**: the tables do not say where), a small area;
   - level 1 damage (T:grantedeffectstatsetsperlevel r75482 `BaseResolvedValues`): **cold 3–5, fire 3–5, lightning 1–7**;
     only the chosen element's damage is dealt (`prismatic_burst_unchosen_type_damage_-100%_final`); spell critical chance
     5.00 % (`SpellCritChance` 500) as a spell it never misses and ignores armour, lowered by the target's resistance to
     that element (T:monsterresistances; log the Drowned's values);
   - element chosen at random **weighted by her attributes**: weights proportional to Strength (fire), Dexterity (cold),
     Intelligence (lightning); the Scion's 20 / 20 / 20 gives a third each (the exact weighting is **unverified**: the
     description gives only the direction, reference F6);
   - a **cooldown of 800 ms** with one stored use (r76188 `Cooldown` 800, `StoredUses` 1): a hit within 800 ms of the last
     burst triggers none;
   - a triggered spell **costs no mana**; it hits every monster in its area once (radius **unverified**, the table gives only a
     `active_skill_base_radius_+` of 0 on top of a base not in the dump; take **100 px** and say so);
   - the burst is not an attack and does not trigger itself or other bursts; its kills count for the player;
   - drawn: a coloured flash in the chosen element's colour (red / blue / yellow), or the game's own effect where the
     `miscanimated` table gives one for Prismatic Burst (the table holds `PrismaticRain*` rows, a different skill; do not
     use those; log "game effect not found, plain flash" if none).
   The tooltips of the linked skill list "Supported Skills Trigger Prismatic Burst on Hit, 100% chance" (wording from
   `trigger_prismatic_burst_on_hit_%_chance`; log the text used).
6. **Her place on the tree and her text.** As spec 083 Scopes 5 and 6 / spec 099 Scope 5 / spec 102 Scope 7 / spec 103
   Scope 7: her start node (class `SCION`: node 58833 in `resources/tree/passive_tree.txt`, line with `START` and
   `SCION`, reference F9) is found and distinct from the other six, the tree opens centred on it, her medallion and the
   20 / 20 / 20 bubbles show; no "Marauder" text for a Scion (journal, character panel, title, Dying Exile lines: her
   rows, or the logged fallback as for the Witch).
7. **Save.** A Scion is saved and listed as "Level N Scion"; loading restores her sprites. Thrown weapons in flight and
   cooldowns are not saved (they end on loading; log it).

# Out of scope
- The thrown weapon's own model and particle art from the game files for the player's own weapon (the game draws a copy of
  the equipped weapon); a second thrown weapon for dual wielding; Spectral Throw levels 2+ beyond the numbers the level
  table holds; the `Alt` gem variants (`SpectralThrowAltX`, `SpectralThrowAltY`).
- Prismatic Burst's area shape art beyond a flash, its sound, and its use from other sources.
- Any change to the other six classes' values, sheets or kit (the support may be linked to their skills by the player
  only).
- Quest reward gems of the Scion (G08-G13 rule: start gems only).

# Acceptance criteria
- **AC1** `g13_scion_creation.png`: the creation screen with the **Scion picked** and the name "Elara": all seven classes
  selectable, none greyed, the Scion highlighted; her `TraitDescription` "Traits: Strength, Dexterity, Intelligence",
  "Strength 20, Dexterity 20, Intelligence 20" and her `Description` (T:characters r2, "A Scion is perfection in mind, body,
  and grace ...") in the panel; her own idle sprite beside it.
- **AC2** `notes.txt` logs, for all seven classes, `selectable` and the sheet files found, with
  `selectable == (all sheets exist) = true` for every one (all seven true).
- **AC3** `g13_scion_strand_start.png` (a new Scion on the Strand, the real start): the player is the Scion (a body
  different from the other six), no weapon equipped, a **Rusted Sword** label on the ground within 300 px.
  `g13_scion_strand_inventory.png`: flasks in slots 1, 2 and 5 only, 3 scrolls, empty weapon slot. `notes.txt` logs class,
  name, life 38, mana 34, Strength 20, Dexterity 20, Intelligence 20 (`equal = true` against T:characters r2), unarmed
  damage 2–6, attack time 833 ms, and the sword's 4–9, 645 ms, critical 5 %, range 11 (`equal = true` against
  T:weapontypes r119).
- **AC4** Her sheets: `notes.txt` logs per sheet (the five and the throw sheet) the frame size, frame count, feet position,
  the animation name used (and any fallback, and the names considered for the throw), and `scion_vs_marauder_height_ratio`
  between 0.85 and 1.15. `g13_scion_sheets.png` shows the idle sheet's eight facings in a row, then run, attack, throw,
  flinch, death facing DOWN: no missing limb, feet on the ground line, one body (no second variant of a part overlaid).
- **AC5** Start gems: after the Hungry Corpse dies `g13_scion_gem.png` shows a **Spectral Throw** label on the ground; after
  the Large Chest opens `g13_scion_chest.png` shows a **Prismatic Burst Support** label. `notes.txt` logs the gem ids dropped
  for the Scion and, for a new Marauder, Witch, Ranger, Duelist, Shadow and Templar, unchanged (Heavy Strike / Ruthless,
  Fireball / Arcane Surge, Burning Arrow / Momentum, Double Strike / Chance to Bleed, Viper Strike / Chance to Poison,
  Holy Strike / Hallow).
- **AC6** Tooltip: `g13_scion_tooltip.png` shows the Spectral Throw tooltip at level 1 with mana cost 5 and the description.
  `notes.txt` logs each value next to its row (`grantedeffectsperlevel` r27124, `grantedeffectstatsetsperlevel` r26961,
  `grantedeffectstatsets` r2889, `activeskills` r367, and for the support `grantedeffectsperlevel` r76148, `grantedeffects`
  r12766, `grantedeffectstatsets` r12707, `grantedeffectstatsetsperlevel` r75482, `grantedeffectsperlevel` r76188 for the
  burst's cooldown) with `equal = true`. `g13_scion_sockets.png`: the sword equipped, Spectral Throw and Prismatic Burst
  Support in its linked sockets (one green, one blue), link accepted; `notes.txt` logs the cost with the support
  (5 × 1.30 = 6.5, shown per the rule), the link accepted for Heavy Strike, Double Strike and Burning Arrow and **refused**
  for Fireball (the allowed types logged).
- **AC7** Use: `g13_throw_shot.png` (a Drowned in the path, the thrown sword in the air, mid-throw pose) and
  `g13_throw_unarmed.png` (no weapon: the "Requires a ..." line from the item-class list, mana unchanged, nothing thrown;
  `notes.txt` logs mana before and after equal, and the same refusal with a Crude Bow equipped). `notes.txt` logs: mana
  spent 5 (6.5 shown per the rule with the support), the attack time of one use within 40 ms of 537.5 (about 7 % room for
  tick rounding), that exactly **one** projectile was launched per use, the out distance (500 px ± 30 px measured from the
  throw point to the turning point), and that it returns to the player (a returned-and-removed event within 3 s, logged
  with the elapsed updates: 500 px out and back at 18 px per update is about 56 updates plus the throw's start).
- **AC8** Hits (seeded, hits forced, a Drowned of level 1 standing in the path): over 1 000 simulated hits the smallest and
  largest physical hit equal the sword's 4–9 × the factor used (100 %, `equal = true`) before armour, and the armour
  reduction logged per hit with the Drowned's armour. A Drowned 200 px out is hit on the way out and again on the way back
  (two hits in one use, the gap more than 225 ms, logged); two Drowned in line are both hit on the way out (pierce, both
  logged); a Drowned standing still beside the turning point is never hit twice inside 225 ms (the gap logged). A miss
  shows no number (logged: the projectile continued).
- **AC9** Prismatic Burst: with the support linked to Spectral Throw, `g13_burst.png` shows the flash over the monster that
  was hit, in the chosen element's colour. `notes.txt` logs, over 600 forced bursts at 20 / 20 / 20 attributes, the share of
  fire, cold and lightning each **between 0.26 and 0.40** (a third ± 0.07: three standard deviations of 600 draws), and,
  with attributes set to 40 / 10 / 10 in a test, the fire share above 0.55 (expected 0.67 if weights are proportional; the
  rule is **unverified**, so the limit is the direction, not the exact figure); per element the damage over 300 bursts
  stays inside the table's range after the Drowned's resistance (cold 3–5, fire 3–5, lightning 1–7 before resistance;
  the resistance rows logged); that the unchosen elements dealt 0; that a burst **never misses and ignores armour**; that
  a second hit 300 ms after a burst triggers **none** and a hit 900 ms after it triggers one (the 800 ms cooldown, logged
  with the clock); that a burst costs no mana (mana before and after equal apart from the throw's own cost); that a miss
  triggers none; that a burst does not trigger another (count 1 per hit); a monster killed by a burst gives the player
  its experience once (logged). The support linked to Fireball is refused (AC6).
- **AC10** Passive tree: `g13_scion_tree.png` shows the tree opened on her start with her medallion and the bubbles 20, 20,
  20, plus a zoomed-out picture (her place on the tree, at its centre). `notes.txt` logs for all seven classes the start
  node id, name and x / y with `distinct = true`, and that the screen centre equals her start node's position (3.4, 6.8 in
  tree units, line 1645 of `passive_tree.txt`, the centre of the whole tree) within 2 px.
- **AC11** Class text and save: `notes.txt` logs the strings checked for "Marauder" in a Scion's journal, character panel
  and title (none found), the Dying Exile's first line row (or the logged fallback), the list entry text "Level 1 Scion"
  and the reloaded player's class and sheet names (`adventurer/...`), and that no thrown weapon or cooldown survives the
  load.
- **AC12** The other classes are unchanged: `notes.txt` logs a new Marauder's, Witch's, Ranger's, Duelist's, Shadow's and
  Templar's first-screenshot values (class, life, mana, attributes, ground weapon, dropped gems, and the damage of one use
  of Heavy Strike, Fireball, Burning Arrow, Double Strike, Viper Strike and Holy Strike on the fixed target) equal to what
  specs 019, 083, 099, 100, 101, 102 and 103 logged.
- **AC13** Earlier scenarios (`g07_witch_*`, `g09_ranger_*`, `g09b_*`, `g10_*`, `g11_*`, `g12_*`, `marauder_*`,
  `hungry_corpse*`, `chest*`, `save_*`, `passive_tree_*`, `creation`; exact names in `CaptureScenarios.java`) end without an
  exception.
- **AC14** Speed: `g13_scion_frame_time` plays 300 updates in the Strand with the Scion using Spectral Throw continuously at
  five Drowned with Prismatic Burst linked: the average frame time stays under 16.7 ms and no frame goes over 50 ms. Her six
  sheets are loaded once (the loaded-sheet count before and after is equal). The peak number of thrown weapons alive at
  once is logged and stays at 2 or below (an attack time of 537.5 ms against a flight of about 0.95 s means two in the air;
  the limit is 4, 100 % room), and the peak number of burst flashes alive at once stays under 10 (one per 800 ms, a flash
  lasting under 1 s).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `g13_scion_creation`: title screen, empty temporary character folder; Create; type "Elara"; click the Scion; wait 10
  updates; shoot; log AC1 and AC2.
- `g13_scion_strand`: a new Scion on the Strand (real start); shoot the start, the inventory, the sheets (AC4); kill the
  Hungry Corpse and shoot the gem; open the Large Chest and shoot; pick both up, open the tooltip, socket and shoot; log AC3
  to AC6, AC11 and AC12 (the other classes' values from six more new characters in the same run).
- `g13_scion_tree`: opens the passive tree for the Scion (zoomed out, then on her start); AC10.
- `g13_spectral_throw`: AC7 to AC9 (unarmed press first, then the equipped sword and Drowned; the 1 000 hits and 600 bursts
  are simulated through the damage path with a seeded random, not played; the flight, return, pierce, re-hit and cooldown
  tests are played in real updates with the clock advanced for the 225 ms and 800 ms checks).
- `g13_scion_frame_time`: AC14.

# Allowed differences
- The Scion is a bare body with no sword or clothes in her hands, as the other classes are.
- The sword's sockets are fixed (green and blue, linked) instead of random.
- The thrown weapon is drawn from the item's ground picture, spinning; the throw sheet may be the plain attack.
- Spectral Throw's range (500 px), speed (18 px per update), return rule and the 100 % reading of `BaseMultiplier` follow
  the build's reading (**unverified**); the burst's area (100 px), its place (the monster hit) and the attribute weighting
  are **unverified**.
- The Drowned's resistances and armour are whatever the tables and the project give (the log, not a fixed number, is the
  check).
- Sprite size and animation speed may differ from the game by what the Marauder's differ (spec 079).
- If the atlas has no medallion for the Scion, a plain ring is allowed (logged).
