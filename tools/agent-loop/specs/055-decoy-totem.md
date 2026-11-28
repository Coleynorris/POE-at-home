---
id: 055-decoy-totem
title: Decoy Totem puts a totem on the ground that monsters attack instead of you
todo_item: F08 Totems, and Decoy Totem
reference: 055-decoy-totem.md
scenarios: decoy_totem_numbers, decoy_totem_use
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
F08 asks for "totems, and Decoy Totem". This spec is the whole of F08: a small **totem actor** (it has life, a time
limit, a place on the ground, and it can be hurt) and the **Decoy Totem** gem built on it. Decoy Totem is a reward gem of
"Breaking Some Eggs" (already in `resources/quest_rewards.txt`). Using it puts a totem at the cursor (inside a maximum
range from the player); every monster near the totem is taunted and attacks the totem instead of the player until the
totem dies or its 8 s run out. The totem deals no damage. Flamewood Support (F16, supports totem skills) will reuse the
totem actor later and is not part of this spec.

# Scope
1. **The totem actor** (`Totem`, a `Damageable` as in B02, drawn in the world, depth-sorted like monsters): position,
   life, time left, owner. It has a name plate "Totem" and a small life bar when hurt (reuse the monster life bar of B05).
   It cannot move, cannot be evaded against (hits on it always land: `totems_cannot_evade`), takes no stun and dies at 0
   life or when its time runs out. Sprite: a simple wooden-pole look is enough (own drawing, or a game model through
   the scripts of GAME_DATA.md if one is quick: say which in the notes). Only **one** totem of the player at a time: a
   new one removes the older (**unverified**, reference F6).
2. **The gem.** `GemType.DECOY_TOTEM("Decoy Totem", RED, ...)` next to Steelskin / Vigilant Strike. Tags: Spell, Totem,
   Duration (shown), Area, Cooldown, Strength. Level data in `resources/gem_levels.txt` (same fields as the other gems)
   for gem levels 1 to 4: mana cost, player level requirement, cooldown (4000 ms, stored uses 1, cooldown group 36), totem
   life bonus %, duration 8000 ms (values in AC1). It is cast (not an attack): cast time 1000 ms, no weapon rule, and no
   attack speed change. The skill needs no target: it is placed at the cursor.
3. **Placing.** The totem appears where the cursor is, if that spot is inside the placement range (60 units from the
   player: `base_totem_range`, 8.7 px per unit → about 520 px; **unverified** scale, reference F4) and is walkable ground
   (not rock or deep water). If the cursor is farther, the totem is put at the range limit on the line to the cursor
   (or, if the game's version walks first, say so: the simple version is fine). The cast takes 1000 ms during which the
   player stands still (reuse how Fireball / the cast skills stand still); the totem appears at the end of the cast.
   The cooldown (spec 053 mechanism: the `Cooldown` class, sweep on the skill bar, "Skill is on cooldown") starts at the
   use. Mana is spent at the start of the cast.
4. **The decoy.** While a totem is up, each monster within the taunt radius of it (**unverified**: use 30 units, about
   260 px, reference F5) is taunted: it picks the totem as its target instead of the player, walks to it and attacks
   it with its normal attack (its own hit range and attack time, its normal damage and hit path: the totem has no armour
   or evasion and the hit always lands). Monsters outside the radius that have not seen it ignore it. A taunted monster
   that was already attacking the player turns to the totem at its next attack decision. Ranged monsters (the Sand
   Spitter) keep their distance rule toward the totem and shoot it. When the totem dies or expires every monster goes
   back to the player. Projectiles of monsters aimed at the totem hit it and are stopped there (A04 layers: a projectile
   that hits the totem is consumed).
5. **Totem life.** Life = `defaultmonsterstats.Life` at the level of the totem × 1.20 × (1 + totem_life_+% / 100) where
   the level is the player's level when it is cast (**unverified** reading, reference F3) and 1.20 is the totem monster's
   `LifeMultiplier` 120 (T:monstervarieties r2344). Show the life in the notes for a level 4 and a level 10 player.
6. **Duration.** 8.0 s from the end of the cast, a thin timer bar or number is optional; the totem fades out for its last
   0.5 s (optional). Dying and expiring both remove it and release the taunted monsters.
7. **Obtaining it.** The reward window gives a working gem (icon, gem level 1, socketable, can go on the skill bar). Below
   the level requirement (4) the existing "level requirement" refusal applies. The gem icon is cut from
   `Art/2DArt/SkillIcons/taunttotem.dds` with the scripts of GAME_DATA.md (check how the other gem icons are made; if it
   cannot be cut, use a placeholder and say so).
8. **Tooltip.** Cost `9 Mana`, Cooldown Time `4.00 sec`, Cast Time `1.00 sec`, "Totem Duration: 8.00 sec", "Totem Placement
   Range: 60" (or in the project's units), and at gem level 2 or more the "+N% to Totem Life" line; the description "Summons a
   totem that taunts nearby monsters to attack it." Reuse the existing tooltip lines; do not rebuild the tooltip.

# Out of scope
- Totem supports (Flamewood = F16, Spell Totem, Ballista), "Totem Placement Speed" modifiers, totem limit changes from
  items or passives, totem resistances and "totem_%_maximum_life_inflicted_as_aoe_fire_damage_when_hit" (the Rejuvenation /
  Devouring variants).
- Other totems (Searing Bond, Holy Flame, ...), the totem of monsters, totems taking the player's damage.
- Taunt as a debuff on the monster (buff `taunted`) or the "less damage to enemies that haven't taunted you" effect of
  that buff: the first version only changes who the monster attacks.
- Effect art for the casting and the taunt ring (F17); sounds (S03).
- Anything about the cooldown being bypassed by totems (`totem_ignores_cooldown` applies to totems' own skills, none here).

# Acceptance criteria
- **AC1** `decoy_totem_numbers` logs for gem levels 1 to 4, one line each: mana cost, cooldown ms, player level
  requirement, totem life bonus %, "equal = true". Expected (T:grantedeffectsperlevel `DecoyTotem` r20118–r20121,
  T:grantedeffectstatsetsperlevel `DecoyTotem` r19961–r19964 `totem_life_+%`): 9 / 4000 / 4 / 0; 10 / 4000 / 6 / 4;
  10 / 4000 / 9 / 8; 12 / 4000 / 12 / 12. It also logs duration 8000 ms, cast time 1000 ms, range 60 units and the cooldown
  group 36.
- **AC2** `notes.txt` logs the totem's life for a level 4 player with a level 1 gem and a level 10 player with a level 4
  gem, with the formula pieces (monster life of the level, 1.20, the bonus). For level 4: life 36 × 1.20 = 43.2 → 43; for a
  level 10 player with a gem with +12 %: 78 × 1.20 × 1.12 = 104.8 → 105 (if the implementer reads the rule otherwise, the notes
  say so and the reference F3 states why).
- **AC3** `notes.txt` logs a use at the cursor 300 px away on open ground: "used = true", mana spent 9, a totem exists at the
  cursor ±2 px, "totem time left" 8.0 s ±0.1 s (counted from the end of the cast), and the cast lasted 1.0 s ±0.1 s (60 updates ±6)
  with the player not moving. A use with the cursor 900 px away places the totem at the range limit (distance from the
  player = 520 px ±10 px), and a use on rock refuses with a message (no mana spent) or puts the totem on the nearest floor: the notes
  say which.
- **AC4** `notes.txt` logs the cooldown with fake time as in AC4 of spec 054: used at update 0, refused at update 120
  ("used = false", mana unchanged, "Skill is on cooldown"), ready at update 240 ±2. A second totem at update 241 removes the
  first ("totems alive = 1").
- **AC5** `notes.txt` logs the decoy with 4 Drowned: before the totem, all four target the player (target = player). After the
  totem is placed within 150 px of them, three Drowned inside the taunt radius target the totem, and one Drowned placed 600 px
  from the totem (outside the radius) still targets the player. The notes log, after 600 updates, the totem's life before / after
  and the player's life unchanged (equal) while the three attack the totem. A Sand Spitter inside the radius shoots the totem:
  its projectile is logged as "hit totem" and the totem lost the spit's damage.
- **AC6** `notes.txt` logs the end: (1) a totem killed by the Drowned: logs "totem died", then the three Drowned target the player
  again within 30 updates; (2) a totem left alone expires at 8.0 s (480 updates ±3): "totem expired", life untouched. A Drowned
  hit on the totem is never a miss over 200 hits ("misses = 0").
- **AC7** The totem deals no damage: the notes log the player's life and the monsters' life unchanged by it over 480 updates
  with Drowned standing beside it (totem has no attack, "damage dealt by totem = 0").
- **AC8** Level and mana checks: a player of level 3 is refused ("level too low", no mana spent); at level 4 the skill is used.
  Not enough mana (8 left of 9): refused, nothing placed.
- **AC9** `decoy_totem_tooltip.png` (level 1) and `decoy_totem_tooltip_l2.png` show the lines of Scope 8 with the right numbers
  (9 mana, level 4 requirement, cooldown 4.00 sec, cast time 1.00 sec, duration 8.00 sec; at level 2 "+4% to Totem Life").
- **AC10** `decoy_totem_use_ready.png`, `decoy_totem_use_cast.png`, `decoy_totem_use_taunt.png`, `decoy_totem_use_cooldown.png`:
  the skill bar with Decoy Totem ready; the player in the cast pose with no totem yet; the totem standing at the cursor with
  three Drowned walking to / hitting it and the player not being attacked (name plate "Totem", life bar partly drawn, the totem
  clearly bigger than a flask icon and visible against the sand); and the sweep on the skill slot about half covered 120 updates after
  the use. The notes log the sweep fraction (0.50 ± 0.04).
- **AC11** Speed: during `decoy_totem_use` the average frame time over 300 updates stays under 16.7 ms and no frame takes more
  than 50 ms while the totem is placed 3 times (waiting out the cooldown) with 8 Drowned around it.
- **AC12** Earlier scenarios (at least `steelskin_numbers`, `steelskin_use`, `vigilant_strike_numbers`, `vigilant_strike_use`,
  `cooldown_unit`, `cooldown_in_game` and the Sand Spitter and monster-drop ones) still run and end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `decoy_totem_numbers`: no world screenshot needed for the logs. Build the gem at levels 1 to 4 and log AC1; AC2 on the totem
  life function; AC4's fake-time cooldown and AC8's checks on a `Player` directly. Then open the inventory with the gem hovered
  and shoot `decoy_totem_tooltip`, raise it to level 2 and shoot `decoy_totem_tooltip_l2`.
- `decoy_totem_use`: in The Twilight Strand, the Marauder at level 4 or more with Decoy Totem and Heavy Strike on the skill bar,
  four Drowned (and one Sand Spitter) placed 400 to 600 px away, with the cursor 300 px in front of the player. Shoot
  `decoy_totem_use_ready`; use the skill; during the cast shoot `decoy_totem_use_cast`; once the totem exists and the
  Drowned have reached it shoot `decoy_totem_use_taunt`; 120 updates after the use shoot `decoy_totem_use_cooldown`. Log AC3, AC5,
  AC6 and AC7 (several runs of the same set-up, rebuilding the monsters), then do the speed run of AC11.

# Allowed differences
- The totem's look (it is the project's own simple pole, or a game model if one was quick to render), its size on screen, the
  fade, and the wording of the refusal messages are free.
- The taunt radius, the placement range scale (px per unit) and the totem life level rule are **unverified** readings: the notes
  must state the values used. The game files hold the numbers `base_totem_range` 60 and `base_totem_duration` 8000, and the totem
  monster row, not the radius of the taunt or the rule giving the totem its level.
- The placement can be instant at the end of the cast; the game's totem rises with an animation (not needed).
- The reward gem's icon may be a placeholder if `taunttotem.dds` cannot be cut with the available scripts.
