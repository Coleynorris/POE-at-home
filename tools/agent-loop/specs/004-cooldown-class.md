---
id: 004-cooldown-class
title: Reusable Cooldown class for the game's timers
todo_item: Reusable `Cooldown` class
reference: 004-cooldown-class.md
scenarios: cooldown_unit, cooldown_in_game
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Timers in the game are loose `int` counters decremented by hand (`Monster.cooldown`,
`Monster.repathIn`, `ZoneScene.repathIn`, `Player.levelUpMessage`, the flask recovery
countdown in `Player.recover`). Add one small reusable `Cooldown` class and use it for
these, so later features (skill cooldowns such as Frostblink's 3 s, flask use lock,
boss attack patterns) share one tested timer. **Behaviour in the game must not change.**

# Scope
1. **`Cooldown` class** (new, in `src/Engine` if it has no game dependency, else `src/Exile`),
   counted in updates (60 per second, like all game timers): `start(int updates)`,
   `tick()` (one update, never below 0), `isReady()`, `remaining()`, `reset()`,
   `fraction()` (remaining / last started length, 0 when ready, for drawing a bar later),
   plus a helper `Cooldown.seconds(double s)` that converts seconds to updates (rounded).
   It also supports stored uses as in PoE 1 (reference F2): `Cooldown(int maxUses)`;
   `tryUse(int updates)` spends one use and starts the recharge, `uses()` gives the uses
   left; one use comes back each time the cooldown finishes. A plain `new Cooldown()` is one use.
2. **Use it** in at least: `Monster` attack rest, `Player` level-up message timer, the flask
   recovery countdown in `Player.recover`, and the two `repathIn` counters. The old loose
   counters are removed for those. Exact timing is kept (same number of updates as before;
   Monster still rests `round((attackCooldown + swing) / attackSpeed)` updates).
3. A short comment on the class says it is counted in updates, not milliseconds.

# Out of scope
- Skill cooldowns on gems, a cooldown display on the skill bar, flask charge logic,
  changing any timing values, and moving `ActorSprite` animation timing.

# Acceptance criteria
- **AC1** `cooldown_unit` notes log a script of calls with the expected result next to the
  real one, all matching: `start(3)` → remaining 3, not ready; after 3 `tick()`s → ready,
  remaining 0; an extra `tick()` stays 0; `Cooldown.seconds(1.65)` = 99;
  `fraction()` after `start(60)` and 30 ticks = 0.5.
- **AC2** The same notes show stored uses: `new Cooldown(2)`: `tryUse(60)` true, `uses()` 1;
  `tryUse(60)` true, `uses()` 0; a third `tryUse(60)` false; after 60 ticks `uses()` 1.
- **AC3** `cooldown_in_game` notes: a normal Drowned placed in melee reach of the player
  swings, then the number of updates between two swing starts is logged. It equals
  `round((attackCooldown + swing duration) / attackSpeed)` (the value is logged next to the
  expected one) and the same as before the change (the summary quotes the old value from
  `git stash` or the previous build).
- **AC4** `cooldown_in_game` notes: drinking a life flask logs its recovery running for the
  same number of updates as before (Small Life Flask: 70 life over 3 s, reference F3), and the
  player's life rises by 70 in total. The "You have reached level N!" message still shows for
  4 s (240 updates) after the level-up (logged when it appears and when it ends).
- **AC5** `cooldown_in_game.png`: the screenshot taken just after the level-up shows the
  message exactly as before; the rest of the HUD and zone is unchanged.
- **AC6** No remaining hand-decremented counters in the places listed in Scope 2 (a
  reviewer greps the diff), and no new exceptions in the capture logs.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `cooldown_unit`: needs no zone content; at the first update, run the calls of AC1/AC2,
  log each as `check <what>: expected <x>, got <y>`, then a final line
  `all checks passed = true/false`, stop.
- `cooldown_in_game`: wait for the zone; place one idle normal Drowned inside attack reach of
  the player; log the update numbers at which it starts two swings and their difference.
  Then drink the life flask (the same call as key 1), log life before/after and the updates
  the recovery ran; then give a level-up (like key N), log the message start/end updates,
  shoot `cooldown_in_game` right after the level-up, stop.

# Allowed differences
- The class may live in `Engine` or `Exile`; method names may differ if the same behaviour
  is checkable from the notes.
- Off-by-one of one update is accepted only if the summary shows the old and new value.
