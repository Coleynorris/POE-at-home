# Keeps the agent loop running unattended (e.g. overnight).
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/run-forever.ps1
#   - runs run-loop.ps1 with -Push -SkipBrokenReviewers (review panel: the three Claude specialists) (plus any -LoopArgs given, on the
#     first round only: e.g. -LoopArgs '-Retry','020-x' from -Command);
#   - when the loop stops because Claude is out of usage (exit code 3), it waits and starts it again:
#     the loop carries on from runs/resume.json, so nothing is redone. It tries again every
#     -WaitMinutes (default 20) until Claude's limit has reset;
#   - it stops for good when the loop ends normally (no work left) or crashes (any other exit
#     code): runs/FOREVER-STOPPED.txt says why, with the end of the log.
param(
    [int]$WaitMinutes = 20,
    [string[]]$LoopArgs = @()
)
$loopDir = $PSScriptRoot
$repo = (Resolve-Path (Join-Path $loopDir '..\..')).Path
$runsDir = Join-Path $loopDir 'runs'
$stopFile = Join-Path $runsDir 'FOREVER-STOPPED.txt'
Remove-Item $stopFile -ErrorAction SilentlyContinue
Set-Location $repo
$round = 0
while ($true) {
    $round++
    $log = Join-Path $runsDir ("forever-" + (Get-Date -Format 'yyyyMMdd-HHmmss') + ".log")
    Write-Host "== run-forever: round $round at $(Get-Date -Format 'HH:mm'), log $log" -ForegroundColor Cyan
    $loopCall = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path $loopDir 'run-loop.ps1'),
        '-Push', '-SkipBrokenReviewers') + $(if ($round -eq 1) { $LoopArgs } else { @() })   # e.g. -Retry: first round only
    & powershell @loopCall 2>&1 | ForEach-Object { "$_" } | Tee-Object -FilePath $log
    $code = $LASTEXITCODE
    if ($code -eq 3) {
        Write-Host "== run-forever: out of usage (see runs/STOPPED.txt); trying again at $((Get-Date).AddMinutes($WaitMinutes).ToString('HH:mm'))" -ForegroundColor Yellow
        Start-Sleep -Seconds ($WaitMinutes * 60)
        continue
    }
    $why = $(if ($code -eq 0) { 'the loop ended normally (no work left it can do)' } elseif ($code -eq 4) { 'paused (pause-loop): resume-loop or start-loop carries on' } else { "the loop crashed (exit code $code)" })
    $tail = (Get-Content $log -Tail 40 -ErrorAction SilentlyContinue) -join "`r`n"
    [IO.File]::WriteAllText($stopFile, "$(Get-Date -Format 's') run-forever stopped: $why.`r`nLog: $log`r`n`r`n$tail`r`n")
    Write-Host "== run-forever stopped: $why" -ForegroundColor Red
    exit $code
}
