# Reference: the Dying Exile and the Hungry Corpse (The Twilight Strand, PoE 1)

Status per row: **verified** (game data on this PC) or **unverified**. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Dying Exile = `Metadata/NPC/Act1/WoundedExile`, name "Dying Exile" | verified | `lookup.py npcs Id=WoundedExile` (T:npcs r6) |
| F2 | His talk rows: r173 `Exiled` (Gossip, script `TalkToWoundedExile(8.2, 22.8)`, no text, set by the bandit vote flag: not used), r174 `_no_weapon_` (text key `WoundedExileBeachNoWeapon`, script `FinishNPCChat()`, flag `TalkedToWoundedExile`), r175 `_have_weapon1_` (`WoundedExileBeachWeapon`, script `FinishNPCChat(); Transition();`), r176 `_have_weapon2_` (`WoundedExileBeachWeaponCont`, same script) | verified | `lookup.py npctalk NPCKey=WoundedExile` |
| F3 | No weapon text (T:npctextaudio `WoundedExileBeachNoWeapon`): "You and I, we're the only ones that made it to shore... Alive, anyway.\r\n\r\nThis place is crawling with criminals. Find something you can defend yourself with." | verified | `lookup.py npctextaudio Id==WoundedExileBeachNoWeapon` |
| F4 | Weapon text 1 (r154 `WoundedExileBeachWeapon`): "...Looks like you found something you can defend yourself with. Good, this place is crawling with criminals. There's smoke rising just east of here. Could be worth checking if there's-" (cut off); text 2 (r155 `WoundedExileBeachWeaponCont`): "That'll do for now. I thought I saw some smoke rising just north of here. Could be worth checking if-" (cut off too) | verified | `lookup.py npctextaudio Id=WoundedExile` |
| F5 | The `Transition()` in the scripts of r175/r176 is the scripted event that ends the talk (the corpse); its code is not in the tables | verified (names), behaviour **unverified** | T:npctalk `Script` |
| F6 | Hungry Corpse = `Metadata/Monsters/Zombies/ZombieBite`: life ×72 %, damage ×90 %, experience ×90 %, attack 2400 ms, speed 8, `MaximumAttackDistance` 8, type `ZombieTutorial` (T:monstertypes r92: damage spread 30, armour 0, evasion 0), model `Metadata/Monsters/Zombies/Drowned/Bite.ao` (the Drowned's animations) | verified | `lookup.py monstervarieties Id==Metadata/Monsters/Zombies/ZombieBite`; `lookup.py monstertypes Id==ZombieTutorial` |
| F7 | At level 1 (`defaultmonsterstats` row 0: life 22, damage 4.99, experience 20): life 15.84 → 16, hit 4.49 ± 30 % = 3.1–5.8, experience 18 | verified (arithmetic of R1) | TODO rule R1 |
| F8 | The Marauder's start skill gem is Heavy Strike (T:characters r0 `StartSkillGem` → T:skillgems r101); level 1: 7 mana, attack speed −15 % (T:grantedeffectsperlevel r13218) | verified | TODO C04 |
| F9 | In the real game the exile gives the weapon prompt, you pick up the class weapon, then he speaks again and is killed by a zombie, which drops the skill gem | from play and W:The_Twilight_Strand_(Act_1), **unverified** exact timing | poewiki.net |
| F10 | The corpse rises from the ground next to him; its emerge animation is in the Drowned's set but not rendered here | **unverified** | gameplay |

## What to look for in reference pictures
- The exile: a man lying on the sand next to the start, with his name in white over him.
- The speech window of D02 (title bar, wrapped grey text) with his text; the world visible behind.
- The corpse: the grey Drowned figure standing at the exile's side; the dead exile is flat, no label.
- The gem: a small label "Heavy Strike" in the ground-item style on the sand, a red-socket gem.

## Search queries for gameplay screenshots
- `path of exile twilight strand dying exile zombie kills him gem drop`
- `path of exile act 1 start hungry corpse drops skill gem screenshot`
- `poe 1 wounded exile beach "find something you can defend yourself with"`
- `poewiki The Twilight Strand Act 1 dying exile`
