# Reference: the HUD of PoE 1 (globes, flasks, skills, XP bar, minimap, buffs, ground labels)

Status of each fact: **verified** (game file or measured from a real picture) or **unverified**.
Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Real picture of the HUD, 2560×1440: `C:\Projects\poe-extract\HUD screenshot.png`. Scale ×0.75 for 1920×1080. | verified | file on this PC |
| F2 | In that picture (scaled to 1920×1080, by eye, ±5 px): life globe centre about (110, 970), mana globe centre about (1776, 970), globe diameter about 230. Left frame spans x 0 to about 560 and the right about 1350 to 1920 along the bottom. **UNVERIFIED** to the pixel | unverified | measured by eye from the picture |
| F3 | Five flask slots in arches right of the life globe; their key digits 1 to 5 sit under each slot at about y 1062 (1080p). Digit x about 313, 360, 405, 452, 498 | unverified | by eye from the picture |
| F4 | Bottom-row skill slots at about x 1411 to 1690, y 950 to 1005; the second row (Q W E R T) under it, y 1010 to 1062; key letters under the slots. Mouse buttons show as small icons on the first slots | unverified | by eye from the picture |
| F5 | Minimap square top right, about x 1644 to 1912, y 8 to 278 (1080p); the quest tracker sits right under it, name in gold small caps (y about 307) and the objective in white (y about 327), with an exclamation icon at the right when updated | unverified | by eye from the picture |
| F6 | XP bar: a thin ribbon along the bottom between the two frames with tick marks | verified (piece) | UI atlas `ExperienceBarBackground` 137×36 atlas px; position unverified |
| F7 | UI pieces (atlas px): `MainLeft` 899×329, `MainRight` 924×329, `OrbLifeBackground`/`Content`/`Foreground` 314×314, `CornerMapBackground` 401×401, `BuffNumber` 83×27 (plain ones, not `4K/`). The project draws the HUD at 62.5 % | verified | `C:\Projects\poe-extract\out\ui\uiimages1.txt` (`cut_ui_piece.py --find`) |
| F8 | Item label colours in PoE 1: normal white `#C8C8C8`, magic blue `#8888FF`, rare yellow `#FFFF77`, unique brown-orange `#AF6025`, currency and gems tan/teal (currency `#AA9E82`, gem `#1BA29B`), quest item green `#4AE63A`. Ground labels have a black translucent box and a thin coloured edge; text is a small-caps-less serif (Fontin) at about 16 to 18 px at 1080p. | unverified (colours from the wiki's item pages and memory; check against frames) | W:Item_rarity; frames |
| F9 | Ground labels stack: overlapping labels are pushed apart vertically so each stays readable (the "Alt" key shows all labels; the default shows all too) | unverified | gameplay |
| F10 | Buff and debuff icons sit at the top left, an icon with the seconds left under it; debuffs have a red frame | verified in B09's notes; position unverified | TODO B09 |
| F11 | The game also has a Shop button, "i" (info) button, Menu button, a party list at the left and small social buttons at the far left: not in this project | verified | picture F1 |

## What to look for in reference pictures
- **Globes:** the glass ring and the statue figure beside it; the liquid has a flat horizontal top
  with a bright line; empty globe is dark glass.
- **Flasks:** liquid inside the tube drops as charges are used; dark when empty; digits below.
- **Skill bar:** slots with the skill icon, a dark sweep for cooldown, a blue tint when mana is short.
- **XP bar:** thin; fills left to right; tick marks every 10 %.
- **Labels:** font, box darkness, edge colour, gap above the item, overlap handling.
- Ignore the world's lighting, party list, chat, league features.

## Search queries for gameplay screenshots
- `path of exile 3.x hud 1080p twilight strand gameplay`
- `path of exile ground item labels rare unique currency drop`
- `path of exile act 1 marauder hud flasks skills`
- `poewiki User_interface` (the HUD diagram), `poewiki Item_filter` (label colours)
- then `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` and
  `frames <id> <start> <end> [every]`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
