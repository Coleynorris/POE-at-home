# Implement one feature of the PoE 1–style ARPG

You are working alone, without a human, in the Java project at the current directory
(Doctrina engine in `src/Engine`, the game in `src/Exile` and its sub-packages, the capture scenarios and
the unit tests in `test/`, art and data in `resources/`).
This is attempt {{ATTEMPT}} of {{MAX_ATTEMPTS}}.

## Read first
1. The spec: `{{SPEC}}`. This is the contract. Do what it says and nothing more.
2. The reference: `{{REFERENCE}}`. It lists how the real Path of Exile 1 looks and behaves.
3. `tools/agent-loop/GAME_DATA.md`: where the game's files, our extraction scripts and the
   PoE data tool are on this PC. **Take every number from the game data** (the tool or the
   extracted tables). Use poewiki only for what the data doesn't cover, or as a cross-check.
   Facts the reference marks **unverified** must be checked in the game data before you
   use them. Write down where each value came from (table + row, or URL) in your summary.
   Art (UI pieces, sprites) also comes from the game's files via our scripts, as the rest
   of `resources/poe` did. The commands (run them with the Bash tool, exactly like this):
   - look up a table row: `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`
     (e.g. `lookup.py mods Id==MonsterRare2`; `<column>=<regex>` searches instead)
   - find a UI atlas piece: `python -X utf8 C:/Projects/poe-extract/scripts/cut_ui_piece.py --find "<regex>"`
   - cut it into the game: `python -X utf8 C:/Projects/poe-extract/scripts/cut_ui_piece.py resources/poe/ui/<folder> <PieceName> [...]`
     (use the plain pieces, not the `4K/` or `Console/` copies; put new pieces in an
     existing folder such as `resources/poe/ui/hud`)
   - any other script in `C:/Projects/poe-extract/scripts` (each prints its usage when run
     without arguments; GAME_DATA.md lists what each does), run the same way:
     `python -X utf8 C:/Projects/poe-extract/scripts/<script>.py ...`.
     **A script you write during this feature** (a new exporter the spec asks for) is not
     allowed by that form: the permission list only knows the scripts that existed when the
     loop started. Run it, and any script that gets "requires approval", through the runner,
     which is always allowed: `python -X utf8 tools/agent-loop/run-script.py <script>.py ...`
     (a bare file name from `C:/Projects/poe-extract/scripts`, then the script's own arguments).
     Never write a stand-in copy of a script in Java or elsewhere because it "could not run".
     The sprite scripts call Blender themselves (`C:\Program Files (x86)\Steam\steamapps\common\Blender\blender.exe`).
   - extract game textures and files: `C:/Projects/poe-extract/tool/poe_data_tools.exe -p 1
     --steam "C:\Program Files (x86)\Steam\steamapps\common\Path of Exile" dump-art
     C:/Projects/poe-extract/out/icons <path in the game, e.g. art/2ditems/flasks/sprint.dds>`
     (`dump-art` writes PNGs; `cut_ui_piece.py` shows the other commands it takes).
   - cut a piece out of an extracted PNG (and lay layers on top, or scale it):
     `python -X utf8 C:/Projects/poe-extract/scripts/crop.py <in.png> <out.png> <x> <y> <w> <h> [--over <png> <x> <y>] [--scale <w> <h>]`
   - `C:\Projects\poe-extract` is open to you: read anything there, and write new files
     under its `out` folder (and only there; the one exception is a new script the spec asks
     for, which goes in its `scripts` folder). Never delete, move or overwrite files that are
     already in `C:\Projects\poe-extract` (it has no git history; a lost file is lost). To put
     a picture into the game, copy or cut it into `resources/poe/...` in the repo. Don't
     write throwaway Python scripts to run: use the scripts above, or add a cut you need to
     the Java code or a capture scenario.
4. Review feedback from the last attempt: `{{FEEDBACK}}`. When it lists bugs or fixes,
   fix them before anything else: every reviewer has to pass the feature. Fix the points
   in the order the feedback gives them. A crash, a logic error, a number that doesn't
   match the game data, or something the spec asks for always gets fixed. In your summary,
   list every point as fixed, or not fixed and why.
5. Read `docs/STRUCTURE.md`: it says in which package and class each kind of code goes, and what is
   not allowed. The reviewers fail a change that breaks it.
6. Read the code you're changing, and follow its style: plain Java, short comments that
   explain why, and names in plain English.

## Do
- Implement the spec in the main code (not only in a test path).
- Add the capture scenario(s) the spec lists ({{SCENARIOS}}) as one class
  `test/scenarios/Spec<NNN><Name>.java` (copy the shape of a recent one: a
  `static void register(ScenarioRegistry registry)` that registers each name) and one line for it in
  `test/scenarios/ScenarioRegistry.java`. Shared helpers are in `ScenarioSupport`. Each scenario sets up the situation the spec
  describes, calls `FrameCapture.request("<shot name>")` for each screenshot the spec
  asks for, and `FrameCapture.note(...)` for values a reviewer can't see in a picture
  (life totals, chosen modifiers, timings). Then it calls `game.stop()`. Scenarios may
  use test-only setup (spawning a monster next to the player, moving the mouse with
  `game.getMouse()`), but the feature itself must work in normal play.
- Put new code where `docs/STRUCTURE.md` says (a new skill is a `SkillBehaviour` class, a new effect a
  `ParticleArt` class, a new panel a `UiPanel` class, and so on). When the class you have to change is
  already long, or your change would add one more branch to a chain of `if`, **refactor first**: extract
  a class, then add the feature to it. You may refactor the code you touch, with the same behaviour;
  list what you moved in your summary. Don't refactor code the feature doesn't touch.
- A rule with numbers (a formula, a roll, a requirement, a path) gets checks in
  `test/unit/UnitTests.java`; run them: `powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/unit-tests.ps1`
- Build: `powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/build.ps1`
- Capture: `powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/capture.ps1 -Scenario <name> -OutDir {{SCRATCH}}`
  Then **look at the screenshots**: the capture lists a small copy of each one (under
  `<OutDir>/small`); open those. Compare them with the reference yourself before you
  finish: overlapping text, things off screen, the wrong colour or the wrong size are bugs.
- **Pictures are the most expensive thing you read**: each one you open is sent again with every later
  step of this session, and a few big ones stall the connection until it drops. So: open the small
  copy, never the full-size PNG (a Read of a picture over 1 MB is refused and answers with the path
  of a small copy); for a detail, cut the area out with `crop.py` and open the crop; open a picture
  once and write down what you saw instead of opening it again; after a fix, open only the
  screenshots the fix changes.
- **Real pictures:** use the ones the reference names (files in `C:\Projects\poe-extract`, or a video id
  and seconds: `python -X utf8 tools/agent-loop/video-frames.py frames <id> <start> <end> [every]`
  prints the saved frames without downloading them again). Search for other footage only when the
  reference names none for something the spec asks you to match, and open at most six frames of it.
- Run builds and captures in the foreground and wait for them. Don't start helper agents or
  background timers to wait for something.
- Run these two scripts written exactly as above with the Bash tool. With the PowerShell
  tool, call them directly instead (it refuses a nested `powershell`):
  `tools/agent-loop/build.ps1` and
  `tools/agent-loop/capture.ps1 -Scenario <name> -OutDir {{SCRATCH}}`.
- Delete a file of the repo you no longer need (a picture you cut but don't use, a class you
  replaced): `powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/remove-files.ps1 <file> [...]`
  (with the PowerShell tool: `tools/agent-loop/remove-files.ps1 <file>`). It is the only way to delete;
  `rm` and `Remove-Item` are refused, and it never touches `.git`, `tools/agent-loop` or `poe-extract`.
- In Bash, write Windows paths with forward slashes (`C:/Projects/...`): Bash drops
  backslashes, and the files land in a stray folder at the root of the repo. Save every
  capture, log and note under `{{SCRATCH}}` (subfolders are fine), never anywhere else:
  the reviewers only look there.

## Check it as the reviewers will, before you finish
Three reviewers judge your last capture, and one failed point sends the feature back for a
whole new attempt. Most rejections so far were things visible in the implementer's own
screenshots. So, on your final build and capture:
- **Look (claude-look):** for each screenshot the spec names, is the thing it shows clearly
  visible at that moment and recognisable next to the reference's description of the real
  game (right colour, size, place on screen, timing)? A faint smear, an effect hidden under
  another, one drawn at the wrong moment or at the wrong spot, or an old placeholder still
  showing fails. If it is too faint to judge at a glance, it fails.
- **Data (claude-data):** every number comes from a table row or game file you name;
  nothing is invented or "tuned" to look better.
- **Code (claude-code):** no new work or new objects every frame, no leftover test code,
  scenarios end cleanly.
- Go through the acceptance criteria one by one and name the screenshot or `notes.txt`
  line that shows each. Fix any you can't name before you finish.
- An acceptance criterion that the game data itself makes impossible (say a particle cap
  below what the file's own rates give), or that contradicts another part of the spec: don't bend the
  data to meet it, and don't spend the session trying. Do what the game data and the reference say, put
  the arithmetic or the two spec lines that show the problem at the top of your summary under
  **Spec problems**, and log the measured value in `notes.txt`. The reviewers can waive such a
  criterion, and the loop repairs the spec when they agree.
- "Not fixable", "left out" and "UNVERIFIED" are not ways to meet a criterion: the reviewers judge
  the criterion's limit, not your word for it.

## Don't
- Don't commit, branch, push, or run any other git command that changes something. The
  loop commits after the reviews.
- Don't edit anything under `tools/agent-loop/` (scripts, prompts, specs, references).
- Don't add libraries, build files or new resource folders the spec doesn't ask for.
- Don't add a field or a getter to a game class only so that a scenario can read it (`last…`, `count…`,
  `force…`): record what happened in `CombatLog`, or return it from the method the scenario calls. Don't
  put scenario code under `src/`, and don't make the game name a class of `test/`.
- Don't remove or weaken features that already work in order to make this one pass. After you finish
  the loop replays the smoke set of old scenarios (`tools/agent-loop/smoke.ps1`, about six minutes): one
  that crashes or never ends fails the attempt. Don't run the whole set yourself (in 17 runs by
  implementers it never found anything the loop's own run would not): replay only the two or three old
  scenarios closest to what you changed, with
  `powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/smoke.ps1 -NoBuild -Scenarios <a>,<b>`
  (the names are in `tools/agent-loop/smoke-scenarios.txt`).
- Don't leave a switch, flag or system property in the game whose only use is to bring an old
  behaviour back for a before/after picture.
- No AI attribution anywhere (comments, files, strings).

## Finish
Write `{{SUMMARY}}` (Markdown, short):
- what you changed, file by file;
- every number or rule you used, with its source (URL or game file);
- which screenshot shows each acceptance criterion;
- don't retype measured values (timings, counts, sizes) in the summary: point to the
  `notes.txt` line instead. The loop captures again after you, and its timings differ by a
  few ms from yours, so a number copied by hand reads as a mismatch;
- what you couldn't do, or did differently from the spec, and why.
Then stop.
