# Reference: the real starting kit of a new PoE 1 character (Marauder)

Status per row: **verified** (game table and row) or **unverified**. Tables are in
`C:\Projects\poe-extract\out\tables\data`. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | A new Marauder starts with the base items of `StartWeapons` row 561 of baseitemtypes (Driftwood Club); the weapon is not worn: it lies on the ground at the start | table part verified; "lies on the ground" is from the wiki, **unverified** in the table | T:characters r0 (`Metadata/Characters/Str/Str`) `StartWeapons` = [561]; W:The_Twilight_Strand_(Act_1) |
| F2 | The Driftwood Club: one-handed mace, damage 6–8, 690 ms, critical 5 %, reach 11 | verified | T:weapontypes r173 (as used in B03) |
| F3 | The club on the ground has two linked red sockets | wiki / play, **unverified** in the tables (the item is generated when the area is entered) | W:Driftwood_Club |
| F4 | Starting skill gem Heavy Strike (T:skillgems r101) and support Ruthless (r340) are not in the starting kit: the gem comes from the Hungry Corpse, the support from a chest (C04, C05) | verified (ids); source of the drops from the wiki | T:characters r0 `StartSkillGem` 101, `StartSupportGem` 340; W:The_Twilight_Strand_(Act_1) |
| F5 | Starting flasks: a Small Life Flask in slots 1 and 2 and a Small Mana Flask in slot 5; slots 3 and 4 empty | **unverified** in the tables (from the TODO's wiki note); check a gameplay picture | W:The_Twilight_Strand_(Act_1), W:Flask |
| F6 | Flask values: Small Life r0: 70 life over 3.0 s, 21 charges, 7 per use; Small Mana r15: 50 mana over 3.0 s, 24 charges, 6 per use | verified | T:flasks r0, r15 + T:componentcharges (B08) |
| F7 | Scroll of Wisdom: stack size 40 (`CurrencyIdentification`); the new character carries 3 | stack size verified, count of 3 **unverified** (wiki) | T:currencyitems r2; W:Scroll_of_Wisdom |
| F8 | No gem is socketed or carried at the start; the character fights bare-handed: 2–8 damage, 833 ms | verified | T:characters r0 `MinDamage` 2, `MaxDamage` 8, `WeaponSpeed` 833 (B03) |

## What to look for in reference pictures
- The first screen of a new character: the inventory with one stack of scrolls with a small count, the
  flask bar with three flasks in a row 1, 2, _, _, 5 positions, an empty weapon slot.
- The weapon on the ground: a name label (white for a normal item) near the character, sockets shown
  when the item is hovered or picked up.
- The skill bar with no skill gem: the button for the left mouse shows the default attack.

## Search queries for gameplay screenshots
- `path of exile new character marauder twilight strand start driftwood club on ground`
- `path of exile marauder starting inventory scroll of wisdom flasks`
- `path of exile twilight strand beginning weapon on the beach two sockets`
- `poe 1 flask bar slot 1 2 5 small life small mana new character`
