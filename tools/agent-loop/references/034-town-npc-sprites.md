# Reference: the town NPCs of Act 1 (Nessa, Tarkleigh, Bestel) in PoE 1

Status per row: **verified** (game data on this PC) or **unverified**. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Tarkleigh = `Metadata/NPC/Act1/Tarkleigh`, name "Tarkleigh", gender M, shop set `A1_Weapons` | verified | `lookup.py npcs Id==Metadata/NPC/Act1/Tarkleigh` (T:npcs r0) |
| F2 | Nessa = `Metadata/NPC/Act1/Nessa`, gender F, shop set `A1_Magic` | verified | `lookup.py npcs Id==Metadata/NPC/Act1/Nessa` (T:npcs r1) |
| F3 | Bestel = `Metadata/NPC/Act1/Bestel`, gender M, shop set `Village_Gamble` | verified | `lookup.py npcs Id==Metadata/NPC/Act1/Bestel` (T:npcs r2) |
| F4 | The Act 6 copies (`Act6/Tarkleigh` r190, `Act6/Bestel` r191, `Act6/Nessa…` r202–204) are other rows with the same names: not used here | verified | `lookup.py npcs Name=Nessa` |
| F5 | The game files hold `metadata/npc/act1/nessa.ao` + `.ot`, `tarkleigh.ao` + `.ot`, `bestel.ao` + `.ot`, and `tarkleighbow.ao` (a bow variant of Tarkleigh, no `.ot`) | verified | `poe_data_tools.exe -p 1 --steam "<install>" list "metadata/npc/act1/*"` |
| F6 | The `.ao` files' contents (model `.sm`/`.smd` path, skeleton, textures, animation names) were **not read** when this was written; they must be read by the implementer and noted in the summary | **unverified** | to be read |
| F7 | NPC animation names usually include an idle / stand clip, plus talking and gesture clips; which exact clip is the plain idle is **unverified** | **unverified** | to be read from the `.ao` |
| F8 | Look of the characters (wiki, from the game's art): Tarkleigh is the grey-bearded, armoured captain of the guard; Nessa is a woman in a worn dress or cloak who tends the stash/shop area; Bestel is a thin, hooded or ragged man, a former pirate / smuggler | **unverified** (from memory of the game; check against pictures) | poewiki.net `Tarkleigh`, `Nessa`, `Bestel` |
| F9 | Pipeline settings that already work in this project: 8 directions in `Facing` order (DOWN first), camera 45° above the ground, 80 px per metre, 1 frame kept of 3, loops for idle; skinned models via `smd_to_gltf.py` + `ast_tracks.py` (class skeletons need the version-12 reader, handled) | verified | TODO Open decisions, Phase 4 notes; `resources/poe/hillock/*.properties` |
| F10 | The current `Npc` draws the Marauder's idle sheet with a brown tint; the Dying Exile is the same figure turned a quarter round | verified | `src/Exile/Npc.java` |
| F11 | Marauder idle sheet = the size comparison (the player is a big muscular man) | verified | `resources/poe/marauder/marauder_idle_unarmed.properties` |

## What to look for in reference pictures
- Where they stand in Lioneye's Watch: the three of them stand idle, upright, arms at their sides or
  hands folded; no weapon drawn (Tarkleigh's bow, if it is a separate model, is not worn).
- Proportions relative to the player: normal human height; Nessa a bit shorter and slimmer than the Marauder.
- The name label over their heads: white, in the game's NPC style (already done in `Npc`).
- Silhouettes: three distinct outlines (Tarkleigh armoured and broad, Nessa slim with long hair or a
  cloak, Bestel lean and hunched).

## Search queries for gameplay screenshots
- `path of exile act 1 lioneye's watch nessa tarkleigh bestel screenshot`
- `poewiki Tarkleigh` / `poewiki Nessa` / `poewiki Bestel`
- `path of exile lioneye's watch town npcs`
- `poe 1 nessa npc model render`
