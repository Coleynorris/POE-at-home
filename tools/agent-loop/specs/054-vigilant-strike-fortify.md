---
id: 054-vigilant-strike-fortify
title: Vigilant Strike hits hard, has a cooldown and gives Fortify, a buff that lowers the damage you take
todo_item: F07 Vigilant Strike and Crushing Fist
reference: 054-vigilant-strike-fortify.md
scenarios: vigilant_strike_numbers, vigilant_strike_use
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
F07 is two gems. This spec is its **first slice: Vigilant Strike** and the **Fortify** buff it grants. **Crushing Fist
is left out on purpose**: it is a retaliation skill that can only be used after a hit was blocked, and the game has no
blocking yet (no block chance on the player, no "blocked" event). It needs its own item (block, then Crushing Fist),
so the TODO line F07 stays unchecked after this spec and keeps Crushing Fist as what is left.

Vigilant Strike (`GemType.VIGILANT_STRIKE`, the Marauder's reward gem from "Breaking Some Eggs", already in
`resources/quest_rewards.txt`) is a melee strike that deals much more than a normal hit, has a 4 s cooldown (the
cooldown feature of F06 / spec 053: `Cooldown`, sweep on the skill bar, "Skill is on cooldown"), is a bit slower (−15 %
attack speed) and, when it hits an enemy, gives the player **Fortify** for 8 s: while Fortify is up, hits taken do 20 %
less damage.

# Scope
1. **The gem.** Add `VIGILANT_STRIKE("Vigilant Strike", RED, ...)` next to Ground Slam / Molten Strike in `GemType`,
   tags Attack, Melee, Buff, Cooldown, Strength (red). Level data in `resources/gem_levels.txt` (same fields as the
   other gems): mana cost, player level requirement, damage effectiveness, attack speed change and the cooldown row
   (4000 ms, stored uses 1, cooldown group 36) for gem levels 1 to 4 (values in AC1). Weapon rule: "Requires a Melee
   Weapon" in the game's description. Treat the Marauder's bare hands like Heavy Strike does (they are allowed) and
   refuse a bow or a wand with the existing "weapon not allowed" refusal line used for Ground Slam; say which
   weapon classes you allow in the notes.
2. **The strike.** It uses the same attack path as Heavy Strike (`ActiveSkill`, branch `SkillTag.ATTACK`): damage =
   the weapon's (or bare hands') damage × the level's effectiveness (190.2 % at level 1) × the usual physical / melee
   modifiers; attack rate = normal attacks per second × (1 − 15 %). One target (single-target melee, like Heavy
   Strike). Nothing else about the strike differs from Heavy Strike.
3. **The cooldown.** Use spec 053's mechanism, not a new one: the player's per-skill `Cooldown`, 4.0 s starting at the
   use (the cooldown is not paused by the Fortify buff: `CooldownNotRecoverDuringActive` is false in the row). A use while on cooldown does nothing (no mana, no swing) and shows
   "Skill is on cooldown". Heavy Strike, Ground Slam, Molten Strike, Shield Crush and Steelskin keep their own values.
4. **Fortify.** A new timed player buff (`Buff` class, icon at the top left with the seconds under it): `Fortify`,
   8.0 s, granted when a Vigilant Strike **hits** a monster (a miss gives nothing; hitting several monsters gives it
   once). Using the skill again while the buff is up (after the cooldown) renews the 8 s, it does not stack. While it
   is up each hit the player takes is multiplied by 0.80 (20 % less damage; "final", i.e. after armour and resistances,
   before the Steelskin guard takes its share). The buff's name in the icon tooltip is "Fortify" and its description
   "You take less damage when hit" (T:buffdefinitions r407 `Description`). Show it in the buff icons with the game's
   icon (cut the `fortify` buff visual art with the scripts of GAME_DATA.md into `resources/poe/`; if it can't be found
   use the gem's own icon and say so).
5. **Obtaining it.** Check the reward window gives a working gem (right icon, gem level 1, socketable, can be put on
   the skill bar). Its player level requirement is 4: below it the existing "level requirement" refusal applies.
6. **Tooltip.** Cooldown Time `4.00 sec`, Cost `7 Mana`, "Attack Speed: 15% slower" style line and "Deals 190% of
   Base Damage" style line as the other attack gems show them, plus a "Grants Fortify for 8 seconds" line (wording
   **unverified**, reference F5). Reuse the existing tooltip lines; do not rebuild the tooltip.

# Out of scope
- **Crushing Fist** and everything about blocking (block chance, blocked-hit events, retaliation use window of 2000 ms).
- Bypassing the cooldown with an Endurance Charge (no charges exist).
- Items and passives that change Fortify (`fortify_duration_+%`, "Fortify on melee hit" chance) and Fortify
  given by other sources.
- The Multistrike / "Melee Single Target" support rules beyond what the existing support check already does with the tags.
- Effect art for the strike or the Fortify aura (F17); a plain tint is optional.
- Sounds (S03).

# Acceptance criteria
- **AC1** `vigilant_strike_numbers` logs for gem levels 1 to 4, one line each: mana cost, cooldown ms, player level
  requirement, damage effectiveness %, attack speed change %, "equal = true". Expected (T:grantedeffectsperlevel
  `VigilantStrike`, T:grantedeffectstatsetsperlevel `VigilantStrike`): 7 / 4000 / 4 / 190.2 / −15; 7 / 4000 / 6 / 204.3 / −15;
  7 / 4000 / 9 / 219.7 / −15; 7 / 4000 / 12 / 235.7 / −15. It also logs the Fortify duration 8000 ms and the damage multiplier 0.80.
- **AC2** `notes.txt` logs the damage of the strike for a level 1 gem with the Driftwood Club (6–8 damage at the
  weapon's normal rate): min and max damage of the strike (6 × 1.902 = 11.4 to 8 × 1.902 = 15.2, with the player's
  physical modifiers at their start values) next to Heavy Strike's range, and the attack rate: the club's normal 1.45 attacks
  per second × 0.85 = 1.23 ±0.02 (the club's real rate is in `notes.txt` of spec 008: use the value the game reports,
  and show that the strike's is 85 % of it).
- **AC3** `notes.txt` logs a use against a Drowned in reach: the hit lands (damage inside the AC2 range, life before
  and after), mana spent 7, "used = true", Fortify "active = true" with 8.0 s left. A use against nothing in reach (no
  monster hit) logs "fortify = false". A use that misses a monster (force the miss with the damage path's random
  source) logs "fortify = false". A hit on two monsters at once logs a single Fortify of 8.0 s.
- **AC4** `notes.txt` logs the cooldown with fake time (updates ticked by the scenario): use at update 0 ("used =
  true"), a second use at update 120 is refused ("used = false", mana unchanged, message "Skill is on cooldown"), ready
  at update 240 ±2 (4.0 s at 60 updates per second), "used at 241 = true". The cooldown is the same
  while Fortify is up and after it ended.
- **AC5** `notes.txt` logs Fortify's effect with a Drowned hit of 10 damage after armour: player life lost 10 without
  Fortify, 8 with it ("multiplier = 0.80"); then with Fortify and a Steelskin guard up together: the guard takes its 70 %
  of the reduced 8 (5.6) and the life lost is 2.4. Fortify ends exactly at 8.0 s (480 updates ±2): a hit at update 485
  loses 10 again. A second use at update 240 (second use at Fortify with 240 updates left) renews it to 8.0 s, "stacks = 1".
- **AC6** Fortify does not change the damage the player *deals* and does not change the stun roll's base (the stun
  chance is computed from the damage actually lost, as the damage path already does): log the chance for a 10 damage
  hit with and without Fortify.
- **AC7** Other skills unchanged: Heavy Strike, Ground Slam, Molten Strike, Shield Crush, Fireball and Steelskin logged with their
  previous mana costs and cooldowns, used twice in a row with the existing result.
- **AC8** `vigilant_strike_tooltip.png` (level 1) and `vigilant_strike_tooltip_l4.png` show the lines of Scope 6 with the right numbers (7 mana, level 4 requirement; 190% then 235% damage).
- **AC9** `vigilant_strike_use_ready.png`, `vigilant_strike_use_hit.png`, `vigilant_strike_use_cooldown.png`: the skill bar with Vigilant Strike next to
  Heavy Strike, ready (no sweep); right after the strike on a Drowned the Fortify icon at the top left with "8" (or "7" the way the buff icons round) under it and a
  sweep on the skill slot; 120 updates later the sweep about half covered with "2.0" ±0.2 and the Fortify icon showing "6" ±1. The notes log the sweep fraction (0.50 ± 0.04) and the Fortify time left.
- **AC10** `notes.txt` logs "level too low" (a player of level 3): the use is refused and no mana is spent; at level 4 it is used. A
  bow-class weapon: refused with the weapon line, no mana spent.
- **AC11** Speed: during `vigilant_strike_use` the average frame time over 300 updates stays under 16.7 ms and no frame takes more than 50 ms while the skill is
  used 4 times in a row (waiting out each cooldown) with 8 Drowned around.
- **AC12** Earlier scenarios (at least `steelskin_numbers`, `steelskin_use`, `cooldown_unit`, `cooldown_in_game` and the Ground Slam and Shield Crush ones) still run and end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `vigilant_strike_numbers`: no world screenshot needed for the logs. Build the gem at levels 1 to 4 and log AC1; AC2 on the
  `ActiveSkill` numbers; the Fortify and Steelskin arithmetic of AC5 and AC6 on a `Player` directly with fixed hits; the fake-time cooldown
  of AC4; the other skills of AC7; the level and weapon checks of AC10. Then open the inventory with the gem hovered and shoot
  `vigilant_strike_tooltip`, raise it to level 4 and shoot `vigilant_strike_tooltip_l4`.
- `vigilant_strike_use`: in The Twilight Strand, Marauder at level 4 or more with Vigilant Strike and Heavy Strike on the skill bar and a Drowned in
  reach of the player. Shoot `vigilant_strike_use_ready`; use the skill on the Drowned; right after the hit shoot
  `vigilant_strike_use_hit`; 120 updates later shoot `vigilant_strike_use_cooldown`. Log the numbers of AC3 and AC9 (no monster in reach, miss, two monsters). Then do the speed run of AC11.

# Allowed differences
- The sweep, the flash, the Fortify icon's look and the "Skill is on cooldown" wording are the project's (the game shows a buff icon with a timer).
- No aura or sound for Fortify; the strike's animation is Heavy Strike's (the game's skill also uses its `HeavyStrike` animation: `grantedeffects` `Animation`).
- The weapon classes allowed are the project's reading of "melee weapon" (**unverified**: the table has no weapon list for this gem; maces, swords, axes, staves and bare hands are the likely set).
- The strength of Fortify (20 % less damage) comes from the wiki, not the tables (**unverified**, reference F3).
