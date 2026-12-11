# A short report on the agent loop: running or not, what it is on, the latest verdicts, why it stopped.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/status.ps1
$loop = $PSScriptRoot
$repo = (Resolve-Path (Join-Path $loop '..\..')).Path
Set-Location $repo
$runs = Join-Path $loop 'runs'
function Read-Json($path) { if (-not (Test-Path $path)) { return $null }; try { Get-Content $path -Raw -Encoding UTF8 -ErrorAction Stop | ConvertFrom-Json } catch { $null } }
function Get-Short($text, $max) { $t = "$text" -replace '\s+', ' '; if ($t.Length -gt $max) { $t.Substring(0, $max) + '...' } else { $t } }

$running = @(Get-CimInstance Win32_Process -Filter "Name='powershell.exe' OR Name='pwsh.exe'" |
    Where-Object { $_.CommandLine -match 'run-(loop|forever)\.ps1' -and $_.CommandLine -notmatch 'agent-loop-test-' -and $_.ProcessId -ne $PID })
if ($running.Count) {
    $first = $running | Sort-Object CreationDate | Select-Object -First 1
    "RUNNING: yes (pid $($running.ProcessId -join ', '), since $($first.CreationDate.ToString('yyyy-MM-dd HH:mm')))"
} else { 'RUNNING: no' }
"BRANCH: $((& git rev-parse --abbrev-ref HEAD).Trim()); main is at $((& git log -1 --format='%h %s (%cr)' main))"
$changed = @(& git status --porcelain).Count
if ($changed) { "WORKING TREE: $changed changed file(s)" }

if (Test-Path (Join-Path $runs 'PAUSE')) { 'PAUSE ASKED: the loop stops at its next safe point (between features, before a review or between attempts)' }
$resume = Read-Json (Join-Path $runs 'resume.json')
if ($resume) { "WAITING TO RESUME: $($resume.specId), attempt $($resume.attempt), stopped during the $($resume.kind) by $($resume.stoppedBy) on $($resume.date) -> resume-loop" }
foreach ($name in 'STOPPED.txt', 'FOREVER-STOPPED.txt') {
    $path = Join-Path $runs $name
    if (Test-Path $path) { "${name}: " + (Get-Short ((Get-Content $path -TotalCount 2) -join ' ') 300) }
}

# Why the loop is waiting, if it said so (NEEDS-USER.md, section "The loop itself").
$needs = Join-Path $loop 'NEEDS-USER.md'
if (Test-Path $needs) {
    $waiting = @(Get-Content $needs -Encoding UTF8 | Where-Object { $_ -match '^- \*\*(Idle|Waiting)' })
    foreach ($line in $waiting) { 'LOOP SAYS: ' + (Get-Short ($line.Substring(2)) 300) }
    'NEEDS YOU: see tools/agent-loop/NEEDS-USER.md (blocked for good, items the planner could not start, [USER] items, open decisions)'
}

$state = Read-Json (Join-Path $loop 'state.json')
if ($state) {
    $specs = @($state.PSObject.Properties)
    $done = @($specs | Where-Object { $_.Value.status -eq 'done' })
    $blocked = @($specs | Where-Object { $_.Value.status -eq 'blocked' })
    "SPECS: $($done.Count) done, $($blocked.Count) blocked$(if ($done.Count) { "; last done: $(($done | Sort-Object { $_.Value.date } | Select-Object -Last 1).Name)" })"
    foreach ($b in $blocked) { "  blocked: $($b.Name) ($(Get-Short $b.Value.note 140))" }
}

$run = Get-ChildItem $runs -Directory -Filter '20*' -ErrorAction SilentlyContinue | Sort-Object Name | Select-Object -Last 1
if ($run) {
    $attempt = Get-ChildItem $run.FullName -Directory -Filter 'attempt-*' | Sort-Object { [int]($_.Name -replace '\D', '') } | Select-Object -Last 1
    "LATEST RUN: $($run.Name)$(if ($attempt) { ", $($attempt.Name)" })"
    if ($attempt) {
        $verdicts = @(Get-ChildItem $attempt.FullName -Filter 'verdict-*.json')
        if (-not $verdicts.Count) { '  no verdict yet (implementing, building or reviewing)' }
        foreach ($file in $verdicts) {
            $v = Read-Json $file.FullName
            if ($v) { "  $($file.BaseName -replace '^verdict-', ''): $($v.verdict), fidelity $($v.fidelity), $(@($v.bugs | Where-Object { $_ }).Count) bug(s): $(Get-Short $v.summary 220)" }
        }
    }
}

$log = Get-ChildItem $runs -Filter 'forever-*.log' -ErrorAction SilentlyContinue | Sort-Object LastWriteTime | Select-Object -Last 1
if ($log) {
    "LOG: $($log.FullName) (last written $($log.LastWriteTime.ToString('HH:mm')))"
    Get-Content $log.FullName -Tail 12 -Encoding UTF8 | ForEach-Object { '  ' + (Get-Short ($_ -replace "`0", '') 200) }
}
