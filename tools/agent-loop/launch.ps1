# Starts the agent loop (run-forever.ps1) in its own minimized PowerShell window, after the checks
# the loop would fail on anyway. The window doesn't depend on the Claude session that started it.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/launch.ps1 -Mode start|resume [-LoopArgs "-MaxFeatures 1"]
param(
    [ValidateSet('start', 'resume')][string]$Mode = 'start',
    [string]$LoopArgs = ''   # passed to run-loop.ps1 on the first round, e.g. "-MaxFeatures 1" or "-Retry 020-ui-kit"
)
$loop = $PSScriptRoot
$repo = (Resolve-Path (Join-Path $loop '..\..')).Path
Set-Location $repo
$resumePath = Join-Path $loop 'runs\resume.json'

$running = @(Get-CimInstance Win32_Process -Filter "Name='powershell.exe' OR Name='pwsh.exe'" |
    Where-Object { $_.CommandLine -match 'run-(loop|forever)\.ps1' -and $_.CommandLine -notmatch 'agent-loop-test-' -and $_.ProcessId -ne $PID })
if ($running.Count) { "ALREADY RUNNING: pid $($running.ProcessId -join ', '). Use loop-status."; exit 1 }

$branch = (& git rev-parse --abbrev-ref HEAD).Trim()
if ($Mode -eq 'resume') {
    if (-not (Test-Path $resumePath)) { 'NOTHING TO RESUME: there is no runs/resume.json. Use start-loop.'; exit 1 }
    $r = Get-Content $resumePath -Raw | ConvertFrom-Json
    if ($branch -ne $r.branch) { "WRONG BRANCH: $branch is checked out; the stopped feature $($r.specId) is on $($r.branch) (git switch $($r.branch))."; exit 1 }
    "Resuming $($r.specId), attempt $($r.attempt) (stopped during the $($r.kind), by $($r.stoppedBy), on $($r.date))."
} else {
    if (Test-Path $resumePath) {
        $r = Get-Content $resumePath -Raw | ConvertFrom-Json
        "A STOPPED FEATURE IS WAITING: $($r.specId), attempt $($r.attempt) on $($r.branch). Use resume-loop (or delete runs/resume.json to drop it)."; exit 1
    }
    if ($branch -ne 'main') { "WRONG BRANCH: $branch is checked out; the loop starts from main (git switch main)."; exit 1 }
    if (& git status --porcelain --untracked-files=no) { 'DIRTY: main has uncommitted changes. Commit or stash them first.'; exit 1 }
}

Remove-Item (Join-Path $loop 'runs\PAUSE') -ErrorAction SilentlyContinue   # a pause asked for earlier is over
$command = "& '$loop\run-forever.ps1'"
$parts = @($LoopArgs -split '\s+' | Where-Object { $_ })
if ($parts.Count) { $command += ' -LoopArgs ' + (($parts | ForEach-Object { "'" + ($_ -replace "'", "''") + "'" }) -join ',') }
$process = Start-Process powershell -ArgumentList '-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', $command `
    -WorkingDirectory $repo -WindowStyle Minimized -PassThru
"STARTED: pid $($process.Id) in a minimized PowerShell window$(if ($parts.Count) { " (loop args: $LoopArgs)" })."
'Logs: tools/agent-loop/runs/forever-*.log; every attempt: tools/agent-loop/runs/<date>-<spec>/.'
