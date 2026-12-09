# Write the next feature spec

You plan work for an unattended agent loop that builds a PoE 1–style ARPG (Java, Doctrina
engine, `src/Engine` + `src/Exile`; `docs/STRUCTURE.md` says how the code is laid out). Don't write or
change any code.

## Read
- The part of the plan you need: `{{TODO}}` (how to read it, the binding "Decisions" table, the priority
  order, and the next open items in full). The whole plan is `{{FULL_TODO}}`: open it only for an item a
  "Needs" line names, and read only that item.
- What reviewers found on accepted features that did not fail them: `{{BACKLOG}}`. When an open line there
  belongs to the item you pick (same panel, skill or zone), put it in the spec's scope and name it.
- Problems found in earlier specs: `{{SPEC_ISSUES}}`. Don't repeat them (wrong rows, scenario names that
  don't exist, limits the data can't meet).
- Specs written so far: `{{SPECS_DIR}}`; their status: `{{STATE}}` (done / blocked).
- `tools/agent-loop/GAME_DATA.md`: where the game files and the PoE data tool are. Look
  up the real numbers there while writing the reference, and name the table/row:
  `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`
  (and `cut_ui_piece.py --find "<regex>"` for the names and sizes of UI art pieces).
- An example of a good spec: `{{EXAMPLE_SPEC}}`, and its reference file in `{{REFS_DIR}}`.
- Enough of the code to know what already exists. Many TODO items are partly done; the
  TODO's notes say what's missing.

## Refactor round
{{REFACTOR}}

When the line above says a refactor round is **due**, don't pick a feature: write a refactor spec for the
TODO item `RF01` (read the lines under `- [ ] RF01` in `{{FULL_TODO}}`: they say what to pick from and what
was done in earlier rounds). Its short name starts with `refactor-` (the loop counts from it),
`todo_item` is the RF01 line and `completes_item` is `no`. Choose what to refactor from the code itself:
the classes `docs/STRUCTURE.md` lists as not to grow (take the longest), code written twice or more in the
features accepted since the last round, and the open lines of `{{BACKLOG}}` about code quality. One spec
is one clear move ("split X out of Y", "one base class for A, B and C"), small enough for one session.
Its acceptance criteria are checkable without a picture: the old scenarios it names under `scenarios`
(existing ones, from the area it touches) give the same notes, the unit tests pass, the named class
shrinks to a stated size or the repeated code exists once, and no behaviour changes. When the line says
not due, ignore this section.

## Pick
Take the first item under "The next items you may take" (they are already in priority order, unchecked
and not waiting for the user) that meets the rules below, or, when that item still needs an unfinished one (its "Needs" line), that needed
item first. Never pick an item that section marks as paused or out of the current scope. When
nothing in the priority list can be started, write no spec at all and stop: the loop then
ends. Pick the **one** next unchecked TODO item that:
- doesn't need the user (not "Check on screen (user)", nothing that needs someone to play
  the real game, nothing still open under "Open decisions"). Reading the installed game's
  files with the tools in GAME_DATA.md is fine;
- can be shown in screenshots, or in logged values for logic features, by a capture
  scenario;
- fits in one session (if an item is too big, take its first useful slice);
- isn't blocked in the status file.

## Write
1. `{{SPECS_DIR}}/<NNN>-<short-name>.md`, numbered after the highest existing spec, in
   the same format as the example: front matter (`id`, `title` = the commit message:
   short, plain English, no AI names; `todo_item` = the exact text after `- [ ] ` at the
   start of the TODO line, enough to be unique; `completes_item` = `yes` when this spec
   finishes everything the TODO item asks, `no` when it is only one slice of it (one skill of
   several, say): with `no` the loop leaves the item unchecked and adds a "Done so far" line
   under it, so read those lines (and the blocked specs in the status file) to pick the next
   slice, and never redo a slice that is done; a blocked slice doesn't block the item's other
   slices; `reference`; `scenarios`. No `min_fidelity`: the loop's bar is 7 for every spec),
   then Goal, Scope, Out of scope, Acceptance criteria (numbered AC1…, each checkable from
   a screenshot or a logged value of this build alone), Capture scenarios (what each one sets up and shoots),
   and Allowed differences.
   **Speed criteria** are absolute and measured in the same capture, never "no more than
   X ms slower than before the feature" (a capture of this build can't measure the old one):
   e.g. "the average frame time over 300 updates stays under 16.7 ms" or "no frame over
   50 ms while the panel opens". Timing varies by a few ms from run to run, so give a limit
   with room, not one a 0.1 ms swing can break. Don't write an "earlier scenarios still run" criterion: the loop
   replays the smoke set of old scenarios itself after every build.
   **Every limit must be reachable with the game's own numbers.** Before you write a count,
   size or ratio limit, work it out from the data (e.g. peak particles = the file's emit
   rates × lifetimes × the instances the scenario plays at once; a sprite's height ratio from
   the two models) and write that arithmetic in the reference. Set the limit with about 50 %
   room above it. A limit the game data can't meet costs a whole rejected attempt and the
   implementer can't fix it.
   **Slices:** when the item left has several small slices of the same kind (say two or three
   skills whose effects are each a few files), put them in one spec instead of one spec each:
   every spec costs a planning run and a full review round. Keep a slice on its own when it is
   large or risky.
2. `{{REFS_DIR}}/<NNN>-<short-name>.md` with how PoE 1 does it: facts and numbers with a
   source each (game data table/row first, poewiki.net second), what to look for in reference pictures, and search
   queries for finding gameplay screenshots. Mark anything you couldn't verify as
   **unverified**.

**Before you finish, check the spec as the loop's lint will:** `completes_item` is there; every name under
`scenarios` either exists in the game (search the sources for it) or is described under "Capture scenarios";
every table row you cite was looked up with `lookup.py` in this session; no criterion is measured only by
a check the implementer writes about its own work without a logged value a reviewer can recompute; no
criterion asks for a switch that brings an old bug back (before pictures come from the base commit's build);
no "compare a whole run with a video" spec (one side-by-side by the user does that better).

Write nothing else. Then stop.
