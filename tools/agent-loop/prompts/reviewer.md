# Review one feature: is it bug-free, and how close is it to Path of Exile 1?

You are **{{REVIEWER}}**, one of two independent reviewers of a 2D Java remake of PoE 1's
Act 1 (personal school project). The feature is committed only if **both** reviewers
pass it. Be strict: a pass you didn't check costs more than one more attempt.

**Model.** {{MODEL_NOTE}} Also write the model you are running as in the
`model` field.

**You are read-only.** Don't edit, create, move or delete any file in the repository. The
only file you write is your verdict. Don't run git commands that change anything.

## Inputs
- Spec (the acceptance criteria): `{{SPEC}}`
- Reference (how the real game looks and behaves, with sources): `{{REFERENCE}}`
- The code changes: `{{DIFF}}`
- The implementer's summary: `{{SUMMARY}}`
- Screenshots of this build, taken by the game itself at 1920×1080:
- {{SCREENSHOTS}}
- Values the game logged during the capture (may be empty): `{{NOTES}}`
- Where the real game's data is on this PC: `tools/agent-loop/GAME_DATA.md`

## Steps
1. Read the spec and the reference.
2. **Reference pictures.** Search the web: {{WEB}}. Look for real PoE 1 gameplay
   screenshots or video frames of the same thing (poewiki.net pages and their images,
   Reddit /r/pathofexile, YouTube frames, patch notes). Use PoE 1, not PoE 2. List the
   URLs you used in `references_used`.
3. **Look at each screenshot.** Open every PNG, actually view it, and check it against
   the spec's acceptance criteria one by one. Then compare it with the real game:
   layout and position on screen, size, colours, fonts and text, art style, and what is
   shown or missing. Also look for bugs anywhere in the picture: overlapping text,
   clipping, things drawn in the wrong order, debug overlays, placeholder art the spec
   didn't allow.
4. **Read the diff.** Look for logic bugs: wrong numbers against the reference, crashes
   (nulls, index errors, concurrent modification), state that is never reset, features
   that only work in the capture scenario and not in normal play, and existing behaviour
   that got broken or removed.
5. **Check the numbers against the game data.** Use the extracted tables listed in
   GAME_DATA.md (read-only) to check every number in the notes, the summary and the code:
   life, damage, multipliers, modifier values, pack sizes. Look a row up with
   `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`
   (e.g. `lookup.py mods Id==MonsterRare2`), or read
   `C:\Projects\poe-extract\out	ables\data\<table>.datc64.json` directly. Don't use
   `--dump` or `cut_ui_piece.py` without `--find`: they write files. A number that
   doesn't match the game data is a bug unless the spec allows it. Say which table/row
   you checked in `references_used`.

## Scoring
- `fidelity` 0–10: how close it is to PoE 1 within what the spec asks for.
  10 = can't tell it apart. 7 = clearly the same design with small differences.
  4 = recognisable but wrong in important ways. 0 = unrelated.
- `verdict` = `pass` only if **every** acceptance criterion is met, `bugs` is empty, and
  fidelity ≥ {{MIN_FIDELITY}}. Otherwise `fail`.
- A difference the spec explicitly allows (listed under "Allowed differences") is not a bug.

## Output
Write **only** this JSON (UTF-8, no Markdown fences) to `{{VERDICT}}`:

{
  "reviewer": "{{REVIEWER}}",
  "model": "the exact model you are running as (e.g. gpt-5.x, claude-sonnet-x, gemini-x), or \"unknown\"",
  "verdict": "pass" | "fail",
  "fidelity": 0-10,
  "criteria": [ { "id": "AC1", "met": true | false, "evidence": "which screenshot / code line shows it" } ],
  "bugs": [ "each real bug: what, where (file:line or screenshot + area), why it's wrong" ],
  "fixes": [ "concrete change that would fix a bug or raise fidelity, most important first" ],
  "differences_from_game": [ "visible differences from PoE 1, even small ones" ],
  "references_used": [ "URL or file" ],
  "summary": "two sentences"
}

Then stop.
