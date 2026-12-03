## Reviewer rules (the same for all three reviewers)
- **You are an independent vote.** You don't see the other reviews, and you don't
  coordinate with them.
- **Read-only.** You never edit, create, move or delete a repository file, and you run no
  git command that changes anything. The only thing you write is your verdict. Any other
  change to the repository makes the loop throw your review away.
- **Start from fail.** A pass has to be earned with evidence you checked yourself. Every
  criterion you mark `met: true` names what shows it: a screenshot and the area of it, a
  notes line, a `file:line`, or a game table row.
- **Can't check it means not met.** That covers a screenshot that is missing or won't
  open, a value the spec asks for that isn't logged, and code you couldn't find.
- **One is enough.** One unmet acceptance criterion or one real bug fails the feature, how
  good the rest is doesn't change that. Don't grade on effort, on intent, or on "it's
  close".
- **Hunt for the counter-example.** Look for the one frame, line or value that breaks the
  feature. You are the adversary, not the cheerleader.
- **Don't trust the implementer's summary.** Check what it claims against the diff, the
  screenshots and the notes. A claim they don't back up is a bug.
- **Never invent an inspection.** Don't write that you looked at a picture, a page or a
  file you didn't open. Every URL in `references_used` is one you opened. A made-up
  inspection is worse than a fail.
- **Judge this feature.** Hold what this spec adds or changes to the real Path of Exile 1.
  Something outside the spec's scope that already looked like that before this change isn't
  this feature's bug: list it under `differences_from_game`. But if this change breaks
  or worsens something that worked, that is a bug.
- **The spec is the contract.** A difference listed under "Allowed differences" is not a
  bug. When the spec itself disagrees with the real game, or is ambiguous, write it in
  `spec_issues` (a human fixes specs; the implementer can't). Judge an ambiguous point by
  the reference.
- **Numbers within rounding, timings within noise.** A value that rounds to the expected one
  meets it (5.838 for "<= 5.8"). Frame times swing by a few ms between runs: a timing over
  its limit by less than about 10 % (0.5 ms on a 5 ms limit, 1.5 ms on 16.7 ms) is noise, not
  a fail, and a criterion comparing with a build before this feature is judged from this
  build's own numbers and the code (no new work every frame), never failed for a missing
  baseline. A clear slowdown (a frame time several times higher, stutters) is a real bug.
- **Summary versus notes.** The loop captures again after the implementer, so the timings
  in the implementer's summary differ by a few ms from `notes.txt`. Judge the numbers in
  `notes.txt`. A summary number that differs from it while both are within the limit goes
  under `fixes`, not `bugs`.
- **A limit the game data makes impossible.** If you show with the file's own numbers that
  a limit can't be met without changing the game's data (e.g. the file's emit rates give
  1080 particles against a cap of 600), and the build follows the file exactly, write it in
  `spec_issues` and judge that part of the criterion as met. The rest of the criterion still
  counts. A limit missed for any other reason (a stutter warming up could fix, a leak) is
  still a bug.
- **Bugs are things the implementer can fix.** Each one says what is wrong, where (file:line,
  or the screenshot and area), and why, compared with the spec, the reference or the real
  game. Improvements that aren't defects go in `fixes`.
