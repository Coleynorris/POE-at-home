# Reference: Steelskin and Fortify buff effects (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the
wiki. The contents of the effect files were not read when this was written: the implementer's exports
(`steelskin_particles.txt`, `fortify_particles.txt`) are the source for every emitter number.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Steelskin's buff is `quick_guard`; its effect file is `Metadata/Effects/Spells/maneuver_mechanics/Iron_Skin.epk` (icon `Art/2DArt/BuffIcons/QuickGuard.dds`) | verified | T:buffvisuals r1069 `quick_guard`, `EPKFiles1` |
| F2 | The Fortify buff's effect file is `Metadata/Effects/Spells/fortify/buff/fortifybuff.epk` (icon `Fortify.dds`) | verified | T:buffvisuals r423 `fortify`, `EPKFiles1` |
| F3 | The Fortify hit effect is `Metadata/Effects/Spells/fortify/hit/hit_fortify.ao` (effect category 4) | verified | T:miscanimated r572 `FortifyHit` |
| F4 | Other Fortify files exist: `fortify/surge/*` (weapon effects per weapon type), `fortify/onhit/*` (`fortressbuff`, `fortify_onhit`). No table row read here names them for the player's buff, so they are left out | file list verified; use **unverified** | game file list `Metadata/Effects/Spells/**` |
| F5 | `maneuver_mechanics/quickguardaudio.ao` and `quickguardendaudio.ao` are sound files, not pictures | file names verified; contents **unverified** | game file list |
| F6 | The Steelskin skill is `QuickGuard` T:grantedeffects r10973, cast time 0, active skill `steelskin` (T:activeskills r1491); Vigilant Strike T:grantedeffects r5087, animation HeavyStrike; their rules, numbers and buff icons are spec 053 and 054's | verified | `GemType.java` comments |
| F7 | Fortify's damage reduction (20 %) and Steelskin's absorb share are not in the tables the project reads; they are the project's (spec 053, 054) and not changed here | **unverified** | `Player.java` comments |
| F8 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F9 | `lifetime_variance` is read as a share of the lifetime | **unverified** | spec 087 reference |
| F10 | Look in play: Steelskin puts a steel-grey, metallic shimmer or plates around the character for its duration; Fortify shows a glowing ring or aura at the feet or a faint glow around the body while the buff lasts, and a flash when a hit is reduced. This is memory of play, not looked up | **unverified** | W:Steelskin, W:Fortify pictures |
| F11 | Whether the `.epk` buff files loop (emit as long as the buff is up) or play once is read from each block's `emitter_duration` / loop fields in the export; the game's rule for ending a buff effect is not in the tables | **unverified** | the export |

## What to look for in reference pictures
- Whether anything is drawn on the character while the buff is up, where (feet ring, body glow, around the
  weapon), and how large that is in character heights (which cancels the zoom).
- Whether the effect pulses, rotates or is steady; whether it appears with a burst at the start and a different
  look at the end.
- Fortify: the flash when the character is hit while fortified (its size, how long it stays).
- Steelskin and Fortify together on one character: do they overlap or look different enough to tell apart?
- Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile steelskin skill effect marauder`
- `path of exile fortify buff effect vigilant strike`
- `path of exile guard skill steelskin gameplay act 1`
- `poewiki Steelskin`, `poewiki Fortify`, `poewiki Vigilant_Strike` (the pages' pictures)
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile steelskin marauder"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
