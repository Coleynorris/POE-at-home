# Agent loop: bugs and problems since the 2026-12-08 rework

Written 2026-12-10 for a fresh reviewer of the loop in `tools/agent-loop/`. Sections 1 to 3 cover
2026-12-08 19:07 to 2026-12-10 ~15:30, specs 115 to 125. Section 3b adds what came up in earlier
conversations, from 2026-11-16 through the rework. Every claim points to a commit, a log or a run folder under
`tools/agent-loop/runs/`, so you can check it. Where a fix was made, review the fix too: none of them was
reviewed by anyone but the author.

## 1. What the rework changed (2026-12-08)

| Commit | Change |
|---|---|
| `5ec3640` | Smoke set of old scenarios, seeded dice for scripted runs |
| `5c2c2ab` | Loop: smoke gate after every build, a pass rule the script checks, tracked records |
| `4e0093f` | Prompts: one reviewer charter table, criteria with three states |
| `d380567` | Loop docs rewritten; files of the removed reviewers deleted |
| `75b3e94` | Capture scenarios moved out of the game into `test/scenarios`, one class per feature |
| `081f2d2` | Unit tests for the game's rules, run by the smoke script |
| `fae0aca` | Game split into sub-packages (actors, combat, effects, items, ui, world, audio, tools) |
| `5144c2e` | Structure rules, refactoring allowed in what a feature touches, a refactor round every 10 features |
| `72cefb7` | The implementer may run the unit tests script |
| `c764114` | Loop files the implementer changed are put back; smoke-list changes shown to the code reviewer |

## 2. Outcome since the rework

| Spec | Attempts | Wall time | Result | Note |
|---|---|---|---|---|
| 115 invisible walls | 2 | long (paused over a day) | accepted | attempt 1 failed AC5 on all 3 reviewers |
| 116 vendor windows | 1 | 52 min | accepted | first blocked by a spec-lint bug (P1) |
| 117 sell window look | 1 | 195 min | accepted | loop killed once (P2), false usage stop (P3) |
| 118 sell window offers | 1 | 33 min | accepted | |
| 119 character panel | 1 | 69 min | accepted | |
| 120 stash + Escape menu | 1 | 60 min | accepted | reviewers waived an AC (P10) |
| 121 world panel | 2 | 60 min | accepted | |
| 122 NPC talk window | 2 | 46 min | accepted | attempt 1: spec named a scenario that doesn't exist (P9) |
| 123 passive tree | 2 | 52 min | accepted | |
| 124 melee skill effects | 3 | 444 min | **blocked**, then retried | P4, P5, P6, P7, P8 |
| 125 map exit/waypoint icons | 1 | ~2 h 15 | accepted | P6, P7 |
| 124 retry | 1 | 2 h 30 | accepted 3 of 3 (`9df2844`) | P7 cost 1 h 40 of it |

A feature that goes smoothly takes 30 to 70 minutes, the same as before the rework (specs 104 to 112:
28 to 66 min). The time lost came from stops and failed runs, not from the new gates. The smoke gate
costs 3 to 7 min per attempt (`smoke.log` timestamps).

## 3. Problems

Status: **FIXED** (fix committed, review it), **OPEN** (not fixed), **OPS** (how the loop was run, not
the loop's code).

### P1. Spec lint missed a "Capture scenarios" heading with text after it (FIXED)
- What: `loop-gate.ps1` found the section only when the heading line ended right after "Capture
  scenarios". Spec 116 had more text on that line, so every scenario was "neither in the game nor
  described" and the spec was blocked (`881975a`, `spec-issues.md` under 116).
- Fix `ae7920d`: the regex allows text after the heading (`loop-gate.ps1` ~line 149); a test case was
  added in `test-gate.ps1`.

### P2. The loop died when the Claude desktop app restarted (OPS, FIXED)
- What: the loop was started with Start-Process from a Claude Code session in the desktop app, so it was
  that app's child. The app restarted at 19:22 on 12-09 and took the loop with it, mid-feature 117.
- Fix: the loop is now started through WMI (`Win32_Process.Create`), whose parent is WmiPrvSE. The token
  comes from the user's `CLAUDE_CODE_OAUTH_TOKEN` variable, so the loop needs no interactive sign-in.

### P3. A finished implementer answer was read as "out of usage" (FIXED)
- What: `Test-OutOfQuota` searches the whole implementer log for patterns like `usage limit`. The
  implementer's own text contained those words, so a finished attempt was treated as a usage stop
  (12-09 21:51, `forever-20261209-215059.log`). The resume message also told Claude it had hit a usage
  limit.
- Fix `d45e52e`: the implementer counts as out of usage only when `claude` exited non-zero and the log
  matches. The resume message is neutral.
- Still assumed, never tested: `claude -p` exits non-zero on a real usage limit.
- Review point: reviewers still use the pattern-only test (`Test-OutOfQuota $reviewLog`), so a reviewer
  that quotes the words can still cause a false stop.

### P4. A build that failed without output crashed the loop (FIXED)
- What: 12-10 04:46, spec 124 attempt 1. `build.ps1` failed and printed nothing, so `build.log` was never
  created. The feedback line called `Read-Text` on the missing file, threw, and run-loop exited 1;
  run-forever stopped for good (`forever-20261210-012411.log`). The build passed when rerun by hand. Root
  cause unknown: maybe a game window the implementer started still held `out/agent`.
- Fix `15e46b2`: a failed build is retried once after 30 s; missing build or capture logs are read with
  `Read-TextOr`.
- Open: why the build printed nothing is not known.

### P5. A spec edited mid-feature never reached the implementer (FIXED, but not the cause it was blamed for)
- What: attempts 2+ continue the implementer's Claude session with a short message and never point it
  back to the spec. The spec of 124 was edited by hand after attempt 1 to allow changing Molten Strike's
  ball landing distance; nothing told the session.
- Fix `cf204d8`: the spec text is kept at the start of the feature. Before each new attempt the loop
  compares it, and if it changed, the feedback starts with the changed lines and an order to re-read the
  spec (`Get-TextDiff`).
- Correction: attempts 2 and 3 of 124 did not fail for this reason. See P6.

### P6. An implementer that crashed was not noticed, and its attempt was reviewed anyway (OPEN, most costly)
- What: in spec 124 attempts 2 and 3, the implementer's `claude` call hung about 24 minutes, then
  ended with `API Error: Connection dropped (ECONNRESET)`. Each `implementer.log` is 296 bytes, that line
  only; no `implementer-summary.md` was written. The loop went on to build, smoke, capture and three
  reviews of the unchanged code. All three reviewers wrote "nothing changed since the last attempt", and
  the feature was blocked after its 3rd attempt. That cost 2 of 3 attempts and about 1 h 15.
- Evidence: `runs/20261210-032230-124-melee-skill-effects-vs-real-game/attempt-2/` and `attempt-3/`
  (empty `changes-since-*.diff`, 296-byte `implementer.log`).
- Likely cause: the continued session is very large (the 124 implementer transcript reached 32 MB
  because of the pictures it read), so each resumed request is huge; see P7.
- Needed: after the implementer runs, check that it ended properly: exit code, summary file written,
  no `API Error`. If not, retry or resume it (same handling as network errors for reviewers) instead of
  using up an attempt. Maybe also start a fresh session when the old one gets too big.

### P7. Big screenshots stall Claude's connection until it drops (FIXED for reviewers, OPEN for the implementer)
- What: comparison PNGs are 6 to 7 MB (88 MB per feature for 124). A reviewer that opens several at once
  (claude-look) stalls for about 20 minutes, then gets `ECONNRESET`. It happened on spec 125 (12:02 to
  12:47) and on the 124 retry (13:41, 14:01, 14:31, 15:00: four runs, about 1 h 40). claude-code and
  claude-data open no pictures and never failed.
- Fix `82bc18a`: before the reviews, every picture over 1 MB or 1600 px wide is copied as a JPEG at most
  1600 px wide (quality 88) into `attempt-N/review-copies/`. The prompts list the copies and say not to
  open the PNGs. For 124 that is 4.7 MB instead of 88 MB.
- Open: the implementer still reads full-size PNGs (its own captures and the video frames), which is the
  likely cause of P6. `capture.ps1` could write smaller pictures, or the implementer prompt could ask for
  the review copies.
- Confirmed: with the copies, claude-look finished its 124 review in about 9 minutes (15:25 to 15:34),
  after four failed runs without them.

### P8. A reviewer error was handled like running out of usage (FIXED)
- What: a reviewer that wrote no verdict got one more run, then the loop stopped with exit 3, the code
  for "out of usage". run-forever then waited 20 minutes and restarted. For a network drop that is too
  few retries and a full stop.
- Fix `cf204d8`: `Test-NetworkError` (ECONNRESET, ETIMEDOUT, 5xx, overloaded, ...) gives up to 4 more
  runs after 60, 180, 300 and 600 s. Other errors still get one more run.
- Review point: with P7 each failing run can hang about 20 minutes, so the 4 retries can take over 2 h.
  There is no timeout on a `claude` call.

### P9. The planner writes specs that contradict themselves or the game (OPEN)
`spec-issues.md` has entries for every spec from 116 to 125. Examples:
- 124: AC2 asks Molten Strike's ball distance to be within 20 % of the video, while Scope and Out of
  scope forbid changing the number that sets it. It could not pass; all three reviewers failed it 3 times.
- 122: lists `npc_speech_scrolled` as a capture scenario, but it is only a shot inside `npc_speech`, so
  attempt 1 failed with "Unknown capture scenario".
- 125: asks for one minimap shot with both town exits, but they are 104 tiles apart and the minimap
  shows 67.
- 119: "the notes stay the same", while the spec's own goal changes their order.
- 123: "behaviour unchanged" against the game's wording "Click to unallocate".
- 118, 122: rules that the real frames contradict (Cancel enabled only with items; a Goodbye row).
- 125: the front matter names a reference file while the Reference section says "(no reference file)".

The spec lint (`loop-gate.ps1`) checks structure only. A check of a spec against itself (each AC
reachable given Scope and Out of scope) before the implementer starts would have saved spec 124.

### P10. Reviewers waive criteria themselves (OPEN, a judgement call)
- 120: claude-data passed although AC2 (menu height 200 px against 280) was out of limits, "because the
  project has no shop and no log-in screen".
- 125: all three passed with one shot per door instead of the one shot AC1 asks for.
- 124 retry: claude-data: "AC6 is waived for the ball ...".
- Mostly sensible, since the spec was wrong (P9), but then the rule "all criteria met" is not what
  decides. Decide whether reviewers may waive, and how they must record it.

### P11. The watcher missed slow failures (OPS, FIXED)
- What: `watch-loop.ps1` (a token-free background check every 5 min) woke the session only if the loop
  process died or nothing was written for 150 min. P7's failing reviewer wrote a log every ~30 min, so
  1 h 40 lost went unnoticed. Separately, on 12-10 04:46 the watcher did wake the session for P4, but the
  session did not act until 08:40, so the loop was down for 4 h.
- Fix `5824cd4`: it also wakes the session when one feature runs longer than 3.5 h.

### P12. Smaller points
- The implementer spawns helper agents and background timers and waits for them ("Waiting for the frame
  agent", "That notification was only my idle wait timer"); implementer attempt 1 of 124 took 74 min.
  Worth checking whether that waiting is useful.
- 125: the implementer repainted exit tiles from gold to ground colour, which the spec didn't ask for.
  The reviewers saw it and let it pass.
- When the spec of a blocked feature is edited, the change is untracked under `tools/agent-loop/specs`
  until the WIP commit. `Restore-LoopFiles` only puts back tracked files (`--diff-filter=MD`), so it is
  kept, but by luck rather than by design.
- run-forever started at 15:44 on 12-08 and stopped at once: the planner wrote no spec because every open
  item was paused or needed the user (`forever-20261208-154458.log`). Correct behaviour, but the loop
  needs the TODO to keep work it can do.

## 3b. Problems from earlier conversations (2026-11-16 to 2026-12-09)

From the user's earlier Claude Code sessions about the loop and the rework. The first Fable review is
`C:\Projects\fable-review\REVIEW.md`, its fix run's report `C:\Projects\fable-review\FIX-REPORT.md`
(both outside the repo). Read them for the "before" picture.

### E1. The first Fable review crashed on a big screenshot (12-08), the same cause as P6/P7
The review run (Agent SDK) opened `first_run_strand_overview.png` from spec 113's run, 7.7 MB. The reply
was over the SDK's 1 MB message limit and the run died with no report (about $2 lost). The fix then was
only to raise the limit in `C:\Projects\fable-review\run_review.py`. Big pictures were already a known
problem on 12-08; nothing in the loop changed for them until `82bc18a` on 12-10.

### E2. The first review's loop findings, which the rework was meant to fix (check they stay fixed)
- No regression check: only the new feature's scenarios ran; `town_npc_talk` was crashing when spec 114
  was pushed. Fixed by the smoke gate (`5c2c2ab`).
- Reviewers passed unmet criteria: the script trusted "pass" and fidelity, never each criterion; on 114 all
  three marked AC3 met while writing it was missed. Fixed by the script's own pass rule, **but** the
  rework added a `waived` state, and P10 shows reviewers using it freely.
- Ticks overstated progress: the planner set its own pass bar (fidelity 6 on most specs), and one slice
  ticked a whole TODO item (QA06 "every panel", QA07 "every gem"). Fixed: fidelity fixed at 7, QA06/QA07
  unticked (`b634c34`), a slice no longer ticks the item.
- Findings lost: bugs reviewers mentioned without failing stayed in `runs/`, which isn't committed. Fixed
  with `BACKLOG.md` and `spec-issues.md`.
- Token waste: a full planner session just to say "nothing left"; the "compare a whole run with a YouTube
  video" specs (113, 114); the implementer re-running old scenarios by hand. The planner was told not to
  write the video-run kind of spec. The rest should be checked.
- The loop forbade refactoring, so code grew by copy-paste (`CaptureScenarios.java` 74k lines, `ZoneScene`
  5,700 lines). Fixed by the refactor, structure rules and RF01 every 10 features. RF01 is due soon
  (`state.json`: 8 of 10).

### E3. Bugs found in Fable's loop rewrite before it ran (12-09, fixed in `c764114`)
- The implementer could edit `tools/agent-loop` (gate, prompts) unseen: the prompt forbade it, nothing
  enforced it, and those files were left out of the reviewers' diff. The loop now puts them back after
  every attempt (`Restore-LoopFiles`); smoke scenario lists are shown to the code reviewer instead.
- Retry feedback was built before the "every reviewer must pass" rule was set, so that line was empty.
- The Blender path in the implementer prompt had a hidden control character instead of a backslash.

### E4. Open design decision: claude-look's fidelity cap
Without a real picture claude-look may give at most fidelity 6, but passing needs 7, so such a feature
can never pass. The user kept the rule on 12-09 (a missing picture should be supplied, not guessed). Watch
for features that block on it; QA07's remaining gems need video frames for this reason.

### E5. The rewritten loop was never test-run before running unattended
On 12-09 the advice was to run one feature (`-MaxFeatures 1`) first. Its first real runs hit P1 (spec
lint) and P3 (false usage stop). Problems in a rewritten loop only show up on real runs, so the loop
needs a dry-run mode or tests that drive `run-loop.ps1` end to end, not only the gate (`test-gate.ps1`).

### E6. The loop sat idle for days
- 12-08 17:37: the planner found nothing to do because the TODO scope was still "Strand and Lioneye's
  Watch only" (set 11-20); all later zones were paused. Fixed 12-09 by opening all of Act 1 (step 11).
- Nov 21–26, Nov 30, Dec 5–7: idle because of usage limits or nobody restarting it. About 115 features in
  11 running days over 3 calendar weeks.
- Zone maps waited on user screenshots (Z02–Z16-CAP); all were supplied 12-09.

### E7. Game bugs the loop's checks never caught; the user found them by playing (12-09)
- Hillock (a boss) came back after a reload or after 10 minutes away: rebuilding the Strand ignored the
  saved "Hillock killed" flag. Fixed `e67342f`.
- No level-up sound. Fixed `929a197`.
- Debug boxes showed in normal play (`Config.DEBUG = true` in the engine) and test keys worked in
  normal play. Fixed `edf6292`, `66f5542` (`DevMode.DEV` switch).
- A wall on the right at the start of the game drawn see-through (only its shadow showed); a TODO item
  the user added.
- The loop's scenarios check each feature on its own and never play a session as a player would:
  reload a save, leave and come back, die, level up. A few "play like a user" smoke scenarios would catch
  this kind of bug.

### E8. Refactor and loop can't run at the same time
Both work in `C:\Projects\projet-final-coleynorris` (one checkout, branch switching), so the refactor had
to wait for the loop to stop, and the loop for the refactor. The refactor branch was local only, which
confused the user. RF01 rounds inside the loop avoid this; a git worktree for side work would too.

## 4. Suggested order of work
1. P6: detect a failed implementer run and retry or resume it without spending an attempt.
2. P7 for the implementer: smaller captures, or review copies for it too.
3. P9: check each spec against itself before implementing.
4. A timeout on every `claude` call (P8 review point).
5. P10 and E2: write down the rule for waivers.
6. E5 and E7: an end-to-end dry run of the loop, and a few "play like a user" smoke scenarios.
7. Review the fixes listed above: `ae7920d`, `d45e52e`, `15e46b2`, `cf204d8`, `82bc18a`, `5824cd4`.

## 5. Where to look
- Loop: `tools/agent-loop/run-loop.ps1`, `run-forever.ps1`, `loop-gate.ps1`, `watch-loop.ps1`,
  `prompts/*.md`.
- Runs: `tools/agent-loop/runs/<date>-<spec>/attempt-N/` (implementer log and summary, `build.log`,
  `smoke.log`, `capture.log`, `verdict-*.json`, reviewer logs, `review-copies/`).
- Runner logs: `tools/agent-loop/runs/forever-*.log`. Spec problems: `tools/agent-loop/spec-issues.md`.
  State: `tools/agent-loop/state.json`.
