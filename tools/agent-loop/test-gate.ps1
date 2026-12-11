# Checks the loop's gate rules (loop-gate.ps1) without running the loop: the pass rule, the spec lint,
# the planner's candidates. Usage: powershell -NoProfile -File tools/agent-loop/test-gate.ps1
# Exit code 0 = every check passed.
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'loop-gate.ps1')
$failed = 0
function Check($name, $condition) {
    if ($condition) { Write-Host "ok    $name" } else { Write-Host "FAIL  $name"; $script:failed++ }
}
function Verdict($json) { return ($json | ConvertFrom-Json) }
$spec = @{ id = '900-test'; min_fidelity = '7' }

$good = Verdict '{"verdict":"pass","fidelity":8,"bugs":[],"criteria":[{"id":"AC1","state":"met","evidence":"notes line 3"}]}'
Check 'a clean pass passes' (Test-Pass $good $spec)
Check 'old verdicts with met:true still pass' (Test-Pass (Verdict '{"verdict":"pass","fidelity":7,"bugs":[],"criteria":[{"id":"AC1","met":true}]}') $spec)
Check 'one criterion not met fails, whatever the verdict says' (-not (Test-Pass (Verdict '{"verdict":"pass","fidelity":9,"bugs":[],"criteria":[{"id":"AC1","state":"met"},{"id":"AC3","state":"not_met"}]}') $spec))
Check 'met:false fails' (-not (Test-Pass (Verdict '{"verdict":"pass","fidelity":9,"bugs":[],"criteria":[{"id":"AC1","met":false}]}') $spec))
Check 'a criterion with no state fails' (-not (Test-Pass (Verdict '{"verdict":"pass","fidelity":9,"bugs":[],"criteria":[{"id":"AC1"}]}') $spec))
Check 'a waiver with its reason passes' (Test-Pass (Verdict '{"verdict":"pass","fidelity":8,"bugs":[],"criteria":[{"id":"AC3","state":"waived","waiver":"the spec walking speed is wrong: 270 instead of 420"}]}') $spec)
Check 'a waiver without a reason fails' (-not (Test-Pass (Verdict '{"verdict":"pass","fidelity":8,"bugs":[],"criteria":[{"id":"AC3","state":"waived"}]}') $spec))
Check 'fidelity 6 fails' (-not (Test-Pass (Verdict '{"verdict":"pass","fidelity":6,"bugs":[],"criteria":[{"id":"AC1","state":"met"}]}') $spec))
Check 'a spec cannot lower the bar' (-not (Test-Pass (Verdict '{"verdict":"pass","fidelity":6,"bugs":[],"criteria":[{"id":"AC1","state":"met"}]}') @{ id = 'x'; min_fidelity = '5' }))
Check 'a spec can raise the bar' (-not (Test-Pass $good @{ id = 'x'; min_fidelity = '9' }))
Check 'a bug fails' (-not (Test-Pass (Verdict '{"verdict":"pass","fidelity":8,"bugs":["crash at X.java:3"],"criteria":[{"id":"AC1","state":"met"}]}') $spec))
Check 'no criteria fails' (-not (Test-Pass (Verdict '{"verdict":"pass","fidelity":8,"bugs":[],"criteria":[]}') $spec))
Check 'verdict fail fails' (-not (Test-Pass (Verdict '{"verdict":"fail","fidelity":8,"bugs":[],"criteria":[{"id":"AC1","state":"met"}]}') $spec))

$reviews = @((Verdict '{"reviewer":"claude-code","verdict":"pass","fidelity":8,"bugs":[],"fixes":["wrap bug in QuestTracker"],"differences_from_game":["Nessa opens a menu"],"spec_issues":["AC4 cites row r3, it is r1"],"criteria":[{"id":"AC3","state":"waived","waiver":"wrong walking speed in the spec"}]}'))
Check 'backlog lines: fixes and differences' (@(Get-BacklogLines $spec $reviews).Count -eq 2)
Check 'spec issue lines: the waiver and the issue' (@(Get-SpecIssueLines $spec $reviews).Count -eq 2)
$temp = Join-Path $env:TEMP ("gate-test-" + [guid]::NewGuid() + '.md')
Add-LoopNotes $temp 'Backlog' $spec @(Get-BacklogLines $spec $reviews) | Out-Null
Add-LoopNotes $temp 'Backlog' @{ id = '901-next' } @('- [ ] another') | Out-Null
$text = Get-Content $temp -Raw; Remove-Item $temp
Check 'notes file keeps both sections' ($text -match '## 900-test' -and $text -match '## 901-next' -and $text -match 'QuestTracker')

$body = "---`nid: 900-test`n---`n# Goal`nx`n# Acceptance criteria`nAC1. x`n- **AC2** y`n# Capture scenarios`n- ``brand_new_shot``: sets up y`n# Allowed differences`nnone"
$lintSpec = @{ id = '900-test'; todo_item = 'QA06 Every panel'; completes_item = 'no'; text = $body; scenarioList = @('zone_start', 'brand_new_shot') }
Check 'lint: a known scenario and a described new one are fine' (@(Get-SpecLint $lintSpec @('zone_start')).Count -eq 0)
$lintSpec.scenarioList = @('zone_start', 'never_described')
Check 'lint: an unknown, undescribed scenario is a problem' (@(Get-SpecLint $lintSpec @('zone_start')).Count -eq 1)
$lintSpec.text = $body -replace '# Capture scenarios', '# Capture scenarios (new, in `test/scenarios/X.java`)'
$lintSpec.scenarioList = @('zone_start', 'brand_new_shot')
Check 'lint: a Capture scenarios heading with more text after it is found' (@(Get-SpecLint $lintSpec @('zone_start')).Count -eq 0)
$lintSpec.text = $body
$lintSpec.scenarioList = @('zone_start'); $lintSpec.completes_item = ''
Check 'lint: a missing completes_item is a problem' (@(Get-SpecLint $lintSpec @('zone_start')).Count -eq 1)
$lintSpec.completes_item = 'no'
$lintSpec.text = $body -replace 'AC1\. x\n- \*\*AC2\*\* y', 'criteria come later'
Check 'lint: a spec without AC lines is a problem' ((@(Get-SpecLint $lintSpec @('zone_start')) -join '|') -match 'no acceptance criterion')
$lintSpec.text = $body -replace '- \*\*AC2\*\* y', 'AC1. again'
Check 'lint: a criterion numbered twice is a problem' ((@(Get-SpecLint $lintSpec @('zone_start')) -join '|') -match 'numbered twice: AC1')
$lintSpec.text = $body -replace '# Allowed differences', "  AC2. Stop.`n# Allowed differences"
Check 'lint: a line of another section starting with AC2 is not a second AC2 (specs 128, 133)' (@(Get-SpecLint $lintSpec @('zone_start')).Count -eq 0)
$lintSpec.text = $body
$lintTodo = @('- [x] QA05 Done thing', '- [ ] QA06 Every panel in the game', '  - Needs: nothing')
Check 'lint: todo_item that starts an open TODO line is fine' (@(Get-SpecLint $lintSpec @('zone_start') $lintTodo).Count -eq 0)
$lintSpec.todo_item = 'QA05 Done thing'
Check 'lint: todo_item of a ticked line is a problem' ((@(Get-SpecLint $lintSpec @('zone_start') $lintTodo) -join '|') -match 'not the start of an unchecked line')
$lintSpec.todo_item = 'QA06 Every panel'
$refs = Join-Path $env:TEMP ("gate-refs-" + [guid]::NewGuid()); New-Item -ItemType Directory $refs | Out-Null; Set-Content (Join-Path $refs '900-test.md') 'x'
$lintSpec.reference = 'references/900-test.md'
Check 'lint: a reference named with its folder is found by its file name (spec 125)' (@(Get-SpecLint $lintSpec @('zone_start') $lintTodo $refs).Count -eq 0)
$lintSpec.reference = '901-missing.md'
Check 'lint: a reference that is not in references/ is a problem' ((@(Get-SpecLint $lintSpec @('zone_start') $lintTodo $refs) -join '|') -match 'is not a file in references')
Remove-Item -Recurse -Force $refs

# Waivers: proof needed, two at most; spec faults: two reviewers, one of them failing the criterion for it.
$proof = 'AC3 asks 45 px while Scope 2 fixes the row at 40 px'
Check 'a waiver without numbers fails' (-not (Test-Pass (Verdict '{"verdict":"pass","fidelity":8,"bugs":[],"criteria":[{"id":"AC3","state":"waived","waiver":"the spec is wrong about the walking speed here"}]}') $spec))
Check 'a short waiver fails' (-not (Test-Pass (Verdict '{"verdict":"pass","fidelity":8,"bugs":[],"criteria":[{"id":"AC3","state":"waived","waiver":"270 vs 420"}]}') $spec))
$three = '{"verdict":"pass","fidelity":8,"bugs":[],"criteria":[' + ((1..3 | ForEach-Object { "{`"id`":`"AC$_`",`"state`":`"waived`",`"waiver`":`"$proof`"}" }) -join ',') + ']}'
Check 'three waived criteria fail' ((@(Get-GateFailures (Verdict $three)) -join '|') -match '3 criteria are waived')
Check 'two waived criteria with proof pass' (Test-Pass (Verdict ($three -replace ',\{"id":"AC3"[^}]*\}', '')) $spec)
function FaultReview($name, $state, $fault) { return (Verdict "{`"reviewer`":`"$name`",`"verdict`":`"fail`",`"criteria`":[{`"id`":`"AC2`",`"state`":`"$state`",`"spec_fault`":$fault,`"waiver`":`"$proof`",`"evidence`":`"e`"},{`"id`":`"AC1`",`"state`":`"met`"}]}") }
$faults = @(Get-SpecFaults @((FaultReview 'claude-code' 'not_met' 'true'), (FaultReview 'claude-data' 'waived' 'false'), (FaultReview 'claude-look' 'met' 'false')))
Check 'spec fault: one reviewer fails it for the spec, another waives it' ($faults.Count -eq 1 -and $faults[0].id -eq 'AC2' -and @($faults[0].reviewers).Count -eq 2)
Check 'spec fault: one reviewer alone is not enough on a panel of three' (@(Get-SpecFaults @((FaultReview 'claude-code' 'not_met' 'true'), (FaultReview 'claude-data' 'not_met' 'false'), (FaultReview 'claude-look' 'met' 'false'))).Count -eq 0)
Check 'spec fault: two waivers need no repair (the feature can pass)' (@(Get-SpecFaults @((FaultReview 'claude-code' 'waived' 'false'), (FaultReview 'claude-data' 'waived' 'false'))).Count -eq 0)
Check 'spec fault: the only reviewer of a panel of one is enough' (@(Get-SpecFaults @((FaultReview 'claude-code' 'not_met' 'true'))).Count -eq 1)

$todo = @('## Priority order (x)', 'Paused: Z02-Z16, F14.', 'First of all: QA09.', '1. Classes: G08, G09.', '10. QA: QA06, QA07. Z02-CAP.', '## Steps',
    '- [x] QA09 Invisible walls (agent loop)', '- [ ] G08 The Witch', '  - Needs: nothing', '- [x] G09 Ranger', '- [ ] QA06 Every panel', '  journal',
    '- [ ] Z02-CAP [USER] Capture The Coast', '- [ ] F14 Paused gems', '- [ ] QA07 Skill effects')
$candidates = @(Get-PlannerCandidates $todo)
Check 'candidates: unticked items of the list, in its order' ((@($candidates | ForEach-Object { $_.id }) -join ',') -eq 'G08,QA06,QA07')
Check 'candidates: an item keeps its indented lines' (@($candidates[0].lines).Count -eq 2)
$todo2 = $todo | ForEach-Object { $_ -replace '^- \[ \] (G08|QA06|QA07)', '- [x] $1' }
Check 'no candidate when all are ticked, paused or [USER]' (@(Get-PlannerCandidates $todo2).Count -eq 0)
# Items the planner could not start are skipped until their text changes or three days pass.
$now = [datetime]'2026-12-10T12:00:00'
$skips = [pscustomobject]@{ G08 = (New-Skip 'G08' $todo 'needs the Witch art' $now); QA06 = (New-Skip 'QA06' $todo 'needs a decision' $now.AddDays(-4)) }
$live = Get-LiveSkips $skips $todo $now
Check 'skips: a fresh one is kept, one older than three days is dropped' ((@($live.Keys) -join ',') -eq 'G08')
Check 'candidates: a skipped item is left out' ((@(Get-PlannerCandidates $todo ([pscustomobject]$live) | ForEach-Object { $_.id }) -join ',') -eq 'QA06,QA07')
$todo3 = $todo | ForEach-Object { $_ -replace 'Needs: nothing', 'Needs: nothing. Decided: use the Templar art.' }
Check 'skips: over when the item''s text in TODO.md changes' (@((Get-LiveSkips $skips $todo3 $now).Keys).Count -eq 0)
Check 'candidates: the changed item is offered again even with its old skip' ((@(Get-PlannerCandidates $todo3 $skips | ForEach-Object { $_.id }) -join ',') -match '^G08')

# One automatic retry per blocked feature, after two later features.
$blockedNote = 'still failing after 3 attempts; last feedback in tools/agent-loop/runs/x/final-feedback.md'
function RetryState($extra) { return ("{`"120-a`":{`"status`":`"blocked`",`"date`":`"2026-12-09T10:00:00`",`"note`":`"$blockedNote`"$extra},`"121-b`":{`"status`":`"done`",`"date`":`"2026-12-09T12:00:00`"},`"122-c`":{`"status`":`"done`",`"date`":`"2026-12-09T14:00:00`"}}" | ConvertFrom-Json) }
Check 'auto retry: a blocked feature is retried after two later ones' ((Get-AutoRetry (RetryState '')) -eq '120-a')
Check 'auto retry: only once' ($null -eq (Get-AutoRetry (RetryState ',"autoRetried":true')))
$early = '{"120-a":{"status":"blocked","date":"2026-12-09T10:00:00","note":"' + $blockedNote + '"},"121-b":{"status":"done","date":"2026-12-09T12:00:00"}}' | ConvertFrom-Json
Check 'auto retry: not before two later features, unless nothing else is left' ($null -eq (Get-AutoRetry $early) -and (Get-AutoRetry $early $true) -eq '120-a')
$lintBlocked = '{"120-a":{"status":"blocked","date":"2026-12-01T10:00:00","note":"spec lint: no acceptance criterion found"}}' | ConvertFrom-Json
Check 'auto retry: not for a spec the lint refused' ($null -eq (Get-AutoRetry $lintBlocked $true))

function StreakState($statuses) { $i = 0; return ('{' + ((@($statuses) | ForEach-Object { $i++; "`"13$i-x`":{`"status`":`"$_`",`"date`":`"2026-12-10T0${i}:00:00`",`"note`":`"n; last feedback in runs/x`"}" }) -join ',') + '}' | ConvertFrom-Json) }
$noon = [datetime]'2026-12-10T12:00:00'
Check 'blocked streak: four in a row, the last one 8 hours ago: the loop waits' ((Get-BlockedStreak (StreakState 'done', 'blocked', 'blocked', 'blocked', 'blocked') $noon).waiting)
Check 'blocked streak: twelve hours after the last one it tries again' (-not (Get-BlockedStreak (StreakState 'done', 'blocked', 'blocked', 'blocked', 'blocked') $noon.AddHours(6)).waiting)
Check 'blocked streak: an accepted feature ends it' ((Get-BlockedStreak (StreakState 'blocked', 'blocked', 'blocked', 'done', 'blocked') $noon).count -eq 1)
Check 'blocked streak: three in a row is not enough' (-not (Get-BlockedStreak (StreakState 'blocked', 'blocked', 'blocked') $noon).waiting)
Check 'blocked streak: an empty state is no streak' ((Get-BlockedStreak ('{}' | ConvertFrom-Json) $noon).count -eq 0)

$needs = (Get-NeedsUserLines $todo (RetryState ',"autoRetried":true') $live @('**Idle**: nothing to start.') $now) -join "`n"
Check 'NEEDS-USER: the loop note, the blocked feature, the skip and the [USER] item' ($needs -match '(?s)\*\*Idle\*\*.*`120-a`: still failing.*-Retry 120-a.*`G08`: needs the Witch art.*Z02-CAP \[USER\] Capture The Coast')
Check 'NEEDS-USER: a feature the loop will still retry is not listed' (((Get-NeedsUserLines $todo (RetryState '') $null @() $now) -join "`n") -notmatch '120-a')

Check 'backlog mode: ticking lines is allowed' (Test-BacklogTicksOnly "# B`n- [ ] one`n- [ ] two" "# B`n- [x] one (spec 130)`n- [ ] two")
Check 'backlog mode: rewriting or removing a line is not' (-not (Test-BacklogTicksOnly "# B`n- [ ] one`n- [ ] two" "# B`n- [x] other`n- [ ] two") -and -not (Test-BacklogTicksOnly "# B`n- [ ] one`n- [ ] two" "# B`n- [x] one"))
Check 'backlog mode: no change at all is not a tick' (-not (Test-BacklogTicksOnly "- [ ] one" "- [ ] one"))

# The calls to Claude (loop-agents.ps1): how a call ended is read from what it left, and no call runs for ever.
. (Join-Path $PSScriptRoot 'loop-agents.ps1')
$work = Join-Path $env:TEMP ("gate-agents-" + [guid]::NewGuid()); New-Item -ItemType Directory $work | Out-Null
function SampleAgent($logText, $exitCode, $timedOut = '') {
    $log = Join-Path $work ([guid]::NewGuid().ToString('N') + '.log'); [IO.File]::WriteAllText($log, $logText)
    return [pscustomobject]@{ Name = 'sample'; Log = $log; ExitCode = $exitCode; TimedOut = $timedOut; Done = $true }
}
$product = Join-Path $work 'summary.md'; Set-Content $product 'done'
$missing = Join-Path $work 'none.md'
$long = ((1..40 | ForEach-Object { "work line $_" }) -join "`n")
Check 'outcome: the product file decides, whatever the log says' ((Get-AgentOutcome (SampleAgent "the old code printed 'usage limit' here`nDone." 0) $product) -eq 'ok')
Check 'outcome: the usage message at the end of the log, no product: quota' ((Get-AgentOutcome (SampleAgent "$long`nYou've hit your 5-hour limit - resets 5:30pm (America/Toronto)" 1) $missing) -eq 'quota')
Check 'outcome: usage words early in a long log are not a usage stop (P3)' ((Get-AgentOutcome (SampleAgent "I read the usage limit handling of the loop.`n$long" 1) $missing) -eq 'error')
Check 'outcome: an expired login is a stop to wait out, not a failed run' ((Get-AgentOutcome (SampleAgent "Invalid API key - Please run /login" 1) $missing) -eq 'quota')
Check 'outcome: a dropped connection: network' ((Get-AgentOutcome (SampleAgent "$long`nAPI Error: Connection dropped (ECONNRESET)." 1) $missing) -eq 'network')
Check 'outcome: a call stopped by the time limit: network' ((Get-AgentOutcome (SampleAgent $long 124 'time limit') $missing) -eq 'network')
Check 'outcome: exit 0 without the product is an error' ((Get-AgentOutcome (SampleAgent "All done!" 0) $missing) -eq 'error')
$agentCommand = 'powershell'
$started = Get-Date
$slow = Start-Agent @('-NoProfile', '-Command', 'Write-Output started; Start-Sleep 120') (Join-Path $work 'slow.log') '' 'slow'
$quick = Start-Agent @('-NoProfile', '-Command', 'Write-Output quick; exit 7') (Join-Path $work 'quick.log') '' 'quick'
Wait-Agents @($slow, $quick) 0.2 0 6>$null | Out-Null
Check 'time limit: a call that runs over is stopped, the other one ends by itself' ($slow.TimedOut -and $slow.ExitCode -eq 124 -and $quick.ExitCode -eq 7 -and -not $quick.TimedOut -and ((Get-Date) - $started).TotalSeconds -lt 60)
Check 'time limit: the log says so in words the loop reads as a network error' ((Get-AgentOutcome $slow $missing) -eq 'network' -and (Get-Content $slow.Log -Raw) -match 'AGENT TIMEOUT')
$savedConfig = $env:CLAUDE_CONFIG_DIR; $env:CLAUDE_CONFIG_DIR = $work
New-Item -ItemType Directory (Join-Path $work 'projects\x') | Out-Null
$session = [guid]::NewGuid().ToString(); Set-Content (Join-Path $work "projects\x\$session.jsonl") '{}'
(Get-Item (Join-Path $work "projects\x\$session.jsonl")).LastWriteTime = (Get-Date).AddMinutes(-30)
$started = Get-Date
$silent = Start-Agent @('-NoProfile', '-Command', 'Start-Sleep 120') (Join-Path $work 'silent.log') $session 'silent'
Wait-Agents @($silent) 5 0.1 6>$null | Out-Null
Check 'idle limit: a call whose session file stays silent is stopped long before the time limit' ($silent.TimedOut -match 'silent|idle|nothing' -and ((Get-Date) - $started).TotalSeconds -lt 90)
Check 'session size is read from the transcript' ((Get-SessionMegabytes $session) -ge 0 -and (Get-SessionMegabytes ([guid]::NewGuid().ToString())) -eq 0)
$env:CLAUDE_CONFIG_DIR = $savedConfig
Remove-Item -Recurse -Force $work -ErrorAction SilentlyContinue

Check 'the extract holds the priority section and the first items' ((@(Get-PlannerExtract $todo $candidates 2) -join "`n") -match '(?s)Priority order.*G08 The Witch.*QA06 Every panel' -and (@(Get-PlannerExtract $todo $candidates 2) -join "`n") -notmatch 'QA07 Skill effects')

# Against the real files of this repo.
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
Check 'the game''s scenarios are found in the sources' (@(Get-KnownScenarios $repo).Count -gt 100 -and 'zone_start' -in @(Get-KnownScenarios $repo))
$history = '{"114-a":{"status":"done"},"115-b":{"status":"done"},"116-c":{"status":"done"},"117-d":{"status":"blocked"},"118-e":{"status":"done"}}' | ConvertFrom-Json
Check 'features since the refactor: the done ones after spec 115' ((Get-FeaturesSinceRefactor $history) -eq 2)
Check 'two features: a refactor round is not due' ((Get-RefactorLine $history) -match 'not due: 2 of 10')
$long = '{' + ((116..126 | ForEach-Object { "`"$_-feature`":{`"status`":`"done`"}" }) -join ',') + '}'
Check 'eleven features: a refactor round is due' ((Get-RefactorLine ($long | ConvertFrom-Json)) -match '\*\*due\*\*: 11 features')
$after = '{' + ((116..126 | ForEach-Object { "`"$_-feature`":{`"status`":`"done`"}" }) -join ',') + ',"127-refactor-split-hud":{"status":"done"},"128-feature":{"status":"done"}}'
Check 'an accepted refactor spec starts the count again' ((Get-FeaturesSinceRefactor ($after | ConvertFrom-Json)) -eq 1)
Check 'a refactor spec is judged by the code reviewer alone' ((@(Get-ReviewersFor '127-refactor-split-hud' @('claude-code', 'claude-data', 'claude-look')) -join ',') -eq 'claude-code')
Check 'a feature keeps every reviewer' (@(Get-ReviewersFor '128-leap-slam' @('claude-code', 'claude-data', 'claude-look')).Count -eq 3)
Write-Host "state.json: $(Get-RefactorLine ([IO.File]::ReadAllText((Join-Path $PSScriptRoot 'state.json')) | ConvertFrom-Json))"
$real = @(Get-PlannerCandidates ([IO.File]::ReadAllLines((Join-Path $repo 'TODO.md'))))
Write-Host "TODO.md: next open items of the priority list: $(@($real | ForEach-Object { $_.id }) -join ', ')"

if ($failed -gt 0) { Write-Host "GATE TESTS FAILED: $failed"; exit 1 }
Write-Host 'GATE TESTS OK'
exit 0
