# How to run the agent loop (short version)

## Once, to set up
1. `git switch main` and pull. The loop refuses `master` and a tree with uncommitted changes.
2. Fill in `tools/agent-loop/GAME_DATA.md`: where the game, the extracted files, our scripts and the PoE
   tool are on this PC.
3. Check that these work in a terminal: `java -version`, `javac -version`, `claude --version`, `python --version`.
   Log in once with `claude`.

## Each time you run it
```
powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/run-loop.ps1 -MaxFeatures 1
```
- One implementer session (Opus) and three reviewer sessions (Sonnet) start by themselves.
- No game window opens: captures play off-screen. After each build the loop also plays the smoke set of
  old scenarios, which takes about six minutes and no tokens.
- `-MaxFeatures 1` = do one feature and stop. Without it the loop goes on until the specs and the
  TODO's priority list are both empty. `run-forever.ps1` keeps it going across usage limits.

## Reading the results
- Accepted: a new commit on `main` with the spec's title, then a `TODO: …` commit with the ticked item,
  `state.json`, and what the reviewers noted in `BACKLOG.md` and `spec-issues.md`.
- Rejected 3 times: the work is kept on the branch `agent/<feature>`, the spec is marked blocked in
  `state.json`, and the loop goes on. To retry it: `-Retry <spec id>`.
- **Read `spec-issues.md` now and then.** It lists the criteria reviewers waived and why (a wrong number
  in a spec, a limit the game data can't meet) and the specs the lint blocked. Only you can fix a spec.
- Everything else (screenshots, reviews, logs, the smoke run): `tools/agent-loop/runs/<date>-<feature>/`.
- `status.ps1` prints where the loop is.

## When Claude runs out of usage
The loop stops by itself (exit code 3) and commits nothing; `runs/STOPPED.txt` says why. Run the same
command again when the limit resets: it resumes the implementer's session, or runs only the reviews
that are missing. To start that feature over instead, delete `runs/resume.json`.

## Checking the game yourself
- Play it: run `Exile.App` from IntelliJ. Add `-Ddev=true` to the VM options for the test keys
  (N level up, H hurt, T test item, J testing kit, Y UI kit, G debug boxes, L reload). F3 shows the
  information text (area and monster lines, FPS, key help) in any mode.
- Did something break? `powershell -NoProfile -File tools/agent-loop/smoke.ps1` (add `-Full` for 38 scenarios).
- After a refactor: record `smoke.ps1 -OutDir <folder>` before, then `smoke.ps1 -Baseline <folder>` after;
  exit code 0 means every scenario's notes are the same apart from timings.
- After changing the loop's rules: `powershell -NoProfile -File tools/agent-loop/test-gate.ps1`.

## Add a feature yourself
Copy the newest `specs/NNN-…md` and its `references/NNN-…md`, give them the next number, and edit them.
The front matter needs `id`, `title` (the commit message), `todo_item`, `completes_item: yes | no`,
`reference` and `scenarios`.
