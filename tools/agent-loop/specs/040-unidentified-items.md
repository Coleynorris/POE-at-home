---
id: 040-unidentified-items
title: Dropped magic and rare items are unidentified until a Scroll of Wisdom reveals them
todo_item: D06 Unidentified items and the Scroll of Wisdom
reference: 040-unidentified-items.md
scenarios: identify_before, identify_use
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
In PoE 1 a magic or rare item that drops from a monster or a chest is **unidentified**: its tooltip shows
only the base name and a red "Unidentified" line, and none of its modifiers. A Scroll of Wisdom
(right click it, then left click the item) identifies it: the real name and the modifiers appear. Today
every item is shown fully, and `InventoryPanel` logs "Scroll of Wisdom: no use yet" (spec 018 left the
effect for this item). D07 (vendor prices for unidentified items) and E04 (drops) build on it.

# Scope
1. **State on `Item`.** An item has an `identified` flag, true by default. Normal items, currency, gems and
   flasks are always identified. `ItemGenerator.random()` (the path used by chests and ground drops) makes
   every magic or rare item it creates unidentified. `make(base, rarity)` and the items the currency orbs
   produce (Transmutation, Alchemy, Alteration, Augmentation) stay identified, as in the game. The starting
   kit and quest rewards are identified.
2. **Tooltip of an unidentified item.** The header shows the base name (not the magic or rare name), in the
   rarity colour and with the rarity's header art; the modifier lines are hidden; the item's own base
   properties (armour, evasion, damage, requirements, sockets) still show; a red "Unidentified" line closes
   the list. A rare item shows one header line (the base name) instead of the generated name plus the base
   name. After identifying, the tooltip is the one that exists today.
3. **Ground label.** An unidentified item's label on the ground shows its base name in the rarity colour.
4. **Effect on stats.** An unidentified equipped item gives the player nothing from its modifiers (its own
   base armour, evasion and energy shield still count). Identifying it adds them.
5. **Using a Scroll of Wisdom.** Right click on the stack starts "use" mode through the same code as the
   orbs (cursor shows the scroll, a second right click or Escape cancels, the stack shrinks only when the
   scroll is applied). A left click on an unidentified item in the bag or equipped identifies it and uses
   one scroll. A left click on an identified item changes nothing and keeps use mode on. Remove the "no use
   yet" log for this scroll only (the Portal Scroll keeps it).
6. **Test source.** `ItemGenerator.random()` is the only new way to get unidentified items; add no drop
   changes beyond that.

# Out of scope
- Selling prices of unidentified items (D07); the amount of items that drop (E04); unique items; the
  Portal Scroll; the Scroll of Wisdom's use on the vendor's "Identify Items" option (Bestel's option row
  exists in the dialogue data but opens nothing here); saving the flag (S01).

# Acceptance criteria
- **AC1** `identify_before.png` (hover on the item in the open inventory): a rare item shows a single
  header line with its base name (for example "Plate Vest"), a red "Unidentified" line at the bottom and
  no modifier lines.
- **AC2** `notes.txt` of `identify_before`: for one unidentified magic and one unidentified rare item it logs
  the shown name (equal to the base name), the real name, the modifier count shown (0) and the real modifier
  count (magic 1–2, rare 4–6), and `identified = false`.
- **AC3** `notes.txt` of `identify_before`: over 200 items from `ItemGenerator.random()`, every magic and rare
  one is unidentified and every normal one, gem and flask is identified
  (`magic/rare unidentified = N of N`, `others identified = M of M`). Items from `make(base, rarity)` and
  from a Transmutation are identified.
- **AC4** `notes.txt` of `identify_before`: an unidentified magic helmet with a +life modifier worn by the
  player leaves the maximum life unchanged; after identifying, the maximum life is higher by the modifier's
  value (`max life before = X, after = X + v`, equal = true).
- **AC5** `identify_use.png`: use mode is on (the cursor shows the scroll) with the unidentified rare in the
  bag. `identify_use_after.png`: the same item's tooltip now shows the generated name (for example
  "Grim Crown"), the base name under it, the modifier lines and no "Unidentified" line.
- **AC6** `notes.txt` of `identify_use`: Scroll of Wisdom count goes from 3 to 2 (`scrolls 3 -> 2`); the item's
  `identified` goes false → true; its name and modifiers are the ones logged before (same list, equal = true).
- **AC7** `notes.txt` of `identify_use`: using the scroll on an already identified item changes nothing and
  the count stays 2 (`invalid target = no change`); right click, then Escape, leaves the count unchanged;
  with the last scroll used the stack is gone from the bag.
- **AC8** `identify_label.png`: a ground label of an unidentified rare shows the base name in yellow, not
  the generated name.
- **AC9** Speed: with the inventory open and 10 items in it, the average frame time over 300 updates stays
  under 16.7 ms and no frame goes over 50 ms. Earlier scenarios (currency, inventory, socketing, flasks) still
  run without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `identify_before`: open the inventory holding an unidentified rare body armour, an unidentified magic
  helmet in the helmet slot and a stack of 3 Scrolls of Wisdom; hover the rare, shoot `identify_before.png`;
  place an unidentified rare on the ground next to the player and shoot `identify_label.png`; log AC2, AC3
  and AC4 (equip effect before and after identifying through `Item.identify()`); log frame times for AC9.
- `identify_use`: the same bag; right click the scroll stack and shoot `identify_use.png`; left click the
  rare through the real click path, hover it and shoot `identify_use_after.png`; log AC6; then the invalid
  target, the cancelled use and the last scroll of AC7.

# Allowed differences
- The font and the red of "Unidentified" are the project's, not PoE's Fontin.
- The generated names and modifiers come from the project's own lists (specs 018 and earlier).
- Whether normal-rarity weapons and armour could ever be unidentified does not matter: they are not.
- The chance that a dropped magic item is unidentified is 100 % here (see the reference, unverified).
