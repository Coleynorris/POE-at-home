# Reference: Burning Arrow in PoE 1 (bow shot, fire arrow, ignite, bow rule)

Status: **verified** = read from the game's tables on this PC; **unverified** otherwise. Game data wins over the
wiki (`tools/agent-loop/GAME_DATA.md`). Lookups: `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table>
<col>==<value>` (`_row` cannot be used as a filter; some tables print `_row: null`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Burning Arrow is the active skill `burning_arrow`: "Fires a burning arrow that deals fire damage and has a chance to ignite." Types Attack, RangedAttack, Projectile, ProjectilesFromUser, Fire; **weapon restriction: item class Bow**; icon `Art/2DArt/SkillIcons/firearrow.dds`; manually cast | verified | T:activeskills r254 (`Id==burning_arrow`) |
| F2 | Granted effect `BurningArrow`: cast time 1000, implicit stat `skill_can_fire_arrows`, stat set `BurningArrow`; constant stats `base_chance_to_ignite_%` = **25** and `skill_physical_damage_%_to_convert_to_fire` = **100** | verified | T:grantedeffects r2057 (`Id==BurningArrow`), T:grantedeffectstatsets r2065 |
| F3 | Level 1: player level 1, mana cost **8**, attack speed **−30 %** (more time per shot); the six levels are in the project's `resources/gem_levels.txt` (rows `active BURNING_ARROW`) | verified | T:grantedeffectsperlevel r18238 (`CostAmounts [8]`, `AttackSpeedMultiplier -30`) |
| F4 | Level 1 per-level statset: `BaseMultiplier` 18000, `DamageEffectiveness` 18000, `AttackCritChance` 0 (level 2: 18740, level 3: 19470). The project reads Heavy Strike's 12430 as 224.3 % (100 % + value/100); the same reading gives **280 %** for Burning Arrow level 1. Whether it is the right reading is **unverified**; compare with W:Burning_Arrow "damage effectiveness" at level 1 and note a mismatch | numbers verified; reading **unverified** | T:grantedeffectstatsetsperlevel r18081–r18083 (`StatSet==BurningArrow`) |
| F5 | Crude Bow (`Bow1`): physical damage **5–13**, `Speed` **714** ms per shot, critical 500 (5 %), `RangeMax` 120, two-handed. With −30 % attack speed: 714 / 0.70 = **1020 ms** per shot at level 1 (the same arithmetic the project does for Heavy Strike: 690 ms club, −15 % → 812 ms) | verified | T:weapontypes r229 (`Bow1`) |
| F6 | The effect files: the arrow `Metadata/Effects/Spells/firearrow/rig.ao` (miscanimated `BurningArrow`, r111); the muzzle flash `Metadata/Effects/Spells/base_arrow_surges/fire/fire_flash.ao` (`BurningArrowMuzzleFlash`, r3661) and the surge `fire_surge.ao` (r3660, not used); the burn on the target `Metadata/Effects/Spells/firearrow_02/burning_debuff.ao` (`BurningArrowAttachedArrow`, r3633). The folder `firearrow_02/` also holds `burning_arrow.ao`, `burning_arrow_stuck.ao`, `burning_arrow_rear_origin.ao`, `burning_arrow_bounce.ao` and two `fxgraph` files (they are the arrow's later versions: what the game really plays for the arrow, `firearrow/rig.ao` or `firearrow_02/burning_arrow.ao`, is **unverified**: the implementer exports both and logs what each contains, then plays the one with drawable emitters) | file names verified; which one the skill plays **unverified** | `lookup.py miscanimated Id=BurningArrow`; `C:\Projects\poe-extract\out\all_files.txt` |
| F7 | Ignite: the damage of the hit that ignites (fire part) is dealt over time. PoE 1's base: **90 % of the ignite-causing hit's fire damage per second, for 4 s** (so 360 % of the hit in all); the strongest ignite stays, weaker ones do not stack. Bleed in the same wiki uses 70 %/s for 5 s (the project's `Monster.BLEED_*`), which is why 90 %/4 s is the expected figure. No number for it is in the dumped tables (`buffdefinitions` r0 `ignited` has only the text "You're on fire"; `gameconstants` holds nothing for ignite) | **unverified** (wiki; check with `tools/agent-loop/web-cache.py` on W:Ignite and note a mismatch) | W:Ignite |
| F8 | Chance to ignite is rolled on every hit; the ignite only counts if the hit does fire damage (here 100 % converted) | wiki | W:Ignite, W:Burning_Arrow |
| F9 | Hit chance, miss and stun follow the project's rule R2 (TODO.md); fire resistance of an Act 1 normal monster: look it up (`monsterresistances`) and log it. Normal Drowned of the Strand: expected 0 % (**unverified**) | **unverified** | T:monsterresistances |
| F10 | The Ranger's model `art/models/characters/hunter/hunter.sm`, animations in `hunter/rig.ast`. A bow-attack animation name is **not checked**: list the names with `ast_tracks.py` and pick the one that is a bow shot; the Marauder's/Witch's list had `attack1_unarmed` etc. | **unverified** | `C:\Projects\poe-extract\scripts\ast_tracks.py` |
| F11 | Arrow speed and range are not in the tables. The build uses the Fireball's range (1100 px) and 18 px per update (1080 px/s) for an arrow; the in-game arrow looks roughly twice as fast as a Fireball (13 px per update) | **unverified** | build constants (`SkillEffects.PROJECTILE_SPEED` = 13 for the Fireball) |

## Worked numbers for the limits in the spec
- Attack time (AC3): 714 / (1 − 0.30) = 1020 ms; the allowance of 20 ms covers the project's update rounding
  (60 updates per second = 16.7 ms steps).
- Mana (AC3): 8 × 1.10 = 8.8 with Momentum Support (T:grantedeffectsperlevel `SupportMomentum` r51170, cost multiplier 110).
- Damage (AC4): bow 5–13 × 2.8 (reading of F4) = 14–36.4 physical, all converted to fire; then × (1 − fire resistance).
  The test logs the formula and the measured values and compares them with each other, so a different reading of F4
  changes the number but not the check.
- Ignite (AC5): ignite per second = 0.9 × hit; over 4 s = 3.6 × hit; the allowance of 5 % covers rounding of the
  number per tick. A level 5 rare Drowned has about 42 × 1.08 × 4.90 = 222 life (R1). The largest hit (36.4) plus its
  ignite (3.6 × 36.4 = 131) is 167 < 222, so it survives the whole check; a magic Drowned (112 life) would not.
- Ignite share (AC5): 1 000 trials at 25 %: standard deviation sqrt(0.25 × 0.75 / 1000) = 1.4 points; the limit of 5
  points is 3.6 standard deviations. Miss share (AC4) limit 3 points: at the R2 hit chance (level 1 player accuracy vs
  evasion 67) the deviation is at most 1.6 points over 1 000 shots, so 3 points is about 2 deviations at worst; the
  scenario fixes the random seed so it is not a flaky test.
- Flight time (AC7): 400 px / 18 px per update = 22.2 updates (the allowance ±3 covers the spawn offset).
- Frame time (AC10): no particle count limit is asserted, because the emitter rates and lifetimes of the three files
  were **not read** by the planner; the limit that matters is the 16.7 ms average and 50 ms peak, the same as for specs
  087 to 097 with three burn effects and one flying arrow at a time.

## What to look for in reference pictures
- **The arrow**: a long arrow with a bright orange-yellow flame head and a short fiery trail, flying straight; on impact
  a small burst of sparks and a brief flash.
- **Ignite on the target**: flames licking up the monster's body for 4 s, the monster's number in orange each second.
- **The bow-shot pose**: the player draws and releases; the arrow appears at the release frame. A muzzle flash appears
  at the bow at the instant of release.
- **Tooltip** (spec 099 already built it): "Attack, Projectile, Fire, Bow".
- **Missing bow**: the game's own line when a skill needs a weapon you don't hold is "Requires a Bow" (**unverified**
  wording; compare with the existing "Requires a Shield" wording the build uses).

## Search queries for gameplay screenshots
- `path of exile burning arrow ranger twilight strand crude bow`
- `path of exile burning arrow ignite effect`
- `poewiki Burning Arrow`, `poewiki Ignite`, `poewiki Crude Bow`
- YouTube: "Path of Exile Ranger league start Burning Arrow Twilight Strand" with
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`.
