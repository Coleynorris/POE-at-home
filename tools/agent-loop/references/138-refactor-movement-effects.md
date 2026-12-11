# 138 refactor-movement-effects: reference

A refactor round (TODO RF01): no game behaviour changes, so there is no PoE 1 fact, game data row or
reference picture to compare with. No `lookup.py` row is cited and no video frame is needed. What a reviewer
needs is below: where the code is today, the size arithmetic behind AC2, and why the six scenarios cover
the move.

## Why this move
Line counts of the classes `docs/STRUCTURE.md` lists as not to grow, at the base commit 1ee03ff (read in
this planning session): `SkillEffects` 1,926, `Player` 1,910, `ZoneScene` 1,643, `Terrain` 1,269,
`PlayerCombat` 1,203, `Monster` 1,153, `InventoryPanel` 1,096. `SkillEffects` is the longest, and RF01's
"Next candidates" lists "leap / charge / warcry plays" as one of its remaining families. Leap Slam and Shield
Charge are the two movement skills (both played by `Exile.combat.MovementSkills`), so their plays make one
family; the warcries' plays (another skill kind, with the old rings) are left for a later round.

The features accepted since the last round (specs 127-137) are crab and Gravel Eater sprites and monsters.
The one repeated-code line of the BACKLOG among them (spec 133: `SavageCrab.BLOW_MARGIN` duplicates
`CoastCrab.BLOW_MARGIN`, constructors nearly identical) is already resolved: both classes now call
`Monster.useMovementAndReach(stats, hitMoment)` and neither declares `BLOW_MARGIN` (read in
`src/Exile/actors/CoastCrab.java` and `SavageCrab.java`).

## Where the family is today (`src/Exile/effects/SkillEffects.java`, 1,926 lines, base commit 1ee03ff)
| What | Lines | Lines moved |
|---|---|---|
| Leap Slam's art, plays, newest takeoff / landing, with comment | 79-84 | 6 |
| Shield Charge's art, plays, newest dash / end, `CHARGE_PARTICLE_BUDGET`, `chargeBudget`, with comments | 86-96 | 11 |
| `addLeapTakeoff`, `addLeapSlam`, Leap test hooks (`getLastLeapTakeoff` ... `leapPositions`) | 942-1006 | 65 |
| `addChargeDash`, `addChargeEnd`, Charge test hooks (`getLastChargeDash` ... `getChargeArt`) | 1007-1080 | 74 |
| `getLeapArt` and its blank line | 1130-1133 | 4 |
| `updatePlays(leapPlays); updatePlays(chargePlays);` in `update` | 1199-1200 | 2 |
| Drawing block in `draw` (leap, then charge, `false`) | 1433-1440 | 8 |
| Drawing block in `drawGround` (leap, then charge, `true`) | 1707-1714 | 8 |
| **Total** | | **178**, plus the blank line 85: about 180 |

Added to `SkillEffects`: the `movement` field (1-2 lines with a comment), `getMovement()` (4 lines with its
blank), one update call and two draw calls with their comments (about 5), so about 10 lines. Expected size:
1,926 - 180 + 10 = about 1,756 lines. AC2's limit of 1,790 leaves about 34 lines of room.

Expected `MovementEffects`: about 170 lines moved (without the update and draw lines, which become three
short methods), plus package, imports (`Engine.Canvas`, `java.util.ArrayList`, `java.util.List`), class
comment, the `effects` field and constructor (about 20), and the three methods `update`, `drawAir`,
`drawGround` with comments (about 25): about 215 lines. AC2's limit of 300 leaves about 40 % room.

`SkillEffects.updatePlays(List<ParticlePlayer.Play>)` is already `static` and package-private (line 1299), so
`MovementEffects` can call it as is. `addFlash` (public) and `nextPlaySeed()` (package-private, line 1141)
are reachable from the same package.

## What stays shared (why Scope 3 keeps it in `SkillEffects`)
- `addFlash` / `flashes`: Leap Slam's and Shield Charge's fallback flash (when the file gives the landing or end
  nothing) is the same list Ground Slam's old look and others use; it is drawn and aged by `SkillEffects`.
- `nextPlaySeed()` / `playSeed` / `seed(long)`: every family's plays take their seed from one counter, in the
  order they start. If `MovementEffects` had its own counter, a seeded run would give the leap and charge plays
  (and every play started after them) other seeds, and `leap_slam_effect`, `shield_charge_effect` and the two
  `qa_skill_*` scenarios, which log particle counts and positions, would show a `DIFF` (AC4, AC7).

## Order (AC6)
Today `update` plays fireball impacts, fireball fading, **leap, charge**, crush, warcry, ...; `draw` draws
fireball fading, fireball impacts, **leap, charge**, crush, warcry, splash ...; `drawGround` draws fireball
impacts, `molten.drawGround`, **leap, charge**, warcry, buffs .... Calling the new methods at the bold places,
leap before charge inside each, keeps every play's update and draw order. Leap and charge plays are never
in each other's lists, so their relative order only matters for overlapping pictures, which the order kept
leaves unchanged.

## Callers (Scope 4)
Found by searching every `*.java` for
`LeapTakeoff|LeapSlam\(|LeapLanding|isLeapPlaying|countLeap|leapPositions|getLeapArt|ChargeDash|ChargeEnd|countCharge|chargePositions|getChargeBudget|getChargeArt|CHARGE_PARTICLE_BUDGET`:
`src/Exile/combat/MovementSkills.java` (4 matches: lines 68, 185, 321, 381), `Spec090LeapSlamParticleEffect`
(28), `Spec091ShieldChargeParticleEffect` (37), `Spec124MeleeSkillEffectsVsRealGame` (6),
`Spec127ShieldChargeEffectVsRealGame` (16). `Spec058LeapSlam` matched only its constructor name
`Spec058LeapSlam(`, and calls no moved member. `test/unit/UnitTests.java` has no match.

Notes text that names the old place and must stay word for word: Spec091 lines 625 and 840
("SkillEffects.CHARGE_PARTICLE_BUDGET" inside the format strings). The Java expressions
`SkillEffects.CHARGE_PARTICLE_BUDGET` outside strings (Spec091 line 630, Spec127 lines 793-794) become
`MovementEffects.CHARGE_PARTICLE_BUDGET`.

## Why these six scenarios
`leap_slam_use` (Spec058, smoke set) and `shield_charge_use` (Spec056, extended smoke set) play the skills
through `MovementSkills`, the game caller. `leap_slam_effect` (Spec090), `shield_charge_effect` (Spec091),
`qa_skill_leap_slam` (Spec124) and `qa_skill_shield_charge` (Spec127) read the moved test hooks and log the
plays' counts, seeds and positions, so a change of seed order or update order shows as a `DIFF`.
The frame-time scenarios of these classes (`leap_slam_effect_frame_time`, `shield_charge_effect_frame_time`,
`qa_skill_charge_frame_time`, `qa_skill_melee_frame_time`) are left out: their notes are mostly timings that
the baseline comparison ignores. They still compile with the changed calls, which the build checks.
