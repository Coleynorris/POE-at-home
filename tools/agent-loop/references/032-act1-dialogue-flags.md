# Reference: NPC dialogue options and the quest flags that show them (PoE 1, Act 1)

Status: **verified** = read from the dumped tables on this PC (`C:\Projects\poe-extract\out\tables\data`,
`tools/agent-loop/GAME_DATA.md`); **unverified** = inferred or not found. Game data wins over the wiki.

Commands used (read-only):
```
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py npctalk --cols DialogueOption,QuestFlag1,QuestFlag2,QuestFlag3,QuestFlag4,QuestFlag5,Category,NPCTextAudioKeys,NPCKey --limit 200
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py npctalk "DialogueOption=^(Hillock Reward|Introduction|Brutus)$" --cols ...
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py npctextaudio Id==TarkleighIntroduction
python -X utf8 C:/Projects/poe-extract/scripts/lookup.py npcs
```

## What the flag columns mean (T:npctalk)
| Column | Reading | Status | Evidence |
|---|---|---|---|
| `QuestFlag1` | flags that must **all** be set for the option to show; empty = no condition | inferred from rows, **unverified** in writing | Nessa "Brutus" r10: `Visited-1_7`; Tarkleigh "Hillock Reward" r25: `a1q1-KilledHillock`; Tarkleigh "Introduction" r24: `a1q1-QuestRewardTaken` |
| `QuestFlag2` | flags of which **none** may be set (the option is hidden once one is) | inferred, **unverified** in writing | r23 (the first "Introduction") has `a1q1-QuestRewardTaken` here and r24 has it in `QuestFlag1`: the two rows swap exactly when the reward is taken. r25 hides on `a1q1-QuestRewardTaken` |
| `QuestFlag3` | flags **set when the option is read** | inferred, **unverified** | r23 sets `TarkleighIntroduced`; r0 `NessaIntroduced`; r58 `BestelIntroduced`; r25 `a1q1-QuestRewardSeen` |
| `QuestFlag4` | a single flag, usually the same as `QuestFlag3`'s | **unverified**: probably the flag the UI marks "seen" (the gold quest marker goes out once it is set). `null` on r24 and r66 | rows 0, 1, 2, 10, 23–27 |
| `QuestFlag5` | a single flag, usually the same as `QuestFlag3`'s; `NEVER_SET` on the reward rows (r2, r25) | **unverified**: probably the flag that makes the option stop being a "new" option; `NEVER_SET` keeps the reward row marked until the offer is taken | rows 2, 25 |

Rule for the build: show = all `QuestFlag1` set AND none of `QuestFlag2` set; reading = set `QuestFlag3` (and
`QuestFlag4`, which is the same flag in every Act 1 row looked at). `QuestFlag5` is only logged. Say in the
summary if any Act 1 row breaks that.

## Rows worth checking by hand (all verified in the table)
| Row | NPC | Title | Category | Present (`QuestFlag1`) | Missing (`QuestFlag2`) | Sets (`QuestFlag3`) | Text keys |
|---|---|---|---|---|---|---|---|
| r0 | Nessa | Introduction | Gossip | — | — | `NessaIntroduced` | `NessaIntro1`…`NessaIntro7` |
| r1 | Nessa | The Medicine Chest | Quests | `a1q5-HaveMedicineChest` | `a1q5-QuestRewardTaken` | `a1q5-NessaCongratulated` | `NessaMedicineThanks` |
| r2 | Nessa | Medicine Chest Reward | QuestReward | `a1q5-NessaCongratulated` | `a1q5-QuestRewardTaken` | `a1q5-QuestRewardSeen` | none; offer `a1q5` |
| r10 | Nessa | Brutus | Quests | `Visited-1_7` | `a1q2-NessaRewardTaken`, `a1q2-KilledBrutus` | `NessaChatBrutus` | `NessaOnBrutus` |
| r12 | Nessa | Brutus | Gossip | `a1q2-KilledBrutus` | — | `a1q2-NessaCongratulated` | `NessaOnBrutusDead` |
| r23 | Tarkleigh | Introduction | Gossip | — | `a1q1-QuestRewardTaken` | `TarkleighIntroduced` | `TarkleighHillockReward` |
| r24 | Tarkleigh | Introduction | Gossip | `a1q1-QuestRewardTaken` | — | `TarkleighIntroduced` | `TarkleighIntroduction` |
| r25 | Tarkleigh | Hillock Reward | QuestReward | `a1q1-KilledHillock` | `a1q1-QuestRewardTaken` | `a1q1-QuestRewardSeen` | none; offer from `QuestRewardOffersKey` |
| r26 | Tarkleigh | Brutus | Quests | `Visited-1_7` | `a1q2-KilledBrutus` | `a1q2-ReceivedQuest` | `TarkleighBrutusQuest` |
| r27 | Tarkleigh | Brutus | Quests | `a1q2-KilledBrutus` | `a1q2-QuestRewardTaken` | `a1q2-TarkleighCongratulated` | `TarkleighBrutusDead` |
| r58 | Bestel | Introduction | Gossip | — | — | `BestelIntroduced` | `BestelIntoduction1`…`7` (the table's spelling) |
| r66 | Bestel | Brutus | Gossip | `a1q2-ReceivedQuest` | `a1q2-KilledBrutus` | `BestelChatBrutus` | `BestelOnBrutus` |
| r164 | Captain Fairgraves | Introduction | Quests | — | — | `a1q6-MetFairgraves` | `FairgravesIntroduction` |
| r174 | Dying Exile | `_no_weapon_` | Gossip | — | — | `TalkedToWoundedExile` | `WoundedExileBeachNoWeapon` |

Note the two "Introduction" rows of Tarkleigh: r23 plays the long text that includes the reward line
(`TarkleighHillockReward`, T:npctextaudio r20) while the reward is **not** taken yet; r24 plays
`TarkleighIntroduction` (T:npctextaudio r21) afterwards. Rows of Acts 2+ and league NPCs use the same columns
(`Visited-9_town`, `HardMode`, `IncursionOwner`…): ignore them.

Several text keys on one row (Nessa and Bestel introductions): seven keys. The table has one text per class
in `NPCTextAudio.Characters`; the Marauder's is the one whose `Characters` is
`Metadata/Characters/Str/Str`. **Unverified** whether the game plays all seven in sequence or picks one by
class: show the Marauder's one and log it. If none matches, use the text with no class.

## Behaviour in the game
- The option list under the NPC's name shows quest-reward rows first (gold marker), then quest rows, then
  gossip, then Purchase / Sell items, then "Goodbye" (already built in D02). Source: gameplay;
  `NPCTalkCategory` ids `QuestReward`, `Quests`, `Gossip`, `BuyItems`, `SellItems`.
- Introductions show once: after you have talked to an NPC the "Introduction" option disappears and later
  options replace it (**unverified** for Nessa and Bestel, whose rows have no hiding flag in the table: they
  stay listed; follow the table).
- An NPC's gossip about another character appears after that character was introduced (the plan's Game
  line; **unverified** for which exact rows).

## Sources
- Game data (first): `npctalk`, `npctextaudio`, `npcs`, `questflags`, `questrewardoffers` tables.
- poewiki.net second: `https://www.poewiki.net/wiki/Tarkleigh`, `…/Nessa`, `…/Bestel`, `…/Act_1` for the
  order of the NPC options and what each says.

## What to look for in reference pictures
- Tarkleigh's menu before and after the Hillock reward: the gold-marked "Hillock Reward" row on top, the
  rows below it (Introduction or none, Lioneye's Watch, Brutus once the prison is reached, Purchase Items,
  Sell Items, Goodbye).
- Whether "Introduction" is still on the list after it has been read.
- Nessa's and Bestel's lists in a new town visit: how many gossip options they have.
- The speech panel text for the introduction, wrapped.

## Search queries for gameplay screenshots
- `path of exile lioneye's watch tarkleigh dialogue options`
- `path of exile nessa dialogue menu act 1`
- `path of exile bestel dialogue brutus`
- `poe tarkleigh hillock reward quest reward window`
- YouTube: "Path of Exile Act 1 Lioneye's Watch NPCs" (pause when the option list is open).

## Found references
- (none yet)
