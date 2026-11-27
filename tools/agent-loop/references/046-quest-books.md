# Reference: Books of Skill and Regrets, refund points (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified** (why not). Tables are the ones dumped
from the local install (`tools/agent-loop/GAME_DATA.md`). **The game data wins** over the wiki.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | "Book of Skill" is a 2×2 Quest Item, drop level 1. Act 1 rows: `QuestItems/SkillBooks/Book-a1q6` r1509, `-a1q7` r1510, `-a1q9` r1512 | verified | `baseitemtypes` r1509, r1510, r1512 (`Width` 2, `Height` 2, `ItemClassesKey` QuestItem) |
| F2 | "Book of Regrets" is a 2×2 Quest Item, `Book-a1q8`, r1511. (Other Regrets rows r1585, r1619, r1625 belong to later acts) | verified | `baseitemtypes` r1511 |
| F3 | Which quest gives which book: A Dirty Job (`a1q8`) → Book of Regrets r686; The Dweller of the Deep (`a1q7`) → Book of Skill r675; The Marooned Mariner (`a1q6`) → Book of Skill r682; The Way Forward (`a1q9`) → Book of Skill r683 | verified | `questrewards` r686, r675, r682, r683; TODO R5 |
| F4 | A Book of Skill gives 1 passive skill point; a Book of Regrets gives 2 refund points (TODO says "2 passive refund points") | the amounts are **unverified** in the tables (the effect lives in the item's script, not a dumped table); they come from the TODO line and play knowledge, wiki pages `Book_of_Skill`, `Book_of_Regrets` | W:Book_of_Skill, W:Book_of_Regrets |
| F5 | The items are used by right-clicking them in the inventory; the item disappears | **unverified** (play knowledge; check a video) | — |
| F6 | A refund point lets the player un-allocate a passive node; each node removed costs 1 refund point and returns the node's skill point | **unverified** wording; the rule of cost (1 point per node) is from the wiki page `Passive_skill` (section on refunding) | W:Passive_skill |
| F7 | The passive screen shows the unspent skill points at the top and the refund points in the same bar area ("Refund Points: N" wording **unverified**) | **unverified**; look at a picture | — |
| F8 | Art for the points bar exists: UI `PassiveSkillScreenPointsBackground` 345×49 (already used), `PassiveRefundButtonDefault/Highlight/Pressed` 49×49 (atlas `AtlasTrees`, looks like a button that opens a refund mode; not needed here) | verified (found with `cut_ui_piece.py --find "Refund"`) | `out/ui/uiimages1.txt` |
| F9 | The inventory icon of the books: not looked up (`ItemVisualIdentity` of r1509–r1512). The loop should read it with `lookup.py baseitemtypes _row==1511 --cols ItemVisualIdentity` and cut the icon; if that fails, a placeholder is allowed | **unverified** | — |

Note: the lookup of these rows on 2026-11-27 printed the names, sizes and class only; `--cols` with `Id` or
`Description` printed nothing in this check, so the item ids above come from the loop's own
`resources/quest_rewards.txt` (name lines for r1509–r1512), which copied them from the table.

## What to look for in reference pictures
- The tooltip of a quest book: the title colour (quest items are teal/green), the wording of the effect line and
  of the "right click" line.
- The passive tree top bar: where the refund-point count sits, its wording, and how it looks at 0.
- What the cursor does when a book is used, and any message that appears.
- Whether a Book of Skill is a one-time pickup (it vanishes on use) and how the 2×2 art looks in the bag.

## Search queries for gameplay screenshots
- `path of exile book of skill tooltip act 1 passive point`
- `path of exile book of regrets refund points`
- `poewiki Book of Regrets "A Dirty Job"`
- `path of exile passive tree refund points counter top bar`
- YouTube: "Path of Exile A Dirty Job reward Book of Regrets" (pause on the tooltip).
