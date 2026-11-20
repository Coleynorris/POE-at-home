# Reference: flask charges by monster rarity and the Act 1 flasks (PoE 1)

**verified** = from the installed game's files (`tools/agent-loop/GAME_DATA.md`); **unverified** = not
found there. The game data wins over the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A kill gives every flask charges by the killed monster's rarity: normal 1, magic 3.5, rare 6, unique 11. Parts of a charge are kept but only whole charges show. Entering a town refills all flasks | wiki; **unverified** in the data (no table holds the amounts) | https://www.poewiki.net/wiki/Flask |
| F2 | Flask numbers (`flasks` table `LifePerUse`, `ManaPerUse`, `RecoveryTime` in tenths of a second; `componentcharges` `MaxCharges`, `PerCharge`) — Small Life r0: 70 life, 3.0 s, 21 charges, 7 per use; Medium Life r1: 150, 3.5 s, 28, 8; Large Life r2: 250, 3.5 s, 30, 9; Small Mana r15: 50 mana, 3.0 s, 24, 6; Medium Mana r16: 70, 3.5 s, 30, 7; Large Mana r17: 90, 4.0 s, 35, 8; Quicksilver r38: no life/mana, buff `flask_utility_sprint` value 40 (% increased movement speed), `RecoveryTime` 60 = 6.0 s, 60 charges, 30 per use | verified | `lookup.py flasks Id==...` (`BaseItemTypesKey` r0–2, r15–17, r38); `lookup.py componentcharges` same rows |
| F2b | Rows 12–14 (`...Royale`) and the `RecoveryTime2` / `MaxCharges2` columns are a second set of values (royale/hard mode): ignore them. `RecoveryTime2` of the Quicksilver is 20 (2.0 s) — not used | verified (columns seen) | same tables |
| F3 | Inventory pictures: `baseitemtypes` `ItemVisualIdentity` → `itemvisualidentity` `DDSFile`; Quicksilver Flask (`Metadata/Items/Flasks/FlaskUtility6`, drop level 4, 1×2) = `FlaskUtilitySprint` → `Art/2DItems/Flasks/sprint.dds`. Others: look up `FlaskLife2/3`, `FlaskMana2/3` the same way | verified for Quicksilver; others to look up | `lookup.py baseitemtypes Id==...`, `lookup.py itemvisualidentity Id==...` |
| F4 | Flask tooltip layout: name (in the rarity colour), then for life/mana flasks "Recovers N Life over X Seconds", for the Quicksilver "Lasts 6.00 Seconds" and "40% increased Movement Speed" in blue; then "Consumes N of M Charges on use" and "Currently has K Charges"; then the requirement/flavour text | wiki and play memory; **unverified** exact wording and order | https://www.poewiki.net/wiki/Quicksilver_Flask |
| F5 | A flask can't be drunk again while its effect runs (the recovery lock) in this build; in the real game life/mana flasks can be re-used when charges allow, with the effect continuing. Keep the project's rule | project behaviour, **unverified** in PoE | `Player.useFlask` |
| F6 | The buff icon and the speed effect of the Quicksilver Flask are TODO B09 | project decision | TODO.md |

## What to look for in reference pictures
- The Quicksilver Flask picture (a blue-silver bottle) and its tooltip: name, effect lines, charges lines.
- The five flask slots at the bottom left; how the liquid level drops after a drink and rises with kills.
- That a rare or unique kill fills a flask visibly more than a normal one (the liquid jump).

## Search queries for gameplay screenshots
- `path of exile quicksilver flask tooltip`
- `path of exile flask charges gained per kill rare monster`
- `poe 1 act 1 flasks small life flask medium life flask inventory`
- `poewiki flask charges gained monster rarity`

## Found references (reviewers add URLs here)
- (none yet)
