---
id: 067-title-screen-character-creation
title: Title screen with a character list, and a character creation screen with the seven classes
todo_item: G05 Title screen and character creation (Marauder only, OD11)
reference: 067-title-screen-character-creation.md
scenarios: title_screen_list, title_screen_create, title_screen_flow, title_screen_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The game opens on a **character list** instead of dropping the player into The Twilight Strand. A
"Create" button leads to a **creation screen** showing the seven classes with their description; the
player picks one (only the Marauder can be picked, OD11), types a name and starts the game as that
character. "Exit to Character Selection" in the Escape menu, greyed out until now, goes back to the
list. Saving the whole character is S01: this item only keeps the **list entries** (name, class,
level) so the list has something to show.

# Scope
1. **Class texts.** A data file under `resources/` (`character_select.txt`, the same tab-separated
   style as `character_classes.txt`) with, for each of the seven classes, `Description` and
   `TraitDescription` copied from `T:characters` r0-6 (the table row of each class named in the
   reference), plus the start values already in `character_classes.txt` (life, mana, Strength,
   Dexterity, Intelligence). A test hook checks that the start values equal `CharacterClass`.
2. **Character list entries.** One small JSON file per character in `<user home>/.exile/characters/`
   (OD8: very basic JSON), holding only `name`, `class` and `level`. A `CharacterList` class reads
   them (sorted by name), adds one, and removes one. A capture run uses a temporary folder given by
   a system property, never the real home folder. S01 later adds the rest of the character to the
   same files; the keys written here must not need to change then.
3. **Title screen (`TitleScreen`, a scene).** Drawn at 1920x1080 on a dark background, the game's
   name at the top, a list panel on the left with one row per character (name, "Level N Marauder"),
   the selected row highlighted, and the buttons **Play** (greyed with an empty list or no
   selection), **Create** and **Delete** (asks "Delete <name>?" with Yes / No) and **Exit Game**,
   all built from the UI kit (`UiPanel`, `UiButton`, `UiList`, D01). An empty list shows
   "You have no characters." and goes straight to the creation screen when Create is pressed.
   Mouse only, plus Enter for Play and Escape for Exit Game.
4. **Creation screen (`CharacterCreationScreen`).** The seven classes in the order of the game's
   screen (Marauder, Ranger, Witch, Duelist, Templar, Shadow, Scion; see the reference, F4) as a
   row of seven selectable names or portraits. The Marauder is selectable; the other six are shown
   **greyed out** and a click on them does nothing (their text still shows on hover). The picked
   class shows its name, its `TraitDescription` line ("Traits: Strength, Melee"), its start
   Strength / Dexterity / Intelligence and its description text wrapped in a panel, with the Marauder's
   idle sprite (`resources/poe/marauder/`) drawn beside it. A **name field** takes typed text
   (letters, digits, apostrophe, hyphen, space; 3 to 23 characters, the game's rule, reference F6);
   BackSpace deletes; the name is checked: empty, too short, or already used by a character of the
   list shows a red message and **Create** stays greyed. Buttons **Create** and **Back**.
   The Marauder is picked at the start so the player can just type a name.
5. **Starting the game.** Play, or a successful Create, starts the game with that character: the class
   is the picked one, `Player.getName()` is the typed name (today the player has no name of its
   own, see the note in `Player`), the starting kit and the first area are what `ExileGame.initialize`
   does now. A created character is added to the list at once (level 1). While the title screen
   shows, no zone is loaded and no monster runs.
6. **Back to the list.** "Exit to Character Selection" in `EscapeMenu` is enabled and returns to the
   title screen with the same list (the list entry's level updated to the player's level). The
   zone's instances and the player are dropped; Play starts a fresh game (the loading of the saved
   state is S01, not here, and the summary must say so).
7. **Capture runs.** The existing scenarios must not start on the title screen: a capture run starts
   as before (straight into the zone) unless the scenario asks for the title screen
   (`CaptureScenario.startsOnTitleScreen()`, default false).

# Out of scope
- Saving or loading the character's items, skills, quests or position (S01); the list only holds
  name, class and level.
- Playable classes other than the Marauder (OD11); their sprites, their start kits and their rows in
  the creation screen's panel beyond the text and numbers.
- The league choice, "Hardcore" and "Solo self-found" options, the character's 3D scene on the deck
  of a ship, music and sound on the screen (S02, S03), the "Options" screen of the title (the key
  binding screen is not reachable from the title).
- Renaming a character, sorting options, more than one page of characters (the list scrolls).

# Acceptance criteria
- **AC1** `title_screen_list.png` (three characters in the list: "Karhor", "Dunmoss", "Brannoc",
  all Marauders): the title screen shows the game's name, the list with three rows sorted by name
  ("Brannoc", "Dunmoss", "Karhor"), each row with its name and "Level N Marauder", the selected row
  highlighted, and the buttons Play, Create, Delete, Exit Game. Text at least 28 px. No row, button
  or text overlaps another or leaves the screen.
- **AC2** `title_screen_create.png`: the creation screen with the Marauder picked and the name field
  holding "Karhor2": seven class entries in the order of Scope 4, the Marauder highlighted and
  the other six visibly greyed out; the Marauder's name, "Traits: Strength, Melee", the numbers
  "Strength 32, Dexterity 14, Intelligence 14" and the description from `T:characters` r0 wrapped in
  the panel; the Marauder's sprite beside the panel; Create enabled, Back enabled.
- **AC3** `notes.txt` of `title_screen_create` logs, for each of the seven classes, `class`,
  `selectable` (true only for Marauder), `traits`, `str/dex/int`, `description length` and
  `matches table row = true` (the description joined equals the `Description` of the row named in the
  reference, with the table's line breaks kept as paragraph breaks), and a simulated click on each
  of the six greyed classes with `picked after click = Marauder` for every one.
- **AC4** The name field's checks are logged for these inputs, with the message shown and
  `create enabled`: "" (empty: disabled), "Ab" (too short: disabled), "Karhor" when "Karhor" is in
  the list (already used: disabled, red message), "Karhor2" (enabled), a 24-character name (the
  24th character is not accepted, the field holds 23), "Bad%Name" (the % is not accepted, the field
  holds "BadName"), and BackSpace on "Karhor2" gives "Karhor".
- **AC5** `title_screen_flow` logs this sequence, each step with the scene name and the list: start
  on the title screen with an empty list (`scene = TitleScreen`, `characters = 0`, `Play enabled =
  false`, no `ZoneScene` made); Create pressed (`scene = CharacterCreationScreen`); the name "Exile1"
  typed and Create pressed (`scene = ZoneScene`, `player name = Exile1`, `player class = Marauder`,
  `list = [Exile1 (Marauder, level 1)]`, the area is The Twilight Strand); the Escape menu opened
  and "Exit to Character Selection" clicked (`scene = TitleScreen`, `button enabled = true` before
  the click, `zones alive = 0`); the list still holds Exile1; Play pressed with Exile1 selected
  (`scene = ZoneScene`, `player name = Exile1`, a fresh player: `inventory items` equal to the
  starting kit's); Delete pressed then No (`list size = 1`), Delete then Yes (`list size = 0`).
- **AC6** `title_screen_flow` also logs the list file after Create (`file exists = true`, its keys are
  exactly `name`, `class`, `level`) and that the files were written in the folder given by the
  capture property, not in the user's home (`home folder untouched = true`).
- **AC7** While the title screen shows, `notes.txt` logs `monsters updated = 0` and that the escape
  menu's "Exit to Character Selection" is enabled in a zone (it was disabled before this item).
- **AC8** Speed, measured in `title_screen_frame_time`: the average frame time over 300 updates on the
  title screen (three characters, the mouse moving over the rows) stays under 16.7 ms and no frame
  is over 50 ms; the same on the creation screen over 300 updates while typing a name. Both
  logged as average and slowest.
- **AC9** Earlier scenarios still run to their end without an exception (capture runs still start in
  the zone: Scope 7), including `escape_menu*` (their note about the greyed button now says enabled),
  `key_binding*` and the death screen ones.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `title_screen_list`: starts on the title screen (`startsOnTitleScreen`) with a temporary characters
  folder holding Karhor, Dunmoss and Brannoc (Marauders, levels 7, 3 and 12). Wait 10 updates, move
  the mouse onto the second row, shoot `title_screen_list.png`, log the rows, the buttons and their
  enabled flags and their boxes; stop.
- `title_screen_create`: starts on the title screen with Karhor in the list, presses Create, types
  "Karhor2", moves the mouse onto the Witch entry, waits 10 updates, shoots
  `title_screen_create.png`, logs AC3 and AC4 (typing the inputs one after another, clearing between
  them); stop.
- `title_screen_flow`: AC5, AC6, AC7 in one run with an empty temporary folder; shoots
  `title_screen_empty.png` (the empty list) and `title_screen_back.png` (after Exit to Character
  Selection, with the entry's level shown); stop.
- `title_screen_frame_time`: AC8.

# Allowed differences
- No 3D ship deck, no character models turning in the background: the project's flat dark background
  with the UI kit's panel stands in. The Marauder is a 2D sprite.
- The seven class entries can be names in a row or the kit's buttons; the game's own portrait art is
  not in the UI atlas (reference F3). A plain gold name is enough if the summary says so.
- Layout positions are the project's; the order and wording of the buttons follow the reference.
- The list file's folder and format are the project's (OD8).
