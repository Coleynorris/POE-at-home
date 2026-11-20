# Reference: Shield Crush (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. Tables read from the local install
(`tools/agent-loop/GAME_DATA.md`). Game data beats the wiki. The wiki page is W:Shield_Crush.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Shield Crush is a Strength (red) attack gem of the Marauder's first quest reward list (Enemy at the Gate: Ground Slam, Molten Strike, Shield Crush). Skill id `shield_crush`, icon `Art/2DArt/SkillIcons/ShieldCrush.dds`. Skill types: Attack, RequiresShield, Melee, Area, Multistrikeable, Physical. Weapon restriction: item class Shield | verified | T:activeskills `Id` shield_crush; T:grantedeffects r12392 (`Attribute` STRENGTH); T:skillgems r687 and T:questrewards r13–15 (from TODO R5 and F03) |
| F2 | Description: "Swipe your shield, dealing area damage in three waves in front of you. Enemies can be hit by two of the waves where they overlap." Cast time 1000 ms; the encounter version also has the stat `action_attack_or_cast_time_uses_animation_length` (the attack time follows the animation), **unverified** for the player's version | text verified | T:activeskills `Description`; T:grantedeffects r12392 `CastTime`; T:grantedeffectstatsets r7606 |
| F3 | Stat set `ShieldCrush`: implicit stats `is_area_damage`, `attack_is_melee_override`, `console_skill_dont_chase`; no constant stats (so no damage conversion); `BaseEffectiveness` 1.39, `IncrementalEffectiveness` 0.033 | verified | T:grantedeffectstatsets r12341 |
| F4 | Gem levels 1–6: player level needed 1, 2, 4, 7, 11, 16; mana cost 7, 7, 7, 7, 8, 8 (level 7 and 8: 9); attack speed multiplier 0 and cooldown 0 at every level; `AttackCritChance` 500 (5 %) | verified | T:grantedeffectsperlevel (`GrantedEffect` ShieldCrush; level 1 row r72027 per TODO F03); T:grantedeffectstatsetsperlevel r71325–r71330 |
| F5 | The skill's own damage is a "local" off-hand added physical damage: `off_hand_local_minimum/maximum_added_physical_damage` = 4–6, 5–7, 6–9, 8–12, 12–17, 17–25 for levels 1–6 (`BaseResolvedValues`); `DamageEffectiveness` and `BaseMultiplier` are 0. Reading: the main hand's weapon damage is not used | numbers verified; the reading is **unverified** | T:grantedeffectstatsetsperlevel r71325–r71330 (`FloatStats`, `BaseResolvedValues`, `DamageEffectiveness`) |
| F6 | Added damage from the shield: `off_hand_minimum/maximum_added_physical_damage_per_15_shield_armour_and_evasion_rating` = 3–5 (levels 1–3), 5–7 (levels 4–6): each full 15 points of the shield's armour (and evasion) adds that much. Floor rounding, whether the shield's local modifiers count, and whether armour and evasion are added together are **unverified** | numbers verified; rule **unverified** | T:grantedeffectstatsetsperlevel r71325–r71330 (`AdditionalStats`, `AdditionalStatsValues`) |
| F7 | `active_skill_base_radius_+` = 0, 0, 1, 1, 1, 2 for levels 1–6 (units added to the waves' radius). The base radius, the waves' reach, angle and timing are not in the dumped rows. The spec's 90 / 150 / 210 px reach, 100° width and 0.15 s spacing are guesses to check against gameplay video | numbers verified; geometry **unverified** | T:grantedeffectstatsetsperlevel (third value of `AdditionalStatsValues`) |
| F8 | The Splintered Tower Shield (`ShieldStr1`, drop level 1) has 9–12 armour in the project's item data, so floor(armour / 15) = 0 and a level 1 gem deals just 4–6 with it. Shields found later in Act 1 have more armour | verified | `resources/item_bases.txt` line of ShieldStr1 (from T:armourtypes / T:shieldtypes); T:baseitemtypes `Id` Metadata/Items/Armours/Shields/ShieldStr1 |
| F9 | A monster inside two overlapping waves is hit twice, once per wave (the description says so). Whether each hit rolls critical strike and stun on its own is **unverified**; use the normal attack rules per hit | description verified; the rest **unverified** | T:activeskills `Description`; W:Shield_Crush |
| F10 | The skill cannot be used with no shield worn (`RequiresShield`); the game shows an error line, exact wording **unverified**. Two-handed weapons and bows leave the off hand empty, so they cannot use it | rule verified; wording **unverified** | T:activeskills `ActiveSkillTypes` |

## What to look for in reference pictures
- The swipe: the character pushes the shield forward; three arcs of dust or shock spread outward in front, one
  after another, the later ones larger.
- How far the largest wave goes compared with the character's body (about two to four body lengths) and how wide
  the arcs are.
- Monsters hit twice where two waves overlap (two damage numbers close together).
- The gem's tooltip lines and the skill icon (a shield with rays, red tone).

## Search queries for gameplay screenshots
- `path of exile shield crush gem marauder act 1`
- `poe shield crush three waves gameplay`
- `path of exile shield crush tooltip level 1`
- `path of exile enemy at the gate reward shield crush`
- YouTube: "Path of Exile Shield Crush Marauder Twilight Strand" (right after Hillock's death, the first use).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
