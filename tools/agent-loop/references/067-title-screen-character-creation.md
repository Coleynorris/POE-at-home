# Reference: the title screen and character creation (PoE 1)

Status of each fact: **verified** (game table / repo file) or **unverified** (with why). No game table holds the
screens' layout or art; the reviewers judge the look from gameplay pictures.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The seven classes and their start values: Marauder r0 (Str 32, Dex 14, Int 14), Witch r1 (14, 14, 32), Scion r2 (20, 20, 20), Ranger r3 (14, 32, 14), Duelist r4 (23, 23, 14), Shadow r5 (14, 23, 23), Templar r6 (23, 14, 23); all have `BaseMaxLife` 38 and `BaseMaxMana` 34 | verified | `lookup.py characters --cols Id,Name,BaseStrength,BaseDexterity,BaseIntelligence,BaseMaxLife,BaseMaxMana`, T:characters r0-6 |
| F2 | Each class has a `Description` (the exile's farewell from the judge, 3 paragraphs separated by a line holding one space) and a `TraitDescription`: Marauder "Traits: Strength, Melee"; Witch "Traits: Intelligence, Spells"; Scion "Traits: Strength, Dexterity, Intelligence"; Ranger "Traits: Dexterity, Ranged"; Duelist "Traits: Strength, Dexterity"; Shadow "Traits: Dexterity, Intelligence"; Templar "Traits: Strength, Intelligence". Marauder r0 text starts "Do you think you are savage enough to face the land of the damned, Marauder?" and ends "...an education in true savagery." | verified | T:characters r0-6, columns `Description`, `TraitDescription` |
| F3 | The UI atlas holds no class portrait, ship deck or title art (searched for `CharacterSelect`, `CharacterCreat`, `Login`, `Portrait`, `Marauder`, `Deck`): only `CharacterSelectBorder` 858x118 (a console-only piece, `Console/`) and Heist's `CharacterSelectRight` 300x400 (a league screen), neither fits. The real screen draws the classes as 3D characters on a ship deck; that scene is not reproducible here | piece names verified; that no other art exists is **unverified** (the `Art/Textures/Interface/Login` and `Art/Textures/Interface/CharacterSelect` folders were not listed) | `cut_ui_piece.py --find "(CharacterSelect\|CharacterCreat\|Title\|Login\|ClassSelect\|Ship\|Deck)"`, 2026-11-28 |
| F4 | Order of the classes on the creation screen of the real game: Marauder, Ranger, Witch, Duelist, Templar, Shadow, Scion (the Scion last, locked until Act 3 is finished in the real game). The table order (Marauder, Witch, Scion, Ranger, ...) is not the screen's order | **unverified** (gameplay memory; the project's `CharacterClass` enum already uses this order) | `src/Exile/CharacterClass.java`; check W:Character |
| F5 | Real flow: the game opens on a list of characters (name, level, class, league); Play enters the game; "Create" opens the creation screen where one class is picked, a name is typed, a league can be chosen, then "Create" starts a new character; "Delete" asks for confirmation. The project drops league, hardcore and solo options | **unverified** (gameplay memory; not read on the wiki) | W:Character_selection (page name unverified) |
| F6 | Character names: 3 to 23 characters; letters, apostrophe and hyphen; a name already used on the account is refused | **unverified** (remembered from the wiki; the exact allowed characters, and whether digits and spaces are allowed, are not confirmed; the spec allows digits and spaces to keep the test names simple) | W:Character (to check) |
| F7 | Marauder only until Act 1 is complete: the other six classes are shown greyed out | verified (decision) | TODO.md OD11, G05 |
| F8 | Exit to Character Selection in the Escape menu already exists as a greyed button, waiting for this screen | verified (repo) | `src/Exile/EscapeMenu.java` (`CHARACTER_SELECTION`), spec 065 |
| F9 | Save format: a basic JSON file per character in the user's home folder (the full save is S01) | verified (decision) | TODO.md OD8, S01 |
| F10 | UI kit parts available: `UiPanel`, `UiButton` (UI:`ButtonGeneric…` 31x57 pieces), `UiList` (scrolling list), `UiText` (wrapped text); text at least 28 px | verified (repo) | `src/Exile/UiPanel.java`, `UiButton.java`, `UiList.java`, `UiText.java`; TODO D01 |
| F11 | The engine has `Controller.keyTyped` but nothing in `Exile` reads typed text yet, so the name field needs a small typed-character queue | verified (repo) | `src/Engine/Controller.java:18` |

## What to look for in reference pictures
- The character list: one row per character with the name, the level and the class; the selected row
  highlighted; Play, Create and Delete buttons under or beside the list.
- The creation screen: all seven classes visible at once, the picked one named in large gold letters with
  its description text; the start Strength, Dexterity and Intelligence; the name field near the bottom;
  Create and Back buttons.
- That locked classes look clearly different (dark, dimmed) from the available ones.
- That the Delete confirmation names the character.

## Search queries for gameplay screenshots
- `path of exile character selection screen screenshot`
- `path of exile character creation screen classes marauder ranger witch`
- `path of exile 1 create character name league screen`
- YouTube: "Path of Exile how to create a character" or "Path of Exile character select screen"; frames with
  `tools/agent-loop/video-frames.py` (write the video id and time of each frame used).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
