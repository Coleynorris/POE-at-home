---
id: 027-gem-level-experience
title: Skill gems gain experience from kills and level up with a button at the right of the screen
todo_item: F01 Gem level, experience and the level-up button
reference: 027-gem-level-experience.md
scenarios: gem_xp_numbers, gem_levelup_button, gem_levelup_tooltip, gem_xp_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
A gem now has a level and an experience total. Gems that sit in a socket of an equipped item gain experience when
the player does. When a gem has enough experience for its next level and the player's level is high enough, a "+"
entry for that gem appears at the right of the screen; clicking it raises the gem one level and its numbers (and
its tooltip) change to those of the new level.

# Scope
1. **Gem level on the item.** A gem item (skill or support) holds its level (1 at the start) and its experience
   total. `GemType` keeps its level 1 values; add a data file under `resources/` (say its name in the summary) with,
   per gem, the rows needed for levels 1 to at least 6 (the table gives up to level 20: copy 1 to 6 only):
   - the player level needed (T:grantedeffectsperlevel `PlayerLevelReq`);
   - the mana cost (`CostAmounts`) and the attack speed change (`AttackSpeedMultiplier`);
   - the damage effectiveness (T:grantedeffectstatsetsperlevel, `DamageEffectiveness`, per mille of base: level 1
     12 430 for Heavy Strike, see the reference for the rows);
   - the experience type (T:skillgems `ItemExperienceType`) and its table of total experience per level
     (T:itemexperienceperlevel).
   Gems whose level rows were not copied stay at level 1 and show no "+" entry; say which in the summary. At least
   Heavy Strike, and Ground Slam, Fireball and the existing supports as far as their rows are quick to copy.
2. **Experience for gems.** Every time the player gains experience (`Player` already tracks it), each gem that is
   in a socket of an equipped item (weapon, body armour, etc., the places the inventory panel shows as equipped)
   gains 10 % of the amount (W:Skill_gem, **unverified**), kept as a fraction, not rounded away. Gems in the
   inventory, on the ground or in unsocketed items gain nothing. A gem stops gaining once it is at the last level
   of its table. Experience over the next level's total is kept (it counts toward the one after).
3. **The level-up entry.** A gem can level up when its experience total is at least the next level's total **and**
   the player's level is at least that level's `PlayerLevelReq`. Such a gem gets an entry at the right edge of the
   screen: the game art `GemLevelupBackground` (60×100 in the atlas; cut it with `cut_ui_piece.py` into
   `resources/poe/ui/hud/`, the folder already holds `GemLevelupButtonNormal/Hover`), with `GemLevelupButtonNormal`
   / `…Hover` (46×45; the HUD already loads them for the passive points button: reuse the loading, not the
   button) and the gem's picture. Entries stack upward from about (1850, 760) (**unverified** position, reference
   F6). Nothing is drawn when no gem can level up. A click on the button raises that gem one level (experience
   kept), and the click is used by the entry: it never moves the player.
4. **Gem numbers by level.** A gem at level N uses the rows of level N for its mana cost, attack speed change and
   damage effectiveness in `computeStats` (so Heavy Strike at level 2 deals 234.1 / 224.3 of its level 1 damage
   effectiveness before supports). Where a skill's numbers do not change between two levels (mana 7 at levels 1 to
   5 for Heavy Strike) the shown value does not either.
5. **Tooltip.** The gem's tooltip line "Level: 1" shows the real level; under it the gem's experience as
   "Experience: <have> / <next level total>" (game wording: **unverified**) while the gem is not at its last
   level, and, when the player's level is too low for the next level, a red line "Requires Level <n>".
6. **Test hooks.** Gem level and experience of a gem; the list of gems that can level up; the entry's screen
   rectangle; a method that gives the player experience as a kill would (the existing path), so scenarios do not
   have to kill 40 monsters.

# Out of scope
- Gems in the inventory panel's own tooltip layout beyond the two new lines, the "level up all" button
  (`GemLevelupAll…`), the locked button (`GemLevelupLocked…`), gem quality, vendor recipes, gem requirements
  of attributes (E05), Vaal gems, and saving gem levels (S01).
- Levels 7 and above (the data file stops at 6 or the first level a gem needs a row for; say which).
- Giving gems experience while they sit in the inventory or in a stash (the real game does not).

# Acceptance criteria
- **AC1** `notes.txt` (`gem_xp_numbers`) logs the experience table of `GemProgression1` read by the game: totals
  for levels 2 to 6 equal 70, 378, 1 932, 8 599, 34 646 (T:itemexperienceperlevel r1 to r5), with "equal = true".
- **AC2** `gem_xp_numbers` logs a Heavy Strike gem socketed in the equipped Driftwood Club (or the item the kit puts
  gems in) and one unsocketed copy in the inventory; after the player earns 700 experience (a level 2 character: the
  levels table puts level 2 at 525) the socketed gem has experience 70.0 (10 %), the unsocketed one 0, and both
  are logged with their level (1).
- **AC3** `gem_xp_numbers` logs the level 1 and level 2 values of Heavy Strike next to the table rows: mana cost 7
  and 7, attack speed change −15 % and −15 %, damage effectiveness 224.3 % and 234.1 % (corrected 2026-11-20: the table value is the part above 100 %, so 12430 = 224.3 %, as Ground Slam's 3230 = 132.3 %) (T:grantedeffectstatsetsperlevel,
  Heavy Strike rows `GemLevel` 1 and 2), the computed `SkillStats` damage ratio level 2 / level 1 = 234.1 / 224.3
  within 1 %, and the player level needed for level 2 (2) and level 3 (4).
- **AC4** `gem_levelup_button.png`: with the gem of AC2 at experience 70 and the player at level 2, the screen shows
  one entry at the right of the screen, bottom around y 760 and x about 1850, made of the game's
  `GemLevelupBackground`, a button in the game art with the Heavy Strike picture; no entry is shown before the
  experience is given (second shot `gem_levelup_none.png` taken before, with nothing drawn there).
- **AC5** `notes.txt` logs "level before = 1, after the click = 2", the gem's experience unchanged (70.0), the entry
  gone afterwards, and that the click did not move the player (position before and after equal).
- **AC6** `gem_levelup_tooltip.png`: the tooltip of the Heavy Strike gem at level 2 reads "Level: 2" and an
  "Experience: 70 / 378" line (numbers as logged), without a red line; a second picture
  `gem_levelup_locked.png` shows a gem at 378 experience with the player at level 2: no "+" entry (level 3 needs
  player level 4) and the tooltip says "Requires Level 4" in red.
- **AC7** `notes.txt` logs that a gem already at the end of its table (level 6) gains nothing more and shows no
  entry, and that experience over a level's total is kept (give 2 000 to a level 3 gem: level stays 3 until
  clicked, experience 2 000 total, "can level up = true", the entry appears once).
- **AC8** Speed: `gem_xp_frame_time` logs the average frame time over 300 updates with four gems levelable at
  once (all four entries drawn): under 16.7 ms, and no frame over 50 ms.
- **AC9** The passive points button, the HUD and the inventory are unchanged in `gem_levelup_button.png` when
  there is no gem to level (compare the second shot), and the older capture scenarios finish with no exception.

- **AC10** (added 2026-11-20, settles a conflict between reviewers) The quest tracker and the gem level-up
  entries never overlap and both stay whole: while at least one entry shows, the tracker is drawn to the left
  of the entry column (its right edge about 12 px left of the entries' left edge), with every tracked quest
  still drawn; with no entry it returns to its usual place. `gem_xp_frame_time` (four quests and four entries)
  shows all four quests and all four entries (gem picture and '+' button) with no text or art crossing.
# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `gem_xp_numbers`: new game kit (testing kit allowed: the C03 kit has no gem socketed). Build the item and gem
  setup of AC2, log AC1, AC2 and AC3 values, stop. No picture needed.
- `gem_levelup_button`: wait for the zone; shoot `gem_levelup_none.png`; give the experience of AC2 through the test
  hook; wait 10 updates; shoot `gem_levelup_button.png` (mouse parked over the zone, not on the entry), then move the
  mouse onto the entry, shoot `gem_levelup_hover.png`, click it, log AC5, shoot `gem_levelup_after.png`.
- `gem_levelup_tooltip`: open the inventory panel (the key the game uses), point at the socketed gem, shoot
  `gem_levelup_tooltip.png`; then set the player to level 2 with the gem at 378 experience, shoot
  `gem_levelup_locked.png`. Log AC7 here, stop.
- `gem_xp_frame_time`: four gems able to level up at once, measure 300 updates, log average and slowest frame (AC8), stop.

# Allowed differences
- The entry's exact position and the wording of the two new tooltip lines (reference F5 and F6 are unverified).
- The 10 % share (reference F2) and whether supports gain it as a gem in the same socket group (assume yes).
- The gem's picture inside the button is the item picture of the gem, scaled down; the game draws it inside the
  background of the entry.
- Gems other than Heavy Strike may keep level 1 only if the summary says so.
