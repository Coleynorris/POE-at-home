---
id: 126-refactor-molten-effects
title: Move Molten Strike's balls, hits and landings out of SkillEffects into MoltenEffects
todo_item: RF01 Refactor round: one clear clean-up of the code after every 10 accepted features
completes_item: no
reference: 126-refactor-molten-effects.md
scenarios: molten_strike_use, molten_strike_numbers, molten_strike_effect, qa_skill_molten_strike, bleed_use, melee_splash_use, fireball_art_flight
---

## Goal
`SkillEffects` (2,253 lines) is the longest of the classes `docs/STRUCTURE.md` lists as not to grow, and
RF01's "Next candidates" names "the rest of `SkillEffects`" first, molten balls among them. Molten Strike's
effects are one family with no other user: the `MagmaBall` class, the balls' constants, the hit / fading /
landing plays, throwing and moving the balls, their test hooks and their drawing. Move them into one new
class `Exile.effects.MoltenEffects`, owned by `SkillEffects` like `CrushEffects`, `ThrowEffects` and the
others. Nothing plays, rolls or looks different.

## Scope
1. New class `src/Exile/effects/MoltenEffects.java` (`public final class MoltenEffects`), built by
   `SkillEffects` as a field `final MoltenEffects molten = new MoltenEffects(this);` beside `crush`,
   `throwEffects`..., with a getter `public MoltenEffects getMolten()` beside `getCrush()`.
2. Move into it, with their comments, and remove from `SkillEffects` (no copy, no delegating method left
   behind):
   - the constants `BALL_MIN_DISTANCE`, `BALL_MAX_DISTANCE`, `BALL_RADIUS`, `BALL_ARC_DEGREES`,
     `BALL_FLIGHT_UPDATES`, `BALL_ARC_HEIGHT`, `BALL_STEP`, `MAGMA_SIZE`, `MAGMA_GLOW_SIZE`, `TRAIL_STEPS`,
     `MAGMA_GLOW`, `MAGMA_COLOURS`, `MAGMA_STOPS`, `STRIKE_BURST_RADIUS` (today `SkillEffects.java` lines
     207-236, without `BURST_UPDATES`);
   - the class `MagmaBall` (lines 239-310), as the nested class `MoltenEffects.MagmaBall`, same members;
   - the fields `moltenArt`, `moltenHits`, `moltenFading`, `moltenLandings`, `moltenPlays`, `lastMoltenHit`,
     `lastMoltenLanding` (lines 70-79) and `balls` (line 848);
   - the methods `addMoltenHit`, `throwBalls`, `outerLandingRadius`, `lastOpenPoint`, `updateBalls`,
     `countBalls`, `getLastMoltenHit`, `getLastMoltenLanding`, `countMoltenPlays`, `countMoltenParticles`,
     `moltenPositions`, `countMoltenTrailPoints`, `countMolten`, `getMoltenArt`, `ballAt`, `drawBall`;
   - the two Molten Strike blocks of drawing: the one in `draw` (lines 1670-1687: balls in flight or the old
     ball, then the plays' camera-facing parts) and the one in `drawGround` (lines 2009-2019: the flat parts).
     They become two methods of `MoltenEffects` (for example `drawAir(Canvas)` and `drawGround(Canvas)`)
     that `SkillEffects.draw` and `SkillEffects.drawGround` call **at the same place** as the blocks
     stood, so the drawing order stays: slams, impacts, Molten Strike, Flamewood in `draw`; Fireball impacts,
     Molten Strike, Leap Slam in `drawGround`.
3. Stay in `SkillEffects` (shared with the Fireball, line 2185): the record `Burst`, the list `bursts`,
   `BURST_UPDATES`, `addBurst`, `countBursts` and the bursts' drawing. The bursts fade today at the start of
   `updateBalls` (lines 1334-1338): move those lines into a package-private `SkillEffects.fadeBursts()` that
   `MoltenEffects.updateBalls` calls first, so they fade at the same moment of the update as now.
   Also stay: `random`, `playSeed`, `nextPlaySeed()` and `seed(long)`. `MoltenEffects` draws its rolls from
   `effects.random` and its play seeds from `effects.nextPlaySeed()`, in the same order as today, so a seeded
   run rolls and plays the same.
4. Callers: `ZoneScene` (line 519: `effects.getMolten().updateBalls(...)`), `MoltenStrikeBehaviour`
   (`addMoltenHit`, `throwBalls`), `PlayerCombat.countMagmaBallsInFlight`, `CombatLog` (`List<MoltenEffects.MagmaBall>`),
   `test/unit/UnitTests.java` line 78 (`MoltenEffects.BALL_MIN_DISTANCE`...), and the scenarios that call the
   moved members (`Spec028MoltenStrike`, `Spec031AttackSupportsBleedMomentumAncestral`, `Spec035LioneyesWatchMap`,
   `Spec057MeleeSplashLifetap`, `Spec062FireballEffectArt`, `Spec089MoltenStrikeParticleEffect`,
   `Spec124MeleeSkillEffectsVsRealGame`) call them through `getMolten()` / `MoltenEffects`.
   **Text inside the scenarios' `note(...)` strings is not changed**, even where it names
   `SkillEffects.BALL_MIN/MAX_DISTANCE` or "SkillEffects.addMoltenHit": the notes must stay word for word.
5. The class comment at the top of `SkillEffects` and the `Exile.effects` row of `docs/STRUCTURE.md` (and the
   "family of effects" row's list) name `MoltenEffects` beside the other families.
6. Before changing code, play the scenarios of this spec on the base commit and keep that folder as the
   baseline:
   `powershell -NoProfile -File tools/agent-loop/smoke.ps1 -Scenarios "<the seven names>" -OutDir <run>/baseline`,
   then the same with `-OutDir <run>/after -Baseline <run>/baseline` after the change. Keep both outputs.

## Out of scope
- Any other family of `SkillEffects` (projectiles and arrows, leap / charge / warcry plays, marks and numbers,
  flashes and slams): later rounds.
- The shared "one small interface for a family" that RF01 mentions: not in this round.
- Renaming the moved members, changing their numbers, comments' facts or behaviour; fixing anything found.
- `PlayerCombat`, `ZoneScene` beyond the call changes in Scope 4.
- Comparing with the real game: nothing changes on screen, so no reference pictures are needed.

## Acceptance criteria
AC1. `src/Exile/effects/MoltenEffects.java` exists in package `Exile.effects` and declares the members listed in
Scope 2; `SkillEffects.java` declares none of them: a search of `SkillEffects.java` for
`MagmaBall|moltenHits|moltenFading|moltenLandings|moltenPlays|moltenArt|\bballs\b|BALL_(MIN_DISTANCE|MAX_DISTANCE|RADIUS|ARC_DEGREES|FLIGHT_UPDATES|ARC_HEIGHT|STEP)|MAGMA_|TRAIL_STEPS|STRIKE_BURST_RADIUS|throwBalls|updateBalls|drawBall|ballAt|lastOpenPoint`
finds no match outside comments (`//` lines). `BALL_SIZE` (the Fireball's) stays in SkillEffects and is the
only expected `BALL_` match. The reviewer runs the search and lists what it finds.
AC2. Size: `SkillEffects.java` has at most 1,960 lines (from 2,253; the moved parts are about 350 lines,
see the reference), and `MoltenEffects.java` at most 450 lines. Counted as the number of lines of the file
(`(Get-Content <file>).Count`); the implementer logs both counts before and after in its summary.
AC3. No delegating copies: `SkillEffects.java` declares none of the method names listed in Scope 2 (under any
access), and the only method it declares whose name contains `Molten` or `Magma` is the getter `getMolten()`
(the Fireball's methods such as `drawFireball` are not concerned). The reviewer searches the method
declarations of `SkillEffects.java` for those names and lists what it finds.
AC4. Same behaviour: the `-Baseline` run of Scope 6 over the seven scenarios of the front matter ends with exit
code 0, prints "ok" for each of the seven and no `DIFF` line (smoke.ps1 compares each `notes.txt` with the
baseline's, ignoring only `smoke-ignore.txt`'s timings and frame numbers). The implementer puts both outputs
(the baseline run and the compared run) in the attempt's folder; the reviewer reads them, and may rerun the
compared command.
AC5. The unit tests pass: `powershell -NoProfile -File tools/agent-loop/unit-tests.ps1` exits 0 and reports the
same number of checks as on the base commit (both numbers in the summary).
AC6. The bursts still fade at the start of `MoltenEffects.updateBalls` through `SkillEffects.fadeBursts()` and
the two drawing calls stand where the moved blocks stood (Scope 2 and 3): the reviewer reads `updateBalls`'
first statement and the lines around the two calls in `draw` and `drawGround` in the diff.
AC7. `docs/STRUCTURE.md` names `MoltenEffects` in the `Exile.effects` package row or the "family of effects"
row, and the class comment of `SkillEffects` names it among the families (read in the diff).

## Capture scenarios
All exist; none is new and none is changed except for the calls of Scope 4. They are played twice (base commit
and after the change) by smoke.ps1 with seed 1, and only their notes are compared.
- `molten_strike_use` (Spec028, in the smoke set): strikes, balls landing, fire bursts counted.
- `molten_strike_numbers` (Spec028): the balls' numbers and landing distances.
- `molten_strike_effect` (Spec089): the particle plays: counts, positions, seeds, the old look's constants.
- `qa_skill_molten_strike` (Spec124): landing distances and arc height against the video's numbers.
- `bleed_use` (Spec031, in the smoke set): reads `getLastMagmaBalls` and the `BALL_*` limits.
- `melee_splash_use` (Spec057): reads `getLastMagmaBalls`.
- `fireball_art_flight` (Spec062): throws a ball through `throwBalls` and uses the shared fire bursts.

## Allowed differences
- Lines of `notes.txt` that `smoke-ignore.txt` drops (timings, FPS, frame numbers).
- The line numbers in comments that point into `SkillEffects` may be dropped or changed.

## Spec changes
- 2026-12-10: AC1: the search pattern contained `BALL_` -> it contains `BALL_(MIN_DISTANCE|MAX_DISTANCE|RADIUS|ARC_DEGREES|FLIGHT_UPDATES|ARC_HEIGHT|STEP)`, and `BALL_SIZE` is named as the only expected `BALL_` match. Why: `SkillEffects.java` line 55 declares the Fireball's `BALL_SIZE` and line 1874 uses it; it is not in Scope 2 and Out of scope keeps other families, so a correct refactor still matched `BALL_` on two non-comment lines.
