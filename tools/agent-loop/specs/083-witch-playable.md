---
id: 083-witch-playable
title: Make the Witch playable with her own sprites, start kit, start gem and place on the passive tree
todo_item: G07 [ART] The other six classes playable (user, 2026-11-29)
reference: 083-witch-playable.md
scenarios: g07_witch_creation, g07_witch_strand, g07_witch_tree, g07_witch_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
G07 asks for all six other classes; one session cannot do six sprite pipelines. This is the **first
slice: the Witch**, end to end, and the code made so that each later class only needs its own sprite
sheets and its table row. After this item a player can pick the Witch on the creation screen, wake on
the Twilight Strand as a Witch (her own body, her own numbers, a Driftwood Wand on the ground, no
gem), take Fireball from the Hungry Corpse, find her support gem in the Large Chest, and open the
passive tree on her own start at the top.

The five other classes stay greyed out on the creation screen until their sheets exist (the rule in
Scope 1), so OD11's "greyed" display keeps meaning "not made yet".

# Scope
1. **Which classes can be picked.** `CharacterCreationScreen.isSelectable` is no longer "Marauder
   only": a class is selectable when its sprite sheets exist in `resources/poe/<class>/` (all five
   sheets of `CharacterClass`'s list). Marauder and Witch are selectable after this item; Ranger,
   Duelist, Templar, Shadow and Scion stay greyed out. Replace the Marauder-only constants in
   `CharacterClass` (`MARAUDER_SHEETS`, and the Marauder-only sheets in `Npc`, `TitleScreen`) so the
   sheet names are built from the class name; the Marauder's output must not change.
2. **[ART] Witch sprite sheets.** Render the Witch's idle, run, attack, flinch and death sheets from
   `art/models/characters/witch/witch.sm` (texture `witch_colour_dxt1`) with the pipeline used for
   the Marauder (`smd_to_gltf.py`, `ast_tracks.py`, `make_sprites.py`; the Marauder's steps are in
   TODO "Player class test done 2026-11-16"). Animation names: unarmed idle, run, attack1, flinch and
   death, as for the Marauder. Same settings (8 directions, 80 px per metre, 1 frame out of 3, camera
   45°), so the Witch stands as tall as the table's model makes her next to the Marauder. Output in
   `resources/poe/witch/` named `witch_idle_unarmed`, `witch_run_unarmed`, `witch_attack1_unarmed`,
   `witch_flinch_unarmed`, `witch_death` (.png and .properties). The skeleton is the class skeleton,
   version 12, which `ast_tracks.py` already reads. Hide extra mesh variants as for the zombie, if
   any. A spell-casting animation is **not** needed: she uses the attack sheet to cast, as the
   Marauder does (the cast look is QA07).
3. **Start kit by class.** `StartingKit.groundWeapon` takes the class and puts that class's start
   weapon on the ground: Marauder Driftwood Club (as now), Witch **Driftwood Wand** (`ItemBase
   .DRIFTWOOD_WAND`, T:baseitemtypes r389, T:characters r1 `StartWeapons` = `[389]`). The wand has
   its own sockets: the class's start weapon has two linked sockets of the colour of the class's
   start gem... in the game the sockets are random; use two linked blue sockets for the Witch and
   say so. Flasks and scrolls are the same for every class (C03). Put the start weapon row ids per
   class in a data file under `resources/` (rows from T:characters `StartWeapons`).
4. **Start gems by class.** The Hungry Corpse (C04) drops the picked class's `StartSkillGem` and the
   Large Chest (C05) holds its `StartSupportGem`, from the same data file: Marauder rows 101 / 340
   (Heavy Strike / Ruthless), Witch rows **0 / 342** (**Fireball**, which exists in `GemType`, and
   **Arcane Surge Support**, T:skillgems r342 `SupportGemArcaneSurge`). Arcane Surge Support is not
   in `GemType`: add it with the table's name, colour, mana multiplier and tooltip text read from
   T:grantedeffects / T:grantedeffectsperlevel (row found through the gem's `GrantedEffectsKey`,
   see the reference, F5). **Its effect is not built in this slice** (it needs spell cast speed and
   mana regeneration buffs after a spell hit, listed in the summary): it can be socketed and shows
   its level 1 numbers in its tooltip, and linking it only changes the mana cost by the table's
   multiplier. Say plainly in the summary that the effect is missing.
5. **Class on the passive tree.** `PassiveTree.getStart(WITCH)` already finds node 54447. Check it
   for every class (a test that all seven classes find a distinct start node whose name and group
   position match the table, reference F6). The tree opens centred on the player's class start (it
   does for the Marauder: use the same rule, not a Marauder constant), draws the Witch's medallion
   (`classes` art of G06 for the Witch; the piece names are in the reference F7), and the three
   attribute bubbles show the Witch's own 14 / 14 / 32.
6. **Class-dependent text.** Anything that says "Marauder" for the player (the dying exile's talk, the
   journal, the character panel's title, the reward window's class list) uses the player's class. The
   Dying Exile's lines for a Witch are the table rows of her class (reference F8); if the class's
   row is missing, fall back to the Marauder's and log it.
7. **Save and list.** A Witch character is saved and listed as "Level N Witch" (S01 and G05 already
   store `class`); loading it restores the Witch's sprites.

# Out of scope
- Ranger, Duelist, Templar, Shadow and Scion (own later slices; they stay greyed out).
- Arcane Surge Support's effect, and any Witch passive-tree or ascendancy content (the tree is the
  same for every class).
- A cast animation, weapon models in her hand, armour on the body (the bare-body mesh, as for the
  Marauder).
- New HUD art, class-specific Escape-menu or loading-screen art.
- Changing the Marauder's values, sheets or start kit.

# Acceptance criteria
- **AC1** `g07_witch_creation.png`: the creation screen with the **Witch picked** and the name
  "Morwen": Marauder and Witch entries selectable (the Witch highlighted), the other five greyed; the
  Witch's `TraitDescription`, "Strength 14, Dexterity 14, Intelligence 32" and her `Description`
  (T:characters r1) wrapped in the panel; her own idle sprite (not the Marauder's) beside it. A
  click on each of the five greyed classes leaves the Witch picked (logged).
- **AC2** `notes.txt` of `g07_witch_creation` logs, for all seven classes, `selectable`, the sheet
  files found, and `selectable == (all sheets exist) = true`; Marauder and Witch true, the five
  others false.
- **AC3** `g07_witch_strand_start.png` (new Witch just started in The Twilight Strand): the player
  is the Witch (visibly a different body and head from the Marauder, same height ±10 %), no weapon
  equipped, and a **Driftwood Wand** label on the ground within 300 px. The first inventory
  screenshot `g07_witch_strand_inventory.png` shows flasks in slots 1, 2 and 5 only, a stack of 3
  scrolls, an empty weapon slot. `notes.txt` logs player class, name, life 38, mana 34, Strength 14,
  Dexterity 14, Intelligence 32 (equal to T:characters r1, "equal = true") and the unarmed damage
  and attack time of her row.
- **AC4** Her sprite sheets: `notes.txt` logs for each of the five sheets the frame size, frame
  count and feet position, and that the Witch's frame height is within 10 % of the Marauder's
  (`witch_vs_marauder_height_ratio`). `g07_witch_sheets.png` shows the idle sheet's eight facings
  in a row, then her run, attack, flinch and death on the facing DOWN, with no missing limb and the
  feet on the ground line.
- **AC5** Start gems: after the scenario kills the Hungry Corpse, `g07_witch_gem.png` shows a
  **Fireball** gem label on the ground; after opening the Large Chest, `g07_witch_chest.png` shows an
  **Arcane Surge Support** label. `notes.txt` logs the gem ids dropped for the Witch and for a
  Marauder (Heavy Strike, Ruthless Support: unchanged), and Arcane Surge Support's level 1 values
  (name, colour, mana multiplier, level requirement) beside the table row they came from.
- **AC6** Play: the Witch picks up the wand and the gem, sockets Fireball and uses it
  (`g07_witch_fireball.png`: a Fireball in the air and the Witch in her attack frame). `notes.txt`
  logs the mana before and after (Fireball's level 1 cost from the table, as already built) and
  that one Drowned was hit.
- **AC7** Passive tree: `g07_witch_tree.png` shows the tree opened on the Witch's start, with her
  medallion, the three bubbles reading 14, 14, 32, and the node near the top of the whole tree
  (zoomed out so the position shows). `notes.txt` logs, for all seven classes, the start node id,
  its name and its x / y, with `distinct = true`, and for the Witch the screen centre equal to her
  start node's position (within 2 px).
- **AC8** Class text: `notes.txt` logs that for a Witch the Dying Exile's first line is the table row
  and text for her class (row ids shown) or the logged fallback, and that no "Marauder" string
  shows in the character panel, journal and title of a Witch (log the strings checked).
- **AC9** Save: `notes.txt` logs a Witch saved, the list entry text "Level 1 Witch", and the
  reloaded player's class and sheet names (`witch/...`).
- **AC10** The Marauder is unchanged: `notes.txt` logs a new Marauder's first-screenshot values
  (class, life, mana, attributes, ground weapon "Driftwood Club", drop gems Heavy Strike and
  Ruthless Support) equal to the old ones.
- **AC11** Earlier scenarios (`title_screen_*`, `creation`, `marauder_*`, `passive_tree_*`,
  `hungry_corpse*`, `chest*`, `save_*`; use the names that exist in `CaptureScenarios.java`) end
  without an exception.
- **AC12** Speed: `g07_witch_frame_time` plays 300 updates in the Strand with the Witch walking
  and casting Fireball every 40 updates at five Drowned: the average frame time stays under 16.7 ms
  and no frame goes over 50 ms. The Witch's five sheets are loaded once (log the number of loaded
  sheets before and after the 300 updates: equal).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `g07_witch_creation`: starts on the title screen (`startsOnTitleScreen`) with an empty temporary
  character folder; Create; type "Morwen"; click each greyed class; click the Witch; wait 10 updates;
  shoot `g07_witch_creation.png`; log AC1 and AC2.
- `g07_witch_strand`: new Witch character in The Twilight Strand (the real start, not the testing
  kit); shoot the start, the inventory, the sheets image (AC4); kill the Hungry Corpse and shoot the
  gem; open the Large Chest and shoot it; pick up wand and gem, socket Fireball, use it at a
  Drowned and shoot; log AC3 to AC6, AC8, AC9, AC10 (the Marauder values come from a second new
  character in the same run).
- `g07_witch_tree`: opens the passive tree for the Witch (zoomed out, then on her start); log AC7.
- `g07_witch_frame_time`: AC12.

# Allowed differences
- The Witch is a bare body (no robe or hair beyond the mesh), as the Marauder is.
- The wand's sockets are fixed (two linked blue) instead of random.
- Sprite size and animation speed may differ from the game by what the Marauder's differ (spec 079).
- Arcane Surge Support has no effect yet, said in the summary and in the spec's out of scope.
- The tree's medallion art is the project's G06 piece for her start, or a plain ring if the atlas has
  no Witch piece (say which in `notes.txt`).
