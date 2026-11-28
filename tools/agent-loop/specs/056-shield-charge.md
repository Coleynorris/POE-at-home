---
id: 056-shield-charge
title: Shield Charge rushes the player to the clicked point, hurting and pushing what is in the way
todo_item: F09 Movement skills, and Shield Charge
reference: 056-shield-charge.md
scenarios: shield_charge_numbers, shield_charge_use
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
F09 asks for "movement skills, and Shield Charge". This spec adds the first **movement skill**: a short forced dash of the player
toward a point, with a hit on the way, and the Shield Charge gem built on it. Shield Charge is the second reward gem of "Breaking
Some Eggs" (`a1q4b`, already in `resources/quest_rewards.txt` as `Gems/SkillGemShieldCharge`, T:baseitemtypes r1660). It needs a
shield in the off hand like Shield Crush (spec 030). Using it makes the player rush toward the cursor at a much higher speed,
pushing monsters out of the way and hurting them with the shield, then slam in a small area at the end. Leap Slam (F11) will reuse
the dash and is not part of this spec.

# Scope
1. **The dash** (a reusable `Dash`/movement-skill step of the player, no gem knowledge inside it): for a given distance and speed
   the player moves along a straight line, ignores clicks and other skill inputs while it lasts, stops early at terrain it cannot
   cross (rock, deep water: A04 layers; the player never ends inside a wall) and plays the walk/run pose facing the direction.
   While dashing the player cannot be hit more than normal (no invulnerability); mouse input is read again when it ends.
2. **The gem.** `GemType.SHIELD_CHARGE("Shield Charge", RED, "shield_charge", ...)` next to Shield Crush. Tags: Attack, Melee, Area,
   Movement, Travel, Physical, Strength (T:activeskills r16 `ActiveSkillTypes`). Icon `Art/2DArt/SkillIcons/iconshieldcharge.dds` cut
   as the other gem and skill icons were (say how in the notes; placeholder allowed, say so). `ItemBase.SHIELD_CHARGE_GEM` like
   `SHIELD_CRUSH_GEM`; experience type `GemProgression4` (T:skillgems r16). Level data for gem levels 1 to 6 in
   `resources/gem_levels.txt` (see AC1). Requires a shield (existing "needs a shield" refusal of Shield Crush is reused).
3. **Using it.** Targeted at the ground or an enemy (`TARGETABLE_GROUND`, `ENEMY`). The player dashes toward the cursor up to a
   **maximum distance of 60 units ≈ 520 px** (**unverified** scale and value, reference F5); a closer cursor gives a shorter dash. Speed
   during the dash = normal movement speed × (1 + `base_movement_velocity_+%`/100) with the per-level value of AC1 (90 % at gem
   level 1). Mana is spent at the start. No cooldown (the game has none). The dash starts at once (no wind-up) and the
   player cannot act again until it ends; the table's `AttackTime` of 500 ms is only logged. A use that would move less than 40 px is refused
   with no mana spent.
4. **Hits on the way.** Every monster whose hit-box the player's body touches during the dash is **pushed aside** (moved by up to
   about 60 px perpendicular to the dash, never through a wall) and takes **one hit per monster per dash** while the dash lasts
   (**unverified**, reference F4: the real skill repeats in a small area). Damage of a hit = the gem's off-hand added physical
   damage (AC1, as Shield Crush: main-hand weapon not used) + the shield bonus per 15 shield armour (AC1) , through the normal
   B02 hit path, with Shield Charge's own scaling: the hit's damage is multiplied by 1 + (`shield_charge_damage_+%_maximum` 100 %
   × distance travelled / maximum distance) / 100 (so 1.0 at the start and 2.0 at 60 units; **unverified** reading, reference F3).
   A hit can stun: the stun threshold shrinks with distance as in F3 (written in the notes, as a plain percentage reduction
   0 → 75 %); use the B02 stun formula with that threshold.
5. **The slam at the end.** When the dash ends (by distance or by a monster in the way that is too big to push: a unique/boss or a
   monster that is not pushed), a single area hit of radius 70 px (**unverified**) hits every monster in it once, with the full distance
   bonus of Scope 4. No new picture is required: reuse a plain ring/dust effect or none (F17 will add art).
6. **Tooltip.** Cost (`6 Mana`), Requirement, "Attack Time 0.50 sec", "Movement Speed +90%" (level 1), "Added Physical Damage 9-13
   (shield)" and the shield line "+3-5 per 15 Armour on the shield" (use the Shield Crush phrasing), "Critical Strike Chance 5.00%",
   the game's description from T:activeskills r16 (shorten if too long; say so). Reuse the existing tooltip lines; do not rebuild it.
7. **Obtaining it.** The reward window gives a working gem (level 1, socketable, can go on the skill bar, the existing level
   requirement 4 refusal applies: gem level 1 needs player level 4). It is offered only after the first set of Breaking Some Eggs
   rewards is taken (existing `a1q4b` data: do not change it; if the reward window does not yet offer it, fix that and say so).
8. The skill never moves the player during a cast of another skill, a stun, or a totem cast; and a dash can be started from a
   standing position or while walking.

# Out of scope
- Leap Slam and any jump over obstacles (F11); the shield "pushing away" pass-through of the real game's 100 % knock-back variants
  (`shield_charge_knockback_distance_+%_maximum`, only in the logs if easy); rampage / "Chain Hook" attack speed bonuses.
- Supports that change movement skills (Faster Attacks etc.), "Whirling Blades", flasks while dashing.
- Effect art (F17), sounds (S03), shield wear animations or a special dash sprite: the normal run pose is used.
- Level 7 and over of the gem; monsters that use Shield Charge (Shield Crab); any cooldown.

# Acceptance criteria
- **AC1** `shield_charge_numbers` logs for gem levels 1 to 6, one line each: player level requirement, mana cost, added physical
  damage min–max (off hand local), shield bonus min–max per 15 armour, movement speed bonus %, "equal = true". Expected
  (T:grantedeffectsperlevel r2562–r2567 `ShieldCharge`; T:grantedeffectstatsetsperlevel r2540–r2545): 4/6/9–13/3–5/90; 6/6/11–16/3–5/91;
  9/6/13–20/4–6/92; 12/6/17–25/4–7/93; 16/7/22–33/5–7/94; 20/7/28–42/5–7/95. It also logs attack time 500 ms, cooldown 0, the max
  distance 60 units = 520 px and the experience type `GemProgression4`.
- **AC2** `notes.txt` logs the damage of one hit on a fixed target at gem level 1 with the Splintered Tower Shield (9–12 armour, so 0 bonus)
  at distance 0, 260 px and 520 px: `damage range × (1 + 1.0 × d/520)` (9–13, ≈13.5–19.5, 18–26); and the stun threshold reduction at
  the same three distances (0 %, 37.5 %, 75 %). Values within rounding of the formula.
- **AC3** `notes.txt` logs a dash with the cursor 400 px away on open ground: "used = true", mana spent 6, final position within 6 px of
  the cursor, duration (updates/60) equal to distance ÷ (normal speed × 1.9) ±0.05 s, the player's pose "run" during it, input
  ignored (a click during the dash does nothing: "input ignored = true"). Cursor 900 px away: final distance 520 px ±10 px.
  Cursor at 20 px: refused, mana unchanged. Cursor beyond a rock face: the player stops at the rock (not inside it), "stopped by terrain".
- **AC4** `notes.txt` logs a dash through a line of three Drowned: each takes exactly one hit ("hits per monster = 1" for all three),
  each is displaced 20 to 70 px from its place and none ends inside rock; a fourth Drowned off the line (150 px away) is not hit.
  The end slam hits a Drowned standing at the end point once (total two hits for that one monster is allowed: "pushed hit + slam" is
  logged) and a Drowned 200 px from the end point is not hit by the slam.
- **AC5** `notes.txt` logs refusals: no shield worn ("needs a shield", mana unchanged); player level 3 with the level 1 gem ("level too
  low"); not enough mana (5 of 6): refused, no movement.
- **AC6** `shield_charge_tooltip.png` shows the lines of Scope 6 for level 1 with the numbers of AC1. `notes.txt` logs the lines.
- **AC7** `shield_charge_use_ready.png`, `shield_charge_use_mid.png`, `shield_charge_use_end.png`: the player with a shield before
  the dash with the cursor 450 px away; the player in the run pose partway, with three Drowned in a line ahead (one already pushed);
  the player at the end point facing the same way, the Drowned moved aside with a visible life bar on those hit. The three pictures must
  show the player moving ~450 px between the first and last, and the third screenshot shows no one inside rocks.
- **AC8** Obtaining: `notes.txt` logs that the reward window offers Shield Charge after the Breaking Some Eggs first choice, "taken =
  true" adds a gem item "Shield Charge" to the inventory and it can be socketed in the Marauder's shield-wearing set-up.
- **AC9** Speed: during `shield_charge_use` the average frame time over 300 updates stays under 16.7 ms and no frame takes more than 50
  ms while the dash is used 5 times with 8 Drowned around.
- **AC10** Earlier scenarios (at least `shield_crush_numbers`, `shield_crush_use`, `decoy_totem_numbers`, `decoy_totem_use`,
  `steelskin_use`, `cooldown_unit` and the click-to-attack ones) still run and end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `shield_charge_numbers`: no world picture for the logs. Build the gem at levels 1 to 6 and log AC1; the AC2 damage/stun values on a
  fixed target; the AC5 refusals on a `Player` directly; AC8 through the reward window code. Then open the inventory with the gem hovered
  and shoot `shield_charge_tooltip`.
- `shield_charge_use`: in The Twilight Strand, the Marauder at level 4 or more with a Splintered Tower Shield, Shield Charge and Heavy
  Strike on the skill bar. Run the AC3 distance cases on open ground and next to a rock; set up three Drowned in a line 150–400 px away and
  a fourth off to the side; shoot `shield_charge_use_ready`, `shield_charge_use_mid` (about half the dash), `shield_charge_use_end`; log
  AC3 and AC4; do the speed run of AC9 with 8 Drowned.

# Allowed differences
- The dash path length scale (60 units × 8.7 px), the push distance, the slam radius and the per-dash single hit rule are
  **unverified** readings: the notes must state the values used. The game files hold the per-level numbers, the 75 % / 100 %
  scaling constants and the 500 ms attack time, not the dash geometry.
- The run pose, no special dash effect, no knock-back animation on monsters, no sound.
- The wording of refusal messages and the tooltip description length.
