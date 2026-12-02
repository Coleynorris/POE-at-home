# Reference: Melee Splash's effect (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the
wiki. The contents of the effect file were not read when this was written (the data tool could not be run during
planning): the implementer's export (`melee_splash_particles.txt`) is the source for every emitter number.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Melee Splash is the support gem `SupportMeleeSplash` ("Melee Splash Support"), no animation of its own | verified | T:grantedeffects r2614 (`SupportMeleeSplashRoyale` r2615 is a Royale copy, not used) |
| F2 | Its effect: `MeleeSplash` -> `Metadata/Effects/Spells/supports/melee_splash/melee_splash.ao`, EffectCategory 2, `unknown_0` 200 (meaning unknown), hash 2615483429 | verified (values); meaning **unverified** | T:miscanimated r3368 |
| F3 | The splash hits the monsters around the struck one for 40 % less damage; area of effect more 0 / 3 / 6 / 9 / 12 / 15 % at gem levels 1 to 6 | verified | T:grantedeffectstatsets r2623; T:grantedeffectstatsetsperlevel from r24664 (spec 057) |
| F4 | The project's radius (90 px at level 1, 103.5 px at level 6) is spec 057's guess, not a game number | **unverified** (project side) | spec 057, `SkillStats` |
| F5 | The `.pet` / `.trl` files the `.ao` names, and whether it plays on every splashed monster or once per swing, are not known here | **unverified** | read `melee_splash.ao` after export |
| F6 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F7 | `lifetime_variance` is read as a share of the lifetime | **unverified** | spec 087 reference |
| F8 | Look in play, from memory: a short ground shockwave or burst of dust at each monster the splash reaches, smaller than a Ground Slam | **unverified** | W:Melee_Splash_Support picture or video |
| F9 | Vigilant Strike has no effect file of its own: `VigilantStrike` r5087 has only the `HeavyStrike` animation; its look is the Fortify buff (spec 093) | verified | T:grantedeffects r5087, T:activeskills r618 |

## What to look for in reference pictures
- Whether the splash shows at every monster hit or only around the main target, and how long it stays.
- The splash's radius in character heights (which cancels the zoom), compared with the monster's body.
- Whether it is a flat ring on the ground, a burst of dust, or something standing up from the ground.
- Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile melee splash support gameplay`
- `path of exile melee splash heavy strike marauder area`
- `poewiki Melee_Splash_Support` (the page's picture)
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile melee splash support"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
