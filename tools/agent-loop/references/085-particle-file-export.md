# Reference: the game's particle effect files (PoE 1)

Status of each fact: **verified** (checked on this PC, source named) or **unverified**.
The game data wins over the wiki. Nothing here is visible on screen: the checks are the logged values.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The install holds 40,102 `.pet` files (particle emitter sets), plus `.trl` trails and `.ao` / `.epk` effect files | verified | count of `.pet` lines in `C:\Projects\poe-extract\out\all_files.txt` |
| F2 | Ground Slam particles: `metadata/particles/groundslam.pet`, `groundslammiddle.pet`, `groundslammiddle2.pet`, `groundslamdownwards.pet`, `groundslamsteam.pet`, `ground_slam_shocksmoke.pet`; its effect file `metadata/effects/spells/groundslam/rig.ao`; newer sets in `ground_slam_new/` and `ground_slam_02/` (`groundslam_impact.ao`, `clusterspines*.ao`, spikes) | files verified in the file list. **Unverified** which set the Marauder's skill row plays; the implementer logs what the tables and the `.ao` say | `all_files.txt` |
| F3 | Fireball: projectile row `Metadata/Projectiles/Fireball` plays `metadata/effects/spells/fireball/fireball_new2.ao` (loop animation `fireball`, impact `fireball_explode`), with `metadata/particles/fireball_new2/point.pet`, `fire.trl`, `point_impact.pet`; the area burst is `explode_new2.ao` with `splode.pet`, `splode_circ.pet` | verified (read on 2026-11-28 in spec 062) | `C:\Projects\poe-extract\fireball_effect_notes.md`, T:projectiles r0 |
| F4 | Fireball values already read: flame `ember/fire_bits_2X2.mat` 2×2 flip-book, size 23 → 73, 0.5 s, about 43 per second; flash `geodite_flash.mat` 0.15 s, size 409 → 129; smoke 8 puffs, 0.7 s, 40 → 161; ring 21 → 555 over 0.22 s | verified (from the files); the reader's output must agree (AC4) | same notes; `resources/poe/skills/fireball/fireball_effect.txt` |
| F5 | Heavy Strike effect files: `metadata/effects/spells/heavy_strike_02/` holds `heavy_strike_hit.ao`, `hs_one_hand.ao`, `hs_two_hand.ao` and the `.epk` files `heavy_strike_onehand.epk`, `heavy_strike_twohand.epk`, `heavy_strike_onehandoff.epk` (and claw / staff ones); older `heavy_strike/rig.ao` and `heavystrike_geo/rig.ao` exist | file names verified; **unverified**: which one is played for a one-hand club, and what an `.epk` contains | `all_files.txt` |
| F6 | `poe_data_tools translate` turns `.ao`, `.pet` and `.trl` into JSON; the `.pet` JSON keeps each emitter's settings as a `key_values` text block whose curves look like `1 7 0 v "Linear" ...` (7 points over the particle's life); the `.trl` JSON has one object per trail | verified for `.ao` / `.pet` / `.trl`. **Unverified** for `.epk` (not tried) | `fireball_effect_notes.md` section "How the tool unpacked them" |
| F7 | `.mat` materials do not translate; `extract` gives them as UTF-16 JSON naming textures (`*_DXT5.dds`, `*_BC1.dds`, `*_BC7.dds`) and colour graphs (`RGBMult_Albedo_HDR`, `Col_RGB_Mult`: the tint) | verified | same notes |
| F8 | Textures dump to PNG with `dump-art`; most are greyscale or colour on opaque black (drawn additively / luminance as alpha); some have real alpha (`channel_smoke_02`) | verified | same notes |
| F9 | Emitters with a `mesh_filename`, distortion emitters and `.fxgraph` shaders cannot be drawn as flat pictures; they are listed, not played | verified for the Fireball; other skills **unverified** | same notes |
| F10 | The community wiki does not describe the file formats; the PoE Vault / GGG tools (`poe_data_tools`, PyPoE) have source code on GitHub (https://github.com/adamthedash/poe_data_tools) | **unverified** for any wording beyond the repo; use the game files as the truth | — |

## What to look for
- No reference pictures: this item has no look to compare. The reviewers check `notes.txt`: each emitter's values
  next to its raw lines, the visited-file lists, the Fireball agreement (F4), and that unknown fields stay
  in the output as `raw` lines.
- A good output keeps times in seconds and sizes in the game's own units, and says so in GAME_DATA.md.
- A suspicious output: an emitter with lifetime 0 or an empty texture that is not a mesh or distortion one.

## Search queries (for how the effects look, used later by F19)
- `path of exile ground slam skill effect marauder`
- `path of exile heavy strike effect one hand mace`
- `path of exile fireball explosion effect act 1`
- YouTube: "Path of Exile Marauder Act 1 Ground Slam" (pause on the impact).

## Found references
- (none yet)
