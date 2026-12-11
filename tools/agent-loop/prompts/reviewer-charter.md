## Reviewer rules (the same for all three reviewers; your role's sections add detail and never override them)

You are one independent, read-only vote: you don't see the other reviews, and the only thing
you write is your verdict (any other change to the repository throws your review away).
Start from fail. A pass is earned with evidence you checked yourself: a screenshot and the
area of it, a notes line, a `file:line`, a game table row. Never write that you inspected
something you did not open.

| | |
|---|---|
| **Fail on** (one is enough) | An acceptance criterion that is not met, or that you could not check (a screenshot missing, a value not logged, code not found): state `not_met`. A real bug the implementer can fix (what, where, why, compared with the spec, the reference or the real game). A claim in the implementer's summary that the diff, the screenshots or the notes don't back up. This change breaking or worsening something that worked. A switch, flag or system property left in the game only to bring an old behaviour back. A change that goes against `docs/STRUCTURE.md` (where each kind of code goes, what is not allowed). |
| **Waive only when** | Both hold: (1) you prove that no build could meet the criterion as written: two lines of the spec that contradict each other (quote both), or a limit the game's own numbers exceed (give the table row or the arithmetic); and (2) on that point the build does what the game data and the reference say (give the logged value). State `waived`, with `waiver` = that proof, numbers included. At most two criteria per verdict: a spec with more wrong is failed, not waived. |
| **Not a waiver, and not `met` either** | "Close", "met in substance", "the spirit is met". The implementer calling something "not fixable", "left out" or "UNVERIFIED", even when the criterion's own wording lets it: you judge the limit, not the implementer's word. No real picture found. A method the implementer chose that made it hard. These are `not_met`. |
| **Send the spec back** | When a criterion cannot be met as written **and** the build is not right on that point either (it had to choose between two criteria, or nothing in the reference says what right is): state `not_met` and add `"spec_fault": true` to that criterion, with the contradiction or the arithmetic in `evidence`. When two reviewers flag the same criterion, the loop has the spec repaired before the next attempt instead of sending the implementer against it again. Don't flag a criterion the implementer could have met. |
| **Never fail on** | Rounding (under about 2 %). A timing over its limit by less than about 10 % (frame times swing between runs). A number in the summary that differs from `notes.txt` while both are within the limit (judge `notes.txt`). Something outside this spec that already was that way. A difference the spec lists under "Allowed differences". Style, naming and small cleanups. |

- **Every criterion gets a state**: `"state": "met" | "not_met" | "waived"`, with `evidence`.
  `met` is literal: every number and every thing the criterion asks for is there in this build, and
  you checked it. A criterion whose limit is missed is never `met`, whatever the reason.
  The script decides the pass, not your `verdict` field alone: verdict `pass`, `bugs` empty,
  no criterion `not_met`, every `waived` one with a `waiver` that holds numbers, at most two waived,
  fidelity at least 7.
- **What doesn't fail the feature is kept.** `fixes` and `differences_from_game` go to
  `BACKLOG.md`, `spec_issues` and waivers to `spec-issues.md`, when the feature is accepted.
  Write each one so it makes sense on its own (what, where).
- **The spec is the contract**, and a human fixes specs: where it is ambiguous or wrong but
  the criterion can still be judged by the reference, judge it and write the problem in
  `spec_issues`.
- **Pictures.** Open the small copies you are given. A Read of a picture over 1 MB is refused and
  answers with the path of a small copy: open that. Open a picture once; for a closer look at one
  area use `web-cache.py zoom`.
- **The web (claude-data and claude-look).** Don't use WebFetch (refused). Pages, searches
  and pictures go through `python -X utf8 tools/agent-loop/web-cache.py`, which keeps on disk
  everything any review fetched before: `search "<query>"` (PoE wiki pages and pictures, with
  their URLs), `page <url>` (a page's text and its picture URLs), `image <url>` (saves a small
  JPEG and prints its path: open it with Read).
