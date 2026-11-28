---
id: 058-leap-slam
title: Leap Slam jumps the player to the clicked point and slams the ground there
todo_item: F11 Leap Slam
reference: 058-leap-slam.md
scenarios: leap_slam_numbers, leap_slam_use
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
F11 asks for Leap Slam, the Marauder's jump gem (reward of "The Caged Brute", `a1q2`, from Tarkleigh). The player jumps through the
air to the clicked point, passes over obstacles and monsters, and lands with a weapon slam that hurts, stuns and knocks back what is
around the landing point. It reuses the `Dash` of spec 056 (a straight forced move) with a different ground rule: a jump is not
stopped by monsters or low obstacles on the way, only the landing point has to be open ground. The Marauder gets the gem as a quest
reward; the quest itself (Lower Prison, Brutus) is out of the current scope, so the gem is reached in a scenario through the reward
window code.

# Scope
1. **The jump.** A jump step of the player built on `Dash` (or next to it, sharing its "player cannot act" handling): the player
   moves in a straight line toward the cursor over a fixed time, with a visible arc (the sprite is drawn raised by a sine of the
   progress, up to about 60 px; the shadow stays on the ground, if the project already draws one). While in the air the player is
   not blocked by monsters, totems, debris or water on the way (A04: the jump passes the creature and terrain layers that are not
   cliffs or walls), is not hit by melee attacks (**unverified**, reference F6; say in the notes what was done) and ignores clicks
   and other skill inputs. A cliff or wall between the start and the cursor does not stop the jump if the landing point is open
   ground; otherwise the landing point is moved back along the line to the last open point at least 40 px short (never inside
   rock or deep water).
2. **The gem.** `GemType.LEAP_SLAM("Leap Slam", RED, "leap_slam", ...)` next to the other red gems. Tags: Attack, Area, Melee,
   Movement, Travel, Slam, Totemable (T:activeskills r24 `ActiveSkillTypes`; Totemable is only listed). Icon
   `Art/2DArt/SkillIcons/iconleapslam.dds` cut like the other skill icons (say how; a placeholder is allowed if it can't be cut, say
   so). `ItemBase.LEAP_SLAM_GEM` like the other gem bases (T:baseitemtypes r1653, `Gems/SkillGemLeapSlam`, already named in
   `resources/quest_rewards.txt`). Level data for gem levels 1 to 6 in `resources/gem_levels.txt` (see AC1). The gem needs a
   weapon of one of the item classes of reference F1 (one- and two-handed sword, axe, mace, sceptre, staff). With no weapon or
   with a bow or a shield-only set-up the use is refused, as Ground Slam's weapon rule is (reuse that refusal, do not rebuild it).
3. **Using it.** Targeted at the ground or an enemy. The jump covers the distance to the cursor, from a **minimum of 70 px** (a closer
   cursor is raised to 70 px: the stat `leap_slam_minimum_distance` exists but its value is not in the rows read, reference F4,
   **unverified**) to a **maximum of 60 units ≈ 520 px** (**unverified**, the same project value as Shield Charge). The jump lasts
   a fixed **0.5 s** whatever the distance (**unverified**, reference F5), so it has a speed of distance ÷ 0.5 s. Mana is spent at
   the start, and there is no cooldown. The landing slam lands when the jump ends; the table's cast time of 1400 ms and the extra
   550 ms of weapon time (`additional_weapon_base_attack_time_ms`) are only logged, not used as a wind-up.
4. **The slam.** At landing, every monster whose centre is within **15 units = 130 px** of the landing point (T:grantedeffectstatsets
   r113 `active_skill_base_area_of_effect_radius` 15, project scale 8.7 px per unit) takes one hit through the normal B02 hit path:
   weapon damage of the main hand × the gem level's `BaseMultiplier` (AC1) as Ground Slam uses it (spec 052: 3230 = 132.3 %,
   check how the code already reads the column and do the same). The hit is a normal attack hit: it can miss, be reduced by armour
   and crit with the weapon. An enemy on **full life** is always stunned by the slam (`always_stun_enemies_that_are_on_full_life`)
   with a stun lasting (1 + the level's `stun_duration_+%_vs_enemies_that_are_on_full_life` / 100) × the B02 stun time; every other
   monster uses the B02 stun rule. Every monster within the radius that is not a boss/unique is **knocked back** away from the
   landing point to the edge of the radius plus 20 px (`leap_slam_always_knockback_within_range`; at most 130 px of movement, never
   through a wall or into rock).
5. **Enemies under the landing point are pushed out of the way** (the description: "Enemies you would land on are pushed out of the
   way"): a monster closer than 30 px to the landing point is moved out to 30 px from it before the slam, away from the player's
   path. The player never ends overlapping a monster.
6. **Supports and totems.** Linked attack supports that already work (Faster Attacks, Added Fire Damage, Melee Splash, Ruthless, Chance
   to Bleed, Momentum, Ancestral Call, Lifetap) apply as they do to Ground Slam, because the slam is a normal attack hit; the cost
   multiplier (×110 % etc.) applies to the mana cost. Nothing new is written for them. Leap Slam cannot be used by a totem in this
   spec (the Totemable tag is not made to do anything).
7. **Tooltip.** Cost (`6 Mana`), Requirement (`Level 10`), "Attack Time 1.40 sec" (the table's cast time; say so), "Effectiveness of
   Added Damage"-style lines are not needed; "Damage Effectiveness 364%" (level 1, the project's wording for the other slams),
   "Area of Effect radius 15" (units) and "Stun Duration vs Full-Life Enemies +20%", the game's description from T:activeskills
   r24 (shorten if too long; say so). Reuse the existing tooltip lines; do not rebuild the tooltip.
8. **Obtaining it.** The reward window offers Leap Slam in `a1q2`'s Tarkleigh choice as the data file `resources/quest_rewards.txt`
   already lists (r158 for the Marauder; do not change it). The scenario sets the quest state that makes the window appear and
   takes it; the gem is a level 1 item that can be socketed and put on the skill bar. The level requirement refusal applies: gem
   level 1 needs player level 10.
9. A jump is started only from a standing position or while walking; not during another skill, a stun or a totem cast, or while
   already in the air.

# Out of scope
- The quest "The Caged Brute", the Lower Prison, Brutus and Nessa's reward (paused scope): only the reward window code is used.
- Jumping over cliffs onto higher ground (the game's maps here have no heights between zones' parts), Whirling Blades, Leap Slam
  used by monsters (Goatman leap slam), the gem's quality bonuses.
- Effect art for the landing (F17) and sounds (S03): a plain ring/dust effect or none is fine.
- Gem levels above 6; `leap_slam_base_ground_fire_damage`, caustic cloud and zombie-spawn stats (variants of the skill).

# Acceptance criteria
- **AC1** `leap_slam_numbers` logs for gem levels 1 to 6, one line each: player level requirement, mana cost, `BaseMultiplier`
  (damage effectiveness), stun duration vs full-life enemies %, "equal = true". Expected (T:grantedeffectsperlevel r1592–r1597
  `LeapSlam`; T:grantedeffectstatsetsperlevel r1576–r1581): 10/6/3640/+20; 13/6/4250/+21; 17/7/4920/+22; 21/7/5620/+23;
  25/7/6340/+24; 29/7/7100/+25. It also logs cooldown 0, stored uses 0, the cast time 1400 ms, the radius 15 units = 130 px, the
  jump limits 70 px and 520 px, the 0.5 s duration, and its experience type read from T:skillgems (the row of
  `Gems/SkillGemLeapSlam`, r5 in the TODO's numbering).
- **AC2** `notes.txt` logs a jump with the cursor 400 px away on open ground, gem level 1, player level 10 with the Driftwood Club:
  "used = true", mana spent 6, final position within 6 px of the cursor, duration within 0.05 s of 0.5 s, input ignored during it
  ("input ignored = true", a click does nothing), the pose and a sprite lift above zero at the middle ("lift at middle > 0 = true")
  and 0 at the end. Cursor at 900 px: final distance 520 px ±10 px. Cursor at 30 px: lands at 70 px ±6 px.
- **AC3** Over obstacles: a line of three Drowned between start and landing point. The jump passes them: "monsters on the way
  blocked the jump = false", the player lands at the cursor, and none of the three on the way is hit when they are further than
  130 px from the landing point. A rock or water patch between start and cursor does not stop the jump either; a cursor
  on a rock face (not open ground) lands at the last open point at least 40 px short, "landing moved = true", and the player's final
  position is not inside rock.
- **AC4** Slam numbers: a Drowned at full life 50 px from the landing point is hit once and stunned ("stunned by full life rule
  = true"), knocked back to 150 ±10 px from the landing point; a Drowned 200 px from the landing point is not hit; a Drowned at 30 px
  first being under the player's landing point is pushed out to 30 px and then hit ("pushed out = true"). The damage of one hit on
  a fixed target at gem level 1 is logged as weapon damage × 3.64 (Driftwood Club 6–8 → 21.8–29.1 before armour, within rounding),
  and at level 6 × 7.10.
- **AC5** Refusals logged: no weapon (refused, mana unchanged, "needs a weapon"), a shield-only set-up refused the same way, player level
  9 with the level 1 gem ("level too low"), mana 5 of 6 (refused, no movement), a use while already in the air (refused).
- **AC6** `leap_slam_tooltip.png` shows the lines of Scope 7 for level 1 with AC1's numbers. `notes.txt` logs the lines.
- **AC7** `leap_slam_use_ready.png`, `leap_slam_use_air.png`, `leap_slam_use_land.png`: the player with the club before the jump with
  the cursor 400 px away and three Drowned between; the player drawn raised in the air above the Drowned (the Drowned
  unhurt); the player at the landing point, the Drowned near it moved away with visible life bars on those hit. The first and last
  pictures show the player ~400 px apart, and the third shows no one standing in rock.
- **AC8** Obtaining: `notes.txt` logs that the reward window offers Leap Slam in the `a1q2` Tarkleigh choice; taking it adds a gem item
  "Leap Slam" to the inventory that can be socketed in a weapon, "taken = true".
- **AC9** Speed: during `leap_slam_use` the average frame time over 300 updates stays under 16.7 ms and no frame takes more than 50 ms
  while the jump is used 5 times with 8 Drowned around.
- **AC10** Earlier scenarios (at least `shield_charge_numbers`, `shield_charge_use`, `melee_splash_lifetap_*` as named in the
  code, `ground_slam_*`, `decoy_totem_use`, `steelskin_use`, `cooldown_unit` and the click-to-attack ones) still run and end
  without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `leap_slam_numbers`: no world picture for the logs. Build the gem at levels 1 to 6 and log AC1; the AC4 damage values on a fixed
  target; the AC5 refusals on a `Player` directly; AC8 through the reward window code. Then open the inventory with the gem hovered
  and shoot `leap_slam_tooltip`.
- `leap_slam_use`: in The Twilight Strand, the Marauder at level 10 with the Driftwood Club, Leap Slam and Heavy Strike on the skill
  bar. Run the AC2 distance cases on open ground and at a rock face; set up three Drowned in a line 150–350 px away and others at the
  distances of AC4; shoot `leap_slam_use_ready`, `leap_slam_use_air` (about half the jump), `leap_slam_use_land`; log AC2, AC3, AC4;
  do the speed run of AC9 with 8 Drowned.

# Allowed differences
- The jump's maximum and minimum distances, duration, arc height, the knock-back distance and the push-out radius are **unverified**
  readings: the notes must state the values used. The game files hold the per-level numbers, the 15-unit radius, the cast time and
  the full-life stun rule, not the jump geometry.
- The run or attack pose used in the air (no jump animation is required), no landing effect art, no sound.
- Wording of refusal messages and the tooltip description length.
