---
id: 099-ranger-playable
title: Make the Ranger playable with her own sprites, start bow, and her two start gems
todo_item: G09 [ART] The Ranger playable (user, 2026-12-03)
completes_item: no
reference: 099-ranger-playable.md
scenarios: g09_ranger_creation, g09_ranger_strand, g09_ranger_tree, g09_ranger_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
G09 asks for the whole Ranger: her sprites, her kit, Burning Arrow firing arrows from a bow, and Momentum
Support. That is too much for one session, so this is the **first slice: the Ranger as a character**, built
the way spec 083 built the Witch (the code is already class-driven; she needs her sprite sheets and her table
rows). After this slice a player can pick the Ranger on the creation screen, wake on the Twilight Strand as a
Ranger (her body, her numbers, a Crude Bow on the ground), take the **Burning Arrow gem** from the Hungry
Corpse and **Momentum Support** from the Large Chest, read both tooltips, and open the passive tree on her
start (bottom right).

**Not in this slice (slice 2, a later spec):** Burning Arrow doing anything when used (a bow attack sheet,
arrows in flight, the ignite), and the rule that an unarmed Ranger cannot use it. The gem can be socketed in
this slice and its tooltip is right; using it is not asked for. Momentum Support already works (spec 031).

# Scope
1. **[ART] Ranger sprite sheets.** Render idle, run, attack1, flinch and death from
   `art/models/characters/hunter/hunter.sm` (texture `ranger_colour_dxt1`; the animations are in
   `art/models/characters/hunter/rig.ast`) with the Witch's pipeline and settings (spec 083, Scope 2:
   `smd_to_gltf.py`, `ast_tracks.py`, `make_sprites.py`; 8 directions, 80 px per metre, 1 frame out of 3,
   camera 45°). Output in `resources/poe/ranger/` named `ranger_idle_unarmed`, `ranger_run_unarmed`,
   `ranger_attack1_unarmed`, `ranger_flinch_unarmed`, `ranger_death` (.png and .properties), the names
   `CharacterClass` builds from the class name. The model folder is `hunter`, the class and sheet name is
   `ranger`: the sheet-name code must not assume they match (a small name map in the data file, or in
   `CharacterClass`, not a Ranger `if`). The mesh may hold extra variants of a part (as the zombie did):
   keep one of each. The animation names are read from `rig.ast` with `ast_tracks.py`; if `idle_unarmed` or
   another name is missing, pick the closest unarmed one and log which (the reference, F8, says what is
   not verified). No bow-draw animation is made in this slice.
2. **Selectable.** With her five sheets in the resources `CharacterCreationScreen` lets the player pick her
   (the rule of spec 083 Scope 1, no new rule). Duelist, Shadow, Templar and Scion stay greyed out.
3. **Start kit.** The Crude Bow (`ItemBase.CRUDE_BOW`, T:baseitemtypes r617, already in the code and in
   `class_start_items.txt`) lies on the ground by the start in place of the club, with **two linked green
   sockets** (the colour of Burning Arrow; random in the game, say so). Equipping it in the weapon slot
   must work: it is two-handed, so the shield slot behaves as for any two-hander. Flasks and scrolls are
   the same as for every class. Do not change what attacking with a bow equipped does in this slice (log
   what it does today).
4. **Start gems.** The Hungry Corpse drops **Burning Arrow** (T:skillgems r139, `SkillGemBurningArrow`) and
   the Large Chest holds **Momentum Support** (r341, `GemType.MOMENTUM`, already built). Add `BURNING_ARROW`
   to `GemType` with: green colour, tags attack / projectile / fire (and bow, if a weapon-restriction tag
   exists; otherwise note it), Dexterity 100 % in `gem_requirements.txt`, its six gem levels in
   `gem_levels.txt` (T:grantedeffectsperlevel for `BurningArrow` from `_row` 18238, level 1 = player
   level 1, mana cost 8, attack speed −30 %; per-level statset `StatSet==BurningArrow`), and the line in
   `class_start_items.txt` (`gem 139 BURNING_ARROW`). Its tooltip shows the level 1 numbers: mana cost 8,
   30 % less attack speed, 25 % chance to ignite (`base_chance_to_ignite_%`), 100 % of physical damage
   converted to fire (`skill_physical_damage_%_to_convert_to_fire`), and the description from the table.
   Its effect when used is slice 2.
5. **Her place on the tree and her text.** Same checks as spec 083 Scope 5 and 6 for her: her start node
   (class `RANGER`) is found and distinct from the other six, the tree opens centred on it, her medallion
   and the 14 / 32 / 14 bubbles show; no "Marauder" text for a Ranger (journal, character panel, title,
   Dying Exile lines: her table rows, or the logged fallback as for the Witch).
6. **Save.** A Ranger is saved and listed as "Level N Ranger"; loading it restores her sprites.

# Out of scope
- Burning Arrow's attack (bow attack sheet, arrows, ignite, weapon requirement), slice 2.
- Any change to the Marauder's or the Witch's values, sheets or kit.
- Armour, weapon models or a bow in her hand on the sprite (bare body, as for the other two).
- Duelist, Shadow, Templar, Scion (G10 to G13).

# Acceptance criteria
- **AC1** `g09_ranger_creation.png`: the creation screen with the **Ranger picked** and the name "Sylva":
  Marauder, Witch and Ranger selectable (the Ranger highlighted), the other four greyed; her
  `TraitDescription` ("Traits: Dexterity, Ranged"), "Strength 14, Dexterity 32, Intelligence 14" and her
  `Description` (T:characters r3) in the panel; her own idle sprite beside it. A click on each greyed class
  leaves the Ranger picked (logged).
- **AC2** `notes.txt` of `g09_ranger_creation` logs, for all seven classes, `selectable` and the sheet files
  found, with `selectable == (all sheets exist) = true`: Marauder, Witch, Ranger true, the other four false.
- **AC3** `g09_ranger_strand_start.png` (a new Ranger on the Twilight Strand, the real start, not the
  testing kit): the player is the Ranger (a different body from the Marauder and the Witch), no weapon
  equipped, and a **Crude Bow** label on the ground within 300 px. `g09_ranger_strand_inventory.png` shows
  flasks in slots 1, 2 and 5 only, a stack of 3 scrolls and an empty weapon slot. `notes.txt` logs class,
  name, life 38, mana 34, Strength 14, Dexterity 32, Intelligence 14 ("equal = true" against T:characters
  r3) and her unarmed damage 2–5 and attack time 833 ms.
- **AC4** Her sheets: `notes.txt` logs for each of the five sheets the frame size, frame count and feet
  position, the animation name used for each (and the fallback if one was used), and
  `ranger_vs_marauder_height_ratio` between 0.85 and 1.15. `g09_ranger_sheets.png` shows the idle sheet's
  eight facings in a row, then run, attack, flinch and death facing DOWN, no missing limb, feet on the
  ground line.
- **AC5** Start gems: after the Hungry Corpse dies `g09_ranger_gem.png` shows a **Burning Arrow** label on
  the ground; after the Large Chest opens `g09_ranger_chest.png` shows a **Momentum Support** label.
  `notes.txt` logs the gem ids dropped for the Ranger, and for a new Marauder and a new Witch (unchanged:
  Heavy Strike / Ruthless Support, Fireball / Arcane Surge Support).
- **AC6** Tooltips: `g09_ranger_tooltip.png` shows the Burning Arrow tooltip at level 1 with the mana cost 8
  and the other four numbers of Scope 4, and `notes.txt` logs each value next to the table row it came
  from (`grantedeffectsperlevel` r18238, `grantedeffectstatsets` r2065) with `equal = true`. A second
  picture shows Momentum's tooltip unchanged. Burning Arrow is socketed into the Crude Bow's two linked
  sockets with Momentum Support in `g09_ranger_sockets.png`, and `notes.txt` logs that the link is accepted
  and the mana cost with the support (8 × 1.10, the project's rounding rule, as for Ruthless).
- **AC7** Bow equipped: `notes.txt` logs that the Crude Bow equips into the weapon slot, that the shield slot
  is then blocked or empty as for other two-handers, the damage range and attack time the Ranger shows with
  it (read from the item's table row, `weapontypes`), and what one left click on a Drowned does with it
  today (the log is only a description of the current behaviour: no limit).
- **AC8** Passive tree: `g09_ranger_tree.png` shows the tree opened on her start with her medallion and the
  three bubbles 14, 32, 14, and a zoomed-out picture shows her place (bottom right). `notes.txt` logs for all
  seven classes the start node id, name and x / y with `distinct = true`, and that the screen centre equals
  her start node's position within 2 px.
- **AC9** Class text and save: `notes.txt` logs the strings checked for "Marauder" in a Ranger's journal,
  character panel and title (none found), the Dying Exile's first line row (or the logged fallback), the
  list entry text "Level 1 Ranger", and the reloaded player's class and sheet names (`ranger/...`).
- **AC10** The Marauder and the Witch are unchanged: `notes.txt` logs a new Marauder's and a new Witch's
  first-screenshot values (class, life, mana, attributes, ground weapon, dropped gems) equal to what specs
  019 and 083 logged.
- **AC11** Earlier scenarios (`title_screen_*`, `creation`, `marauder_*`, `g07_witch_*`, `passive_tree_*`,
  `hungry_corpse*`, `chest*`, `save_*`; use the names in `CaptureScenarios.java`) end without an exception.
- **AC12** Speed: `g09_ranger_frame_time` plays 300 updates in the Strand with the Ranger walking and
  attacking unarmed at five Drowned: the average frame time stays under 16.7 ms and no frame goes over 50 ms.
  Her five sheets are loaded once (the number of loaded sheets before and after the 300 updates is equal).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `g09_ranger_creation`: starts on the title screen with an empty temporary character folder; Create; type
  "Sylva"; click each greyed class; click the Ranger; wait 10 updates; shoot; log AC1 and AC2.
- `g09_ranger_strand`: a new Ranger on the Strand (real start); shoot the start, the inventory, the sheets
  image (AC4); kill the Hungry Corpse and shoot the gem; open the Large Chest and shoot it; pick both up,
  open the tooltip and shoot, socket and shoot; equip the bow and log AC7; log AC3 to AC7, AC9, AC10 (the
  Marauder and Witch values come from two more new characters in the same run).
- `g09_ranger_tree`: opens the passive tree for the Ranger (zoomed out, then on her start); log AC8.
- `g09_ranger_frame_time`: AC12.

# Allowed differences
- The Ranger is a bare body, as the Marauder and the Witch are.
- The bow's sockets are fixed (two linked green) instead of random.
- Burning Arrow does nothing when used in this slice (slice 2); the summary must say so.
- Sprite size and animation speed may differ from the game by what the Marauder's differ (spec 079).
- If the atlas has no medallion for the Ranger, a plain ring is allowed (logged).
