# Reference: Shield Crush's effect (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the
wiki. The contents of the effect files were not read when this was written (the tool could not be run during
planning): the implementer's export (`shield_crush_particles.txt`) is the source for every emitter number.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Shield Crush is active skill `shield_crush` (T:activeskills r1747): "Swipe your shield, dealing area damage in three waves in front of you. Enemies can be hit by two of the waves where they overlap." Types Attack, RequiresShield, Melee, Area, Multistrikeable, Physical; action type `ShieldWaves` | verified | T:activeskills r1747 |
| F2 | The granted effect is `ShieldCrush` T:grantedeffects r12392, cast time 1000, no `Animation` column (`ShieldBash` is the older `GAKiloavaShieldCrush` r7613) | verified | T:grantedeffects r12392, r7613 |
| F3 | The swipe effect: `ShieldWaveSwipe` -> `Metadata/Effects/Spells/shield_waves/shield_swipe.ao` (also a `shield_swipe.epk`); fire variant `ShieldWaveSwipeFire` -> `fire_shield_swipe.ao` | verified | T:miscanimated r5703, r5704 |
| F4 | The wave effect: `ShieldWaveCone` -> `Metadata/Effects/Spells/shield_waves/wave.ao`; fire variant `ShieldWaveConeFire` -> `fire_wave.ao`; both EffectCategory 4, `unknown_0` 350 (meaning unknown) | verified (values); meaning **unverified** | T:miscanimated r5698, r5699 |
| F5 | Emitters on file: `pet/shield_swipe/midline.pet`; `pet/wave/end_fwdline.pet`, `grd_fwdline.pet`, `grd_move_midline.pet`, `grd_move_side_fwdline.pet`; fire copies under `pet/fire_wave/` and `pet/fire_shield_swipe/` | file names verified; contents **unverified** | game file list `metadata/effects/spells/shield_waves/*` |
| F6 | Materials include `swipe_r`, `beam_grad_r`, `grd_cone_scratch_r`, `cone_rays_r`, `rock_debris_*`, `smoke_flipbook_ipct_*`, `impact_shield_*`, `caustics_r`, plus `zoom_distort_r` and `swipe_distort_r` (names suggest screen distortions the project can't draw) | file names verified; use **unverified** | game file list |
| F7 | Which of the three waves plays which effect (one `wave.ao` for each, or a different one for the third) is not in the tables read here; the spec assumes one `wave.ao` play per wave | **unverified** | none |
| F8 | The project's rules (three waves 0.15 s apart, reaches 90 / 150 / 210 px, 100 degree arc) are spec 030's guesses, not game numbers; the game's wave size lives in the skill's stat set (radius from `GrantedEffectStatSetsPerLevel` StatSet `ShieldCrush`) and in the effect's own scale | **unverified** (project side) | specs 030, `SkillEffects.WAVE_*` |
| F9 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F10 | `lifetime_variance` is read as a share of the lifetime | **unverified** | spec 087 reference |
| F11 | Look in play, from memory: the character swings the shield and a cone of dust, ground scratches and light rays rolls out in front, three times, each longer than the last, ending in a small burst at the far edge | **unverified** | W:Shield_Crush picture or video |

## What to look for in reference pictures
- How many waves show at once and whether each is a band (hollow arc) or a filled cone.
- The reach of each wave in character heights (which cancels the zoom), and how long each stays.
- Whether the ground shows scratches or dust left behind, and for how long.
- Whether the shield swipe has its own flash at the character before the waves leave.
- The overlap of waves 1 and 2, and 2 and 3: does the picture show the shared part brighter?
- Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile shield crush gameplay marauder`
- `path of exile shield crush skill effect three waves`
- `poewiki Shield_Crush` (the page's picture)
- `path of exile shield crush act 1 enemy at the gate reward gem`
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile shield crush"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
