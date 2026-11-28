---
id: 050-equip-requirements
title: Items and gems need a character level and attributes, unmet parts show in red and an unmet item cannot be worn
todo_item: E05 Requirements to equip items and gems
reference: 050-equip-requirements.md
scenarios: requirements_values, requirements_pictures, requirements_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Today the item tooltip prints "Requires Level N, X Str, Y Dex, Z Int" (E01) but nothing checks it: any item can be
worn at any level, and a gem works whatever the character's attributes are. After this item the **level and
attribute requirements are enforced**. An item whose requirements the character does not meet cannot be put on
(the equipment slot refuses it and the slot is not highlighted as a valid target), and the tooltip draws the unmet
part in red. A gem in a socket whose requirements are not met is **switched off**: its skill cannot be used (an
active gem) or does not apply (a support gem), and its tooltip shows the unmet part in red. Gems get an attribute
requirement from the game's attribute shares.

# Scope
1. **A requirement object.** A small value class (e.g. `Requirements(level, str, dex, int)`) with
   `isMetBy(player)` and `unmet(player)` (which of the four parts fail), so items, gems and the tooltip use one
   rule. The player's current Strength, Dexterity and Intelligence are the ones `Stats` already has (class base
   plus passive tree plus worn gear: the agent finds the accessors and logs which it used). A part of 0 is always
   met. Level is `Player.getLevel()`.
2. **Items** (reference F1, F2). The requirement of a base item is `DropLevel` as the level and `ReqStr`, `ReqDex`,
   `ReqInt` from `BaseData` (E01; `resources/item_bases.txt`: nothing to re-export). Quality, modifiers and rarity
   do not change it (reference F3: the game also raises the level for high-level modifiers, left out here).
   - `Equipment.canEquip(slot, item)` returns false when the requirements are not met (it keeps its other rules:
     the slot accepts the kind, two-handed weapon and off hand). Every caller goes through it already
     (`InventoryPanel` clicks and drag-drop, the double-click `bestSlotFor`, the slot highlight at
     `InventoryPanel` line ~555 draws `CANNOT_PLACE`). `Equipment.equip` therefore throws for an unmet item as it
     does for a wrong slot; the capture scenarios and the starting kit equip through a path that must still work
     (see 5).
   - The inventory refuses silently as the game does: the item stays on the cursor, and a one-line message
     (e.g. "You do not meet the requirements for this item" or similar, chat or a short line under the cursor,
     the project's existing message path) is shown for about 2 s. The exact words are free.
   - An item already worn is **not** taken off when the character's attributes later drop (the game keeps it
     worn and switches its modifiers off): out of scope here, say in the summary what happens.
3. **Item tooltip.** The "Requires …" line is built from the same object. The unmet parts are drawn in red, the
   met parts in the normal colour (reference F4: the game colours only the failing number; drawing the whole line
   red is an allowed difference). The existing list of red warnings (`warningsOf`, `shownLinesOf`) lists the
   requirements line as red when any part is unmet. Both identified and unidentified items show it.
4. **Gems** (reference F5, F6).
   - Level requirement: `PlayerLevelReq` of the gem's **current level** row (T:grantedeffectsperlevel; the project
     already holds it for the next level in `gem_levels.txt` / `Item.nextGemLevelPlayerLevel()`; the agent adds the
     current level's value if only the next one is stored). Heavy Strike level 1 needs level 1, level 2 level 2,
     level 3 level 4, level 4 level 7, level 5 level 11.
   - Attribute requirement: T:skillgems `StrengthRequirementPercent`, `DexterityRequirementPercent`,
     `IntelligenceRequirementPercent` (Heavy Strike r101, Molten Strike r242: Strength 100, the others 0) applied to
     a per-gem-level base. **The base is not in the tables (unverified)**: use `base = round(2.7 × (PlayerLevelReq −
     1))` (level 1 gems need no attribute, a level 11 requirement gives 27) and
     `attribute requirement = round(percent / 100 × base)`. The numbers (2.7, the shares) live in a data file under
     `resources/` (e.g. `gem_requirements.txt`, generated from T:skillgems for every gem the project has, with the row
     named in a comment) and the summary names the formula as a guess.
   - A gem whose requirement is unmet while **socketed in a worn item** is *switched off*: its skill slot shows it
     greyed and cannot be activated (the skill bar entry stays but pressing the key does nothing and logs
     "gem disabled"), a support gem does not link/apply (e.g. Ruthless with an unmet requirement gives no mana
     multiplier and no ruthless blow). Gems in the bag or on the ground are never switched off. The gem tooltip
     shows a "Requires Level N, X Str …" line with the unmet parts in red (the current "Requires Level" red line for
     the *next* level keeps working: it is the level-up hold, not this).
   - Socketing an unmet gem is allowed (as in the game); it just stays off. When the player gains a level or the
     attributes rise so that the requirement is met, the gem switches on at once (the skills are refreshed,
     `Player.refreshSkills()` or its equivalent, on level up and when equipment changes).
5. **Compatibility.** The starting kit, the testing kit behind its key and the capture scenarios that equip items by
   code must keep working: add `Equipment.equipUnchecked(slot, item)` (or a boolean overload) for test setups,
   and use it only where an older scenario would otherwise break; the summary lists each place. No earlier
   scenario's notes change (all their items are level 1 or have a level-1 character who meets them; where one does
   not, the scenario sets the level or uses the unchecked path and says so).
6. **Test hooks.** Build `Requirements` for an item and for a gem at a given gem level; give the player a chosen
   level and attributes without playing; read `canEquip`, the red parts, and whether a socketed gem is enabled.

# Out of scope
Raising an item's required level from its modifiers; unique items; taking worn items off when attributes drop;
disabling an equipped item's modifiers; the requirement of flasks (they have none in Act 1) and of
passive tree nodes; gem attribute requirements for gems the project does not have yet (F-phase items add their own
rows to the data file); the character panel (E06); showing the "Requires" line in the vendor window beyond what the
shared tooltip already does; saving.

# Acceptance criteria
- **AC1** `requirements_values` logs the requirements of five sample bases with the table numbers beside them and
  `equal = true`: Driftwood Club (level 1, 14 Str), Rusted Sword (1, 8 Str, 8 Dex), Plate Vest (1, 12 Str), Chain
  Belt (level 2, no attribute), and the base with the **highest** `ReqStr` among the bases of the file (name and
  numbers from `BaseData`).
- **AC2** `requirements_values` logs `canEquip` for a level 1 Marauder (Str 32, Dex 14, Int 14, T:characters r0) with
  the Driftwood Club and Plate Vest in their slots = `true`, with the Chain Belt (level 2) = `false`, and after
  giving the player level 2: `true` (`equip result at level 1 = false, at level 2 = true`). The same check with a
  base that needs more Strength than the character has (the AC1 highest-`ReqStr` base, or a hook that sets Strength
  to 10 for the club) = `false`, and `true` once Strength meets it.
- **AC3** `requirements_values` logs a **real refusal through the inventory path**: the scenario places the Chain
  Belt in the bag at level 1 and double-clicks it (`bestSlotFor` = null, belt slot stays empty) and drags it onto the
  belt slot (item still held, slot empty, refusal message shown: `refusal message = true`); then at level 2 the same
  double-click equips it (`belt slot = Chain Belt`).
- **AC4** `requirements_values` logs `unmet(player)` for the belt at level 1: `level` only (`unmet = [level]`), for
  the high-Strength base with Strength 10: `[str]` (plus `level` if it is also above the level); and `[]` for the club.
- **AC5** `requirements_values` logs the gem requirement rule against the table: Heavy Strike at gem levels 1–5 →
  levels 1, 2, 4, 7, 11 (`T:grantedeffectsperlevel r13218–13222`, `equal = true`), attributes with the guessed formula
  0, 3, 8, 16, 27 Str (`2.7 × (level − 1)` rounded; the data file's numbers are logged next to them), and a
  100 % Dexterity support (Momentum, level req 1/2/4/7/11 from `SupportMomentum` r51170…) gives the same numbers
  in Dex.
- **AC6** `requirements_values` logs a **switched-off gem**: Heavy Strike set to gem level 5 (hook) in a worn club
  at player level 5 with Strength 32 → requirement met by Strength (27) but not by level (needs 11): `enabled = false`,
  the skill refuses (`using the skill: refused (gem disabled)`); at player level 11: `enabled = true` and the skill
  works. With the Strength hook at 20 and level 11: `enabled = false`, unmet = `[str]`. A level 5 Heavy Strike in
  the **bag** is never disabled (`enabled = true`, not socketed).
- **AC7** `requirements_values` logs a disabled support: Ruthless Support (r340 / T:grantedeffectsperlevel r51130)
  with an unmet requirement gives Heavy Strike's mana cost 7 (no ×1.2) and no ruthless blow over 3 swings
  (`ruthless blows = 0`), and with the requirement met the cost is 8 (7 × 1.2 = 8.4 shown 8, as spec 023) and every
  third swing is ruthless.
- **AC8** `requirements_values` logs that **levelling switches the gem on**: the AC6 gem disabled at player level 10,
  then `gainLevel()` to 11 → `enabled = true` with no other action, and the skill list refreshed.
- **AC9** `requirements_pictures_tooltip_belt.png` shows the Chain Belt's tooltip for a level 1 character with
  the "Requires Level 2" part (or the whole requirements line) in **red**; `requirements_pictures_tooltip_ok.png`
  shows the Driftwood Club's tooltip with "Requires Level 1, 14 Str" in the normal colour;
  `requirements_pictures_refusal.png` shows the inventory open, the Chain Belt held on the cursor over the belt slot
  with the slot frame drawn as "cannot place" and the refusal message visible. `notes.txt` logs each tooltip's lines
  with the red flag (`red = true/false`).
- **AC10** `requirements_pictures_gem.png` shows the gem tooltip of the disabled level 5 Heavy Strike with its
  "Requires Level 11, 27 Str" line having the level part red, and the skill bar showing that skill greyed; the same
  gem enabled at level 11 shows no red part.
- **AC11** Speed: `requirements_frame_time` evaluates 5 000 requirement checks (items and gems mixed) inside one
  update and logs the time (under 50 ms), then opens the inventory with 40 items and four socketed gems and moves the
  cursor over each item for 300 updates: the average frame time stays under 16.7 ms and no frame is over 50 ms; the
  slowest frame is logged. Earlier scenarios (starting kit, local modifiers, modifier tiers, vendor buy and sell,
  stash, gem level-up, Shield Crush, Ruthless) still end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `requirements_values`: no picture. Builds the items, gems and players of AC1–AC8 through the hooks and the
  inventory path of AC3, logs every number with the expected value, and `equal = true/false` where they match;
  stop.
- `requirements_pictures`: in The Twilight Strand with the inventory open and a level 1 Marauder: put the Chain Belt
  and the club in the bag, hover each and shoot the two tooltip pictures, pick the belt up and hold it over the
  belt slot and shoot the refusal picture (after trying to drop it), then socket the level 5 Heavy Strike in the club
  (hook), shoot the gem tooltip and the skill bar disabled, gain levels to 11, shoot the gem enabled; log the lines;
  stop.
- `requirements_frame_time`: AC11; stop.

# Allowed differences
- The exact red, the refusal message wording and where it appears, and whether the whole requirements line or only
  the unmet number is red.
- The gem attribute base (2.7 × (level requirement − 1)) is an **unverified guess**: a reviewer who has a real
  picture of a gem's requirements may accept another monotone rule if the summary names it; the level requirements
  must equal the table.
- How a disabled skill is shown (grey icon, red cross, dimmed key label) as long as it is visible and the skill
  does not work.
- The file formats and the names of the new methods, classes and fields.
