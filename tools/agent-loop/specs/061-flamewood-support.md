---
id: 061-flamewood-support
title: Flamewood Support makes a totem throw a fire bolt at whoever hits it
todo_item: F16 Flamewood Support (low priority)
reference: 061-flamewood-support.md
scenarios: flamewood_numbers, flamewood_use, flamewood_tooltip, flamewood_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
F16 asks for Flamewood Support, the last reward of The Caged Brute (Nessa) that is not in the game yet. It is a red
support gem for **totem skills**: a supported totem, every time an enemy hits it, launches an **Avenging Flame**
(the game's "Infernal Bolt"): a fire projectile that lands on the enemy and burns the area around it for a share of
the totem's own maximum life. The only totem skill in the build is Decoy Totem (F08), so the gem is shown with
Decoy Totem: monsters taunted by the totem hit it and get burned for it. The gem has the game's level 1 to 6 numbers,
a tooltip, a picture, its cost multiplier and its colour.

# Scope
1. **The gem.** Add `GemType.FLAMEWOOD` ("Flamewood Support", red, cost x140 %, supports totem skills: the skills with
   the `TOTEM` tag, i.e. Decoy Totem; not Vitality, Leap Slam, the warcries or the strikes), with an `ItemBase.*_GEM`
   entry as for `RUTHLESS_GEM` and a gem picture and item picture in `resources/poe/gems/` (generic red support icon
   `Art/2DArt/SkillIcons/GenericSupportEffectRed.dds`, T:grantedeffects r12638 `SupportIcon`; the red support
   picture of Melee Splash / Lifetap is that same art: reuse it and say so in the summary). Its `ItemExperienceType`
   is `GemProgression8` (T:skillgems r751, as Melee Splash and Lifetap: it goes through `gem <TYPE> <ExperienceType>`
   in `resources/gem_levels.txt`). The gem is already in `resources/quest_rewards.txt`
   (`Gems/SupportGemFlamewood`, T:questrewards r99): the reward window must give a working gem of it (icon, level 1,
   socketable). Check how Melee Splash and Lifetap were made reward-able and do the same; say in the summary where it
   is made.
2. **Levels 1 to 6.** Add `support FLAMEWOOD ...` rows to `resources/gem_levels.txt` in the format of the existing
   `support` lines, with the source in the comment:
   - player level 8, 10, 13, 17, 21, 25 for gem levels 1 to 6 (T:grantedeffectsperlevel `SupportFlamewood` from
     r77276: `PlayerLevelReq`; `CostMultiplier` 140 at every level);
   - Avenging Flame fire damage as a share of the totem's maximum life: 80, 83, 86, 89, 92, 95 (%)
     (`infernal_bolt_base_fire_damage_%_maximum_life`, T:grantedeffectstatsetsperlevel `AvengingFlame` r78313 to
     r78318, first value of `AdditionalStatsValues`);
   - Avenging Flame extra area radius (units): 0, 0, 0, 1, 1, 1 (`active_skill_base_area_of_effect_radius`, second value
     of the same rows), on top of the constant base radius 13 units (T:grantedeffectstatsets r12716
     `ConstantStatsValues` [13]). Constants: the cooldown 1000 ms between two bolts (T:grantedeffectsperlevel
     `AvengingFlame` r78981 `Cooldown`).
   Gem level and experience work as built in F01; the gem uses the same socket-colour and linking rules as the other
   supports. It needs player level 8: a scenario sockets it with the testing kit's level override (the one Melee Splash
   and Lifetap use) and says how.
3. **What it does.** With Flamewood linked to a Decoy Totem the totem put down by that cast is a **flamewood totem**:
   - each time a monster's hit lands on it (the `Totem.takeHit` path, a monster's blow in reach; the totem cannot
     evade), the totem triggers one Avenging Flame **at that monster** (the attacker), if the trigger is ready. The
     trigger has a cooldown of 1000 ms (not reset by anything), shared by all the monsters hitting that totem: a hit
     during the cooldown triggers nothing. A hit that kills the totem still triggers once if it is ready (**unverified**,
     reference F6; say which in the notes);
   - the bolt is a projectile lobbed high into the air that lands on the attacker's position (as it is when the bolt
     leaves, **unverified**, reference F5) after a flight of about 0.5 s (the real time is not in the tables: use 500 ms
     and say so). On landing it hurts **every living monster** whose centre is within the radius of the landing point:
     13 units at gem level 1 (13 x `Player.PIXELS_PER_UNIT` = 113 px; the scale is unverified, TODO R1), plus the
     level's extra units (level 4: 14 units = 122 px). It cannot hit the player or the totem;
   - the damage is fire damage equal to the level's % of the totem's **maximum** life (not its current life), the same
     for each monster in the area (not rolled between a minimum and a maximum: the stat has no spread; if the damage
     path needs a range use min = max). The hit goes through the project's damage path as a spell hit: it always hits
     (spells never miss), it does not stun by itself unless the existing stun rule says so, and fire resistance of the
     monster applies if monsters have one in the build (Act 1 normal monsters have 0: log the value used). The kill
     credit and the experience go to the player;
   - a totem placed without the gem does nothing when hit (as now); the gem has no effect on any other skill. If the
     player has more than one totem (only one is allowed now), the rule above applies per totem;
   - the bolt and the landing use a short `SkillEffects` shape: a fire-coloured ball that flies up and comes down at the
     target, then a ring or flash of the real radius that lasts a fraction of a second. The look is judged only as
     "visible, from the totem to the monster, only when the gem is linked".
4. **Cost and tooltip.** Linked supports multiply the mana cost as the build already does: Decoy Totem level 1 costs 9
   mana; with Flamewood 9 x 1.4 = 12.6, shown as the build's rounding gives (13 with the existing rule; log it). The
   gem's tooltip, like Ruthless / Melee Splash: "Level: N", the cost line as those supports (140 %), its tags (Support,
   Totem, Spell, Area, Fire, Projectile, Trigger: T:gemeffects `SupportFlamewood` `GemTags`, in the order the existing tags
   code shows them), the requirement line, then the effect lines: "Supported Skills' totems trigger Avenging Flame when
   hit by an enemy", "Avenging Flame deals N% of the totem's Life as Fire Damage", "N second cooldown" -> "1.00 second
   Cooldown" and the area line (wording **unverified**, the stat texts are not dumped; keep each fact, vary the words
   freely). The supported Decoy Totem's tooltip shows the changed cost the way Ruthless already shows it.
5. **Linking rule.** A support that does not fit is refused by the existing rule (as Melee Splash on Ground Slam): Flamewood
   on Heavy Strike, Molten Strike, Ground Slam, Shield Crush, Vigilant Strike, Leap Slam, Steelskin, Vitality, the
   warcries and Fireball is refused (log the link result for at least Heavy Strike, Vitality and Fireball); on Decoy
   Totem it is accepted.
6. **Test hooks.** Gem values by level; the supported totem's trigger state (ready / cooldown time left), the number of
   bolts launched, the list of monsters burned by the last bolt with each one's damage, the landing point and the radius
   used.

# Out of scope
- Other totem skills, totem damage supports, Spell Totem, Ballista, and "totem placement speed" or "totem life" items.
- A real Infernal Bolt skill the player can use, its tags as a skill gem, quality effects, gem levels above 6, Vaal or
  Awakened versions.
- The art variation stat `support_flamewood_art_variation` and the bolt's real effect art (F17), sounds (S03).
- Monster resistances beyond what the build already has, burning (ignite) from the bolt, and fire damage scaling
  from the player's passives or items.
- Flamewood on a totem placed before the gem was linked (the gem is read when the cast starts; the existing rule for
  supports on a cast skill).
- The other Caged Brute gems (Faster Attacks, Melee Splash, Added Fire Damage, Lifetap exist already).

# Acceptance criteria
- **AC1** `flamewood_numbers` logs, for gem levels 1 to 6, one line each with the build's values next to the table rows
  and "equal = true": player level 8, 10, 13, 17, 21, 25; cost x140; damage share 80, 83, 86, 89, 92, 95 (%); extra
  radius 0, 0, 0, 1, 1, 1 (units). It also logs the constants (base radius 13 units = 113 px at 8.7 px per unit, trigger
  cooldown 1000 ms, flight time 500 ms marked as not in the tables), the experience type `GemProgression8`, the supports
  that fit each skill in the build (Flamewood fits Decoy Totem only; log the full table), and Decoy Totem's mana cost
  alone (9) and with Flamewood (12.6, shown as the build rounds it).
- **AC2** `flamewood_use` (`flamewood_a.png`, `flamewood_b.png`, `flamewood_c.png`): a level 1 Flamewood linked to a
  level 1 Decoy Totem; the totem cast 300 px from the player (the player at level 4 so the totem has 43 life, as in spec
  055); two Drowned 40 px apart standing 60 px and 100 px from the totem (taunted, they walk up to it and attack it).
  (a) the totem standing, the Drowned approaching, no bolt, (b) a bolt in the air or just landing with the ring of its
  radius on the attacker, (c) after: the burned Drowned with lower life bars. `notes.txt` logs the totem's maximum life
  (43), the number of Drowned hits on it, the number of bolts launched, the time of each bolt, the damage per burned
  monster = 80 % x 43 = 34.4 (equal to the level's % x the totem's maximum life, within 0.1), the landing point and its
  distance to the attacker, the radius (113 px at level 1) and the monsters inside and outside it with "burned = true /
  false" for each. Burned monsters must be exactly those whose centre is inside the radius (a third Drowned 150 px from
  the landing point, in view, is not burned).
- **AC3** `flamewood_use` also logs: the bolts are at least 1000 ms apart while the Drowned hit the totem every 2400 ms
  and a second Drowned hits it in between (hits during the cooldown count, bolts do not: log both counts); that damage uses
  the totem's maximum life, not the current: after the totem lost life the next bolt still does the level's % of 43;
  that the bolt neither hurts the player standing in the area (log the life: unchanged) nor the totem; at gem level 4
  the radius is 14 units = 122 px (within 1 px) and the damage 89 % x the totem's maximum life; the experience of a
  monster killed by a bolt goes to the player (log the experience before and after); a totem placed without the gem
  logs no bolt while the same Drowned hit it (zero bolts launched).
- **AC4** `flamewood_use` also logs the link results: Flamewood on Decoy Totem accepted, on Heavy Strike, Vitality and
  Fireball refused ("refused = true" with the existing rule); that the totem hit when it dies triggers or not (the rule
  chosen, reference F6); and that a Decoy Totem cast with Flamewood linked costs 12.6 mana before rounding and that
  the player's mana drops by the displayed amount.
- **AC5** `flamewood_tooltip` (inventory open, a gem under the cursor; `flamewood_tooltip_gem.png`, and the supported
  Decoy Totem `flamewood_tooltip_totem.png`) shows the gem's name, the red colour frame, the level, the cost line, the
  tags and the effect lines of scope 4; the picture is the red support icon, not another gem's. The Decoy Totem tooltip
  shows the higher cost. The log lists the tooltip lines.
- **AC6** The reward gem works: `flamewood_numbers` logs that a gem made from the reward window's entry
  (`Gems/SupportGemFlamewood`) is a Flamewood gem of level 1, that it can be socketed with the testing kit override and that
  the window's offer for `a1q2b` still lists all five Marauder gems (log the list).
- **AC7** Speed: `flamewood_frame_time` runs a Flamewood totem with ten Drowned taunted around it (all hitting it, the
  totem given enough life that it stands for 300 updates), 300 updates: the average frame time stays under 16.7 ms and no
  frame is over 50 ms; the slowest frame is logged.
- **AC8** Earlier scenarios (`decoy_totem_numbers`, `decoy_totem_use`, `splash_lifetap_numbers`, `lifetap_use`,
  `attack_supports_numbers`) still end without an exception; with Flamewood not linked the logged totem life, cost, taunt and
  damage taken equal the values those scenarios logged before this item.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `flamewood_numbers`: new game with the testing kit. Build the gem, read levels 1 to 6 by the test hook, the constants,
  the fit table, the costs, and the reward-window gem (AC1, AC6), stop. No picture.
- `flamewood_use`: wait for the zone; the player at level 4 (as in `decoy_totem_use`), Decoy Totem with Flamewood linked in
  the club or the skill slot; cast it at 300 px; place the Drowned of AC2; shoot (a), (b), (c) around the first bolt; log
  AC2, then the second-hit, cooldown, level 4, experience, no-gem, link-result and death cases (AC3, AC4); stop.
- `flamewood_tooltip`: open the inventory panel, put the gem and the supported Decoy Totem in it, point at each in turn and
  shoot; log the tooltip lines; stop.
- `flamewood_frame_time`: AC7, log average and slowest frame, stop.

# Allowed differences
- The bolt's flight time, its look and the size of the landing flash (the tables give no art or time): visible, in the
  right place, and only when the support is linked.
- The radius scale (8.7 px per unit is TODO R1's unverified scale): 13 units may read as 90 to 150 px as long as it is
  logged and the +1 unit steps of levels 4 to 6 follow it.
- Whether a hit that kills the totem triggers (reference F6), if logged.
- The wording of the tooltip lines and the rounding of the shown cost, if logged.
- The totem's sprite stays the project's own drawing.
