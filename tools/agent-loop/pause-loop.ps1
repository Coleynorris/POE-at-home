# Asks the running agent loop to pause. It stops at its next safe point (between features, before a
# review, or between attempts), writes runs/resume.json when a feature is under way, and exits;
# run-forever stops with it. resume-loop (or start-loop, between features) carries on.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/pause-loop.ps1 [-Cancel]
param([switch]$Cancel)
$runs = Join-Path $PSScriptRoot 'runs'
$flag = Join-Path $runs 'PAUSE'
if ($Cancel) {
    if (Test-Path $flag) { Remove-Item $flag; 'PAUSE CANCELLED: the loop carries on.' } else { 'No pause was asked.' }
    exit 0
}
$running = @(Get-CimInstance Win32_Process -Filter "Name='powershell.exe' OR Name='pwsh.exe'" |
    Where-Object { $_.CommandLine -match 'run-(loop|forever)\.ps1' -and $_.CommandLine -notmatch 'agent-loop-test-' -and $_.ProcessId -ne $PID })
if (-not $running.Count) { 'NOT RUNNING: there is nothing to pause.'; exit 1 }
New-Item -ItemType Directory -Force $runs | Out-Null
Set-Content -Path $flag -Value (Get-Date -Format 's') -Encoding ASCII
'PAUSE ASKED: the loop stops at its next safe point (a Claude step under way finishes first, which can take a while).'
'Check with loop-status; resume-loop carries on afterwards. To take it back: pause-loop.ps1 -Cancel'
