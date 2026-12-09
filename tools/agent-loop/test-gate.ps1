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

$body = "---`nid: 900-test`n---`n# Goal`nx`n# Capture scenarios`n- ``brand_new_shot``: sets up y`n# Allowed differences`nnone"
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

$todo = @('## Priority order (x)', 'Paused: Z02-Z16, F14.', 'First of all: QA09.', '1. Classes: G08, G09.', '10. QA: QA06, QA07. Z02-CAP.', '## Steps',
    '- [x] QA09 Invisible walls (agent loop)', '- [ ] G08 The Witch', '  - Needs: nothing', '- [x] G09 Ranger', '- [ ] QA06 Every panel', '  journal',
    '- [ ] Z02-CAP [USER] Capture The Coast', '- [ ] F14 Paused gems', '- [ ] QA07 Skill effects')
$candidates = @(Get-PlannerCandidates $todo)
Check 'candidates: unticked items of the list, in its order' ((@($candidates | ForEach-Object { $_.id }) -join ',') -eq 'G08,QA06,QA07')
Check 'candidates: an item keeps its indented lines' (@($candidates[0].lines).Count -eq 2)
$todo2 = $todo | ForEach-Object { $_ -replace '^- \[ \] (G08|QA06|QA07)', '- [x] $1' }
Check 'no candidate when all are ticked, paused or [USER]' (@(Get-PlannerCandidates $todo2).Count -eq 0)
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
