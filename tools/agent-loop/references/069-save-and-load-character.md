# Reference: saving and loading the character (PoE 1 behaviour, and this project's file)

Status of each fact: **verified** (game table / repo file / decision in the TODO) or **unverified**.
PoE 1 saves characters on GGG's servers, so no file of the installed game holds a character: the
real game's data cannot be read for this item. What a character keeps is known from play and from
the wiki. Game data beats the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Save format of this project: one basic JSON file per character in `<user home>/.exile/characters/<name in lower case>.json`, written when the character enters the town and on exit (OD8). The G05 file already holds `name`, `class` and `level`; S01 adds keys and must not change those three | verified (user decision 2026-11-20, repo) | TODO.md OD8, S01; `src/Exile/CharacterList.java` |
| F2 | In PoE 1 a character logs in where it logged out (the same area, in a new instance, at the area's start point; in a map or a dungeon it comes back at the entrance). The TODO decides that this project puts the character in the town instead | the TODO's rule verified; the real game's behaviour **unverified** (from play; not confirmed on a wiki page here) | TODO.md S01 "A character that logs in appears in the town"; W:Character |
| F3 | A character keeps: class, name, level, experience, passive points taken, items in the inventory, equipment, flask slots and the skill bar, gem levels and gem experience, the stash (account-wide in the real game, one tab here), quest progress, waypoints, gold. Zone instances, monsters and loot on the ground are not kept: a new instance is made on entering an area | wording from play; partly **unverified** (the exact list on the wiki was not read) | W:Character, W:Waypoint, W:Area |
| F4 | A town arrival refills all flasks | verified (project rule from the wiki) | TODO.md B08, W:Town |
| F5 | The experience needed per level is the game's own table (`resources/tree/experience.txt`, T:experiencelevels); the saved `experience` is the total experience, so the level is checked against that table on load (a file whose level does not fit its experience keeps the file's experience and recomputes the level, logged) | verified (repo) | `src/Exile/Experience.java` |
| F6 | Items: base, rarity, name, affixes (mod id with the rolled values), item level, identified flag, stack size, charges, socket links, gem level and experience, quality all live in `Item`; the item's art comes from the base, so it is not saved | verified (repo) | `src/Exile/Item.java` (fields at lines 73–107; `Affix(ItemMod mod, int[] values)`) |
| F7 | Places an item can be: an inventory cell (`Inventory.Placed(item, column, row)`), an equipment slot, a flask slot, the skill bar, a socket of another item, the stash (a 12×12 `Inventory`) | verified (repo) | `Inventory.java`, `Equipment.java`, `SkillBar.java`, `Stash.java` |
| F8 | State kept with the game session, easy to write: `QuestFlags` (a set of flag ids), `WaypointState` (two sets of area ids), `PassiveAllocation` (taken node ids, points, refund points) | verified (repo) | `QuestFlags.java`, `WaypointState.java`, `PassiveAllocation.java` |
| F9 | The title screen, the character list and "Exit to Character Selection" exist (G05); they carry notes "S01 loads later" that this item removes | verified (repo) | `TitleScreen.java`, `CharacterList.java`, `EscapeMenu.java` |
| F10 | Quest flags that tell where the character is in the story: `a1q1-SeenHillock`, `a1q1-KilledHillock`, `Visited-1_town` (T:questflags; "Visited-" flags follow `QuestFlags.visitedFlag`) | verified (table + repo) | T:queststates r0–4; `QuestFlags.java` |
| F11 | Crash safety: write to a temporary file in the same folder, then move it over the target (`Files.move` with `ATOMIC_MOVE`, `REPLACE_EXISTING`; fall back to a plain replace if the file system refuses the atomic move) | verified (Java behaviour; the fallback is a project choice) | `java.nio.file.Files.move` |

## What to look for in reference pictures
This item has no look of its own; the reviewers compare **the same screen before and after a
load**, not a game picture:
- the inventory panel: every item in the same cell, sockets and links drawn the same, the same
  stack counts, gold, the equipment slots and the flasks in the HUD;
- the passive tree: the same nodes lit, the same "points left" text;
- the stash panel and the quest tracker text after the load;
- the title screen: a red "could not be loaded" line for a broken file, and the list row showing
  the saved level and class.
For how the real character list shows level and class: see the G05 reference (067), F5.

## Search queries (only for the character list rows and the flow around loading)
- `path of exile character selection screen screenshot level class`
- `path of exile logging in new instance same area town`
- `poewiki character data stored on server`
