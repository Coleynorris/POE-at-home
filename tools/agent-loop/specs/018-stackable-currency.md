---
id: 018-stackable-currency
title: Currency stacks in one inventory cell, Shift-click splits them, currency orbs change items, shards join into full items
todo_item: D05 Stackable currency and how it is used
reference: 018-stackable-currency.md
scenarios: currency_stacks, currency_use, currency_shards
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Currency in PoE 1 is stackable: many Scrolls of Wisdom sit in one 1×1 cell with their count in
the corner. Shift + click on a stack splits it. A currency orb is used by right-clicking it and then
left-clicking the item it is for. Shards (fragments) join into the full item when enough are stacked.
Today `ItemBase.SCROLL_OF_WISDOM` is a single non-stacking item with no use. This item gives later
items (C03 starting kit, D06 identify, D07 vendor) the stack model they need.

# Scope
1. **Stack data.** A data file under `resources/` with, per currency (copied from T:currencyitems; the row
   is named in a comment): name, stack size, description, directions and picture. Currencies: Scroll of
   Wisdom (r2, 40), Portal Scroll (r17, 40), Orb of Transmutation (r9, 40), Orb of Augmentation (r12, 30),
   Orb of Alteration (r13, 20), Orb of Alchemy (r10, 20), Orb of Scouring (r14, 30), Scroll Fragment (r32, 5),
   Transmutation Shard (r33, 20). `Item` gets a stack count (1 for everything that is not currency) and a
   maximum from the file; `Inventory` keeps a stack as one item in one cell.
2. **Merging and drawing.** Adding currency to the bag first fills a stack of the same kind that is not
   full, then starts a new one. Dropping a stack on a same-kind stack merges them up to the maximum; the
   rest stays on the cursor. A stack of 2 or more draws its count in the top-left of the cell (white,
   at least 20 px).
3. **Splitting.** Shift + left click on a stack of 2 or more takes one item onto the cursor (PoE asks for
   an amount in a small box; the one-item split is the simplified form: say so in the summary). Shift +
   click on a stack of 1 picks it up as usual.
4. **Tooltip.** Currency tooltip: name, "Stack Size: n / max", the description, a separator, the
   directions (the table's text), as in the reference.
5. **Using an orb.** Right click on an orb starts "use" mode: the cursor shows the orb's picture, a second
   right click or Escape cancels. The stack shrinks by one only when the orb is applied. A left click on a
   valid item applies it; on an invalid item nothing happens and use mode stays on. It works on items in
   the bag and on equipped items. Effects (reference F6, F7):
   - Transmutation: normal → magic with 1–2 modifiers (reuse the magic path of `ItemGenerator`).
   - Augmentation: a magic item with exactly one modifier gets one more, of the other kind
     (prefix/suffix).
   - Alteration: a magic item gets new random modifiers (1–2, as Transmutation).
   - Alchemy: normal → rare with 4–6 modifiers (reuse the rare path).
   - Scouring: magic or rare → normal, modifiers removed, base name again.
   Items keep their sockets and links through every change. An equipped item that changes updates the
   player's stats.
6. **Shards.** When a stack of Scroll Fragments reaches 5, or Transmutation Shards reaches 20, it becomes
   one full item (a Scroll of Wisdom / an Orb of Transmutation) in the same cell, merged into an existing
   non-full stack of it if there is one.
7. **Not used yet.** Scroll of Wisdom and Portal Scroll have no use effect here (identify is D06, portals
   come later): right click logs "no use yet" and does nothing. Quality currencies (Whetstone,
   Armourer's Scrap) are out: items have no quality yet.

# Out of scope
- Identify and unidentified items (D06); vendor prices (D07); quality; Portal Scroll opening a portal;
  the amount box when splitting; currency dropping from monsters; currency not listed above; saving
  stacks (S01).

# Acceptance criteria
- **AC1** `currency_stacks.png`: the open inventory shows a stack of Scroll of Wisdom with "3", a stack of
  Orb of Transmutation with "12" and a single Orb of Alteration (no count), each in one 1×1 cell, the
  count readable.
- **AC2** `notes.txt` of `currency_stacks`: adding 5 Scrolls to a bag holding a stack of 38 gives stacks
  40 and 3 (`stack sizes after add = [40, 3]`); dropping a stack of 30 on a stack of 20 Transmutation
  gives 40 and 10 left on the cursor; Shift + click on a stack of 4 gives 3 in the bag and 1 on the
  cursor; Shift + click on a stack of 1 picks the single item up without splitting.
- **AC3** `currency_stacks_tooltip.png`: the tooltip of the Orb of Transmutation stack shows its name,
  "Stack Size: 12 / 40", "Upgrades a normal item to a magic item" and "Right click this item then left
  click a normal item to apply it." (table wording).
- **AC4** `notes.txt` of `currency_use`: a normal Rusted Sword turned magic by a Transmutation has 1 or 2
  modifiers (at most one prefix and one suffix), the stack goes from 3 to 2, and the sword's sockets are
  unchanged. Using the orb on an already magic item: item unchanged, stack still 2
  (`invalid target = no change`).
- **AC5** `notes.txt` of `currency_use`: Augmentation on a magic item with one modifier gives two (the
  second of the other kind); on one with two modifiers: no change, stack unchanged. Alteration over 20
  uses on the same item gives at least 3 different modifier sets and always 1–2 modifiers. Alchemy gives
  4–6 modifiers; Scouring gives 0 and the base name again.
- **AC6** `notes.txt` of `currency_use`: an equipped magic item that gets a +life modifier from
  Augmentation raises the player's maximum life by the modifier's value
  (`max life before = X, after = X + v`, equal = true).
- **AC7** `currency_use.png`: use mode is on: the cursor shows the orb and the inventory shows a magic
  item; `currency_use_after.png` shows the same item with its changed modifiers in the tooltip and the
  orb stack one smaller.
- **AC8** `notes.txt` of `currency_shards`: 4 Scroll Fragments stay 4 fragments; adding a fifth makes 1
  Scroll of Wisdom and no fragments (`fragments = 0, scrolls +1`); 19 Transmutation Shards stay; the
  20th makes 1 Orb of Transmutation, merged into an existing non-full stack (count +1).
- **AC9** Speed: with the inventory open and 10 stacks in it, the average frame time over 300 updates
  stays under 16.7 ms and no frame goes over 50 ms. Earlier scenarios (inventory, flasks, socketing, death
  screen) still run without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `currency_stacks`: open the inventory with stacks of 3 Scrolls, 12 Transmutation, 1 Alteration; shoot
  `currency_stacks.png`; hover the Transmutation stack, shoot `currency_stacks_tooltip.png`; log the
  merge, drop and Shift-split cases of AC2 with simulated clicks; log frame times for AC9.
- `currency_use`: a Rusted Sword (normal, with sockets) and stacks of 3 Transmutation, 3 Augmentation, 3
  Alteration, 3 Alchemy, 3 Scouring; apply each as in AC4–AC6 through the real click path; shoot
  `currency_use.png` (use mode on) and `currency_use_after.png`; log the equipped-item stat case.
- `currency_shards`: stacks of 4 Scroll Fragments and 19 Transmutation Shards (plus a Transmutation stack
  of 5); add one of each; log AC8.

# Allowed differences
- Orb pictures may be placeholders or existing item art if no currency icon is cut; say which in the
  summary. Cutting the game's currency icons with the art tools is welcome but not required.
- Shift + click takes one item instead of opening an amount box.
- Modifier names and values come from the project's own modifier list, not PoE's full table.
