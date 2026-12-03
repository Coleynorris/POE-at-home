# Reference: Vitality's aura effect (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the
wiki. The contents of the effect files were not read when this was written: the implementer's export
(`vitality_particles.txt`) is the source for every emitter number.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Vitality's buff visual is `player_aura_life_regen`, icon `Art/2DArt/SkillIcons/auraregen.dds` (the skill's icon, T:activeskills r241) | verified | T:buffvisuals r172 |
| F2 | Its `EPKFiles1` is `Metadata/Effects/Spells/monsters_effects/aura/affected_player.epk`; its `EPKFiles2` is `Metadata/Effects/Spells/monsters_effects/aura/player_auras/life_regen/life_regen.epk` | verified | T:buffvisuals r172 |
| F3 | Which of the two lists is the caster's look and which the look of an affected character is not stated in the table | **unverified** | T:buffvisuals column names only |
| F4 | `player_auras/life_regen/` also holds `aura_in.ao`; the other aura buffs (`player_aura_speed_talisman`, `player_aura_mana_regen`) share `affected_player.epk` | file list verified; use **unverified** | `all_files.txt`, T:buffvisuals |
| F5 | Files with "vitality" or "life_regen" in their names that are NOT this aura's: `microtransactions/spells/player_auras/vitality/*` (cosmetic), `monsters_effects/aura/vaal_auras/caster/vitality_caster.epk`, `monster_buff/life_regen/*`, `supports/divine_sentinel/*`, `totems/spells/life_regen/*` | file list verified; exclusion reasoning **unverified** | `all_files.txt` |
| F6 | The skill: T:grantedeffects r1990 `Vitality`, active skill `vitality` (T:activeskills r241); tags Spell, Area, Buff, HasReservation, Aura, Instant, Cooldown. Its rules, numbers and icon are spec 059's | verified | tables; spec 059 |
| F7 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md "Particle effect files"; spec 087 |
| F8 | `lifetime_variance` is read as a share of the lifetime | **unverified** | spec 087 reference |
| F9 | Look in play: Vitality shows a faint red/pink glow and small rising sparks or a ring around the character's feet while the aura is on, and a pulse when it is cast. This is memory of play, not looked up | **unverified** | W:Vitality pictures |
| F10 | Whether the `.epk` loops for as long as the aura is on is read from each block's `infinite` / `emitter_duration` in the export | **unverified** | the export |

## What to look for in reference pictures
- Whether anything is drawn on the character while the aura is on; its place (feet ring, body glow, rising
  particles) and size in character heights (which cancels the zoom).
- Whether it pulses or is steady; whether the switch-on has a burst that the steady look does not.
- The colour: red or pink for life, against Grace's and Clarity's blue or white.
- Whether the effect stops at once when the aura is switched off.
- Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile vitality aura effect`
- `path of exile vitality gem marauder aura gameplay act 1`
- `path of exile life regeneration aura visual effect`
- `poewiki Vitality`, `poewiki Aura` (the pages' pictures)
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile vitality aura"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
