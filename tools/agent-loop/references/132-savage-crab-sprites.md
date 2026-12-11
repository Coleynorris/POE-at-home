# Reference: the Savage Crab of The Coast (three sizes)

Status: **verified** (game data table/file, looked up or read on 2026-12-11 by the planner) or **unverified**. Game
data wins over the wiki (`tools/agent-loop/GAME_DATA.md`). This replaces spec 128 (same slice, blocked by the lint
because a wrapped line of its "Capture scenarios" started with "AC3;").

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Coast's Savage Crabs, all named "Savage Crab": r4607 `Metadata/Monsters/CrabParasite/CrabParasiteSmallCoast_` (ObjectSize 2, LifeMultiplier 55, **ModelSizeMultiplier 60**, MovementSpeed 25, AttackSpeed 1005, AO `.../CrabNoParasite/CrabNoParasite.ao`, ACT `.../CrabNoParasite/CrabNoParasite.act`); r4614 `CrabParasiteMediumCoast` (ObjectSize 4, Life 83, **ModelSize 80**, speed 34, AO `CrabNoParasiteMedium.ao`, ACT `CrabNoParasite.act`); r4621 `CrabParasiteLargeCoast` (ObjectSize 4, Life 120, **ModelSize 110**, speed 47, AO `CrabNoParasiteLarge.ao`, ACT `CrabNoParasiteLarge.act`) | verified | `lookup.py monstervarieties "Id=CrabParasite(Small\|Medium\|Large)Coast" --cols Id,Name,ObjectSize,AOFiles,ACTFiles,LifeMultiplier,ModelSizeMultiplier,MovementSpeed,AttackSpeed,DamageMultiplier,ExperienceMultiplier` |
| F2 | Pack `Act1-CoastCrabs`: T:monsterpackentries r4990 small (weight 50), r4991 medium (20), r4992-r4995 Kelp, Shore, Coconut, Spider (10 each). The large one is not an entry of this pack (TODO R4: "+ 80 % one large crab"; M03's business) | verified | `lookup.py monsterpackentries "MonsterPacksKey==Act1-CoastCrabs" --cols MonsterVarietiesKey,Weight` |
| F3 | The three `.ao` files are identical except for sounds (extracted to `C:\Projects\poe-extract\out\m02_savagecrab\metadata\monsters\crabparasite\crabnoparasite\`, read whole): line 10 `metadata = "Art/Models/MONSTERS/CrabParasite/rig.amd"`, line 50 `skeleton = ".../CrabParasite/rig.ast"`, line 61 `skin = ".../CrabParasite/CrabMinusParasite.sm"`. **No scale line** in any of them. So the three sizes are **one mesh and one rig**, differing only by ModelSizeMultiplier | verified | the three `.ao` files |
| F4 | Mesh `crabminusparasite.sm` (extracted to `...\out\m02_savagecrab\art\models\monsters\crabparasite\`): `SkinnedMeshData "Art/Models/MONSTERS/CrabParasite/rig_cb2f6b37.smd"`, 1 material `Art/Textures/Monsters/CrabParasite/CrabParasitecns.mat`, BoundingBox -141.877 -55.6685 -71.0201 to 141.877 80.0386 0.53116: **283.8 × 135.7 wide, 71.6 high** (game units). The `.mat` names the colour texture `Art/Textures/Monsters/CrabParasite/CrabParasite_colour_DXT1.dds` (and a normal map, not used). `rig_cb2f6b37.smd`, `rig.ast` and the `.mat` are already extracted to the same folder; the `.dds` is not | verified | the `.sm` and `.mat` files |
| F5 | Clips (`.act` → `rig.amd`, ms, loop/once): `idle` 2000 loop, `run` 700 loop, `attack` 1000 once (contact 366), `flinch` 500 once, `death` 2666 once (also `death1` 2333, `death2` 3000, `death3` 4000, `eat_01` 3500). Both `.act` files: Idle = idle, Melee = attack, TakeHit = flinch, Run = run, Death = "death, death1, death2(, death3)". So there **is** an idle clip (spec 128's fallback for a missing idle is not needed) | verified | `crabnoparasite.act`, `crabnoparasitelarge.act`, `rig.amd` (UTF-16, read whole) |
| F6 | Rows and meshes left out: r4603-4606, 4608-4613, 4615-4620, 4622 (other Savage Crab rows, Infested, Enraptured, Harbinger, Crab Champion), r4623-4625 / r6881-6883 / r7310-7312 (Bleached Crawler, Royale, Delve), r6793-6795 (Bestiary); meshes `crabparasite*.sm`, `parasite*.sm`, `crabbestiary.sm`, `crabminusparasite02.sm` | verified | reference 128 F2; the extracted folder |
| F7 | Scale: `make_sprites.py --pixels-per-metre` (default 80 = 0.8 px per game unit, the project's scale). ModelSizeMultiplier is a percentage of the model's size, so the sizes render at **48, 64 and 88** px per metre. Its uniform meaning is the table's, **unverified** on screen | verified (script); reading unverified | reference 128 F4 |
| F8 | Measured by spec 130 (accepted, same pipeline and light): Spider Crab widest walk frame 155 px for a 170.3-unit longer side (0.91 × side × 0.8), Coconut 76 px for 112.0 (0.85 ×); in the zone: Drowned 117 px high, Spider 118 px (predicted 89-117), Coconut 58 px; brightness ratio 0.78 and 0.58; 16 crabs 7.47 ms average, 10.35 ms slowest. Spec 129: Shore 0.80 × side, Kelp/Shore ratio 0.60/0.61 | verified (logged) | `runs/20261211-053343-130-coconut-spider-crab-sprites/attempt-1/screenshots/notes.txt` lines 32-55; reference 130 F8 |
| F9 | Real pictures: **none found**. `video-frames.py search "path of exile the coast act 1 savage crab"` found `uxxlZP_ED0g` (1:10, "The Coast ... Savage Crab Gravel Eater", Xbox One) and `gUJIWaT1Ihw`; `video-frames.py frames uxxlZP_ED0g 0 70 5` stalled (ffmpeg killed after 400 s, only `clip.mp4.part` left), as every download this night (reference 130 F9). poewiki.net and Fandom refuse automated fetches (bot wall / HTTP 402) | verified (tried) | `tools/agent-loop/runs/.web-cache/video/uxxlZP_ED0g/0-70-5/` |

## What to look for
- Without a real picture, the check is that the sprites are the game's own model: a crab with a body much wider
  than long (legs spread to the sides: 284 × 136 units), two claws, textured from its own colour map, complete in
  all eight facings.
- The three sizes are the same creature at three scales (F3): same shape and colours, only the size differs.

## Limits worked out
- **px per metre** (AC1): 80 × 60 / 100 = 48, 80 × 80 / 100 = 64, 80 × 110 / 100 = 88; passed to the script, so
  exact; 0.5 only allows for rounding in the log.
- **Frame counts** (AC2): clips run at 30 fps; `--step 3` keeps about L / 100 frames: idle 20, walk (run 700) 7,
  attack 10, flinch 5. Death 2666 ms at `--step 6` (Scope 2, to keep the largest sheet small: BACKLOG line on the
  Coconut Crab's 40 MB death sheet) keeps about 13. Minima with room: walk 5, attack 6, flinch 3, death 8, idle 1.
- **Brightness ratio and grey share** (AC3): the shared light kept 0.58-0.78 of four textures' brightness (F8);
  0.40-0.90 gives room either way, a missing texture or a black render falls outside. The grey share limit 75 % is
  the one that held for the darkest texture (Shore Crab, 59.8 % at worst); this texture is not measured yet.
- **Widest walk frame** (AC4). Screen x is ground x under this camera, so a figure's opaque width lies between about
  0.55 × the box's longer side and 1.5 × its diagonal (spec 130's rule; measured crabs fell at 0.80-0.91 × the
  side). Longer side 283.8, diagonal √(283.8² + 135.7²) = 314.6 units; px per unit 0.48 / 0.64 / 0.88:
  small 0.55 × 283.8 × 0.48 = **74.9** to 1.5 × 314.6 × 0.48 = **226.5 px** (expected 109-124);
  medium 0.55 × 283.8 × 0.64 = **99.9** to 1.5 × 314.6 × 0.64 = **302.0 px** (expected 145-165);
  large 0.55 × 283.8 × 0.88 = **137.4** to 1.5 × 314.6 × 0.88 = **415.3 px** (expected 200-227).
- **Size ratios** (AC4): one mesh, one rig, one clip, rendered at 48 / 64 / 88 px per metre, so every length scales
  by 64/48 = 1.333 and 88/48 = 1.833. Rounding on a ~110 px small crab is ±1 px (1 %), trimming a few px more:
  10 % room.
- **Opaque height in the zone** (AC5). Under a 45° camera height ≈ (model height + depth across the view) × 0.707 ×
  0.8 px per unit, and the measured crabs came out at about 0.83 of that (F8). At ModelSize 100: (71.6 + 135.7 ..
  283.8) × 0.566 = 117.3 .. 201.2 px, × 0.83 = 97.4 .. 167.0 px. Small × 0.6 = 58.4 .. 100.2, medium × 0.8 =
  77.9 .. 133.6, large × 1.1 = 107.1 .. 183.7 px. Over the Drowned's 117 px: small 0.50-0.86, medium 0.67-1.14,
  large 0.92-1.57. Limits (half the low end, 1.5 × the high end): **small 0.25-1.29, medium 0.33-1.71, large
  0.46-2.36**.
- **Placement** (AC5): the three crabs are up to about 124 + 165 + 227 = 516 px wide side by side, so they cannot
  stand in a 150 px band of distance; around the player at 200-450 px (an arc of radius 300 is about 940 px long
  over 180°) they fit without overlap, and 450 px stays on a 1920 × 1080 screen centred on the player.
- **Speed** (AC7): spec 130 drew 16 crabs up to 155 px wide at 7.47 ms average (F8); 24 crabs, 8 of them about
  230 px wide, about double the pixels: still well under 16.7 ms.

## Search queries used
- `video-frames.py search "path of exile the coast act 1 savage crab"` (results in F9; download stalled).
- web-fetch of `https://www.poewiki.net/wiki/Savage_Crab` and `https://pathofexile.fandom.com/wiki/Savage_Crab`:
  both refused.
