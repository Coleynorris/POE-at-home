# Reference: talking to an NPC in PoE 1 (option list, speech panel)

Status per row: **verified** (game data / atlas index on this PC) or **unverified**. The game data wins over
the wiki. A real vendor window picture: `C:\Projects\poe-extract\tarkleigh_shop.png`.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Tarkleigh = `Metadata/NPC/Act1/Tarkleigh`, shop set `A1_Weapons` (Act 6 has a second Tarkleigh, r190) | verified | `lookup.py npcs Name=Tarkleigh` (T:npcs r0, r190) |
| F2 | One option per T:npctalk row: `DialogueOption` (title), `Category` (`Gossip`, `Quests`, `QuestReward`, `BuyItems`, `SellItems`, `IdentifyItems`, `RespecPassivePointsForGold`), `NPCKey`; the same title can appear in several rows (one per quest state) | verified | `lookup.py npctalk --cols DialogueOption,Category,NPCKey` |
| F3 | Tarkleigh's rows in table order: Introduction (x2), Hillock Reward, Brutus (x2), Brutus Reward, Lioneye's Watch, Drowned Dead, Merveil, Rhoas, Cannibals, Bestel, Nessa, Glyph Wall, Strange Glyphs, Dweller of the Deep, ..., Purchase Items (BuyItems), Sell Items (SellItems). Nessa also has Identify Items; Bestel has Gamble for Items and Respecialisation | verified | same query |
| F4 | Texts, T:npctextaudio `Text` by `Id`: r20 `TarkleighHillockReward` (two paragraphs, second starts "Here, got something for you."), r21 `TarkleighIntroduction` (first paragraph only), r22 `TarkleighBrutusQuest`, r24 `TarkleighOnTown` | verified | `lookup.py npctextaudio Id=Tarkleigh` |
| F5 | UI art, plain (1920×1080) sizes: `NPCMenuBar` 396×71, `NPCMenuBarWide` 642×71, `NPCMenuBarLeft/Middle/Right` 120×68 / 70×68 / 120×68, `NPCSpeechBar` 751×71, `NPCTextFade` 688×64, `NPCDivider` 257×4. Ignore the `4K/` copies | verified | `cut_ui_piece.py --find "NPC"` |
| F6 | The `NPCWindow/Dialogue…` pieces (header name, banners, portraits) belong to the vendor / portrait window, not to this item | verified (names) | same query |
| F7 | Clicking an NPC walks the character to them, then opens the window; it closes when you walk far away, press Escape or choose "Goodbye" | from play, **unverified** in writing | gameplay; W:Non-player_character |
| F8 | List order: quest reward and quest options on top (gold marker), then dialogue topics, then trade entries, exit last | from play, **unverified** exact order | gameplay |
| F9 | Position and scale of the list (centred, top about y = 150) | **unverified** | TODO D02 |
| F10 | Talk range (~150 px here) and close distance (~400 px) | **unverified** | gameplay |

## What to look for in reference pictures
- The list: dark stone bars with gold edges stacked under the NPC's name at the top centre, the world visible
  around; a hovered bar is brighter; quest rows have a small gold marker.
- The speech panel: a wide title bar, light grey wrapped text fading at the edges, an exit option under it.
- The name label over an NPC in town: white text, brighter when hovered.

## Search queries for gameplay screenshots
- `path of exile Tarkleigh dialogue Lioneye's Watch screenshot`
- `path of exile act 1 Nessa talk options quest reward screenshot`
- `poe 1 npc dialogue window options list Goodbye`
- `path of exile Bestel Respecialisation Gamble for Items menu`
