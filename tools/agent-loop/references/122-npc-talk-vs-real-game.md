# Reference: the NPC talk window (PoE 1)

Status: **verified** (atlas piece sizes, the project's own constants) or **unverified**.
Continues `121-world-panel-vs-real-game.md` (same method). No data table gives a window's layout.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The talk window is built from atlas pieces: `NPCMenuBar` 396x71, `NPCMenuBarWide` 642x71, `NPCMenuBarLeft` / `NPCMenuBarRight` 120x68, `NPCMenuBarMiddle` 70x68, `NPCSpeechBar` 751x71, `NPCTextFade` 688x64, `NPCDivider` 257x4. The `NPCMaster...` pieces (101x71 / 78x71 / 751x71) are the master (Hideout craftsman) variant: not used. | verified | `cut_ui_piece.py --find "NPC"`, run this session (ignore `4K/`, `Console/`, league copies) |
| F2 | The project draws the window at 0.68 of the atlas size (`NpcTalkPanel.PICTURE_SCALE`): the narrow bar is 396 x 0.68 = 269 px wide, 71 x 0.68 = 48 px high; the speech bar 751 x 0.68 = 511 px; the divider 175 px. | verified (project constants) | `NpcTalkPanel.java` |
| F3 | The window hangs at the top centre of the screen: centre x 960; the top edge is `NpcTalkPanel.TOP` = 100 in the project. Whether the real one is at y about 150 or hangs from the top edge is **unverified** (the project's own comment says so). | **unverified** | to be read from frames |
| F4 | The option rows of a town NPC are, in order, the NPC's talk options (quest dialogues), then the shop rows and "Goodbye" last. The exact labels and whether a bar is wide for a long label are **unverified** until a frame shows them. | **unverified** | to be read from frames |
| F5 | In the speech window the option's title sits on `NPCSpeechBar`, the text under it on the `NPCTextFade` backing, then a "Continue" row and a "Goodbye" row. The strings "Continue" and "Goodbye" were not found as whole-text rows in `clientstrings` (searched this session), so their wording is **unverified** and comes from frames. | **unverified** | `lookup.py clientstrings Text=~"^(Goodbye\|Continue)$"`: no row |
| F6 | A quest option carries a gold marker in front of its label in the project (`MARKER_GOLD`); whether the real game draws a marker, its look and colour is **unverified**. | **unverified** | to be read from frames |
| F7 | The window's body (dark see-through fill, bronze rim) is the project's own: the atlas list above has no body piece. Whether the real window has a body behind the bars is **unverified**. | **unverified** | to be read from frames |

## What to look for in reference pictures
- The window's left, right and top edge on a 1920x1080 still; the title bar (NPC name, text colour, size).
- The option bars: how many, their width (narrow or wide), the gap and the divider between them, label
  colour, the hovered row's look, the quest marker.
- The speech window: the title bar, the text's colour, size, line count and width, the fade behind it, the
  scrollbar when the text is long, the "Continue" / "Goodbye" rows.
- Whether anything is drawn behind the bars (a body or none).

## Search queries for gameplay frames
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile act 1 Tarkleigh Nessa dialogue Lioneye's Watch 1080p"`
- `... search "path of exile act 1 Nessa vendor purchase items first talk"`
- `... search "path of exile Bestel Tarkleigh quest dialogue Enemy at the Gate"`, then `frames <id> <start> <end> [every]`.
- Web: poewiki.net/wiki/Nessa, poewiki.net/wiki/Tarkleigh, poewiki.net/wiki/Bestel (NPC screenshots).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- none yet.
