# Reference: the character panel's Offence and Defence tabs in PoE 1

Status of each fact: **verified** (game table and row), **wiki** (poewiki.net, not checked in the tables) or
**unverified**. Tables are dumped under `C:\Projects\poe-extract\out\tables\data` (`characterpaneltabs` and
`characterpanelstats` were dumped on 2026-11-27 for this item); `lookup.py` reads them
(`tools/agent-loop/GAME_DATA.md`). The game data wins over the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The panel has tabs; the table lists six: Offence (r0), Defence (r1), Misc (r2), Charges (r3), Summary (r4) and GamepadResistances (r5, "Resistances"). Each stat row points to one tab. The plan's scope takes Offence and Defence | verified | `characterpaneltabs` r0–5 (`Id`, `Text`) |
| F2 | The game remembers the last tab you used and opens on it. The default tab on a new character is **unverified** (the project opens on Defence; an allowed difference) | wiki / play, **unverified** | W:Character |
| F3 | Rows used (`characterpanelstats`, `Id` → `Text`, tab): Offence: `DPS` r10 "Damage per Second", `DamagePerUse` r11 "Damage per Use", `MH_HitChance` r12 "Main Hand Chance to Hit", `APS` r16 "Attacks per Second", `MH_PhysicalDamage` r19 "Main Hand Physical Damage", `MH_Accuracy` r24 "Main Hand Accuracy Rating", `MH_CritChance` r26 "Main Hand Critical Strike Chance", `MH_CritMulti` r27 "Main Hand Critical Strike Multiplier". Defence: `Life` r0 "Life" and `Mana` r1 "Mana" (tab `Summary` in the table; the game shows them at the top of Defence too, **unverified**; the project shows them in Defence), `Armour` r161 "Armour", `ArmourEstimateReduction` r164 "Estimated Physical Damage reduction", `Evasion` r167 "Evasion Rating", `EvadeChance` r168 "Estimated chance to Evade Attacks", `FireResist` r180 "Fire Resistance", `ColdResist` r182 "Cold Resistance", `LightningResist` r184 "Lightning Resistance", `ChaosResist` r186 "Chaos Resistance". The agent re-checks the row numbers with `lookup.py characterpanelstats Id==<Id>` | verified for the ids and texts (rows from the 2026-11-27 dump); the tab of Life and Mana is Summary | `characterpanelstats` |
| F4 | Formulas: *Damage per Use* is the average hit damage times the critical factor; *DPS* = damage per use × attacks per second; hit chance is not in DPS (the panel lists it separately); the table's own stat for DPS is `hundred_times_damage_per_second` (the game stores it times 100). *Chance to Hit* is shown against a monster of the player's own level (monster evasion from the level table; the project uses R1's `Evasion` column). The estimated physical reduction is `armour / (armour + 5 × hit)` for a stated hit, capped at 90 %; which hit the game uses is **unverified** (W:Armour says the panel's estimate uses a hit of the area's monster level, the project uses the normal Drowned's average hit at the area level). *Estimated chance to Evade* is 1 − the monster's chance to hit, from the monster's accuracy at the area level (R1 `Accuracy` column), at most 95 % because a monster always has 5 % | formula verified from spec 015 (R2); "which hit / which monster level" **unverified** | W:Armour, W:Evasion, W:Accuracy; `defaultmonsterstats` |
| F5 | Formats, from play: DPS and damage per use with one decimal ("34.4"), attacks per second with two ("1.45"), chance to hit and reductions as whole percents ("95%"), critical chance with two decimals ("5.00%"), critical multiplier "+150%", resistances as whole percents with the maximum in brackets only when it differs from 75 %. The table's `CharacterPanelDescriptionModesKey` of a row gives its mode (`FlatValue`, percentage and so on); the agent reads it for each used row | **unverified** from memory of screenshots; modes verified per row | `characterpanelstats` `CharacterPanelDescriptionModesKey`; screenshots |
| F6 | UI art: `CharacterPanelBackdrop` 969×323 (already used as the sheet), `PanelTitleBar`, `PanelFrameBottom` (used now), `InventoryTabSelected` 186×46 and `CosmeticsTabSelected` 186×46 (a lit tab piece; no unlit piece found by `--find` with those words, so the dim tab is the same piece darkened), `BuySellTabActive…` 83×61 (the vendor's tabs), `ScrollbarTrack`/`ScrollbarThumb…` 47 px wide (not needed). The real game's Offence/Defence tab strip uses its own pieces that were not found by name: the agent runs `cut_ui_piece.py --find "(Tab|Panel)"` and takes what fits, else draws the tabs with the UI kit's button pieces (spec 020) | verified for the names and sizes | `uiimages1.txt` via `cut_ui_piece.py --find` |
| F7 | Colours, from play: resistance values are white at normal, red when below 0, blue when above the maximum; element names are coloured (fire red, cold blue, lightning yellow, chaos violet). The panel's stat labels are light grey, the values white | **unverified** | screenshots |
| F8 | Marauder at level 1 (T:characters r0): Strength 32, Dexterity 14, Intelligence 14, life 38, mana 34, unarmed 2–8 damage at 833 ms; Driftwood Club 6–8 damage, 690 ms (1.45 attacks per second), critical 5 %, reach 11 (T:weapontypes r173, spec 008). Strength adds life and melee physical damage, Dexterity adds accuracy and evasion, Intelligence adds mana (W:Strength, W:Dexterity, W:Intelligence: +0.5 life, +2 % melee physical damage per 10; +2 accuracy and +2 % evasion rating per point; +0.5 mana, **wiki, not checked in the tables**) | verified for the table numbers; per-attribute bonuses wiki | `characters`, `weapontypes`; W:Attribute |
| F9 | Level table values used for the monster estimates (R1 in TODO.md, `defaultmonsterstats` rows 0 and 4): level 1 damage 4.99, evasion 67, accuracy 14; level 5 damage 7.5, evasion 144, accuracy 17. The Drowned's damage is 90 % of the level's (B01), so its average hit is 4.49 at level 1 and 6.75 at level 5 | verified | `defaultmonsterstats` r0, r4; `monstervarieties` r1219 |

## Worked numbers (the spec's expected values)
- Club attacks per second 1000 / 690 = 1.449 → "1.45". With Heavy Strike's −15 % attack speed (T:grantedeffectsperlevel
  r13218): 1.449 × 0.85 = 1.232 → "1.23".
- Critical factor with 5 % chance and a 150 % multiplier: 1 + 0.05 × (1.5 − 1) = 1.025.
- Damage per use of the club at an average of 7 with no bonus: 7 × 1.025 = 7.175 → "7.2"; DPS 7.175 × 1.449 = 10.40
  → "10.4". The real Marauder gets more from Strength (+2 % melee physical per 10 Strength: +6 % at 32), so the
  agent's logged arithmetic uses the actual `Stats` values.
- Plate Vest armour 27, level 1 normal Drowned: hit 4.99 × 0.90 = 4.49; reduction 27 / (27 + 5 × 4.49) = 27 / 49.45 =
  54.6 % → "55%".
- Level 1 monster: chance to hit a 0-evasion-bonus player: `1.25 × 14 / (14 + (E / 5)^0.9)` clamp 5–100 % (W:Accuracy,
  spec 015). The Evade chance is one minus that.

## What to look for in reference pictures
- The character panel (key C) with a title "Character", the class art header, the three attribute orbs, and under it
  the tab strip with **Offence** and **Defence** (and Misc, Charges, Summary in the real game: left out here).
- The two-column list: label on the left, value on the right, one line per stat, element names coloured for
  resistances, "5.00%" and "+150%" styles on the critical lines.
- A low-level character: resistances at 0 % and the evade/armour lines small; a geared Act 1 character with a few
  resistances above 0 and the maximum shown as "75%".
- The format of the estimated reduction ("Estimated Physical Damage reduction: 12%") and of the DPS line.

## Search queries for gameplay screenshots
- `path of exile character panel offence defence tabs screenshot`
- `path of exile character screen stats attacks per second damage per second chance to hit`
- `path of exile estimated physical damage reduction armour character panel`
- `path of exile resistances character panel 75% fire cold lightning chaos`
- poewiki.net pages: `Character`, `Armour`, `Evasion`, `Accuracy`, `Resistance`, `Damage_per_second`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
