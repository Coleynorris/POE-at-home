# Reference: the Fireball played from the game's particle data

Status of each fact: **verified** (the exported particle file, which was read from the installed game by
`export_particles.py`, spec 085; or a table row) or **unverified**. Game data wins over the wiki
(`tools/agent-loop/GAME_DATA.md`). The look is judged from real frames (`video-frames.py`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Fireball projectile plays `metadata/effects/spells/fireball/fireball_new2.ao` (loop `fireball`, on impact `fireball_explode`); the area burst is `explode_new2.ao` (`animate`) | verified; no table row names `explode_new2.ao` (as in `fireball_effect_notes.md`) | T:projectiles r0 `Metadata/Projectiles/Fireball`; `resources/poe/skills/fireball/fireball_particles.txt` lines 7–10 |
| F2 | The file holds 11 emitters and 2 trails; 3 are distortion emitters (`poison_shimmer`, `distortion_gradiant`, `shockwave_base_distortion`), 1 is drawn on a 3D mesh (`fire_scroll_bc7`); 83 `raw` lines | verified | `fireball_particles.txt` `count` lines 30–38 |
| F3 | In flight (`start 0 fireball midline`): `point.pet` index 1 sparkling (AlphaTest, lifetime 0.3 s, 62.2 per second, size 0), index 2 fire bits (2×2 flip-book, AlphaTest, lifetime 0.5 s, size 23.5 → 73.2 units `Smooth`, 42.7 per second, alpha 1 at birth); index 0 is a distortion (lifetime 0.7 s, 7.1 per second) and index 3 the mesh. Both infinite while the effect plays | verified | `fireball_particles.txt` lines 41–345 |
| F4 | Trails of `fire.trl` (`start 0 fireball trl`): `fire_bits_trail_dxt5` (lifetime 0.3 s, colour 1, 0.39, 0, alpha 0.86, width 0 → 0.6 `Smooth`) and `aoe_trail_dxt5` (lifetime 0.245 s, colour ~0.99 grey, alpha 0, width 0.35 → 0) | verified | lines 787–944 |
| F5 | On impact (`fireball_explode midline`): `point_impact.pet` index 1 flash `geodite_flash_dxt5` (lifetime 0.15 s, size 409.5 → 129, alpha 1, 245 per second over a 0.01 s burst), index 2 smoke `channel_smoke_02_dxt5` (lifetime 0.7 s, size 39.9 → 160.8, alpha 1, 757 per second over 0.01 s), index 0 distortion (0.2 s) | verified | lines 431–785 |
| F6 | The area burst (`explode_new2.ao`, `animate`): `splode.pet` ring `aoe_ring_dxt5` (AdditiveBlend, lifetime 0.22 s, size 20.8 → 555.5 units, colour 2, 1.24, 0.51, 275 per second over 0.01 s); `splode_circ.pet` index 0 shock wave `shockwave_dxt5` (AlphaBlend, 0.3 s), index 1 distortion (0.3 s), index 2 `sparkling_dxt5` (AlphaTest, 0.4 s) | verified | lines 948–1411 |
| F7 | Emitters have a `*_variance` for speed, size and lifetime (e.g. lifetime 0.7 ± 0.1 on the shimmer): the game rolls each particle inside it. The distribution is **unverified** (uniform used) | **unverified** | `lifetime_variance 0.1`, `speed_variance 25.65` lines 78, 114 |
| F8 | A curve's `Linear` and `Smooth` points: `Linear` is a straight line between key points; `Smooth` is an eased one (shape **unverified**: smoothstep is the assumption) | **unverified** | the file's interpolation words; no document of the format |
| F9 | The Fireball's area of effect: radius 10 units at gem level 1 → `FireballArt.AREA_DIAMETER` px; the build's old explosion was scaled so the ring's lit edge ends at that diameter. The game's unit-to-pixel scale for particle sizes is **unverified** | radius verified, scale **unverified** | T:grantedeffectstatsetsperlevel r0; `FireballArt.java` |
| F10 | Old, eye-tuned numbers to remove: flash alpha held near full for 100 ms and drawn 230 → 174 px over 14 updates with glow 2.5; ring life 30 updates, alpha held; shock wave life 30 updates; smoke tinted dark brown with life 30 updates | verified (in the repo) | `resources/poe/skills/fireball/fireball_effect.txt` lines 28–40 |
| F11 | Player vs file format: `rate` is particles per second; with `emitter_duration 0.01` the burst is `rate × 0.01` particles (275 × 0.01 ≈ 3 for the ring, 757 × 0.01 ≈ 8 for the smoke); a rate under 1 per frame needs a carry-over, not rounding | verified for the values, the rule is the player's | `fireball_particles.txt` |

## What to look for in reference pictures
- **In flight**: a bright yellow-white core with an orange body, small sparks around it and a long orange
  streak behind it that thins to a point. About half the height of a Drowned. The flames flicker (the 2×2
  flip-book switches frames).
- **Impact**: a white-yellow flash for the first 100–150 ms, a ring of fire spreading on the ground in the first
  quarter second, crescent shock waves flying out, grey-brown smoke that rises and fades by about 0.7 s.
  Nothing left after about 1 s.
- Whether the ring is flat on the ground (an ellipse in this camera) and the smoke faces the camera.
- What the game draws that we leave out: a heat ripple around the flash (distortion) and glowing scroll mesh.

## Search queries for gameplay screenshots
- `path of exile fireball explosion close up`
- `path of exile fireball twilight strand`
- `poewiki Fireball` (the skill page's pictures)
- `path of exile fireball new effect 3.15` (the `_new2` effect set)
- YouTube: "Path of Exile Fireball Witch league start Twilight Strand". Use
  `python -X utf8 tools/agent-loop/video-frames.py search "<query>"`, then
  `video-frames.py frames <id> <start> <end> [every]`, and write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
