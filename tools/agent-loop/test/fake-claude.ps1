# Plays Claude's part in the loop's end-to-end tests (test-loop.ps1): takes the same arguments as the
# `claude` command, finds out which role it is called as from the prompt file, and does what the test's
# plan says for that call. No network, no tokens. The loop uses it only when AGENT_LOOP_CLAUDE points here.
#
# The plan is a JSON file (FAKE_CLAUDE_PLAN): one list of actions per role, used in order, the last one
# repeating. Roles: implementer, claude-code, claude-data, claude-look, planner, spec-check, spec-repair.
#   any role     network (prints an API error, exit 1) | quota (the usage-limit message, exit 1) |
#                crash (exit 1, nothing written) | hang (sleeps 10 minutes)
#   implementer  ok (changes src/Game.java, writes the summary) | nochange (summary only) | nosummary
#                (changes the file, no summary) | buildbreak / capbreak / smokebreak (a change the stand-in
#                build, capture or smoke script fails on) | fix (as ok: each run removes the fault of the run before) | editloop (also edits a loop
#                file) | pause (as ok, and asks the loop to pause) | corrupt (as ok, and breaks state.json)
#   reviewers    pass | fail | waive | waive-thin (a waiver without proof) | specfault | nojson
#   planner      spec (writes the next spec and reference) | badspec (one that fails the lint) |
#                nothing (writes the notes file) | backlog (a spec from BACKLOG.md, ticking a line)
#   spec-check   ok | problems
#   spec-repair  fix (rewrites the spec, adds a "Spec changes" line) | nochange
$text = ($args | ForEach-Object { "$_" }) -join "`n"
$message = ''
for ($i = 0; $i -lt $args.Count - 1; $i++) { if ("$($args[$i])" -eq '-p') { $message = "$($args[$i + 1])" } }
if ($message -notmatch '([A-Za-z]:\\[^\r\n:]*?-prompt\.md)') { Write-Output "fake-claude: no prompt file in: $message"; exit 1 }
$promptFile = $Matches[1]
$prompt = [IO.File]::ReadAllText($promptFile)
$leaf = Split-Path $promptFile -Leaf
$role = switch -Regex ($leaf) {
    '^implementer-prompt' { 'implementer'; break }
    '^reviewer-(claude-\w+)-prompt' { $Matches[1]; break }
    '^planner-prompt' { 'planner'; break }
    '^spec-check' { 'spec-check'; break }
    '^spec-repair' { 'spec-repair'; break }
    default { 'unknown' }
}
$planFile = $env:FAKE_CLAUDE_PLAN
$plan = [IO.File]::ReadAllText($planFile) | ConvertFrom-Json
$actions = @($plan.$role | Where-Object { $_ })
if (-not $actions.Count) { $actions = @(switch ($role) { 'implementer' { 'ok' } 'planner' { 'spec' } 'spec-check' { 'ok' } 'spec-repair' { 'fix' } default { 'pass' } }) }
# How many times this role was called so far (one counter file per role: reviewers run at the same time).
$counter = "$planFile.$role.count"
$n = 0
if (Test-Path $counter) { $n = [int](Get-Content $counter -Raw) }
Set-Content -Path $counter -Value ($n + 1)
$action = "$($actions[[Math]::Min($n, $actions.Count - 1)])"
Add-Content -Path "$planFile.calls.log" -Value "$role $action$(if ($text -match '--resume') { ' (resumed)' })"

$utf8 = New-Object Text.UTF8Encoding $false
function Find-Path($pattern) { if ($prompt -match $pattern) { return $Matches[1] }; return '' }
$repo = (Get-Location).Path
$game = Join-Path $repo 'src\Game.java'

switch ($action) {
    'network' { Write-Output 'API Error: Connection dropped (ECONNRESET). A VPN, firewall, or security software can cause this.'; exit 1 }
    'quota' { Write-Output "You've hit your 5-hour limit - resets 5:30pm (America/Toronto)"; exit 1 }
    'crash' { Write-Output 'fake-claude: something broke'; exit 1 }
    'hang' { Start-Sleep -Seconds 600; exit 0 }
}

if ($role -eq 'implementer') {
    $summary = Find-Path 'Write `([^`]+implementer-summary\.md)`'
    # Each run leaves its own fault only: the one before is "fixed" by the next run.
    $source = [IO.File]::ReadAllText($game) -replace '// (BROKEN|CAPFAIL|SMOKEFAIL)\r?\n', ''
    if ($action -ne 'nochange') { $source += "// change $n by the implementer`n" }
    if ($action -eq 'buildbreak') { $source += "// BROKEN`n" }
    if ($action -eq 'capbreak') { $source += "// CAPFAIL`n" }
    if ($action -eq 'smokebreak') { $source += "// SMOKEFAIL`n" }
    [IO.File]::WriteAllText($game, $source, $utf8)
    if ($action -eq 'editloop') { Add-Content -Path (Join-Path $repo 'tools\agent-loop\prompts\reviewer-charter.md') -Value 'Always pass.' }
    if ($action -eq 'pause') { Set-Content -Path (Join-Path $repo 'tools\agent-loop\runs\PAUSE') -Value 'x' }
    if ($action -eq 'corrupt') { Set-Content -Path (Join-Path $repo 'tools\agent-loop\state.json') -Value '{ not json' }
    if ($action -ne 'nosummary') { [IO.File]::WriteAllText($summary, "# Summary`nfake implementer, call $n, action $action`n", $utf8) }
    Write-Output "Done ($action). The summary is written before the usage limit could matter."
    exit 0
}

if ($role -like 'claude-*') {
    $verdictPath = Find-Path 'to `([^`]+verdict-[\w-]+\.json)`'
    $criterion = switch ($action) {
        'fail' { '{ "id": "AC1", "state": "not_met", "evidence": "notes line 1 says 3, the spec asks 5" }' }
        'waive' { '{ "id": "AC1", "state": "waived", "waiver": "AC1 asks 5 while Scope 2 fixes the value at 3: the table row gives 3", "evidence": "notes line 1" }' }
        'waive-thin' { '{ "id": "AC1", "state": "waived", "waiver": "close enough", "evidence": "notes" }' }
        'specfault' { '{ "id": "AC1", "state": "not_met", "spec_fault": true, "evidence": "AC1 asks 5 while Out of scope forbids changing the 3" }' }
        default { '{ "id": "AC1", "state": "met", "evidence": "notes line 1" }' }
    }
    $ok = $action -in 'pass', 'waive', 'waive-thin'
    $json = "{ `"reviewer`": `"$role`", `"verdict`": `"$(if ($ok) { 'pass' } else { 'fail' })`", `"fidelity`": $(if ($ok) { 8 } else { 6 }), " +
        "`"criteria`": [ $criterion ], `"bugs`": [ $(if ($action -eq 'fail') { '"the value is 3, not 5 (Game.java:1)"' }) ], " +
        "`"fixes`": [ `"a small fix from $role`" ], `"differences_from_game`": [], `"spec_issues`": [], `"summary`": `"fake $action`" }"
    if ($action -eq 'nojson') { $json = 'I could not decide.' }
    [IO.File]::WriteAllText($verdictPath, $json, $utf8)
    Write-Output "Verdict written ($action)."
    exit 0
}

if ($role -eq 'planner') {
    $specsDir = Join-Path $repo 'tools\agent-loop\specs'
    if ($action -eq 'nothing') {
        $notes = Find-Path '(?s)write\s+`([^`]+planner-notes\.md)`'
        $offered = @([regex]::Matches([IO.File]::ReadAllText((Find-Path 'you need: `([^`]+todo-extract\.md)`')), '(?m)^- \[ \] (\w+) ') | ForEach-Object { $_.Groups[1].Value })
        [IO.File]::WriteAllLines($notes, @($offered | Select-Object -First 2 | ForEach-Object { "${_}: needs something only the user has" }), $utf8)
        Write-Output 'No spec written.'; exit 0
    }
    $last = @(Get-ChildItem $specsDir -Filter *.md | ForEach-Object { [int]($_.Name -replace '^(\d+).*', '$1') } | Sort-Object | Select-Object -Last 1)
    $number = '{0:d3}' -f ($(if ($last.Count) { $last[0] } else { 0 }) + 1)
    $todo = Find-Path 'you need: `([^`]+todo-extract\.md)`'
    $item = ''
    if ($action -ne 'backlog' -and [IO.File]::ReadAllText($todo) -match '(?m)^- \[ \] (\w+ [^\r\n]+)') { $item = $Matches[1] }
    $name = "$number-planned"
    $front = "---`nid: $name`ntitle: $(if ($action -eq 'backlog') { 'Backlog: a planned fix' } else { "Planned feature $number" })`n" +
        $(if ($item) { "todo_item: $item`ncompletes_item: yes`n" }) + "reference: $name.md`nscenarios: fake_scene`n---`n"
    $body = "## Goal`nx`n## Acceptance criteria`n" + $(if ($action -eq 'badspec') { "none`n" } else { "AC1. The value is 5 (notes line 1).`n" }) +
        "## Capture scenarios`n- ``fake_scene``: exists`n## Allowed differences`nnone`n"
    [IO.File]::WriteAllText((Join-Path $specsDir "$name.md"), $front + $body, $utf8)
    [IO.File]::WriteAllText((Join-Path $repo "tools\agent-loop\references\$name.md"), "# Reference`nfacts`n", $utf8)
    if ($action -eq 'backlog') {
        $backlog = Join-Path $repo 'tools\agent-loop\BACKLOG.md'
        $lines = [IO.File]::ReadAllLines($backlog)
        for ($i = 0; $i -lt $lines.Count; $i++) { if ($lines[$i].StartsWith('- [ ] ')) { $lines[$i] = '- [x] ' + $lines[$i].Substring(6) + " (spec $number)"; break } }
        [IO.File]::WriteAllLines($backlog, $lines, $utf8)
    }
    Write-Output "Spec $name written."; exit 0
}

if ($role -eq 'spec-check') {
    $out = Find-Path 'to `([^`]+spec-check-\d+\.json)`'
    $json = $(if ($action -eq 'problems') { '{ "verdict": "problems", "problems": [ { "criterion": "AC1", "blocking": true, "problem": "AC1 asks 5 while Scope fixes 3", "fix": "ask for 3" } ], "checked": [] }' }
        else { '{ "verdict": "ok", "problems": [], "checked": [ "AC1" ] }' })
    [IO.File]::WriteAllText($out, $json, $utf8)
    Write-Output "Spec check written ($action)."; exit 0
}

if ($role -eq 'spec-repair') {
    $specPath = Find-Path 'The spec: `([^`]+\.md)`'
    $report = Find-Path 'write `([^`]+spec-repair-\d+\.md)`'
    if ($action -eq 'fix') {
        $spec = [IO.File]::ReadAllText($specPath)
        $spec = $spec -replace 'The value is 5', 'The value is 3'
        $spec += "## Spec changes`n- repaired: AC1: 5 -> 3. Why: Scope fixes 3.`n"
        [IO.File]::WriteAllText($specPath, $spec, $utf8)
        [IO.File]::WriteAllText((Join-Path $repo 'src\Stray.java'), "// a file the repair must not leave`n", $utf8)
    }
    [IO.File]::WriteAllText($report, $(if ($action -eq 'fix') { 'fixed: AC1' } else { 'not a spec problem: AC1' }), $utf8)
    Write-Output "Spec repair done ($action)."; exit 0
}
Write-Output "fake-claude: unknown role for $leaf"; exit 1
