---
id: 103-templar-playable
title: Make the Templar playable with her own sprites, Driftwood Sceptre, Holy Strike and Hallow Support
todo_item: G12 [ART] The Templar playable (user, 2026-12-03)
completes_item: yes
reference: 103-templar-playable.md
scenarios: g12_templar_creation, g12_templar_strand, g12_templar_tree, g12_holy_strike, g12_templar_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Do for the Templar what specs 083 (Witch), 099 / 100 (Ranger), 101 (Duelist) and 102 (Shadow) did: she can be picked on
the creation screen, wakes on The Twilight Strand with her own body and a **Driftwood Sceptre** on the ground, takes
**Holy Strike** from the Hungry Corpse and **Hallow Support** from the Large Chest, and **both gems work**. Holy Strike
(the installed game's version, not the older wiki one) is a melee hit that turns half its physical damage into lightning
and, when it hits, **summons a copy of the main-hand weapon as a Holy Armament**: an undamageable minion that attacks
the enemy you targeted for 10 s. Hallow Support makes the supported melee hits inflict **Hallowing Flame**, a debuff
whose next attack hit gains physical damage as extra fire. Class code is class-driven already; she needs her sheets, her
table rows, the two gems, the armament and the flame. One spec.

# Scope
1. **[ART] Templar sprite sheets.** Render idle, run, attack1, flinch and death from
   `art/models/characters/templar/templar.sm` (its own colour texture in `art/textures/characters/templar/`; skeleton and
   animations from the folder's `.ast`, read with `ast_tracks.py`) with the Witch's pipeline and settings (spec 083 Scope 2;
   8 directions, 80 px per metre, 1 frame out of 3, camera 45°). Output in `resources/poe/templar/` named
   `templar_idle_unarmed`, `templar_run_unarmed`, `templar_attack1_unarmed`, `templar_flinch_unarmed`, `templar_death`
   (.png and .properties). The model folder is `templar` (already in `CharacterClass.TEMPLAR`), the class and sheet name
   `templar`; no class `if`. Use the bare body mesh and its own texture only, keep one of each variant of a part. Log the
   animation names used and any fallback. No separate sheet for the swing: `attack1` is used (reference F8).
2. **Selectable.** With the five sheets present `CharacterCreationScreen` lets the player pick her (rule of spec 083, no
   new rule). The Scion stays greyed out.
3. **Start kit.** The **Driftwood Sceptre** (`ItemBase.DRIFTWOOD_SCEPTRE`, T:baseitemtypes r589, one-hand mace class
   "Sceptre", 1×3; T:weapontypes r201: physical 8–11, 833 ms, critical 7.00 %, range 11) lies on the ground by the start
   with **two linked red sockets** (both gems are red, Strength; the game's start sockets are random, say so; reference F3).
   `class_start_items.txt` already has `class Templar 589 744 854` and the `weapon 589` line; add the two `gem` lines
   (`gem 744 HOLY_STRIKE`, `gem 854 HALLOW`). Flasks and scrolls as for every class. Her unarmed attack is the table's:
   **2–6**, 833 ms (T:characters r6; check what the file and `CharacterClass` hold).
4. **Holy Strike (`GemType.HOLY_STRIKE`).** Red, Strength 60 % / Intelligence 40 % (T:skillgems r744), tags attack / melee /
   strike / lightning / duration / minion, requirement `r744 SkillGemHolyStrike`. It needs a weapon of the item classes of
   T:activeskills r1606 (`WeaponRestriction_ItemClassesKeys`: One Hand Mace, Two Hand Mace, Staff, Warstaff, Sceptre): with
   no weapon, or with a sword, a dagger, a bow or a shield, nothing is spent and the line "Requires a ..." comes from the
   list through `unmetWeaponLine` (the Duelist's rule; no Templar string). The Marauder's Driftwood Club (a one-hand mace)
   is allowed. Levels in `gem_levels.txt` (T:grantedeffectsperlevel `GrantedEffect==HolyStrike`, level 1 `_row` 76988:
   player level 1, mana cost 6, `AttackSpeedMultiplier` **+15**; T:grantedeffectstatsetsperlevel `StatSet==HolyStrike`,
   level 1 `_row` 76322: `BaseMultiplier` 5530, `AdditionalStatsValues [12, 2, -60]`). Using it: she turns toward the
   cursor, plays `attack1`, attack time = the sceptre's 833 ms made 15 % faster (the sign is the table's; Heavy Strike's row
   holds −15 and is slower): 833 / 1.15 = **724 ms**. One hit per use. Damage: sceptre 8–11 × the factor the build reads for
   `BaseMultiplier` (spec 028's reading: 5530 → 155.3 %; **unverified**), then **50 % of the physical part becomes
   lightning** (T:grantedeffectstatsets r11402 `skill_physical_damage_%_to_convert_to_lightning` = 50). The physical part
   goes through armour as always; the lightning part ignores armour and is lowered by the target's lightning resistance
   (read it from T:monsterresistances for the Drowned and log it; if the table gives 0, 0). Tooltip at level 1: mana 6,
   "50 % of Physical Damage Converted to Lightning Damage", "Base duration: 10.00 seconds" (`base_skill_effect_duration`
   10000), the attack-speed line, "Maximum 2 Holy Armaments" and the description "Infuse your weapon with holy energy and
   swing. Successfully hitting an enemy will summon forth a copy of your Main Hand weapon as a Holy Armament ..." (T:activeskills
   r1606, cut to what fits: log it), plus the damage line of the other melee skills.
5. **The Holy Armament (new: the first minion that is not a totem; `Totem.java` and `DecoyTotemArt` are the models for an
   actor that lives a fixed time).** A Holy Strike **hit** (not a miss) summons one Holy Armament next to the target. It is
   an **undamageable** actor (monsters do not target it, hits and projectiles pass it, it does not block movement) that
   lives **10 s** (`base_skill_effect_duration`), and at most **2** exist at once
   (`base_holy_strike_maximum_number_of_animated_weapons` = 2): a third summon removes the oldest. It attacks the monster
   the player last hit with Holy Strike; if that one is dead it takes the nearest living monster within 400 px of it, or
   waits beside the player. It walks up to the target's reach (the weapon's 11 units plus the stat `minion_melee_range_+`
   = 12, by the project's unit scale) and attacks every 724 ms (the player's own attack time: **unverified**, the table has
   no minion attack time) with the **same hit as the player's Holy Strike, with `active_skill_minion_damage_+%_final` =
   −60** (so 40 % of the damage: 4.97–6.83 before conversion), the same 50 % lightning conversion, rolled through the
   project's damage path with the player's accuracy. Its hits are the player's for kills (experience, flask charges,
   drops), do not stun more than a normal hit, and do not summon further armaments (only the player's own Holy Strike
   does). Drawn: the weapon's own item picture (the ground-item art of the Driftwood Sceptre, or a drawn sprite if there
   is none: log which) standing on the ground with a pale blue-white glow, swinging toward the target when it attacks;
   a game-art effect is not needed (reference F7). It disappears with a short fade when its time ends, when the player
   changes zone or dies. If the player has no weapon of the allowed classes at the moment of the hit (cannot happen,
   Holy Strike needs one), no armament is made.
6. **Hallow Support (`GemType.HALLOW`).** Red, Strength 60 % / Intelligence 40 %, `r854 SupportGemHallow`, letter ★
   (T:grantedeffects r13080), supports skills with the **Melee** type and not totems / mines / traps (r13080
   `AllowedActiveSkillTypes` Melee, `ExcludedActiveSkillTypes` SummonsTotem, RemoteMined, OtherThingUsesSkill, Trapped):
   it links to Holy Strike, Heavy Strike, Double Strike, Viper Strike and Molten Strike, and does **not** link to
   Burning Arrow or Fireball (a bow attack is not Melee: the allowed types are logged); the build follows the allowed-type
   list, not a class rule. Level 1: cost multiplier **110** (T:grantedeffectsperlevel r80961, so 6 × 1.10 = 6.6, shown 7 as
   for Ruthless, spec 023), `hallowing_flame_duration_ms` = **6000** (T:grantedeffectstatsets r13016) and
   `hallowing_flame_magnitude_+%` = 0 at level 1 (T:grantedeffectstatsetsperlevel r80257; the flame's own size is not in
   the tables). Effect: **every melee hit of the supported skill that the player makes** inflicts **Hallowing Flame** on
   the monster for 6 s (a debuff, one per monster, a new one refreshes the time): the monster's **next attack hit taken**
   (the player's or an armament's, melee or projectile, but not a spell, damage over time or a totem) gains
   **30 % of its physical damage as extra fire** (the build's figure: **unverified**, the buff's text says "a portion",
   reference F5; log it), is lowered by the monster's fire resistance (the table, logged), and removes the flame. The
   armament's hits **do not inflict** the flame (the support "does not modify skills used by minions": T:grantedeffects
   r13080) but they consume it. The hit that inflicts the flame does not consume it. The flame shows as a small orange
   tint or an orange icon over the monster's life bar (reference F6; log what is drawn). The tooltips of the linked skill
   list "Inflicts Hallowing Flame on Hit, 6.00 seconds".
7. **Her place on the tree and her text.** As spec 083 Scopes 5 and 6 / spec 099 Scope 5 / spec 102 Scope 7: her start
   node (class `TEMPLAR`: node 61525 in `resources/tree/passive_tree.txt`, position −2837, −1629, reference F9) is found and
   distinct from the other six, the tree opens centred on it, her medallion and the 23 / 14 / 23 bubbles show; no
   "Marauder" text for a Templar (journal, character panel, title, Dying Exile lines: her rows, or the logged fallback as
   for the Witch).
8. **Save.** A Templar is saved and listed as "Level N Templar"; loading restores her sprites. Armaments and flames are not
   saved (they end on loading; log it).

# Out of scope
- The Holy Armament's own art from the game files (its model, particle effects, the lightning hit art) and the holy hit
  sound; an armament that is a real copy of a unique's or a rare's modifiers (it copies the base weapon's damage only);
  armaments for two-handed weapons, staves or a second hand.
- Hallowing Flame from other sources (no weapon mods, passives, warcries, Consecrated ground); the minions' `Multistrike`
  rules; Holy Strike's levels 2+ beyond the numbers the level table holds.
- Any change to the Marauder's, Witch's, Ranger's, Duelist's or Shadow's values, sheets or kit (the support may be linked
  to their skills by the player only; the Marauder's Driftwood Club may use Holy Strike).
- The Scion (G13).

# Acceptance criteria
- **AC1** `g12_templar_creation.png`: the creation screen with the **Templar picked** and the name "Aurelia": Marauder,
  Witch, Ranger, Duelist, Shadow and Templar selectable (the Templar highlighted), the Scion greyed; her
  `TraitDescription` "Traits: Strength, Intelligence", "Strength 23, Dexterity 14, Intelligence 23" and her `Description`
  (T:characters r6, "You swore, sinew and soul, to serve God ...") in the panel; her own idle sprite beside it. A click
  on the greyed Scion leaves the Templar picked (logged).
- **AC2** `notes.txt` logs, for all seven classes, `selectable` and the sheet files found, with
  `selectable == (all sheets exist) = true`: Marauder, Witch, Ranger, Duelist, Shadow, Templar true, the Scion false.
- **AC3** `g12_templar_strand_start.png` (a new Templar on the Strand, the real start): the player is the Templar (a body
  different from the other five), no weapon equipped, a **Driftwood Sceptre** label on the ground within 300 px.
  `g12_templar_strand_inventory.png`: flasks in slots 1, 2 and 5 only, 3 scrolls, empty weapon slot. `notes.txt` logs
  class, name, life 38, mana 34, Strength 23, Dexterity 14, Intelligence 23 (`equal = true` against T:characters r6),
  unarmed damage 2–6, attack time 833 ms, and the sceptre's 8–11, 833 ms, critical 7 %, range 11 (`equal = true` against
  T:weapontypes r201).
- **AC4** Her sheets: `notes.txt` logs per sheet the frame size, frame count, feet position, the animation name used (and
  any fallback), and `templar_vs_marauder_height_ratio` between 0.85 and 1.15. `g12_templar_sheets.png` shows the idle
  sheet's eight facings in a row, then run, attack, flinch, death facing DOWN: no missing limb, feet on the ground line,
  one body (no second variant of a part overlaid).
- **AC5** Start gems: after the Hungry Corpse dies `g12_templar_gem.png` shows a **Holy Strike** label on the ground;
  after the Large Chest opens `g12_templar_chest.png` shows a **Hallow Support** label. `notes.txt` logs the gem ids
  dropped for the Templar and, for a new Marauder, Witch, Ranger, Duelist and Shadow, unchanged (Heavy Strike / Ruthless,
  Fireball / Arcane Surge, Burning Arrow / Momentum, Double Strike / Chance to Bleed, Viper Strike / Chance to Poison).
- **AC6** Tooltip: `g12_templar_tooltip.png` shows the Holy Strike tooltip at level 1 with mana cost 6, the conversion
  50 %, the duration 10.00 s and the 2 armaments. `notes.txt` logs each value next to its row
  (`grantedeffectsperlevel` r76988, `grantedeffectstatsets` r11402, `grantedeffectstatsetsperlevel` r76322, `activeskills`
  r1606) with `equal = true`, and for the support: cost multiplier 110 (r80961), flame duration 6000 (r13016), allowed
  type Melee (r13080). `g12_templar_sockets.png`: the sceptre equipped, Holy Strike and Hallow Support in its linked
  sockets, link accepted; `notes.txt` logs the cost with the support (6 × 1.10 = 6.6, shown 7), the link accepted for
  Heavy Strike and Double Strike and **refused** for Burning Arrow and Fireball (the allowed types logged).
- **AC7** Use: `g12_holy_strike_shot.png` (a Drowned 40 px inside the sceptre's reach, mid-swing) and
  `g12_holy_strike_unarmed.png` (no weapon: the "Requires a ..." line from the item-class list, mana unchanged, no hit;
  `notes.txt` logs mana before and after equal, and the same refusal with a Rusted Sword equipped). `notes.txt` logs: mana
  spent 6 (7 with the support), the attack time of one use within 20 ms of 724 (and, for the Marauder's Driftwood Club,
  the same skill's time 724 ms as the club is also 833 ms: the skill's speed is applied to the weapon's, logged), and that
  exactly **one** hit was rolled per use by the player.
- **AC8** Damage over 1 000 simulated uses on a level 1 Drowned (seeded, hits forced, project's damage path): the smallest
  and largest hit equal sceptre 8–11 × the factor used (155.3 %, `equal = true`) = 12.42 to 17.08 before conversion, split
  50 % physical and 50 % lightning (logged per hit: physical part after armour, lightning part after resistance, with the
  resistance row). The Marauder's Driftwood Club (6–8) used with Holy Strike gives its own range (6–8 × 1.553), logged.
- **AC9** The armament: `g12_armament_summoned.png` shows, one second after a Holy Strike hit on a Drowned, one Holy
  Armament next to it with its glow, and `g12_armament_attack.png` shows it mid-swing at the same Drowned. `notes.txt` logs:
  the armament count after the first hit (1), after the second hit (2), after the third (2, the oldest removed, ids
  logged), that **a miss summons none**, its lifetime (10 s ± 0.2 s, measured from summon to removal), the interval between
  its attacks (724 ms ± 40 ms), its hit range over 200 simulated hits (equal to 40 % of the player's, `equal = true`: 4.97–6.83
  before conversion), the monster's attacks on the player while the armament stands next to it (it is never the target:
  count 0), and that a kill by an armament gives the player its experience and flask charges once (logged). A zone change
  removes the armaments (count 0, logged).
- **AC10** Hallow Support: with Hallow linked to Holy Strike, `g12_hallowing_flame.png` shows the orange tint / icon on a
  monster after the player's hit. `notes.txt` logs, for a level 1 Drowned: the flame present after the hit (true), its
  remaining time (6 s ± 0.2 s), that **the hit that inflicted it had no extra fire** and the next hit on the monster (the
  armament's, then also one by the player in a second run) has an extra fire part of 30 % of its physical damage after
  armour (`equal = true`, the fire resistance row logged), that the flame is gone after that hit (false), that a second
  hit after it has no extra fire, that a spell (Fireball) and a bleed tick do not consume it, that an armament's hit does
  not inflict it (a monster hit only by an armament has no flame), and that the flame ends by itself after 6 s (checked
  at 5.8 s: present, at 6.3 s: gone).
- **AC11** Passive tree: `g12_templar_tree.png` shows the tree opened on her start with her medallion and the bubbles 23,
  14, 23, plus a zoomed-out picture (her place on the tree). `notes.txt` logs for all seven classes the start node id,
  name and x / y with `distinct = true`, and that the screen centre equals her start node's position (−2837, −1629 in tree
  units) within 2 px.
- **AC12** Class text and save: `notes.txt` logs the strings checked for "Marauder" in a Templar's journal, character panel
  and title (none found), the Dying Exile's first line row (or the logged fallback), the list entry text "Level 1 Templar"
  and the reloaded player's class and sheet names (`templar/...`), and that no armament or flame survives the load.
- **AC13** The other classes are unchanged: `notes.txt` logs a new Marauder's, Witch's, Ranger's, Duelist's and Shadow's
  first-screenshot values (class, life, mana, attributes, ground weapon, dropped gems, and the damage of one use of Heavy
  Strike, Fireball, Burning Arrow, Double Strike and Viper Strike on the fixed target) equal to what specs 019, 083, 099,
  100, 101 and 102 logged.
- **AC14** Earlier scenarios (`g07_witch_*`, `g09_ranger_*`, `g09b_*`, `g10_*`, `g11_*`, `marauder_*`, `hungry_corpse*`,
  `chest*`, `save_*`, `passive_tree_*`, `creation`; exact names in `CaptureScenarios.java`) end without an exception.
- **AC15** Speed: `g12_templar_frame_time` plays 300 updates in the Strand with the Templar using Holy Strike continuously
  at five Drowned with Hallow linked and two armaments alive: the average frame time stays under 16.7 ms and no frame goes
  over 50 ms. Her five sheets are loaded once (the loaded-sheet count before and after is equal). The peak number of
  armaments alive at once is logged and stays at 2 (never above 4, the limit allowing one summon per update before the
  oldest is removed), and the peak number of monsters carrying a flame stays under 5.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `g12_templar_creation`: title screen, empty temporary character folder; Create; type "Aurelia"; click the greyed Scion;
  click the Templar; wait 10 updates; shoot; log AC1 and AC2.
- `g12_templar_strand`: a new Templar on the Strand (real start); shoot the start, the inventory, the sheets (AC4); kill
  the Hungry Corpse and shoot the gem; open the Large Chest and shoot; pick both up, open the tooltip, socket and shoot;
  log AC3 to AC6, AC12 and AC13 (the other classes' values from five more new characters in the same run).
- `g12_templar_tree`: opens the passive tree for the Templar (zoomed out, then on her start); AC11.
- `g12_holy_strike`: AC7 to AC10 (unarmed press first, then the equipped sceptre and a Drowned; the 1 000 uses are
  simulated through the damage path with a seeded random, not played; the armament and flame tests are played in
  real updates, with the clock advanced for the 10 s and 6 s checks).
- `g12_templar_frame_time`: AC15.

# Allowed differences
- The Templar is a bare body with no sceptre or clothes in her hands, as the other classes are.
- The sceptre's sockets are fixed and linked instead of random.
- One attack sheet serves the swing; the armament is a drawn weapon with a glow, not the game's minion model.
- The 155.3 % factor follows the build's reading of `BaseMultiplier` (**unverified**); the armament's attack time, its
  target choice, the flame's 30 % size and the "next attack hit" wording's exact edge cases are **unverified**.
- The Drowned's lightning and fire resistance and its armour are whatever the tables and the project give (the log, not a
  fixed number, is the check).
- Sprite size and animation speed may differ from the game by what the Marauder's differ (spec 079).
- If the atlas has no medallion for the Templar, a plain ring is allowed (logged).
