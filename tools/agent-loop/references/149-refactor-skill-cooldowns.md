# 149 refactor-skill-cooldowns: reference

A refactor round (TODO RF01): no game behaviour changes, so there is no PoE 1 fact, game data row or
reference picture to compare with. No `lookup.py` row is cited and no video frame is needed. What a reviewer
needs is below: where the code is today, the size arithmetic behind AC3, and why the seven scenarios cover
the move.

## Why this move
Line counts of the classes `docs/STRUCTURE.md` lists as not to grow, at the base commit d58920c (`wc -l`, read
in this planning session): `Player` 1,910, `SkillEffects` 1,758, `ZoneScene` 1,652, `Terrain` 1,269,
`PlayerCombat` 1,203, `Monster` 1,158, `InventoryPanel` 1,096. `Player` is the longest now that two rounds
(specs 126 and 138) shortened `SkillEffects`.

In `Player`, the skills' cooldowns are one part with a clear edge: three maps keyed by the gem, one update
step, six read methods for the skill bar, `PlayerCombat` and scenarios. They touch the rest of `Player` in only
three places: the start of a cooldown (in `useSkill` and `useAura`), the hold by Steelskin's buff (`useGuard`),
and "is this holding buff still running", which is `buffs.contains(holder)`. That is why `SkillCooldowns`
gets the buff list and nothing else.

The start block is written twice, word for word (read in this session):
- `useSkill`, lines 1093-1098: `int cooldown = Cooldown.seconds(type.getCooldownMillis(level) / 1000.0); if
  (cooldown > 0) { GemLevels.CooldownRow row = GemLevels.cooldown(type, level);
  cooldowns.computeIfAbsent(gem, g -> new Cooldown(row.storedUses())).tryUse(cooldown); readyFlashes.remove(gem); }`
  with `type = skill.getType()`, `level = gem.getGemLevel()` (lines 1091-1092);
- `useAura`, lines 1254-1261: the same, with `type = gem.getBase().getGem()`.
`ActiveSkill.getType()` (line 26) returns `gem.getBase().getGem()`, and `SupportedSkill.getType()` (line 91)
returns its inner skill's type, so both blocks use the same type for the same gem and one `start(gem)` does
what each does.

Other candidates looked at and left: the auras (lines 1240-1369, about 130 lines) touch mana, the skills, the
skill bar and gem requirements, so they are a bigger move for a later round; the features since spec 138
(specs 139-148: Gravel Eater, Cannibals, The Coast) added their repeated code in test scenarios only (BACKLOG
lines of specs 140, 142, 143).

## Where the part is today (`src/Exile/actors/Player.java`, 1,910 lines, base commit d58920c)
| What | Lines | Lines leaving |
|---|---|---|
| Comment, `ON_COOLDOWN`, `READY_FLASH_UPDATES`, the three maps | 327-334 | 8 |
| Start block in `useSkill` (becomes one call) | 1093-1098 | 6 - 1 = 5 |
| Start block in `useAura` (becomes one call; its own `level` / `type` locals go too) | 1254-1261 | 8 - 1 = 7 |
| Flashes and cooldown loop of `updateCooldowns` (becomes one call) | 1392-1404 | 13 - 1 = 12 |
| `isCooldownHeld`, `isOnCooldown`, `getCooldown`, `cooldownShare`, `cooldownSecondsLeft`, `readyFlashLeft`, with comments and blank lines | 1407-1458 | 52 |
| **Total** | | **84** |

Added to `Player`: the field with a comment (2), `getCooldowns()` with its blank (4), `useGuard`'s line
changes in place (0): about 6. Expected size: 1,910 - 84 + 6 = about 1,832 lines. AC3's limit of 1,850 leaves
about 18 lines of room (the implementer may keep or add a comment line or two).

Expected `SkillCooldowns`: about 75 lines moved (8 + 13 + 52, less the lines that stay in `Player`), plus
package, imports (`Engine.Cooldown`, `Exile.items.Item`, `Exile.actors.Player`, `java.util.*`), class comment,
the `buffs` field and constructor (about 20), `start` (about 12) and `hold` (about 5): about 115 lines. AC3's
limit of 200 leaves about 70 % room.

## Values that must not change
- `UPDATES_PER_SECOND` (Player line 43) is 60 and `Player.getUpdatesPerSecond()` (line 961) returns it; the
  moved `cooldownShare` and `cooldownSecondsLeft` use it, so the shares and seconds logged by `steelskin_use`
  (`1 - 30/180`), `vigilant_strike_use` (0.5) and `decoy_totem_use` (0.5) stay the same.
- `GemType.STEELSKIN_DURATION_MILLIS` stays read where `cooldownShare` reads it today.
- The maps stay `IdentityHashMap` (keyed by the gem object, not by `equals`).

## Order (AC7)
Today `Player.update` runs `recover`, `updateBuffs`, `updateLifetap`, **`updateCooldowns`** (guard end check,
then flashes count down, then cooldowns tick), `updateMomentum`, `updateTotems`, `updateWarcryBuffs`,
`checkAuras`. `isCooldownHeld` reads `buffs.contains(holder)` after `updateBuffs` dropped the buffs that ended
this update, so the cooldowns' step must stay after `updateBuffs`; keeping it where `updateCooldowns` stands
does that. `useSkill` checks the gem, the dash, then the cooldown, then the aura: the refusal order is logged
by `steelskin_use`, `vitality_use` and `warcry_use`.

## Callers (Scope 5)
Found by searching every `*.java` for
`isOnCooldown|getCooldown\(|cooldownShare|cooldownSecondsLeft|readyFlashLeft|ON_COOLDOWN|READY_FLASH_UPDATES`
(110 matches in 14 files): `Player` (13, the moved code and the `SkillUse.ON_COOLDOWN` enum), `PlayerCombat` (4:
lines 467, 516, 520, 525; line 516 is `Player.SkillUse.ON_COOLDOWN` and stays), `Hud` (4: 1402, 1406, 1413,
1415), and the scenarios `Spec053` (22), `Spec054` (20), `Spec055` (17), `Spec059` (2), `Spec060` (7),
`Spec061` (2), `Spec084` (1), `Spec092` (1), `Spec093` (6), `Spec094` (9), `Spec097` (2). Several scenario
matches are `Player.SkillUse.ON_COOLDOWN` (the enum, unchanged); `Player.ON_COOLDOWN` (the message string)
appears as a Java argument in `Spec053` line 204, `Spec054` line 320, `Spec055` line 196 and becomes
`SkillCooldowns.ON_COOLDOWN`. `test/unit/UnitTests.java` has no match.

## Why these seven scenarios
`steelskin_use` (held cooldown, `hold`, share over buff + cooldown, ready flash), `vigilant_strike_use` and
`decoy_totem_use` (plain cooldowns started by `useSkill`, share and seconds, `PlayerCombat`'s totem check),
`vitality_use` (the start from `useAura`), `warcry_use` (two gems' cooldowns at once, seconds left),
`buff_effect` and `aura_effect` (their timing waits on `isOnCooldown` and reads `getCooldown`, so a cooldown one
update off shifts every later note). The `*_numbers` scenarios of the same specs read gem tables only, and the
`*_frame_time` ones log mostly timings the baseline comparison ignores; they are left out, and still compile
with the changed calls, which the build checks.
