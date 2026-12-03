---
id: 098-arcane-surge-effect
title: Give Arcane Surge Support its buff: more spell damage, faster casting and mana regeneration
todo_item: G08 The Witch's Arcane Surge Support effect (user, 2026-12-03)
completes_item: yes
reference: 098-arcane-surge-effect.md
scenarios: g08_arcane_surge_numbers, g08_arcane_surge_cast, g08_arcane_surge_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Spec 083 made the Witch playable with Fireball and **Arcane Surge Support**, but the support only multiplies the
mana cost (130 %) and shows its tooltip; the code has a `TODO` in `SupportedSkill.ArcaneSurge`. This item builds
its effect, as the game does: the mana the player spends on spells linked to the support is added up; when the
total reaches the gem's threshold (15 at gem level 1) the player gets the **Arcane Surge** buff for 4 seconds
(icon at the top left with the time under it): the linked spells deal more damage, and all the player's spells
cast faster and her mana regenerates faster.

# Scope
1. **Mana count.** The player keeps a running total of the mana paid for casts of skills that have Arcane Surge
   linked (the mana actually paid, after every multiplier, as the Lifetap count in `Player.payLife` keeps the
   life spent; skills are rebuilt from the gems every update, so the total lives on the player). When the total is
   at or above the gem's threshold (`GemType.arcaneSurgeThreshold(level)`, file `resources/gem_levels.txt` rows
   `support ARCANE_SURGE`, 15 at level 1) the threshold is taken off the total (the rest carries over) and the
   buff starts. A cast that is paid while the buff is on and brings the total over the threshold again renews the
   buff to its full 4 s (its icon keeps its place); a cast that does not reach the threshold does not renew it.
2. **The buff.** A `Buff` named "Arcane Surge" (T:buffdefinitions r895 `arcane_surge`: "You have increased Cast
   Speed and have increased Mana Regeneration rate."), lasting `GemType.ARCANE_SURGE_DURATION_MILLIS` (4000 ms),
   a good (not red) frame, with the description text of the table. Icon: the game's own picture
   `Art/2DArt/BuffIcons/ArcaneSurge.dds` (T:buffvisuals r744 `arcane_surge`), exported to
   `resources/poe/skills/arcane_surge.png` with the data tool (`dump-art`; see how `lifetap.png` and the other
   buff pictures there were made; PoE closed). If the tool fails, fall back to the Lifetap icon's size with a
   plain blue square and say so (**UNVERIFIED** art).
3. **What it does while on** (`GemType.ARCANE_SURGE_CAST_SPEED` 20, `ARCANE_SURGE_MANA_REGENERATION` 30 and the
   level's value, 14 at level 1, already in the code or the data file):
   - **cast speed**: +20 % increased cast speed for every spell the player casts (not only the linked ones), as an
     "increased" modifier in the player's `Stat.CAST_SPEED`, removed when the buff ends;
   - **mana regeneration**: +30 % increased mana regeneration rate (`Stat.MANA_REGENERATION_PERCENT`, base 1.75 %
     of the maximum per second), removed when the buff ends;
   - **spell damage**: the spells that have the support linked deal the level's value (14 % at level 1) *more*
     damage while the buff is on, on every damage type (physical and fire, as `Lifetap.applyMoreDamage` does).
     The cast that reaches the threshold is buffed too, since the mana is paid before the damage is rolled (the
     same reading as Lifetap in spec 057; **unverified** in the real game).
4. **Where it is shown.** The buff icon with the time left; the supported skill's bar tooltip (spec 066) keeps its
   lines; its damage line is the unbuffed one (the buff is temporary). The character panel's cast speed (if it
   shows one) includes the buff while it is on.
5. Test hooks on `Player` for the scenarios (as `getLifetapSpent`, `getLifetapUpdatesLeft`,
   `getLifetapMultiplier`): the mana count, the buff's updates left (0 when off) and the damage multiplier
   (1 when off).
6. Remove the `TODO` in `SupportedSkill.ArcaneSurge` and the "not built yet" wording in the comments of
   `GemType` (the `ARCANE_SURGE` constants) and `Container`. Update the tooltip comment only if it changes.

# Out of scope
- The game's visual effect of the buff on the character (`arcane_surge.epk` in T:buffvisuals r744; a later look
  item may play it with the particle player of spec 087).
- Arcane Surge on totems, traps, mines or reservation skills (the gem refuses them; none exists here).
- Gem levels above 1 in play (the numbers come from the data file for every level, but only level 1 is checked).
- Any other support, class or skill.

# Acceptance criteria
- **AC1** `g08_arcane_surge_numbers` logs the gem's numbers beside their source: supported Fireball at gem
  level 1 with Arcane Surge level 1: mana cost 5 × 130 % = **6.5** (shown cost as the tooltip rounds it),
  threshold **15**, duration **4000 ms**, cast speed **+20 %**, mana regeneration **+30 %**, more spell damage
  **14 %**, each with the table row (r8759, r342, r50819, r895) and `equal = true` against the values read from
  the game files by the planner (written in the reference).
- **AC2** Counting: three casts of the supported Fireball in a row (the player has full mana, 34, and enough
  time between casts; the buff is off at the start). `notes.txt` logs the mana count and the buff state after
  each: after cast 1 **6.5** (off), after cast 2 **13.0** (off, below 15), after cast 3 the count wrapped to
  about **4.5** (19.5 − 15; allow 4 to 5 if the paid cost is rounded) and the buff **on** with 4000 ms
  (±100 ms) left. The buff does not start on casts 1 or 2 (`buff on before cast 3 = false`).
- **AC3** Damage: `notes.txt` logs one Fireball's damage range without and with the buff on a fixed target
  (the minimum and maximum before rolling, at gem level 1: **9 to 14** without, **10.26 to 15.96** with, each
  within ±0.05), and that the buffed range is the plain range × 1.14 on both ends. A Fireball with **no**
  Arcane Surge linked, cast while the buff is on, has the plain range (the more damage is only for linked
  spells) and the faster casting (AC4).
- **AC4** Cast time and regeneration: `notes.txt` logs the Fireball's cast time without the buff (**0.75 s**,
  ±0.005) and with it (0.75 ÷ 1.2 = **0.625 s**, ±0.005); the player's mana regeneration stat without (**1.75**
  % per second) and with the buff (1.75 × 1.30 = **2.275**, ±0.01), and the mana gained over 60 updates idle
  with the buff on, as a share of the same without it: **1.30 ± 0.05**. After the buff ends the three values are
  back to the plain ones (`restored = true`).
- **AC5** Duration: the buff is on 3.9 s after it started and off after 4.1 s (the scenario steps the updates and
  logs the updates left each second); reaching the threshold again while it is on renews it to the full 4000 ms
  (log the updates left before and after), and the icon is not duplicated (`buffs with Arcane Surge = 1`).
- **AC6** `g08_arcane_surge_cast.png`: the Witch (The Twilight Strand, real start kit plus the two gems from the
  testing helper used in the Witch scenarios) at the moment of the third cast, with a Fireball in the air near
  Drowned targets, the **Arcane Surge icon with "4" or "3"** under it at the top left (the game's picture, not a
  placeholder), and the mana globe lower than before the three casts; a second screenshot one second later
  (`g08_arcane_surge_cast_1s.png`) still shows the icon, with "3" or "2" under it. A third screenshot after the
  buff ended (`g08_arcane_surge_off.png`) shows no icon.
- **AC7** A Marauder's play is unchanged: `notes.txt` logs Heavy Strike with Ruthless linked, no Arcane Surge
  buff, the same mana cost (7 × 1.2 = 8.4, shown 8) and a cast speed of 100 (`marauder unchanged = true`).
  Linking Arcane Surge to a non-spell (an attack such as Heavy Strike) is refused as before, or if the code
  allowed it, it gives no count (log which).
- **AC8** Death and zone change: the buff and the count are cleared when the player dies (log `buff on after
  death = false`, `count = 0`), as the Lifetap buff is.
- **AC9** Earlier scenarios (`g07_witch_*`, `lifetap_use`, `splash_lifetap_*`, `buff_icons*`, `marauder_*`, the
  skill-effect scenarios) end without an exception.
- **AC10** Speed: `g08_arcane_surge_frame_time` plays 300 updates in the Strand with the Witch casting the
  supported Fireball every 30 updates at five Drowned (about ten casts, the buff on about two thirds of the time):
  the average frame time stays under **16.7 ms** and no frame goes over **50 ms**.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`; the `g07_witch_*` scenarios show how a Witch with the gems is set up)
- `g08_arcane_surge_numbers`: a Witch with Fireball (level 1) and Arcane Surge Support (level 1) socketed in the
  Driftwood Wand; no screenshot needed. Logs AC1, then AC2 and AC3 (three casts at a fixed dummy monster that
  does not attack, mana reset to 34 before the run), AC4, AC5, AC7 (a second new Marauder) and AC8.
- `g08_arcane_surge_cast`: the same Witch in The Twilight Strand with five Drowned 250 to 350 px away that stay
  idle; three casts with the mouse on them; shoots AC6's three pictures.
- `g08_arcane_surge_frame_time`: AC10.

# Allowed differences
- The buff's picture on the character (the game's particle effect) is not drawn.
- The rest of the count after a threshold, and whether a cast during the buff renews it, follow the reading
  written in Scope 1 (**unverified** against play); the reviewers must not fail them if they match that text.
- Damage numbers may differ from the wiki's by the rounding the project already uses for Fireball.
