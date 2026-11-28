---
id: 060-warcries
title: Enduring Cry and Intimidating Cry are warcries that taunt nearby monsters and give a short buff
todo_item: F13 Warcries: Enduring Cry and Intimidating Cry
reference: 060-warcries.md
scenarios: warcry_numbers, warcry_use
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
F13 asks for the two warcries of "The Caged Brute" (`a1q2`, Marauder list). A warcry is an instant-ish cast (800 ms) with a cooldown that
**taunts every monster in a radius around the player** and gives the player a short buff worth more the more **monster power** was
nearby. Enduring Cry grants endurance charges and life regeneration; Intimidating Cry grants movement speed and empowers the next two
melee attacks. The quest is out of the current scope, so the gems are reached in a scenario through the reward window code, as for
Vitality (spec 059) and Leap Slam (spec 058).

# Scope
1. **Warcry skill type.** Both gems are cast like other cooldown skills (skill-bar slot, cooldown class of spec 004, mana cost paid at the
   start of the cast, refusal when on cooldown / not enough mana / player level below the gem's requirement, as for Steelskin and Decoy
   Totem). The cast lasts **800 ms** (T:grantedeffects `CastTime`); the player stops during it as he does for other casts; the
   buff and the taunt apply at the **end of the cast** (state which instant is used; **unverified** in the real game). Built so another
   warcry can be added later by adding a gem type only.
2. **Monster power.** A monster's power is **1 normal, 2 magic, 10 rare, 20 unique** (W:Warcry; **unverified**: the monster power table
   was not found in the dumped data; keep the four numbers in one data place so they can be changed). The power counted is the sum over
   living monsters of the area of effect that are not already dead (no corpses: `warcry_gain_mp_from_corpses` is not used).
3. **Area and taunt.** Radius **40 units** around the player (**unverified**; 40 × the project's 8.7 px per unit = 348 px, logged). Every
   living monster inside is taunted for **3 seconds** (**unverified** duration): it attacks the player and ignores a Decoy Totem for that
   time (a totem taunt set later does not override a warcry taunt that is still running; the monster that is taunted by a totem when a
   warcry hits it is re-taunted to the player). Monster code today only knows a `Totem` as taunter (`Monster.taunt(Totem)`): generalise
   it to any `Damageable`, without changing the totem behaviour of spec 055.
4. **Enduring Cry buff** (T:grantedeffectstatsets `EnduringCry` r268 `ConstantStatsValues` [5, 120]; T:grantedeffectstatsetsperlevel):
   - **Endurance charges** = `floor(power / 5)` (stat `endurance_charge_granted_per_X_monster_power_during_endurance_warcry` = 5), added
     to the player's endurance charges, which stop at **3** (**unverified** maximum; `max endurance charges` is not in the data read) and
     last **10 s** each time one is gained (**unverified**; the timer refreshes). Each charge gives **4 % less physical damage taken**
     (**unverified**; elemental resistances do not exist yet and are left out). A new `Player` counter with its own timer and a buff icon
     "Endurance Charges" with the count (B09's `Buff`) is built here (no endurance charge exists in the code yet); other sources of
     charges are not part of this item.
   - **Life regeneration**: stat `enduring_cry_life_regeneration_rate_per_minute_%_per_5_power_up_to_cap` = 120 → **+2 % of maximum life
     per second for every 5 power**, up to a cap of **20 power** (so +8 %/s; **unverified**: the cap value is not in the data read), for
     the buff duration. The buff duration is `base_skill_effect_duration` from the level row: 2500 ms at gem levels 1 and 2, 2600 at 3 and 4,
     2700 at 5 and 6. A buff icon "Enduring Cry" (B09's `Buff`) with the time left shows at the top left for that time.
   - The extra stat `warcry_speed_+%` (0, 2, 4, 6, 8, 10 for levels 1–6) shortens the 800 ms cast: cast time = 800 ms ÷ (1 + speed/100).
5. **Intimidating Cry buff** (T:grantedeffectstatsets `IntimidatingCry` r9676 `ConstantStatsValues` [3, 2]):
   - **Movement speed**: `intimidating_cry_movement_speed_+%_per_5_power_up_to_cap` = 3 → **+3 % movement speed per 5 power**, up to a cap
     of **25 power** (+15 %; cap **unverified**), for the buff duration (same duration table). A buff icon "Intimidating Cry" shows.
   - **Empowered attacks**: `skill_empowers_next_x_melee_attacks` = 2 → the player's **next 2 melee attacks** (any melee skill, a hit that
     lands or misses counts) deal **double damage** (display stat `intimidating_cry_empowerd_attacks_deal_double_damage_display`; double =
     ×2 on the hit's damage before armour). The empower is used up by the 2nd attack or **lost after 10 s** (**unverified** duration). The
     count of attacks left shows on the buff icon.
   - Taunted monsters are also **intimidated** (`enemies_taunted_by_your_warcies_are_intimidated`): they take **10 % more physical damage**
     while taunted (**unverified** percentage; the wiki's intimidate value is the one to use, noted in the reference).
6. **The gems.** `GemType.ENDURING_CRY("Enduring Cry", RED, "enduring_cry", ...)` and `GemType.INTIMIDATING_CRY("Intimidating Cry", RED,
   "intimidating_cry", ...)` next to the other red gems. Tags: Enduring Cry (T:activeskills r20) Buff, Area, Duration, Warcry, Cooldown;
   Intimidating Cry (r1278) Area, Buff, Duration, Warcry, Cooldown, Physical. Icons `Art/2DArt/SkillIcons/WarCryEnduring.dds` and
   `WarCryIntimidating.dds` cut like the other skill icons (say how; a placeholder is allowed if it can't be cut, say so).
   `ItemBase.ENDURING_CRY_GEM` and `ItemBase.INTIMIDATING_CRY_GEM` like the other gem bases (T:baseitemtypes r1661 and r2137, already named
   in `resources/quest_rewards.txt`). Level data for gem levels 1 to 6 in `resources/gem_levels.txt`, with the columns of AC1 added the way
   the earlier skills' columns were.
7. **Picture.** At the end of the cast a **ring** (a flat circle or ellipse in the camera's projection, 348 px radius, the colour of the
   skill: warm for Enduring, red for Intimidating) is drawn on the ground for about 400 ms, as the skill effect of Leap Slam / Ground Slam
   are plain shapes today (F17 will change the art). The taunted monsters show a small marker over their head for the taunt time
   (a plain "!" or a small red arrow; say which). No sound.
8. **Tooltip.** On the gem: "Mana Cost: 13", "Cooldown Time 8.00 sec", "Cast Time 0.80 sec", "Requirement: Level 10" and the description from
   T:activeskills (shorten if too long; say so), plus a "Duration 2.50 sec" line. Reuse the existing tooltip lines; do not rebuild the
   tooltip.
9. **Obtaining them.** The reward window offers both in `a1q2`'s Tarkleigh choice as `resources/quest_rewards.txt` already lists (rows
   r160, r161; do not change that file); taking one adds a level-1 gem item that can be socketed and put on the skill bar. The scenario
   sets the quest state that makes the window appear and takes each.

# Out of scope
- Allies, party and minions (the "nearby allies" part of both buffs); other warcries and the warcry supports; the 4-second cooldown
  stat `warcry_skills_cooldown_is_4_seconds` (input of other sources only); area-of-effect scaling stats; exerted attacks of other warcries.
- Elemental resistances of endurance charges; frenzy / power charges; other ways to get endurance charges; charges lost when the zone
  changes (they stay with their timer; do not save them).
- The quest "The Caged Brute" and Brutus (paused scope); gem levels above 6; quality bonuses; the effect art (F17); sounds (S03);
  saving the buffs (S01).

# Acceptance criteria
- **AC1** `warcry_numbers` logs, for each of the two gems and gem levels 1 to 6, one line: player level requirement, mana cost, cooldown,
  cast time, `warcry_speed_+%`, buff duration, "equal = true". Expected (T:grantedeffectsperlevel `GrantedEffect` EnduringCry /
  IntimidatingCry; T:grantedeffectstatsetsperlevel `StatSet` EnduringCry r2854–2859 / IntimidatingCry r53357–53362): requirement
  10 / 13 / 17 / 21 / 25 / 29; mana 13 / 13 / 14 / 14 / 15 / 15; cooldown 8000 ms on all; speed 0 / 2 / 4 / 6 / 8 / 10; duration
  2500 / 2500 / 2600 / 2600 / 2700 / 2700 ms; cast 800 ms at level 1 (and 800 ÷ 1.10 = 727 ms at level 6). It also logs the experience
  type read from the `Gems/SkillGemEnduringCry` row (T:skillgems r17) and `…IntimidatingCry` (r487).
- **AC2** Power and area, logged on a `Player` directly with five normal monsters (power 5), one magic, one rare and one unique: the
  counted power is 5, 7, 17 and 37 as each is added; the radius in px (348) is logged; a monster 1 px inside the radius counts and one
  1 px outside does not; a dead monster does not count.
- **AC3** Taunt, logged with three Drowned inside and one outside the radius: after the cast the three have the player as their target for
  3 s (the logged target, "taunted = true" for three, "false" for the fourth); a Decoy Totem placed before the cast no longer holds them
  ("taunter = player"); after 3.1 s the taunt ends and the monsters choose a target by the old rule.
- **AC4** Enduring Cry: with power 5 the player gets 1 endurance charge, with power 17 two charges, with power 37 three charges and not
  more at power 100; the logged life regeneration during the buff is +2 % of maximum life per second at power 5, +6 % at 17 (capped at
  20 power → +8 % at 37 and above) over 2.5 s ± 0.1 s, and 0 after it; a 10 damage physical hit on a player with 3 charges and no armour
  does 10 × (1 − 3 × 4 %) = 8.8 (3 charges, **unverified** 4 %), with 0 charges 10; the charges are gone after 10 s and the timer is
  renewed by a new charge.
- **AC5** Intimidating Cry: with power 5 the player's movement speed is +3 % during the buff, +9 % at 17, capped at +15 % at 25 and above;
  the speed is back to the old value after the buff (logged before / during / after). The next two melee attacks (Heavy Strike) deal
  twice the damage of an attack made without the buff (logged damage values with the same roll or the logged average over 200 hits within
  5 % of ×2); the third does not; with no attack the empower is lost 10.0 s ± 0.1 s after the cast. A taunted monster takes 10 % more
  physical damage than an untaunted one for the same hit (logged), and not after the taunt ends.
- **AC6** Switching and refusal rules logged, for one gem: a second use within 8000 ms is refused ("on cooldown") and changes nothing; mana
  below the cost is refused with mana as it was; player level 9 with the level 1 gem is refused ("level too low"); a use costs the
  logged mana (13) once, at the start of the cast; interrupting the cast (the player dies) applies no buff and no taunt.
- **AC7** `warcry_tooltip.png` (Enduring Cry, hovered in the inventory) shows the tooltip lines of Scope 8 with AC1's numbers;
  `notes.txt` logs the lines for both gems.
- **AC8** `warcry_use_before.png`, `warcry_use_ring.png`, `warcry_use_buff.png`: the Marauder in The Twilight Strand at level 10 with
  Enduring Cry and Heavy Strike on the bar and five Drowned and one magic Drowned within 300 px chasing him: before — monsters not
  marked; ring — the ring on the ground and the monsters marked as taunted; buff — the "Enduring Cry" buff icon with "2" or "3" under it
  (seconds) and an "Endurance Charges" icon with the count 1 or 2 (the logged count), both at the top left without covering each other.
  A second capture pair (`warcry_use_intimidating_ring.png`, `warcry_use_intimidating_buff.png`) shows the same for Intimidating Cry (red
  ring, "Intimidating Cry" icon with the attacks left, "2").
- **AC9** `notes.txt` logs that the reward window offers Enduring Cry and Intimidating Cry in the `a1q2` Tarkleigh choice; taking each
  adds a gem item that can be socketed and put on the skill bar, "taken = true".
- **AC10** Speed: during `warcry_use` the average frame time over 300 updates stays under 16.7 ms and no frame takes more than 50 ms
  with 12 monsters taunted and both buffs running.
- **AC11** Earlier scenarios (at least `vitality_*`, `leap_slam_*`, `decoy_totem_use`, `steelskin_use`, `cooldown_unit`, the flask and
  buff-icon ones) still run and end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `warcry_numbers`: no world picture for the logs. Build both gems at levels 1 to 6 and log AC1; run the AC2, AC3, AC4, AC5 and AC6 rules
  on a `Player` and a few `Monster`s directly; take the reward window of AC9; then open the inventory with Enduring Cry hovered and shoot
  `warcry_tooltip`.
- `warcry_use`: in The Twilight Strand, the Marauder at level 10 with Enduring Cry and Heavy Strike on the bar, six Drowned around him;
  shoot `warcry_use_before`, cast (skill-bar key), shoot `warcry_use_ring` when the cast ends and `warcry_use_buff` one second later;
  repeat with Intimidating Cry for the two last pictures and the empower check; run the AC10 speed run (cast, wait for the cooldown, cast
  again, 300 updates).

# Allowed differences
- The ring, the marker over taunted monsters, the buff-icon art and the order of tooltip lines: close to the game's, not pixel exact.
- No warcry picture from the game, no sound, no ally effect.
- The unverified values (radius, taunt time, power numbers, caps, charge maximum and duration, the 4 % and 10 %) may change if a real
  gameplay picture or the wiki gives another number; the table values (cost, cooldown, cast time, per-level stats) must match.
