---
id: 069-save-and-load-character
title: Save and load the character in one JSON file, and Play loads it into Lioneye's Watch
todo_item: S01 Save and load the character (one basic JSON file per character, OD8)
reference: 069-save-and-load-character.md
scenarios: save_roundtrip, save_play_from_list, save_triggers, save_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
A character is kept between sessions. Everything the TODO lists is written to the character's JSON file
(the one `CharacterList` already writes, same keys `name`, `class`, `level`, plus new ones): level,
experience, gold, passive tree, items with sockets, links, gems (level and experience), flasks, the
equipment, the skill bar, the stash, quest flags and waypoints. **Play** on the title screen loads that
file and puts the character in Lioneye's Watch with everything as it was. Zone instances (monsters,
loot, chests) are not kept.

# Scope
1. **One writer and one reader** (a new class, e.g. `CharacterSave`, plain `StringBuilder` JSON and a
   small hand-written parser; no library: the project has none and the file stays basic, OD8). It
   writes the whole file from a running game and reads it back into a new game. The three keys
   `name`, `class`, `level` stay first and keep their meaning, so `CharacterList` still reads the
   file; a file with only those three keys (written by G05) still loads as a fresh level-N
   character in the town with the starting kit, and the summary says so. Add a `version` key (1).
2. **What is saved** (all of it; the implementer checks each class for the fields that matter):
   - `Player`: name, class, level, experience, gold, current life and mana (loaded values are
     clamped to the maxima), the passive points to spend and refund points, and the taken passive
     nodes (`PassiveAllocation`: node ids, in the order taken);
   - every `Item` the player owns: base id, rarity, name, identified, item level, affixes (mod id +
     rolled values), stack size, flask charges, socket links, gem level and gem experience, quality,
     "requirements ignored". Items **inside** items are the gems in sockets: each socketed gem is
     saved in its socket position;
   - where items are: inventory cells (column, row), the equipment slots, the flask slots, the
     skill bar's slots and keys (`SkillBar`), the cursor item (if the game is saved while
     carrying one it goes back to the inventory, or to the ground at the player's feet when the
     inventory is full: logged);
   - the stash (`Stash`, cells), the quest flags (`QuestFlags`), the waypoint state
     (`WaypointState`: activated and entered areas), the quest-reward choices already taken
     (whatever flags or sets the reward window uses: they must survive too), the vendor stock
     that is random (Nessa's and Tarkleigh's stock is the same after a load if the game keeps it;
     if it is rebuilt from a seed, save the seed; the summary says which).
   - **Not saved:** zone instances and the instance cache, monsters, ground items, chests,
     projectiles, buffs and cooldowns, charges and totems, the area the player stood in (see 3).
3. **Where a loaded character appears.** In Lioneye's Watch at the town's arrival point, whatever
   the area it was saved in (the TODO: "A character that logs in appears in the town"). Flasks are
   refilled by entering a town (B08), so loaded flask charges are the saved ones until then and
   then refilled: log both. A character that never left The Twilight Strand (no
   `Visited-1_town` flag) also loads into the Strand at its start: the town is not open to it
   yet (`MapNoPortals`, the gate rules of C08), and the summary says so.
4. **When it is written.** (a) On entering a town (every arrival, including the first arrival after
   the Strand's gate and "Resurrect in Town"), (b) when the player levels up, (c) on "Exit to
   Character Selection", (d) on the Escape menu's exit to the desktop and when the window closes
   (`ExileGame.stop` / the engine's shutdown, whichever exists: check). The write goes to a
   temporary file and is then moved over the old one, so a crash during a write leaves the old file
   whole. A save takes at most 50 ms (AC9).
5. **When it is read.** Play on the title screen (G05) reads the file of the selected character
   and starts the game from it. A file that cannot be read (broken JSON, an unknown base id, an
   unknown passive node) never crashes the game: the title screen shows a red line "This character
   could not be loaded" under the list, `Play` does nothing, the file is left untouched, and the
   reason is logged. One unknown item inside an otherwise good file is dropped and logged, the rest
   loads.
6. **The title list** keeps working: the list row's level is now the saved level; `CharacterList.
   setLevel` no longer needs its "only a higher level" rule, because the level is real. Update that
   method and its comment; remove the "S01 loads later" notes in `TitleScreen`, `EscapeMenu`
   and `CharacterList`.
7. **A checksum for the tests.** `CharacterSave.checksum(game)` returns a number for the saved state
   (the CRC32 of the file text the game would write right now, with the volatile keys left out:
   none yet, but keep one list of them), plus `describe(game)`, a multi-line readable dump (name,
   level, experience, gold, every item with its place, flags, waypoints) for the logs.
8. **Capture runs never touch the home folder.** As in G05, the folder comes from
   `CharacterList.FOLDER_PROPERTY`. A capture run that does not ask for saving never writes a save
   (the existing scenarios must not leave files behind or slow down): `CaptureScenario.savesCharacter()`
   (default false) turns the triggers of Scope 4 on.

# Out of scope
- Cloud saves, several save slots per character, a save-file editor, an undo of a load.
- Saving zone instances, monsters, quests in progress inside a zone, the minimap's explored area
  (`ExploredArea`) and the position of the player.
- Encryption or any protection of the file; a hand-edited file is the player's own business.
- Playing classes other than the Marauder (OD11); the file keeps the class, so it will not change.
- Migrating files from a later version: only `version` 1 exists. A higher `version` is "could not
  be loaded" (Scope 5).

# Acceptance criteria
- **AC1** Round trip, logged by `save_roundtrip`: the scenario builds a character with: level 7,
  some experience past it, gold 321, three taken passive nodes plus 2 unspent points and 1 refund
  point; in the inventory a rare body armour with 4 affixes and 4 sockets (links 1-2 and 3 alone)
  holding three gems (levels 3, 5, 1, two with partial experience), a stack of 17 Scrolls of
  Wisdom, an unidentified magic belt, a 20 %-quality weapon; in the equipment the Driftwood Club
  with its two gems; a Small Life Flask holding 11.5 charges in flask slot 1; Heavy Strike on the
  skill bar slot 1 with a changed key; two items in the stash; the flags `a1q1-SeenHillock`,
  `a1q1-KilledHillock`, `Visited-1_town` and a quest reward taken; one extra activated waypoint.
  It logs `CharacterSave.checksum` of that game, saves, builds a **new** `ExileGame` from the file
  and logs the checksum again: `checksum before = checksum after` and `equal = true`. It also logs
  the field-by-field dump of both games and `fields different = 0`.
- **AC2** The loaded game really plays: after the load the scenario logs the Marauder's maximum
  life and mana, Strength / Dexterity / Intelligence, armour and the total of the socketed
  Heavy Strike's damage and mana cost, and they equal the same numbers read from the game that was
  saved (`equal = true`: passives, gear, links and gem levels all feed them). A shot
  `save_roundtrip_inventory.png` of the loaded game's inventory, and `save_roundtrip_before.png`
  of the saved game's (same panel, same mouse position), look the same: items in the same cells,
  sockets and links drawn the same, the flasks in the HUD, gold shown, the skill bar's slot 1.
- **AC3** The passive tree after the load (`save_roundtrip_tree.png`, camera on the start, zoom
  step 5) shows the same three nodes taken as before the save, and the "points left" display reads
  the saved 2 points and 1 refund point; logged as numbers too.
- **AC4** Where the character appears: `notes.txt` of `save_play_from_list` logs, after Play on
  the saved character, `scene = ZoneScene`, `area = 1_1_town` (Lioneye's Watch) and the player's
  position within 100 px of the town's arrival point; for a character whose file has no
  `Visited-1_town` flag the area is the Strand (Scope 3). The stash is the saved one when its panel
  is opened in the town (`save_play_stash.png`: the two items, in their cells). Quest flags
  `Visited-1_town` is set and the tracker's text is the one the saved flags give
  (`save_play_tracker.png`, "Enemy at the Gate" with the same line the game had before the save).
  Flasks: charges after loading = 11.5 and after the arrival in the town = the flask's maximum (B08),
  both logged.
- **AC5** Nothing of the zone is kept: `notes.txt` logs `monsters loaded from file = 0`, `ground
  items loaded from file = 0`, that the file holds no key for them, and that the town's instance
  is new (`instance cache entries = 1` right after Play).
- **AC6** The three old keys: the written file starts with `name`, `class`, `level` (`keys first
  three = [name, class, level]`), `CharacterList` still reads it (`list entry = Name (Marauder,
  level 7)`), and `CharacterList.keysOf` of the file also contains `version`. A file holding only
  the three keys (the G05 format) loads as a level-N Marauder in the town with the starting kit
  (`legacy file loads = true`, level kept, `inventory items` equal to a new character's).
- **AC7** Bad files, logged by `save_play_from_list`: (1) a file cut in half (broken JSON), (2) a file
  with `"version": 2`, (3) a good file where one item has an unknown base id, (4) a good file where a
  passive node id does not exist. For (1) and (2) `loaded = false`, the title screen's message is
  shown (`save_play_failed.png`), no exception escapes (`exceptions = 0`) and the file's bytes are
  unchanged (`file untouched = true`); for (3) and (4) the character loads, the bad entry is dropped
  and named in the log (`dropped = [...]`), and the rest equals the good file's checksum minus that
  entry (`rest equal = true`).
- **AC8** The triggers, logged by `save_triggers` (a temporary folder, `savesCharacter` on): after
  arriving in the town the file exists and its modified time moved (`written on town arrival =
  true`); after a level-up (kill a monster worth the experience, or give experience) the file's
  `level` is the new level before any other event (`written on level up = true`); "Exit to
  Character Selection" writes the file (`written on exit to list = true`) and the list row reads
  the new level (`list level = N`); closing the game writes it (`written on stop = true`). A write
  is atomic: the log shows the temporary file name used and that no `.tmp` file is left in the
  folder afterwards (`stray temporary files = 0`).
- **AC9** Speed, absolute and in the same captures: one save of the AC1 character takes under 50 ms
  and one load under 500 ms (both logged as measured milliseconds, the slowest of five runs after
  one warm-up run); in `save_frame_time` the player walks in the town for 300 updates with
  `savesCharacter` on and one level-up (so one save) in the middle: the average frame time stays
  under 16.7 ms and no frame is over 60 ms; logged as average, p95 and slowest.
- **AC10** Earlier scenarios still end without an exception, and none of them leaves a file in the
  home folder (`home folder untouched = true` in the new scenarios; the old ones run with
  `savesCharacter` off). The title-screen scenarios of G05 (`title_screen_list`, `title_screen_create`,
  `title_screen_flow`) still pass their numbers; the step "Play pressed with Exile1 selected"
  there now loads from the file: its note is updated to match (a character created in the flow
  and not yet in a town is saved with no `Visited-1_town` flag and loads into the Strand with a fresh
  starting kit).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `save_roundtrip`: new Marauder with the AC1 state built in code (using the game's own methods:
  generator, `PassiveAllocation.take`, `Inventory.place`, `QuestFlags.set`, ...). Shoot
  `save_roundtrip_before.png` (inventory open), log the checksum and the stats of AC2, save to a
  temporary folder, build a new `ExileGame` from that file, shoot `save_roundtrip_inventory.png`
  (same panel and mouse) and `save_roundtrip_tree.png`, log the checksum and the stats, log the
  field-by-field comparison, time five saves and five loads (AC9), stop.
- `save_play_from_list`: starts on the title screen (`startsOnTitleScreen`) with a temporary folder
  holding the AC1 file, a legacy three-key file, and the four bad files of AC7. Press Play on each
  and log AC4-AC7 (the scene, area, position, stash, flags, flasks, instance cache), shooting
  `save_play_stash.png`, `save_play_tracker.png`, `save_play_failed.png`; stop.
- `save_triggers`: AC8 in one run (`savesCharacter` on, temporary folder): walk through the Strand's
  gate with Hillock dead (or call the arrival the way C08 does), give experience for a level-up,
  open the Escape menu and press Exit to Character Selection, read the files after every step,
  then stop the game and read the file again.
- `save_frame_time`: AC9's walking measurement in the town.

# Allowed differences
- The JSON layout (key names, nesting, indentation) is the project's; only the three first keys
  are fixed.
- PoE keeps the character's last area and the player logs in where they left; this project
  puts the character in the town (the TODO's decision). **Unverified** against the real game
  (reference F2).
- Life and mana at load: the saved values clamped to the maxima; the real game gives full life on
  entering a town anyway. The notes say which the build uses.
- The save may take its own thread or be written on the game thread, as long as AC9's limits hold.
