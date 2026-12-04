# Reference: Hallowing Flame's effect (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the wiki.
The contents of `holy_flame_charge.ao` were not read when this was written (a raw `translate` of an `.ao` runs for minutes;
the planner only listed the folder and the table rows). The implementer's export (`hallowing_flame_particles.txt`) is the
source for every emitter number, so no particle-count limit was worked out in advance: AC9 asks for the bound from the
exported file and sets the limit at 1.5 times it. The time limits (16.7 ms average, 50 ms worst frame) are absolute and are
those of specs 105 to 107, which passed with similar effects.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The debuff's visual is `hallowing_flame_debuff_visual`: icon `Art/2DArt/BuffIcons/HallowingFlameDebuff.dds`, `BuffVisualOrbs` = `HallowingFlame` | verified | T:buffvisuals r2344 |
| F2 | `HallowingFlame` is a `Charge` orb type with art `HallowingFlameOrb` | verified | T:buffvisualorbs r204 (dumped 2026-12-04 with `lookup.py --dump buffvisualorbs`) |
| F3 | `HallowingFlameOrb` -> `metadata/effects/spells/supports/hallowing_flame/holy_flame_charge.ao` | verified | T:miscanimated r7997 |
| F4 | The folder `metadata/effects/spells/supports/hallowing_flame/` holds exactly that one file | verified | data tool `list` |
| F5 | Hallowing Flame lasts 6 s (`hallowing_flame_duration_ms` 6000); the next hit on the monster takes 30 % extra fire, then the flame is gone | verified (spec 103's numbers) | T:grantedeffectstatsets r13016; spec 103 |
| F6 | Spectral Throw's `SpectralSpinningWeaponAttach` r1865 is a 3D attach: left for a later spec | verified (lookup) | T:miscanimated r1865 |
| F7 | Look in play, from memory: small pale-gold / orange flames or orbs on and around the flamed monster while the debuff lasts, with the debuff icon on its life bar | **unverified** | W:Hallow_Support, W:Hallowing_Flame, picture or video |
| F8 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md; spec 087 |
| F9 | Whether the orb effect loops while the buff lasts or is one-shot, and which bone it attaches to | **unverified**: read in the export (`start`, `attach`, `emitter_duration`) | the exported file |

## What to look for in reference pictures
- Flames on the monster's body vs only the icon; their colour (gold-white / orange), size in monster heights, whether they
  circle or sit on the body.
- What happens when the flame is consumed (a burst, or the flames just stop). Shapes and times matter more than exact colour.

## Search queries for gameplay screenshots
- `path of exile hallow support gameplay` / `path of exile hallowing flame debuff`
- `poewiki Hallow_Support`
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile hallow support templar"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
