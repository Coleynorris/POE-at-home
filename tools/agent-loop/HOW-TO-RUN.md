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
   web; its vote counts double):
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
- Votes: DeepSeek 2, Antigravity 1, Copilot 1. A feature is accepted when the reviewers
  who pass it have more than half of the votes: DeepSeek and at least one other. Without
  `DEEPSEEK_API_KEY` (or with `-NoDeepSeek`), Antigravity and Copilot must both pass.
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

## Good to know
- The loop never touches `master`. Moving a good feature to master is up to you.
- On `test` the loop keeps its own `TODO.md`. When you go back to master
  (`git switch master`), get your real TODO back with:
  `git restore --source origin/todo --worktree TODO.md`
- Add a feature yourself: copy `specs/001-…md` and `references/001-…md`, rename them
  `002-…`, and edit them. With no specs left, Claude writes the next one from TODO.md.
- A review gets up to 45 minutes. To use an open Antigravity app session instead of the
  CLI, add `-AntigravityMode session` and paste `ANTIGRAVITY.md` into it.
