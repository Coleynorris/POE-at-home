# Agent loop

Builds the game one feature at a time, with no human in the loop until a feature is
blocked:

```
specs/NNN-*.md  ──►  Claude (opus, fresh session) implements it
                       │
                       ▼
              build.ps1 + capture.ps1  (the game takes its own screenshots)
                       │
       ┌───────────────┼────────────────┐
       ▼               ▼                ▼
  Antigravity       Copilot CLI       DeepSeek API (deepseek-review.py)
  web refs +        screenshots +     look + gameplay: screenshots
  screenshots       diff + tables     vs real pictures from the web
  vote 1            vote 1            vote 2
       └───────────────┼────────────────┘
   passing votes > half? │ no → every review goes back to Claude (up to 3 attempts)
                       ▼
   commit on the test branch  +  tick its TODO.md copy
```

When the specs run out, Claude writes the next one from `TODO.md` (`prompts/planner.md`).

## Files
| File | What it is |
|------|------------|
| `run-loop.ps1` | the loop |
| `build.ps1` | compiles `src/` into `out/agent` |
| `capture.ps1` | runs one capture scenario: `java -Dcapture.dir=… -Dcapture.scenario=…` |
| `antigravity-wait.ps1` | only for `-AntigravityMode session`: waits for a review request |
| `ANTIGRAVITY.md` | only for `-AntigravityMode session`: the prompt to paste in an Antigravity session |
| `deepseek-review.py` | the DeepSeek reviewer: calls its API with the screenshots and read-only tools (web search, web pages and pictures, zoom into a screenshot, read a repo file) |
| `prompts/` | implementer, planner, one reviewer prompt each (`reviewer-antigravity`: spec + look, `reviewer-copilot`: code + game data, `reviewer-deepseek`: look vs real gameplay) and the rules they share (`reviewer-charter`) |
| `specs/` | one feature each, with acceptance criteria (`001-…` is the example) |
| `references/` | how PoE 1 does it, with sources, one per spec |
| `state.json` | done / blocked per spec (ignored by git) |
| `runs/` | every attempt: prompts, logs, screenshots, diff, verdicts (ignored by git) |

The game side is `src/Engine/FrameCapture.java` (off unless `-Dcapture.dir` is set) and
`src/Exile/CaptureScenarios.java` (one scripted run per feature).

## Run it
0. On the PC with the game: fill in `GAME_DATA.md` (install folder, extracted files, our
   extraction scripts, the PoE data tool and an example query). Every agent reads it, and
   numbers must come from the game data.
1. Switch to the `test` branch (the loop refuses master/main, and a dirty tree).
2. Log in once to the Claude, Copilot and Antigravity (`agy`) CLIs. The loop starts all
   three by itself; the Antigravity reviewer runs headless with Gemini 3.8 Flash (High).
   For DeepSeek, set the `DEEPSEEK_API_KEY` environment variable (see HOW-TO-RUN.md).
   Without it the loop runs with the two other reviewers, and both must pass.
3. From the repo root:
   ```
   powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/run-loop.ps1 -MaxFeatures 1
   ```
   Do one feature first and look at `runs/` before letting it run with no limit.

Options: `-MaxAttempts 3`, `-AntigravityModel <id>` (see `agy models`),
`-AntigravityMode session` (hand reviews to an open Antigravity app session instead, with
`ANTIGRAVITY.md`), `-AntigravityMode gemini-cli`, `-CopilotModel <name>`, `-DeepSeekModel <id>`,
`-DeepSeekWeight 2`, `-NoDeepSeek`, `-NoPlanner`, `-PlannerModel opus` (specs are written with Sonnet by
default), `-FreshAttempts` (a new Claude session per attempt; by default attempts 2 and 3
continue the last attempt's session), `-Push`, `-Unattended`
(Claude skips permission prompts. Use it only if the allowlist keeps blocking it).

## Rules the loop enforces
- The implementer never commits; the script does, with the spec's title as the message
  and a check that the message names no AI tool.
- Reviewers are read-only: if the repo changes during a review, that review fails.
- The script builds and captures by itself; the implementer's own claims don't count.
- A rejected feature is kept as a WIP commit on `agent/<id>` and marked blocked, and the
  loop moves on to the next spec. Look at blocked ones yourself.
- Nothing goes to master: accepted features land on `test`, and the loop keeps its own
  tracked `TODO.md` copy there (started from the `todo` branch). Moving good work to
  master is your call, by hand.
