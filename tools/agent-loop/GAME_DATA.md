# Game data on this PC

Every agent in the loop reads this file. **Exact numbers come from the game's own files
first.** The web (poewiki, screenshots) is for what the UI looks like and for checking.
A value taken from the game data beats a wiki value; when they disagree, note both.

## Where things are
| What | Path / command |
|------|----------------|
| PoE 1 install folder (Steam) | `C:\Program Files (x86)\Steam\steamapps\common\Path of Exile` |
| Extraction workspace (outside the repo, not in git) | `C:\Projects\poe-extract` (`X` below) |
| PoE data tool | `X\tool\poe_data_tools.exe` (poe_data_tools CLI 2.2.1, https://github.com/adamthedash/poe_data_tools). Always `-p 1 --steam "C:\Program Files (x86)\Steam\steamapps\common\Path of Exile"`. PoE must be closed |
| Data tables already dumped (JSON, one array of rows per table) | `X\out\tables\data\<table>.datc64.json` (a few older ones are `.csv`) |
| UI atlas index (piece name → page + rectangle) | `X\out\ui\uiimages1.txt` |
| Dumped textures (atlas pages as PNG) | `X\out\art\art\textures\...` (lower-case paths) |
| Extracted raw files (meshes, maps, rooms, .ao/.ddt as JSON) | `X\out\raw`, `X\out\json\metadata\...`, `X\out\json\art\...` |

All commands below run from the repo root with the Bash tool. Write the script paths in
full (`C:/Projects/poe-extract/scripts/...`); they find their own data folders.

## Looking up numbers (read-only)
`lookup.py` prints matching rows of a dumped table, one JSON row per line, with `_row`
(the row index):
```
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py mods Id==MonsterRare2
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py monsterpacks WorldAreasKeys==1_1_1 --cols Id,MinCount,MaxCount
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py words Wordlist==MONSTER_PREFIX SpawnWeight_Tags=zombie --cols Text --limit 100
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py defaultmonsterstats DisplayLevel==1
```
`col==value` is an exact match (for references: one of the referenced Ids); `col=regex`
searches. References between tables show as `{"TableName": ..., "Id": ...}`: look the Id
up in that table. Spawn weights come as two parallel lists (`..._Tags` / `..._Values`);
a tag with weight 0 means "never on monsters with that tag".

A table that isn't dumped yet (the folder holds the ones listed below):
```
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py --dump <table> [<table> ...]
```
(names: `X\tool\poe_data_tools.exe -p 1 --steam "<install>" list "data/*.datc64"`).

Dumped so far: activeskills, ascendancy, baseitemtypes, characters, chests,
componentcharges, defaultmonsterstats, experiencelevels, flasks, gemeffects,
grantedeffects, grantedeffectsperlevel, grantedeffectstatsets,
grantedeffectstatsetsperlevel, itemvisualidentity, modfamily, mods, modtype,
monsterpackcounts, monsterpackentries, monsterpacks, monstertypes, monstervarieties,
packformation, packfrequencynames, packsizes, passiveskills,
passiveskillmasteryeffects, passiveskillmasterygroups, raremonsterlifescalingperlevel,
rarity, skillgems, stats, tags,
topologies, weapontypes, words, worldareas.

## Useful tables for Act 1 (names checked against this install)
- `worldareas`: areas (Twilight Strand = `Id` `1_1_1`, row 5, `AreaLevel` 1), connections.
- `monstervarieties` (`Name`, `LifeMultiplier`, `DamageMultiplier`, `ExperienceMultiplier`,
  `AttackSpeed`, `MovementSpeed`, `TagsKeys`), `monstertypes`, and `defaultmonsterstats`
  (per-level base life, damage, experience, armour, evasion).
- `rarity`: mod counts per rarity and colours. Rarity bonuses are `mods` rows
  `MonsterMagic1..11`, `MonsterRare1..12`, `MonsterUnique1..10`.
- `mods` (`Domain` MONSTER, `GenerationType` PREFIX/SUFFIX, `Level`, `Name`, `StatsKey1..8`
  with `Stat1Min..`, `SpawnWeight_TagsKeys`/`SpawnWeight_Values`), `modtype`, `stats`, `tags`.
- `monsterpacks` (`WorldAreasKeys`, `MinCount`/`MaxCount`, boss fields),
  `monsterpackentries` (`MonsterPacksKey`, `Weight`, `MonsterVarietiesKey`).
- `words`: name lists (`Wordlist` MONSTER_PREFIX / MONSTER_SUFFIX / MONSTER_TITLE, ITEM_PREFIX ...).
- `activeskills`, `grantedeffects`, `grantedeffectsperlevel`, `skillgems`: skill gems.
- `baseitemtypes`, `mods` (`Domain` ITEM): items and affixes.
- There is no `MonsterRarity` table. `raremonsterlifescalingperlevel` (`Level`, `Life`:
  33 at level 1 up to 100 at level 100) is an extra per-level life value for rares.

## Getting art into `resources/poe`
- **UI pieces** (frames, bars, buttons from the UI atlas):
  ```
  python -X utf8 C:/Projects/poe-extract/scripts/cut_ui_piece.py --find "EntityFrame(Rare|Magic)"
  python -X utf8 C:/Projects/poe-extract/scripts/cut_ui_piece.py resources/poe/ui/hud EntityFrameRareLeft EntityLifeBar
  ```
  `--find` lists piece names with their size; ignore the `4K/` and `Console/` copies (the
  game is drawn at 1920×1080, which matches the plain pieces). The second form writes one
  PNG per piece into the folder (it dumps the atlas page first if it's missing; PoE closed).
- **Other scripts in `C:\Projects\poe-extract\scripts`** (each prints its usage when run
  without arguments). Most need Blender or extra files, so leave them alone unless the spec
  asks for new models or maps:
  | Script | What it does |
  |--------|--------------|
  | `lookup.py` | rows of a dumped table (above) |
  | `cut_ui_piece.py` | cuts named UI atlas pieces to PNG (above) |
  | `export_tree_art.py <tree dir> <hud dir>` | the passive tree and XP bar UI pieces |
  | `export_tree_icons.py <resources dir>` | passive node icons |
  | `export_passive_tree.py` | passive tree, XP table and monster XP data files |
  | `export_areas.py <worldareas json> <act> <out.areas>` | an act's areas into the game's data file |
  | `overlay_to_map.py <screenshot> <out dir> <zone id>` | a zone map from a map-overlay screenshot |
  | `place_doodads.py <zone.map> <zone.properties> <sprites.txt> <doodads.ddt.json>` | places decorations on a zone |
  | `export_doodads.py`, `fmt_to_obj.py`, `preview_obj.py` | decoration meshes to .obj, and a preview |
  | `smd_to_gltf.py`, `ast_tracks.py` | skinned monster meshes and animations to glTF |
  | `make_sprites.py`, `render_frames.py` | a glTF animation into an 8-direction sprite sheet (Blender) |
  | `make_doodad_sprites.py`, `render_doodads.py` | decoration .obj files into sprites (Blender) |
  | `trim_sheet.py`, `splice_sheets.py` | crop / join sprite sheets |
  | `make_blend.py`, `blender_check.py` | Blender helpers for checking exports |

## Real gameplay frames (QA items, and any look that no wiki picture shows)
`python -X utf8 tools/agent-loop/video-frames.py search "<query>"` lists YouTube videos;
`video-frames.py frames <id> <start> <end> [every]` saves still frames of that part (PNG, cached
in `runs/.web-cache/video`) and prints their paths. Uses yt-dlp and ffmpeg (installed with winget).
PoE 1 footage of the same place only; write the video id and time of each frame you use.

## Rules for agents
- Run the tools read-only. Don't write into the game folder, and don't launch or
  inject into the running game client (no memory reading, no input automation).
- The tool reads the install's files; it needs PoE closed. If it fails with a lock
  error, use the already-dumped tables and say so.
- Copy only the values you need into `resources/` data files, and name the source table
  and row in a comment or in your summary.
- If something you need isn't in the tables, say so in your summary/verdict and fall back
  to the web, marking the values **unverified**.
