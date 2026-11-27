---
id: 038-sand-spitter-monster
title: Sand Spitters keep their distance and spit at the player, in packs on the Twilight Strand
todo_item: C02 Sand Spitter: a monster that shoots
reference: 038-sand-spitter-monster.md
scenarios: sand_spitter_shoots, sand_spitter_packs
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The Twilight Strand gets its second monster, the Sand Spitter (sheets from item C01). It does not
walk up to the player: it stays at a distance and spits a projectile. Its numbers come from the
game tables through `MonsterStats` (rule R1), and it spawns in packs of 1 to 3 that are half as
common as Drowned packs (pack weights 50 and 100).

# Scope
1. **Numbers.** Add a `kind` line "Sand Spitter" to `resources/monster_stats.txt` (same fields as the
   Drowned line; source `Metadata/Monsters/SandSpitters/SandSpitter12`, T:monstervarieties r508, type
   `SandSpitterTwilightStrand` T:monstertypes r40): life 70 %, damage 120 %, experience 65 %, attack
   990 ms, speed 20, attack distance 30, damage spread 20, accuracy 100, armour 0, evasion 0. A
   normal Sand Spitter at level 1 has 22 × 0.70 = 15.4, rounded to 15 life and a hit of
   4.99 × 1.20 = 5.99 ± 20 % (4.8 to 7.2); magic and rare ones follow the rarity bonuses already used
   for the Drowned (`MonsterModifiers`).
2. **Class.** A `SandSpitter` monster (subclass of `Monster`, like `Hillock` / `HungryCorpse`) using
   the five sheets of `resources/poe/sandspitter/` (idle, walk, attack, flinch, death). It keeps the
   rest of `Monster` (rarity, modifiers, name plate, life bar, hit chance, stun, death, drops, bleed).
3. **Behaviour.** Seeing the player (the Drowned's notice range), it walks until it is between 6 and
   30 units away (T:monstervarieties `MinimumAttackDistance` 6, `MaximumAttackDistance` 30; 1 unit
   = 8.7 px, so about 52 to 261 px), keeping to that band: closer than 6 units it backs away, farther
   than 30 it walks closer. In the band it stops, faces the player and spits one projectile every
   990 ms (the attack time), playing its attack sheet once; the shot leaves at the attack's hit
   moment. It never attacks in melee. Walls and water in the way make it walk until it has a clear
   line (reuse the path finding and `Ground` checks the Drowned uses).
4. **Projectile.** A projectile of side `MONSTER` (the existing `SkillEffects.addProjectileNow(...,
   Side.MONSTER)`), speed **about 900 px/s (UNVERIFIED, say so)**, max range about 1.2 times the
   spitter's attack distance, drawn as a small sand-coloured ball (placeholder art is fine). It
   hits only the player; it is stopped by terrain (A04). A hit goes through the shared damage path
   (`Monster.rollHit()`, then the player's `takeHit`: hit chance by accuracy and the player's
   evasion, armour, stun) and shows the usual number; a miss shows no number. It does not hit other
   monsters.
5. **Packs.** `AreaInstance` chooses the kind of each pack by weight: Drowned 100, Sand Spitter 50
   (T:monsterpacks `Act1-ZombieDrownedStrand` r0 and `Act1-SandspitterStrand` r1, both 1 to 3
   monsters). A spitter pack follows the same magic / rare-led shares and spacing as a Drowned pack
   and is saved in the instance cache like the others (D4): coming back gives the same packs.
6. **Scenarios.** Add `sand_spitter_shoots` and `sand_spitter_packs` to `src/Exile/CaptureScenarios.java`.

# Out of scope
- The ground-impact mortar effect and the "taunt" skill (`EASSandSpitterTaunt`) of the table; the
  emerge-from-sand animation; other spitter variants.
- New sprites (C01 did them), item drops different from the Drowned's, sounds.
- The Coast's Sand Spitter packs (the area is paused).

# Acceptance criteria
- **AC1** `sand_spitter_shoots.png`: a Sand Spitter stands about 250 px from the Marauder (inside its
  52 to 261 px band) with a projectile visible in the air between them, and the spitter faces the
  player using its attack sheet.
- **AC2** `notes.txt` logs for a normal level 1 Sand Spitter: maximum life 15, hit range 4.8 to 7.2
  (mean 5.99), attack time 990 ms, experience `20 × 0.65 = 13`, evasion 0, armour 0. For a magic and
  a rare one it logs life of about 15.4 × 2.48 = 38 and 15.4 × 4.90 = 75 (the same rarity multipliers
  as the Drowned's: 59 and 116 over 23.76).
- **AC3** Behaviour log, starting with the spitter 600 px from the player and the player standing
  still: the distance over time shows it closing to a value between 52 and 261 px, then staying in
  that band for at least 300 updates; the number of shots in 300 updates is 5 or 6 (990 ms ≈ 59
  updates per shot, ± 1); the log prints "melee attacks = 0".
- **AC4** Keeping distance, logged: with the player walking toward the spitter until 30 px away, the
  spitter's distance to the player grows back above 52 px within 120 updates ("backs away = true").
- **AC5** Projectile, logged: speed measured over 10 updates is between 700 and 1100 px/s; a shot
  aimed at the player's position at the moment of firing reaches the player when the player stands
  still ("shots that reached the player ≥ 4 of 5"); each hit logs the damage inside 4.8 to 7.2 (before
  the player's armour) and the player's life drops by that amount; a miss is logged as a miss and
  changes no life. A shot fired with a cliff or rock between the spitter and the player is logged
  "stopped by terrain" and the player takes no damage. A second monster standing in the line of fire
  takes no damage ("monster hit by spitter shot = false").
- **AC6** `sand_spitter_packs.png` + notes: over 20 new instances of the Twilight Strand, the notes
  list each instance's packs (kind Drowned or Sand Spitter, size, rarity kind). Every pack has 1 to 3
  monsters (the rare-led ones one more, as for Drowned packs). The share of Sand Spitter packs over
  all 20 instances is between 20 % and 47 % (expected 33 %), and every instance still has at least
  one magic pack and one rare-led pack. One screenshot shows a Sand Spitter pack, sand-coloured
  creatures standing together on the beach, with the name plate "Sand Spitter" on hover.
- **AC7** Instance cache: leaving the zone and coming back inside 10 minutes (fake clock as in the D13
  test) logs "after reload: same packs = true" including each member's kind and rarity.
- **AC8** The spitter's death plays its death sheet and leaves the body, like the Drowned (a
  screenshot of one dead spitter, or a logged "sheet = death, last frame = true"); its flinch plays
  on a stunned hit.
- **AC9** Speed: with 10 Sand Spitters awake and firing at the player for 300 updates, the average
  frame time stays under 16.7 ms and no frame takes over 50 ms (logged).
- **AC10** Earlier scenarios (`monster_packs`, `target_normal`, a Hillock fight, and
  `sand_spitter_in_zone`) still run to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `sand_spitter_shoots`: wait for the Twilight Strand. Place a normal Sand Spitter 600 px from the
  Marauder on open ground, the player still. Log its values (AC2, also a magic and a rare one made
  with `MonsterModifiers.give`). Run updates, log distance and shots each 30 updates (AC3), shoot
  `sand_spitter_shoots` once a projectile is in flight at distance about 250 px. Then walk the player
  toward it (AC4); aim five shots at the standing player and log each (AC5); repeat once with a
  rock or cliff between them and once with a second monster in the line. Add 9 more spitters and log
  frame times for 300 updates (AC9). Stop.
- `sand_spitter_packs`: create 20 instances of the Strand with different seeds, log every pack (AC6),
  shoot `sand_spitter_packs.png` with the camera on a spitter pack, hover one member and shoot
  `sand_spitter_plate.png`; leave and come back (as the L key does) and log AC7. Stop.

# Allowed differences
- The projectile is a plain ball, not PoE's sand-ball art or mortar arc.
- Exact distance kept (inside the 6 to 30 unit band) and the retreat speed are the implementer's
  choice; the unit scale of 8.7 px is itself unverified.
- Projectile speed is a guess (900 px/s) until a gameplay video can be checked.
- Pack kinds are dealt by weight, so the share varies from instance to instance within AC6's limits.
