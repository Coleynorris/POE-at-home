# Reference: the Gravel Eater of The Coast (PoE 1), its model and its rise out of the sand

Status per row: **verified** (game data on this PC, read in this planning session) or **unverified**. The game data
wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Coast's Gravel Eater is `Metadata/Monsters/SandSpitterEmerge/SandSpitterEmergeStandard`, Name "Gravel Eater", type `SandSpitterEmergeCoast`, `ModelSizeMultiplier` 100, `ObjectSize` 2, `AOFiles` `Metadata/Monsters/SandSpitters/SandSpitter3.ao`, `ACTFiles` `Metadata/Monsters/SandSpitterEmerge/SandSpitter3.act`; tags include `hidden_monster`. (For the next slice: Life 70, Damage 120, Experience 65, AttackSpeed 990, MovementSpeed 20, MaximumAttackDistance 50, MinimumAttackDistance 6.) | verified | `lookup.py monstervarieties Name=Gravel` → T:monstervarieties r531 |
| F2 | `sandspitter3.sm` and the Strand spitter's `sandspitter1.sm` both say `SkinnedMeshData "Art/Models/MONSTERS/sandspitter/rig_8aace235.smd"` and `BoundingBox -51.6231 -29.6537 -54.6363 51.6203 70.7391 1.34356`: the same mesh and size. Only the material differs: `sandspitter3csandspitter2ns.mat` against `sandspittercns.mat`. `SandSpitter3.ao` uses `skeleton = "Art/Models/MONSTERS/sandspitter/rig.ast"` and `metadata = ".../sandspitter/rig.amd"`, the Strand spitter's rig; no scale line | verified | extracted to `C:\Projects\poe-extract\out\m04_graveleater\art\models\monsters\sandspitter\sandspitter3.sm`, `sandspitter1.sm`; `...\metadata\monsters\sandspitters\sandspitter3.ao` (`AnimationController`, `ClientAnimationController`, `SkinMesh` blocks) |
| F3 | The material `sandspitter3csandspitter2ns.mat` names the colour texture `Art/Textures/Monsters/sandspitter3_colour.dds` (DXT1) and the normal/spec `sandspitter2ns.dds`. Dumped as PNG: a grey, stony shell with dark red flesh between the plates and red eggs in a sac. The Strand's `sandspitter_colour_DXT1.dds` is a dark blue-grey shell with orange eggs and spots | verified (file), look read from the PNGs | `C:\Projects\poe-extract\out\sandspitter\art\textures\monsters\sandspitter3csandspitter2ns.mat`; `...\out\m04_graveleater\tex\art\textures\monsters\sandspitter3_colour.png`; `...\out\sandspitter\tex\art\textures\monsters\sandspitter_colour_dxt1.png` |
| F4 | `sandspitter3.act`: `Idle = "idle"`, `Melee = "attack1,attack2"`, `TakeHit = "flinch"`, `Run = "run"`, `Death = "death,death2,...,death5"`, `SpellProjectile = "attack1,attack2"`, `Emerge = "emerge"`, `Emerge2 = "emerge_02"`, `Taunt = "taunt"`; `movement_speed 214.32` | verified | `poe_data_tools ... cat metadata/monsters/sandspitteremerge/sandspitter3.act` |
| F5 | `rig.amd` clip lengths (ms): attack1 1000 (contact at 416), burrow 1625, death 15866, emerge 1000 (once), emerge_02 566, flinch 1000, idle 1000 (loop), run 583 (loop), spray 2000, taunt 1250. The Strand spitter's glTF (`out\sandspitter\models\sandspitter\sandspitter.gltf`, `rig.ast.json`) already holds `emerge` (30 frames per second) | verified | `...\out\m04_graveleater\art\models\monsters\sandspitter\rig.amd`; grep of `rig.ast.json` |
| F6 | The hidden state: `sandspitteremerge.ot` (the Gravel Eater's object type) does `create_untransitioned = { PlayAnimation( emerge ); PauseAnimation(); }`, `targetable = false`, and `on_transition = { EnableTargetable(); }`. So the hidden Gravel Eater is the `emerge` clip held on its first frame, and it can't be targeted until it rises | verified (file); that the first frame is under the ground is **unverified** (the clip's bone tracks were not read), inferred from the monster being hidden while paused there | `...\out\m04_graveleater\metadata\monsters\sandspitteremerge\sandspitteremerge.ot` |
| F7 | `emerge` plays the particles `sand_emerge_waves.pet` and `sand_emerge_dust.pet` (bone group `sand_aura`) at its start | verified | `sandspitter3.ao`, `ParticleEffects` block |
| F8 | The pack: `Act1-SandspitterEmerge` (T:monsterpacks r4), area `1_1_2` only, 3 to 4 monsters, `unknown_2` [100]; one entry, r531, weight 100 (T:monsterpackentries r5000) | verified | `lookup.py monsterpacks Id==Act1-SandspitterEmerge`; `lookup.py monsterpackentries MonsterPacksKey==Act1-SandspitterEmerge` |
| F9 | The Strand's Sand Spitter sheets (spec 037), rendered from the same mesh and rig at 80 px per metre, step 3: idle 10 frames, walk 6, attack 11, flinch 11, death 24 (the death clip was rendered whole, 159 frames, and the sheet keeps the first 24) | verified | `resources/poe/sandspitter/*.properties`; `C:\Projects\poe-extract\out\sandspitter\sprites\sandspitter_death.json` (`frameCount` 159) |

## Limits worked out
- Frame counts at 30 frames per second, one kept out of 3 (`--step 3`): idle 1000 ms → 30 frames → 10 (the Strand's:
  10); run 583 ms → 17.5 → 6 (Strand: 6); attack1 1000 ms → 10 (Strand: 11, the clip's end frame included); flinch
  1000 ms → 10 (Strand: 11); emerge 1000 ms → 10 or 11; death: the first 2 400 ms → 24 (Strand: 24). AC2's ranges:
  idle, attack, flinch, emerge 6 to 12; walk 4 to 8; death 23 to 25.
- Size (AC4, AC6): the same `.smd`, bounding box, rig, ModelSizeMultiplier (100) and px per metre (80) as the Strand
  spitter (F2), so the expected ratio of the widest and tallest walk frames is 1.00; 0.90 to 1.10 leaves room for
  the trim and the anchor rounding.
- Colour (AC3): the shared render keeps about 0.6 of a texture's brightness (spec 129: Shore Crab 0.61, Kelp Crab
  0.60; spec 132's Savage Crab and spec 130's crabs within 0.40-0.90), so 0.40 to 0.90. The two rows differ by at
  least 8 in one channel: the Gravel Eater's grey-stone texture against the Strand's dark blue-grey one with orange
  (F3); 8 is about 3 % of the range, far under what the two PNGs show (**unverified** number: the textures' means
  were not computed in this session).
- The rise (AC5): with the ground cut, the hidden first frame shows nothing or only the top of the back (F6:
  expected near 0 % of the standing figure); 25 % is the limit. The last emerge frame is the creature standing
  (the clip hands over to idle), so its count is near the idle frame's (expected 1.0; 0.60 to 1.60 allows a
  different pose) and its box bottom and centre near the idle's (within 20 px; the walk frame is 117 px wide).
- Speed (AC8): spec 132 drew 24 crabs under 16.7 ms on this PC; 16 figures of sheets of the same size are fewer.

## What to look for in reference pictures
- No real picture was opened (see "Frames"). What a reviewer would look for, **unverified**:
- A low crab-like creature, the Strand spitter's shape, with a lighter, grey stony shell; before it rises, nothing
  but the sand (maybe a ripple) at its spot; then it comes up through the sand within about a second.

## Frames
**No reference frames.** `video-frames.py search "path of exile the coast act 1 gravel eater"` found two PoE 1
videos of The Coast that name the Gravel Eater: `uxxlZP_ED0g` (1:10, "Path Of Exile XBOX ONE Templar The Coast Act 1
Part 1 Savage Crab Gravel Eater") and `gUJIWaT1Ihw` (3:03, "... Savage Crab Gravel Eater Cannibal"). On 2026-12-11
`frames uxxlZP_ED0g 0 70 5` and `frames uxxlZP_ED0g 10 40 3` failed at once (yt-dlp error), and `frames gUJIWaT1Ihw
0 60 4` was still downloading after 10 minutes and was stopped (only `clip.mp4.part` in the cache). So the spec
compares nothing with the real game: the look comes from the game's own files (F2, F3, F5, F6), and the spec lists
the comparison under "Out of scope" as **no reference found**. A later slice (or QA) can try these two ids again.
