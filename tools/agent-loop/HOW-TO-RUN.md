# How to run the agent loop (short version)

## Once, to set up
1. Get the code:
   ```
   git fetch
   git switch test
   ```
2. Fill in `tools/agent-loop/GAME_DATA.md`: where the game, the extracted files, our
   scripts and the PoE tool are. (Or give `HANDOFF-main-pc.md` to Claude and let it do this.)
3. Check that these commands work in a terminal:
   `java -version`, `javac -version`, `claude --version`, `copilot --version`, `agy --version`
4. Log in once in each tool, if not done already: `claude`, `copilot`, `agy`.
5. DeepSeek (third reviewer, judges the look and gameplay against real pictures from the
   web, and tells Claude what to change to match the real game):
   - Make an API key at https://platform.deepseek.com (API keys) and add some credit
     (Top up). The API is paid per use and separate from the free chat app.
   - Save the key for your user, then open a **new** terminal:
     `setx DEEPSEEK_API_KEY "sk-..."`
   - Check it: `python -X utf8 tools/agent-loop/deepseek-review.py --ping`
     (prints `model deepseek-flash…: 'ready'`).

## Each time you run it

**One PowerShell terminal in the project folder runs everything**
```
git switch test
powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/run-loop.ps1 -MaxFeatures 1
```
- Claude (writes the code), Antigravity (`agy`, Gemini 3.8 Flash), Copilot and DeepSeek
  (through its API) start by themselves from this terminal. You don't open them.
- A feature is accepted only when **all** reviewers pass it. When DeepSeek finds it doesn't
  match the real game, its step-by-step instructions are the first thing Claude gets for
  the next attempt. Without `DEEPSEEK_API_KEY` (or with `-NoDeepSeek`), Antigravity and
  Copilot must both pass.
- The game window opens and closes by itself a few times. Don't close it. To keep it on
  your second monitor (and out of your way: it doesn't take the keyboard), run this in
  the same terminal first: `$env:EXILE_CAPTURE_MONITOR = '1'`
- `-MaxFeatures 1` = do one feature and stop. Remove it to keep going until you stop it
  with Ctrl+C.

## Reading the results
- Accepted: a new commit on the `test` branch (`git log --oneline test`).
- Rejected 3 times: the work is kept on the branch `agent/<feature>`, and the loop goes
  on to the next feature.
- Everything (screenshots, reviews, logs): `tools/agent-loop/runs/<date>-<feature>/`.
- Done / blocked list: `tools/agent-loop/state.json`. To retry a blocked feature, delete
  its entry there.

## When a tool runs out of usage
The loop stops by itself (exit code 3) and commits nothing. A Windows notification and the
terminal say which tool stopped and what it said, including when its limit resets. The
same text is saved in `tools/agent-loop/runs/STOPPED.txt`.
- **A reviewer** (Antigravity, Copilot, DeepSeek) ran out: Claude's code stays as it is.
  When the limit resets, run the **same command again** without changing anything (stay
  on the `agent/<feature>` branch it left you on). The loop keeps the verdicts already
  written and runs only the missing reviews. Claude doesn't write the code again.
  To start that feature over instead: delete `tools/agent-loop/runs/resume.json`, then
  `git stash -u` and `git switch test`.
- **Claude** ran out while writing the code: its unfinished code stays as it is. When the
  limit resets, run the **same command again**: the loop resumes Claude's same session, so
  it carries on where it stopped without reading everything again. (If that session can't
  be resumed, a new one is told to build on the unfinished code.)
- **Claude** ran out while writing a new spec (the planner): nothing to keep. Run
  `git checkout -- .` if `git status` shows changes, then the loop command.

## Good to know
- To save Claude usage, attempts 2 and 3 of a feature continue attempt 1's Claude session
  (it already knows the code and goes straight to the reviewers' fixes), and new specs are
  written with Sonnet. The code itself is written with Opus.
- The loop never touches `master`. Moving a good feature to master is up to you.
- On `test` the loop keeps its own `TODO.md`. When you go back to master
  (`git switch master`), get your real TODO back with:
  `git restore --source origin/todo --worktree TODO.md`
- Add a feature yourself: copy `specs/001-…md` and `references/001-…md`, rename them
  `002-…`, and edit them. With no specs left, Claude writes the next one from TODO.md.
- A review gets up to 45 minutes. To use an open Antigravity app session instead of the
  CLI, add `-AntigravityMode session` and paste `ANTIGRAVITY.md` into it.
