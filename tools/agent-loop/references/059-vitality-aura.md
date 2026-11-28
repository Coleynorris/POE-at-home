# Reference: Vitality and mana reservation (PoE 1)

Status: **verified** (game table and row) or **unverified**. Tables are read with
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value>` (`tools/agent-loop/GAME_DATA.md`). The game data wins
over the wiki (W:Vitality https://www.poewiki.net/wiki/Vitality; W:Reservation https://www.poewiki.net/wiki/Reservation).
Row numbers are the `_row` the lookup prints.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Vitality: Strength (red) gem, active skill `vitality`, effect `Vitality`, cast time 0. Description: "Casts an aura that grants life regeneration to you and your allies." Icon `Art/2DArt/SkillIcons/auraregen.dds`. Skill types: Spell, Area, Buff, HasReservation, TotemCastsAlone, Totemable, Aura, Instant, AreaSpell, CanHaveBlessing, Cooldown. Target: self | verified | T:activeskills r241 (`Id` vitality); T:grantedeffects r1990 |
| F2 | Gem item `Metadata/Items/Gems/SkillGemVitality`, name "Vitality" (the "Royale" copy at r2267 is not used) | verified | T:baseitemtypes r1769 |
| F3 | Gem levels 1..6: player level 10, 13, 17, 21, 25, 29; `ManaReservationFlat` 28, 40, 51, 63, 74, 85; percent and life reservation 0; `Cooldown` 1200 ms, `StoredUses` 1, `CostAmounts` empty (nothing is spent, mana is only reserved); `CostMultiplier` 100 | verified | T:grantedeffectsperlevel r17223..r17228 (`GrantedEffect` Vitality) |
| F4 | `base_life_regeneration_rate_per_minute` 600, 725, 977, 1184, 1370, 1760 (per second 10.0, 12.1, 16.3, 19.7, 22.8, 29.3); `active_skill_base_radius_+` 0..5. Implicit stat `base_deal_no_damage`. That the game shows "10.0 life per second" at level 1 is **unverified** (compare with a tooltip picture; the wiki value is not checked) | table verified; display **unverified** | T:grantedeffectstatsetsperlevel r17066..r17071 (`StatSet` Vitality); T:grantedeffectstatsets r1998 |
| F5 | Tooltip wording of reservation ("Mana Reserved: 28", "Cooldown Time", "Regenerate N Life per second") and line order | **unverified** | W:Vitality; gameplay screenshot |
| F6 | Reservation rules: an aura's reserved mana is taken from the player's unreserved mana; the globe shows the reserved part as a darker/greyed section; current mana can't exceed the unreserved maximum; an aura can't be switched on without enough unreserved mana; switching off releases the mana at once; a flat reservation does not change with maximum mana; taking the gem out of its socket turns the aura off | **unverified** here (wiki and play knowledge) | W:Reservation; gameplay |
| F7 | Reservation-efficiency inputs (`vitality_mana_reservation_efficiency_+%`, `..._-2%_per_1`, `vitality_mana_reservation_+%`) exist: not used | verified (existence) | T:activeskills r241 `Input_StatKeys` |
| F8 | Vitality is in the Marauder's reward list of "The Caged Brute" (`a1q2`) | verified | `resources/quest_rewards.txt` (T:questrewards r159 `Str/Str`) |
| F9 | Auras stay on when changing zone and are off after dying; hits and stuns don't switch them off | **unverified** | W:Aura; gameplay |

## What to look for in reference pictures
- The mana globe with an aura on: the grey or dark band at the top, its height against the globe, and whether it stays put while the
  blue rises and falls under it.
- The aura buff icon at the top left and the skill-bar slot of an aura when on.
- The tooltip of an aura gem: mana reserved, cooldown, requirement and the life regeneration line.
- The refusal message when mana is too low (wording **unverified**).

## Search queries for gameplay screenshots
- `path of exile vitality aura mana reserved screenshot`
- `poe 1 mana globe reserved aura grey`
- `path of exile vitality gem tooltip level 1`
- `path of exile aura skill bar active icon`
- YouTube: "Path of Exile Vitality aura Marauder act 1" (pause on the mana globe before and after switching on).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
