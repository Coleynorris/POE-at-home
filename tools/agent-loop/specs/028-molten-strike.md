---
id: 028-molten-strike
title: Molten Strike, a strike that turns part of its damage to fire and throws balls of magma around its target
todo_item: F02 Molten Strike (first quest gem)
reference: 028-molten-strike.md
scenarios: molten_strike_numbers, molten_strike_use, molten_strike_tooltip, molten_strike_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The Marauder's first quest gem "Molten Strike" exists as a skill gem with the game's level 1 to 6 numbers. Used on
a monster it hits the monster in front of the player like Heavy Strike (a strike), 60 % of its physical damage
is dealt as fire, and four balls of magma then leave the struck monster and land around it, each hurting the
monsters where it lands. The gem has a tooltip, a picture and levels like the other gems (F01).

# Scope
1. **The gem.** Add `GemType.MOLTEN_STRIKE` ("Molten Strike", red, tags Attack, Melee, Strike, Projectile, Area,
   Fire: T:activeskills r453 `ActiveSkillTypes`; the tag `Projectile` here only labels the tooltip and the
   support rules, the skill must still strike first, see item 3), its picture in `resources/poe/gems/` and
   `resources/poe/skills/` (the skill icon is `Art/2DArt/SkillIcons/MoltenStrike.dds`, T:activeskills r453
   `Icon_DDSFile`; cut it the way the other gem and skill pictures were made, and say how in the summary).
   Level 1 values: mana 6, attack speed change 0 %, damage effectiveness 126.5 % (table 2650 = the part above 100 %,
   the rule used for Heavy Strike and Ground Slam in `resources/gem_levels.txt`), experience type
   `GemProgression1`. Add `ItemBase.MOLTEN_STRIKE_GEM` the way `GROUND_SLAM_GEM` is.
2. **Levels 1 to 6.** Add the `active` rows for Molten Strike to `resources/gem_levels.txt` (same format, source in
   the comment): player level needed 1, 2, 4, 7, 11, 16; mana 6, 6, 6, 6, 6, 7; attack speed change 0 at all of
   them; effectiveness 2650, 3240, 3890, 4600, 5370, 6200 (T:grantedeffectstatsetsperlevel r14998–r15003 and
   T:grantedeffectsperlevel r15128–r15133), plus the `gem MOLTEN_STRIKE GemProgression1` line. The gem's level
   and experience work as built in F01 (nothing new to build there).
3. **How it plays.** One use:
   - it takes the same swing as Heavy Strike (nearest monster in front within reach; hit chance as for any
     attack; a miss throws no balls);
   - the strike's damage roll is split by the stat `skill_physical_damage_%_to_convert_to_fire` = 60
     (T:grantedeffectstatsets r3773, `ConstantStats`): 40 % of it physical, 60 % fire, each type meeting its own
     defence (the `Damage` record already has both);
   - when the strike hits, `base_number_of_projectiles` = 4 balls are thrown from the struck monster (same
     r3773). The balls are divided amongst the enemies the strike hit: the strike hits one monster, so all four
     leave that one. Each ball flies to a point on the ground around the target (spread evenly, at 60 to 140 px
     from it: **unverified**), lands after about 0.4 s and hurts every monster within about 60 px of where it
     lands (**unverified** radius) once, with the same damage roll as the strike, same 60 % fire split
     (**unverified** that the ball hit equals the strike's; the table's `-60` final modifier is on projectile
     ailment damage, not on the hit). The struck monster can be hit by the balls too, as in the game;
   - a ball that would land in a wall or on rock lands at the last walkable point on its way (use the
     collision rules of A04); balls never hurt the player or other allies;
   - each use costs the gem's mana cost and takes the weapon's attack time (attack speed change 0).
   The first draft of the balls may be simple: a small glowing fire ball moving along a short arc to the
   landing point and a short fire flash on landing (reuse `SkillEffects`). The look is not judged beyond "visible,
   fire coloured, lands where the damage happens".
4. **Tooltip.** Like the other attack gems: "Level: N", "Cost: 6 Mana", "Attack Damage: 126.5% of Base"; plus the
   two lines from the game's description: "60% of Physical Damage Converted to Fire Damage" and "Fires 4
   Projectiles" (wording **unverified**; the game's stat texts are not dumped).
5. **Getting the gem.** The quest reward window (D04) is not built yet. For now: the testing kit (the key-gated kit
   of C03) holds one Molten Strike gem, and a test hook puts one into the inventory or a socket. The new-game kit
   of C03 is unchanged (no gem). Say in the summary where the gem is created so D04 can offer it.
6. **Test hooks.** Molten Strike's gem values by level; the last use's list of balls (landing point, monsters
   hurt by each, fire and physical part of each hit); the mana before and after a use.

# Out of scope
- The quest reward choice (D04) and the other two reward gems (Shield Crush: F03; Ground Slam check: F04).
- Supports other than the ones already in the game; the three new attack supports (F05).
- Chaining, "Molten Strike of the Zenith", threshold jewel effects, the Vaal version, quality.
- Real resistances of monsters (the Drowned has none here: log what the build uses) and gem levels above 6.
- A gem requirement of Strength (E05).

# Acceptance criteria
- **AC1** `molten_strike_numbers` logs the gem's rows for levels 1 to 6 next to the table rows: player level 1, 2, 4,
  7, 11, 16; mana 6, 6, 6, 6, 6, 7; effectiveness 126.5, 132.4, 138.9, 146.0, 153.7, 162.0 (%); attack speed
  change 0 at each; "equal = true" for each level. The tooltip of a level 3 gem shows "Level: 3" and "Attack
  Damage: 138.9% of Base".
- **AC2** `molten_strike_numbers` logs, for a level 1 Molten Strike and a level 1 Heavy Strike with the same weapon
  (Driftwood Club) and no supports, the computed damage per use before defences from `SkillStats`, and their
  ratio = 126.5 / 224.3 = 0.564 within 1 %. It also logs the split of one hit: physical share 0.40 and fire share
  0.60 over 200 rolled hits (each within 0.01 of the target).
- **AC3** `molten_strike_use` (`molten_strike_a.png` to `_c.png`) shows the Marauder striking a Drowned 100 px
  away with a pack of two more Drowned standing within 120 px of it: (a) the strike frame, (b) balls of fire in
  the air around the struck monster, (c) after landing, with the hit monsters' life bars lower. `notes.txt` logs
  "ball count = 4", for each ball its landing distance from the struck monster (60 to 140 px) and the number
  of monsters it hurt, "player hurt = false", and that at least one monster other than the struck one lost life
  from a ball in at least 15 of 20 repeated uses (the layout is fixed, the landing points are random).
- **AC4** `notes.txt` logs the mana before and after one use at level 1 (cost 6; the two differ by 6 plus the
  mana regenerated in the frames between; log the cost itself and "mana spent = cost"), the use time equal to the
  weapon's attack time, and, for a use that misses (force the accuracy roll or use an evading target; say how in
  the summary), "balls = 0".
- **AC5** `notes.txt` logs one hit on a monster with a fire resistance of 50 % (set it for the scenario): the fire
  part is halved and the physical part is not (physical 40 %, fire 60 % before; after: fire × 0.5), and with 0 %
  resistance the whole hit equals the unresisted roll.
- **AC6** `molten_strike_tooltip.png` shows the gem's tooltip (inventory panel open, gem under the cursor) with
  the name, the tag line (Attack, Melee, Strike, Projectile, Area, Fire), the level, the cost, the damage line and the two
  description lines; the gem's picture is the Molten Strike art, not another gem's.
- **AC7** A Molten Strike gem in the weapon's socket with a fitting support (Added Fire Damage or Increased Area of
  Effect, one of the two, say which) changes the logged damage or the ball landing radius in the expected
  direction (higher damage; larger ball radius by the square root of the area multiplier, as the Ground Slam
  wedge does). Logged in `molten_strike_numbers` next to the unsupported value.
- **AC8** Speed: `molten_strike_frame_time` fires Molten Strike every attack time for 300 updates at a pack of ten
  Drowned: the average frame time stays under 16.7 ms and no frame is over 50 ms; the slowest frame is logged.
- **AC9** Heavy Strike, Ground Slam and Fireball still work as before in `molten_strike_use` (one use of each logged
  with its damage; Ground Slam still hits an area, Fireball still a projectile; no ball from them), and the
  older capture scenarios finish with no exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `molten_strike_numbers`: new game with the testing kit. Build the gems and weapon of AC1 to AC2 and AC5 to AC7
  (levels 1 to 6 by the test hook), log the values, stop. No picture needed.
- `molten_strike_use`: wait for the zone; put a Molten Strike gem in the club's socket and bind it to the left
  button (the way earlier scenarios bind a skill); place three Drowned as in AC3 (stand still, no attack); use the
  skill toward the first one; shoot at the strike, 0.2 s later in flight and 0.8 s later; log AC3 and AC4; repeat 19
  more times without pictures for the 15-of-20 count (reset the monsters' life between uses); also use Heavy
  Strike, Ground Slam and Fireball once each (AC9); stop.
- `molten_strike_tooltip`: open the inventory panel, put the gem in the inventory, point at it, shoot
  `molten_strike_tooltip.png`; log the tooltip lines; stop.
- `molten_strike_frame_time`: ten Drowned in front of the player, the skill used every attack time for 300 updates,
  log average and slowest frame (AC8), stop.

# Allowed differences
- The balls' arc, size, colour, landing spread (60 to 140 px), landing time and radius (60 px): reference facts F6
  and F7 are unverified. A different spread inside 40 to 200 px and radius inside 40 to 100 px is fine if logged.
- Whether a ball's damage equals the strike's (reference F6): a lower share is allowed if the summary says which
  and why, but the fire/physical split stays 60/40.
- The tooltip's wording of the two description lines.
- Which fitting support is used in AC7.
