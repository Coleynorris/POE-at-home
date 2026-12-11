# Watches the Exile agent loop without using any Claude tokens. Every 5 minutes it checks that
# run-forever.ps1 is still running and that the loop has written something recently. It exits (which
# wakes the Claude session that started it) only when the loop has stopped or looks stuck.
# -SlowHours: wake the session when one feature has run longer than this; -SlowSeen: a run folder
# already looked at (it doesn't wake the session again). It also wakes the session once when the loop
# says it is idle or waiting (NEEDS-USER.md); -IdleSeen: that was already looked at.
param([int]$EveryMinutes = 5, [int]$StallMinutes = 150, [double]$SlowHours = 3.5, [string]$SlowSeen = '', [switch]$IdleSeen)
$repo = 'C:\Projects\projet-final-coleynorris'
$runs = Join-Path $repo 'tools\agent-loop\runs'

function Get-Loop {
    @(Get-CimInstance Win32_Process -Filter "Name='powershell.exe' OR Name='pwsh.exe'" |
        Where-Object { $_.CommandLine -match 'run-(loop|forever)\.ps1' -and $_.CommandLine -notmatch 'agent-loop-test-' })
}
function Get-LastWrite {
    # Newest file anywhere under runs/ (logs, screenshots, verdicts): the loop's heartbeat.
    (Get-ChildItem $runs -Recurse -File -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1).LastWriteTime
}

$started = Get-Date
"watch started $(Get-Date -Format 'yyyy-MM-dd HH:mm'), loop processes: $((Get-Loop).Count)"
while ($true) {
    Start-Sleep -Seconds ($EveryMinutes * 60)
    if ((Get-Loop).Count -eq 0) { $why = 'STOPPED: run-forever is no longer running'; break }
    $last = Get-LastWrite
    # Out of usage: run-forever wrote STOPPED.txt and waits for the reset on purpose (up to hours).
    $stopFile = Get-Item (Join-Path $runs 'STOPPED.txt') -ErrorAction SilentlyContinue
    $waitingForReset = $stopFile -and $last -and $stopFile.LastWriteTime -ge $last.AddMinutes(-2) -and
        ((Get-Date) - $stopFile.LastWriteTime).TotalHours -lt 8
    if (-not $waitingForReset -and $last -and ((Get-Date) - $last).TotalMinutes -gt $StallMinutes) {
        $why = "STALLED: nothing written under runs/ since $($last.ToString('HH:mm'))"; break
    }
    # Idle or waiting: the loop has nothing it can start, or the last features were all blocked.
    $idle = @(Get-Content (Join-Path $repo 'tools\agent-loop\NEEDS-USER.md') -Encoding UTF8 -ErrorAction SilentlyContinue | Where-Object { $_ -match '^- \*\*(Idle|Waiting)' })
    if ($idle.Count -and -not $IdleSeen) { $why = "IDLE: $($idle[0])"; break }
    # Slow: one feature (a run folder) going on for hours, e.g. a reviewer failing over and over.
    $run = Get-ChildItem $runs -Directory | Where-Object Name -match '^\d{8}-\d{6}-' | Sort-Object Name | Select-Object -Last 1
    if (-not $waitingForReset -and $run -and ((Get-Date) - $run.CreationTime).TotalHours -gt $SlowHours -and $run.Name -ne $SlowSeen) {
        $why = "SLOW: $($run.Name) has been running since $($run.CreationTime.ToString('HH:mm'))"; break
    }
}
"$why (checked at $(Get-Date -Format 'yyyy-MM-dd HH:mm'), watching since $($started.ToString('HH:mm')))"
foreach ($f in 'FOREVER-STOPPED.txt', 'STOPPED.txt', 'PAUSE') {
    $p = Join-Path $runs $f
    if (Test-Path $p) { "--- $f ($((Get-Item $p).LastWriteTime.ToString('HH:mm')))"; Get-Content $p -Tail 8 }
}
$log = Get-ChildItem $runs -Filter 'forever-*.log' | Sort-Object LastWriteTime | Select-Object -Last 1
if ($log) { "--- tail of $($log.Name)"; Get-Content $log.FullName -Tail 25 }
