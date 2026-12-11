# Write the next feature spec

You plan work for an unattended agent loop that builds a PoE 1–style ARPG (Java, Doctrina
engine, `src/Engine` + `src/Exile`; `docs/STRUCTURE.md` says how the code is laid out). Don't write or
change any code. Nobody can answer a question: decide, and write down what you decided.

## Read
- The part of the plan you need: `{{TODO}}` (how to read it, the binding "Decisions" table, the priority
  order, and the next open items in full). The whole plan is `{{FULL_TODO}}`: open it only for an item a
  "Needs" line names, and read only that item.
- What reviewers found on accepted features that did not fail them: `{{BACKLOG}}`. When an open line there
  belongs to the item you pick (same panel, skill or zone), put it in the spec's scope and name it.
- Specs written so far: `{{SPECS_DIR}}`; their status: `{{STATE}}` (done / blocked).
- `tools/agent-loop/GAME_DATA.md`: where the game files and the PoE data tool are. Look
  up the real numbers there while writing the reference, and name the table/row:
  `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`
  (and `cut_ui_piece.py --find "<regex>"` for the names and sizes of UI art pieces).
- An example of the format: `{{EXAMPLE_SPEC}}`, and its reference file in `{{REFS_DIR}}`. Copy its
  layout, not its mistakes: `{{SPEC_ISSUES}}` lists what was wrong with earlier specs (search it for the
  example's id before you copy anything from it).
- Enough of the code to know what already exists. Many TODO items are partly done; the
  TODO's notes say what's missing.

## What to plan: {{MODE}}
**When this says "the priority list":** take the first item under "The next items you may take" in
`{{TODO}}` (they are in priority order, unchecked and not waiting for the user) that meets the rules below,
or, when that item still needs an unfinished one (its "Needs" line), that needed item first. Never pick
an item that section marks as paused or out of the current scope. The item must:
- not need the user (not "Check on screen (user)", nothing that needs someone to play the real game,
  nothing still open under "Open decisions"). Reading the installed game's files with the tools in
  GAME_DATA.md is fine;
- be showable in screenshots, or in logged values for logic features, by a capture scenario;
- fit in one session (if an item is too big, take its first useful slice);
- not be blocked in the status file (a blocked slice doesn't block the item's other slices).

**When it says "backlog":** nothing in the priority list can be started. Write a spec that fixes open
lines (`- [ ]`) of `{{BACKLOG}}` instead: pick up to five that touch the same panel, skill or zone and that
a capture scenario can show, preferring real bugs ("fix") over differences from the game. Leave
`todo_item` out of the front matter, start the title with "Backlog:", and tick the lines you took in
`{{BACKLOG}}` (change `- [ ]` to `- [x]` on those lines and add ` (spec NNN)` at their end; change nothing
else in that file).

**If you write no spec** (no item offered can be started; nothing in the backlog is worth a spec), write
`{{NOTES}}` instead: one line per item you were offered, `<item id>: <why it can't be started, and what
would unblock it>`. The loop then skips those items, offers you the next ones, and shows your lines to
the user. Don't stop without writing either a spec or that file.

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

## Write
1. `{{SPECS_DIR}}/<NNN>-<short-name>.md`, numbered after the highest existing spec, in the same format as
   the example. Front matter:
   - `id`; `title` = the commit message: short, plain English, no AI names;
   - `todo_item` = the exact text after `- [ ] ` at the start of the TODO line, enough to be unique;
   - `completes_item` = `yes` when this spec finishes everything the TODO item asks, `no` when it is only
     one slice of it: with `no` the loop leaves the item unchecked and adds a "Done so far" line under it,
     so read those lines to pick the next slice, and never redo a slice that is done;
   - `reference` = the bare file name of the reference (`<NNN>-<short-name>.md`, no folder);
   - `scenarios` = the capture scenarios the loop plays for the reviewers. No `min_fidelity`: the bar is 7.

   Then Goal, Scope, Out of scope, Acceptance criteria (AC1, AC2, ... each on a line starting with its
   id), Capture scenarios (what each one sets up and shoots; mark the ones to create with "(new)"), and
   Allowed differences.
2. `{{REFS_DIR}}/<NNN>-<short-name>.md` with how PoE 1 does it: facts and numbers with a source each (game
   data table/row first, poewiki.net second) and what to look for in reference pictures. Mark anything
   you couldn't verify as **unverified**.
   **Find the reference pictures yourself, now.** When the spec compares a look with the real game, name
   in the reference the real pictures to compare with: a file in `C:\Projects\poe-extract` (the user's own
   screenshots), or a gameplay video's id and the seconds that show it. Find the video with
   `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` and save its frames with
   `video-frames.py frames <id> <start> <end> [every]` (open two or three to make sure they show the
   thing; PoE 1, not PoE 2). The frames stay on disk, so the implementer and the reviewers open the
   same ones instead of each searching again. What you found no real picture for goes under "Out of
   scope" with "no reference found", not into a criterion.

## Size
One attempt of the implementer should pass. Of the last eleven specs, five needed a second or third
attempt, and the one that covered three skills at once needed four. So: at most eight criteria, one
panel, skill, monster or system per spec, two small slices of the same kind at most. When in doubt,
write the smaller spec: the next slice costs one more short planning run.

## Every criterion must be passable and checkable
Most rejected attempts and waived criteria so far came from the spec, not from the code. Before you
finish, go through the acceptance criteria one by one:
- **It names its measure, its limit and where a reviewer reads it** (a screenshot and the area, or the
  `notes.txt` line the scenario logs). A reviewer must be able to recompute it; "looks right" is not a
  criterion.
- **It can hold together with everything else in the spec.** Read it against Scope, Out of scope,
  Allowed differences and each other criterion. A criterion that asks for a number while Scope or Out
  of scope forbids changing what sets that number can never pass (spec 124 was rejected three times for
  this). "Unchanged" or "the notes stay the same" must list what stays the same, given what the spec
  itself changes (spec 119: the goal reordered the lines the criterion froze).
- **Its limit is reachable with the game's own numbers.** Work it out from the data or the code and write
  the arithmetic in the reference: a peak particle count from the file's rates and lifetimes; whether
  two things fit in one shot (spec 125 asked for both town exits on a minimap that shows 67 tiles; they
  are 104 apart); whether 12 cells of 53.29 px fit a 637 px field (spec 118). Give a limit about 50 %
  room over the computed value.
- **No way out that the implementer decides.** Don't write "or listed as not fixable", "UNVERIFIED when
  no frame is found" or "unless impossible" into a criterion: the implementer then decides its own
  pass. Decide now instead: a difference you accept goes under Allowed differences, by name; a thing with
  no reference picture goes under Out of scope.
- **Speed criteria** are absolute and measured in the same capture, never "no more than X ms slower
  than before". Give a limit with room, not one a 0.1 ms swing can break.
- **No criterion measured only by a check the implementer writes about its own work** without a logged
  value a reviewer can recompute, and none that asks for a switch that brings an old bug back (before
  pictures come from the base commit's build).
- Don't write an "earlier scenarios still run" criterion (the loop replays the smoke set itself), and
  no "compare a whole run with a video" spec.

Then check the rest as the loop's lint will: every name under `scenarios` is a scenario, not a
screenshot's name: either it is registered in the game (search `test/scenarios` for
`register("<name>"`) or it is described under "Capture scenarios" as one to create; `todo_item` is the
start of an unchecked TODO line; every table row you cite was looked up with `lookup.py` in this
session; every rule you state about the real game agrees with the reference pictures you opened.
A second session checks the spec against itself after you; what it finds comes back to you to fix.

Write nothing else. Then stop.
