# Agent loop: builds the game one feature at a time.
#
#   for each spec in specs/ that isn't done or blocked (state.json):
#     branch agent/<id> from the test branch (never master)
#     repeat up to -MaxAttempts:
#       Claude (fresh session) implements the spec        -> prompts/implementer.md
#       the script builds and runs every capture scenario  -> screenshots + notes
#       three Claude reviewer sessions (the default -Panel), each a specialist, each on its own:
#         claude-code  engineering: correctness, defects, scope, performance -> prompts/reviewer-claude-code.md
#         claude-data  PoE 1 content and numbers vs the game tables          -> prompts/reviewer-claude-data.md
#         claude-look  the screenshots vs real gameplay pictures              -> prompts/reviewer-claude-look.md
#       (the older reviewers antigravity, copilot, deepseek, claude can still be put in -Panel;
#        all get the shared rules of prompts/reviewer-charter.md)
#       all reviewers pass (unanimous)
#                  -> commit, fast-forward the test branch, tick the loop's TODO.md copy there
#       otherwise  -> their findings go back to Claude for the next attempt, DeepSeek's
#                     instructions for matching the real game first
#       (without DEEPSEEK_API_KEY, or with -NoDeepSeek, both other reviewers must pass)
#     still failing -> WIP commit kept on the branch, spec marked blocked
#   no spec left -> Claude writes the next one from TODO.md (prompts/planner.md)
#
# Usage (from the repo root):
#   powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/run-loop.ps1
#   ... -MaxFeatures 1                  stop after one feature
#   ... -Panel claude-code,claude-data,claude-look   the reviewers (the default); others: antigravity, copilot, deepseek, claude
#   ... -AntigravityMode session        hand reviews to an open Antigravity session instead of the agy CLI
#   ... -AntigravityMode gemini-cli     use the gemini CLI instead
#   ... -DeepSeekModel <id>              DeepSeek model (default deepseek-flash, which takes images)
#   ... -NoDeepSeek                     review with Antigravity and Copilot only
#   ... -NoAntigravity                  review without Antigravity
#   ... -NoClaudeReview                 review without the Claude reviewer (a Sonnet session)
#   ... -ReviewerModel sonnet           the Claude reviewer's model
#   ... -SkipBrokenReviewers            unattended runs: Copilot or DeepSeek out of usage is left out of the
#                                     votes for the rest of the run; a reviewer that errors twice is left
#                                     out of that feature (Claude out of usage still stops: run-forever.ps1 waits)
#   ... -NoPlanner                    stop when the specs run out instead of writing new ones
#   ... -PlannerModel opus            write specs with Opus instead of Sonnet
#   ... -FreshAttempts                each attempt in a new Claude session (default: an attempt
#                                     continues the last one's session, which saves Claude usage)
#   ... -Push                           push the test branch after each accepted feature
#   ... -BaseBranch main                the branch the loop works on (master is refused)
#   ... -Retry 002-minimap,003-x        retry blocked features first: Claude starts from the code of
#                                     their last attempt and the reviews it got, with fresh attempts
#                                     (a reviewer that passed the last attempt isn't called again)
#   ... -ContextWindow 400000           Claude's context cap in tokens (auto-compacts past it; 0 = model default)
param(
    [int]$MaxFeatures = 0,
    [int]$MaxAttempts = 3,
    [ValidateSet('agy', 'session', 'gemini-cli')][string]$AntigravityMode = 'agy',
    [string]$AntigravityModel = 'gemini-3.8-flash-high',
    [int]$ReviewTimeoutMin = 45,
    [string]$ImplementerModel = 'opus',
    [string]$PlannerModel = 'sonnet',   # writing a spec is lighter work: Sonnet saves Claude usage
    [switch]$FreshAttempts,   # each attempt in a new Claude session instead of continuing the last one
    [string]$CopilotModel = '',
    [string]$GeminiModel = '',
    [string]$DeepSeekModel = 'deepseek-flash',   # the DeepSeek model that takes images
    [switch]$NoDeepSeek,
    [switch]$NoAntigravity,   # review without Antigravity (e.g. while it is out of quota)
    [switch]$NoClaudeReview,  # review without the Claude reviewer
    [switch]$SkipBrokenReviewers,   # a reviewer out of usage (Copilot, DeepSeek) is left out instead of stopping the loop
    [string]$ReviewerModel = 'sonnet',   # the Claude reviewers' model: cheaper than the implementer's
    [string[]]$Panel = @('claude-code', 'claude-data', 'claude-look'),   # the reviewers; all must pass
    [switch]$NoPlanner,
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
$queueDir = Join-Path $loop 'queue\antigravity'
$statePath = Join-Path $loop 'state.json'
$resumePath = Join-Path $runsDir 'resume.json'    # where to carry on after a reviewer ran out of usage
$stoppedPath = Join-Path $runsDir 'STOPPED.txt'   # why the last run stopped, if it ran out of usage
$pausePath = Join-Path $runsDir 'PAUSE'            # pause-loop.ps1 drops it: the loop stops at its next safe point
$todoPath = Join-Path $repo 'TODO.md'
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

# A CLI that ran out of its plan's usage prints a message and quits without doing the work.
# That isn't a failed attempt, so the loop stops instead of burning attempts on it.
$quotaPatterns = @("hit your .*limit", 'usage limit', 'rate limit', 'quota', 'out of credits',
    'insufficient (credits|balance)', 'exceeded your', 'resource.?exhausted')
function Test-OutOfQuota($logFile) {
    if (-not (Test-Path $logFile)) { return $false }
    return [bool](Select-String -Path $logFile -Quiet -Pattern $quotaPatterns)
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
            $next = "Claude's unfinished code is kept, uncommitted, on $branch. When the limit resets, run the loop again with the same command: Claude's session is resumed where it stopped (attempt $($resume.attempt))."
        } else {
            $next = "Claude's code is kept, uncommitted, on $branch. When the limit resets, run the loop again with the same command: it only runs the reviews that are missing (attempt $($resume.attempt)), Claude doesn't write the code again."
        }
    } else {
        $next = "Nothing to keep. When the limit resets, run 'git checkout -- .' if 'git status' shows changes, then run the loop again."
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

function Set-SpecState($id, $status, $note) {
    $state = Get-State
    $entry = [pscustomobject]@{ status = $status; note = $note; date = (Get-Date -Format 's') }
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
    if (-not $spec.min_fidelity) { $spec.min_fidelity = '7' }
    return $spec
}

function Get-NextSpec {
    $state = Get-State
    foreach ($file in (Get-ChildItem $specsDir -Filter *.md | Sort-Object Name)) {
        $spec = Read-Spec $file.FullName
        $entry = $state.($spec.id)
        if ($spec.status -eq 'skip') { continue }
        if ($entry -and ($entry.status -eq 'done' -or $entry.status -eq 'blocked')) { continue }
        return $spec
    }
    return $null
}

# Fills {{NAME}} placeholders of a prompt template and writes the result to $outPath.
# git's text output with its stderr warnings left out (they would end up in the diff).
function Get-GitText {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try { return ((& git @args 2>$null) -join "`n") } finally { $ErrorActionPreference = $previous }
}

# Copilot's diff: code in full; a big file that isn't code (a data table, generated text) as one
# line, which Copilot opens if it needs the content. Binary files are one line already.
function Get-ReviewDiff($from) {
    $files = @((Get-GitText diff --name-only $from -- . ':(exclude)tools/agent-loop') -split "`n" | Where-Object { $_ })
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
    if ($tree -match '^[0-9a-f]{40}$') { Write-Text $path $tree }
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

# What a Claude specialist (claude-data, claude-look, claude) gets from its own verdict on the last attempt, or,
# on its first review of the feature, the research another reviewer already did on it: it reuses it instead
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
    $sources = $(if ($reviewer -eq 'claude-data') { 'copilot', 'claude' } else { 'deepseek', 'antigravity', 'claude' })
    $keep = $(if ($reviewer -eq 'claude-data') { 'data_checked', 'references_used', 'differences_from_game' } else { 'inspected', 'references_used', 'differences_from_game', 'region_comparison' })
    foreach ($source in $sources) {
        $found = Find-PreviousVerdict $source $runDir ($attempt + 1) $otherRunDir
        if (-not $found) { continue }
        try { $old = Read-Text $found | ConvertFrom-Json } catch { continue }
        $notes = [ordered]@{}
        foreach ($key in $keep) { if ($old.$key) { $notes[$key] = $old.$key } }
        if ($notes.Count -eq 0) { continue }
        $json = ($notes | ConvertTo-Json -Depth 6 -Compress)
        if ($json.Length -gt 20000) { $json = $json.Substring(0, 20000) + "`n... (cut)" }
        return "## Research already done on this feature (by the $source reviewer, an earlier attempt)`n" +
            "Its notes on the real game are below. Reuse them: don't search, fetch or look up again what they already cover, " +
            "and judge this build yourself (its verdict on the code isn't yours).`n`n${fence}json`n$json`n$fence"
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
    'Bash(powershell -NoProfile -ExecutionPolicy Bypass -File tools/agent-loop/remove-files.ps1:*)')
# remove-files.ps1 is the only way to delete: repo files only, never .git, tools/agent-loop or poe-extract.
foreach ($script in 'build.ps1', 'capture.ps1', 'remove-files.ps1') {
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
            foreach ($script in Get-ChildItem (Join-Path $extractDir 'scripts') -Filter *.py) {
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
function Invoke-Claude($promptFile, $logFile, $sessionId = '', $resumeId = '', $message = '', $model = $ImplementerModel) {
    if ($resumeId) {
        if (-not $message) {
            $message = "Your usage limit stopped you in the middle of this task. It has reset: carry on from where you stopped and finish the task from $promptFile, including its Finish section. The files you changed are as you left them; you don't need to read again what you already read."
        }
        $cliArgs = @('-p', $message, '--resume', $resumeId)
    } else {
        $cliArgs = @('-p', "Read the file $promptFile and follow its instructions exactly.")
        if ($sessionId) { $cliArgs += @('--session-id', $sessionId) }
    }
    $cliArgs += @('--model', $model, '--add-dir', $extractDir)
    if ($Unattended) {
        $cliArgs += '--dangerously-skip-permissions'
    } else {
        $cliArgs += @('--permission-mode', 'acceptEdits', '--allowedTools', ($implementerTools -join ','),
            '--disallowedTools', ($deniedTools -join ','))
    }
    Invoke-Native 'claude' $cliArgs $logFile
}

function Invoke-Build($logFile) {
    Invoke-Native 'powershell' @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path $loop 'build.ps1')) $logFile
    return ($LASTEXITCODE -eq 0)
}

function Invoke-Captures($spec, $shotsDir, $logFile) {
    $ok = $true
    foreach ($scenario in $spec.scenarioList) {
        Invoke-Native 'powershell' @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', (Join-Path $loop 'capture.ps1'),
            '-Scenario', $scenario, '-OutDir', $shotsDir) $logFile -Append
        if ($LASTEXITCODE -ne 0) { $ok = $false }
    }
    return $ok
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

# A verdict list entry as one line of text (reviewers write strings, sometimes objects).
function Format-Item($item) {
    if ($null -eq $item) { return '' }
    if ($item -is [string]) { return $item }
    return ($item | ConvertTo-Json -Depth 4 -Compress)
}

function Test-Pass($verdict, $spec) {
    return ($verdict.verdict -eq 'pass') -and ([double]$verdict.fidelity -ge [double]$spec.min_fidelity) -and
           (@($verdict.bugs | Where-Object { $_ }).Count -eq 0)
}

function Get-TreeFingerprint {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'   # git's line-ending warnings on stderr are only noise here
    try { $text = (@(& git status --porcelain 2>$null) + @(& git diff 2>$null)) -join "`n" }
    finally { $ErrorActionPreference = $previous }
    return $text.GetHashCode()
}

# The Antigravity CLI. Its installer adds it to PATH, but shells opened before that don't see it.
function Get-Agy {
    $command = Get-Command agy -ErrorAction SilentlyContinue
    if ($command) { return $command.Source }
    $path = Join-Path $env:LOCALAPPDATA 'agy\bin\agy.exe'
    if (Test-Path $path) { return $path }
    return $null
}

function Invoke-AntigravityReview($request, $verdictPath) {
    if ($AntigravityMode -eq 'agy') {
        # Headless: file edits are auto-approved (it writes only the verdict; the loop checks
        # the tree). Terminal commands are refused: agy's print mode denies anything that
        # needs a confirmation, and its allow rules (settings permissions.allow) aren't
        # applied there (tested with agy 1.5.11), so the prompt tells it not to run any.
        $cliArgs = @('-p', "Read the file $($request.prompt) and follow its instructions exactly.",
                  '--model', $AntigravityModel, '--add-dir', $repo, '--mode', 'accept-edits',
                  # specs and references name files of our extraction folder; reading a file
                  # outside the added folders is refused headless, and that ends the review
                  '--add-dir', 'C:\Projects\poe-extract',
                  '--print-timeout', "$($ReviewTimeoutMin)m")
        Invoke-Native (Get-Agy) $cliArgs (Join-Path $request.attemptDir 'antigravity.log')
        return
    }
    if ($AntigravityMode -eq 'gemini-cli') {
        $cliArgs = @('-p', "Read the file $($request.prompt) and follow its instructions exactly.", '--yolo')
        if ($GeminiModel) { $cliArgs += @('-m', $GeminiModel) }
        Invoke-Native 'gemini' $cliArgs (Join-Path $request.attemptDir 'antigravity.log')
        return
    }
    # Session mode: drop the request in the queue; the Antigravity session picks it up with
    # antigravity-wait.ps1, reviews, and writes the verdict file.
    New-Item -ItemType Directory -Force $queueDir | Out-Null
    $queueFile = Join-Path $queueDir "$($request.id).json"
    Write-Text $queueFile ($request | ConvertTo-Json -Depth 5)
    Write-Host "Waiting for the Antigravity session (request $queueFile, up to $ReviewTimeoutMin min)..." -ForegroundColor Yellow
    $deadline = (Get-Date).AddMinutes($ReviewTimeoutMin)
    while (-not (Test-Path $verdictPath) -and (Get-Date) -lt $deadline) { Start-Sleep -Seconds 5 }
    Start-Sleep -Seconds 2   # let the writer finish the file
    Remove-Item $queueFile -ErrorAction SilentlyContinue
}

function Invoke-CopilotReview($request) {
    # Writing files (its verdict) and read-only commands only; the loop checks the tree.
    $cliArgs = @('-p', "Read the file $($request.prompt) and follow its instructions exactly.",
              '--add-dir', $repo, '--allow-tool', 'write',
              '--allow-tool', 'shell(git status:*)', '--allow-tool', 'shell(git diff:*)',
              '--allow-tool', 'shell(git log:*)', '--allow-tool', 'shell(git show:*)',
              '--allow-tool', 'shell(python -X utf8 C:/Projects/poe-extract/scripts/lookup.py:*)',
              '--deny-tool', 'shell(git push)', '--deny-tool', 'shell(git commit)')
    # No screenshots attached: DeepSeek judges the look, and every attached picture is sent again on each of
    # Copilot's tool rounds. The prompt lists their paths, so it opens one only when it needs to.
    if ($CopilotModel) { $cliArgs += @('--model', $CopilotModel) }
    Invoke-Native 'copilot' $cliArgs (Join-Path $request.attemptDir 'copilot.log')
    if (-not (Test-Path $request.verdict)) { Save-VerdictFromLog (Join-Path $request.attemptDir 'copilot.log') $request.verdict 'copilot' }
}

# A reviewer sometimes prints its verdict JSON in its answer instead of writing the file. The review
# is done and paid for, so the verdict is taken from the log rather than running the review again.
function Save-VerdictFromLog($logFile, $verdictPath, $reviewer) {
    if (-not (Test-Path $logFile)) { return }
    $text = (Get-Content $logFile -Raw -ErrorAction SilentlyContinue) -replace "`0", ''
    if (-not $text) { return }
    # The last complete JSON object with a verdict and criteria (it may lack the "reviewer" field).
    $pos = $text.Length
    while ($pos -gt 0 -and ($pos = $text.LastIndexOf('{', $pos - 1)) -ge 0) {
        $end = Find-JsonEnd $text $pos
        if ($end -gt $pos) {
            try { $json = $text.Substring($pos, $end - $pos + 1) | ConvertFrom-Json -ErrorAction Stop } catch { $json = $null }
            if ($json -and $json.verdict -and $null -ne $json.criteria) {
                $json | Add-Member -NotePropertyName reviewer -NotePropertyValue $reviewer -Force
                Write-Text $verdictPath ($json | ConvertTo-Json -Depth 8)
                Write-Host "$reviewer printed its verdict instead of writing it: taken from its log" -ForegroundColor Yellow
                return
            }
        }
    }
}

# Index of the brace that closes the JSON object starting at $start (strings skipped), or -1.
function Find-JsonEnd($text, $start) {
    $depth = 0; $inString = $false; $escape = $false
    for ($i = $start; $i -lt $text.Length; $i++) {
        $c = $text[$i]
        if ($inString) {
            if ($escape) { $escape = $false } elseif ($c -eq '') { $escape = $true } elseif ($c -eq '"') { $inString = $false }
            continue
        }
        if ($c -eq '"') { $inString = $true } elseif ($c -eq '{') { $depth++ } elseif ($c -eq '}') { $depth--; if ($depth -eq 0) { return $i } }
    }
    return -1
}

function Invoke-Review($reviewer, $request, $verdictPath) {
    switch ($reviewer) {
        'antigravity' { Invoke-AntigravityReview $request $verdictPath }
        'copilot' { Invoke-CopilotReview $request }
        { $_ -like 'claude*' } { Invoke-ClaudeReview $request }
        'deepseek' { Invoke-DeepSeekReview $request }
    }
}

# The Claude reviewer: a Sonnet session (Claude usage, not credits) that judges the spec on the
# screenshots and the content against the real game. Read-only tools and lookup.py; it writes only
# its verdict, and the loop's tree check throws the review away if it changes anything else.
# Web pages and pictures go through web-cache.py (runs/.web-cache, shared with DeepSeek): what any review
# fetched once is read from disk afterwards. WebFetch is refused: it isn't cached between sessions.
function Invoke-ClaudeReview($request) {
    $tools = @('Read', 'Glob', 'Grep', 'Write', 'WebSearch') + @($implementerTools | Where-Object { $_ -match 'lookup\.py' })
    foreach ($shell in 'Bash', 'PowerShell') {
        foreach ($script in 'web-cache.py', 'video-frames.py') {
            foreach ($form in "tools/agent-loop/$script", "$loop/$script".Replace('\', '/')) { $tools += "${shell}(python -X utf8 ${form}:*)" }
        }
    }
    $cliArgs = @('-p', "Read the file $($request.prompt) and follow its instructions exactly.", '--model', $ReviewerModel,
        '--permission-mode', 'acceptEdits', '--allowedTools', ($tools -join ','),
        '--disallowedTools', ((@('Edit', 'NotebookEdit', 'WebFetch') + $deniedTools) -join ','))
    Invoke-Native 'claude' $cliArgs (Join-Path $request.attemptDir "$($request.reviewer).log")
}

# On automatic model selection Copilot can't name its model in the verdict ("Auto mode"),
# but its log says which one it picked: "Copilot Fusion selected GPT-5.6 Luna because ...".
# The name goes into the verdict file too, so the run's record shows it.
function Set-CopilotModel($verdict, $logFile, $verdictPath) {
    if (-not (Test-Path $logFile) -or -not (Test-Path $verdictPath)) { return }
    $line = Select-String -Path $logFile -Pattern 'selected (.+?) because' | Select-Object -First 1
    if (-not $line) { return }
    $picked = $line.Matches[0].Groups[1].Value
    if (-not $verdict.model -or $verdict.model -match '(?i)auto|unknown') {
        $verdict | Add-Member -NotePropertyName model -NotePropertyValue "$picked (automatic selection)" -Force
        Write-Text $verdictPath ($verdict | ConvertTo-Json -Depth 8)
    }
}

# DeepSeek has no CLI: deepseek-review.py calls its API with the screenshots attached and
# read-only tools (web search, web pages and pictures, zoom into a screenshot, read a repo
# file), and writes the verdict the model returns. It reviews the look and the gameplay;
# Copilot checks the numbers against the game data.
function Invoke-DeepSeekReview($request) {
    $cliArgs = @('-X', 'utf8', (Join-Path $loop 'deepseek-review.py'), '--prompt', $request.prompt,
              '--verdict', $request.verdict, '--repo', $repo, '--model', $DeepSeekModel,
              '--timeout-min', $ReviewTimeoutMin)
    if ($request.previousDeepseek) { $cliArgs += @('--previous', $request.previousDeepseek) }
    $cliArgs += @('--inline', $request.spec, $request.reference, $request.summary)
    if ($request.notes) { $cliArgs += $request.notes }
    if (@($request.screenshots).Count -gt 0) { $cliArgs += @('--shots') + @($request.screenshots) }
    Invoke-Native 'python' $cliArgs (Join-Path $request.attemptDir 'deepseek.log')
}

# TODO.md is ignored on master. On the test branch the loop keeps its own tracked copy,
# started from the todo branch, so what it ticks never reaches the real TODO.
function Initialize-LoopTodo {
    if (& git ls-files TODO.md) { return }
    $source = 'origin/todo'
    Invoke-GitRaw rev-parse --verify --quiet "${source}:TODO.md" | Out-Null
    if ($LASTEXITCODE -ne 0) { $source = 'todo' }
    $text = (& git show "${source}:TODO.md") -join "`n"
    if ($LASTEXITCODE -ne 0 -or -not $text) { throw "No TODO.md on the todo branch to start the loop's copy from" }
    Write-Text $todoPath ($text + "`n")
    Invoke-Git add -f TODO.md | Out-Null
    Invoke-Git commit -q -m "TODO copy for the test branch" | Out-Null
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
    Invoke-Git add -f TODO.md | Out-Null
    Invoke-Git commit -q -m "TODO: $($spec.title)" | Out-Null
}

function Assert-CleanMessage($message) {
    if ($message -match '(?i)co-authored-by|generated with|claude|anthropic|copilot|gemini|antigravity') {
        throw "Commit message mentions an AI tool, refusing to commit: $message"
    }
}

# ---------------------------------------------------------------- checks

$known = 'claude-code', 'claude-data', 'claude-look', 'claude', 'antigravity', 'copilot', 'deepseek'
$Panel = @($Panel | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim() } | Where-Object { $_ })
foreach ($name in $Panel) {
    if ($name -notin $known) { throw "Unknown reviewer '$name' in -Panel (known: $($known -join ', '))" }
    if (-not (Test-Path (Join-Path $promptsDir "reviewer-$name.md"))) { throw "prompts/reviewer-$name.md is missing" }
}
$reviewers = @($Panel | Where-Object {
    -not (($_ -eq 'antigravity' -and $NoAntigravity) -or ($_ -eq 'claude' -and $NoClaudeReview) -or ($_ -eq 'deepseek' -and $NoDeepSeek)) })
foreach ($tool in @('git', 'java', 'javac', 'claude') + @(if ('copilot' -in $reviewers) { 'copilot' })) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "$tool not found on PATH" }
}
if ('antigravity' -in $reviewers -and $AntigravityMode -eq 'agy' -and -not (Get-Agy)) { throw 'agy (Antigravity CLI) not found' }
if ('antigravity' -in $reviewers -and $AntigravityMode -eq 'gemini-cli' -and -not (Get-Command gemini -ErrorAction SilentlyContinue)) {
    throw 'gemini not found on PATH'
}
if ('deepseek' -in $reviewers) {
    if (-not $env:DEEPSEEK_API_KEY) {
        Write-Host 'DEEPSEEK_API_KEY is not set: reviewing without DeepSeek.' -ForegroundColor Yellow
        $reviewers = @($reviewers | Where-Object { $_ -ne 'deepseek' })
    } elseif (-not (Get-Command python -ErrorAction SilentlyContinue)) {
        throw 'python not found on PATH (needed for the DeepSeek reviewer; or leave it out of -Panel)'
    }
}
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
    Initialize-LoopTodo
}
Remove-Item $stoppedPath -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $runsDir, $specsDir, $refsDir | Out-Null

# The feedback for the next attempt, from the reviews of the last one.
function Get-Feedback($reviews, $spec, $attempt, $shotsDir) {
    $passed = @($reviews | Where-Object { Test-Pass $_ $spec })
    $failedNames = @($reviews | Where-Object { -not (Test-Pass $_ $spec) } | ForEach-Object { $_.reviewer }) -join ', '
    $feedback = "The feature was rejected: $voteRule A pass means verdict pass, no bugs, fidelity >= $($spec.min_fidelity). This attempt got $($passed.Count) of $($reviews.Count); failed by: $failedNames.`n"
    $deepseekReview = $reviews | Where-Object { $_.reviewer -eq 'deepseek' } | Select-Object -First 1
    $deepseekSteps = @(if ($deepseekReview) { @($deepseekReview.instructions) + @($deepseekReview.bugs) | Where-Object { $_ } })
    if ($deepseekSteps.Count -gt 0) {
        $feedback += "`n## 1. First priority: DeepSeek's instructions to match the real game (do them in order)`n"
        $step = 0
        foreach ($item in $deepseekSteps) { $step++; $feedback += "$step. $(Format-Item $item)`n" }
    }
    $others = @($reviews | Where-Object { $_.reviewer -ne 'deepseek' -and -not (Test-Pass $_ $spec) })
    if ($others.Count -gt 0) {
        if ($deepseekSteps.Count -eq 0) {
            $feedback += "`n## 1. Fix why the reviewers failed it`n"
            $feedback += "Fix every point below. Where two reviewers disagree, a crash, a logic error, a number that doesn't match the game data " +
                "or something the spec asks for wins over a matter of look. In your summary, list each point as fixed, or not fixed and why.`n"
        } else {
        $feedback += "`n## 2. Also fix: why the other reviewers failed it`n"
        $feedback += "Compare each point with DeepSeek's instructions above. Where it doesn't conflict, fix it too. " +
            "Where it does conflict on how the feature should look or behave, follow DeepSeek. A crash, a logic error, a number " +
            "that doesn't match the game data, or something the spec asks for is never a conflict: always fix those. In your " +
            "summary, list each point below as fixed, or not fixed and why (e.g. 'conflicts with DeepSeek step 2').`n"
        }
        foreach ($review in $others) {
            $feedback += "`n### $($review.reviewer) (fail, fidelity $($review.fidelity)/10): $(Format-Item $review.summary)`n"
            $point = 0
            foreach ($bug in @($review.bugs | Where-Object { $_ })) { $point++; $feedback += "- $($review.reviewer) bug ${point}: $(Format-Item $bug)`n" }
            foreach ($criterion in @($review.criteria | Where-Object { $_ -and $_.met -eq $false })) {
                $feedback += "- $($review.reviewer): $($criterion.id) not met: $(Format-Item $criterion.evidence)`n"
            }
            if ([double]$review.fidelity -lt [double]$spec.min_fidelity) {
                $feedback += "- $($review.reviewer): fidelity $($review.fidelity) is under $($spec.min_fidelity); its fixes say how to raise it.`n"
            }
            foreach ($fix in @($review.fixes | Where-Object { $_ }) | Select-Object -First 6) { $feedback += "- $($review.reviewer) suggests: $(Format-Item $fix)`n" }
        }
    }
    $feedback += "`n## 3. All reviews of attempt $attempt in full`n"
    foreach ($review in $reviews) {
        $feedback += "`n### $($review.reviewer): $($review.verdict), fidelity $($review.fidelity)/10`n``````json`n$($review | ConvertTo-Json -Depth 6)`n``````"
    }
    $feedback += "`n`nScreenshots of that attempt: $shotsDir"
    return $feedback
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

# ---------------------------------------------------------------- loop

$featuresDone = 0
# -Retry takes a list (-Command) or one comma-separated string (-File). The feature a stopped
# run carries on with is already being retried, so it isn't queued again.
$retryQueue = [System.Collections.Generic.List[string]]::new()
foreach ($id in @($Retry | ForEach-Object { $_ -split ',' } | ForEach-Object { $_.Trim() } | Where-Object { $_ })) {
    if (-not ($resume -and $resume.specId -eq $id)) { $retryQueue.Add($id) }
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
    } elseif ($retryQueue.Count -gt 0) {
        # Retry a blocked feature: a new branch from the base branch, with the code of the old
        # branch's last commit in the working tree (the old branch is kept as agent/<id>-prev).
        $retryOf = $retryQueue[0]; $retryQueue.RemoveAt(0)
        $oldBranch = "agent/$retryOf"
        & git show-ref --verify --quiet "refs/heads/$oldBranch"
        if ($LASTEXITCODE -ne 0) { throw "No branch $oldBranch to retry" }
        $retryTip = (Invoke-Git rev-parse $oldBranch).Trim()
        $retryRunDir = "$((Get-State).$retryOf.note)" -replace '^.*last feedback in ', ''
        if (-not (Test-Path $retryRunDir)) { throw "Can't find the last run of $retryOf (state.json note: $retryRunDir)" }
        $base = (Invoke-Git rev-parse HEAD).Trim()
        Invoke-Git branch -f "$oldBranch-prev" $retryTip | Out-Null
        Invoke-Git branch -D $oldBranch | Out-Null
        Invoke-Git switch -q -c $oldBranch | Out-Null
        Push-AgentBranch $oldBranch
        $retryConflicts = @(Copy-RetryCode $retryTip)
        $spec = Read-Spec (Join-Path $specsDir "$retryOf.md")
    } else {
        $spec = Get-NextSpec
    }
    if (-not $spec) {
        if ($NoPlanner) { Write-Step 'No spec left. Done.'; break }
        Write-Step 'No spec left: Claude writes the next one from TODO.md'
        $planDir = Join-Path $runsDir ("plan-" + (Get-Date -Format 'yyyyMMdd-HHmmss'))
        New-Item -ItemType Directory -Force $planDir | Out-Null
        $todoSource = $todoPath
        $prompt = New-Prompt 'planner.md' @{
            TODO = $todoSource; SPECS_DIR = $specsDir; REFS_DIR = $refsDir; STATE = $statePath
            EXAMPLE_SPEC = (Get-ChildItem $specsDir -Filter *.md | Select-Object -First 1).FullName
        } (Join-Path $planDir 'planner-prompt.md')
        Invoke-Claude $prompt (Join-Path $planDir 'planner.log') -model $PlannerModel
        if (Test-OutOfQuota (Join-Path $planDir 'planner.log')) { Stop-OutOfQuota 'Claude (planner)' (Join-Path $planDir 'planner.log') }
        Invoke-Git checkout -- . | Out-Null   # the planner may only add specs/references
        if (-not (Get-NextSpec)) { Write-Step 'The planner wrote no new spec. Stopping.'; break }
        continue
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

    $feedback = 'None: this is the first attempt.'
    if ($retryOf) {
        $lastDir = Get-ChildItem $retryRunDir -Directory -Filter 'attempt-*' |
            Where-Object { Test-Path (Join-Path $_.FullName 'verdict-*.json') } |
            Sort-Object { [int]($_.Name -replace '\D', '') } | Select-Object -Last 1
        $oldReviews = @(Get-ChildItem $lastDir.FullName -Filter 'verdict-*.json' | Sort-Object Name |
            ForEach-Object { Read-Verdict $_.FullName ($_.BaseName -replace '^verdict-', '') })
        # A reviewer that already passed the last attempt isn't called again: only the ones
        # that failed it (or never reviewed it) judge the retry.
        $stillToPass = @($allReviewers | Where-Object { $name = $_; -not @($oldReviews | Where-Object { $_.reviewer -eq $name -and (Test-Pass $_ $spec) }) })
        if ($stillToPass.Count -gt 0) { $reviewers = $stillToPass }
        $feedback = "This feature was blocked after its earlier attempts and is now retried. The working tree already has the code of its last attempt ($($lastDir.FullName)): improve that code with the reviews below, don't start over.`n"
        if ($retryConflicts.Count -gt 0) {
            $feedback += "`nFirst: putting that code on top of the newer base left git conflict markers (<<<<<<< ======= >>>>>>>) in $($retryConflicts -join ', '). Resolve them by keeping both sides (the base's newer changes and this feature's), then build.`n"
        }
        $feedback += "`nThe reviews below were written by $(@($oldReviews | ForEach-Object { $_.reviewer }) -join ', '). This time only $($reviewers -join ' and ') judge the feature$(if ($reviewers.Count -lt $allReviewers.Count) { " ($(@($allReviewers | Where-Object { $_ -notin $reviewers }) -join ' and ') already passed it and won't review again: keep what they approved as it is)" }), but fix every reviewer's valid points. " +
            "Ignore any point about files under tools/agent-loop (specs, references) showing in the diff: that was a bug of the loop, now fixed. Don't change anything under tools/agent-loop.`n`n"
        $feedback += Get-Feedback $oldReviews $spec ([int]($lastDir.Name -replace '\D', '')) (Join-Path $lastDir.FullName 'screenshots')
    }
    $voteRule = Get-VoteRule $reviewers
    if ($reviewers.Count -ne $allReviewers.Count) { Write-Host "Judged by: $($reviewers -join ', ') (the others already passed it)" -ForegroundColor Cyan }
    $accepted = $false
    # The Claude session of the last attempt, which the next attempt continues.
    $sessionId = $(if ($resume -and $resume.sessionId) { $resume.sessionId } else { '' })
    for ($attempt = $firstAttempt; $attempt -le $MaxAttempts; $attempt++) {
        # Carrying on after a reviewer ran out ($resuming): the code, build and screenshots of
        # this attempt are already there, and so are the verdicts written before the stop.
        # Carrying on after Claude ran out ($resumingClaude): its session is resumed.
        $resumingClaude = [bool]$resume -and $attempt -eq $firstAttempt -and $resume.kind -eq 'implementer'
        $resuming = [bool]$resume -and $attempt -eq $firstAttempt -and -not $resumingClaude
        Write-Step "Attempt $attempt / $MaxAttempts$(if ($resuming) { ' (carrying on with the reviews)' } elseif ($resumingClaude) { ' (carrying on with Claude''s session)' })"
        $attemptDir = Join-Path $runDir "attempt-$attempt"
        $shotsDir = Join-Path $attemptDir 'screenshots'
        New-Item -ItemType Directory -Force $shotsDir | Out-Null
        $feedbackFile = Join-Path $attemptDir 'feedback.md'
        if (-not $resuming) {
            # 1. implement
            $prompt = Join-Path $attemptDir 'implementer-prompt.md'
            if ($resumingClaude) {
                # Same session, same context: Claude doesn't read and redo what it already did.
                $sessionId = $resume.sessionId
                $implementerLog = Join-Path $attemptDir ("implementer-resumed-" + (Get-Date -Format 'HHmmss') + '.log')
                Invoke-Claude $prompt $implementerLog '' $sessionId
                if (Select-String -Path $implementerLog -Quiet -Pattern 'No conversation found|not found.*session|session.*not found') {
                    # The session is gone: a new one builds on the unfinished code instead.
                    Write-Host "Claude's stopped session can't be resumed; a new session carries on from the unfinished code" -ForegroundColor Yellow
                    Add-Content -Path $feedbackFile -Encoding UTF8 -Value "`n`nNote: an earlier session ran out of usage in the middle of this attempt. Its unfinished changes are already in the working tree (see git diff): build on them instead of starting over."
                    $sessionId = [guid]::NewGuid().ToString()
                    Invoke-Claude $prompt $implementerLog $sessionId
                }
                Remove-Item $resumePath -ErrorAction SilentlyContinue
                $resume = $null
            } else {
                Write-Text $feedbackFile $feedback
                New-Prompt 'implementer.md' @{
                    SPEC = $spec.path; REFERENCE = (Join-Path $refsDir $spec.reference); FEEDBACK = $feedbackFile
                    ATTEMPT = $attempt; MAX_ATTEMPTS = $MaxAttempts; SCENARIOS = ($spec.scenarioList -join ', ')
                    SUMMARY = (Join-Path $attemptDir 'implementer-summary.md'); SCRATCH = (Join-Path $attemptDir 'scratch')
                } $prompt | Out-Null
                $implementerLog = Join-Path $attemptDir 'implementer.log'
                $continued = $false
                if ($sessionId -and -not $FreshAttempts) {
                    # A new attempt goes on in the last attempt's session: Claude already knows the
                    # code, the spec and its own changes, so it goes straight to the review's fixes
                    # instead of reading everything again.
                    Invoke-Claude $prompt $implementerLog '' $sessionId ("The loop rejected attempt $($attempt - 1). This is attempt $attempt of ${MaxAttempts}: its instructions are in $prompt (same task; the summary and scratch paths are new). " +
                        "Read the feedback in $feedbackFile first and fix every bug and fix it lists, whichever reviewer wrote it, then rebuild, capture, look at the screenshots and write the new summary. Your changes from the last attempt are still in the working tree.")
                    $continued = -not (Select-String -Path $implementerLog -Quiet -Pattern 'No conversation found|not found.*session|session.*not found')
                    if (-not $continued) { Write-Host 'The last session cannot be continued; this attempt starts a new one' -ForegroundColor Yellow }
                }
                if (-not $continued) {
                    $sessionId = [guid]::NewGuid().ToString()
                    Invoke-Claude $prompt $implementerLog $sessionId
                }
            }
            if (Test-OutOfQuota $implementerLog) {
                Stop-OutOfQuota 'Claude (implementer)' $implementerLog ([pscustomobject]@{
                    kind = 'implementer'; reviewers = $reviewers; specId = $spec.id; specPath = $spec.path; branch = $branch; base = $base
                    runDir = $runDir; attempt = $attempt; sessionId = $sessionId; stoppedBy = 'claude'; date = (Get-Date -Format 's') })
            }
            $head = (Invoke-Git rev-parse HEAD).Trim()
            if ($head -ne $base) { Invoke-Git reset -q --soft $base | Out-Null }

            # 2. build and capture, by the script itself (the implementer's word isn't enough)
            Write-Step 'Build + screenshots'
            if (-not (Invoke-Build (Join-Path $attemptDir 'build.log'))) {
                $feedback = "The build failed. javac output:`n``````n$(Read-Text (Join-Path $attemptDir 'build.log'))`n``````"
                continue
            }
            if (-not (Invoke-Captures $spec $shotsDir (Join-Path $attemptDir 'capture.log'))) {
                $feedback = "Building worked but a capture scenario failed:`n``````n$(Read-Text (Join-Path $attemptDir 'capture.log'))`n``````"
                $errors = Get-ChildItem $shotsDir -Filter *.err.log | ForEach-Object { "--- $($_.Name)`n" + (Get-Content $_.FullName -Tail 40 | Out-String) }
                $feedback += "`n" + ($errors -join "`n")
                continue
            }
        }   # end of the steps a resumed attempt skips

        # 3. review package
        Invoke-GitRaw add -A -N | Out-Null
        $diffPath = Join-Path $attemptDir 'changes.diff'
        # The loop's own files (spec, reference) are inputs, not part of the feature: keep them out of the diff.
        Write-Text $diffPath ((& git diff $base -- . ':(exclude)tools/agent-loop') -join "`n")
        $shots = @(Get-ChildItem $shotsDir -Filter *.png | ForEach-Object { $_.FullName })
        $notes = Join-Path $shotsDir 'notes.txt'
        $reviews = @()
        $fingerprint = Get-TreeFingerprint
        # DeepSeek's last review of this feature (an earlier attempt, or the run a retry comes from):
        # it reuses that research on the real game instead of doing it again.
        $otherRunDir = $(if ($retryOf) { $retryRunDir } else { '' })
        $previousDeepseek = Find-PreviousVerdict 'deepseek' $runDir $attempt $otherRunDir
        Save-ReviewedTree (Join-Path $attemptDir 'reviewed-tree.txt')
        $fence = '```'
        $scratchFiles = @(Get-ChildItem (Join-Path $attemptDir 'scratch') -Recurse -File -ErrorAction SilentlyContinue |
            Select-Object -First 80 | ForEach-Object { $_.FullName })
        $scratchList = $(if ($scratchFiles.Count) { $scratchFiles -join "`n- " } else { '(none)' })
        foreach ($reviewer in $reviewers) {
        # The code reviewer (copilot or claude-code) gets the diff in its prompt (no read rounds for it).
        # After an earlier review of this feature it gets that verdict and only the changes since.
        $previousCopilot = $(if ($reviewer -in 'copilot', 'claude-code') { Find-PreviousVerdict $reviewer $runDir $attempt $otherRunDir } else { '' })
        $previousTree = $(if ($previousCopilot) { Read-TextOr (Join-Path (Split-Path $previousCopilot) 'reviewed-tree.txt') '' } else { '' })
        if ($reviewer -notin 'copilot', 'claude-code') {
            $diffSection = ''
        } elseif ($previousCopilot -and $previousTree) {
            $diffSection = "## Changes since your last review`n" +
                "The whole diff from the base is in $diffPath : open it only for context these changes don't give.`n`n" +
                "${fence}diff`n$(Get-ReviewDiff $previousTree)`n$fence`n"
        } else {
            $diffSection = "## The code changes (the whole diff from the base, also in $diffPath)`n${fence}diff`n$(Get-ReviewDiff $base)`n$fence`n"
        }
        $previousSection = ''
        if ($previousCopilot) {
            $previousSection = "## Your review of the previous attempt`n" +
                "You reviewed an earlier attempt of this feature; your verdict is below, and Claude has changed the code since. " +
                "First check each bug and unmet criterion of that verdict: fixed or not, with evidence. Then review the changes since that review" +
                $(if ($previousTree) { ' (below)' } else { ' (the whole diff is below: the code you saw then was not kept)' }) +
                " hunk by hunk, as in steps 2 to 7. A criterion you found met before, whose code and notes these changes don't touch, stays met: " +
                "say so in its evidence instead of checking it again. Don't re-read files you checked before unless the changes touch them.`n`n" +
                "${fence}json`n$(Read-TextOr $previousCopilot '{}')`n$fence`n"
        }
            Test-Pause ([pscustomobject]@{
                    kind = 'reviews'; sessionId = $sessionId; specId = $spec.id; specPath = $spec.path; branch = $branch; base = $base; runDir = $runDir
                    attempt = $attempt; codeHash = (Get-CodeHash $base); stoppedBy = 'pause'; reviewers = $reviewers; date = (Get-Date -Format 's') })
            Write-Step "Review: $reviewer"
            $verdictPath = Join-Path $attemptDir "verdict-$reviewer.json"
            $request = [pscustomobject]@{
                id = "$($spec.id)-attempt-$attempt-$reviewer"; reviewer = $reviewer; attemptDir = $attemptDir
                spec = $spec.path; reference = (Join-Path $refsDir $spec.reference); diff = $diffPath
                summary = (Join-Path $attemptDir 'implementer-summary.md'); screenshots = $shots
                notes = $(if (Test-Path $notes) { $notes } else { '' }); verdict = $verdictPath
                minFidelity = $spec.min_fidelity; prompt = ''; previousDeepseek = $previousDeepseek
            }
            $request.prompt = New-Prompt "reviewer-$reviewer.md" @{
                CHARTER = $charter; VOTE = $voteRule
                SCREENSHOT_NAMES = (($shots | ForEach-Object { Split-Path $_ -Leaf }) -join ', ')
                REVIEWER = $reviewer; SPEC = $request.spec; REFERENCE = $request.reference; DIFF = $diffPath
                SUMMARY = $request.summary; SCREENSHOTS = ($shots -join "`n- "); NOTES = $request.notes
                VERDICT = $verdictPath; MIN_FIDELITY = $spec.min_fidelity
                SPEC_TEXT = (Read-TextOr $request.spec '(missing)'); REFERENCE_TEXT = (Read-TextOr $request.reference '(no reference file)')
                SUMMARY_TEXT = (Read-TextOr $request.summary '(the implementer wrote no summary)')
                NOTES_TEXT = (Read-TextOr $request.notes '(no notes.txt: the capture logged nothing)')
                PREVIOUS_REVIEW = $previousSection; DIFF_SECTION = $diffSection
                SCRATCH_FILES = $scratchList
                PREVIOUS_OWN = $(if ($reviewer -in 'claude', 'claude-data', 'claude-look') {
                    Get-ReuseSection $reviewer $runDir $attempt $otherRunDir $shots $attemptDir } else { '' })
                DATA_CHECK = $(if ($reviewer -in 'copilot', 'claude', 'claude-code', 'claude-data') {
                    'Look rows up in the extracted tables listed in GAME_DATA.md (read-only) with `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py <table> <column>==<value> [--cols A,B]` (e.g. `lookup.py mods Id==MonsterRare2`). Don''t use `--dump`: it writes files.'
                } else {
                    'Don''t run any: in this session they are refused, and a refused command ends your review without a verdict. Copilot checks the numbers in the game data; for a number you can see on screen, compare it with the value the reference file gives.'
                })
            } (Join-Path $attemptDir "reviewer-$reviewer-prompt.md")
            if ($resuming -and (Test-Path $verdictPath)) {
                Write-Host "$reviewer reviewed this attempt before the stop: its verdict is kept"
            } else {
                Invoke-Review $reviewer $request $verdictPath
            }
            $reviewLog = Join-Path $attemptDir "$reviewer.log"
            # No verdict is never a judgement of the code: the tool ran out of usage or broke.
            # Either way the loop stops (Claude's next attempt couldn't pass a vote with a
            # missing reviewer) and the next run carries on with the missing reviews.
            if (-not (Test-Path $verdictPath) -and $SkipBrokenReviewers -and -not (Test-OutOfQuota $reviewLog)) {
                Write-Host "$reviewer wrote no verdict (an error): it runs once more" -ForegroundColor Yellow
                Copy-Item $reviewLog "$reviewLog.first-try" -ErrorAction SilentlyContinue
                Invoke-Review $reviewer $request $verdictPath
            }
            # A Claude reviewer is never left out (every one of them must pass): out of usage or an error twice,
            # the loop stops with resume.json and run-forever tries the review again after its wait.
            # Unattended: a reviewer out of usage (Copilot, DeepSeek) is left out of the votes for the rest
            # of the run, and one that errored twice is left out of this feature. Claude out of usage still
            # stops the loop (its usage resets; run-forever.ps1 waits and starts the loop again).
            if (-not (Test-Path $verdictPath) -and $SkipBrokenReviewers -and $reviewers.Count -gt 1 -and
                -not ($reviewer -like 'claude*')) {
                $outOfUsage = Test-OutOfQuota $reviewLog
                $reviewers = @($reviewers | Where-Object { $_ -ne $reviewer })
                if ($outOfUsage) { $allReviewers = @($allReviewers | Where-Object { $_ -ne $reviewer }) }
                $what = $(if ($outOfUsage) { 'is out of usage: left out of the votes for the rest of this run' } else { 'wrote no verdict twice: left out of this feature''s votes' })
                Write-Step "$reviewer $what (now judged by $($reviewers -join ', '))"
                Add-Content -Path (Join-Path $runsDir 'skipped-reviewers.txt') -Encoding UTF8 -Value "$(Get-Date -Format 's') $($spec.id) attempt ${attempt}: $reviewer $what. Log: $reviewLog"
                Send-Notice "Agent loop: $reviewer left out" $what
                continue
            }
            if (-not (Test-Path $verdictPath)) {
                $why = $(if (Test-OutOfQuota $reviewLog) { 'is out of usage' } else { 'stopped without writing a verdict (an error: see the end of its log)' })
                Stop-OutOfQuota $reviewer $reviewLog ([pscustomobject]@{
                    kind = 'reviews'; sessionId = $sessionId; specId = $spec.id; specPath = $spec.path; branch = $branch; base = $base; runDir = $runDir
                    attempt = $attempt; codeHash = (Get-CodeHash $base); stoppedBy = $reviewer; reviewers = $reviewers; date = (Get-Date -Format 's') }) $why
            }
            $verdict = Read-Verdict $verdictPath $reviewer
            if ($reviewer -eq 'copilot') { Set-CopilotModel $verdict (Join-Path $attemptDir 'copilot.log') $verdictPath }
            if ((Get-TreeFingerprint) -ne $fingerprint) {
                $verdict.verdict = 'fail'
                $verdict.bugs = @($verdict.bugs) + "$reviewer changed files in the repository (reviewers must only write their verdict). Review discarded."
                Write-Host "$reviewer modified the working tree; see git diff" -ForegroundColor Red
                $fingerprint = Get-TreeFingerprint
            }
            $reviews += $verdict
            Write-Host ("{0}: {1}, fidelity {2}/10, {3} bug(s)" -f $reviewer, $verdict.verdict, $verdict.fidelity, @($verdict.bugs | Where-Object { $_ }).Count)
        }

        if ($resuming) { Remove-Item $resumePath -ErrorAction SilentlyContinue; $resume = $null }

        # 4. decide: unanimous, every reviewer has to pass the feature
        $passed = @($reviews | Where-Object { Test-Pass $_ $spec })
        Write-Host "Vote: $($passed.Count) of $($reviewers.Count) pass (all needed)" -ForegroundColor Cyan
        if ($passed.Count -eq $reviewers.Count) { $accepted = $true; break }
        # The feedback, in priority order: 1. DeepSeek's steps to match the real game,
        # 2. why Antigravity and Copilot failed it (their bugs and unmet criteria), which
        # Claude checks against DeepSeek's steps and fixes too where they don't conflict,
        # 3. every review in full.
        $feedback = Get-Feedback $reviews $spec $attempt $shotsDir
        # Paused here, the resumed run finds every verdict of this attempt and goes on to the next one.
        if ($attempt -lt $MaxAttempts) { Test-Pause ([pscustomobject]@{
                    kind = 'reviews'; sessionId = $sessionId; specId = $spec.id; specPath = $spec.path; branch = $branch; base = $base; runDir = $runDir
                    attempt = $attempt; codeHash = (Get-CodeHash $base); stoppedBy = 'pause'; reviewers = $reviewers; date = (Get-Date -Format 's') }) }
    }

    # 5. commit or park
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
        if ($Push) { Invoke-Git push -q origin $BaseBranch | Out-Null }
        Remove-RemoteAgentBranch $branch
        Set-SpecState $spec.id 'done' "accepted on attempt $attempt"
        Write-Step "ACCEPTED: $($spec.title)"
        $featuresDone++
    } else {
        $message = "WIP (rejected): $($spec.title)"
        Assert-CleanMessage $message
        if (& git status --porcelain) { Invoke-Git commit -q -m $message | Out-Null }
        Push-AgentBranch $branch
        Invoke-Git switch -q $BaseBranch | Out-Null
        Set-SpecState $spec.id 'blocked' "rejected $MaxAttempts times; work kept on branch $branch; last feedback in $runDir"
        Write-Step "BLOCKED: $($spec.title) (kept on $branch). Moving on."
    }
}
