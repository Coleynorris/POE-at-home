# Agent loop: builds the game one feature at a time.
#
#   for each spec in specs/ that isn't done or blocked (state.json, tracked):
#     lint the spec (loop-gate.ps1): a spec with a problem is blocked before any agent reads it
#     branch agent/<id> from the base branch (main; never master)
#     repeat up to -MaxAttempts reviewed attempts:
#       Claude (the implementer) implements the spec            -> prompts/implementer.md
#         a run that ended without its summary (a dropped connection, a crash, a time limit) is resumed,
#         and one that changed nothing is run again: neither is built, reviewed or counted as an attempt
#       the script builds and plays the spec's own capture scenarios -> screenshots + notes
#         (a build or capture failure goes back to the implementer without using up a reviewed attempt, twice at most)
#       at the same time: the smoke set (smoke.ps1: any old scenario that crashes fails the attempt), and
#       three Claude reviewer sessions, each a specialist, each on its own (rules: prompts/reviewer-charter.md):
#         claude-code  engineering: correctness, defects, structure, performance -> prompts/reviewer-claude-code.md
#         claude-data  PoE 1 content and numbers vs the game tables              -> prompts/reviewer-claude-data.md
#         claude-look  the screenshots vs real gameplay pictures                 -> prompts/reviewer-claude-look.md
#       the script checks each verdict itself (loop-gate.ps1, Test-Pass): verdict pass, no bugs,
#       every criterion met or waived with proof, fidelity >= 7
#       all reviewers pass and the smoke set passed -> commit, fast-forward the base branch, tick TODO.md,
#                             record state.json, findings that didn't fail it go to BACKLOG.md, waivers and
#                             spec issues to spec-issues.md
#       otherwise          -> the failed points go back to Claude for the next attempt; a criterion two
#                             reviewers call impossible as written is first repaired in the spec (prompts/spec-repair.md)
#     still failing -> WIP commit kept on the branch, spec marked blocked; it is retried once by itself,
#                      two features later, after its spec was looked at again
#   no spec left -> a script check finds the next open TODO items of the priority list; Claude writes the
#                   next spec from them (prompts/planner.md), a second session checks that spec against
#                   itself (prompts/spec-check.md) and the planner fixes what it finds. Items the planner
#                   can't start are skipped (planner-skips.json) and the next ones are offered. With nothing
#                   left: a blocked feature's retry, then a spec from BACKLOG.md, then exit code 5 (idle).
#   NEEDS-USER.md (tracked) lists what only the user can do; the loop rewrites it as it goes.
#
# Every `claude` call runs with a time limit and is stopped when its session writes nothing for
# -IdleMin minutes; a stopped call is handled like a dropped connection (run again after a wait).
# Exit codes: 0 done (-MaxFeatures reached, or -NoPlanner and no spec left), 3 stopped and resumable
# (out of usage, or an agent that kept failing: runs/STOPPED.txt), 4 paused, 5 idle (nothing the loop
# can do without the user), anything else a crash. run-forever.ps1 acts on them.
#
# Usage (from the repo root):
#   powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/run-loop.ps1
#   ... -MaxFeatures 1                  stop after one feature
#   ... -Panel claude-code,claude-data,claude-look   the reviewers (the default); all must pass
#   ... -ReviewerModel sonnet           the reviewers' model
#   ... -SkipBrokenReviewers            unattended runs: a reviewer that wrote no verdict runs once more before the loop stops
#   ... -NoPlanner                      stop when the specs run out instead of writing new ones
#   ... -PlannerModel opus              write specs with Opus instead of Sonnet
#   ... -FreshAttempts                  each attempt in a new Claude session (default: an attempt
#                                       continues the last one's session, which saves Claude usage)
#   ... -NoSmoke                        skip the smoke set (only to debug the loop itself)
#   ... -Push                           push the base branch after each accepted feature
#   ... -BaseBranch main                the branch the loop works on (master is refused)
#   ... -Retry 002-minimap,003-x        retry blocked features first: Claude starts from the code of
#                                       their last attempt and the reviews it got, with fresh attempts
#                                       (every reviewer judges the retry; one that passed before gets only the changes since)
#   ... -ContextWindow 400000           Claude's context cap in tokens (auto-compacts past it; 0 = model default)
#   ... -ImplementerTimeoutMin 150 -ReviewTimeoutMin 25 -PlannerTimeoutMin 30 -IdleMin 20
#                                       time limits of one claude call, and how long its session may write nothing
#   ... -FreshSessionOverMB 25          a new attempt starts a new session when the last one's transcript is bigger
#   ... -SerialReviews                  reviewers one after the other, after the smoke set (the old order)
#   ... -NoSpecCheck / -NoBacklog / -NoAutoRetry   switch off the spec check, the specs written from
#                                       BACKLOG.md when the priority list is empty, the retry of blocked features
param(
    [int]$MaxFeatures = 0,
    [int]$MaxAttempts = 3,
    [double]$ImplementerTimeoutMin = 150,   # the longest clean implementer run since 12-08 took 65 min
    [double]$ReviewTimeoutMin = 25,         # a review takes 1 to 11 min; the hung ones took 19 to 28
    [double]$PlannerTimeoutMin = 30,        # a planner run takes 1 to 12 min
    [double]$IdleMin = 20,                  # a healthy session is silent for up to 10 min (one long tool call)
    [int]$FreshSessionOverMB = 25,
    [switch]$SerialReviews,
    [switch]$NoSpecCheck,
    [switch]$NoBacklog,
    [switch]$NoAutoRetry,
    [switch]$NoStreakWait,
    [switch]$GiveUpResume,   # run-forever: park the feature of runs/resume.json as blocked and go on (it kept stopping the loop)
    [string]$ImplementerModel = 'opus',
    [string]$PlannerModel = 'sonnet',   # writing a spec is lighter work: Sonnet saves Claude usage
    [switch]$FreshAttempts,   # each attempt in a new Claude session instead of continuing the last one
    [switch]$SkipBrokenReviewers,   # a reviewer that wrote no verdict (an error) runs once more
    [string]$ReviewerModel = 'sonnet',   # the Claude reviewers' model: cheaper than the implementer's
    [string[]]$Panel = @('claude-code', 'claude-data', 'claude-look'),   # the reviewers; all must pass
    [switch]$NoPlanner,
    [switch]$NoSmoke,
    [switch]$Push,
    [string]$BaseBranch = 'main',
    [string[]]$Retry = @(),
    [int]$ContextWindow = 400000,
    [switch]$Unattended   # Claude runs with --dangerously-skip-permissions instead of an allowlist
)
$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$loop = $PSScriptRoot
Set-Location $repo
if ($ContextWindow -gt 0) { $env:CLAUDE_CODE_AUTO_COMPACT_WINDOW = "$ContextWindow" }

$specsDir = Join-Path $loop 'specs'
$refsDir = Join-Path $loop 'references'
$promptsDir = Join-Path $loop 'prompts'
$runsDir = Join-Path $loop 'runs'
$statePath = Join-Path $loop 'state.json'
$resumePath = Join-Path $runsDir 'resume.json'    # where to carry on after a reviewer ran out of usage
$stoppedPath = Join-Path $runsDir 'STOPPED.txt'   # why the last run stopped, if it ran out of usage
$pausePath = Join-Path $runsDir 'PAUSE'            # pause-loop.ps1 drops it: the loop stops at its next safe point
$todoPath = Join-Path $repo 'TODO.md'
$backlogPath = Join-Path $loop 'BACKLOG.md'           # findings that didn't fail a feature (tracked; the planner reads it)
$specIssuesPath = Join-Path $loop 'spec-issues.md'    # waived criteria and spec problems (tracked; for the user)
$needsUserPath = Join-Path $loop 'NEEDS-USER.md'      # what only the user can do (tracked; rewritten by the loop)
$skipsPath = Join-Path $loop 'planner-skips.json'     # TODO items the planner could not start (tracked)
. (Join-Path $loop 'loop-gate.ps1')                   # the pass rule, the spec lint, the planner's input
. (Join-Path $loop 'loop-agents.ps1')                 # running claude: time limits, how a call ended, small pictures
# build.ps1, smoke.ps1 and capture.ps1 are taken from here. Tests put stand-ins there (test-loop.ps1).
$toolsDir = $(if ($env:AGENT_LOOP_TOOLS) { $env:AGENT_LOOP_TOOLS } else { $loop })
[Console]::OutputEncoding = [Text.Encoding]::UTF8   # git output (TODO.md) is UTF-8
$utf8 = New-Object Text.UTF8Encoding $false

# ---------------------------------------------------------------- helpers

function Write-Step($text) { Write-Host ""; Write-Host "== $text" -ForegroundColor Cyan }
function Write-Text($path, $text) { [IO.File]::WriteAllText($path, $text, $utf8) }
function Read-Text($path) { [IO.File]::ReadAllText($path, $utf8) }

# Windows PowerShell 5.1 turns a native command's stderr into errors when it is redirected,
# and with $ErrorActionPreference = 'Stop' a harmless git warning ("LF will be replaced by
# CRLF") would end the loop. Git runs with 'Continue'; only its exit code counts.
function Invoke-GitRaw {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try { $output = @(& git @args 2>&1 | ForEach-Object { "$_" }) }
    finally { $ErrorActionPreference = $previous }
    return $output
}

# Runs an agent CLI, showing its output and saving it to a log. Its stderr must not stop
# the loop (same Windows PowerShell 5.1 issue as git above).
function Invoke-Native($exe, $cliArgs, $logFile, [switch]$Append) {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try { & $exe @cliArgs 2>&1 | ForEach-Object { "$_" } | Tee-Object -FilePath $logFile -Append:$Append | Out-Host }
    finally { $ErrorActionPreference = $previous }
}

# The lines that differ between two texts, as - and + lines (no context).
function Get-TextDiff($old, $new) {
    $a = @($old -split "`r?`n"); $b = @($new -split "`r?`n")
    $lines = @(Compare-Object $a $b -SyncWindow 1000 -CaseSensitive | ForEach-Object {
        $(if ($_.SideIndicator -eq '<=') { '- ' } else { '+ ' }) + $_.InputObject })
    return ($lines -join "`n")
}

# The tool's own words about the limit, and when it says the limit resets.
function Get-QuotaMessage($logFile) {
    if (-not (Test-Path $logFile)) { return @('(no log)') }
    $patterns = $quotaPatterns + @('reset', 'try again', 'retry after', 'available (again|at|in)', 'upgrade')
    $lines = @(Select-String -Path $logFile -Pattern $patterns | ForEach-Object { $_.Line.Trim() } |
        Where-Object { $_ } | Select-Object -Unique | Select-Object -Last 8)
    if ($lines.Count -eq 0) { $lines = @(Get-Content $logFile -Tail 5) }
    return $lines
}

# A Windows notification (and a beep), so a stop is noticed away from the terminal.
function Send-Notice($title, $text) {
    try {
        Add-Type -AssemblyName System.Windows.Forms, System.Drawing
        $icon = New-Object System.Windows.Forms.NotifyIcon
        $icon.Icon = [System.Drawing.SystemIcons]::Warning
        $icon.Visible = $true
        $icon.ShowBalloonTip(60000, $title, $text.Substring(0, [Math]::Min(250, $text.Length)), 'Warning')
        Start-Sleep -Seconds 8   # the notification goes away with the process that showed it
        $icon.Dispose()
    } catch { }
    try { [Console]::Beep(880, 400) } catch { }
}

# Same text as git diff, so the hash says whether the code changed since the loop stopped.
function Get-CodeHash($base) {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    # The loop's own files don't count: fixing a reviewer's script mustn't block carrying on.
    try { $text = (& git diff $base -- . ':(exclude)tools/agent-loop' 2>$null) -join "`n" } finally { $ErrorActionPreference = $previous }
    $sha = [Security.Cryptography.SHA256]::Create()
    return [BitConverter]::ToString($sha.ComputeHash($utf8.GetBytes($text))).Replace('-', '')
}

# Stops the loop because a tool ran out of usage. When a reviewer stopped, $resume says
# where: the next run picks up at the missing reviews instead of having Claude redo the code.
function Stop-OutOfQuota($tool, $logFile, $resume = $null, $reason = 'is out of usage') {
    $message = $(if ($reason -eq 'is out of usage') { Get-QuotaMessage $logFile } else { @(Get-Content $logFile -Tail 8 -ErrorAction SilentlyContinue) })
    $branch = (Invoke-Git rev-parse --abbrev-ref HEAD).Trim()
    Write-Step "STOPPED at $(Get-Date -Format 'HH:mm'): $tool $reason. Nothing was committed."
    Write-Host "What $tool said (full log: $logFile):" -ForegroundColor Yellow
    foreach ($line in $message) { Write-Host "  $line" -ForegroundColor Yellow }
    if ($resume) {
        Write-Text $resumePath ($resume | ConvertTo-Json -Depth 5)
        if ($resume.kind -eq 'implementer') {
            $next = "Claude's unfinished code is kept, uncommitted, on $branch. Run the loop again with the same command (run-forever does, after a wait): Claude's session is resumed where it stopped (attempt $($resume.attempt))."
        } else {
            $next = "Claude's code is kept, uncommitted, on $branch. Run the loop again with the same command (run-forever does, after a wait): it only runs the reviews that are missing (attempt $($resume.attempt)), Claude doesn't write the code again."
        }
    } else {
        $next = "Nothing to keep. Run the loop again with the same command (run-forever does, after a wait)."
    }
    Write-Host $next -ForegroundColor Yellow
    Write-Text $stoppedPath ("$(Get-Date -Format 's') $tool $reason.`r`n`r`nWhat it said:`r`n" +
        (($message | ForEach-Object { "  $_" }) -join "`r`n") + "`r`n`r`nLog: $logFile`r`n`r`n$next`r`n")
    Send-Notice "Agent loop stopped: $tool $reason" (($message | Select-Object -Last 2) -join ' ')
    exit 3
}

# A pause asked for with pause-loop.ps1: stop at this safe point, with resume.json when a feature is
# under way (resume-loop.ps1 carries on from there, nothing is redone). Exit code 4: run-forever stops too.
function Test-Pause($resume = $null) {
    if (-not (Test-Path $pausePath)) { return }
    Remove-Item $pausePath -ErrorAction SilentlyContinue
    if ($resume) { Write-Text $resumePath ($resume | ConvertTo-Json -Depth 5) }
    $what = $(if ($resume) { "paused in $($resume.specId), attempt $($resume.attempt), before its next review: resume-loop carries on" } else { 'paused between features: start-loop carries on' })
    Write-Step "PAUSED at $(Get-Date -Format 'HH:mm'): $what"
    Write-Text $stoppedPath "$(Get-Date -Format 's') paused (pause-loop): $what.`r`n"
    exit 4
}

function Invoke-Git {
    $output = Invoke-GitRaw @args
    if ($LASTEXITCODE -ne 0) { throw "git $($args -join ' ') failed:`n$($output -join "`n")" }
    return $output
}

function Get-State {
    if (Test-Path $statePath) { return (Read-Text $statePath | ConvertFrom-Json) }
    return New-Object PSObject
}

function Set-SpecState($id, $status, $note, $extra = @{}) {
    $state = Get-State
    $entry = [pscustomobject]@{ status = $status; note = $note; date = (Get-Date -Format 's') }
    foreach ($key in $extra.Keys) { if ($extra[$key]) { $entry | Add-Member -NotePropertyName $key -NotePropertyValue $extra[$key] } }
    $state | Add-Member -NotePropertyName $id -NotePropertyValue $entry -Force
    Write-Text $statePath ($state | ConvertTo-Json -Depth 5)
}

# Front matter between the first two '---' lines: "key: value", '#' starts a comment.
function Read-Spec($path) {
    $text = Read-Text $path
    $spec = @{ path = $path; text = $text }
    if ($text -match '(?s)^\s*---\s*\r?\n(.*?)\r?\n---') {
        foreach ($line in ($Matches[1] -split '\r?\n')) {
            if ($line -match '^\s*([A-Za-z_]+)\s*:\s*(.*?)\s*$') {
                $spec[$Matches[1]] = ($Matches[2] -replace '\s+#.*$', '').Trim()
            }
        }
    }
    foreach ($key in 'id', 'title', 'reference', 'scenarios') {
        if (-not $spec[$key]) { throw "Spec $path has no '$key' in its front matter" }
    }
    $spec.scenarioList = @($spec.scenarios -split '[,\s]+' | Where-Object { $_ })
    # A spec may name its reference with a folder ("references/125-x.md"): the loop joins it to references/
    # itself, and with the folder kept nobody found the file.
    $spec.reference = Split-Path "$($spec.reference)" -Leaf
    # The pass bar is the script's (loop-gate.ps1), not the spec's: a spec can ask for more, never less.
    $asked = 0.0
    [void][double]::TryParse("$($spec.min_fidelity)", [ref]$asked)
    $spec.min_fidelity = "$([Math]::Max([double]$MinFidelity, $asked))"
    return $spec
}

function Get-NextSpec {
    $state = Get-State
    $known = $null
    foreach ($file in (Get-ChildItem $specsDir -Filter *.md | Sort-Object Name)) {
        $spec = Read-Spec $file.FullName
        $entry = $state.($spec.id)
        if ($spec.status -eq 'skip') { continue }
        if ($entry -and ($entry.status -eq 'done' -or $entry.status -eq 'blocked')) { continue }
        # Lint before any agent reads it: a spec with a problem costs three rejected attempts otherwise.
        if ($null -eq $known) { $known = @(Get-KnownScenarios $repo) }
        $problems = @(Get-SpecLint $spec $known ([IO.File]::ReadAllLines($todoPath, $utf8)) $refsDir)
        if ($problems.Count -gt 0) {
            Write-Step "Spec $($spec.id) has problems and is blocked (see spec-issues.md):"
            $problems | ForEach-Object { Write-Host "  $_" -ForegroundColor Yellow }
            Add-LoopNotes $specIssuesPath 'Spec issues (for the user: the loop cannot fix a spec)' $spec @($problems | ForEach-Object { "- SPEC LINT: $_" }) | Out-Null
            Set-SpecState $spec.id 'blocked' "spec lint: $($problems -join '; ')"
            Save-LoopRecord "Loop state: $($spec.id) blocked by its spec"
            continue
        }
        return $spec
    }
    return $null
}

# Commits the loop's own records (TODO.md, state.json, BACKLOG.md, spec-issues.md) when they changed.
# They are tracked, so a fresh clone or a second PC knows what is done.
function Save-LoopRecord($message) {
    Update-NeedsUser $script:needsUserNotes
    foreach ($file in $todoPath, $statePath, $backlogPath, $specIssuesPath, $needsUserPath, $skipsPath) {
        if (Test-Path $file) { Invoke-GitRaw add -f -- $file | Out-Null }
    }
    if (@(Invoke-GitRaw diff --cached --name-only | Where-Object { $_ }).Count -eq 0) { return }
    Assert-CleanMessage $message
    Invoke-Git commit -q -m $message | Out-Null
}

# Plays the smoke set (old scenarios) on the build just made. No tokens: only time.
function Invoke-Smoke($outDir, $logFile) {
    Invoke-Native 'powershell' @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path $toolsDir 'smoke.ps1'),
        '-NoBuild', '-OutDir', $outDir) $logFile
    return ($LASTEXITCODE -eq 0)
}

# The same, in the background while the reviewers work: returns the process; its output goes to $logFile.
function Start-Smoke($outDir, $logFile) {
    Remove-Item $logFile -ErrorAction SilentlyContinue
    $process = Start-Process -FilePath 'powershell' -PassThru -WindowStyle Hidden -RedirectStandardOutput $logFile `
        -ArgumentList @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', "`"$(Join-Path $toolsDir 'smoke.ps1')`"", '-NoBuild', '-OutDir', "`"$outDir`"")
    $null = $process.Handle   # keeps the handle so ExitCode is readable after the wait
    return $process
}

# What only the user can do, in one tracked file (NEEDS-USER.md). $notes: why the loop is waiting, if it is.
$script:needsUserNotes = @()
function Update-NeedsUser($notes = @()) {
    $script:needsUserNotes = @($notes)   # kept for the record commit that follows (Save-LoopRecord)
    $todoLines = [IO.File]::ReadAllLines($todoPath, $utf8)
    $skips = Get-LiveSkips (Read-Skips) $todoLines
    [IO.File]::WriteAllLines($needsUserPath, @(Get-NeedsUserLines $todoLines (Get-State) $skips $notes), $utf8)
}
function Read-Skips {
    if (Test-Path $skipsPath) { try { return (Read-Text $skipsPath | ConvertFrom-Json) } catch { } }
    return $null
}
function Write-Skips($skips) { Write-Text $skipsPath (([pscustomobject]$skips) | ConvertTo-Json -Depth 4) }

# What the reviewers' diff leaves out: the spec and reference of the feature (inputs, not part of it).
# Anything else under tools/agent-loop the implementer may not change (Restore-LoopFiles), except
# the smoke lists, which a spec can change: those stay in the diff for the code reviewer.
$reviewExcludes = @(':(exclude)tools/agent-loop/specs', ':(exclude)tools/agent-loop/references', ':(exclude)tools/agent-loop/runs')

# The implementer may not change the loop itself (its scripts, prompts, specs, references and records):
# a change there would go unreviewed, and could weaken the gate that judges it. Puts those files back
# as they were at $from and returns their names. New files are left alone, and so are the smoke lists
# (see $reviewExcludes) and the paths in $keep: the feature's own spec and reference, which the loop's
# spec repair or the user may have changed since $from (the caller records a change made during the run).
function Restore-LoopFiles($from, $keep = @()) {
    $changed = @((Get-GitText diff --name-only --diff-filter=MD $from -- tools/agent-loop) -split "`n" |
        Where-Object { $_ -and $_ -notmatch 'tools/agent-loop/smoke-(scenarios|ignore)\.txt$' -and $_ -notin $keep })
    foreach ($file in $changed) { Invoke-GitRaw checkout $from -- $file | Out-Null }
    return $changed
}

# Fills {{NAME}} placeholders of a prompt template and writes the result to $outPath.
# git's text output with its stderr warnings left out (they would end up in the diff).
function Get-GitText {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try { return ((& git @args 2>$null) -join "`n") } finally { $ErrorActionPreference = $previous }
}

# The code reviewer's diff: code in full; a big file that isn't code (a data table, generated text) as one
# line, which the reviewer opens if it needs the content. Binary files are one line already.
function Get-ReviewDiff($from) {
    $files = @((Get-GitText diff --name-only $from -- . @reviewExcludes) -split "`n" | Where-Object { $_ })
    $parts = foreach ($file in $files) {
        $text = Get-GitText diff $from -- $file
        if ($file -notmatch '\.java$' -and $text.Length -gt 12000) {
            $counts = (Get-GitText diff --numstat $from -- $file) -replace '\s+\S+$', ''
            "diff --git a/$file b/$file`n(changes left out here: $($text.Length) characters; lines added and removed: $counts. Open the file if you need them.)"
        } else { $text }
    }
    return ($parts -join "`n")
}

# The code as a reviewer saw it, saved as a git tree (through a temporary index, so the real
# index and git status don't change): the next attempt's review only gets the changes since.
function Save-ReviewedTree($path) {
    $tree = Get-TreeId
    if ($tree) { Write-Text $path $tree }
}

# The verdict file a reviewer wrote on the last earlier attempt of this feature (in this run,
# or in the run a retry comes from), or ''.
function Find-PreviousVerdict($reviewer, $runDir, $attempt, $otherRunDir) {
    foreach ($dir in @(@($runDir) + @(if ($otherRunDir) { $otherRunDir }))) {
        $found = Get-ChildItem $dir -Directory -Filter 'attempt-*' -ErrorAction SilentlyContinue |
            Where-Object { $dir -ne $runDir -or [int]($_.Name -replace '\D', '') -lt $attempt } |
            Sort-Object { [int]($_.Name -replace '\D', '') } -Descending |
            ForEach-Object { Join-Path $_.FullName "verdict-$reviewer.json" } | Where-Object { Test-Path $_ } | Select-Object -First 1
        if ($found) { return $found }
    }
    return ''
}

# Screenshots byte-identical to the ones of an earlier attempt: a reviewer doesn't open them again.
function Get-UnchangedShots($shots, $oldAttemptDir) {
    $oldDir = Join-Path $oldAttemptDir 'screenshots'
    @($shots | Where-Object {
        $old = Join-Path $oldDir (Split-Path $_ -Leaf)
        (Test-Path $old) -and (Get-FileHash $_).Hash -eq (Get-FileHash $old).Hash
    } | ForEach-Object { Split-Path $_ -Leaf })
}

# What claude-data and claude-look get from their own verdict on the last attempt: they reuse it instead
# of fetching and looking it all up again.
function Get-ReuseSection($reviewer, $runDir, $attempt, $otherRunDir, $shots, $attemptDir) {
    $fence = '```'
    $own = Find-PreviousVerdict $reviewer $runDir $attempt $otherRunDir
    if ($own) {
        $oldDir = Split-Path $own
        $text = "## Your verdict on the previous attempt`nClaude has changed the code since. Reuse that review instead of doing it again:`n" +
            "- Check each bug and unmet criterion below first: fixed or not, with evidence. A criterion you found met, whose screenshots and code this attempt doesn't change, stays met: say so in its evidence.`n" +
            "- Your research on the real game in it (``inspected``, ``data_checked``, ``references_used``) still holds: don't search, fetch, look up or open again what it already covers. Spend your calls on what changed.`n"
        $tree = Read-TextOr (Join-Path $oldDir 'reviewed-tree.txt') ''
        if ($tree) {
            $since = Join-Path $attemptDir "changes-since-$reviewer.diff"
            Write-Text $since (Get-ReviewDiff $tree)
            $text += "- The code changes since that review are in ``$since``: open that instead of the whole diff.`n"
        }
        $same = @(Get-UnchangedShots $shots $oldDir)
        if ($same.Count) { $text += "- Screenshots identical to the ones you reviewed then (don't open them again; your notes on them stand): $($same -join ', ')`n" }
        return $text + "`n${fence}json`n$(Read-TextOr $own '{}')`n$fence"
    }
    return ''
}

function Read-TextOr($path, $missing) {
    if ($path -and (Test-Path $path)) { return (Read-Text $path).Trim() }
    return $missing
}

function New-Prompt($template, $values, $outPath) {
    $text = Read-Text (Join-Path $promptsDir $template)
    foreach ($key in $values.Keys) { $text = $text.Replace("{{$key}}", [string]$values[$key]) }
    Write-Text $outPath $text
    return $outPath
}

# What the implementer (and planner) may run without asking. On Windows, Claude often uses
# its PowerShell tool instead of Bash. That tool refuses to start a nested `powershell`
# process, so there the scripts are called directly (`tools/agent-loop/build.ps1`).
$implementerTools = @('Read', 'Edit', 'Write', 'Glob', 'Grep', 'WebSearch', 'WebFetch',
    'Bash(powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/build.ps1:*)',
    'Bash(powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/capture.ps1:*)',
    'Bash(powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/remove-files.ps1:*)',
    'Bash(powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/smoke.ps1:*)',
    'Bash(powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/unit-tests.ps1:*)')
# remove-files.ps1 is the only way to delete: repo files only, never .git, tools/agent-loop or poe-extract.
foreach ($script in 'build.ps1', 'capture.ps1', 'remove-files.ps1', 'smoke.ps1', 'unit-tests.ps1') {
    foreach ($form in "tools/agent-loop/$script", "./tools/agent-loop/$script", "& tools/agent-loop/$script", "& ./tools/agent-loop/$script") {
        $implementerTools += "PowerShell(${form}:*)"
    }
}
foreach ($shell in 'Bash', 'PowerShell') {
    $implementerTools += @(
        "${shell}(python -X utf8 C:/Projects/poe-extract/scripts/lookup.py:*)",
        "${shell}(python -X utf8 C:/Projects/poe-extract/scripts/cut_ui_piece.py:*)",
        "${shell}(python -X utf8 tools/agent-loop/video-frames.py:*)", "${shell}(python -X utf8 tools/agent-loop/web-cache.py:*)",
        # Any pipeline script by name, including one written during this run (the per-script rules
        # below only know the scripts that existed when the loop started).
        "${shell}(python -X utf8 tools/agent-loop/run-script.py:*)", "${shell}(python tools/agent-loop/run-script.py:*)",
        "${shell}(git status:*)", "${shell}(git diff:*)", "${shell}(git log:*)", "${shell}(git show:*)")
}
$implementerTools += @('Bash(ls:*)', 'Bash(cat:*)', 'PowerShell(Get-ChildItem:*)', 'PowerShell(Get-Content:*)')

# The game-art pipeline in C:\Projects\poe-extract (outside the repo): its scripts and the PoE data
# tool. The sprite scripts start Blender themselves, so Blender needs no rule (a rule with its
# "(x86)" path would also break the rule list). The folder is a second working directory
# (--add-dir), so Claude can read the extracted files and write its outputs there. Deleting,
# committing and rewriting git history stay refused ($deniedTools). A backup of the folder's
# hand-made files is in C:\Projects\poe-extract-backup-20261119.
$extractDir = 'C:\Projects\poe-extract'
$extractForms = @($extractDir, ($extractDir -replace '\\', '/'))
foreach ($shell in 'Bash', 'PowerShell') {
    foreach ($dir in $extractForms) {
        $sep = $(if ($dir.Contains('/')) { '/' } else { '\' })
        # One rule per script: a rule matches whole words, so a folder prefix wouldn't cover them.
        foreach ($py in 'python -X utf8', 'python') {
            foreach ($script in @(Get-ChildItem (Join-Path $extractDir 'scripts') -Filter *.py -ErrorAction SilentlyContinue)) {
                $implementerTools += "${shell}($py $dir${sep}scripts${sep}$($script.Name):*)"
            }
        }
        $tool = "$dir${sep}tool${sep}poe_data_tools.exe"
        $implementerTools += @("${shell}(${tool}:*)", "${shell}(& ${tool}:*)", "${shell}(& '${tool}':*)", "${shell}(`"${tool}`":*)")
    }
}
$implementerTools += @('Bash(cp:*)', 'Bash(mkdir:*)', 'PowerShell(Copy-Item:*)', 'PowerShell(New-Item:*)')
$deniedTools = @()
foreach ($shell in 'Bash', 'PowerShell') {
    $deniedTools += @("${shell}(rm:*)", "${shell}(rmdir:*)", "${shell}(del:*)", "${shell}(Remove-Item:*)", "${shell}(rd:*)",
        "${shell}(git commit:*)", "${shell}(git push:*)", "${shell}(git reset:*)", "${shell}(git checkout:*)",
        "${shell}(git switch:*)", "${shell}(git clean:*)", "${shell}(git stash:*)", "${shell}(git rebase:*)", "${shell}(git branch:*)")
}

# A new session gets a known id ($sessionId), so that when Claude runs out of usage the next
# run can resume that same session ($resumeId) with everything it had read and done,
# instead of starting over and doing it all again.
# $message replaces the default resume message (used for a new attempt in the same session).
function Invoke-Claude($promptFile, $logFile, $sessionId = '', $resumeId = '', $message = '', $model = $ImplementerModel, $limitMin = $ImplementerTimeoutMin) {
    if ($resumeId) {
        if (-not $message) {
            $message = "You were stopped in the middle of this task. Carry on from where you stopped and finish the task from $promptFile, including its Finish section. The files you changed are as you left them; you don't need to read again what you already read."
        }
        $cliArgs = @('-p', $message, '--resume', $resumeId)
    } else {
        $cliArgs = @('-p', "Read the file $promptFile and follow its instructions exactly.")
        if ($sessionId) { $cliArgs += @('--session-id', $sessionId) }
    }
    $cliArgs += @('--model', $model, '--add-dir', $extractDir, '--settings', $agentSettings)
    if ($Unattended) {
        $cliArgs += '--dangerously-skip-permissions'
    } else {
        $cliArgs += @('--permission-mode', 'acceptEdits', '--allowedTools', ($implementerTools -join ','),
            '--disallowedTools', ($deniedTools -join ','))
    }
    # In its own process tree, with a time limit and an idle limit (loop-agents.ps1). Returns the call's
    # handle: Get-AgentOutcome says how it ended.
    $agent = Start-Agent $cliArgs $logFile $(if ($resumeId) { $resumeId } else { $sessionId }) (Split-Path $logFile -Leaf)
    Wait-Agents @($agent) $limitMin $IdleMin
    $script:claudeExitCode = $agent.ExitCode
    return $agent
}

# Runs the implementer until it ends properly, that is with its summary written. A run that ended any
# other way did not finish the attempt, so it is not built or reviewed and uses up no attempt:
#   out of usage        -> the loop stops (exit 3) and the next run resumes the session;
#   a dropped connection, a server error, a time limit -> the session is resumed after a wait, up to 4
#                          times; after two failures in a row a new session takes over (a session that
#                          read many pictures makes every request big, which is what drops);
#   anything else       -> the session is resumed, twice at most; then the loop stops (exit 3).
# $run: prompt, log, summary, sessionId (the session to resume or continue; '' = a new one),
# message (for a continued session), stop (the resume.json object for a stop), feedbackFile.
# Returns the session id the attempt ended with.
function Invoke-Implementer($run) {
    $networkWaits = @(60, 180, 300, 600)
    $network = 0; $errors = 0; $failuresInARow = 0
    $sessionId = $run.sessionId; $message = $run.message; $log = $run.log
    while ($true) {
        if ($sessionId) {
            $agent = Invoke-Claude $run.prompt $log '' $sessionId $message
            if (@(Get-LogTail $log 5) -match 'No conversation found|not found.*session|session.*not found') {
                Write-Host "Claude's session can't be resumed; a new session carries on from the code in the working tree" -ForegroundColor Yellow
                $sessionId = ''
            }
        }
        if (-not $sessionId) {
            $sessionId = [guid]::NewGuid().ToString()
            $agent = Invoke-Claude $run.prompt $log $sessionId
        }
        $outcome = Get-AgentOutcome $agent $run.summary
        if ($outcome -eq 'ok') { return $sessionId }
        $run.stop.sessionId = $sessionId
        if ($outcome -eq 'quota') { Stop-OutOfQuota 'Claude (implementer)' $log $run.stop }
        $failuresInARow++
        Copy-Item $log "$log.try-$($network + $errors + 1)" -ErrorAction SilentlyContinue
        if ($outcome -eq 'network') {
            if ($network -ge $networkWaits.Count) { Stop-OutOfQuota 'Claude (implementer)' $log $run.stop "lost its connection $($network + 1) times in a row" }
            Write-Host "The implementer lost its connection (or ran over its time limit): it carries on in $($networkWaits[$network]) s" -ForegroundColor Yellow
            Start-Sleep -Seconds ($networkWaits[$network] * $waitScale)
            $network++
        } else {
            if ($errors -ge 2) { Stop-OutOfQuota 'Claude (implementer)' $log $run.stop 'ended three times without writing its summary (see the end of its log)' }
            Write-Host 'The implementer ended without writing its summary: it carries on' -ForegroundColor Yellow
            $errors++
        }
        $log = Join-Path (Split-Path $run.log) ("implementer-resumed-" + (Get-Date -Format 'HHmmss') + "-$($network + $errors).log")
        $message = "Your last run on this task ended before it was finished (the connection dropped, or it was stopped). Carry on from where you stopped and finish the task from $($run.prompt), including its Finish section: the loop only goes on once the summary file is written. The files you changed are as you left them; don't read again what you already read."
        if ($failuresInARow -ge 2) {
            # Two failures in a row: stop resuming the old session (every request sends all it ever read).
            Add-Content -Path $run.feedbackFile -Encoding UTF8 -Value "`n`nNote from the loop: an earlier session worked on this attempt and was cut off. Its changes are already in the working tree (see ``git status`` and ``git diff``): check what is there and build on it, don't start over."
            $sessionId = ''; $failuresInARow = 0
        }
    }
}

function Invoke-Build($logFile) {
    $stray = Stop-StrayGames $repo
    if ($stray) { Write-Host "Ended $stray game process(es) left running from out\agent" -ForegroundColor Yellow }
    Invoke-Native 'powershell' @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path $toolsDir 'build.ps1')) $logFile
    return ($LASTEXITCODE -eq 0)
}

function Invoke-Captures($spec, $shotsDir, $logFile) {
    $ok = $true
    foreach ($scenario in $spec.scenarioList) {
        Invoke-Native 'powershell' @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path $toolsDir 'capture.ps1'),
            '-Scenario', $scenario, '-OutDir', $shotsDir, '-NoCopies') $logFile -Append
        if ($LASTEXITCODE -ne 0) { $ok = $false }
    }
    return $ok
}

# The working tree as a git tree id (through a temporary index: the real index doesn't change).
# Two equal ids = nothing changed in between.
function Get-TreeId {
    $index = Join-Path $env:TEMP ('agent-loop-index-' + [guid]::NewGuid())
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        Copy-Item (Join-Path $repo (Get-GitText rev-parse --git-path index)) $index
        $env:GIT_INDEX_FILE = $index
        & git add -A 2>$null | Out-Null
        $tree = (Get-GitText write-tree).Trim()
    } finally {
        Remove-Item Env:GIT_INDEX_FILE -ErrorAction SilentlyContinue
        Remove-Item $index -ErrorAction SilentlyContinue
        $ErrorActionPreference = $previous
    }
    return $(if ($tree -match '^[0-9a-f]{40}$') { $tree } else { '' })
}

# Reads the JSON a reviewer wrote (tolerates text or ``` fences around it).
function Read-Verdict($path, $reviewer) {
    if (-not (Test-Path $path)) {
        return [pscustomobject]@{ reviewer = $reviewer; verdict = 'fail'; fidelity = 0;
            bugs = @("$reviewer wrote no verdict file"); fixes = @(); summary = 'no verdict' }
    }
    $text = Read-Text $path
    $start = $text.IndexOf('{'); $end = $text.LastIndexOf('}')
    try {
        $verdict = $text.Substring($start, $end - $start + 1) | ConvertFrom-Json
    } catch {
        return [pscustomobject]@{ reviewer = $reviewer; verdict = 'fail'; fidelity = 0;
            bugs = @("$reviewer verdict is not valid JSON"); fixes = @(); summary = $text }
    }
    $verdict | Add-Member -NotePropertyName reviewer -NotePropertyValue $reviewer -Force
    return $verdict
}

function Get-TreeFingerprint {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'   # git's line-ending warnings on stderr are only noise here
    try { $text = (@(& git status --porcelain 2>$null) + @(& git diff 2>$null)) -join "`n" }
    finally { $ErrorActionPreference = $previous }
    return $text.GetHashCode()
}

# A Claude reviewer: a session of -ReviewerModel with its role's prompt. Read-only tools and lookup.py; it writes only
# its verdict, and the loop's tree check throws the review away if it changes anything else.
# Web pages and pictures go through web-cache.py (runs/.web-cache): what any review
# fetched once is read from disk afterwards. WebFetch is refused: it isn't cached between sessions.
function Get-ReadOnlyArgs($promptFile, $sessionId, $model = $ReviewerModel) {
    $tools = @('Read', 'Glob', 'Grep', 'Write', 'WebSearch') + @($implementerTools | Where-Object { $_ -match 'lookup\.py' })
    foreach ($shell in 'Bash', 'PowerShell') {
        foreach ($script in 'web-cache.py', 'video-frames.py') {
            foreach ($form in "tools/agent-loop/$script", "$loop/$script".Replace('\', '/')) { $tools += "${shell}(python -X utf8 ${form}:*)" }
        }
    }
    return @('-p', "Read the file $promptFile and follow its instructions exactly.", '--model', $model,
        '--session-id', $sessionId, '--settings', $agentSettings,
        '--permission-mode', 'acceptEdits', '--allowedTools', ($tools -join ','),
        '--disallowedTools', ((@('Edit', 'NotebookEdit', 'WebFetch') + $deniedTools) -join ','))
}
# Starts a reviewer and returns its handle (Wait-Agents waits for it): reviewers run at the same time.
function Start-ClaudeReview($request) {
    $sessionId = [guid]::NewGuid().ToString()
    return Start-Agent (Get-ReadOnlyArgs $request.prompt $sessionId) (Join-Path $request.attemptDir "$($request.reviewer).log") $sessionId $request.reviewer
}

function Update-Todo($spec) {
    if (-not $spec.todo_item) { Write-Host "Spec has no todo_item: TODO.md left as is"; return }
    $lines = [System.Collections.Generic.List[string]]::new([IO.File]::ReadAllLines($todoPath, $utf8))
    $date = Get-Date -Format 'yyyy-MM-dd'
    # A spec that is only one slice of its item (completes_item: no) leaves the item unchecked and
    # adds a "Done so far" line under it, so the planner takes the next slice instead of thinking
    # the whole item is done.
    $partial = "$($spec.completes_item)".Trim().ToLower() -in @('no', 'false')
    $found = $false
    for ($i = 0; $i -lt $lines.Count; $i++) {
        if ($lines[$i].StartsWith('- [ ] ' + $spec.todo_item)) {
            if ($partial) {
                $at = $i + 1
                while ($at -lt $lines.Count -and $lines[$at].StartsWith('  ')) { $at++ }
                $lines.Insert($at, "  - Done so far (agent loop, $date): spec $($spec.id), $($spec.title).")
            } else {
                $lines[$i] = '- [x] ' + $lines[$i].Substring(6) + " (agent loop, $date)"
            }
            $found = $true
            break
        }
    }
    if (-not $found) { Write-Host "TODO item not found: '$($spec.todo_item)'" -ForegroundColor Yellow; return }
    [IO.File]::WriteAllLines($todoPath, $lines.ToArray(), $utf8)
}   # committed by Save-LoopRecord, with state.json

function Assert-CleanMessage($message) {
    if ($message -match '(?i)co-authored-by|generated with|claude|anthropic|copilot|gemini|antigravity') {
        throw "Commit message mentions an AI tool, refusing to commit: $message"
    }
}

# ---------------------------------------------------------------- checks

$known = 'claude-code', 'claude-data', 'claude-look'
$Panel = @($Panel | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim() } | Where-Object { $_ })
foreach ($name in $Panel) {
    if ($name -notin $known) { throw "Unknown reviewer '$name' in -Panel (known: $($known -join ', '))" }
    if (-not (Test-Path (Join-Path $promptsDir "reviewer-$name.md"))) { throw "prompts/reviewer-$name.md is missing" }
}
$reviewers = @($Panel)
foreach ($tool in @('git', 'java', 'javac', 'python') + @(if (-not $env:AGENT_LOOP_CLAUDE) { 'claude' })) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "$tool not found on PATH" }
}
# The small picture copies need Pillow (web-cache.py does too): without it the Read hook lets big pictures through.
$previousPreference = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
try { & python -c "import PIL" 2>&1 | Out-Null } finally { $ErrorActionPreference = $previousPreference }
if ($LASTEXITCODE -ne 0) { throw 'python has no Pillow (PIL): run "python -m pip install pillow"' }
New-Item -ItemType Directory -Force $runsDir | Out-Null
$agentSettings = Write-AgentSettings (Join-Path $runsDir 'agent-settings.json')
# Tests shorten the waits between tries (AGENT_LOOP_WAIT_SCALE=0); nothing else sets it.
$waitScale = $(if ($env:AGENT_LOOP_WAIT_SCALE -ne $null -and $env:AGENT_LOOP_WAIT_SCALE -ne '') { [double]$env:AGENT_LOOP_WAIT_SCALE } else { 1.0 })
if ($reviewers.Count -eq 0) { throw 'No reviewer left in -Panel' }
Write-Host "Review panel: $($reviewers -join ', ') (all must pass)" -ForegroundColor Cyan
$charter = Read-Text (Join-Path $promptsDir 'reviewer-charter.md')
$allReviewers = $reviewers
function Get-VoteRule($list) {
    if ($list.Count -eq 1) { return "You are the only reviewer of this feature: it is accepted if you pass it." }
    "All $($list.Count) reviewers ($($list -join ', ')) review the feature on their own, and it is accepted only if every one of them passes it."
}
if ($BaseBranch -eq 'master') { throw "The loop never works on ${BaseBranch}: use main" }
# With -Push, a feature's agent/<id> branch is on the remote while it is being worked on: pushed when it
# starts, kept there (with the WIP commit) when it's blocked, deleted when it's accepted into $BaseBranch.
function Push-AgentBranch($name) { if ($Push) { Invoke-GitRaw push -q -f origin $name | Out-Null } }
function Remove-RemoteAgentBranch($name) { if ($Push) { Invoke-GitRaw push -q origin --delete $name | Out-Null } }
# Pushing only backs the base branch up to GitHub. A failed push (a slow upload timing out with
# HTTP 408, no network) is tried twice more, then logged and never ends the loop: the next push
# sends every commit still waiting.
function Push-Base {
    if (-not $Push) { return }
    foreach ($wait in 0, 30, 120) {
        if ($wait) { Start-Sleep -Seconds $wait }
        $output = Invoke-GitRaw -c http.version=HTTP/1.1 push -q origin $BaseBranch
        if ($LASTEXITCODE -eq 0) { return }
    }
    Write-Host "WARNING: git push of $BaseBranch failed 3 times; the next push sends it again.`n$(($output | Select-Object -Last 3) -join "`n")" -ForegroundColor Yellow
}
$resume = $null
$currentBranch = (Invoke-Git rev-parse --abbrev-ref HEAD).Trim()
if (Test-Path $resumePath) {
    # The last run stopped because a tool was out of usage: carry on from there. Either
    # Claude stopped while writing the code (kind 'implementer': its session is resumed),
    # or a reviewer stopped (kind 'reviews': only the missing reviews run).
    $resume = Read-Text $resumePath | ConvertFrom-Json
    if ($currentBranch -ne $resume.branch) {
        throw "The last run stopped during $($resume.specId) and can carry on from there, but $currentBranch is checked out. Run 'git switch $($resume.branch)', or delete $resumePath to start that feature over."
    }
    if ($resume.kind -eq 'implementer') {
        Write-Step "Carrying on with $($resume.specId), attempt $($resume.attempt): Claude's stopped session is resumed"
    } else {
        if ((Get-CodeHash $resume.base) -ne $resume.codeHash) {
            throw "The code on $($resume.branch) changed since the loop stopped, so its reviews can't carry on. To start the feature over: delete $resumePath, then 'git stash -u' and 'git switch $BaseBranch'."
        }
        Write-Step "Carrying on with $($resume.specId), attempt $($resume.attempt): only the reviews that are missing run ($($resume.stoppedBy) stopped last time)"
    }
} else {
    if ($currentBranch -ne $BaseBranch) { throw "Check out the $BaseBranch branch first (git switch $BaseBranch)" }
    if (& git status --porcelain --untracked-files=no) {
        throw "$BaseBranch has uncommitted changes: commit or stash them first (the loop commits on its own)"
    }
}
Remove-Item $stoppedPath -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $runsDir, $specsDir, $refsDir | Out-Null

# The feedback for the next attempt, from the reviews of the last one: only what failed, and one
# line per reviewer that passed. The full verdicts stay in the attempt's folder.
function Get-Feedback($reviews, $spec, $attempt, $shotsDir) {
    $bar = [Math]::Max([double]$MinFidelity, [double]$spec.min_fidelity)
    $feedback = "The feature was rejected: $voteRule A pass means: verdict pass, no bugs, every criterion met (or waived with a reason), fidelity >= $bar.`n" +
        "Fix every point below. Where two reviewers disagree, a crash, a logic error, a number that doesn't match the game data " +
        "or something the spec asks for wins over a matter of look. In your summary, list each point as fixed, or not fixed and why.`n"
    foreach ($review in $reviews) {
        $failures = @(Get-GateFailures $review $bar)
        if ($failures.Count -eq 0) {
            $feedback += "`n### $($review.reviewer): pass (fidelity $($review.fidelity)/10). Keep what it passed as it is; it will see your changes.`n"
            continue
        }
        $feedback += "`n### $($review.reviewer): fail (fidelity $($review.fidelity)/10): $(Get-GateText $review.summary)`n"
        $feedback += "- Why the script failed it: $($failures -join '; ')`n"
        $point = 0
        foreach ($bug in @($review.bugs | Where-Object { $_ })) { $point++; $feedback += "- $($review.reviewer) bug ${point}: $(Get-GateText $bug)`n" }
        foreach ($criterion in @($review.criteria | Where-Object { $_ -and (Get-CriterionState $_) -eq 'not_met' })) {
            $feedback += "- $($review.reviewer): $($criterion.id) not met: $(Get-GateText $criterion.evidence)`n"
        }
        foreach ($fix in @($review.fixes | Where-Object { $_ }) | Select-Object -First 6) { $feedback += "- $($review.reviewer) suggests: $(Get-GateText $fix)`n" }
    }
    $feedback += "`nThe verdicts in full: $(Split-Path $shotsDir)\verdict-*.json (open one only if a point above is unclear). " +
        "The pictures the reviewers looked at: $(Join-Path (Split-Path $shotsDir) 'review-copies') (small copies; the full-size ones are in $shotsDir, and a Read of a picture over 1 MB is refused)."
    return $feedback
}

# What the implementer is told when the smoke set failed on its build.
function Get-SmokeFeedback($attemptDir) {
    return "The smoke set failed: an old scenario crashed or never finished on this build. " +
        "Fix what your change broke in the game. Don't change an old scenario or tools/agent-loop/smoke-scenarios.txt to make it pass, " +
        "unless the spec changes the behaviour that scenario checks. The smoke output (each scenario's logs are in $(Join-Path $attemptDir 'smoke')):`n```````n" +
        ((Get-Content (Join-Path $attemptDir 'smoke.log') -Tail 60 -ErrorAction SilentlyContinue) -join "`n") + "`n``````"
}

# Puts the code of a blocked feature's last commit in the working tree, uncommitted.
# Returns the files left with conflict markers (Claude resolves them in its first attempt).
function Copy-RetryCode($commit) {
    $previous = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    try {
        & git cherry-pick --no-commit $commit 2>&1 | Out-Null
        $conflicts = @(& git diff --name-only --diff-filter=U 2>$null)
        & git cherry-pick --quit 2>&1 | Out-Null
        & git add -A 2>&1 | Out-Null
        & git reset -q 2>&1 | Out-Null
    } finally { $ErrorActionPreference = $previous }
    return $conflicts
}

# ---------------------------------------------------------------- specs: check and repair

# One short read-only Claude session checks a spec against itself before anyone implements it
# (prompts/spec-check.md): contradictions, limits the game's numbers can't meet, criteria nobody can
# check, scenario names that don't exist. Returns the blocking problems it found (strings); none = fine.
# A check that fails for a technical reason returns none: the spec is implemented as written.
function Invoke-SpecCheck($spec, $dir, $round) {
    $out = Join-Path $dir "spec-check-$round.json"
    $prompt = New-Prompt 'spec-check.md' @{
        SPEC = $spec.path; REFERENCE = (Join-Path $refsDir $spec.reference); OUTPUT = $out
        SPEC_TEXT = (Read-TextOr $spec.path '(missing)'); REFERENCE_TEXT = (Read-TextOr (Join-Path $refsDir $spec.reference) '(no reference file)')
        SPEC_ISSUES = $specIssuesPath
    } (Join-Path $dir "spec-check-$round-prompt.md")
    $sessionId = [guid]::NewGuid().ToString()
    $agent = Start-Agent (Get-ReadOnlyArgs $prompt $sessionId) (Join-Path $dir "spec-check-$round.log") $sessionId 'spec-check'
    Wait-Agents @($agent) $ReviewTimeoutMin $IdleMin
    $outcome = Get-AgentOutcome $agent $out
    if ($outcome -eq 'quota') { Stop-OutOfQuota 'Claude (spec check)' $agent.Log }
    if ($outcome -ne 'ok') { Write-Host "The spec check did not finish ($outcome): the spec is used as written" -ForegroundColor Yellow; return @() }
    $result = Read-Verdict $out 'spec-check'
    return @($result.problems | Where-Object { $_ -and "$($_.blocking)" -ne 'False' } | ForEach-Object {
        "$($_.criterion): $(Get-GateText $_.problem)$(if ($_.fix) { " Suggested fix: $(Get-GateText $_.fix)" })" })
}

# A Claude session rewrites the parts of a spec that the problems name (prompts/spec-repair.md): it may
# only write the spec and its reference. Anything else it changed is put back. Returns the changed lines
# of the spec as a diff ('' when the spec is unchanged, or when the result failed the lint and was undone).
function Repair-Spec($spec, $problems, $dir, $why, $resumeOnStop = $null) {
    New-Item -ItemType Directory -Force $dir | Out-Null
    $stamp = Get-Date -Format 'HHmmss'
    $referencePath = Join-Path $refsDir $spec.reference
    $old = Read-TextOr $spec.path ''; $oldReference = Read-TextOr $referencePath ''
    $report = Join-Path $dir "spec-repair-$stamp.md"
    $prompt = New-Prompt 'spec-repair.md' @{
        SPEC = $spec.path; REFERENCE = $referencePath; REPORT = $report; WHY = $why
        PROBLEMS = (@($problems | ForEach-Object { "- $_" }) -join "`n"); DATE = (Get-Date -Format 'yyyy-MM-dd')
    } (Join-Path $dir "spec-repair-$stamp-prompt.md")
    $before = Get-TreeId
    $sessionId = [guid]::NewGuid().ToString()
    $agent = Start-Agent (Get-ReadOnlyArgs $prompt $sessionId $PlannerModel) (Join-Path $dir "spec-repair-$stamp.log") $sessionId 'spec-repair'
    Wait-Agents @($agent) $PlannerTimeoutMin $IdleMin
    $outcome = Get-AgentOutcome $agent $report
    if ($outcome -eq 'quota') { Stop-OutOfQuota 'Claude (spec repair)' $agent.Log $resumeOnStop }
    # The session may write the spec and its reference, nothing else.
    if ($before) {
        $others = @((Get-GitText diff --name-status $before (Get-TreeId)) -split "`n" | Where-Object { $_ -and $_ -notmatch '	tools/agent-loop/(specs|references)/' })
        foreach ($line in $others) {
            $status, $file = $line -split "`t", 2
            if ($status -eq 'A') { Remove-Item (Join-Path $repo $file) -Force -ErrorAction SilentlyContinue }
            else { Invoke-GitRaw checkout $before -- $file | Out-Null }
        }
        if ($others.Count) { Write-Host "Put back what the spec repair changed besides the spec: $($others -join ', ')" -ForegroundColor Yellow }
    }
    $new = Read-TextOr $spec.path ''
    $lint = @(Get-SpecLint (Read-Spec $spec.path) @(Get-KnownScenarios $repo) $null $refsDir)
    if ($outcome -ne 'ok' -or -not $new -or $lint.Count) {
        Write-Host "The spec repair is not used ($(if ($lint.Count) { "lint: $($lint -join '; ')" } else { $outcome })): the spec stays as it was" -ForegroundColor Yellow
        Write-Text $spec.path $old
        if ($oldReference) { Write-Text $referencePath $oldReference }
        return ''
    }
    if ($new -eq $old) { return '' }
    $diff = Get-TextDiff $old $new
    Add-LoopNotes $specIssuesPath 'Spec issues (for the user: the loop cannot fix a spec)' $spec (@("- SPEC REPAIRED by the loop ($why). Why: $((@($problems) -join ' | ') -replace '\s+', ' ')", '  Changed lines:') + @($diff -split "`n" | ForEach-Object { "      $_" })) | Out-Null
    return $diff
}

# Before a new spec is implemented: the script lint, then the Claude check, and up to two rounds of
# repair for what they find. Returns the problems left (lint problems block the spec; problems only the
# Claude check sees are written to spec-issues.md and the spec is implemented: reviewers can still waive
# or flag them). A marker under runs/spec-checks remembers a spec that was checked.
function Confirm-Spec($spec) {
    $marker = Join-Path $runsDir "spec-checks\$($spec.id).txt"
    if ($NoSpecCheck -or (Test-Path $marker)) { return @() }
    # Only a spec that is new (not committed yet): the planner's, or one the user just added.
    if ((Get-GitText ls-files -- $spec.path).Trim()) { return @() }
    Write-Step "Checking the spec $($spec.id) against itself"
    $dir = Join-Path $runsDir ("speccheck-" + (Get-Date -Format 'yyyyMMdd-HHmmss') + "-$($spec.id)")
    New-Item -ItemType Directory -Force $dir, (Split-Path $marker) | Out-Null
    $problems = @()
    for ($round = 1; $round -le 3; $round++) {
        $problems = @(Invoke-SpecCheck (Read-Spec $spec.path) $dir $round)
        if (-not $problems.Count) { break }
        Write-Host "The spec check found $($problems.Count) problem(s):" -ForegroundColor Yellow
        $problems | ForEach-Object { Write-Host "  $_" -ForegroundColor Yellow }
        if ($round -eq 3) { break }
        Repair-Spec (Read-Spec $spec.path) $problems $dir 'the spec check, before the feature was started' | Out-Null
    }
    if ($problems.Count) {
        Add-LoopNotes $specIssuesPath 'Spec issues (for the user: the loop cannot fix a spec)' $spec @($problems | ForEach-Object { "- SPEC CHECK (left after two repairs; implemented as written): $_" }) | Out-Null
    }
    Write-Text $marker ("checked $(Get-Date -Format 's')`n" + ($problems -join "`n"))
    return $problems
}

# ---------------------------------------------------------------- loop

$featuresDone = 0
# -Retry takes a list (-Command) or one comma-separated string (-File). The feature a stopped
# run carries on with is already being retried, so it isn't queued again.
$retryQueue = [System.Collections.Generic.List[string]]::new()
foreach ($id in @($Retry | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim() } | Where-Object { $_ })) {
    if (-not ($resume -and $resume.specId -eq $id)) { $retryQueue.Add($id) }
}
$autoRetries = @()   # blocked features the loop itself put in the retry queue: their spec is looked at again first
$plannerFailures = 0

# -GiveUpResume (run-forever, after the same stop three times): the feature under way is parked as
# blocked, with its code kept on its branch, and the loop goes on with other work. It is retried later.
if ($GiveUpResume -and $resume) {
    Write-Step "Giving up on $($resume.specId) for now (it stopped the loop several times): parked as blocked"
    Invoke-GitRaw add -A | Out-Null
    if (& git status --porcelain) { Invoke-Git commit -q -m "WIP (stopped): $($resume.specId)" | Out-Null }
    Push-AgentBranch $resume.branch
    Invoke-Git switch -q $BaseBranch | Out-Null
    Set-SpecState $resume.specId 'blocked' "stopped the loop several times; work kept on branch $($resume.branch); last feedback in $($resume.runDir)"
    Remove-Item $resumePath -ErrorAction SilentlyContinue
    $resume = $null
    Save-LoopRecord "Loop state: parked a feature that kept stopping the loop"
}

while ($MaxFeatures -eq 0 -or $featuresDone -lt $MaxFeatures) {
    if (-not $resume) { Test-Pause }
    $retryOf = $null; $retryConflicts = @(); $reviewers = $allReviewers
    if ($resume) {
        $spec = Read-Spec $resume.specPath
        # The saved list is kept only while it is part of today's panel (e.g. a retry's reviewers still to pass);
        # after a panel change (-Panel, new reviewers) the resumed reviews are done by today's panel.
        if ($resume.reviewers -and -not @($resume.reviewers | Where-Object { $_ -notin $allReviewers })) { $reviewers = @($resume.reviewers) }
        elseif ($resume.reviewers) { Write-Host "Resumed with today's panel ($($allReviewers -join ', ')) instead of $(@($resume.reviewers) -join ', ')" -ForegroundColor Yellow }
        if ($resume.retryOf) { $retryOf = $resume.retryOf; $retryRunDir = $resume.retryRunDir }
    } elseif ($retryQueue.Count -gt 0) {
        # Retry a blocked feature: a new branch from the base branch, with the code of the old
        # branch's last commit in the working tree (the old branch is kept as agent/<id>-prev).
        $retryOf = $retryQueue[0]; $retryQueue.RemoveAt(0)
        $oldBranch = "agent/$retryOf"
        & git show-ref --verify --quiet "refs/heads/$oldBranch"
        $retryRunDir = "$((Get-State).$retryOf.note)" -replace '^.*last feedback in ', ''
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path $retryRunDir)) {
            if ($retryOf -notin $autoRetries) { throw "Can't retry ${retryOf}: no branch $oldBranch, or its last run is gone (state.json note: $retryRunDir)" }
            # Blocked on another PC, or its run folder was cleaned: this PC can't retry it by itself. It waits for the user.
            Write-Host "$retryOf can't be retried here (no branch $oldBranch, or its last run is gone)" -ForegroundColor Yellow
            continue
        }
        $retryTip = (Invoke-Git rev-parse $oldBranch).Trim()
        $base = (Invoke-Git rev-parse HEAD).Trim()
        Invoke-Git branch -f "$oldBranch-prev" $retryTip | Out-Null
        Invoke-Git branch -D $oldBranch | Out-Null
        Invoke-Git switch -q -c $oldBranch | Out-Null
        Push-AgentBranch $oldBranch
        $retryConflicts = @(Copy-RetryCode $retryTip)
        $spec = Read-Spec (Join-Path $specsDir "$retryOf.md")
    } else {
        $streak = Get-BlockedStreak (Get-State)
        if ($streak.waiting -and -not $NoStreakWait) {
            Write-Step "The last $($streak.count) features were all blocked: the loop starts nothing new until $($streak.until.ToString('MM-dd HH:mm')). Idle (exit code 5)."
            Write-Host 'See tools/agent-loop/NEEDS-USER.md. To go on now: run the loop with -NoStreakWait.' -ForegroundColor Yellow
            Update-NeedsUser @("**Waiting until $($streak.until.ToString('yyyy-MM-dd HH:mm'))**: the last $($streak.count) features were all blocked ($($streak.ids -join ', ')). When every feature fails, the cause is usually shared: read one ``final-feedback.md`` of these runs. The loop tries the next feature by itself after that time; ``-NoStreakWait`` makes it go on now.")
            Save-LoopRecord 'Loop: waiting, the last features were all blocked'
            Push-Base
            exit 5
        }
        $spec = Get-NextSpec
        if (-not $spec -and -not $NoAutoRetry) {
            $auto = Get-AutoRetry (Get-State)
            if ($auto) {
                Write-Step "Retrying the blocked feature $auto by itself (once)"
                # Marked before it starts: whatever happens to this retry, the loop does not start another.
                Set-SpecState $auto 'blocked' "$((Get-State).$auto.note)" @{ autoRetried = $true }
                Save-LoopRecord "Loop state: retrying $auto"
                $autoRetries += $auto; $retryQueue.Add($auto)
                continue
            }
        }
    }
    if (-not $spec) {
        if ($NoPlanner) { Write-Step 'No spec left. Done.'; break }
        # A script check first: is any unticked item of the TODO's priority list startable without the user?
        # Items the planner could not start before are left out until their text changes (planner-skips.json).
        $todoLines = [IO.File]::ReadAllLines($todoPath, $utf8)
        $skips = Get-LiveSkips (Read-Skips) $todoLines
        $candidates = @(Get-PlannerCandidates $todoLines $skips)
        $mode = 'list'
        if ($candidates.Count -eq 0) {
            # Nothing in the priority list: other open work, in this order, before the loop goes idle.
            $auto = $(if ($NoAutoRetry) { $null } else { Get-AutoRetry (Get-State) $true })
            if ($auto) {
                Write-Step "Nothing to start in the priority list: retrying the blocked feature $auto (once)"
                Set-SpecState $auto 'blocked' "$((Get-State).$auto.note)" @{ autoRetried = $true }
                Save-LoopRecord "Loop state: retrying $auto"
                $autoRetries += $auto; $retryQueue.Add($auto)
                continue
            }
            $openBacklog = @(Get-Content $backlogPath -ErrorAction SilentlyContinue | Where-Object { $_ -match '^- \[ \] ' }).Count
            # A planner that found nothing worth a spec in the backlog is not asked again until the file changes.
            $backlogDryPath = Join-Path $runsDir 'backlog-dry.txt'
            $backlogDry = ((Read-TextOr $backlogDryPath '') -eq (Get-TextHash (Read-TextOr $backlogPath '')))
            if (-not $NoBacklog -and $openBacklog -gt 0 -and -not $backlogDry) {
                $mode = 'backlog'
            } else {
                Write-Step 'No spec left, and nothing in TODO.md or BACKLOG.md that the loop can start without you. Idle (exit code 5).'
                Write-Host 'See tools/agent-loop/NEEDS-USER.md. run-forever looks again every hour.' -ForegroundColor Yellow
                Write-Skips $skips
                Update-NeedsUser @('**Idle**: nothing is left that the loop can start by itself. Add or untick items in the "Priority order" list of TODO.md, or answer what is listed below.')
                Save-LoopRecord 'Loop: idle, nothing left that it can start'
                Push-Base
                exit 5
            }
        }
        $offered = @($candidates | Select-Object -First 3)
        Write-Step $(if ($mode -eq 'backlog') { "Nothing to start in the priority list: Claude writes a spec from BACKLOG.md ($openBacklog open lines)" }
            else { "No spec left: Claude writes the next one (next open items: $(@($offered | ForEach-Object { $_.id }) -join ', '))" })
        $planDir = Join-Path $runsDir ("plan-" + (Get-Date -Format 'yyyyMMdd-HHmmss'))
        New-Item -ItemType Directory -Force $planDir | Out-Null
        # The planner gets the priority list, the decisions and the next three items, not the whole plan.
        $todoSource = Join-Path $planDir 'todo-extract.md'
        [IO.File]::WriteAllLines($todoSource, @(Get-PlannerExtract $todoLines $candidates 3), $utf8)
        $plannerNotes = Join-Path $planDir 'planner-notes.md'
        $prompt = New-Prompt 'planner.md' @{
            TODO = $todoSource; FULL_TODO = $todoPath; SPECS_DIR = $specsDir; REFS_DIR = $refsDir; STATE = $statePath
            BACKLOG = $backlogPath; SPEC_ISSUES = $specIssuesPath; REFACTOR = (Get-RefactorLine (Get-State)); NOTES = $plannerNotes
            MODE = $(if ($mode -eq 'backlog') { 'backlog' } else { 'the priority list' })
            EXAMPLE_SPEC = (Get-ChildItem $specsDir -Filter *.md | Sort-Object Name | Select-Object -Last 1).FullName
        } (Join-Path $planDir 'planner-prompt.md')
        $backlogBefore = Read-TextOr $backlogPath ''
        $plannerLog = Join-Path $planDir 'planner.log'
        $agent = Invoke-Claude $prompt $plannerLog ([guid]::NewGuid().ToString()) '' '' $PlannerModel $PlannerTimeoutMin
        $backlogAfter = Read-TextOr $backlogPath ''
        Invoke-Git checkout -- . | Out-Null   # the planner may only add specs/references
        $next = Get-NextSpec
        if ($next) {
            $plannerFailures = 0
            # In backlog mode the planner ticks the lines its spec takes: keep that, and only that.
            if ($mode -eq 'backlog' -and (Test-BacklogTicksOnly $backlogBefore $backlogAfter)) {
                Write-Text $backlogPath $backlogAfter
                Save-LoopRecord "Backlog: lines taken by $($next.id)"
            }
            continue
        }
        if (Test-Path $plannerNotes) {
            # It chose to write nothing: the items it was offered are skipped until their text changes.
            $plannerFailures = 0
            $notes = Read-Text $plannerNotes
            if ($mode -eq 'backlog') {
                Write-Host 'The planner found nothing in BACKLOG.md worth a spec.' -ForegroundColor Yellow
                Write-Text $backlogDryPath (Get-TextHash (Read-TextOr $backlogPath ''))
                continue
            }
            $named = @($offered | Where-Object { $notes -match "(?m)^\W*$([regex]::Escape($_.id))\b" })
            if (-not $named.Count) { $named = @($offered | Select-Object -First 1) }
            foreach ($item in $named) {
                $reason = 'the planner gave no reason'
                if ($notes -match "(?m)^\W*$([regex]::Escape($item.id))\W+(.+)$") { $reason = $Matches[1].Trim() }
                $skips[$item.id] = New-Skip $item.id $todoLines $reason
                Write-Host "The planner can't start $($item.id): $reason" -ForegroundColor Yellow
            }
            Write-Skips $skips
            Save-LoopRecord "Loop: the planner could not start $(@($named | ForEach-Object { $_.id }) -join ', ')"
            continue
        }
        # Neither a spec nor its notes: the planner's run failed.
        $outcome = Get-AgentOutcome $agent ''
        if ($outcome -eq 'quota') { Stop-OutOfQuota 'Claude (planner)' $plannerLog }
        $plannerFailures++
        if ($plannerFailures -ge 3) { Stop-OutOfQuota 'Claude (planner)' $plannerLog $null 'failed three times in a row (no spec and no notes written)' }
        Write-Host "The planner's run failed ($outcome): it runs again in a moment" -ForegroundColor Yellow
        Start-Sleep -Seconds (120 * $waitScale)
        continue
    }

    # A new spec is checked against itself before anything is built from it (only when it is not committed yet).
    if (-not $resume -and -not $retryOf) {
        Confirm-Spec $spec | Out-Null
        Invoke-Git checkout -- . | Out-Null
        $spec = Read-Spec $spec.path
        $problems = @(Get-SpecLint $spec @(Get-KnownScenarios $repo) ([IO.File]::ReadAllLines($todoPath, $utf8)) $refsDir)
        if ($problems.Count) {
            Write-Step "Spec $($spec.id) fails the lint after its check and is blocked (see spec-issues.md)"
            Add-LoopNotes $specIssuesPath 'Spec issues (for the user: the loop cannot fix a spec)' $spec @($problems | ForEach-Object { "- SPEC LINT: $_" }) | Out-Null
            Set-SpecState $spec.id 'blocked' "spec lint: $($problems -join '; ')"
            Save-LoopRecord "Loop state: $($spec.id) blocked by its spec"
            continue
        }
    }

    Write-Step "Feature $($spec.id): $($spec.title)"
    if ($resume) {
        $runDir = $resume.runDir; $branch = $resume.branch; $base = $resume.base
        $firstAttempt = [int]$resume.attempt
    } else {
        $runDir = Join-Path $runsDir ((Get-Date -Format 'yyyyMMdd-HHmmss') + "-$($spec.id)")
        New-Item -ItemType Directory -Force $runDir | Out-Null
        $branch = "agent/$($spec.id)"
        if (-not $retryOf) {
            $base = (Invoke-Git rev-parse HEAD).Trim()
            & git show-ref --verify --quiet "refs/heads/$branch"
            if ($LASTEXITCODE -eq 0) { Invoke-Git branch -D $branch | Out-Null }
            Invoke-Git switch -q -c $branch | Out-Null
            Push-AgentBranch $branch
        }
        $firstAttempt = 1
    }

    # A refactor spec changes no picture and no game number: only the code reviewer judges it.
    $reviewers = @(Get-ReviewersFor $spec.id $reviewers)
    $voteRule = Get-VoteRule $reviewers
    $feedback = 'None: this is the first attempt.'
    if ($retryOf -and -not $resume) {
        $lastDir = Get-ChildItem $retryRunDir -Directory -Filter 'attempt-*' |
            Where-Object { Test-Path (Join-Path $_.FullName 'verdict-*.json') } |
            Sort-Object { [int]($_.Name -replace '\D', '') } | Select-Object -Last 1
        $oldReviews = @()
        if ($lastDir) {
            $oldReviews = @(Get-ChildItem $lastDir.FullName -Filter 'verdict-*.json' | Sort-Object Name |
                ForEach-Object { Read-Verdict $_.FullName ($_.BaseName -replace '^verdict-', '') })
        }
        if ($retryOf -in $autoRetries -and $oldReviews.Count) {
            # The loop's own retry: first a look at the spec with what the reviewers failed, in case the spec is the cause.
            $failed = @()
            foreach ($review in $oldReviews) {
                foreach ($criterion in @($review.criteria | Where-Object { $_ -and (Get-CriterionState $_) -ne 'met' })) {
                    $failed += "$($criterion.id) ($($review.reviewer), $(Get-CriterionState $criterion)): $(Get-GateText $(if ($criterion.waiver) { $criterion.waiver } else { $criterion.evidence }))"
                }
                foreach ($issue in @($review.spec_issues | Where-Object { $_ })) { $failed += "spec issue ($($review.reviewer)): $(Get-GateText $issue)" }
            }
            if ($failed.Count) {
                $specDiff = Repair-Spec $spec $failed $runDir "before the automatic retry of a feature blocked after $MaxAttempts attempts"
                if ($specDiff) { $spec = Read-Spec $spec.path }
            }
        }
        # Every reviewer judges the retry: the code changes, so a reviewer that passed the last attempt
        # gets its own verdict back with only the changes since (Get-ReuseSection, the code diff section).
        $feedback = "This feature was blocked after its earlier attempts and is now retried. The working tree already has the code of its last attempt$(if ($lastDir) { " ($($lastDir.FullName))" }): improve that code with the reviews below, don't start over. Read the spec again in full: it may have been corrected since.`n"
        if ($retryConflicts.Count -gt 0) {
            $feedback += "`nFirst: putting that code on top of the newer base left git conflict markers (<<<<<<< ======= >>>>>>>) in $($retryConflicts -join ', '). Resolve them by keeping both sides (the base's newer changes and this feature's), then build.`n"
        }
        if ($oldReviews.Count) {
            $feedback += "`nThe reviews below were written by $(@($oldReviews | ForEach-Object { $_.reviewer }) -join ', '). Every reviewer judges the retry (one that passed before sees only your changes since): fix every valid point, and keep what was approved as it is. Don't change anything under tools/agent-loop.`n`n"
            $feedback += Get-Feedback $oldReviews $spec ([int]($lastDir.Name -replace '\D', '')) (Join-Path $lastDir.FullName 'screenshots')
        }
    }
    $accepted = $false
    # The spec as the implementer's session last read it, kept in the run folder so a stop and a
    # resume don't lose it: an edit made during the feature (by the user, or by the loop's spec repair)
    # is handed to the session's next run, which never reads the spec again by itself.
    $specSeenPath = Join-Path $runDir 'spec-seen.md'
    if (-not (Test-Path $specSeenPath)) { Write-Text $specSeenPath (Read-TextOr $spec.path '') }
    # The Claude session of the last attempt, which the next attempt continues.
    $sessionId = $(if ($resume -and $resume.sessionId) { $resume.sessionId } else { '' })
    # Attempts that ended at the build or the captures were never reviewed: up to two of them don't count.
    $extraTries = $(if ($resume -and $resume.extraTries) { [int]$resume.extraTries } else { 0 })
    $otherRunDir = $(if ($retryOf) { $retryRunDir } else { '' })
    function New-ResumeNote($kind, $stoppedBy) {
        return [pscustomobject]@{ kind = $kind; reviewers = $reviewers; specId = $spec.id; specPath = $spec.path; branch = $branch; base = $base
            runDir = $runDir; attempt = $attempt; sessionId = $sessionId; stoppedBy = $stoppedBy; date = (Get-Date -Format 's')
            extraTries = $extraTries; retryOf = $retryOf; retryRunDir = $otherRunDir
            codeHash = $(if ($kind -eq 'reviews') { Get-CodeHash $base } else { '' }) }
    }
    for ($attempt = $firstAttempt; $attempt -le $MaxAttempts + $extraTries; $attempt++) {
        # Carrying on after a stop during the reviews ($resuming): the code, build and screenshots of
        # this attempt are already there, and so are the verdicts written before the stop.
        # Carrying on after a stop during the implementer's run ($resumingClaude): its session is resumed.
        $resumingClaude = [bool]$resume -and $attempt -eq $firstAttempt -and $resume.kind -eq 'implementer'
        $resuming = [bool]$resume -and $attempt -eq $firstAttempt -and -not $resumingClaude
        Write-Step "Attempt $attempt / $($MaxAttempts + $extraTries)$(if ($resuming) { ' (carrying on with the reviews)' } elseif ($resumingClaude) { ' (carrying on with Claude''s session)' })"
        $attemptDir = Join-Path $runDir "attempt-$attempt"
        $shotsDir = Join-Path $attemptDir 'screenshots'
        New-Item -ItemType Directory -Force $shotsDir | Out-Null
        $feedbackFile = Join-Path $attemptDir 'feedback.md'
        $summaryPath = Join-Path $attemptDir 'implementer-summary.md'
        if (-not $resuming) {
            # 1. implement
            $prompt = Join-Path $attemptDir 'implementer-prompt.md'
            # The tree before the implementer's first run of this attempt: an attempt that leaves it as it was changed nothing.
            $treeBeforePath = Join-Path $attemptDir 'tree-before.txt'
            if (-not (Test-Path $treeBeforePath)) { Write-Text $treeBeforePath (Get-TreeId) }
            $specNote = ''
            $specNow = Read-TextOr $spec.path ''
            $specSeen = Read-TextOr $specSeenPath ''
            if ($specNow -and $specNow -ne $specSeen) {
                $specNote = "## The spec changed`nThe spec $($spec.path) was edited since you read it. The new text overrides what you remember: " +
                    "read it again in full before anything else, and do what it now allows or asks even where an earlier version ruled it out. " +
                    "The changed lines:`n``````diff`n$(Get-TextDiff $specSeen $specNow)`n```````n`n"
                Write-Host 'The spec changed during this feature: the change goes to the implementer' -ForegroundColor Yellow
                Write-Text $specSeenPath $specNow
            }
            $run = @{ prompt = $prompt; summary = $summaryPath; feedbackFile = $feedbackFile; stop = (New-ResumeNote 'implementer' 'claude') }
            if ($resumingClaude) {
                # Same session, same context: Claude doesn't read and redo what it already did.
                $run.sessionId = $resume.sessionId
                $run.log = Join-Path $attemptDir ("implementer-resumed-" + (Get-Date -Format 'HHmmss') + '.log')
                # The change goes in a file, not in the message: a diff holds quotes, which a command line mangles.
                $specChangeFile = Join-Path $attemptDir 'spec-change.md'
                if ($specNote) { Write-Text $specChangeFile $specNote }
                $run.message = $(if ($specNote) { "You were stopped in the middle of this task, and the spec was edited meanwhile. Read $specChangeFile first: the new text overrides what you remember. Then carry on and finish the task from $prompt, including its Finish section." } else { '' })
            } else {
                Write-Text $feedbackFile ($specNote + $feedback)
                New-Prompt 'implementer.md' @{
                    SPEC = $spec.path; REFERENCE = (Join-Path $refsDir $spec.reference); FEEDBACK = $feedbackFile
                    ATTEMPT = $attempt; MAX_ATTEMPTS = ($MaxAttempts + $extraTries); SCENARIOS = ($spec.scenarioList -join ', ')
                    SUMMARY = $summaryPath; SCRATCH = (Join-Path $attemptDir 'scratch')
                } $prompt | Out-Null
                $run.log = Join-Path $attemptDir 'implementer.log'
                $run.sessionId = ''
                if ($sessionId -and -not $FreshAttempts) {
                    # A new attempt goes on in the last attempt's session: Claude already knows the code, the
                    # spec and its own changes. Unless that session has grown big: every request then sends
                    # all it ever read (pictures included), which costs more than reading the code again
                    # and is what drops connections.
                    $megabytes = Get-SessionMegabytes $sessionId
                    if ($FreshSessionOverMB -gt 0 -and $megabytes -gt $FreshSessionOverMB) {
                        Write-Host "The last session's transcript is $megabytes MB: this attempt starts a new session" -ForegroundColor Yellow
                        Add-Content -Path $feedbackFile -Encoding UTF8 -Value "`n`nNote from the loop: an earlier session wrote the code that is in the working tree (see ``git status`` and ``git diff``; its summary: $(Join-Path $runDir "attempt-$($attempt - 1)\implementer-summary.md")). Build on it, don't start over."
                    } else {
                        $run.sessionId = $sessionId
                        $run.message = "The loop rejected attempt $($attempt - 1). This is attempt $attempt of $($MaxAttempts + $extraTries): its instructions are in $prompt (same task; the summary and scratch paths are new). " +
                            "Read the feedback in $feedbackFile first and fix every point it lists, whichever reviewer wrote it, then rebuild, capture, look at the screenshots and write the new summary. Your changes from the last attempt are still in the working tree."
                    }
                }
            }
            # The loop's notes on this feature (a spec repair, a spec check) are not committed yet: they are
            # put back from here, not from the base commit, if the implementer touches the file.
            $issuesBefore = Read-TextOr $specIssuesPath ''
            $sessionId = Invoke-Implementer $run
            if ($resumingClaude) { Remove-Item $resumePath -ErrorAction SilentlyContinue; $resume = $null }
            $head = (Invoke-Git rev-parse HEAD).Trim()
            if ($head -ne $base) { Invoke-Git reset -q --soft $base | Out-Null }
            $restored = @(Restore-LoopFiles $base @("tools/agent-loop/specs/$(Split-Path $spec.path -Leaf)", "tools/agent-loop/references/$($spec.reference)", 'tools/agent-loop/spec-issues.md'))
            if ((Read-TextOr $specIssuesPath '') -ne $issuesBefore) { Write-Text $specIssuesPath $issuesBefore; $restored += 'tools/agent-loop/spec-issues.md' }
            # The spec edited while the implementer ran (by the user or the watching session; the implementer
            # is told not to): kept, written down for the user, and the next attempt is told what changed.
            $specAfter = Read-TextOr $spec.path ''
            if ($specAfter -and $specAfter -ne $specNow) {
                Write-Host "The spec was edited during the implementer's run: noted in spec-issues.md" -ForegroundColor Yellow
                Add-LoopNotes $specIssuesPath 'Spec issues (for the user: the loop cannot fix a spec)' $spec (@("- SPEC EDITED during the implementer's run of attempt $attempt (not by the loop; if it was not you, read the change):") + @((Get-TextDiff $specNow $specAfter) -split "`n" | ForEach-Object { "      $_" })) | Out-Null
            }
            if ($restored.Count) { Write-Host "Put back loop files the implementer changed: $($restored -join ', ')" -ForegroundColor Yellow }
            # An implementer that changed nothing left nothing to build or review: one more run, told so.
            $treeBefore = Read-TextOr $treeBeforePath ''
            if ($treeBefore -and (Get-TreeId) -eq $treeBefore) {
                Write-Host 'The implementer changed no file: it runs once more' -ForegroundColor Yellow
                Remove-Item $summaryPath -ErrorAction SilentlyContinue
                $run.sessionId = $sessionId; $run.log = Join-Path $attemptDir 'implementer-again.log'
                $run.message = "The loop found no change in the working tree after your run, so there is nothing to build or review. The task in $prompt and the feedback in $feedbackFile still stand: make the changes they ask for, then write the summary. If you are sure nothing can be changed, say why at the top of the summary under **Spec problems**."
                $sessionId = Invoke-Implementer $run
                Restore-LoopFiles $base | Out-Null
                if ((Get-TreeId) -eq $treeBefore) {
                    Write-Host 'Still no change: this attempt is not built or reviewed' -ForegroundColor Yellow
                    $feedback = "Your last two runs changed no file, so nothing was built or reviewed. What the loop asked before still stands:`n`n" + $feedback
                    continue
                }
            }

            # 2. build and capture, by the script itself (the implementer's word isn't enough)
            Write-Step 'Build + screenshots'
            $buildLog = Join-Path $attemptDir 'build.log'
            $built = Invoke-Build $buildLog
            if (-not $built) {
                # A build can fail once for a passing reason (a game still holding out/agent).
                Write-Host 'Build failed; trying it once more in 30 s.' -ForegroundColor Yellow
                Start-Sleep -Seconds (30 * $waitScale)
                $built = Invoke-Build $buildLog
            }
            $failure = ''
            if (-not $built) {
                $failure = "The build failed. Its output:`n```````n$(Read-TextOr $buildLog '(the build printed nothing)')`n``````"
            } elseif (-not (Invoke-Captures $spec $shotsDir (Join-Path $attemptDir 'capture.log'))) {
                $failure = "Building worked but a capture scenario failed:`n```````n$(Read-TextOr (Join-Path $attemptDir 'capture.log') '(the capture printed nothing)')`n``````"
                $errors = Get-ChildItem $shotsDir -Filter *.err.log | ForEach-Object { "--- $($_.Name)`n" + (Get-Content $_.FullName -Tail 40 | Out-String) }
                $failure += "`n" + ($errors -join "`n")
            }
            if ($failure) {
                # Nothing was reviewed, so this doesn't use up one of the reviewed attempts (twice at most).
                if ($extraTries -lt 2) { $extraTries++; Write-Host 'This attempt was not reviewed and does not count' -ForegroundColor Yellow }
                $feedback = $failure
                continue
            }
        }   # end of the steps a resumed attempt skips

        # 3. review package
        Invoke-GitRaw add -A -N | Out-Null
        $diffPath = Join-Path $attemptDir 'changes.diff'
        # The loop's own files (spec, reference) are inputs, not part of the feature: keep them out of the diff.
        Write-Text $diffPath ((& git diff $base -- . @reviewExcludes) -join "`n")
        $shots = @(Get-ChildItem $shotsDir -Filter *.png | ForEach-Object { $_.FullName })
        $notes = Join-Path $shotsDir 'notes.txt'
        Save-ReviewedTree (Join-Path $attemptDir 'reviewed-tree.txt')
        $fence = '```'
        $scratchFiles = @(Get-ChildItem (Join-Path $attemptDir 'scratch') -Recurse -File -ErrorAction SilentlyContinue |
            Where-Object { $_.FullName -notmatch '\\small\\' } | Select-Object -First 80 | ForEach-Object { $_.FullName })
        # Reviewers get small JPEG copies of big pictures: a few multi-MB PNGs in one request stall
        # the connection for ~20 minutes and then drop it (ECONNRESET). The Read hook refuses the rest.
        $copiesDir = Join-Path $attemptDir 'review-copies'
        $reviewShots = @(Get-SmallCopies $shots $copiesDir)
        $scratchFiles = @(Get-SmallCopies $scratchFiles $copiesDir)
        $scratchList = $(if ($scratchFiles.Count) { $scratchFiles -join "`n- " } else { '(none)' })
        $shotList = ($reviewShots -join "`n- ") + $(if (@($reviewShots | Where-Object { $_ -like "$copiesDir*" }).Count) {
            "`n(Big pictures are listed as smaller JPEG copies in $copiesDir. Open those: a Read of a picture over 1 MB is refused and answers with the path of a small copy.)" } else { '' })
        Test-Pause (New-ResumeNote 'reviews' 'pause')

        # The smoke set of old scenarios (the regression gate) plays while the reviewers work: it costs
        # time, not tokens, and it almost never fails. Its result is kept, so a resumed attempt doesn't replay it.
        $smokeLog = Join-Path $attemptDir 'smoke.log'
        $smokeResultPath = Join-Path $attemptDir 'smoke-result.txt'
        $smokeRun = $null
        if (-not $NoSmoke -and -not (Test-Path $smokeResultPath)) {
            if ($SerialReviews) {
                Write-Text $smokeResultPath $(if (Invoke-Smoke (Join-Path $attemptDir 'smoke') $smokeLog) { 'ok' } else { 'failed' })
            } else {
                Write-Host 'The smoke set plays while the reviewers work'
                $smokeRun = Start-Smoke (Join-Path $attemptDir 'smoke') $smokeLog
            }
        }
        function Complete-Smoke {
            if (-not $smokeRun) { return }
            if (-not $smokeRun.WaitForExit(40 * 60 * 1000)) { & taskkill /PID $smokeRun.Id /T /F 2>&1 | Out-Null }
            $ok = ($smokeRun.HasExited -and $smokeRun.ExitCode -eq 0)
            Write-Text $smokeResultPath $(if ($ok) { 'ok' } else { 'failed' })
            Write-Host "--- smoke set: $(if ($ok) { 'passed' } else { 'FAILED' })" -ForegroundColor DarkGray
            Get-Content $smokeLog -Tail 30 -ErrorAction SilentlyContinue | Out-Host
            Set-Variable -Name smokeRun -Value $null -Scope 1
        }
        $smokeDone = (Test-Path $smokeResultPath)
        if ($SerialReviews -and $smokeDone -and (Read-TextOr $smokeResultPath '') -ne 'ok') {
            # The old order: no review of a build that fails the smoke set.
            $feedback = Get-SmokeFeedback $attemptDir
            Remove-Item $smokeResultPath
            if ($extraTries -lt 2) { $extraTries++ }
            continue
        }

        # 4. the reviews: every reviewer that has no verdict yet, at the same time
        $requests = @{}
        foreach ($reviewer in $reviewers) {
            # The code reviewer (claude-code) gets the diff in its prompt (no read rounds for it).
            # After an earlier review of this feature it gets that verdict and only the changes since.
            $previousCode = $(if ($reviewer -eq 'claude-code') { Find-PreviousVerdict $reviewer $runDir $attempt $otherRunDir } else { '' })
            $previousTree = $(if ($previousCode) { Read-TextOr (Join-Path (Split-Path $previousCode) 'reviewed-tree.txt') '' } else { '' })
            if ($reviewer -ne 'claude-code') {
                $diffSection = ''
            } elseif ($previousCode -and $previousTree) {
                $diffSection = "## Changes since your last review`n" +
                    "The whole diff from the base is in $diffPath : open it only for context these changes don't give.`n`n" +
                    "${fence}diff`n$(Get-ReviewDiff $previousTree)`n$fence`n"
            } else {
                $diffSection = "## The code changes (the whole diff from the base, also in $diffPath)`n${fence}diff`n$(Get-ReviewDiff $base)`n$fence`n"
            }
            $previousSection = ''
            if ($previousCode) {
                $previousSection = "## Your review of the previous attempt`n" +
                    "You reviewed an earlier attempt of this feature; your verdict is below, and Claude has changed the code since. " +
                    "First check each bug and unmet criterion of that verdict: fixed or not, with evidence. Then review the changes since that review" +
                    $(if ($previousTree) { ' (below)' } else { ' (the whole diff is below: the code you saw then was not kept)' }) +
                    " hunk by hunk, as in steps 2 to 7. A criterion you found met before, whose code and notes these changes don't touch, stays met: " +
                    "say so in its evidence instead of checking it again. Don't re-read files you checked before unless the changes touch them.`n`n" +
                    "${fence}json`n$(Read-TextOr $previousCode '{}')`n$fence`n"
            }
            $verdictPath = Join-Path $attemptDir "verdict-$reviewer.json"
            $request = [pscustomobject]@{
                id = "$($spec.id)-attempt-$attempt-$reviewer"; reviewer = $reviewer; attemptDir = $attemptDir
                spec = $spec.path; reference = (Join-Path $refsDir $spec.reference); diff = $diffPath
                summary = $summaryPath; screenshots = $shots
                notes = $(if (Test-Path $notes) { $notes } else { '' }); verdict = $verdictPath
                minFidelity = $spec.min_fidelity; prompt = ''; network = 0; errors = 0
            }
            $request.prompt = New-Prompt "reviewer-$reviewer.md" @{
                CHARTER = $charter; VOTE = $voteRule
                SCREENSHOT_NAMES = (($shots | ForEach-Object { Split-Path $_ -Leaf }) -join ', ')
                REVIEWER = $reviewer; SPEC = $request.spec; REFERENCE = $request.reference; DIFF = $diffPath
                SUMMARY = $request.summary; SCREENSHOTS = $shotList; NOTES = $request.notes
                VERDICT = $verdictPath; MIN_FIDELITY = $spec.min_fidelity
                SPEC_TEXT = (Read-TextOr $request.spec '(missing)'); REFERENCE_TEXT = (Read-TextOr $request.reference '(no reference file)')
                SUMMARY_TEXT = (Read-TextOr $request.summary '(the implementer wrote no summary)')
                NOTES_TEXT = (Read-TextOr $request.notes '(no notes.txt: the capture logged nothing)')
                PREVIOUS_REVIEW = $previousSection; DIFF_SECTION = $diffSection
                SCRATCH_FILES = $scratchList
                PREVIOUS_OWN = $(if ($reviewer -in 'claude-data', 'claude-look') {
                    Get-ReuseSection $reviewer $runDir $attempt $otherRunDir $shots $attemptDir } else { '' })
                DATA_CHECK = $(if ($reviewer -in 'claude-code', 'claude-data') {
                    'Look rows up in the extracted tables listed in GAME_DATA.md (read-only) with `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]` (e.g. `lookup.py mods Id==MonsterRare2`). Don''t use `--dump`: it writes files.'
                } else {
                    'Don''t run any: in this session they are refused, and a refused command ends your review without a verdict. claude-data checks the numbers in the game data; for a number you can see on screen, compare it with the value the reference file gives.'
                })
            } (Join-Path $attemptDir "reviewer-$reviewer-prompt.md")
            $requests[$reviewer] = $request
        }
        $fingerprint = Get-TreeFingerprint
        $pending = @($reviewers | Where-Object { -not (Test-Path $requests[$_].verdict) })
        foreach ($reviewer in @($reviewers | Where-Object { $_ -notin $pending })) { Write-Host "$reviewer reviewed this attempt before the stop: its verdict is kept" }
        $reviewedNow = @($pending)
        # No verdict is never a judgement of the code: the tool ran out of usage or broke. A dropped
        # connection or a time limit gets up to 4 more runs, a few minutes apart; any other error gets one
        # more run (with -SkipBrokenReviewers; without it, none). Then the loop stops with resume.json, and
        # the next run carries on with the reviews that are missing.
        $networkWaits = @(60, 180, 300, 600)
        while ($pending.Count) {
            Write-Step "Review: $($pending -join ', ')"
            $agents = @()
            foreach ($reviewer in $pending) {
                $agent = Start-ClaudeReview $requests[$reviewer]
                if ($SerialReviews) { Wait-Agents @($agent) $ReviewTimeoutMin $IdleMin }
                $agents += $agent
            }
            Wait-Agents $agents $ReviewTimeoutMin $IdleMin
            $again = @(); $wait = 0; $stopFor = $null
            foreach ($agent in $agents) {
                $request = $requests[$agent.Name]
                $outcome = Get-AgentOutcome $agent $request.verdict
                if ($outcome -eq 'ok') { continue }
                Copy-Item $agent.Log "$($agent.Log).try-$($request.network + $request.errors + 1)" -ErrorAction SilentlyContinue
                if ($outcome -eq 'quota') { $stopFor = @($agent, 'is out of usage'); continue }
                if (-not $SkipBrokenReviewers) { $stopFor = @($agent, 'stopped without writing a verdict (an error: see the end of its log)'); continue }
                if ($outcome -eq 'network' -and $request.network -lt $networkWaits.Count) {
                    Write-Host "$($agent.Name) lost its connection (or ran over its time limit): it runs again in $($networkWaits[$request.network]) s" -ForegroundColor Yellow
                    $wait = [Math]::Max($wait, $networkWaits[$request.network]); $request.network++; $again += $agent.Name
                } elseif ($outcome -eq 'error' -and $request.errors -lt 1) {
                    Write-Host "$($agent.Name) wrote no verdict (an error): it runs once more" -ForegroundColor Yellow
                    $request.errors++; $again += $agent.Name
                } else {
                    $stopFor = @($agent, $(if ($outcome -eq 'network') { "lost its connection $($request.network + 1) times in a row" } else { 'stopped twice without writing a verdict (an error: see the end of its log)' }))
                }
            }
            if ($stopFor) {
                Complete-Smoke
                Stop-OutOfQuota $stopFor[0].Name $stopFor[0].Log (New-ResumeNote 'reviews' $stopFor[0].Name) $stopFor[1]
            }
            if ($again.Count -and $wait) { Start-Sleep -Seconds ($wait * $waitScale) }
            $pending = @($again)
        }
        Complete-Smoke
        $smokeOk = ($NoSmoke -or (Read-TextOr $smokeResultPath '') -eq 'ok')
        $changedByReview = ((Get-TreeFingerprint) -ne $fingerprint)
        if ($changedByReview) { Write-Host 'A reviewer modified the working tree; see git diff' -ForegroundColor Red }
        $reviews = @()
        foreach ($reviewer in $reviewers) {
            $verdict = Read-Verdict $requests[$reviewer].verdict $reviewer
            if ($changedByReview -and $reviewer -in $reviewedNow) {
                $verdict.verdict = 'fail'
                $verdict.bugs = @($verdict.bugs) + "Files in the repository changed during the reviews (reviewers must only write their verdict). Review discarded."
            }
            $reviews += $verdict
            Write-Host ("{0}: {1}, fidelity {2}/10, {3} bug(s)" -f $reviewer, $verdict.verdict, $verdict.fidelity, @($verdict.bugs | Where-Object { $_ }).Count)
        }

        if ($resuming) { Remove-Item $resumePath -ErrorAction SilentlyContinue; $resume = $null }

        # 5. decide: unanimous, every reviewer has to pass the feature, and the smoke set must have passed
        $passed = @($reviews | Where-Object { Test-Pass $_ $spec })
        Write-Host "Vote: $($passed.Count) of $($reviewers.Count) pass (all needed)$(if (-not $smokeOk) { '; the smoke set FAILED' })" -ForegroundColor Cyan
        if ($passed.Count -eq $reviewers.Count -and $smokeOk) { $accepted = $true; break }
        $feedback = ''
        if (-not $smokeOk) { $feedback = (Get-SmokeFeedback $attemptDir) + "`n`n" }
        if ($passed.Count -ne $reviewers.Count) { $feedback += Get-Feedback $reviews $spec $attempt $shotsDir }
        else { $feedback += 'Every reviewer passed this attempt: keep what they passed as it is, and fix only what broke the old scenario.' }
        if ($attempt -lt $MaxAttempts + $extraTries) {
            # A criterion two reviewers call impossible as written: the spec is repaired before the next
            # attempt (once per feature) instead of sending the implementer against it again.
            $faults = @(Get-SpecFaults $reviews)
            $repairedMark = Join-Path $runDir 'spec-repaired.txt'
            if ($faults.Count -and -not (Test-Path $repairedMark)) {
                Write-Step "The reviewers say $(@($faults | ForEach-Object { $_.id }) -join ', ') cannot be met as written: repairing the spec"
                Write-Text $repairedMark (Get-Date -Format 's')
                $lines = @($faults | ForEach-Object { "$($_.id): " + ($_.notes -join ' || ') })
                if (Repair-Spec $spec $lines $attemptDir "after attempt $attempt, criteria the reviewers found impossible as written" (New-ResumeNote 'reviews' 'spec repair')) {
                    $spec = Read-Spec $spec.path   # the next attempt's feedback starts with the changed lines
                }
            }
            # Paused here, the resumed run finds every verdict of this attempt and goes on to the next one.
            Test-Pause (New-ResumeNote 'reviews' 'pause')
        }
    }

    # 6. commit or park
    if ($accepted) {
        # What the reviewers found that didn't fail the feature goes to tracked files, with the feature:
        # BACKLOG.md (fixes, differences from the game) is read by the planner; spec-issues.md
        # (waived criteria, spec problems) is for the user.
        Add-LoopNotes $backlogPath 'Backlog (findings of accepted features that did not fail them; the planner reads this)' $spec @(Get-BacklogLines $spec $reviews) | Out-Null
        Add-LoopNotes $specIssuesPath 'Spec issues (for the user: the loop cannot fix a spec)' $spec @(Get-SpecIssueLines $spec $reviews) | Out-Null
    }
    Invoke-GitRaw add -A | Out-Null
    if ($accepted) {
        $message = $spec.title
        Assert-CleanMessage $message
        Invoke-Git commit -q -m $message | Out-Null
        Invoke-Git switch -q $BaseBranch | Out-Null
        Invoke-Git merge -q --ff-only $branch | Out-Null
        # -D: the branch is merged (fast-forward above); its remote copy may be older, which -d refuses.
        Invoke-Git branch -q -D $branch | Out-Null
        Update-Todo $spec
        Set-SpecState $spec.id 'done' "accepted on attempt $attempt"
        Save-LoopRecord "TODO: $($spec.title)"
        Push-Base
        Remove-RemoteAgentBranch $branch
        Write-Step "ACCEPTED: $($spec.title)"
        $featuresDone++
    } else {
        $message = "WIP (rejected): $($spec.title)"
        Assert-CleanMessage $message
        if (& git status --porcelain) { Invoke-Git commit -q -m $message | Out-Null }
        Push-AgentBranch $branch
        Invoke-Git switch -q $BaseBranch | Out-Null
        # A feature blocked again on a retry is not retried by the loop a second time: it waits for the user.
        Set-SpecState $spec.id 'blocked' "rejected $MaxAttempts times; work kept on branch $branch; last feedback in $runDir" @{ autoRetried = [bool]$retryOf }
        Save-LoopRecord "Loop state: $($spec.id) blocked"
        Push-Base
        Write-Step "BLOCKED: $($spec.title) (kept on $branch). $(if ($retryOf) { 'It waits for you (NEEDS-USER.md).' } else { 'The loop retries it once, later.' }) Moving on."
    }
    $resume = $null
}
