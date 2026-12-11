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
  old scenarios while the reviewers work (a few minutes, no tokens).
- `-MaxFeatures 1` = do one feature and stop. Without it the loop goes on while there is anything it can
  start: specs, the TODO's priority list, a blocked feature to retry, the backlog. `run-forever.ps1` keeps
  it going across usage limits, crashes (three restarts without progress at most) and idle hours.

## Reading the results
- Accepted: a new commit on `main` with the spec's title, then a `TODO: …` commit with the ticked item,
  `state.json`, and what the reviewers noted in `BACKLOG.md` and `spec-issues.md`.
- Rejected 3 times: the work is kept on the branch `agent/<feature>`, the spec is marked blocked in
  `state.json`, and the loop goes on. It retries the feature once by itself, two features later, after
  looking at the spec again. To retry it yourself: `-Retry <spec id>`.
- **Read `NEEDS-USER.md` first.** It is the one list of what only you can do: features blocked for good,
  TODO items the planner could not start and why, [USER] items, open decisions, and why the loop is waiting
  if it is. Nothing in it stops the loop: it works on what it can.
- **Read `spec-issues.md` now and then.** It lists the criteria reviewers waived and why (a wrong number
  in a spec, a limit the game data can't meet), the specs the lint blocked, and every change the loop made
  to a spec by itself (SPEC REPAIRED, with the changed lines).
- Everything else (screenshots, reviews, logs, the smoke run): `tools/agent-loop/runs/<date>-<feature>/`.
- `status.ps1` prints where the loop is.

## When Claude runs out of usage
The loop stops by itself (exit code 3) and commits nothing; `runs/STOPPED.txt` says why. Run the same
command again when the limit resets: it resumes the implementer's session, or runs only the reviews
that are missing. To start that feature over instead, delete `runs/resume.json`.

## When the loop has nothing to do
It exits with code 5 and writes why at the top of `NEEDS-USER.md`. `run-forever.ps1` pulls and looks again
every hour, so adding or unticking an item in TODO.md's priority list (and pushing it) is enough to start
it again.

## Checking the game yourself
- Play it: run `Exile.App` from IntelliJ. Add `-Ddev=true` to the VM options for the test keys
  (N level up, H hurt, T test item, J testing kit, Y UI kit, G debug boxes, L reload). F3 shows the
  information text (area and monster lines, FPS, key help) in any mode.
- Did something break? `powershell -NoProfile -File tools/agent-loop/smoke.ps1` (add `-Full` for 38 scenarios).
- After a refactor: record `smoke.ps1 -OutDir <folder>` before, then `smoke.ps1 -Baseline <folder>` after;
  exit code 0 means every scenario's notes are the same apart from timings.
- After changing the loop's rules: `powershell -NoProfile -File tools/agent-loop/test-gate.ps1`.
- After changing the loop itself: `powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/test-loop.ps1`
  (the whole loop in throw-away repositories with a script playing Claude; about 12 minutes, no tokens).

## Working on the code while the loop runs
The loop switches branches in this folder, so nothing else can work here while it runs. Use a second
folder on the same repository instead (a git worktree): from this folder,
`git worktree add ..\projet-refactor -b refactor/<name> main`, work and commit there, push the branch so
it is not only on this PC, and merge it into `main` when the loop is paused or between features (the loop
pulls `main` at each start). `out/agent`, the captures and the smoke set are per folder, so both can build
and play at the same time. Remove it afterwards with `git worktree remove ..\projet-refactor`.

## Add a feature yourself
Copy the newest `specs/NNN-…md` and its `references/NNN-…md`, give them the next number, and edit them.
The front matter needs `id`, `title` (the commit message), `todo_item`, `completes_item: yes | no`,
`reference` and `scenarios`.
