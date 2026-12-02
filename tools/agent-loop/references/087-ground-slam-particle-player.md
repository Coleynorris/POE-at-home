# Reference: Ground Slam's particle effect (PoE 1)

Status of each fact: **verified** (checked on this PC, source named) or **unverified**.
The game data wins over the wiki. Rows are from `groundslam_particles.txt`
(`resources/poe/skills/groundslam/`, exported by spec 085) unless said.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Marauder's Ground Slam is T:activeskills r6, granted effect T:grantedeffects r9887 `GroundSlam` (cast time 1000 ms): a slam that sends a wave forward, more damage to closer enemies, increased stun chance | verified | T:activeskills r6, T:grantedeffects r9887; W:Ground_Slam |
| F2 | The impact effect is `metadata/effects/spells/ground_slam_02/groundslam_impact.ao` (T:miscanimated r367 `GroundSlamImpact`); its `.ao` has bones `wave`, `mid`, `cyl`, all started at time 0 of the `animate` animation | verified | file header lines 9–12, `start 0 animate …` lines |
| F3 | The old effect `groundslam/rig.ao` (animation `Str_groundslam_maul`, files `groundslam.pet`, `shockwave_smokewave*.pet`, `groundslammiddle*.pet`, `ground_slam_shocksmoke.pet`) is exported too (7 emitters) but is not the current one; which row the Marauder's skill plays is not in the dumped tables | verified for the files; **unverified** that the current game never plays the old one | header notes of the file |
| F4 | Flat emitters of the current effect: `wave.pet #0` flash2 additive, 1 particle (63.4/s × 0.01 s), 0.2 s, size 291.6 → 478.1, stretch 0.47 → 1.49, alpha 0, 1, 0.87, 0.68, 0.47, 0.23, 0, tint 2 / 1.2547 / 0.5714, `rotation_lock Velocity`, `face XYLock` | verified | lines 944–1053 |
| F5 | `ground_slam.pet #3` Dirt_Charge, alpha blend, 1124.7/s × 0.01 s = 11 particles, 0.32 s (variance 0.2), cone 0.597 rad, speed 651.6 → 59.2 → 65.2 world units/s, size 133.8 → 253.9 (±22.8), stretch 1.04 → 2.66 along the flight, alpha 1 → 0, `FaceCamera` | verified | lines 1426–1535 |
| F6 | `#4` dust_particles, luminance as alpha, alpha test, 461/s × 0.01 s = 5 particles, 0.5 s (variance 0.3), cone 0.565 rad, speed 1531.8 → 119.9, size 70.3 → 125.4 × emit scale 1.318, gravity −782.6, alpha 1 → 0.06, tint 0.1739 / 0.1242 / 0.0994 | verified | lines 1536–1655 |
| F7 | `ground_slam_dust_ring.pet #0` Dirt_Charge laid flat (`XYLock`), cylinder emitter, 217.5/s × 0.1 s = 22 particles, 0.5 s (variance 0.2), spread π (all round), speed 169.8, size 286.4 (±22.8), alpha 1 → 0 | verified | lines 1777–1896 |
| F8 | Not flat, so not played: `ground_slam.pet #0 #1` warp spheres (mesh + distortion), `#2` the shock-wave curtain on `shieldbarrier.fmt`, `#5` rock debris on `debris_rock9.fmt`, the rock spines (`clusterspines1-4.ao`, T:miscanimated r2175–r2178) | verified | same file, `unread mesh` lines |
| F9 | 7-point curves are over the particle's life; times in seconds, sizes and speeds in world units. How many world units make a game unit (and a pixel) is not in the tables | verified for the format; the scale is **unverified** (`Player.PIXELS_PER_UNIT / 10.87`, from `GroundSlamArt`) | GAME_DATA.md "Particle effect files" |
| F10 | How `lifetime_variance` is read (a share of the lifetime, or seconds) is not documented. `GroundSlamArt` read 0.2 as ±20 %; spec 086's reviewers asked to check it on video | **unverified** | spec 086 feedback |
| F11 | In play Ground Slam is a short cone of dust and rock that moves forward from the character, with dust round the impact and debris; the effect is on the ground, under the creatures, specks above | from play and wiki pictures; exact sizes and times **unverified** | W:Ground_Slam; spec 082 reference F6 |

## What to look for in reference pictures
- The frame the weapon meets the ground (+0), then +100, +200, +300, +600 ms: the rays flash forward,
  the dust grows to a cone and thins, the ring puffs at the feet, the specks fly and fall.
- Measure in the player's heights (about 130 px in our sprite, spec 079): the cone's length and its width at
  its end. The video's zoom cancels this way.
- On beach sand the dust is lighter and warmer than the ground; the dust ring is low and flat, the cone
  taller.
- The shapes are the point here, not the colour: the game lights the particles, the project cannot.

## Search queries for gameplay screenshots
- `path of exile ground slam marauder act 1`
- `path of exile ground slam skill effect close up`
- `poewiki Ground Slam` (the skill page's pictures)
- YouTube: "Path of Exile Marauder league start Ground Slam Twilight Strand". Use
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`, and write
  down the id and time of every frame used. Video EQYAeIBkVTA (3:43.2–3:43.5) was used by spec 082.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
