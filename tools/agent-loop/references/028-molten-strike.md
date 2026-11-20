# Reference: Molten Strike (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. Tables read from the local install
(`tools/agent-loop/GAME_DATA.md`). Game data beats the wiki. The wiki page is W:Molten_Strike.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Molten Strike is a Strength (red) attack gem of the Marauder's first quest reward list (Enemy at the Gate: Ground Slam, Molten Strike, Shield Crush). Skill id `molten_strike`, display name "Molten Strike", icon `Art/2DArt/SkillIcons/MoltenStrike.dds`. Skill types: Attack, Projectile, Area, Melee, MeleeSingleTarget, Fire, RangedAttack, ProjectilesNotFromUser, Multistrikeable. Weapon restriction: claws, daggers, one- and two-hand swords, axes, maces, sceptres, staves | verified | T:activeskills r453 (`Id` molten_strike, `ActiveSkillTypes`, `WeaponRestriction_ItemClassesKeys`); T:skillgems r242 (from TODO.md R5/F02); reward list T:questrewards r13–15 |
| F2 | Effect `MoltenStrike`: cast time 1000 ms (the attack uses the weapon's time), `StatSet1` `MoltenStrike` | verified | T:grantedeffects r3765 |
| F3 | Constant stats: `skill_physical_damage_%_to_convert_to_fire` = 60; `base_number_of_projectiles` = 4; `active_skill_hit_ailment_damage_with_projectile_+%_final` = −60. So 60 % of the strike's physical damage becomes fire, four balls are thrown, and projectile hits apply ailments with 60 % less damage | verified | T:grantedeffectstatsets r3773 (`ConstantStats`, `ConstantStatsValues` [60, 4, −60]) |
| F4 | Gem levels 1–6: player level needed 1, 2, 4, 7, 11, 16 (levels 7–20: 20, 24, 28, 32, 36, 40, 44, 48, 52, 56, 60, 64, 67, 70); mana cost 6, 6, 6, 6, 6, 7 (level 7–9: 7; 10–13: 8; 14–17: 9; 18–20: 10); attack speed multiplier 0 and cooldown 0 at every level | verified | T:grantedeffectsperlevel r15128–r15147 (`Level`, `PlayerLevelReq`, `CostAmounts`, `AttackSpeedMultiplier`, `Cooldown`) |
| F5 | Damage effectiveness (per mille above the base, by the rule used for Heavy Strike and Ground Slam: 2650 = 126.5 %) for levels 1–6: 2650, 3240, 3890, 4600, 5370, 6200 = 126.5, 132.4, 138.9, 146.0, 153.7, 162.0 % of the weapon's base attack damage. The same numbers appear for the Mercenary copy `MoltenStrikeHolyMercenary` (r14878–r14883), which confirms the series | verified | T:grantedeffectstatsetsperlevel r14998–r15003 (`GemLevel`, `DamageEffectiveness`, `BaseMultiplier`) |
| F6 | What the balls do: the wiki describes the skill as striking, then launching balls of molten magma from the enemies hit, "divided amongst all enemies hit by the strike", which land and deal area attack damage where they land. Whether one ball's hit equals the strike's hit is not in the dumped rows (the `−60` above is an ailment modifier, not a hit modifier) | description text verified (T:activeskills r453 `Description`); ball damage **unverified** | T:activeskills r453; W:Molten_Strike |
| F7 | Ball flight, landing spread, landing time, area radius, how many balls hit one monster: not in the tables. The balls land near the target within a few metres; the area is small (a few metres across). The numbers in the spec (60–140 px spread, ~0.4 s, ~60 px radius) are guesses to be checked against gameplay video | **unverified** | none; check video |
| F8 | The tags shown on the gem in the game: Attack, Projectile, Area, Melee, Fire (the game shows the gem's own tag list, order as in the gem's tooltip). The `Projectile` tag makes projectile supports (e.g. Multiple Projectiles) work on it: in the game, extra projectiles add balls. Not needed in this item | tag set verified from the skill types; the tooltip order **unverified** | T:activeskills r453; W:Molten_Strike |
| F9 | Rounding: a mana cost of 6 at levels 1–5 and 7 at level 6 is shown as is; a cost with a support's multiplier (e.g. ×120 %) is rounded as for the other gems already in the game | existing rule | `GemType.getManaCost`, TODO C05 |
| F10 | Resistances: fire damage is lowered by the target's fire resistance (50 % resistance halves it). The Drowned zombies of the Twilight Strand have no resistance in this build; see `monsterresistances` (dumped 2026-11-19) for the real values, not needed here | rule from W:Resistance, **unverified** for the Drowned | W:Resistance |

## What to look for in reference pictures
- The moment of the strike: the weapon's swing with a fire glow, and the balls leaving the struck monster
  (they rise and land in an arc, not along the ground).
- Where the balls land compared with the pack (around the struck monster, mostly within two body lengths) and the
  size of the fire burst when they land.
- Whether a lone monster is hit by its own balls (the wiki says the balls land around the target).
- The skill icon (an orange sword wreathed in molten drops) and the gem's tooltip lines.

## Search queries for gameplay screenshots
- `path of exile molten strike act 1 marauder`
- `poe molten strike balls landing area gameplay`
- `path of exile molten strike gem tooltip`
- `path of exile enemy at the gate reward molten strike`
- YouTube: "Path of Exile Molten Strike Marauder Twilight Strand" (look just after Hillock's death, when it is
  first used).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
