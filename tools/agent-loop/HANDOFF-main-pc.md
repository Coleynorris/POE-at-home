# Handoff: finish setting up the agent loop on this PC

You are a Claude Code session on the PC that has Path of Exile 1 installed, the extracted
game files, our extraction/conversion scripts, and the PoE data tool. Another session wrote
an agent loop in `tools/agent-loop/` on a PC without the game. Your job is to adapt it to
this PC and test it piece by piece. **Don't run the full loop until steps 1–6 pass.**

## Rules (from the user, binding)
- Work on the `test` branch only. Never commit or push to `master`/`main`. The loop
  refuses master too; keep it that way.
- No AI attribution anywhere: no `Co-Authored-By`, no "Generated with", no session links,
  in commits, comments or files. Check each commit message before committing.
- Read the game's files offline and read-only. No memory reading, no injecting into the
  game client, no input automation of the real game.
- Commit when a step works, with short plain-English messages, and push `test` at the end.

## What exists (read these first)
- `tools/agent-loop/README.md`: the design. `HOW-TO-RUN.md`: the user's short guide.
- `run-loop.ps1`: the loop. For each spec it makes branch `agent/<id>` from `test`, then
  runs Claude (implementer), then builds and captures, then the Antigravity reviewer
  (file handoff through `queue/`, or `-AntigravityMode gemini-cli`), then Copilot
  (`copilot -p … --attachment <png>`). If both pass, it commits and fast-forwards `test`,
  then ticks its own tracked `TODO.md` copy on `test`. Otherwise it retries up to 3
  times, then parks the work on the branch and marks it blocked in `state.json`.
- `build.ps1` (javac into `out/agent`), `capture.ps1` (`java -Dcapture.dir -Dcapture.scenario … Exile.App`).
- Game side: `src/Engine/FrameCapture.java` (screenshots and `notes.txt`, off by
  default), `src/Exile/CaptureScenario(s).java` (scripted runs; only `zone_start` exists).
- `prompts/implementer.md`, `prompts/reviewer.md` (both reviewers; `{{MODEL_NOTE}}` differs
  per reviewer), `prompts/planner.md`, `ANTIGRAVITY.md` (pasted into Antigravity).
- `specs/001-magic-rare-monsters.md` + `references/001-magic-rare-monsters.md`: first feature.
- `GAME_DATA.md`: **placeholders (TODO)** for where the game data and tools are.

## Steps
1. **Smoke test the game side.**
   `powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/build.ps1`, then
   `… capture.ps1 -Scenario zone_start -OutDir $env:TEMP\cap`. Open the PNG and check it's
   the Twilight Strand at 1920×1080 with no debug boxes.
2. **Fill in `GAME_DATA.md`.** Find the PoE install, the extracted files, our scripts (one
   line each: what it does + how to run it), and the PoE data tool with one working example
   query. Run the example to prove it works. Fix the table list if the real table names differ.
3. **Make the reference exact.** In `references/001-magic-rare-monsters.md`, replace every
   **unverified** fact (F3–F10) with the game's value, naming its table/row: rarity life
   and XP multipliers, monster modifier names and values plus how many magic/rare get,
   Twilight Strand pack data, rare-name word lists, and the UI atlas pieces for the hover
   name plate. Keep anything you can't find marked unverified, and say why.
4. **Adapt the prompts to the real tools.** Where `implementer.md`, `reviewer.md` and
   `planner.md` say "the PoE data tool" or "our scripts", add the concrete commands from
   GAME_DATA.md: how to look up a table row, and how to extract and convert an art piece
   into `resources/poe`. Keep the prompts' rules (read-only reviewers, no commits by the
   implementer, numbers from game data first). Re-check the spec's acceptance criteria
   against what the data actually holds, and adjust numbers, not scope.
5. **Test each agent call once by hand**, with a fake review package (a screenshot from
   step 1 and a small diff):
   - Copilot: the user's Copilot is on **automatic model selection** and can't choose. Check
     that `copilot -p "…" --allow-all-tools --add-dir <repo> --attachment <png>` really sees
     the image (ask it to describe the picture). Check what it puts in the verdict's `model`
     field. If `--attachment` doesn't work in its version, switch the loop to telling it
     to open the PNG paths. Don't add `--model` unless the user says their plan allows it.
   - Claude: run `claude -p` with the implementer allowlist from `Invoke-Claude` and make
     sure `build.ps1` / `capture.ps1` aren't blocked by permissions. On Windows, Claude
     may call them through the PowerShell tool instead of Bash; add matching allow rules
     if so.
   - Antigravity: run `antigravity-wait.ps1` and drop a test request JSON in
     `tools/agent-loop/queue/antigravity/` (same fields as `run-loop.ps1` writes) to check
     the handoff. The user does the Antigravity side; tell them when to paste `ANTIGRAVITY.md`.
6. **Dry-run the loop** with `-MaxFeatures 1 -MaxAttempts 1` and look at `runs/`: the
   prompts filled with no `{{…}}` left, screenshots, both verdict files, and the commit (or
   WIP branch). Fix what breaks.
7. Commit on `test`, push `test`, and tell the user in a few lines what you changed, what
   the dry run showed, and anything still unverified.

## Known risks to check
- `TODO.md` becomes tracked on `test` (the loop's own copy). On `master` it's ignored, so
  switching branches removes the working copy. The user restores it with
  `git restore --source origin/todo --worktree TODO.md`. Mention it, don't "fix" master.
- The capture window must stay on screen. The loop uses the game's own frame buffer, so
  other windows on top don't spoil shots, but closing the window ends the capture.
- Reviewers get `--allow-all-tools`/`--yolo`. The loop fails a review if the tree changes,
  but it doesn't undo the change. Keep the prompts strict about read-only.
