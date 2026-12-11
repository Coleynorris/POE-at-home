# End-to-end tests of the loop without Claude: run-loop.ps1 and run-forever.ps1 are driven through
# whole features in throw-away git repositories under %TEMP%, with a script playing Claude's part
# (test/fake-claude.ps1) and stand-ins for the build, the captures and the smoke set (test/tools).
# No tokens, no network, and nothing here touches this repository or its branches.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/test-loop.ps1 [-Only accept,pause] [-Keep]
#   -Only   run only the cases whose name matches one of these
#   -Keep   keep the sandboxes (their path is printed) to look at what a case left behind
# Exit code 0 = every check passed. Run it after any change to run-loop.ps1, run-forever.ps1,
# loop-agents.ps1 or loop-gate.ps1 (test-gate.ps1 checks the rules; this checks the loop that uses them).
param([string[]]$Only = @(), [switch]$Keep)
$ErrorActionPreference = 'Stop'
$loop = $PSScriptRoot
$root = Join-Path $env:TEMP ('agent-loop-test-' + [guid]::NewGuid().ToString('N').Substring(0, 8))
New-Item -ItemType Directory -Force $root | Out-Null
$utf8 = New-Object Text.UTF8Encoding $false
$script:failed = 0; $script:checks = 0
$Only = @($Only | ForEach-Object { $_ -split ',' } | Where-Object { $_ })

function Check($name, $condition) {
    $script:checks++
    if ($condition) { Write-Host "  ok    $name" } else { Write-Host "  FAIL  $name" -ForegroundColor Red; $script:failed++ }
}
function Git($dir) {
    $previous = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    try { return @(& git.exe -C $dir @args 2>&1 | ForEach-Object { "$_" }) } finally { $ErrorActionPreference = $previous }
}

# A small repository the loop can work in: one Java file, a TODO with items T01..T03, $specs specs waiting.
function New-Sandbox($name, $specs = 1, $ticked = @()) {
    $dir = Join-Path $root $name
    $agent = Join-Path $dir 'tools\agent-loop'
    New-Item -ItemType Directory -Force (Join-Path $dir 'src'), (Join-Path $dir 'test\scenarios'), (Join-Path $agent 'specs'), (Join-Path $agent 'references') | Out-Null
    Copy-Item (Join-Path $loop '*.ps1'), (Join-Path $loop '*.py') $agent
    Copy-Item (Join-Path $loop 'prompts') $agent -Recurse
    [IO.File]::WriteAllText((Join-Path $dir 'src\Game.java'), "class Game { }`n", $utf8)
    [IO.File]::WriteAllText((Join-Path $dir 'test\scenarios\Reg.java'), "class Reg { void all() { registry.register(`"fake_scene`", null); } }`n", $utf8)
    [IO.File]::WriteAllText((Join-Path $dir '.gitignore'), "tools/agent-loop/runs/`nout/`n", $utf8)
    $todo = @('# Plan', '## How to read this plan', 'Items.', '## Open decisions (to settle)', '- [ ] OD1 Which colour', '## Priority order (test)', '1. Things: T01, T02, T03.', '## Steps (to do)')
    foreach ($i in 1..3) { $todo += "- [$(if ("T0$i" -in $ticked) { 'x' } else { ' ' })] T0$i Thing $i"; $todo += '  - Needs: nothing' }
    $todo += '- [ ] U01 [USER] Check on screen'
    [IO.File]::WriteAllLines((Join-Path $dir 'TODO.md'), $todo, $utf8)
    [IO.File]::WriteAllText((Join-Path $agent 'state.json'), '{}', $utf8)
    [IO.File]::WriteAllText((Join-Path $agent 'BACKLOG.md'), "# Backlog`n", $utf8)
    [IO.File]::WriteAllText((Join-Path $agent 'spec-issues.md'), "# Spec issues`n", $utf8)
    for ($i = 1; $i -le $specs; $i++) {
        $id = '{0:d3}-feature' -f $i
        [IO.File]::WriteAllText((Join-Path $agent "specs\$id.md"), "---`nid: $id`ntitle: Feature $i of the test`ntodo_item: T0$i Thing $i`ncompletes_item: yes`nreference: $id.md`nscenarios: fake_scene`n---`n## Goal`nx`n## Acceptance criteria`nAC1. The value is 5 (notes line 1).`n## Capture scenarios`n- ``fake_scene``: exists`n## Allowed differences`nnone`n", $utf8)
        [IO.File]::WriteAllText((Join-Path $agent "references\$id.md"), "# Reference`nfacts`n", $utf8)
    }
    $remote = Join-Path $root "$name-origin.git"
    Git $root init -q --bare $remote | Out-Null
    Git $dir init -q -b main | Out-Null
    Git $dir config user.name 'Loop Test' | Out-Null; Git $dir config user.email 'test@example.invalid' | Out-Null
    Git $dir config core.autocrlf false | Out-Null
    Git $dir add -A | Out-Null; Git $dir commit -q -m 'base' | Out-Null
    Git $dir remote add origin $remote | Out-Null; Git $dir push -q -u origin main | Out-Null
    return $dir
}

# Runs the sandbox's run-loop.ps1 (or run-forever.ps1) with the fake Claude following $plan.
# The same plan file is kept between runs of one sandbox, so a second run carries on in the plan.
function Invoke-Loop($dir, $plan, $loopArgs = @(), [switch]$Forever) {
    $planFile = "$dir-plan.json"
    if ($plan) {
        Get-ChildItem "$planFile*" -ErrorAction SilentlyContinue | Remove-Item -Force
        [IO.File]::WriteAllText($planFile, ($plan | ConvertTo-Json -Depth 4), $utf8)
    }
    $env:AGENT_LOOP_CLAUDE = Join-Path $loop 'test\fake-claude.ps1'
    $env:AGENT_LOOP_TOOLS = Join-Path $loop 'test\tools'
    $env:AGENT_LOOP_WAIT_SCALE = '0'
    $env:FAKE_CLAUDE_PLAN = $planFile
    $script = Join-Path $dir $(if ($Forever) { 'tools\agent-loop\run-forever.ps1' } else { 'tools\agent-loop\run-loop.ps1' })
    $previous = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    try { $output = @(& powershell -NoProfile -ExecutionPolicy Bypass -File $script @loopArgs 2>&1 | ForEach-Object { "$_" }) }
    finally { $ErrorActionPreference = $previous }
    $code = $LASTEXITCODE
    [IO.File]::WriteAllLines("$dir-output-$((Get-ChildItem "$dir-output-*" -ErrorAction SilentlyContinue).Count + 1).txt", $output, $utf8)
    return [pscustomobject]@{ code = $code; text = ($output -join "`n"); calls = @(Get-Content "$planFile.calls.log" -ErrorAction SilentlyContinue) }
}
function Get-TestState($dir) { return (Get-Content (Join-Path $dir 'tools\agent-loop\state.json') -Raw | ConvertFrom-Json) }
function Get-Run($dir, $pattern = '*') { return @(Get-ChildItem (Join-Path $dir 'tools\agent-loop\runs') -Directory -Filter $pattern | Where-Object Name -match '^\d{8}-\d{6}-' | Sort-Object Name) }
$common = @('-SkipBrokenReviewers', '-NoPlanner', '-MaxFeatures', '1')
$allPass = @{ implementer = @('ok') }

$cases = [ordered]@{}

$cases['accept'] = {
    $dir = New-Sandbox 'accept'
    $r = Invoke-Loop $dir $allPass $common
    Check 'exit code 0' ($r.code -eq 0)
    Check 'the spec is done in state.json' ((Get-TestState $dir).'001-feature'.status -eq 'done')
    Check 'main has the feature commit and the TODO commit' (((Git $dir log --format=%s main) -join '|') -match '^TODO: Feature 1 of the test\|Feature 1 of the test\|base$')
    Check 'the TODO item is ticked' ((Get-Content (Join-Path $dir 'TODO.md') -Raw) -match '- \[x\] T01 Thing 1 \(agent loop')
    Check 'the smoke set ran and passed' ((Get-Content (Join-Path (Get-Run $dir)[0].FullName 'attempt-1\smoke-result.txt') -Raw) -match 'ok')
    Check 'three reviewers, one implementer run' (@($r.calls | Where-Object { $_ -match '^claude-' }).Count -eq 3 -and @($r.calls | Where-Object { $_ -match '^implementer' }).Count -eq 1)
    Check 'the backlog got the reviewers'' fixes' ((Get-Content (Join-Path $dir 'tools\agent-loop\BACKLOG.md') -Raw) -match 'a small fix from claude-look')
    Check 'NEEDS-USER.md lists the [USER] item and the open decision' ((Get-Content (Join-Path $dir 'tools\agent-loop\NEEDS-USER.md') -Raw) -match '(?s)U01 \[USER\].*OD1 Which colour')
    Check 'back on main with a clean tree' (((Git $dir rev-parse --abbrev-ref HEAD) -join '') -eq 'main' -and -not (Git $dir status --porcelain))
}

$cases['reject-then-accept'] = {
    $dir = New-Sandbox 'reject'
    $r = Invoke-Loop $dir @{ implementer = @('ok'); 'claude-look' = @('fail', 'pass') } $common
    Check 'exit code 0' ($r.code -eq 0)
    Check 'accepted on attempt 2' ((Get-TestState $dir).'001-feature'.note -eq 'accepted on attempt 2')
    $feedback = Get-Content (Join-Path (Get-Run $dir)[0].FullName 'attempt-2\feedback.md') -Raw
    Check 'attempt 2 got the failed point and one line for a passing reviewer' ($feedback -match 'claude-look: AC1 not met' -and $feedback -match 'claude-code: pass')
    Check 'the second implementer run continued the session' ($r.calls -contains 'implementer ok (resumed)')
    Check 'every reviewer judged the second attempt' (@($r.calls | Where-Object { $_ -match '^claude-' }).Count -eq 6)
}

$cases['blocked'] = {
    $dir = New-Sandbox 'blocked'
    $r = Invoke-Loop $dir @{ implementer = @('ok'); 'claude-code' = @('fail') } $common
    Check 'exit code 0 (the loop moves on)' ($r.code -eq 0)
    Check 'blocked after three attempts' ((Get-TestState $dir).'001-feature'.status -eq 'blocked' -and (Get-Run $dir)[0].GetDirectories('attempt-*').Count -eq 3)
    Check 'the work is kept on its branch' (((Git $dir log --format=%s agent/001-feature -1) -join '') -eq 'WIP (rejected): Feature 1 of the test')
    Check 'main is unchanged apart from the state record' (((Git $dir log --format=%s main) -join '|') -eq 'Loop state: 001-feature blocked|base')
}

$cases['implementer-network'] = {
    $dir = New-Sandbox 'implnet'
    $r = Invoke-Loop $dir @{ implementer = @('network', 'network', 'ok') } $common
    Check 'exit code 0' ($r.code -eq 0)
    Check 'accepted on attempt 1: the failed runs used up no attempt' ((Get-TestState $dir).'001-feature'.note -eq 'accepted on attempt 1')
    Check 'the session was resumed once, then a new session took over' (($r.calls -join '|') -match '^implementer network\|implementer network \(resumed\)\|implementer ok\|')
    Check 'no review of an unfinished run' (@($r.calls | Where-Object { $_ -match '^claude-' }).Count -eq 3)
    Check 'the new session was told about the code in the tree' ((Get-Content (Join-Path (Get-Run $dir)[0].FullName 'attempt-1\feedback.md') -Raw) -match 'an earlier session worked on this attempt')
}

$cases['implementer-keeps-crashing'] = {
    $dir = New-Sandbox 'implcrash'
    $r = Invoke-Loop $dir @{ implementer = @('crash', 'crash', 'crash', 'ok') } $common
    Check 'exit code 3 after three runs without a summary' ($r.code -eq 3 -and @($r.calls).Count -eq 3)
    $resume = Get-Content (Join-Path $dir 'tools\agent-loop\runs\resume.json') -Raw | ConvertFrom-Json
    Check 'resume.json says where to carry on' ($resume.kind -eq 'implementer' -and $resume.attempt -eq 1 -and $resume.sessionId)
    Check 'STOPPED.txt gives the reason' ((Get-Content (Join-Path $dir 'tools\agent-loop\runs\STOPPED.txt') -Raw) -match 'ended three times without writing its summary')
    $r = Invoke-Loop $dir $null $common
    Check 'the next run carries on and the feature is accepted on attempt 1' ($r.code -eq 0 -and (Get-TestState $dir).'001-feature'.note -eq 'accepted on attempt 1')
}

$cases['implementer-changes-nothing'] = {
    $dir = New-Sandbox 'nochange'
    $r = Invoke-Loop $dir @{ implementer = @('nochange', 'nochange', 'ok') } $common
    Check 'exit code 0' ($r.code -eq 0)
    $run = (Get-Run $dir)[0].FullName
    Check 'attempt 1 was not built or reviewed' (-not (Test-Path (Join-Path $run 'attempt-1\build.log')) -and -not (Test-Path (Join-Path $run 'attempt-1\verdict-claude-code.json')))
    Check 'accepted on attempt 2, with three reviews in all' ((Get-TestState $dir).'001-feature'.note -eq 'accepted on attempt 2' -and @($r.calls | Where-Object { $_ -match '^claude-' }).Count -eq 3)
}

$cases['reviewer-network'] = {
    $dir = New-Sandbox 'revnet'
    $r = Invoke-Loop $dir @{ implementer = @('ok'); 'claude-look' = @('network', 'network', 'pass') } $common
    Check 'exit code 0, accepted on attempt 1' ($r.code -eq 0 -and (Get-TestState $dir).'001-feature'.note -eq 'accepted on attempt 1')
    Check 'only the reviewer that failed ran again' (@($r.calls | Where-Object { $_ -match '^claude-look' }).Count -eq 3 -and @($r.calls | Where-Object { $_ -match '^claude-code' }).Count -eq 1)
    Check 'the failed runs'' logs are kept' (Test-Path (Join-Path (Get-Run $dir)[0].FullName 'attempt-1\claude-look.log.try-2'))
}

$cases['reviewer-time-limit'] = {
    $dir = New-Sandbox 'revhang'
    $started = Get-Date
    $r = Invoke-Loop $dir @{ implementer = @('ok'); 'claude-data' = @('hang', 'pass') } ($common + @('-ReviewTimeoutMin', '0.15'))
    Check 'exit code 0, accepted on attempt 1' ($r.code -eq 0 -and (Get-TestState $dir).'001-feature'.note -eq 'accepted on attempt 1')
    Check 'the hung reviewer was stopped by the time limit and run again' ($r.text -match 'AGENT TIMEOUT: claude-data ran over its time limit' -and @($r.calls | Where-Object { $_ -match '^claude-data' }).Count -eq 2)
    Check 'the whole case took under two minutes' (((Get-Date) - $started).TotalMinutes -lt 2)
}

$cases['usage-stop-in-reviews'] = {
    $dir = New-Sandbox 'revquota'
    $r = Invoke-Loop $dir @{ implementer = @('ok'); 'claude-data' = @('quota', 'pass') } $common
    Check 'exit code 3' ($r.code -eq 3)
    $resume = Get-Content (Join-Path $dir 'tools\agent-loop\runs\resume.json') -Raw | ConvertFrom-Json
    Check 'resume.json: reviews, stopped by claude-data' ($resume.kind -eq 'reviews' -and $resume.stoppedBy -eq 'claude-data')
    Check 'STOPPED.txt: out of usage, with the reset time' ((Get-Content (Join-Path $dir 'tools\agent-loop\runs\STOPPED.txt') -Raw) -match '(?s)claude-data is out of usage.*resets 5:30pm')
    $r = Invoke-Loop $dir $null $common
    Check 'the next run does only the missing review and accepts' ($r.code -eq 0 -and (Get-TestState $dir).'001-feature'.status -eq 'done' -and
        @($r.calls | Where-Object { $_ -match '^claude-code' }).Count -eq 1 -and @($r.calls | Where-Object { $_ -match '^implementer' }).Count -eq 1)
    Check 'the smoke set was not replayed' (@($r.text -split "`n" | Where-Object { $_ -match 'The smoke set plays' }).Count -eq 0)
}

$cases['usage-stop-in-implementer'] = {
    $dir = New-Sandbox 'implquota'
    $r = Invoke-Loop $dir @{ implementer = @('quota', 'ok') } $common
    Check 'exit code 3, resume.json for the implementer' ($r.code -eq 3 -and (Get-Content (Join-Path $dir 'tools\agent-loop\runs\resume.json') -Raw) -match '"kind":\s*"implementer"')
    # The spec is edited while the loop is stopped: the resumed session must be told.
    $specPath = Join-Path $dir 'tools\agent-loop\specs\001-feature.md'
    [IO.File]::WriteAllText($specPath, ([IO.File]::ReadAllText($specPath) -replace 'The value is 5', 'The value is 4'), $utf8)
    $r = Invoke-Loop $dir $null $common
    Check 'the next run resumes the session and accepts' ($r.code -eq 0 -and ($r.calls -contains 'implementer ok (resumed)') -and (Get-TestState $dir).'001-feature'.status -eq 'done')
    Check 'the spec edited during the stop reached the resumed session' ($r.text -match 'The spec changed during this feature')
}

$cases['pause'] = {
    $dir = New-Sandbox 'pause'
    New-Item -ItemType Directory -Force (Join-Path $dir 'tools\agent-loop\runs') | Out-Null
    Set-Content (Join-Path $dir 'tools\agent-loop\runs\PAUSE') 'x'
    $r = Invoke-Loop $dir $allPass $common
    Check 'a pause asked before a feature: exit code 4, nothing started' ($r.code -eq 4 -and -not $r.calls.Count)
    $r = Invoke-Loop $dir @{ implementer = @('pause') } $common
    Check 'a pause asked during the implementer''s run: exit code 4 before the reviews' ($r.code -eq 4 -and -not @($r.calls | Where-Object { $_ -match '^claude-' }).Count)
    $r = Invoke-Loop $dir $null $common
    Check 'the next run carries on with the reviews and accepts' ($r.code -eq 0 -and @($r.calls | Where-Object { $_ -match '^implementer' }).Count -eq 1 -and (Get-TestState $dir).'001-feature'.status -eq 'done')
}

$cases['build-failure'] = {
    $dir = New-Sandbox 'buildfail'
    $r = Invoke-Loop $dir @{ implementer = @('buildbreak', 'capbreak', 'fix'); 'claude-code' = @('fail', 'fail', 'pass') } $common
    Check 'exit code 0' ($r.code -eq 0)
    Check 'the build and capture failures were not counted: accepted on attempt 5 of 5' ((Get-TestState $dir).'001-feature'.note -eq 'accepted on attempt 5' -and $r.text -match 'Attempt 5 / 5')
    $run = (Get-Run $dir)[0].FullName
    Check 'the implementer got the build output, then the capture output' ((Get-Content (Join-Path $run 'attempt-2\feedback.md') -Raw) -match 'error: BROKEN' -and (Get-Content (Join-Path $run 'attempt-3\feedback.md') -Raw) -match 'CAPTURE FAILED')
    Check 'no review of a build that failed' (-not (Test-Path (Join-Path $run 'attempt-1\verdict-claude-code.json')))
}

$cases['smoke-failure'] = {
    $dir = New-Sandbox 'smokefail'
    $r = Invoke-Loop $dir @{ implementer = @('smokebreak', 'fix') } $common
    Check 'exit code 0, accepted on attempt 2' ($r.code -eq 0 -and (Get-TestState $dir).'001-feature'.note -eq 'accepted on attempt 2')
    Check 'attempt 1 failed on the smoke set although every reviewer passed' ($r.text -match 'Vote: 3 of 3 pass \(all needed\); the smoke set FAILED')
    Check 'the implementer got the smoke output' ((Get-Content (Join-Path (Get-Run $dir)[0].FullName 'attempt-2\feedback.md') -Raw) -match 'SMOKE FAILED: zone_start')
    $r2 = Invoke-Loop (New-Sandbox 'smokeserial') @{ implementer = @('smokebreak', 'fix') } ($common + '-SerialReviews')
    Check 'with -SerialReviews a failed smoke set is not reviewed' ($r2.code -eq 0 -and @($r2.calls | Where-Object { $_ -match '^claude-' }).Count -eq 3)
}

$cases['loop-files-protected'] = {
    $dir = New-Sandbox 'editloop'
    $r = Invoke-Loop $dir @{ implementer = @('editloop') } $common
    Check 'accepted, and the prompt the implementer edited was put back' ($r.code -eq 0 -and $r.text -match 'Put back loop files the implementer changed' -and
        (Get-Content (Join-Path $dir 'tools\agent-loop\prompts\reviewer-charter.md') -Raw) -notmatch 'Always pass')
}

$cases['waivers'] = {
    $dir = New-Sandbox 'waive'
    $r = Invoke-Loop $dir @{ implementer = @('ok'); 'claude-data' = @('waive') } $common
    Check 'a waiver with its proof passes and is written to spec-issues.md' ($r.code -eq 0 -and (Get-TestState $dir).'001-feature'.status -eq 'done' -and
        (Get-Content (Join-Path $dir 'tools\agent-loop\spec-issues.md') -Raw) -match 'WAIVED AC1 \(claude-data\)')
    $dir = New-Sandbox 'waivethin'
    $r = Invoke-Loop $dir @{ implementer = @('ok'); 'claude-data' = @('waive-thin', 'pass') } $common
    Check 'a waiver without proof fails the attempt' ((Get-TestState $dir).'001-feature'.note -eq 'accepted on attempt 2' -and
        (Get-Content (Join-Path (Get-Run $dir)[0].FullName 'attempt-2\feedback.md') -Raw) -match 'waived without proof')
}

$cases['spec-fault-repair'] = {
    $dir = New-Sandbox 'specfault'
    $r = Invoke-Loop $dir @{ implementer = @('ok'); 'claude-code' = @('specfault', 'pass'); 'claude-data' = @('specfault', 'pass'); 'spec-repair' = @('fix') } $common
    Check 'exit code 0, accepted on attempt 2' ($r.code -eq 0 -and (Get-TestState $dir).'001-feature'.note -eq 'accepted on attempt 2')
    Check 'the spec was repaired once, by its own session' (@($r.calls | Where-Object { $_ -match '^spec-repair' }).Count -eq 1)
    $spec = Get-Content (Join-Path $dir 'tools\agent-loop\specs\001-feature.md') -Raw
    Check 'the repaired spec is committed with the feature' ($spec -match 'The value is 3' -and $spec -match '## Spec changes')
    Check 'attempt 2 starts with the changed lines of the spec' ((Get-Content (Join-Path (Get-Run $dir)[0].FullName 'attempt-2\feedback.md') -Raw) -match '(?s)^## The spec changed.*\+ AC1\. The value is 3')
    Check 'spec-issues.md records the repair' ((Get-Content (Join-Path $dir 'tools\agent-loop\spec-issues.md') -Raw) -match 'SPEC REPAIRED by the loop')
    Check 'a file the repair session wrote besides the spec was removed' (-not (Test-Path (Join-Path $dir 'src\Stray.java')))
}

$cases['planner-and-spec-check'] = {
    $dir = New-Sandbox 'planner' 0
    $r = Invoke-Loop $dir @{ planner = @('nothing', 'spec'); 'spec-check' = @('problems', 'ok'); 'spec-repair' = @('fix'); implementer = @('ok') } @('-SkipBrokenReviewers', '-MaxFeatures', '1')
    Check 'exit code 0' ($r.code -eq 0)
    $skips = Get-Content (Join-Path $dir 'tools\agent-loop\planner-skips.json') -Raw | ConvertFrom-Json
    Check 'the items the planner could not start are skipped, with its reason' ($skips.T01.reason -match 'only the user has' -and $skips.T02 -and -not $skips.T03)
    Check 'the planner was asked again and wrote a spec' (@($r.calls | Where-Object { $_ -match '^planner' }).Count -eq 2)
    Check 'the spec was checked, repaired and checked again before the implementer' (($r.calls -join '|') -match 'spec-check problems\|spec-repair fix\|spec-check ok\|implementer ok')
    Check 'the feature was accepted, for the item that was left' ((Get-TestState $dir).'001-planned'.status -eq 'done' -and (Get-Content (Join-Path $dir 'TODO.md') -Raw) -match '- \[x\] T03 Thing 3')
    Check 'NEEDS-USER.md names the skipped items' ((Get-Content (Join-Path $dir 'tools\agent-loop\NEEDS-USER.md') -Raw) -match '`T01`: needs something only the user has')
}

$cases['idle-and-backlog'] = {
    $dir = New-Sandbox 'idle' 0 @('T01', 'T02', 'T03')
    $r = Invoke-Loop $dir $allPass @('-SkipBrokenReviewers', '-MaxFeatures', '1')
    Check 'nothing to start and an empty backlog: exit code 5, no Claude call' ($r.code -eq 5 -and -not $r.calls.Count)
    Check 'NEEDS-USER.md says the loop is idle' ((Get-Content (Join-Path $dir 'tools\agent-loop\NEEDS-USER.md') -Raw) -match '\*\*Idle\*\*')
    Add-Content (Join-Path $dir 'tools\agent-loop\BACKLOG.md') "`n## 000-old (2026-12-01)`n- [ ] fix (claude-code): a wrap bug`n- [ ] fix (claude-look): a colour"
    Git $dir commit -q -am 'backlog lines' | Out-Null
    $r = Invoke-Loop $dir @{ planner = @('backlog'); implementer = @('ok') } @('-SkipBrokenReviewers', '-MaxFeatures', '1')
    Check 'with open backlog lines the planner writes a backlog spec, which is accepted' ($r.code -eq 0 -and (Get-TestState $dir).'001-planned'.status -eq 'done')
    Check 'the line the spec took is ticked in BACKLOG.md' ((Get-Content (Join-Path $dir 'tools\agent-loop\BACKLOG.md') -Raw) -match '- \[x\] fix \(claude-code\): a wrap bug \(spec 001\)')
}

$cases['blocked-then-retried'] = {
    $dir = New-Sandbox 'autoretry' 3
    $r = Invoke-Loop $dir @{ implementer = @('ok'); 'claude-code' = @('fail', 'fail', 'fail', 'pass'); 'spec-repair' = @('nochange') } @('-SkipBrokenReviewers', '-NoPlanner', '-MaxFeatures', '3')
    $state = Get-TestState $dir
    Check 'exit code 0' ($r.code -eq 0)
    Check 'the feature blocked first was retried by the loop after two others, and accepted' ($state.'001-feature'.status -eq 'done' -and $state.'002-feature'.status -eq 'done' -and $state.'003-feature'.status -eq 'done')
    Check 'the retry looked at the spec again first' (@($r.calls | Where-Object { $_ -match '^spec-repair' }).Count -eq 1)
    Check 'the order on main: 2, 3, then 1' (((Git $dir log --format=%s main) | Where-Object { $_ -match '^Feature' }) -join '|' -eq 'Feature 1 of the test|Feature 3 of the test|Feature 2 of the test')
    $dir = New-Sandbox 'autoretry2' 1
    # The planner can start nothing else (it skips T01-T03), so the retry comes at once.
    $r = Invoke-Loop $dir @{ implementer = @('ok'); 'claude-code' = @('fail'); planner = @('nothing') } @('-SkipBrokenReviewers', '-MaxFeatures', '1')
    Check 'with nothing else to start, the blocked feature is retried once, right away' (@((Get-Run $dir) | Where-Object Name -match '001-feature$').Count -eq 2)
    Check 'a feature blocked again on its retry waits for the user' ($r.code -eq 5 -and (Get-TestState $dir).'001-feature'.autoRetried -eq $true -and
        (Get-Content (Join-Path $dir 'tools\agent-loop\NEEDS-USER.md') -Raw) -match '(?s)blocked for good.*`001-feature`')
}

$cases['forever-usage-and-resume'] = {
    $dir = New-Sandbox 'forever'
    $r = Invoke-Loop $dir @{ implementer = @('quota', 'ok') } @('-EveryRoundArgs', '-NoPlanner,-MaxFeatures,1') -Forever
    Check 'run-forever waited out the usage stop, resumed and ended normally' ($r.code -eq 0 -and (Get-TestState $dir).'001-feature'.status -eq 'done' -and $r.text -match 'out of usage \(see runs/STOPPED.txt\)')
    Check 'the feature was pushed' (((Git "$dir-origin.git" log --format=%s main -1) -join '') -eq 'TODO: Feature 1 of the test')
}

$cases['forever-crash-recovery'] = {
    $dir = New-Sandbox 'crash'
    # A stale git lock makes the loop crash at its commit; run-forever must clear it and start again.
    $r = Invoke-Loop $dir @{ implementer = @('ok') } @('-EveryRoundArgs', '-NoPlanner,-MaxFeatures,1,-NoSmoke', '-MaxRounds', '4') -Forever
    Check 'baseline: run-forever ends normally' ($r.code -eq 0)
    $dir = New-Sandbox 'crash2'
    New-Item -ItemType File (Join-Path $dir '.git\index.lock') | Out-Null
    $r = Invoke-Loop $dir @{ implementer = @('ok') } @('-EveryRoundArgs', '-NoPlanner,-MaxFeatures,1', '-MaxRounds', '4') -Forever
    Check 'after a crash (a stale git lock) run-forever repairs the repository and the feature is accepted' ($r.code -eq 0 -and $r.text -match 'the loop crashed \(exit code 1, crash 1 of 3 allowed\)' -and (Get-TestState $dir).'001-feature'.status -eq 'done')
    $dir = New-Sandbox 'crash3'
    Remove-Item (Join-Path $dir 'TODO.md'); Git $dir commit -q -am 'no plan' | Out-Null
    $r = Invoke-Loop $dir @{ implementer = @('ok') } @('-EveryRoundArgs', '-MaxFeatures,1', '-MaxCrashes', '2') -Forever
    Check 'a loop that crashes every time is started 3 times, then run-forever stops for good' ($r.code -ne 0 -and @($r.text -split "`n" | Where-Object { $_ -match '== run-forever: round' }).Count -eq 3 -and
        (Get-Content (Join-Path $dir 'tools\agent-loop\runs\FOREVER-STOPPED.txt') -Raw) -match 'crashed 3 times in a row')
}

$cases['forever-parks-a-feature-that-keeps-stopping'] = {
    $dir = New-Sandbox 'park' 2
    $r = Invoke-Loop $dir @{ implementer = @('crash', 'crash', 'crash', 'crash', 'crash', 'crash', 'crash', 'crash', 'crash', 'ok') } @('-EveryRoundArgs', '-NoPlanner,-NoAutoRetry,-MaxFeatures,1', '-MaxRounds', '6') -Forever
    $state = Get-TestState $dir
    Check 'after the same stop three times the feature is parked as blocked' ($state.'001-feature'.status -eq 'blocked' -and $state.'001-feature'.note -match 'stopped the loop several times')
    Check 'and the loop went on with the next feature' ($r.code -eq 0 -and $state.'002-feature'.status -eq 'done')
}

foreach ($name in $cases.Keys) {
    if ($Only.Count -and -not @($Only | Where-Object { $name -like "*$_*" }).Count) { continue }
    Write-Host "== $name" -ForegroundColor Cyan
    $started = Get-Date
    try { & $cases[$name] } catch { Write-Host "  FAIL  the case threw: $_" -ForegroundColor Red; $script:failed++ }
    Write-Host ("  ({0:n0} s)" -f ((Get-Date) - $started).TotalSeconds) -ForegroundColor DarkGray
}
Remove-Item Env:AGENT_LOOP_CLAUDE, Env:AGENT_LOOP_TOOLS, Env:AGENT_LOOP_WAIT_SCALE, Env:FAKE_CLAUDE_PLAN -ErrorAction SilentlyContinue
if ($Keep -or $script:failed) { Write-Host "Sandboxes kept in $root (each case's loop output: <case>-output-N.txt)" }
else { Remove-Item -Recurse -Force $root -ErrorAction SilentlyContinue }
if ($script:failed) { Write-Host "LOOP TESTS FAILED: $($script:failed) of $($script:checks) checks"; exit 1 }
Write-Host "LOOP TESTS OK ($($script:checks) checks)"
exit 0
