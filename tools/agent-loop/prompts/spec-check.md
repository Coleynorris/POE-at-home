# Check one spec against itself before anyone implements it

An unattended loop is about to give this spec to an implementer (a 2D Java remake of Path of Exile 1's
Act 1; three reviewers then judge the build against the acceptance criteria, and one criterion not met
rejects the whole attempt). A spec that cannot pass as written costs hours: the implementer cannot fix
a spec. You are the last check. You don't judge whether the feature is a good idea, and you don't
rewrite the spec: you look for what would make an attempt fail, or pass unchecked, whatever the
implementer does.

The spec (`{{SPEC}}`) and its reference (`{{REFERENCE}}`) are copied below. You can read the code
(Read, Grep, Glob) and look rows up
(`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`).
At most 12 tool calls: spend them where a criterion's number or a name needs checking, not on reading
the code around the feature.

## What to look for
Go through the acceptance criteria one by one.
1. **Contradictions.** Can the criterion hold together with Scope, Out of scope, Allowed differences and
   every other criterion? A criterion that asks for a value while another part forbids changing what
   sets it; "unchanged" or "the same as before" for something the spec itself changes; two criteria
   that pull the same number in opposite directions.
2. **Limits the game cannot meet.** Where a criterion gives a count, a size, a distance or a ratio, do
   the arithmetic with the numbers in the spec, the reference, the game tables or the code (two things
   in one shot: how far apart are they, how much does the view show; N cells of a size in a field of a
   size). A limit the game's own numbers exceed is a problem; so is one with no room at all.
3. **Criteria nobody can check.** Each one needs a measure, a limit and a place a reviewer reads it (a
   screenshot and area, a logged `notes.txt` value). Problems: a criterion the implementer decides for
   itself ("or listed as not fixable", "UNVERIFIED if no frame is found", "unless impossible"); one
   that depends on finding a web picture or video the reference does not name; one measured only by the
   implementer's own check with no logged value.
4. **Names.** Every name under `scenarios` in the front matter must be a capture scenario: registered in
   the game (search `test/scenarios` for `register("<name>"`) or described under "Capture scenarios" as
   one to create. A screenshot's name inside another scenario is not a scenario. Classes, files and
   table rows the criteria name must exist (check the ones a criterion depends on).
5. **The spec against its reference.** A rule the spec states about the real game that the reference's
   own facts or pictures contradict. `{{SPEC_ISSUES}}` lists what reviewers found wrong in earlier specs:
   read the entries of the last three specs to see the kinds of mistake this planner makes.

Report a problem only when you can say why an attempt would fail or pass unchecked because of it. Taste,
wording and things a reviewer can judge from the reference are not problems. Mark a problem
`"blocking": false` when the feature can still pass as written (advice for the planner); everything in
the list above is blocking.

## Output
Write **only** this JSON (UTF-8, no Markdown fences) to `{{OUTPUT}}` with your Write tool:

{
  "verdict": "ok" | "problems",
  "problems": [ { "criterion": "AC2 (or 'front matter', 'Capture scenarios')", "blocking": true | false,
                  "problem": "what cannot hold, with the two spec lines or the arithmetic that shows it",
                  "fix": "the smallest change to the spec that removes it" } ],
  "checked": [ "what you verified: a number recomputed, a name found" ]
}

Then stop.

---
# The spec
{{SPEC_TEXT}}

# The reference
{{REFERENCE_TEXT}}
