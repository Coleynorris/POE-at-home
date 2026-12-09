# Agent loop

Builds the game one feature at a time, with no human in the loop until a feature is blocked:

```
specs/NNN-*.md ─► spec lint (script) ─► Claude (opus) implements it
                                          │
                                          ▼
                 build.ps1 ─► smoke.ps1 (old scenarios; any crash fails the attempt, no tokens)
                           ─► capture.ps1 (the spec's own scenarios: screenshots + notes)
                                          │
              ┌───────────────────────────┼───────────────────────────┐
              ▼                           ▼                           ▼
         claude-code                 claude-data                 claude-look
         engineer: bugs,             PoE 1 expert: content       art/UI director: screenshots
         structure, performance      and numbers vs the tables   vs real pictures
              └───────────────────────────┼───────────────────────────┘
        the script checks each verdict itself (loop-gate.ps1): verdict pass, no bugs,
        every criterion met (or waived with a reason), fidelity >= 7
                     all three pass?  no ─► the failed points go back to the implementer (up to 3 attempts)
                                          ▼ yes
   commit on main + tick TODO.md + state.json + BACKLOG.md / spec-issues.md (+ push with -Push)
```

When the specs run out, a script check looks for the next open items of TODO.md's priority list. If there
is one, Claude writes the next spec from them (`prompts/planner.md`); if none, the loop stops without
starting a planner session.

## Files
| File | What it is |
|------|------------|
| `run-loop.ps1` | the loop |
| `loop-gate.ps1` | the rules: when a review passes, the spec lint, what the planner is given |
| `test-gate.ps1` | checks those rules without running the loop (run it after changing them) |
| `build.ps1` | compiles the game (`src/`, and the capture scenarios) into `out/agent` |
| `capture.ps1` | plays one capture scenario: `java -Dcapture.dir=… -Dcapture.scenario=…` |
| `smoke.ps1`, `smoke-scenarios.txt`, `smoke-ignore.txt` | the regression gate: builds, runs the unit tests, plays about 20 old scenarios (38 with `-Full`); `-Baseline <folder>` also compares each scenario's notes with an earlier run (for refactors) |
| `prompts/` | implementer, planner, the three reviewers, and the rules they share (`reviewer-charter.md`) |
| `specs/`, `references/` | one feature each, with acceptance criteria; how PoE 1 does it, with sources |
| `state.json` | done / blocked per spec (tracked: a fresh clone knows what is done) |
| `BACKLOG.md` | what reviewers found on accepted features that did not fail them (tracked; the planner reads it) |
| `spec-issues.md` | waived criteria and problems in specs (tracked; for you: only a human fixes a spec) |
| `runs/` | every attempt: prompts, logs, screenshots, diff, verdicts (ignored by git) |
| `web-cache.py`, `deepseek-review.py`, `video-frames.py` | the reviewers' cached web and video-frame access (`deepseek-review.py` is only used for its fetch functions) |
| `run-forever.ps1`, `launch.ps1`, `pause-loop.ps1`, `status.ps1` | run it unattended, pause it, see where it is |
| `GAME_DATA.md` | where the game files, the extracted tables and the scripts are on this PC |

The game side is `src/Engine/FrameCapture.java` (off unless `-Dcapture.dir` is set) and the capture
scenarios (see `docs/ARCHITECTURE.md` for where they live).

## Run it
See `HOW-TO-RUN.md`. In short, on `main` with a clean tree:
```
powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/run-loop.ps1 -MaxFeatures 1
```
Options: `-MaxAttempts 3`, `-NoPlanner`, `-PlannerModel opus`, `-ReviewerModel sonnet`, `-FreshAttempts`,
`-Retry <spec id,...>`, `-Push`, `-NoSmoke` (debugging the loop only), `-Unattended`.

## Rules the loop enforces
- The implementer never commits; the script does, with the spec's title as the message and a check that
  the message names no AI tool.
- Reviewers are read-only: if the repo changes during a review, that review fails.
- The script builds, plays the smoke set and captures by itself; the implementer's own claims don't count.
- The script, not the reviewer, decides a pass: one criterion `not_met` fails the feature, a `waived` one
  needs its reason (which lands in `spec-issues.md`), and the fidelity bar is 7 for every spec.
- A retry of a blocked feature is judged by all three reviewers; one that passed before sees only the
  changes since.
- A spec with a problem the script can see (no `completes_item`, a scenario that neither exists nor is
  described) is blocked before any agent reads it.
- A rejected feature is kept as a WIP commit on `agent/<id>` and marked blocked, and the loop moves on.
- Every tenth feature is a refactor spec (TODO.md, item RF01; `loop-gate.ps1` counts the features accepted
  since the last spec named `<number>-refactor-...` and tells the planner when one is due; `docs/STRUCTURE.md`
  holds the rules the code follows): its acceptance is the smoke set giving the
  same notes as before (`smoke.ps1 -Baseline`) with less code.
