# Reference: the Witch in PoE 1 (start kit, gems, place on the tree)

Status of each fact: **verified** (read from the game's tables on this PC) or **unverified**. Game
data wins over the wiki (`tools/agent-loop/GAME_DATA.md`). Run lookups as
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Witch is `Metadata/Characters/Int/Int`: life 38, mana 34, Strength 14, Dexterity 14, Intelligence 32, unarmed 2–5, 833 ms (`resources/character_classes.txt` already holds the row) | verified | T:characters r1 |
| F2 | Her start weapon is `StartWeapons = [389]`: the **Driftwood Wand** (`Metadata/Items/Weapons/OneHandWeapons/Wands/Wand1`, drop level 1). Row 417 is an unrelated Royale copy: ignore it. Marauder `[561]`, Ranger `[617]`, Duelist and Scion `[507]`, Shadow `[418]`, Templar `[589]` | verified | T:characters r0–6 `StartWeapons`, T:baseitemtypes r389 |
| F3 | Her start skill gem is `StartSkillGem = 0`: **Fireball** (`SkillGemFireball`, 100 % Intelligence). The other classes: Marauder 101 (Heavy Strike), Scion 209, Ranger 139, Duelist 18, Shadow 80, Templar 744 | verified for rows 0 and 101; the others' names **unverified** (not looked up) | T:characters `StartSkillGem`, T:skillgems r0, r101 |
| F4 | Her start support gem is `StartSupportGem = 342`: **Arcane Surge Support** (`SupportGemArcaneSurge`, a support). Marauder 340 (Ruthless), Ranger 341, Duelist 329, Shadow 330, Scion 735, Templar 854 | verified for 340 and 342; the others **unverified** | T:characters, T:skillgems r342 |
| F5 | Arcane Surge Support's numbers (name, mana multiplier, level requirement, tooltip text) are not read yet: from T:skillgems r342 take `GrantedEffectsKey`, then look that row up in `grantedeffects` and its levels in `grantedeffectsperlevel` / `grantedeffectstatsetsperlevel` (as spec 061 did for Flamewood). In the game it grants spell cast speed and mana regeneration for a few seconds after a spell hit it supports (W:Arcane_Surge_Support); the exact stats are **unverified** until read | numbers to be read; text **unverified** | T:grantedeffects, W:Arcane_Surge_Support |
| F6 | The Witch's place on the passive tree is the node of class `WITCH`, `PassiveTree` node id 54447, at the top of the tree (x about −4, y about −3180 in the project's tree file). Marauder is at the bottom left, Duelist bottom, Ranger bottom right, Shadow right, Witch top, Templar top left, Scion in the middle | node verified in the project's tree file; layout from the TODO's G07 text and the wiki | `resources/tree/passive_tree.txt` line 1614; W:Passive_skill_tree |
| F7 | Class start medallion pieces were listed in G06 (`cut_ui_piece.py --find "PassiveSkillScreen"`; the class start art in the tree atlas, `resources/poe/tree`). Whether a Witch piece exists in what G06 already cut: **unverified**, look in `resources/poe/tree` and `export_tree_art.py` first | **unverified** | `C:\Projects\poe-extract\scripts\export_tree_art.py` |
| F8 | The Dying Exile's first lines depend on the class and on whether a weapon is held (rows named in TODO C04: T:npctalk r174–176, text T:npctextaudio r154–156 are the Marauder's). The `Characters` column of T:npctextaudio says which class a row is for: look for the rows that name `Metadata/Characters/Int/Int` | **unverified** for the Witch | T:npctalk r174–176, T:npctextaudio |
| F9 | Model files: `art/models/characters/witch/witch.sm`, texture `art/textures/characters/witch/witch_colour_dxt1.dds`. The Marauder's folder is `warrior`; the Witch's is `witch`. Her skeleton is version 12, which `ast_tracks.py` reads | verified (file list); the export itself not tried yet | `C:\Projects\poe-extract\out\all_files.txt` lines 2904636, 2168487; TODO "Player class test done 2026-11-16" |
| F10 | Where the first gem is found on the Strand: the class gem drops from the Hungry Corpse that kills the Dying Exile, the support gem from the Large Chest (the same for every class; the gem differs) | wiki | W:The_Twilight_Strand_(Act_1) |
| F11 | In the real game the start weapon's sockets are random in colour and number (the wiki shows two linked). The project's two linked sockets of the gem's colour are a simplification | **unverified** | W:Driftwood_Wand |

## What to look for in reference pictures
- **The Witch's body**: slimmer than the Marauder, long hair, a dark robe in the game; ours is the bare
  mesh with the colour texture, so compare **height and proportions**, not clothes. Her sprite's
  height must be within 10 % of the Marauder's (the model heights in the game differ by a few
  percent).
- **The creation screen**: the game shows seven characters on the ship's deck; ours shows the class
  list. Compare nothing but the text and numbers (spec 067).
- **The passive tree**: the Witch's start is at the top; the medallion is the circle with her
  colour around it, with the three bubbles in the middle. Look at W:Passive_skill_tree for the whole
  tree and at a picture of the start area for the medallion.
- **Fireball**: already compared in spec 062; this item only needs it to fly from the Witch.

## Search queries for gameplay screenshots
- `path of exile witch twilight strand start driftwood wand`
- `path of exile witch character creation screen`
- `path of exile passive tree witch start top`
- `poewiki Witch`, `poewiki Driftwood Wand`, `poewiki Arcane Surge Support`
- YouTube: "Path of Exile Witch league start Twilight Strand Fireball" with
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`.
