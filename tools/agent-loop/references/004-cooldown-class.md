# Reference: cooldowns and timers (PoE 1)

Tables were dumped from the local install (see `tools/agent-loop/GAME_DATA.md`); the game data
wins over the wiki. Anything marked **unverified** was not confirmed.

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A skill's cooldown is in milliseconds in `GrantedEffectsPerLevel.Cooldown` (0 = none). Example: Frostblink level 1 has `Cooldown` 3000 (3 s), `StoredUses` 1, `CooldownGroup` 9, mana cost 12 | verified | `grantedeffectsperlevel` row 62281 (`GrantedEffect` Frostblink, `Level` 1): `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py grantedeffectsperlevel GrantedEffect==Frostblink --limit 1` |
| F2 | Stored uses: a skill with `StoredUses` N can be used N times before waiting; one use is regained each time the cooldown finishes | column verified; the recharge rule is **unverified** (check https://www.poewiki.net/wiki/Cooldown_recovery_rate) | `grantedeffectsperlevel.StoredUses` |
| F3 | Flask recovery runs over `RecoveryTime` in tenths of a second: Small Life Flask `LifePerUse` 70, `RecoveryTime` 30 (3 s). The project's flask already matches | verified | `flasks` row 0 (`FlaskLife1`) |
| F4 | Monster attack time is `MonsterVarieties.AttackSpeed` in ms (Drowned 2400); the project's rest between swings is its own estimate | value verified; the project's formula is an estimate | `monstervarieties` `ZombieDrownedStrand1` |
| F5 | The project runs 60 updates per second, so 1 s = 60 updates and `Cooldown.seconds(1.65)` = 99 | verified (code) | `src/Engine/GameTime.java` (`FPS_TARGET`) |
| F6 | Cooldown recovery rate and cast speed modify cooldowns in PoE 1 | **unverified**, out of scope here | wiki |

## What to look for in screenshots
This is a logic feature: the screenshot only proves that nothing visible changed. The
level-up message ("You have reached level N!") shows for about 4 s. Compare it with a picture
from the previous build and read the numbers in `notes.txt` instead.

## Search queries (only for a later cooldown display, not needed now)
- `path of exile frostblink cooldown screenshot`
- `path of exile skill cooldown overlay on skill icon`
