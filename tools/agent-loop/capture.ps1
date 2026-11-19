# Runs one capture scenario of the game (needs build.ps1 first) and saves its screenshots.
# Usage: powershell -NoProfile -File tools/agent-loop/capture.ps1 -Scenario zone_start -OutDir <folder>
# The game window opens for a few seconds and closes by itself. To open it on another monitor,
# set EXILE_CAPTURE_MONITOR first (1 = the first monitor that isn't the main one).
# Exit code 0 = the game ended normally and wrote at least one PNG.
param(
    [Parameter(Mandatory = $true)][string]$Scenario,
    [Parameter(Mandatory = $true)][string]$OutDir,
    [int]$TimeoutSec = 90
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
    '-cp', "`"$classpath`"",
    'Exile.App'
)
$process = Start-Process -FilePath 'java' -ArgumentList $javaArgs -WorkingDirectory $repo `
    -RedirectStandardOutput $log -RedirectStandardError $err -PassThru -WindowStyle Normal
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
$shots | ForEach-Object { Write-Host "  $($_.Name)" }
exit 0
