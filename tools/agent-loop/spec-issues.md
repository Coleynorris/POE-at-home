# Spec issues (for the user: the loop cannot fix a spec)

The loop appends a section per feature: criteria a reviewer waived (with the numbers that prove the
criterion can't be met as written), problems reviewers found in the spec, and specs the lint blocked.

## Audit of the QA items (2026-12-08)
- QA06 and QA07 were ticked after one slice each (specs 081 and 082). They are unticked in TODO.md, with
  what is left listed under each.
- Specs 078 (QA03, the town), 079 (QA04, actors) and 080 (QA05, the HUD) also call part of their item a
  "later slice" in their own text. Their items are still ticked: read each spec's "Out of scope" and
  untick the item if what it left out still matters to you.
- Specs 113 and 114 ("compare a whole run with a video") cost the most and produced lists of differences
  for items already ticked. The planner is now told not to write that kind of spec.

## 116-vendor-windows-vs-real-game (2026-12-09)
- claude-code: AC8 and AC7 cannot be met without a 1080p video frame; the spec allows UNVERIFIED, but the Sell window is therefore still unchecked against the real game.
- claude-code: AC1 'our box' and 'reference box' for the 2x3 item are compared after moving our item to the real item's cell, so only its size is really compared.
- claude-data: AC1's 'one 2x3 item' is compared as if our item sat at the real one's cell, because the stock differs. The spec could say so.
- claude-data: The real boxes are measured by the scenario on the same picture the implementer read the constants from, so AC1 checks consistency more than independent accuracy.
- claude-look: AC7 and AC8 allow UNVERIFIED with no frame, so the Sell window's look and the tooltip price line are not checked against the real game. A reference frame of each should be added to poe-extract.
