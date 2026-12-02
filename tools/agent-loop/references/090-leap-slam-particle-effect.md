# Reference: Leap Slam's effects (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the
wiki. The contents of the effect files were not read when this was written: the implementer's export
(`leapslam_particles.txt`) is the source for every emitter number.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Leap Slam is the granted effect `LeapSlam` (T:grantedeffects r113), active skill `leap_slam`, cast time 1400 ms | verified | T:grantedeffects r113 |
| F2 | The effect file for the skill is `LeapSlam` = `Metadata/Effects/Spells/leapslam/rig.ao` | verified (name and path in the row); that the Marauder's skill plays it: **unverified** | T:miscanimated r437 |
| F3 | `GoatLeapSlam` (r438, `goat_slam_02/goatslam.ao`) and `KaomLeapSlam` (r439) are monsters' leaps: not this slice | verified | T:miscanimated r438, r439 |
| F4 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F5 | `lifetime_variance` is read as a share of the lifetime | **unverified** | spec 087 reference |
| F6 | The project's jump (0.5 s, slam radius 15 units, knock-back) comes from spec 058 and the wiki, not from the effect file | unverified against data | spec 058; W:Leap_Slam |
| F7 | Look in play: the character leaps in an arc, kicks up dust at the takeoff, and the landing is a ground impact with a dust ring and flying debris, with a short flash; the weapon trail is the weapon's own (melee trail, not this file) | **unverified** (from play and wiki pictures only) | W:Leap_Slam |

## What to look for in reference pictures
- Takeoff: dust or a ring at the feet at the first frames, its size against the character's height (measure
  in character heights, which cancels the zoom).
- Flight: whether anything follows the character in the air (a trail, a glow) or only the shadow shows.
- Landing: a flat ring or dust cloud, debris, its size against the character, how long it stays (under about
  a second?), whether it matches the slam's reach.
- Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile leap slam skill effect marauder`
- `path of exile leap slam gameplay act 1`
- `poewiki Leap_Slam` (the skill page's pictures)
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile leap slam marauder act 1"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
