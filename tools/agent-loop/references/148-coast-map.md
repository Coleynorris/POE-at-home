# Reference: The Coast (PoE 1, Act 1, `1_1_2`): its layout, doors, waypoint and packs

Each fact is **verified** (game data on this PC looked up with `lookup.py` by the planner on 2026-12-11, the user's own
capture, or the project's own files) or **unverified**. Game data wins over the wiki.

## Real pictures
- **The layout** (the one picture the map is traced from): the user's full-map overlay screenshot of The Coast,
  `C:\Projects\poe-extract\captures\1_1_2\overlay_1.png` (2560x1440, fully explored, taken 2026-12-09). The marked copy
  `overlay_1_marked.png` names the three doors (reading only, never as map input). Door pixels are in
  `captures\1_1_2\doors.txt`; read `captures\ACT1_ZONES.md` first. A small copy of the marked picture for a quick look:
  `tools\agent-loop\runs\.small\overlay_1_marked-0befc1d810.jpg` (1568 wide: multiply by 1.633 for real pixels).
- What the overlay shows (planner, read on the small copy and two full-size crops): a wide zone, long from left to
  right. The thin light-violet line is the walkable outline. A left lobe (the town door on its top edge), a large
  open middle with a big raised rocky island inside it (about x 1030-1470, y 560-850 real pixels: not walkable, the
  outline goes round it), a rocky ridge along the top, a curved ridge along the bottom (x about 980-1600, y 790-1030),
  and an eastern part with many small outlined rocks; the Mud Flats door at the top right corner and the Tidal Island
  door at the right edge further down. Small closed outlines inside the open ground are rocks and wrecks
  (obstacles).
- Not part of the zone and must not leak into the map: the buff icons at the top left (about x 50-330, y 10-100), the
  area info box at the top right ("The Coast / Monster Level: 2 ...", x about 2300-2560, y 50-220), the quest box
  "A Dirty Job (Optional)" (x about 2020-2560, y 260-390), the HUD globes, flasks and skill bar at the bottom
  (y > 1130). The quest box lies outside the outline, right of the Mud Flats door: a flood fill seeded inside the
  outline cannot reach it unless the outline has a gap there.
- **No gameplay video frame** of The Coast could be saved in this session: `video-frames.py frames` failed for
  `TxfpPUZxn8Y` ("[PoE] Act 1 The Coast Layout Explained") and `YQRlujJt5-Q` ("The Coast and Tidal Island") with a
  download error, and the frame folders on disk for them are empty. So the Coast's look on the ground (sand colour,
  light, decoration density) has **no reference found**: the spec keeps the Strand's beach look and leaves the look
  comparison out of scope.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:worldareas r6 `1_1_2`: Name "The Coast", Act 1, AreaLevel **2**, HasWaypoint **true**, IsTown false, Connections `1_1_town`, `1_1_3`, `1_1_2a`, LoadingScreens `Art/Textures/Interface/LoadingImages/Act1.dds`, Music null, EnvironmentsKey `1_2`, Bosses `Metadata/Monsters/Cannibal/CannibalFemaleBossWitch` (Fire Fury, B10) | verified | `lookup.py worldareas Id==1_1_2 --cols Id,Name,Act,AreaLevel,HasWaypoint,Connections_WorldAreasKeys,IsTown,LoadingScreens` and `--cols Id,Music,EnvironmentsKey,Bosses_MonsterVarietiesKeys` |
| F2 | T:worldareas r4 `1_1_town` "Lioneye's Watch": Connections `1_1_1`, `1_1_2` (the town's second exit leads to The Coast) | verified | `lookup.py worldareas Id==1_1_town --cols Id,Name,Connections_WorldAreasKeys` |
| F3 | The project's area line already agrees with F1: `1_1_2;The Coast;2;false;true;1_1_town,1_1_3,1_1_2a;-;Act1;1_1_town;false` (map `-`: not built) | verified | `resources/areas/act1.areas` line 9 |
| F4 | The doors (screenshot pixels, `doors.txt`; checked on two full-size crops): **town** (629, 727), on the left lobe's top edge, "arrival from town"; **Mud Flats** `1_1_3` (2011, 542), top right; **Tidal Island** `1_1_2a` (2118, 755), right edge, lower | verified (user's capture) | `captures\1_1_2\doors.txt`; crops `web-cache.py zoom overlay_1.png 500 600 300 250` and `1800 480 400 300` |
| F5 | The waypoint: the overlay's white circle icon at about **(1926, 624)**, on open ground about 110 px left of and 80 px below the Mud Flats door (ACT1_ZONES.md: "the waypoint, where there is one, shows as the white circle icon") | verified (planner, full-size crop `1800 480 400 300`: icon at crop (283, 325) / 2.25) | same crop |
| F6 | Music: T:music r6 `Act1_SandBeach`, SoundFile `Audio/Music/Act1_SandBeach/Act1_SandBeach.ogg`, the same file as r4 `Act1_TwilightStrand`; `resources/music.txt` already holds the line for `1_1_2` commented out (`#1_1_2;Act1_SandBeach;act1_twilight_strand.wav;true`) | verified | `lookup.py music --cols Id,SoundFile` (rows 4-6); `resources/music.txt` line 10 |
| F7 | Environment: T:environments r6 `1_2`, Base_ENVFile `Metadata/EnvironmentSettings/1_1_2_Night.env` (a night setting, as the Strand's). The `.env` file is not extracted on this PC, so its light colour is not read | verified (row); colour not read | `lookup.py environments Id==1_2` |
| F8 | Packs: T:monsterpacks r2 `Act1-CoastCrabs` 2-4, BossMonsterSpawnChance 80 (one large crab on top); r3 `Act1-ZombieDrowned` 3-4 (unknown_2 [100, 50]); r4 `Act1-SandspitterEmerge` 3-4; r637 `1_1_2-cannibalfire` 2-4 and r638 `1_1_2-bosspack` 6-8 are "placed" packs (spawn weight 0: fixed spots; cannibals and Fire Fury, M06/B10). The project already spawns r2, r3, r4 for `1_1_2` (`AreaPacks`, specs 131, 136, 140) | verified | `lookup.py monsterpacks WorldAreasKeys==1_1_2 --cols Id,MinCount,MaxCount,BossMonsterSpawnChance`; `lookup.py monsterpacks Id==Act1-ZombieDrowned --cols Id,MinCount,MaxCount,unknown_2`; `src/Exile/world/AreaPacks.java` |
| F9 | The Coast's Drowned: T:monstervarieties r1207 `Metadata/Monsters/ZombieDismember/ZombieDrowned1`, Name "Drowned", LifeMultiplier **108**, DamageMultiplier 180. Level 2 (T:defaultmonsterstats r1, DisplayLevel 2): MonsterLife **26**, Damage 5.56 | verified | `lookup.py monstervarieties Id==Metadata/Monsters/ZombieDismember/ZombieDrowned1 --cols Id,Name,LifeMultiplier,DamageMultiplier`; `lookup.py defaultmonsterstats DisplayLevel==2` |
| F10 | Scale (D16): The Twilight Strand and Lioneye's Watch use `tileSize=32`, `terrainScaleX=8.0`, `terrainScaleY=11.3`: one tile = 4 x 2.83 overlay pixels; one overlay pixel = 8.0 world px across and 11.3 world px down | verified | `resources/maps/twilight_strand.properties`, `lioneyes_watch.properties` lines 3-13 |
| F11 | Where a waypoint traveller arrives in this project: "where he left that area (or at its spawn), not at an entrance" (`ExileGame`, D08). In the game one arrives at the waypoint (W:Waypoint, **unverified** here); this spec does not change it | verified (code) | `src/Exile/ExileGame.java` lines 474-481 |
| F12 | The Tab map draws 6 px per tile around the player (`OverlayMap.PIXELS_PER_TILE`): 1920 / 6 = **320** tiles across, 1080 / 6 = **180** rows. The minimap shows about **67** tiles across (spec 125's measured value, spec-issues.md) | verified (code; 67 from spec 125's reviews) | `src/Exile/ui/OverlayMap.java` line 22 |

## Limits worked out
Overlay pixels to world pixels with F10: dx × 8.0, dy × 11.3; tiles = world / 32.

- **Map size** (AC1). The walkable outline spans about x 335-2172, y 163-1037 real pixels (read on the small copy,
  205-1330 × 100-635, × 1.633): 1837 / 4 = **459** columns, 874 / 2.832 = **309** rows, about the Strand's 455 x 300.
  With a crop margin: about 460-480 x 310-330. Limits **380-560** columns and **250-390** rows (about ±20 %).
- **Walkable share** (AC1): the outline fills roughly half its box, less the central rock island and the ridges:
  an estimate of 35-55 %. Limit **25-70 %**.
- **Distances between marks** (AC2), world px, from F4 and F5:
  - town door → waypoint: dx 1297 × 8 = 10376, dy −103 × 11.3 = −1164 → **10441**;
  - town door → Mud Flats door: 1382 × 8 = 11056, −185 × 11.3 = −2091 → **11252**;
  - waypoint → Mud Flats door: 85 × 8 = 680, −82 × 11.3 = −927 → **1150**;
  - waypoint → Tidal Island door: 192 × 8 = 1536, 131 × 11.3 = 1480 → **2133**;
  - Mud Flats door → Tidal Island door: 107 × 8 = 856, 213 × 11.3 = 2407 → **2555**.
  An exit's centre is the centre of its `E` tiles, which may sit one to four tiles (32-130 px) from the overlay's
  marker; on the shortest distance (1150) two such offsets make up to about 260 px = 23 %. Limit **±30 %** of each value.
- **Order** (AC2): x of the town exit < x of the waypoint < x of the Mud Flats exit < x of the Tidal Island exit
  (629 < 1926 < 2011 < 2118), and the Mud Flats exit lies above the Tidal Island exit (542 < 755).
- **Minimap shots** (AC6): the waypoint and the Mud Flats door are 680 / 32 = 21 columns and 927 / 32 = 29 rows apart;
  a player standing half way has each within 11 columns and 15 rows of the centre: inside the 67-tile minimap with
  room. The Tidal Island door is 48 columns and 46 rows from the waypoint (66 tiles): it gets its own minimap shot.
  The town door is 324 columns from the waypoint: its own shot too.
- **Tab map shot** (AC6): with the player on the waypoint, the Mud Flats door is at (+21, −29) tiles and the Tidal
  Island door at (+48, +46): inside the Tab map's ±160 columns and ±90 rows (F12). The town door (−324 columns) is not:
  it is listed from a second Tab shot at the arrival.
- **Arrival** (AC3): the arrival point must be next to the door the player came in by (ACT1_ZONES.md). Limit: feet
  within **250 px** of that exit's centre, the same bound for the town's new `entrance.1_1_2` (the Strand's
  `entrance.1_1_town` is 122 px from its gate's centre).
- **Pack sizes** (AC7): the project's rule (reference 131): planned size = MinCount + random(0 .. MaxCount − MinCount),
  +1 for a rare-led pack; a crab pack may get its one large crab on top (80 %). Normal packs: crabs 2-4, Drowned 3-4,
  Gravel Eaters 3-4; rare-led one more. Placed members may be fewer when a pack's centre is against a rock; specs 131
  and 136 allowed 90 % placed of planned, which holds on a zone of the Strand's size.
- **Sample life** (AC7): a normal Coast Drowned at level 2: 26 × 1.08 = 28.08 → **28** (magic × 2.48 → 70, rare × 4.90
  → 138; reference 131).
- **Speed** (AC8): The Twilight Strand is a map of the same size (455 x 300) with the same 22 packs an instance
  (`AreaInstance.PACK_COUNT`), and the town's spec 035 held the same limits (average under 16.7 ms, no frame over
  50 ms). The Coast has the same kind of content; a little room on the single frame: average under **16.7 ms** over
  300 updates, no frame over **60 ms** (the loading screen's frames not counted).

## What to look for
- In the overview: the overlay's shape (a left lobe with the town door, a wide middle with a big rock island, an east
  part with many small rocks, two doors on the right), not a rectangle.
- In play: beach ground at night, the Strand's beach decoration pieces on the sand, the waypoint stone on open ground
  near the north-east corner, the HUD's info line "Monster level: 2".
