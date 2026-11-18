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
   `java -version`, `javac -version`, `claude --version`, `copilot --version`
4. Log in once in each tool, if not done already: `claude`, then `copilot`.

## Each time you run it

**Window 1: Antigravity (reviewer 1)**
1. Open the project folder in Antigravity.
2. Choose the model **Gemini 3.8 Flash**.
3. Start a new agent chat and paste everything under the line in `tools/agent-loop/ANTIGRAVITY.md`.
4. Leave it open. It waits for work on its own.

**Window 2: a PowerShell terminal in the project folder (runs everything else)**
```
git switch test
powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/run-loop.ps1 -MaxFeatures 1
```
- Claude (writes the code) and Copilot (reviewer 2) start by themselves from this
  terminal. You don't open them.
- The game window opens and closes by itself a few times. Don't touch it, and don't
  move the mouse over it.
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
- If Antigravity isn't answering, the loop waits up to 45 minutes. To use the gemini CLI
  instead, add `-AntigravityMode gemini-cli`.
