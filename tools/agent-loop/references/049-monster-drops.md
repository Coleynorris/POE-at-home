# Reference: what monsters drop in PoE 1 (Act 1, The Twilight Strand)

Status of each fact: **verified** (game table and row), **wiki** (poewiki.net, not found in the tables) or
**unverified**. Tables are dumped under `C:\Projects\poe-extract\out\tables\data`; `lookup.py` reads them
(`tools/agent-loop/GAME_DATA.md`). The game data wins over the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A normal monster has a small base chance to drop an item; the plan uses about **16 %** per kill. The tables have no base drop-rate column | **unverified** (value from TODO E04 / W:Drop_rate; not in any dumped table) | W:Drop_rate |
| F2 | Item quantity bonus of the rarities (`monster_dropped_item_quantity_+%`): Magic +600 % (×7), Rare +1700 % (×18), Unique +2850 % (×29.5) | verified | `mods` `Id` = `MonsterMagic3` (600), `MonsterRare3` (1700), `MonsterUnique3` (2850) |
| F2b | Item rarity bonus (`monster_dropped_item_rarity_+%`): Magic +200 %, Rare +1000 %, Unique +1000 %. How the game turns it into the chance of a magic or rare drop is unknown | value verified; formula **unverified** | `mods` `MonsterMagic4`, `MonsterRare4`, `MonsterUnique4` |
| F3 | Item level of a drop = the monster's level (the area level: The Twilight Strand 1, `worldareas` r5 `AreaLevel`). Magic, rare and unique monsters drop gear of a higher level: stat `monster_drop_higher_level_gear` = 1 (Magic), 2 (Rare), 2 (Unique) | verified (values); that it adds to the item level: **unverified** (the stat name says "higher level gear") | `mods` `MonsterMagic10` (1), `MonsterRare11` (2), `MonsterUnique9` (2) |
| F4 | A base can only drop when its `DropLevel` is at most the item level | verified for the column; rule from W:Item_level / W:Drop_level | `baseitemtypes.DropLevel`; the project's `BaseData.dropLevel` (E01) |
| F5 | Drop levels of the early currency: Scroll of Wisdom 1, Orb of Transmutation 1, Orb of Augmentation 1, Blacksmith's Whetstone 1, Armourer's Scrap 1, Portal Scroll 2, Orb of Alteration 2, Orb of Alchemy 2, Orb of Regret 2, Orb of Fusing 8, Jeweller's Orb 8, Orb of Scouring 12, Gemcutter's Prism 12, Chromatic Orb 20, Orb of Chance 24. The spawn weights between them are **unverified** (not in the dumped tables) | levels verified | `baseitemtypes` `Name` = those names, column `DropLevel` |
| F5b | In the game currency is a share of drops; the plan uses one in five (guess). Scrolls of Wisdom are the commonest early drop (wiki) | **unverified** (share and weights) | TODO E04; W:Scroll_of_Wisdom |
| F6 | Act bosses always drop one rare item: stat `unique_monster_guarantee_one_rare` on the boss's modifiers. Hillock is `ZombieBossHillockNormal` (`monstervarieties` r1193). The TODO names mod rows r4130 and r4141 for it; the lookup of those by `Id` through `lookup.py` returned only the Breach "guaranteed boss" mods, so the stat row itself was **not re-checked** in this pass | **unverified** here (named in the TODO) | TODO E04 (T:mods r4130, r4141) |
| F7 | A monster with `monster_no_drops` among the stats of `MonsterMagic1` / `MonsterRare1` / `MonsterUnique1` (listed in their second stat slot) is the rarity row of minions the game makes drop nothing: read as a flag on specific monsters, not a rule for ours. The Hungry Corpse is the project's one "drops nothing" monster (spec 022) | verified (stat present); reading **unverified** | `mods` `MonsterMagic1` `StatsKey2` |
| F8 | No random gem drops in Act 1: the class's first gems come from the Dying Exile and quest rewards, then from vendors (Nessa) | **unverified** (from the plan; wiki says gems do drop in the real game, but rarely, from the first act's monsters) | W:Skill_gem |
| F9 | Rarity of dropped gear for normal monsters: about 60 % normal, 30 % magic, 10 % rare in the plan; real splits depend on item rarity | **unverified** | existing `ItemGenerator.randomIdentified` |

## Worked numbers (the spec's expected values)
- Items per kill: normal 0.16; magic 0.16 × 7 = 1.12; rare 0.16 × 18 = 2.88; unique 0.16 × 29.5 = 4.72.
- Item levels at area level 1: normal 1, magic 2, rare 3, unique 3.
- Rarity split of a gear drop with the guessed bonus (normal weight 60, magic 30 × (1 + bonus/100 × …)): the
  spec's multipliers give normal monster 60/30/10, magic monster 60 / 90 / 30 → 33 / 50 / 17 %, rare monster
  60 / 90 / 100 → 24 / 36 / 40 %. These come from the project's own simplification; they are not the game's.

## What to look for in reference pictures
- How many items a rare monster leaves on the ground compared to a normal one (several labels in a ring, often
  currency among them), and that normal monsters most often leave nothing.
- The label colours: white normal, blue magic, yellow rare, currency in its own pale colour.
- At the very start of the game (The Twilight Strand): which drops appear (scrolls, small armour and weapon bases,
  few orbs) and that no Orb of Scouring or Chromatic Orb appears there.
- The shower of items from an act boss (Hillock), at least one yellow label.

## Search queries for gameplay screenshots
- `path of exile rare monster drops twilight strand`
- `path of exile hillock loot drop screenshot`
- `path of exile act 1 currency drops scroll of wisdom ground labels`
- `poe 1 magic monster drops items ground`
- YouTube: "Path of Exile Twilight Strand Hillock kill drops" (pause on the loot).
- poewiki.net pages: `Drop_rate`, `Item_level`, `Item_quantity`, `Item_rarity`, `Hillock`.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
