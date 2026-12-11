# Keeps the agent loop running unattended, for days.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/run-forever.ps1
# It runs run-loop.ps1 with -Push -SkipBrokenReviewers (plus -LoopArgs on the first round only, e.g.
# -LoopArgs '-Retry','020-x' from -Command, and -EveryRoundArgs on every round), and acts on how it ended:
#   exit 3, out of usage    waits until 2 minutes after the reset time Claude printed (or -WaitMinutes when
#                           there is none) and starts it again: the loop carries on from runs/resume.json;
#   exit 3, another stop    (an agent that kept failing: no connection, no summary, no verdict) waits and
#                           starts it again; after the same stop -MaxSameStops times in a row the feature
#                           is parked as blocked (run-loop -GiveUpResume) and the loop goes on with other work;
#   exit 5, idle            nothing the loop can start without the user (NEEDS-USER.md says what): pulls
#                           the base branch and looks again every -IdleMinutes, at no cost in tokens;
#   a crash (other codes)   puts the repository back in a state the loop can start from (a stale git lock
#                           removed, unfinished work committed on its branch, the loop's own records
#                           committed) and starts it again after 2, 10 and 30 minutes; after -MaxCrashes
#                           crashes in a row with nothing accepted in between it stops for good;
#   exit 0 or 4             the loop finished what it was asked (-MaxFeatures) or was paused: it stops.
# When it stops for good, runs/FOREVER-STOPPED.txt says why, with the end of the log.
param(
    [int]$WaitMinutes = 20,
    [string[]]$LoopArgs = @(),
    [string[]]$EveryRoundArgs = @(),
    [int]$MaxCrashes = 3,
    [int]$MaxSameStops = 3,
    [int]$IdleMinutes = 60,
    [int]$MaxRounds = 0   # tests: stop after this many rounds (0 = no limit)
)
$loopDir = $PSScriptRoot
$repo = (Resolve-Path (Join-Path $loopDir '..\..')).Path
$runsDir = Join-Path $loopDir 'runs'
$stopFile = Join-Path $runsDir 'FOREVER-STOPPED.txt'
$resumeFile = Join-Path $runsDir 'resume.json'
New-Item -ItemType Directory -Force $runsDir | Out-Null
Remove-Item $stopFile -ErrorAction SilentlyContinue
Set-Location $repo
$baseBranch = 'main'
# From `powershell -File` a list arrives as one string ("-Retry,020-x"): split it here, so both ways work.
$LoopArgs = @($LoopArgs | ForEach-Object { "$_" -split ',' } | Where-Object { $_ })
$EveryRoundArgs = @($EveryRoundArgs | ForEach-Object { "$_" -split ',' } | Where-Object { $_ })
$allArgs = @($LoopArgs) + @($EveryRoundArgs)
for ($i = 0; $i -lt $allArgs.Count - 1; $i++) { if ($allArgs[$i] -eq '-BaseBranch') { $baseBranch = $allArgs[$i + 1] } }
# Tests shorten every wait (AGENT_LOOP_WAIT_SCALE=0); nothing else sets it.
$waitScale = $(if ($env:AGENT_LOOP_WAIT_SCALE -ne $null -and $env:AGENT_LOOP_WAIT_SCALE -ne '') { [double]$env:AGENT_LOOP_WAIT_SCALE } else { 1.0 })
function Wait-Minutes($minutes) { Start-Sleep -Seconds ([Math]::Max(1, [int]($minutes * 60 * $waitScale))) }
function Invoke-Quiet { $previous = $ErrorActionPreference; $ErrorActionPreference = 'Continue'; try { @(& git @args 2>&1 | ForEach-Object { "$_" }) } finally { $ErrorActionPreference = $previous } }

# Claude says when its limit resets ("resets 4:50pm (America/Toronto)"): waiting until just after
# then, instead of polling every -WaitMinutes, starts again as soon as it can and wastes no launch.
# $null when STOPPED.txt has no reset time (another tool stopped, or a different wording).
function Get-ResetTime {
    $stopped = Join-Path $runsDir 'STOPPED.txt'
    if (-not (Test-Path $stopped)) { return $null }
    $text = Get-Content $stopped -Raw
    if ($text -notmatch '(?i)resets\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm)') { return $null }
    $hour = [int]$Matches[1] % 12
    if ($Matches[3] -ieq 'pm') { $hour += 12 }
    $minute = $(if ($Matches[2]) { [int]$Matches[2] } else { 0 })
    $at = (Get-Date).Date.AddHours($hour).AddMinutes($minute + 2)
    if ($at -lt (Get-Date)) { $at = $at.AddDays(1) }
    if (($at - (Get-Date)).TotalHours -gt 8) { return $null }   # not a 5-hour reset: keep polling
    return $at
}

# What changes when the loop gets something done: the base branch's tip (an accepted feature, a record).
function Get-Progress { return ((Invoke-Quiet rev-parse $baseBranch) -join '') }

# What the last stop was about: the tool, the reason, the feature and the attempt (not the time).
function Get-StopKey {
    $stopped = Join-Path $runsDir 'STOPPED.txt'
    $line = $(if (Test-Path $stopped) { "$(Get-Content $stopped -TotalCount 1)" -replace '^\S+\s+', '' } else { '' })
    $resume = $(if (Test-Path $resumeFile) { try { Get-Content $resumeFile -Raw | ConvertFrom-Json } catch { $null } } else { $null })
    return "$line | $($resume.specId) | $($resume.attempt)"
}

# After a crash: put the repository back in a state run-loop.ps1 can start from. Returns '' when it is,
# or the reason it could not be done (then only the user can).
function Repair-AfterCrash {
    $lock = Join-Path $repo '.git\index.lock'
    if ((Test-Path $lock) -and -not @(Get-Process git -ErrorAction SilentlyContinue).Count) {
        Remove-Item $lock -Force -ErrorAction SilentlyContinue   # left by a git process that was killed
    }
    if (Test-Path $resumeFile) { return '' }   # the loop carries on from its own note
    $branch = (Invoke-Quiet rev-parse --abbrev-ref HEAD) -join ''
    if ($branch -like 'agent/*') {
        # The crash left a feature half done with no note to resume from: its work is kept on a
        # renamed branch, and the loop starts that feature again from the base branch.
        Invoke-Quiet add -A | Out-Null
        if (Invoke-Quiet status --porcelain) { Invoke-Quiet commit -q -m "WIP (loop crashed): $branch" | Out-Null }
        Invoke-Quiet branch -M $branch "$branch-crashed-$(Get-Date -Format 'MMdd-HHmmss')" | Out-Null
        Invoke-Quiet switch -q $baseBranch | Out-Null
        $branch = (Invoke-Quiet rev-parse --abbrev-ref HEAD) -join ''
    }
    if ($branch -ne $baseBranch) { return "the repository is on '$branch', not on $baseBranch" }
    $dirty = @(Invoke-Quiet status --porcelain --untracked-files=no | ForEach-Object { $_.Substring(3).Trim('"') })
    if (-not $dirty.Count) { return '' }
    $records = '^(TODO\.md|tools/agent-loop/(state\.json|BACKLOG\.md|spec-issues\.md|NEEDS-USER\.md|planner-skips\.json))$'
    $foreign = @($dirty | Where-Object { $_ -notmatch $records })
    if ($foreign.Count) { return "$baseBranch has uncommitted changes the loop did not make: $($foreign -join ', ')" }
    # Only the loop's own records, written just before the crash: commit them.
    foreach ($file in $dirty) { Invoke-Quiet add -f -- $file | Out-Null }
    Invoke-Quiet commit -q -m 'Loop records after a crash' | Out-Null
    return ''
}

function Stop-Forever($why, $log, $code) {
    $tail = (Get-Content $log -Tail 40 -ErrorAction SilentlyContinue) -join "`r`n"
    [IO.File]::WriteAllText($stopFile, "$(Get-Date -Format 's') run-forever stopped: $why.`r`nLog: $log`r`n`r`n$tail`r`n")
    Write-Host "== run-forever stopped: $why" -ForegroundColor Red
    exit $code
}

$round = 0; $crashes = 0; $sameStops = 0; $lastStop = ''; $giveUp = $false
while ($true) {
    $round++
    $log = Join-Path $runsDir ("forever-" + (Get-Date -Format 'yyyyMMdd-HHmmss') + ".log")
    if ($MaxRounds -gt 0 -and $round -gt $MaxRounds) { Stop-Forever "the round limit ($MaxRounds) was reached" $log 0 }
    Write-Host "== run-forever: round $round at $(Get-Date -Format 'HH:mm'), log $log" -ForegroundColor Cyan
    $before = Get-Progress
    $loopCall = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path $loopDir 'run-loop.ps1'),
        '-Push', '-SkipBrokenReviewers') + $(if ($round -eq 1) { $LoopArgs } else { @() }) + $EveryRoundArgs +
        $(if ($giveUp) { @('-GiveUpResume') } else { @() })
    $giveUp = $false
    & powershell @loopCall 2>&1 | ForEach-Object { "$_" } | Tee-Object -FilePath $log
    $code = $LASTEXITCODE
    if ((Get-Progress) -ne $before) { $crashes = 0; $sameStops = 0; $lastStop = '' }

    if ($code -eq 0) { Stop-Forever 'the loop ended normally (it did what it was asked)' $log 0 }
    if ($code -eq 4) { Stop-Forever 'paused (pause-loop): resume-loop or start-loop carries on' $log 4 }
    if ($code -eq 3) {
        $stopText = "$(Get-Content (Join-Path $runsDir 'STOPPED.txt') -TotalCount 1 -ErrorAction SilentlyContinue)"
        if ($stopText -match 'is out of usage') {
            $until = Get-ResetTime
            if (-not $until) { $until = (Get-Date).AddMinutes($WaitMinutes) }
            Write-Host "== run-forever: out of usage (see runs/STOPPED.txt); trying again at $($until.ToString('HH:mm'))" -ForegroundColor Yellow
            Wait-Minutes ([Math]::Max(1, ($until - (Get-Date)).TotalMinutes))
            continue
        }
        # An agent kept failing (no connection, no summary, no verdict). The same stop again and again
        # means waiting does not help: the feature is parked and the loop goes on with other work.
        $key = Get-StopKey
        $sameStops = $(if ($key -eq $lastStop) { $sameStops + 1 } else { 1 })
        $lastStop = $key
        if ($sameStops -ge $MaxSameStops -and (Test-Path $resumeFile)) {
            Write-Host "== run-forever: the same stop $sameStops times in a row ($stopText): the feature is parked and the loop goes on" -ForegroundColor Yellow
            $giveUp = $true; $sameStops = 0; $lastStop = ''
            continue
        }
        if ($sameStops -gt 2 * $MaxSameStops) { Stop-Forever "the loop stopped $sameStops times in a row for the same reason ($stopText)" $log 3 }
        $minutes = [Math]::Min(60, $WaitMinutes * $sameStops)
        Write-Host "== run-forever: the loop stopped ($stopText); trying again in $minutes min" -ForegroundColor Yellow
        Wait-Minutes $minutes
        continue
    }
    if ($code -eq 5) {
        # Idle: nothing to start without the user. A pull brings what the user pushed (a TODO edit, a spec).
        Write-Host "== run-forever: idle (see NEEDS-USER.md); looking again in $IdleMinutes min" -ForegroundColor Yellow
        Wait-Minutes $IdleMinutes
        if ((Invoke-Quiet remote) -contains 'origin') { Invoke-Quiet pull -q --ff-only origin $baseBranch | Out-Null }
        continue
    }
    # A crash.
    $crashes++
    $problem = Repair-AfterCrash
    if ($problem) { Stop-Forever "the loop crashed (exit code $code) and the repository could not be put back: $problem" $log $code }
    if ($crashes -gt $MaxCrashes) { Stop-Forever "the loop crashed $crashes times in a row with nothing accepted in between (exit code $code)" $log $code }
    $minutes = @(2, 10, 30)[[Math]::Min($crashes, 3) - 1]
    Write-Host "== run-forever: the loop crashed (exit code $code, crash $crashes of $MaxCrashes allowed); starting it again in $minutes min" -ForegroundColor Yellow
    Wait-Minutes $minutes
}
