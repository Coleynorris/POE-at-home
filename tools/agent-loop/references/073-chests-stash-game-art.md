# Reference: the Large Chest and the town stash (PoE 1)

Status of each fact: **verified** (with the game table or file it came from) or
**unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Strand's Large Chest is the chests row `Metadata/Chests/CopperChestEpic3`, name "Large Chest" | verified | `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py chests "Id==Metadata/Chests/CopperChestEpic3"` → `_row` 39 |
| F2 | Its animated object file is `Metadata/Chests/CopperChests/CopperChestEpic3.ao` (the `.ao` names the mesh, texture and animations; open it in `C:\Projects\poe-extract\out` after unpacking it with `poe_data_tools`) | verified (path), **unverified** (contents: not opened yet) | T:chests r39 `AOFiles`; `out/all_files.txt` line 2063734 |
| F3 | Other copper chests (`CopperChest1` r36, `CopperChest2` r37, `CopperChest3` r38) share the `CopperChests` folder: their art may help if the Large Chest's mesh is shared | verified (rows), **unverified** (shared mesh) | T:chests r36-r38 |
| F4 | The town stash is the object `Metadata/MiscellaneousObjects/Stash.ot` (skins such as `StashSkins/WendigoStash.ot` replace its look; the base one is the plain stash). Its model path is **unverified**: read the `.ot` and the `.ao` it points to. `art/models/terrain/foresttown/stash_chest.fmt` exists but is the Act 1 forest-town chest and may not be Lioneye's Watch's | path verified, model **unverified** | `out/all_files.txt` line 1912464 (`stash.ot`), line 2497038 (`stash_chest.fmt`) |
| F5 | The stash rows `Metadata/Chests/QuestChests/Victario/Stash1-3` (T:chests r193-195) are Act 3 quest chests, not the town stash: do not use them | verified | T:chests r193-r195 (`Id`, `AOFiles` victariostash_01.ao) |
| F6 | The barrel was rendered from `Art/Models/Chests/Barrels/Barrel1old` with `make_sprites.py` at 80 px per metre, camera 45° above the ground, first frame of its "open" animation = standing, last = broken. Use the same settings so the chests have the same scale | verified (this project's `Container.java` comments, specs 023) | `src/Exile/Container.java` |
| F7 | A closed chest is clicked to open; its lid swings up and its items drop beside it (PoE 1 behaviour; a chest opens once) | verified from play, in spec 023 | W:Chest |
| F8 | Real size: a Large Chest is about as wide as two players' shoulders (roughly 1.2 to 1.5 m) and as tall as the character's hip. **Unverified**: compare with a frame, and read the real size from the mesh bounds | **unverified** | gameplay video |
| F9 | In Lioneye's Watch the stash is a large closed wooden chest with iron fittings next to the town's gate wall; its look at the hover is brighter with the name "Stash" (this project's existing hover is already a decision) | **unverified** (look) | gameplay video |

## What to look for in reference pictures
- Which side of the chest faces the camera (the front with the lock), the angle of its top
  face, the shape of the lid (rounded or flat), the metal bands and their colour, how dark
  the wood is in a lit beach zone vs. the dim town.
- Open chest: how far the lid is thrown back, the dark inside, whether it stays open.
- The stash: its size beside a standing NPC or the player, whether it stands against a wall,
  and the brighter hover look.
- The ground shadow under both, and whether the sprite's base sits on the floor.

## Search queries for gameplay screenshots
- `path of exile twilight strand large chest`
- `path of exile act 1 beach chest support gem`
- `path of exile lioneye's watch stash`
- `poe lioneye's watch town stash screenshot`
- `path of exile large chest open loot drop`
- YouTube: "Path of Exile Act 1 Twilight Strand speedrun" (the chest is half way along the beach); "Path of Exile Lioneye's Watch town" (the stash by the wall).
- Use `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` then `frames <id> <start> <end>`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
