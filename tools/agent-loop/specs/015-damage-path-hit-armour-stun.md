---
id: 015-damage-path-hit-armour-stun
title: Monster attacks can miss the player, armour lowers physical hits, stun depends on the hit's share of life
todo_item: B02 One damage path for the player and monsters: hit chance, armour, stun
reference: 015-damage-path-hit-armour-stun.md
scenarios: combat_hit_chance, combat_armour, combat_stun
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Player and monsters resolve a hit the same way, with PoE 1's rules (TODO rule R2): an attack can
miss (accuracy against evasion), armour lowers physical damage, and a hit stuns by its share of the
target's maximum life. Today only the player's attacks roll to hit (`ZoneScene.hits`,
`Monster.chanceToBeHit`); monster blows always land, armour is not used, and the stun rules are two
fixed shares (`Monster.stunShare` 25 %, `Player.STUN_SHARE` 20 %).

# Scope
1. **One place for the formulas.** A small class (for example `Defences`) holds, as pure public static
   functions: `chanceToHit(accuracy, evasion)`, `armourReduction(armour, rawPhysicalDamage)`,
   `stunChance(damage, maximumLife)`. `Monster.chanceToBeHit` calls it instead of its own copy. A
   `Damageable` interface (life, maximum life, evasion, armour, "take this hit") is implemented by
   `Player` and `Monster`; the damage path goes through it.
2. **Monsters roll to hit the player.** In `Monster.landBlow`, a blow in reach first rolls
   `chanceToHit(monster accuracy, player evasion)` (reference F1). Monster accuracy = the level's
   `Accuracy` x the type's `Accuracy` % (`MonsterStats.Kind.accuracy`, already read from the file;
   level 1 Drowned: 14). Player evasion = the player's `Stat.EVASION`. A miss does nothing: no life
   lost, no flinch, no number. Monster spells and projectiles, when they exist, always hit.
3. **Armour.** A physical hit is reduced by `armour / (armour + 5 x damage)` (reference F2), using
   `Stat.ARMOUR` for the player (the stat exists; leave its sources to items) and the monster's armour
   (level `Armour` x type `Armour` %; 0 for the Drowned) for hits on monsters. It applies before the
   existing physical damage reduction modifier (Carapaced). Elemental damage ignores armour.
4. **Stun by share of life.** `stunChance = 200 x damage / maximum life` (damage after armour and
   resistances). At 20 % or less a hit never stuns; above it the hit stuns with probability
   `stunChance`, capped at 100 % (a hit of half the maximum life or more always stuns). A stun is the
   existing flinch. The old fixed shares are removed.
5. **Randomness.** Rolls use the scene's existing random source (`damageRandom`) or one passed in, so a
   scenario can seed it.
6. The real game path (`landBlow`, `ZoneScene.damage`, `Player.takeHit`) uses the same functions the
   scenarios call.

# Out of scope
- Block, dodge, spell suppression, accuracy and armour from items beyond the existing stats.
- The x1.25 melee physical bonus to stun chance (reference F3), stun threshold modifiers (the club's
  implicit), stun length (the flinch animation stays as it is), any "Miss" text.
- Monster accuracy modifiers, ailments, critical strikes.

# Acceptance criteria
- **AC1** `notes.txt` logs `chanceToHit` next to the formula's value ("equal = true", within 0.1 point)
  for: accuracy 14 vs evasion 15 = 100 % (clamped); 14 vs 67 = 71.9 %; 14 vs 200 = 42.0 %;
  accuracy 1 vs evasion 5000 = 5 % (the floor).
- **AC2** `combat_hit_chance`: 1 000 simulated Drowned blows (the real `Monster` accuracy) on a player
  whose evasion is set to 200 through a stat modifier land within 2 points of 42.0 %; 1 000 simulated
  player attacks on a level 1 Drowned (evasion 67, the player's real accuracy) land within 2 points of
  the formula value for that accuracy. Logged as "rate = x %, formula = y %, within 2 = true".
- **AC3** Real swings: with the player's evasion at 5000 and six Drowned beside it, 300 updates run;
  the log gives blows swung, blows landed (expected about 5 % of swings; "landed <= swung" and at
  least one miss when 20 or more swung), and the player's life lost = landed blows x their damage
  (within 0.01), with no flinch on a missed blow.
- **AC4** `combat_armour`: `armourReduction(27, 10)` = 35.1 %; `armourReduction(0, 10)` = 0;
  `armourReduction(1000, 5)` = 97.6 % (no cap). A 10-damage physical hit on a player with 27 armour
  takes 6.49 life; a 10-damage fire hit takes 10 x (1 - fire resistance), unchanged by armour. Logged
  with the life before and after each.
- **AC5** `combat_stun`: with 100 maximum life, 1 000 hits each of 5, 15 and 50 life (after defences)
  log stun counts for a fresh `Player` and a fresh `Monster`: 5 life -> 0; 15 life -> between 240 and
  360 (30 % expected); 50 life -> 1 000. A 10-life hit (20 %) never stuns and a 20-life hit (40 %)
  stuns fewer than 1 000 and more than 0 times; log "old fixed shares removed = true" when those hold.
- **AC6** One screenshot per scenario (`combat_hit_chance.png`, `combat_armour.png`,
  `combat_stun.png`): the player and a Drowned in reach, taken right after a miss, after the reduced
  hit, and after a stun (the Drowned in its flinch pose). The HUD is unchanged. The log line next to the
  shot names the case (`miss = true`, `reduced hit = 6.49`, `stunned = true`).
- **AC7** Speed: during the six-Drowned run of AC3 the average frame time over 300 updates stays under
  16.7 ms and no frame goes over 50 ms.
- **AC8** Earlier scenarios (`target_*`, `monster_packs`, Hillock, death screen, flask and buff
  scenarios) still end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `combat_hit_chance`: wait for the zone. Log AC1. Run the 1 000-blow simulations (the real functions,
  not copies). Then set evasion 5000, place six Drowned beside the player, run 300 updates logging frame
  times, swings, landed blows and life (AC3, AC7), and shoot once right after a logged miss.
- `combat_armour`: give the player `Stat.ARMOUR` 27, deal the 10-damage physical hit and the fire hit
  through `Player.takeHit`, log AC4; shoot with the life orb visible.
- `combat_stun`: run the AC5 loops (reset life each time), then shoot a Drowned in the flinch pose
  after a 50 % hit.

# Allowed differences
- The stun length is the flinch animation, not 350 ms.
- Monster accuracy and armour use the "type % of the level value" reading (unverified); the Drowned's
  numbers (accuracy 14, armour 0) are the same under any reading that keeps its type row at 100 % / 0.
- No visual feedback for a miss.
