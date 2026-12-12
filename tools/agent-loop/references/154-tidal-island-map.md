# Reference: The Tidal Island (PoE 1, Act 1, `1_1_2a`): its layout, its door and its packs

Each fact is **verified** (game data on this PC looked up with `lookup.py` by the planner on 2026-12-12, the user's own
capture, or the project's own files) or **unverified**. Game data wins over the wiki.

## Real pictures
- **The layout** (the one picture the map is traced from): the user's full-map overlay screenshot of The Tidal Island,
  `C:\Projects\poe-extract\captures\1_1_2a\overlay_1.png` (2560x1440, fully explored, taken 2026-12-09). The marked copy
  `overlay_1_marked.png` circles and names the one door (reading only, never as map input). Door pixel in
  `captures\1_1_2a\doors.txt`: **(995, 244) → `1_1_2` The Coast**, "only door; dead end (Hailrake, the medicine chest)".
  Read `captures\ACT1_ZONES.md` first.
- Pictures opened this session (made with `web-cache.py zoom`, in `tools/agent-loop/runs/.web-cache/view/`):
  - `zoom-88e168fb2e21f9819b8bd4f083bc89e1c93b88e8.jpg`: the whole marked overlay at half size (1280x720: multiply by
    **2** for real pixels);
  - `zoom-8ea79d887682a948f8a85b3e941b6875bc472dfe.jpg`: real pixels x 1000-1600, y 330-930 at ×1.5 (the island);
  - `zoom-183c03c37ef75637ca76facbc585bd03853377db.jpg`: real pixels x 850-1250, y 120-420 at ×2.25 (the door).
- What the overlay shows (planner, read on those three pictures; real pixels):
  - The thin light-violet line is the walkable outline. The zone is one irregular, roughly diamond-shaped body, about
    x **810-1870**, y **156-1010** (half-size copy: x 405-935, y 78-505).
  - **The door** (orange arch icon) at (995, 244), at the top left, on the outline among pale rocks. Below it the outline
    makes a small pocket (about x 988-1081, y 253-324) that opens downward through a neck about 30 px wide (about x
    1050-1081, y 329-387) into the main body.
  - **A big raised island** in the middle, grass and shrubs on pale rock, with its own closed violet outline: about x
    1080-1500, y 390-897 (an upper part about x 1200-1427, y 397-703 and a wider lower part about x 1087-1493, y
    703-890). It is not walkable: the outline goes round it.
  - Small closed outlines on the open sand east of the island (about x 1400-1520, y 380-630) are rocks; on the south-east
    edge, a wreck and a whale skeleton lie outside or on the outline.
  - The user's character (blue glow) stands at about (1180, 597), on the island's west outline.
- Not part of the zone and must not leak into the map: the buff icons at the top left (about x 10-390, y 10-110), the
  area info box at the top right ("The Tidal Island / Monster Level: 3 ...", about x 2310-2560, y 50-220), the quest box
  "A Dirty Job (Optional)" (about x 2020-2560, y 260-380), the HUD globes, flasks and skill bar at the bottom (y > 1130).
  All of them lie outside the outline's box.
- No gameplay video frame of The Tidal Island's ground was opened for this spec. The overlay's own background shows sand, the
  grassy rock island, a wreck and a whale skeleton, but under the overlay's darkening. So the island's look on the
  ground (sand colour, light, the island's grass, the skeleton) is out of scope ("no reference found" for a frame at
  play zoom). The spec keeps the Strand's beach look, as The Coast did (spec 148).

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:worldareas r7 `1_1_2a`: Name "The Tidal Island", Act 1, AreaLevel **3**, HasWaypoint **false**, IsTown false, Connections **`1_1_2`** only, LoadingScreens `Art/Textures/Interface/LoadingImages/Act1.dds`, Music null, EnvironmentsKey `1_2a`, Bosses `Metadata/Monsters/Cannibal/CannibalMaleBossHailrake` (Hailrake, B11) | verified | `lookup.py worldareas Id==1_1_2a --cols Id,Name,Act,AreaLevel,HasWaypoint,Connections_WorldAreasKeys,IsTown,LoadingScreens,Music,EnvironmentsKey,Bosses_MonsterVarietiesKeys` |
| F2 | The project's area line already agrees with F1 except the map: `1_1_2a;The Tidal Island;3;false;false;1_1_2;-;Act1;1_1_town;false` (map `-`: not built, so The Coast's exit to it says "(not built yet)") | verified | `resources/areas/act1.areas` line 10 |
| F3 | The Coast's side is ready: `the_coast.properties` has `exits=1_1_town,1_1_3,1_1_2a` and `entrance.1_1_2a=441,206`, west of the Tidal Island exit (centre tile (446.5, 209.7)); spec 148 checked that arrival within 250 px of that exit | verified | `resources/maps/the_coast.properties`; spec 148 AC2 |
| F4 | The door: overlay (995, 244) → `1_1_2` | verified (user's capture; checked on the door crop: icon at crop (325, 280) / 2.25 + (850, 120) = (994, 244)) | `captures\1_1_2a\doors.txt`; crop above |
| F5 | Music: T:music r7 `Act1_TidalIsland`, SoundFile `Audio/Music/Act1_SandBeach/Act1_SandBeach.ogg`, BankFile Music1.bank: the same file as the Strand's and the Coast's. `resources/music.txt` already has the line, commented out: `#1_1_2a;Act1_TidalIsland;act1_twilight_strand.wav;true` | verified | `lookup.py music Id==Act1_TidalIsland --cols Id,SoundFile,BankFile`; `resources/music.txt` |
| F6 | Environment: T:environments r8 `1_2a`, Base_ENVFile `Metadata/EnvironmentSettings/1_1_2a.env`, not extracted on this PC, so its light is not read | verified (row) | `lookup.py environments Id==1_2a` |
| F7 | Packs of the area (T:monsterpacks with `1_1_2a` in WorldAreasKeys): r2 `Act1-CoastCrabs` 2-4 (BossMonsterSpawnChance 80), r3 `Act1-ZombieDrowned` 3-4 (unknown_2 [100, 50]: 50 here), r6 `Act1-WaterElementalTidalCoast` 1-3, r8 `Act1-Cannibal` 3-4, r635 `1_1_2a-cannibalfire` 1-3 and r636 `1_1_2a-bosspack` 4-7 (placed). The project already makes r2 and r3 for `1_1_2a` (`AreaPacks`: `COAST_CRABS`, `coastDrowned(50)`); r6 (Tide Striders, M08), r8, r635, r636 (cannibals, Hailrake: M06, B11) are not made | verified | `lookup.py monsterpacks WorldAreasKeys==1_1_2a --cols Id,MinCount,MaxCount,BossMonsterSpawnChance,WorldAreasKeys`; `lookup.py monsterpacks Id==Act1-ZombieDrowned --cols Id,MinCount,MaxCount,unknown_2`; `src/Exile/world/AreaPacks.java` lines 89-92 |
| F8 | Level 3 monsters: T:defaultmonsterstats r2 (DisplayLevel 3): MonsterLife **31**, Damage 6.16, Accuracy 15. The Drowned: T:monstervarieties r1207 `ZombieDrowned1`, LifeMultiplier **108** | verified | `lookup.py defaultmonsterstats DisplayLevel==3`; `lookup.py monstervarieties Id==Metadata/Monsters/ZombieDismember/ZombieDrowned1 --cols Id,Name,LifeMultiplier` |
| F9 | Scale (D16), as The Coast: `tileSize=32`, `terrainScaleX=8.0`, `terrainScaleY=11.3`: one tile = 4 × 2.832 overlay pixels | verified | `resources/maps/the_coast.properties`, `twilight_strand.properties` |
| F10 | Tools: `overlay_to_map.py` takes `--crop X0 Y0 X1 Y1` (corners, not x y w h; spec 148's issue) and `--seed`, `--spawn` (required), `--margin`, `--close-gaps`, `--min-line`, `--cliff-size`, `--scale-x/-y`, `--tile`. The script marks one exit; `Exile.tools.MapDoorStamp` puts exits and `P` where wanted. The Coast's outline leaked under a door icon and was traced from a copy with a small grey patch over the icon (`the_coast.properties` comment) | verified | `overlay_to_map.py` usage (run without arguments); `src/Exile/tools/MapDoorStamp.java`; spec-issues 148 |
| F11 | The project: `AreaInstance` places **22** packs an instance, at least 50 px apart (`PACK_COUNT`, `PACK_SPACING`); spec 148 placed 247 decoration pieces on The Coast and walked 300 updates at 6.97 ms average, 9.65 ms slowest | verified (code; spec 148's notes `runs/20261211-235143-148-coast-map/attempt-1/screenshots/notes.txt`) | `src/Exile/world/AreaInstance.java` lines 32, 39 |
| F12 | The Tab map draws 6 px per tile: ±160 columns and ±90 rows around the player; the minimap shows about 67 tiles across | verified (code; spec 148 F12) | `src/Exile/ui/OverlayMap.java` |

## Limits worked out
Overlay pixels to tiles with F9: column = (x − crop x0) / 4, row = (y − crop y0) / 2.832 (the script's own offset
may add its margin; the scenario logs the formula it used).

- **Map size** (AC1). The outline spans x 810-1870, y 156-1010: 1060 / 4 = **265** columns, 854 / 2.832 = **302** rows.
  With a crop of about 50 px around it (e.g. `--crop 760 110 1920 1060`): 1160 / 4 = 290 columns, 950 / 2.832 = 335
  rows. Limits **210-370** columns and **240-420** rows (about ±25 % around the cropped size).
- **Walkable share** (AC1): the outline's body is roughly a diamond, about half its box: 0.5 × 1060 × 854 = 452 600
  overlay px²; less the island (about 420 × 500 filled to 60 % = 126 000): about 326 600, over a crop of 1160 × 950 =
  1 102 000: **30 %**. Limits **15-50 %**.
- **Probes** (AC1), real overlay pixels, each well inside its region:
  - island (not walkable): **(1300, 530)** (the island's upper part spans x 1200-1427 there: ≥ 25 columns from its
    edges) and **(1267, 797)** (lower part x 1087-1493, y 703-890: ≥ 30 rows from its edges);
  - open sand (walkable): **(1100, 420)** west of the island (the island's edge at about x 1193, the outer outline at
    about x 980 on that row: ≥ 23 columns from each) and **(1560, 600)** east of it (the nearest outlined rock at about
    x 1507, the outer outline at about x 1810: ≥ 13 columns).
  A probe counts when its tile and its 8 neighbours are all walkable (or all not walkable).
- **Door** (AC2): (995, 244) with crop (760, 110) → column 58.75, row 47.3. `MapDoorStamp` puts the exit on the floor tile
  nearest the point and the tiles within its radius; spec 148's exits sat 1 to 4 tiles from their icons. Limit: exit
  centre within **6 tiles** of the door's tile (≈ 50 % room).
- **Arrival** (AC2, AC3): next to the door (ACT1_ZONES.md); feet within **250 px** of the exit's centre, as spec 148.
  The Coast's arrival from the island (F3) is about √(176² + 118²) = **212 px** from the Coast's Tidal Island exit: under
  250.
- **Tab map shot** (AC5): player at (1100, 420): the door is (995 − 1100) / 4 = −26 columns and (244 − 420) / 2.832 =
  −62 rows away, inside ±160 / ±90. At the west sand probe the door would be −101 rows away (outside), so the Tab shot
  uses (1100, 420).
- **Packs** (AC6): planned size = MinCount + random(0 .. MaxCount − MinCount), +1 for a rare-led pack, + the large crab
  (80 %) for crabs: crabs 2-4, Drowned 3-4 (spec 148). Placed ≥ 90 % of planned over 5 instances, as spec 148 (the map
  holds about 290 × 335 × 0.30 ≈ 29 000 walkable tiles for 22 packs 50 px apart: room enough).
- **Sample life** (AC6): a normal Tidal Island Drowned at level 3: 31 × 1.08 = 33.48 → **33**.
- **Decoration** (AC7): The Coast got 247 pieces on about 482 × 320 tiles; the island's walkable part is about 45 % of
  the Coast's, so about 110. Limit **at least 40**.
- **Speed** (AC7): the same content as The Coast on a smaller map; spec 148's limits: average under **16.7 ms** over 300
  updates, no frame over **60 ms** (loading frames not counted).

## What to look for
- In the overview: one irregular body, a big closed hole (the island) in the middle, a small pocket at the top left
  with the door, opening down into the body; small rock holes east of the island. Not a rectangle.
- In play: beach ground at night, the Strand's beach pieces on the sand, the exit's default drawing at the top left
  with its label "The Coast", the HUD's info line "Monster level: 3".

## Search queries used
- None for the layout (the user's overlay is the source). M06's torch flame was looked for first (this session:
  `video-frames.py search "path of exile fire fury coast cannibals"`, `"path of exile act 1 the coast cannibal fire
  eater"`; frames `Aa77oOxjd2I/10-36-2/f005.jpg`, `f011.jpg`, `u6hGjcnwU4M/0-99-5/f001.jpg` opened: no burning torch can be
  told apart), so M06 had no slice to take and this item came next.
- `video-frames.py search "path of exile fire fury coast cannibals"` found `4qiKj8BtEXA` ("Path of Exile Part 3 Tidal
  Coast!"); `video-frames.py frames 4qiKj8BtEXA 0 1600 60` saved 27 frames in
  `tools/agent-loop/runs/.web-cache/video/4qiKj8BtEXA/0-1600-60/`. Opened: `f010.jpg` (t = 540 s, "Travel to The Tidal
  Island", a sand path at night), `f014.jpg` (t = 780 s) and `f016.jpg` (t = 900 s): sunlit sand, grass tufts, the sea's
  edge and dead cannibals, after the medicine chest ("Travel to Lioneye's Watch"), so probably The Tidal Island
  (**unverified**: no area name on screen). They come from an old version of the game (daylight, an old HUD), so they
  are not used for any criterion; they show no burning torch either.
