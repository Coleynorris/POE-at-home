---
id: 057-melee-splash-lifetap
title: Melee Splash and Lifetap supports
todo_item: F10 Melee Splash and Lifetap supports
reference: 057-melee-splash-lifetap.md
scenarios: splash_lifetap_numbers, melee_splash_use, lifetap_use, splash_lifetap_tooltip, splash_lifetap_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Two more support gems work on the skills already in the game. **Melee Splash** makes a melee strike also damage
the monsters around its target (the splash does 40 % less damage than the hit). **Lifetap** makes the supported
skill cost life instead of mana (three times the mana cost); spending enough life gives the player a "Lifetap"
buff for 4 s that makes the supported skills deal more damage. Each has the game's level 1 to 6 numbers, a
tooltip, a picture, its cost multiplier and its colour. Faster Attacks and Added Fire Damage already exist and are
not touched.

# Scope
1. **The gems.** Add `GemType.MELEE_SPLASH` ("Melee Splash Support", red, cost ×130 %, supports Strike skills,
   as Ancestral Call does: Heavy Strike, Molten Strike, Vigilant Strike; not Ground Slam or Shield Crush) and
   `GemType.LIFETAP` ("Lifetap Support", red, cost ×300 %, supports every skill that is not a blessing; no
   blessing exists, so every skill in the game), with `ItemBase.*_GEM` entries as for `RUTHLESS_GEM`, gem and item
   pictures in `resources/poe/gems/` (both use the red generic support icon
   `Art/2DArt/SkillIcons/GenericSupportEffectRed.dds`, T:grantedeffects r2614 and r12274 `SupportIcon`; the
   existing red support picture of Ancestral Call or Chance to Bleed is that same art: reuse it and say so in the
   summary). The gems' `ItemExperienceType` is read from T:skillgems r191 and r520 (as for the other supports; log
   what the build uses).
2. **Levels 1 to 6.** Add rows to `resources/gem_levels.txt` in the format of the existing `support` lines, source
   in the comment, plus `gem <TYPE> <ExperienceType>` lines as for the other supports:
   - Melee Splash (T:grantedeffectsperlevel from r24823; T:grantedeffectstatsetsperlevel from r24664, stat
     `melee_splash_area_of_effect_+%_final`): player level 8, 10, 13, 17, 21, 25; area of effect more 0, 3, 6, 9,
     12, 15 (%). Constant: the splash damage −40 % final (T:grantedeffectstatsets r2623
     `support_melee_splash_damage_+%_final_for_splash`).
   - Lifetap (T:grantedeffectsperlevel from r70523; T:grantedeffectstatsetsperlevel from r69785): player level 8,
     10, 13, 17, 21, 25; damage more while buffed 10, 10, 11, 11, 12, 12 (%)
     (`support_lifetap_damage_+%_final_while_buffed`); life spent threshold 23, 27, 31, 37, 44, 51
     (`support_lifetap_spent_life_threshold`). Constant: buff duration 4000 ms (T:grantedeffectstatsets r12223
     `support_base_lifetap_buff_duration`).
   Cost multipliers 130 and 300 at every level. Gem level and experience work as built in F01; both gems use the
   same socket-colour and linking rules as the other supports. Both need player level 8: the testing kit's
   existing level override for Added Fire Damage (`Item` "never set in play") lets a scenario socket them; say how.
3. **Melee Splash.** When a supported strike hits a monster, every other living monster within the splash radius
   of the struck monster (centre: the target, not the player) is also hit once by the same swing, for the strike's
   damage × 0.60 (the −40 % "more" applied once, on the splash hits only; the main target takes the normal
   damage). Each splash hit rolls hit chance and damage separately, like Ancestral Call's extra strikes; the main
   target is never splashed twice. The radius at level 1 is **90 px** (unverified, reference F4), multiplied by
   (1 + the level's area of effect % / 100) (level 6: 15 % more = 103.5 px); any radius from 60 to 150 px is
   accepted if logged. Splash hits use no extra mana and no extra time. A brief ring or flash at the target marks the
   splash area (small, at most a short-lived `SkillEffects` shape; the look is judged only as "visible, around the
   target, only when the support is linked"). Molten Strike with Melee Splash splashes its strike as above; its four
   balls are unchanged. If Ancestral Call is also linked, each of its extra strikes also splashes around its own
   target (log the number of splash hits; no exception is the minimum).
4. **Lifetap.** The supported skill is paid with life instead of mana:
   - its cost is (mana cost × all linked supports' multipliers, Lifetap's 3.0 included), rounded by the build's
     existing rule (Heavy Strike alone 7 × 3.0 = 21 life; with Ruthless 7 × 3.0 × 1.2 = 25.2, shown as 25);
   - the skill is refused (no use, no cost, a short message or the existing "not enough mana" feedback, say which)
     when the player's current life is **not above** the cost (unverified whether equal is allowed, reference F7);
     no mana is spent. Life paid is a plain loss: it is not a hit, it cannot be blocked or reduced by armour, it does
     not stun, and it shows no damage number;
   - a running total of the life spent on supported skills is kept. When it reaches the level's threshold (23 at
     level 1), the player gains the **Lifetap** buff for 4000 ms and the total starts again at the remainder
     (total − threshold); using a supported skill during the buff renews it to 4000 ms from that moment. A use that
     crosses the threshold gets the buff for its own hit only if the buff comes before the damage is rolled:
     Heavy Strike's first use (21 life) does not reach 23, the second does, so the second use is the first buffed
     one (log it);
   - while the buff is on, the supported skill's damage is multiplied by (1 + the level's % / 100): 10 % at level 1.
     The buff does not change unsupported skills (Fireball at the other button);
   - the buff shows as a timed icon at the top left (the existing `Buff` frame and time text of B09) named "Lifetap"
     with the seconds left; its picture may be a generic frame with the red "L" text if no better art is cut (say
     which);
   - the buff's flask effect (flasks recover more life, reference F7) is not in the tables: **leave it out** and say
     so;
   - the buff and the running total end with the player's death, and are not saved with the instance (nothing new
     for D13). A new area keeps nothing that is not already kept.
5. **Tooltips.** Like Ruthless Support: "Level: N", "Cost: 130% of Supported Skill's Mana Cost" for Melee Splash
   and "Cost: 300% of Supported Skill's Mana Cost" for Lifetap (or the wording the Ruthless tooltip already uses),
   then the effect lines: Melee Splash "Supported Skills deal splash damage around each target hit",
   "40% less Damage with splash", "N% more Area of Effect"; Lifetap "Supported Skills cost Life instead of Mana",
   "Gain Lifetap for 4 seconds when you spend N Life", "N% more Damage while you have Lifetap" (wording
   **unverified**, the stat texts are not dumped). The supported skill's own tooltip shows the changed numbers
   the way Ruthless and Added Fire Damage already do; with Lifetap its cost line reads "Cost: 21 Life" (not Mana).
6. **Getting the gems.** The quest reward window gives Nessa's The Caged Brute rewards (already built in D04
   for the gems it lists): add both to the list the window can offer if that list is a table of gem types, with
   the same offer rows (TODO R5: T:questrewards r95–99); otherwise the testing kit holds one of each (key gated,
   as for Molten Strike). The new-game kit of C03 is unchanged. Say in the summary where the gems are made.
7. **Test hooks.** Gem values by level; the player's life-spent total, buff time left and buff damage multiplier;
   the list of monsters splashed by the last use and their damage; forced hit rolls (as for the earlier supports).

# Out of scope
- Faster Attacks and Added Fire Damage (they exist; "both need level 8" is already in `gem_levels.txt`).
- The flask effect of the Lifetap buff, life cost reduction from items or passives, Lifetap on minions and
  blessings (none), the `Royale` copies (r12275 and the Melee Splash `Royale` rows), Awakened versions.
- Gem levels above 6, quality (the quality stats for these gems), Vaal versions.
- Melee Splash on skills that already have an area (Ground Slam, Shield Crush) or on projectile and spell skills;
  weapon-type splash rules; splash and Ancestral Call chaining beyond the one-level case in scope 3.
- Flamewood Support (F16) and the other Caged Brute gems.
- Real critical strikes and leech.

# Acceptance criteria
- **AC1** `splash_lifetap_numbers` logs, for both gems and levels 1 to 6, the build's values next to the table rows
  and "equal = true" for each: Melee Splash player level 8, 10, 13, 17, 21, 25; area of effect 0, 3, 6, 9, 12, 15;
  splash damage −40; cost ×130. Lifetap player level 8, 10, 13, 17, 21, 25; damage 10, 10, 11, 11, 12, 12;
  threshold 23, 27, 31, 37, 44, 51; duration 4000 ms; cost ×300. It also logs the cost of a level 1 Heavy Strike
  unsupported (7 Mana), with Melee Splash (7 × 1.3 = 9.1, shown 9 Mana), with Lifetap (7 × 3.0 = 21 Life, 0 Mana)
  and with Lifetap + Ruthless (25.2, shown 25 Life), and the supports that fit each of the six skills in the build
  (Melee Splash fits Heavy Strike, Molten Strike, Vigilant Strike only; Lifetap fits all).
- **AC2** `melee_splash_use` (`melee_splash_a.png`, `melee_splash_b.png`, `melee_splash_c.png`): level 1 Melee
  Splash linked to Heavy Strike; the main Drowned 100 px from the player, a second Drowned 60 px from the main one,
  a third 140 px from it (too far), a fourth 40 px from the player on the other side and 130 px from the main
  (outside the splash, not hit). (a) before the use, (b) the swing frame with the splash mark around the main
  target, (c) after, with the life bars of the main and the second Drowned lower and the others not. `notes.txt`
  logs the radius used (60 to 150 px), each monster's distance to the main target and whether it was splashed,
  the main hit's damage range and the splash damage range of the second monster ("40 % less": range × 0.60,
  within 1 %), "main target splashed twice = false", "extra mana = 0", "extra time = 0", and that Heavy Strike
  without the gem hurts only the main target (the same layout, no splash, the main damage equal to AC2's main
  damage).
- **AC3** `melee_splash_use` also logs level 6 (radius × 1.15 of the level 1 radius, within 1 %); that a single
  monster in range gives no splash and no exception; that Molten Strike with Melee Splash splashes around its
  target and still throws four balls (log the splash hits and the ball count); that Ground Slam with Melee Splash is
  refused (a support that does not fit is not applied: the existing rule; log the link result); and that Heavy
  Strike with both Melee Splash and Ancestral Call linked ends without an exception (log both lists of struck
  monsters).
- **AC4** `lifetap_use` (`lifetap_a.png`, `lifetap_b.png`, `lifetap_c.png`): level 1 Lifetap linked to Heavy
  Strike, a tough Drowned (large life, no attack) beside the player. (a) before, full life and mana, (b) right after
  the first use (life down by 21, mana unchanged, no buff icon yet), (c) right after the second use (the "Lifetap"
  buff icon with about 4 shown, life down by 42). `notes.txt` logs life and mana before and after each use (life
  −21 each, mana change 0), the running total after each use (21, then 44 − 23 = 21 left), the buff state after
  each use (off, then on with 4000 ms), the hit damage ranges of the first (unbuffed) and the second (buffed) use
  (second = first × 1.10, within 1 %), and "damage taken = false" (life paid is not damage: no flinch, no number, no
  stun, armour not applied).
- **AC5** `lifetap_use` also logs: 4.1 s after the last use the buff is off (time left 0) and the next use is
  unbuffed; a use during the buff renews it to 4000 ms (±100); the skill refused with life 21 (equal) or less
  (no life spent, no mana spent, no swing: log the rule used); Fireball at the other button is not buffed and
  costs mana (5) as before; with Lifetap linked to Fireball the cost is 15 life (5 × 3.0); without the gem the
  Heavy Strike cost, damage and attack time equal the values logged before this item.
- **AC6** `lifetap_use` also logs the buff and total after the player's death and respawn (both reset), and that
  linking Lifetap together with Chance to Bleed and Ruthless ends without an exception.
- **AC7** `splash_lifetap_tooltip` (inventory open, a gem under the cursor; one picture per gem
  `splash_lifetap_tooltip_splash.png`, `…_lifetap.png`) shows the gem's name, colour frame, level, cost line and
  effect lines; the pictures are the red support icon, not another gem's. A picture of the Heavy Strike tooltip with
  Lifetap linked shows "Cost: 21 Life". The log lists the tooltip lines.
- **AC8** Speed: `splash_lifetap_frame_time` uses Heavy Strike linked to Melee Splash and Lifetap, used every
  attack time for 300 updates against a pack of ten Drowned standing 40 px apart (many splash hits per use): the
  average frame time stays under 16.7 ms and no frame is over 50 ms; the slowest frame is logged.
- **AC9** Earlier scenarios (`attack_supports_numbers`, `bleed_use`, `ancestral_call_use`, `molten_strike_use`,
  `shield_crush_use`, a Ruthless scenario, an Added Fire Damage scenario) still end with no exception; with neither new
  gem linked the logged damage, mana cost and attack time of Heavy Strike equal the values logged before this item.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `splash_lifetap_numbers`: new game with the testing kit. Build both gems and read levels 1 to 6 by the test
  hook, log AC1, stop. No picture.
- `melee_splash_use`: wait for the zone; Heavy Strike with Melee Splash in the club; place the four Drowned (stand
  still, no attack); use the skill; shoot (a), (b), (c) around the use; log AC2; then the level 6 radius, the
  single monster, Molten Strike, Ground Slam and the Ancestral Call combination (AC3); stop.
- `lifetap_use`: Heavy Strike with Lifetap, a tough dummy monster; use the skill twice, a picture before, after the
  first and after the second use; log AC4, then the timing, renewal, refusal, Fireball, death-reset and
  combination cases (AC5, AC6); stop.
- `splash_lifetap_tooltip`: open the inventory panel, put the gems in it, point at each in turn and shoot; point at
  the supported Heavy Strike and shoot; log the tooltip lines; stop.
- `splash_lifetap_frame_time`: AC8, log average and slowest frame, stop.

# Allowed differences
- The splash radius (reference F4: not in the tables): 60 to 150 px from the target, as long as it is logged and
  the level scaling follows the table's area of effect %.
- The look of the splash mark and the Lifetap buff icon (no art is in the tables for them), as long as they are
  visible, in the right place and only when the support is linked or the buff is on.
- The refusal rule at exactly the cost in life (reference F7) and the rounding of a life cost (the build's
  existing rule), if logged.
- The flask effect of Lifetap is absent (not in the tables).
- The wording of tooltip lines.
