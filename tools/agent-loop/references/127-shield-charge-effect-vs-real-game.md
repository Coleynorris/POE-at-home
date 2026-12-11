# Reference: Shield Charge in PoE 1 (the dome, the streaks, the end burst, timing)

Status: **verified** (game data table/file) or **unverified**. Game data wins over the wiki
(`tools/agent-loop/GAME_DATA.md`). Look, size and timing on screen come from real frames, because no table gives
them.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Shield Charge: "Charges at a targeted location or enemy, pushing away enemies in your path and repeatedly dealing off-hand damage in a small area in front of you. You deal damage in a larger area when you reach the target. The further you travel, the more damage you deal, and the greater your chance of stunning enemies." | verified | T:activeskills r16 (`lookup.py activeskills "DisplayedName=^Shield Charge$"`; r14 `shield_charge_old`, r15 `new_shield_charge`, r19 `shield_charge_cooldown` are older or other versions) |
| F2 | The current effect files are the `shield_charge_003` generation: T:miscanimated r3334 `NewNewShieldChargeCharge` -> `shield_charge_003/shield_charge.ao`, r3333 `NewNewShieldChargeImpact` -> `impact_aoe.ao`, r3335 `...Kickup` -> `kickup.ao`, r3336 `...ShieldImpact` -> `shield_impact.ao`, r3875 `NewNewShieldChargeFinalNova` -> `circle_aoe.ao`. This settles spec 091's unverified choice of the folder. The older rows r18 (`shield_charge/rig.ao`) and r922-924 (`shield_charge_002`) are earlier generations; r5247-5252, r5929-5935, r7383-7389, r8128-8133 are microtransaction versions (Misery, Deepwater, Burrowing, Valkyrie), not the base look | verified | `lookup.py miscanimated "Id=(?i)shield.?charge" --cols Id,AOFile` |
| F3 | The dome: five mesh emitters on `Art/Models/Effects/shield_charge_003/shieldbarrier.fmt`, material `shockwave.mat`, texture `muddle_double.png`, tint 35 7.5 5 (orange-red), all started by `shield_charge.ao` on bone group `shield_line` (`aux_midcircle aux_circle2`): `shield_charge_start.pet` #0 (AdditiveBlend, lifetime 0.5 s, rate 60.06/s over 0.2 s, size 0 -> 138.65, stretch 2.40, alpha 0.42 -> 0.15), #1 (AdditiveBlend, lifetime 0.5 s, rate 33.42/s over 0.2 s, size 33.76, stretch 2.0 -> 19.13: the long streaks, alpha 0.42 -> 0.15), `shield_charge.pet` #0 (start 0.095 s, infinite, lifetime 1 s, rate 20/s, size up to 135.0, stretch 2.40, alpha 1 -> 0.13), #2 (start 0.095 s, infinite, lifetime 0.8 s, rate 8.35/s, size up to 142.4, stretch 2.07, alpha 0.60 -> 0.15), #3 (shockwave.mat, `rotation_lock Velocity`, blend Additive). `shield_charge.pet` #1 is `shimmer.mat` (shimmer_dxt5.png, lifetime 3 s): a bend of the picture, not drawn | verified (file lines 55-724) | `resources/poe/skills/shieldcharge/shieldcharge_particles.txt` |
| F4 | Spec 091 plays the dust (5 emitters) along the dash and 8 emitters at the end, and lists the six `shieldbarrier.fmt` emitters as "mesh emitter: drawn on a 3D mesh, not a flat picture"; so today the dash shows only brown dust (spec 091's `charge_mid.png`) | verified | spec 091 attempt 2 `notes.txt` lines 11-21 (`runs/20261202-115826-091-shield-charge-particle-effect/`) |
| F5 | 1 world unit of the file = `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT` / 10.87 = 8.7 / 10.87 = 0.80 px; so the dome's size 138.65 is 111 px before its stretch | scale **unverified** (TODO R1) | `src/Exile/effects/ParticlePlayer.java` line 61 |
| F6 | Our Marauder is about 130 px high (spec 079); spec 091's setup: 300 px dash in 23 updates (383 ms), the Drowned hit for 15.5231 and pushed to (1802, 8522), life 384.4769 of 400; end part lasts 89 updates at most; lit pixels of the end play drawn alone: 9,225 at +0, 15,415 at +150 ms, 3,905 at +500 ms | verified (logged) | spec 091 attempt 2 `notes.txt` lines 94-104 |
| F7 | Real footage: video `cmK_dLvMswc` ("Easiest league starter ever? - Tanky Shield Charge Build Act 1-5", PoE 1, 1080p, frames saved 1568 px wide), The Lower Prison, a sword-and-board character with Shield Charge on Q. Frames in `tools/agent-loop/runs/.web-cache/video/cmK_dLvMswc/1222-1224-0.1/`, frame fNNN at t = 1222.0 + (NNN - 1) x 0.1 s (ffmpeg `fps=10`; about ±0.1 s). Also `.../1220-1240-1/f004.jpg` (t = 1223 s, the same dash). **The planner's own reading** (by eye, 1568 px frame): H (character height, f010, standing) about 105-110 px; dome across the charge about 180-195 px = **about 1.7 H** (f012, f014, f016); red streaks behind the dome about 235-280 px = **about 2.3 H** (f012, f014); end burst (bright yellow-white core with red wisps) about 180 px wide = **about 1.6 H** (f018). Colours: the dome orange-red, brightest near its front (about rgb 240, 150, 110 at the rim on f014), the streaks red | look verified on the frames; sizes **unverified** (read by eye) | frames opened: f010, f011, f012, f014, f016, f018, f019, f020, f023 |
| F8 | Timeline on the footage: f010 (1222.9 s) walking, no effect; f011-f016 (1223.0-1223.5 s) the dash: dome round the body, streaks behind, from the first frame; f018 (1223.7 s) the end burst, no dome left; f019 (1223.8 s) the burst's red wisps fading, larger and dimmer; f020 (1223.9 s) only a red ghost shield disc (about 0.7 H) where the charge ended; f023 (1224.2 s) nothing left. So: the dome lasts exactly the dash, the end burst is gone within about 0.2-0.5 s | approximate (±0.1 s) | same frames |

## What to look for in reference pictures
- **Dash (f012, f014, f016)**: a translucent orange-red half-shell round the upper body, open behind, brighter at
  the front rim; long red streaks trailing behind the character along the path; little dust on the dark floor.
- **End (f018, f019)**: a bright yellow-white flash in front of where the character stops, with red flame wisps
  spreading forward; within 0.1-0.2 s only dim red wisps; at f020 the ghost shield disc (out of scope).
- Measure every size in the character's own heights so the video's zoom (and the 1568 px scaling) cancels.

## Limits worked out
- **AC1's 20 %**: the planner's reading (F7) is by eye on a dark frame; a second reading within 20 % confirms it.
- **AC3 / AC4's 30-35 %**: against values read by eye (±10 %), with about 20 % room for the flat-picture drawing.
  Reachable: the dome is 111 px x stretch 2.40 before any scale (F5), our H is 130 px, so a 1.7 H dome (221 px)
  needs a scale of at most about 2 on one axis, which scope 4 allows per emitter.
- **AC4's 10 % at +200 ms**: the real dome is gone on the first frame after the dash (F8, ±0.1 s), so 200 ms (12
  updates) gives one frame step of room. `shield_charge.pet` #0's 1 s lifetime would keep it far longer: scope 4
  lets the dash part's meshes stop with the dash.
- **AC4's 15 % at +500 ms**: the real end is gone by f023 (+0.5 s); spec 091 logged 25 % there (F6), so the end
  part's lifetimes must shorten by about a half: scope 4's time scale.
- **AC8's particles**: per 300 px dash (0.383 s) the meshes add about 60.06 x 0.2 + 33.42 x 0.2 + 20 x 0.29 +
  8.35 x 0.29 + #3 = 12.0 + 6.7 + 5.8 + 2.4 + (a few) = about 30 particles over spec 091's dust peak of 376
  (F6), so one charge stays near 410 < 599. Overlapping charges are capped by the shared budget (599), which logs
  what it skips.
- **AC8's frame time**: the mesh pictures are painted once at loading (warm-up, as `ShieldCrushArt`), so drawing
  copies about 30 prepared pictures a frame; 16.7 ms average / 50 ms peak are spec 124's limits.

## Search queries used
- `video-frames.py search "path of exile shield charge marauder act 1 gameplay"`: `cmK_dLvMswc` (182 min, Act 1-5
  campaign with Shield Charge). Its Act 1 part: Lioneye's Watch at about 16:30, the Flooded Depths about 18:20, the
  Lower Prison from about 20:12.
- Other hits not used: `tezYveJ3dfg`, `ooFIz3feW8w` (Shield Crush leveling guides, may show Shield Charge too).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
