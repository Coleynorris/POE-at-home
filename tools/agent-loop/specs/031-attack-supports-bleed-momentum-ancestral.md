---
id: 031-attack-supports-bleed-momentum-ancestral
title: Chance to Bleed, Momentum and Ancestral Call supports, with bleeding on monsters
todo_item: F05 Three attack supports: Chance to Bleed, Momentum, Ancestral Call
reference: 031-attack-supports-bleed-momentum-ancestral.md
scenarios: attack_supports_numbers, bleed_use, momentum_use, ancestral_call_use, attack_supports_tooltip, attack_supports_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Three new support gems exist and work on the attack skills already in the game (Heavy Strike, Ground Slam, Molten
Strike, Shield Crush): **Chance to Bleed** makes hits cause bleeding on the monster (physical damage over time, more
while the monster moves), **Momentum** gives attack speed that builds up over repeated uses, and **Ancestral Call**
makes a melee strike also hit two other monsters at once. Each has the game's level 1 to 6 numbers, a tooltip, a
picture, its mana multiplier and its colour. Bleeding and Momentum show as effects (a bleed mark on the monster, a
buff icon on the player), as the TODO's "Needs: B09" asks.

# Scope
1. **The gems.** Add `GemType.CHANCE_TO_BLEED` ("Chance to Bleed Support", red, mana ×120 %, tags Attack),
   `GemType.MOMENTUM` ("Momentum Support", green, ×110 %, tags Attack) and `GemType.ANCESTRAL_CALL`
   ("Ancestral Call Support", red, ×130 %, tags Melee, Strike), with `ItemBase.*_GEM` entries as for
   `RUTHLESS_GEM`, gem and item pictures in `resources/poe/gems/` (the support icon art is
   `Art/2DArt/SkillIcons/GenericSupportEffectRed.dds` for the two red ones and `…Green.dds` for Momentum:
   T:grantedeffects r6972 / r8770 / r9351 `SupportIcon`; cut them as the other support pictures were made and say
   how in the summary). Colours from the effects' `Attribute`: Chance to Bleed STRENGTH, Ancestral Call STRENGTH,
   Momentum DEXTERITY. Which skills each supports (`AllowedActiveSkillTypes`): Chance to Bleed and Momentum
   support any attack; Ancestral Call supports melee single-target strikes only (`MeleeSingleTarget`:
   Heavy Strike, Molten Strike yes; Ground Slam and Shield Crush no, because they are area skills: **unverified**
   for those two, check T:activeskills `ActiveSkillTypes` and log what the build uses).
2. **Levels 1 to 6.** Add rows to `resources/gem_levels.txt` in the format of the existing `support` lines, source
   in the comment, plus `gem <TYPE> GemProgression1` lines (T:skillgems `ItemExperienceType`, check the value):
   - Chance to Bleed (T:grantedeffectsperlevel from r48564; T:grantedeffectstatsetsperlevel r48314–r48319,
     stat `support_chance_to_bleed_bleeding_damage_+%_final`): player level needed 1, 2, 4, 7, 11, 16; value
     10, 11, 12, 13, 14, 15. Its constant `bleed_on_hit_with_attacks_%` = 25 (T:grantedeffectstatsets r6976).
   - Momentum (T:grantedeffectsperlevel from r51170; T:grantedeffectstatsetsperlevel from r50779, stats
     `support_momentum_attack_speed_+%_per_stack`, `support_momentum_max_stacks`,
     `support_momentum_stack_while_channelling_base_ms`): player level 1, 2, 4, 7, 11, 16; attack speed per stack
     15, 15, 15, 15, 16, 16 (%); max stacks 3 at all of them. Constants (T:grantedeffectstatsets r8758):
     buff duration 1500 ms, movement speed 15 % per stack removed. The channelling value (700, 690, … 650) is
     read into the file but unused (no channelled skill in the game).
   - Ancestral Call (T:grantedeffectsperlevel from r53084; T:grantedeffectstatsetsperlevel from r52671): player
     level 4, 6, 9, 12, 16, 20; damage "more" −19, −18, −17, −16, −15, −14 (%)
     (`support_spirit_strike_damage_+%_final`); extra strikes 2 (`melee_attack_number_of_spirit_strikes`,
     T:grantedeffectstatsets r9335).
   Mana multipliers 120, 110, 130 at every level (`CostMultiplier`). The gem's level and experience work as built
   in F01; the three gems use the same socket-colour and linking rules as the other supports.
3. **Bleeding (Chance to Bleed).** A hit of a supported skill that does physical damage has a 25 % chance to make
   the monster bleed (roll once per hit; only hits that connect). A bleeding monster loses life over time:
   - damage per second = 70 % of the physical part of the hit (after the support's more bleeding damage, 10 % at
     level 1), for 5 s (**unverified**, reference F5); a new bleed replaces a weaker one and does not stack (the
     strongest stays);
   - the damage rate is tripled (+200 %) while the monster moves (T:buffdefinitions `bleeding_moving` exists;
     the factor is **unverified**, reference F5). A monster counts as moving when it changed position in the last
     update;
   - the bleed damage ignores armour and cannot miss or stun; it can kill; the damage number shown for it is
     physical coloured (reuse the floating damage text; at most once per second per monster, summed);
   - the monster shows a bleed effect: a dark red drop mark over the life bar and a few red drips on the sprite
     (simple: small red particles from `SkillEffects`; the look is judged only as "visible, red, only on
     bleeding monsters");
   - a monster that dies stops bleeding; leaving the zone and coming back keeps what D13's instance cache keeps (no
     new work).
4. **Momentum.** Each use of the supported skill gives one Momentum stack to the player, up to 3. Each stack lasts
   1.5 s from when it is gained; while stacks are held the player's attack speed is raised by the gem's % per stack
   (3 stacks at 15 % = 45 % faster, used by the supported skill only, as the real gem: **unverified** whether it is
   for all attacks, reference F6; use the supported skill only, and log it). When a stack ends the movement speed
   of the player is raised by 15 % per stack removed for the same 1.5 s (reference F6, **unverified** reading).
   The player buff icon (`Buff`, B09) "Momentum" with the stack count and the time left is shown while stacks are
   held. Using the skill again before the stacks end keeps the highest stacks and renews the time of the newest
   (each stack has its own end time).
5. **Ancestral Call.** When the supported strike is used and hits, two more monsters are struck at the same time
   with the same swing: the two nearest other monsters within 250 px of the player and at least 60 px from
   the player (**unverified** numbers, reference F7), each hit rolled separately for hit chance and damage, each
   with the support's "more" damage (−19 % at level 1). If fewer than two other monsters are in range, only those
   present are struck; the main target is struck normally (also with −19 %, the support applies to all the skill's
   hits). A brief spirit strike effect (a pale copy of the strike mark over each extra target) is enough.
   The extra strikes use no extra mana and no extra time.
6. **Tooltips.** Like Ruthless Support: "Level: N", "Cost: 120% of Supported Skill's Mana Cost" (or the wording the
   Ruthless tooltip already uses), then the effect lines: Chance to Bleed "N% more Bleeding Damage" and "25% chance
   to cause Bleeding on Hit"; Momentum "N% increased Attack Speed per Momentum stack" and "Up to 3 stacks"
   (wording **unverified**, the stat texts are not dumped); Ancestral Call "Supported Skills strike 2 additional
   enemies", "N% less Damage" (level 1: "19% less"). The supported skill's own tooltip shows the changed numbers
   the way Ruthless and Added Fire Damage already do (cost with the multiplier, e.g. Heavy Strike 7 × 1.2 = 8.4
   shown as 8 by the existing rule).
7. **Getting the gems.** The quest reward window (D04) is not built. For now the testing kit holds one of each (key
   gated, as for Molten Strike) and a test hook puts one into a socket. The new-game kit of C03 is unchanged. Say in
   the summary where the gems are made so D04 / Mercy Mission can offer them.
8. **Test hooks.** Gem values by level; the player's momentum stacks and times; a monster's bleed (damage per
   second now, seconds left, moving flag); the list of monsters struck by the last use (for Ancestral Call);
   forced hit / forced bleed roll (so a scenario can make the 25 % chance 0 % or 100 %, say how in the summary).

# Out of scope
- The quest reward window and Mercy Mission itself (D04, Q-items); Nessa giving the gems.
- Poison, ignite, chill and the player being bled (monsters that cause bleeding: the Act 1 later packs); bleeding
  on the player; Bleeding immunity; Corrupted Blood.
- Gem levels above 6, quality, Vaal versions, Awakened versions.
- Bleed from weapons' own mods (`local_chance_to_bleed_on_hit_%`) and from the passive tree; bleed duration mods.
- Real resistances; the Drowned has no bleed immunity (log what the build uses).
- The `Royale` copies of the effects (r6973, r9352): not used.
- Channelled skills (the Momentum channelling stat is read but unused).

# Acceptance criteria
- **AC1** `attack_supports_numbers` logs, for the three gems and levels 1 to 6, the build's values next to the
  table rows and "equal = true" for each: Chance to Bleed player level 1, 2, 4, 7, 11, 16, more bleeding damage
  10–15, cost ×120; Momentum player level 1, 2, 4, 7, 11, 16, attack speed per stack 15, 15, 15, 15, 16, 16, max
  stacks 3, cost ×110; Ancestral Call player level 4, 6, 9, 12, 16, 20, damage −19 … −14, 2 extra strikes, cost
  ×130. It also logs the mana cost of a level 1 Heavy Strike unsupported (7) and with each of the three linked
  (7 × 1.2 = 8.4, 7 × 1.1 = 7.7, 7 × 1.3 = 9.1; the shown whole numbers 8, 8, 9 by the existing rounding rule).
- **AC2** `bleed_use` (`bleed_a.png`, `bleed_b.png`, `bleed_c.png`): a level 1 Chance to Bleed linked to Heavy
  Strike, bleed roll forced to 100 %. (a) the monster just after the hit, (b) 1 s later standing still, (c) 1 s
  later with the bleed effect visible while the monster walks. Pictures show the bleed mark on the monster and the
  life bar lower in (b) and (c). `notes.txt` logs the physical part of the hit, the bleed damage per second
  = 0.70 × physical × 1.10 (within 1 %), the duration 5.0 s ± 0.1 s, the life lost in 1 s standing (≈ the per
  second value, ±1 life) and in 1 s moving (≈ 3× that, ±1 life), "armour ignored = true" (a monster with armour
  loses the same bleed damage) and "stuns = false".
- **AC3** `bleed_use` also logs over 400 forced-normal hits (natural 25 % chance, fixed random seed) the share that
  made the monster bleed: between 20 % and 30 %. With the gem unlinked the count is 0. A second bleed with a
  higher hit replaces the first (log both per-second values, the larger one remains); a weaker one does not.
- **AC4** `bleed_use` logs that a bleeding monster killed by the bleed counts as killed (experience once, flask
  charges as for any kill: log the player's experience before and after, the increase equals one kill), that a
  dead monster has no bleed, and "player bleeding = false".
- **AC5** `momentum_use` (`momentum_a.png`, `momentum_b.png`): level 1 Momentum linked to Heavy Strike. Four uses in
  a row, one per attack time. (a) after the third use, the buff icon "Momentum" with 3 shown at the top left (B09
  icon), (b) 2 s after the last use, the icon gone and the movement-speed buff icon shown during the 1.5 s after the
  stacks end. `notes.txt` logs after each use: stacks 1, 2, 3, 3; attack time of the next use in ms (weapon time 690
  / (1 + 0.15 × stacks) — log the exact formula used and the values: 1 stack ≈ 600, 2 ≈ 531, 3 ≈ 476, and the
  used rule if it differs); the stack count 1.6 s after the last use = 0; the player's movement speed before / right
  after the stacks end (+15 % per stack removed = +45 % after three) / 1.6 s later back to normal.
- **AC6** `momentum_use` also logs that an unsupported skill (Fireball, bound to another button) is not sped up and gives no
  stack, and that without the gem the attack time stays 690 ms.
- **AC7** `ancestral_call_use` (`ancestral_call_a.png`, `ancestral_call_b.png`, `ancestral_call_c.png`): level 1
  Ancestral Call linked to Heavy Strike; the main target 100 px from the player, two more Drowned 150 and 200
  px away at other angles, one Drowned 30 px away at the player's other side (too close: must not be an extra
  target) and one 600 px away (too far). (a) before the use, (b) the swing frame with the strike effect on
  the three monsters, (c) after, with the three monsters' life bars lower and the other two not. `notes.txt` logs
  the list of monsters struck by the use (main + exactly 2 extras, naming the too-near and too-far ones as not
  struck), the damage of each hit and the unsupported damage range of the same hit ("19 % less": range × 0.81,
  within 1 %), "extra mana = 0", "extra time = 0", and that with a single monster in range only that one is struck
  and no exception.
- **AC8** `ancestral_call_use` logs that Ground Slam with Ancestral Call linked is refused (a support that does not
  fit is not applied: the existing rule; log the link result), and that Molten Strike with Ancestral Call strikes
  two extra monsters and still throws four balls from the main target only (log the ball count).
- **AC9** `attack_supports_tooltip.png` (inventory open, a gem under the cursor; shoot one picture per gem
  `attack_supports_tooltip_bleed.png`, `…_momentum.png`, `…_ancestral.png`) shows the gem's name, colour frame,
  level, cost multiplier line and effect lines; the pictures are the three different support icons, not another
  gem's. A picture of the Heavy Strike tooltip with all three linked shows the cost (8 × … as computed) and the
  new lines.
- **AC10** Speed: `attack_supports_frame_time` uses Heavy Strike linked to all three supports on a pack of ten bleeding
  Drowned for 300 updates (skill used every attack time): the average frame time stays under 16.7 ms and no frame
  is over 50 ms; the slowest frame is logged.
- **AC11** Earlier scenarios (`molten_strike_use`, `shield_crush_use`, a Ruthless scenario, an Added Fire Damage
  scenario) still end with no exception; with none of the new gems linked, the logged damage and attack time of
  Heavy Strike equal the values logged before this item (the unchanged 690 ms and the same damage range).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `attack_supports_numbers`: new game with the testing kit. Build the gems and read the levels 1 to 6 by the test
  hook, log AC1, stop. No picture.
- `bleed_use`: wait for the zone; Heavy Strike with Chance to Bleed in the club; place a Drowned (stand still, no
  attack); force the bleed roll; use the skill; shoot (a), wait 1 s, shoot (b), then let the Drowned walk and
  shoot (c); log AC2; run the 400-hit test, the replace test, the kill test (AC3, AC4); stop.
- `momentum_use`: Heavy Strike with Momentum, a tough dummy monster (a Drowned with large life, no attack);
  four uses, a picture after the third, a picture 2 s after the last; log AC5 and AC6; stop.
- `ancestral_call_use`: the AC7 layout, shoot three pictures around one use; repeat the single-monster case; log
  AC7 and AC8; stop.
- `attack_supports_tooltip`: open the inventory panel, put the gems in it, point at each in turn and shoot; point
  at the supported Heavy Strike and shoot; log the tooltip lines; stop.
- `attack_supports_frame_time`: AC10, log average and slowest frame, stop.

# Allowed differences
- The look of the bleed mark, the drips, the Momentum icon and the spirit strike effect (reference F5 to F7: not
  in the tables), as long as they are visible, the right colour and only where the effect is.
- Bleed: base 70 % per second for 5 s and the ×3 while moving are the wiki's numbers, **unverified** against the
  installed data (reference F5): a value found in the tables (`gameconstants`, `stats`, `buffdefinitions`) wins
  and the summary says so; then AC2's numbers follow the found values.
- Momentum's stack time (1.5 s from the table), whether it speeds up all attacks or only the supported skill, and the
  movement-speed bonus after the stacks end (F6): any reading that matches the table values and is logged.
- Ancestral Call's extra-target range (250 px) and minimum distance (60 px), within 150 to 400 px and 40 to 100 px
  if logged (F7).
- The wording of tooltip lines.
