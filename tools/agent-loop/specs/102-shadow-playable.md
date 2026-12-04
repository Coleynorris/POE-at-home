---
id: 102-shadow-playable
title: Make the Shadow playable with his own sprites, Glass Shank, Viper Strike and Chance to Poison Support
todo_item: G11 [ART] The Shadow playable (user, 2026-12-03)
completes_item: yes
reference: 102-shadow-playable.md
scenarios: g11_shadow_creation, g11_shadow_strand, g11_shadow_tree, g11_viper_strike, g11_shadow_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Do for the Shadow what specs 083 (Witch), 099 / 100 (Ranger) and 101 (Duelist) did: he can be picked on the creation
screen, wakes on The Twilight Strand with his own body and a **Glass Shank** on the ground, takes **Viper Strike** from
the Hungry Corpse and **Chance to Poison Support** from the Large Chest, and **Viper Strike works**: a melee hit that
turns part of its damage into chaos and **poisons**. Poison is the one new mechanic (a damage over time that stacks);
bleed (spec 031) and ignite (Monster) are the models for it. Class code is class-driven already; he needs his sheets,
his table rows, the two gems and poison. One spec.

# Scope
1. **[ART] Shadow sprite sheets.** Render idle, run, attack1, flinch and death from
   `art/models/characters/trickster/trickster.sm` (colour texture `art/textures/characters/trickster/trickster_colour_dxt1.dds`;
   skeleton and animations from the folder's `.ast`, read with `ast_tracks.py`) with the Witch's pipeline and settings
   (spec 083 Scope 2; 8 directions, 80 px per metre, 1 frame out of 3, camera 45°). Output in `resources/poe/shadow/`
   named `shadow_idle_unarmed`, `shadow_run_unarmed`, `shadow_attack1_unarmed`, `shadow_flinch_unarmed`, `shadow_death`
   (.png and .properties). The model folder is `trickster` (already in `CharacterClass.SHADOW`), the class and sheet name
   `shadow`; no class `if`. The folder also holds other meshes / textures (`nameless*`, `tricksterpalid`): use
   `trickster.sm` and its own colour texture only, keep one of each variant of a part. Log the animation names used and
   any fallback. No separate sheet for the stab: `attack1` is used (reference F8).
2. **Selectable.** With the five sheets present `CharacterCreationScreen` lets the player pick him (rule of spec 083, no
   new rule). Templar and Scion stay greyed out.
3. **Start kit.** The **Glass Shank** (`ItemBase.GLASS_SHANK`, T:baseitemtypes r418, dagger, 1×3; T:weapontypes r30:
   physical 6–10, 667 ms, critical 8.00 %, range 10) lies on the ground by the start with **two linked sockets, one
   green and one red** (both gems are green, Dexterity: so two green sockets; the game's start sockets are random, say
   so; reference F3). `class_start_items.txt` already has
   `class Shadow 418 80 330`; add the two `gem` lines (`gem 80 VIPER_STRIKE`, `gem 330 CHANCE_TO_POISON`). Flasks and
   scrolls as for every class. His unarmed attack is the table's: **2–5**, 833 ms (T:characters r5; the file already holds
   `2 5 833 8`, check it).
4. **Viper Strike (`GemType.VIPER_STRIKE`).** Green, Dexterity 100 %, tags attack / melee / duration / chaos,
   requirement `r80 SkillGemViperStrike`. It needs a melee weapon of the item classes of T:activeskills r149
   (`WeaponRestriction_ItemClassesKeys`: Claw, Dagger, One Hand Sword, Thrusting One Hand Sword, Two Hand Sword, Rune
   Dagger): with no weapon, or with a club, a bow or a shield, nothing is spent and the line "Requires a ..." comes
   from the list through `unmetWeaponLine` (the Duelist's rule; no Shadow string). Levels in `gem_levels.txt`
   (T:grantedeffectsperlevel `GrantedEffect==ViperStrike`, level 1 `_row` 10095: player level 1, mana cost 6, no attack
   speed change; T:grantedeffectstatsetsperlevel `StatSet==ViperStrike`, level 1 `_row` 9972: `BaseMultiplier` 5530).
   Using it: he turns toward the cursor, plays `attack1`, attack time = the dagger's 667 ms (no speed change). One hit
   per use (the dual-wield double hit, -20 % damage and -30 % speed are out of scope: he has one weapon). Damage:
   dagger 6–10 × the factor the build reads for `BaseMultiplier` (spec 028's reading: 5530 → 155.3 %; **unverified**),
   then **60 % of the physical part becomes chaos** (T:grantedeffectstatsets r1103 `skill_physical_damage_%_to_convert_to_chaos`
   = 60), so a hit is 40 % physical, 60 % chaos. The physical part goes through armour as always; the chaos part ignores
   armour and is lowered by the target's chaos resistance (read it from T:monsterresistances for the Drowned and log it;
   if the table gives 0, 0). The poison chance is the stat `base_chance_to_poison_on_hit_%` = **60** (r1103); the duration
   is `base_skill_effect_duration` = **4000 ms** (`poison_duration_is_skill_duration`). Tooltip at level 1: mana 6,
   "60 % chance to Poison on Hit", "60 % of Physical Damage Converted to Chaos Damage", "Base duration: 4.00 seconds"
   and the description "Hits enemies, converting some of your physical damage to chaos damage and inflicting poison ..."
   (T:activeskills r149, cut to what fits, without the dual-wield sentence if the panel is too small: log it), plus the
   damage line of the other melee skills.
5. **Poison (new mechanic, `Monster`).** A landed hit that rolls a poison starts one poison **stack** on the target:
   `0.20 ×` the hit's physical + chaos damage (as dealt, after armour and chaos resistance) per second for the skill's
   duration (4 s here; **the 20 % and the stacking are the wiki's, not in the tables: unverified**, reference F5). Unlike
   bleed and ignite, **stacks add up**: each poison runs on its own timer and the damage per second is the sum of the
   running stacks; poison ticks like the bleed (a number summed and shown at most once a second, in a green-tinted
   colour that is not the bleed's red), does not stun, does not depend on movement, and stops when the monster dies.
   It uses the same damage path as the bleed's ticks (life lost, kill credited to the player, flask charges, experience).
   A poisoned monster shows a small green tint or a green number (the game: green-tinted body and a poison icon on the
   life bar; a tint is enough, reference F6; log what is drawn).
6. **Chance to Poison Support (`GemType.CHANCE_TO_POISON`).** Green, `r330 SupportGemChanceToPoison`, letter O, Dexterity,
   supports skills with the Damage or Attack type (T:grantedeffects r6974 `AllowedActiveSkillTypes`: Damage, Attack):
   it links to Viper Strike, Heavy Strike, Double Strike, Burning Arrow and also Fireball (a spell with the Damage
   type; poison on a spell hit is allowed in the game); the build follows the allowed-type list, not a class rule. Level 1: cost multiplier **120** (T:grantedeffectsperlevel r48614, so 6 × 1.20 = 7.2, shown 7), constant stat
   `base_chance_to_poison_on_hit_%` = **40** (r6978) and added chaos damage **1 to 2** (per-level statset
   `SupportChanceToPoison` r48364, `BaseResolvedValues [1, 2]`). With it linked to Viper Strike the chance is 60 + 40 =
   **100 %** (additive; **unverified**, reference F5), and each hit adds 1–2 chaos damage (the conversion does not touch it:
   it is already chaos; it is added before the poison's 20 % is taken). Linked to Heavy Strike, Double Strike or Burning Arrow (skills with no
   poison of their own) it gives them a 40 % poison chance, 4 s duration (the support has no duration stat in the table:
   use 2 s, the game's base poison duration for skills without one, reference F5, **unverified**; log it) and the same
   added chaos. The tooltips of the linked skill list the chance.
7. **Her place on the tree and his text.** As spec 083 Scopes 5 and 6 / spec 099 Scope 5 / spec 101 Scope 6: his start
   node (class `SHADOW`: read it from `resources/tree/passive_tree.txt`, reference F9) is found and distinct
   from the other six, the tree opens centred on it, his medallion and the 14 / 23 / 23 bubbles show; no "Marauder"
   text for a Shadow (journal, character panel, title, Dying Exile lines: his rows, or the logged fallback as for the
   Witch).
8. **Save.** A Shadow is saved and listed as "Level N Shadow"; loading restores his sprites and any running poison is
   not saved (it ends on loading; log it).

# Out of scope
- Dual wielding two daggers and Viper Strike's dual-wield double hit; a dagger drawn in his hand or a separate stab
  sheet; armour models.
- Poison from other sources than the two gems (no flasks, no passives); Viper Strike's stack-based mechanics beyond the
  stacking of poison itself; Pestilent Strike, Vaal gems.
- Any change to the Marauder's, Witch's, Ranger's or Duelist's values, sheets or kit (the support may be linked to their
  skills by the player only).
- Templar and Scion (G12, G13).

# Acceptance criteria
- **AC1** `g11_shadow_creation.png`: the creation screen with the **Shadow picked** and the name "Garrett": Marauder,
  Witch, Ranger, Duelist and Shadow selectable (the Shadow highlighted), Templar and Scion greyed; his `TraitDescription`
  "Traits: Dexterity, Intelligence", "Strength 14, Dexterity 23, Intelligence 23" and his `Description` (T:characters
  r5) in the panel; his own idle sprite beside it. A click on each greyed class leaves the Shadow picked (logged).
- **AC2** `notes.txt` logs, for all seven classes, `selectable` and the sheet files found, with
  `selectable == (all sheets exist) = true`: Marauder, Witch, Ranger, Duelist, Shadow true, the other two false.
- **AC3** `g11_shadow_strand_start.png` (a new Shadow on the Strand, the real start): the player is the Shadow (a body
  different from the other four), no weapon equipped, a **Glass Shank** label on the ground within 300 px.
  `g11_shadow_strand_inventory.png`: flasks in slots 1, 2 and 5 only, 3 scrolls, empty weapon slot. `notes.txt` logs
  class, name, life 38, mana 34, Strength 14, Dexterity 23, Intelligence 23 (`equal = true` against T:characters r5),
  unarmed damage 2–5, attack time 833 ms, and the Glass Shank's 6–10, 667 ms, critical 8 %, range 10 (`equal = true`
  against T:weapontypes r30).
- **AC4** His sheets: `notes.txt` logs per sheet the frame size, frame count, feet position, the animation name used
  (and any fallback), and `shadow_vs_marauder_height_ratio` between 0.85 and 1.15. `g11_shadow_sheets.png` shows the
  idle sheet's eight facings in a row, then run, attack, flinch, death facing DOWN: no missing limb, feet on the ground
  line, one body (no second variant of a part overlaid).
- **AC5** Start gems: after the Hungry Corpse dies `g11_shadow_gem.png` shows a **Viper Strike** label on the ground;
  after the Large Chest opens `g11_shadow_chest.png` shows a **Chance to Poison Support** label. `notes.txt` logs the gem
  ids dropped for the Shadow and, for a new Marauder, Witch, Ranger and Duelist, unchanged (Heavy Strike / Ruthless,
  Fireball / Arcane Surge, Burning Arrow / Momentum, Double Strike / Chance to Bleed).
- **AC6** Tooltip: `g11_shadow_tooltip.png` shows the Viper Strike tooltip at level 1 with mana cost 6, the poison chance
  60 %, the conversion and the duration 4.00 s. `notes.txt` logs each value next to its row (`grantedeffectsperlevel`
  r10095, `grantedeffectstatsets` r1103, `activeskills` r149) with `equal = true`, and for the support: cost multiplier 120
  (r48614), chance 40 (r6978), added chaos 1–2 (r48364). `g11_shadow_sockets.png`: the dagger equipped, Viper Strike and
  Chance to Poison Support in its linked sockets, link accepted; `notes.txt` logs the cost with the support (6 × 1.20 =
  7.2, shown 7), and the link accepted for Heavy Strike, Burning Arrow and Fireball (the allowed types logged).
- **AC7** Use: `g11_viper_strike_shot.png` (a Drowned 40 px inside the dagger's reach, mid-stab) and
  `g11_viper_strike_unarmed.png` (no weapon: the "Requires a ..." line from the item-class list, mana unchanged, no hit;
  `notes.txt` logs mana before and after equal, and the same refusal with a Driftwood Club equipped). `notes.txt` logs:
  mana spent 6 (7 with the support), the attack time of one use within 20 ms of 667, and that exactly **one** hit was
  rolled per use.
- **AC8** Damage and poison over 1 000 simulated uses on a level 1 Drowned (seeded, hits forced, project's damage path):
  the smallest and largest hit equal dagger 6–10 × the factor used (155.3 %, `equal = true`), split 40 % physical and
  60 % chaos before resistances (logged per hit: physical part after armour, chaos part after resistance, with the
  resistance row); the measured poison share per landing hit is within 5 points of **60 %** without the support and equals
  **100 %** with it (the figure the build uses, logged). A poison started by one hit on a rare level 5 Drowned is followed
  for 5 s: `notes.txt` logs the damage per second (20 % of that hit's dealt damage, `equal = true`), the time it ran (4 s
  ± 0.1 s), and the total life lost (80 % of the hit within 5 %).
- **AC9** Stacking: three hits in a row 100 ms apart on a rare level 5 Drowned (poison forced) show **three** stacks in
  `notes.txt` with a damage per second equal to the sum of the three, the first stack ending before the third; a bleed
  running at the same time is unchanged by the poison (the two add). `g11_poison_stacks.png` shows the green number /
  tint on the monster with the stacks running. The monster dies of poison alone in one scenario: kill credited, experience
  and flask charges given once (logged).
- **AC10** Passive tree: `g11_shadow_tree.png` shows the tree opened on his start with his medallion and the bubbles 14,
  23, 23, plus a zoomed-out picture (his place on the tree). `notes.txt` logs for all seven classes the start node id,
  name and x / y with `distinct = true`, and that the screen centre equals his start node's position within 2 px.
- **AC11** Class text and save: `notes.txt` logs the strings checked for "Marauder" in a Shadow's journal, character panel
  and title (none found), the Dying Exile's first line row (or the logged fallback), the list entry text "Level 1 Shadow"
  and the reloaded player's class and sheet names (`shadow/...`).
- **AC12** The other classes are unchanged: `notes.txt` logs a new Marauder's, Witch's, Ranger's and Duelist's
  first-screenshot values (class, life, mana, attributes, ground weapon, dropped gems, and the damage of one use of
  Heavy Strike, Fireball, Burning Arrow and Double Strike on the fixed target) equal to what specs 019, 083, 099, 100
  and 101 logged.
- **AC13** Earlier scenarios (`g07_witch_*`, `g09_ranger_*`, `g09b_*`, `g10_*`, `marauder_*`, `hungry_corpse*`, `chest*`,
  `save_*`, `passive_tree_*`, `creation`; exact names in `CaptureScenarios.java`) end without an exception.
- **AC14** Speed: `g11_shadow_frame_time` plays 300 updates in the Strand with the Shadow using Viper Strike continuously
  at five Drowned, all of them carrying at least two poison stacks: the average frame time stays under 16.7 ms and no
  frame goes over 50 ms. His five sheets are loaded once (the loaded-sheet count before and after is equal). The peak
  number of poison stacks alive at once is logged and stays under 5 monsters × 12 stacks = 60 (reference: 4 s of
  stacks at 667 ms per stab is 6 per monster at most, so about 50 % room).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `g11_shadow_creation`: title screen, empty temporary character folder; Create; type "Garrett"; click each greyed class;
  click the Shadow; wait 10 updates; shoot; log AC1 and AC2.
- `g11_shadow_strand`: a new Shadow on the Strand (real start); shoot the start, the inventory, the sheets (AC4); kill the
  Hungry Corpse and shoot the gem; open the Large Chest and shoot; pick both up, open the tooltip, socket and shoot; log
  AC3 to AC6, AC11 and AC12 (the other classes' values from four more new characters in the same run).
- `g11_shadow_tree`: opens the passive tree for the Shadow (zoomed out, then on his start); AC10.
- `g11_viper_strike`: AC7, AC8 and AC9 (unarmed press first, then the equipped dagger and a Drowned; the 1 000 uses are
  simulated through the damage path with a seeded random, not played; the stacking test is played in a few updates).
- `g11_shadow_frame_time`: AC14.

# Allowed differences
- The Shadow is a bare body with no dagger or clothes in his hands, as the other classes are.
- The dagger's sockets are fixed and linked instead of random.
- One attack sheet serves the stab; no dual-wield double hit.
- The 155.3 % factor follows the build's reading of `BaseMultiplier` (**unverified**); the 20 % poison rate, the stacking,
  the support's 100 % total chance and its 2 s duration on other skills are **unverified**.
- A poisoned monster may show only a green tint and green numbers, not the game's poison icon.
- Sprite size and animation speed may differ from the game by what the Marauder's differ (spec 079).
- If the atlas has no medallion for the Shadow, a plain ring is allowed (logged).
