# Reference: the character panel (PoE 1)

Status: **verified** (data tables, the game's atlas) or **unverified**. Continues
`081-inventory-panel-vs-real-game.md` (same method). Nothing in the data tables gives the panel's layout.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The panel is made of the atlas pieces `PanelTitleBar` (970×124), `CharacterPanelBackdrop` (969×323), `InventoryTabSelected` / `InventoryTabUnSelected` (186×46), `HUDCharacterPanelNormal/Hover/Down` (47×45, the HUD button). | verified | `cut_ui_piece.py --find "CharacterPanel\|PanelTitleBar\|InventoryTab"`, run this session |
| F2 | Marauder's starting numbers: BaseMaxLife 38, BaseMaxMana 34, Strength 32, Dexterity 14, Intelligence 14. | verified | `lookup.py characters Id=Str/Str`, row 0, run this session |
| F3 | The real panel shows the character name and "Level N Class" in the header, Life / Mana lines, three attribute orbs (Strength red, Dexterity green, Intelligence blue), and tabs under the sheet listing stats (Offence, Defence, ...) with label left and value right; resist values are coloured (fire red, cold blue, lightning yellow, chaos purple). | **unverified** in detail (known from play, no frame read yet) | poewiki.net `Character_screen` (second source) |
| F4 | Exact tab names, their order, which lines each lists and the panel's pixel positions at 1080p. | **unverified** | to be read from frames |
| F5 | The panel opens with C and has a close X at the top right of the title bar. | **unverified** | frames |

## What to look for in reference pictures
- The panel's left/top edge on a 1920×1080 still, the title bar's text, the header lines, the orb positions.
- Tab names and order; the first and last stat line of each tab; colours of the resist values and of values
  better or worse than base.
- Whether label text is grey and value text white (or the other way round) and their size.

## Search queries for gameplay frames
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile character panel stats 1080p"`
- `... search "path of exile new character Marauder level 1 character screen"`
- `... search "path of exile act 1 Twilight Strand first minutes Marauder"`, then
  `frames <id> <start> <end> [every]`.
- `... search "path of exile defence offence tab character screen explained"`
- Web: poewiki.net/wiki/Character_screen.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- none yet.
