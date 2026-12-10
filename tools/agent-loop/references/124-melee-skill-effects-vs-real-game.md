# Reference: Molten Strike, Leap Slam and Shield Crush in PoE 1 (effects, timing)

Status: **verified** (game data table/file list) or **unverified**. Game data wins over the wiki
(`tools/agent-loop/GAME_DATA.md`). The look and timing are judged from real frames (`video-frames.py`),
because no table gives them.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Molten Strike: "Infuses your melee weapon with molten energies to attack with physical and fire damage. This attack causes balls of molten magma to launch forth from the enemies you hit, divided amongst all enemies hit by the strike. These will deal area attack damage to enemies where they land." | verified | T:activeskills r453 (`lookup.py activeskills Id==molten_strike`) |
| F2 | Leap Slam: "Jump through the air, damaging and knocking back enemies with your weapon where you land. Enemies you would land on are pushed out of the way." | verified | T:activeskills r24 (`Id==leap_slam`) |
| F3 | Shield Crush: "Swipe your shield, dealing area damage in three waves in front of you. Enemies can be hit by two of the waves where they overlap." | verified | T:activeskills r1747 (`Id==shield_crush`) |
| F4 | Molten Strike's landing effect file: `Metadata/Effects/Spells/molten_strike/moltenchunk_impact.ao` (miscanimated `MoltenStrikeProjectileImpact`). The other files (hit, chunk) are named in spec 089 and in `resources/poe/skills/moltenstrike/moltenstrike_particles.txt` | verified | T:miscanimated r375 |
| F5 | The three effects are already played from the game's particle files (specs 089, 090, 095); their notes say which emitters play and which 3D meshes are left out | verified | `tools/agent-loop/specs/089*.md`, `090*.md`, `095*.md` |
| F6 | Look in the game: Molten Strike hits with an orange-red flash, then glowing magma chunks arc out and burst into small fire splashes where they land; Leap Slam kicks up dust at take-off, the character rises in a short arc and lands with a dust ring and a small shock; Shield Crush sweeps three pale shock waves in succession in front of the character. Exact sizes, timings and colours | from play and wiki pictures; **unverified** until measured on frames |
| F7 | Character height in our sprite is about 130 px (spec 079), so measure everything on the video in the character's own heights; the video's zoom then cancels | verified (spec 079) | `tools/agent-loop/specs/079*.md` |
| F8 | 1 game unit = `Player.PIXELS_PER_UNIT` px (about 8.7) | **unverified** scale | TODO R1 |
| F9 | Hit-moment of a melee swing is about 0.5 of the swing (measured for Heavy Strike in spec 082) | measured on one video | `test/scenarios/Spec082SkillEffectsVsRealGame.java` |

## What to look for in reference pictures
- **Molten Strike**: the frame the weapon lands; the orange flash on the target; the number of chunks
  leaving (usually 1 to 3 per target at gem level 1); how high the arc is; the splash where they land and
  how long it stays (fire on the ground can last under a second).
- **Leap Slam**: the dust at the feet on the take-off frame; the character at the top of the arc (how
  many character heights above the ground); time from take-off to landing; the landing ring's width in
  character heights; whether it stays above or under the monsters.
- **Shield Crush**: the shield-forward frame; the three waves one after another (a few hundred ms in
  total), each a pale arc wider than the one before; the overlap region.
- Measure each effect's length and width in the character's own heights. Record video id and time of
  every frame used.

## Search queries for gameplay screenshots
- `path of exile molten strike marauder gameplay 1080p`
- `path of exile molten strike juggernaut league start act 1`
- `path of exile leap slam gameplay close up`
- `path of exile shield crush marauder gameplay`
- `poewiki Molten Strike`, `poewiki Leap Slam`, `poewiki Shield Crush` (skill pictures)
- Use `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`.
  Spec 082's video `EQYAeIBkVTA` (3.25 Sunder Marauder league start) has cached stills in
  `runs/.web-cache/video/EQYAeIBkVTA/`: check them first.

## Limits worked out
- AC8's particle limit (600) is spec 089's per-skill limit (peak live particles for one skill with its full
  ball count); the scenario plays three skills 40 updates apart, so their effects mostly do not overlap,
  and the logged peak is the real check. If the logged peak of any earlier spec scenario
  (`molten_strike_effect_frame_time`, `leap_slam_effect_frame_time`, `shield_crush_effect_frame_time`)
  is above 400, the implementer logs it and AC8 compares the sum of the three against 600 × 1.5.
- The 20 % and 25 % match limits are against values read by eye on a frame (±5 %), so they leave room
  for reading error; the video is the only source for these sizes.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
