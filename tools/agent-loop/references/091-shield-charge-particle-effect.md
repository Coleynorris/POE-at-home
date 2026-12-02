# Reference: Shield Charge's effects (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the
wiki. The contents of the effect files were not read when this was written: the implementer's export
(`shieldcharge_particles.txt`) is the source for every emitter number.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Shield Charge is the granted effect `ShieldCharge` (T:grantedeffects r216), active skill `shield_charge` (T:activeskills r16), cast time 1000 ms, skill types Attack, RequiresShield, Melee, Area, Movement, Travel, Physical | verified | T:grantedeffects r216; T:activeskills r16 |
| F2 | No `miscanimated` row names its effect (`lookup.py miscanimated Id~=harge` returns nothing); `activeskills` r16 has no effect-file column | verified (absence) | T:miscanimated, T:activeskills r16 |
| F3 | The files hold three generations: `metadata/effects/spells/shield_charge/rig.ao`; `shield_charge_002/` (`shield_charge/shield_charge.ao`, `shockwave_charge/shockwave_charge.ao`, `impact/impact.ao`); `shield_charge_003/` (`shield_charge.ao`, `shield_impact.ao`, `impact_aoe.ao`, `circle_aoe.ao`, `kickup.ao`, `shield_charge_impact_audio.ao`, `charge_dash.epk`, `ghost_shield.epk`, `shield_hit_flash.epk`, `shield_fade.epk`, `shield_fade_in.epk`, `graph/emissive_mult_bytime_alloutputs.fxgraph`) | verified | `poe_data_tools list "metadata/effects/spells/shield_charge*/**/*"` |
| F4 | Which generation the installed game plays: taken as `_003` (highest number, newest). The older ones may be unused leftovers | **unverified** | none |
| F5 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F6 | `lifetime_variance` is read as a share of the lifetime | **unverified** | spec 087 reference |
| F7 | The project's dash (distance, speed, damage scaling, push, stun) comes from spec 056, not from the effect files | unverified against data | `references/056-shield-charge.md` F4–F10 |
| F8 | Look in play: the character rushes forward with the shield held out; dust or a streak kicks up along the path; a hit flash and a ring or shockwave mark the end at the target. The `ghost_shield` file suggests a faint shield image (probably a model, not drawn here) | **unverified** (from file names and wiki pictures) | W:Shield_Charge |

## What to look for in reference pictures
- Along the dash: dust, a streak or trail behind the feet, how long it stays, its size in character heights
  (which cancels the zoom).
- At the end: a ring, flash or dust burst at the target, its size against the character, how long it stays
  (under about a second?).
- Whether a glowing shield shape shows in front of the character (the ghost shield).
- Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile shield charge skill effect marauder`
- `path of exile shield charge gameplay act 1`
- `poewiki Shield_Charge` (the skill page's pictures)
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile shield charge marauder act 1"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
