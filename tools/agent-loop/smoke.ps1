# The regression gate: builds the game, runs the unit tests (if any) and plays a fixed set of old
# capture scenarios. Costs no tokens. The loop runs it after every build (run-loop.ps1).
# Usage: powershell -NoProfile -File tools/agent-loop/smoke.ps1 [-OutDir <folder>] [-Baseline <folder>]
#   -OutDir     where each scenario's notes, logs and screenshots go (one sub-folder per scenario);
#               default: tools/agent-loop/runs/smoke-last
#   -Baseline   a folder written by an earlier run: each scenario's notes.txt is compared with it,
#               ignoring timings and FPS. Used by refactors, which must not change any result.
#   -Scenarios  run only these (default: every line of smoke-scenarios.txt)
#   -Parallel   scenarios played at the same time (default 4)
#   -Full       also play the extended set (the "+" lines of smoke-scenarios.txt)
#   -NoBuild    skip the build (the caller has just built)
#   -KeepShots  keep the screenshots (by default they are deleted to save disk; notes and logs stay)
# Exit code: 0 = everything passed; 1 = build, unit test or scenario failure; 3 = notes differ from the baseline.
param(
    [string]$OutDir = '',
    [string]$Baseline = '',
    [string[]]$Scenarios = @(),
    [int]$Parallel = 4,
    [switch]$NoBuild,
    [switch]$Full,
    [switch]$KeepShots
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
if (-not $OutDir) { $OutDir = Join-Path $PSScriptRoot 'runs\smoke-last' }
if (Test-Path $OutDir) { Remove-Item -Recurse -Force $OutDir }
New-Item -ItemType Directory -Force $OutDir | Out-Null
$OutDir = (Resolve-Path $OutDir).Path

if (-not $NoBuild) {
    & powershell -NoProfile -File (Join-Path $PSScriptRoot 'build.ps1')
    if ($LASTEXITCODE -ne 0) { Write-Host 'SMOKE FAILED: the build failed'; exit 1 }
}

# Unit tests of the pure-logic classes (a plain main class; see tests/).
$unitTests = Join-Path $PSScriptRoot 'unit-tests.ps1'
if (Test-Path $unitTests) {
    & powershell -NoProfile -File $unitTests -NoBuild
    if ($LASTEXITCODE -ne 0) { Write-Host 'SMOKE FAILED: unit tests failed'; exit 1 }
}

if ($Scenarios.Count -eq 0) {
    $Scenarios = @(Get-Content (Join-Path $PSScriptRoot 'smoke-scenarios.txt') |
        ForEach-Object { ($_ -replace '#.*$', '').Trim() } | Where-Object { $_ } |
        Where-Object { $Full -or -not $_.StartsWith('+') } | ForEach-Object { $_.TrimStart('+') })
} elseif ($Scenarios.Count -eq 1) {
    $Scenarios = @($Scenarios[0] -split '[, ]+' | Where-Object { $_ })
}

# Play the scenarios, a few at a time. Each one is its own java process with its own folder.
$capture = Join-Path $PSScriptRoot 'capture.ps1'
$pending = New-Object System.Collections.Queue
$Scenarios | ForEach-Object { $pending.Enqueue($_) }
$running = @()
$failed = @()
$started = Get-Date
while ($pending.Count -gt 0 -or $running.Count -gt 0) {
    while ($pending.Count -gt 0 -and $running.Count -lt $Parallel) {
        $name = $pending.Dequeue()
        $dir = Join-Path $OutDir $name
        New-Item -ItemType Directory -Force $dir | Out-Null
        $process = Start-Process -FilePath 'powershell' -PassThru -WindowStyle Hidden `
            -ArgumentList @('-NoProfile', '-File', "`"$capture`"", '-Scenario', $name, '-OutDir', "`"$dir`"", '-TimeoutSec', '240', '-Seed', '1', '-MaxFrames', '12000', '-NoCopies') `
            -RedirectStandardOutput (Join-Path $dir 'capture.out.txt')
        $null = $process.Handle
        $running += [pscustomobject]@{ Name = $name; Process = $process; Dir = $dir }
    }
    Start-Sleep -Milliseconds 300
    $still = @()
    foreach ($job in $running) {
        if (-not $job.Process.HasExited) { $still += $job; continue }
        # A scenario cut by the capture's frame limit never finished (the machine was too busy, or it hangs).
        $cut = Select-String -Path (Join-Path $job.Dir "$($job.Name).log") -Pattern 'stopped by the frame limit' -Quiet -ErrorAction SilentlyContinue
        if ($cut) {
            $failed += $job.Name
            Write-Host "FAIL  $($job.Name)  (stopped by the capture's frame limit before its script ended)"
        } elseif ($job.Process.ExitCode -ne 0) {
            $failed += $job.Name
            Write-Host "FAIL  $($job.Name)  (exit $($job.Process.ExitCode))"
            Get-Content (Join-Path $job.Dir 'capture.out.txt') -Tail 12 -ErrorAction SilentlyContinue | ForEach-Object { Write-Host "      $_" }
        } else {
            Write-Host "ok    $($job.Name)"
        }
        if (-not $KeepShots) { Get-ChildItem $job.Dir -Filter *.png -ErrorAction SilentlyContinue | Remove-Item -Force }
    }
    $running = $still
}
$seconds = [int]((Get-Date) - $started).TotalSeconds
Write-Host "$($Scenarios.Count) scenario(s) in $seconds s, $($failed.Count) failed"

# Compare each scenario's notes with the baseline's, ignoring what changes from run to run.
function Get-StableNotes([string]$path) {
    if (-not (Test-Path $path)) { return @() }
    $patterns = @(Get-Content (Join-Path $PSScriptRoot 'smoke-ignore.txt') | Where-Object { $_ -and -not $_.StartsWith('#') })
    $ignore = @($patterns | Where-Object { -not $_.StartsWith('line:') })
    $drop = @($patterns | Where-Object { $_.StartsWith('line:') } | ForEach-Object { $_.Substring(5) })
    return @(Get-Content $path | ForEach-Object {
        $line = $_
        foreach ($pattern in $ignore) { $line = $line -replace $pattern, '<t>' }
        foreach ($pattern in $drop) { if ($line -match $pattern) { $line = '<timing line>' } }
        $line
    })
}
$different = @()
if ($Baseline) {
    foreach ($name in $Scenarios) {
        if ($failed -contains $name) { continue }
        $old = Get-StableNotes (Join-Path (Join-Path $Baseline $name) 'notes.txt')
        $new = Get-StableNotes (Join-Path (Join-Path $OutDir $name) 'notes.txt')
        $delta = @(Compare-Object -ReferenceObject @($old) -DifferenceObject @($new) -SyncWindow 0 -CaseSensitive)
        if ($old.Count -ne $new.Count -or $delta.Count -gt 0) {
            $different += $name
            Write-Host "DIFF  $name  (baseline $($old.Count) lines, now $($new.Count))"
            $shown = 0
            for ($i = 0; $i -lt [Math]::Max($old.Count, $new.Count) -and $shown -lt 2; $i++) {
                $a = if ($i -lt $old.Count) { $old[$i] } else { '<missing>' }
                $b = if ($i -lt $new.Count) { $new[$i] } else { '<missing>' }
                if ($a -cne $b) {
                    $shown++
                    # Only from where the two lines part, so a long line shows what changed.
                    $at = 0
                    while ($at -lt $a.Length -and $at -lt $b.Length -and $a[$at] -ceq $b[$at]) { $at++ }
                    $at = [Math]::Max(0, $at - 60)
                    Write-Host ("      line {0} was: ...{1}" -f ($i + 1), $a.Substring($at, [Math]::Min(160, $a.Length - $at)))
                    Write-Host ("      line {0} now: ...{1}" -f ($i + 1), $b.Substring($at, [Math]::Min(160, $b.Length - $at)))
                }
            }
        }
    }
    Write-Host "$($different.Count) scenario(s) differ from the baseline"
}

if ($failed.Count -gt 0) { Write-Host "SMOKE FAILED: $($failed -join ', ')"; exit 1 }
if ($different.Count -gt 0) { Write-Host "SMOKE DIFFERENT: $($different -join ', ')"; exit 3 }
Write-Host 'SMOKE OK'
exit 0
