---
id: 059-vitality-aura
title: Vitality is an aura that reserves mana and regenerates life while it is on
todo_item: F12 Auras with mana reservation, and Vitality
reference: 059-vitality-aura.md
scenarios: vitality_numbers, vitality_use
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
F12 asks for auras: a skill that is switched on and off, that **reserves** part of the mana while it is on (the reserved part of the
mana globe is greyed out and cannot be spent) and that gives a bonus while on. Vitality (Strength, reward of "The Caged Brute", `a1q2`,
in the Marauder's list) is the first aura: it reserves a flat amount of mana and regenerates life. The quest itself is out of the
current scope, so the gem is reached in a scenario through the reward window code, as for Leap Slam (spec 058).

# Scope
1. **Reservation system.** `Player` gets a reserved-mana amount (sum of the flat reservations of the switched-on auras) and a
   `getUnreservedMaximumMana()` = maximum mana − reserved (never below 0). The mana the player can hold and spend is limited to the
   unreserved maximum: when an aura goes on and mana is above the unreserved maximum, mana is cut to it; mana regeneration stops at it.
   A switched-on aura reserves for as long as it is on, across zone changes, and the amount does not change when the maximum mana
   changes (flat reservation). Built so that another aura can be added later by adding a gem type only (no second aura is written here).
2. **Switching on and off.** Using the Vitality skill-bar slot when it is off switches it on; using it again switches it off (the
   reservation is released at once). Switching on needs unreserved mana ≥ the reservation (otherwise a refusal "not enough mana";
   the aura stays off) and the gem-level / player-level rule every gem has. No mana is spent: the reservation is the cost. A cooldown of
   **1200 ms** (T:grantedeffectsperlevel `Cooldown`) applies after each switch, using the cooldown class of spec 004 (the slot shows the
   cooldown as other cooldown skills do; a use during it is refused and changes nothing). Cast time 0 (instant); the player is not
   interrupted or slowed.
3. **The bonus.** While on, the player regenerates **life per second = `base_life_regeneration_rate_per_minute` ÷ 60** from the gem
   level's row (AC1), added to the flat `Stat.LIFE_REGENERATION`, so it stacks with the existing regeneration and flasks. The second
   stat (`active_skill_base_radius_+`) is only logged: allies do not exist. No supports are made for it.
4. **The gem.** `GemType.VITALITY("Vitality", RED, "vitality", ...)` next to the other red gems. Tags (T:activeskills r241): Spell,
   Area, Buff, HasReservation, Aura, Instant, Cooldown, Totemable, AreaSpell (Totemable is only listed). Icon
   `Art/2DArt/SkillIcons/auraregen.dds` cut like the other skill icons (say how; a placeholder is allowed if it can't be cut, say so).
   `ItemBase.VITALITY_GEM` like the other gem bases (T:baseitemtypes r1769 `Gems/SkillGemVitality`, already named in
   `resources/quest_rewards.txt`). Level data for gem levels 1 to 6 in `resources/gem_levels.txt`, extended with the reservation and
   regeneration columns the way Steelskin / Leap Slam's columns were added (AC1).
5. **Picture.** The mana globe: the reserved part is a **grey, darker band at the top of the globe** (the globe fills from the bottom;
   the reserved part is the share `reserved / maximum` of the height, drawn grey and not changing with current mana). While on, the
   skill-bar slot shows a lit frame or a small "on" marker (say which); when off it looks like any other ready skill. A buff icon
   "Vitality" (B09's `Buff`) shows at the top left while on and goes away when off.
6. **Cutting it short.** The aura switches **off** when its gem is taken out of its socket or off the skill bar, or when the player
   dies. It stays on across zone changes and when the inventory is opened.
7. **Tooltip.** On the gem: "Mana Reserved: 28" (level 1), "Cooldown Time 1.20 sec", "Requirement: Level 10", "Regenerate 10.0 Life
   per second" (from the level row, one decimal) and the description from T:activeskills r241 (shorten if too long; say so). Reuse
   the existing tooltip lines; do not rebuild the tooltip.
8. **Obtaining it.** The reward window offers Vitality in `a1q2`'s Tarkleigh choice as `resources/quest_rewards.txt` already lists (do
   not change it); taking it adds a level-1 gem item "Vitality" that can be socketed and put on the skill bar. The scenario sets the
   quest state that makes the window appear and takes it.

# Out of scope
- Allies, party, minions and the aura's area; other auras (later items), aura supports, the reservation-efficiency stats, Enlighten,
  life and percent reservation (the rows' other reservation columns are 0 and stay unused).
- The quest "The Caged Brute" and Brutus (paused scope); gem levels above 6; quality bonuses; the aura's effect picture in the world
  (F17); sounds (S03); saving the aura state (S01).

# Acceptance criteria
- **AC1** `vitality_numbers` logs for gem levels 1 to 6, one line each: player level requirement, mana reserved, regeneration per
  minute and per second, radius bonus, cooldown, "equal = true". Expected (T:grantedeffectsperlevel r17223–r17228 `GrantedEffect`
  Vitality; T:grantedeffectstatsetsperlevel r17066–r17071 `StatSet` Vitality): 10 / 28 / 600 (10.0) / +0; 13 / 40 / 725 (12.1) / +1;
  17 / 51 / 977 (16.3) / +2; 21 / 63 / 1184 (19.7) / +3; 25 / 74 / 1370 (22.8) / +4; 29 / 85 / 1760 (29.3) / +5; cooldown 1200 ms on
  all. It also logs the experience type read from the `Gems/SkillGemVitality` row of T:skillgems.
- **AC2** `notes.txt` logs a Marauder at player level 10, gem level 1, maximum mana M, mana full: "unreserved max = M" before; after
  switching on "used = true", "reserved 28", "unreserved max = M − 28", mana not above it, mana spent 0 (apart from regeneration);
  after switching off "reserved 0", "unreserved max = M". `getMaximumMana` itself does not change.
- **AC3** On a player with 20 life lost, over 300 updates (5 s) with the aura **on** the life gained is within 5 % of (the other
  regeneration + 10.0) × 5 s, and with it **off** within 5 % of the other regeneration × 5 s; the logged difference is 10.0 per second
  ±0.5.
- **AC4** Switching rules logged: unreserved mana 27 with a 28 reservation is refused ("not enough mana", reserved 0); a second use
  within 1200 ms is refused and changes nothing ("on cooldown"), after 1.3 s it switches the aura off; player level 9 with the level 1
  gem is refused ("level too low"). With the aura on, mana above the unreserved maximum was cut to it ("mana cut = true"), and a
  skill costing more than the unreserved mana is refused with mana as it was.
- **AC5** Taking the gem out of its socket, taking the skill off the bar, and the player dying each log "aura off = true, reserved 0";
  a zone change (Twilight Strand to Lioneye's Watch) logs "on = true, reserved 28".
- **AC6** `vitality_tooltip.png` shows the tooltip lines of Scope 7 for level 1 with AC1's numbers; `notes.txt` logs the lines.
- **AC7** `vitality_use_off.png` and `vitality_use_on.png`, same view, the Marauder in the Strand at level 10 with full mana, Vitality and
  Heavy Strike on the bar: off, the mana globe is plain blue; on, the top 28 / M of the globe height (±2 px, the logged pixel height) is
  grey with the blue under it, the slot shows the on marker and a "Vitality" buff icon is at the top left. `vitality_use_spent.png`:
  after the mana is spent to 0 by attacks the blue is empty and the grey band is unchanged.
- **AC8** `notes.txt` logs that the reward window offers Vitality in the `a1q2` Tarkleigh choice; taking it adds a gem "Vitality" that
  can be socketed and put on the skill bar, "taken = true".
- **AC9** Speed: during `vitality_use` the average frame time over 300 updates with the aura on stays under 16.7 ms and no frame takes
  more than 50 ms while it is switched on and off 5 times.
- **AC10** Earlier scenarios (at least `leap_slam_*`, `shield_charge_*`, `steelskin_use`, `decoy_totem_use`, `cooldown_unit`, the flask,
  buff icon and HUD globe ones) still run and end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `vitality_numbers`: no world picture for the logs. Build the gem at levels 1 to 6 and log AC1; run the AC2, AC4 and AC5 rules on a
  `Player` directly; take the reward window of AC8; then open the inventory with the gem hovered and shoot `vitality_tooltip`.
- `vitality_use`: in The Twilight Strand, the Marauder at level 10 with Vitality and Heavy Strike on the bar; shoot `vitality_use_off`,
  switch on through the skill-bar key, shoot `vitality_use_on`, spend the mana with attacks and shoot `vitality_use_spent`; run the AC3
  measure and the AC9 speed run.

# Allowed differences
- The grey of the reserved band, the on marker's look and the order of tooltip lines: close to the game's, not pixel exact.
- No aura picture in the world, no sound, no ally effect.
- The 1200 ms cooldown is read from the table; the table wins if the real game differs.
