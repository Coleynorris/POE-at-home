---
id: 022-dying-exile-hungry-corpse
title: The Dying Exile talks, a Hungry Corpse kills him and drops the class skill gem
todo_item: C04 The Dying Exile and the Hungry Corpse
reference: 022-dying-exile-hungry-corpse.md
scenarios: exile_no_weapon, exile_weapon_corpse, exile_gem_drop
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The first scripted scene of The Twilight Strand. A Dying Exile lies next to the start. Clicked with no weapon
he tells the player to find something to defend themselves with. Clicked again with a weapon in hand he
starts a second speech that is cut short when a Hungry Corpse rises beside him and kills him. Killing that
corpse drops the class skill gem (Marauder: Heavy Strike). It uses the NPC talk window of D02 and the new
starting kit of C03.

# Scope
1. **The Dying Exile in the Strand**: an `Npc` (id `Metadata/NPC/Act1/WoundedExile`, T:npcs, name "Dying
   Exile"; already in `resources/npc_talk.txt`) placed through the map's `npcs` property near the spawn, about
   200 px from it and near the Driftwood Club on the ground, so the player meets him before the first Drowned.
   Placeholder art is allowed (D02): the existing placeholder figure, drawn **lying down** (the figure rotated
   about 90°, or a flat shape; any clear "lying body") with the white name label "Dying Exile" over it.
2. **First talk, no weapon.** Clicking him (D02 click path, walk then open) while the player has **no weapon
   equipped** opens no option list: the speech panel opens at once with his text `WoundedExileBeachNoWeapon`
   (T:npctextaudio, line of T:npctalk r174), title "Dying Exile", and the flag `TalkedToWoundedExile` is set.
   "Goodbye" or Escape closes it. Clicking him again does the same.
3. **Second talk, with a weapon.** With a **weapon equipped** (any weapon in the weapon slot; the Driftwood
   Club of C03 is picked up and equipped by the player) the click opens the speech panel with
   `WoundedExileBeachWeapon` (T:npctalk r175, T:npctextaudio r154); its last words end on "...if there's-", and
   pressing "Continue" is not offered: the text is cut short by the corpse (next item). The same click path
   applies, and the speech triggers only once (`TalkedToWoundedExile` already set is still needed, but the
   second speech has its own flag `WoundedExileDied` set when he dies).
4. **The Hungry Corpse rises.** When the weapon speech has been shown for 2 seconds (or the player closes it)
   a `Monster` "Hungry Corpse" appears next to the exile, about 60 px from him, with an emerge animation
   (the Drowned's `emerge` is not available: play its idle sheet fading in over 0.5 s, or any simple rise,
   say which in the summary), then attacks the exile for 1 second; the exile dies (becomes a corpse: no label,
   no longer clickable, flag `WoundedExileDied`) and the corpse turns on the player. A one-line message
   (the chat/log line "Dying Exile has been slain." is **not** required) is not needed.
   Values from the game data: Hungry Corpse = `Metadata/Monsters/Zombies/ZombieBite`
   (T:monstervarieties, find with `Id==`), type `ZombieTutorial` (T:monstertypes r92, damage spread 30,
   armour 0, evasion 0), life ×72 %, damage ×90 %, experience ×90 %, attack 2400 ms, reach 8, speed 8,
   `AOFiles` `Metadata/Monsters/Zombies/Drowned/Bite.ao` (the Drowned's model, so the Drowned sheets are
   the right art). By R1 at level 1: life 22 × 0.72 = 15.84 → 16, hit 4.99 × 0.90 = 4.49 ± 30 %,
   experience 20 × 0.90 = 18. Add it to `resources/monster_stats.txt` (naming the table and row in a comment)
   and build it through the same path as the Drowned.
5. **The gem drop.** When that corpse dies it drops the class start skill gem as a ground item at its feet:
   Marauder = Heavy Strike (T:characters r0 `StartSkillGem` → T:skillgems r101, level 1 gem, 7 mana,
   `GemType.HEAVY_STRIKE`), with its ground label reading "Heavy Strike". It drops **exactly one**, from this
   scripted corpse only (no other Hungry Corpse or Drowned drops it), and only once per instance (a re-entry
   from the cache does not drop a second one). The player can pick it up with a click like any ground item.
   The old `StartingKit` club-with-gems is not touched; in the real new game the gem lies on the ground.
6. **State**: the scene is a small state machine kept in `AreaInstance` or the scene (so D13's cache restores
   it): `WAITING → NO_WEAPON_TALKED → CORPSE_RISEN → EXILE_DEAD → GEM_DROPPED`. Log each change.
7. **Test hook**: a way for a scenario to run the scene without waiting for real play (set the weapon, click
   the exile through the real click path), as the other scenarios do.

# Out of scope
- Quest flags beyond these two (C06, D03), voices, the real exile and corpse art, the real emerge animation, the
  chat line "has been slain", the Large Chest (C05), the Sand Spitter, other classes' gems (Marauder only,
  OD11), picking the gem into a socket (the existing gem pickup works as it does).

# Acceptance criteria
- **AC1** `exile_no_weapon.png`: a new game (C03 kit, empty weapon slot), the player next to the lying Dying
  Exile, the speech panel open with the title "Dying Exile" and the text of `WoundedExileBeachNoWeapon` word
  for word ("You and I, we're the only ones that made it to shore... Alive, anyway." + blank line + "This
  place is crawling with criminals. Find something you can defend yourself with."), the exile's label over him.
  `notes.txt` logs `speech text equals table = true`, `weapon equipped = false`, and that no option list was
  shown (`option list shown = false`).
- **AC2** `notes.txt` of `exile_no_weapon` logs the exile's distance from the spawn point (between 100 and
  350 px), `flag TalkedToWoundedExile = true` after the talk, and that after closing and clicking again the same
  text opens (`second talk text equals first = true`).
- **AC3** `exile_weapon_corpse_1.png`: with the Driftwood Club equipped (`weapon equipped = true`), the speech
  panel shows `WoundedExileBeachWeapon` word for word, ending on "...if there's-". `notes.txt` logs
  `speech text equals table = true`.
- **AC4** `exile_weapon_corpse_2.png` (about 0.5 s after the corpse appears): a Hungry Corpse stands about 60 px
  from the exile, drawn with the Drowned's sheet. `notes.txt` logs the corpse's name, `life = 16`, hit range
  `3.1–5.8` (4.49 ± 30 %, two decimals), attack time 2400 ms, reach 8, experience 18 (level 1), and its
  distance to the exile (40–90 px).
- **AC5** `exile_weapon_corpse_3.png`: after the attack the exile is dead (lying, no label) and the corpse is
  facing/moving to the player. `notes.txt` logs `exile alive = false`, `exile clickable = false`, flag
  `WoundedExileDied = true`, the state sequence in order, and that the corpse's life was 16 and the player's
  life was still full.
- **AC6** `exile_gem_drop.png`: after the player kills the corpse (with the real attack path, 3 or fewer hits)
  a ground gem labelled "Heavy Strike" lies within 60 px of where the corpse died. `notes.txt` logs `gems
  dropped = 1`, the gem name "Heavy Strike", its level 1 and mana cost 7, `experience gained = 18`, and after
  killing a second ordinary Drowned `gems dropped = 1` still.
- **AC7** `exile_gem_drop` also logs that saving the instance to the cache, leaving, and coming back within
  10 minutes (fake clock as in the D13 test) keeps `exile alive = false` and `gems dropped = 1` (no second
  corpse, no second gem).
- **AC8** Speed: the average frame time over 300 updates during the scene (talk open, corpse fighting) stays
  under 16.7 ms and no frame goes over 50 ms. Earlier scenarios (npc_menu, npc_speech, npc_walk_talk, starting
  kit, death screen, attack by clicking) still run to the end without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `exile_no_weapon`: new game with the C03 kit, the player placed 300 px from the exile; click him through the
  real click path; shoot `exile_no_weapon.png`; log AC1 and AC2, close, click again.
- `exile_weapon_corpse`: equip the Driftwood Club; click the exile, shoot `exile_weapon_corpse_1.png`; wait
  for the corpse, shoot `_2` 0.5 s after it appears and `_3` after the exile dies; log AC3 to AC5 and frame
  times.
- `exile_gem_drop`: continue from the corpse, kill it with the real attack path, shoot `exile_gem_drop.png`,
  log AC6 and AC7 (cache round trip) and frame times.

# Allowed differences
- The look of the lying exile and the rise of the corpse (placeholder art), the timing of the corpse's
  appearance (1.5–3 s after the speech opens) and of the exile's death, the exact spot of the exile and the
  gem within the ranges above, the label font.
- Whether the corpse's attack on the exile is a real hit or a scripted one.
