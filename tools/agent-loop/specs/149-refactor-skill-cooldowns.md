---
id: 149-refactor-skill-cooldowns
title: Move the skills' cooldowns out of Player into SkillCooldowns
todo_item: RF01 Refactor round: one clear clean-up of the code after every 10 accepted features
completes_item: no
reference: 149-refactor-skill-cooldowns.md
scenarios: steelskin_use, vigilant_strike_use, decoy_totem_use, vitality_use, warcry_use, buff_effect, aura_effect
---

## Goal
`Player` (1,910 lines) is now the longest of the classes `docs/STRUCTURE.md` lists as not to grow
(`SkillEffects` 1,758, `ZoneScene` 1,652, `Terrain` 1,269, `PlayerCombat` 1,203, `Monster` 1,158,
`InventoryPanel` 1,096). Its skills' cooldowns are one self-contained part: one timer per gem, the timers a
buff holds (Steelskin), the "ready" flashes, and what the skill bar shows of the wait. The block that starts
a cooldown is also written twice, in `useSkill` and in `useAura`. Move the whole part into one new class
`Exile.combat.SkillCooldowns`, owned by `Player`, with one method that starts a cooldown, called from both
places. Nothing plays, rolls or looks different.

(Set aside this round: the features accepted since spec 138 are Gravel Eater, Cannibal and The Coast work;
their repeated code is in test scenarios (BACKLOG lines of specs 140, 142, 143), not in the game classes
`STRUCTURE.md` guards. `SkillEffects` was the subject of the last two rounds.)

## Scope
Line numbers are those of `src/Exile/actors/Player.java` at the base commit d58920c.
1. New class `src/Exile/combat/SkillCooldowns.java` (`public final class SkillCooldowns`). `Player` builds it
   as a field `private final SkillCooldowns cooldowns = new SkillCooldowns(buffs);` (declared after the
   `buffs` list, line 417, so the list exists) and exposes it with `public SkillCooldowns getCooldowns()`.
   `SkillCooldowns` keeps the player's buff list it is given in a field named `buffs` and only calls
   `contains` on it (it never adds or removes a buff).
2. Move into it, with their comments, and remove from `Player` (no copy, no delegating method left behind):
   - the constants `ON_COOLDOWN` and `READY_FLASH_UPDATES` and the three maps `cooldowns`, `cooldownHeldBy`,
     `readyFlashes` (lines 327-334, with their comment);
   - the methods `isCooldownHeld`, `isOnCooldown`, `getCooldown`, `cooldownShare`, `cooldownSecondsLeft`,
     `readyFlashLeft` (lines 1407-1457), bodies unchanged except for the names of the moved fields. Where
     they use `UPDATES_PER_SECOND`, they use `Player.getUpdatesPerSecond()` (60, the same value);
   - the part of `updateCooldowns` (lines 1392-1404: the flashes count down, then each cooldown not held and
     not ready ticks, one that becomes ready starts its flash) as `SkillCooldowns.update()`.
3. New in `SkillCooldowns`, replacing the code written twice:
   - `start(Item gem)`: the block of `useSkill` lines 1091-1098 and of `useAura` lines 1254-1261 (the gem's
     type `gem.getBase().getGem()` and level, `Cooldown.seconds(type.getCooldownMillis(level) / 1000.0)`, and
     when it is above 0: `GemLevels.cooldown(type, level)`, `computeIfAbsent(gem, g -> new
     Cooldown(row.storedUses())).tryUse(cooldown)`, `readyFlashes.remove(gem)`). `useSkill` and `useAura`
     each call `cooldowns.start(gem)` at the place their block stood. (`ActiveSkill.getType()` returns
     `gem.getBase().getGem()` and `SupportedSkill.getType()` its inner skill's, so `useSkill`'s
     `skill.getType()` is the same type.) `useSkill` keeps its local `type` for the Steelskin check below;
   - `hold(Item gem, Buff buff)`: what `useGuard` line 1382 does (`cooldownHeldBy.put(gem, guardBuff)`);
     `useGuard` calls it.
4. Stay in `Player`: the `SkillUse` enum (with its value `ON_COOLDOWN`), `useSkill`, `useAura`, `useGuard`,
   the guard's fields, and a short `updateCooldowns()` (or the same lines in `update`) that first ends a guard
   whose buff ran out (lines 1388-1391), then calls `cooldowns.update()`, at the same place in `update` as
   today (after `updateLifetap()`, before `updateMomentum()`). `useSkill`'s refusal reads
   `cooldowns.isOnCooldown(gem)`.
5. Callers change to go through `getCooldowns()` (methods) or `SkillCooldowns.` (the two constants). Only the
   Java expressions change; `Player.SkillUse.ON_COOLDOWN` (the enum value) stays as it is:
   - `src/Exile/combat/PlayerCombat.java` lines 467, 520, 525; `src/Exile/ui/Hud.java` lines 1402, 1406, 1413,
     1415;
   - the scenarios `Spec053SteelskinCooldownSkills`, `Spec054VigilantStrikeFortify`, `Spec055DecoyTotem`,
     `Spec059VitalityAura`, `Spec060Warcries`, `Spec061FlamewoodSupport`, `Spec084DecoyTotemGameModel`,
     `Spec092WarcryParticleEffect`, `Spec093SteelskinFortifyBuffEffect`, `Spec094VitalityAuraEffect`,
     `Spec097FlamewoodInfernalBoltEffect` (every call of a moved method or of `Player.ON_COOLDOWN` /
     `Player.READY_FLASH_UPDATES`).
   **Text inside the scenarios' `note(...)` and `String.format` strings is not changed**: the notes must stay
   word for word.
6. The `Exile.combat` row of `docs/STRUCTURE.md` names `SkillCooldowns` among `PlayerCombat`'s helpers'
   neighbours (for example after `CombatLog`), and the comment above the moved maps says the class holds the
   cooldowns of the player's skills.
7. Before changing code, play the seven scenarios of the front matter on the base commit and keep that folder
   as the baseline:
   `powershell -NoProfile -File tools/agent-loop/smoke.ps1 -Scenarios "<the seven names>" -OutDir <run>/baseline`,
   then the same with `-OutDir <run>/after -Baseline <run>/baseline` after the change. Keep both outputs.

## Out of scope
- The auras, the guard, Fortify, Lifetap, Arcane Surge, Momentum, the warcries' buffs and endurance charges:
  they stay in `Player` (later rounds).
- Renaming the moved methods (`getCooldown`, `isOnCooldown`...), changing their numbers or behaviour, adding
  cooldowns to other skills, fixing anything found.
- `PlayerCombat` and `Hud` beyond the call changes of Scope 5.
- Comparing with the real game: nothing changes on screen, so no reference pictures are needed.

## Acceptance criteria
AC1. `src/Exile/combat/SkillCooldowns.java` exists in package `Exile.combat` and declares `ON_COOLDOWN`,
`READY_FLASH_UPDATES`, the three maps, `start`, `hold`, `update`, `isOnCooldown`, `getCooldown`,
`cooldownShare`, `cooldownSecondsLeft`, `readyFlashLeft`. A search of `Player.java` for
`cooldownHeldBy|readyFlashes|READY_FLASH_UPDATES|isCooldownHeld|cooldownShare|cooldownSecondsLeft|readyFlashLeft|computeIfAbsent|tryUse|storedUses|String ON_COOLDOWN`
finds no match outside comments (`//` lines). The reviewer runs the search and lists what it finds.
AC2. The repeated code exists once: a search of every `*.java` under `src/` for `new Cooldown\(row\.storedUses`
finds exactly one match, in `SkillCooldowns.java` (two today, `Player.java` lines 1096 and 1259; the other
`storedUses` matches, in `GemLevels.java` and `TableAudit.java`, are not this block and stay); and `useSkill` and
`useAura` each contain one call `cooldowns.start(gem)`. The reviewer runs the search and reads the two
methods in the diff.
AC3. Size: `Player.java` has at most 1,850 lines (from 1,910; about 84 lines leave and about 6 are added, see
the reference), and `SkillCooldowns.java` at most 200 lines. Counted as `(Get-Content <file>).Count`; the
implementer logs both counts before and after in its summary.
AC4. No delegating copies: `Player.java` declares no method named `isOnCooldown`, `getCooldown`,
`cooldownShare`, `cooldownSecondsLeft`, `readyFlashLeft` or `isCooldownHeld`; the only new public method it
declares is `getCooldowns()`. The reviewer searches the method declarations of `Player.java` and lists what it
finds.
AC5. Same behaviour: the `-Baseline` run of Scope 7 over the seven scenarios of the front matter ends with exit
code 0, prints "ok" for each of the seven and no `DIFF` line (smoke.ps1 compares each `notes.txt` with the
baseline's, ignoring only `smoke-ignore.txt`'s timings and frame numbers). The implementer puts both outputs in
the attempt's folder; the reviewer reads them and may rerun the compared command.
AC6. The unit tests pass: `powershell -NoProfile -File tools/agent-loop/unit-tests.ps1` exits 0 and reports the
same number of checks as on the base commit (both numbers in the summary).
AC7. Order kept: in the diff, `Player.update` still runs `updateLifetap()`, then the guard's end check and
`cooldowns.update()`, then `updateMomentum()`; inside `SkillCooldowns.update()` the flashes count down before
the cooldowns tick (as lines 1392-1404); `useSkill` still refuses `ON_COOLDOWN` before it checks for an aura
or pays anything. The reviewer reads these lines in the diff.
AC8. `SkillCooldowns` names no class of `Exile.ui`, `Exile.world` or `scenarios`, never adds to or removes from
the buff list it is given (a search of `SkillCooldowns.java` for `buffs\.(add|remove|clear)` finds nothing),
and `docs/STRUCTURE.md`'s `Exile.combat` row names `SkillCooldowns` (read in the diff).

## Capture scenarios
All exist; none is new and none is changed except for the calls of Scope 5. They are played twice (base commit
and after the change) by smoke.ps1 with seed 1, and only their notes are compared.
- `steelskin_use` (Spec053): Steelskin used, refused while on cooldown, the held cooldown during the guard,
  the sweep share and seconds shown, the ready flash; goes through `useSkill` → `start` and `useGuard` → `hold`.
- `vigilant_strike_use` (Spec054): Vigilant Strike's cooldown, its refusal, share and seconds, ready time.
- `decoy_totem_use` (Spec055): Decoy Totem's cooldown and refusal (and `PlayerCombat` line 467's check).
- `vitality_use` (Spec059): an aura switched on and off: `useAura` → `start`, the 1.2 s refusal.
- `warcry_use` (Spec060): the two warcries' cooldowns, seconds left, refusal.
- `buff_effect` (Spec093): Steelskin and Vigilant Strike in turn, waiting on `isOnCooldown` and reading
  `getCooldown`.
- `aura_effect` (Spec094): Vitality on and off timed on `isOnCooldown` / `getCooldown`.

## Allowed differences
- Lines of `notes.txt` that `smoke-ignore.txt` drops (timings, FPS, frame numbers).
- Line numbers in comments that point into `Player` may be dropped or changed.
