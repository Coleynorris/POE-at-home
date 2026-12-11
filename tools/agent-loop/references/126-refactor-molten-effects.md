# 126 refactor-molten-effects: reference

A refactor round (TODO RF01): no game behaviour changes, so there is no PoE 1 fact, game data row or
reference picture to compare with. No `lookup.py` row is cited and no video frame is needed. What a reviewer
needs is below: where the code is today, the size arithmetic behind AC2, and why the seven scenarios cover
the move.

## Where the family is today (`src/Exile/effects/SkillEffects.java`, 2,253 lines, base commit 135a8e6)
| What | Lines | Lines moved |
|---|---|---|
| Molten Strike's art, plays, last hit / landing fields | 70-79 | 10 |
| Ball constants and the old look's constants (`BALL_*`, `MAGMA_*`, `TRAIL_STEPS`, `STRIKE_BURST_RADIUS`) | 207-236 | 30 |
| `MagmaBall` | 239-310 | 72 |
| `balls` | 848 | 1 |
| `addMoltenHit` | 1246-1256 | 11 |
| `throwBalls` | 1264-1292 | 29 |
| `outerLandingRadius`, `lastOpenPoint` | 1309-1328 | 19 |
| `updateBalls` (lines 1334-1338, the bursts' fading, stay as `fadeBursts`) | 1330-1382 | 48 |
| `countBalls` | 1384-1386 | 3 |
| Test hooks (`getLastMoltenHit` ... `getMoltenArt`) | 1392-1454 | 63 |
| `ballAt` | 1463-1467 | 5 |
| Drawing block in `draw` | 1670-1687 | 18 |
| Drawing block in `drawGround` | 2009-2019 | 11 |
| `drawBall` | 2069-2085 | 17 |
| **Total** | | **337**, plus about 15 blank lines between them: about 350 |

Added to `SkillEffects`: the `molten` field and its comment, `getMolten()`, `fadeBursts()` and two draw calls,
about 15 lines. Expected size: 2,253 - 350 + 15 = about 1,920 lines. AC2's limit of 1,960 leaves 40 lines of
room. Expected `MoltenEffects`: about 340 lines moved, plus package, imports, class header, constructor and
the two draw methods' headers (about 30), so about 370 lines. AC2's limit of 450 leaves about 20 % room.

Line numbers were read from the file at the base commit in this planning session. Count with the Read tool or
`(Get-Content <file>).Count`.

## What stays shared (why Scope 3 keeps it in `SkillEffects`)
- `Burst`, `bursts`, `BURST_UPDATES`, `addBurst`, `countBursts`: the Fireball's end (line 2185,
  `addBurst(lastEnd[0], lastEnd[1], FireballArt.AREA_DIAMETER / 2.0)`) also adds bursts. Today they fade only
  inside `updateBalls`, which `ZoneScene` calls once an update (line 519). Calling `fadeBursts()` first in
  `MoltenEffects.updateBalls` keeps that moment.
- `random` (`GameRandom.create("skill effects")`) carries the projectiles' rolls too (lines 1538-1574), and
  `nextPlaySeed()` seeds every family's plays. If `MoltenEffects` got its own random or seed counter, a seeded
  run would roll different landing points. `molten_strike_effect`, `molten_strike_numbers` and
  `qa_skill_molten_strike` log those points, so AC4 would show it.

## Why these seven scenarios
Each one calls a moved member or logs what it produces. They were found by searching `test/scenarios` for
`MagmaBall|throwBalls|updateBalls|BALL_|outerLandingRadius|addMoltenHit|getLastMolten|countMolten|moltenPositions|getMoltenArt|countBalls|countBursts`:
Spec028 (`molten_strike_use`, `molten_strike_numbers`), Spec031 (`bleed_use`), Spec057 (`melee_splash_use`),
Spec062 (`fireball_art_flight`), Spec089 (`molten_strike_effect`), Spec124 (`qa_skill_molten_strike`).
Spec035 also calls `countBalls` (a sum of effect counts in the town). It only needs the call changed, and the
build checks that.
The frame-time scenarios of these classes are left out: their notes are mostly timings that the baseline
comparison ignores.

Some notes contain the text "SkillEffects.BALL_MIN/MAX_DISTANCE" (Spec124 lines 132, 466) and
"SkillEffects.addMoltenHit" (Spec089 line 785). That text is part of the notes the baseline compares, so it
stays as it is (spec Scope 4).
