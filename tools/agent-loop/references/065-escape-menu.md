# Reference: the Escape menu (PoE 1)

Status of each fact: **verified** (game file / repo file) or **unverified** (with why). No game table holds the
menu's entries, layout or button art; the reviewers judge them from gameplay pictures.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Escape closes the topmost open window (inventory, character, passive tree, vendor, stash, NPC dialogue, options); with nothing open it opens the game menu | **unverified** (gameplay knowledge; not checked on the wiki or in a table) | https://www.poewiki.net/wiki/User_interface (page not read for this) |
| F2 | The game never pauses in single player, also while the menu is open: monsters keep moving and can kill the character. The game has a UI piece `PauseInstance` 600x70 and `NoPauseBuffFrame` 98x96 (buff frame shown while the game cannot be paused), both from other features | piece names verified; that they relate to the Escape menu is **unverified** | `cut_ui_piece.py --find "(Menu\|Escape\|Option\|Pause)"`, 2026-11-28 |
| F3 | Entries of the menu in the real game (as remembered): "Resume Game", "Options", "Support", "Exit to Character Selection", "Log Out" / "Exit to Login Screen", "Exit Game" (wording and which entries show depend on the version and on whether the player is in a town) | **unverified** | gameplay footage only |
| F4 | The project's four entries are the TODO's: Resume, Options, Exit to character selection, Exit game. "Options" opens the options window in the game; here it opens the existing key binding screen (`KeyBindingPanel`) | verified (TODO G03, repo) | TODO.md G03, `src/Exile/KeyBindingPanel.java` |
| F5 | Button pieces from the UI atlas: `ButtonGenericNormal` / `Hover` / `Pressed`, each `Left` 31x57, `Middle` 31x57, `Right` 30x57, already cut into `resources/poe/ui/hud` and used by `UiButton` and `DeathPanel`. No piece is named after the Escape menu. HUD menu button pieces exist: `MenuNormal` / `MenuHover` / `MenuPressed` 88x88 and `MenuSmall…` 68x68 (the round button that opens the menu in the real HUD), not needed here | verified (pieces exist); their use in the real menu **unverified** | `cut_ui_piece.py --find`, `src/Exile/UiButton.java` |
| F6 | Current Escape behaviour of this project: `ExileGame.update` stops the game on a new Escape press unless `ZoneScene.takeEscape()` returns true; `takeEscape` closes the orb in use, the vendor, buy, stash, talk, key binding, world and UI kit windows, but not the inventory, character panel or passive tree | verified (repo) | `src/Exile/ExileGame.java:113-122`, `src/Exile/ZoneScene.java:1936-1975` |
| F7 | The "Resurrect in Town" button on the death panel is shown greyed out until its target exists (precedent for the disabled "Exit to Character Selection") | verified (TODO B06, repo) | TODO.md B06, `src/Exile/DeathPanel.java` |
| F8 | The game's menu is a plain stone-framed list of buttons in the middle of the screen, over the running world; whether the world is dimmed behind it | **unverified** | gameplay footage only |

## What to look for in reference pictures
- That Escape with nothing open shows a short vertical list of buttons in the middle of the screen, and the world
  is still drawn around it (not hidden by a full-screen picture).
- The order of the entries and their wording; the button look (gold-edged, dark) and whether the list has a title.
- Whether the world is dimmed behind the menu, and whether monsters keep moving (a video shows this best).
- That one Escape press closes an open inventory or character panel instead of opening the menu.
- That the options window opened from the menu is separate from the menu (the menu is gone).

## Search queries for gameplay screenshots
- `path of exile 1 escape menu screenshot resume options exit to character selection`
- `path of exile esc menu logout exit game button list`
- `poe game menu options window escape key in game`
- YouTube: "Path of Exile how to log out to character selection" or "Path of Exile options menu settings";
  frames with `tools/agent-loop/video-frames.py` (write the video id and time used).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
