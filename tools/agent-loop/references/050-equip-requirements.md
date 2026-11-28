# Reference: requirements to equip items and use gems in PoE 1

Status of each fact: **verified** (game table and row), **wiki** (poewiki.net, not checked in the tables) or
**unverified**. Tables are dumped under `C:\Projects\poe-extract\out\tables\data`; `lookup.py` reads them
(`tools/agent-loop/GAME_DATA.md`). The game data wins over the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A base item's level requirement is its `DropLevel`: Driftwood Club 1 (baseitemtypes r561), Rusted Sword 1 (r507), Iron Hat 1 (r1013), Plate Vest 1 (r1109), Chain Belt 2 (r899) | verified for the values; "requirement = DropLevel for normal bases" is the wiki's rule | `baseitemtypes` `DropLevel`; W:Item_level, W:Requirements |
| F2 | Attribute requirements of a base come from `componentattributerequirements` (`ReqStr`, `ReqDex`, `ReqInt`): Driftwood Club 14 Str (r657), Rusted Sword 8 Str 8 Dex (r602), Plate Vest 12 Str (r194), Iron Hat 9 Str (r98), Splintered Tower Shield 11 Str (r0). The project's `resources/item_bases.txt` already holds them | verified | `componentattributerequirements`; `resources/item_bases.txt` |
| F3 | In the game a rare or magic item's required level is raised when it has high-level modifiers (about 80 % of the highest modifier level, never below the base's). Left out of the project | **unverified** (from memory of the wiki's Requirements page) | W:Requirements |
| F4 | The tooltip line is "Requires Level 12, 40 Str, 20 Dex" in one line. A part the character does not meet is coloured red (the number, not the word); a met part is the normal grey | wiki / from play, **unverified** in the tables (UI colour, no table) | W:Requirements; screenshots |
| F5 | A skill gem's level requirement is `PlayerLevelReq` of the row of its **current** gem level (T:grantedeffectsperlevel). Heavy Strike `HeavyStrike` levels 1, 2, 3, 4, 5 need player levels 1, 2, 4, 7, 11 (r13218–13222); Molten Strike `MoltenStrike` the same (r15128–15132); `SupportMomentum` the same (r51170–51173) | verified | `grantedeffectsperlevel` `GrantedEffect`, `Level`, `PlayerLevelReq` |
| F6 | A gem's attribute requirement is split between Strength, Dexterity and Intelligence by `StrengthRequirementPercent` / `DexterityRequirementPercent` / `IntelligenceRequirementPercent` of T:skillgems (Heavy Strike r101: 100 / 0 / 0; Molten Strike r242: 100 / 0 / 0; Fireball r0: 0 / 0 / 100). The **size** of the requirement per gem level is not in the dumped tables | shares verified; size **unverified** | `skillgems`; W:Skill_gem |
| F7 | Size used by the project: `base = round(2.7 × (PlayerLevelReq − 1))`, attribute = `percent / 100 × base`. A level 1 gem needs no attribute (matches play memory: a level 1 gem shows only "Requires Level 1"); a level 31 gem comes to about 81, near the roughly 80–85 remembered from play | **unverified** guess (use it, say so, write it in the data file's comment) | project |
| F8 | You cannot equip an item whose level or attributes you do not meet: the game refuses the click and leaves it on the cursor (no error dialog, a short beep-like feedback). The slot's highlight does not show a valid target | wiki / play, **unverified** in writing | W:Requirements |
| F9 | A gem in a socket whose requirement is not met is **inactive**: the skill cannot be used, a support does not link; it still sits in its socket and the tooltip shows the unmet part in red. In the real game a gem you can't use shows greyed on the skill bar | wiki / play, **unverified** in writing | W:Skill_gem |
| F10 | A level or attribute gain (level up, passive point, new gear) makes a gem or item that now fits work at once | play, **unverified** in writing | |
| F11 | Marauder starting attributes: Strength 32, Dexterity 14, Intelligence 14, level 1 (T:characters r0). The Marauder therefore meets the Driftwood Club (14 Str), Plate Vest (12 Str), and any base up to 32 Str; Dexterity bases up to 14 Dex | verified | `characters` r0 (`spec 008-player-base-values`) |

## Worked numbers (the spec's expected values)
- Chain Belt (drop level 2, no attribute): refused at level 1, accepted at level 2.
- Heavy Strike gem level 1…5: player level 1, 2, 4, 7, 11 (table). With F7: Str 0, 3, 8, 16, 27.
  (2.7 × (2−1) = 2.7 → 3; 2.7 × 3 = 8.1 → 8; 2.7 × 6 = 16.2 → 16; 2.7 × 10 = 27.)
- A level 5 Heavy Strike at player level 5: level part unmet (needs 11), Strength 32 ≥ 27 met → switched off until
  player level 11.
- Ruthless Support linked to Heavy Strike: mana 7 × 1.2 = 8.4 shown 8 when on; 7 when off (T:grantedeffectsperlevel
  r51130 for Ruthless, spec 023).

## What to look for in reference pictures
- A red "Requires Level N" or red Strength number in an item tooltip of a character who is too low; the same line
  in the normal colour for an item the character can wear.
- The item sticking to the cursor over the equipment slot with a red frame ("cannot place") and no equip.
- A greyed skill icon on the skill bar for a gem whose requirement is unmet, and the gem's tooltip with a red number.
- A gem's "Requires Level 4, 8 Str" style line, to judge the gem attribute guess: note the gem level, its
  level requirement and the Strength shown.

## Search queries for gameplay screenshots
- `path of exile item tooltip requires level red strength not met`
- `path of exile cannot equip item level requirement red`
- `path of exile skill gem requirements tooltip requires level strength`
- `path of exile gem disabled requirements not met greyed skill`
- poewiki.net pages: `Requirements`, `Item_level`, `Skill_gem`, `Strength`, `Gem_level`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
