# Reference: the Kelp Crab and the Shore Crab of The Coast

Status: **verified** (game data table/file, looked up on 2026-12-11 by the planner) or **unverified**. Game data
wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Kelp Crab: T:monstervarieties r6586 `Metadata/Monsters/CrabMonsters/CrabKelpCoast`, Name "Kelp Crab", ModelSizeMultiplier **100**, ObjectSize 3, LifeMultiplier 85, MovementSpeed 29, AO `Metadata/Monsters/CrabMonsters/CrabKelp.ao`, ACT `.../CrabKelp.act`. Shore Crab: r6587 `.../CrabNimbleCoast`, Name "Shore Crab", ModelSizeMultiplier **100**, ObjectSize 3, LifeMultiplier 78, MovementSpeed 29, AO `.../CrabNimble.ao`, ACT `.../CrabNimble.act`. Both base type `Metadata/Monsters/CrabMonsters/CrabMonsters` | verified | `lookup.py monstervarieties "Name=^(Kelp\|Shore\|Coconut\|Spider) Crab$" --cols Id,Name,BaseMonsterTypeIndex,ModelSizeMultiplier,ObjectSize,AOFiles,ACTFiles,LifeMultiplier,MovementSpeed` |
| F2 | Where they appear: T:monsterpackentries r4992 (Kelp) and r4993 (Shore), weight 10 each, in pack `Act1-CoastCrabs` (with the Savage Crabs r4990 weight 50, r4991 weight 20, and Coconut r4994 / Spider r4995, weight 10 each); also `Act1-CrabCoastCavern` r5064 / r5065 and `1_1_4_0-bosspack` r18 / r19 | verified | `lookup.py monsterpackentries "MonsterPacksKey==Act1-CoastCrabs"`; `... "MonsterVarietiesKey=CrabMonsters/Crab(Kelp\|Nimble\|Coconut\|Spider)Coast"` |
| F3 | Rows left out: r6578 / r6584 (Coconut / Spider, not the Coast rows), r6588 Coconut Crab and r6589 Spider Crab (the next slice of M02), r6590 `CrabCoconutEmerge`, r10816-10818 (Deepwater league), every `...Bleached` `.ao` and `bestiary` / `bleached` mesh | verified | same lookup; `C:\Projects\poe-extract\out\all_files.txt` lines 1909544-1909561, 2720549-2720587 |
| F4 | The `.ao` files (extracted by the planner to `C:\Projects\poe-extract\out\m02_smallcrabs\metadata\monsters\crabmonsters\`): `crabkelp.ao` line 10 `metadata = "Art/Models/Pet/CRAB-Kelp/rig.amd"`, line 50 `skeleton = ".../CRAB-Kelp/rig.ast"`, line 79 `skin = ".../CRAB-Kelp/kelpCrab.sm"`; `crabnimble.ao` line 10 `.../CRAB-Nimble/rig.amd`, line 46 `.../CRAB-Nimble/rig.ast`, line 57 `.../CRAB-Nimble/nimbleSprayCrab.sm`. Neither sets a scale (no `scale` line in either file). Each crab has its **own** mesh and rig: two separate renders, not one mesh at two scales | verified | the extracted files (Grep `skin =\|skeleton =\|metadata =\|scale`) |
| F5 | Meshes: `kelpcrab.sm` → `SkinnedMeshData "Art/Models/Pet/CRAB-Kelp/rig_4ced6757.smd"`, 1 material `Art/Textures/Pet/Crabs/KelpcrabcKelpcrab_nomalnKelpcrab_specolars.mat`, BoundingBox -39.59 -39.83 -45.13 to 39.59 39.83 0.95 (79.2 × 79.7 wide, 46.1 high, game units). `nimblespraycrab.sm` → `.../CRAB-Nimble/rig_a5c5c2c1.smd`, 1 material `Art/Textures/Pet/Crabs/NimblespraycrabcNS.mat`, BoundingBox -66.75 -34.67 -36.85 to 66.75 34.67 1.33 (133.5 × 69.3 wide, 38.2 high). The `.smd`, `rig.ast` and textures are not extracted yet (the implementer extracts them) | verified | `C:\Projects\poe-extract\out\m02_smallcrabs\art\models\pet\crab-kelp\kelpcrab.sm`, `...\crab-nimble\nimblespraycrab.sm` |
| F6 | Clips (`.act` → `.amd`, ms, loop/once): Kelp `idle_01` 2000 loop, `run_01` 1000 loop, `attack_01` 1000 once, `flinch_01` 700 once, `death_01` 1300 once; Shore `idle_01` 2000 loop, `run_01` 800 loop, `attack_01` 1000 once, `flinch_01` 700 once, `death_01` 1200 once. Both `.act`: Idle = idle_01, Melee = attack_01, TakeHit = flinch_01, Run = run_01, Death = death_01 (also taunt_01 and emerge_01, not used here) | verified | `crabkelp.act`, `crabnimble.act`, `art\models\pet\crab-kelp\rig.amd`, `...\crab-nimble\rig.amd` (extracted) |
| F7 | Scale: `make_sprites.py --pixels-per-metre` (default 80, the project's scale; `render_frames.py` reads game units as centimetres). ModelSizeMultiplier 100 = the model's own size, so both crabs render at **80** px per metre, the Drowned's and the Sand Spitter's scale. That the multiplier is a percentage of the model's size is the table's meaning, **unverified** on screen | verified (script); reading unverified | `C:\Projects\poe-extract\scripts\make_sprites.py` lines 6, 17, 42 |
| F8 | Heights already in the project (spec 037, accepted): Drowned walk 124 px, Marauder idle 107 px, Sand Spitter (ModelSize 100) 73 px | verified (logged) | spec 037 `notes.txt` (`runs/20261127-001746-037-sand-spitter-sprites/attempt-1/screenshots/`), as quoted in reference 128 F5 |
| F9 | Real pictures: none usable. `video-frames.py frames Bkk6SQg6i-g 0 300 10` (planner, 2026-12-11 02:45) wrote 1 MB in 13 minutes and then stopped growing; the earlier tries of the same night (`Bkk6SQg6i-g` 20-80-3, 100-130-3, 100-160-5; `dTfV9Ud5Jg4`, `hWlAtcjJAqA`, `cmK_dLvMswc`, reference 128 F6) failed the same way. The only cached Coast footage (`EQYAeIBkVTA` 60-240-5, f010-f013) is dark and shows no crab large enough to read (reference 128 F6). So nothing in this spec compares the look with the real game | verified (folder sizes and dates checked) | `tools/agent-loop/runs/.web-cache/video/Bkk6SQg6i-g/` |
| F10 | Shore Crab texture: `Nimblespraycrab_colour.dds` (from `NimblespraycrabcNS.mat`) averages RGB 76,64,48 (brightness 62.8), a dark brown. The shared Sand Spitter render keeps about 0.61 of a texture's brightness (0.60 for the Kelp Crab), so the Shore Crab's render averages about 44,39,33 and 43.1 % of its opaque pixels meet AC3's "near black" rule | verified (measured) | attempt 2 `notes.txt` lines 23-37 (`runs/20261211-030620-129-kelp-shore-crab-sprites/attempt-2/`) |

## What to look for
- Without a real picture, the check is that each sprite is the game's own model: a low crab with legs and two
  claws, coloured from its own texture (not white, grey or black), complete in all eight facings. The Shore Crab's
  texture is itself a dark brown (F10), so its sprite is dark but still brownish, not neutral black.
- The two crabs are different creatures: the Kelp Crab about as long as it is wide (79 × 80 units), the Shore Crab
  almost twice as long as it is wide (134 × 69 units). Seen from the side (LEFT / RIGHT or UP / DOWN, whichever
  shows the long axis across the screen) the Shore Crab is clearly wider than the Kelp Crab.

## Limits worked out
- **px per metre**: passed to the script, so exact; AC1's 0.5 only allows for rounding in the log.
- **Grey share** (AC3): a textured shell has some dark and light pixels (outline, highlights); a mesh rendered
  without its texture, or rendered black, would be nearly 100 % grey. **Kelp Crab ≤ 30 %** (as spec 128; attempt 2
  measured 0.0-0.6 %). **Shore Crab ≤ 75 %**: its texture is dark (F10), so its render's channels lie within 12 of
  each other around the 40 line and about half its pixels count as "near black" (measured 32.1-59.8 % per facing,
  43.1 % overall). About 50 % expected, with about 50 % room: 75 %. (Corrected 2026-12-11: the earlier 30 % for
  both assumed a lighter shell.)
- **Anchor inside the opaque box**: `render_frames.py` sets `anchorX` = width / 2 and `anchorY` = height / 2 +
  centre × scale (lines 122-123), the projection of the model's ground origin under the 45° camera. The origin is
  under the body (the bounding boxes are centred on x = y = 0, F5), so it lies inside the figure's box; the near legs
  may reach below it on screen, so the box's bottom is not the anchor's line.
- **Widest walk frame** (AC4). Screen x is ground x under this camera (it tilts about the screen's horizontal axis
  only), so a figure's opaque width is the model's extent across the screen × 0.8 px per unit. Over the eight
  facings that extent lies between the longer side of the box and its diagonal: Kelp 79.7 → 63.8 px and
  √(79.2² + 79.7²) = 112.4 → 89.9 px; Shore 133.5 → 106.8 px and √(133.5² + 69.3²) = 150.4 → 120.3 px. The legs move
  in the walk, so the limits are 0.7 × the longer side to 1.5 × the diagonal: **Kelp 44.6-134.9 px, Shore
  74.8-180.5 px**.
- **Opaque height** (AC5). Under a 45° camera a figure's height on screen ≈ (model height + depth across the
  view) × 0.707 × 0.8 px per unit: Kelp (46.1 + 79.7) × 0.566 ≈ 71 px, Shore between (38.2 + 69.3) × 0.566 ≈ 61 px
  and (38.2 + 133.5) × 0.566 ≈ 97 px by facing. Against the Drowned's 124 px (F8): 0.49-0.78. The limit 0.25-1.2
  gives about 50 % room either way.
- **Frame counts**: PoE clips run at 30 frames per second and the pipeline keeps 1 of 3 (`--step 3`), so a clip of
  L ms gives about L / 100 frames: Kelp walk 10, attack 10, death 13, flinch 7, idle 20; Shore walk 8, attack 10,
  death 12, flinch 7, idle 20. AC2's minima (walk, attack, death 6; flinch 3; idle 1) leave room for a clip that
  the `.ast` holds shorter than the `.amd` says.
- **Speed**: 16 sprites of at most about 120 × 100 px are cheap; spec 037 drew 8 Sand Spitters well under 16.7 ms.

## Search queries used
- `video-frames.py search "path of exile steelskin gem showcase"` and `"poe steelskin skill effect"` (for QA07,
  the first choice of this run): search worked; the download of `Bkk6SQg6i-g` stalled (F9), so QA07 was left for
  a run where downloads work.
