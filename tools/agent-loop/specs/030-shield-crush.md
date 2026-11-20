---
id: 030-shield-crush
title: Shield Crush, a shield attack that sends three waves in front of the player with damage taken from the shield
todo_item: F03 Shield Crush (first quest gem)
reference: 030-shield-crush.md
scenarios: shield_crush_numbers, shield_crush_use, shield_crush_tooltip, shield_crush_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The Marauder's third quest gem "Shield Crush" exists as a skill gem with the game's level 1 to 6 numbers. It only
works with a shield in the off hand. One use swipes the shield and sends three waves of physical damage in front of
the player; the damage is not the main-hand weapon's but comes from the gem's level and from the shield's armour.
It has a tooltip, a picture and levels like the other gems (F01).

# Scope
1. **The gem.** Add `GemType.SHIELD_CRUSH` ("Shield Crush", red, tags Attack, Melee, Area, Physical: T:activeskills
   `shield_crush` `ActiveSkillTypes` Attack, RequiresShield, Melee, Area, Multistrikeable, Physical), its picture in
   `resources/poe/gems/` and `resources/poe/skills/` (`Art/2DArt/SkillIcons/ShieldCrush.dds`; cut it the way the
   other gem and skill pictures were made and say how in the summary), and `ItemBase.SHIELD_CRUSH_GEM` the way
   `GROUND_SLAM_GEM` is. Experience type: read T:skillgems r687 `ItemExperienceType` and write it in the
   `gem SHIELD_CRUSH ...` line of `resources/gem_levels.txt` (GemProgression1 if the row says so).
2. **Levels 1 to 6.** Add `active` rows to `resources/gem_levels.txt` (the format may get new columns for the
   shield numbers; keep the old rows readable): player level 1, 2, 4, 7, 11, 16; mana 7, 7, 7, 7, 8, 8; attack
   speed change 0; base damage (min–max) 4–6, 5–7, 6–9, 8–12, 12–17, 17–25; added damage per 15 armour of the
   shield (min–max) 3–5, 3–5, 3–5, 5–7, 5–7, 5–7; extra wave radius 0, 0, 1, 1, 1, 2
   (T:grantedeffectstatsetsperlevel rows of `StatSet` `ShieldCrush`, r71325 onward, columns `BaseResolvedValues`
   and `AdditionalStatsValues`; mana from T:grantedeffectsperlevel `GrantedEffect` ShieldCrush). Put the source
   rows in the comment.
3. **Needs a shield.** With no shield in the off hand the skill is not used: no mana is spent, no wave, and a short
   message appears ("Requires a shield" or similar, wording unverified). Its tooltip says so in red when no shield
   is worn. A main-hand weapon is not required (unarmed works).
4. **Damage of one wave hit.** Physical damage = base damage of the level (min–max, rolled) + floor(shield armour
   ÷ 15) × the per-15 added damage of the level (min–max). "Shield armour" is the armour of the worn shield after
   its own modifiers (the shield's evasion would count too; the Splintered Tower Shield has none). The main hand's
   weapon damage is not used. The player's usual increased and more modifiers, critical strike (the gem's attack
   critical chance is 5 %, `AttackCritChance` 500) and the target's armour apply as for any attack. The details
   are **unverified**, see the reference.
5. **How it plays.** One use takes the usual attack time (attack speed change 0; with no weapon the unarmed time)
   and is aimed at the cursor. It throws three waves in front of the player, one after the other, each an arc of
   the same width and longer than the one before (numbers **unverified**: use 90, 150 and 210 px reach, 100° wide,
   0.15 s apart, and log them). Every wave hurts each monster inside it once. A monster inside two overlapping
   waves is hit twice (the game text says so); a monster inside one wave is hit once. Each hit rolls its hit
   chance on its own. The first draft may be simple: a pale arc that grows outward for each wave; the look is judged
   only on "three visible waves, in front of the player, where the damage happens". The extra radius of levels 3
   to 6 lengthens each wave's reach by that many units × 8.7 px (the project's pixels per unit), logged.
6. **Getting the gem.** As for Molten Strike (F02): the testing kit holds one Shield Crush gem, and a test hook can
   put one into the inventory or a socket; the new-game kit is unchanged. A Splintered Tower Shield is in the
   testing kit too, if it is not already. Say in the summary where the gem is created so D04 can offer it.
7. **Test hooks.** The gem's values by level; the list of waves of the last use (reach, which monsters each hit,
   damage of each hit); the damage range of a hit for a given shield armour; mana before and after.

# Out of scope
- The quest reward window (D04), Ground Slam's check (F04), Shield Charge (F09) and the other new gems.
- Blocking, block chance and the "Crushing Fist" retaliation conditions (E phase and F07).
- Levels above 6, quality, requirement checks for equipping (E05), and the `shield_crush_alt_x` / `_alt_y` and
  Mercenary variants.
- The lightning conversion of the `GAKiloavaShieldCrush` encounter version.

# Acceptance criteria
- **AC1** `shield_crush_numbers` logs the gem's rows for levels 1 to 6 next to the table values: player level 1, 2, 4,
  7, 11, 16; mana 7, 7, 7, 7, 8, 8; attack speed change 0; base damage 4–6, 5–7, 6–9, 8–12, 12–17, 17–25; per-15
  added damage 3–5, 3–5, 3–5, 5–7, 5–7, 5–7; extra radius 0, 0, 1, 1, 1, 2; "equal = true" for each level.
- **AC2** `shield_crush_numbers` logs the hit damage range (before defences) of a level 1 gem for shields of armour 9,
  14, 45 and 60: 9 → 4–6 (0 steps), 14 → 4–6, 45 → 13–21 (3 steps: 4+9, 6+15), 60 → 16–26 (4 steps); and for a
  level 4 gem with armour 45: 23–33 (8+15, 12+21). Changing the main hand from nothing to a Driftwood Club leaves
  each range unchanged.
- **AC3** `shield_crush_numbers` logs that, with no shield in the off hand, one use spends 0 mana and creates 0 waves
  and logs "requires shield = true"; with the shield worn the same use spends the gem's mana (7).
- **AC4** `shield_crush_use` (`shield_crush_a.png` to `_c.png`) shows the Marauder with a shield facing Drowned
  standing at 80, 140 and 200 px in front of her and one 140 px behind her: (a) the swipe frame, (b) a wave in the
  air mid-use, (c) after the use with the life bars of the hit monsters lower and the one behind untouched.
  `notes.txt` logs the three wave reaches; for each monster how many waves hit it and its life before and after
  (never any hit for the one behind); and that the player took no damage.
- **AC5** `notes.txt` of `shield_crush_use` logs, with the hit chance forced to 100 %, that a monster standing in the
  overlap of two waves was hit twice and a monster in only the last wave once (the logged hit counts), and that
  the damage of each hit is inside the AC2 range for the shield worn.
- **AC6** `shield_crush_tooltip.png` shows the gem's tooltip (inventory open, gem under the cursor) with the name, the
  tag line (Attack, Melee, Area, Physical), "Level: 1", "Cost: 7 Mana", the base damage and the per-15-armour line,
  and a red "Requires a shield" line while no shield is worn; `shield_crush_tooltip_b.png` shows it with the shield
  worn and no red line. The picture is the Shield Crush art, not another gem's.
- **AC7** One fitting support in the socket (say which; Added Fire Damage if it fits) changes the logged range in the
  expected direction, logged next to the unsupported value. If a support does not fit the gem's tags the log says
  "not supported" for it.
- **AC8** Speed: `shield_crush_frame_time` uses the skill every attack time for 300 updates against ten Drowned; the
  average frame time stays under 16.7 ms and no frame is over 50 ms; the slowest frame is logged.
- **AC9** Heavy Strike, Ground Slam, Molten Strike and Fireball still work as before in `shield_crush_use` (one use
  each, logged with its damage), and the older capture scenarios finish with no exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `shield_crush_numbers`: new game with the testing kit. Build the gems and shields of AC1 to AC3 and AC7 (levels 1
  to 6 by the test hook; shield armour set by a test hook where no base has the wanted value), log, stop. No picture.
- `shield_crush_use`: wait for the zone; wear the shield, put a Shield Crush gem in a socket and bind it to the left
  button; place the Drowned of AC4 (stand still, no attack; hit chance forced for AC5); use the skill toward the
  line; shoot at the swipe, 0.15 s later and 0.8 s later; log AC4 and AC5; use Heavy Strike, Ground Slam, Molten
  Strike and Fireball once each (AC9); stop.
- `shield_crush_tooltip`: open the inventory, put the gem there, point at it, shoot the two pictures of AC6 (without
  and with the shield worn); log the tooltip lines; stop.
- `shield_crush_frame_time`: ten Drowned in front of the player, the skill used every attack time for 300 updates,
  log average and slowest frame (AC8), stop.

# Allowed differences
- The waves' shape, reach, angle, timing, colour and size (reference F7 is unverified); a reach inside 60 to 280 px
  and an angle inside 60° to 140° is fine if logged and the three waves still overlap in pairs.
- Rounding of the per-15 steps: floor, unless the summary shows why not.
- Whether the shield's evasion counts in the per-15 steps (the shield used has none).
- The tooltip's wording of the damage lines and of the shield message.
- Which fitting support is used in AC7.
