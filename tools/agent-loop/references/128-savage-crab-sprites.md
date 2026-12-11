# Reference: the Savage Crab of The Coast (three sizes)

Status: **verified** (game data table/file, looked up on 2026-12-11) or **unverified**. Game data wins over the
wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Coast's Savage Crabs: r4607 `Metadata/Monsters/CrabParasite/CrabParasiteSmallCoast_` (ObjectSize 2, LifeMultiplier 55, **ModelSizeMultiplier 60**, AO `.../CrabNoParasite/CrabNoParasite.ao`, ACT `.../CrabNoParasite/CrabNoParasite.act`); r4614 `CrabParasiteMediumCoast` (ObjectSize 4, Life 83, **ModelSize 80**, AO `CrabNoParasiteMedium.ao`, ACT `CrabNoParasite.act`); r4621 `CrabParasiteLargeCoast` (ObjectSize 4, Life 120, **ModelSize 110**, AO `CrabNoParasiteLarge.ao`, ACT `CrabNoParasiteLarge.act`). All three: name "Savage Crab", base type `Metadata/Monsters/CrabParasite/CrabNoParasite/CrabNoParasiteNoIdle` | verified | `lookup.py monstervarieties "Id=CrabParasite" --cols Id,Name,ObjectSize,AOFiles,ACTFiles,BaseMonsterTypeIndex,LifeMultiplier,ModelSizeMultiplier` |
| F2 | Rows to leave out (same family, other looks or other content): r4603-4606, 4608-4613, 4615-4620, 4622 (other Savage Crab, Infested, Enraptured, Harbinger, Crab Champion rows), r4623-4625 / r6881-6883 / r7310-7312 (Bleached Crawler, Royale, Delve), r6793-6795 (Bestiary). The four small crabs of the next slice: r6586 Kelp Crab `CrabKelp.ao`, r6587 Shore Crab `CrabNimble.ao`, r6588 Coconut Crab `CrabCoconut.ao`, r6589 Spider Crab `CrabSpider.ao` (all ModelSize 100, under `Metadata/Monsters/CrabMonsters/`) | verified | same lookup; `lookup.py monstervarieties "Name=^(Kelp\|Shore\|Coconut\|Spider) Crab$"` |
| F3 | Files in the game's index: `metadata/monsters/crabparasite/crabnoparasite/` holds `crabnoparasite.ao/.act`, `crabnoparasitemedium.ao`, `crabnoparasitelarge.ao/.act`, `crabnoparasitenoidle.ot`; the meshes are under `art/models/monsters/crabparasite/` (`crabminusparasite.sm`, `crabminusparasite02.sm`, `crabparasite*.sm`, ...) with `rig.ast`, `rig.amd` and three `rig_*.smd`. Which `.sm` each `.ao` uses is **unverified** (the implementer reads the `.ao`) | verified (names); mesh per size unverified | `C:\Projects\poe-extract\out\all_files.txt` lines 1909537-1909543, 2742804-2742832 |
| F4 | Scale: `make_sprites.py --pixels-per-metre` (default 80, the project's scale; `render_frames.py` reads PoE units as centimetres). ModelSizeMultiplier is a percentage of the model's size, so the sizes render at 48, 64 and 88 px per metre. With one mesh the heights scale exactly by 80/60 = 1.333 and 110/60 = 1.833; the 10 % room of AC4 covers rounding of a ~40 px small crab (±1 px = 2.5 %) and the tallest-frame measure. That the multiplier scales the model uniformly is the table's meaning, **unverified** on screen | verified (script); reading unverified | `C:\Projects\poe-extract\scripts\make_sprites.py` lines 6, 17, 42; `render_frames.py` lines 43-44, 74 |
| F5 | Heights already in the project (spec 037, accepted): Drowned walk 124 px, Marauder idle 107 px, Sand Spitter (ModelSize 100) 73 px = 0.589 × the Drowned. The Drowned's rows r1207-1212 have ModelSize 100. A large Savage Crab (110) of a mesh about as tall as the Sand Spitter's would be about 80 px = 0.65 × the Drowned; AC5's 0.3-1.2 gives room either way for an unknown mesh height | verified (logged, table); the crab's height **unverified** | spec 037 `notes.txt` line 17 (`runs/20261127-001746-037-sand-spitter-sprites/attempt-1/screenshots/`); `lookup.py monstervarieties "Id=ZombieDrowned"` |
| F6 | Real pictures: none usable. `video-frames.py frames` failed for the three videos tried on 2026-12-11 (`dTfV9Ud5Jg4`, `hWlAtcjJAqA`: yt-dlp error at once; `cmK_dLvMswc`, which worked the day before: no data in 10 min). The cached 3.25 league-start video `EQYAeIBkVTA` (frames `runs/.web-cache/video/EQYAeIBkVTA/60-240-5/`) reaches The Coast at f010 (t = 105 s), but its frames are dark, half covered by the inventory and the overlay map, and show no crab large enough to read. So nothing in this spec compares with the real game's look | verified (frames opened: f010, f013) | — |

## What to look for
- Without a real picture, the check is that the sprites are the game's own model: a low, wide crab with legs and
  two claws, textured from its own colour map (not white, grey or black), complete in all eight facings.
- The three sizes are the same creature at three scales (when the `.ao` files name one mesh).

## Limits worked out
- **AC1's 0.5 px per metre**: the value is passed to the script, so it is exact; 0.5 only allows for rounding in
  the log.
- **AC3's 30 % grey share**: a textured crab shell has some dark and light pixels (outline, highlights); a mesh
  with no texture would be nearly 100 % grey. **Anchor inside the opaque box**: `render_frames.py` sets
  `anchorX` = width / 2 and `anchorY` = height / 2 + centre × scale (lines 122-123), the projection of the
  model's ground origin (z = 0) under the 45° camera. For a wide, low crab the near legs reach below that point
  on screen (by up to radius × sin 45°), so the box's bottom is not the anchor's line; the origin sits under the
  body, inside the box (the Sand Spitter's walk: anchor (59, 74) in a 117 × 108 frame).
- **AC4's 10 %**: F4. **AC5's 0.3-1.2**: F5.
- **AC7**: 24 sprites at most about 90 × 90 px each are cheap; spec 037 drew 8 Sand Spitters well under 16.7 ms.
  Frame counts of AC2 are minima; the Sand Spitter's walk had 6 frames with 1 kept out of 3.

## Search queries used
- `video-frames.py search "path of exile witch fireball act 1 gameplay"` and `"... fireball witch twilight strand"`
  (for QA07, the first choice of this run): search worked, every download failed.
