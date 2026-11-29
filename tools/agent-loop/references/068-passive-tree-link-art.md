# Reference: passive tree links, class start art and attribute bubbles (PoE 1)

Status of each fact: **verified** (game data / atlas index of this PC) or **unverified**.
Game data wins over the wiki. Atlas index: `C:\Projects\poe-extract\out\ui\uiimages1.txt`
(search with `python -X utf8 C:/Projects/poe-extract/scripts/cut_ui_piece.py --find "<regex>"`).
Ignore the `4k/` and `Console/` copies (the project draws at 1920×1080).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A link between two nodes has three looks: **Normal** (not taken), **Intermediate** (one end taken, the other can be taken now) and **Active** (both ends taken). Each also has an Alt and a Blue variant (Blue = the path preview when hovering a node) | looks and names verified (pieces exist for all three, plus `…Blue`). **Unverified**: which exact link state the game gives Intermediate (from play: the strand next to a taken node, leading to the nodes you can buy next) | atlas pieces `PassiveSkillScreenLineNormal`, `…Intermediate`, `…Active`, `…LineNormalBlue`, `…LineIntermediateBlue`, `…LineActiveBlue` |
| F2 | Straight-link pieces: `PassiveSkillScreenLineNormal` / `…LineActive` / `…LineIntermediate`, each **64×43** atlas pixels (page `InGame/16.dds`); the Blue ones 64×43 too (`InGame/15.dds`, `16.dds`). Already cut here: `resources/poe/ui/tree/LineNormal.png`, `LineIntermediate.png`, `LineActive.png` (not used by the code yet). **Unverified**: how the game places them (repeated along the link, or stretched; 43 is the strand's thickness and 64 its repeat length is the likely reading: check the PNG) | sizes verified | `uiimages1.txt` |
| F3 | Curved links (two nodes on one ring of one group) use ring pictures: `PassiveSkillScreenCurvesNormal` (`InGame/4.dds`), `…CurvesIntermediate` (`1.dds`), `…CurvesActive` (`2.dds`), each **886×886**; Alt and Blue variants exist (`…NormalBlue`, `…IntermediateBlue`, `…ActiveBlue`). 886 px is about the diameter of the biggest orbit drawn (2 × 443); this project's `PassiveTree.ORBIT_RADII` = 82, 162, 335, 493, 662, 846. **Unverified**: that one picture is a full ring to be cropped to the arc, and how it scales to each radius (likely a ring at radius ≈ 443 scaled by radius/443; from play: arcs are drawn as the part of a ring between the two nodes) | sizes verified; use unverified | `uiimages1.txt`; code constant in `PassiveTree.java` |
| F4 | Class start art: `Classes/<Str\|Dex\|Int\|StrDex\|StrInt\|DexInt\|StrDexInt>/PassiveSkillScreenStartNodeBackground`, **629×579** each (own files, not in the atlas), and `PassiveSkillScreenStartNodeBackgroundInactive` 527×527 (`InGame/7.dds`) for the starts of the classes not played. Already cut: `resources/poe/ui/tree/StartNode_*.png` and `StartNodeBackgroundInactive.png`, drawn by `PassiveTreeScreen` line ~309. Marauder = `Str` (T:characters r0 attribute type, as used by `attributes(...)` in the code) | verified | `uiimages1.txt`; code |
| F5 | Attribute bubbles: in the real game's tree the player's own start shows three small coloured orbs in the middle of the medallion (red Strength, green Dexterity, blue Intelligence) with the player's current values; they change when gear or passives change the attributes (user, from play, 2026-11-19, in TODO G06). **No atlas piece for them was found** with searches for Strength, Dexterity, Intelligence, Attribute, Orb, Bubble, `PassiveSkillScreen…` (only `MasteryAttributesPattern`, unrelated, and the life/mana `Orb…` HUD pieces were returned). Their size, exact position and number font are **unverified**: they may be drawn by the client from other art. Draw simple discs if no art is found | existence verified from the user; art, layout unverified | TODO G06; atlas search |
| F6 | A "+10 to Strength" small node: `PassiveSkills` rows 426 (`strength771`), 428 (`strength773`), 429 (`strength774`), …, named "Strength", `Stat1Value` 10, stat key 575, icon `plusstrength.dds`. Several of them are near every class's start; the scenario can take any one (by tree data, not by id) | verified | `lookup.py passiveskills Name==Strength` |
| F7 | The player's totals (Strength, Dexterity, Intelligence) are base class values (Marauder 32 / 14 / 14, T:characters r0) plus items and passives, the same numbers as the character panel | base values verified (the project already logs them, spec 008) | T:characters r0 |
| F8 | Zoom steps in this project: `{0.05, 0.07, 0.1, 0.14, 0.2, 0.28, 0.38, 0.5}`, index 0–7 (`PassiveTreeScreen.ZOOMS`); node frames and links draw at the zoom's scale | code | `PassiveTreeScreen.java` line 35 |

## What to look for in reference pictures
- A link at medium zoom: a **thin textured strand** with a lighter core when taken (gold /
  orange-white glow), a dull dark-grey brown strand when not taken, and an in-between
  (half bright) strand for the ones you can take next.
- Whether links are straight between neighbours on different rings and rounded inside a ring.
- That links disappear **under** the node frames.
- The Marauder's start: the red medallion with the crest, its size relative to the nodes
  around it, and the three bubbles in the middle (their order, colours, number size).
- Whether the bubbles show only a number, or an icon too.

## Search queries for gameplay screenshots
- `path of exile passive skill tree marauder start screenshot`
- `poe 1 passive tree links allocated unallocated close up`
- `path of exile passive tree strength dexterity intelligence orbs start node`
- `reddit pathofexile passive tree scion start attributes middle`
- `path of exile passive tree 3.x marauder zoomed in`
- YouTube: "Path of Exile passive tree walkthrough marauder" (pause on the start node).
- Frames from video: `python -X utf8 tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end>`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
