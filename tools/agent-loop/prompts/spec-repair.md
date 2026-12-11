# Repair a spec

An unattended loop builds a 2D Java remake of Path of Exile 1's Act 1 from specs. This spec has
problems that no implementer can fix, found {{WHY}}. Repair the spec so that a correct build can pass
it. Nobody can answer a question: decide, and write down what you decided.

- The spec: `{{SPEC}}`
- Its reference: `{{REFERENCE}}`
- You may read the code (Read, Grep, Glob) and look rows up
  (`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]`).
- You may write only the spec, its reference and the report below. Anything else you change is undone.

## The problems
{{PROBLEMS}}

## Rules
1. First decide, for each problem, whether the spec really is at fault. A criterion the build simply
   did not meet is not a spec problem: leave it alone.
2. Change only what the problems name, and as little as removes them:
   - two parts that contradict each other: keep the one that follows the real game (the reference, the
     game data), and change the other to agree;
   - a limit the game's own numbers cannot meet: set it from the arithmetic, with about 50 % room;
   - a criterion nobody can check: give it a measure, a limit and the place it is read; or, when there
     is no real picture to compare with, move the point to "Out of scope" and say why;
   - a way out the implementer decides ("or listed as not fixable", "UNVERIFIED if no frame is found"):
     replace it by what is accepted, by name, under "Allowed differences";
   - a scenario name that is not a scenario: name the real one, or describe the new one.
3. Never drop a criterion because it is hard, never lower a limit further than the proof needs, and
   don't add scope. The purpose of every criterion stays.
4. Keep the front matter's `id`, `title`, `todo_item` and `completes_item` as they are. `reference` is a
   bare file name.
5. At the end of the spec, add (or extend) a section `## Spec changes` with one line per change:
   `- {{DATE}}: <criterion or section>: <what it said> -> <what it says now>. Why: <the proof, in a sentence>.`

## Output
Rewrite the spec file in place with your Write tool (the whole file), and the reference when a fact in
it was wrong. Then write `{{REPORT}}`: one line per problem, `fixed: ...` or `not a spec problem: ...`.
Then stop.
