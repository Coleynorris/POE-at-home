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
- SPEC LINT: scenario 'qa_vendor_buy_window' is neither in the game nor described under 'Capture scenarios'
- SPEC LINT: scenario 'qa_vendor_buy_hover' is neither in the game nor described under 'Capture scenarios'
- SPEC LINT: scenario 'qa_vendor_sell_window' is neither in the game nor described under 'Capture scenarios'
