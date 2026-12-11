---
id: 138-refactor-movement-effects
title: Move Leap Slam's and Shield Charge's plays out of SkillEffects into MovementEffects
todo_item: RF01 Refactor round: one clear clean-up of the code after every 10 accepted features
completes_item: no
reference: 138-refactor-movement-effects.md
scenarios: leap_slam_use, leap_slam_effect, qa_skill_leap_slam, shield_charge_use, shield_charge_effect, qa_skill_shield_charge
---

## Goal
`SkillEffects` (1,926 lines) is still the longest of the classes `docs/STRUCTURE.md` lists as not to grow
(`Player` 1,910, `ZoneScene` 1,643, `Terrain` 1,269, `PlayerCombat` 1,203, `Monster` 1,153, `InventoryPanel`
1,096). RF01's "Next candidates" names "leap / charge / warcry plays" among the rest of `SkillEffects`. The
plays of the two movement skills, Leap Slam and Shield Charge, are one family with one game caller
(`Exile.combat.MovementSkills`): their arts, play lists, newest plays, Shield Charge's particle budget, the
methods that start and end them, their test hooks, their update and their drawing. Move them into one new
class `Exile.effects.MovementEffects`, owned by `SkillEffects` like `MoltenEffects`, `CrushEffects` and the
others. Nothing plays, rolls or looks different.

(Checked and set aside this round: the backlog line of spec 133 about `SavageCrab` / `CoastCrab` duplication
is already resolved in the code, since both call `Monster.useMovementAndReach` and neither has a
`BLOW_MARGIN`. No other open BACKLOG line is about code quality in `SkillEffects`.)

## Scope
1. New class `src/Exile/effects/MovementEffects.java` (`public final class MovementEffects`), built by
   `SkillEffects` as a field `final MovementEffects movement = new MovementEffects(this);` beside `molten`,
   `crush`..., with a getter `public MovementEffects getMovement()` beside `getMolten()`.
2. Move into it, with their comments, and remove from `SkillEffects` (no copy, no delegating method left
   behind). Line numbers are those of `SkillEffects.java` at the base commit 1ee03ff:
   - the fields `leapArt`, `leapPlays`, `lastLeapTakeoff`, `lastLeapLanding` (lines 79-84) and `chargeArt`,
     `chargePlays`, `lastChargeDash`, `lastChargeEnd`, the constant `CHARGE_PARTICLE_BUDGET` and `chargeBudget`
     (lines 86-96);
   - the methods `addLeapTakeoff`, `addLeapSlam`, `getLastLeapTakeoff`, `getLastLeapLanding`, `isLeapPlaying`,
     `countLeapPlays`, `countLeapParticles`, `leapPositions` (lines 942-1005), `addChargeDash`, `addChargeEnd`,
     `getLastChargeDash`, `getLastChargeEnd`, `countChargePlays`, `countChargeParticles`, `chargePositions`,
     `getChargeBudget`, `getChargeArt` (lines 1007-1079) and `getLeapArt` (lines 1130-1132). Their bodies stay
     as they are, except that `addFlash(...)` and `nextPlaySeed()` become `effects.addFlash(...)` and
     `effects.nextPlaySeed()`;
   - the two lines `updatePlays(leapPlays); updatePlays(chargePlays);` of `update` (lines 1199-1200) become one
     method of `MovementEffects` (for example `update()`, playing the leap plays then the charge plays) that
     `SkillEffects.update` calls **at the same place**: after `updatePlays(fireballFading)`, before
     `updatePlays(crushPlays)`. It uses the package-private `SkillEffects.updatePlays(List)` (static, line 1299);
   - the two drawing blocks: in `draw` (lines 1433-1440: leap plays, then charge plays, `draw(canvas, false)`)
     and in `drawGround` (lines 1707-1714: the same with `true`). They become two methods of `MovementEffects`
     (for example `drawAir(Canvas)` and `drawGround(Canvas)`) that `SkillEffects` calls **at the same place**
     as the blocks stood, so the drawing order stays: Fireball impacts, Leap Slam, Shield Charge, Shield Crush
     in `draw`; Molten Strike, Leap Slam, Shield Charge, warcries in `drawGround`.
3. Stay in `SkillEffects`: `addFlash`, `flashes`, `countFlashes`, `nextPlaySeed`, `playSeed`, `seed(long)`,
   `random`, and all warcry members (`warcryPlays`, `addWarcryCast`, `WarcryRing`...). `MovementEffects` draws
   its play seeds from `effects.nextPlaySeed()` in the same order as today, so a seeded run plays the same
   particles; it has no `Random` and no seed counter of its own.
4. Callers change to go through `getMovement()` (or `MovementEffects.CHARGE_PARTICLE_BUDGET`):
   - `src/Exile/combat/MovementSkills.java`: `addChargeDash` (line 68), `addChargeEnd` (line 185),
     `addLeapTakeoff` (line 321), `addLeapSlam` (line 381);
   - the scenarios `Spec090LeapSlamParticleEffect`, `Spec091ShieldChargeParticleEffect`,
     `Spec124MeleeSkillEffectsVsRealGame` and `Spec127ShieldChargeEffectVsRealGame` (the code that calls the
     moved members; `Spec058LeapSlam` and `Spec056ShieldCharge` call none of them and stay unchanged).
   **Text inside the scenarios' `note(...)` and `String.format` strings is not changed**, even where it names
   `SkillEffects.CHARGE_PARTICLE_BUDGET` (Spec091 lines 625 and 840): the notes must stay word for word. Only
   the Java expressions outside the strings change (Spec091 line 630, Spec127 lines 793-794).
5. The class comment at the top of `SkillEffects` (lines 36-38: "Families of effects with a class of their
   own...") and the `Exile.effects` row of `docs/STRUCTURE.md` and its "family of effects" row name
   `MovementEffects` beside the other families.
6. Before changing code, play the six scenarios of the front matter on the base commit and keep that folder
   as the baseline:
   `powershell -NoProfile -File tools/agent-loop/smoke.ps1 -Scenarios "<the six names>" -OutDir <run>/baseline`,
   then the same with `-OutDir <run>/after -Baseline <run>/baseline` after the change. Keep both outputs.

## Out of scope
- The warcries' plays and rings, the projectiles and arrows, the Fireball, the marks and numbers, the slams
  and impacts: later rounds.
- Folding the repeated `count…Particles` / `…Positions` loops into one helper, and the shared "one small
  interface for a family" that RF01 mentions: not in this round. The moved methods keep their bodies.
- Renaming the moved members, changing their numbers, comments' facts or behaviour; fixing anything found.
- `MovementSkills` and `PlayerCombat` beyond the call changes of Scope 4.
- Comparing with the real game: nothing changes on screen, so no reference pictures are needed.

## Acceptance criteria
AC1. `src/Exile/effects/MovementEffects.java` exists in package `Exile.effects` and declares the fields,
constant and methods listed in Scope 2. A search of `SkillEffects.java` for
`leapArt|leapPlays|LeapTakeoff|LeapLanding|addLeapSlam|isLeapPlaying|countLeap|leapPositions|getLeapArt|chargeArt|chargePlays|ChargeDash|ChargeEnd|countCharge|chargePositions|chargeBudget|getChargeBudget|getChargeArt|CHARGE_PARTICLE_BUDGET|LeapSlamArt|ShieldChargeArt`
finds no match outside comments (`//` lines). The reviewer runs the search and lists what it finds.
AC2. Size: `SkillEffects.java` has at most 1,790 lines (from 1,926; about 180 lines leave and about 10 are
added, see the reference), and `MovementEffects.java` at most 300 lines. Counted as the number of lines of
the file (`(Get-Content <file>).Count`); the implementer logs both counts before and after in its summary.
AC3. No delegating copies: `SkillEffects.java` declares no method whose name contains `Leap` or `Charge`
(under any access); the only new method it declares is the getter `getMovement()`. The reviewer searches the
method declarations of `SkillEffects.java` for those names and lists what it finds.
AC4. Same behaviour: the `-Baseline` run of Scope 6 over the six scenarios of the front matter ends with exit
code 0, prints "ok" for each of the six and no `DIFF` line (smoke.ps1 compares each `notes.txt` with the
baseline's, ignoring only `smoke-ignore.txt`'s timings and frame numbers). The implementer puts both outputs
(the baseline run and the compared run) in the attempt's folder; the reviewer reads them and may rerun the
compared command.
AC5. The unit tests pass: `powershell -NoProfile -File tools/agent-loop/unit-tests.ps1` exits 0 and reports the
same number of checks as on the base commit (both numbers in the summary).
AC6. Order kept: in the diff, the call of `MovementEffects`' update in `SkillEffects.update` stands between
`updatePlays(fireballFading)` and `updatePlays(crushPlays)`; the air drawing call in `draw` stands between the
Fireball impacts' loop and the Shield Crush loop; the ground drawing call in `drawGround` stands between
`molten.drawGround(canvas)` and the warcries' loop; and inside `MovementEffects` each of the three methods
handles the leap plays before the charge plays. The reviewer reads these lines in the diff.
AC7. `MovementEffects` takes its seeds only from `effects.nextPlaySeed()` (a search of `MovementEffects.java`
for `Random|playSeed|GameRandom` finds no match outside comments), and `docs/STRUCTURE.md` and the class
comment of `SkillEffects` name `MovementEffects` among the families (read in the diff).

## Capture scenarios
All exist; none is new and none is changed except for the calls of Scope 4. They are played twice (base commit
and after the change) by smoke.ps1 with seed 1, and only their notes are compared.
- `leap_slam_use` (Spec058, in the smoke set): a Leap Slam used in the zone; goes through
  `MovementSkills` → `addLeapTakeoff` / `addLeapSlam`.
- `leap_slam_effect` (Spec090): the takeoff and landing plays: art, newest plays, counts and positions.
- `qa_skill_leap_slam` (Spec124): Leap Slam's plays and particles counted against the video's numbers.
- `shield_charge_use` (Spec056, extended smoke set): a Shield Charge used in the zone; goes through
  `addChargeDash` / `addChargeEnd`.
- `shield_charge_effect` (Spec091): dash and end plays, the shared budget, counts and positions.
- `qa_skill_shield_charge` (Spec127): the charge's plays, newest dash and end, against the video's numbers.

## Allowed differences
- Lines of `notes.txt` that `smoke-ignore.txt` drops (timings, FPS, frame numbers).
- The line numbers in comments that point into `SkillEffects` may be dropped or changed.
