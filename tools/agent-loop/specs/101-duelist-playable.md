---
id: 101-duelist-playable
title: Make the Duelist playable with her own sprites, Rusted Sword, Double Strike and Chance to Bleed Support
todo_item: G10 [ART] The Duelist playable (user, 2026-12-03)
completes_item: yes
reference: 101-duelist-playable.md
scenarios: g10_duelist_creation, g10_duelist_strand, g10_duelist_tree, g10_double_strike, g10_duelist_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Do for the Duelist what specs 083 (Witch), 099 and 100 (Ranger) did: she can be picked on the creation screen, wakes
on The Twilight Strand with her own body, a **Rusted Sword** on the ground, takes **Double Strike** from the Hungry
Corpse and **Chance to Bleed Support** from the Large Chest, and **Double Strike works** (two fast strikes, 25 % to
bleed). The code is class-driven already; she needs her sprite sheets, her table rows and the one new skill. Double
Strike is a melee attack like Heavy Strike and the bleed exists since spec 031, so this is one spec.

# Scope
1. **[ART] Duelist sprite sheets.** Render idle, run, attack1, flinch and death from
   `art/models/characters/swordsman/swordsman.sm` (colour texture `art/textures/characters/swordsman/colour.dds`;
   animations in `swordsman/rig.ast`) with the Witch's pipeline and settings (spec 083 Scope 2; 8 directions,
   80 px per metre, 1 frame out of 3, camera 45°). Output in `resources/poe/duelist/` named `duelist_idle_unarmed`,
   `duelist_run_unarmed`, `duelist_attack1_unarmed`, `duelist_flinch_unarmed`, `duelist_death` (.png and
   .properties). The model folder is `swordsman`, the class and sheet name `duelist` (the folder name is already in
   `CharacterClass`, as for the Ranger's `hunter`; no class `if`). The folder also holds `rigwald.sm` and
   `masterstrdex.sm` (other meshes): use `swordsman.sm` only, keep one of each variant of a part. Animation names
   come from `rig.ast` via `ast_tracks.py`; log the ones used and any fallback (reference F7). A sheet for the
   sword swing is **not** made: `attack1` is used for both strikes (see 4).
2. **Selectable.** With the five sheets present `CharacterCreationScreen` lets the player pick her (rule of spec 083,
   no new rule). Shadow, Templar and Scion stay greyed out.
3. **Start kit.** The **Rusted Sword** (`ItemBase.RUSTED_SWORD`, T:baseitemtypes r507, one-hand sword, 4–9 physical,
   645 ms, critical 5 %, range 11: T:weapontypes r119) lies on the ground by the start, with **two linked
   sockets, one green and one red** (the colour of Double Strike, and the support's red; the game's are random,
   say so). `class_start_items.txt` already maps weapon r507; add the class's `gem 18 DOUBLE_STRIKE` line (the
   `class Duelist 507 18 329` line exists). Flasks and scrolls as for every class. Her unarmed attack is the
   table's: 2–6, 833 ms (T:characters r4; check that `character_classes.txt` holds 2 and 6 and fix it if not).
4. **Double Strike (`GemType.DOUBLE_STRIKE`).** Green, Dexterity 100 %, tags attack / melee / physical, Rusted
   Sword r507 needed: it needs a melee weapon, the item classes of T:activeskills r29
   (`WeaponRestriction_ItemClassesKeys`: Claw, Dagger, One Hand Sword … Rune Dagger; the list has no "unarmed"),
   so with no weapon nothing is spent and the middle-of-screen line says "Requires a Melee Weapon" through the
   `unmetWeaponLine` path of the Ranger's bow rule (spec 100 Scope 5); the wording is built from the list, not a
   Duelist string. Add its levels to `gem_levels.txt` (T:grantedeffectsperlevel `GrantedEffect==DoubleStrike`, level 1
   `_row` 3103: player level 1, mana cost 7, attack speed −20 %; per-level statset `StatSet==DoubleStrike`, level 1
   `_row` 3081: `BaseMultiplier` 4380) and its requirement in `gem_requirements.txt` (`r18 SkillGemDoubleStrike`).
   Using it: she turns toward the cursor, plays `attack1`, and the attack time is the weapon's 645 ms /
   (1 − 0.20 → 0.80) = 806 ms for **both** strikes together. The first strike lands at the usual hit frame of her
   attack, the second **150 ms later**: two separate hits, each with its own hit roll, damage roll, numbers and
   stun check, each = sword 4–9 × the factor the build reads for `BaseMultiplier` (spec 028's reading: 4380 →
   143.8 %; **unverified**). Constant stats from T:grantedeffectstatsets r280: `base_skill_number_of_additional_hits`
   = 1 (the second strike), `bleed_on_hit_with_attacks_%` = 25: each hit that lands rolls a 25 % bleed with the
   spec 031 rules (70 % per second, no stacking, the strongest stays). Tooltip at level 1: mana 7, "20 % less
   attack speed", "25 % chance to cause bleeding" and the description "Performs two fast strikes with a melee weapon."
   (T:activeskills r29), plus the damage line of the other melee skills.
5. **Chance to Bleed Support.** Already built (spec 031, `GemType.CHANCE_TO_BLEED`). Check it links to Double Strike
   (melee attack tag), costs 120 % (T:grantedeffectsperlevel r48564 `CostMultiplier` 120, so 7 × 1.20 = 8.4, shown 8,
   the project's rule as for Ruthless), and adds its own 25 % bleed chance: Double Strike's 25 % + the support's 25 %
   = **50 %** (the stat is additive in the game; **unverified**, log what the build does and the reading).
6. **Her place on the tree and her text.** As spec 083 Scopes 5 and 6 / spec 099 Scope 5: her start node (class
   `DUELIST`, bottom of the tree) is found and distinct from the other six, the tree opens centred on it, her
   medallion and the 23 / 23 / 14 bubbles show; no "Marauder" text for a Duelist (journal, character panel, title,
   Dying Exile lines: her rows, or the logged fallback as for the Witch).
7. **Save.** A Duelist is saved and listed as "Level N Duelist"; loading restores her sprites.

# Out of scope
- Drawing the sword in her hand or a separate sword-swing sheet; armour models.
- Vaal Double Strike, Multistrike-style supports, other weapon restrictions beyond the item-class list.
- Any change to the Marauder's, Witch's or Ranger's values, sheets or kit.
- Shadow, Templar, Scion (G11 to G13).

# Acceptance criteria
- **AC1** `g10_duelist_creation.png`: the creation screen with the **Duelist picked** and the name "Maximus":
  Marauder, Witch, Ranger and Duelist selectable (the Duelist highlighted), Shadow, Templar, Scion greyed; her
  `TraitDescription` "Traits: Strength, Dexterity", "Strength 23, Dexterity 23, Intelligence 14" and her
  `Description` (T:characters r4) in the panel; her own idle sprite beside it. A click on each greyed class leaves the
  Duelist picked (logged).
- **AC2** `notes.txt` logs, for all seven classes, `selectable` and the sheet files found, with
  `selectable == (all sheets exist) = true`: Marauder, Witch, Ranger, Duelist true, the other three false.
- **AC3** `g10_duelist_strand_start.png` (a new Duelist on the Strand, the real start): the player is the Duelist (a
  different body from the other three), no weapon equipped, a **Rusted Sword** label on the ground within 300 px.
  `g10_duelist_strand_inventory.png`: flasks in slots 1, 2 and 5 only, 3 scrolls, empty weapon slot. `notes.txt` logs
  class, name, life 38, mana 34, Strength 23, Dexterity 23, Intelligence 14 (`equal = true` against T:characters r4),
  unarmed damage 2–6, attack time 833 ms.
- **AC4** Her sheets: `notes.txt` logs per sheet the frame size, frame count, feet position, the animation name used
  (and any fallback), and `duelist_vs_marauder_height_ratio` between 0.85 and 1.15. `g10_duelist_sheets.png` shows the
  idle sheet's eight facings in a row, then run, attack, flinch, death facing DOWN: no missing limb, feet on the
  ground line, one body (no second variant or `rigwald` parts overlaid).
- **AC5** Start gems: after the Hungry Corpse dies `g10_duelist_gem.png` shows a **Double Strike** label on the
  ground; after the Large Chest opens `g10_duelist_chest.png` shows a **Chance to Bleed Support** label. `notes.txt`
  logs the gem ids dropped for the Duelist, and for a new Marauder, Witch and Ranger (unchanged: Heavy Strike /
  Ruthless, Fireball / Arcane Surge, Burning Arrow / Momentum).
- **AC6** Tooltip: `g10_duelist_tooltip.png` shows the Double Strike tooltip at level 1 with mana cost 7, 20 % less
  attack speed, 25 % chance to bleed and the description. `notes.txt` logs each value next to its row
  (`grantedeffectsperlevel` r3103, `grantedeffectstatsets` r280, `activeskills` r29) with `equal = true`.
  `g10_duelist_sockets.png`: the sword equipped, Double Strike and Chance to Bleed Support in its linked sockets,
  link accepted; `notes.txt` logs the cost with the support (7 × 1.20 = 8.4, shown 8).
- **AC7** Use, `g10_double_strike_shot.png` (a Drowned 40 px inside her reach, mid-attack) and
  `g10_double_strike_unarmed.png` (no weapon: the "Requires a Melee Weapon" line, mana unchanged, no hit,
  `notes.txt` logs mana before and after equal). `notes.txt` logs: mana spent 7 (8 with the support), the attack time
  of one use with and without the support next to 806 ms (without the support: within 20 ms of 806), the update of each
  strike and the gap between them (150 ms ± 33), and that exactly **two** hits were rolled per use.
- **AC8** Damage and bleed over 1 000 simulated uses on a level 1 Drowned (seeded, hits forced, project's damage path):
  the smallest and largest single strike equal sword 4–9 × the factor used, after the Drowned's armour as the project
  applies it (logged with the row); the factor is logged with `equal = true` to the 143.8 % reading; the measured
  bleed share per landing hit is within 5 points of 25 % without the support and of 50 % with it (the figure the build
  uses, logged); the measured miss share of normal uses is within 3 points of the R2 formula's. A bleed started by
  one use is followed for 5 s on a rare level 5 Drowned: `notes.txt` logs the damage per second (70 % of the hit,
  `equal = true`) and that a weaker second bleed leaves the first running.
- **AC9** Passive tree: `g10_duelist_tree.png` shows the tree opened on her start with her medallion and the bubbles
  23, 23, 14, plus a zoomed-out picture (her place at the bottom). `notes.txt` logs for all seven classes the start
  node id, name and x / y with `distinct = true`, and that the screen centre equals her start node's position within
  2 px.
- **AC10** Class text and save: `notes.txt` logs the strings checked for "Marauder" in a Duelist's journal, character
  panel and title (none found), the Dying Exile's first line row (or the logged fallback), the list entry text "Level 1
  Duelist" and the reloaded player's class and sheet names (`duelist/...`).
- **AC11** The other classes are unchanged: `notes.txt` logs a new Marauder's, Witch's and Ranger's first-screenshot
  values (class, life, mana, attributes, ground weapon, dropped gems, and the damage of one use of Heavy Strike,
  Fireball and Burning Arrow on the fixed target) equal to what specs 019, 083, 099 and 100 logged.
- **AC12** Earlier scenarios (`g07_witch_*`, `g09_ranger_*`, `g09b_*`, `marauder_*`, `hungry_corpse*`, `chest*`,
  `save_*`, `passive_tree_*`, `creation`; exact names in `CaptureScenarios.java`) end without an exception.
- **AC13** Speed: `g10_duelist_frame_time` plays 300 updates in the Strand with the Duelist using Double Strike
  continuously at five Drowned, two of them bleeding: the average frame time stays under 16.7 ms and no frame goes over
  50 ms. Her five sheets are loaded once (the loaded-sheet count before and after is equal).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `g10_duelist_creation`: title screen, empty temporary character folder; Create; type "Maximus"; click each greyed
  class; click the Duelist; wait 10 updates; shoot; log AC1 and AC2.
- `g10_duelist_strand`: a new Duelist on the Strand (real start); shoot the start, the inventory, the sheets (AC4);
  kill the Hungry Corpse and shoot the gem; open the Large Chest and shoot; pick both up, open the tooltip, socket and
  shoot; log AC3 to AC6, AC10 and AC11 (the other classes' values from three more new characters in the same run).
- `g10_duelist_tree`: opens the passive tree for the Duelist (zoomed out, then on her start); AC9.
- `g10_double_strike`: AC7 and AC8 (unarmed press first, then the equipped sword and a Drowned; the 1 000 uses are
  simulated through the damage path with a seeded random, not played).
- `g10_duelist_frame_time`: AC13.

# Allowed differences
- The Duelist is a bare body with no sword or clothes in her hand, as the other classes are.
- The sword's sockets are fixed (one green, one red, linked) instead of random.
- One attack sheet serves both strikes; the second strike is a second hit 150 ms later on the same swing.
- The 143.8 % factor follows the build's reading of `BaseMultiplier` (**unverified**); the support's 50 % total bleed
  chance is **unverified**.
- Sprite size and animation speed may differ from the game by what the Marauder's differ (spec 079).
- If the atlas has no medallion for the Duelist, a plain ring is allowed (logged).
