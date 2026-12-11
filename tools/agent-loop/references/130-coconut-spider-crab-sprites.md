# Reference: the Coconut Crab and the Spider Crab of The Coast

Status: **verified** (game data table/file, looked up on 2026-12-11 by the planner) or **unverified**. Game data
wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Coconut Crab: T:monstervarieties r6588 `Metadata/Monsters/CrabMonsters/CrabCoconutCoast`, Name "Coconut Crab", ModelSizeMultiplier **100**, ObjectSize 3, LifeMultiplier 90, MovementSpeed 29, AO `Metadata/Monsters/CrabMonsters/CrabCoconut.ao`, ACT `.../CrabCoconut.act`. Spider Crab: r6589 `.../CrabSpiderCoast`, Name "Spider Crab", ModelSizeMultiplier **100**, ObjectSize 3, LifeMultiplier 83, MovementSpeed 26, AO `.../CrabSpider.ao`, ACT `.../CrabSpider.act` | verified | `lookup.py monstervarieties "Name=^(Coconut\|Spider) Crab$" --cols Id,Name,ModelSizeMultiplier,ObjectSize,AOFiles,ACTFiles,LifeMultiplier,MovementSpeed` |
| F2 | Where they appear: T:monsterpackentries r4994 (Coconut, `CrabCoconutCoast`) and r4995 (Spider, `CrabSpiderCoast`), weight 10 each, in pack `Act1-CoastCrabs`, with the Savage Crabs r4990 (weight 50) and r4991 (20) and the Kelp / Shore Crabs r4992 / r4993 (10 each) | verified | `lookup.py monsterpackentries "MonsterPacksKey==Act1-CoastCrabs" --cols MonsterVarietiesKey,Weight` |
| F3 | Rows left out: r6578 `CrabCoconut` and r6584 `CrabSpider` (same `.ao`, not the Coast rows), r6590 `CrabCoconutEmerge` (its own `CrabCoconutEmerge.ao`, MovementSpeed 0), r10816-10818 (Deepwater league `DeepwaterCoconutCrab.ao`). Meshes left out: `coconutcrabbleached.sm`, `rainbowcrab.sm`, `spidercrabbleached.sm`, `spidercrabbestiary.sm` | verified | same lookup; `C:\Projects\poe-extract\out\m02_smallcrabs\art\models\pet\crab-coconut\`, `...\crab-spider\` |
| F4 | The `.ao` files (extracted to `C:\Projects\poe-extract\out\m02_smallcrabs\metadata\monsters\crabmonsters\`): `crabcoconut.ao` line 10 `metadata = "Art/Models/Pet/CRAB-Coconut/rig.amd"`, line 58 `skeleton = ".../CRAB-Coconut/rig.ast"`, line 93 `skin = ".../CRAB-Coconut/coconutCrab.sm"`; `crabspider.ao` line 10 `.../CRAB-Spider/rig.amd`, line 46 `.../CRAB-Spider/rig.ast`, line 57 `.../CRAB-Spider/spiderCrab.sm`. Neither sets a scale (no `scale` line). Each crab has its **own** mesh and rig: two separate renders | verified | the extracted files (read whole) |
| F5 | Meshes: `coconutcrab.sm` → `SkinnedMeshData "Art/Models/Pet/CRAB-Coconut/rig_b1317d78.smd"`, 1 material `Art/Textures/Pet/Crabs/CoconutcrabcsCoconutcrab_nomaln.mat`, BoundingBox -45.73 -55.77 -42.30 to 45.73 56.23 1.25 (91.5 × 112.0 wide, 43.5 high, game units). `spidercrab.sm` → `.../CRAB-Spider/rig_13616337.smd`, 1 material `Art/Textures/Pet/Crabs/SpidercrabcsSpidercrab_nomaln.mat`, BoundingBox -85.14 -55.79 -77.29 to 85.14 55.79 1.35 (170.3 × 111.6 wide, 78.6 high). The `.smd`, `rig.ast` and textures are not extracted yet (the implementer extracts them) | verified | `...\crab-coconut\coconutcrab.sm`, `...\crab-spider\spidercrab.sm` |
| F6 | Clips (`.act` → `rig.amd`, ms, loop/once): Coconut `idle_01` 2000 loop, `run_01` 1000 loop, `attack_01` 1000 once (contact 500), `flinch_01` 700 once, `death_01` 1300 once (13 clips in all, also `double_hit_01`, `emerge_01`, `emerge_attack_01`, `happy`, `idle_relax`, `run_02`, `slam_01`, `taunt_01`); Spider `idle_01` 2000 loop, `run_01` 2000 loop, `attack_01` 1000 once (contact 466), `flinch_01` 500 once, `death_01` 1333 once (7 clips, also `emerge_01`, `taunt_01`). Both `.act`: Idle = idle_01, Melee = attack_01, TakeHit = flinch_01, Run = run_01, Death = death_01 | verified | `crabcoconut.act`, `crabspider.act`, `art\models\pet\crab-coconut\rig.amd`, `...\crab-spider\rig.amd` (UTF-16 files, read whole) |
| F7 | Scale: `make_sprites.py --pixels-per-metre` (default 80, the project's scale). ModelSizeMultiplier 100 = the model's own size, so both crabs render at **80** px per metre, as the Drowned, the Sand Spitter and the Kelp and Shore Crabs. The multiplier's meaning is **unverified** on screen | verified (script); reading unverified | reference 129 F7 |
| F8 | Measured by spec 129 (accepted on attempt 3), same pipeline and light: Kelp Crab widest walk frame 80 px (box prediction 63.8-89.9), Shore Crab 85 px (prediction 106.8-120.3: **0.80 × its longer side**); opaque heights in the zone: Marauder 120, Drowned 117, Kelp 59 (predicted 71: 0.83 ×), Shore 67 px; render brightness / texture brightness 0.60 (Kelp) and 0.61 (Shore); 16 crabs: 6.63 ms average, 9.31 ms slowest | verified (logged) | `runs/20261211-030620-129-kelp-shore-crab-sprites/attempt-3/screenshots/notes.txt` lines 32-58 |
| F9 | Real pictures: none usable. Video downloads stall this night: the last two planning runs (`plan-20261211-024108`, `plan-20261211-044710`) lost their time on `Bkk6SQg6i-g`, and `video-frames.py frames Bkk6SQg6i-g 0 540 15` failed again in this run (ffmpeg error, no frame). The only cached Coast footage (`EQYAeIBkVTA` 60-240-5) shows no readable crab (reference 128 F6) | verified (folders checked) | `tools/agent-loop/runs/.web-cache/video/Bkk6SQg6i-g/` |

## What to look for
- Without a real picture, the check is that each sprite is the game's own model: a low crab with legs and claws,
  coloured from its own texture (not white, grey or black), complete in all eight facings.
- The two crabs are different creatures: the Coconut Crab a compact body a little longer than wide (91 × 112 units,
  44 high), the Spider Crab a wide, long-legged crab (170 × 112 units, 79 high), clearly the larger and taller of the
  two.

## Limits worked out
- **px per metre** (AC1): passed to the script, so exact; 0.5 only allows for rounding in the log.
- **Brightness ratio** (AC3): the shared light kept 0.60 and 0.61 of the texture's brightness for spec 129's crabs
  (F8). The same light on another texture gives about 0.6; 0.40-0.90 is about 50 % room either way. A missing
  texture (flat grey or white) or a black render falls outside it. This replaces spec 129's first grey-share limit,
  which failed on the Shore Crab's dark texture (spec-issues 129).
- **Grey share** (AC3): spec 129 measured 0.0-0.6 % (Kelp) and 32.1-59.8 % (Shore, dark texture) per figure. These
  two textures are not measured yet, so the limit is the one that held for the darker one: 75 % (an untextured or
  black render is near 100 %).
- **Widest walk frame** (AC4). Screen x is ground x under this camera, so a figure's opaque width is the model's
  extent across the screen × 0.8 px per unit. Over the facings that extent lies between the longer side of the box and
  its diagonal: Coconut 112.0 → 89.6 px and √(91.5² + 112.0²) = 144.6 → 115.7 px; Spider 170.3 → 136.2 px and
  √(170.3² + 111.6²) = 203.6 → 162.9 px. Spec 129's Shore Crab came out at 0.80 × its longer side (F8), so the limits
  are 0.55 × the longer side to 1.5 × the diagonal (× 0.8 px): **Coconut 0.55 × 112.0 × 0.8 = 49.3 to 1.5 × 144.6 ×
  0.8 = 173.5 px; Spider 0.55 × 170.3 × 0.8 = 74.9 to 1.5 × 203.6 × 0.8 = 244.3 px**. No order between the two is
  asked: spec 129's Shore Crab, two thirds longer than the Kelp Crab, came out only 5 px wider (F8).
- **Opaque height** (AC5). Under a 45° camera a figure's height on screen ≈ (model height + depth across the view) ×
  0.707 × 0.8 px per unit, and spec 129's Kelp Crab came out at 0.83 of that (F8). Coconut: (43.5 + 91.5..112.0) ×
  0.566 = 76-88 px, × 0.83 = 63-73 px; Spider: (78.6 + 111.6..170.3) × 0.566 = 108-141 px, × 0.83 = 89-117 px. Against
  the Drowned's 117 px (F8): Coconut 0.54-0.62, Spider 0.76-1.00. The limits 0.30-1.60 give about 50 % room on each
  side of 0.54-1.00 (and the full uncorrected 1.2 × 1.21 for a Spider Crab whose legs stand high).
- **Placement** (AC5): spec 129 put its crabs 200 and 295 px from the player; the Spider Crab's widest frame can reach
  about 160 px, so the row needs room: 200-350 px with no overlap is reachable by spacing them along the row.
- **Frame counts** (AC2): PoE clips run at 30 frames per second and the pipeline keeps 1 of 3 (`--step 3`), so a clip
  of L ms gives about L / 100 frames: Coconut walk 10, attack 10, death 13, flinch 7, idle 20; Spider walk 20, attack
  10, death 13, flinch 5, idle 20. The minima (walk, attack, death 6; flinch 3; idle 1) leave room for a clip that the
  `.ast` holds shorter than the `.amd` says.
- **Speed** (AC7): spec 129 drew 16 small crabs at 6.63 ms average, 9.31 ms slowest (F8); the Spider Crab's frames are
  about twice as large in area, still far under 16.7 ms.

## Search queries used
- `video-frames.py search "path of exile steelskin gem showcase"` and `"path of exile 1 steelskin marauder act 1
  leveling"` (for QA07, the first item of the priority list, Steelskin being its next skill): search worked; the
  download of `Bkk6SQg6i-g` failed again (F9), so QA07 was left for a run where downloads work and this M02 slice was
  taken.
