---
id: 046-quest-books
title: Books of Skill and Regrets give passive points and refund points
todo_item: D12 Books of Skill and of Regrets
reference: 046-quest-books.md
scenarios: quest_books_use, quest_books_refund
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
In PoE 1 some Act 1 quests reward a **Book of Skill** (1 passive skill point) or a **Book of Regrets** (2 refund
points). Both are 2×2 quest items that the player uses by right-clicking them. Today `PassiveAllocation`
refunds nodes for free (its header says "Refunds are free for now"), and the reward window lists the books as
"Not built yet in this game". This item builds the two books, the refund-point count, and makes a refund cost
one refund point.

# Scope
1. **Two book items.** Add the Act 1 book bases to the item data (E01's `BaseData` or its data file, as the
   Scroll of Wisdom was added), 2×2 cells, item class "Quest Item", never sold for shards, never stackable:
   - `QuestItems/SkillBooks/Book-a1q6`, `-a1q7`, `-a1q9`: "Book of Skill" (T:baseitemtypes r1509, r1510, r1512);
   - `QuestItems/SkillBooks/Book-a1q8`: "Book of Regrets" (r1511).
   Their art: look in `itemvisualidentity` for the row of each base (`--cols` with the `ItemVisualIdentity`
   reference); if no inventory icon can be cut, draw a plain 2×2 coloured book and say so in the summary.
2. **Tooltip.** Hovering a book in the bag shows its name and a line for what it does: "Grants 1 Passive Skill
   Point" / "Grants 2 Refund Passive Points", and "Right click to use" (wording **unverified**, see the reference).
3. **Use.** A right click on a book in the inventory (the way the Scroll of Wisdom is used) removes it from the
   bag and applies it: Book of Skill → `PassiveAllocation.addPoints(1)`; Book of Regrets → +2 refund points.
   A used book is gone for good; the right click never moves the player (D01).
4. **Refund points.** `PassiveAllocation` gets `getRefundPoints()` / `addRefundPoints(n)` (starts at 0 in a new
   game). `refund(node)` now needs at least 1 refund point and takes 1 when it succeeds; with 0 it returns
   false and changes nothing (the unspent point is **not** given back either). The rule "every other node stays
   connected" stays. A refund still returns the node's passive point to the unspent count.
5. **Tree screen.** The points bar at the top shows both counts: "N Passive Skill Points Left" as today and a
   second line "M Refund Points" (singular for 1), in the same gold text. The footer of a taken node says
   "Right click to refund (1 refund point)"; with 0 refund points it says "No refund points" in grey. The
   bottom help line stays.
6. **Quest rewards.** The reward rows of `a1q6`, `a1q7`, `a1q8`, `a1q9` (T:questrewards r682, r675, r686, r683;
   `resources/quest_rewards.txt`) now give a built item: `QuestRewards.Offered.makeItem()` returns the book
   instead of null and `reason()` is null for them, so the reward window can take them. Gems and flasks keep
   their present behaviour.
7. **Testing aid.** The scenarios of earlier items that call `refund` (passive tree scenarios) get 99 refund
   points from a small helper so they keep working; the helper is used only by scenarios, never by the game.

# Out of scope
- Giving the books at the real quest moments (A Dirty Job, The Dweller of the Deep, The Marooned Mariner are
  Act 1 quests that are not built: the reward window path is enough).
- Respec at Bestel's "Respecialisation", masteries, ascendancy points, Books of Reform and Regression (T:baseitemtypes
  r1522-1526, later acts and leagues), Atlas books.
- Saving the two counts (S01), the character panel's passive line (E06).

# Acceptance criteria
- **AC1** `quest_books_use_before.png`: the inventory open with one Book of Skill and one Book of Regrets
  placed in the bag, each occupying a 2×2 block of cells with an icon (or the plain placeholder, said in the
  summary); no overlap with another item.
- **AC2** `quest_books_tooltip.png`: the cursor on the Book of Regrets: tooltip with the name "Book of Regrets",
  the line "Grants 2 Refund Passive Points" and "Right click to use".
- **AC3** `notes.txt` of `quest_books_use`: before: `passive points 0`, `refund points 0`, `bag books 2`; after
  right-clicking the Book of Skill: `passive points 1`, `bag books 1`; after the Book of Regrets: `refund points 2`,
  `bag books 0`, and the 8 cells the books took are free (`free cells +8`).
- **AC4** `notes.txt` of `quest_books_refund`: a node bought with the point, then `refund with 0 refund points
  refused = true`, `refund points 0 -> 0`, `unspent points` unchanged and the node still taken; with 2 refund
  points: the refund works, `refund points 2 -> 1`, `unspent points 0 -> 1`, `node taken = false`; a second refund
  `1 -> 0`; a third is refused again.
- **AC5** `quest_books_tree_before.png` and `quest_books_tree_after.png`: the passive tree screen with the top bar
  showing "0 Passive Skill Points Left" and "0 Refund Points", then after using one Book of Skill and one Book of
  Regrets "1 Passive Skill Point Left" and "2 Refund Points". A taken node hovered shows the footer
  "Right click to refund (1 refund point)"; with 0 points the footer reads "No refund points".
- **AC6** `notes.txt`: the refund of a node that would cut the tree is still refused (`refund keeps tree
  connected = true`) and takes no refund point.
- **AC7** `notes.txt`: the reward offers of `a1q6`, `a1q7`, `a1q8`, `a1q9` log `built = true` and the item name
  ("Book of Skill" / "Book of Regrets") next to the T:questrewards row; the gem offers still log what they did
  before.
- **AC8** `notes.txt`: a right click on a book never starts a walk (`player moved = false`); a right click on a
  book while the cursor holds another item uses nothing and logs `used = false`.
- **AC9** Speed: the average frame time over 300 updates with the tree screen open stays under 16.7 ms and no
  frame goes over 50 ms while a book is used. Earlier scenarios (inventory, passive tree, quest reward window,
  currency) still run without an exception.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `quest_books_use`: new game in The Twilight Strand; put a Book of Skill and a Book of Regrets in the bag; open
  the inventory, shoot `quest_books_use_before.png`; hover the Regrets and shoot `quest_books_tooltip.png`; right
  click each through the real mouse path, log AC3 and AC8; open the passive tree and shoot
  `quest_books_tree_after.png` (the "before" tree picture is shot at the start of the scenario, before any
  book, as `quest_books_tree_before.png`); log AC9.
- `quest_books_refund`: open the tree with 1 passive point, take the node next to the start, try the refund with
  0 refund points, add 2 refund points through a book, refund twice more, log AC4 and AC6; hover a taken node
  with and without refund points and shoot the footer; log AC7 from `QuestRewards`.

# Allowed differences
- The book's icon may be a placeholder if the game's inventory art cannot be cut; the tooltip wording is the
  project's own where the reference marks it unverified.
- Positions of the second line in the points bar differ from the real game by a few pixels (the real bar is
  not measured).
- Books are not given by quests yet; only the reward window path and the scenarios hand them out.
