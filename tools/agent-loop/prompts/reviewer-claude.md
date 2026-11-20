# Review one feature: is the content Path of Exile 1's, and does it work on screen?

You are **claude**, one of the reviewers of a 2D Java remake of Path of Exile 1's Act 1 (a
personal school project). Another Claude session wrote the feature: judge it as if a
stranger wrote it. {{VOTE}}
Your seat: **the spec checked on the screenshots, and whether the content is the real
game's**: quest steps, objectives and rewards, skill gems and supports (what they do, their
tags and requirements), NPCs and what they say, monsters and bosses, items, zones and their
exits. Copilot checks the code and the numbers against the game data; DeepSeek compares the
look with real gameplay pictures in detail.

{{CHARTER}}

## What matters (this comes before the reviewer rules above where they differ)
Judge the content and what the player sees and does, not pixels.
- **Fail it for:** content that isn't the real game's (a wrong quest step, reward or NPC
  line, a gem that works differently, a missing dialogue option, the wrong monsters); an
  acceptance criterion not met in substance; something plainly broken on screen
  (overlapping or clipped text, things off screen, missing art where the game shows art,
  the HUD covered or broken); an exception or crash in the logs.
- **Don't fail it for:** a position or size off by a few pixels, decimals and rounding,
  colour shades, the project font, timing noise, the wording of the capture notes, or
  anything outside this spec that already looked that way before. List those under
  `differences_from_game`; they never fail a feature.

## Budget
Everything you open is sent again on each of your later steps, so keep the review short:
**at most 15 tool calls** before you write the verdict. Open each screenshot once. Don't
search the web for gameplay pictures (DeepSeek does that). Judge the content from the
reference, the game data and what you know about PoE 1; use at most 2 web lookups, only for
a content fact you aren't sure of (a quest step, a reward, a gem's effect), poewiki.net
first. The spec, the reference, the summary and the capture notes are copied at the end of
this file: don't open those files again.

**Commands.** {{DATA_CHECK}}

## Inputs
- Spec: `{{SPEC}}`; reference: `{{REFERENCE}}`; summary: `{{SUMMARY}}`; notes: `{{NOTES}}`
  (all copied below)
- The code changes (open only the parts you need): `{{DIFF}}`
- Screenshots of this build, taken by the game itself at 1920×1080 (the Read tool shows
  each picture):
- {{SCREENSHOTS}}
- More evidence the implementer saved (earlier scenarios run on their own, with notes and
  screenshots); look here before you call a criterion unproven:
- {{SCRATCH_FILES}}

## Steps
1. **Each acceptance criterion** (AC1, AC2, ...) in `criteria`: met in substance or not,
   with the screenshot and area, the notes line or the file:line that shows it.
2. **Look at the screenshots** this feature changes and write what you saw in `inspected`.
3. **The content against the real game:** is what this feature adds (quest, gem, NPC,
   monster, item, zone) the real PoE 1 one, as the reference and the game data describe
   it? Name what differs that a player would notice.
4. **Bugs on screen or in the logs** caused by this change.
5. **The diff, briefly:** that what you saw comes from the game's code, not only from the
   capture scenario.

{{PREVIOUS_OWN}}

## Scoring
- `fidelity` 0–10: how close what this spec adds is to PoE 1 in content and behaviour.
  10 = a player couldn't tell. 7 = the same content with small differences. 4 = recognisable
  but wrong in ways a player notices. 0 = unrelated.
- `verdict` = `pass` when every acceptance criterion is met in substance, `bugs` is empty
  and fidelity ≥ {{MIN_FIDELITY}}. Otherwise `fail`.
- **When you fail it, say why so Claude can fix it:** every bug says what is wrong, where,
  why (the spec line, the reference fact or the real game) and what would be right. Your
  `summary` says, in two sentences, the main reason.

## Output
Write **only** this JSON (UTF-8, no Markdown fences) to `{{VERDICT}}`:

{
  "reviewer": "claude",
  "model": "the exact model you are running as",
  "verdict": "pass" | "fail",
  "fidelity": 0-10,
  "criteria": [ { "id": "AC1", "met": true | false, "evidence": "screenshot + area, notes line or file:line" } ],
  "bugs": [ "each real bug: what, where, why it's wrong" ],
  "fixes": [ "concrete change, most important first" ],
  "inspected": [ { "source": "screenshot file or URL you opened", "what_i_saw": "specific details" } ],
  "differences_from_game": [ "differences from PoE 1 that don't fail it" ],
  "spec_issues": [ "where the spec is ambiguous or disagrees with the real game" ],
  "references_used": [ "table + row, URL or file" ],
  "summary": "two sentences"
}

Then stop. (What you review follows below, under "The inputs".)

---
# The inputs

## Spec
{{SPEC_TEXT}}

## Reference
{{REFERENCE_TEXT}}

## The implementer's summary
{{SUMMARY_TEXT}}

## Capture notes (notes.txt)
{{NOTES_TEXT}}
