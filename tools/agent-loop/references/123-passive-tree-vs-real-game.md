# Reference: the passive skill tree screen (PoE 1)

Status: **verified** (game data rows and atlas piece names, looked up this session) or **unverified**.
Continues `122-npc-talk-vs-real-game.md` (same method). No data table gives a window's layout.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Node frames are atlas pieces: `PassiveSkillScreenPassiveFrameNormal / CanAllocate / Active`, `PassiveSkillScreenNotableFrameNormal / CanAllocate / Active`, `PassiveSkillScreenKeystoneFrameNormal / CanAllocate / Active`. The `...Alt`, `Abyss/`, `AtlasScreen/`, `Blight/`, `BreachLeague/` and `PassiveMastery/` copies belong to other screens or league content: not used. The plain pieces' sizes are to be read with `cut_ui_piece.py --find "PassiveSkillScreen(Passive\|Notable\|Keystone)Frame"` (the Abyss copies are 218x222 for keystones and 152x153 for notables, which gives the likely order of size, not the plain sizes). | names verified; plain sizes to be read | `cut_ui_piece.py --find`, run this session |
| F2 | The points bar picture is `PassiveSkillScreenPointsBackground`, 345x49 (the `...Blue` copy is the atlas tree's: not used). | verified | `cut_ui_piece.py --find "PointsBackground"`, run this session |
| F3 | The game's strings: `HUDPassivePoint` "{0} Passive Skill Point available" (clientstrings r126), `HUDPassivePoints` "{0} Passive Skill Points available" (r127), `PassiveTreeRefundLeft` "{0} Refund Point Left" (r133), `PassiveTreeRefundsLeft` "{0} Refund Points Left" (r134), `PassiveInfoTotal` "{0} total Passive Skill Points ({1} allocated)" (r4). Whether the tree screen's bar uses the `HUD...` strings, and its colour, is **unverified** until a frame shows it. | strings verified; use unverified | `lookup.py clientstrings Text="(passive skill point\|refund point)"`, run this session |
| F4 | The tooltip separator is `PassiveSkillScreenPassivePopupSeparator`. No popup body piece for the plain tree was found (only `PassiveMastery/MasteryPassivePopupFrame...`, mastery screens: not used), so the drawn body fill stays. | verified (names) | `cut_ui_piece.py --find "PassivePopup"`, run this session |
| F5 | Rows to check tooltips against: Thick Skin (notable, `IsNotable` true, T:passiveskills r734, stats [125, 622]); Resolute Technique (keystone, `IsKeystone` true, T:passiveskills r712, stats [2872]). | verified | `lookup.py passiveskills Name="Thick Skin"` and `Name="Resolute Technique"`, run this session |
| F6 | Frame-to-icon ratios per node kind, the bar's place (top centre; the project has `BAR_TOP` 18), the tooltip's width, its colours (the project: blue stat lines, gold title) and the footer wording are **unverified**: the project's values come from earlier guesses. | **unverified** | to be read from frames |
| F7 | The project's start-class bubbles (red Strength, green Dexterity, blue Intelligence, `BUBBLES`) sit over the class's start node. Whether the real game draws such bubbles is **unverified**; if no frame shows them, say so in the differences. | **unverified** | to be read from frames |

## What to look for in reference pictures
- The top of the screen: the points bar (text, colour, the piece behind it) and anything under it (refund line).
- Node frames: round for small nodes, bigger for notables, biggest for keystones; the ratio frame / icon.
  Allocated nodes bright, "can allocate" nodes with a lighter rim, the others dim.
- A hovered notable: the tooltip's title colour, the separator, stat line colours, the footer wording, and
  where the tooltip sits relative to the node.
- The start node of the class (art `StartNode_*`) and any coloured bubbles.

## Search queries for gameplay frames
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile passive skill tree marauder start 1080p"`
- `... search "path of exile how to use passive skill tree allocate points refund tutorial"`
- `... search "path of exile marauder passive tree first notables Thick Skin Resolute Technique"`, then
  `frames <id> <start> <end> [every]`.
- Web: poewiki.net/wiki/Passive_skill, poewiki.net/wiki/Passive_skill_tree (screenshots).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- none yet.
