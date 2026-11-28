---
id: 052-ground-slam-rows
title: Ground Slam uses its game rows: closer enemies take more damage, bigger stun chance, weapon restriction
todo_item: F04 Ground Slam checked against its rows
reference: 052-ground-slam-rows.md
scenarios: ground_slam_numbers, ground_slam_use
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Ground Slam (the Marauder's first quest gem, `GemType.GROUND_SLAM`) already exists with its
mana cost, attack speed and damage effectiveness. This item checks every number of the gem
against its game rows (levels 1 to 6) and adds the three things it does that the code does not:
**enemies close to the player take more damage**, **its hits stun more easily**, and **it cannot
be used with a weapon it does not allow** (swords, daggers, bows and so on).

# Scope
1. **Check the six levels** of Ground Slam against the rows named in the reference (F1, F2): mana
   cost, attack speed change, player level requirement, damage effectiveness. `GemType`
   and `resources/gem_levels.txt` already have most of them; fix any difference and say which in the
   summary. Add to `gem_levels.txt` the two per-level values that are missing, from
   `AdditionalStatsValues` (F2): the extra radius in units (0, 1, 1, 2, 2, 3) and the
   close-target damage bonus in % (40, 40, 41, 41, 42, 42).
2. **Closer enemies take more damage.** A monster inside the slam's wedge takes the hit's damage
   multiplied by `1 + bonus/100 × (1 − distance / radius)`: the full bonus (+40 % at level 1) at the player's
   feet, none at the edge (F3; the straight-line fall-off is **unverified**, say so in the summary).
   Every monster hit rolls its own damage as before; the multiplier is applied to the rolled hit.
3. **Bigger radius with the gem level.** The wedge radius is today the constant `SLAM_RADIUS`
   (230 px). Keep it as the level 1 radius and add the level's extra radius × 8.7 px per unit (F4).
   Increased Area of Effect still scales it as now.
4. **Stun.** Ground Slam's stat set lowers the target's stun threshold by 25 % (F5): the life used in
   the stun chance formula (`Defences.stunChance`, R2) is multiplied by 0.75 for hits of this skill, so its chance is
   1 / 0.75 = 1.33 times the plain chance (before the 20 % minimum and the 100 % cap). The
   application of the reduction is **unverified** (F5), say so in the summary. Other skills do not change.
5. **Weapon restriction.** Ground Slam needs an Axe, Mace, Sceptre, Staff or no weapon (F6). With
   another weapon class equipped (a sword, for example) the skill is refused exactly like Shield Crush without a shield:
   no mana spent, no swing, a red line "Requires an Axe, Mace, Sceptre, Staff or Unarmed" in the
   gem's tooltip and in the same place where "Requires a Shield" shows when the skill is used. Find how the
   code knows an item's class (`ItemBase`) and reuse the Shield Crush check; do not hard-code
   item names. A class that does not exist in this game yet needs no code.
6. **Tooltip.** The gem's tooltip shows the numbers of its present level: mana cost, attack speed
   (−10 %), damage effectiveness, "Stun threshold reduced by 25 %" (**wording unverified**), the close-target
   bonus and the radius. Use the tooltip's existing line style; do not rebuild it.

# Out of scope
- The look of the slam (the plain fading wedge stays; real effect art is item F17).
- Endurance charges, poison and other Input stats of the skill (they come from gems and passives
  that do not exist yet).
- Knockback, critical strikes (the tables give Ground Slam 0 critical chance and the game has none yet), and the other
  gems' numbers.
- Supports other than the ones that already work with Ground Slam: Ancestral Call keeps refusing it (it is
  `MeleeSingleTarget` only).

# Acceptance criteria
- **AC1** `ground_slam_numbers` writes, for levels 1 to 6, one line per level to `notes.txt` with: mana cost,
  attack speed change, player level requirement, damage effectiveness, extra radius (units), close-target bonus
  (%). They equal the rows of F1 and F2 exactly: 6/−10/1/3230/0/40, 6/−10/2/3880/1/40, 6/−10/4/4580/1/41, 7/−10/7/5350/2/41,
  7/−10/11/6180/2/42, 7/−10/16/7100/3/42, each ending with "equal = true".
- **AC2** `notes.txt` logs the level 1 wedge radius in px (230) and at levels 3 and 6 (230 + 8.7 × 1 = 239 and
  230 + 8.7 × 3 = 256, rounded to the pixel), and with Increased Area of Effect linked at level 1 (230 × √1.30 = 262).
- **AC3** `notes.txt` logs one hit rolled at 10 damage for monsters standing 0 %, 50 % and 100 % of the radius away
  at level 1: the damage after the multiplier is 14.0, 12.0 and 10.0 (±0.1) and "closer = more damage = true".
- **AC4** `notes.txt` logs the stun chance of a 5 damage hit on a level 1 Drowned (24 life) with Ground Slam
  and the same hit with a plain strike: the Ground Slam chance is 1.33 times the plain one, to within 0.5 points, while neither exceeds 100 %.
  A hit of 1 damage logs 0 % for both (below the 20 % minimum).
- **AC5** `notes.txt` logs the weapon check: Marauder with the Driftwood Club (a mace) = allowed, unarmed = allowed,
  with a sword = refused, with "mana before = mana after" and the refusal line text for the refused case.
- **AC6** `ground_slam_tooltip.png`: the tooltip of the gem at level 1 shows its tags, 6 mana, the
  attack speed, the damage as a percentage of the weapon, the stun line and the close-target bonus. At level 4 (second
  shot, `ground_slam_tooltip_l4.png`) it shows 7 mana and 41 %.
- **AC7** `ground_slam_use.png`: three Drowned stand in the wedge at about 60, 140 and 210 px from the
  player and a fourth one stands outside it (behind the player). After one use the notes list for each monster its
  distance, the damage taken and whether it was hit: the three in the wedge are hit with damage growing as they get
  closer, the one behind is not hit. The screenshot is taken during the flash of the wedge.
- **AC8** `ground_slam_use_sword.png`: with a sword equipped, a click on a Drowned in reach does not swing, the
  red requirement line shows, the player's mana is unchanged.
- **AC9** Speed: during `ground_slam_use` the average frame time over 300 updates stays under 16.7 ms and no
  frame takes more than 50 ms while the skill is used 10 times in a row against 8 Drowned.
- **AC10** Earlier scenarios (at least the Heavy Strike, Molten Strike, Shield Crush and Ancestral Call ones) still run
  and end without an exception, and Heavy Strike's logged hit and stun numbers are as they were: this item only changes
  hits of Ground Slam.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `ground_slam_numbers`: no screenshot of the world needed for the logs. Log AC1 to AC5 (build the six levels of the gem,
  the radius with and without Increased Area of Effect, the close-target damage with fixed distances and a fixed roll,
  the two stun chances, the weapon checks). Then open the inventory with the gem hovered and shoot
  `ground_slam_tooltip` at level 1, raise it to level 4 and shoot `ground_slam_tooltip_l4`.
- `ground_slam_use`: in The Twilight Strand, Marauder with the Driftwood Club and Ground Slam linked, the player at a clear spot.
  Place four idle Drowned as in AC7 (they must not attack in the shot), aim along the first three, use the
  skill, shoot `ground_slam_use` on the update of the flash, log the per-monster lines. Then repeat 10 uses against
  8 Drowned for the speed numbers (AC9). Last, put a sword in the weapon slot, click on a Drowned in reach, wait 30
  updates and shoot `ground_slam_use_sword`; log mana before and after.

# Allowed differences
- The wedge's shape (radius 230 px, half angle 40°) and the player's slam animation are the project's, not PoE's: the
  game's real radius and angle are not in the tables (reference F4).
- The straight-line fall-off of the close-target bonus and the way the stun threshold reduction is applied are best
  readings of the stat names, marked unverified in the reference.
- The fading wedge stands in for the game's ground crack effect.
