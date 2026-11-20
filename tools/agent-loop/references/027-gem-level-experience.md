# Reference: gem level, gem experience and the level-up button (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. Tables read from the local install
(`tools/agent-loop/GAME_DATA.md`, dump of 2026-11-19). Game data beats the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A skill gem has a level from 1 up; each gem names an experience type (Heavy Strike: `GemProgression1`). Total experience needed to reach level 2..12 on `GemProgression1`: 70, 378, 1 932, 8 599, 34 646, 84 371, 180 085, 349 680, 633 439, 1 087 435, 1 790 563 (level 1 = 0) | verified | T:itemexperienceperlevel r0–r11 (`ItemExperienceType`, `ItemCurrentLevel`, `Experience`); `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py itemexperienceperlevel "ItemExperienceType==GemProgression1"` |
| F2 | A socketed gem gets a share of the experience the player earns: 10 % of the experience from kills, for gems in equipped items. Gems not in equipment get nothing | wiki says so; the share itself is **unverified** (not in the tables) | W:Skill_gem (section Experience) |
| F3 | A gem levels up by player action: when its experience reaches the next total **and** the player's level is at least the next level's requirement, a "+" button appears for it; clicking raises its level by 1. Experience is kept (the excess counts toward the next level) | behaviour from play, **unverified** in writing here | W:Skill_gem |
| F4 | Per-level numbers of Heavy Strike (`GrantedEffects` `HeavyStrike`): player level needed for gem levels 1–6 = 1, 2, 4, 7, 11, 16; mana cost 7, 7, 7, 7, 7, 8; attack speed multiplier −15 % at all of them. Damage effectiveness (`DamageEffectiveness`, per mille of the weapon's base damage) for levels 1–6: 12 430, 13 410, 14 490, 15 650, 16 930, 18 310 | verified | T:grantedeffectsperlevel r13218–r13223 (`Level`, `PlayerLevelReq`, `CostAmounts`, `AttackSpeedMultiplier`); T:grantedeffectstatsetsperlevel rows with `StatSet` `HeavyStrike` (`GemLevel`, `DamageEffectiveness`) |
| F4b | The project's `GemType.HEAVY_STRIKE` holds 224.3 as the damage effectiveness: that is 100 + the table's 124.3, so level N should be 100 + `DamageEffectiveness`/100 of level N (**unverified** reading: check by the damage the code already computes at level 1) | unverified | `src/Exile/GemType.java` |
| F5 | The gem's tooltip shows "Level: N", its requirements ("Requires Level N", red when not met) and an experience line "Experience: have/next". The exact text and order of those lines is **unverified** | unverified | W:Skill_gem, gameplay pictures |
| F6 | Art: `GemLevelupBackground` 60×100, `GemLevelupButtonNormal` / `GemLevelupButtonHover` 46×45 (1080p atlas, `InGame/12.dds` and `InGame/16.dds`; the `4K/` copies are 81×135 and 62×61: ignore). Also `GemLevelupAllButton…`, `GemLevelupLockedButton…` (46×45), `GemLevelupAllWideButton…` (100×45), not needed here. `GemLevelupButtonNormal/Hover` are already cut into `resources/poe/ui/hud/` and the HUD uses them for the passive points button. Screen position at the right edge, entries stacked upward from about (1850, 760) | art names and sizes verified (`cut_ui_piece.py --find "GemLevelup"`); position **unverified** | `out/ui/uiimages1.txt` |
| F7 | Player experience: level 2 needs 525 total, 3 needs 1 760, 4 needs 3 781, 5 needs 7 184 (`experiencelevels` rows 1–4; the game's own file `resources/tree/experience.txt`). So 700 experience makes a level 2 player, 10 % of it = 70 = exactly the gem's level 2 total | verified | TODO.md R1 table, `Experience.forLevel` |

## What to look for in reference pictures
- Where the "+" entry sits at the right of the screen (its distance from the right edge and from the bottom
  of the screen, above the buff and minimap area) and how several entries stack.
- Whether the gem's picture is drawn inside the button or beside it, and how the glow looks on hover.
- The gem tooltip: the position of the "Level" line, the experience line and the red requirement line.
- What a gem with enough experience but too low a player level looks like (the real game shows no button).

## Search queries for gameplay screenshots
- `path of exile gem level up button right side screen`
- `path of exile gem leveling plus button screenshot`
- `poe 1 skill gem experience bar tooltip`
- `path of exile gem requires level red tooltip`
- YouTube: "Path of Exile act 1 gem level up" (pause just after the first kills).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
