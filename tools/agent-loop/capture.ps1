# Runs one capture scenario of the game (needs build.ps1 first) and saves its screenshots.
# Usage: powershell -NoProfile -File tools/agent-loop/capture.ps1 -Scenario zone_start -OutDir <folder>
# No window opens: the game plays the scenario off-screen and saves its own frames, so a capture never
# pulls you out of a full-screen program. To watch it play, add -Dcapture.window=true to the java
# arguments below (EXILE_CAPTURE_MONITOR then picks the monitor: 1 = the first one that isn't the main one).
# Captures are silent (-Daudio.mute=true); set EXILE_CAPTURE_SOUND=1 to hear one.
# Exit code 0 = the game ended normally and wrote at least one PNG.
# After a capture, a small JPEG copy of every screenshot over 1 MB is written to <OutDir>\small and listed:
# a Claude session opens those, never the full-size PNGs (a few of them in one request stall the
# connection until it drops). -NoCopies skips that (the smoke set and the loop's own captures).
param(
    [Parameter(Mandatory = $true)][string]$Scenario,
    [Parameter(Mandatory = $true)][string]$OutDir,
    [int]$TimeoutSec = 90,
    # A number: the game's dice are seeded with it (-Dexile.seed), so two runs of the scenario give
    # the same notes. smoke.ps1 uses it; without it the dice are random, as in normal play.
    [string]$Seed = '',
    # The capture's own frame limit (-Dcapture.maxFrames, 3600 by default). Loading frames count
    # too, and loading is slow on a busy machine: smoke.ps1 raises it so a scenario is not cut short.
    [int]$MaxFrames = 0,
    [switch]$NoCopies
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
New-Item -ItemType Directory -Force $OutDir | Out-Null
$OutDir = (Resolve-Path $OutDir).Path
$classpath = (Join-Path $repo 'out\agent') + ';' + (Join-Path $repo 'resources')
$log = Join-Path $OutDir "$Scenario.log"
$err = Join-Path $OutDir "$Scenario.err.log"

$javaArgs = @(
    "-Dcapture.dir=`"$OutDir`"",
    "-Dcapture.scenario=$Scenario",
    "-Dscreen.monitor=$(if ($env:EXILE_CAPTURE_MONITOR) { $env:EXILE_CAPTURE_MONITOR } else { 0 })",
    # Silent captures: the sound device is still opened and fed (same checks), at zero volume.
    # Set EXILE_CAPTURE_SOUND=1 to hear a capture.
    "-Daudio.mute=$(if ($env:EXILE_CAPTURE_SOUND) { 'false' } else { 'true' })",
    $(if ($MaxFrames -gt 0) { "-Dcapture.maxFrames=$MaxFrames" } else { '-Dcapture.defaultFrames=true' }),
    $(if ($Seed) { "-Dexile.seed=$Seed" } else { '-Dexile.unseeded=true' }),
    '-cp', "`"$classpath`"",
    'scenarios.CaptureApp'
)
$process = Start-Process -FilePath 'java' -ArgumentList $javaArgs -WorkingDirectory $repo `
    -RedirectStandardOutput $log -RedirectStandardError $err -PassThru -WindowStyle Hidden
$null = $process.Handle   # keeps the handle so ExitCode is readable after the wait

if (-not $process.WaitForExit($TimeoutSec * 1000)) {
    # The java on PATH can be a launcher that starts the real JDK java as a child: end the
    # whole tree, or the game keeps running and holds the caller's output pipe open.
    & taskkill /PID $process.Id /T /F 2>&1 | Out-Null
    Write-Host "CAPTURE TIMEOUT after $TimeoutSec s (scenario $Scenario never stopped the game)"
    exit 2
}
$shots = @(Get-ChildItem -Path $OutDir -Filter *.png -ErrorAction SilentlyContinue)
if ($process.ExitCode -ne 0) {
    Write-Host "CAPTURE FAILED: game exited with code $($process.ExitCode). See $err"
    Get-Content $err -Tail 30 -ErrorAction SilentlyContinue
    exit 1
}
if ($shots.Count -eq 0) {
    Write-Host "CAPTURE FAILED: no screenshot written. See $err"
    Get-Content $err -Tail 30 -ErrorAction SilentlyContinue
    exit 1
}
Write-Host "CAPTURE OK: $($shots.Count) screenshot(s) in $OutDir"
$big = @($shots | Where-Object { $_.Length -gt 1MB })
if ($NoCopies -or -not $big.Count) {
    $shots | ForEach-Object { Write-Host "  $($_.Name)" }
    exit 0
}
$ErrorActionPreference = 'Continue'
$copies = @(& python -X utf8 (Join-Path $PSScriptRoot 'read-guard.py') copy --to (Join-Path $OutDir 'small') @($big | ForEach-Object { $_.FullName }) 2>$null)
Write-Host 'Open these small copies to look at the screenshots (not the full-size PNGs):'
$copies | ForEach-Object { Write-Host "  $_" }
$shots | Where-Object { $_.Length -le 1MB } | ForEach-Object { Write-Host "  $($_.FullName)" }
exit 0
